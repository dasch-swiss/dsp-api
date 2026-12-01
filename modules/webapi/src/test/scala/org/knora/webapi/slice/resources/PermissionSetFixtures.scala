/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources

import org.apache.jena.graph.Triple
import org.apache.jena.riot.Lang
import org.apache.jena.riot.RDFParser
import org.apache.jena.riot.system.StreamRDFBase

import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.regex.Pattern
import scala.collection.mutable
import scala.jdk.StreamConverters.*
import scala.util.Try

import org.knora.webapi.messages.OntologyConstants.KnoraAdmin
import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.slice.resources.repo.PermissionSetTriples

/**
 * Links every resource and value in a Turtle fixture to its permission set, and finds the fixture files to do so.
 * Subjects typed in the knora-admin namespace (permission objects) also carry `knora-base:hasPermissions`, but their
 * literal is not an object access permission, so they are never linked.
 */
object PermissionSetFixtures {

  /** A resource or value of a fixture: its permission literal and the permission sets it links to. */
  final case class Entry(subject: String, literal: String, links: List[String])

  final case class Rewritten(text: String, linked: Int, sets: Set[PermissionSet])

  /** The repo-relative file whose sets TTL holds the sets of `file`. */
  val projectDataSets = "test_data/project_data/permission-sets.ttl"

  private val excludedGeneratedDirs = Set("constructResponseUtilV2", "resourcesR2RV2", "ontologyR2RV2", "rdfFormatUtil")
  private val exportDir             = "modules/webapi/src/test/resources/org/knora/webapi/slice/export/api/service"
  private val bulkImportParityDir   = "modules/test-e2e/src/test/resources/test_data/bulk-import-parity/initial-db-graphs"
  private val exportSets            = s"$exportDir/ExportServiceSpec-1612-permission-sets.ttl"

  /** The repo-relative path of the sets TTL a fixture is loaded with, if it is loaded with one. */
  def setsFileFor(file: String): String =
    if file.startsWith(exportDir) then exportSets
    else if file.startsWith(bulkImportParityDir) then s"$bulkImportParityDir/permission-sets.ttl"
    else projectDataSets

  /** The repo-relative paths of the fixture files that may hold resources or values, below `root`. */
  def fixtureFiles(root: Path): List[String] = {
    def ttlIn(dir: String, depth: Int): List[String] = {
      val base = root.resolve(dir)
      if !Files.isDirectory(base) then Nil
      else
        Files
          .walk(base, depth)
          .toScala(List)
          .filter(p => Files.isRegularFile(p) && p.getFileName.toString.endsWith(".ttl"))
          .map(p => root.relativize(p).toString.replace('\\', '/'))
    }
    val generated = ttlIn("test_data/generated_test_data", 2).filterNot { f =>
      excludedGeneratedDirs.contains(f.split('/')(2))
    }
    (ttlIn("test_data/project_data", 1) ++ generated ++ ttlIn(bulkImportParityDir, 1) ++ ttlIn(exportDir, 1)).sorted
  }

  private final case class Parsed(
    prefixes: Map[String, String],
    permissions: List[(String, String)],
    links: Map[String, List[String]],
    types: Map[String, Set[String]],
  )

  private val rdfType = "http://www.w3.org/1999/02/22-rdf-syntax-ns#type"

  private def parse(file: String, text: String): Either[String, Parsed] = {
    val prefixes    = mutable.Map.empty[String, String]
    val permissions = mutable.ListBuffer.empty[(String, String)]
    val links       = mutable.Map.empty[String, List[String]]
    val types       = mutable.Map.empty[String, Set[String]]
    val sink        = new StreamRDFBase {
      override def prefix(prefix: String, iri: String): Unit = prefixes.update(prefix, iri)
      override def triple(t: Triple): Unit = {
        val s = t.getSubject.toString
        val p = t.getPredicate.getURI
        if p == KnoraBase.HasPermissions && t.getObject.isLiteral then
          permissions += ((s, t.getObject.getLiteralLexicalForm))
        else if p == KnoraBase.HasPermissionSet then links.update(s, links.getOrElse(s, Nil) :+ t.getObject.toString)
        else if p == rdfType && t.getObject.isURI then types.update(s, types.getOrElse(s, Set.empty) + t.getObject.getURI)
      }
    }
    Try(
      RDFParser
        .create()
        .source(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)))
        .lang(Lang.TURTLE)
        .parse(sink),
    ).toEither.left
      .map(e => s"$file: cannot parse Turtle: ${e.getMessage}")
      .map(_ => Parsed(prefixes.toMap, permissions.toList, links.toMap, types.toMap))
  }

  private def isPermissionObject(parsed: Parsed, subject: String): Boolean =
    parsed.types.getOrElse(subject, Set.empty).exists(_.startsWith(KnoraAdmin.KnoraAdminPrefixExpansion))

  /** The resources and values of a fixture, in document order. */
  def entries(file: String, text: String): Either[String, List[Entry]] =
    parse(file, text).map { parsed =>
      parsed.permissions
        .filterNot((s, _) => isPermissionObject(parsed, s))
        .map((s, literal) => Entry(s, literal, parsed.links.getOrElse(s, Nil)))
    }

  /** The IRIs of the permission sets a sets TTL defines. */
  def definedSets(file: String, text: String): Either[String, Set[String]] =
    parse(file, text).map(_.types.collect { case (s, ts) if ts.contains(KnoraBase.PermissionSet) => unwrap(s) }.toSet)

  private def unwrap(iri: String): String = iri.stripPrefix("<").stripSuffix(">")

  private val subjectPrefix = Pattern.compile("^<[^>]*>\\s+")
  private val literalLine   = Pattern.compile("""^(\s*)(\S+)(\s+)("(?:[^"\\]|\\.)*")(\^\^\S+)?(\s*)([;.])\s*$""")

  private val singleTripleLine = Pattern.compile("""^(<[^>]*>\s+)\S+\s+"(?:[^"\\]|\\.)*"\s*\.\s*$""")

  /** Inserts a `knora-base:hasPermissionSet` line before the `hasPermissions` line of each unlinked resource or value. */
  def rewrite(file: String, text: String): Either[String, Rewritten] =
    for {
      parsed <- parse(file, text)
      lines   = text.split("\n", -1).toVector
      kbNames = parsed.prefixes.collect { case (p, ns) if ns == KnoraBase.KnoraBasePrefixExpansion => s"$p:" }.toList
      linkTok = kbNames.headOption.fold(s"<${KnoraBase.HasPermissionSet}>")(_ + "hasPermissionSet")
      permTok = kbNames.map(_ + "hasPermissions") :+ s"<${KnoraBase.HasPermissions}>"
      idxs    = lines.indices.filter { i =>
                  val t = subjectPrefix.matcher(lines(i).trim).replaceFirst("")
                  permTok.exists(tok => t == tok || t.startsWith(tok + " ") || t.startsWith(tok + "\t"))
                }
      _ <- Either.cond(
             idxs.size == parsed.permissions.size,
             (),
             s"$file: found ${idxs.size} hasPermissions lines but ${parsed.permissions.size} triples",
           )
      edits <- parsed.permissions.zip(idxs).foldLeft[Either[String, List[(Int, String, PermissionSet)]]](Right(Nil)) {
                 case (acc, ((subject, literal), i)) =>
                   acc.flatMap { done =>
                     if isPermissionObject(parsed, subject) || parsed.links.contains(subject) then Right(done)
                     else
                       for {
                         set  <- PermissionSet.from(literal).left.map(e => s"$file: $subject: '$literal': $e")
                         line <- linkLine(file, subject, lines(i), linkTok, set)
                       } yield (i, line, set) :: done
                   }
               }
    } yield {
      val byLine = edits.map((i, line, _) => i -> line).toMap
      val out    = lines.indices.flatMap(i => byLine.get(i).toList :+ lines(i))
      Rewritten(out.mkString("\n"), edits.size, edits.map(_._3).toSet)
    }

  private def linkLine(
    file: String,
    subject: String,
    line: String,
    linkTok: String,
    set: PermissionSet,
  ): Either[String, String] = {
    val m = literalLine.matcher(line)
    val single = singleTripleLine.matcher(line)
    if single.matches() then Right(s"${single.group(1)}$linkTok <${set.iri.value}> .")
    else if !m.matches() then Left(s"$file: $subject: unsupported hasPermissions layout: '$line'")
    else {
      val width = m.group(2).length + m.group(3).length
      val gap   = " " * math.max(1, width - linkTok.length)
      Right(s"${m.group(1)}$linkTok$gap<${set.iri.value}>${m.group(6)};")
    }
  }

  /** The Turtle of a sets TTL: every set rendered by the one renderer, sorted by IRI. */
  def setsTurtle(sets: Set[PermissionSet]): String =
    sets.toList.sortBy(_.iri.value).map(s => PermissionSetTriples(s).render).mkString("", "\n", "\n")

  /** Rewrites the fixture files below `root` in place and writes the sets TTLs; returns a summary line per file. */
  def rewriteAll(root: Path): Either[String, List[String]] = {
    def read(f: String) = new String(Files.readAllBytes(root.resolve(f)), StandardCharsets.UTF_8)
    def write(p: Path, text: String): Unit = { Files.write(p, text.getBytes(StandardCharsets.UTF_8)); () }
    val files = fixtureFiles(root)
    files
      .foldLeft[Either[String, List[(String, Rewritten)]]](Right(Nil)) { (acc, f) =>
        acc.flatMap(done => rewrite(f, read(f)).map(r => (f, r) :: done))
      }
      .map { results =>
        results.reverse.foreach((f, r) =>
          if r.linked > 0 then write(root.resolve(f), r.text),
        )
        val existing = files.flatMap(f => entries(f, read(f)).toOption.toList.flatten.map(e => (f, e.literal)))
        val sets     = existing.groupMap((f, _) => setsFileFor(f))((_, l) => PermissionSet.from(l).toOption).view
        sets.map { (setsFile, ps) =>
          val all = ps.flatten.toSet
          write(root.resolve(setsFile), setsTurtle(all))
          s"$setsFile: ${all.size} sets"
        }.toList ++ results.reverse.filter(_._2.linked > 0).map((f, r) => s"$f: linked ${r.linked}")
      }
  }

  def main(args: Array[String]): Unit = {
    val root = Path.of(sys.env.getOrElse("BUILD_WORKSPACE_DIRECTORY", sys.error("Run with bazel run.")))
    rewriteAll(root) match {
      case Right(report) => report.foreach(println)
      case Left(error)   => sys.error(error)
    }
  }
}
