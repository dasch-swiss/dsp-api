/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.v2.responder.valuemessages

import org.junit.runner.RunWith
import zio.Task
import zio.ZIO
import zio.ZLayer
import zio.test.Assertion.failsWithA
import zio.test.Spec
import zio.test.ZIOSpecDefault
import zio.test.assert
import zio.test.assertTrue

import dsp.errors.NotFoundException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.util.rdf.JsonLDUtil
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.AssetId
import org.knora.webapi.slice.common.jena.ModelOps
import org.knora.webapi.slice.common.jena.ModelOps.*
import org.knora.webapi.slice.standoff.service.StandoffMappingServiceFake
import org.knora.webapi.store.iiif.api.FileMetadataSipiResponse
import org.knora.webapi.store.iiif.api.SipiService

@RunWith(classOf[DspZTestJUnitRunner])
class ValueContentV2Spec extends ZIOSpecDefault {

  private val assetId = AssetId.unsafeFrom("4sAf4AmPeeg-ZjDn3Tot1Zt")

  private val jsonLdObj = JsonLDUtil
    .parseJsonLD(s"{\"http://api.knora.org/ontology/knora-api/v2#fileValueHasFilename\" : \"$assetId.txt\"}")
    .body

  private val expected =
    FileMetadataSipiResponse("name.txt", Some("origName"), None, "text/plain", None, None, None, None, None)
  private val shortcode0001 = KnoraProject.Shortcode.unsafeFrom("0001")

  private val invalidCombination =
    "Invalid combination of knora-api:valueHasString, knora-api:textValueAsXml, and/or knora-api:textValueHasMapping"

  private def textValueFrom(valueAsString: Option[String]) = ZIO.scoped {
    val property = valueAsString.fold("")(s => s"knora-api:valueAsString \"$s\" ;")
    val turtle   =
      s"""@prefix knora-api: <http://api.knora.org/ontology/knora-api/v2#> .
         |<http://example.com/value> a knora-api:TextValue ; $property .
         |""".stripMargin
    for {
      model  <- ModelOps.fromTurtle(turtle).orDieWith(RuntimeException(_))
      r      <- ZIO.fromEither(model.resource("http://example.com/value")).orDieWith(RuntimeException(_))
      result <- TextValueContentV2.from(r)(using TestStringFormatter.instance).either
    } yield result.left.toOption
  }.provide(StandoffMappingServiceFake.layer)

  override def spec: Spec[Any, Option[Throwable]] =
    suite("ValueContentV2")(
      suite("getFileInfo")(
        suite("Given the asset is ingested")(
          test("When getting file metadata from dsp-ingest, then it should succeed") {
            for {
              ingested <- ValueContentV2.getFileInfo(shortcode0001, jsonLdObj).some
            } yield assertTrue(ingested.metadata == expected)
          },
        ).provide(mockSipi()),
        suite("Given the asset is not ingested")(
          test("When dsp-ingest returns a 404, then it fails with a descriptive NotFoundException") {
            for {
              exit <- ValueContentV2.getFileInfo(shortcode0001, jsonLdObj).exit
              msg   = exit.causeOption.flatMap(_.failureOption).map(_.getMessage).getOrElse("")
            } yield assert(exit)(failsWithA[NotFoundException]) && assertTrue(msg.contains("not found in dsp-ingest"))
          },
        ).provide(mockSipiNotFound()),
      ),
      suite("TextValueContentV2.from")(
        test("fails with 'must not be empty' when valueAsString is empty and there is no XML") {
          textValueFrom(Some("")).map(error =>
            assertTrue(error.contains("Text value must not be empty: knora-api:valueAsString is blank")),
          )
        },
        test("fails with 'must not be empty' when valueAsString is whitespace and there is no XML") {
          textValueFrom(Some("  ")).map(error =>
            assertTrue(error.contains("Text value must not be empty: knora-api:valueAsString is blank")),
          )
        },
        test("fails with the invalid-combination message when valueAsString is missing and there is no XML") {
          textValueFrom(None).map(error => assertTrue(error.contains(invalidCombination)))
        },
      ),
      suite("GeomValueContentV2.parsePoints")(
        test("parses a rectangle geometry into its list of points") {
          val geom =
            """{"status":"active","lineColor":"#ff3333","lineWidth":2,"points":[{"x":0.3979668674698795,"y":0.24423475150602414},{"x":0.4906285297439759,"y":0.42000423569277123}],"type":"rectangle"}"""
          val result = GeomValueContentV2.parsePoints(geom)
          assertTrue(
            result == Right(
              List(
                GeomValueContentV2.Point(0.3979668674698795, 0.24423475150602414),
                GeomValueContentV2.Point(0.4906285297439759, 0.42000423569277123),
              ),
            ),
          )
        },
        test("returns an empty list when the points array is empty") {
          val result = GeomValueContentV2.parsePoints("""{"points":[]}""")
          assertTrue(result == Right(List.empty))
        },
        test("returns a Left when the input is not valid JSON") {
          val result = GeomValueContentV2.parsePoints("not json")
          assertTrue(result.isLeft)
        },
        test("returns a Left when the points field is missing") {
          val result = GeomValueContentV2.parsePoints("""{"type":"rectangle"}""")
          assertTrue(result.isLeft)
        },
      ),
      suite("GeomValueContentV2.parseShape")(
        test("extracts geomType 'rectangle' (the region-preview crop/highlight gate)") {
          val geom =
            """{"status":"active","points":[{"x":0.1,"y":0.2},{"x":0.3,"y":0.4}],"type":"rectangle"}"""
          val result = GeomValueContentV2.parseShape(geom)
          assertTrue(result.map(_.geomType) == Right(Some("rectangle")), result.map(_.points.size) == Right(2))
        },
        test("extracts a non-rectangle geomType (crop/highlight are gated off for it)") {
          val geom   = """{"points":[{"x":0.1,"y":0.2},{"x":0.3,"y":0.4},{"x":0.5,"y":0.1}],"type":"polygon"}"""
          val result = GeomValueContentV2.parseShape(geom)
          assertTrue(result.map(_.geomType) == Right(Some("polygon")))
        },
        test("yields geomType None when the type field is absent") {
          val result = GeomValueContentV2.parseShape("""{"points":[]}""")
          assertTrue(result.map(_.geomType) == Right(None))
        },
      ),
    )

  private def mockSipi() = ZLayer.succeed(new SipiService {
    override def getFileMetadataFromDspIngest(
      shortcode: KnoraProject.Shortcode,
      assetId: AssetId,
    ): Task[FileMetadataSipiResponse] =
      ZIO.succeed(expected)

    // The following are unsupported operations because they are not used in the test
    def getTextFileRequest(fileUrl: String, senderName: String): Task[String] =
      ZIO.dieMessage("unsupported operation")
  })

  private def mockSipiNotFound() = ZLayer.succeed(new SipiService {
    override def getFileMetadataFromDspIngest(
      shortcode: KnoraProject.Shortcode,
      assetId: AssetId,
    ): Task[FileMetadataSipiResponse] =
      ZIO.fail(NotFoundException("asset missing"))

    // The following are unsupported operations because they are not used in the test
    def getTextFileRequest(fileUrl: String, senderName: String): Task[String] =
      ZIO.dieMessage("unsupported operation")
  })
}
