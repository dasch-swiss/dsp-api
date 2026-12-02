/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import java.util.concurrent.ConcurrentLinkedQueue
import scala.jdk.CollectionConverters.*

import org.knora.sparqlbuilder.Literal
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.slice.resources.repo.PermissionSetBackfillQuery
import org.knora.webapi.slice.resources.repo.PermissionSetTriples
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

/**
 * Runs [[PermissionSetBackfill]] against a live triplestore. Every test re-seeds two dedicated project data graphs
 * and plants permission-like nodes in the admin and permissions graphs, then removes every link and set.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetBackfillSpec extends E2EZSpec {

  private val captured = new ConcurrentLinkedQueue[(LogLevel, String)]()

  private val capturingLogger: ZLogger[String, Unit] =
    (_, _, level, message, _, _, _, _) => { captured.add((level, message())); () }

  override protected def additionalLoggerLayer: ULayer[Unit] = Runtime.addLogger(capturingLogger)

  private val ts = ZIO.serviceWithZIO[TriplestoreService]

  private val kb          = "http://www.knora.org/ontology/knora-base#"
  private val graphA      = "http://www.knora.org/data/0001/permbackfilla"
  private val graphB      = "http://www.knora.org/data/0001/permbackfillb"
  private val adminGraph  = "http://www.knora.org/data/admin"
  private val permsGraph  = "http://www.knora.org/data/permissions"
  private val setsGraph   = PermissionSetTriples.graph.value
  private val doapLike    = "http://rdfh.ch/permbackfill/doap-like"
  private val adminLike   = "http://rdfh.ch/permbackfill/admin-like"
  private val untouchable = Seq(adminGraph, permsGraph)

  private val litA = "CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser"
  private val litB = "V knora-admin:UnknownUser"
  private val litC = "D knora-admin:ProjectMember|V knora-admin:KnownUser"
  private val bad  = "not a permission literal"

  private def named(name: String) = s"http://rdfh.ch/permbackfill/$name"

  private def obj(name: String, literal: Option[String], extra: String = ""): String =
    s"""<${named(name)}> a <${kb}Resource> .
       |${literal.fold("")(l => s"""<${named(name)}> <${kb}hasPermissions> "$l" .""")}
       |$extra""".stripMargin

  private val graphATriples = Seq(
    obj("r1", Some(litA)),
    obj("r2", Some(litA)),
    obj("deleted", Some(litB), s"<${named("deleted")}> <${kb}isDeleted> true ."),
    obj("old-version", Some(litC), s"<${named("current-version")}> <${kb}previousValue> <${named("old-version")}> ."),
    obj("current-version", Some(litB)),
    obj("no-literal", None),
  ).mkString("\n")

  private val graphBTriples = obj("r4", Some(litA))

  private def update(sparql: String): RIO[TriplestoreService, Unit] = ts(_.query(Update(sparql)))

  private def insertData(graph: String, triples: String) = update(s"INSERT DATA { GRAPH <$graph> { $triples } }")

  private def seed(extraA: String = ""): RIO[TriplestoreService, Unit] =
    for {
      _ <- ZIO.foreachDiscard(Seq(graphA, graphB, setsGraph))(g => update(s"DROP SILENT GRAPH <$g>"))
      _ <- ZIO.foreachDiscard(untouchable)(g => update(s"DELETE WHERE { GRAPH <$g> { <$doapLike> ?p ?o } }"))
      _ <- ZIO.foreachDiscard(untouchable)(g => update(s"DELETE WHERE { GRAPH <$g> { <$adminLike> ?p ?o } }"))
      _ <- insertData(graphA, graphATriples + "\n" + extraA)
      _ <- insertData(graphB, graphBTriples)
      // Same literal as the objects, on nodes that are not objects.
      _ <- insertData(permsGraph, s"""<$doapLike> <${kb}hasPermissions> "$litA" .""")
      _ <- insertData(adminGraph, s"""<$adminLike> <${kb}hasPermissions> "$litA" .""")
      _ <- update(s"DELETE WHERE { GRAPH ?g { ?s <${kb}hasPermissionSet> ?o } }")
    } yield ()

  private def rows(query: String, vars: String*): RIO[TriplestoreService, Set[Seq[String]]] =
    ts(_.query(Select(query))).map(_.map(r => vars.map(v => r.rowMap.getOrElse(v, ""))).toSet)

  /** Every link, with its graph, and every set triple. */
  private val linkAndSetTriples: RIO[TriplestoreService, Set[Seq[String]]] =
    rows(
      s"""SELECT ?g ?s ?p ?o WHERE {
         |  { GRAPH ?g { ?s <${kb}hasPermissionSet> ?o } BIND(<${kb}hasPermissionSet> AS ?p) }
         |  UNION { GRAPH ?g { ?s ?p ?o } FILTER(?g = <$setsGraph>) }
         |}""".stripMargin,
      "g",
      "s",
      "p",
      "o",
    )

  private val untouchableTriples: RIO[TriplestoreService, Set[Seq[String]]] =
    rows(
      s"""SELECT ?g ?s ?p ?o WHERE { GRAPH ?g { ?s ?p ?o } FILTER(?g IN (<$adminGraph>, <$permsGraph>)) }""",
      "g",
      "s",
      "p",
      "o",
    )

  private def linksOf(graph: String): RIO[TriplestoreService, Map[String, Seq[String]]] =
    rows(
      s"""SELECT ?s ?o WHERE { GRAPH <$graph> { ?s <${kb}hasPermissionSet> ?o } }""",
      "s",
      "o",
    ).map(_.toSeq.map(r => r.head -> r(1)).groupMap(_._1)(_._2))

  private def literalsOf(graph: String): RIO[TriplestoreService, Map[String, String]] =
    rows(s"""SELECT ?s ?l WHERE { GRAPH <$graph> { ?s <${kb}hasPermissions> ?l } }""", "s", "l")
      .map(_.map(r => r.head -> r(1)).toMap)

  private val backfill = ZIO.serviceWithZIO[PermissionSetBackfill]

  private def grantTriples(set: PermissionSet): Int = 1 + set.grants.values.map(_.size).sum

  private val unlinkedLeft: RIO[TriplestoreService, Boolean] =
    ts(_.query(PermissionSetBackfillQuery.askUnlinked(None, None)))

  private def warnings: UIO[List[String]] =
    ZIO.succeed(captured.asScala.toList.collect { case (LogLevel.Warning, m) => m })

  override val e2eSpec: Spec[env, Any] = suite("PermissionSetBackfill")(
    test("links every literal to its set, and nothing else") {
      for {
        _        <- seed()
        before   <- untouchableTriples
        _        <- backfill(_.run())
        links    <- linksOf(graphA).zipWith(linksOf(graphB))(_ ++ _)
        literals <- literalsOf(graphA).zipWith(literalsOf(graphB))(_ ++ _)
        after    <- untouchableTriples
        setSizes <-
          rows(s"""SELECT ?s (COUNT(*) AS ?n) WHERE { GRAPH <$setsGraph> { ?s ?p ?o } } GROUP BY ?s""", "s", "n")
        adminLink <- ts(_.query(Ask(s"ASK { GRAPH ?g { <$doapLike> <${kb}hasPermissionSet> ?x } }")))
        left      <- unlinkedLeft
        expected   = literals.map((s, l) => s -> PermissionSet.unsafeFrom(l))
      } yield assertTrue(
        links.keySet == literals.keySet,
        links.values.forall(_.size == 1),
        expected.forall((s, set) => links(s) == Seq(set.iri.value)),
        !links.contains(named("no-literal")),
        links.contains(named("deleted")),
        links.contains(named("old-version")),
        setSizes == expected.values.toSet.map(set => Seq(set.iri.value, grantTriples(set).toString)),
        before == after,
        !adminLink,
        !left,
      )
    },
    test("logs an unparseable literal with its object count, leaves its objects unlinked and links the rest") {
      val badObjects = obj("bad1", Some(bad)) + "\n" + obj("bad2", Some(bad))
      for {
        _        <- seed(badObjects)
        _        <- ZIO.succeed(captured.clear())
        _        <- backfill(_.run())
        warned   <- warnings
        links    <- linksOf(graphA)
        literals <- literalsOf(graphA)
      } yield assertTrue(
        warned.exists(_.contains(bad)),
        !links.contains(named("bad1")),
        !links.contains(named("bad2")),
        (literals.keySet -- Set(named("bad1"), named("bad2"))).forall(links.contains),
      )
    },
    test("an interrupted run completes on the next one, and a second run changes nothing") {
      val litAset = PermissionSet.unsafeFrom(litA)
      for {
        _        <- seed()
        _        <- backfill(_.run())
        complete <- linkAndSetTriples
        _        <- update(s"DELETE WHERE { GRAPH ?g { ?s <${kb}hasPermissionSet> ?o } }")
        _        <- update(s"DROP SILENT GRAPH <$setsGraph>")
        _        <- ts(_.query(PermissionSetBackfillQuery.insertSets(Seq(litAset))))
        _        <- ts(_.query(PermissionSetBackfillQuery.link(None, Literal.string(litA), litAset, 1)))
        partial  <- linkAndSetTriples
        _        <- backfill(_.run(batchSize = 1))
        resumed  <- linkAndSetTriples
        _        <- backfill(_.run())
        twice    <- linkAndSetTriples
      } yield assertTrue(
        partial != complete,
        partial.count(_(2) == s"${kb}hasPermissionSet") == 1,
        partial.exists(_(0) == setsGraph),
        resumed == complete,
        twice == complete,
      )
    },
    test("unparseable leftovers are logged without any update, whatever characters they contain") {
      val tricky        = "bad \"quoted\" \\ literal"
      val sparqlEscaped = tricky.replace("\\", "\\\\").replace("\"", "\\\"")
      for {
        _      <- seed(obj("tricky", Some(sparqlEscaped)))
        _      <- backfill(_.run())
        _      <- ZIO.succeed(captured.clear())
        before <- linkAndSetTriples
        found  <- ts(_.query(PermissionSetBackfillQuery.askUnlinked(None, Some(Literal.string(tricky)))))
        _      <- backfill(_.run())
        after  <- linkAndSetTriples
        warned <- warnings
      } yield assertTrue(found, before == after, warned.exists(_.contains(tricky)))
    },
    test("a run limited to one graph leaves the other graph unlinked") {
      for {
        _    <- seed()
        _    <- backfill(_.run(graph = Some(InternalIri(graphA))))
        inA  <- linksOf(graphA)
        inB  <- linksOf(graphB)
        left <- unlinkedLeft
      } yield assertTrue(inA.nonEmpty, inB.isEmpty, left)
    },
    test("the startup guard is false on fully linked data, so runIfNeeded does nothing") {
      for {
        _      <- seed()
        _      <- backfill(_.runIfNeeded)
        left   <- unlinkedLeft
        before <- linkAndSetTriples
        _      <- backfill(_.runIfNeeded)
        after  <- linkAndSetTriples
      } yield assertTrue(!left, before == after)
    },
  )
}
