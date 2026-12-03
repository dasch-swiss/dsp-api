/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.apache.jena.graph.Node
import org.apache.jena.graph.NodeFactory
import org.apache.jena.riot.Lang
import org.apache.jena.riot.RDFParser
import org.apache.jena.riot.lang.LabelToNode
import org.apache.jena.riot.system.StreamRDF
import org.apache.jena.riot.system.StreamRDFBase
import org.apache.jena.riot.system.StreamRDFWriter
import org.apache.jena.sparql.core.Quad
import zio.*
import zio.nio.file.Path

import java.io.BufferedOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import scala.collection.mutable

import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.messages.OntologyConstants.Rdf
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.resources.repo.PermissionSetTriples

/**
 * Removes permission-set links, set nodes and grants from a bag's N-Quads file, so that the backfill derives them
 * from the permission literals; a bag is never trusted to say which set an object has.
 *
 * It parses with Jena, never matching text, so an IRI written with escapes is caught too. It streams the file twice,
 * once to find the set nodes and once to write the rest; only the set nodes are held in memory.
 */
object PermissionSetBagSanitizer {

  private val link             = NodeFactory.createURI(KnoraBase.HasPermissionSet)
  private val literalPredicate = NodeFactory.createURI(KnoraBase.HasPermissions)
  private val rdfType          = NodeFactory.createURI(Rdf.Type)
  private val setClass         = NodeFactory.createURI(KnoraBase.PermissionSet)
  private val setsGraph        = NodeFactory.createURI(PermissionSetTriples.graph.value)
  private val grantNodes       =
    Permission.ObjectAccess.all.map(l => NodeFactory.createURI(PermissionSetTriples.predicate(l).value))

  private def isPermissionSetQuad(q: Quad, setNodes: collection.Set[Node]): Boolean =
    q.getPredicate == link || grantNodes.contains(q.getPredicate) || setNodes.contains(q.getSubject) ||
      q.getGraph == setsGraph

  /** Rewrites `file` in place without its permission-set quads; returns its distinct permission literals. */
  def sanitize(file: Path): Task[Set[String]] =
    ZIO.attemptBlocking {
      val source   = file.toFile.toPath
      val setNodes = mutable.Set.empty[Node]
      val literals = mutable.Set.empty[String]
      parse(
        source,
        new StreamRDFBase {
          override def quad(q: Quad): Unit = {
            if (q.getPredicate == rdfType && q.getObject == setClass) setNodes += q.getSubject
            if (q.getPredicate == literalPredicate && q.getObject.isLiteral)
              literals += q.getObject.getLiteralLexicalForm
          }
        },
      )

      val sanitized = Files.createTempFile(source.getParent, "sanitized-", ".nq")
      try {
        val out = new BufferedOutputStream(Files.newOutputStream(sanitized))
        try {
          val writer = StreamRDFWriter.getWriterStream(out, Lang.NQUADS)
          writer.start()
          parse(
            source,
            new StreamRDFBase {
              override def quad(q: Quad): Unit = if (!isPermissionSetQuad(q, setNodes)) writer.quad(q)
            },
          )
          writer.finish()
        } finally out.close()
        val _ = Files.move(sanitized, source, StandardCopyOption.REPLACE_EXISTING)
      } finally { val _ = Files.deleteIfExists(sanitized) }
      literals.toSet
    }

  // Blank node labels are kept as written, so a set node found in the first pass is the same node in the second.
  private def parse(source: java.nio.file.Path, sink: StreamRDF): Unit =
    RDFParser
      .create()
      .source(source)
      .lang(Lang.NQUADS)
      .labelToNode(LabelToNode.createUseLabelAsGiven())
      .parse(sink)
}
