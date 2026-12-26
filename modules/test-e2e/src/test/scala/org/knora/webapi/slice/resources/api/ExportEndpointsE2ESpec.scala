/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.api

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.GoldenTest
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.api.v3.`export`.ExportRequest
import org.knora.webapi.testservices.ResponseOps.*
import org.knora.webapi.testservices.TestExportApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class ExportEndpointsE2ESpec extends E2EZSpec with GoldenTest {
  override def rdfDataObjects: List[RdfDataObject] = incunabulaRdfOntologyAndData
  // override val rewriteAll: Boolean                 = true

  val request =
    ExportRequest(
      "http://0.0.0.0:3333/ontology/0803/incunabula/v2#book", // this IRI should be converted to an internal schema
      List(
        "http://0.0.0.0:3333/ontology/0803/incunabula/v2#title",
        "http://0.0.0.0:3333/ontology/0803/incunabula/v2#publisher",
        "http://www.knora.org/ontology/0803/incunabula#hasAuthor", // this IRI schema shouldn't pose a problem to the handler
      ),
    )

  val e2eSpec = suite("ExportEndpointsE2ESpec")(
    suite("postExportResources should export CSV resources")(
      test("simply") {
        TestExportApiClient
          .postExportResources(request, anythingAdminUser)
          .flatMap(_.assert200)
          .map(assertGolden(_, ""))
      },
      test("with resource IRI included") {
        TestExportApiClient
          .postExportResources(request.copy(includeIris = true), anythingAdminUser)
          .flatMap(_.assert200)
          .map(assertGolden(_, "withResourceIri"))
      },
      test("with ARK URLs included") {
        TestExportApiClient
          .postExportResources(request.copy(includeArkUrls = true), anythingAdminUser)
          .flatMap(_.assert200)
          .map(assertGolden(_, "withArkUrls"))
      },
      test("streams the response chunked (no buffered Content-Length)") {
        // Proves the endpoint streams rather than buffers: a chunked response carries no Content-Length, whereas
        // the pre-streaming buffered body set one. This is the only assertion that exercises REQ-1.1 on the wire.
        TestExportApiClient
          .postExportResources(request, anythingAdminUser)
          .map { response =>
            val transferEncoding = response.header("Transfer-Encoding")
            val contentLength    = response.header("Content-Length")
            assertTrue(transferEncoding.exists(_.toLowerCase.contains("chunked")) || contentLength.isEmpty)
          }
      },
      test("with resourceIris, only those resources") {
        TestExportApiClient
          .postExportResources(
            request.copy(resourceIris = Some(List("http://rdfh.ch/0803/c5058f3a"))),
            anythingAdminUser,
          )
          .flatMap(_.assert200)
          .map(csv => assertTrue(csv.trim.split("\r\n").length == 2)) // header + one book
      },
    ),
    suite("postExportResources should reject resourceIris with 400")(
      test("when one is not a resource of the class") {
        TestExportApiClient
          .postExportResources(
            request.copy(resourceIris = Some(List("http://rdfh.ch/0803/c5058f3a", "http://rdfh.ch/0803/4f11adaf"))),
            anythingAdminUser,
          )
          .flatMap(_.assert400V3)
          .map(err =>
            assertTrue(
              err.message == "These resources are not resources of class " +
                "http://0.0.0.0:3333/ontology/0803/incunabula/v2#book: http://rdfh.ch/0803/4f11adaf",
            ),
          )
      },
      test("when there are more than the maximum") {
        val tooMany = List.tabulate(ExportRequest.MaxResourceIris + 1)(i => s"http://rdfh.ch/0803/r$i")
        TestExportApiClient
          .postExportResources(request.copy(resourceIris = Some(tooMany)), anythingAdminUser)
          .flatMap(_.assert400V3)
          .map(err => assertTrue(err.message.contains(s"At most ${ExportRequest.MaxResourceIris}")))
      },
    ),
    suite("postExportResources should reject with 400")(
      check400("a resource class without a project", "No project shortcode in IRI")(
        _.copy(resourceClass = "http://schema.org/Thing"),
      ),
      check400("an ontology as the resource class", notAnEntity(incunabula))(_.copy(resourceClass = incunabula)),
      check400("a resource as the resource class", "Couldn't parse IRI: http://rdfh.ch/0803/c5058f3a")(
        _.copy(resourceClass = "http://rdfh.ch/0803/c5058f3a"),
      ),
      check400("an external property", notAnEntity("http://schema.org/name"))(
        _.copy(selectedProperties = List("http://schema.org/name")),
      ),
      check400("an ontology as a property", notAnEntity(incunabula))(_.copy(selectedProperties = List(incunabula))),
    ),
  )

  private def incunabula = "http://0.0.0.0:3333/ontology/0803/incunabula/v2"

  private def notAnEntity(iri: String) = s"<$iri> is not the IRI of a class or property of dsp-api"

  private def check400(label: String, message: String)(change: ExportRequest => ExportRequest) =
    test(label) {
      TestExportApiClient
        .postExportResources(change(request), anythingAdminUser)
        .flatMap(_.assert400V3)
        .map(err => assertTrue(err.message == message))
    }
}
