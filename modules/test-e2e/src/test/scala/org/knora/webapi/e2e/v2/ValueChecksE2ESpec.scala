/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.e2e.v2

import org.junit.runner.RunWith
import sttp.client4.*
import zio.*
import zio.test.*

import java.nio.file.Paths
import scala.language.implicitConversions

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.util.rdf.JsonLDDocument
import org.knora.webapi.messages.util.rdf.JsonLDKeywords
import org.knora.webapi.messages.util.rdf.JsonLDObject
import org.knora.webapi.messages.util.rdf.JsonLDString
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.testservices.ResponseOps.*
import org.knora.webapi.testservices.TestApiClient
import org.knora.webapi.testservices.TestDspIngestClient
import org.knora.webapi.testservices.TestResourcesApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class ValueChecksE2ESpec extends E2EZSpec {

  override def rdfDataObjects: List[RdfDataObject] = List(anythingRdfData)

  private val knoraApi = "http://api.knora.org/ontology/knora-api/v2#"
  private val anything = "http://0.0.0.0:3333/ontology/0001/anything/v2#"

  private val context =
    s""""@context": {
       |  "knora-api": "$knoraApi",
       |  "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
       |  "xsd": "http://www.w3.org/2001/XMLSchema#",
       |  "anything": "$anything"
       |}""".stripMargin

  private def resource(resourceClass: String, properties: String*) =
    s"""{ "@type": "$resourceClass",
       |  "knora-api:attachedToProject": { "@id": "http://rdfh.ch/projects/$anythingShortcode" },
       |  "rdfs:label": "a resource",
       |  ${properties.map(_ + ",").mkString("\n")}
       |  $context }""".stripMargin

  private def edit(iri: String, resourceClass: String, properties: String*) =
    s"""{ "@id": "$iri", "@type": "$resourceClass", ${properties.map(_ + ",").mkString(" ")} $context }"""

  private def value(property: String, valueType: String, fields: String*) =
    s""""$property": { ${(s""""@type": "knora-api:$valueType"""" +: fields).mkString(", ")} }"""

  private def valueId(iri: String)           = s""""@id": "$iri""""
  private def permissions(literal: String)   = s""""knora-api:hasPermissions": "$literal""""
  private def integer(i: String)             = s""""knora-api:intValueAsInt": $i"""
  private def color(code: String)            = s""""knora-api:colorValueAsColor": "$code""""
  private def filename(name: String)         = s""""knora-api:fileValueHasFilename": "$name""""
  private def linkTo(iri: String)            = s""""knora-api:linkValueHasTargetIri": { "@id": "$iri" }"""
  private def interval(start: Any, end: Any) =
    s""""knora-api:intervalValueHasStart": { "@type": "xsd:decimal", "@value": "$start" },
       |"knora-api:intervalValueHasEnd": { "@type": "xsd:decimal", "@value": "$end" }""".stripMargin

  private def post(json: String): ZIO[TestApiClient, Throwable, Response[Either[String, JsonLDDocument]]] =
    TestApiClient.postJsonLdDocument(uri"/v2/resources", json, anythingUser1)

  private def create(json: String) =
    post(json)
      .flatMap(_.assert200)
      .flatMap(created => ZIO.fromEither(created.body.getRequiredString(JsonLDKeywords.ID)))

  private def createValue(json: String) = TestApiClient.postJsonLd(uri"/v2/values", json, anythingUser1)
  private def updateValue(json: String) = TestApiClient.putJsonLd(uri"/v2/values", json, anythingUser1)
  private def deleteValue(json: String) = TestApiClient.postJsonLd(uri"/v2/values/delete", json, anythingUser1)
  private def eraseValue(json: String)  = TestApiClient.postJsonLd(uri"/v2/values/erase", json, rootUser)

  private def read(iri: String): ZIO[TestResourcesApiClient, Any, JsonLDDocument] =
    TestResourcesApiClient.getResource(ResourceIri.unsafeFrom(iri), anythingAdminUser).flatMap(_.assert200)

  private def readValue(iri: String, property: String): ZIO[TestResourcesApiClient, Any, JsonLDObject] =
    read(iri).flatMap(doc => ZIO.fromEither(doc.body.getRequiredObject(property)))

  private def readValueIri(iri: String, property: String) =
    readValue(iri, property).flatMap(v => ZIO.fromEither(v.getRequiredString(JsonLDKeywords.ID)))

  private def createDeleted(json: String, resourceClass: String) =
    for {
      iri <- create(json)
      _   <- TestApiClient
             .postJsonLd(uri"/v2/resources/delete", edit(iri, resourceClass), anythingUser1)
             .flatMap(_.assert200)
    } yield iri

  private val requiredInteger = "anything:hasRequiredInteger"
  private val requiredThing   = "anything:ThingWithRequiredInt"
  private val thing           = "anything:Thing"

  private def integerValueRef(iri: String) = value(requiredInteger, "IntValue", valueId(iri))

  private val requiredValueSuite = suite("the last value of a required property")(
    test("can be neither deleted nor erased, and deleted values do not count") {
      for {
        iri   <- create(resource(requiredThing, value(requiredInteger, "IntValue", integer("1"))))
        first <- readValueIri(iri, s"${anything}hasRequiredInteger")
        _     <-
          createValue(edit(iri, requiredThing, value(requiredInteger, "IntValue", integer("2")))).flatMap(_.assert200)
        _       <- deleteValue(edit(iri, requiredThing, integerValueRef(first))).flatMap(_.assert200)
        last    <- readValueIri(iri, s"${anything}hasRequiredInteger")
        deleted <- deleteValue(edit(iri, requiredThing, integerValueRef(last))).flatMap(_.assert400)
        erased  <- eraseValue(edit(iri, requiredThing, integerValueRef(last))).flatMap(_.assert400)
        after   <- readValueIri(iri, s"${anything}hasRequiredInteger")
        _       <- eraseValue(edit(iri, requiredThing, integerValueRef(first))).flatMap(_.assert200)
      } yield assertTrue(deleted.contains("cardinality"), erased.contains("cardinality"), after == last)
    },
  )

  private val fileSuite = suite("a file")(
    test("must fit the type of the value when the value is updated") {
      val picture  = "anything:ThingPicture"
      val property = "knora-api:hasStillImageFileValue"
      for {
        image <- TestDspIngestClient.createImageAsset(anythingShortcode).map(_.internalFilename)
        pdf   <- TestDspIngestClient
                 .uploadFile(Paths.get("test_data/test_route/files/minimal.pdf"), anythingShortcode)
                 .map(_.internalFilename)
        iri      <- create(resource(picture, value(property, "StillImageFileValue", filename(image))))
        valueIri <- readValueIri(iri, s"${knoraApi}hasStillImageFileValue")
        message  <-
          updateValue(edit(iri, picture, value(property, "StillImageFileValue", valueId(valueIri), filename(pdf))))
            .flatMap(_.assert400)
        after <- readValueIri(iri, s"${knoraApi}hasStillImageFileValue")
      } yield assertTrue(message.contains("has MIME type application/pdf"), after == valueIri)
    },
  )

  private val contentSuite = suite("an interval or a color")(
    test("must be valid when a resource or a value is created and when a value is updated") {
      checkAll(
        Gen.fromIterable(
          List(
            ("Interval", "IntervalValue", interval(1, 2), interval(2, 1)),
            ("Interval", "IntervalValue", interval(1, 1), interval(-1, 1)),
            ("Color", "ColorValue", color("#ff3333"), color("red")),
          ),
        ),
      ) { case (name, valueType, valid, invalid) =>
        val property = s"anything:has$name"
        for {
          iri      <- create(resource(thing, value(property, valueType, valid)))
          valueIri <- readValueIri(iri, s"${anything}has$name")
          _        <- post(resource(thing, value(property, valueType, invalid))).flatMap(_.assert400)
          _        <- createValue(edit(iri, thing, value(property, valueType, invalid))).flatMap(_.assert400)
          _        <-
            updateValue(edit(iri, thing, value(property, valueType, valueId(valueIri), invalid))).flatMap(_.assert400)
          after <- readValueIri(iri, s"${anything}has$name")
        } yield assertTrue(after == valueIri)
      }
    },
  )

  private val permissionsSuite = suite("an update with permissions")(
    test("changes nothing when the content is invalid, and only the permissions when there is no content") {
      val property   = "anything:hasColor"
      val restricted = "CR knora-admin:Creator"
      for {
        iri      <- create(resource(thing, value(property, "ColorValue", color("#ff3333"))))
        before   <- readValue(iri, s"${anything}hasColor")
        valueIri <- ZIO.fromEither(before.getRequiredString(JsonLDKeywords.ID))
        update    = (fields: Seq[String]) =>
                   updateValue(edit(iri, thing, value(property, "ColorValue", valueId(valueIri) +: fields*)))
        _         <- update(Seq(color("red"), permissions(restricted))).flatMap(_.assert400)
        unchanged <- readValue(iri, s"${anything}hasColor")
        _         <- update(Seq(permissions(restricted))).flatMap(_.assert200)
        changed   <- readValue(iri, s"${anything}hasColor")
      } yield assertTrue(
        unchanged == before,
        changed.getRequiredString(s"${knoraApi}hasPermissions") == Right(restricted),
        changed.getRequiredString(s"${knoraApi}colorValueAsColor") == Right("#ff3333"),
      )
    },
    test("of a link has only its IRI, type and permissions, and is refused with the link as it was read") {
      val property   = "anything:hasOtherThingValue"
      val restricted = JsonLDString("CR knora-admin:Creator")
      for {
        target   <- create(resource(thing))
        iri      <- create(resource(thing, value(property, "LinkValue", linkTo(target))))
        before   <- readValue(iri, s"${anything}hasOtherThingValue")
        valueIri <- ZIO.fromEither(before.getRequiredString(JsonLDKeywords.ID))
        asRead    = JsonLDObject(before.value + (s"${knoraApi}hasPermissions" -> restricted)).toJavaxJsonValue.toString
        message  <- updateValue(edit(iri, thing, s""""$property": $asRead""")).flatMap(_.assert400)
        after    <- readValue(iri, s"${anything}hasOtherThingValue")
        _        <- updateValue(
               edit(iri, thing, value(property, "LinkValue", valueId(valueIri), permissions(restricted.value))),
             ).flatMap(_.assert200)
        changed <- readValue(iri, s"${anything}hasOtherThingValue")
      } yield assertTrue(
        before.value.contains(s"${knoraApi}linkValueHasTarget"),
        message.contains("linkValueHasTargetIri"),
        after == before,
        changed.getRequiredString(s"${knoraApi}hasPermissions") == Right(restricted.value),
      )
    },
  )

  private def region(picture: String) =
    resource(
      "knora-api:Region",
      value("knora-api:hasColor", "ColorValue", color("#ff3333")),
      value("knora-api:isRegionOfValue", "LinkValue", linkTo(picture)),
      value("knora-api:hasGeometry", "GeomValue", """"knora-api:geometryValueAsGeometry": "{\"points\":[]}""""),
      value("knora-api:hasComment", "TextValue", """"knora-api:valueAsString": "a comment""""),
    )

  private def deletedMessage(iri: String) = s"<$iri> has been deleted"

  private val deletedResourceSuite = suite("a deleted resource is named as such when")(
    test("a link to it is created with a resource or added to one") {
      val link = (iri: String) => value("anything:hasOtherThingValue", "LinkValue", linkTo(iri))
      for {
        deleted      <- createDeleted(resource(thing), thing)
        other        <- create(resource(thing))
        withResource <- post(resource(thing, link(deleted))).flatMap(_.assert400)
        added        <- createValue(edit(other, thing, link(deleted))).flatMap(_.assert400)
      } yield assertTrue(
        withResource.contains(deletedMessage(deleted)),
        added.contains(deletedMessage(deleted)),
      )
    },
    test("a preview of it as a region is created with a resource or added to one") {
      val preview = (iri: String) =>
        value(
          "anything:hasRegionPreview",
          "RegionPreviewValue",
          s""""knora-api:isRegionPreviewOf": { "@id": "$iri" }""",
        )
      for {
        image   <- TestDspIngestClient.createImageAsset(anythingShortcode).map(_.internalFilename)
        picture <- create(
                     resource(
                       "anything:ThingPicture",
                       value("knora-api:hasStillImageFileValue", "StillImageFileValue", filename(image)),
                     ),
                   )
        deleted      <- createDeleted(region(picture), "knora-api:Region")
        other        <- create(resource(thing))
        withResource <- post(resource(thing, preview(deleted))).flatMap(_.assert400)
        added        <- createValue(edit(other, thing, preview(deleted))).flatMap(_.assert400)
      } yield assertTrue(
        withResource.contains(deletedMessage(deleted)),
        added.contains(deletedMessage(deleted)),
      )
    },
    test("its label is changed or it is deleted again") {
      for {
        deleted <- createDeleted(resource(thing), thing)
        label   <- TestApiClient
                   .putJsonLd(
                     uri"/v2/resources",
                     edit(deleted, thing, """"rdfs:label": "a new label""""),
                     anythingUser1,
                   )
                   .flatMap(_.assert400)
        again <- TestApiClient
                   .postJsonLd(uri"/v2/resources/delete", edit(deleted, thing), anythingUser1)
                   .flatMap(_.assert400)
      } yield assertTrue(label.contains(deletedMessage(deleted)), again.contains(deletedMessage(deleted)))
    },
  )

  override val e2eSpec =
    suite("Checks of values:")(
      requiredValueSuite,
      fileSuite,
      contentSuite,
      permissionsSuite,
      deletedResourceSuite,
    )
}
