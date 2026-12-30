/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common

import org.apache.jena.vocabulary.RDFS
import org.junit.runner.RunWith
import zio.*
import zio.config.*
import zio.json.DecoderOps
import zio.json.EncoderOps
import zio.json.ast.Json
import zio.test.*
import zio.test.Assertion.*

import java.time.Instant

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.config.AppConfig
import org.knora.webapi.core.TestAppConfig
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.util.CalendarNameGregorian
import org.knora.webapi.messages.util.DatePrecisionDay
import org.knora.webapi.messages.v2.responder.resourcemessages.CreateResourceRequestV2
import org.knora.webapi.messages.v2.responder.valuemessages.ArchiveFileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.AudioFileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.BooleanValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.ColorValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.CreateValueV2
import org.knora.webapi.messages.v2.responder.valuemessages.DateValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.DecimalValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.DocumentFileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.FileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.FileValueV2
import org.knora.webapi.messages.v2.responder.valuemessages.GeomValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.GeonameValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.HierarchicalListValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.IntegerValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.IntervalValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.LinkValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.MovingImageFileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.RegionPreviewValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.StillImageExternalFileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.StillImageFileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.StillImageVectorFileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.TextFileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueType.UnformattedText
import org.knora.webapi.messages.v2.responder.valuemessages.TimeValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.UpdateValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.UpdateValuePermissionsV2
import org.knora.webapi.messages.v2.responder.valuemessages.UpdateValueV2
import org.knora.webapi.messages.v2.responder.valuemessages.UriValueContentV2
import org.knora.webapi.responders.IriService
import org.knora.webapi.slice.admin.domain.model.*
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.repo.*
import org.knora.webapi.slice.admin.domain.service.*
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.service.*
import org.knora.webapi.slice.api.v2.mapping.CreateStandoffMappingForm
import org.knora.webapi.slice.common.JsonLdTestUtil.JsonLdTransformations
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoInMemory
import org.knora.webapi.slice.resources.IiifImageRequestUrl
import org.knora.webapi.slice.standoff.service.StandoffMappingServiceFake
import org.knora.webapi.store.iiif.api.FileMetadataSipiResponse
import org.knora.webapi.store.iiif.impl.SipiServiceMock
import org.knora.webapi.store.iiif.impl.SipiServiceMock.SipiMockMethodName.GetFileMetadataFromDspIngest
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class ApiComplexV2JsonLdRequestParserSpec extends ZIOSpecDefault {
  private val service = ZIO.serviceWithZIO[ApiComplexV2JsonLdRequestParser]

  private val givenFileInfo =
    FileMetadataSipiResponse(
      "internalFilename",
      Some("originalFilename.orig"),
      Some("originalMimeType"),
      "image/jpeg",
      Some(640),
      Some(480),
      Some(666),
      None,
      None,
    )

  private val expectedFileValue = FileValueV2(
    "internalFilename.ext",
    "image/jpeg",
    Some("originalFilename.orig"),
    Some("originalMimeType"),
  )

  private def configureSipiServiceMock(internalMimeType: String = "image/jpeg") = for {
    sipiMock <- ZIO.service[SipiServiceMock]
    _        <- sipiMock.setReturnValue(
           GetFileMetadataFromDspIngest,
           ZIO.succeed(givenFileInfo.copy(internalMimeType = internalMimeType)),
         )
  } yield ()

  private val createIntegerValue = """
    {
      "@id": "http://rdfh.ch/0001/a-thing",
      "@type": "anything:Thing",
      "anything:hasInteger": {
        "@type": "knora-api:IntValue",
        "knora-api:intValueAsInt": 4
      },
      "@context": {
        "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
        "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
      }
    }
  """.fromJson[Json].getOrElse(throw new Exception("Invalid JSON"))

  private val createLinkValue =
    s"""{
         "@id" : "http://rdfh.ch/0001/a-thing",
         "@type" : "anything:Thing",
         "anything:hasOtherThingValue" : {
           "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
           "@type" : "knora-api:LinkValue",
           "knora-api:valueHasUUID": "mr9i2aUUJolv64V_9hYdTw",
           "knora-api:linkValueHasTargetIri" : {
             "@id" : "http://rdfh.ch/0001/CNhWoNGGT7iWOrIwxsEqvA"
           },
           "knora-api:valueCreationDate" : {
               "@type" : "xsd:dateTimeStamp",
               "@value" : "2020-06-04T11:36:54.502951Z"
           }
         },
         "@context" : {
           "xsd" : "http://www.w3.org/2001/XMLSchema#",
           "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
         }
       }""".fromJson[Json].getOrElse(throw new Exception("Invalid JSON"))

  private val standOffSuite = suite("createMappingRequestMetadataV2")(test("should parse valid JSON-LD") {
    val expectedProjectIri  = ProjectIri.unsafeFrom("http://rdfh.ch/projects/0001")
    val expectedLabel       = "My Label"
    val expectedMappingName = "MyCustomMapping"
    val someXml             = "<xml>...</xml>"

    val jsonLd = Json
      .Obj(
        (OntologyConstants.KnoraApiV2Complex.MappingHasName, Json.Str(expectedMappingName)),
        (RDFS.label.toString, Json.Str(expectedLabel)),
        (
          OntologyConstants.KnoraApiV2Complex.AttachedToProject,
          Json.Obj(("@id", Json.Str(expectedProjectIri.toString))),
        ),
      )
      .toJson
    val form = CreateStandoffMappingForm(jsonLd, someXml)
    for {
      req <- service(_.createMappingRequestMetadataV2(form))
    } yield assertTrue(
      req == CreateMappingRequestV2(
        expectedProjectIri,
        NewStandoffMapping(expectedLabel, expectedMappingName, someXml),
      ),
    )
  })

  private val knoraApiValueModelSuite = suite("KnoraApiValueModel")(
    test("getResourceIri should get the id") {
      checkAll(Gen.fromIterable(Seq(createIntegerValue, createLinkValue).map(_.toJsonPretty))) { json =>
        for {
          actual <- service(_.createValueV2FromJsonLd(json))
        } yield assertTrue(actual.resourceIri == ResourceIri.unsafeFrom("http://rdfh.ch/0001/a-thing"))
      }
    },
    test("rootResourceClassIri should get the rdfs:type") {
      checkAll(Gen.fromIterable(Seq(createIntegerValue, createLinkValue).map(_.toJsonPretty))) { json =>
        for {
          actual <- service(_.createValueV2FromJsonLd(json))
        } yield assertTrue(actual.resourceClassIri.value == "http://www.knora.org/ontology/0001/anything#Thing")
      }
    },
    test("value property should be present") {
      for {
        actual <- service(_.createValueV2FromJsonLd(createIntegerValue.toJsonPretty))
      } yield assertTrue(
        actual.propertyIri.value == "http://www.knora.org/ontology/0001/anything#hasInteger",
      )
    },
    test("updateValueV2fromJsonLd reports an empty text value when no permissions are given") {
      for {
        actual <- service(
                    _.updateValueV2fromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasText" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:TextValue",
                         |    "ka:valueAsString" : ""
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
                         |  }
                         |}""".stripMargin,
                    ),
                  ).exit
      } yield assert(actual)(fails(containsString("Text value must not be empty")))
    },
    test("should parse integer value") {
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      """{
                        |  "@id": "http://rdfh.ch/0001/a-thing",
                        |  "@type": "ex:Thing",
                        |  "ex:someInt": {
                        |    "@type": "ka:IntValue",
                        |    "ka:intValueAsInt": {
                        |       "@type": "xsd:integer",
                        |       "@value": 4
                        |    }
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(actual.valueContent == IntegerValueContentV2(4, None))
    },
    test("should parse DecimalValueContentV2") {
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      """{
                        |  "@id": "http://rdfh.ch/0001/a-thing",
                        |  "@type": "ex:Thing",
                        |  "ex:someDec": {
                        |    "@type": "ka:DecimalValue",
                        |    "ka:decimalValueAsDecimal": {
                        |       "@type": "xsd:decimal",
                        |       "@value": "4"
                        |    }
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(actual.valueContent == DecimalValueContentV2(BigDecimal(4), None))
    },
    test("should parse BooleanValueContentV2") {
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      """{
                        |  "@id": "http://rdfh.ch/0001/a-thing",
                        |  "@type": "ex:Thing",
                        |  "ex:someBool": {
                        |    "@type": "ka:BooleanValue",
                        |    "ka:booleanValueAsBoolean": {
                        |       "@type": "xsd:boolean",
                        |       "@value": "true"
                        |    }
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(actual.valueContent == BooleanValueContentV2(true, None))
    },
    test("should parse GeomValueContentV2") {
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      """{
                        |  "@id": "http://rdfh.ch/0001/a-thing",
                        |  "@type": "ex:Thing",
                        |  "ex:someGeom": {
                        |    "@type": "ka:GeomValue",
                        |    "ka:geometryValueAsGeometry": "{}"
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(actual.valueContent == GeomValueContentV2("{}", None))
    },
    test("should parse IntervalValueContentV2") {
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      """{
                        |  "@id": "http://rdfh.ch/0001/a-thing",
                        |  "@type": "ex:Thing",
                        |  "ex:someInterval": {
                        |    "@type": "ka:IntervalValue",
                        |    "ka:intervalValueHasStart": {
                        |       "@type": "xsd:decimal",
                        |       "@value": 1.5
                        |    },
                        |    "ka:intervalValueHasEnd": {
                        |       "@type": "xsd:decimal",
                        |       "@value": 2
                        |    }
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        actual.valueContent == IntervalValueContentV2(BigDecimal(1.5), BigDecimal(2), None),
      )
    },
    test("should parse TimeValueContentV2") {
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      """{
                        |  "@id": "http://rdfh.ch/0001/a-thing",
                        |  "@type": "ex:Thing",
                        |  "ex:someTimeValue": {
                        |    "@type": "ka:TimeValue",
                        |    "ka:timeValueAsTimeStamp": {
                        |       "@type": "xsd:dateTimeStamp",
                        |       "@value": "2020-06-04T11:36:54.502951Z"
                        |    }
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        actual.valueContent == TimeValueContentV2(Instant.parse("2020-06-04T11:36:54.502951Z"), None),
      )
    },
    test("should parse LinkValueContentV2") {
      for {
        actual <-
          service(
            _.createValueV2FromJsonLd(
              s"""
                 |{
                 |  "@id" : "http://rdfh.ch/0001/a-thing",
                 |  "@type" : "ex:Thing",
                 |  "ex:hasOtherThingValue" : {
                 |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                 |    "@type" : "ka:LinkValue",
                 |    "ka:linkValueHasTargetIri" : {
                 |      "@id" : "http://rdfh.ch/0001/CNhWoNGGT7iWOrIwxsEqvA"
                 |    }
                 |  },
                 |  "@context": {
                 |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                 |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                 |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                 |  }
                 |}""".stripMargin,
            ),
          )
      } yield assertTrue(
        actual.valueContent == LinkValueContentV2(
          referredResourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/CNhWoNGGT7iWOrIwxsEqvA"),
          comment = None,
        ),
      )
    },
    test("should reject a LinkValue that targets the resource itself") {
      val selfLinkJson =
        s"""
           |{
           |  "@id" : "http://rdfh.ch/0001/a-thing",
           |  "@type" : "ex:Thing",
           |  "ex:hasOtherThingValue" : {
           |    "@type" : "ka:LinkValue",
           |    "ka:linkValueHasTargetIri" : {
           |      "@id" : "http://rdfh.ch/0001/a-thing"
           |    }
           |  },
           |  "@context": {
           |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
           |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin
      for {
        result <- service(_.createValueV2FromJsonLd(selfLinkJson)).either
      } yield assertTrue(
        result == Left("A resource cannot link to itself: <http://rdfh.ch/0001/a-thing>"),
      )
    },
    test("should parse UriValueContentV2") {
      for {
        actual <-
          service(
            _.createValueV2FromJsonLd(
              s"""
                 |{
                 |  "@id" : "http://rdfh.ch/0001/a-thing",
                 |  "@type" : "ex:Thing",
                 |  "ex:hasOtherThingValue" : {
                 |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                 |    "@type" : "ka:UriValue",
                 |    "ka:uriValueAsUri" :  {
                 |      "@type" : "xsd:anyURI",
                 |      "@value" : "http://rdfh.ch/0001/CNhWoNGGT7iWOrIwxsEqvA"
                 |    }
                 |  },
                 |  "@context": {
                 |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                 |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                 |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                 |  }
                 |}""".stripMargin,
            ),
          )
      } yield assertTrue(
        actual.valueContent == UriValueContentV2("http://rdfh.ch/0001/CNhWoNGGT7iWOrIwxsEqvA", None),
      )
    },
    test("should parse GeonameValueContentV2") {
      for {
        actual <-
          service(
            _.createValueV2FromJsonLd(
              s"""
                 |{
                 |  "@id" : "http://rdfh.ch/0001/a-thing",
                 |  "@type" : "ex:Thing",
                 |  "ex:hasOtherThingValue" : {
                 |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                 |    "@type" : "ka:GeonameValue",
                 |    "ka:geonameValueAsGeonameCode" : "foo"
                 |  },
                 |  "@context": {
                 |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                 |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                 |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                 |  }
                 |}""".stripMargin,
            ),
          )
      } yield assertTrue(actual.valueContent == GeonameValueContentV2("foo", None))
    },
    test("should parse ColorValue") {
      for {
        actual <-
          service(
            _.createValueV2FromJsonLd(
              s"""
                 |{
                 |  "@id" : "http://rdfh.ch/0001/a-thing",
                 |  "@type" : "ex:Thing",
                 |  "ex:hasOtherThingValue" : {
                 |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                 |    "@type" : "ka:ColorValue",
                 |    "ka:colorValueAsColor" : "#ff3333"
                 |  },
                 |  "@context": {
                 |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                 |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                 |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                 |  }
                 |}""".stripMargin,
            ),
          )
      } yield assertTrue(actual.valueContent == ColorValueContentV2("#ff3333", None))
    },
    test("should parse a placeholder StillImageFileValue without calling Sipi") {
      for {
        _      <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        actual <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        actual.valueContent == StillImageFileValueContentV2(
          FileValueV2("urn:dasch:placeholder", "urn:dasch:placeholder", None, None),
          0,
          0,
          None,
        ),
      )
    },
    test("should parse StillImageFileValue") {
      for {
        _      <- configureSipiServiceMock()
        actual <-
          service(
            _.createValueV2FromJsonLd(
              s"""
                 |{
                 |  "@id" : "http://rdfh.ch/0001/a-thing",
                 |  "@type" : "ex:Thing",
                 |  "ex:hasOtherThingValue" : {
                 |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                 |    "@type" : "ka:StillImageFileValue",
                 |    "ka:fileValueHasFilename": "internalFilename.ext"
                 |  },
                 |  "@context": {
                 |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                 |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                 |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                 |  }
                 |}""".stripMargin,
            ),
          )
      } yield assertTrue(
        actual.valueContent == StillImageFileValueContentV2(
          expectedFileValue,
          givenFileInfo.width.getOrElse(throw new Exception("width is missing")),
          givenFileInfo.height.getOrElse(throw new Exception("height is missing")),
          None,
        ),
      )
    },
    test("should parse StillImageFileValue with copyright and license information") {
      for {
        _      <- configureSipiServiceMock()
        actual <-
          service(
            _.createValueV2FromJsonLd(
              s"""
                 |{
                 |  "@id" : "http://rdfh.ch/0001/a-thing",
                 |  "@type" : "ex:Thing",
                 |  "ex:hasOtherThingValue" : {
                 |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                 |    "@type" : "ka:StillImageFileValue",
                 |    "ka:fileValueHasFilename": "internalFilename.ext",
                 |    "ka:hasCopyrightHolder" : "Jane Doe",
                 |    "ka:hasAuthorship" : [ "Mr. Smith", "Author McAuthorface" ],
                 |    "ka:hasLicense" : {
                 |      "@id" : "http://rdfh.ch/licenses/i6xBpZn4RVOdOIyTezEumw"
                 |    }
                 |  },
                 |  "@context": {
                 |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                 |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                 |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                 |  }
                 |}""".stripMargin,
            ),
          )
      } yield assertTrue(
        actual.valueContent == StillImageFileValueContentV2(
          expectedFileValue.copy(
            copyrightHolder = Some(CopyrightHolder.unsafeFrom("Jane Doe")),
            authorship = Some(List(Authorship.unsafeFrom("Author McAuthorface"), Authorship.unsafeFrom("Mr. Smith"))),
            licenseIri = Some(LicenseIri.unsafeFrom("http://rdfh.ch/licenses/i6xBpZn4RVOdOIyTezEumw")),
          ),
          givenFileInfo.width.getOrElse(throw new Exception("width is missing")),
          givenFileInfo.height.getOrElse(throw new Exception("height is missing")),
          None,
        ),
      )
    },
    test("should parse StillImageExternalFileValue") {
      for {
        _      <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        actual <-
          service(
            _.createValueV2FromJsonLd(
              s"""
                 |{
                 |  "@id" : "http://rdfh.ch/0001/a-thing",
                 |  "@type" : "ex:Thing",
                 |  "ex:hasOtherThingValue" : {
                 |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                 |    "@type" : "ka:StillImageExternalFileValue",
                 |    "ka:stillImageFileValueHasExternalUrl" : "http://www.example.org/prefix1/abcd1234/full/0/native.jpg"
                 |  },
                 |  "@context": {
                 |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                 |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                 |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                 |  }
                 |}""".stripMargin,
            ),
          )
      } yield assertTrue(
        actual.valueContent == StillImageExternalFileValueContentV2(
          FileValueV2(
            "internalFilename",
            "internalMimeType",
            Some("originalFilename"),
            Some("originalMimeType"),
          ),
          IiifImageRequestUrl.unsafeFrom("http://www.example.org/prefix1/abcd1234/full/0/native.jpg"),
          None,
        ),
      )
    },
    test("should parse StillImageVectorFileValue") {
      for {
        _      <- configureSipiServiceMock("image/svg+xml")
        actual <-
          service(
            _.createValueV2FromJsonLd(
              s"""
                 |{
                 |  "@id" : "http://rdfh.ch/0001/a-thing",
                 |  "@type" : "ex:Thing",
                 |  "ex:hasOtherThingValue" : {
                 |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                 |    "@type" : "ka:StillImageVectorFileValue",
                 |    "ka:fileValueHasFilename": "internalFilename.ext"
                 |  },
                 |  "@context": {
                 |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                 |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                 |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                 |  }
                 |}""".stripMargin,
            ),
          )
      } yield assertTrue(
        actual.valueContent == StillImageVectorFileValueContentV2(
          expectedFileValue.copy(internalMimeType = "image/svg+xml"),
          None,
        ),
      )
    },
    test("should parse DocumentFileValue") {
      for {
        _      <- configureSipiServiceMock("application/pdf")
        actual <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:DocumentFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        actual.valueContent == DocumentFileValueContentV2(
          expectedFileValue.copy(internalMimeType = "application/pdf"),
          givenFileInfo.numpages,
          givenFileInfo.width,
          givenFileInfo.height,
          None,
        ),
      )
    },
    test("should parse TextFileValueContentV2") {
      for {
        _      <- configureSipiServiceMock("text/plain")
        actual <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:TextFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        actual.valueContent == TextFileValueContentV2(
          expectedFileValue.copy(internalMimeType = "text/plain"),
          None,
        ),
      )
    },
    test("should parse AudioFileValueContentV2") {
      for {
        _      <- configureSipiServiceMock("audio/mpeg")
        actual <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:AudioFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        actual.valueContent == AudioFileValueContentV2(
          expectedFileValue.copy(internalMimeType = "audio/mpeg"),
          None,
        ),
      )
    },
    test("should parse MovingImageFileValueContentV2") {
      for {
        _      <- configureSipiServiceMock("video/mp4")
        actual <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:MovingImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        actual.valueContent == MovingImageFileValueContentV2(
          expectedFileValue.copy(internalMimeType = "video/mp4"),
          None,
        ),
      )
    },
    test("should parse ArchiveFileValueContentV2") {
      for {
        _      <- configureSipiServiceMock("application/zip")
        actual <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:ArchiveFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        actual.valueContent == ArchiveFileValueContentV2(
          expectedFileValue.copy(internalMimeType = "application/zip"),
          None,
        ),
      )
    },
    test("should parse HierarchicalListValueContentV2") {
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:ListValue",
                         |    "ka:listValueAsListNode": {
                         |      "@id" : "http://rdfh.ch/0001/CNhWoNGGT7iWOrIwxsEqvA"
                         |    }
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        actual.valueContent == HierarchicalListValueContentV2(
          "http://rdfh.ch/0001/CNhWoNGGT7iWOrIwxsEqvA",
          None,
          None,
        ),
      )
    },
    test("should parse DateValueContentV2") {
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:DateValue",
                         |    "ka:dateValueHasCalendar" : "GREGORIAN",
                         |    "ka:dateValueHasEndEra" : "CE",
                         |    "ka:dateValueHasEndYear" : 1489,
                         |    "ka:dateValueHasEndMonth" : 12,
                         |    "ka:dateValueHasEndDay" : 24,
                         |    "ka:dateValueHasStartEra" : "CE",
                         |    "ka:dateValueHasStartMonth" : 1,
                         |    "ka:dateValueHasStartDay" : 28,
                         |    "ka:dateValueHasStartYear" : 1488
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        actual.valueContent == DateValueContentV2(
          2264568,
          2265264,
          DatePrecisionDay,
          DatePrecisionDay,
          CalendarNameGregorian,
          None,
        ),
      )
    },
    test("should handle transformed json-ld") {
      val transformations = JsonLdTransformations.all
      checkAll(Gen.fromIterable(transformations)) { jsonLdTransform =>
        for {
          str <- ZIO.succeed(jsonLdTransform("""
                       {
                          "@id": "http://rdfh.ch/0001/a-thing",
                          "@type": "http://0.0.0.0:3333/ontology/0001/anything/v2#Thing",
                          "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText":{
                            "@type":"http://api.knora.org/ontology/knora-api/v2#TextValue",
                            "http://api.knora.org/ontology/knora-api/v2#valueAsString":"This is English",
                            "http://api.knora.org/ontology/knora-api/v2#textValueHasLanguage":"en"
                          }
                       }""".stripMargin))
          value <- service(_.createValueV2FromJsonLd(str))
        } yield assertTrue(
          value == CreateValueV2(
            resourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/a-thing"),
            resourceClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing"),
            propertyIri = PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasText"),
            valueContent = TextValueContentV2(
              maybeValueHasString = Some("This is English"),
              textValueType = UnformattedText,
              valueHasLanguage = Some("en"),
              standoff = Nil,
              mappingIri = None,
              mapping = None,
              xslt = None,
              comment = None,
            ),
            valueIri = None,
            valueUUID = None,
            valueCreationDate = None,
            permissions = None,
          ),
        )
      }
    },
    test("should parse RegionPreviewValueContentV2") {
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      """{
                        |  "@id": "http://rdfh.ch/0001/a-thing",
                        |  "@type": "ex:Thing",
                        |  "ex:hasRegionPreview": {
                        |    "@type": "ka:RegionPreviewValue",
                        |    "ka:isRegionPreviewOf": {
                        |      "@id": "http://rdfh.ch/0001/a-region"
                        |    }
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
                        |  }
                        |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        actual.valueContent == RegionPreviewValueContentV2(
          ResourceIri.unsafeFrom("http://rdfh.ch/0001/a-region"),
          None,
        ),
      )
    },
    test("should parse RegionPreviewValueContentV2 with a comment") {
      // Guards the from-builder: a comment must round-trip rather than silently vanish.
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      """{
                        |  "@id": "http://rdfh.ch/0001/a-thing",
                        |  "@type": "ex:Thing",
                        |  "ex:hasRegionPreview": {
                        |    "@type": "ka:RegionPreviewValue",
                        |    "ka:isRegionPreviewOf": {
                        |      "@id": "http://rdfh.ch/0001/a-region"
                        |    },
                        |    "ka:valueHasComment": "a region preview comment"
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
                        |  }
                        |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        actual.valueContent == RegionPreviewValueContentV2(
          ResourceIri.unsafeFrom("http://rdfh.ch/0001/a-region"),
          comment = Some("a region preview comment"),
        ),
      )
    },
    standOffSuite,
  )

  private def appConfigLayerWith(allowPlaceholder: Boolean): ULayer[AppConfig.AppConfigurations] = {
    val provider                    = TestAppConfig.provider("app.features.allow-placeholder" -> allowPlaceholder)
    val parseConfig: UIO[AppConfig] = read(AppConfig.config from provider).orDie
    Runtime.setConfigProvider(provider) >>>
      AppConfig.projectAppConfigurations(ZLayer.fromZIO(parseConfig))
  }

  private val valueHasOrderSuite = suite("valueHasOrder")(
    test("createValueV2FromJsonLd parses explicit knora-api:valueHasOrder") {
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      """{
                        |  "@id": "http://rdfh.ch/0001/a-thing",
                        |  "@type": "ex:Thing",
                        |  "ex:hasInteger": {
                        |    "@type": "ka:IntValue",
                        |    "ka:intValueAsInt": 42,
                        |    "ka:valueHasOrder": {
                        |      "@type": "xsd:integer",
                        |      "@value": 5
                        |    }
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(actual.valueHasOrder == Some(5))
    },
    test("createValueV2FromJsonLd parses knora-api:valueHasOrder 0 as Some(0), not None") {
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      """{
                        |  "@id": "http://rdfh.ch/0001/a-thing",
                        |  "@type": "ex:Thing",
                        |  "ex:hasInteger": {
                        |    "@type": "ka:IntValue",
                        |    "ka:intValueAsInt": 42,
                        |    "ka:valueHasOrder": {
                        |      "@type": "xsd:integer",
                        |      "@value": 0
                        |    }
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(actual.valueHasOrder == Some(0))
    },
    test("createValueV2FromJsonLd rejects negative knora-api:valueHasOrder") {
      for {
        actual <- service(
                    _.createValueV2FromJsonLd(
                      """{
                        |  "@id": "http://rdfh.ch/0001/a-thing",
                        |  "@type": "ex:Thing",
                        |  "ex:hasInteger": {
                        |    "@type": "ka:IntValue",
                        |    "ka:intValueAsInt": 42,
                        |    "ka:valueHasOrder": {
                        |      "@type": "xsd:integer",
                        |      "@value": -1
                        |    }
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(containsString("knora-api:valueHasOrder must be non-negative")),
      )
    },
    test("createResourceRequestV2 accepts explicit knora-api:valueHasOrder on a value") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        uuid   <- Random.nextUUID
        result <- service(
                    _.createResourceRequestV2(
                      """{
                        |  "@type": "ex:Thing",
                        |  "rdfs:label": "test resource",
                        |  "ka:attachedToProject": { "@id": "http://rdfh.ch/projects/0001" },
                        |  "ex:hasInteger": {
                        |    "@type": "ka:IntValue",
                        |    "ka:intValueAsInt": 42,
                        |    "ka:valueHasOrder": {
                        |      "@type": "xsd:integer",
                        |      "@value": 5
                        |    }
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  )
      } yield assertTrue(
        result.createResource.flatValues.headOption.flatMap(_.orderHint) == Some(5),
      )
    },
    test("createResourceRequestV2 rejects duplicate knora-api:valueHasOrder for same property") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        uuid   <- Random.nextUUID
        actual <- service(
                    _.createResourceRequestV2(
                      """{
                        |  "@type": "ex:Thing",
                        |  "rdfs:label": "test resource",
                        |  "ka:attachedToProject": { "@id": "http://rdfh.ch/projects/0001" },
                        |  "ex:hasInteger": [
                        |    {
                        |      "@type": "ka:IntValue",
                        |      "ka:intValueAsInt": 1,
                        |      "ka:valueHasOrder": {
                        |        "@type": "xsd:integer",
                        |        "@value": 0
                        |      }
                        |    },
                        |    {
                        |      "@type": "ka:IntValue",
                        |      "ka:intValueAsInt": 2,
                        |      "ka:valueHasOrder": {
                        |        "@type": "xsd:integer",
                        |        "@value": 0
                        |      }
                        |    }
                        |  ],
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(containsString("Duplicate knora-api:valueHasOrder")),
      )
    },
    test(
      "createResourceRequestV2 accepts explicit valueHasOrder that equals another value's implicit index",
    ) {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        uuid   <- Random.nextUUID
        result <- service(
                    _.createResourceRequestV2(
                      """{
                        |  "@type": "ex:Thing",
                        |  "rdfs:label": "test resource",
                        |  "ka:attachedToProject": { "@id": "http://rdfh.ch/projects/0001" },
                        |  "ex:hasInteger": [
                        |    {
                        |      "@type": "ka:IntValue",
                        |      "ka:intValueAsInt": 1,
                        |      "ka:valueHasOrder": {
                        |        "@type": "xsd:integer",
                        |        "@value": 1
                        |      }
                        |    },
                        |    {
                        |      "@type": "ka:IntValue",
                        |      "ka:intValueAsInt": 2
                        |    }
                        |  ],
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  )
      } yield assertTrue(result.createResource.flatValues.size == 2)
    },
    test("createResourceRequestV2 accepts explicit valueHasOrder that does not collide with any implicit order") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        uuid   <- Random.nextUUID
        result <- service(
                    _.createResourceRequestV2(
                      """{
                        |  "@type": "ex:Thing",
                        |  "rdfs:label": "test resource",
                        |  "ka:attachedToProject": { "@id": "http://rdfh.ch/projects/0001" },
                        |  "ex:hasInteger": [
                        |    {
                        |      "@type": "ka:IntValue",
                        |      "ka:intValueAsInt": 1,
                        |      "ka:valueHasOrder": {
                        |        "@type": "xsd:integer",
                        |        "@value": 5
                        |      }
                        |    },
                        |    {
                        |      "@type": "ka:IntValue",
                        |      "ka:intValueAsInt": 2
                        |    }
                        |  ],
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  )
      } yield assertTrue(result.createResource.flatValues.size == 2)
    },
    test("createResourceRequestV2 rejects non-integer knora-api:valueHasOrder") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        uuid   <- Random.nextUUID
        actual <- service(
                    _.createResourceRequestV2(
                      """{
                        |  "@type": "ex:Thing",
                        |  "rdfs:label": "test resource",
                        |  "ka:attachedToProject": { "@id": "http://rdfh.ch/projects/0001" },
                        |  "ex:hasInteger": {
                        |    "@type": "ka:IntValue",
                        |    "ka:intValueAsInt": 42,
                        |    "ka:valueHasOrder": "abc"
                        |  },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  ).exit
      } yield assert(actual)(fails(anything))
    },
  ).provide(
    AdministrativePermissionRepoInMemory.layer,
    AdministrativePermissionService.layer,
    ApiComplexV2JsonLdRequestParser.layer,
    GroupService.layer,
    TestDefinitionIris.converterLayer,
    IriService.layer,
    KnoraGroupRepoInMemory.layer,
    KnoraGroupService.layer,
    KnoraProjectRepoInMemory.layer,
    KnoraProjectService.layer,
    KnoraUserRepoInMemory.layer,
    KnoraUserService.layer,
    KnoraUserToUserConverter.layer,
    LicenseRepo.layer,
    StandoffMappingServiceFake.layer,
    OntologyRepoInMemory.emptyLayer,
    PasswordService.layer,
    ProjectService.layer,
    SipiServiceMock.layer,
    TestStringFormatter.layer,
    TriplestoreServiceInMemory.emptyLayer,
    UserService.layer,
    AppConfig.layer,
  )

  private val placeholderDisabledSuite = suite("with allow-placeholder = false")(
    test("createValueV2FromJsonLd rejects a placeholder FileValue") {
      for {
        _      <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        actual <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(containsString("placeholder sentinel 'urn:dasch:placeholder'") && containsString("not allowed")),
      )
    },
    test("updateValueV2fromJsonLd rejects a placeholder FileValue") {
      for {
        _      <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        actual <- service(
                    _.updateValueV2fromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(containsString("placeholder sentinel 'urn:dasch:placeholder'") && containsString("not allowed")),
      )
    },
    test("createResourceRequestV2 rejects a placeholder FileValue") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        _      <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        uuid   <- Random.nextUUID
        actual <- service(
                    _.createResourceRequestV2(
                      s"""
                         |{
                         |  "@type" : "ex:Thing",
                         |  "rdfs:label" : "test resource",
                         |  "ka:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
                         |  "ex:hasOtherThingValue" : {
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
                         |  }
                         |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(containsString("placeholder sentinel 'urn:dasch:placeholder'") && containsString("not allowed")),
      )
    },
    test("createValueV2FromJsonLd rejects a placeholder copyrightHolder") {
      for {
        _      <- configureSipiServiceMock()
        actual <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasCopyrightHolder" : "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(
          containsString("copyrightHolder") &&
            containsString("placeholder sentinel 'urn:dasch:placeholder'") &&
            containsString("not allowed"),
        ),
      )
    },
    test("createValueV2FromJsonLd rejects a placeholder authorship element") {
      for {
        _      <- configureSipiServiceMock()
        actual <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasAuthorship" : [ "urn:dasch:placeholder" ]
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(
          containsString("authorship") &&
            containsString("placeholder sentinel 'urn:dasch:placeholder'") &&
            containsString("not allowed"),
        ),
      )
    },
    test("updateValueV2fromJsonLd rejects a placeholder copyrightHolder") {
      for {
        _      <- configureSipiServiceMock()
        actual <- service(
                    _.updateValueV2fromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasCopyrightHolder" : "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(
          containsString("copyrightHolder") &&
            containsString("placeholder sentinel 'urn:dasch:placeholder'") &&
            containsString("not allowed"),
        ),
      )
    },
    test("updateValueV2fromJsonLd rejects a placeholder authorship element") {
      for {
        _      <- configureSipiServiceMock()
        actual <- service(
                    _.updateValueV2fromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasAuthorship" : [ "Mr. Smith", "urn:dasch:placeholder" ]
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(
          containsString("authorship") &&
            containsString("placeholder sentinel 'urn:dasch:placeholder'") &&
            containsString("not allowed"),
        ),
      )
    },
    test("createResourceRequestV2 rejects a placeholder copyrightHolder") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        _      <- configureSipiServiceMock()
        uuid   <- Random.nextUUID
        actual <- service(
                    _.createResourceRequestV2(
                      s"""
                         |{
                         |  "@type" : "ex:Thing",
                         |  "rdfs:label" : "test resource",
                         |  "ka:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
                         |  "ex:hasOtherThingValue" : {
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasCopyrightHolder" : "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
                         |  }
                         |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(
          containsString("copyrightHolder") &&
            containsString("placeholder sentinel 'urn:dasch:placeholder'") &&
            containsString("not allowed"),
        ),
      )
    },
    test("createResourceRequestV2 rejects a placeholder authorship element") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        _      <- configureSipiServiceMock()
        uuid   <- Random.nextUUID
        actual <- service(
                    _.createResourceRequestV2(
                      s"""
                         |{
                         |  "@type" : "ex:Thing",
                         |  "rdfs:label" : "test resource",
                         |  "ka:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
                         |  "ex:hasOtherThingValue" : {
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasAuthorship" : [ "urn:dasch:placeholder" ]
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
                         |  }
                         |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(
          containsString("authorship") &&
            containsString("placeholder sentinel 'urn:dasch:placeholder'") &&
            containsString("not allowed"),
        ),
      )
    },
    test("createValueV2FromJsonLd rejects a placeholder licenseIri") {
      for {
        _      <- configureSipiServiceMock()
        actual <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasLicense" : { "@id" : "urn:dasch:placeholder" }
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(
          containsString("licenseIri") &&
            containsString("placeholder sentinel 'urn:dasch:placeholder'") &&
            containsString("not allowed"),
        ),
      )
    },
    test("updateValueV2fromJsonLd rejects a placeholder licenseIri") {
      for {
        _      <- configureSipiServiceMock()
        actual <- service(
                    _.updateValueV2fromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasLicense" : { "@id" : "urn:dasch:placeholder" }
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(
          containsString("licenseIri") &&
            containsString("placeholder sentinel 'urn:dasch:placeholder'") &&
            containsString("not allowed"),
        ),
      )
    },
    test("createResourceRequestV2 rejects a placeholder licenseIri") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        _      <- configureSipiServiceMock()
        uuid   <- Random.nextUUID
        actual <- service(
                    _.createResourceRequestV2(
                      s"""
                         |{
                         |  "@type" : "ex:Thing",
                         |  "rdfs:label" : "test resource",
                         |  "ka:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
                         |  "ex:hasOtherThingValue" : {
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasLicense" : { "@id" : "urn:dasch:placeholder" }
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
                         |  }
                         |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  ).exit
      } yield assert(actual)(
        fails(
          containsString("licenseIri") &&
            containsString("placeholder sentinel 'urn:dasch:placeholder'") &&
            containsString("not allowed"),
        ),
      )
    },
  ).provide(
    AdministrativePermissionRepoInMemory.layer,
    AdministrativePermissionService.layer,
    ApiComplexV2JsonLdRequestParser.layer,
    GroupService.layer,
    TestDefinitionIris.converterLayer,
    IriService.layer,
    KnoraGroupRepoInMemory.layer,
    KnoraGroupService.layer,
    KnoraProjectRepoInMemory.layer,
    KnoraProjectService.layer,
    KnoraUserRepoInMemory.layer,
    KnoraUserService.layer,
    KnoraUserToUserConverter.layer,
    LicenseRepo.layer,
    StandoffMappingServiceFake.layer,
    OntologyRepoInMemory.emptyLayer,
    PasswordService.layer,
    ProjectService.layer,
    SipiServiceMock.layer,
    TestStringFormatter.layer,
    TriplestoreServiceInMemory.emptyLayer,
    UserService.layer,
    appConfigLayerWith(false),
  )

  private def fileValueCopyrightHolder(uv: UpdateValueV2): Option[CopyrightHolder] =
    uv match
      case uvc: UpdateValueContentV2 =>
        uvc.valueContent match
          case fvc: FileValueContentV2 => fvc.fileValue.copyrightHolder
          case _                       => None
      case _ => None

  private def fileValueAuthorship(uv: UpdateValueV2): Option[List[Authorship]] =
    uv match
      case uvc: UpdateValueContentV2 =>
        uvc.valueContent match
          case fvc: FileValueContentV2 => fvc.fileValue.authorship
          case _                       => None
      case _ => None

  private def fileValueLicenseIri(uv: UpdateValueV2): Option[LicenseIri] =
    uv match
      case uvc: UpdateValueContentV2 =>
        uvc.valueContent match
          case fvc: FileValueContentV2 => fvc.fileValue.licenseIri
          case _                       => None
      case _ => None

  private def createResourceFileValue(req: CreateResourceRequestV2): Option[FileValueV2] =
    req.createResource.flatValues
      .map(_.valueContent)
      .collectFirst { case fvc: FileValueContentV2 => fvc.fileValue }

  private val placeholderAllowedSuite = suite("with allow-placeholder = true")(
    test("createValueV2FromJsonLd accepts a placeholder FileValue") {
      for {
        _      <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        result <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        result.valueContent match {
          case fvc: FileValueContentV2 => fvc.hasPlaceholderAsset
          case _                       => false
        },
      )
    },
    test("createValueV2FromJsonLd accepts a placeholder copyrightHolder") {
      for {
        _      <- configureSipiServiceMock()
        result <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasCopyrightHolder" : "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        result.valueContent match {
          case fvc: FileValueContentV2 =>
            fvc.fileValue.copyrightHolder.contains(CopyrightHolder.unsafeFrom("urn:dasch:placeholder"))
          case _ => false
        },
      )
    },
    test("createValueV2FromJsonLd accepts a placeholder authorship element") {
      for {
        _      <- configureSipiServiceMock()
        result <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasAuthorship" : [ "urn:dasch:placeholder" ]
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        result.valueContent match {
          case fvc: FileValueContentV2 =>
            fvc.fileValue.authorship.exists(_.contains(Authorship.unsafeFrom("urn:dasch:placeholder")))
          case _ => false
        },
      )
    },
    test("updateValueV2fromJsonLd accepts a placeholder FileValue") {
      for {
        _      <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        result <- service(
                    _.updateValueV2fromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        result match {
          case uvc: UpdateValueContentV2 =>
            uvc.valueContent match {
              case fvc: FileValueContentV2 => fvc.hasPlaceholderAsset
              case _                       => false
            }
          case _ => false
        },
      )
    },
    test("updateValueV2fromJsonLd accepts a placeholder copyrightHolder") {
      for {
        _      <- configureSipiServiceMock()
        result <- service(
                    _.updateValueV2fromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasCopyrightHolder" : "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        fileValueCopyrightHolder(result).contains(CopyrightHolder.unsafeFrom("urn:dasch:placeholder")),
      )
    },
    test("updateValueV2fromJsonLd accepts a placeholder authorship element") {
      for {
        _      <- configureSipiServiceMock()
        result <- service(
                    _.updateValueV2fromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasAuthorship" : [ "urn:dasch:placeholder" ]
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        fileValueAuthorship(result).exists(_.contains(Authorship.unsafeFrom("urn:dasch:placeholder"))),
      )
    },
    test("createResourceRequestV2 accepts a placeholder FileValue") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        _      <- ZIO.serviceWithZIO[SipiServiceMock](_.assertNoInteraction)
        uuid   <- Random.nextUUID
        result <- service(
                    _.createResourceRequestV2(
                      s"""
                         |{
                         |  "@type" : "ex:Thing",
                         |  "rdfs:label" : "test resource",
                         |  "ka:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
                         |  "ex:hasOtherThingValue" : {
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
                         |  }
                         |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  )
      } yield assertTrue(
        createResourceFileValue(result).exists(_.internalFilename == "urn:dasch:placeholder"),
      )
    },
    test("createResourceRequestV2 accepts a placeholder copyrightHolder") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        _      <- configureSipiServiceMock()
        uuid   <- Random.nextUUID
        result <- service(
                    _.createResourceRequestV2(
                      s"""
                         |{
                         |  "@type" : "ex:Thing",
                         |  "rdfs:label" : "test resource",
                         |  "ka:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
                         |  "ex:hasOtherThingValue" : {
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasCopyrightHolder" : "urn:dasch:placeholder"
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
                         |  }
                         |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  )
      } yield assertTrue(
        createResourceFileValue(result)
          .flatMap(_.copyrightHolder)
          .contains(CopyrightHolder.unsafeFrom("urn:dasch:placeholder")),
      )
    },
    test("createResourceRequestV2 accepts a placeholder authorship element") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        _      <- configureSipiServiceMock()
        uuid   <- Random.nextUUID
        result <- service(
                    _.createResourceRequestV2(
                      s"""
                         |{
                         |  "@type" : "ex:Thing",
                         |  "rdfs:label" : "test resource",
                         |  "ka:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
                         |  "ex:hasOtherThingValue" : {
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasAuthorship" : [ "urn:dasch:placeholder" ]
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
                         |  }
                         |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  )
      } yield assertTrue(
        createResourceFileValue(result)
          .flatMap(_.authorship)
          .exists(_.contains(Authorship.unsafeFrom("urn:dasch:placeholder"))),
      )
    },
    test("createValueV2FromJsonLd accepts a placeholder licenseIri") {
      for {
        _      <- configureSipiServiceMock()
        result <- service(
                    _.createValueV2FromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasLicense" : { "@id" : "urn:dasch:placeholder" }
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        result.valueContent match {
          case fvc: FileValueContentV2 => fvc.fileValue.licenseIri.contains(LicenseIri.PLACEHOLDER)
          case _                       => false
        },
      )
    },
    test("updateValueV2fromJsonLd accepts a placeholder licenseIri") {
      for {
        _      <- configureSipiServiceMock()
        result <- service(
                    _.updateValueV2fromJsonLd(
                      s"""
                         |{
                         |  "@id" : "http://rdfh.ch/0001/a-thing",
                         |  "@type" : "ex:Thing",
                         |  "ex:hasOtherThingValue" : {
                         |    "@id" : "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw",
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasLicense" : { "@id" : "urn:dasch:placeholder" }
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                         |  }
                         |}""".stripMargin,
                    ),
                  )
      } yield assertTrue(
        fileValueLicenseIri(result).contains(LicenseIri.PLACEHOLDER),
      )
    },
    test("createResourceRequestV2 accepts a placeholder licenseIri") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        _      <- configureSipiServiceMock()
        uuid   <- Random.nextUUID
        result <- service(
                    _.createResourceRequestV2(
                      s"""
                         |{
                         |  "@type" : "ex:Thing",
                         |  "rdfs:label" : "test resource",
                         |  "ka:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
                         |  "ex:hasOtherThingValue" : {
                         |    "@type" : "ka:StillImageFileValue",
                         |    "ka:fileValueHasFilename": "internalFilename.ext",
                         |    "ka:hasLicense" : { "@id" : "urn:dasch:placeholder" }
                         |  },
                         |  "@context": {
                         |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                         |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                         |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
                         |  }
                         |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  )
      } yield assertTrue(
        createResourceFileValue(result).flatMap(_.licenseIri).contains(LicenseIri.PLACEHOLDER),
      )
    },
  ).provide(
    AdministrativePermissionRepoInMemory.layer,
    AdministrativePermissionService.layer,
    ApiComplexV2JsonLdRequestParser.layer,
    GroupService.layer,
    TestDefinitionIris.converterLayer,
    IriService.layer,
    KnoraGroupRepoInMemory.layer,
    KnoraGroupService.layer,
    KnoraProjectRepoInMemory.layer,
    KnoraProjectService.layer,
    KnoraUserRepoInMemory.layer,
    KnoraUserService.layer,
    KnoraUserToUserConverter.layer,
    LicenseRepo.layer,
    StandoffMappingServiceFake.layer,
    OntologyRepoInMemory.emptyLayer,
    PasswordService.layer,
    ProjectService.layer,
    SipiServiceMock.layer,
    TestStringFormatter.layer,
    TriplestoreServiceInMemory.emptyLayer,
    UserService.layer,
    appConfigLayerWith(true),
  )

  private val resourceAuthorshipSuite = suite("resourceAuthorship (data side)")(
    test("createResourceRequestV2 parses knora-api:hasResourceAuthorship onto the resource") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        uuid   <- Random.nextUUID
        result <- service(
                    _.createResourceRequestV2(
                      """{
                        |  "@type": "ex:Thing",
                        |  "rdfs:label": "test resource",
                        |  "ka:attachedToProject": { "@id": "http://rdfh.ch/projects/0001" },
                        |  "ka:hasResourceAuthorship": [ "Lotte Reiniger", "Hilma af Klint" ],
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  )
        // Authorship is a plain multi-valued datatype property (no rdf:List, no ORDER BY on read),
        // so order does not round-trip through the triplestore. Compare as an unordered set.
      } yield assertTrue(
        result.createResource.resourceAuthorship.toSet ==
          Set(Authorship.unsafeFrom("Lotte Reiniger"), Authorship.unsafeFrom("Hilma af Klint")),
      )
    },
    test("createResourceRequestV2 parses hasResourceAuthorship sent as typed value objects (dsp-tools serialisation)") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        uuid   <- Random.nextUUID
        result <- service(
                    _.createResourceRequestV2(
                      """{
                        |  "@type": "ex:Thing",
                        |  "rdfs:label": "test resource",
                        |  "ka:attachedToProject": { "@id": "http://rdfh.ch/projects/0001" },
                        |  "ka:hasResourceAuthorship": [
                        |    { "@value": "Lotte Reiniger", "@type": "xsd:string" },
                        |    { "@value": "Hilma af Klint", "@type": "xsd:string" }
                        |  ],
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
                        |    "xsd": "http://www.w3.org/2001/XMLSchema#"
                        |  }
                        |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  )
        // dsp-tools serialises the bare datatype property as JSON-LD value objects; the order-index
        // injection must leave these untouched, otherwise expansion fails with INVALID_VALUE_OBJECT.
      } yield assertTrue(
        result.createResource.resourceAuthorship.toSet ==
          Set(Authorship.unsafeFrom("Lotte Reiniger"), Authorship.unsafeFrom("Hilma af Klint")),
      )
    },
    test("createResourceRequestV2 leaves resourceAuthorship empty when none is provided") {
      for {
        _      <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject))
        uuid   <- Random.nextUUID
        result <- service(
                    _.createResourceRequestV2(
                      """{
                        |  "@type": "ex:Thing",
                        |  "rdfs:label": "test resource",
                        |  "ka:attachedToProject": { "@id": "http://rdfh.ch/projects/0001" },
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                        |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#"
                        |  }
                        |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  )
      } yield assertTrue(result.createResource.resourceAuthorship.isEmpty)
    },
    test("updateResourceAuthorshipRequestV2 parses the resource IRI and the new authorship") {
      for {
        uuid   <- Random.nextUUID
        result <- service(
                    _.updateResourceAuthorshipRequestV2(
                      """{
                        |  "@id": "http://rdfh.ch/0001/a-thing",
                        |  "@type": "ex:Thing",
                        |  "ka:hasResourceAuthorship": [ "Lotte Reiniger", "Hilma af Klint" ],
                        |  "@context": {
                        |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
                        |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
                        |  }
                        |}""".stripMargin,
                      TestDataFactory.User.rootUser,
                      uuid,
                    ),
                  )
        // Order does not round-trip through the triplestore, so compare as an unordered set.
      } yield assertTrue(
        result.resourceIri.value == "http://rdfh.ch/0001/a-thing",
        result.resourceAuthorship.toSet ==
          Set(Authorship.unsafeFrom("Lotte Reiniger"), Authorship.unsafeFrom("Hilma af Klint")),
      )
    },
  ).provide(
    AdministrativePermissionRepoInMemory.layer,
    AdministrativePermissionService.layer,
    ApiComplexV2JsonLdRequestParser.layer,
    GroupService.layer,
    TestDefinitionIris.converterLayer,
    IriService.layer,
    KnoraGroupRepoInMemory.layer,
    KnoraGroupService.layer,
    KnoraProjectRepoInMemory.layer,
    KnoraProjectService.layer,
    KnoraUserRepoInMemory.layer,
    KnoraUserService.layer,
    KnoraUserToUserConverter.layer,
    LicenseRepo.layer,
    StandoffMappingServiceFake.layer,
    OntologyRepoInMemory.emptyLayer,
    PasswordService.layer,
    ProjectService.layer,
    SipiServiceMock.layer,
    TestStringFormatter.layer,
    TriplestoreServiceInMemory.emptyLayer,
    UserService.layer,
    AppConfig.layer,
  )

  private val valueIri = "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw"

  private def valueRequest(valueType: String, fields: String*) = valueRequestOfType(s"ka:$valueType", fields*)

  private def valueRequestOfType(valueType: String, fields: String*) =
    s"""{
       |  "@id": "http://rdfh.ch/0001/a-thing",
       |  "@type": "ex:Thing",
       |  "ex:hasValue": {
       |    ${(Seq(s""""@id": "$valueIri"""", s""""@type": "$valueType"""") ++ fields).mkString(", ")}
       |  },
       |  "@context": {
       |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
       |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
       |    "xsd": "http://www.w3.org/2001/XMLSchema#"
       |  }
       |}""".stripMargin

  private def resourceRequest(valueType: String, fields: String*) =
    s"""{
       |  "@type": "ex:Thing",
       |  "rdfs:label": "a thing",
       |  "ka:attachedToProject": { "@id": "${TestDataFactory.someProject.id.value}" },
       |  "ex:hasValue": { ${(s""""@type": "ka:$valueType"""" +: fields).mkString(", ")} },
       |  "@context": {
       |    "ka": "http://api.knora.org/ontology/knora-api/v2#",
       |    "ex": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
       |    "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
       |    "xsd": "http://www.w3.org/2001/XMLSchema#"
       |  }
       |}""".stripMargin

  private def createResource(valueType: String, fields: String*) =
    for {
      _       <- ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject).orDie)
      uuid    <- Random.nextUUID
      request <- service(
                   _.createResourceRequestV2(
                     resourceRequest(valueType, fields*),
                     TestDataFactory.User.rootUser,
                     uuid,
                   ),
                 )
    } yield request
  private def createValue(valueType: String, fields: String*) =
    service(_.createValueV2FromJsonLd(valueRequest(valueType, fields*)))
  private def updateValue(valueType: String, fields: String*) =
    service(_.updateValueV2fromJsonLd(valueRequest(valueType, fields*)))

  private def refusals(valueType: String, fields: String*) =
    ZIO.foreach(
      List(createResource(valueType, fields*), createValue(valueType, fields*), updateValue(valueType, fields*)),
    )(_.either.map(_.left.toOption))

  private def acceptances(valueType: String, fields: String*) =
    createResource(valueType, fields*) *> createValue(valueType, fields*) *> updateValue(valueType, fields*)

  private val permissions = """"ka:hasPermissions": "CR knora-admin:Creator""""

  private def interval(start: String, end: String) = Seq(
    s""""ka:intervalValueHasStart": { "@type": "xsd:decimal", "@value": "$start" }""",
    s""""ka:intervalValueHasEnd": { "@type": "xsd:decimal", "@value": "$end" }""",
  )

  private val fileMimeTypes = Map(
    "StillImageFileValue"       -> "image/jpx",
    "StillImageVectorFileValue" -> "image/svg+xml",
    "DocumentFileValue"         -> "application/pdf",
    "TextFileValue"             -> "text/plain",
    "AudioFileValue"            -> "audio/mpeg",
    "MovingImageFileValue"      -> "video/mp4",
    "ArchiveFileValue"          -> "application/zip",
  )
  private val filename = """"ka:fileValueHasFilename": "internalFilename.ext""""

  private val valueChecksSuite = suite("values that no request may write")(
    test("a file whose MIME type does not fit the type of the value") {
      checkAll(Gen.fromIterable(for { (t, own) <- fileMimeTypes; (_, m) <- fileMimeTypes if m != own } yield (t, m))) {
        case (valueType, mimeType) =>
          configureSipiServiceMock(mimeType) *> refusals(valueType, filename)
            .map(messages => assertTrue(messages.forall(_.exists(_.contains(s"has MIME type $mimeType")))))
      }
    },
    test("a file whose MIME type fits the type of the value is accepted") {
      checkAll(Gen.fromIterable(fileMimeTypes)) { case (valueType, mimeType) =>
        configureSipiServiceMock(mimeType) *> acceptances(valueType, filename).as(assertCompletes)
      }
    },
    test("an interval that starts or ends before 0") {
      checkAll(Gen.fromIterable(List(("-1", "2"), ("-2", "-1"), ("0", "-0.5")))) { case (start, end) =>
        refusals("IntervalValue", interval(start, end)*)
          .map(messages => assertTrue(messages.forall(_.exists(_.contains("must not be negative")))))
      }
    },
    test("an interval that ends before it starts") {
      refusals("IntervalValue", interval("2.5", "2.4")*)
        .map(messages => assertTrue(messages.forall(_.exists(_.contains("must not be before its start")))))
    },
    test("an interval that starts at 0 or ends when it starts is accepted") {
      checkAll(Gen.fromIterable(List(("0", "0"), ("2.5", "2.5"), ("0", "7")))) { case (start, end) =>
        acceptances("IntervalValue", interval(start, end)*).as(assertCompletes)
      }
    },
    test("a color that is not a hexadecimal color code") {
      checkAll(Gen.fromIterable(List("red", "", "ff3333", "#ff33", "#gg3333", "#ff333333", "#ff3333\\n"))) { color =>
        refusals("ColorValue", s""""ka:colorValueAsColor": "$color"""")
          .map(messages => assertTrue(messages.forall(_.exists(_.contains("Invalid color")))))
      }
    },
    test("a hexadecimal color code of three or six digits is accepted") {
      checkAll(Gen.fromIterable(List("#ff3333", "#FFF"))) { color =>
        acceptances("ColorValue", s""""ka:colorValueAsColor": "$color"""").as(assertCompletes)
      }
    },
  )

  private val updateWithPermissionsSuite = suite("updateValueV2fromJsonLd with permissions")(
    test("refuses invalid content") {
      checkAll(
        Gen.fromIterable(
          List(
            ("ColorValue", """"ka:colorValueAsColor": "red""""),
            ("IntValue", """"ka:intValueAsInt": "many""""),
            ("IntValue", """"ka:valueHasComment": "a comment""""),
            ("IntValue", """"ka:decimalValueAsDecimal": { "@type": "xsd:decimal", "@value": "1.5" }"""),
            ("TextValue", """"ka:valueAsString": """""),
          ),
        ),
      ) { case (valueType, content) =>
        updateValue(valueType, content, permissions).exit.map(actual => assert(actual)(fails(anything)))
      }
    },
    test("changes only the permissions when no content is sent") {
      val metadata = Seq(
        s""""ka:newValueVersionIri": { "@id": "${valueIri}2" }""",
        """"ka:valueCreationDate": { "@type": "xsd:dateTimeStamp", "@value": "2020-06-04T11:36:54.502951Z" }""",
        """"ka:valueHasUUID": "mr9i2aUUJolv64V_9hYdTw"""",
        """"ka:attachedToUser": { "@id": "http://rdfh.ch/users/9XBCrDV3SRa7kS1WwynB4Q" }""",
        """"ka:userHasPermission": "CR"""",
      )
      for {
        minimal <- updateValue("IntValue", permissions)
        full    <- updateValue("IntValue", permissions +: metadata*)
      } yield assert(List(minimal, full))(forall(isSubtype[UpdateValuePermissionsV2](anything)))
    },
    test("reads the type of the value in every schema when only the permissions change") {
      val types = List("knora-api/v2#IntValue", "knora-api/simple/v2#IntValue", "knora-base#IntValue")
      ZIO
        .foreach(types) { path =>
          val host = if (path.startsWith("knora-base")) "http://www.knora.org" else "http://api.knora.org"
          service(_.updateValueV2fromJsonLd(valueRequestOfType(s"$host/ontology/$path", permissions)))
        }
        .map(actual =>
          assertTrue(actual.collect { case it: UpdateValuePermissionsV2 =>
            it.valueType
          } == types.map(_ => KnownIris.KnoraBase.IntValue)),
        )
    },
    test("refuses a type of a value that is not a class") {
      ZIO
        .foreach(List("http://rdfh.ch/0001/a-thing", "http://api.knora.org/ontology/knora-api/v2"))(iri =>
          service(_.updateValueV2fromJsonLd(valueRequestOfType(iri, permissions))).either,
        )
        .map(actual => assertTrue(actual.forall(_.isLeft)))
    },
    test("changes content and permissions when both are sent") {
      updateValue("IntValue", """"ka:intValueAsInt": 4""", permissions)
        .map(actual => assert(actual)(isSubtype[UpdateValueContentV2](anything)))
    },
  )

  val spec = suite("ApiComplexV2JsonLdRequestParser")(
    suite("values")(knoraApiValueModelSuite, valueChecksSuite, updateWithPermissionsSuite).provide(
      AdministrativePermissionRepoInMemory.layer,
      AdministrativePermissionService.layer,
      ApiComplexV2JsonLdRequestParser.layer,
      GroupService.layer,
      TestDefinitionIris.converterLayer,
      IriService.layer,
      KnoraGroupRepoInMemory.layer,
      KnoraGroupService.layer,
      KnoraProjectRepoInMemory.layer,
      KnoraProjectService.layer,
      KnoraUserRepoInMemory.layer,
      KnoraUserService.layer,
      KnoraUserToUserConverter.layer,
      LicenseRepo.layer,
      StandoffMappingServiceFake.layer,
      OntologyRepoInMemory.emptyLayer,
      PasswordService.layer,
      ProjectService.layer,
      SipiServiceMock.layer,
      TestStringFormatter.layer,
      TriplestoreServiceInMemory.emptyLayer,
      UserService.layer,
      AppConfig.layer,
    ),
    valueHasOrderSuite,
    placeholderDisabledSuite,
    placeholderAllowedSuite,
    resourceAuthorshipSuite,
  )
}
