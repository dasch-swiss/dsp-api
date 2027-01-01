/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import dsp.errors.ConflictException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.store.triplestoremessages.SparqlConstructResponse
import org.knora.webapi.messages.util.rdf.SparqlSelectResult
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.store.triplestore.api.TestTripleStore
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Construct
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class LinksToErasedResourcesServiceSpec extends ZIOSpecDefault {

  private val project: KnoraProject = TestDataFactory.someProject
  private val other: KnoraProject   = project.copy(shortcode = Shortcode.unsafeFrom("0002"))
  private val graph                 = ProjectService.projectDataNamedGraphV2(project).value
  private val otherGraph            = ProjectService.projectDataNamedGraphV2(other).value

  private val service = ZIO.serviceWithZIO[LinksToErasedResourcesService]

  private def iri(name: String) = s"<http://rdfh.ch/0001/$name>"

  private def resource(name: String, deleted: Boolean = false) =
    s"${iri(name)} a ex:Thing ; kb:isDeleted $deleted ."

  private def linkValue(
    name: String,
    source: String,
    target: String,
    deleted: Boolean,
    attached: Boolean = true,
    predicate: String = "ex:hasOther",
  ) =
    s"""${iri(name)} a kb:LinkValue ; rdf:subject ${iri(source)} ; rdf:predicate $predicate ;
       |  rdf:object ${iri(target)} ; kb:isDeleted $deleted .
       |${if (attached) s"${iri(source)} ex:hasOtherValue ${iri(name)} ." else ""}""".stripMargin

  private def previous(newer: String, older: String) = s"${iri(newer)} kb:previousValue ${iri(older)} ."

  private def directLink(source: String, target: String) = s"${iri(source)} ex:hasOther ${iri(target)} ."

  private val prefixes =
    """@prefix kb: <http://www.knora.org/ontology/knora-base#> .
      |@prefix rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
      |@prefix ex: <http://www.knora.org/ontology/0001/anything#> .
      |""".stripMargin

  private def trig(triples: Seq[String], inOtherGraph: Seq[String] = Seq.empty) =
    s"$prefixes\n<$graph> { ${triples.mkString("\n")} }\n<$otherGraph> { ${inOtherGraph.mkString("\n")} }"

  private val stored =
    ZIO
      .serviceWithZIO[TriplestoreService](_.query(Select("SELECT * WHERE { GRAPH ?g { ?s ?p ?o } }")))
      .map(_.map(_.rowMap).toSet)

  private val tripleCount = stored.map(_.size)

  private final class FailingStore(inner: TriplestoreService, failOn: String) extends TriplestoreService {
    export inner.{dropGraphByIri as _, isIriInObjectPosition as _, query as _, queryRdfModel as _, *}

    private def unlessRefused[A](sparql: String)(effect: Task[A]): Task[A] =
      ZIO.fail(new RuntimeException("secret triplestore detail")).when(squeezed(sparql).contains(failOn)) *> effect

    override def query(sparql: Ask): Task[Boolean]                       = inner.query(sparql)
    override def query(sparql: Construct): Task[SparqlConstructResponse] = inner.query(sparql)
    override def query(sparql: Select): Task[SparqlSelectResult]         = unlessRefused(sparql.sparql)(inner.query(sparql))
    override def query(sparql: Update): Task[Unit]                       = unlessRefused(sparql.sparql)(inner.query(sparql))
  }

  private def squeezed(sparql: String) = sparql.replaceAll("\\s+", " ")

  private def failingOn(sparql: String) =
    for {
      inner   <- ZIO.service[TriplestoreService]
      running <- Ref.make(false)
    } yield new LinksToErasedResourcesService(new FailingStore(inner, sparql), running)

  private def awaitReleased(s: LinksToErasedResourcesService): UIO[Unit] =
    s.running.get.repeat(Schedule.recurUntil[Boolean](!_) && Schedule.spaced(10.millis)).unit

  private val runSuite = suite("run")(
    test("removes a deleted link with all its versions and logs it") {
      for {
        _ <- TestTripleStore.setDatasetFromTriG(
               trig(
                 Seq(
                   resource("source"),
                   linkValue("v1", "source", "gone", deleted = false, attached = false),
                   linkValue("v2", "source", "gone", deleted = true),
                   previous("v2", "v1"),
                 ),
               ),
             )
        summary <- service(_.run(project))
        rest    <- tripleCount
        lines   <- ZTestLogger.logOutput.map(_.map(_.message()))
      } yield assertTrue(
        summary == LinksToErasedResourcesSummary(projects = 1, targets = 1, links = 1, targetsKept = 0),
        rest == 2,
        lines.exists(l =>
          l.contains("source=http://rdfh.ch/0001/source") && l.contains("linkValue=http://rdfh.ch/0001/v2") &&
            l.contains("target=http://rdfh.ch/0001/gone") && l.contains("versions=2"),
        ),
      )
    },
    test("removes a link of a deleted resource with its direct link") {
      for {
        _ <- TestTripleStore.setDatasetFromTriG(
               trig(
                 Seq(
                   resource("source", deleted = true),
                   linkValue("v1", "source", "gone", deleted = false),
                   directLink("source", "gone"),
                 ),
               ),
             )
        _    <- service(_.run(project))
        rest <- tripleCount
      } yield assertTrue(rest == 2)
    },
    test("keeps a link of a resource that is not deleted, removes a deleted one beside it, and warns") {
      for {
        _ <- TestTripleStore.setDatasetFromTriG(
               trig(
                 Seq(
                   resource("source"),
                   linkValue("old", "source", "gone", deleted = true),
                   linkValue("live", "source", "gone", deleted = false),
                   directLink("source", "gone"),
                 ),
               ),
             )
        summary <- service(_.run(project))
        rest    <- tripleCount
        warns   <- ZTestLogger.logOutput.map(_.filter(_.logLevel == LogLevel.Warning).map(_.message()))
      } yield assertTrue(
        summary == LinksToErasedResourcesSummary(projects = 1, targets = 1, links = 1, targetsKept = 1),
        rest == 9,
        warns.exists(_.contains("target=http://rdfh.ch/0001/gone")),
      )
    },
    test("removes the direct link of a deleted resource when the link value names another property") {
      for {
        _ <- TestTripleStore.setDatasetFromTriG(
               trig(
                 Seq(
                   resource("source", deleted = true),
                   linkValue("v1", "source", "gone", deleted = false, predicate = "kb:isSequenceOf"),
                   directLink("source", "gone"),
                 ),
               ),
             )
        _    <- service(_.run(project))
        rest <- tripleCount
      } yield assertTrue(rest == 2)
    },
    test("keeps the direct link that a current link value of another name describes") {
      for {
        _ <- TestTripleStore.setDatasetFromTriG(
               trig(
                 Seq(
                   resource("source"),
                   linkValue("old", "source", "gone", deleted = true),
                   linkValue("live", "source", "gone", deleted = false, predicate = "kb:isSequenceOf"),
                   directLink("source", "gone"),
                 ),
               ),
             )
        summary <- service(_.run(project))
        rest    <- tripleCount
      } yield assertTrue(summary.links == 1, summary.targetsKept == 1, rest == 9)
    },
    test("changes nothing when the target exists in any graph, deleted or not") {
      val data = trig(
        Seq(
          resource("source"),
          resource("deleted-target", deleted = true),
          linkValue("v1", "source", "deleted-target", deleted = true),
          linkValue("v2", "source", "target-elsewhere", deleted = true),
        ),
        inOtherGraph = Seq(resource("target-elsewhere")),
      )
      for {
        _       <- TestTripleStore.setDatasetFromTriG(data)
        before  <- stored
        summary <- service(_.run(project))
        after   <- stored
      } yield assertTrue(
        summary == LinksToErasedResourcesSummary(projects = 1, targets = 0, links = 0, targetsKept = 0),
        before == after,
      )
    },
    test("a second run finds nothing") {
      for {
        _ <- TestTripleStore.setDatasetFromTriG(
               trig(Seq(resource("source"), linkValue("v1", "source", "gone", deleted = true))),
             )
        first  <- service(_.run(project))
        second <- service(_.run(project))
      } yield assertTrue(
        first.links == 1,
        second == LinksToErasedResourcesSummary(projects = 1, targets = 0, links = 0, targetsKept = 0),
      )
    },
  )

  private def isNeededExactlyWhenRunRemoves(expected: Boolean)(triples: String*) =
    for {
      _       <- TestTripleStore.setDatasetFromTriG(trig(triples, inOtherGraph = Seq(resource("elsewhere"))))
      before  <- service(_.isNeeded(project))
      summary <- service(_.run(project))
      after   <- service(_.isNeeded(project))
    } yield assertTrue(before == expected, (summary.links > 0) == expected, !after)

  private val isNeededSuite = suite("isNeeded, before and after a run")(
    test("a deleted link to a missing resource") {
      isNeededExactlyWhenRunRemoves(true)(resource("source"), linkValue("v", "source", "gone", deleted = true))
    },
    test("a link of a deleted resource to a missing resource") {
      isNeededExactlyWhenRunRemoves(true)(
        resource("source", deleted = true),
        linkValue("v", "source", "gone", deleted = false),
      )
    },
    test("a removable link beside one that is kept") {
      isNeededExactlyWhenRunRemoves(true)(
        resource("source"),
        linkValue("old", "source", "gone", deleted = true),
        linkValue("live", "source", "gone", deleted = false),
      )
    },
    test("a link in use to a missing resource") {
      isNeededExactlyWhenRunRemoves(false)(resource("source"), linkValue("v", "source", "gone", deleted = false))
    },
    test("a deleted link that no resource holds") {
      isNeededExactlyWhenRunRemoves(false)(
        resource("source"),
        linkValue("v", "source", "gone", deleted = true, attached = false),
      )
    },
    test("a deleted link to a resource in another graph") {
      isNeededExactlyWhenRunRemoves(false)(resource("source"), linkValue("v", "source", "elsewhere", deleted = true))
    },
  )

  private val failureSuite = suite("failures")(
    test("a failed target does not stop the next one, keeps the counts, and fails the run") {
      for {
        _ <- TestTripleStore.setDatasetFromTriG(
               trig(
                 Seq(
                   resource("source"),
                   linkValue("v1", "source", "a-gone", deleted = true),
                   linkValue("v2", "source", "b-gone", deleted = true),
                   linkValue("v3", "source", "c-gone", deleted = true),
                 ),
               ),
             )
        s       <- failingOn("b-gone")
        summary <- s.runAll(Seq(project))
        rest    <- tripleCount
        lines   <- ZTestLogger.logOutput
        errors   = lines.filter(_.logLevel == LogLevel.Error).map(_.message())
        again   <- service(_.run(project))
      } yield assertTrue(
        summary == LinksToErasedResourcesSummary(1, projectsFailed = 1, targets = 3, targetsFailed = 1, links = 2),
        rest == 8,
        errors.exists(l => l.contains("http://rdfh.ch/0001/b-gone") && l.contains("RuntimeException")),
        errors.exists(l => l.contains("of all projects finished") && l.contains("targetsFailed=1 links=2")),
        !errors.exists(_.contains("secret triplestore detail")),
        again == LinksToErasedResourcesSummary(projects = 1, targets = 1, links = 1),
      )
    },
    test("a failed project does not stop the next one") {
      for {
        _ <- TestTripleStore.setDatasetFromTriG(
               trig(
                 Seq.empty,
                 inOtherGraph = Seq(resource("source"), linkValue("v1", "source", "gone", deleted = true)),
               ),
             )
        s       <- failingOn(s"SELECT DISTINCT ?target WHERE { GRAPH <$graph>")
        summary <- s.runAll(Seq(project, other))
        lines   <- ZTestLogger.logOutput.map(_.filter(_.message().contains("of all projects finished")))
      } yield assertTrue(
        summary == LinksToErasedResourcesSummary(projects = 2, projectsFailed = 1, targets = 1, links = 1),
        lines.map(_.logLevel) == Chunk(LogLevel.Error),
      )
    },
  )

  private val startSuite = suite("start")(
    test("conflicts while a run is active, and starts again after it ended") {
      for {
        s      <- ZIO.service[LinksToErasedResourcesService]
        _      <- s.running.set(true)
        second <- s.start(Seq(project)).either
        _      <- s.running.set(false)
        third  <- s.start(Seq(project)).either
        _      <- awaitReleased(s)
        fourth <- s.start(Seq(project)).either
        _      <- awaitReleased(s)
      } yield assertTrue(second.left.exists(_.isInstanceOf[ConflictException]), third.isRight, fourth.isRight)
    },
  ) @@ TestAspect.withLiveClock @@ TestAspect.timeout(30.seconds)

  override def spec: Spec[TestEnvironment & Scope, Any] =
    suite("LinksToErasedResourcesService")(runSuite, isNeededSuite, failureSuite, startSuite)
      .provide(LinksToErasedResourcesService.layer, TriplestoreServiceInMemory.emptyLayer, TestStringFormatter.layer) @@
      TestAspect.sequential
}
