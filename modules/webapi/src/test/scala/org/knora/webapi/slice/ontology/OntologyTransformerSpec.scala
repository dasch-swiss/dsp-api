/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology

import org.apache.jena.rdf.model.Model
import org.apache.jena.rdf.model.ModelFactory
import org.apache.jena.riot.Lang
import org.apache.jena.update.UpdateAction
import org.junit.runner.RunWith
import zio.Exit
import zio.NonEmptyChunk
import zio.ULayer
import zio.ZIO
import zio.ZLayer
import zio.test.*

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.util.UUID
import scala.jdk.CollectionConverters.*

import dsp.errors.NotFoundException
import dsp.valueobjects.UuidUtil
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.InternalSchema
import org.knora.webapi.TestDataFactory
import org.knora.webapi.core.TestAppConfig
import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.messages.OntologyConstants.Rdf
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.util.standoff.StandoffTagUtilV2
import org.knora.webapi.messages.v2.responder.ontologymessages.ClassInfoContentV2
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadClassInfoV2
import org.knora.webapi.messages.v2.responder.ontologymessages.StandoffEntityInfoGetResponseV2
import org.knora.webapi.messages.v2.responder.standoffmessages.*
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueType
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.*
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.common.PlaceholderIri
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.common.jena.DatasetOps
import org.knora.webapi.slice.common.jena.ModelOps
import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.slice.resources.repo.PermissionSetTriples
import org.knora.webapi.slice.resources.repo.service.value.queries.InsertValueQueryBuilder
import org.knora.webapi.slice.standoff.service.StandoffMappingService
import org.knora.webapi.slice.standoff.service.StandoffMappingServiceInMemory
import org.knora.webapi.store.iiif.api.FileMetadataSipiResponse
import org.knora.webapi.store.iiif.impl.SipiServiceMock
import org.knora.webapi.store.iiif.impl.SipiServiceMock.SipiMockMethodName

@RunWith(classOf[DspZTestJUnitRunner])
class OntologyTransformerSpec extends ZIOSpecDefault {

  private val transformer = ZIO.serviceWithZIO[OntologyTransformer]

  private val shortcode    = Shortcode.unsafeFrom("9999")
  private val resourceIri  = ResourceIri.makeNew(shortcode)
  private val resourceIri2 = ResourceIri.makeNew(shortcode)
  private val valueIri     = ValueIri.makeNew(resourceIri)

  private val onto         = "http://0.0.0.0:3333/ontology/9999/onto/v2#"
  private val internalOnto = "http://www.knora.org/ontology/9999/onto#"
  private val knoraApi     = "http://api.knora.org/ontology/knora-api/v2#"
  private val xsd          = "http://www.w3.org/2001/XMLSchema#"

  private def writeTempFile(suffix: String, content: String): ZIO[Any, Throwable, Path] =
    ZIO.attemptBlocking {
      val p = Files.createTempFile("onto-transformer-test-", suffix)
      Files.write(p, content.getBytes(StandardCharsets.UTF_8))
      p
    }

  private def deleteIfExists(p: Path): ZIO[Any, Nothing, Unit] =
    ZIO.attempt(Files.deleteIfExists(p)).ignore.unit

  /** Wraps a single value object as a one-resource JSON-LD payload on a fixed resource IRI. */
  private def resourceWithValueJsonLd(
    valueProp: String,
    valueClass: String,
    inner: String,
  ): String =
    s"""
       |[{
       |    "@id": "$resourceIri",
       |    "@type": "${onto}Example",
       |    "rdfs:label": "test",
       |    "$valueProp": {
       |      "@id": "$valueIri",
       |      "@type": "$valueClass",
       |      $inner
       |    },
       |    "@context": {
       |       "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
       |    }
       |}]""".stripMargin

  /** Expected Turtle for a resource carrying a single simple-scalar value. */
  private def expectedResourceWithSimpleValue(
    propLocalName: String,
    valueClass: String,
    valueHasProp: String,
    valueLiteral: String,
  ): String =
    s"""
       | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
       | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
       | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
       | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
       | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
       |
       | <$resourceIri>
       |     a           onto:Example ;
       |     rdfs:label  "test" ;
       |     onto:$propLocalName <$valueIri> .
       |
       | <$valueIri>
       |     a                        knora-base:$valueClass ;
       |     knora-base:$valueHasProp $valueLiteral .
       |""".stripMargin

  /** Stage-1 contract: drives the package-private `toInternalSchema` (IRI rewrite only). */
  private def runTransform(jsonLd: String, expectedTurtle: String) =
    ZIO.scoped {
      for {
        inputPath  <- ZIO.acquireRelease(writeTempFile(".jsonld", jsonLd).orDie)(deleteIfExists)
        outputPath <- transformer(_.toInternalSchema(inputPath))
        actualNQ   <- ZIO.attempt(new String(Files.readAllBytes(outputPath), StandardCharsets.UTF_8))
        actual     <- ModelOps.from(actualNQ, Lang.NTRIPLES)
        expected   <- ModelOps.fromTurtle(expectedTurtle)
        iso         = actual.isIsomorphicWith(expected)
      } yield assertTrue(iso)
    }

  // ---- Stage 2 ----

  private val valueIri2    = ValueIri.makeNew(resourceIri)
  private val knownInstant = Instant.parse("2026-01-01T00:00:00Z")

  private val project = KnoraProject(
    ProjectIri.unsafeFrom("http://rdfh.ch/projects/9999"),
    Shortname.unsafeFrom("onto"),
    shortcode,
    None,
    NonEmptyChunk(Description.unsafeFrom(StringLiteralV2.from("Some description"))),
    List.empty,
    None,
    SelfJoin.CannotJoin,
    None,
    Set.empty,
    Set.empty,
  )

  // The in-memory DoapResolver double returns `defaultDoap` for every resource and value with no payload permission,
  // and `validatedDoap` for a payload permission routed through `validate`. Real byte-for-byte formatting against
  // the create path is covered by the e2e parity spec.
  private val defaultDoap   = "CR knora-admin:Creator|V knora-admin:KnownUser"
  private val validatedDoap = "CR knora-admin:ProjectAdmin|V knora-admin:ProjectMember"

  private val ctx = ConversionContext(
    attachedToUser = TestDataFactory.User.rootUser,
    attachedToProject = project,
  )

  private val dataNamedGraph = ProjectService.projectDataNamedGraphV2(project).value

  /**
   * Stage-2: drives the full `toKnoraBaseWithSets` with a fixed clock so synthesised dates are deterministic. The output is
   * NQuads with every quad in the project's data named graph; the assertion extracts that named model and checks
   * nothing landed in any other graph.
   */
  private def runTransformStage2(jsonLd: String, expectedTurtle: String) =
    ZIO.scoped {
      for {
        inputPath   <- ZIO.acquireRelease(writeTempFile(".jsonld", jsonLd).orDie)(deleteIfExists)
        _           <- TestClock.setTime(knownInstant)
        outputPath  <- transformer(_.toKnoraBaseWithSets(inputPath, ctx).map(_.data))
        actualNQ    <- ZIO.attempt(new String(Files.readAllBytes(outputPath), StandardCharsets.UTF_8))
        dataset     <- DatasetOps.from(actualNQ, Lang.NQUADS).mapError(new RuntimeException(_))
        graphNames   = dataset.listModelNames().asScala.map(_.getURI).toList
        actual       = withoutSetLinks(dataset.getNamedModel(dataNamedGraph))
        defaultEmpty = dataset.getDefaultModel.isEmpty
        expected    <- ModelOps.fromTurtle(expectedTurtle)
        iso          = actual.isIsomorphicWith(expected)
      } yield assertTrue(iso, defaultEmpty, graphNames == List(dataNamedGraph)).label(actualNQ)
    }

  private val setsGraph = PermissionSetTriples.graph.value

  /** The expected Turtle of the stage-2 suites predates the set link, which the permission-set suite covers. */
  private def withoutSetLinks(model: Model): Model = {
    val copy = ModelFactory.createDefaultModel().add(model)
    copy.removeAll(null, copy.createProperty(KnoraBase.HasPermissionSet), null)
  }

  /** Stage-2: drives `toKnoraBaseWithSets` expecting a `TransformerError`, returning the `Exit` for message assertions. */
  private def runTransformStage2Failure(jsonLd: String) =
    ZIO.scoped {
      for {
        inputPath <- ZIO.acquireRelease(writeTempFile(".jsonld", jsonLd).orDie)(deleteIfExists)
        _         <- TestClock.setTime(knownInstant)
        exit      <- transformer(_.toKnoraBaseWithSets(inputPath, ctx).map(_.data)).exit
      } yield exit
    }

  /** The `TransformerError` message of a failed `Exit`, or the empty string if it did not fail. */
  private def messageOf(exit: Exit[TransformerError, Path]): String =
    exit match {
      case Exit.Failure(cause) => cause.failureOption.fold("")(_.message)
      case Exit.Success(_)     => ""
    }

  private val simpleScalarValues = suite("Simple Scalar Values")(
    test("BooleanValue") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testBoolean",
          valueClass = s"${knoraApi}BooleanValue",
          inner = s""""${knoraApi}booleanValueAsBoolean": { "@type": "${xsd}boolean", "@value": true }""",
        ),
        expectedTurtle = expectedResourceWithSimpleValue(
          propLocalName = "testBoolean",
          valueClass = "BooleanValue",
          valueHasProp = "valueHasBoolean",
          valueLiteral = "\"true\"^^xsd:boolean",
        ),
      )
    },
    test("ColorValue") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testColor",
          valueClass = s"${knoraApi}ColorValue",
          inner = s""""${knoraApi}colorValueAsColor": { "@type": "${xsd}string", "@value": "#00ff00" }""",
        ),
        expectedTurtle = expectedResourceWithSimpleValue(
          propLocalName = "testColor",
          valueClass = "ColorValue",
          valueHasProp = "valueHasColor",
          valueLiteral = "\"#00ff00\"",
        ),
      )
    },
    test("DecimalValue") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testDecimalSimpleText",
          valueClass = s"${knoraApi}DecimalValue",
          inner = s""""${knoraApi}decimalValueAsDecimal": { "@type": "${xsd}decimal", "@value": "2.71" }""",
        ),
        expectedTurtle = expectedResourceWithSimpleValue(
          propLocalName = "testDecimalSimpleText",
          valueClass = "DecimalValue",
          valueHasProp = "valueHasDecimal",
          valueLiteral = "\"2.71\"^^xsd:decimal",
        ),
      )
    },
    test("GeonameValue") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testGeoname",
          valueClass = s"${knoraApi}GeonameValue",
          inner = s""""${knoraApi}geonameValueAsGeonameCode": { "@type": "${xsd}string", "@value": "1111111" }""",
        ),
        expectedTurtle = expectedResourceWithSimpleValue(
          propLocalName = "testGeoname",
          valueClass = "GeonameValue",
          valueHasProp = "valueHasGeonameCode",
          valueLiteral = "\"1111111\"",
        ),
      )
    },
    test("IntValue") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testIntegerSimpleText",
          valueClass = s"${knoraApi}IntValue",
          inner = s""""${knoraApi}intValueAsInt": { "@type": "${xsd}int", "@value": "1" }""",
        ),
        expectedTurtle = expectedResourceWithSimpleValue(
          propLocalName = "testIntegerSimpleText",
          valueClass = "IntValue",
          valueHasProp = "valueHasInteger",
          valueLiteral = "\"1\"^^xsd:int",
        ),
      )
    },
    test("TimeValue") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testTimeValue",
          valueClass = s"${knoraApi}TimeValue",
          inner =
            s""""${knoraApi}timeValueAsTimeStamp": { "@type": "${xsd}dateTimeStamp", "@value": "2019-10-23T13:45:12.01-14:00" }""",
        ),
        expectedTurtle = expectedResourceWithSimpleValue(
          propLocalName = "testTimeValue",
          valueClass = "TimeValue",
          valueHasProp = "valueHasTimeStamp",
          valueLiteral = "\"2019-10-23T13:45:12.01-14:00\"^^xsd:dateTimeStamp",
        ),
      )
    },
    test("UriValue") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testUriValue",
          valueClass = s"${knoraApi}UriValue",
          inner = s""""${knoraApi}uriValueAsUri": { "@type": "${xsd}anyURI", "@value": "https://dasch.swiss" }""",
        ),
        expectedTurtle = expectedResourceWithSimpleValue(
          propLocalName = "testUriValue",
          valueClass = "UriValue",
          valueHasProp = "valueHasUri",
          valueLiteral = "\"https://dasch.swiss\"^^xsd:anyURI",
        ),
      )
    },
  )

  private val iriRefValues = suite("IRI-Ref Values")(
    test("ListValue") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testListProp",
          valueClass = s"${knoraApi}ListValue",
          inner = s""""${knoraApi}listValueAsListNode": { "@id": "http://rdfh.ch/lists/9999/WF8qwFbGQg228GJUlqOLzw" }""",
        ),
        expectedTurtle = expectedResourceWithSimpleValue(
          propLocalName = "testListProp",
          valueClass = "ListValue",
          valueHasProp = "valueHasListNode",
          valueLiteral = "<http://rdfh.ch/lists/9999/WF8qwFbGQg228GJUlqOLzw>",
        ),
      )
    },
    test("LinkValue (stage 1: IRI rewrite only, no reification yet)") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testHasLinkToValue",
          valueClass = s"${knoraApi}LinkValue",
          inner = s""""${knoraApi}linkValueHasTargetIri": { "@id": "http://rdfh.ch/9999/CV9Lea7hSESPWPuILr8dyw" }""",
        ),
        expectedTurtle = expectedResourceWithSimpleValue(
          propLocalName = "testHasLinkToValue",
          valueClass = "LinkValue",
          valueHasProp = "linkValueHasTargetIri",
          valueLiteral = "<http://rdfh.ch/9999/CV9Lea7hSESPWPuILr8dyw>",
        ),
      )
    },
  )

  private val textValues = suite("Text Values")(
    test("simple text") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testSimpleText",
          valueClass = s"${knoraApi}TextValue",
          inner = s""""${knoraApi}valueAsString": { "@type": "${xsd}string", "@value": "Text" }""",
        ),
        expectedTurtle = expectedResourceWithSimpleValue(
          propLocalName = "testSimpleText",
          valueClass = "TextValue",
          valueHasProp = "valueHasString",
          valueLiteral = "\"Text\"",
        ),
      )
    },
    test("simple text with comment") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testSimpleText",
          valueClass = s"${knoraApi}TextValue",
          inner = s""""${knoraApi}valueAsString": { "@type": "${xsd}string", "@value": "Text 1" },
                     |    "${knoraApi}valueHasComment": { "@type": "${xsd}string", "@value": "comment" }""".stripMargin,
        ),
        expectedTurtle = s"""
                            | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
                            | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
                            | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                            |
                            | <$resourceIri>
                            |     a          onto:Example ;
                            |     rdfs:label "test" ;
                            |     onto:testSimpleText <$valueIri> .
                            |
                            | <$valueIri>
                            |     a                          knora-base:TextValue ;
                            |     knora-base:valueHasString  "Text 1" ;
                            |     knora-base:valueHasComment "comment" .
                            |""".stripMargin,
      )
    },
    test("rich text") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testRichtext",
          valueClass = s"${knoraApi}TextValue",
          inner =
            s""""${knoraApi}textValueAsXml": { "@type": "${xsd}string", "@value": "<?xml version=\\"1.0\\" encoding=\\"UTF-8\\"?>\\n<text>Text</text>" },
               |    "${knoraApi}textValueHasMapping": { "@id": "http://rdfh.ch/standoff/mappings/StandardMapping" }""".stripMargin,
        ),
        expectedTurtle =
          s"""
             | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
             | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
             | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |
             | <$resourceIri>
             |     a          onto:Example ;
             |     rdfs:label "test" ;
             |     onto:testRichtext <$valueIri> .
             |
             | <$valueIri>
             |     a                              knora-base:TextValue ;
             |     knora-base:textValueAsXml      "<?xml version=\\"1.0\\" encoding=\\"UTF-8\\"?>\\n<text>Text</text>" ;
             |     knora-base:textValueHasMapping <http://rdfh.ch/standoff/mappings/StandardMapping> .
             |""".stripMargin,
      )
    },
  )

  private val dateValues = suite("Date Values")(
    test("DateValue GREGORIAN with eras") {
      runTransform(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testSubDate1",
          valueClass = s"${knoraApi}DateValue",
          inner =
            s""""${knoraApi}dateValueHasCalendar":  { "@type": "${xsd}string",  "@value": "GREGORIAN" },
               |    "${knoraApi}dateValueHasStartYear":  { "@type": "${xsd}integer", "@value": 1800 },
               |    "${knoraApi}dateValueHasStartMonth": { "@type": "${xsd}integer", "@value": 1 },
               |    "${knoraApi}dateValueHasStartDay":   { "@type": "${xsd}integer", "@value": 1 },
               |    "${knoraApi}dateValueHasStartEra":   { "@type": "${xsd}string",  "@value": "CE" },
               |    "${knoraApi}dateValueHasEndYear":    { "@type": "${xsd}integer", "@value": 1900 },
               |    "${knoraApi}dateValueHasEndMonth":   { "@type": "${xsd}integer", "@value": 1 },
               |    "${knoraApi}dateValueHasEndDay":     { "@type": "${xsd}integer", "@value": 1 },
               |    "${knoraApi}dateValueHasEndEra":     { "@type": "${xsd}string",  "@value": "CE" }""".stripMargin,
        ),
        expectedTurtle = s"""
                            | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
                            | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
                            | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
                            | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                            |
                            | <$resourceIri>
                            |     a          onto:Example ;
                            |     rdfs:label "test" ;
                            |     onto:testSubDate1 <$valueIri> .
                            |
                            | <$valueIri>
                            |     a                                 knora-base:DateValue ;
                            |     knora-base:dateValueHasCalendar   "GREGORIAN" ;
                            |     knora-base:dateValueHasStartYear  "1800"^^xsd:integer ;
                            |     knora-base:dateValueHasStartMonth "1"^^xsd:integer ;
                            |     knora-base:dateValueHasStartDay   "1"^^xsd:integer ;
                            |     knora-base:dateValueHasStartEra   "CE" ;
                            |     knora-base:dateValueHasEndYear    "1900"^^xsd:integer ;
                            |     knora-base:dateValueHasEndMonth   "1"^^xsd:integer ;
                            |     knora-base:dateValueHasEndDay     "1"^^xsd:integer ;
                            |     knora-base:dateValueHasEndEra     "CE" .
                            |""".stripMargin,
      )
    },
  )

  private val resourceMetadata = suite("Stage 2 — Resource metadata synthesis")(
    test("synthesises attachedToUser, attachedToProject, hasPermissions, creationDate and isDeleted on the resource") {
      runTransformStage2(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testBoolean",
          valueClass = s"${knoraApi}BooleanValue",
          inner = s""""${knoraApi}booleanValueAsBoolean": { "@type": "${xsd}boolean", "@value": true }""",
        ),
        expectedTurtle = s"""
                            | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                            | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
                            | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
                            | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
                            | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                            |
                            | <$resourceIri>
                            |     a                            onto:Example ;
                            |     rdfs:label                   "test" ;
                            |     onto:testBoolean             <$valueIri> ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:attachedToProject <${ctx.attachedToProject.id.value}> ;
                            |     knora-base:hasPermissions    "$defaultDoap" ;
                            |     knora-base:creationDate      "$knownInstant"^^xsd:dateTime ;
                            |     knora-base:isDeleted         false .
                            |
                            | <$valueIri>
                            |     a                            knora-base:BooleanValue ;
                            |     knora-base:valueHasBoolean   "true"^^xsd:boolean ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:hasPermissions    "$defaultDoap" ;
                            |     knora-base:valueCreationDate "$knownInstant"^^xsd:dateTime ;
                            |     knora-base:valueHasUUID      "${valueIri.valueId}" ;
                            |     knora-base:valueHasString    "true" ;
                            |     knora-base:isDeleted         false .
                            |""".stripMargin,
      )
    },
    test("keeps a payload-supplied resource hasPermissions, reformatted through the resolver") {
      runTransformStage2(
        jsonLd = s"""
                    |[{
                    |    "@id": "$resourceIri",
                    |    "@type": "${onto}Example",
                    |    "rdfs:label": "test",
                    |    "${knoraApi}hasPermissions": "CR knora-admin:Creator",
                    |    "${onto}testBoolean": {
                    |      "@id": "$valueIri",
                    |      "@type": "${knoraApi}BooleanValue",
                    |      "${knoraApi}booleanValueAsBoolean": { "@type": "${xsd}boolean", "@value": true }
                    |    },
                    |    "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" }
                    |}]""".stripMargin,
        expectedTurtle = s"""
                            | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                            | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
                            | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
                            | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
                            | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                            |
                            | <$resourceIri>
                            |     a                            onto:Example ;
                            |     rdfs:label                   "test" ;
                            |     onto:testBoolean             <$valueIri> ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:attachedToProject <${ctx.attachedToProject.id.value}> ;
                            |     knora-base:hasPermissions    "$validatedDoap" ;
                            |     knora-base:creationDate      "$knownInstant"^^xsd:dateTime ;
                            |     knora-base:isDeleted         false .
                            |
                            | <$valueIri>
                            |     a                            knora-base:BooleanValue ;
                            |     knora-base:valueHasBoolean   "true"^^xsd:boolean ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:hasPermissions    "$defaultDoap" ;
                            |     knora-base:valueCreationDate "$knownInstant"^^xsd:dateTime ;
                            |     knora-base:valueHasUUID      "${valueIri.valueId}" ;
                            |     knora-base:valueHasString    "true" ;
                            |     knora-base:isDeleted         false .
                            |""".stripMargin,
      )
    },
    test("keeps a payload-supplied value hasPermissions, reformatted through the resolver") {
      runTransformStage2(
        jsonLd = s"""
                    |[{
                    |    "@id": "$resourceIri",
                    |    "@type": "${onto}Example",
                    |    "rdfs:label": "test",
                    |    "${onto}testBoolean": {
                    |      "@id": "$valueIri",
                    |      "@type": "${knoraApi}BooleanValue",
                    |      "${knoraApi}hasPermissions": "RV knora-admin:ProjectMember",
                    |      "${knoraApi}booleanValueAsBoolean": { "@type": "${xsd}boolean", "@value": true }
                    |    },
                    |    "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" }
                    |}]""".stripMargin,
        expectedTurtle = s"""
                            | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                            | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
                            | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
                            | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
                            | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                            |
                            | <$resourceIri>
                            |     a                            onto:Example ;
                            |     rdfs:label                   "test" ;
                            |     onto:testBoolean             <$valueIri> ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:attachedToProject <${ctx.attachedToProject.id.value}> ;
                            |     knora-base:hasPermissions    "$defaultDoap" ;
                            |     knora-base:creationDate      "$knownInstant"^^xsd:dateTime ;
                            |     knora-base:isDeleted         false .
                            |
                            | <$valueIri>
                            |     a                            knora-base:BooleanValue ;
                            |     knora-base:valueHasBoolean   "true"^^xsd:boolean ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:hasPermissions    "$validatedDoap" ;
                            |     knora-base:valueCreationDate "$knownInstant"^^xsd:dateTime ;
                            |     knora-base:valueHasUUID      "${valueIri.valueId}" ;
                            |     knora-base:valueHasString    "true" ;
                            |     knora-base:isDeleted         false .
                            |""".stripMargin,
      )
    },
    test("synthesises value metadata independently on each sibling value of the same property") {
      runTransformStage2(
        jsonLd = s"""
                    |[{
                    |    "@id": "$resourceIri",
                    |    "@type": "${onto}Example",
                    |    "rdfs:label": "test",
                    |    "${onto}testInt": [
                    |      { "@id": "$valueIri",  "@type": "${knoraApi}IntValue",
                    |        "${knoraApi}intValueAsInt": { "@type": "${xsd}int", "@value": "1" } },
                    |      { "@id": "$valueIri2", "@type": "${knoraApi}IntValue",
                    |        "${knoraApi}intValueAsInt": { "@type": "${xsd}int", "@value": "2" } }
                    |    ],
                    |    "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" }
                    |}]""".stripMargin,
        expectedTurtle = s"""
                            | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                            | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
                            | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
                            | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
                            | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                            |
                            | <$resourceIri>
                            |     a                            onto:Example ;
                            |     rdfs:label                   "test" ;
                            |     onto:testInt                 <$valueIri>, <$valueIri2> ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:attachedToProject <${ctx.attachedToProject.id.value}> ;
                            |     knora-base:hasPermissions    "$defaultDoap" ;
                            |     knora-base:creationDate      "$knownInstant"^^xsd:dateTime ;
                            |     knora-base:isDeleted         false .
                            |
                            | <$valueIri>
                            |     a                            knora-base:IntValue ;
                            |     knora-base:valueHasInteger   "1"^^xsd:integer ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:hasPermissions    "$defaultDoap" ;
                            |     knora-base:valueCreationDate "$knownInstant"^^xsd:dateTime ;
                            |     knora-base:valueHasUUID      "${valueIri.valueId}" ;
                            |     knora-base:valueHasString    "1" ;
                            |     knora-base:isDeleted         false .
                            |
                            | <$valueIri2>
                            |     a                            knora-base:IntValue ;
                            |     knora-base:valueHasInteger   "2"^^xsd:integer ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:hasPermissions    "$defaultDoap" ;
                            |     knora-base:valueCreationDate "$knownInstant"^^xsd:dateTime ;
                            |     knora-base:valueHasUUID      "${valueIri2.valueId.value}" ;
                            |     knora-base:valueHasString    "2" ;
                            |     knora-base:isDeleted         false .
                            |""".stripMargin,
      )
    },
    test("honors a payload creationDate, re-emitted as one xsd:dateTime, and strips the payload copy") {
      runTransformStage2(
        jsonLd =
          s"""
             |[{
             |    "@id": "$resourceIri",
             |    "@type": "${onto}Example",
             |    "rdfs:label": "test",
             |    "${knoraApi}creationDate": { "@type": "${xsd}dateTimeStamp", "@value": "2020-05-15T09:00:00+02:00" },
             |    "${onto}testBoolean": { "@id": "$valueIri", "@type": "${knoraApi}BooleanValue",
             |      "${knoraApi}booleanValueAsBoolean": { "@type": "${xsd}boolean", "@value": true } },
             |    "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" }
             |}]""".stripMargin,
        // Payload offset 09:00+02:00 normalizes to 07:00Z; the datatype changes from xsd:dateTimeStamp to
        // xsd:dateTime. isIsomorphicWith enforces exactly one creationDate triple, so the strip is proven.
        expectedTurtle = s"""
                            | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                            | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
                            | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
                            | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
                            | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                            |
                            | <$resourceIri>
                            |     a                            onto:Example ;
                            |     rdfs:label                   "test" ;
                            |     onto:testBoolean             <$valueIri> ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:attachedToProject <${ctx.attachedToProject.id.value}> ;
                            |     knora-base:hasPermissions    "$defaultDoap" ;
                            |     knora-base:creationDate      "2020-05-15T07:00:00Z"^^xsd:dateTime ;
                            |     knora-base:isDeleted         false .
                            |
                            | <$valueIri>
                            |     a                            knora-base:BooleanValue ;
                            |     knora-base:valueHasBoolean   "true"^^xsd:boolean ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:hasPermissions    "$defaultDoap" ;
                            |     knora-base:valueCreationDate "$knownInstant"^^xsd:dateTime ;
                            |     knora-base:valueHasUUID      "${valueIri.valueId}" ;
                            |     knora-base:valueHasString    "true" ;
                            |     knora-base:isDeleted         false .
                            |""".stripMargin,
      )
    },
    test("rejects an unparseable payload creationDate loudly") {
      val jsonLd =
        s"""
           |[{
           |    "@id": "$resourceIri",
           |    "@type": "${onto}Example",
           |    "rdfs:label": "test",
           |    "${knoraApi}creationDate": { "@type": "${xsd}string", "@value": "not-a-date" },
           |    "${onto}testBoolean": { "@id": "$valueIri", "@type": "${knoraApi}BooleanValue",
           |      "${knoraApi}booleanValueAsBoolean": { "@type": "${xsd}boolean", "@value": true } },
           |    "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" }
           |}]""".stripMargin
      runTransformStage2Failure(jsonLd).map { exit =>
        val message = messageOf(exit)
        assertTrue(exit.isFailure, message.contains("Failed to restructure RDF"), message.contains("offset date-time"))
      }
    },
    test("rejects an offset-less payload creationDate loudly") {
      val jsonLd =
        s"""
           |[{
           |    "@id": "$resourceIri",
           |    "@type": "${onto}Example",
           |    "rdfs:label": "test",
           |    "${knoraApi}creationDate": { "@type": "${xsd}dateTime", "@value": "2011-12-03T10:15:30" },
           |    "${onto}testBoolean": { "@id": "$valueIri", "@type": "${knoraApi}BooleanValue",
           |      "${knoraApi}booleanValueAsBoolean": { "@type": "${xsd}boolean", "@value": true } },
           |    "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" }
           |}]""".stripMargin
      runTransformStage2Failure(jsonLd).map { exit =>
        val message = messageOf(exit)
        assertTrue(exit.isFailure, message.contains("Failed to restructure RDF"), message.contains("offset date-time"))
      }
    },
    test("rejects a non-literal payload creationDate loudly") {
      val jsonLd =
        s"""
           |[{
           |    "@id": "$resourceIri",
           |    "@type": "${onto}Example",
           |    "rdfs:label": "test",
           |    "${knoraApi}creationDate": { "@id": "http://example.org/not-a-literal" },
           |    "${onto}testBoolean": { "@id": "$valueIri", "@type": "${knoraApi}BooleanValue",
           |      "${knoraApi}booleanValueAsBoolean": { "@type": "${xsd}boolean", "@value": true } },
           |    "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" }
           |}]""".stripMargin
      runTransformStage2Failure(jsonLd).map { exit =>
        val message = messageOf(exit)
        assertTrue(exit.isFailure, message.contains("Failed to restructure RDF"), message.contains("non-literal"))
      }
    },
  )

  /** Full expected `knora-base` graph for a single-value resource, including synthesised resource + value metadata. */
  private def expectedStage2SingleValue(
    propLocalName: String,
    valueClass: String,
    valueContent: String,
    valueHasString: String,
  ): String =
    s"""
       | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
       | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
       | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
       | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
       | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
       |
       | <$resourceIri>
       |     a                            onto:Example ;
       |     rdfs:label                   "test" ;
       |     onto:$propLocalName          <$valueIri> ;
       |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
       |     knora-base:attachedToProject <${ctx.attachedToProject.id.value}> ;
       |     knora-base:hasPermissions    "$defaultDoap" ;
       |     knora-base:creationDate      "$knownInstant"^^xsd:dateTime ;
       |     knora-base:isDeleted         false .
       |
       | <$valueIri>
       |     a                            knora-base:$valueClass ;
       |     $valueContent ;
       |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
       |     knora-base:hasPermissions    "$defaultDoap" ;
       |     knora-base:valueCreationDate "$knownInstant"^^xsd:dateTime ;
       |     knora-base:valueHasUUID      "${valueIri.valueId}" ;
       |     knora-base:valueHasString    "$valueHasString" ;
       |     knora-base:isDeleted         false .
       |""".stripMargin

  private val valueHasString = suite("Stage 2 — valueHasString")(
    test("ColorValue uses the hex string") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testColor",
          s"${knoraApi}ColorValue",
          s""""${knoraApi}colorValueAsColor": { "@type": "${xsd}string", "@value": "#00ff00" }""",
        ),
        expectedStage2SingleValue("testColor", "ColorValue", """knora-base:valueHasColor "#00ff00"""", "#00ff00"),
      )
    },
    test("DecimalValue uses the decimal lexical form") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testDecimal",
          s"${knoraApi}DecimalValue",
          s""""${knoraApi}decimalValueAsDecimal": { "@type": "${xsd}decimal", "@value": "2.71" }""",
        ),
        expectedStage2SingleValue(
          "testDecimal",
          "DecimalValue",
          """knora-base:valueHasDecimal "2.71"^^xsd:decimal""",
          "2.71",
        ),
      )
    },
    test("GeonameValue uses the geoname code") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testGeoname",
          s"${knoraApi}GeonameValue",
          s""""${knoraApi}geonameValueAsGeonameCode": { "@type": "${xsd}string", "@value": "1111111" }""",
        ),
        expectedStage2SingleValue(
          "testGeoname",
          "GeonameValue",
          """knora-base:valueHasGeonameCode "1111111"""",
          "1111111",
        ),
      )
    },
    test("TimeValue is canonicalized to a UTC xsd:dateTime and drives valueHasString") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testTimeValue",
          s"${knoraApi}TimeValue",
          s""""${knoraApi}timeValueAsTimeStamp": { "@type": "${xsd}dateTimeStamp", "@value": "2019-10-23T13:45:12.01-14:00" }""",
        ),
        expectedStage2SingleValue(
          "testTimeValue",
          "TimeValue",
          """knora-base:valueHasTimeStamp "2019-10-24T03:45:12.010Z"^^xsd:dateTime""",
          "2019-10-24T03:45:12.010Z",
        ),
      )
    },
    test("IntValue is re-typed to xsd:integer with a canonical lexical form") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testInteger",
          s"${knoraApi}IntValue",
          s""""${knoraApi}intValueAsInt": { "@type": "${xsd}int", "@value": "007" }""",
        ),
        // Payload xsd:int "007" does not satisfy sh:datatype xsd:integer; re-typed to xsd:integer and
        // canonicalized to "7". valueHasString is derived from the canonical form.
        expectedStage2SingleValue(
          "testInteger",
          "IntValue",
          """knora-base:valueHasInteger "7"^^xsd:integer""",
          "7",
        ),
      )
    },
    test("UriValue uses the URI") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testUriValue",
          s"${knoraApi}UriValue",
          s""""${knoraApi}uriValueAsUri": { "@type": "${xsd}anyURI", "@value": "https://dasch.swiss" }""",
        ),
        expectedStage2SingleValue(
          "testUriValue",
          "UriValue",
          """knora-base:valueHasUri "https://dasch.swiss"^^xsd:anyURI""",
          "https://dasch.swiss",
        ),
      )
    },
    test("ListValue falls back to the list-node IRI") {
      val node = "http://rdfh.ch/lists/9999/WF8qwFbGQg228GJUlqOLzw"
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testListProp",
          s"${knoraApi}ListValue",
          s""""${knoraApi}listValueAsListNode": { "@id": "$node" }""",
        ),
        expectedStage2SingleValue("testListProp", "ListValue", s"knora-base:valueHasListNode <$node>", node),
      )
    },
  )

  /** Drives a `DateValue` through stage 2 and asserts the collapsed JDN form; the calendar defaults to GREGORIAN. */
  private def runDateStage2(
    inner: String,
    startJDN: Int,
    endJDN: Int,
    startPrecision: String,
    endPrecision: String,
    dateString: String,
    calendar: String = "GREGORIAN",
  ) =
    runTransformStage2(
      jsonLd = resourceWithValueJsonLd(s"${onto}testSubDate1", s"${knoraApi}DateValue", inner),
      expectedTurtle = s"""
                          | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                          | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
                          | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
                          | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
                          | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                          |
                          | <$resourceIri>
                          |     a                            onto:Example ;
                          |     rdfs:label                   "test" ;
                          |     onto:testSubDate1            <$valueIri> ;
                          |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                          |     knora-base:attachedToProject <${ctx.attachedToProject.id.value}> ;
                          |     knora-base:hasPermissions    "$defaultDoap" ;
                          |     knora-base:creationDate      "$knownInstant"^^xsd:dateTime ;
                          |     knora-base:isDeleted         false .
                          |
                          | <$valueIri>
                          |     a                                 knora-base:DateValue ;
                          |     knora-base:valueHasCalendar       "$calendar" ;
                          |     knora-base:valueHasStartJDN       $startJDN ;
                          |     knora-base:valueHasEndJDN         $endJDN ;
                          |     knora-base:valueHasStartPrecision "$startPrecision" ;
                          |     knora-base:valueHasEndPrecision   "$endPrecision" ;
                          |     knora-base:valueHasString         "$dateString" ;
                          |     knora-base:attachedToUser         <${ctx.attachedToUser.userIri.value}> ;
                          |     knora-base:hasPermissions         "$defaultDoap" ;
                          |     knora-base:valueCreationDate      "$knownInstant"^^xsd:dateTime ;
                          |     knora-base:valueHasUUID           "${valueIri.valueId}" ;
                          |     knora-base:isDeleted              false .
                          |""".stripMargin,
    )

  private val dateValuesStage2 = suite("Stage 2 — DateValue → JDN")(
    test("day-precision range") {
      runDateStage2(
        inner = s""""${knoraApi}dateValueHasCalendar":  { "@type": "${xsd}string",  "@value": "GREGORIAN" },
                   |    "${knoraApi}dateValueHasStartYear":  { "@type": "${xsd}integer", "@value": 1800 },
                   |    "${knoraApi}dateValueHasStartMonth": { "@type": "${xsd}integer", "@value": 1 },
                   |    "${knoraApi}dateValueHasStartDay":   { "@type": "${xsd}integer", "@value": 2 },
                   |    "${knoraApi}dateValueHasStartEra":   { "@type": "${xsd}string",  "@value": "CE" },
                   |    "${knoraApi}dateValueHasEndYear":    { "@type": "${xsd}integer", "@value": 1900 },
                   |    "${knoraApi}dateValueHasEndMonth":   { "@type": "${xsd}integer", "@value": 3 },
                   |    "${knoraApi}dateValueHasEndDay":     { "@type": "${xsd}integer", "@value": 4 },
                   |    "${knoraApi}dateValueHasEndEra":     { "@type": "${xsd}string",  "@value": "CE" }""".stripMargin,
        startJDN = 2378498,
        endJDN = 2415083,
        startPrecision = "DAY",
        endPrecision = "DAY",
        dateString = "GREGORIAN:1800-01-02 CE:1900-03-04 CE",
      )
    },
    test("month-precision range (no day fields)") {
      runDateStage2(
        inner = s""""${knoraApi}dateValueHasCalendar":  { "@type": "${xsd}string",  "@value": "GREGORIAN" },
                   |    "${knoraApi}dateValueHasStartYear":  { "@type": "${xsd}integer", "@value": 1800 },
                   |    "${knoraApi}dateValueHasStartMonth": { "@type": "${xsd}integer", "@value": 3 },
                   |    "${knoraApi}dateValueHasStartEra":   { "@type": "${xsd}string",  "@value": "CE" },
                   |    "${knoraApi}dateValueHasEndYear":    { "@type": "${xsd}integer", "@value": 1900 },
                   |    "${knoraApi}dateValueHasEndMonth":   { "@type": "${xsd}integer", "@value": 5 },
                   |    "${knoraApi}dateValueHasEndEra":     { "@type": "${xsd}string",  "@value": "CE" }""".stripMargin,
        startJDN = 2378556,
        endJDN = 2415171,
        startPrecision = "MONTH",
        endPrecision = "MONTH",
        dateString = "GREGORIAN:1800-03 CE:1900-05 CE",
      )
    },
    test("year-precision range (no month or day fields)") {
      runDateStage2(
        inner = s""""${knoraApi}dateValueHasCalendar":  { "@type": "${xsd}string",  "@value": "GREGORIAN" },
                   |    "${knoraApi}dateValueHasStartYear":  { "@type": "${xsd}integer", "@value": 1800 },
                   |    "${knoraApi}dateValueHasStartEra":   { "@type": "${xsd}string",  "@value": "CE" },
                   |    "${knoraApi}dateValueHasEndYear":    { "@type": "${xsd}integer", "@value": 1900 },
                   |    "${knoraApi}dateValueHasEndEra":     { "@type": "${xsd}string",  "@value": "CE" }""".stripMargin,
        startJDN = 2378497,
        endJDN = 2415385,
        startPrecision = "YEAR",
        endPrecision = "YEAR",
        dateString = "GREGORIAN:1800 CE:1900 CE",
      )
    },
    test("single date (equal start and end) collapses to one date") {
      runDateStage2(
        inner = s""""${knoraApi}dateValueHasCalendar":  { "@type": "${xsd}string",  "@value": "GREGORIAN" },
                   |    "${knoraApi}dateValueHasStartYear":  { "@type": "${xsd}integer", "@value": 1800 },
                   |    "${knoraApi}dateValueHasStartMonth": { "@type": "${xsd}integer", "@value": 1 },
                   |    "${knoraApi}dateValueHasStartDay":   { "@type": "${xsd}integer", "@value": 2 },
                   |    "${knoraApi}dateValueHasStartEra":   { "@type": "${xsd}string",  "@value": "CE" },
                   |    "${knoraApi}dateValueHasEndYear":    { "@type": "${xsd}integer", "@value": 1800 },
                   |    "${knoraApi}dateValueHasEndMonth":   { "@type": "${xsd}integer", "@value": 1 },
                   |    "${knoraApi}dateValueHasEndDay":     { "@type": "${xsd}integer", "@value": 2 },
                   |    "${knoraApi}dateValueHasEndEra":     { "@type": "${xsd}string",  "@value": "CE" }""".stripMargin,
        startJDN = 2378498,
        endJDN = 2378498,
        startPrecision = "DAY",
        endPrecision = "DAY",
        dateString = "GREGORIAN:1800-01-02 CE",
      )
    },
    test("Gregorian BCE year-precision date") {
      runDateStage2(
        inner = s""""${knoraApi}dateValueHasCalendar":  { "@type": "${xsd}string",  "@value": "GREGORIAN" },
                   |    "${knoraApi}dateValueHasStartYear": { "@type": "${xsd}integer", "@value": 44 },
                   |    "${knoraApi}dateValueHasStartEra":  { "@type": "${xsd}string",  "@value": "BCE" },
                   |    "${knoraApi}dateValueHasEndYear":   { "@type": "${xsd}integer", "@value": 44 },
                   |    "${knoraApi}dateValueHasEndEra":    { "@type": "${xsd}string",  "@value": "BCE" }""".stripMargin,
        startJDN = 1705355,
        endJDN = 1705719,
        startPrecision = "YEAR",
        endPrecision = "YEAR",
        dateString = "GREGORIAN:0044 BCE",
      )
    },
    test("Gregorian mixed-precision range (day start, year end)") {
      runDateStage2(
        inner = s""""${knoraApi}dateValueHasCalendar":  { "@type": "${xsd}string",  "@value": "GREGORIAN" },
                   |    "${knoraApi}dateValueHasStartYear":  { "@type": "${xsd}integer", "@value": 1800 },
                   |    "${knoraApi}dateValueHasStartMonth": { "@type": "${xsd}integer", "@value": 1 },
                   |    "${knoraApi}dateValueHasStartDay":   { "@type": "${xsd}integer", "@value": 2 },
                   |    "${knoraApi}dateValueHasStartEra":   { "@type": "${xsd}string",  "@value": "CE" },
                   |    "${knoraApi}dateValueHasEndYear":    { "@type": "${xsd}integer", "@value": 1900 },
                   |    "${knoraApi}dateValueHasEndEra":     { "@type": "${xsd}string",  "@value": "CE" }""".stripMargin,
        startJDN = 2378498,
        endJDN = 2415385,
        startPrecision = "DAY",
        endPrecision = "YEAR",
        dateString = "GREGORIAN:1800-01-02 CE:1900 CE",
      )
    },
    test("Julian day-precision date") {
      runDateStage2(
        inner = s""""${knoraApi}dateValueHasCalendar":  { "@type": "${xsd}string",  "@value": "JULIAN" },
                   |    "${knoraApi}dateValueHasStartYear":  { "@type": "${xsd}integer", "@value": 1800 },
                   |    "${knoraApi}dateValueHasStartMonth": { "@type": "${xsd}integer", "@value": 1 },
                   |    "${knoraApi}dateValueHasStartDay":   { "@type": "${xsd}integer", "@value": 1 },
                   |    "${knoraApi}dateValueHasStartEra":   { "@type": "${xsd}string",  "@value": "CE" },
                   |    "${knoraApi}dateValueHasEndYear":    { "@type": "${xsd}integer", "@value": 1800 },
                   |    "${knoraApi}dateValueHasEndMonth":   { "@type": "${xsd}integer", "@value": 1 },
                   |    "${knoraApi}dateValueHasEndDay":     { "@type": "${xsd}integer", "@value": 1 },
                   |    "${knoraApi}dateValueHasEndEra":     { "@type": "${xsd}string",  "@value": "CE" }""".stripMargin,
        startJDN = 2378508,
        endJDN = 2378508,
        startPrecision = "DAY",
        endPrecision = "DAY",
        dateString = "JULIAN:1800-01-01 CE",
        calendar = "JULIAN",
      )
    },
    test("Islamic day-precision date") {
      runDateStage2(
        inner = s""""${knoraApi}dateValueHasCalendar":  { "@type": "${xsd}string",  "@value": "ISLAMIC" },
                   |    "${knoraApi}dateValueHasStartYear":  { "@type": "${xsd}integer", "@value": 1000 },
                   |    "${knoraApi}dateValueHasStartMonth": { "@type": "${xsd}integer", "@value": 1 },
                   |    "${knoraApi}dateValueHasStartDay":   { "@type": "${xsd}integer", "@value": 1 },
                   |    "${knoraApi}dateValueHasEndYear":    { "@type": "${xsd}integer", "@value": 1000 },
                   |    "${knoraApi}dateValueHasEndMonth":   { "@type": "${xsd}integer", "@value": 1 },
                   |    "${knoraApi}dateValueHasEndDay":     { "@type": "${xsd}integer", "@value": 1 }""".stripMargin,
        startJDN = 2302452,
        endJDN = 2302452,
        startPrecision = "DAY",
        endPrecision = "DAY",
        dateString = "ISLAMIC:1000-01-01",
        calendar = "ISLAMIC",
      )
    },
  )

  private val linkValuesStage2 = suite("Stage 2 — LinkValue reification")(
    test("reifies the LinkValue, adds the direct-link triple, refCount and valueHasString") {
      val target = "http://rdfh.ch/9999/CV9Lea7hSESPWPuILr8dyw"
      runTransformStage2(
        jsonLd = resourceWithValueJsonLd(
          valueProp = s"${onto}testHasLinkToValue",
          valueClass = s"${knoraApi}LinkValue",
          inner = s""""${knoraApi}linkValueHasTargetIri": { "@id": "$target" }""",
        ),
        expectedTurtle = s"""
                            | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                            | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
                            | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
                            | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
                            | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                            |
                            | <$resourceIri>
                            |     a                            onto:Example ;
                            |     rdfs:label                   "test" ;
                            |     onto:testHasLinkToValue      <$valueIri> ;
                            |     onto:testHasLinkTo           <$target> ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:attachedToProject <${ctx.attachedToProject.id.value}> ;
                            |     knora-base:hasPermissions    "$defaultDoap" ;
                            |     knora-base:creationDate      "$knownInstant"^^xsd:dateTime ;
                            |     knora-base:isDeleted         false .
                            |
                            | <$valueIri>
                            |     a                            knora-base:LinkValue ;
                            |     rdf:subject                  <$resourceIri> ;
                            |     rdf:predicate                onto:testHasLinkTo ;
                            |     rdf:object                   <$target> ;
                            |     knora-base:valueHasRefCount  1 ;
                            |     knora-base:valueHasString    "$target" ;
                            |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
                            |     knora-base:hasPermissions    "$defaultDoap" ;
                            |     knora-base:valueCreationDate "$knownInstant"^^xsd:dateTime ;
                            |     knora-base:valueHasUUID      "${valueIri.valueId}" ;
                            |     knora-base:isDeleted         false .
                            |""".stripMargin,
      )
    },
  )

  private val textValueTypeStage2 = suite("Stage 2 — hasTextValueType")(
    test("tags a simple (non-XML) TextValue as UnformattedText") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testSimpleText",
          s"${knoraApi}TextValue",
          s""""${knoraApi}valueAsString": { "@type": "${xsd}string", "@value": "Text" }""",
        ),
        expectedStage2SingleValue(
          "testSimpleText",
          "TextValue",
          "knora-base:hasTextValueType knora-base:UnformattedText",
          "Text",
        ),
      )
    },
  )

  // ---- Standoff mapping stub: a hermetic standard mapping covering the tags the standoff fixtures use ----

  private val standoffPrefix         = "http://www.knora.org/ontology/standoff#"
  private val standoffRootTag        = standoffPrefix + "StandoffRootTag"
  private val standoffParaTag        = standoffPrefix + "StandoffParagraphTag"
  private val standoffBoldTag        = standoffPrefix + "StandoffBoldTag"
  private val standoffLinkTag        = KnoraBase.StandoffLinkTag
  private val standoffInternalRefTag = KnoraBase.StandoffInternalReferenceTag

  private def xmlTag(name: String, cls: String, sep: Boolean, dataType: Option[XMLStandoffDataTypeClass] = None) =
    XMLTag(name, XMLTagToStandoffClass(cls, Map.empty, dataType), separatorRequired = sep)

  private val standardMapping: MappingXMLtoStandoff =
    MappingXMLtoStandoff(
      namespace = Map(
        "noNamespace" -> Map(
          "text"   -> Map("noClass" -> xmlTag("text", standoffRootTag, sep = false)),
          "p"      -> Map("noClass" -> xmlTag("p", standoffParaTag, sep = true)),
          "strong" -> Map("noClass" -> xmlTag("strong", standoffBoldTag, sep = false)),
          "a"      -> Map(
            "salsah-link" -> xmlTag(
              "a",
              standoffLinkTag,
              sep = false,
              Some(XMLStandoffDataTypeClass(StandoffDataTypeClasses.StandoffLinkTag, "href")),
            ),
            "internal-link" -> xmlTag(
              "a",
              standoffInternalRefTag,
              sep = false,
              Some(XMLStandoffDataTypeClass(StandoffDataTypeClasses.StandoffInternalReferenceTag, "href")),
            ),
          ),
        ),
      ),
      defaultXSLTransformation = None,
    )

  private def standoffClassInfo(iri: String, dataType: Option[StandoffDataTypeClasses.Value]) = {
    val smartIri = StringFormatter.getInitializedTestInstance.toSmartIri(iri)
    smartIri -> ReadClassInfoV2(
      entityInfoContent = ClassInfoContentV2(classIri = smartIri, ontologySchema = InternalSchema),
      allBaseClasses = Seq.empty,
      isStandoffClass = true,
      standoffDataType = dataType,
    )
  }

  private val standardMappingEntities: StandoffEntityInfoGetResponseV2 =
    StandoffEntityInfoGetResponseV2(
      standoffClassInfoMap = Map(
        standoffClassInfo(standoffRootTag, None),
        standoffClassInfo(standoffParaTag, None),
        standoffClassInfo(standoffBoldTag, None),
        standoffClassInfo(standoffLinkTag, Some(StandoffDataTypeClasses.StandoffLinkTag)),
        standoffClassInfo(standoffInternalRefTag, Some(StandoffDataTypeClasses.StandoffInternalReferenceTag)),
      ),
      standoffPropertyInfoMap = Map.empty,
    )

  private val standardMappingResponse =
    GetMappingResponseV2(StandoffMappingIri.StandardMapping, standardMapping, standardMappingEntities)

  private val standoffMappingServiceStub: ULayer[StandoffMappingService] =
    StandoffMappingServiceInMemory.layer(StandoffMappingIri.StandardMapping -> standardMappingResponse)

  private val standardMappingIri = "http://rdfh.ch/standoff/mappings/StandardMapping"

  /** Wraps a rich-text value: `xmlEscaped` is the XML with its double quotes already escaped for the JSON string. */
  private def richtextJsonLd(xmlEscaped: String, mappingIri: String = standardMappingIri) =
    resourceWithValueJsonLd(
      s"${onto}testRichtext",
      s"${knoraApi}TextValue",
      s""""${knoraApi}textValueAsXml": { "@type": "${xsd}string", "@value": "$xmlEscaped" },
         |    "${knoraApi}textValueHasMapping": { "@id": "$mappingIri" }""".stripMargin,
    )

  private val simpleRichtextXml = "<?xml version=\\\"1.0\\\" encoding=\\\"UTF-8\\\"?>\\n<text>Text</text>"

  private def transformStage2Exit(jsonLd: String) =
    ZIO.scoped {
      for {
        inputPath <- ZIO.acquireRelease(writeTempFile(".jsonld", jsonLd).orDie)(deleteIfExists)
        _         <- TestClock.setTime(knownInstant)
        exit      <- transformer(_.toKnoraBaseWithSets(inputPath, ctx).map(_.data)).exit
      } yield exit
    }

  private def assertRejected(jsonLd: String, substring: String) =
    transformStage2Exit(jsonLd).map {
      case Exit.Failure(cause) => assertTrue(cause.failureOption.exists(_.message.contains(substring)))
      case Exit.Success(_)     => assertTrue(false)
    }

  private val standoffStage2 = suite("Stage 2 — rich text to standoff")(
    test("converts a rich-text value to standoff (tag nodes, valueHasStandoff, mapping, plain-text projection)") {
      runTransformStage2(
        richtextJsonLd(simpleRichtextXml),
        expectedTurtle =
          s"""
             | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
             | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
             | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
             | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
             | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             | PREFIX standoff:   <http://www.knora.org/ontology/standoff#>
             |
             | <$resourceIri>
             |     a                            onto:Example ;
             |     rdfs:label                   "test" ;
             |     onto:testRichtext            <$valueIri> ;
             |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
             |     knora-base:attachedToProject <${ctx.attachedToProject.id.value}> ;
             |     knora-base:hasPermissions    "$defaultDoap" ;
             |     knora-base:creationDate      "$knownInstant"^^xsd:dateTime ;
             |     knora-base:isDeleted         false .
             |
             | <$valueIri>
             |     a                                        knora-base:TextValue ;
             |     knora-base:valueHasString                "Text" ;
             |     knora-base:valueHasXml                   "<?xml version=\\"1.0\\" encoding=\\"UTF-8\\"?>\\n<text>Text</text>" ;
             |     knora-base:valueHasMapping               <http://rdfh.ch/standoff/mappings/StandardMapping> ;
             |     knora-base:hasTextValueType              knora-base:FormattedText ;
             |     knora-base:valueHasMaxStandoffStartIndex 0 ;
             |     knora-base:valueHasStandoff              <$valueIri/standoff/0> ;
             |     knora-base:attachedToUser                <${ctx.attachedToUser.userIri.value}> ;
             |     knora-base:hasPermissions                "$defaultDoap" ;
             |     knora-base:valueCreationDate             "$knownInstant"^^xsd:dateTime ;
             |     knora-base:valueHasUUID                  "${valueIri.valueId}" ;
             |     knora-base:isDeleted                     false .
             |
             | <$valueIri/standoff/0>
             |     a                                  standoff:StandoffRootTag ;
             |     knora-base:standoffTagHasStart      0 ;
             |     knora-base:standoffTagHasEnd        4 ;
             |     knora-base:standoffTagHasStartIndex 0 ;
             |     knora-base:standoffTagHasUUID       "${UuidUtil.base64Encode(new UUID(0L, 1L))}" .
             |""".stripMargin,
      )
    },
    test("stores exactly one valueHasXml, rendered from the stored valueHasString and standoff") {
      for {
        m   <- transformStage2Model(richtextJsonLd(richtextXml("<p>text <strong>bold</strong></p>")))
        xmls = objectsOf(m, valueIri.toString, KnoraBase.ValueHasXml)
        text = objectsOf(m, valueIri.toString, KnoraBase.ValueHasString)
      } yield assertTrue(
        xmls.size == 1,
        text.size == 1,
        xmls.head.nonEmpty,
        xmls.head.contains("<strong>bold</strong>"),
      )
    },
    test("resolves a standoff internal reference to the target standoff tag's node IRI") {
      val xml = richtextXml(anchor("anchor1", "bold") + " " + internalLink("anchor1", "ref"))
      for {
        m          <- transformStage2Model(richtextJsonLd(xml))
        refTargets  = m.listObjectsOfProperty(m.getProperty(KnoraBase.StandoffTagHasInternalReference)).asScala.toList
        anchorNodes = m
                        .listStatements(null, m.getProperty(KnoraBase.StandoffTagHasOriginalXMLID), null)
                        .asScala
                        .filter(_.getObject.asLiteral.getLexicalForm == "anchor1")
                        .map(_.getSubject.getURI)
                        .toList
      } yield assertTrue(
        refTargets.size == 1,
        refTargets.head.isURIResource,
        anchorNodes.size == 1,
        // The reference resolves to the anchor tag's node IRI (a valueIri/standoff/* IRI), never a relative file:// IRI.
        refTargets.head.asResource.getURI == anchorNodes.head,
        anchorNodes.head.startsWith(s"$valueIri/standoff/"),
      )
    },
    test("converts nested formatting to a multi-level standoff tree with resolved parent IRIs") {
      runTransformStage2(
        richtextJsonLd(richtextXml("<p>text <strong>bold</strong></p>")),
        expectedTurtle =
          s"""
             | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
             | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
             | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
             | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
             | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             | PREFIX standoff:   <http://www.knora.org/ontology/standoff#>
             |
             | <$resourceIri>
             |     a                            onto:Example ;
             |     rdfs:label                   "test" ;
             |     onto:testRichtext            <$valueIri> ;
             |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
             |     knora-base:attachedToProject <${ctx.attachedToProject.id.value}> ;
             |     knora-base:hasPermissions    "$defaultDoap" ;
             |     knora-base:creationDate      "$knownInstant"^^xsd:dateTime ;
             |     knora-base:isDeleted         false .
             |
             | <$valueIri>
             |     a                                        knora-base:TextValue ;
             |     knora-base:valueHasString                "text bold${StringFormatter.INFORMATION_SEPARATOR_TWO}" ;
             |     knora-base:valueHasXml                   "<?xml version=\\"1.0\\" encoding=\\"UTF-8\\"?>\\n<text><p>text <strong>bold</strong></p></text>" ;
             |     knora-base:valueHasMapping               <http://rdfh.ch/standoff/mappings/StandardMapping> ;
             |     knora-base:hasTextValueType              knora-base:FormattedText ;
             |     knora-base:valueHasMaxStandoffStartIndex 2 ;
             |     knora-base:valueHasStandoff              <$valueIri/standoff/0>, <$valueIri/standoff/1>, <$valueIri/standoff/2> ;
             |     knora-base:attachedToUser                <${ctx.attachedToUser.userIri.value}> ;
             |     knora-base:hasPermissions                "$defaultDoap" ;
             |     knora-base:valueCreationDate             "$knownInstant"^^xsd:dateTime ;
             |     knora-base:valueHasUUID                  "${valueIri.valueId}" ;
             |     knora-base:isDeleted                     false .
             |
             | <$valueIri/standoff/0>
             |     a                                  standoff:StandoffRootTag ;
             |     knora-base:standoffTagHasStart      0 ;
             |     knora-base:standoffTagHasEnd        10 ;
             |     knora-base:standoffTagHasStartIndex 0 ;
             |     knora-base:standoffTagHasUUID       "${UuidUtil.base64Encode(new UUID(0L, 1L))}" .
             |
             | <$valueIri/standoff/1>
             |     a                                    standoff:StandoffParagraphTag ;
             |     knora-base:standoffTagHasStart       0 ;
             |     knora-base:standoffTagHasEnd         9 ;
             |     knora-base:standoffTagHasStartIndex  1 ;
             |     knora-base:standoffTagHasStartParent <$valueIri/standoff/0> ;
             |     knora-base:standoffTagHasUUID        "${UuidUtil.base64Encode(new UUID(0L, 2L))}" .
             |
             | <$valueIri/standoff/2>
             |     a                                    standoff:StandoffBoldTag ;
             |     knora-base:standoffTagHasStart       5 ;
             |     knora-base:standoffTagHasEnd         9 ;
             |     knora-base:standoffTagHasStartIndex  2 ;
             |     knora-base:standoffTagHasStartParent <$valueIri/standoff/1> ;
             |     knora-base:standoffTagHasUUID        "${UuidUtil.base64Encode(new UUID(0L, 3L))}" .
             |""".stripMargin,
      )
    },
    test("rejects a text value referencing a non-standard mapping") {
      assertRejected(
        richtextJsonLd(simpleRichtextXml, mappingIri = "http://rdfh.ch/standoff/mappings/CustomMapping"),
        "custom mapping",
      )
    },
    test("rejects malformed XML") {
      assertRejected(richtextJsonLd("not valid xml <<<"), "Failed to restructure")
    },
    test("rejects a salsah-link whose href is not a valid resource IRI") {
      assertRejected(
        richtextJsonLd(richtextXml(salsahLink("not-a-valid-iri", "link"))),
        "Invalid standoff resource reference",
      )
    },
    test("rejects a rich-text TextValue that has more than one incoming edge") {
      assertRejected(twoEdgeTextValueJsonLd, "must have exactly one incoming edge")
    },
    test("a minted standoff-tag IRI is not classified as a ValueIri (D4 collision guard)") {
      assertTrue(ValueIri.from(s"$valueIri/standoff/0").isLeft)
    },
    test("rejects a rich-text TextValue that has no incoming edge") {
      assertRejected(orphanTextValueJsonLd, "must have exactly one incoming edge")
    },
    test("leaves a TextValue with neither valueHasString nor textValueAsXml untouched by the standoff pass") {
      for {
        model <- transformStage2Model(bareTextValueJsonLd)
      } yield assertTrue(
        objectsOf(model, valueIri.value, KnoraBase.ValueHasStandoff).isEmpty,
        objectsOf(model, valueIri.value, KnoraBase.ValueHasMapping).isEmpty,
        objectsOf(model, valueIri.value, KnoraBase.HasTextValueType) == List(KnoraBase.UnformattedText),
      )
    },
  )

  // ---- Standoff-link (salsah-link) fixtures + model-query helpers ----

  private val linkTarget  = "http://rdfh.ch/9999/CV9Lea7hSESPWPuILr8dyw"
  private val linkTargetA = "http://rdfh.ch/9999/AAAAAAAAAAAAAAAAAAAAAA"
  private val linkTargetB = "http://rdfh.ch/9999/BBBBBBBBBBBBBBBBBBBBBB"

  private def salsahLink(target: String, label: String) =
    s"<a class=\\\"salsah-link\\\" href=\\\"$target\\\">$label</a>"
  private def internalLink(targetId: String, label: String) =
    s"<a class=\\\"internal-link\\\" href=\\\"#$targetId\\\">$label</a>"
  private def anchor(id: String, label: String) =
    s"<strong id=\\\"$id\\\">$label</strong>"
  private def richtextXml(body: String) = s"<?xml version=\\\"1.0\\\" encoding=\\\"UTF-8\\\"?><text>$body</text>"

  /** A one-resource payload with two rich-text values on `onto:testRichtext`. */
  private def twoRichtextJsonLd(xml1: String, xml2: String) =
    s"""
       |[{
       |  "@id": "$resourceIri",
       |  "@type": "${onto}Example",
       |  "rdfs:label": "test",
       |  "${onto}testRichtext": [
       |    { "@id": "$valueIri",  "@type": "${knoraApi}TextValue",
       |      "${knoraApi}textValueAsXml": { "@type": "${xsd}string", "@value": "$xml1" },
       |      "${knoraApi}textValueHasMapping": { "@id": "$standardMappingIri" } },
       |    { "@id": "$valueIri2", "@type": "${knoraApi}TextValue",
       |      "${knoraApi}textValueAsXml": { "@type": "${xsd}string", "@value": "$xml2" },
       |      "${knoraApi}textValueHasMapping": { "@id": "$standardMappingIri" } }
       |  ],
       |  "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" }
       |}]""".stripMargin

  /** A one-resource payload with a user LinkValue and a rich-text value carrying a salsah-link, both to `target`. */
  private def userLinkAndRichtextJsonLd(target: String) =
    s"""
       |[{
       |  "@id": "$resourceIri",
       |  "@type": "${onto}Example",
       |  "rdfs:label": "test",
       |  "${onto}testHasLinkToValue": { "@id": "$valueIri2", "@type": "${knoraApi}LinkValue",
       |    "${knoraApi}linkValueHasTargetIri": { "@id": "$target" } },
       |  "${onto}testRichtext": { "@id": "$valueIri", "@type": "${knoraApi}TextValue",
       |    "${knoraApi}textValueAsXml": { "@type": "${xsd}string", "@value": "${richtextXml(
        salsahLink(target, "link"),
      )}" },
       |    "${knoraApi}textValueHasMapping": { "@id": "$standardMappingIri" } },
       |  "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" }
       |}]""".stripMargin

  /** Two resources whose `testRichtext` both point at the same value IRI, giving that TextValue two incoming edges. */
  private def twoEdgeTextValueJsonLd =
    s"""
       |[
       |  { "@id": "$resourceIri", "@type": "${onto}Example", "rdfs:label": "test",
       |    "${onto}testRichtext": { "@id": "$valueIri", "@type": "${knoraApi}TextValue",
       |      "${knoraApi}textValueAsXml": { "@type": "${xsd}string", "@value": "$simpleRichtextXml" },
       |      "${knoraApi}textValueHasMapping": { "@id": "$standardMappingIri" } },
       |    "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" } },
       |  { "@id": "$resourceIri2", "@type": "${onto}Example", "rdfs:label": "test2",
       |    "${onto}testRichtext": { "@id": "$valueIri" },
       |    "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" } }
       |]""".stripMargin

  /** A payload whose sole node is the value itself — a rich-text TextValue with no resource referencing it. */
  private def orphanTextValueJsonLd =
    s"""
       |[{
       |  "@id": "$valueIri",
       |  "@type": "${knoraApi}TextValue",
       |  "${knoraApi}textValueAsXml": { "@type": "${xsd}string", "@value": "$simpleRichtextXml" },
       |  "${knoraApi}textValueHasMapping": { "@id": "$standardMappingIri" }
       |}]""".stripMargin

  /** A resource carrying a TextValue with neither `valueHasString` nor `textValueAsXml` (structurally incomplete). */
  private def bareTextValueJsonLd =
    s"""
       |[{
       |  "@id": "$resourceIri",
       |  "@type": "${onto}Example",
       |  "rdfs:label": "test",
       |  "${onto}testRichtext": { "@id": "$valueIri", "@type": "${knoraApi}TextValue" },
       |  "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" }
       |}]""".stripMargin

  private def transformStage2Model(jsonLd: String) =
    ZIO.scoped {
      for {
        inputPath  <- ZIO.acquireRelease(writeTempFile(".jsonld", jsonLd).orDie)(deleteIfExists)
        _          <- TestClock.setTime(knownInstant)
        outputPath <- transformer(_.toKnoraBaseWithSets(inputPath, ctx).map(_.data))
        actualNQ   <- ZIO.attempt(new String(Files.readAllBytes(outputPath), StandardCharsets.UTF_8))
        dataset    <- DatasetOps.from(actualNQ, Lang.NQUADS).mapError(new RuntimeException(_))
      } yield dataset.getNamedModel(dataNamedGraph)
    }

  private def objectsOf(m: Model, subject: String, prop: String): List[String] =
    m.listObjectsOfProperty(m.getResource(subject), m.getProperty(prop)).asScala.map(_.toString).toList

  private def intProp(m: Model, subject: String, prop: String): Int =
    m.getResource(subject).getRequiredProperty(m.getProperty(prop)).getInt

  private def standoffLinkValues(m: Model): List[String] =
    objectsOf(m, resourceIri.value, KnoraBase.HasStandoffLinkToValue)

  private def linkValueForTarget(m: Model, target: String): String =
    standoffLinkValues(m).find(lv => objectsOf(m, lv, Rdf.Object).contains(target)).get

  private val standoffLinkStage2 = suite("Stage 2 — standoff-link LinkValues")(
    test("emits a system hasStandoffLinkTo LinkValue for a salsah-link (refCount 1)") {
      runTransformStage2(
        richtextJsonLd(richtextXml(salsahLink(linkTarget, "link"))),
        expectedTurtle =
          s"""
             | PREFIX rdf:         <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
             | PREFIX rdfs:        <http://www.w3.org/2000/01/rdf-schema#>
             | PREFIX xsd:         <http://www.w3.org/2001/XMLSchema#>
             | PREFIX onto:        <http://www.knora.org/ontology/9999/onto#>
             | PREFIX knora-base:  <http://www.knora.org/ontology/knora-base#>
             | PREFIX knora-admin: <http://www.knora.org/ontology/knora-admin#>
             | PREFIX standoff:    <http://www.knora.org/ontology/standoff#>
             |
             | <$resourceIri>
             |     a                                 onto:Example ;
             |     rdfs:label                        "test" ;
             |     onto:testRichtext                 <$valueIri> ;
             |     knora-base:hasStandoffLinkTo      <$linkTarget> ;
             |     knora-base:hasStandoffLinkToValue <$resourceIri/values/1> ;
             |     knora-base:attachedToUser         <${ctx.attachedToUser.userIri.value}> ;
             |     knora-base:attachedToProject      <${ctx.attachedToProject.id.value}> ;
             |     knora-base:hasPermissions         "$defaultDoap" ;
             |     knora-base:creationDate           "$knownInstant"^^xsd:dateTime ;
             |     knora-base:isDeleted              false .
             |
             | <$valueIri>
             |     a                                        knora-base:TextValue ;
             |     knora-base:valueHasString                "link" ;
             |     knora-base:valueHasXml                   "<?xml version=\\"1.0\\" encoding=\\"UTF-8\\"?>\\n<text><a href=\\"$linkTarget\\" class=\\"salsah-link\\">link</a></text>" ;
             |     knora-base:valueHasMapping               <http://rdfh.ch/standoff/mappings/StandardMapping> ;
             |     knora-base:hasTextValueType              knora-base:FormattedText ;
             |     knora-base:valueHasMaxStandoffStartIndex 1 ;
             |     knora-base:valueHasStandoff              <$valueIri/standoff/0>, <$valueIri/standoff/1> ;
             |     knora-base:attachedToUser                <${ctx.attachedToUser.userIri.value}> ;
             |     knora-base:hasPermissions                "$defaultDoap" ;
             |     knora-base:valueCreationDate             "$knownInstant"^^xsd:dateTime ;
             |     knora-base:valueHasUUID                  "${valueIri.valueId}" ;
             |     knora-base:isDeleted                     false .
             |
             | <$valueIri/standoff/0>
             |     a                                  standoff:StandoffRootTag ;
             |     knora-base:standoffTagHasStart      0 ;
             |     knora-base:standoffTagHasEnd        4 ;
             |     knora-base:standoffTagHasStartIndex 0 ;
             |     knora-base:standoffTagHasUUID       "${UuidUtil.base64Encode(new UUID(0L, 1L))}" .
             |
             | <$valueIri/standoff/1>
             |     a                                    knora-base:StandoffLinkTag ;
             |     knora-base:standoffTagHasStart       0 ;
             |     knora-base:standoffTagHasEnd         4 ;
             |     knora-base:standoffTagHasStartIndex  1 ;
             |     knora-base:standoffTagHasStartParent <$valueIri/standoff/0> ;
             |     knora-base:standoffTagHasUUID        "${UuidUtil.base64Encode(new UUID(0L, 2L))}" ;
             |     knora-base:standoffTagHasLink        <$linkTarget> .
             |
             | <$resourceIri/values/1>
             |     a                            knora-base:LinkValue ;
             |     rdf:subject                  <$resourceIri> ;
             |     rdf:predicate                knora-base:hasStandoffLinkTo ;
             |     rdf:object                   <$linkTarget> ;
             |     knora-base:valueHasString    "$linkTarget" ;
             |     knora-base:valueHasRefCount  1 ;
             |     knora-base:isDeleted         false ;
             |     knora-base:valueCreationDate "$knownInstant"^^xsd:dateTime ;
             |     knora-base:attachedToUser    knora-admin:SystemUser ;
             |     knora-base:hasPermissions    "CR knora-admin:SystemUser|V knora-admin:UnknownUser" ;
             |     knora-base:valueHasUUID      "1" .
             |""".stripMargin,
      )
    },
    test("counts a target's refCount across the resource's text values") {
      for {
        m <- transformStage2Model(
               twoRichtextJsonLd(richtextXml(salsahLink(linkTarget, "a")), richtextXml(salsahLink(linkTarget, "b"))),
             )
      } yield assertTrue(
        standoffLinkValues(m).size == 1,
        objectsOf(m, resourceIri.value, KnoraBase.HasStandoffLinkTo) == List(linkTarget),
        intProp(m, standoffLinkValues(m).head, KnoraBase.ValueHasRefCount) == 2,
      )
    },
    test("collapses two links to one target within a single value to a refCount of 1") {
      for {
        m <- transformStage2Model(
               richtextJsonLd(richtextXml(salsahLink(linkTarget, "a") + " " + salsahLink(linkTarget, "b"))),
             )
      } yield assertTrue(
        standoffLinkValues(m).size == 1,
        intProp(m, standoffLinkValues(m).head, KnoraBase.ValueHasRefCount) == 1,
      )
    },
    test("mints one LinkValue per distinct target, in sorted-by-IRI order") {
      for {
        m <- transformStage2Model(
               richtextJsonLd(richtextXml(salsahLink(linkTargetB, "b") + " " + salsahLink(linkTargetA, "a"))),
             )
      } yield assertTrue(
        objectsOf(m, resourceIri.value, KnoraBase.HasStandoffLinkTo).toSet == Set(linkTargetA, linkTargetB),
        linkValueForTarget(m, linkTargetA) == s"$resourceIri/values/1",
        linkValueForTarget(m, linkTargetB) == s"$resourceIri/values/2",
        intProp(m, linkValueForTarget(m, linkTargetA), KnoraBase.ValueHasRefCount) == 1,
        intProp(m, linkValueForTarget(m, linkTargetB), KnoraBase.ValueHasRefCount) == 1,
      )
    },
    test("keeps a user link and a standoff link to the same target as separate LinkValues") {
      for {
        m <- transformStage2Model(userLinkAndRichtextJsonLd(linkTarget))
      } yield assertTrue(
        objectsOf(m, resourceIri.value, s"${internalOnto}testHasLinkTo") == List(linkTarget),
        objectsOf(m, resourceIri.value, KnoraBase.HasStandoffLinkTo) == List(linkTarget),
        standoffLinkValues(m).size == 1,
        intProp(m, standoffLinkValues(m).head, KnoraBase.ValueHasRefCount) == 1,
        intProp(m, valueIri2.value, KnoraBase.ValueHasRefCount) == 1,
      )
    },
    test("handles a self-referential salsah-link") {
      for {
        m <- transformStage2Model(richtextJsonLd(richtextXml(salsahLink(resourceIri.value, "self"))))
      } yield assertTrue(
        objectsOf(m, resourceIri.value, KnoraBase.HasStandoffLinkTo) == List(resourceIri.value),
        standoffLinkValues(m).size == 1,
        intProp(m, standoffLinkValues(m).head, KnoraBase.ValueHasRefCount) == 1,
      )
    },
  )

  private val graphHandling = suite("Stage 1 — @graph handling")(
    test("flattens @graph declarations from the payload (the target graph comes from the project)") {
      runTransform(
        jsonLd = s"""
                    |{
                    |  "@id": "http://example.org/ignored-graph",
                    |  "@graph": [{
                    |      "@id": "$resourceIri",
                    |      "@type": "${onto}Example",
                    |      "rdfs:label": "test"
                    |  }],
                    |  "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" }
                    |}""".stripMargin,
        expectedTurtle = s"""
                            | PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
                            | PREFIX onto: <http://www.knora.org/ontology/9999/onto#>
                            |
                            | <$resourceIri>
                            |     a          onto:Example ;
                            |     rdfs:label "test" .
                            |""".stripMargin,
      )
    },
    test("keeps a placeholder-sentinel license inside a @graph declaration") {
      val sentinel = PlaceholderIri.instance.value
      runTransform(
        jsonLd = s"""
                    |{
                    |  "@id": "http://example.org/ignored-graph",
                    |  "@graph": [{
                    |      "@id": "$resourceIri",
                    |      "${knoraApi}hasLicense": { "@id": "$sentinel" }
                    |  }]
                    |}""".stripMargin,
        expectedTurtle = s"""
                            | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                            |
                            | <$resourceIri> knora-base:hasLicense <$sentinel> .
                            |""".stripMargin,
      )
    },
  )

  // ---- Cross-emitter standoff equivalence ----
  // Checks that the import transformer's standoff RDF matches the canonical create-path emission
  // (InsertValueQueryBuilder.buildStandoffPatterns) for the same tags. standoffTagHasUUID is projected out: the
  // transformer mints a fresh UUID, while the create path keeps the parse-time UUID.

  /** Builds the canonical standoff RDF for `rawXml` through the create-path emitter, into a fresh Jena model. */
  private def canonicalStandoffModel(rawXml: String): Model = {
    val tws =
      StandoffTagUtilV2.convertXMLtoStandoffTagV2(
        rawXml,
        standardMappingResponse,
        acceptStandoffLinksToClientIDs = false,
      )
    val textValue = TextValueContentV2(
      ontologySchema = InternalSchema,
      maybeValueHasString = Some(tws.text),
      textValueType = TextValueType.FormattedText,
      standoff = tws.standoffTagV2,
      mappingIri = Some(StandoffMappingIri.StandardMapping),
    )
    val patterns =
      InsertValueQueryBuilder.buildStandoffPatterns(
        org.eclipse.rdf4j.sparqlbuilder.rdf.Rdf.iri(valueIri.value),
        textValue,
      )
    val insertData = patterns.map(_.getQueryString).mkString("INSERT DATA {\n", "\n", "\n}")
    val model      = ModelFactory.createDefaultModel()
    UpdateAction.parseExecute(insertData, model)
    model
  }

  /** Keeps only the standoff triples: the value's `valueHasStandoff` edges and its standoff-node subjects. */
  private def standoffSubgraph(model: Model): Model = {
    val out              = ModelFactory.createDefaultModel()
    val valueHasStandoff = model.createProperty(KnoraBase.ValueHasStandoff)
    val standoffPrefix   = s"${valueIri.value}/standoff/"
    model.listStatements().asScala.foreach { st =>
      val subject = st.getSubject
      val keep    = st.getPredicate == valueHasStandoff ||
        (subject.isURIResource && subject.getURI.startsWith(standoffPrefix))
      if (keep) { val _ = out.add(st) }
    }
    out
  }

  private def dropStandoffUuid(model: Model): Model = {
    val _ = model.removeAll(null, model.createProperty(KnoraBase.StandoffTagHasUUID), null)
    model
  }

  private val standoffEmissionEquivalence = suite("Stage 2 — standoff RDF equivalence with the create path")(
    test("transformer standoff RDF is isomorphic to InsertValueQueryBuilder for nested formatting") {
      val innerXml = "<p>text <strong>bold</strong></p>"
      val rawXml   = s"""<?xml version="1.0" encoding="UTF-8"?><text>$innerXml</text>"""
      for {
        model   <- transformStage2Model(richtextJsonLd(richtextXml(innerXml)))
        actual   = dropStandoffUuid(standoffSubgraph(model))
        expected = dropStandoffUuid(canonicalStandoffModel(rawXml))
      } yield assertTrue(actual.isIsomorphicWith(expected))
    },
  )

  /** Full expected `knora-base` graph for a single-value resource that carries no `valueHasString` (the `None` case). */
  private def expectedStage2ValueNoString(
    propLocalName: String,
    valueClass: String,
    valueContent: Option[String],
  ): String = {
    val contentTriple = valueContent.fold("")(c => s"$c ;\n     ")
    s"""
       | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
       | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
       | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
       | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
       | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
       |
       | <$resourceIri>
       |     a                            onto:Example ;
       |     rdfs:label                   "test" ;
       |     onto:$propLocalName          <$valueIri> ;
       |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
       |     knora-base:attachedToProject <${ctx.attachedToProject.id.value}> ;
       |     knora-base:hasPermissions    "$defaultDoap" ;
       |     knora-base:creationDate      "$knownInstant"^^xsd:dateTime ;
       |     knora-base:isDeleted         false .
       |
       | <$valueIri>
       |     a                            knora-base:$valueClass ;
       |     ${contentTriple}knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
       |     knora-base:hasPermissions    "$defaultDoap" ;
       |     knora-base:valueCreationDate "$knownInstant"^^xsd:dateTime ;
       |     knora-base:valueHasUUID      "${valueIri.valueId}" ;
       |     knora-base:isDeleted         false .
       |""".stripMargin
  }

  private val regionPreviewStage2 = suite("Stage 2 — RegionPreviewValue")(
    test("uses the region IRI as valueHasString") {
      val region = "http://rdfh.ch/9999/theRegion"
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testRegionPreview",
          s"${knoraApi}RegionPreviewValue",
          s""""${knoraApi}isRegionPreviewOf": { "@id": "$region" }""",
        ),
        expectedStage2SingleValue(
          "testRegionPreview",
          "RegionPreviewValue",
          s"knora-base:isRegionPreviewOf <$region>",
          region,
        ),
      )
    },
    test("without isRegionPreviewOf yields no valueHasString and no error") {
      val jsonLd =
        s"""
           |[{
           |    "@id": "$resourceIri",
           |    "@type": "${onto}Example",
           |    "rdfs:label": "test",
           |    "${onto}testRegionPreview": {
           |      "@id": "$valueIri",
           |      "@type": "${knoraApi}RegionPreviewValue"
           |    },
           |    "@context": {
           |       "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
           |    }
           |}]""".stripMargin
      runTransformStage2(jsonLd, expectedStage2ValueNoString("testRegionPreview", "RegionPreviewValue", None))
    },
  )

  private val geomStage2 = suite("Stage 2 — GeomValue")(
    test("renames geometryValueAsGeometry and derives valueHasString") {
      val geometry = s"""{\\"status\\":\\"active\\",\\"type\\":\\"rectangle\\"}"""
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testGeometry",
          s"${knoraApi}GeomValue",
          s""""${knoraApi}geometryValueAsGeometry": { "@type": "${xsd}string", "@value": "$geometry" }""",
        ),
        expectedStage2SingleValue(
          "testGeometry",
          "GeomValue",
          s"""knora-base:valueHasGeometry "$geometry"""",
          geometry,
        ),
      )
    },
  )

  private val expectedTwoGeolocationValues: String =
    s"""
       | PREFIX rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
       | PREFIX rdfs:       <http://www.w3.org/2000/01/rdf-schema#>
       | PREFIX xsd:        <http://www.w3.org/2001/XMLSchema#>
       | PREFIX onto:       <http://www.knora.org/ontology/9999/onto#>
       | PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
       |
       | <$resourceIri>
       |     a                            onto:Example ;
       |     rdfs:label                   "test" ;
       |     onto:testGeolocation         <$valueIri> ;
       |     onto:testGeolocation2        <$valueIri2> ;
       |     knora-base:attachedToUser    <${ctx.attachedToUser.userIri.value}> ;
       |     knora-base:attachedToProject <${ctx.attachedToProject.id.value}> ;
       |     knora-base:hasPermissions    "$defaultDoap" ;
       |     knora-base:creationDate      "$knownInstant"^^xsd:dateTime ;
       |     knora-base:isDeleted         false .
       |
       | <$valueIri>
       |     a                              knora-base:GeolocationValue ;
       |     knora-base:valueHasGeolocation "<http://www.opengis.net/def/crs/OGC/1.3/CRS84> POINT(8.550 47.37)" ;
       |     knora-base:attachedToUser      <${ctx.attachedToUser.userIri.value}> ;
       |     knora-base:hasPermissions      "$defaultDoap" ;
       |     knora-base:valueCreationDate   "$knownInstant"^^xsd:dateTime ;
       |     knora-base:valueHasUUID        "${valueIri.valueId}" ;
       |     knora-base:valueHasString      "8.550 47.37" ;
       |     knora-base:isDeleted           false .
       |
       | <$valueIri2>
       |     a                              knora-base:GeolocationValue ;
       |     knora-base:valueHasGeolocation "<http://www.opengis.net/def/crs/OGC/1.3/CRS84> POINT(1.0 2.0)" ;
       |     knora-base:attachedToUser      <${ctx.attachedToUser.userIri.value}> ;
       |     knora-base:hasPermissions      "$defaultDoap" ;
       |     knora-base:valueCreationDate   "$knownInstant"^^xsd:dateTime ;
       |     knora-base:valueHasUUID        "${valueIri2.valueId}" ;
       |     knora-base:valueHasString      "1.0 2.0" ;
       |     knora-base:isDeleted           false .
       |""".stripMargin

  private val geolocationStage2 = suite("Stage 2 — GeolocationValue")(
    test("a canonical literal is stored verbatim and valueHasString is the bare coordinates") {
      val literal = "<http://www.opengis.net/def/crs/OGC/1.3/CRS84> POINT(8.550 47.37)"
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testGeolocation",
          s"${knoraApi}GeolocationValue",
          s""""${knoraApi}geolocationValueAsGeolocation": { "@type": "${xsd}string", "@value": "$literal" }""",
        ),
        expectedStage2SingleValue(
          "testGeolocation",
          "GeolocationValue",
          s"""knora-base:valueHasGeolocation "$literal"""",
          "8.550 47.37",
        ),
      )
    },
    test("without geolocationValueAsGeolocation yields no valueHasString and no error") {
      val jsonLd =
        s"""
           |[{
           |    "@id": "$resourceIri",
           |    "@type": "${onto}Example",
           |    "rdfs:label": "test",
           |    "${onto}testGeolocation": {
           |      "@id": "$valueIri",
           |      "@type": "${knoraApi}GeolocationValue"
           |    },
           |    "@context": {
           |       "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
           |    }
           |}]""".stripMargin
      runTransformStage2(jsonLd, expectedStage2ValueNoString("testGeolocation", "GeolocationValue", None))
    },
    test("an untagged literal is stored CRS-tagged") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testGeolocation",
          s"${knoraApi}GeolocationValue",
          s""""${knoraApi}geolocationValueAsGeolocation": { "@type": "${xsd}string", "@value": "POINT(8.550 47.37)" }""",
        ),
        expectedStage2SingleValue(
          "testGeolocation",
          "GeolocationValue",
          s"""knora-base:valueHasGeolocation "<http://www.opengis.net/def/crs/OGC/1.3/CRS84> POINT(8.550 47.37)"""",
          "8.550 47.37",
        ),
      )
    },
    test("rejects an unsupported coordinate reference system") {
      val jsonLd = resourceWithValueJsonLd(
        s"${onto}testGeolocation",
        s"${knoraApi}GeolocationValue",
        s""""${knoraApi}geolocationValueAsGeolocation": { "@type": "${xsd}string", "@value": "<http://www.opengis.net/def/crs/EPSG/0/4326> POINT(8.55 47.37)" }""",
      )
      runTransformStage2Failure(jsonLd).map(exit =>
        assertTrue(messageOf(exit).contains("Unsupported coordinate reference system")),
      )
    },
    test("rejects a non-POINT geometry") {
      val jsonLd = resourceWithValueJsonLd(
        s"${onto}testGeolocation",
        s"${knoraApi}GeolocationValue",
        s""""${knoraApi}geolocationValueAsGeolocation": { "@type": "${xsd}string", "@value": "LINESTRING(8.55 47.37, 8.56 47.38)" }""",
      )
      runTransformStage2Failure(jsonLd).map(exit => assertTrue(messageOf(exit).contains("only POINT is accepted")))
    },
    test("rejects an out-of-range coordinate") {
      val jsonLd = resourceWithValueJsonLd(
        s"${onto}testGeolocation",
        s"${knoraApi}GeolocationValue",
        s""""${knoraApi}geolocationValueAsGeolocation": { "@type": "${xsd}string", "@value": "POINT(200 47.37)" }""",
      )
      runTransformStage2Failure(jsonLd).map(exit => assertTrue(messageOf(exit).contains("outside the valid range")))
    },
    test("rejects a value with more than one geolocationValueAsGeolocation literal") {
      val jsonLd = resourceWithValueJsonLd(
        s"${onto}testGeolocation",
        s"${knoraApi}GeolocationValue",
        s""""${knoraApi}geolocationValueAsGeolocation": [ { "@type": "${xsd}string", "@value": "POINT(8.550 47.37)" }, { "@type": "${xsd}string", "@value": "POINT(1.0 2.0)" } ]""",
      )
      runTransformStage2Failure(jsonLd).map(exit =>
        assertTrue(messageOf(exit).contains("expected exactly one valueHasGeolocation literal")),
      )
    },
    test("transforms multiple geolocation values in one resource, canonicalizing each independently") {
      val jsonLd =
        s"""
           |[{
           |    "@id": "$resourceIri",
           |    "@type": "${onto}Example",
           |    "rdfs:label": "test",
           |    "${onto}testGeolocation": {
           |      "@id": "$valueIri",
           |      "@type": "${knoraApi}GeolocationValue",
           |      "${knoraApi}geolocationValueAsGeolocation": { "@type": "${xsd}string", "@value": "POINT(8.550 47.37)" }
           |    },
           |    "${onto}testGeolocation2": {
           |      "@id": "$valueIri2",
           |      "@type": "${knoraApi}GeolocationValue",
           |      "${knoraApi}geolocationValueAsGeolocation": { "@type": "${xsd}string", "@value": "POINT(1.0 2.0)" }
           |    },
           |    "@context": {
           |       "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
           |    }
           |}]""".stripMargin
      runTransformStage2(jsonLd, expectedTwoGeolocationValues)
    },
    test("keeps a non-default CRS tag and derives the bare coordinates") {
      val literal = "<http://www.opengis.net/def/crs/EPSG/0/2056> POINT(2600000 1200000)"
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testGeolocation",
          s"${knoraApi}GeolocationValue",
          s""""${knoraApi}geolocationValueAsGeolocation": { "@type": "${xsd}string", "@value": "$literal" }""",
        ),
        expectedStage2SingleValue(
          "testGeolocation",
          "GeolocationValue",
          s"""knora-base:valueHasGeolocation "$literal"""",
          "2600000 1200000",
        ),
      )
    },
  )

  private val intervalStage2 = suite("Stage 2 — IntervalValue")(
    test("composes valueHasString from both bounds") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testInterval",
          s"${knoraApi}IntervalValue",
          s""""${knoraApi}intervalValueHasStart": { "@type": "${xsd}decimal", "@value": "1.5" },
             |    "${knoraApi}intervalValueHasEnd":   { "@type": "${xsd}decimal", "@value": "10.75" }""".stripMargin,
        ),
        expectedStage2SingleValue(
          "testInterval",
          "IntervalValue",
          s"""knora-base:valueHasIntervalStart "1.5"^^xsd:decimal ;
             |     knora-base:valueHasIntervalEnd   "10.75"^^xsd:decimal""".stripMargin,
          "1.5 - 10.75",
        ),
      )
    },
    test("with a missing end bound yields no valueHasString and no error") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testInterval",
          s"${knoraApi}IntervalValue",
          s""""${knoraApi}intervalValueHasStart": { "@type": "${xsd}decimal", "@value": "1.5" }""",
        ),
        expectedStage2ValueNoString(
          "testInterval",
          "IntervalValue",
          Some("""knora-base:valueHasIntervalStart "1.5"^^xsd:decimal"""),
        ),
      )
    },
    test("with a missing start bound yields no valueHasString and no error") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testInterval",
          s"${knoraApi}IntervalValue",
          s""""${knoraApi}intervalValueHasEnd": { "@type": "${xsd}decimal", "@value": "10.75" }""",
        ),
        expectedStage2ValueNoString(
          "testInterval",
          "IntervalValue",
          Some("""knora-base:valueHasIntervalEnd "10.75"^^xsd:decimal"""),
        ),
      )
    },
  )

  private val scalarCanonicalization = suite("Stage 2 — scalar canonicalization")(
    test("DecimalValue arriving as xsd:integer is re-typed to xsd:decimal, matching the create path") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testDecimal",
          s"${knoraApi}DecimalValue",
          s""""${knoraApi}decimalValueAsDecimal": { "@type": "${xsd}integer", "@value": "3" }""",
        ),
        expectedStage2SingleValue(
          "testDecimal",
          "DecimalValue",
          """knora-base:valueHasDecimal "3"^^xsd:decimal""",
          "3",
        ),
      )
    },
    test("DecimalValue in scientific notation canonicalizes to a plain xsd:decimal, matching the create path") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testDecimal",
          s"${knoraApi}DecimalValue",
          s""""${knoraApi}decimalValueAsDecimal": { "@type": "${xsd}decimal", "@value": "1E2" }""",
        ),
        expectedStage2SingleValue(
          "testDecimal",
          "DecimalValue",
          """knora-base:valueHasDecimal "100"^^xsd:decimal""",
          "100",
        ),
      )
    },
    test("IntervalValue bounds arriving as xsd:integer are re-typed to xsd:decimal, matching the create path") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testInterval",
          s"${knoraApi}IntervalValue",
          s""""${knoraApi}intervalValueHasStart": { "@type": "${xsd}integer", "@value": "1" },
             |    "${knoraApi}intervalValueHasEnd":   { "@type": "${xsd}integer", "@value": "10" }""".stripMargin,
        ),
        expectedStage2SingleValue(
          "testInterval",
          "IntervalValue",
          s"""knora-base:valueHasIntervalStart "1"^^xsd:decimal ;
             |     knora-base:valueHasIntervalEnd   "10"^^xsd:decimal""".stripMargin,
          "1 - 10",
        ),
      )
    },
    test("UriValue arriving as xsd:string is re-typed to xsd:anyURI, matching the create path") {
      runTransformStage2(
        resourceWithValueJsonLd(
          s"${onto}testUriValue",
          s"${knoraApi}UriValue",
          s""""${knoraApi}uriValueAsUri": { "@type": "${xsd}string", "@value": "https://dasch.swiss" }""",
        ),
        expectedStage2SingleValue(
          "testUriValue",
          "UriValue",
          """knora-base:valueHasUri "https://dasch.swiss"^^xsd:anyURI""",
          "https://dasch.swiss",
        ),
      )
    },
    test("a malformed DecimalValue literal fails the import with a descriptive error") {
      val jsonLd = resourceWithValueJsonLd(
        s"${onto}testDecimal",
        s"${knoraApi}DecimalValue",
        s""""${knoraApi}decimalValueAsDecimal": { "@type": "${xsd}string", "@value": "not-a-number" }""",
      )
      runTransformStage2Failure(jsonLd).map { exit =>
        val message = messageOf(exit)
        assertTrue(
          exit.isFailure,
          message.contains("Failed to restructure RDF"),
          message.contains("cannot be canonicalized"),
        )
      }
    },
  )

  private val dateValueRejections = suite("Stage 2 — DateValue rejection")(
    test("rejects a range whose start is after its end with a descriptive error") {
      val jsonLd = resourceWithValueJsonLd(
        s"${onto}testSubDate1",
        s"${knoraApi}DateValue",
        s""""${knoraApi}dateValueHasCalendar":  { "@type": "${xsd}string",  "@value": "GREGORIAN" },
           |    "${knoraApi}dateValueHasStartYear": { "@type": "${xsd}integer", "@value": 1900 },
           |    "${knoraApi}dateValueHasStartEra":  { "@type": "${xsd}string",  "@value": "CE" },
           |    "${knoraApi}dateValueHasEndYear":   { "@type": "${xsd}integer", "@value": 1800 },
           |    "${knoraApi}dateValueHasEndEra":    { "@type": "${xsd}string",  "@value": "CE" }""".stripMargin,
      )
      runTransformStage2Failure(jsonLd).map { exit =>
        val message = messageOf(exit)
        assertTrue(exit.isFailure, message.contains("Failed to restructure RDF"), message.contains("after end date"))
      }
    },
    test("rejects a Gregorian date without an era with a descriptive error") {
      val jsonLd = resourceWithValueJsonLd(
        s"${onto}testSubDate1",
        s"${knoraApi}DateValue",
        s""""${knoraApi}dateValueHasCalendar": { "@type": "${xsd}string",  "@value": "GREGORIAN" },
           |    "${knoraApi}dateValueHasStartYear": { "@type": "${xsd}integer", "@value": 1800 },
           |    "${knoraApi}dateValueHasEndYear":   { "@type": "${xsd}integer", "@value": 1900 }""".stripMargin,
      )
      runTransformStage2Failure(jsonLd).map { exit =>
        val message = messageOf(exit)
        assertTrue(
          exit.isFailure,
          message.contains("Failed to restructure RDF"),
          message.contains("Era is required in calendar GREGORIAN"),
        )
      }
    },
  )

  private def dateComponentsJsonLd(
    calendar: String,
    start: (Int, Option[Int], Option[Int], Option[String]),
    end: (Int, Option[Int], Option[Int], Option[String]),
  ): String = {
    def fields(side: String, c: (Int, Option[Int], Option[Int], Option[String])): List[String] = {
      val (year, month, day, era) = c
      List(
        Some(s""""${knoraApi}dateValueHas${side}Year": { "@type": "${xsd}integer", "@value": $year }"""),
        month.map(m => s""""${knoraApi}dateValueHas${side}Month": { "@type": "${xsd}integer", "@value": $m }"""),
        day.map(d => s""""${knoraApi}dateValueHas${side}Day": { "@type": "${xsd}integer", "@value": $d }"""),
        era.map(e => s""""${knoraApi}dateValueHas${side}Era": { "@type": "${xsd}string", "@value": "$e" }"""),
      ).flatten
    }
    val calendarField = s""""${knoraApi}dateValueHasCalendar": { "@type": "${xsd}string", "@value": "$calendar" }"""
    resourceWithValueJsonLd(
      s"${onto}testSubDate1",
      s"${knoraApi}DateValue",
      (calendarField :: fields("Start", start) ::: fields("End", end)).mkString(",\n"),
    )
  }

  private type DateSide = (Int, Option[Int], Option[Int], Option[String])
  private def ce(year: Int, month: Option[Int] = None, day: Option[Int] = None): DateSide =
    (year, month, day, Some("CE"))

  private val dateRangeStartAfterEnd: List[(String, String, DateSide, DateSide)] = List(
    ("year-precision JULIAN", "JULIAN", ce(2000, Some(1), Some(1)), ce(1900, Some(1), Some(1))),
    ("day-precision GREGORIAN", "GREGORIAN", ce(2000, Some(1), Some(1)), ce(1900, Some(1), Some(1))),
    ("day-precision ISLAMIC", "ISLAMIC", (2000, Some(1), Some(1), None), (1900, Some(1), Some(1), None)),
    ("month-precision, year wrong", "GREGORIAN", ce(2000, Some(1)), ce(1900, Some(1))),
    ("month-precision, month wrong", "GREGORIAN", ce(2000, Some(5)), ce(2000, Some(1))),
    ("day wrong, year and month equal", "GREGORIAN", ce(1800, Some(1), Some(20)), ce(1800, Some(1), Some(1))),
    ("year-precision", "GREGORIAN", ce(2000), ce(1900)),
    ("mixed precision", "GREGORIAN", ce(2000, Some(1), Some(1)), ce(1900)),
    ("start CE, end BCE", "GREGORIAN", ce(2000), (1900, None, None, Some("BCE"))),
  )

  private val dateRangeNonexistent: List[(String, DateSide, DateSide)] = List(
    ("end month does not exist", ce(1800, Some(1), Some(1)), ce(1900, Some(20), Some(1))),
    ("end day does not exist", ce(1800, Some(1), Some(1)), ce(1900, Some(1), Some(50))),
    ("single date month does not exist", ce(1800, Some(22)), ce(1800, Some(22))),
  )

  private val dateValueDataRejections = suite("Stage 2 — DateValue content rejection")(
    suite("rejects a range whose start is after its end")(
      dateRangeStartAfterEnd.map { case (name, calendar, start, end) =>
        test(name) {
          runTransformStage2Failure(dateComponentsJsonLd(calendar, start, end)).map { exit =>
            val message = messageOf(exit)
            assertTrue(
              exit.isFailure,
              message.contains("Failed to restructure RDF"),
              message.contains("is after end date"),
            )
          }
        }
      }*,
    ),
    suite("rejects a date with a month or day that does not exist")(
      dateRangeNonexistent.map { case (name, start, end) =>
        test(name) {
          runTransformStage2Failure(dateComponentsJsonLd("GREGORIAN", start, end)).map { exit =>
            val message = messageOf(exit)
            assertTrue(exit.isFailure, message.contains("Failed to restructure RDF"), message.contains("Invalid date"))
          }
        }
      }*,
    ),
  )

  private def geolocationJsonLd(literal: String): String =
    resourceWithValueJsonLd(
      s"${onto}testGeolocation",
      s"${knoraApi}GeolocationValue",
      s""""${knoraApi}geolocationValueAsGeolocation": { "@type": "${xsd}string", "@value": "$literal" }""",
    )

  private val lv95 = "<http://www.opengis.net/def/crs/EPSG/0/2056>"

  private val geolocationDataRejections = suite("Stage 2 — GeolocationValue content rejection")(
    test("rejects a CRS84 latitude above 90") {
      runTransformStage2Failure(geolocationJsonLd("POINT(8.55 91)")).map(exit =>
        assertTrue(messageOf(exit).contains("outside the valid range")),
      )
    },
    test("rejects longitude and latitude given in CRS LV95") {
      runTransformStage2Failure(geolocationJsonLd(s"$lv95 POINT(8.55 47.37)")).map(exit =>
        assertTrue(messageOf(exit).contains("outside the valid range")),
      )
    },
    test("rejects an LV03 easting and northing given in CRS LV95") {
      runTransformStage2Failure(geolocationJsonLd(s"$lv95 POINT(600000 200000)")).map(exit =>
        assertTrue(messageOf(exit).contains("outside the valid range")),
      )
    },
  )

  private def fileValueJsonLd(valueClass: String, inner: String): String =
    resourceWithValueJsonLd(s"${onto}testFile", s"$knoraApi$valueClass", inner)

  private def filenameInner(filename: String): String =
    s""""${knoraApi}fileValueHasFilename": { "@type": "${xsd}string", "@value": "$filename" }"""

  private val fileValuesStage2 = suite("Stage 2 — file values")(
    test("StillImageFileValue emits base fields + dimX/dimY and drops fileValueHasFilename") {
      runTransformStage2(
        fileValueJsonLd("StillImageFileValue", filenameInner("testasset.jp2")),
        expectedStage2SingleValue(
          "testFile",
          "StillImageFileValue",
          s"""knora-base:internalFilename "testasset.jp2" ;
             |     knora-base:internalMimeType "image/jp2" ;
             |     knora-base:originalFilename "test2.tiff" ;
             |     knora-base:originalMimeType "image/tiff" ;
             |     knora-base:dimX             512 ;
             |     knora-base:dimY             256""".stripMargin,
          "testasset.jp2",
        ),
      )
    },
    test("DocumentFileValue emits base fields + optional dimX/dimY and no pageCount") {
      runTransformStage2(
        fileValueJsonLd("DocumentFileValue", filenameInner("testasset.pdf")),
        expectedStage2SingleValue(
          "testFile",
          "DocumentFileValue",
          s"""knora-base:internalFilename "testasset.pdf" ;
             |     knora-base:internalMimeType "image/jp2" ;
             |     knora-base:originalFilename "test2.tiff" ;
             |     knora-base:originalMimeType "image/tiff" ;
             |     knora-base:dimX             512 ;
             |     knora-base:dimY             256""".stripMargin,
          "testasset.pdf",
        ),
      )
    },
    test("AudioFileValue (Other) emits base fields only — no dimX/dimY/duration/fps") {
      runTransformStage2(
        fileValueJsonLd("AudioFileValue", filenameInner("testasset.mp3")),
        expectedStage2SingleValue(
          "testFile",
          "AudioFileValue",
          s"""knora-base:internalFilename "testasset.mp3" ;
             |     knora-base:internalMimeType "image/jp2" ;
             |     knora-base:originalFilename "test2.tiff" ;
             |     knora-base:originalMimeType "image/tiff"""".stripMargin,
          "testasset.mp3",
        ),
      )
    },
    test("StillImageExternalFileValue reproduces fakeInfo placeholders with no ingest fetch") {
      val url = "https://iiif.example.org/image.jp2"
      for {
        _   <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        res <- runTransformStage2(
                 fileValueJsonLd(
                   "StillImageExternalFileValue",
                   s""""${knoraApi}stillImageFileValueHasExternalUrl": { "@type": "${xsd}anyURI", "@value": "$url" }""",
                 ),
                 expectedStage2SingleValue(
                   "testFile",
                   "StillImageExternalFileValue",
                   s"""knora-base:externalUrl      "$url" ;
                      |     knora-base:internalFilename "internalFilename" ;
                      |     knora-base:internalMimeType "internalMimeType" ;
                      |     knora-base:originalFilename "originalFilename" ;
                      |     knora-base:originalMimeType "originalMimeType"""".stripMargin,
                   "internalFilename",
                 ),
               )
      } yield res
    },
    test("payload legal metadata (copyright/license/authorship) passes through unchanged") {
      runTransformStage2(
        fileValueJsonLd(
          "StillImageFileValue",
          s"""${filenameInner("testasset.jp2")},
             |    "${knoraApi}hasCopyrightHolder": "DaSCH",
             |    "${knoraApi}hasLicense": { "@id": "http://rdfh.ch/licenses/cc-by-4.0" },
             |    "${knoraApi}hasAuthorship": "Jane Doe"""".stripMargin,
        ),
        expectedStage2SingleValue(
          "testFile",
          "StillImageFileValue",
          s"""knora-base:internalFilename  "testasset.jp2" ;
             |     knora-base:internalMimeType  "image/jp2" ;
             |     knora-base:originalFilename  "test2.tiff" ;
             |     knora-base:originalMimeType  "image/tiff" ;
             |     knora-base:dimX              512 ;
             |     knora-base:dimY              256 ;
             |     knora-base:hasCopyrightHolder "DaSCH" ;
             |     knora-base:hasLicense        <http://rdfh.ch/licenses/cc-by-4.0> ;
             |     knora-base:hasAuthorship     "Jane Doe"""".stripMargin,
          "testasset.jp2",
        ),
      )
    },
    test("optional ingest fields absent → no originalFilename/originalMimeType/dimX/dimY") {
      val minimalMeta = FileMetadataSipiResponse(
        originalFilename = None,
        originalMimeType = None,
        internalMimeType = "application/pdf",
        width = None,
        height = None,
        numpages = None,
        duration = None,
        fps = None,
      )
      for {
        _ <- ZIO.serviceWithZIO[SipiServiceMock](
               _.setReturnValue(SipiMockMethodName.GetFileMetadataFromDspIngest, ZIO.succeed(minimalMeta)),
             )
        res <- runTransformStage2(
                 fileValueJsonLd("DocumentFileValue", filenameInner("testasset.pdf")),
                 expectedStage2SingleValue(
                   "testFile",
                   "DocumentFileValue",
                   s"""knora-base:internalFilename "testasset.pdf" ;
                      |     knora-base:internalMimeType "application/pdf"""".stripMargin,
                   "testasset.pdf",
                 ),
               )
      } yield res
    },
    test("un-ingested asset is rejected with a descriptive TransformerError") {
      for {
        _ <- ZIO.serviceWithZIO[SipiServiceMock](
               _.setReturnValue(SipiMockMethodName.GetFileMetadataFromDspIngest, ZIO.fail(NotFoundException("nope"))),
             )
        exit <- runTransformStage2Failure(fileValueJsonLd("StillImageFileValue", filenameInner("testasset.jp2")))
      } yield assertTrue(messageOf(exit).contains("was not found in dsp-ingest"))
    },
    test("missing fileValueHasFilename is rejected with a descriptive TransformerError") {
      val jsonLd =
        s"""
           |[{
           |    "@id": "$resourceIri",
           |    "@type": "${onto}Example",
           |    "rdfs:label": "test",
           |    "${onto}testFile": {
           |      "@id": "$valueIri",
           |      "@type": "${knoraApi}StillImageFileValue"
           |    },
           |    "@context": {
           |       "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
           |    }
           |}]""".stripMargin
      runTransformStage2Failure(jsonLd).map(exit => assertTrue(messageOf(exit).contains("has no fileValueHasFilename")))
    },
    test("StillImageFileValue with no ingest width/height falls back to dimX/dimY 0") {
      val noDimsMeta = FileMetadataSipiResponse(
        originalFilename = None,
        originalMimeType = None,
        internalMimeType = "image/jp2",
        width = None,
        height = None,
        numpages = None,
        duration = None,
        fps = None,
      )
      for {
        _ <- ZIO.serviceWithZIO[SipiServiceMock](
               _.setReturnValue(SipiMockMethodName.GetFileMetadataFromDspIngest, ZIO.succeed(noDimsMeta)),
             )
        res <- runTransformStage2(
                 fileValueJsonLd("StillImageFileValue", filenameInner("testasset.jp2")),
                 expectedStage2SingleValue(
                   "testFile",
                   "StillImageFileValue",
                   s"""knora-base:internalFilename "testasset.jp2" ;
                      |     knora-base:internalMimeType "image/jp2" ;
                      |     knora-base:dimX             0 ;
                      |     knora-base:dimY             0""".stripMargin,
                   "testasset.jp2",
                 ),
               )
      } yield res
    },
    test("invalid fileValueHasFilename is rejected before any ingest fetch") {
      // "ab" (stripped at the first '.') fails AssetId's ^[a-zA-Z0-9-_]{4,}$ regex, so the parse fails before the
      // fetch. assertNoInteraction proves no ingest call happened (else the message would be "No interaction expected").
      for {
        _    <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        exit <- runTransformStage2Failure(fileValueJsonLd("StillImageFileValue", filenameInner("ab.jp2")))
        msg   = messageOf(exit)
      } yield assertTrue(
        exit.isFailure,
        !msg.contains("was not found in dsp-ingest"),
        !msg.contains("No interaction expected"),
      )
    },
    test("abstract FileValue is rejected with no ingest interaction") {
      for {
        _    <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        exit <- runTransformStage2Failure(fileValueJsonLd("FileValue", filenameInner("testasset.jp2")))
      } yield assertTrue(messageOf(exit).contains("abstract"))
    },
    test("DDDFileValue is rejected as not yet implemented with no ingest interaction") {
      for {
        _    <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        exit <- runTransformStage2Failure(fileValueJsonLd("DDDFileValue", filenameInner("testasset.gltf")))
      } yield assertTrue(messageOf(exit).contains("not yet implemented"))
    },
    test("a placeholder-sentinel filename emits a placeholder file value when allow-placeholder is on") {
      val placeholder = PlaceholderIri.instance.value
      for {
        _   <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        res <- runTransformStage2(
                 fileValueJsonLd("StillImageFileValue", filenameInner(placeholder)),
                 expectedStage2SingleValue(
                   "testFile",
                   "StillImageFileValue",
                   s"""knora-base:internalFilename "$placeholder" ;
                      |     knora-base:internalMimeType "$placeholder" ;
                      |     knora-base:dimX             0 ;
                      |     knora-base:dimY             0""".stripMargin,
                   placeholder,
                 ),
               )
      } yield res
    },
    test("a placeholder-sentinel filename is rejected when allow-placeholder is off") {
      ZIO.withConfigProvider(TestAppConfig.provider("app.features.allow-placeholder" -> false)) {
        for {
          _    <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
          exit <- runTransformStage2Failure(
                    fileValueJsonLd("StillImageFileValue", filenameInner(PlaceholderIri.instance.value)),
                  )
        } yield assertTrue(messageOf(exit).contains("placeholder sentinel"))
      }
    },
    test("a placeholder sentinel in legal metadata is rejected when allow-placeholder is off") {
      val sentinel = PlaceholderIri.instance.value
      ZIO.withConfigProvider(TestAppConfig.provider("app.features.allow-placeholder" -> false)) {
        for {
          _    <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
          exit <- runTransformStage2Failure(
                    fileValueJsonLd(
                      "StillImageFileValue",
                      s"""${filenameInner("testasset.jp2")},
                         |    "${knoraApi}hasCopyrightHolder": "$sentinel",
                         |    "${knoraApi}hasAuthorship": "$sentinel"""".stripMargin,
                    ),
                  )
        } yield assertTrue(messageOf(exit).contains("legal metadata"))
      }
    },
    test("a placeholder sentinel in legal metadata passes through when allow-placeholder is on") {
      val sentinel = PlaceholderIri.instance.value
      runTransformStage2(
        fileValueJsonLd(
          "StillImageFileValue",
          s"""${filenameInner("testasset.jp2")},
             |    "${knoraApi}hasCopyrightHolder": "$sentinel"""".stripMargin,
        ),
        expectedStage2SingleValue(
          "testFile",
          "StillImageFileValue",
          s"""knora-base:internalFilename   "testasset.jp2" ;
             |     knora-base:internalMimeType   "image/jp2" ;
             |     knora-base:originalFilename   "test2.tiff" ;
             |     knora-base:originalMimeType   "image/tiff" ;
             |     knora-base:dimX               512 ;
             |     knora-base:dimY               256 ;
             |     knora-base:hasCopyrightHolder "$sentinel"""".stripMargin,
          "testasset.jp2",
        ),
      )
    },
    test("a placeholder-sentinel license passes through as an IRI when allow-placeholder is on") {
      val sentinel = PlaceholderIri.instance.value
      runTransformStage2(
        fileValueJsonLd(
          "StillImageFileValue",
          s"""${filenameInner("testasset.jp2")},
             |    "${knoraApi}hasLicense": { "@id": "$sentinel" }""".stripMargin,
        ),
        expectedStage2SingleValue(
          "testFile",
          "StillImageFileValue",
          s"""knora-base:internalFilename "testasset.jp2" ;
             |     knora-base:internalMimeType "image/jp2" ;
             |     knora-base:originalFilename "test2.tiff" ;
             |     knora-base:originalMimeType "image/tiff" ;
             |     knora-base:dimX             512 ;
             |     knora-base:dimY             256 ;
             |     knora-base:hasLicense       <$sentinel>""".stripMargin,
          "testasset.jp2",
        ),
      )
    },
    test("a file value with the sentinel in every field is emitted without ingest when allow-placeholder is on") {
      val sentinel = PlaceholderIri.instance.value
      for {
        _   <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        res <- runTransformStage2(
                 fileValueJsonLd(
                   "StillImageFileValue",
                   s"""${filenameInner(sentinel)},
                      |    "${knoraApi}hasCopyrightHolder": "$sentinel",
                      |    "${knoraApi}hasAuthorship": "$sentinel",
                      |    "${knoraApi}hasLicense": { "@id": "$sentinel" }""".stripMargin,
                 ),
                 expectedStage2SingleValue(
                   "testFile",
                   "StillImageFileValue",
                   s"""knora-base:internalFilename   "$sentinel" ;
                      |     knora-base:internalMimeType   "$sentinel" ;
                      |     knora-base:dimX               0 ;
                      |     knora-base:dimY               0 ;
                      |     knora-base:hasCopyrightHolder "$sentinel" ;
                      |     knora-base:hasAuthorship      "$sentinel" ;
                      |     knora-base:hasLicense         <$sentinel>""".stripMargin,
                   sentinel,
                 ),
               )
      } yield res
    },
    test("a placeholder-sentinel license is rejected by the legal-metadata gate when allow-placeholder is off") {
      ZIO.withConfigProvider(TestAppConfig.provider("app.features.allow-placeholder" -> false)) {
        for {
          _    <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
          exit <- runTransformStage2Failure(
                    fileValueJsonLd(
                      "StillImageFileValue",
                      s"""${filenameInner("testasset.jp2")},
                         |    "${knoraApi}hasLicense": { "@id": "${PlaceholderIri.instance.value}" }""".stripMargin,
                    ),
                  )
          msg = messageOf(exit)
        } yield assertTrue(msg.contains("legal metadata"), !msg.contains("Couldn't parse IRI"))
      }
    },
    test("the placeholder sentinel as an object of any predicate other than hasLicense still fails in stage 1") {
      for {
        exit <- runTransformStage2Failure(
                  resourceWithValueJsonLd(
                    valueProp = s"${onto}testHasLinkToValue",
                    valueClass = s"${knoraApi}LinkValue",
                    inner = s""""${knoraApi}linkValueHasTargetIri": { "@id": "${PlaceholderIri.instance.value}" }""",
                  ),
                )
      } yield assertTrue(messageOf(exit).contains("Couldn't parse IRI"))
    },
    test("a DDDFileValue rejects the whole batch before any other file value is fetched") {
      // Hermetic rejection: assertNoInteraction fails on any ingest call, so a message of "not yet implemented"
      // (not "No interaction expected") proves the ordinary StillImageFileValue was never fetched.
      val jsonLd =
        s"""
           |[{
           |    "@id": "$resourceIri",
           |    "@type": "${onto}Example",
           |    "rdfs:label": "test",
           |    "${onto}testFile": {
           |      "@id": "$valueIri",
           |      "@type": "${knoraApi}StillImageFileValue",
           |      ${filenameInner("ordinaryasset.jp2")}
           |    },
           |    "${onto}testDdd": {
           |      "@id": "$valueIri2",
           |      "@type": "${knoraApi}DDDFileValue",
           |      ${filenameInner("ddd.gltf")}
           |    },
           |    "@context": {
           |       "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
           |    }
           |}]""".stripMargin
      for {
        _    <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        exit <- runTransformStage2Failure(jsonLd)
      } yield assertTrue(messageOf(exit).contains("not yet implemented"))
    },
  )

  private val permissionSets = suite("Stage 2 — permission sets")(
    test("links each hasPermissions literal to its set, emits each distinct set once, and ignores a forged link") {
      val forged = "http://rdfh.ch/permissionsets/v1/00000000000000000000000000000000"
      val json   =
        s"""
           |[{
           |    "@id": "$resourceIri",
           |    "@type": "${onto}Example",
           |    "rdfs:label": "test",
           |    "${knoraApi}hasPermissionSet": { "@id": "$forged" },
           |    "${onto}testBoolean": {
           |      "@id": "$valueIri",
           |      "@type": "${knoraApi}BooleanValue",
           |      "${knoraApi}booleanValueAsBoolean": { "@type": "${xsd}boolean", "@value": true }
           |    },
           |    "@context": { "rdfs": "http://www.w3.org/2000/01/rdf-schema#" }
           |}, {
           |    "@id": "$forged",
           |    "@type": "http://www.knora.org/ontology/knora-base#PermissionSet",
           |    "http://www.knora.org/ontology/knora-base#grantsView": { "@id": "http://www.knora.org/ontology/knora-admin#UnknownUser" }
           |}]""".stripMargin
      ZIO.scoped {
        for {
          input   <- ZIO.acquireRelease(writeTempFile(".jsonld", json).orDie)(deleteIfExists)
          _       <- TestClock.setTime(knownInstant)
          output  <- transformer(_.toKnoraBaseWithSets(input, ctx))
          dataNq  <- ZIO.attempt(new String(Files.readAllBytes(output.data), StandardCharsets.UTF_8))
          setsNq  <- ZIO.attempt(new String(Files.readAllBytes(output.permissionSets), StandardCharsets.UTF_8))
          dataDs  <- DatasetOps.from(dataNq, Lang.NQUADS).mapError(new RuntimeException(_))
          setsDs  <- DatasetOps.from(setsNq, Lang.NQUADS).mapError(new RuntimeException(_))
          data     = dataDs.getNamedModel(dataNamedGraph)
          sets     = setsDs.getNamedModel(setsGraph)
          link     = data.createProperty(KnoraBase.HasPermissionSet)
          linked   = data.listObjectsOfProperty(link).asScala.map(_.asResource.getURI).toSet
          expected = PermissionSet.from(defaultDoap).toOption.get.iri.value
          setNodes =
            sets
              .listSubjectsWithProperty(sets.createProperty(Rdf.Type), sets.createResource(KnoraBase.PermissionSet))
              .asScala
              .map(_.getURI)
              .toList
          linkCount = data.listStatements(null, link, null).asScala.size
        } yield assertTrue(
          linked == Set(expected),
          linkCount == 2,
          setNodes == List(expected),
          !data.contains(data.createResource(forged), null, null.asInstanceOf[org.apache.jena.rdf.model.RDFNode]),
          !sets.containsResource(sets.createResource(forged)),
        )
      }
    },
    test("rejects a payload permission literal that is not a valid set") {
      val model = ModelFactory.createDefaultModel()
      model.add(
        model.createResource(resourceIri.value),
        model.createProperty(KnoraBase.HasPermissions),
        "not a permission",
      )
      PermissionSetTriples.linkAll(model) match {
        case Left(_)  => assertTrue(true)
        case Right(_) => assertTrue(false)
      }
    },
    test("rejects a permission object that is not a literal, naming its subject") {
      val model = ModelFactory.createDefaultModel()
      model.add(
        model.createResource(resourceIri.value),
        model.createProperty(KnoraBase.HasPermissions),
        model.createResource("http://rdfh.ch/0001/not-a-literal"),
      )
      PermissionSetTriples.linkAll(model) match {
        case Left(message) => assertTrue(message.contains(resourceIri.value))
        case Right(_)      => assertTrue(false)
      }
    },
    test("adds no link when a later literal is invalid") {
      val model   = ModelFactory.createDefaultModel()
      val hasPerm = model.createProperty(KnoraBase.HasPermissions)
      model.add(model.createResource(resourceIri.value), hasPerm, "CR knora-admin:Creator")
      model.add(model.createResource("http://rdfh.ch/0001/other"), hasPerm, "not a permission")
      val result = PermissionSetTriples.linkAll(model)
      assertTrue(
        result.isLeft,
        !model.contains(
          null,
          model.createProperty(KnoraBase.HasPermissionSet),
          null.asInstanceOf[org.apache.jena.rdf.model.RDFNode],
        ),
      )
    },
  )

  override def spec = suite("OntologyTransformerSpec")(
    simpleScalarValues,
    iriRefValues,
    textValues,
    dateValues,
    graphHandling,
    resourceMetadata,
    permissionSets,
    valueHasString,
    dateValuesStage2,
    linkValuesStage2,
    textValueTypeStage2,
    standoffStage2,
    standoffLinkStage2,
    standoffEmissionEquivalence,
    regionPreviewStage2,
    geomStage2,
    geolocationStage2,
    intervalStage2,
    scalarCanonicalization,
    dateValueRejections,
    dateValueDataRejections,
    geolocationDataRejections,
    fileValuesStage2,
  ).provide(
    OntologyTransformer.layer,
    DoapResolverInMemory.layer(defaultDoap, defaultDoap, validatedDoap),
    StringFormatter.test,
    TestAppConfig.layer(),
    IdSourceInMemory.layer,
    standoffMappingServiceStub,
    SipiServiceMock.layer,
  )
}
