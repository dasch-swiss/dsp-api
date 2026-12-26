/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.search

import org.junit.runner.RunWith
import sttp.client4.SttpClientException
import sttp.client4.UriContext
import sttp.client4.basicRequest
import zio.*
import zio.test.*

import java.net.http.HttpConnectTimeoutException

import dsp.errors.BadRequestException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.IRI
import org.knora.webapi.SchemaRendering
import org.knora.webapi.messages.util.KnoraSystemInstances
import org.knora.webapi.messages.v2.responder.resourcemessages.ReadResourcesSequenceV2
import org.knora.webapi.responders.v2.ResourceCountV2
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.api.v2.ProbeSearchResponder
import org.knora.webapi.slice.api.v2.ServingProbe
import org.knora.webapi.slice.api.v2.ServingProbe.options
import org.knora.webapi.slice.api.v2.ServingProbe.servingTests
import org.knora.webapi.slice.api.v2.StoredXmlServing
import org.knora.webapi.slice.api.v2.search.SearchEndpointsInputs.InputIri
import org.knora.webapi.slice.api.v2.search.SearchEndpointsInputs.Offset
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris
import org.knora.webapi.slice.search.SearchTimeoutException
import org.knora.webapi.store.triplestore.errors.TriplestoreTimeoutException

@RunWith(classOf[DspZTestJUnitRunner])
class SearchRestServiceSpec extends ZIOSpecDefault {

  // Both Gravsearch entry points fail with `error`; the renderer and IRI converter are never reached.
  private def failingRestService(error: Throwable) = {
    val probe     = ServingProbe()
    val responder = new ProbeSearchResponder(probe) {
      override def gravsearchV2(
        query: IRI,
        rendering: SchemaRendering,
        user: User,
        limitToProject: Option[ProjectIri],
      ): Task[ReadResourcesSequenceV2] = ZIO.fail(error)
      override def gravsearchCountV2(
        query: IRI,
        user: User,
        limitToProject: Option[ProjectIri],
      ): Task[ResourceCountV2] = ZIO.fail(error)
    }
    SearchRestService(responder, null, null, StoredXmlServing.forTest(false))
  }

  private def restService(probe: ServingProbe, serving: StoredXmlServing) =
    SearchRestService(probe.searchResponder, probe.renderer, null, serving)

  private def limitsOfFulltextSearch(resourceClass: Option[String], standoffClass: Option[String]) = {
    val probe = ServingProbe()
    for {
      limits   <- Ref.make(Option.empty[(Option[ClassRef], Option[ClassIri])])
      responder = new ProbeSearchResponder(probe) {
                    override def fulltextSearchV2(
                      searchValue: IRI,
                      offset: Int,
                      limitToProject: Option[ProjectIri],
                      limitToResourceClass: Option[ClassRef],
                      limitToStandoffClass: Option[ClassIri],
                      returnFiles: Boolean,
                      schemaAndOptions: SchemaRendering,
                      requestingUser: User,
                    ): Task[ReadResourcesSequenceV2] =
                      limits.set(Some((limitToResourceClass, limitToStandoffClass))) *> probe.read(schemaAndOptions)
                  }
      service = SearchRestService(
                  responder,
                  probe.renderer,
                  TestDefinitionIris.requestIris,
                  StoredXmlServing.forTest(false),
                )
      _ <- service.fullTextSearch(user)(
             "text",
             opts,
             Offset.default,
             None,
             resourceClass.map(InputIri.unsafeFrom),
             standoffClass.map(InputIri.unsafeFrom),
             false,
           )
      result <- limits.get
    } yield result
  }

  private val classLimits = suite("the class limits of a fulltext search")(
    test("a resource class may be an external class") {
      for {
        limits <- limitsOfFulltextSearch(Some("http://xmlns.com/foaf/0.1/Person"), None)
      } yield assertTrue(limits.contains((Some(ExternalIri.unsafeFrom("http://xmlns.com/foaf/0.1/Person")), None)))
    },
    test("a class of dsp-api is accepted in the schema of the API and in the internal one") {
      val thing = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing")
      for {
        limits <- ZIO.foreach(
                    List(
                      thing.value,
                      "http://0.0.0.0:3333/ontology/0001/anything/v2#Thing",
                      "http://0.0.0.0:3333/ontology/0001/anything/simple/v2#Thing",
                    ),
                  )(iri => limitsOfFulltextSearch(Some(iri), None))
      } yield assertTrue(limits.forall(_.contains((Some(thing), None))))
    },
    test("an ontology or a resource is not a resource class") {
      for {
        exits <- ZIO.foreach(List("http://0.0.0.0:3333/ontology/0001/anything/v2", "http://rdfh.ch/0001/a-thing"))(
                   iri => limitsOfFulltextSearch(Some(iri), None).exit,
                 )
      } yield assertTrue(exits.forall(_.causeOption.flatMap(_.failureOption).exists {
        case _: BadRequestException => true
        case _                      => false
      }))
    },
    test("a standoff class is accepted in the complex schema only") {
      val complex  = "http://api.knora.org/ontology/standoff/v2#StandoffParagraphTag"
      val internal = "http://www.knora.org/ontology/standoff#StandoffParagraphTag"
      for {
        limits <- limitsOfFulltextSearch(None, Some(complex))
        exit   <- limitsOfFulltextSearch(None, Some(internal)).exit
      } yield assertTrue(
        limits.contains((None, Some(ClassIri.unsafeFrom(internal)))),
        exit == Exit.fail(BadRequestException(s"Invalid standoff class IRI: $internal")),
      )
    },
  )

  private val user     = KnoraSystemInstances.Users.AnonymousUser
  private val query    = "CONSTRUCT { ?s ?p ?o } WHERE { ?s ?p ?o }"
  private val opts     = options
  private val resource = InputIri.unsafeFrom("http://rdfh.ch/0001/a-thing")

  private val timeout = TriplestoreTimeoutException("Triplestore timed out.")

  override def spec: Spec[TestEnvironment, Any] = suite("SearchRestService")(
    test("a triplestore timeout from a Gravsearch page query becomes a 503-mapped SearchTimeoutException") {
      for {
        exit <- failingRestService(timeout).gravsearch(user)(query, opts, None).exit
      } yield assertTrue(exit == Exit.fail(SearchTimeoutException(SearchTimeoutException.gravsearchMessage)))
    },
    test("a triplestore timeout from a Gravsearch count query becomes a 503-mapped SearchTimeoutException") {
      for {
        exit <- failingRestService(timeout).gravsearchCount(user)(query, opts, None).exit
      } yield assertTrue(exit == Exit.fail(SearchTimeoutException(SearchTimeoutException.gravsearchMessage)))
    },
    test("a connect timeout from a Gravsearch query keeps the store-layer exception, answered as a lost connection") {
      val request        = basicRequest.get(uri"http://localhost:3030/dsp-repo/query")
      val connectTimeout = TriplestoreTimeoutException(
        "The triplestore took too long",
        new SttpClientException.TimeoutException(request, new HttpConnectTimeoutException("connect timed out")),
      )
      for {
        page  <- failingRestService(connectTimeout).gravsearch(user)(query, opts, None).exit
        count <- failingRestService(connectTimeout).gravsearchCount(user)(query, opts, None).exit
      } yield assertTrue(page == Exit.fail(connectTimeout), count == Exit.fail(connectTimeout))
    },
    test("any other Gravsearch failure passes through unchanged") {
      val badRequest = BadRequestException("Invalid Lucene query.")
      for {
        page  <- failingRestService(badRequest).gravsearch(user)(query, opts, None).exit
        count <- failingRestService(badRequest).gravsearchCount(user)(query, opts, None).exit
      } yield assertTrue(page == Exit.fail(badRequest), count == Exit.fail(badRequest))
    },
    classLimits,
    suite("stored XML serving")(
      servingTests("gravsearch")((p, s) => restService(p, s).gravsearch(user)(query, opts, None)),
      servingTests("fullTextSearch")((p, s) =>
        restService(p, s).fullTextSearch(user)("text", opts, Offset.default, None, None, None, false),
      ),
      servingTests("searchIncomingLinks")((p, s) =>
        restService(p, s).searchIncomingLinks(user)(resource, Offset.default, opts, None),
      ),
      servingTests("getSearchStillImageRepresentations")((p, s) =>
        restService(p, s).getSearchStillImageRepresentations(user)(resource, Offset.default, opts, None),
      ),
      servingTests("searchIncomingRegions")((p, s) =>
        restService(p, s).searchIncomingRegions(user)(resource, Offset.default, opts, None),
      ),
    ),
  )
}
