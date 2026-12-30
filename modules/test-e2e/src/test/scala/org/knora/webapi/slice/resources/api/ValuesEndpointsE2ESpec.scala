/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.api
import org.junit.runner.RunWith
import org.xmlunit.builder.DiffBuilder
import org.xmlunit.builder.Input
import org.xmlunit.diff.Diff
import sttp.client4.*
import sttp.model.StatusCode
import zio.*
import zio.json.*
import zio.json.ast.*
import zio.test.*

import java.net.URI
import java.nio.file.Paths
import java.time.Instant
import java.util.UUID
import scala.xml.XML

import dsp.errors.AssertionException
import dsp.errors.BadRequestException
import dsp.valueobjects.UuidUtil
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.*
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex as KA
import org.knora.webapi.messages.OntologyConstants.Rdfs
import org.knora.webapi.messages.OntologyConstants.Xsd
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.ValuesValidator
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.util.rdf.*
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.api.v2.values.ReorderValuesRequest
import org.knora.webapi.slice.api.v2.values.ReorderValuesResponse
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.search.TestQueryIris
import org.knora.webapi.slice.search.repo.GetResourceWithSpecifiedPropertiesGravsearchQuery
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.testservices.RequestsUpdates.addVersionQueryParam
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.ResponseOps.assert400
import org.knora.webapi.testservices.ResponseOps.assert401
import org.knora.webapi.testservices.ResponseOps.assert403
import org.knora.webapi.testservices.ResponseOps.assert404
import org.knora.webapi.testservices.TestApiClient
import org.knora.webapi.testservices.TestResourcesApiClient
import org.knora.webapi.util.*

@RunWith(classOf[DspZTestJUnitRunner])
class ValuesEndpointsE2ESpec extends E2EZSpec { self =>

  private val intValueIri                      = new MutableTestIri
  private val intValueWithCustomPermissionsIri = new MutableTestIri
  private val intValueForRsyncIri              = new MutableTestIri
  private val textValueWithoutStandoffIri      = new MutableTestIri
  private val textValueWithStandoffIri         = new MutableTestIri
  private val textValueWithEscapeIri           = new MutableTestIri
  private val decimalValueIri                  = new MutableTestIri
  private val dateValueIri                     = new MutableTestIri
  private val booleanValueIri                  = new MutableTestIri
  private val geometryValueIri                 = new MutableTestIri
  private val intervalValueIri                 = new MutableTestIri
  private val timeValueIri                     = new MutableTestIri
  private val listValueIri                     = new MutableTestIri
  private val colorValueIri                    = new MutableTestIri
  private val uriValueIri                      = new MutableTestIri
  private val geonameValueIri                  = new MutableTestIri
  private val linkValueIri                     = new MutableTestIri

  private var integerValueUUID = UUID.randomUUID
  private var linkValueUUID    = UUID.randomUUID

  override val rdfDataObjects = List(
    RdfDataObject(path = "test_data/project_data/anything-data.ttl", name = "http://www.knora.org/data/0001/anything"),
  )

  object AThing {
    val iri: IRI = "http://rdfh.ch/0001/a-thing"
  }

  object TestDing {
    val iri: IRI = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw"

    val intValueIri: IRI      = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/dJ1ES8QTQNepFKF5-EAqdg"
    val decimalValueIri: IRI  = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/bXMwnrHvQH2DMjOFrGmNzg"
    val dateValueIri: IRI     = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/-rG4F5FTTu2iB5mTBPVn5Q"
    val booleanValueIri: IRI  = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/IN4R19yYR0ygi3K2VEHpUQ"
    val uriValueIri: IRI      = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/uBAmWuRhR-eo1u1eP7qqNg"
    val intervalValueIri: IRI = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/RbDKPKHWTC-0lkRKae-E6A"
    val timeValueIri: IRI     = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/l6DhS5SCT9WhXSoYEZRTRw"
    val colorValueIri: IRI    = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/TAziKNP8QxuyhC4Qf9-b6w"
    val geomValueIri: IRI     =
      "http://rdfh.ch/0001/http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/we-ybmj-SRen-91n4RaDOQ"
    val geonameValueIri: IRI             = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/hty-ONF8SwKN2RKU7rLKDg"
    val textValueWithStandoffIri: IRI    = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/rvB4eQ5MTF-Qxq0YgkwaDg"
    val textValueWithoutStandoffIri: IRI = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/SZyeLLmOTcCCuS3B0VksHQ"
    val listValueIri: IRI                = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/XAhEeE3kSVqM4JPGdLt4Ew"
    val linkValueIri: IRI                = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/uvRVxzL1RD-t9VIQ1TpfUw"

    val intValueUuid                 = "dJ1ES8QTQNepFKF5-EAqdg"
    val decimalValueUuid             = "bXMwnrHvQH2DMjOFrGmNzg"
    val dateValueUuid                = "-rG4F5FTTu2iB5mTBPVn5Q"
    val booleanValueUuid             = "IN4R19yYR0ygi3K2VEHpUQ"
    val uriValueUuid                 = "uBAmWuRhR-eo1u1eP7qqNg"
    val intervalValueUuid            = "RbDKPKHWTC-0lkRKae-E6A"
    val timeValueUuid                = "l6DhS5SCT9WhXSoYEZRTRw"
    val colorValueUuid               = "TAziKNP8QxuyhC4Qf9-b6w"
    val geomValueUuid                = "we-ybmj-SRen-91n4RaDOQ"
    val geonameValueUuid             = "hty-ONF8SwKN2RKU7rLKDg"
    val textValueWithStandoffUuid    = "rvB4eQ5MTF-Qxq0YgkwaDg"
    val textValueWithoutStandoffUuid = "SZyeLLmOTcCCuS3B0VksHQ"
    val listValueUuid                = "XAhEeE3kSVqM4JPGdLt4Ew"
    val linkValueUuid                = "uvRVxzL1RD-t9VIQ1TpfUw"
  }

  object AThingPicture {
    val iri: IRI                     = "http://rdfh.ch/0001/a-thing-picture"
    val stillImageFileValueUuid: IRI = "goZ7JFRNSeqF-dNxsqAS7Q"
  }

  private def getResourceWithValues(resourceIri: IRI, propertyIrisForGravsearch: Seq[SmartIri]) = {
    val gravsearchQuery: String =
      GetResourceWithSpecifiedPropertiesGravsearchQuery.build(
        resourceIri = ResourceIri.unsafeFrom(resourceIri),
        propertyIris = propertyIrisForGravsearch.map(it => PropertyIri.unsafeFrom(it.toInternalSchema.toIri)),
        converter = TestQueryIris.converter,
      )
    TestApiClient
      .postSparql(uri"/v2/searchextended", gravsearchQuery, anythingUser1)
      .flatMap(_.assert200)
      .mapAttempt(JsonLDUtil.parseJsonLD)
  }

  private def getValueFromResource(
    resource: JsonLDDocument,
    propertyIriInResult: SmartIri,
    expectedValueIri: IRI,
  ) = for {
    resourceIri    <- ZIO.fromEither(resource.body.getRequiredString(JsonLDKeywords.ID))
    propertyValues <- ZIO.fromEither(resource.body.getRequiredArray(propertyIriInResult.toString))
    matchingValues  = propertyValues.value.collect {
                       case jsonLDObject: JsonLDObject
                           if jsonLDObject.getRequiredString(JsonLDKeywords.ID).toOption.contains(expectedValueIri) =>
                         jsonLDObject
                     }
    _ <- ZIO
           .when(matchingValues.isEmpty) {
             val msg =
               s"Property <$propertyIriInResult> of resource <$resourceIri> does not have value <$expectedValueIri>"
             ZIO.fail(msg)
           }
    _ <- ZIO
           .when(matchingValues.size > 1) {
             val msg =
               s"Property <$propertyIriInResult> of resource <$resourceIri> has more than one value with the IRI <$expectedValueIri>"
             ZIO.fail(msg)
           }
  } yield matchingValues.head

  private def parseResourceLastModificationDate(resource: JsonLDDocument): Option[Instant] =
    resource.body
      .getObject(KA.LastModificationDate)
      .fold(e => throw BadRequestException(e), identity)
      .map { jsonLDObject =>
        jsonLDObject.requireStringWithValidation(
          JsonLDKeywords.VALUE,
          (s, errorFun) => ValuesValidator.xsdDateTimeStampToInstant(s).getOrElse(errorFun),
        )
      }

  private def getResourceLastModificationDate(resourceIri: IRI): ZIO[TestApiClient, Throwable, Option[Instant]] =
    TestApiClient
      .getJsonLdDocument(uri"/v2/resourcespreview/$resourceIri", anythingUser1)
      .flatMap(_.assert200)
      .mapAttempt(parseResourceLastModificationDate)

  private def checkLastModDate(
    resourceIri: IRI,
    maybePreviousLastModDate: Option[Instant],
    maybeUpdatedLastModDate: Option[Instant],
  ): IO[AssertionException, Unit] = ZIO
    .fromOption(maybeUpdatedLastModDate)
    .orElseFail(AssertionException(s"Resource $resourceIri has no knora-api:lastModificationDate"))
    .flatMap { updatedLastModDate =>
      maybePreviousLastModDate match {
        case Some(previousLastModDate) =>
          ZIO
            .fail(AssertionException(s"Last ModificationDate $updatedLastModDate is before $previousLastModDate"))
            .when(updatedLastModDate.isBefore(previousLastModDate))
            .unit
        case None => ZIO.unit
      }
    }

  private def getValue(
    resourceIri: IRI,
    maybePreviousLastModDate: Option[Instant],
    propertyIriForGravsearch: SmartIri,
    propertyIriInResult: SmartIri,
    expectedValueIri: IRI,
  ): ZIO[StringFormatter & TestApiClient, Serializable, JsonLDObject] = for {
    resource            <- getResourceWithValues(resourceIri, Seq(propertyIriForGravsearch))
    receivedResourceIri <- resource.body.getRequiredIdValueAsKnoraDataIri
    _                   <- ZIO
           .fail(AssertionException(s"Expected resource $resourceIri, received $receivedResourceIri"))
           .when(receivedResourceIri.toString != resourceIri)
    resourceLastModDate = parseResourceLastModificationDate(resource)
    _                  <- checkLastModDate(resourceIri, maybePreviousLastModDate, resourceLastModDate)
    value              <- getValueFromResource(resource, propertyIriInResult, expectedValueIri)
  } yield value

  private def createTextValueWithoutStandoffRequest(resourceIri: IRI, valueAsString: String): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasText" : {
       |    "@type" : "knora-api:TextValue",
       |    "knora-api:valueAsString" : "$valueAsString"
       |  },
       |  "@context" : {
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private val textValue1AsXmlWithStandardMapping: String =
    """<?xml version="1.0" encoding="UTF-8"?>
      |<text>
      |   This text links to another <a class="salsah-link" href="http://rdfh.ch/0001/another-thing">resource</a>.
      |   And this <strong id="link_id">strong value</strong> is linked by this <a class="internal-link" href="#link_id">link</a>
      |</text>""".stripMargin

  private val geometryValue1 =
    """{"status":"active","lineColor":"#ff3333","lineWidth":2,"points":[{"x":0.08098591549295775,"y":0.16741071428571427},{"x":0.7394366197183099,"y":0.7299107142857143}],"type":"rectangle","original_index":0}"""

  private def createTextValueWithStandoffRequest(
    resourceIri: IRI,
    textValueAsXml: String,
    mappingIri: StandoffMappingIri,
  ): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasText" : {
       |    "@type" : "knora-api:TextValue",
       |    "knora-api:textValueAsXml" : ${textValueAsXml.toJson},
       |    "knora-api:textValueHasMapping" : {
       |      "@id": "$mappingIri"
       |    }
       |  },
       |  "@context" : {
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private def createDateValueWithDayPrecisionRequest(
    resourceIri: IRI,
    dateValueHasCalendar: String,
    dateValueHasStartYear: Int,
    dateValueHasStartMonth: Int,
    dateValueHasStartDay: Int,
    dateValueHasStartEra: String,
    dateValueHasEndYear: Int,
    dateValueHasEndMonth: Int,
    dateValueHasEndDay: Int,
    dateValueHasEndEra: String,
  ): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasDate" : {
       |    "@type" : "knora-api:DateValue",
       |    "knora-api:dateValueHasCalendar" : "$dateValueHasCalendar",
       |    "knora-api:dateValueHasStartYear" : $dateValueHasStartYear,
       |    "knora-api:dateValueHasStartMonth" : $dateValueHasStartMonth,
       |    "knora-api:dateValueHasStartDay" : $dateValueHasStartDay,
       |    "knora-api:dateValueHasStartEra" : "$dateValueHasStartEra",
       |    "knora-api:dateValueHasEndYear" : $dateValueHasEndYear,
       |    "knora-api:dateValueHasEndMonth" : $dateValueHasEndMonth,
       |    "knora-api:dateValueHasEndDay" : $dateValueHasEndDay,
       |    "knora-api:dateValueHasEndEra" : "$dateValueHasEndEra"
       |  },
       |  "@context" : {
       |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private def createIslamicDateValueWithDayPrecisionRequest(
    resourceIri: IRI,
    dateValueHasCalendar: String,
    dateValueHasStartYear: Int,
    dateValueHasStartMonth: Int,
    dateValueHasStartDay: Int,
    dateValueHasEndYear: Int,
    dateValueHasEndMonth: Int,
    dateValueHasEndDay: Int,
  ): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasDate" : {
       |    "@type" : "knora-api:DateValue",
       |    "knora-api:dateValueHasCalendar" : "$dateValueHasCalendar",
       |    "knora-api:dateValueHasStartYear" : $dateValueHasStartYear,
       |    "knora-api:dateValueHasStartMonth" : $dateValueHasStartMonth,
       |    "knora-api:dateValueHasStartDay" : $dateValueHasStartDay,
       |    "knora-api:dateValueHasEndYear" : $dateValueHasEndYear,
       |    "knora-api:dateValueHasEndMonth" : $dateValueHasEndMonth,
       |    "knora-api:dateValueHasEndDay" : $dateValueHasEndDay
       |  },
       |  "@context" : {
       |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private def createDateValueWithMonthPrecisionRequest(
    resourceIri: IRI,
    dateValueHasCalendar: String,
    dateValueHasStartYear: Int,
    dateValueHasStartMonth: Int,
    dateValueHasStartEra: String,
    dateValueHasEndYear: Int,
    dateValueHasEndMonth: Int,
    dateValueHasEndEra: String,
  ): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasDate" : {
       |    "@type" : "knora-api:DateValue",
       |    "knora-api:dateValueHasCalendar" : "$dateValueHasCalendar",
       |    "knora-api:dateValueHasStartYear" : $dateValueHasStartYear,
       |    "knora-api:dateValueHasStartMonth" : $dateValueHasStartMonth,
       |    "knora-api:dateValueHasStartEra" : "$dateValueHasStartEra",
       |    "knora-api:dateValueHasEndYear" : $dateValueHasEndYear,
       |    "knora-api:dateValueHasEndMonth" : $dateValueHasEndMonth,
       |    "knora-api:dateValueHasEndEra" : "$dateValueHasEndEra"
       |  },
       |  "@context" : {
       |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private def createDateValueWithYearPrecisionRequest(
    resourceIri: IRI,
    dateValueHasCalendar: String,
    dateValueHasStartYear: Int,
    dateValueHasStartEra: String,
    dateValueHasEndYear: Int,
    dateValueHasEndEra: String,
  ): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasDate" : {
       |    "@type" : "knora-api:DateValue",
       |    "knora-api:dateValueHasCalendar" : "$dateValueHasCalendar",
       |    "knora-api:dateValueHasStartYear" : $dateValueHasStartYear,
       |    "knora-api:dateValueHasStartEra" : "$dateValueHasStartEra",
       |    "knora-api:dateValueHasEndYear" : $dateValueHasEndYear,
       |    "knora-api:dateValueHasEndEra" : "$dateValueHasEndEra"
       |  },
       |  "@context" : {
       |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private def updateTextValueWithoutStandoffRequest(resourceIri: IRI, valueIri: IRI, valueAsString: String): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasText" : {
       |    "@id" : "$valueIri",
       |    "@type" : "knora-api:TextValue",
       |    "knora-api:valueAsString" : "$valueAsString"
       |  },
       |  "@context" : {
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private val textValue2AsXmlWithStandardMapping: String =
    """<?xml version="1.0" encoding="UTF-8"?>
      |<text>
      |   This updated text links to another <a class="salsah-link" href="http://rdfh.ch/0001/another-thing">resource</a>.
      |</text>""".stripMargin

  private def updateTextValueWithCommentRequest(
    resourceIri: IRI,
    valueIri: IRI,
    valueAsString: String,
    valueHasComment: String,
  ): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasText" : {
       |    "@id" : "$valueIri",
       |    "@type" : "knora-api:TextValue",
       |    "knora-api:valueAsString" : ${Json.Str(valueAsString).toJson},
       |    "knora-api:valueHasComment" : "$valueHasComment"
       |  },
       |  "@context" : {
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private def updateDateValueWithDayPrecisionRequest(
    resourceIri: IRI,
    valueIri: IRI,
    dateValueHasCalendar: String,
    dateValueHasStartYear: Int,
    dateValueHasStartMonth: Int,
    dateValueHasStartDay: Int,
    dateValueHasStartEra: String,
    dateValueHasEndYear: Int,
    dateValueHasEndMonth: Int,
    dateValueHasEndDay: Int,
    dateValueHasEndEra: String,
  ): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasDate" : {
       |    "@id" : "$valueIri",
       |    "@type" : "knora-api:DateValue",
       |    "knora-api:dateValueHasCalendar" : "$dateValueHasCalendar",
       |    "knora-api:dateValueHasStartYear" : $dateValueHasStartYear,
       |    "knora-api:dateValueHasStartMonth" : $dateValueHasStartMonth,
       |    "knora-api:dateValueHasStartDay" : $dateValueHasStartDay,
       |    "knora-api:dateValueHasStartEra" : "$dateValueHasStartEra",
       |    "knora-api:dateValueHasEndYear" : $dateValueHasEndYear,
       |    "knora-api:dateValueHasEndMonth" : $dateValueHasEndMonth,
       |    "knora-api:dateValueHasEndDay" : $dateValueHasEndDay,
       |    "knora-api:dateValueHasEndEra" : "$dateValueHasEndEra"
       |  },
       |  "@context" : {
       |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private def updateDateValueWithMonthPrecisionRequest(
    resourceIri: IRI,
    valueIri: IRI,
    dateValueHasCalendar: String,
    dateValueHasStartYear: Int,
    dateValueHasStartMonth: Int,
    dateValueHasStartEra: String,
    dateValueHasEndYear: Int,
    dateValueHasEndMonth: Int,
    dateValueHasEndEra: String,
  ): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasDate" : {
       |    "@id" : "$valueIri",
       |    "@type" : "knora-api:DateValue",
       |    "knora-api:dateValueHasCalendar" : "$dateValueHasCalendar",
       |    "knora-api:dateValueHasStartYear" : $dateValueHasStartYear,
       |    "knora-api:dateValueHasStartMonth" : $dateValueHasStartMonth,
       |    "knora-api:dateValueHasStartEra" : "$dateValueHasStartEra",
       |    "knora-api:dateValueHasEndYear" : $dateValueHasEndYear,
       |    "knora-api:dateValueHasEndMonth" : $dateValueHasEndMonth,
       |    "knora-api:dateValueHasEndEra" : "$dateValueHasEndEra"
       |  },
       |  "@context" : {
       |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private def updateDateValueWithYearPrecisionRequest(
    resourceIri: IRI,
    valueIri: IRI,
    dateValueHasCalendar: String,
    dateValueHasStartYear: Int,
    dateValueHasStartEra: String,
    dateValueHasEndYear: Int,
    dateValueHasEndEra: String,
  ): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasDate" : {
       |    "@id" : "$valueIri",
       |    "@type" : "knora-api:DateValue",
       |    "knora-api:dateValueHasCalendar" : "$dateValueHasCalendar",
       |    "knora-api:dateValueHasStartYear" : $dateValueHasStartYear,
       |    "knora-api:dateValueHasStartEra" : "$dateValueHasStartEra",
       |    "knora-api:dateValueHasEndYear" : $dateValueHasEndYear,
       |    "knora-api:dateValueHasEndEra" : "$dateValueHasEndEra"
       |  },
       |  "@context" : {
       |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private val geometryValue2 =
    """{"status":"active","lineColor":"#ff3344","lineWidth":2,"points":[{"x":0.08098591549295775,"y":0.16741071428571427},{"x":0.7394366197183099,"y":0.7299107142857143}],"type":"rectangle","original_index":0}"""

  private def updateLinkValueRequest(
    resourceIri: IRI,
    valueIri: IRI,
    targetResourceIri: IRI,
    comment: Option[String] = None,
  ): String =
    comment match {
      case Some(definedComment) =>
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasOtherThingValue" : {
           |    "@id" : "$valueIri",
           |    "@type" : "knora-api:LinkValue",
           |    "knora-api:linkValueHasTargetIri" : {
           |      "@id" : "$targetResourceIri"
           |    },
           |    "knora-api:valueHasComment" : "$definedComment"
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      case None =>
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasOtherThingValue" : {
           |    "@id" : "$valueIri",
           |    "@type" : "knora-api:LinkValue",
           |    "knora-api:linkValueHasTargetIri" : {
           |      "@id" : "$targetResourceIri"
           |    }
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin
    }

  private def deleteIntValueRequest(resourceIri: IRI, valueIri: IRI, deleteComment: String): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasInteger" : {
       |    "@id" : "$valueIri",
       |    "@type" : "knora-api:IntValue",
       |    "knora-api:deleteComment" : "$deleteComment"
       |  },
       |  "@context" : {
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private def deleteIntValueRequest(resourceIri: IRI, valueIri: IRI): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasInteger" : {
       |    "@id" : "$valueIri",
       |    "@type" : "knora-api:IntValue"
       |  },
       |  "@context" : {
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private def updateIntValueWithCustomNewValueVersionIriRequest(
    resourceIri: IRI,
    valueIri: IRI,
    intValue: Int,
    newValueVersionIri: IRI,
  ): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "anything:Thing",
       |  "anything:hasInteger" : {
       |    "@id" : "$valueIri",
       |    "@type" : "knora-api:IntValue",
       |    "knora-api:newValueVersionIri" : {
       |      "@id" : "$newValueVersionIri"
       |    },
       |    "knora-api:intValueAsInt" : $intValue
       |  },
       |  "@context" : {
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
       |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
       |  }
       |}""".stripMargin

  object HiddenThing {
    val iri: IRI         = "http://rdfh.ch/0001/XTxSMt0ySraVmwXD-bD2wQ"
    val intValueIri: IRI = s"$iri/values/PVPAa37xR--K_wxQwlvSsg"
  }

  private def deleteValueRequest(
    resourceIri: IRI,
    resourceClass: String,
    property: String,
    valueIri: IRI,
    valueType: String = "knora-api:IntValue",
  ): String =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "$resourceClass",
       |  "$property" : {
       |    "@id" : "$valueIri",
       |    "@type" : "$valueType"
       |  },
       |  "@context" : {
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private def updateValueRequest(
    resourceIri: IRI,
    resourceClass: String,
    property: String,
    valueIri: IRI,
    valueType: String = "knora-api:IntValue",
    valueContent: Option[String] = None,
  ): String = {
    val content = valueContent.getOrElse(valueType match {
      case "knora-api:TextValue" => """"knora-api:valueAsString" : "7723""""
      case _                     => """"knora-api:intValueAsInt" : 7723"""
    })
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "$resourceClass",
       |  "$property" : {
       |    "@id" : "$valueIri",
       |    "@type" : "$valueType",
       |    $content
       |  },
       |  "@context" : {
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin
  }

  private def createThingWithInteger(resourcePermissions: Option[String]) = {
    val hasInteger  = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger"
    val permissions = resourcePermissions.fold("")(p => s""""knora-api:hasPermissions" : "$p",""")
    val body        =
      s"""{
         |  "@type" : "anything:Thing",
         |  $permissions
         |  "anything:hasInteger" : {
         |    "@type" : "knora-api:IntValue",
         |    "knora-api:intValueAsInt" : 1
         |  },
         |  "knora-api:attachedToProject" : {
         |    "@id" : "http://rdfh.ch/projects/0001"
         |  },
         |  "rdfs:label" : "value update order test resource",
         |  "@context" : {
         |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
         |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
         |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
         |  }
         |}""".stripMargin
    for {
      created     <- TestApiClient.postJsonLdDocument(uri"/v2/resources", body, anythingUser1).flatMap(_.assert200)
      resourceIri <- ZIO.fromEither(created.body.getRequiredString(JsonLDKeywords.ID))
      resource    <- TestResourcesApiClient
                    .getResource(ResourceIri.unsafeFrom(resourceIri), anythingUser1)
                    .flatMap(_.assert200)
      values   <- ZIO.fromEither(resource.body.getRequiredArray(hasInteger))
      valueIri <- ZIO
                    .fromOption(values.value.collectFirst { case obj: JsonLDObject => obj })
                    .orElseFail("no integer value")
                    .flatMap(obj => ZIO.fromEither(obj.getRequiredString(JsonLDKeywords.ID)))
    } yield (resourceIri, valueIri)
  }

  private val customValueUUID     = "CpO1TIDf1IS55dQbyIuDsA"
  private val customValueIri: IRI = s"http://rdfh.ch/0001/a-thing/values/$customValueUUID"

  override val e2eSpec = suite("The values v2 endpoint")(
    test("get the latest versions of values, given their UUIDs") {
      val testCases = Gen.fromIterable(
        Seq(
          (TestDing.iri, "int-value", TestDing.intValueUuid),
          (TestDing.iri, "decimal-value", TestDing.decimalValueUuid),
          (TestDing.iri, "date-value", TestDing.dateValueUuid),
          (TestDing.iri, "boolean-value", TestDing.booleanValueUuid),
          (TestDing.iri, "uri-value", TestDing.uriValueUuid),
          (TestDing.iri, "interval-value", TestDing.intervalValueUuid),
          (TestDing.iri, "time-value", TestDing.timeValueUuid),
          (TestDing.iri, "color-value", TestDing.colorValueUuid),
          (TestDing.iri, "geom-value", TestDing.geomValueUuid),
          (TestDing.iri, "geoname-value", TestDing.geonameValueUuid),
          (TestDing.iri, "text-value-with-standoff", TestDing.textValueWithStandoffUuid),
          (TestDing.iri, "text-value-without-standoff", TestDing.textValueWithoutStandoffUuid),
          (TestDing.iri, "list-value", TestDing.listValueUuid),
          (TestDing.iri, "link-value", TestDing.linkValueUuid),
          (AThingPicture.iri, "still-image-file-value", AThingPicture.stillImageFileValueUuid),
        ),
      )
      checkAll(testCases) { case (iri, valueTypeName, valueUuid) =>
        for {
          actual   <- TestApiClient.getJsonLd(uri"/v2/values/$iri/$valueUuid", anythingUser1).flatMap(_.assert200)
          expected <- TestDataFileUtil.readTestData("valuesE2EV2", s"get-$valueTypeName-response.jsonld")
        } yield assertTrue(RdfModel.fromJsonLD(actual) == RdfModel.fromJsonLD(expected))
      }
    },
    test("get a past version of a value, given its UUID and a timestamp") {
      val resourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/thing-with-history")
      val valueUuid   = "pLlW4ODASumZfZFbJdpw1g"
      val timestamp   = "20190212T090510Z"
      for {
        responseJsonDoc <-
          TestApiClient
            .getJsonLdDocument(uri"/v2/values/$resourceIri/$valueUuid", anythingUser1, addVersionQueryParam(timestamp))
            .flatMap(_.assert200)
        value <- getValueFromResource(
                   resource = responseJsonDoc,
                   propertyIriInResult = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger".toSmartIri,
                   expectedValueIri = "http://rdfh.ch/0001/thing-with-history/values/1b",
                 )
        actual <- ZIO.fromEither(value.getRequiredInt(KA.IntValueAsInt))
      } yield assertTrue(actual == 2)
    },
    test("create an integer value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger".toSmartIri
      val intValue: Int         = 4

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:intValueAsInt" : $intValue
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = intValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        _                        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(KA.ValueHasUUID)).tap { uuid =>
               ZIO.succeed(self.integerValueUUID = UuidUtil.decode(uuid))
             }
        savedValue <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = intValueIri.get,
                      )
        savedIntValue <- ZIO.fromEither(savedValue.getRequiredInt(KA.IntValueAsInt))
      } yield assertTrue(savedIntValue == intValue, valueType == KA.IntValue)
    },
    test("create an integer value with a custom value IRI") {
      val resourceIri: IRI = AThing.iri
      val intValue: Int    = 30

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@id" : "$customValueIri",
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:intValueAsInt" : $intValue
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
           |  }
           |}""".stripMargin
      for {
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        valueUUID       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(KA.ValueHasUUID))
      } yield assertTrue(valueIri == customValueIri, valueUUID == customValueUUID)
    },
    test("return a DuplicateValueException during value creation when the supplied value IRI is not unique") {
      val params =
        s"""{
           |  "@id" : "${AThing.iri}",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@id" : "$customValueIri",
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:intValueAsInt" : 43
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
           |  }
           |}""".stripMargin
      TestApiClient
        .postJsonLd(uri"/v2/values", params, anythingUser1)
        .flatMap(_.assert400)
        .map(errorMessage =>
          assertTrue(errorMessage.contains(s"IRI: '$customValueIri' already exists, try another one.")),
        )
    },
    test("create an integer value with a custom UUID") {
      val resourceIri: IRI   = AThing.iri
      val intValue: Int      = 45
      val intValueCustomUUID = "IN4R19yYR0ygi3K2VEHpUQ"
      val jsonLd             =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:intValueAsInt" : $intValue,
           |    "knora-api:valueHasUUID" : "$intValueCustomUUID"
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
           |  }
           |}""".stripMargin
      for {
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueUUID       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(KA.ValueHasUUID))
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
      } yield assertTrue(valueUUID == intValueCustomUUID, valueIri.endsWith(valueUUID))
    },
    test("do not create an integer value if the custom UUID is not part of the custom IRI") {
      val resourceIri: IRI = AThing.iri
      val intValue: Int    = 45
      val aUUID            = "IN4R19yYR0ygi3K2VEHpUQ"
      val valueIri         = s"http://rdfh.ch/0001/a-thing/values/IN4R19yYR0ygi3K2VEHpNN"
      val jsonLd           =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@id" : "$valueIri",
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:intValueAsInt" : $intValue,
           |    "knora-api:valueHasUUID" : "$aUUID"
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
           |  }
           |}""".stripMargin
      TestApiClient.postJsonLd(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert400).as(assertCompletes)
    },
    test("create an integer value with a custom creation date") {
      val customCreationDate: Instant = Instant.parse("2020-06-04T11:36:54.502951Z")
      val resourceIri: IRI            = AThing.iri
      val intValue: Int               = 25

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:intValueAsInt" : $intValue,
           |    "knora-api:valueCreationDate" : {
           |        "@type" : "xsd:dateTimeStamp",
           |        "@value" : "$customCreationDate"
           |      }
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
           |  }
           |}""".stripMargin

      for {
        responseJsonDoc  <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri         <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                 = intValueForRsyncIri.set(valueIri)
        savedCreationDate = responseJsonDoc.body.requireDatatypeValueInObject(
                              key = KA.ValueCreationDate,
                              expectedDatatype = Xsd.DateTimeStamp,
                              validationFun =
                                (s, errorFun) => ValuesValidator.xsdDateTimeStampToInstant(s).getOrElse(errorFun),
                            )
      } yield assertTrue(savedCreationDate == customCreationDate)
    },
    test("create an integer value with custom IRI, UUID, and creation date") {
      val resourceIri: IRI            = AThing.iri
      val intValue: Int               = 10
      val customValueIri: IRI         = "http://rdfh.ch/0001/a-thing/values/7VDvMOnuitf_r1Ju7BglsQ"
      val customValueUUID             = "7VDvMOnuitf_r1Ju7BglsQ"
      val customCreationDate: Instant = Instant.parse("2020-06-04T12:58:54.502951Z")

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@id" : "$customValueIri",
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:intValueAsInt" : $intValue,
           |    "knora-api:valueHasUUID" : "$customValueUUID",
           |    "knora-api:valueCreationDate" : {
           |        "@type" : "xsd:dateTimeStamp",
           |        "@value" : "$customCreationDate"
           |      }
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
           |  }
           |}""".stripMargin
      for {
        responseJsonDoc           <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                  <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        valueUUID                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(KA.ValueHasUUID))
        savedCreationDate: Instant = responseJsonDoc.body.requireDatatypeValueInObject(
                                       key = KA.ValueCreationDate,
                                       expectedDatatype = Xsd.DateTimeStamp,
                                       validationFun = (s, errorFun) =>
                                         ValuesValidator.xsdDateTimeStampToInstant(s).getOrElse(errorFun),
                                     )
      } yield assertTrue(
        valueIri == customValueIri,
        valueUUID == customValueUUID,
        savedCreationDate == customCreationDate,
      )
    },
    test("not create an integer value if the simple schema is submitted") {
      val jsonLd =
        s"""{
           |  "@id" : "${AThing.iri}",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : 10,
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/simple/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/simple/v2#"
           |  }
           |}""".stripMargin
      TestApiClient.postJsonLd(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert400).as(assertCompletes)
    },
    test("create an integer value with custom permissions") {
      val resourceIri: IRI          = AThing.iri
      val propertyIri: SmartIri     = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger".toSmartIri
      val intValue: Int             = 1
      val customPermissions: String = "CR knora-admin:Creator|V http://rdfh.ch/groups/0001/thing-searcher"

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasInteger" : {
             |    "@type" : "knora-api:IntValue",
             |    "knora-api:intValueAsInt" : $intValue,
             |    "knora-api:hasPermissions" : "$customPermissions"
             |  },
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = intValueWithCustomPermissionsIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = intValueWithCustomPermissionsIri.get,
                      )
        intValueAsInt  <- ZIO.fromEither(savedValue.getRequiredInt(KA.IntValueAsInt))
        hasPermissions <- ZIO.fromEither(savedValue.getRequiredString(KA.HasPermissions))
      } yield assertTrue(valueType == KA.IntValue, intValueAsInt == intValue, hasPermissions == customPermissions)
    },
    test("create a text value without standoff and without a comment") {
      val resourceIri: IRI      = AThing.iri
      val valueAsString: String = "text without standoff"
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = createTextValueWithoutStandoffRequest(resourceIri, valueAsString)
        responseJsonDoc          <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = textValueWithoutStandoffIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = textValueWithoutStandoffIri.get,
                      )
        savedValueAsString <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
      } yield assertTrue(valueType == KA.TextValue, savedValueAsString == valueAsString)
    },
    test("not update a text value so it's empty") {
      val jsonLd = updateTextValueWithoutStandoffRequest(
        resourceIri = AThing.iri,
        valueIri = textValueWithoutStandoffIri.get,
        valueAsString = "",
      )
      TestApiClient
        .putJsonLd(uri"/v2/values", jsonLd, anythingUser1)
        .flatMap(_.assert400)
        .map(errorMessage => assertTrue(errorMessage.contains("must not be empty")))
    },
    test("update a text value without standoff") {
      val resourceIri: IRI      = AThing.iri
      val valueAsString: String = "text without standoff updated"
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = updateTextValueWithoutStandoffRequest(
                   resourceIri = resourceIri,
                   valueIri = textValueWithoutStandoffIri.get,
                   valueAsString = valueAsString,
                 )
        responseJsonDoc <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = textValueWithoutStandoffIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = textValueWithoutStandoffIri.get,
                      )
        savedValueAsString <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
      } yield assertTrue(valueType == KA.TextValue, savedValueAsString == valueAsString)
    },
    test("update a text value without standoff, adding a comment") {
      val resourceIri: IRI      = AThing.iri
      val valueAsString: String = "text without standoff updated"
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = updateTextValueWithCommentRequest(
                   resourceIri = resourceIri,
                   valueIri = textValueWithoutStandoffIri.get,
                   valueAsString = valueAsString,
                   valueHasComment = "Adding a comment",
                 )
        responseJsonDoc <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = textValueWithoutStandoffIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = textValueWithoutStandoffIri.get,
                      )
        savedValueAsString <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
      } yield assertTrue(valueType == KA.TextValue, savedValueAsString == valueAsString)
    },
    test("update a text value without standoff, changing only the a comment") {
      val resourceIri: IRI      = AThing.iri
      val valueAsString: String = "text without standoff updated"
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = updateTextValueWithCommentRequest(
                   resourceIri = resourceIri,
                   valueIri = textValueWithoutStandoffIri.get,
                   valueAsString = valueAsString,
                   valueHasComment = "Updated comment",
                 )
        responseJsonDoc <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = textValueWithoutStandoffIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = textValueWithoutStandoffIri.get,
                      )
        savedValueAsString <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
      } yield assertTrue(
        valueType == KA.TextValue,
        savedValueAsString == valueAsString,
      )
    },
    test("create a text value without standoff and with a comment") {
      val resourceIri: IRI        = AThing.iri
      val valueAsString: String   = "this is a text value that has a comment"
      val valueHasComment: String = "this is a comment"
      val propertyIri: SmartIri   = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : {
             |    "@type" : "knora-api:TextValue",
             |    "knora-api:valueAsString" : "$valueAsString",
             |    "knora-api:valueHasComment" : "$valueHasComment"
             |  },
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = textValueWithoutStandoffIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = textValueWithoutStandoffIri.get,
                      )
        savedValueAsString   <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        savedValueHasComment <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueHasComment))
      } yield assertTrue(
        savedValueAsString == valueAsString,
        valueType == KA.TextValue,
        savedValueHasComment == valueHasComment,
      )
    },
    test("create a text value with standoff test1") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = createTextValueWithStandoffRequest(
                   resourceIri = resourceIri,
                   textValueAsXml = textValue1AsXmlWithStandardMapping,
                   mappingIri = StandoffMappingIri.StandardMapping,
                 )
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = textValueWithStandoffIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = textValueWithStandoffIri.get,
                      )
        savedTextValueAsXml <- ZIO.fromEither(savedValue.getRequiredString(KA.TextValueAsXml))
        // Compare the original XML with the regenerated XML.
        xmlDiff = DiffBuilder
                    .compare(Input.fromString(textValue1AsXmlWithStandardMapping))
                    .withTest(Input.fromString(savedTextValueAsXml))
                    .build()
      } yield assertTrue(
        !xmlDiff.hasDifferences,
        valueType == KA.TextValue,
      )
    },
    test("create a very long text value with standoff and linked tags") {
      val resourceIri: IRI  = AThing.iri
      val repeatedParagraph = "<p>Many lines to force to create a page.</p>\n" * 400

      val textValueAsXml: String =
        s"""<?xml version="1.0" encoding="UTF-8"?>
           |<text>
           |   <p>This <a class="internal-link" href="#link_id">ref</a> is a link to an out of page tag.</p>
           |   $repeatedParagraph
           |   <p>This <strong id="link_id">strong value</strong> is linked by an out of page anchor link at the top.</p>
           |</text>
           |""".stripMargin

      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = createTextValueWithStandoffRequest(
                   resourceIri = resourceIri,
                   textValueAsXml = textValueAsXml,
                   mappingIri = StandoffMappingIri.StandardMapping,
                 )
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = textValueWithStandoffIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = textValueWithStandoffIri.get,
                      )
        savedTextValueAsXml <- ZIO.fromEither(savedValue.getRequiredString(KA.TextValueAsXml))
        xmlDiff              =
          DiffBuilder.compare(Input.fromString(textValueAsXml)).withTest(Input.fromString(savedTextValueAsXml)).build()
      } yield assertTrue(valueType == KA.TextValue, !xmlDiff.hasDifferences)
    },
    test("create a text value with standoff containing a URL") {
      val resourceIri: IRI = AThing.iri

      val textValueAsXml: String =
        """<?xml version="1.0" encoding="UTF-8"?>
          |<text>
          |   This text links to <a href="http://www.knora.org">a web site</a>.
          |</text>
                """.stripMargin

      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = createTextValueWithStandoffRequest(
                   resourceIri = resourceIri,
                   textValueAsXml = textValueAsXml,
                   mappingIri = StandoffMappingIri.StandardMapping,
                 )
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        _               <- ZIO.attempt(assertTrue(valueType == KA.TextValue))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = valueIri,
                      )
        savedTextValueAsXml <- ZIO.fromEither(savedValue.getRequiredString(KA.TextValueAsXml))
      } yield assertTrue(savedTextValueAsXml.contains("href"))
    },
    test("create a text value with standoff containing escaped text") {
      val resourceIri = AThing.iri
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                   <- TestDataFileUtil.readTestData("valuesE2EV2", "CreateValueWithEscape.jsonld")
        responseJsonDoc          <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = textValueWithEscapeIri.set(valueIri)
        propertyIri               = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
        savedValue               <- getValue(
                        resourceIri = AThing.iri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = valueIri,
                      )
        savedTextValueAsXml <- ZIO.fromEither(savedValue.getRequiredString(KA.TextValueAsXml))
        expectedText         = """<p>
                                 | test</p>""".stripMargin
      } yield assertTrue(savedTextValueAsXml.contains(expectedText))
    },
    test("create a text value with standoff containing a footnote") {
      val resourceIri: IRI       = AThing.iri
      val textValueAsXml: String =
        """|<?xml version="1.0" encoding="UTF-8"?>
           |<text>
           |  <p>
           |    Some text with a
           |    footnote<footnote content="Text with &lt;a href=&quot;...&quot;&gt;markup&lt;/a&gt;." />
           |    in it.
           |  </p>
           |</text>
           |""".stripMargin

      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = createTextValueWithStandoffRequest(
                   resourceIri = resourceIri,
                   textValueAsXml = textValueAsXml,
                   mappingIri = StandoffMappingIri.StandardMapping,
                 )
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        _               <- ZIO.attempt(assertTrue(valueType == KA.TextValue))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = valueIri,
                      )
        actual  <- ZIO.fromEither(savedValue.getRequiredString(KA.TextValueAsXml))
        areEqual = XML.loadString(actual) == XML.loadString(textValueAsXml)
      } yield assertTrue(areEqual)
    },
    test("not create a text value with standoff containing a footnote without content") {
      val resourceIri: IRI       = AThing.iri
      val textValueAsXml: String =
        """|<?xml version="1.0" encoding="UTF-8"?>
           |<text>
           |   This text has a footnote<footnote /> without content.
           |</text>
           |""".stripMargin
      val jsonLd = createTextValueWithStandoffRequest(
        resourceIri = resourceIri,
        textValueAsXml = textValueAsXml,
        mappingIri = StandoffMappingIri.StandardMapping,
      )
      TestApiClient.postJsonLd(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert400).as(assertCompletes)
    },
    test("create a TextValue from XML representing HTML with an attribute containing escaped quotes") {
      // Create the mapping.
      val xmlFileToSend = Paths.get("test_data/test_route/texts/mappingForHTML.xml")
      val mappingParams =
        s"""{
           |    "knora-api:mappingHasName": "HTMLMapping",
           |    "knora-api:attachedToProject": {
           |      "@id": "$anythingProjectIri"
           |    },
           |    "rdfs:label": "HTML mapping",
           |    "@context": {
           |        "rdfs": "${Rdfs.RdfsPrefixExpansion}",
           |        "knora-api": "${KA.KnoraApiV2PrefixExpansion}"
           |    }
           |}""".stripMargin
      val multipartBody = Seq(
        multipart("json", mappingParams).contentType("application/json"),
        multipartFile("xml", xmlFileToSend).contentType("text/xml(UTF-8)"),
      )

      // Create the text value.
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        textValueAsXml            =
          """<?xml version="1.0" encoding="UTF-8"?>
            |<text documentType="html">
            |    <p>This an <span data-description="an &quot;event&quot;" data-date="GREGORIAN:2017-01-27 CE" class="event">event</span>.</p>
            |</text>""".stripMargin

        jsonLd = createTextValueWithStandoffRequest(
                   resourceIri = resourceIri,
                   textValueAsXml = textValueAsXml,
                   mappingIri = StandoffMappingIri.unsafeFrom(s"$anythingProjectIri/mappings/HTMLMapping"),
                 )
        _               <- TestApiClient.postMultiPart[Json](uri"/v2/mapping", multipartBody, anythingAdminUser).flatMap(_.assert200)
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = textValueWithStandoffIri.set(valueIri)
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = valueIri,
                      )
        savedTextValueAsXml <- ZIO.fromEither(savedValue.getRequiredString(KA.TextValueAsXml))
      } yield assertTrue(savedTextValueAsXml.contains(textValueAsXml))
    },
    test("not create an empty text value") {
      TestApiClient
        .postJsonLd(uri"/v2/values", createTextValueWithoutStandoffRequest(AThing.iri, ""), anythingUser1)
        .flatMap(_.assert400)
        .as(assertCompletes)
    },
    test("create a decimal value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri           = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDecimal".toSmartIri
      val decimalValueAsDecimal = BigDecimal(4.3)
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasDecimal" : {
             |    "@type" : "knora-api:DecimalValue",
             |    "knora-api:decimalValueAsDecimal" : {
             |      "@type" : "xsd:decimal",
             |      "@value" : "$decimalValueAsDecimal"
             |    }
             |  },
             |  "@context" : {
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = decimalValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = decimalValueIri.get,
                      )
        savedDecimalValueAsDecimal = savedValue.requireDatatypeValueInObject(
                                       key = KA.DecimalValueAsDecimal,
                                       expectedDatatype = Xsd.Decimal,
                                       validationFun =
                                         (s, errorFun) => ValuesValidator.validateBigDecimal(s).getOrElse(errorFun),
                                     )
      } yield assertTrue(valueType == KA.DecimalValue, savedDecimalValueAsDecimal == decimalValueAsDecimal)
    },
    test("create a date value representing a range with day precision") {
      val resourceIri: IRI       = AThing.iri
      val propertyIri            = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar   = "GREGORIAN"
      val dateValueHasStartYear  = 2018
      val dateValueHasStartMonth = 10
      val dateValueHasStartDay   = 5
      val dateValueHasStartEra   = "CE"
      val dateValueHasEndYear    = 2018
      val dateValueHasEndMonth   = 10
      val dateValueHasEndDay     = 6
      val dateValueHasEndEra     = "CE"
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = createDateValueWithDayPrecisionRequest(
                   resourceIri = resourceIri,
                   dateValueHasCalendar = dateValueHasCalendar,
                   dateValueHasStartYear = dateValueHasStartYear,
                   dateValueHasStartMonth = dateValueHasStartMonth,
                   dateValueHasStartDay = dateValueHasStartDay,
                   dateValueHasStartEra = dateValueHasStartEra,
                   dateValueHasEndYear = dateValueHasEndYear,
                   dateValueHasEndMonth = dateValueHasEndMonth,
                   dateValueHasEndDay = dateValueHasEndDay,
                   dateValueHasEndEra = dateValueHasEndEra,
                 )
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = dateValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        valueAsString <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        calendar      <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        startYear     <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        startMonth    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartMonth))
        startDay      <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartDay))
        startEra      <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasStartEra))
        endYear       <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        endMonth      <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndMonth))
        endDay        <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndDay))
        endEra        <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasEndEra))
      } yield assertTrue(
        valueType == KA.DateValue,
        valueAsString == "GREGORIAN:2018-10-05 CE:2018-10-06 CE",
        calendar == dateValueHasCalendar,
        startYear == dateValueHasStartYear,
        startMonth == dateValueHasStartMonth,
        startDay == dateValueHasStartDay,
        startEra == dateValueHasStartEra,
        endYear == dateValueHasEndYear,
        endMonth == dateValueHasEndMonth,
        endDay == dateValueHasEndDay,
        endEra == dateValueHasEndEra,
      )
    },
    test("create a date value representing a range with month precision") {
      val resourceIri: IRI       = AThing.iri
      val propertyIri            = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar   = "GREGORIAN"
      val dateValueHasStartYear  = 2018
      val dateValueHasStartMonth = 10
      val dateValueHasStartEra   = "CE"
      val dateValueHasEndYear    = 2018
      val dateValueHasEndMonth   = 11
      val dateValueHasEndEra     = "CE"
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = createDateValueWithMonthPrecisionRequest(
                   resourceIri = resourceIri,
                   dateValueHasCalendar = dateValueHasCalendar,
                   dateValueHasStartYear = dateValueHasStartYear,
                   dateValueHasStartMonth = dateValueHasStartMonth,
                   dateValueHasStartEra = dateValueHasStartEra,
                   dateValueHasEndYear = dateValueHasEndYear,
                   dateValueHasEndMonth = dateValueHasEndMonth,
                   dateValueHasEndEra = dateValueHasEndEra,
                 )
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = dateValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        valueAsString <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        calendar      <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        startYear     <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        startMonth    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartMonth))
        startDay      <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasStartDay))
        startEra      <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasStartEra))
        endYear       <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        endMonth      <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndMonth))
        endDay        <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasEndDay))
        endEra        <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasEndEra))
      } yield assertTrue(
        valueType == KA.DateValue,
        valueAsString == "GREGORIAN:2018-10 CE:2018-11 CE",
        calendar == dateValueHasCalendar,
        startYear == dateValueHasStartYear,
        startMonth == dateValueHasStartMonth,
        startDay.isEmpty,
        startEra == dateValueHasStartEra,
        endYear == dateValueHasEndYear,
        endMonth == dateValueHasEndMonth,
        endDay.isEmpty,
        endEra == dateValueHasEndEra,
      )
    },
    test("create a date value representing a range with year precision") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri           = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar  = "GREGORIAN"
      val dateValueHasStartYear = 2018
      val dateValueHasStartEra  = "CE"
      val dateValueHasEndYear   = 2019
      val dateValueHasEndEra    = "CE"
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = createDateValueWithYearPrecisionRequest(
                   resourceIri = resourceIri,
                   dateValueHasCalendar = dateValueHasCalendar,
                   dateValueHasStartYear = dateValueHasStartYear,
                   dateValueHasStartEra = dateValueHasStartEra,
                   dateValueHasEndYear = dateValueHasEndYear,
                   dateValueHasEndEra = dateValueHasEndEra,
                 )
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = dateValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        valueAsString <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        calendar      <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        startYear     <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        startMonth    <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasStartMonth))
        startDay      <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasStartDay))
        startEra      <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasStartEra))
        endYear       <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        endMonth      <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasEndMonth))
        endDay        <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasEndDay))
        endEra        <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasEndEra))
      } yield assertTrue(
        valueType == KA.DateValue,
        valueAsString == "GREGORIAN:2018 CE:2019 CE",
        calendar == dateValueHasCalendar,
        startYear == dateValueHasStartYear,
        startMonth.isEmpty,
        startDay.isEmpty,
        startEra == dateValueHasStartEra,
        endYear == dateValueHasEndYear,
        endMonth.isEmpty,
        endDay.isEmpty,
        endEra == dateValueHasEndEra,
      )
    },
    test("create a date value representing a single date with day precision") {
      val resourceIri: IRI       = AThing.iri
      val propertyIri            = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar   = "GREGORIAN"
      val dateValueHasStartYear  = 2018
      val dateValueHasStartMonth = 10
      val dateValueHasStartDay   = 5
      val dateValueHasStartEra   = "CE"
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd: String            = createDateValueWithDayPrecisionRequest(
                           resourceIri = resourceIri,
                           dateValueHasCalendar = dateValueHasCalendar,
                           dateValueHasStartYear = dateValueHasStartYear,
                           dateValueHasStartMonth = dateValueHasStartMonth,
                           dateValueHasStartDay = dateValueHasStartDay,
                           dateValueHasStartEra = dateValueHasStartEra,
                           dateValueHasEndYear = dateValueHasStartYear,
                           dateValueHasEndMonth = dateValueHasStartMonth,
                           dateValueHasEndDay = dateValueHasStartDay,
                           dateValueHasEndEra = dateValueHasStartEra,
                         )
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = dateValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        valueAsString <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        calendar      <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        startYear     <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        startMonth    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartMonth))
        startDay      <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartDay))
        startEra      <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasStartEra))
        endYear       <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        endMonth      <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndMonth))
        endDay        <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndDay))
        endEra        <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasEndEra))
      } yield assertTrue(
        valueType == KA.DateValue,
        valueAsString == "GREGORIAN:2018-10-05 CE",
        calendar == dateValueHasCalendar,
        startYear == dateValueHasStartYear,
        startMonth == dateValueHasStartMonth,
        startDay == dateValueHasStartDay,
        startEra == dateValueHasStartEra,
        endYear == dateValueHasStartYear,
        endMonth == dateValueHasStartMonth,
        endDay == dateValueHasStartDay,
        endEra == dateValueHasStartEra,
      )
    },
    test("create a text value with standoff containing a footnote with apostrophe (no extra slashes)") {
      val resourceIri: IRI       = AThing.iri
      val textValueAsXml: String =
        """|<?xml version="1.0" encoding="UTF-8"?>
           |<text>Text <footnote content="Apostrophe start ' end"/> end text</text>
           |""".stripMargin

      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

      for {
        maybeResourceLastModDate: Option[Instant] <- getResourceLastModificationDate(resourceIri)

        jsonLd = createTextValueWithStandoffRequest(
                   resourceIri = resourceIri,
                   textValueAsXml = textValueAsXml,
                   mappingIri = StandoffMappingIri.StandardMapping,
                 )

        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))

        savedValue <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = valueIri,
                      )

        savedTextValueAsXml <- ZIO.fromEither(
                                 savedValue.getRequiredString(KA.TextValueAsXml),
                               )
      } yield {
        assertTrue(savedTextValueAsXml.contains("Apostrophe start &apos; end"))
      }
    },
    test("create a date value representing a single date with month precision") {
      val resourceIri: IRI       = AThing.iri
      val propertyIri            = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar   = "GREGORIAN"
      val dateValueHasStartYear  = 2018
      val dateValueHasStartMonth = 10
      val dateValueHasStartEra   = "CE"

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = createDateValueWithMonthPrecisionRequest(
                   resourceIri = resourceIri,
                   dateValueHasCalendar = dateValueHasCalendar,
                   dateValueHasStartYear = dateValueHasStartYear,
                   dateValueHasStartMonth = dateValueHasStartMonth,
                   dateValueHasStartEra = dateValueHasStartEra,
                   dateValueHasEndYear = dateValueHasStartYear,
                   dateValueHasEndMonth = dateValueHasStartMonth,
                   dateValueHasEndEra = dateValueHasStartEra,
                 )
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = dateValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        actualValueAsString        <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        actualDateValueHasCalendar <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        startYear                  <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        startMonth                 <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartMonth))
        startDay                   <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasStartDay))
        startEra                   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasStartEra))
        endYear                    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        endMonth                   <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndMonth))
        endDay                     <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasEndDay))
        endEra                     <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasEndEra))
      } yield assertTrue(
        actualValueAsString == "GREGORIAN:2018-10 CE",
        valueType == KA.DateValue,
        actualDateValueHasCalendar == dateValueHasCalendar,
        startYear == dateValueHasStartYear,
        startMonth == dateValueHasStartMonth,
        startDay.isEmpty,
        startEra == dateValueHasStartEra,
        endYear == dateValueHasStartYear,
        endMonth == dateValueHasStartMonth,
        endDay.isEmpty,
        endEra == dateValueHasStartEra,
      )
    },
    test("create a date value representing a single date with year precision") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri           = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar  = "GREGORIAN"
      val dateValueHasStartYear = 2018
      val dateValueHasStartEra  = "CE"

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = createDateValueWithYearPrecisionRequest(
                   resourceIri = resourceIri,
                   dateValueHasCalendar = dateValueHasCalendar,
                   dateValueHasStartYear = dateValueHasStartYear,
                   dateValueHasStartEra = dateValueHasStartEra,
                   dateValueHasEndYear = dateValueHasStartYear,
                   dateValueHasEndEra = dateValueHasStartEra,
                 )
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = dateValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        actualValueAsString        <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        actualDateValueHasCalendar <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        startYear                  <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        startMonth                 <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasStartMonth))
        startDay                   <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasStartDay))
        startEra                   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasStartEra))
        endYear                    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        endMonth                   <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasEndMonth))
        endDay                     <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasEndDay))
        endEra                     <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasEndEra))
      } yield assertTrue(
        actualValueAsString == "GREGORIAN:2018 CE",
        actualDateValueHasCalendar == dateValueHasCalendar,
        startYear == dateValueHasStartYear,
        startMonth.isEmpty,
        startDay.isEmpty,
        startEra == dateValueHasStartEra,
        endYear == dateValueHasStartYear,
        endMonth.isEmpty,
        endDay.isEmpty,
        endEra == dateValueHasStartEra,
        valueType == KA.DateValue,
      )
    },
    test("create a date value representing a single Islamic date with day precision") {
      val resourceIri: IRI       = AThing.iri
      val propertyIri            = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar   = "ISLAMIC"
      val dateValueHasStartYear  = 1407
      val dateValueHasStartMonth = 1
      val dateValueHasStartDay   = 26

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = createIslamicDateValueWithDayPrecisionRequest(
                   resourceIri = resourceIri,
                   dateValueHasCalendar = dateValueHasCalendar,
                   dateValueHasStartYear = dateValueHasStartYear,
                   dateValueHasStartMonth = dateValueHasStartMonth,
                   dateValueHasStartDay = dateValueHasStartDay,
                   dateValueHasEndYear = dateValueHasStartYear,
                   dateValueHasEndMonth = dateValueHasStartMonth,
                   dateValueHasEndDay = dateValueHasStartDay,
                 )
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = dateValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        actualValueAsString        <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        actualDateValueHasCalendar <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        startYear                  <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        startMonth                 <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartMonth))
        startDay                   <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartDay))
        endYear                    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        endMonth                   <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndMonth))
        endDay                     <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndDay))
      } yield assertTrue(
        actualValueAsString == "ISLAMIC:1407-01-26",
        actualDateValueHasCalendar == dateValueHasCalendar,
        startYear == dateValueHasStartYear,
        startMonth == dateValueHasStartMonth,
        startDay == dateValueHasStartDay,
        endYear == dateValueHasStartYear,
        endMonth == dateValueHasStartMonth,
        endDay == dateValueHasStartDay,
        valueType == KA.DateValue,
      )
    },
    test("create an Islamic date value representing a range with day precision") {
      val resourceIri: IRI       = AThing.iri
      val propertyIri            = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar   = "ISLAMIC"
      val dateValueHasStartYear  = 1407
      val dateValueHasStartMonth = 1
      val dateValueHasStartDay   = 15
      val dateValueHasEndYear    = 1407
      val dateValueHasEndMonth   = 1
      val dateValueHasEndDay     = 26

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    = createIslamicDateValueWithDayPrecisionRequest(
                   resourceIri = resourceIri,
                   dateValueHasCalendar = dateValueHasCalendar,
                   dateValueHasStartYear = dateValueHasStartYear,
                   dateValueHasStartMonth = dateValueHasStartMonth,
                   dateValueHasStartDay = dateValueHasStartDay,
                   dateValueHasEndYear = dateValueHasEndYear,
                   dateValueHasEndMonth = dateValueHasEndMonth,
                   dateValueHasEndDay = dateValueHasEndDay,
                 )
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = dateValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        actualValueAsString        <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        actualDateValueHasCalendar <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        startYear                  <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        startMonth                 <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartMonth))
        startDay                   <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartDay))
        endYear                    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        endMonth                   <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndMonth))
        endDay                     <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndDay))
      } yield assertTrue(
        actualValueAsString == "ISLAMIC:1407-01-15:1407-01-26",
        actualDateValueHasCalendar == dateValueHasCalendar,
        startYear == dateValueHasStartYear,
        startMonth == dateValueHasStartMonth,
        startDay == dateValueHasStartDay,
        endYear == dateValueHasEndYear,
        endMonth == dateValueHasEndMonth,
        endDay == dateValueHasEndDay,
        valueType == KA.DateValue,
      )
    },
    test("create a boolean value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasBoolean".toSmartIri
      val booleanValue: Boolean = true

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasBoolean" : {
             |    "@type" : "knora-api:BooleanValue",
             |    "knora-api:booleanValueAsBoolean" : $booleanValue
             |  },
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = booleanValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = booleanValueIri.get,
                      )
        booleanValueAsBoolean <- ZIO.fromEither(savedValue.getRequiredBoolean(KA.BooleanValueAsBoolean))
      } yield assertTrue(valueType == KA.BooleanValue, booleanValueAsBoolean == booleanValue)
    },
    test("create a geometry value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasGeometry".toSmartIri
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasGeometry" : {
             |    "@type" : "knora-api:GeomValue",
             |    "knora-api:geometryValueAsGeometry" : ${Json.Str(geometryValue1).toJson}
             |  },
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = geometryValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = geometryValueIri.get,
                      )
        geometryValueAsGeometry <- ZIO.fromEither(savedValue.getRequiredString(KA.GeometryValueAsGeometry))
      } yield assertTrue(geometryValueAsGeometry == geometryValue1, valueType == KA.GeomValue)
    },
    test("create an interval value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInterval".toSmartIri
      val intervalStart         = BigDecimal("1.2")
      val intervalEnd           = BigDecimal("3.4")

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasInterval" : {
             |    "@type" : "knora-api:IntervalValue",
             |    "knora-api:intervalValueHasStart" : {
             |      "@type" : "xsd:decimal",
             |      "@value" : "$intervalStart"
             |    },
             |    "knora-api:intervalValueHasEnd" : {
             |      "@type" : "xsd:decimal",
             |      "@value" : "$intervalEnd"
             |    }
             |  },
             |  "@context" : {
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin

        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = intervalValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = intervalValueIri.get,
                      )
        savedIntervalValueHasStart = savedValue.requireDatatypeValueInObject(
                                       key = KA.IntervalValueHasStart,
                                       expectedDatatype = Xsd.Decimal,
                                       validationFun =
                                         (s, errorFun) => ValuesValidator.validateBigDecimal(s).getOrElse(errorFun),
                                     )
        savedIntervalValueHasEnd: BigDecimal = savedValue.requireDatatypeValueInObject(
                                                 key = KA.IntervalValueHasEnd,
                                                 expectedDatatype = Xsd.Decimal,
                                                 validationFun = (s, errorFun) =>
                                                   ValuesValidator.validateBigDecimal(s).getOrElse(errorFun),
                                               )
      } yield assertTrue(
        valueType == KA.IntervalValue,
        savedIntervalValueHasEnd == intervalEnd,
        savedIntervalValueHasStart == intervalStart,
      )
    },
    test("create a time value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasTimeStamp".toSmartIri
      val timeStamp             = Instant.parse("2019-08-28T15:59:12.725007Z")
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasTimeStamp" : {
             |    "@type" : "knora-api:TimeValue",
             |    "knora-api:timeValueAsTimeStamp" : {
             |      "@type" : "xsd:dateTimeStamp",
             |      "@value" : "$timeStamp"
             |    }
             |  },
             |  "@context" : {
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = timeValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = timeValueIri.get,
                      )
        savedTimeStamp = savedValue.requireDatatypeValueInObject(
                           key = KA.TimeValueAsTimeStamp,
                           expectedDatatype = Xsd.DateTimeStamp,
                           validationFun =
                             (s, errorFun) => ValuesValidator.xsdDateTimeStampToInstant(s).getOrElse(errorFun),
                         )
      } yield assertTrue(valueType == KA.TimeValue, savedTimeStamp == timeStamp)
    },
    test("create a list value") {
      val resourceIri = AThing.iri
      val propertyIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasListItem".toSmartIri
      val listNode    = "http://rdfh.ch/lists/0001/treeList03"
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasListItem" : {
             |    "@type" : "knora-api:ListValue",
             |    "knora-api:listValueAsListNode" : {
             |      "@id" : "$listNode"
             |    }
             |  },
             |  "@context" : {
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin

        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = listValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = listValueIri.get,
                      )
        savedListValueHasListNode <-
          ZIO.fromEither(savedValue.getRequiredObject(KA.ListValueAsListNode).flatMap(_.getIri))
      } yield assertTrue(valueType == KA.ListValue, savedListValueHasListNode == listNode)
    },
    test("create a color value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasColor".toSmartIri
      val color                 = "#ff3333"
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasColor" : {
             |    "@type" : "knora-api:ColorValue",
             |    "knora-api:colorValueAsColor" : "$color"
             |  },
             |  "@context" : {
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = colorValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = colorValueIri.get,
                      )
        savedColor <- ZIO.fromEither(savedValue.getRequiredString(KA.ColorValueAsColor))
      } yield assertTrue(valueType == KA.ColorValue, savedColor == color)
    },
    test("create a URI value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasUri".toSmartIri
      val uri                   = URI.create("https://www.knora.org")
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasUri" : {
             |    "@type" : "knora-api:UriValue",
             |    "knora-api:uriValueAsUri" : {
             |      "@type" : "xsd:anyURI",
             |      "@value" : "$uri"
             |    }
             |  },
             |  "@context" : {
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = uriValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = uriValueIri.get,
                      )
        savedUri <- ZIO.fromEither(savedValue.getRequiredUri(KA.UriValueAsUri))
      } yield assertTrue(valueType == KA.UriValue, savedUri == uri)
    },
    test("create a geoname value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasGeoname".toSmartIri
      val geonameCode           = "2661604"
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd                    =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasGeoname" : {
             |    "@type" : "knora-api:GeonameValue",
             |    "knora-api:geonameValueAsGeonameCode" : "$geonameCode"
             |  },
             |  "@context" : {
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = geonameValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue      <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = geonameValueIri.get,
                      )
        savedGeonameCode <- ZIO.fromEither(savedValue.getRequiredString(KA.GeonameValueAsGeonameCode))
      } yield assertTrue(valueType == KA.GeonameValue, savedGeonameCode == geonameCode)
    },
    test("create a link between two resources, without a comment") {
      val resourceIri: IRI               = AThing.iri
      val linkPropertyIri: SmartIri      = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasOtherThing".toSmartIri
      val linkValuePropertyIri: SmartIri = linkPropertyIri.fromLinkPropToLinkValueProp
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        jsonLd: String            =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasOtherThingValue" : {
             |    "@type" : "knora-api:LinkValue",
             |    "knora-api:linkValueHasTargetIri" : {
             |      "@id" : "${TestDing.iri}"
             |    }
             |  },
             |  "@context" : {
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin
        responseJsonDoc <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                = linkValueIri.set(valueIri)
        valueType       <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        _               <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(KA.ValueHasUUID)).tap { uuid =>
               ZIO.succeed(self.linkValueUUID = UuidUtil.decode(uuid))
             }
        savedValue <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = linkPropertyIri,
                        propertyIriInResult = linkValuePropertyIri,
                        expectedValueIri = linkValueIri.get,
                      )
        savedTarget    <- ZIO.fromEither(savedValue.getRequiredObject(KA.LinkValueHasTarget))
        savedTargetIri <- ZIO.fromEither(savedTarget.getRequiredString(JsonLDKeywords.ID))
      } yield assertTrue(valueType == KA.LinkValue, savedTargetIri == TestDing.iri)
    },
    test("create a link between two resources with a custom link value IRI, UUID, creationDate") {
      val resourceIri: IRI            = AThing.iri
      val targetResourceIri: IRI      = "http://rdfh.ch/0001/CNhWoNGGT7iWOrIwxsEqvA"
      val customValueIri: IRI         = "http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw"
      val customValueUUID             = "mr9i2aUUJolv64V_9hYdTw"
      val customCreationDate: Instant = Instant.parse("2020-06-04T11:36:54.502951Z")

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasOtherThingValue" : {
           |    "@id" : "$customValueIri",
           |    "@type" : "knora-api:LinkValue",
           |    "knora-api:valueHasUUID": "$customValueUUID",
           |    "knora-api:linkValueHasTargetIri" : {
           |      "@id" : "$targetResourceIri"
           |    },
           |    "knora-api:valueCreationDate" : {
           |        "@type" : "xsd:dateTimeStamp",
           |        "@value" : "$customCreationDate"
           |    }
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        responseJsonDoc  <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri         <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        valueUUID        <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(KA.ValueHasUUID))
        savedCreationDate = responseJsonDoc.body.requireDatatypeValueInObject(
                              key = KA.ValueCreationDate,
                              expectedDatatype = Xsd.DateTimeStamp,
                              validationFun =
                                (s, errorFun) => ValuesValidator.xsdDateTimeStampToInstant(s).getOrElse(errorFun),
                            )
      } yield assertTrue(
        valueUUID == customValueUUID,
        valueIri == customValueIri,
        savedCreationDate == customCreationDate,
      )
    },
    test("name classes and properties in error messages the way the client sends them") {
      val anything = "http://0.0.0.0:3333/ontology/0001/anything/v2#"
      val knoraApi = "http://api.knora.org/ontology/knora-api/v2#"

      def intValue(resourceClass: String, property: String) =
        s"""{
           |  "@id" : "${AThing.iri}",
           |  "@type" : "$anything$resourceClass",
           |  "$property" : { "@type" : "${knoraApi}IntValue", "${knoraApi}intValueAsInt" : 3 }
           |}""".stripMargin

      def newResource(resourceClass: String) =
        s"""{
           |  "@type" : "$resourceClass",
           |  "http://www.w3.org/2000/01/rdf-schema#label" : "refused",
           |  "${knoraApi}attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" }
           |}""".stripMargin

      val refused = List(
        (uri"/v2/values", intValue("BlueThing", s"${anything}hasInteger"), s"is not <${anything}BlueThing>"),
        (
          uri"/v2/values",
          intValue("Thing", s"${anything}hasOtherThingValue"),
          s"A value of type <${knoraApi}IntValue> cannot be an object of property <${anything}hasOtherThingValue>",
        ),
        (
          uri"/v2/values",
          intValue("Thing", s"${knoraApi}hasColor"),
          s"belongs to class <${anything}Thing>, which has no cardinality for property <${knoraApi}hasColor>",
        ),
        (
          uri"/v2/resources",
          newResource("http://0.0.0.0:3333/ontology/0803/incunabula/v2#page"),
          "with resource class <http://0.0.0.0:3333/ontology/0803/incunabula/v2#page>, which is defined in an ontology of another project",
        ),
        (
          uri"/v2/resources",
          newResource(s"${knoraApi}Region"),
          s"required by resource class <${knoraApi}Region>: <$knoraApi",
        ),
      )
      ZIO
        .foreach(refused) { (route, jsonLd, expected) =>
          TestApiClient
            .postJsonLd(route, jsonLd, anythingUser1)
            .flatMap(_.assert400)
            .map(message => assertTrue(message.contains(expected)))
        }
        .map(_.reduce(_ && _))
    },
    test("not create a link that already exists (DEV-7755)") {
      val jsonLd =
        s"""{
           |  "@id" : "${AThing.iri}",
           |  "@type" : "anything:Thing",
           |  "anything:hasOtherThingValue" : {
           |    "@type" : "knora-api:LinkValue",
           |    "knora-api:linkValueHasTargetIri" : {
           |      "@id" : "${TestDing.iri}"
           |    }
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin
      for {
        errorMessage <- TestApiClient.postJsonLd(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert400)
      } yield assertTrue(
        errorMessage.contains(s"already has a link to <${TestDing.iri}>"),
        errorMessage.contains("anything/v2#hasOtherThingValue"),
      )
    },
    test("not change a link's target to a resource that is already linked (DEV-7755)") {
      // AThing already links to this resource through the link created with a custom IRI.
      val alreadyLinkedTargetIri: IRI = "http://rdfh.ch/0001/CNhWoNGGT7iWOrIwxsEqvA"
      val jsonLd                      = updateLinkValueRequest(
        resourceIri = AThing.iri,
        valueIri = linkValueIri.get,
        targetResourceIri = alreadyLinkedTargetIri,
      )
      for {
        errorMessage <- TestApiClient.putJsonLd(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert400)
      } yield assertTrue(errorMessage.contains(s"already has a link to <$alreadyLinkedTargetIri>"))
    },
    test("update an integer value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger".toSmartIri
      val intValue: Int         = 5

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@id" : "${intValueIri.get}",
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:intValueAsInt" : $intValue
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = intValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        newIntegerValueUUID       = responseJsonDoc.body.requireStringWithValidation(
                                KA.ValueHasUUID,
                                (key, errorFun) => UuidUtil.base64Decode(key).getOrElse(errorFun),
                              )
        savedValue <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = intValueIri.get,
                      )
        intValueAsInt <- ZIO.fromEither(savedValue.getRequiredInt(KA.IntValueAsInt))
      } yield assertTrue(
        newIntegerValueUUID == integerValueUUID, // The new version should have the same UUID.
        intValueAsInt == intValue,
        valueType == KA.IntValue,
      )
    },
    test("update an integer value with a custom creation date") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger".toSmartIri
      val intValue: Int         = 6
      val valueCreationDate     = Instant.now

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@id" : "${intValueForRsyncIri.get}",
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:intValueAsInt" : $intValue,
           |    "knora-api:valueCreationDate" : {
           |        "@type" : "xsd:dateTimeStamp",
           |        "@value" : "$valueCreationDate"
           |    }
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
           |  }
           |}""".stripMargin
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = intValueForRsyncIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = intValueForRsyncIri.get,
                      )
        intValueAsInt             <- ZIO.fromEither(savedValue.getRequiredInt(KA.IntValueAsInt))
        savedCreationDate: Instant = savedValue.requireDatatypeValueInObject(
                                       key = KA.ValueCreationDate,
                                       expectedDatatype = Xsd.DateTimeStamp,
                                       validationFun = (s, errorFun) =>
                                         ValuesValidator.xsdDateTimeStampToInstant(s).getOrElse(errorFun),
                                     )
      } yield assertTrue(valueType == KA.IntValue, savedCreationDate == valueCreationDate, intValueAsInt == intValue)
    },
    test("update an integer value with a custom new value version IRI") {
      val resourceIri: IRI        = AThing.iri
      val propertyIri: SmartIri   = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger".toSmartIri
      val intValue: Int           = 7
      val newValueVersionIri: IRI = s"http://rdfh.ch/0001/a-thing/values/W8COP_RXRpqVsjW9NL2JYg"

      val jsonLd = updateIntValueWithCustomNewValueVersionIriRequest(
        resourceIri = resourceIri,
        valueIri = intValueForRsyncIri.get,
        intValue = intValue,
        newValueVersionIri = newValueVersionIri,
      )

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = intValueForRsyncIri.set(valueIri)
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = intValueForRsyncIri.get,
                      )
        intValueAsInt <- ZIO.fromEither(savedValue.getRequiredInt(KA.IntValueAsInt))
      } yield assertTrue(valueIri == newValueVersionIri, intValueAsInt == intValue)
    },
    test("not update an integer value with a custom new value version IRI that is the same as the current IRI") {
      val resourceIri: IRI        = AThing.iri
      val intValue: Int           = 8
      val newValueVersionIri: IRI = s"http://rdfh.ch/0001/a-thing/values/W8COP_RXRpqVsjW9NL2JYg"

      val jsonLd = updateIntValueWithCustomNewValueVersionIriRequest(
        resourceIri = resourceIri,
        valueIri = intValueForRsyncIri.get,
        intValue = intValue,
        newValueVersionIri = newValueVersionIri,
      )
      TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert400).as(assertCompletes)
    },
    test("not update an integer value with an invalid custom new value version IRI") {
      val resourceIri: IRI        = AThing.iri
      val intValue: Int           = 8
      val newValueVersionIri: IRI = "http://example.com/foo"

      val jsonLd = updateIntValueWithCustomNewValueVersionIriRequest(
        resourceIri = resourceIri,
        valueIri = intValueForRsyncIri.get,
        intValue = intValue,
        newValueVersionIri = newValueVersionIri,
      )
      TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert400).as(assertCompletes)
    },
    test("not update an integer value with a custom new value version IRI that refers to the wrong project code") {
      val resourceIri: IRI        = AThing.iri
      val intValue: Int           = 8
      val newValueVersionIri: IRI = "http://rdfh.ch/0002/a-thing/values/foo"

      val jsonLd = updateIntValueWithCustomNewValueVersionIriRequest(
        resourceIri = resourceIri,
        valueIri = intValueForRsyncIri.get,
        intValue = intValue,
        newValueVersionIri = newValueVersionIri,
      )
      TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert400).as(assertCompletes)
    },
    test("not update an integer value with a custom new value version IRI that refers to the wrong resource") {
      val resourceIri: IRI        = AThing.iri
      val intValue: Int           = 8
      val newValueVersionIri: IRI = "http://rdfh.ch/0001/nResNuvARcWYUdWyo0GWGw/values/iEYi6E7Ntjvj2syzJZiXlg"

      val jsonLd = updateIntValueWithCustomNewValueVersionIriRequest(
        resourceIri = resourceIri,
        valueIri = intValueForRsyncIri.get,
        intValue = intValue,
        newValueVersionIri = newValueVersionIri,
      )
      TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert400).as(assertCompletes)
    },
    test("not update an integer value if the simple schema is submitted") {
      val resourceIri: IRI = AThing.iri
      val intValue: Int    = 10

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@id" : "${intValueIri.get}",
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:intValueAsInt" : $intValue
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/simple/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/simple/v2#"
           |  }
           |}""".stripMargin
      TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert400).as(assertCompletes)
    },
    test("update an integer value with custom permissions") {
      val resourceIri: IRI          = AThing.iri
      val propertyIri: SmartIri     = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger".toSmartIri
      val intValue: Int             = 3879
      val customPermissions: String = "CR http://rdfh.ch/groups/0001/thing-searcher"

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@id" : "${intValueWithCustomPermissionsIri.get}",
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:intValueAsInt" : $intValue,
           |    "knora-api:hasPermissions" : "$customPermissions"
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = intValueWithCustomPermissionsIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = intValueWithCustomPermissionsIri.get,
                      )
        intValueAsInt  <- ZIO.fromEither(savedValue.getRequiredInt(KA.IntValueAsInt))
        hasPermissions <- ZIO.fromEither(savedValue.getRequiredString(KA.HasPermissions))
      } yield assertTrue(valueType == KA.IntValue, hasPermissions == customPermissions, intValueAsInt == intValue)
    },
    test("update an integer value, changing only the permissions") {
      val resourceIri: IRI          = AThing.iri
      val propertyIri: SmartIri     = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger".toSmartIri
      val customPermissions: String = "CR http://rdfh.ch/groups/0001/thing-searcher|V knora-admin:KnownUser"

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@id" : "${intValueIri.get}",
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:hasPermissions" : "$customPermissions"
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = intValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = intValueIri.get,
                      )
        hasPermissions <- ZIO.fromEither(savedValue.getRequiredString(KA.HasPermissions))
      } yield assertTrue(hasPermissions == customPermissions, valueType == KA.IntValue)
    },
    test("update a decimal value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDecimal".toSmartIri
      val decimalValue          = BigDecimal(5.6)

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasDecimal" : {
           |    "@id" : "${decimalValueIri.get}",
           |    "@type" : "knora-api:DecimalValue",
           |    "knora-api:decimalValueAsDecimal" : {
           |      "@type" : "xsd:decimal",
           |      "@value" : "$decimalValue"
           |    }
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = decimalValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = decimalValueIri.get,
                      )
        savedDecimalValue = savedValue.requireDatatypeValueInObject(
                              key = KA.DecimalValueAsDecimal,
                              expectedDatatype = Xsd.Decimal,
                              validationFun = (s, errorFun) => ValuesValidator.validateBigDecimal(s).getOrElse(errorFun),
                            )
      } yield assertTrue(valueType == KA.DecimalValue, savedDecimalValue == decimalValue)
    },
    test("update a text value with standoff") {
      val resourceIri: IRI = AThing.iri

      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasText" : {
           |    "@id" : "${textValueWithStandoffIri.get}",
           |    "@type" : "knora-api:TextValue",
           |    "knora-api:textValueAsXml" : ${textValue2AsXmlWithStandardMapping.toJson},
           |    "knora-api:textValueHasMapping" : {
           |      "@id": "${StandoffMappingIri.StandardMapping}"
           |    }
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = textValueWithStandoffIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = textValueWithStandoffIri.get,
                      )
        savedTextValueAsXml <- ZIO.fromEither(savedValue.getRequiredString(KA.TextValueAsXml))
      } yield assertTrue(
        savedTextValueAsXml.contains("updated text"),
        savedTextValueAsXml.contains("salsah-link"),
        valueType == KA.TextValue,
      )
    },
    test("update a text value with standoff containing escaped text") {
      val resourceIri = AThing.iri
      val jsonLd      =
        FileUtil.readTextFile(Paths.get("test_data/generated_test_data/valuesE2EV2/UpdateValueWithEscape.jsonld"))
      val jsonLdWithResourceValueIri = jsonLd.replace("VALUE_IRI", textValueWithEscapeIri.get)
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient
                             .putJsonLdDocument(uri"/v2/values", jsonLdWithResourceValueIri, anythingUser1)
                             .flatMap(_.assert200)
        valueIri   <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _           = textValueWithEscapeIri.set(valueIri)
        propertyIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
        savedValue <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = valueIri,
                      )
        savedTextValueAsXml <- ZIO.fromEither(savedValue.getRequiredString(KA.TextValueAsXml))
        expectedText         = """<p>
                                 | test update</p>""".stripMargin
      } yield assertTrue(savedTextValueAsXml.contains(expectedText))
    },
    test("update a text value with standoff containing horrible input") {
      val resourceIri = AThing.iri
      val jsonLd      =
        FileUtil.readTextFile(Paths.get("test_data/generated_test_data/valuesE2EV2/UpdateValueWithTripleQuote.jsonld"))
      val jsonLdWithResourceValueIri = jsonLd.replace("VALUE_IRI", textValueWithEscapeIri.get)
      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient
                             .putJsonLdDocument(uri"/v2/values", jsonLdWithResourceValueIri, anythingUser1)
                             .flatMap(_.assert200)
        valueIri   <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _           = textValueWithEscapeIri.set(valueIri)
        propertyIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
        savedValue <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = valueIri,
                      )
        savedTextValueAsXml <- ZIO.fromEither(savedValue.getRequiredString(KA.TextValueAsXml))
        expectedText         = """<p>&quot;&quot;&quot;</p>""".stripMargin
      } yield assertTrue(savedTextValueAsXml.contains(expectedText))
    },
    test("update a text value with a comment") {
      val resourceIri: IRI      = AThing.iri
      val valueAsString: String =
        """this is a text value that has a 'thoroughly' updated comment ' '' ''' '''' ''' \" "" ""\" ""\"" """
      val valueHasComment: String = "this is an updated comment"
      val propertyIri: SmartIri   = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

      val jsonLd = updateTextValueWithCommentRequest(
        resourceIri = resourceIri,
        valueIri = textValueWithoutStandoffIri.get,
        valueAsString = valueAsString,
        valueHasComment = valueHasComment,
      )

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = textValueWithoutStandoffIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = textValueWithoutStandoffIri.get,
                      )
        savedValueAsString   <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        savedValueHasComment <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueHasComment))
      } yield assertTrue(
        valueType == KA.TextValue,
        savedValueHasComment == valueHasComment,
        savedValueAsString == valueAsString,
      )
    },
    test("update a date value representing a range with day precision") {
      val resourceIri: IRI       = AThing.iri
      val propertyIri            = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar   = "GREGORIAN"
      val dateValueHasStartYear  = 2018
      val dateValueHasStartMonth = 10
      val dateValueHasStartDay   = 5
      val dateValueHasStartEra   = "CE"
      val dateValueHasEndYear    = 2018
      val dateValueHasEndMonth   = 12
      val dateValueHasEndDay     = 6
      val dateValueHasEndEra     = "CE"

      val jsonLd = updateDateValueWithDayPrecisionRequest(
        resourceIri = resourceIri,
        valueIri = dateValueIri.get,
        dateValueHasCalendar = dateValueHasCalendar,
        dateValueHasStartYear = dateValueHasStartYear,
        dateValueHasStartMonth = dateValueHasStartMonth,
        dateValueHasStartDay = dateValueHasStartDay,
        dateValueHasStartEra = dateValueHasStartEra,
        dateValueHasEndYear = dateValueHasEndYear,
        dateValueHasEndMonth = dateValueHasEndMonth,
        dateValueHasEndDay = dateValueHasEndDay,
        dateValueHasEndEra = dateValueHasEndEra,
      )

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = dateValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        valueAsString             <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        dateValueHasCalendarStr   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        dateValueHasStartYearInt  <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        dateValueHasStartMonthInt <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartMonth))
        dateValueHasStartDayInt   <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartDay))
        dateValueHasStartEraStr   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasStartEra))
        dateValueHasEndYearInt    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        dateValueHasEndMonthInt   <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndMonth))
        dateValueHasEndDayInt     <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndDay))
        dateValueHasEndEraStr     <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasEndEra))
      } yield assertTrue(
        valueAsString == "GREGORIAN:2018-10-05 CE:2018-12-06 CE",
        dateValueHasCalendarStr == dateValueHasCalendar,
        dateValueHasStartYearInt == dateValueHasStartYear,
        dateValueHasStartMonthInt == dateValueHasStartMonth,
        dateValueHasStartDayInt == dateValueHasStartDay,
        dateValueHasStartEraStr == dateValueHasStartEra,
        dateValueHasEndYearInt == dateValueHasEndYear,
        dateValueHasEndMonthInt == dateValueHasEndMonth,
        dateValueHasEndDayInt == dateValueHasEndDay,
        dateValueHasEndEraStr == dateValueHasEndEra,
        valueType == KA.DateValue,
      )
    },
    test("update a date value representing a range with month precision") {
      val resourceIri: IRI       = AThing.iri
      val propertyIri            = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar   = "GREGORIAN"
      val dateValueHasStartYear  = 2018
      val dateValueHasStartMonth = 9
      val dateValueHasStartEra   = "CE"
      val dateValueHasEndYear    = 2018
      val dateValueHasEndMonth   = 12
      val dateValueHasEndEra     = "CE"

      val jsonLd = updateDateValueWithMonthPrecisionRequest(
        resourceIri = resourceIri,
        valueIri = dateValueIri.get,
        dateValueHasCalendar = dateValueHasCalendar,
        dateValueHasStartYear = dateValueHasStartYear,
        dateValueHasStartMonth = dateValueHasStartMonth,
        dateValueHasStartEra = dateValueHasStartEra,
        dateValueHasEndYear = dateValueHasEndYear,
        dateValueHasEndMonth = dateValueHasEndMonth,
        dateValueHasEndEra = dateValueHasEndEra,
      )

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = dateValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        valueAsString             <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        dateValueHasCalendarStr   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        dateValueHasStartYearInt  <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        dateValueHasStartMonthInt <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartMonth))
        dateValueHasStartDayOpt   <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasStartDay))
        dateValueHasStartEraStr   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasStartEra))
        dateValueHasEndYearInt    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        dateValueHasEndMonthInt   <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndMonth))
        dateValueHasEndDayOpt     <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasEndDay))
        dateValueHasEndEraStr     <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasEndEra))
      } yield assertTrue(
        valueType == KA.DateValue,
        valueAsString == "GREGORIAN:2018-09 CE:2018-12 CE",
        dateValueHasCalendarStr == dateValueHasCalendar,
        dateValueHasStartYearInt == dateValueHasStartYear,
        dateValueHasStartMonthInt == dateValueHasStartMonth,
        dateValueHasStartDayOpt.isEmpty,
        dateValueHasStartEraStr == dateValueHasStartEra,
        dateValueHasEndYearInt == dateValueHasEndYear,
        dateValueHasEndMonthInt == dateValueHasEndMonth,
        dateValueHasEndDayOpt.isEmpty,
        dateValueHasEndEraStr == dateValueHasEndEra,
      )
    },
    test("update a date value representing a range with year precision") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri           = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar  = "GREGORIAN"
      val dateValueHasStartYear = 2018
      val dateValueHasStartEra  = "CE"
      val dateValueHasEndYear   = 2020
      val dateValueHasEndEra    = "CE"

      val jsonLd = updateDateValueWithYearPrecisionRequest(
        resourceIri = resourceIri,
        valueIri = dateValueIri.get,
        dateValueHasCalendar = dateValueHasCalendar,
        dateValueHasStartYear = dateValueHasStartYear,
        dateValueHasStartEra = dateValueHasStartEra,
        dateValueHasEndYear = dateValueHasEndYear,
        dateValueHasEndEra = dateValueHasEndEra,
      )

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = dateValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        valueAsString             <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        dateValueHasCalendarStr   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        dateValueHasStartYearInt  <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        dateValueHasStartMonthOpt <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasStartMonth))
        dateValueHasStartDayOpt   <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasStartDay))
        dateValueHasStartEraStr   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasStartEra))
        dateValueHasEndYearInt    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        dateValueHasEndMonthOpt   <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasEndMonth))
        dateValueHasEndDayOpt     <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasEndDay))
        dateValueHasEndEraStr     <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasEndEra))
      } yield assertTrue(
        valueType == KA.DateValue,
        valueAsString == "GREGORIAN:2018 CE:2020 CE",
        dateValueHasCalendarStr == dateValueHasCalendar,
        dateValueHasStartYearInt == dateValueHasStartYear,
        dateValueHasStartMonthOpt.isEmpty,
        dateValueHasStartDayOpt.isEmpty,
        dateValueHasStartEraStr == dateValueHasStartEra,
        dateValueHasEndYearInt == dateValueHasEndYear,
        dateValueHasEndMonthOpt.isEmpty,
        dateValueHasEndDayOpt.isEmpty,
        dateValueHasEndEraStr == dateValueHasEndEra,
      )
    },
    test("update a date value representing a single date with day precision") {
      val resourceIri: IRI       = AThing.iri
      val propertyIri            = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar   = "GREGORIAN"
      val dateValueHasStartYear  = 2018
      val dateValueHasStartMonth = 10
      val dateValueHasStartDay   = 6
      val dateValueHasStartEra   = "CE"

      val jsonLd = updateDateValueWithDayPrecisionRequest(
        resourceIri = resourceIri,
        valueIri = dateValueIri.get,
        dateValueHasCalendar = dateValueHasCalendar,
        dateValueHasStartYear = dateValueHasStartYear,
        dateValueHasStartMonth = dateValueHasStartMonth,
        dateValueHasStartDay = dateValueHasStartDay,
        dateValueHasStartEra = dateValueHasStartEra,
        dateValueHasEndYear = dateValueHasStartYear,
        dateValueHasEndMonth = dateValueHasStartMonth,
        dateValueHasEndDay = dateValueHasStartDay,
        dateValueHasEndEra = dateValueHasStartEra,
      )

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = dateValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        valueAsString             <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        dateValueHasCalendarStr   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        dateValueHasStartYearInt  <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        dateValueHasStartMonthInt <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartMonth))
        dateValueHasStartDayInt   <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartDay))
        dateValueHasStartEraStr   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasStartEra))
        dateValueHasEndYearInt    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        dateValueHasEndMonthInt   <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndMonth))
        dateValueHasEndDayInt     <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndDay))
        dateValueHasEndEraStr     <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasEndEra))
      } yield assertTrue(
        valueType == KA.DateValue,
        valueAsString == "GREGORIAN:2018-10-06 CE",
        dateValueHasCalendarStr == dateValueHasCalendar,
        dateValueHasStartYearInt == dateValueHasStartYear,
        dateValueHasStartMonthInt == dateValueHasStartMonth,
        dateValueHasStartDayInt == dateValueHasStartDay,
        dateValueHasStartEraStr == dateValueHasStartEra,
        dateValueHasEndYearInt == dateValueHasStartYear,
        dateValueHasEndMonthInt == dateValueHasStartMonth,
        dateValueHasEndDayInt == dateValueHasStartDay,
        dateValueHasEndEraStr == dateValueHasStartEra,
      )
    },
    test("update a date value representing a single date with month precision") {
      val resourceIri: IRI       = AThing.iri
      val propertyIri            = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar   = "GREGORIAN"
      val dateValueHasStartYear  = 2018
      val dateValueHasStartMonth = 7
      val dateValueHasStartEra   = "CE"

      val jsonLd = updateDateValueWithMonthPrecisionRequest(
        resourceIri = resourceIri,
        valueIri = dateValueIri.get,
        dateValueHasCalendar = dateValueHasCalendar,
        dateValueHasStartYear = dateValueHasStartYear,
        dateValueHasStartMonth = dateValueHasStartMonth,
        dateValueHasStartEra = dateValueHasStartEra,
        dateValueHasEndYear = dateValueHasStartYear,
        dateValueHasEndMonth = dateValueHasStartMonth,
        dateValueHasEndEra = dateValueHasStartEra,
      )

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = dateValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        valueAsString             <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        dateValueHasCalendarStr   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        dateValueHasStartYearInt  <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        dateValueHasStartMonthInt <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartMonth))
        dateValueHasStartDayOpt   <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasStartDay))
        dateValueHasStartEraStr   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasStartEra))
        dateValueHasEndYearInt    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        dateValueHasEndMonthInt   <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndMonth))
        dateValueHasEndDayOpt     <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasEndDay))
        dateValueHasEndEraStr     <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasEndEra))
      } yield assertTrue(
        valueType == KA.DateValue,
        valueAsString == "GREGORIAN:2018-07 CE",
        dateValueHasCalendarStr == dateValueHasCalendar,
        dateValueHasStartYearInt == dateValueHasStartYear,
        dateValueHasStartMonthInt == dateValueHasStartMonth,
        dateValueHasStartDayOpt.isEmpty,
        dateValueHasStartEraStr == dateValueHasStartEra,
        dateValueHasEndYearInt == dateValueHasStartYear,
        dateValueHasEndMonthInt == dateValueHasStartMonth,
        dateValueHasEndDayOpt.isEmpty,
        dateValueHasEndEraStr == dateValueHasStartEra,
      )
    },
    test("update a date value representing a single date with year precision") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri           = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasDate".toSmartIri
      val dateValueHasCalendar  = "GREGORIAN"
      val dateValueHasStartYear = 2019
      val dateValueHasStartEra  = "CE"

      val jsonLd = updateDateValueWithYearPrecisionRequest(
        resourceIri = resourceIri,
        valueIri = dateValueIri.get,
        dateValueHasCalendar = dateValueHasCalendar,
        dateValueHasStartYear = dateValueHasStartYear,
        dateValueHasStartEra = dateValueHasStartEra,
        dateValueHasEndYear = dateValueHasStartYear,
        dateValueHasEndEra = dateValueHasStartEra,
      )

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = dateValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = dateValueIri.get,
                      )
        valueAsString             <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueAsString))
        dateValueHasCalendarStr   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasCalendar))
        dateValueHasStartYearInt  <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasStartYear))
        dateValueHasStartMonthOpt <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasStartMonth))
        dateValueHasStartDayOpt   <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasStartDay))
        dateValueHasStartEraStr   <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasStartEra))
        dateValueHasEndYearInt    <- ZIO.fromEither(savedValue.getRequiredInt(KA.DateValueHasEndYear))
        dateValueHasEndMonthOpt   <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasEndMonth))
        dateValueHasEndDayOpt     <- ZIO.fromEither(savedValue.getInt(KA.DateValueHasEndDay))
        dateValueHasEndEraStr     <- ZIO.fromEither(savedValue.getRequiredString(KA.DateValueHasEndEra))
      } yield assertTrue(
        valueType == KA.DateValue,
        valueAsString == "GREGORIAN:2019 CE",
        dateValueHasCalendarStr == dateValueHasCalendar,
        dateValueHasStartYearInt == dateValueHasStartYear,
        dateValueHasStartMonthOpt.isEmpty,
        dateValueHasStartDayOpt.isEmpty,
        dateValueHasStartEraStr == dateValueHasStartEra,
        dateValueHasEndYearInt == dateValueHasStartYear,
        dateValueHasEndMonthOpt.isEmpty,
        dateValueHasEndDayOpt.isEmpty,
        dateValueHasEndEraStr == dateValueHasStartEra,
      )
    },
    test("update a boolean value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasBoolean".toSmartIri
      val booleanValue: Boolean = false

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasBoolean" : {
           |    "@id" : "${booleanValueIri.get}",
           |    "@type" : "knora-api:BooleanValue",
           |    "knora-api:booleanValueAsBoolean" : $booleanValue
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = booleanValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = booleanValueIri.get,
                      )
        booleanValueAsBoolean <- ZIO.fromEither(savedValue.getRequiredBoolean(KA.BooleanValueAsBoolean))
      } yield assertTrue(valueType == KA.BooleanValue, booleanValueAsBoolean == booleanValue)
    },
    test("update a geometry value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasGeometry".toSmartIri

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasGeometry" : {
           |    "@id" : "${geometryValueIri.get}",
           |    "@type" : "knora-api:GeomValue",
           |    "knora-api:geometryValueAsGeometry" : ${geometryValue2.toJson}
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = geometryValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = geometryValueIri.get,
                      )
        geometryValueAsGeometry <- ZIO.fromEither(savedValue.getRequiredString(KA.GeometryValueAsGeometry))
      } yield assertTrue(valueType == KA.GeomValue, geometryValueAsGeometry == geometryValue2)
    },
    test("update an interval value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInterval".toSmartIri
      val intervalStart         = BigDecimal("5.6")
      val intervalEnd           = BigDecimal("7.8")

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasInterval" : {
           |    "@id" : "${intervalValueIri.get}",
           |    "@type" : "knora-api:IntervalValue",
           |    "knora-api:intervalValueHasStart" : {
           |      "@type" : "xsd:decimal",
           |      "@value" : "$intervalStart"
           |    },
           |    "knora-api:intervalValueHasEnd" : {
           |      "@type" : "xsd:decimal",
           |      "@value" : "$intervalEnd"
           |    }
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = intervalValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = intervalValueIri.get,
                      )
        savedIntervalValueHasStart: BigDecimal = savedValue.requireDatatypeValueInObject(
                                                   key = KA.IntervalValueHasStart,
                                                   expectedDatatype = Xsd.Decimal,
                                                   validationFun = (s, errorFun) =>
                                                     ValuesValidator.validateBigDecimal(s).getOrElse(errorFun),
                                                 )
        savedIntervalValueHasEnd: BigDecimal = savedValue.requireDatatypeValueInObject(
                                                 key = KA.IntervalValueHasEnd,
                                                 expectedDatatype = Xsd.Decimal,
                                                 validationFun = (s, errorFun) =>
                                                   ValuesValidator.validateBigDecimal(s).getOrElse(errorFun),
                                               )
      } yield assertTrue(
        valueType == KA.IntervalValue,
        savedIntervalValueHasStart == intervalStart,
        savedIntervalValueHasEnd == intervalEnd,
      )
    },
    test("update a time value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasTimeStamp".toSmartIri
      val timeStamp             = Instant.parse("2019-12-16T09:14:56.409249Z")

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasTimeStamp" : {
           |    "@id" : "${timeValueIri.get}",
           |    "@type" : "knora-api:TimeValue",
           |    "knora-api:timeValueAsTimeStamp" : {
           |      "@type" : "xsd:dateTimeStamp",
           |      "@value" : "$timeStamp"
           |    }
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = timeValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = timeValueIri.get,
                      )
        savedTimeStamp: Instant = savedValue.requireDatatypeValueInObject(
                                    key = KA.TimeValueAsTimeStamp,
                                    expectedDatatype = Xsd.DateTimeStamp,
                                    validationFun =
                                      (s, errorFun) => ValuesValidator.xsdDateTimeStampToInstant(s).getOrElse(errorFun),
                                  )
      } yield assertTrue(valueType == KA.TimeValue, savedTimeStamp == timeStamp)
    },
    test("update a list value") {
      val resourceIri = AThing.iri
      val propertyIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasListItem".toSmartIri
      val listNode    = "http://rdfh.ch/lists/0001/treeList02"

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasListItem" : {
           |    "@id" : "${listValueIri.get}",
           |    "@type" : "knora-api:ListValue",
           |    "knora-api:listValueAsListNode" : {
           |      "@id" : "$listNode"
           |    }
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = listValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = listValueIri.get,
                      )
        savedListValueHasListNode <-
          ZIO.fromEither(savedValue.getRequiredObject(KA.ListValueAsListNode).flatMap(_.getIri))
      } yield assertTrue(valueType == KA.ListValue, savedListValueHasListNode == listNode)
    },
    test("update a color value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasColor".toSmartIri
      val color                 = "#ff3344"

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasColor" : {
           |    "@id" : "${colorValueIri.get}",
           |    "@type" : "knora-api:ColorValue",
           |    "knora-api:colorValueAsColor" : "$color"
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = colorValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = colorValueIri.get,
                      )
        savedColor <- ZIO.fromEither(savedValue.getRequiredString(KA.ColorValueAsColor))
      } yield assertTrue(valueType == KA.ColorValue, savedColor == color)
    },
    test("update a URI value") {
      val resourceIri = AThing.iri
      val propertyIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasUri".toSmartIri
      val uri         = URI.create("https://docs.knora.org")

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasUri" : {
           |    "@id" : "${uriValueIri.get}",
           |    "@type" : "knora-api:UriValue",
           |    "knora-api:uriValueAsUri" : {
           |      "@type" : "xsd:anyURI",
           |      "@value" : "$uri"
           |    }
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = uriValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = uriValueIri.get,
                      )
        savedUri <- ZIO.fromEither(savedValue.getRequiredUri(KA.UriValueAsUri))
      } yield assertTrue(valueType == KA.UriValue, savedUri == uri)
    },
    test("update a geoname value") {
      val resourceIri: IRI      = AThing.iri
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasGeoname".toSmartIri
      val geonameCode           = "2988507"

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasGeoname" : {
           |    "@id" : "${geonameValueIri.get}",
           |    "@type" : "knora-api:GeonameValue",
           |    "knora-api:geonameValueAsGeonameCode" : "$geonameCode"
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = geonameValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = propertyIri,
                        propertyIriInResult = propertyIri,
                        expectedValueIri = geonameValueIri.get,
                      )
        savedGeonameCode <- ZIO.fromEither(savedValue.getRequiredString(KA.GeonameValueAsGeonameCode))
      } yield assertTrue(valueType == KA.GeonameValue, savedGeonameCode == geonameCode)
    },
    test("update a link between two resources") {
      val resourceIri: IRI               = AThing.iri
      val linkPropertyIri: SmartIri      = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasOtherThing".toSmartIri
      val linkValuePropertyIri: SmartIri = linkPropertyIri.fromLinkPropToLinkValueProp
      val linkTargetIri: IRI             = "http://rdfh.ch/0001/5IEswyQFQp2bxXDrOyEfEA"

      val jsonLd = updateLinkValueRequest(
        resourceIri = resourceIri,
        valueIri = linkValueIri.get,
        targetResourceIri = linkTargetIri,
      )

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = linkValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        _                        <- ZIO // When you change a link value's target, it gets a new UUID.
               .fromEither(responseJsonDoc.body.getRequiredString(KA.ValueHasUUID))
               .map(UuidUtil.decode)
               .filterOrFail(_ != linkValueUUID)(AssertionException(s"Expected different UUID"))
               .tap(uuid => ZIO.succeed(self.linkValueUUID = uuid))
        savedValue <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = linkPropertyIri,
                        propertyIriInResult = linkValuePropertyIri,
                        expectedValueIri = linkValueIri.get,
                      )
        savedTarget    <- ZIO.fromEither(savedValue.getRequiredObject(KA.LinkValueHasTarget))
        savedTargetIri <- ZIO.fromEither(savedTarget.getRequiredString(JsonLDKeywords.ID))
      } yield assertTrue(valueType == KA.LinkValue, savedTargetIri == linkTargetIri)
    },
    test("update a link between two resources, adding a comment") {
      val resourceIri: IRI               = AThing.iri
      val linkPropertyIri: SmartIri      = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasOtherThing".toSmartIri
      val linkValuePropertyIri: SmartIri = linkPropertyIri.fromLinkPropToLinkValueProp
      val linkTargetIri: IRI             = "http://rdfh.ch/0001/5IEswyQFQp2bxXDrOyEfEA"
      val comment                        = "adding a comment"

      val jsonLd = updateLinkValueRequest(
        resourceIri = resourceIri,
        valueIri = linkValueIri.get,
        targetResourceIri = linkTargetIri,
        comment = Some(comment),
      )

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = linkValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        // Since we only changed metadata, the UUID should be the same.
        _ <- ZIO
               .fromEither(responseJsonDoc.body.getRequiredString(KA.ValueHasUUID))
               .filterOrFail(uuid => self.linkValueUUID == UuidUtil.decode(uuid))(
                 AssertionException(s"Expected same UUID"),
               )
        savedValue <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = linkPropertyIri,
                        propertyIriInResult = linkValuePropertyIri,
                        expectedValueIri = linkValueIri.get,
                      )
        savedComment <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueHasComment))
      } yield assertTrue(valueType == KA.LinkValue, savedComment == comment)
    },
    test("update a link between two resources, changing only the comment") {
      val resourceIri: IRI               = AThing.iri
      val linkPropertyIri: SmartIri      = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasOtherThing".toSmartIri
      val linkValuePropertyIri: SmartIri = linkPropertyIri.fromLinkPropToLinkValueProp
      val linkTargetIri: IRI             = "http://rdfh.ch/0001/5IEswyQFQp2bxXDrOyEfEA"
      val comment                        = "changing only the comment"

      val jsonLd = updateLinkValueRequest(
        resourceIri = resourceIri,
        valueIri = linkValueIri.get,
        targetResourceIri = linkTargetIri,
        comment = Some(comment),
      )

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.putJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = linkValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        // Since we only changed metadata, the UUID should be the same.
        newLinkValueUUID = responseJsonDoc.body.requireStringWithValidation(
                             KA.ValueHasUUID,
                             (key, errorFun) => UuidUtil.base64Decode(key).getOrElse(errorFun),
                           )
        savedValue <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = linkPropertyIri,
                        propertyIriInResult = linkValuePropertyIri,
                        expectedValueIri = linkValueIri.get,
                      )
        savedComment <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueHasComment))
      } yield assertTrue(newLinkValueUUID == linkValueUUID, valueType == KA.LinkValue, savedComment == comment)
    },
    test("create a link between two resources, with a comment") {
      val resourceIri: IRI               = AThing.iri
      val linkPropertyIri: SmartIri      = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasOtherThing".toSmartIri
      val linkValuePropertyIri: SmartIri = linkPropertyIri.fromLinkPropToLinkValueProp
      val comment                        = "Initial comment"

      val jsonLd =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasOtherThingValue" : {
           |    "@type" : "knora-api:LinkValue",
           |    "knora-api:linkValueHasTargetIri" : {
           |      "@id" : "${TestDing.iri}"
           |    },
           |    "knora-api:valueHasComment" : "$comment"
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        maybeResourceLastModDate <- getResourceLastModificationDate(resourceIri)
        responseJsonDoc          <- TestApiClient.postJsonLdDocument(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert200)
        valueIri                 <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.ID))
        _                         = linkValueIri.set(valueIri)
        valueType                <- ZIO.fromEither(responseJsonDoc.body.getRequiredString(JsonLDKeywords.TYPE))
        savedValue               <- getValue(
                        resourceIri = resourceIri,
                        maybePreviousLastModDate = maybeResourceLastModDate,
                        propertyIriForGravsearch = linkPropertyIri,
                        propertyIriInResult = linkValuePropertyIri,
                        expectedValueIri = linkValueIri.get,
                      )
        savedTarget    <- ZIO.fromEither(savedValue.getRequiredObject(KA.LinkValueHasTarget))
        savedTargetIri <- ZIO.fromEither(savedTarget.getRequiredString(JsonLDKeywords.ID))
        savedComment   <- ZIO.fromEither(savedValue.getRequiredString(KA.ValueHasComment))
      } yield assertTrue(savedTargetIri == TestDing.iri, valueType == KA.LinkValue, savedComment == comment)
    },
    test("delete an integer value") {
      val jsonLd = deleteIntValueRequest(AThing.iri, intValueIri.get, "this value was incorrect")
      TestApiClient.postJsonLd(uri"/v2/values/delete", jsonLd, anythingUser1).flatMap(_.assert200).as(assertCompletes)
    },
    test("delete an integer value, supplying a custom delete date") {
      val deleteDate = Instant.now
      val jsonLd     =
        s"""{
           |  "@id" : "${AThing.iri}",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@id" : "${intValueForRsyncIri.get}",
           |    "@type" : "knora-api:IntValue",
           |    "knora-api:deleteDate" : {
           |      "@type" : "xsd:dateTimeStamp",
           |      "@value" : "$deleteDate"
           |    }
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin
      TestApiClient.postJsonLd(uri"/v2/values/delete", jsonLd, anythingUser1).flatMap(_.assert200).as(assertCompletes)
    },
    test("not delete an integer value if the simple schema is submitted") {
      val jsonLd =
        s"""{
           |  "@id" : "${AThing.iri}",
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : {
           |    "@id" : "${intValueIri.get}",
           |    "@type" : "knora-api:IntValue"
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/simple/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/simple/v2#"
           |  }
           |}""".stripMargin
      TestApiClient.postJsonLd(uri"/v2/values/delete", jsonLd, anythingUser1).flatMap(_.assert400).as(assertCompletes)
    },
    test("delete an integer value without supplying a delete comment") {
      val resourceIri: IRI = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw"
      val valueIri: IRI    = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw/values/dJ1ES8QTQNepFKF5-EAqdg"
      val timestamp        = "2018-05-28T15:52:03.897Z"

      val jsonLd = deleteIntValueRequest(resourceIri, valueIri)
      TestApiClient.postJsonLd(uri"/v2/values/delete", jsonLd, anythingUser2).flatMap(_.assert200) *>
        // Request the resource as it was before the value was deleted.
        TestApiClient
          .getJsonLd(uri"/v2/resources/$resourceIri", anythingUser2, addVersionQueryParam(timestamp))
          .flatMap(_.assert200) *>
        assertCompletes
    },
    test("delete a link between two resources") {
      val jsonLd =
        s"""{
           |  "@id" : "${AThing.iri}",
           |  "@type" : "anything:Thing",
           |  "anything:hasOtherThingValue" : {
           |    "@id": "${linkValueIri.get}",
           |    "@type" : "knora-api:LinkValue"
           |  },
           |  "@context" : {
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin
      TestApiClient.postJsonLd(uri"/v2/values/delete", jsonLd, anythingUser1).flatMap(_.assert200) *>
        assertCompletes
    },
    test("update a TextValue comment containing linebreaks should store linebreaks as Unicode") {
      val resourceIri     = ResourceIri.unsafeFrom(AThing.iri)
      val anythingHasText = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText"
      val anythingThing   = "http://0.0.0.0:3333/ontology/0001/anything/v2#Thing"

      val commentWithLinebreaks = "This is line one\nThis is line two\nThis is line three"

      def valueJsonLd(props: (String, Json.Str)*) =
        Json.Obj(
          "@id"           -> Json.Str(resourceIri.toString),
          "@type"         -> Json.Str(anythingThing),
          anythingHasText -> Json.Obj(
            Seq("@type" -> Json.Str(KA.TextValue), KA.ValueAsString -> Json.Str("Not important")) ++ props*,
          ),
        )

      for {
        responseJsonDoc <- TestApiClient
                             .postJsonLdDocument(uri"/v2/values", valueJsonLd().toJson, anythingUser1)
                             .flatMap(_.assert200)
        newValueIri      <- responseJsonDoc.body.getRequiredIdValueAsKnoraDataIri
        updateValueJsonLd = valueJsonLd(
                              "@id"              -> Json.Str(newValueIri.toString),
                              KA.ValueHasComment -> Json.Str(commentWithLinebreaks),
                            )
        updatedValueResponse <- TestApiClient
                                  .putJsonLdDocument(uri"/v2/values", updateValueJsonLd.toJson, anythingUser1)
                                  .flatMap(_.assert200)
        updatedValueIri <- updatedValueResponse.body.getRequiredIdValueAsKnoraDataIri
        resource        <- TestResourcesApiClient.getResource(resourceIri, anythingUser1).flatMap(_.assert200)
        savedComment    <- ZIO.fromEither(resource.body.getRequiredArray(anythingHasText).map {
                          _.value.collect { case obj: JsonLDObject => obj }
                            .filter(_.getRequiredString(JsonLDKeywords.ID).toOption.contains(updatedValueIri.toString))
                            .flatMap(_.getRequiredString(KA.ValueHasComment).toOption)
                            .head
                        })
      } yield assertTrue(savedComment == commentWithLinebreaks)
    },
    test("editing a value preserves its position among sibling values (DEV-5859)") {
      // Create a fresh resource, add 3 text values, edit the middle one,
      // and verify the edited value is still at position 1 (not moved to the end).
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

      def createResourceJson =
        s"""{
           |  "@type" : "anything:Thing",
           |  "anything:hasText" : {
           |    "@type" : "knora-api:TextValue",
           |    "knora-api:valueAsString" : "Order A"
           |  },
           |  "knora-api:attachedToProject" : {
           |    "@id" : "http://rdfh.ch/projects/0001"
           |  },
           |  "rdfs:label" : "order preservation test resource",
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
           |  }
           |}""".stripMargin

      def addTextValueJson(resourceIri: String, text: String) =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasText" : {
           |    "@type" : "knora-api:TextValue",
           |    "knora-api:valueAsString" : "$text"
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      def updateTextValueJson(resourceIri: String, valueIri: String, newText: String) =
        s"""{
           |  "@id" : "$resourceIri",
           |  "@type" : "anything:Thing",
           |  "anything:hasText" : {
           |    "@id" : "$valueIri",
           |    "@type" : "knora-api:TextValue",
           |    "knora-api:valueAsString" : "$newText"
           |  },
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}""".stripMargin

      for {
        // 1. Create a resource with first text value ("Order A" at position 0)
        createResponse <- TestApiClient
                            .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                            .flatMap(_.assert200)
        resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

        // 2. Add second and third text values ("Order B" at position 1, "Order C" at position 2)
        _ <- TestApiClient
               .postJsonLdDocument(uri"/v2/values", addTextValueJson(resourceIri, "Order B"), anythingUser1)
               .flatMap(_.assert200)
        _ <- TestApiClient
               .postJsonLdDocument(uri"/v2/values", addTextValueJson(resourceIri, "Order C"), anythingUser1)
               .flatMap(_.assert200)

        // 3. Read the resource and extract the value IRIs in their current order
        resIri       <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
        resource     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
        valuesArray  <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
        valuesInOrder = valuesArray.value.collect { case obj: JsonLDObject => obj }
        valueTexts    = valuesInOrder.flatMap(_.getRequiredString(KA.ValueAsString).toOption)

        // Values should be in order: Order A, Order B, Order C
        _ <- ZIO.when(valueTexts != Seq("Order A", "Order B", "Order C")) {
               ZIO.fail(s"Unexpected initial value order: $valueTexts")
             }

        // 4. Get the IRI of the middle value ("Order B" at index 1) and edit it
        middleValueIri <- ZIO.fromEither(valuesInOrder(1).getRequiredString(JsonLDKeywords.ID))
        updateResponse <- TestApiClient
                            .putJsonLdDocument(
                              uri"/v2/values",
                              updateTextValueJson(resourceIri, middleValueIri, "Order B updated"),
                              anythingUser1,
                            )
                            .flatMap(_.assert200)
        updatedValueIri <- ZIO.fromEither(updateResponse.body.getRequiredString(JsonLDKeywords.ID))

        // 5. Read the resource again and verify the edited value is still at position 1
        resource2     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
        valuesArray2  <- ZIO.fromEither(resource2.body.getRequiredArray(propertyIri.toString))
        valuesInOrder2 = valuesArray2.value.collect { case obj: JsonLDObject => obj }
        valueTexts2    = valuesInOrder2.flatMap(_.getRequiredString(KA.ValueAsString).toOption)
        middleIri2    <- ZIO.fromEither(valuesInOrder2(1).getRequiredString(JsonLDKeywords.ID))
      } yield assertTrue(
        valueTexts2 == Seq("Order A", "Order B updated", "Order C"),
        middleIri2 == updatedValueIri,
      )
    },
    test("creating a resource with multiple values preserves their non-alphabetical JSON array order (DEV-5869)") {
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

      def createResourceJson =
        s"""{
           |  "@type" : "anything:Thing",
           |  "anything:hasText" : [
           |    { "@type" : "knora-api:TextValue", "knora-api:valueAsString" : "Echo" },
           |    { "@type" : "knora-api:TextValue", "knora-api:valueAsString" : "Alpha" },
           |    { "@type" : "knora-api:TextValue", "knora-api:valueAsString" : "Delta" },
           |    { "@type" : "knora-api:TextValue", "knora-api:valueAsString" : "Bravo" },
           |    { "@type" : "knora-api:TextValue", "knora-api:valueAsString" : "Charlie" }
           |  ],
           |  "knora-api:attachedToProject" : {
           |    "@id" : "http://rdfh.ch/projects/0001"
           |  },
           |  "rdfs:label" : "batch value ordering test resource",
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
           |  }
           |}""".stripMargin

      for {
        createResponse <- TestApiClient
                            .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                            .flatMap(_.assert200)
        resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

        resIri       <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
        resource     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
        valuesArray  <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
        valuesInOrder = valuesArray.value.collect { case obj: JsonLDObject => obj }
        valueTexts    = valuesInOrder.flatMap(_.getRequiredString(KA.ValueAsString).toOption)
      } yield assertTrue(
        valueTexts == Seq("Echo", "Alpha", "Delta", "Bravo", "Charlie"),
      )
    },
    test("creating a resource with multiple integer values preserves their JSON array order (DEV-5869)") {
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger".toSmartIri

      def createResourceJson =
        s"""{
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : [
           |    { "@type" : "knora-api:IntValue", "knora-api:intValueAsInt" : 5 },
           |    { "@type" : "knora-api:IntValue", "knora-api:intValueAsInt" : 3 },
           |    { "@type" : "knora-api:IntValue", "knora-api:intValueAsInt" : 1 },
           |    { "@type" : "knora-api:IntValue", "knora-api:intValueAsInt" : 4 },
           |    { "@type" : "knora-api:IntValue", "knora-api:intValueAsInt" : 2 }
           |  ],
           |  "knora-api:attachedToProject" : {
           |    "@id" : "http://rdfh.ch/projects/0001"
           |  },
           |  "rdfs:label" : "integer value ordering test resource",
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
           |  }
           |}""".stripMargin

      for {
        createResponse <- TestApiClient
                            .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                            .flatMap(_.assert200)
        resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

        resIri       <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
        resource     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
        valuesArray  <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
        valuesInOrder = valuesArray.value.collect { case obj: JsonLDObject => obj }
        valueInts     = valuesInOrder.flatMap(_.getRequiredInt(KA.IntValueAsInt).toOption)
      } yield assertTrue(
        valueInts == Seq(5, 3, 1, 4, 2),
      )
    },
    test("creating a resource with duplicate text values preserves their order (DEV-5869)") {
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

      def createResourceJson =
        s"""{
           |  "@type" : "anything:Thing",
           |  "anything:hasText" : [
           |    { "@type" : "knora-api:TextValue", "knora-api:valueAsString" : "same" },
           |    { "@type" : "knora-api:TextValue", "knora-api:valueAsString" : "same" },
           |    { "@type" : "knora-api:TextValue", "knora-api:valueAsString" : "different" }
           |  ],
           |  "knora-api:attachedToProject" : {
           |    "@id" : "http://rdfh.ch/projects/0001"
           |  },
           |  "rdfs:label" : "duplicate value ordering test resource",
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
           |  }
           |}""".stripMargin

      for {
        createResponse <- TestApiClient
                            .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                            .flatMap(_.assert200)
        resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

        resIri       <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
        resource     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
        valuesArray  <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
        valuesInOrder = valuesArray.value.collect { case obj: JsonLDObject => obj }
        valueTexts    = valuesInOrder.flatMap(_.getRequiredString(KA.ValueAsString).toOption)
      } yield assertTrue(
        valueTexts == Seq("same", "same", "different"),
      )
    },
    test("creating a resource with 10 text values preserves their order (DEV-5869)") {
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
      val tenValues             = Seq("J", "E", "H", "B", "I", "D", "G", "A", "F", "C")

      def createResourceJson =
        s"""{
           |  "@type" : "anything:Thing",
           |  "anything:hasText" : [
           |    ${tenValues
            .map(v => s"""{ "@type" : "knora-api:TextValue", "knora-api:valueAsString" : "$v" }""")
            .mkString(",\n           |    ")}
           |  ],
           |  "knora-api:attachedToProject" : {
           |    "@id" : "http://rdfh.ch/projects/0001"
           |  },
           |  "rdfs:label" : "ten value ordering stress test resource",
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
           |  }
           |}""".stripMargin

      for {
        createResponse <- TestApiClient
                            .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                            .flatMap(_.assert200)
        resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

        resIri       <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
        resource     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
        valuesArray  <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
        valuesInOrder = valuesArray.value.collect { case obj: JsonLDObject => obj }
        valueTexts    = valuesInOrder.flatMap(_.getRequiredString(KA.ValueAsString).toOption)
      } yield assertTrue(
        valueTexts == tenValues,
      )
    },
    test("creating a resource with multiple integer values preserves their JSON array order") {
      val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger".toSmartIri

      def createResourceJson =
        s"""{
           |  "@type" : "anything:Thing",
           |  "anything:hasInteger" : [
           |    { "@type" : "knora-api:IntValue", "knora-api:intValueAsInt" : 100 },
           |    { "@type" : "knora-api:IntValue", "knora-api:intValueAsInt" : 200 },
           |    { "@type" : "knora-api:IntValue", "knora-api:intValueAsInt" : 300 }
           |  ],
           |  "knora-api:attachedToProject" : {
           |    "@id" : "http://rdfh.ch/projects/0001"
           |  },
           |  "rdfs:label" : "integer ordering test resource",
           |  "@context" : {
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
           |  }
           |}""".stripMargin

      for {
        createResponse <- TestApiClient
                            .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                            .flatMap(_.assert200)
        resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

        resIri       <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
        resource     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
        valuesArray  <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
        valuesInOrder = valuesArray.value.collect { case obj: JsonLDObject => obj }
        valueInts     = valuesInOrder.flatMap(_.getRequiredInt(KA.IntValueAsInt).toOption)
      } yield assertTrue(
        valueInts == Seq(100, 200, 300),
      )
    },
    suite("knora-api:valueHasOrder on POST /v2/values")(
      test("explicit order is respected: values are returned in supplied order, not creation order") {
        val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

        val createResourceJson =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : {
             |    "@type" : "knora-api:TextValue",
             |    "knora-api:valueAsString" : "Echo"
             |  },
             |  "knora-api:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
             |  "rdfs:label" : "explicit order test resource",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
             |  }
             |}""".stripMargin

        def addTextWithOrder(resourceIri: String, text: String, order: Int): String =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : {
             |    "@type" : "knora-api:TextValue",
             |    "knora-api:valueAsString" : "$text",
             |    "knora-api:valueHasOrder" : {
             |      "@type" : "xsd:integer",
             |      "@value" : $order
             |    }
             |  },
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
             |  }
             |}""".stripMargin

        for {
          // "Echo" takes the default order 0
          createResponse <- TestApiClient
                              .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                              .flatMap(_.assert200)
          resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

          // Add values with explicit non-sequential orders; creation order is intentionally non-alphabetical
          _ <- TestApiClient
                 .postJsonLdDocument(uri"/v2/values", addTextWithOrder(resourceIri, "Delta", 3), anythingUser1)
                 .flatMap(_.assert200)
          _ <- TestApiClient
                 .postJsonLdDocument(uri"/v2/values", addTextWithOrder(resourceIri, "Alpha", 1), anythingUser1)
                 .flatMap(_.assert200)
          _ <- TestApiClient
                 .postJsonLdDocument(uri"/v2/values", addTextWithOrder(resourceIri, "Bravo", 2), anythingUser1)
                 .flatMap(_.assert200)

          // Read resource: values must be sorted by their stored order, not by creation order
          resIri      <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
          resource    <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
          valuesArray <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
          valueTexts   = valuesArray.value.collect { case obj: JsonLDObject =>
                         obj.getRequiredString(KA.ValueAsString).toOption
                       }.flatten
        } yield assertTrue(valueTexts == Seq("Echo", "Alpha", "Bravo", "Delta"))
      },
      test("POST /v2/values with negative knora-api:valueHasOrder returns 400") {
        val jsonLd =
          s"""{
             |  "@id" : "${AThing.iri}",
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : {
             |    "@type" : "knora-api:TextValue",
             |    "knora-api:valueAsString" : "should be rejected",
             |    "knora-api:valueHasOrder" : {
             |      "@type" : "xsd:integer",
             |      "@value" : -1
             |    }
             |  },
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
             |  }
             |}""".stripMargin
        TestApiClient.postJsonLd(uri"/v2/values", jsonLd, anythingUser1).flatMap(_.assert400).as(assertCompletes)
      },
      test("POST /v2/values with duplicate knora-api:valueHasOrder returns 400") {
        val createResourceJson =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasInteger" : {
             |    "@type" : "knora-api:IntValue",
             |    "knora-api:intValueAsInt" : 10,
             |    "knora-api:valueHasOrder" : {
             |      "@type" : "xsd:integer",
             |      "@value" : 999
             |    }
             |  },
             |  "knora-api:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
             |  "rdfs:label" : "duplicate order test resource",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
             |  }
             |}""".stripMargin

        for {
          createResponse <- TestApiClient
                              .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                              .flatMap(_.assert200)
          resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

          // Try to add a second value with the same order 999 — must be rejected
          duplicateJson =
            s"""{
               |  "@id" : "$resourceIri",
               |  "@type" : "anything:Thing",
               |  "anything:hasInteger" : {
               |    "@type" : "knora-api:IntValue",
               |    "knora-api:intValueAsInt" : 20,
               |    "knora-api:valueHasOrder" : {
               |      "@type" : "xsd:integer",
               |      "@value" : 999
               |    }
               |  },
               |  "@context" : {
               |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
               |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
               |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
               |  }
               |}""".stripMargin
          errorMessage <- TestApiClient.postJsonLd(uri"/v2/values", duplicateJson, anythingUser1).flatMap(_.assert400)
        } yield assertTrue(errorMessage.contains("already has knora-api:valueHasOrder 999"))
      },
      test("POST /v2/resources with collision in knora-api:valueHasOrder returns 400") {
        val jsonLd =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : [
             |    {
             |      "@type" : "knora-api:TextValue",
             |      "knora-api:valueAsString" : "First",
             |      "knora-api:valueHasOrder" : {
             |        "@type" : "xsd:integer",
             |        "@value" : 0
             |      }
             |    },
             |    {
             |      "@type" : "knora-api:TextValue",
             |      "knora-api:valueAsString" : "Second",
             |      "knora-api:valueHasOrder" : {
             |        "@type" : "xsd:integer",
             |        "@value" : 0
             |      }
             |    }
             |  ],
             |  "knora-api:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
             |  "rdfs:label" : "collision test",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
             |  }
             |}""".stripMargin
        TestApiClient.postJsonLd(uri"/v2/resources", jsonLd, anythingUser1).flatMap(_.assert400).as(assertCompletes)
      },
      test("POST /v2/resources with mixed explicit and array-position orders (no collision) returns 201") {
        val jsonLd =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : [
             |    {
             |      "@type" : "knora-api:TextValue",
             |      "knora-api:valueAsString" : "Delta",
             |      "knora-api:valueHasOrder" : {
             |        "@type" : "xsd:integer",
             |        "@value" : 3
             |      }
             |    },
             |    {
             |      "@type" : "knora-api:TextValue",
             |      "knora-api:valueAsString" : "Alpha"
             |    }
             |  ],
             |  "knora-api:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
             |  "rdfs:label" : "mixed order test",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
             |  }
             |}""".stripMargin
        TestApiClient
          .postJsonLdDocument(uri"/v2/resources", jsonLd, anythingUser1)
          .flatMap(_.assert200)
          .as(assertCompletes)
      },
      test("PUT /v2/values with knora-api:valueHasOrder in body is silently ignored: returns 200") {
        val resourceIri: IRI = AThing.iri
        for {
          createJson <-
            ZIO.succeed(
              s"""{
                 |  "@id" : "$resourceIri",
                 |  "@type" : "anything:Thing",
                 |  "anything:hasInteger" : {
                 |    "@type" : "knora-api:IntValue",
                 |    "knora-api:intValueAsInt" : 77
                 |  },
                 |  "@context" : {
                 |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
                 |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
                 |  }
                 |}""".stripMargin,
            )
          createResponse <-
            TestApiClient.postJsonLdDocument(uri"/v2/values", createJson, anythingUser1).flatMap(_.assert200)
          valueIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

          // PUT the value including valueHasOrder — must be silently ignored, returning 200
          putJson <-
            ZIO.succeed(
              s"""{
                 |  "@id" : "$resourceIri",
                 |  "@type" : "anything:Thing",
                 |  "anything:hasInteger" : {
                 |    "@id" : "$valueIri",
                 |    "@type" : "knora-api:IntValue",
                 |    "knora-api:intValueAsInt" : 78,
                 |    "knora-api:valueHasOrder" : {
                 |      "@type" : "xsd:integer",
                 |      "@value" : 99
                 |    }
                 |  },
                 |  "@context" : {
                 |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
                 |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
                 |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
                 |  }
                 |}""".stripMargin,
            )
          _ <- TestApiClient.putJsonLdDocument(uri"/v2/values", putJson, anythingUser1).flatMap(_.assert200)
        } yield assertCompletes
      },
      test("POST /v2/resources stores the explicit knora-api:valueHasOrder — values returned in supplied order") {
        val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

        val jsonLd =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : [
             |    {
             |      "@type" : "knora-api:TextValue",
             |      "knora-api:valueAsString" : "Bravo",
             |      "knora-api:valueHasOrder" : {
             |        "@type" : "xsd:integer",
             |        "@value" : 5
             |      }
             |    },
             |    {
             |      "@type" : "knora-api:TextValue",
             |      "knora-api:valueAsString" : "Delta",
             |      "knora-api:valueHasOrder" : {
             |        "@type" : "xsd:integer",
             |        "@value" : 2
             |      }
             |    }
             |  ],
             |  "knora-api:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
             |  "rdfs:label" : "explicit order storage test",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
             |  }
             |}""".stripMargin

        for {
          createResponse <- TestApiClient
                              .postJsonLdDocument(uri"/v2/resources", jsonLd, anythingUser1)
                              .flatMap(_.assert200)
          resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

          resIri      <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
          resource    <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
          valuesArray <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
          valueTexts   = valuesArray.value.collect { case obj: JsonLDObject =>
                         obj.getRequiredString(KA.ValueAsString).toOption
                       }.flatten

        } yield assertTrue(valueTexts == Seq("Delta", "Bravo"))
      },
      test("POST /v2/resources with explicit order 5 and one value with no explicit order returns 201") {
        // "First" has explicit order 5; "Second" has no explicit order (injected index 1).
        // Orders 5 and 1 do not collide, so this mixed case must succeed.
        val jsonLd =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : [
             |    {
             |      "@type" : "knora-api:TextValue",
             |      "knora-api:valueAsString" : "First",
             |      "knora-api:valueHasOrder" : {
             |        "@type" : "xsd:integer",
             |        "@value" : 5
             |      }
             |    },
             |    {
             |      "@type" : "knora-api:TextValue",
             |      "knora-api:valueAsString" : "Second"
             |    }
             |  ],
             |  "knora-api:attachedToProject" : { "@id" : "http://rdfh.ch/projects/0001" },
             |  "rdfs:label" : "mixed order no-collision test",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
             |  }
             |}""".stripMargin
        TestApiClient
          .postJsonLdDocument(uri"/v2/resources", jsonLd, anythingUser1)
          .flatMap(_.assert200)
          .as(assertCompletes)
      },
    ),
    suite("PUT /v2/values/order")(
      test("successfully reorder 3 values (reverse order)") {
        val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

        def createResourceJson =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : {
             |    "@type" : "knora-api:TextValue",
             |    "knora-api:valueAsString" : "First"
             |  },
             |  "knora-api:attachedToProject" : {
             |    "@id" : "http://rdfh.ch/projects/0001"
             |  },
             |  "rdfs:label" : "reorder test resource",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
             |  }
             |}""".stripMargin

        def addTextValueJson(resourceIri: String, text: String) =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : {
             |    "@type" : "knora-api:TextValue",
             |    "knora-api:valueAsString" : "$text"
             |  },
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin

        for {
          // Create resource with first text value
          createResponse <- TestApiClient
                              .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                              .flatMap(_.assert200)
          resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

          // Add second and third text values
          _ <- TestApiClient
                 .postJsonLdDocument(uri"/v2/values", addTextValueJson(resourceIri, "Second"), anythingUser1)
                 .flatMap(_.assert200)
          _ <- TestApiClient
                 .postJsonLdDocument(uri"/v2/values", addTextValueJson(resourceIri, "Third"), anythingUser1)
                 .flatMap(_.assert200)

          // Get the resource to read value IRIs
          resIri       <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
          resource     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
          valuesArray  <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
          valuesInOrder = valuesArray.value.collect { case obj: JsonLDObject => obj }
          valueIris     = valuesInOrder.flatMap(_.getRequiredString(JsonLDKeywords.ID).toOption)
          _            <- ZIO.when(valueIris.size != 3)(ZIO.fail(s"Expected 3 values, got ${valueIris.size}"))

          // Reverse the order
          reorderRequest = ReorderValuesRequest(
                             resourceIri = resourceIri,
                             propertyIri = propertyIri.toString,
                             orderedValueIris = valueIris.reverse.toList,
                           )
          reorderResponse <- TestApiClient
                               .putJson[ReorderValuesResponse, ReorderValuesRequest](
                                 uri"/v2/values/order",
                                 reorderRequest,
                                 anythingUser1,
                               )
                               .flatMap(_.assert200)

          // Verify the response
          _ <- ZIO.when(reorderResponse.valuesReordered != 3)(
                 ZIO.fail(s"Expected 3 values reordered, got ${reorderResponse.valuesReordered}"),
               )

          // Get the resource again and verify the new order
          resource2     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
          valuesArray2  <- ZIO.fromEither(resource2.body.getRequiredArray(propertyIri.toString))
          valuesInOrder2 = valuesArray2.value.collect { case obj: JsonLDObject => obj }
          valueTexts2    = valuesInOrder2.flatMap(_.getRequiredString(KA.ValueAsString).toOption)
        } yield assertTrue(
          valueTexts2 == Seq("Third", "Second", "First"),
        )
      },
      test("reject incomplete list (missing value)") {
        val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

        def createResourceJson =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : {
             |    "@type" : "knora-api:TextValue",
             |    "knora-api:valueAsString" : "Value A"
             |  },
             |  "knora-api:attachedToProject" : {
             |    "@id" : "http://rdfh.ch/projects/0001"
             |  },
             |  "rdfs:label" : "reorder incomplete list test",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
             |  }
             |}""".stripMargin

        def addTextValueJson(resourceIri: String, text: String) =
          s"""{
             |  "@id" : "$resourceIri",
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : {
             |    "@type" : "knora-api:TextValue",
             |    "knora-api:valueAsString" : "$text"
             |  },
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}""".stripMargin

        for {
          createResponse <- TestApiClient
                              .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                              .flatMap(_.assert200)
          resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))
          _           <- TestApiClient
                 .postJsonLdDocument(uri"/v2/values", addTextValueJson(resourceIri, "Value B"), anythingUser1)
                 .flatMap(_.assert200)

          // Get the value IRIs
          resIri       <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
          resource     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
          valuesArray  <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
          valuesInOrder = valuesArray.value.collect { case obj: JsonLDObject => obj }
          valueIris     = valuesInOrder.flatMap(_.getRequiredString(JsonLDKeywords.ID).toOption)

          // Send only the first value IRI (missing the second)
          reorderRequest = ReorderValuesRequest(
                             resourceIri = resourceIri,
                             propertyIri = propertyIri.toString,
                             orderedValueIris = valueIris.take(1).toList,
                           )
          response <- TestApiClient
                        .putJson[ReorderValuesResponse, ReorderValuesRequest](
                          uri"/v2/values/order",
                          reorderRequest,
                          anythingUser1,
                        )
        } yield assertTrue(response.code == StatusCode.BadRequest)
      },
      test("reject extra IRI (non-existent value)") {
        val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

        def createResourceJson =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : {
             |    "@type" : "knora-api:TextValue",
             |    "knora-api:valueAsString" : "Extra IRI test"
             |  },
             |  "knora-api:attachedToProject" : {
             |    "@id" : "http://rdfh.ch/projects/0001"
             |  },
             |  "rdfs:label" : "reject extra IRI test resource",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
             |  }
             |}""".stripMargin

        for {
          createResponse <- TestApiClient
                              .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                              .flatMap(_.assert200)
          resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

          // Get the value IRIs
          resIri       <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
          resource     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
          valuesArray  <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
          valuesInOrder = valuesArray.value.collect { case obj: JsonLDObject => obj }
          valueIris     = valuesInOrder.flatMap(_.getRequiredString(JsonLDKeywords.ID).toOption)

          // Add a fake extra IRI alongside the real one
          reorderRequest = ReorderValuesRequest(
                             resourceIri = resourceIri,
                             propertyIri = propertyIri.toString,
                             orderedValueIris = valueIris.toList :+ "http://rdfh.ch/0001/a-thing/values/nonexistent",
                           )
          response <- TestApiClient
                        .putJson[ReorderValuesResponse, ReorderValuesRequest](
                          uri"/v2/values/order",
                          reorderRequest,
                          anythingUser1,
                        )
        } yield assertTrue(response.code == StatusCode.BadRequest)
      },
      test("reject duplicate IRIs") {
        val reorderRequest = ReorderValuesRequest(
          resourceIri = AThing.iri,
          propertyIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText",
          orderedValueIris = List(
            "http://rdfh.ch/0001/a-thing/values/someValue",
            "http://rdfh.ch/0001/a-thing/values/someValue",
          ),
        )
        TestApiClient
          .putJson[ReorderValuesResponse, ReorderValuesRequest](
            uri"/v2/values/order",
            reorderRequest,
            anythingUser1,
          )
          .map(response => assertTrue(response.code == StatusCode.BadRequest))
      },
      test("reject empty list") {
        val reorderRequest = ReorderValuesRequest(
          resourceIri = AThing.iri,
          propertyIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText",
          orderedValueIris = List.empty,
        )
        TestApiClient
          .putJson[ReorderValuesResponse, ReorderValuesRequest](
            uri"/v2/values/order",
            reorderRequest,
            anythingUser1,
          )
          .map(response => assertTrue(response.code == StatusCode.BadRequest))
      },
      test("reject non-existent resource") {
        val reorderRequest = ReorderValuesRequest(
          resourceIri = "http://rdfh.ch/0001/nonexistent-resource",
          propertyIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText",
          orderedValueIris = List("http://rdfh.ch/0001/nonexistent-resource/values/someValue"),
        )
        TestApiClient
          .putJson[ReorderValuesResponse, ReorderValuesRequest](
            uri"/v2/values/order",
            reorderRequest,
            anythingUser1,
          )
          .map(response => assertTrue(response.code == StatusCode.NotFound))
      },
      test("reject reorder when user lacks modify permission") {
        val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

        def createResourceJson =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : {
             |    "@type" : "knora-api:TextValue",
             |    "knora-api:valueAsString" : "Permission test"
             |  },
             |  "knora-api:attachedToProject" : {
             |    "@id" : "http://rdfh.ch/projects/0001"
             |  },
             |  "rdfs:label" : "reorder permission test resource",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
             |  }
             |}""".stripMargin

        for {
          // Create resource as anythingUser1 (who has permission)
          createResponse <- TestApiClient
                              .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                              .flatMap(_.assert200)
          resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

          // Read the value IRIs
          resIri       <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
          resource     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
          valuesArray  <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
          valuesInOrder = valuesArray.value.collect { case obj: JsonLDObject => obj }
          valueIris     = valuesInOrder.flatMap(_.getRequiredString(JsonLDKeywords.ID).toOption)

          // Attempt reorder as incunabulaMemberUser (no modify permission on anything project resources)
          reorderRequest = ReorderValuesRequest(
                             resourceIri = resourceIri,
                             propertyIri = propertyIri.toString,
                             orderedValueIris = valueIris.toList,
                           )
          response <- TestApiClient
                        .putJson[ReorderValuesResponse, ReorderValuesRequest](
                          uri"/v2/values/order",
                          reorderRequest,
                          incunabulaMemberUser,
                        )
        } yield assertTrue(response.code == StatusCode.Forbidden)
      },
      test("reject reorder with wrong property IRI") {
        val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri
        val wrongPropertyIri      = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger"

        def createResourceJson =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : {
             |    "@type" : "knora-api:TextValue",
             |    "knora-api:valueAsString" : "Wrong property test"
             |  },
             |  "knora-api:attachedToProject" : {
             |    "@id" : "http://rdfh.ch/projects/0001"
             |  },
             |  "rdfs:label" : "reorder wrong property test resource",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
             |  }
             |}""".stripMargin

        for {
          createResponse <- TestApiClient
                              .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                              .flatMap(_.assert200)
          resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

          // Get the value IRIs (they belong to hasText, not hasInteger)
          resIri       <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
          resource     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
          valuesArray  <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
          valuesInOrder = valuesArray.value.collect { case obj: JsonLDObject => obj }
          valueIris     = valuesInOrder.flatMap(_.getRequiredString(JsonLDKeywords.ID).toOption)

          // Send the hasText value IRIs but claim they belong to hasInteger
          reorderRequest = ReorderValuesRequest(
                             resourceIri = resourceIri,
                             propertyIri = wrongPropertyIri,
                             orderedValueIris = valueIris.toList,
                           )
          response <- TestApiClient
                        .putJson[ReorderValuesResponse, ReorderValuesRequest](
                          uri"/v2/values/order",
                          reorderRequest,
                          anythingUser1,
                        )
        } yield assertTrue(response.code == StatusCode.BadRequest)
      },
      test("single value (no-op) succeeds") {
        val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText".toSmartIri

        def createResourceJson =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasText" : {
             |    "@type" : "knora-api:TextValue",
             |    "knora-api:valueAsString" : "Only value"
             |  },
             |  "knora-api:attachedToProject" : {
             |    "@id" : "http://rdfh.ch/projects/0001"
             |  },
             |  "rdfs:label" : "reorder single value test",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
             |  }
             |}""".stripMargin

        for {
          createResponse <- TestApiClient
                              .postJsonLdDocument(uri"/v2/resources", createResourceJson, anythingUser1)
                              .flatMap(_.assert200)
          resourceIri <- ZIO.fromEither(createResponse.body.getRequiredString(JsonLDKeywords.ID))

          // Get the single value IRI
          resIri       <- ZIO.attempt(ResourceIri.unsafeFrom(resourceIri))
          resource     <- TestResourcesApiClient.getResource(resIri, anythingUser1).flatMap(_.assert200)
          valuesArray  <- ZIO.fromEither(resource.body.getRequiredArray(propertyIri.toString))
          valuesInOrder = valuesArray.value.collect { case obj: JsonLDObject => obj }
          valueIris     = valuesInOrder.flatMap(_.getRequiredString(JsonLDKeywords.ID).toOption)
          _            <- ZIO.when(valueIris.size != 1)(ZIO.fail(s"Expected 1 value, got ${valueIris.size}"))

          // Reorder with the single value
          reorderRequest = ReorderValuesRequest(
                             resourceIri = resourceIri,
                             propertyIri = propertyIri.toString,
                             orderedValueIris = valueIris.toList,
                           )
          reorderResponse <- TestApiClient
                               .putJson[ReorderValuesResponse, ReorderValuesRequest](
                                 uri"/v2/values/order",
                                 reorderRequest,
                                 anythingUser1,
                               )
                               .flatMap(_.assert200)
        } yield assertTrue(reorderResponse.valuesReordered == 1)
      },
      test("reorders the values of a link value property") {
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          (target1, _)     <- createThingWithInteger(None)
          (target2, _)     <- createThingWithInteger(None)
          link1            <- createLinkValue(resourceIri, target1, "CR knora-admin:Creator|V knora-admin:KnownUser")
          link2            <- createLinkValue(resourceIri, target2, "CR knora-admin:Creator|V knora-admin:KnownUser")
          before           <- valueIrisOf(resourceIri, hasOtherThingValueProperty, anythingUser1)
          response         <-
            reorder(resourceIri, hasOtherThingValueProperty, before.reverse, anythingUser1).flatMap(_.assert200)
          after <- valueIrisOf(resourceIri, hasOtherThingValueProperty, anythingUser1)
        } yield assertTrue(
          before.toSet == Set(link1, link2),
          response.valuesReordered == 2,
          after == before.reverse,
        )
      },
      test("a link property, not its link value property, answers 400") {
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          (target, _)      <- createThingWithInteger(None)
          link             <- createLinkValue(resourceIri, target, "CR knora-admin:Creator|V knora-admin:KnownUser")
          _                <- reorder(resourceIri, s"$anythingV2#hasOtherThing", List(link), anythingUser1)
                 .flatMap(_.assert400)
        } yield assertCompletes
      },
      test("values with equal valueHasOrder read in the order of their IRIs") {
        for {
          (resourceIri, first) <- createThingWithInteger(None)
          others               <- ZIO.foreach(List(30, 4, 17))(addInteger(resourceIri, _, defaultIntPermissions))
          _                    <- ZIO.foreachDiscard(first :: others)(setOrder(_, Some(3)))
          read                 <- valueIrisOf(resourceIri, hasIntegerProperty, anythingUser1)
        } yield assertTrue(read == (first :: others).sorted)
      },
    ),
    suite("PUT /v2/values/order through the object-access gate")(
      test("permutes the visible values among their own slots; hidden values keep theirs") {
        for {
          fixture      <- reorderFixture
          hiddenBefore <- ZIO.foreach(fixture.hidden)(orderOf)
          visible      <- valueIrisOf(fixture.resource, hasIntegerProperty, anythingUser2)
          slotsBefore  <- ZIO.foreach(visible)(orderOf)
          requested     = visible.reverse
          response     <- reorder(fixture.resource, hasIntegerProperty, requested, anythingUser2).flatMap(_.assert200)
          hiddenAfter  <- ZIO.foreach(fixture.hidden)(orderOf)
          slotsAfter   <- ZIO.foreach(requested)(orderOf)
          asCaller     <- valueIrisOf(fixture.resource, hasIntegerProperty, anythingUser2)
          asCreator    <- valueIrisOf(fixture.resource, hasIntegerProperty, anythingUser1)
        } yield assertTrue(
          visible.size == 7,
          response.valuesReordered == 7,
          hiddenAfter == hiddenBefore,
          slotsAfter == slotsBefore.sorted,
          asCaller == requested,
          asCreator.filterNot(fixture.hidden.contains) == requested,
        )
      },
      test("answers the same 400 for a hidden value and a nonexistent value, naming no other hidden value") {
        for {
          fixture    <- reorderFixture
          visible    <- valueIrisOf(fixture.resource, hasIntegerProperty, anythingUser2)
          nonexistent = s"${fixture.resource}/values/AAAAAAAAAAAAAAAAAAAAAA"
          withHidden <- reorder(fixture.resource, hasIntegerProperty, visible :+ fixture.hidden.head, anythingUser2)
                          .flatMap(_.assert400)
          withMissing <- reorder(fixture.resource, hasIntegerProperty, visible :+ nonexistent, anythingUser2)
                           .flatMap(_.assert400)
        } yield assertTrue(
          withHidden.replace(fixture.hidden.head, "<value>") == withMissing.replace(nonexistent, "<value>"),
          fixture.hidden.tail.forall(iri => !withHidden.contains(iri)),
        )
      },
      test("gives a visible value without valueHasOrder a slot after the highest order and reads it where requested") {
        for {
          fixture  <- reorderFixture
          visible  <- valueIrisOf(fixture.resource, hasIntegerProperty, anythingUser2)
          unslotted = visible(2)
          _        <- setOrder(unslotted, None)
          all      <- valueIrisOf(fixture.resource, hasIntegerProperty, anythingUser1)
          highest  <- ZIO.foreach(all.filterNot(_ == unslotted))(orderOf).map(_.flatten.max)
          requested = visible.filterNot(_ == unslotted).reverse :+ unslotted
          _        <- reorder(fixture.resource, hasIntegerProperty, requested, anythingUser2).flatMap(_.assert200)
          slot     <- orderOf(unslotted)
          asCaller <- valueIrisOf(fixture.resource, hasIntegerProperty, anythingUser2)
        } yield assertTrue(slot.exists(_ > highest), asCaller == requested)
      },
      test("keeps duplicate slots, which read back in the order of their IRIs") {
        for {
          fixture   <- reorderFixture
          visible   <- valueIrisOf(fixture.resource, hasIntegerProperty, anythingUser2)
          shared    <- orderOf(visible.head)
          _         <- ZIO.foreachDiscard(visible.take(3))(setOrder(_, shared))
          before    <- ZIO.foreach(visible)(orderOf)
          _         <- reorder(fixture.resource, hasIntegerProperty, visible.reverse, anythingUser2).flatMap(_.assert200)
          after     <- ZIO.foreach(visible)(v => orderOf(v).map(v -> _))
          asCaller  <- valueIrisOf(fixture.resource, hasIntegerProperty, anythingUser2)
          readTwice <- valueIrisOf(fixture.resource, hasIntegerProperty, anythingUser2)
        } yield assertTrue(
          after.map(_._2).sorted == before.sorted,
          after.map(_._2).count(_ == shared) == 3,
          asCaller == after.sortBy((iri, order) => (order.getOrElse(0), iri)).map(_._1),
          readTwice == asCaller,
        )
      },
      test("a caller who sees no value of the property gets the 400 without loaded IRIs") {
        for {
          (resourceIri, first) <- createThingWithInteger(None)
          hidden               <- ZIO.foreach(List(64, 9))(addInteger(resourceIri, _, "CR knora-admin:Creator"))
          _                    <- removeIntValue("delete", resourceIri, first, anythingUser1).flatMap(_.assert200)
          msg                  <- reorder(resourceIri, hasIntegerProperty, List(hidden.head), anythingUser2).flatMap(_.assert400)
        } yield assertTrue(msg.contains("Expected 0 value(s)"), !msg.contains(hidden(1)), !msg.contains(first))
      },
      test("an unknown property answers 404, a link or hasStandoffLinkToValue property 400") {
        for {
          (resourceIri, value) <- createThingWithInteger(None)
          _                    <- reorder(resourceIri, s"$anythingV2#hasNothingLikeThis", List(value), anythingUser1)
                 .flatMap(_.assert404)
          _ <- reorder(resourceIri, s"$anythingV2#hasOtherThing", List(value), anythingUser1).flatMap(_.assert400)
          _ <- reorder(resourceIri, KA.HasStandoffLinkToValue, List(value), anythingUser1).flatMap(_.assert400)
        } yield assertCompletes
      },
      test("a hidden resource answers 403 see resource; an RV-only or no-Modify caller gets the level message") {
        for {
          (hiddenIri, hiddenValue) <- createThingWithInteger(Some("CR knora-admin:Creator"))
          hidden                   <- reorder(hiddenIri, hasIntegerProperty, List(hiddenValue), anythingUser2).flatMap(_.assert403)
          (rvIri, rvValue)         <- createThingWithInteger(Some("CR knora-admin:Creator|RV knora-admin:KnownUser"))
          rv                       <- reorder(rvIri, hasIntegerProperty, List(rvValue), normalUser).flatMap(_.assert403)
          (vIri, vValue)           <- createThingWithInteger(Some("CR knora-admin:Creator|V knora-admin:KnownUser"))
          viewOnly                 <- reorder(vIri, hasIntegerProperty, List(vValue), normalUser).flatMap(_.assert403)
        } yield assertTrue(
          hidden.contains(s"permission to see resource <$hiddenIri>"),
          rv.contains(s"the M permission on resource <$rvIri>"),
          viewOnly.contains(s"the M permission on resource <$vIri>"),
        )
      },
    ),
    suite("POST /v2/values/delete checks permissions before revealing value details (DEV-7723)")(
      test("a hidden resource answers the same 403 for every variant of the request") {
        val variants = List(
          deleteValueRequest(HiddenThing.iri, "anything:Thing", "anything:hasInteger", HiddenThing.intValueIri),
          deleteValueRequest(HiddenThing.iri, "anything:BlueThing", "anything:hasInteger", HiddenThing.intValueIri),
          deleteValueRequest(
            HiddenThing.iri,
            "anything:Thing",
            "anything:hasInteger",
            s"${HiddenThing.iri}/values/nope",
          ),
          deleteValueRequest(
            HiddenThing.iri,
            "anything:Thing",
            "anything:hasInteger",
            HiddenThing.intValueIri,
            "knora-api:TextValue",
          ),
        )
        def messages(user: User) =
          ZIO.foreach(variants)(body =>
            TestApiClient.postJsonLd(uri"/v2/values/delete", body, user).flatMap(_.assert403),
          )
        for {
          asMember <- messages(anythingUser1)
          asOther  <- messages(normalUser)
        } yield assertTrue(
          asMember.distinct.size == 1,
          asOther.distinct.size == 1,
          (asMember ++ asOther).forall(m => !m.contains("Thing") && !m.contains("IntValue") && !m.contains("TextValue")),
        )
      },
      test("an anonymous caller is refused with 401 before any lookup") {
        val missing = "http://rdfh.ch/0001/no-such-thing"
        val hidden  =
          deleteValueRequest(HiddenThing.iri, "anything:Thing", "anything:hasInteger", HiddenThing.intValueIri)
        val unknown = deleteValueRequest(missing, "anything:Thing", "anything:noSuchProperty", s"$missing/values/nope")
        for {
          msgs <- ZIO.foreach(List(hidden, unknown))(body =>
                    TestApiClient.postJsonLdDocument(uri"/v2/values/delete", body, None).flatMap(_.assert401),
                  )
        } yield assertTrue(msgs.forall(_.contains("No credentials provided.")))
      },
      test("a non-existent resource answers 404") {
        val missing = "http://rdfh.ch/0001/no-such-thing"
        val jsonLd  = deleteValueRequest(missing, "anything:Thing", "anything:hasInteger", s"$missing/values/nope")
        TestApiClient
          .postJsonLd(uri"/v2/values/delete", jsonLd, anythingUser1)
          .flatMap(_.assert404)
          .as(assertCompletes)
      },
      test("a value the caller cannot view answers the same 404 as a non-existent value") {
        val resourceIri           = "http://rdfh.ch/0001/a-thing-with-text-values"
        val hiddenValue           = s"$resourceIri/values/1"
        val noValue               = s"$resourceIri/values/nope"
        def delete(valueIri: IRI) =
          TestApiClient
            .postJsonLd(
              uri"/v2/values/delete",
              deleteValueRequest(resourceIri, "anything:Thing", "anything:hasText", valueIri, "knora-api:TextValue"),
              anythingUser2,
            )
            .flatMap(_.assert404)
        for {
          hidden  <- delete(hiddenValue)
          missing <- delete(noValue)
        } yield assertTrue(hidden.replace(hiddenValue, noValue) == missing)
      },
      test("a value the caller can view but not delete answers 403 before the class and type checks") {
        val resourceIri = "http://rdfh.ch/0001/iqW_PBiHRdyTFzik8tuSog"
        val valueIri    = s"$resourceIri/values/6IRVBjuDSUuT3nWLaIj8vg"
        val variants    = List(
          ("anything:Thing", "knora-api:LinkValue"),
          ("anything:BlueThing", "knora-api:LinkValue"),
          ("anything:Thing", "knora-api:IntValue"),
        ).map { case (cls, tpe) => deleteValueRequest(resourceIri, cls, "anything:hasOtherThingValue", valueIri, tpe) }
        for {
          msgs <- ZIO.foreach(variants)(body =>
                    TestApiClient.postJsonLd(uri"/v2/values/delete", body, anythingUser2).flatMap(_.assert403),
                  )
        } yield assertTrue(msgs.distinct.size == 1)
      },
      test("a caller with delete permission still gets 400 for a wrong class or value type") {
        val createResource =
          s"""{
             |  "@type" : "anything:Thing",
             |  "anything:hasInteger" : {
             |    "@type" : "knora-api:IntValue",
             |    "knora-api:intValueAsInt" : 7723
             |  },
             |  "knora-api:attachedToProject" : {
             |    "@id" : "http://rdfh.ch/projects/0001"
             |  },
             |  "rdfs:label" : "value deletion order test resource",
             |  "@context" : {
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#"
             |  }
             |}""".stripMargin
        val hasInteger                                                        = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger"
        def delete(resourceIri: IRI, valueIri: IRI, cls: String, tpe: String) =
          TestApiClient.postJsonLd(
            uri"/v2/values/delete",
            deleteValueRequest(resourceIri, cls, "anything:hasInteger", valueIri, tpe),
            anythingUser1,
          )
        for {
          created     <- TestApiClient.postJsonLdDocument(uri"/v2/resources", createResource, anythingUser1)
          resourceIri <- created.assert200.flatMap(doc => ZIO.fromEither(doc.body.getRequiredString(JsonLDKeywords.ID)))
          resource    <- TestResourcesApiClient
                        .getResource(ResourceIri.unsafeFrom(resourceIri), anythingUser1)
                        .flatMap(_.assert200)
          values   <- ZIO.fromEither(resource.body.getRequiredArray(hasInteger))
          valueIri <- ZIO
                        .fromOption(values.value.collectFirst { case obj: JsonLDObject => obj })
                        .orElseFail("no integer value")
                        .flatMap(obj => ZIO.fromEither(obj.getRequiredString(JsonLDKeywords.ID)))
          _ <- delete(resourceIri, valueIri, "anything:BlueThing", "knora-api:IntValue").flatMap(_.assert400)
          _ <- delete(resourceIri, valueIri, "anything:Thing", "knora-api:TextValue").flatMap(_.assert400)
          _ <- delete(resourceIri, valueIri, "anything:Thing", "knora-api:IntValue").flatMap(_.assert200)
        } yield assertCompletes
      },
    ),
    suite("PUT /v2/values checks view permission before revealing value details")(
      test("a hidden resource answers the same 403 for every variant of the request") {
        for {
          (resourceIri, valueIri) <- createThingWithInteger(Some("CR knora-admin:Creator"))
          variants                 = List(
                       updateValueRequest(resourceIri, "anything:Thing", "anything:hasInteger", valueIri),
                       updateValueRequest(resourceIri, "anything:BlueThing", "anything:hasInteger", valueIri),
                       updateValueRequest(
                         resourceIri,
                         "anything:Thing",
                         "anything:hasInteger",
                         s"$resourceIri/values/nope",
                       ),
                       updateValueRequest(
                         resourceIri,
                         "anything:Thing",
                         "anything:hasInteger",
                         valueIri,
                         "knora-api:TextValue",
                       ),
                       updateValueRequest(
                         resourceIri,
                         "anything:Thing",
                         "anything:hasInteger",
                         valueIri,
                         valueContent = Some(""""knora-api:hasPermissions" : "CR knora-admin:Creator""""),
                       ),
                     )
          messages =
            (user: User) =>
              ZIO.foreach(variants)(body => TestApiClient.putJsonLd(uri"/v2/values", body, user).flatMap(_.assert403))
          asMember <- messages(anythingUser2)
          asOther  <- messages(normalUser)
        } yield assertTrue(
          asMember.distinct.size == 1,
          asOther.distinct.size == 1,
          (asMember ++ asOther).forall(m => !m.contains("Thing") && !m.contains("IntValue") && !m.contains("TextValue")),
        )
      },
      test("an anonymous caller is refused with 401 before any lookup") {
        val missing = "http://rdfh.ch/0001/no-such-thing"
        val hidden  =
          updateValueRequest(HiddenThing.iri, "anything:Thing", "anything:hasInteger", HiddenThing.intValueIri)
        val unknown = updateValueRequest(missing, "anything:Thing", "anything:noSuchProperty", s"$missing/values/nope")
        for {
          msgs <- ZIO.foreach(List(hidden, unknown))(body =>
                    ZIO
                      .serviceWithZIO[TestApiClient](_.putJsonLdDocument(uri"/v2/values", body, None, identity))
                      .flatMap(_.assert401),
                  )
        } yield assertTrue(msgs.forall(_.contains("No credentials provided.")))
      },
      test("a value the caller cannot view answers the same 404 as a non-existent value") {
        val resourceIri           = "http://rdfh.ch/0001/a-thing-with-text-values"
        val hiddenValue           = s"$resourceIri/values/1"
        val noValue               = s"$resourceIri/values/nope"
        def update(valueIri: IRI) =
          TestApiClient
            .putJsonLd(
              uri"/v2/values",
              updateValueRequest(resourceIri, "anything:Thing", "anything:hasText", valueIri, "knora-api:TextValue"),
              anythingUser2,
            )
            .flatMap(_.assert404)
        for {
          hidden  <- update(hiddenValue)
          missing <- update(noValue)
        } yield assertTrue(hidden.replace(hiddenValue, noValue) == missing)
      },
      test("a caller with modify permission still gets 400 for a wrong class or value type") {
        def update(resourceIri: IRI, valueIri: IRI, cls: String, tpe: String) =
          TestApiClient.putJsonLd(
            uri"/v2/values",
            updateValueRequest(resourceIri, cls, "anything:hasInteger", valueIri, tpe),
            anythingUser1,
          )
        for {
          (resourceIri, valueIri) <- createThingWithInteger(None)
          _                       <- update(resourceIri, valueIri, "anything:BlueThing", "knora-api:IntValue").flatMap(_.assert400)
          _                       <- update(resourceIri, valueIri, "anything:Thing", "knora-api:TextValue").flatMap(_.assert400)
          _                       <- update(resourceIri, valueIri, "anything:Thing", "knora-api:IntValue").flatMap(_.assert200)
        } yield assertCompletes
      },
    ),
    suite("POST /v2/values/delete through the object-access gate")(
      test("a view-only caller gets the same 403 before the class and type checks") {
        for {
          (resourceIri, _) <- createThingWithInteger(Some("CR knora-admin:Creator|V knora-admin:KnownUser"))
          valueIri         <- createIntValue(resourceIri, "CR knora-admin:Creator|V knora-admin:KnownUser")
          msgs             <- ZIO.foreach(
                    List(
                      ("anything:Thing", "knora-api:IntValue"),
                      ("anything:BlueThing", "knora-api:IntValue"),
                      ("anything:Thing", "knora-api:TextValue"),
                    ),
                  ) { case (cls, tpe) =>
                    TestApiClient
                      .postJsonLd(
                        uri"/v2/values/delete",
                        deleteValueRequest(resourceIri, cls, "anything:hasInteger", valueIri, tpe),
                        normalUser,
                      )
                      .flatMap(_.assert403)
                  }
        } yield assertTrue(msgs.distinct.size == 1, msgs.head.contains(valueIri))
      },
      test("a caller with restricted view on the resource gets the level message") {
        for {
          (resourceIri, valueIri) <- createThingWithInteger(Some("CR knora-admin:Creator|RV knora-admin:KnownUser"))
          msg                     <- removeIntValue("delete", resourceIri, valueIri, normalUser).flatMap(_.assert403)
        } yield assertTrue(msg.contains(s"permission on resource <$resourceIri>"))
      },
      test("a caller with restricted view on the value gets the level message, not 404") {
        for {
          (resourceIri, _) <- createThingWithInteger(Some("CR knora-admin:Creator|V knora-admin:KnownUser"))
          valueIri         <- createIntValue(resourceIri, "CR knora-admin:Creator|RV knora-admin:KnownUser")
          msg              <- removeIntValue("delete", resourceIri, valueIri, normalUser).flatMap(_.assert403)
        } yield assertTrue(msg.contains(s"permission on value <$valueIri>"))
      },
      test("the creator deletes a value only the creator may delete") {
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          valueIri         <- createIntValue(resourceIri, "CR knora-admin:Creator|V knora-admin:ProjectMember")
          _                <- removeIntValue("delete", resourceIri, valueIri, anythingUser2).flatMap(_.assert403)
          _                <- removeIntValue("delete", resourceIri, valueIri, anythingUser1).flatMap(_.assert200)
        } yield assertCompletes
      },
      test("a ProjectAdmin deletes a value only its creator may delete") {
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          valueIri         <- createIntValue(resourceIri, "CR knora-admin:Creator")
          _                <- removeIntValue("delete", resourceIri, valueIri, anythingAdminUser).flatMap(_.assert200)
        } yield assertCompletes
      },
    ),
    suite("POST /v2/values/erase through the object-access gate")(
      test("a SystemAdmin erases a value") {
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          valueIri         <- createIntValue(resourceIri, "CR knora-admin:Creator")
          _                <- removeIntValue("erase", resourceIri, valueIri, rootUser).flatMap(_.assert200)
          resource         <- TestResourcesApiClient.getResource(ResourceIri.unsafeFrom(resourceIri), rootUser)
          body             <- resource.assert200
        } yield assertTrue(!body.toCompactString().contains(valueIri))
      },
      test("a resource outside the project its IRI's shortcode names answers 400 and erases nothing") {
        for {
          _        <- insertThingOutsideItsShortcodeProject
          msg      <- removeIntValue("erase", MisfiledThing.iri, MisfiledThing.intValueIri, rootUser).flatMap(_.assert400)
          resource <- TestResourcesApiClient.getResource(ResourceIri.unsafeFrom(MisfiledThing.iri), rootUser)
          body     <- resource.assert200
        } yield assertTrue(msg.contains(MisfiledThing.iri), body.toCompactString().contains(MisfiledThing.intValueIri))
      },
    ),
    suite("value delete and erase on deleted objects")(
      test("a soft-deleted value can be deleted again and erased") {
        for {
          (resourceIri, valueIri) <- createThingWithInteger(None)
          _                       <- removeIntValue("delete", resourceIri, valueIri, anythingUser1).flatMap(_.assert200)
          again                   <- removeIntValue("delete", resourceIri, valueIri, anythingUser1)
          erased                  <- removeIntValue("erase", resourceIri, valueIri, rootUser)
        } yield assertTrue(again.code == StatusCode.Ok, erased.code == StatusCode.Ok)
      },
      test("a value of a deleted resource can be deleted and erased") {
        for {
          (resourceIri, valueIri) <- createThingWithInteger(None)
          lastModified            <- getResourceLastModificationDate(resourceIri)
          _                       <- deleteThing(resourceIri, lastModified).flatMap(_.assert200)
          deleted                 <- removeIntValue("delete", resourceIri, valueIri, anythingUser1)
          erased                  <- removeIntValue("erase", resourceIri, valueIri, rootUser)
        } yield assertTrue(deleted.code == StatusCode.Ok, erased.code == StatusCode.Ok)
      },
    ),
    suite("PUT /v2/values through the object-access gate")(
      test("a Modify-only caller who submits different permissions gets 403") {
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          valueIri         <- createIntValue(resourceIri, "CR knora-admin:Creator|M knora-admin:ProjectMember")
          msg              <- putIntValue(resourceIri, valueIri, anythingUser2, permissionsOnly("CR knora-admin:ProjectMember"))
                   .flatMap(_.assert403)
        } yield assertTrue(msg.contains(s"permission on value <$valueIri>"))
      },
      test("a Modify-only caller who changes content and permissions together gets 403 and the value is unchanged") {
        val contentAndPermissions =
          """"knora-api:intValueAsInt" : 7730, "knora-api:hasPermissions" : "CR knora-admin:ProjectMember""""
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          valueIri         <- createIntValue(resourceIri, "CR knora-admin:Creator|M knora-admin:ProjectMember")
          _                <- putIntValue(resourceIri, valueIri, anythingUser2, Some(contentAndPermissions)).flatMap(_.assert403)
          body             <- resourceAs(resourceIri, anythingUser1)
        } yield assertTrue(body.contains(valueIri), !body.contains("7730"))
      },
      test("a caller with ChangeRights changes the permissions") {
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          valueIri         <- createIntValue(resourceIri, "CR knora-admin:ProjectMember")
          before           <- resourceAs(resourceIri, anythingUser2)
          _                <- putIntValue(resourceIri, valueIri, anythingUser2, permissionsOnly("CR knora-admin:Creator"))
                 .flatMap(_.assert200)
          after <- resourceAs(resourceIri, anythingUser2)
        } yield assertTrue(before.contains(valueIri), !after.contains(valueIri))
      },
      test("a Modify-only caller who resubmits the current permissions, written differently, updates the content") {
        val samePermissions =
          """"knora-api:intValueAsInt" : 7731, "knora-api:hasPermissions" : "M knora-admin:ProjectMember|CR knora-admin:Creator""""
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          valueIri         <- createIntValue(resourceIri, "CR knora-admin:Creator|M knora-admin:ProjectMember")
          _                <- putIntValue(resourceIri, valueIri, anythingUser2, Some(samePermissions)).flatMap(_.assert200)
          body             <- resourceAs(resourceIri, anythingUser1)
        } yield assertTrue(body.contains("7731"))
      },
      test("the creator updates a value only the creator may change") {
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          valueIri         <- createIntValue(resourceIri, "CR knora-admin:Creator|V knora-admin:ProjectMember")
          _                <- putIntValue(resourceIri, valueIri, anythingUser2).flatMap(_.assert403)
          _                <- putIntValue(resourceIri, valueIri, anythingUser1).flatMap(_.assert200)
          body             <- resourceAs(resourceIri, anythingUser1)
        } yield assertTrue(body.contains("7723"))
      },
      test("an RV-only caller gets 403 with the level message") {
        for {
          (resourceIri, _) <- createThingWithInteger(Some("CR knora-admin:Creator|V knora-admin:KnownUser"))
          valueIri         <- createIntValue(resourceIri, "CR knora-admin:Creator|RV knora-admin:KnownUser")
          msg              <- putIntValue(resourceIri, valueIri, normalUser).flatMap(_.assert403)
        } yield assertTrue(msg.contains(s"permission on value <$valueIri>"))
      },
      test("a caller without Modify who sends a cross-project link gets 403, not 400") {
        for {
          (resourceIri, _) <- createThingWithInteger(Some("CR knora-admin:Creator|V knora-admin:KnownUser"))
          linkIri          <- createLinkValue(resourceIri, AThing.iri, "CR knora-admin:Creator|V knora-admin:KnownUser")
          msg              <- putLinkValue(resourceIri, linkIri, "http://rdfh.ch/0803/c5058f3a", normalUser).flatMap(_.assert403)
        } yield assertTrue(msg.contains(s"permission on value <$linkIri>"))
      },
      test("a link update by a caller without Modify on the resource gets 403") {
        for {
          (resourceIri, _) <- createThingWithInteger(Some("CR knora-admin:Creator|V knora-admin:KnownUser"))
          linkIri          <- createLinkValue(resourceIri, AThing.iri, "CR knora-admin:Creator|M knora-admin:KnownUser")
          msg              <- putLinkValue(resourceIri, linkIri, TestDing.iri, normalUser).flatMap(_.assert403)
        } yield assertTrue(msg.contains(s"permission on resource <$resourceIri>"))
      },
      test("a link update to a target the resource already links to answers 400 for a permitted caller") {
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          linkIri          <- createLinkValue(resourceIri, AThing.iri, "CR knora-admin:Creator")
          _                <- createLinkValue(resourceIri, TestDing.iri, "CR knora-admin:Creator")
          msg              <- putLinkValue(resourceIri, linkIri, TestDing.iri, anythingUser1).flatMap(_.assert400)
        } yield assertTrue(msg.contains("already has a link"))
      },
    ),
    suite("POST /v2/values checks permissions before revealing details")(
      test("a hidden resource answers the same 403 for a valid body, a wrong class and an invalid value") {
        for {
          (resourceIri, _) <- createThingWithInteger(Some("CR knora-admin:Creator"))
          variants          = List(
                       createValueRequest(resourceIri, "anything:Thing", "anything:hasInteger", newInteger),
                       createValueRequest(resourceIri, "anything:BlueThing", "anything:hasInteger", newInteger),
                       createValueRequest(
                         resourceIri,
                         "anything:Thing",
                         "anything:hasOtherThingValue",
                         crossProjectLink,
                       ),
                     )
          messages =
            (user: User) => ZIO.foreach(variants)(body => postValue(body, user).flatMap(_.assert403))
          asMember <- messages(anythingUser2)
          asOther  <- messages(normalUser)
        } yield assertTrue(
          asMember.distinct.size == 1,
          asOther.distinct.size == 1,
          asMember.forall(_.contains(s"permission to see resource <$resourceIri>")),
          (asMember ++ asOther).forall(m => !m.contains("Thing") && !m.contains("IntValue")),
        )
      },
      test("an RV-only caller gets 403 with the Modify message") {
        for {
          (resourceIri, _) <- createThingWithInteger(Some("CR knora-admin:Creator|RV knora-admin:KnownUser"))
          msg              <-
            postValue(createValueRequest(resourceIri, "anything:Thing", "anything:hasInteger", newInteger), normalUser)
              .flatMap(_.assert403)
        } yield assertTrue(msg.contains(s"the M permission on resource <$resourceIri>"))
      },
      test("a caller without Modify who sends a cross-project link gets 403, not 400") {
        for {
          (resourceIri, _) <- createThingWithInteger(Some("CR knora-admin:Creator|V knora-admin:KnownUser"))
          msg              <-
            postValue(
              createValueRequest(resourceIri, "anything:Thing", "anything:hasOtherThingValue", crossProjectLink),
              normalUser,
            ).flatMap(_.assert403)
        } yield assertTrue(msg.contains(s"the M permission on resource <$resourceIri>"))
      },
      test("a permitted caller gets 400 for a cardinality violation, counting a value hidden from the caller") {
        def booleanValue(permissions: String) =
          s""""@type" : "knora-api:BooleanValue", "knora-api:booleanValueAsBoolean" : true, "knora-api:hasPermissions" : "$permissions""""
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          _                <- postValue(
                 createValueRequest(
                   resourceIri,
                   "anything:Thing",
                   "anything:hasBoolean",
                   booleanValue("CR knora-admin:Creator"),
                 ),
                 anythingUser1,
               ).flatMap(_.assert200)
          msg <- postValue(
                   createValueRequest(
                     resourceIri,
                     "anything:Thing",
                     "anything:hasBoolean",
                     booleanValue("CR knora-admin:ProjectMember"),
                   ),
                   anythingUser2,
                 ).flatMap(_.assert400)
        } yield assertTrue(msg.contains("cardinality"))
      },
      test("a permitted caller gets 400 for a link the resource already has, counting a link hidden from the caller") {
        for {
          (resourceIri, _) <- createThingWithInteger(None)
          _                <- createLinkValue(resourceIri, AThing.iri, "CR knora-admin:Creator")
          msg              <- postValue(
                   createValueRequest(resourceIri, "anything:Thing", "anything:hasOtherThingValue", linkTo(AThing.iri)),
                   anythingUser2,
                 ).flatMap(_.assert400)
        } yield assertTrue(msg.contains("already has a link"))
      },
    ),
    suite("value update on deleted objects")(
      test("a soft-deleted value answers 404") {
        for {
          (resourceIri, valueIri) <- createThingWithInteger(None)
          _                       <- removeIntValue("delete", resourceIri, valueIri, anythingUser1).flatMap(_.assert200)
          _                       <- putIntValue(resourceIri, valueIri, anythingUser1).flatMap(_.assert404)
        } yield assertCompletes
      },
      test("a value of a deleted resource answers 404") {
        for {
          (resourceIri, valueIri) <- createThingWithInteger(None)
          lastModified            <- getResourceLastModificationDate(resourceIri)
          _                       <- deleteThing(resourceIri, lastModified).flatMap(_.assert200)
          _                       <- putIntValue(resourceIri, valueIri, anythingUser1).flatMap(_.assert404)
        } yield assertCompletes
      },
    ),
  )

  /** A create request for a value of `property`; `value` is the content of the value's JSON-LD object. */
  private def createValueRequest(resourceIri: IRI, resourceClass: String, property: String, value: String) =
    s"""{
       |  "@id" : "$resourceIri",
       |  "@type" : "$resourceClass",
       |  "$property" : { $value },
       |  "@context" : {
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}""".stripMargin

  private val newInteger = """"@type" : "knora-api:IntValue", "knora-api:intValueAsInt" : 7730"""

  private def linkTo(target: IRI) =
    s""""@type" : "knora-api:LinkValue", "knora-api:linkValueHasTargetIri" : { "@id" : "$target" }"""

  /** A link to a resource of the incunabula project, which the value validator refuses for an anything resource. */
  private val crossProjectLink = linkTo("http://rdfh.ch/0803/c5058f3a")

  private def postValue(body: String, user: User) = TestApiClient.postJsonLd(uri"/v2/values", body, user)

  private def resourceAs(resourceIri: IRI, user: User) =
    TestResourcesApiClient
      .getResource(ResourceIri.unsafeFrom(resourceIri), user)
      .flatMap(_.assert200)
      .map(_.toCompactString())

  /** Puts an update of an integer value of a Thing; `content` replaces the default new integer. */
  private def putIntValue(resourceIri: IRI, valueIri: IRI, user: User, content: Option[String] = None) =
    TestApiClient.putJsonLd(
      uri"/v2/values",
      updateValueRequest(resourceIri, "anything:Thing", "anything:hasInteger", valueIri, valueContent = content),
      user,
    )

  private def permissionsOnly(permissions: String) = Some(s""""knora-api:hasPermissions" : "$permissions"""")

  /** Puts an update of a hasOtherThing link of a Thing to a new target. */
  private def putLinkValue(resourceIri: IRI, linkValueIri: IRI, target: IRI, user: User) =
    TestApiClient.putJsonLd(
      uri"/v2/values",
      updateValueRequest(
        resourceIri,
        "anything:Thing",
        "anything:hasOtherThingValue",
        linkValueIri,
        "knora-api:LinkValue",
        Some(s""""knora-api:linkValueHasTargetIri" : { "@id" : "$target" }"""),
      ),
      user,
    )

  /** Adds a hasOtherThing link with the given permissions to a Thing as anythingUser1; returns the link value's IRI. */
  private def createLinkValue(resourceIri: IRI, target: IRI, permissions: String) = {
    val body =
      s"""{
         |  "@id" : "$resourceIri",
         |  "@type" : "anything:Thing",
         |  "anything:hasOtherThingValue" : {
         |    "@type" : "knora-api:LinkValue",
         |    "knora-api:linkValueHasTargetIri" : { "@id" : "$target" },
         |    "knora-api:hasPermissions" : "$permissions"
         |  },
         |  "@context" : {
         |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
         |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
         |  }
         |}""".stripMargin
    TestApiClient
      .postJsonLdDocument(uri"/v2/values", body, anythingUser1)
      .flatMap(_.assert200)
      .flatMap(doc => ZIO.fromEither(doc.body.getRequiredString(JsonLDKeywords.ID)))
  }

  /** Adds an integer value with the given permissions to a Thing as anythingUser1; returns the value's IRI. */
  private def createIntValue(resourceIri: IRI, permissions: String) = {
    val body =
      s"""{
         |  "@id" : "$resourceIri",
         |  "@type" : "anything:Thing",
         |  "anything:hasInteger" : {
         |    "@type" : "knora-api:IntValue",
         |    "knora-api:intValueAsInt" : 2,
         |    "knora-api:hasPermissions" : "$permissions"
         |  },
         |  "@context" : {
         |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
         |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
         |  }
         |}""".stripMargin
    TestApiClient
      .postJsonLdDocument(uri"/v2/values", body, anythingUser1)
      .flatMap(_.assert200)
      .flatMap(doc => ZIO.fromEither(doc.body.getRequiredString(JsonLDKeywords.ID)))
  }

  /** A Thing of the anything project whose IRI names the incunabula project's shortcode. */
  private object MisfiledThing {
    val iri: IRI         = "http://rdfh.ch/0803/misfiled-thing-of-0001"
    val intValueIri: IRI = s"$iri/values/misfiled-int"
  }

  private val insertThingOutsideItsShortcodeProject =
    ZIO.serviceWithZIO[TriplestoreService](
      _.query(Update(s"""PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                        |PREFIX anything: <http://www.knora.org/ontology/0001/anything#>
                        |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
                        |PREFIX xsd: <http://www.w3.org/2001/XMLSchema#>
                        |INSERT DATA {
                        |  GRAPH <http://www.knora.org/data/0001/anything> {
                        |    <${MisfiledThing.iri}> a anything:Thing ;
                        |      rdfs:label "misfiled thing" ;
                        |      knora-base:attachedToProject <http://rdfh.ch/projects/0001> ;
                        |      knora-base:attachedToUser <${anythingUser1.id}> ;
                        |      knora-base:hasPermissions "CR knora-admin:Creator|V knora-admin:KnownUser" ;
                        |      knora-base:creationDate "2026-01-01T00:00:00Z"^^xsd:dateTime ;
                        |      knora-base:isDeleted false ;
                        |      anything:hasInteger <${MisfiledThing.intValueIri}> .
                        |    <${MisfiledThing.intValueIri}> a knora-base:IntValue ;
                        |      knora-base:valueHasInteger 1 ;
                        |      knora-base:valueHasString "1" ;
                        |      knora-base:valueHasOrder 0 ;
                        |      knora-base:valueHasUUID "nzqhRsCMSpWuZ7cJ3H0sHw" ;
                        |      knora-base:attachedToUser <${anythingUser1.id}> ;
                        |      knora-base:hasPermissions "CR knora-admin:Creator|V knora-admin:KnownUser" ;
                        |      knora-base:valueCreationDate "2026-01-01T00:00:00Z"^^xsd:dateTime ;
                        |      knora-base:isDeleted false .
                        |  }
                        |}""".stripMargin)),
    )

  /** Posts a delete or erase request for an integer value of a Thing. */
  private def removeIntValue(route: String, resourceIri: IRI, valueIri: IRI, user: User) =
    TestApiClient.postJsonLd(
      uri"/v2/values/$route",
      deleteValueRequest(resourceIri, "anything:Thing", "anything:hasInteger", valueIri),
      user,
    )

  private def deleteThing(resourceIri: IRI, lastModificationDate: Option[Instant]) =
    TestApiClient.postJsonLd(
      uri"/v2/resources/delete",
      s"""{
         |  "@id" : "$resourceIri",
         |  "@type" : "anything:Thing",
         |  ${lastModificationDate.fold("")(date =>
          s""""knora-api:lastModificationDate" : { "@type" : "xsd:dateTimeStamp", "@value" : "$date" },""",
        )}
         |  "@context" : {
         |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
         |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
         |    "xsd" : "http://www.w3.org/2001/XMLSchema#"
         |  }
         |}""".stripMargin,
      anythingUser1,
    )

  private val anythingV2                 = "http://0.0.0.0:3333/ontology/0001/anything/v2"
  private val hasIntegerProperty         = s"$anythingV2#hasInteger"
  private val hasOtherThingValueProperty = s"$anythingV2#hasOtherThingValue"
  private val defaultIntPermissions      = "CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser"

  private def reorder(resourceIri: IRI, property: IRI, values: Seq[IRI], user: User) =
    TestApiClient.putJson[ReorderValuesResponse, ReorderValuesRequest](
      uri"/v2/values/order",
      ReorderValuesRequest(resourceIri, property, values.toList),
      user,
    )

  /** The IRIs of the resource's values of `property` (complex schema), in the order a read returns them. */
  private def valueIrisOf(resourceIri: IRI, property: IRI, user: User) =
    for {
      resource <- TestResourcesApiClient.getResource(ResourceIri.unsafeFrom(resourceIri), user).flatMap(_.assert200)
      values    = resource.body.getArray(property).fold(List.empty[JsonLDValue])(_.value.toList)
      iris     <- ZIO.foreach(values.collect { case obj: JsonLDObject => obj })(obj =>
                ZIO.fromEither(obj.getRequiredString(JsonLDKeywords.ID)),
              )
    } yield iris

  /** Adds an integer value with the given permissions to a Thing as anythingUser1; returns the value's IRI. */
  private def addInteger(resourceIri: IRI, int: Int, permissions: String) =
    TestApiClient
      .postJsonLdDocument(
        uri"/v2/values",
        createValueRequest(
          resourceIri,
          "anything:Thing",
          "anything:hasInteger",
          s""""@type" : "knora-api:IntValue", "knora-api:intValueAsInt" : $int, "knora-api:hasPermissions" : "$permissions"""",
        ),
        anythingUser1,
      )
      .flatMap(_.assert200)
      .flatMap(doc => ZIO.fromEither(doc.body.getRequiredString(JsonLDKeywords.ID)))

  /** Sets or removes a value's knora-base:valueHasOrder directly in the store. */
  private def setOrder(valueIri: IRI, order: Option[Int]) =
    ZIO.serviceWithZIO[TriplestoreService](
      _.query(
        Update(
          s"""PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |DELETE { GRAPH <http://www.knora.org/data/0001/anything> { <$valueIri> knora-base:valueHasOrder ?old } }
             |INSERT { GRAPH <http://www.knora.org/data/0001/anything> { ${order.fold("")(o =>
              s"<$valueIri> knora-base:valueHasOrder $o",
            )} } }
             |WHERE { OPTIONAL { GRAPH <http://www.knora.org/data/0001/anything> { <$valueIri> knora-base:valueHasOrder ?old } } }""".stripMargin,
        ),
      ),
    )

  /** The fixture of a gated reorder: a Thing and those of its integer values that anythingUser2 cannot see. */
  private final case class ReorderFixture(resource: IRI, hidden: List[IRI])

  /** A Thing with ten integer values in non-alphabetical order, three of them hidden from anythingUser2. */
  private val reorderFixture =
    for {
      (resource, _) <- createThingWithInteger(None)
      hiddenFrom2    = "CR knora-admin:Creator"
      added         <- ZIO.foreach(
                 List(
                   42 -> false,
                   93 -> true,
                   7  -> false,
                   15 -> false,
                   28 -> true,
                   61 -> false,
                   84 -> false,
                   3  -> true,
                   50 -> false,
                 ),
               ) { case (int, hidden) =>
                 addInteger(resource, int, if (hidden) hiddenFrom2 else defaultIntPermissions).map(_ -> hidden)
               }
    } yield ReorderFixture(resource, added.collect { case (iri, true) => iri })

  /** A value's knora-base:valueHasOrder as stored. */
  private def orderOf(valueIri: IRI) =
    ZIO
      .serviceWithZIO[TriplestoreService](
        _.query(Select(s"""PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                          |SELECT ?order WHERE { <$valueIri> knora-base:valueHasOrder ?order }""".stripMargin)),
      )
      .map(_.getFirstRow.flatMap(_.rowMap.get("order")).map(_.toInt))
}
