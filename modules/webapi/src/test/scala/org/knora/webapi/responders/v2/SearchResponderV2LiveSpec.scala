/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import org.junit.runner.RunWith
import zio.*
import zio.nio.file.Path as NioPath
import zio.stream.ZStream
import zio.telemetry.opentelemetry.tracing.Tracing
import zio.test.*

import dsp.errors.GravsearchException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.GoldenTest
import org.knora.webapi.SchemaRendering
import org.knora.webapi.TestDataFactory
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.store.triplestoremessages.SparqlConstructResponse
import org.knora.webapi.messages.util.ConstructResponseUtilV2
import org.knora.webapi.messages.util.rdf.QuadFormat
import org.knora.webapi.messages.util.rdf.SparqlSelectResult
import org.knora.webapi.messages.util.search.QueryTraverser
import org.knora.webapi.messages.util.search.gravsearch.prequery.InferenceOptimizationService
import org.knora.webapi.messages.util.search.gravsearch.transformers.ConstructTransformer
import org.knora.webapi.messages.util.search.gravsearch.transformers.OntologyInferencer
import org.knora.webapi.messages.util.search.gravsearch.types.GravsearchTypeInspectionRunner
import org.knora.webapi.messages.util.search.gravsearch.types.InferringGravsearchTypeInspector
import org.knora.webapi.messages.util.standoff.StandoffTagUtilV2Live
import org.knora.webapi.responders.IriService
import org.knora.webapi.responders.admin.ListsResponder
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.service.KnoraProjectRepoLive
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.repo.service.PredicateObjectMapper
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.infrastructure.OtelSetup
import org.knora.webapi.slice.ontology.api.ApiEntityService
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheLive
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoLive
import org.knora.webapi.slice.ontology.smartiri.SmartIriEntityInfoService
import org.knora.webapi.slice.ontology.smartiri.StandoffEntityInfoServiceLive
import org.knora.webapi.slice.search.DataGraphs
import org.knora.webapi.slice.search.FulltextBreadthGuard
import org.knora.webapi.slice.search.ports.ProjectDataGraphs
import org.knora.webapi.slice.search.ports.ProjectDataGraphsInMemory
import org.knora.webapi.slice.standoff.service.StandoffMappingServiceFake
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Construct
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.RawSparqlRequest
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.RawSparqlResponse
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory
import org.knora.webapi.store.triplestore.domain.TriplestoreStatus
import org.knora.webapi.store.triplestore.errors.SparqlPassthroughException

@RunWith(classOf[DspZTestJUnitRunner])
class SearchResponderV2LiveSpec extends ZIOSpecDefault with GoldenTest {

  private val known     = ProjectIri.unsafeFrom("http://rdfh.ch/projects/0001")
  private val unknown   = ProjectIri.unsafeFrom("http://rdfh.ch/projects/9999")
  private val dataGraph = InternalIri("http://www.knora.org/data/0001/anything")

  private val failingPort = new ProjectDataGraphs {
    override def dataGraphOf(project: ProjectIri): Task[Option[InternalIri]] =
      ZIO.fail(new RuntimeException("triplestore down"))
  }

  private val rootUser = TestDataFactory.User.rootUser

  private val incunabula    = ProjectIri.unsafeFrom("http://rdfh.ch/projects/0803")
  private val projectGraphs = ProjectDataGraphsInMemory(
    Map(known -> dataGraph, incunabula -> InternalIri("http://www.knora.org/data/0803/incunabula")),
  )

  // An anything:Thing lies in the anything data graph, so limiting it to incunabula leaves the empty scope. Two words
  // make the matchFulltext lookup one the breadth guard probes.
  private def thingsMatching(term: String): String =
    s"""PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
       |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
       |CONSTRUCT {
       |  ?thing knora-api:isMainResource true .
       |} WHERE {
       |  ?thing a anything:Thing .
       |  FILTER knora-api:matchFulltext(?thing, "$term")
       |}""".stripMargin

  /**
   * Records every call into `calls`, and the SPARQL of every query into `sparql`, and fails it, so a query that reaches
   * the store fails its test.
   */
  private final class RefusingStore(calls: Ref[List[String]], sparql: Ref[List[String]]) extends TriplestoreService {
    private def refuse[A](call: String): Task[A] =
      calls.update(_ :+ call) *> ZIO.fail(new IllegalStateException(s"an empty scope must not run $call"))

    override def rawQuery(request: RawSparqlRequest): IO[SparqlPassthroughException, RawSparqlResponse] =
      calls.update(_ :+ "rawQuery") *> ZIO.die(new IllegalStateException("an empty scope must not run rawQuery"))
    override def uploadNQuads(stream: ZStream[Any, Throwable, Byte]): Task[Unit] = refuse("uploadNQuads")
    override def query(q: Ask): Task[Boolean]                                    = refuse("ask")
    override def query(q: Construct): Task[SparqlConstructResponse]              =
      sparql.update(_ :+ q.sparql) *> refuse("construct")
    override def queryRdf(q: Construct): Task[String]                                             = refuse("queryRdf")
    override def query(q: Select): Task[SparqlSelectResult]                                       = sparql.update(_ :+ q.sparql) *> refuse("select")
    override def query(q: Update): Task[Unit]                                                     = refuse("update")
    override def queryToFile(s: Construct, g: InternalIri, o: NioPath, f: QuadFormat): Task[Unit] = refuse("toFile")
    override def downloadGraph(g: InternalIri, out: NioPath, f: QuadFormat): Task[Unit]           = refuse("downloadGraph")
    override def resetTripleStoreContent(r: List[RdfDataObject], prepend: Boolean): Task[Unit]    = refuse("reset")
    override def dropDataGraphByGraph(): Task[Unit]                                               = refuse("dropDataGraphByGraph")
    override def insertDataIntoTriplestore(r: List[RdfDataObject], prepend: Boolean): Task[Unit]  = refuse("insert")
    override def checkTriplestore(): Task[TriplestoreStatus]                                      = refuse("checkTriplestore")
    override def probeConnection(): Task[Unit]                                                    = refuse("probeConnection")
    override def replaceGraph(g: InternalIri, turtle: String): Task[Unit]                         = refuse("replaceGraph")
    override def dropGraph(graphName: String): Task[Unit]                                         = refuse("dropGraph")
    override def compact(): Task[Boolean]                                                         = refuse("compact")
  }

  private type Deps = AppConfig & ConstructResponseUtilV2 & SmartIriEntityInfoService & QueryTraverser &
    OntologyInferencer & GravsearchTypeInspectionRunner & InferenceOptimizationService & StringFormatter &
    DefinitionIriConverter & IriConverter & ConstructTransformer & OntologyRepo & Tracing

  /**
   * The live responder over the anything and incunabula ontologies, whose own triplestore refuses and records every
   * call and whose breadth probe records its call and completes the returned promise; both record their SPARQL into
   * `sparql`. The ontology cache it generates the prequery from was loaded beforehand.
   */
  private def refusingResponder(
    calls: Ref[List[String]],
    sparql: Option[Ref[List[String]]] = None,
  ): ZIO[Deps & Scope, Throwable, (SearchResponderV2Live, Promise[Nothing, Unit])] =
    for {
      probed  <- Promise.make[Nothing, Unit]
      queries <- ZIO.fromOption(sparql).orElse(Ref.make(List.empty[String]))
      guard   <- FulltextBreadthGuard.make(
                 cap = 0,
                 cacheCapacity = 10,
                 cacheTtl = 1.minute,
                 maxConcurrent = 1,
                 verdictWait = 1.second,
                 failureTtl = 1.minute,
               )(key =>
                 calls.update(_ :+ "probe") *> queries.update(_ :+ key.probeSparql.sparql) *> probed.succeed(()).as(0L),
               )
      responder <- ZIO
                     .service[SearchResponderV2Live]
                     .provideSomeLayer[Deps](
                       ZLayer.makeSome[Deps, SearchResponderV2Live](
                         ZLayer.succeed[TriplestoreService](RefusingStore(calls, queries)),
                         ZLayer.succeed(guard),
                         ZLayer.succeed[ProjectDataGraphs](projectGraphs),
                         SearchResponderV2Live.layer,
                       ),
                     )
    } yield (responder, probed)

  private val ontologies = List(
    RdfDataObject("test_data/project_ontologies/anything-onto.ttl", "http://www.knora.org/ontology/0001/anything"),
    RdfDataObject("test_data/project_ontologies/incunabula-onto.ttl", "http://www.knora.org/ontology/0803/incunabula"),
  )

  private val emptyScopeSuite = suite("SearchResponderV2Live with an empty Lucene scope")(
    test("answers the count 0 without a triplestore query or a breadth probe") {
      for {
        calls     <- Ref.make(List.empty[String])
        responder <- refusingResponder(calls).map(_._1)
        count     <- responder.gravsearchCountV2(thingsMatching("Basel Bern"), rootUser, Some(incunabula))
        made      <- calls.get
      } yield assertTrue(count == ResourceCountV2(0), made.isEmpty)
    },
    test("answers a page without resources without a triplestore query or a breadth probe") {
      for {
        calls     <- Ref.make(List.empty[String])
        responder <- refusingResponder(calls).map(_._1)
        page      <- responder.gravsearchV2(
                  thingsMatching("Basel Bern"),
                  SchemaRendering.default,
                  rootUser,
                  Some(incunabula),
                )
        made <- calls.get
      } yield assertTrue(page.resources.isEmpty, !page.mayHaveMoreResults, made.isEmpty)
    },
    test("runs the prequery and the breadth probe when the scope is not empty") {
      for {
        calls              <- Ref.make(List.empty[String])
        built              <- refusingResponder(calls)
        (responder, probed) = built
        count              <- responder.gravsearchCountV2(thingsMatching("Basel Bern"), rootUser, Some(known)).exit
        ranProbe           <- probed.await.timeout(10.seconds)
        made               <- calls.get
      } yield assertTrue(count.isFailure, made.contains("select"), ranProbe.isDefined)
    } @@ TestAspect.withLiveClock,
    test("still rejects a matchFulltext term shorter than the minimum length") {
      for {
        calls     <- Ref.make(List.empty[String])
        responder <- refusingResponder(calls).map(_._1)
        count     <- responder.gravsearchCountV2(thingsMatching("B"), rootUser, Some(incunabula)).exit
        page      <-
          responder.gravsearchV2(thingsMatching("B"), SchemaRendering.default, rootUser, Some(incunabula)).exit
        made <- calls.get
      } yield assertTrue(
        count.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[GravsearchException]),
        page.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[GravsearchException]),
        made.isEmpty,
      )
    },
  ) @@ TestAspect.beforeAll(
    ZIO.serviceWithZIO[TriplestoreService](_.resetTripleStoreContent(ontologies)) *>
      ZIO.serviceWithZIO[OntologyCache](_.refreshCache()),
  ) @@ TestAspect.sequential

  private given StringFormatter = TestStringFormatter.instance

  private val incunabulaGraph = InternalIri("http://www.knora.org/data/0803/incunabula")
  private val incunabulaBook  =
    ResourceClassIri.unsafeFrom("http://0.0.0.0:3333/ontology/0803/incunabula/v2#book".toSmartIri)
  private val builtInResource =
    ResourceClassIri.unsafeFrom("http://api.knora.org/ontology/knora-api/v2#Resource".toSmartIri)
  private val unknownClass =
    ResourceClassIri.unsafeFrom("http://0.0.0.0:3333/ontology/0803/incunabula/v2#NoSuchClass".toSmartIri)

  // Records the data graphs the search ran with; restrictions that match nothing must not run it at all.
  private def withSearchScope(
    limitToProject: Option[ProjectIri],
    limitToResourceClass: Option[ResourceClassIri],
    port: ProjectDataGraphs = projectGraphs,
  ): ZIO[OntologyRepo, Throwable, (String, List[Option[DataGraphs]])] =
    for {
      ontologyRepo <- ZIO.service[OntologyRepo]
      runs         <- Ref.make(List.empty[Option[DataGraphs]])
      result       <- SearchResponderV2Live.withSearchScope(
                  ontologyRepo,
                  port,
                  limitToProject,
                  limitToResourceClass,
                  ifNothing = "empty",
                )(graphs => runs.update(_ :+ graphs).as("searched"))
      ran <- runs.get
    } yield (result, ran)

  private val withSearchScopeSuite = suite("SearchResponderV2Live.withSearchScope")(
    test("runs the search with a known project's data graph") {
      for {
        (result, ran) <- withSearchScope(Some(known), None)
      } yield assertTrue(result == "searched", ran == List(Some(DataGraphs(dataGraph))))
    },
    test("answers an unknown project with the empty result, without running the search") {
      for {
        (result, ran) <- withSearchScope(Some(unknown), None)
      } yield assertTrue(result == "empty", ran.isEmpty)
    },
    test("fails when the lookup fails, instead of falling back to an unscoped search") {
      for {
        project <- withSearchScope(Some(known), None, failingPort).exit
        cls     <- withSearchScope(None, Some(incunabulaBook), failingPort).exit
      } yield assertTrue(project.isFailure, cls.isFailure)
    },
    test("runs the search unscoped without a restriction, without asking the port") {
      for {
        (result, ran) <- withSearchScope(None, None, failingPort)
      } yield assertTrue(result == "searched", ran == List(None))
    },
    test("scopes the search to the data graph of a project class's project") {
      for {
        (result, ran) <- withSearchScope(None, Some(incunabulaBook))
      } yield assertTrue(result == "searched", ran == List(Some(DataGraphs(incunabulaGraph))))
    },
    test("scopes the search to the project's data graph when the class is of the same project") {
      for {
        (result, ran) <- withSearchScope(Some(incunabula), Some(incunabulaBook))
      } yield assertTrue(result == "searched", ran == List(Some(DataGraphs(incunabulaGraph))))
    },
    test("leaves the search unscoped for a class of a built-in ontology") {
      for {
        (result, ran) <- withSearchScope(None, Some(builtInResource))
      } yield assertTrue(result == "searched", ran == List(None))
    },
    test("leaves the search unscoped for an IRI that is not a class of an ontology of this server") {
      val iris = List(
        "http://xmlns.com/foaf/0.1/Person",
        "http://0.0.0.0:3333/ontology/0803/incunabula/v2",
        "http://rdfh.ch/0803/c5058f3a",
      )
      ZIO
        .foreach(iris)(iri => withSearchScope(None, Some(ResourceClassIri.unsafeFrom(iri))))
        .map(results => assertTrue(results.forall(_ == ("searched", List(None)))))
    },
    test("leaves the search unscoped for a class the ontology cache does not know") {
      for {
        (result, ran) <- withSearchScope(None, Some(unknownClass))
      } yield assertTrue(result == "searched", ran == List(None))
    },
    test("scopes the search to the project only for a class of a built-in ontology") {
      for {
        (result, ran) <- withSearchScope(Some(known), Some(builtInResource))
      } yield assertTrue(result == "searched", ran == List(Some(DataGraphs(dataGraph))))
    },
    test("answers the empty result for a class of another project, without running the search") {
      for {
        (result, ran) <- withSearchScope(Some(known), Some(incunabulaBook))
      } yield assertTrue(result == "empty", ran.isEmpty)
    },
  ) @@ TestAspect.beforeAll(
    ZIO.serviceWithZIO[TriplestoreService](_.resetTripleStoreContent(ontologies)) *>
      ZIO.serviceWithZIO[OntologyCache](_.refreshCache()),
  )

  private val classScopeSuite = suite("SearchResponderV2Live /v2/search and /v2/searchbylabel with a class limit")(
    test("scope the full-text queries and their breadth probe to the graph of the class's project") {
      for {
        calls              <- Ref.make(List.empty[String])
        sparql             <- Ref.make(List.empty[String])
        built              <- refusingResponder(calls, Some(sparql))
        (responder, probed) = built
        count              <- responder.fulltextSearchCountV2("Basel Bern", None, Some(incunabulaBook), None).exit
        ranProbe           <- probed.await.timeout(10.seconds)
        page               <- responder
                  .fulltextSearchV2(
                    "Basel Bern",
                    0,
                    None,
                    Some(incunabulaBook),
                    None,
                    returnFiles = false,
                    SchemaRendering.default,
                    rootUser,
                  )
                  .exit
        sent <- sparql.get
      } yield assertTrue(
        count.isFailure,
        page.isFailure,
        ranProbe.isDefined,
        sent.distinct.size == 3,
      ) && assertGolden(sent.distinct.sorted.mkString("\n# ---\n"), "classScopedFulltextQueries")
    } @@ TestAspect.withLiveClock,
    test("scope the label lookup to the graph of the class's project") {
      for {
        calls     <- Ref.make(List.empty[String])
        sparql    <- Ref.make(List.empty[String])
        responder <- refusingResponder(calls, Some(sparql)).map(_._1)
        count     <- responder.searchResourcesByLabelCountV2("Narrenschiff", None, Some(incunabulaBook)).exit
        page      <- responder
                  .searchResourcesByLabelV2("Narrenschiff", 0, None, Some(incunabulaBook), ApiV2Complex, rootUser)
                  .exit
        sent <- sparql.get
      } yield assertTrue(
        count.isFailure,
        page.isFailure,
        sent.size == 2,
      ) && assertGolden(sent.mkString("\n# ---\n"), "classScopedLabelQueries")
    },
    test("answer 0 for a class of another project than limitToProject, without a query or a breadth probe") {
      for {
        calls     <- Ref.make(List.empty[String])
        responder <- refusingResponder(calls).map(_._1)
        count     <- responder.fulltextSearchCountV2("Basel Bern", Some(known), Some(incunabulaBook), None)
        page      <- responder.fulltextSearchV2(
                  "Basel Bern",
                  0,
                  Some(known),
                  Some(incunabulaBook),
                  None,
                  returnFiles = false,
                  SchemaRendering.default,
                  rootUser,
                )
        labelCount <- responder.searchResourcesByLabelCountV2("Narrenschiff", Some(known), Some(incunabulaBook))
        labelPage  <-
          responder
            .searchResourcesByLabelV2("Narrenschiff", 0, Some(known), Some(incunabulaBook), ApiV2Complex, rootUser)
        made <- calls.get
      } yield assertTrue(
        count == ResourceCountV2(0),
        page.resources.isEmpty,
        labelCount == ResourceCountV2(0),
        labelPage.resources.isEmpty,
        made.isEmpty,
      )
    },
  ) @@ TestAspect.beforeAll(
    ZIO.serviceWithZIO[TriplestoreService](_.resetTripleStoreContent(ontologies)) *>
      ZIO.serviceWithZIO[OntologyCache](_.refreshCache()),
  ) @@ TestAspect.sequential

  val spec = suite("SearchResponderV2Live")(
    emptyScopeSuite,
    withSearchScopeSuite,
    classScopeSuite,
  ).provideSomeShared[Scope](
    AppConfig.layer,
    CacheManager.layer,
    ConstructResponseUtilV2.layer,
    ConstructTransformer.layer,
    GravsearchTypeInspectionRunner.layer,
    InferenceOptimizationService.layer,
    InferringGravsearchTypeInspector.layer,
    IriConverter.layer,
    IriService.layer,
    KnoraProjectRepoLive.layer,
    KnoraProjectService.layer,
    LicenseRepo.layer,
    ListsResponder.layer,
    OntologyCacheLive.layer,
    OntologyInferencer.layer,
    OntologyRepoLive.layer,
    OtelSetup.layer,
    PredicateObjectMapper.layer,
    ProjectService.layer,
    QueryTraverser.layer,
    StandoffEntityInfoServiceLive.layer,
    ApiEntityService.layer,
    OntologyCacheHelpers.layer,
    TestDefinitionIris.converterLayer,
    TestDefinitionIris.smartIriViewLayer,
    StandoffMappingServiceFake.layer,
    StandoffTagUtilV2Live.layer,
    TestStringFormatter.layer,
    TriplestoreServiceInMemory.emptyLayer,
  ) @@ TestAspect.sequential // the suites reload the shared triplestore and ontology cache before they run
}
