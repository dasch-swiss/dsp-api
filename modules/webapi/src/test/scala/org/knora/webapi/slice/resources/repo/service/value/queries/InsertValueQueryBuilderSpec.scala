/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo.service.value.queries

import org.apache.jena.sparql.modify.request.UpdateDataInsert
import org.apache.jena.sparql.modify.request.UpdateModify
import org.apache.jena.sparql.modify.request.UpdateVisitorBase
import org.apache.jena.update.UpdateFactory
import org.apache.jena.update.UpdateRequest
import org.junit.runner.RunWith
import zio.*
import zio.test.*
import zio.test.Assertion.*

import java.time.Instant
import java.util.UUID
import scala.jdk.CollectionConverters.*

import dsp.errors.NotFoundException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.GoldenTest
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.util.CalendarNameGregorian
import org.knora.webapi.messages.util.DatePrecisionDay
import org.knora.webapi.messages.v2.responder.standoffmessages.MappingXMLtoStandoff
import org.knora.webapi.messages.v2.responder.standoffmessages.StandoffDataTypeClasses
import org.knora.webapi.messages.v2.responder.standoffmessages.StandoffTagIntegerAttributeV2
import org.knora.webapi.messages.v2.responder.standoffmessages.StandoffTagIriAttributeV2
import org.knora.webapi.messages.v2.responder.standoffmessages.StandoffTagTimeAttributeV2
import org.knora.webapi.messages.v2.responder.standoffmessages.StandoffTagV2
import org.knora.webapi.messages.v2.responder.standoffmessages.XMLTag
import org.knora.webapi.messages.v2.responder.standoffmessages.XMLTagToStandoffClass
import org.knora.webapi.messages.v2.responder.valuemessages.*
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.resources.IiifImageRequestUrl
import org.knora.webapi.slice.resources.repo.model.SparqlTemplateLinkUpdate

object InsertValueQueryBuilderTestSupport {
  implicit val sf: StringFormatter = StringFormatter.getInitializedTestInstance

  object TestDataFactory {
    val testDataGraph   = InternalIri("http://0.0.0.0:3333/data/0001/thing")
    val testResourceIri = InternalIri("http://0.0.0.0:3333/0001/thing/resource")
    val testPropertyIri = SmartIri("http://www.knora.org/ontology/0001/anything#hasText")
    val testValueIri    = InternalIri("http://rdfh.ch/0001/thing/values/value")
    val testValueUUID   = UUID.fromString("12345678-90ab-cdef-1234-567890abcdef")
    val testUserIri     = InternalIri("http://0.0.0.0:3333/users/9XBCrDV3SRa7kS1WwynB4Q")
    val testPermissions =
      "CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser"
    val testCreationDate = Instant.parse("2023-08-01T10:30:00Z")

    def createBuilderQuery(
      value: ValueContentV2,
      linkUpdates: Seq[SparqlTemplateLinkUpdate] = Seq.empty,
      newUuidOrCurrentIri: Either[UUID, InternalIri] = Left(testValueUUID),
      valueHasOrder: Option[Int] = None,
    ): String =
      InsertValueQueryBuilder
        .createValueQuery(
          dataNamedGraph = testDataGraph,
          resourceIri = testResourceIri,
          propertyIri = testPropertyIri,
          newValueIri = testValueIri,
          newUuidOrCurrentIri = newUuidOrCurrentIri,
          valueInitial = value,
          linkUpdates = linkUpdates,
          valueCreator = testUserIri,
          valuePermissions = testPermissions,
          creationDate = testCreationDate,
          valueHasOrder = valueHasOrder,
        )
        .sparql

    def createTextValue(withComment: Boolean = false, withLanguage: Boolean = false): TextValueContentV2 =
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("Test text value"),
        textValueType = TextValueType.UnformattedText,
        valueHasLanguage = Option.when(withLanguage)("en"),
        standoff = Vector.empty,
        mappingIri = None,
        comment = Option.when(withComment)("Test comment"),
      )

    def createTextValueWithUndefinedType: TextValueContentV2 =
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("Test text value"),
        textValueType = TextValueType.UndefinedTextType,
        valueHasLanguage = None,
        standoff = Vector.empty,
        mappingIri = None,
        comment = None,
      )

    def createIntegerValue(withComment: Boolean = false): IntegerValueContentV2 =
      IntegerValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasInteger = 42,
        comment = Option.when(withComment)("Test integer comment"),
      )

    def createDecimalValue(withComment: Boolean = false): DecimalValueContentV2 =
      DecimalValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasDecimal = BigDecimal("3.14159"),
        comment = Option.when(withComment)("Test decimal comment"),
      )

    def createDecimalValueScientific: DecimalValueContentV2 =
      DecimalValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasDecimal = BigDecimal("1E2"),
        comment = None,
      )

    def createBooleanValue(withComment: Boolean = false): BooleanValueContentV2 =
      BooleanValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasBoolean = true,
        comment = Option.when(withComment)("Test boolean comment"),
      )

    def createUriValue(withComment: Boolean = false): UriValueContentV2 =
      UriValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasUri = "https://example.com/test",
        comment = Option.when(withComment)("Test URI comment"),
      )

    def createDateValue(withComment: Boolean = false): DateValueContentV2 =
      DateValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasStartJDN = 2460189,
        valueHasEndJDN = 2460189,
        valueHasStartPrecision = DatePrecisionDay,
        valueHasEndPrecision = DatePrecisionDay,
        valueHasCalendar = CalendarNameGregorian,
        comment = Option.when(withComment)("Test date comment"),
      )

    def createColorValue(withComment: Boolean = false): ColorValueContentV2 =
      ColorValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasColor = "#FF0000",
        comment = Option.when(withComment)("Test color comment"),
      )

    def createGeomValue(withComment: Boolean = false): GeomValueContentV2 =
      GeomValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasGeometry =
          """|
             |{"type":"rectangle","lineColor":"#FF0000","lineWidth":2,"points":[{"x":0.08098591549295775,"y":0.16741071428571427},{"x":0.7394366197183099,"y":0.7299107142857143}],"original_index":0}
             |""".stripMargin,
        comment = Option.when(withComment)("Test geometry comment"),
      )

    def createIntervalValue(withComment: Boolean = false): IntervalValueContentV2 =
      IntervalValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasIntervalStart = BigDecimal("0.0"),
        valueHasIntervalEnd = BigDecimal("100.0"),
        comment = Option.when(withComment)("Test interval comment"),
      )

    def createTimeValue(withComment: Boolean = false): TimeValueContentV2 =
      TimeValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasTimeStamp = Instant.parse("2023-08-01T14:30:00Z"),
        comment = Option.when(withComment)("Test time comment"),
      )

    def createGeonameValue(withComment: Boolean = false): GeonameValueContentV2 =
      GeonameValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasGeonameCode = "2661604",
        comment = Option.when(withComment)("Test geoname comment"),
      )

    def createHierarchicalListValue(withComment: Boolean = false): HierarchicalListValueContentV2 =
      HierarchicalListValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasListNode = "http://rdfh.ch/lists/0001/treeList03",
        listNodeLabel = Some("Test List Node"),
        comment = Option.when(withComment)("Test list comment"),
      )

    def createTextValueWithStandoff(withComment: Boolean = false): TextValueContentV2 = {
      val standoffTags = Vector(
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffBoldTag),
          startPosition = 0,
          endPosition = 4,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 0,
        ),
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffParagraphTag),
          startPosition = 0,
          endPosition = 23,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 1,
        ),
      )

      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("Bold text with standoff"),
        textValueType = TextValueType.FormattedText,
        valueHasLanguage = None,
        standoff = standoffTags,
        mappingIri = Some(StandoffMappingIri.StandardMapping),
        comment = Option.when(withComment)("Test standoff comment"),
      )
    }

    def createTextValueWithCustomMapping(withComment: Boolean = false): TextValueContentV2 = {
      val standoffTags = Vector(
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffBoldTag),
          startPosition = 0,
          endPosition = 4,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 0,
        ),
      )

      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("Custom-mapped text"),
        textValueType = TextValueType.CustomFormattedText(InternalIri(OntologyConstants.KnoraBase.TEIMapping)),
        valueHasLanguage = None,
        standoff = standoffTags,
        mappingIri = Some(StandoffMappingIri.TEIMapping),
        comment = Option.when(withComment)("Test custom mapping comment"),
      )
    }

    def createTextValueWithStandoffLink(withComment: Boolean = false): TextValueContentV2 = {
      val standoffTags = Vector(
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.KnoraBase.StandoffLinkTag),
          dataType = Some(StandoffDataTypeClasses.StandoffLinkTag),
          startPosition = 0,
          endPosition = 4,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 0,
          attributes = Vector(
            StandoffTagIriAttributeV2(
              standoffPropertyIri = sf.toSmartIri(OntologyConstants.KnoraBase.StandoffTagHasLink),
              value = "http://0.0.0.0:3333/0001/thing/linkedResource",
            ),
          ),
        ),
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffParagraphTag),
          startPosition = 0,
          endPosition = 28,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 1,
        ),
      )

      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("Link text with standoff link"),
        textValueType = TextValueType.FormattedText,
        valueHasLanguage = None,
        standoff = standoffTags,
        mappingIri = Some(StandoffMappingIri.StandardMapping),
        comment = Option.when(withComment)("Test standoff link comment"),
      )
    }

    // A hermetic mapping covering exactly the root and bold tags used by createTextValueWithStoredXml.
    private def xmlTag(name: String, standoffClassIri: String) =
      XMLTag(name, XMLTagToStandoffClass(standoffClassIri, dataType = None), separatorRequired = false)

    private val storedXmlMapping: MappingXMLtoStandoff =
      MappingXMLtoStandoff(
        namespace = Map(
          "noNamespace" -> Map(
            "text"   -> Map("noClass" -> xmlTag("text", OntologyConstants.Standoff.StandoffRootTag)),
            "strong" -> Map("noClass" -> xmlTag("strong", OntologyConstants.Standoff.StandoffBoldTag)),
          ),
        ),
        defaultXSLTransformation = None,
      )

    def createTextValueWithStoredXml: TextValueContentV2 =
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("zeta 42 omega"),
        textValueType = TextValueType.FormattedText,
        valueHasLanguage = None,
        standoff = Vector(
          StandoffTagV2(
            standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffRootTag),
            startPosition = 0,
            endPosition = 13,
            uuid = testValueUUID,
            originalXMLID = None,
            startIndex = 0,
          ),
          StandoffTagV2(
            standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffBoldTag),
            startPosition = 5,
            endPosition = 7,
            uuid = testValueUUID,
            originalXMLID = None,
            startIndex = 1,
            startParentIndex = Some(0),
          ),
        ),
        mappingIri = Some(StandoffMappingIri.StandardMapping),
        mapping = Some(storedXmlMapping),
        comment = None,
      )

    def createSparqlTemplateLinkUpdate(
      newReferenceCount: Int = 1,
    ): SparqlTemplateLinkUpdate =
      SparqlTemplateLinkUpdate(
        linkPropertyIri = sf.toSmartIri("http://www.knora.org/ontology/0001/anything#hasOtherThing"),
        directLinkExists = false,
        insertDirectLink = true,
        deleteDirectLink = false,
        linkValueExists = false,
        linkTargetExists = true,
        newLinkValueIri = ValueIri.unsafeFrom("http://rdfh.ch/0001/thing/values/linkValue"),
        linkTargetIri = "http://0.0.0.0:3333/0001/thing/linkedResource",
        currentReferenceCount = 0,
        newReferenceCount = newReferenceCount,
        newLinkValueCreator = testUserIri.value,
        newLinkValuePermissions = testPermissions,
      )

    def createTextValueWithVirtualHierarchyStandoff(withComment: Boolean = false): TextValueContentV2 = {
      val standoffTags = Vector(
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffBoldTag),
          startPosition = 8,
          endPosition = 14,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 0,
          endIndex = Some(2),
        ),
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffItalicTag),
          startPosition = 15,
          endPosition = 21,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 1,
          endIndex = Some(3),
        ),
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffParagraphTag),
          startPosition = 0,
          endPosition = 26,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 4,
        ),
      )
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("Complex nested italic bold"),
        textValueType = TextValueType.FormattedText,
        valueHasLanguage = None,
        standoff = standoffTags,
        mappingIri = Some(StandoffMappingIri.StandardMapping),
        comment = Option.when(withComment)("Virtual hierarchy standoff comment"),
      )
    }

    def createTextValueWithHierarchicalStandoff(withComment: Boolean = false): TextValueContentV2 = {
      val standoffTags = Vector(
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffParagraphTag),
          startPosition = 0,
          endPosition = 35,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 0,
        ),
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffBoldTag),
          startPosition = 5,
          endPosition = 15,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 1,
          startParentIndex = Some(0),
        ),
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffItalicTag),
          startPosition = 20,
          endPosition = 30,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 2,
          startParentIndex = Some(0),
          endParentIndex = Some(0),
        ),
      )
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("Text bold text and italic text end"),
        textValueType = TextValueType.FormattedText,
        valueHasLanguage = None,
        standoff = standoffTags,
        mappingIri = Some(StandoffMappingIri.StandardMapping),
        comment = Option.when(withComment)("Hierarchical standoff comment"),
      )
    }

    def createTextValueWithXMLIDStandoff(withComment: Boolean = false): TextValueContentV2 = {
      val standoffTags = Vector(
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffBoldTag),
          startPosition = 0,
          endPosition = 4,
          uuid = testValueUUID,
          originalXMLID = Some("bold-tag-1"),
          startIndex = 0,
        ),
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffItalicTag),
          startPosition = 10,
          endPosition = 16,
          uuid = testValueUUID,
          originalXMLID = Some("italic-tag-2"),
          startIndex = 1,
        ),
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffParagraphTag),
          startPosition = 0,
          endPosition = 21,
          uuid = testValueUUID,
          originalXMLID = Some("paragraph-1"),
          startIndex = 2,
        ),
      )
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("Bold text italic text"),
        textValueType = TextValueType.FormattedText,
        valueHasLanguage = None,
        standoff = standoffTags,
        mappingIri = Some(StandoffMappingIri.StandardMapping),
        comment = Option.when(withComment)("XML ID standoff comment"),
      )
    }

    def createTextValueWithStandoffInteger(withComment: Boolean = false): TextValueContentV2 = {
      val standoffTags = Vector(
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.KnoraBase.StandoffIntegerTag),
          dataType = Some(StandoffDataTypeClasses.StandoffIntegerTag),
          startPosition = 0,
          endPosition = 2,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 0,
          attributes = Vector(
            StandoffTagIntegerAttributeV2(
              standoffPropertyIri = sf.toSmartIri(OntologyConstants.KnoraBase.ValueHasInteger),
              value = 42,
            ),
          ),
        ),
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffParagraphTag),
          startPosition = 0,
          endPosition = 22,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 1,
        ),
      )
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("42 is the answer here"),
        textValueType = TextValueType.FormattedText,
        valueHasLanguage = None,
        standoff = standoffTags,
        mappingIri = Some(StandoffMappingIri.StandardMapping),
        comment = Option.when(withComment)("Standoff integer attribute comment"),
      )
    }

    def createTextValueWithStandoffTime(withComment: Boolean = false): TextValueContentV2 = {
      val standoffTags = Vector(
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.KnoraBase.StandoffTimeTag),
          dataType = Some(StandoffDataTypeClasses.StandoffTimeTag),
          startPosition = 0,
          endPosition = 10,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 0,
          attributes = Vector(
            StandoffTagTimeAttributeV2(
              standoffPropertyIri = sf.toSmartIri(OntologyConstants.KnoraBase.ValueHasTimeStamp),
              value = Instant.parse("2023-08-01T14:30:00Z"),
            ),
          ),
        ),
        StandoffTagV2(
          standoffTagClassIri = sf.toSmartIri(OntologyConstants.Standoff.StandoffParagraphTag),
          startPosition = 0,
          endPosition = 24,
          uuid = testValueUUID,
          originalXMLID = None,
          startIndex = 1,
        ),
      )
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("2023-08-01 is the date"),
        textValueType = TextValueType.FormattedText,
        valueHasLanguage = None,
        standoff = standoffTags,
        mappingIri = Some(StandoffMappingIri.StandardMapping),
        comment = Option.when(withComment)("Standoff time attribute comment"),
      )
    }

    // Edge case test data factories
    def createTextValueWithEmptyString(): TextValueContentV2 =
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some(""),
        textValueType = TextValueType.UnformattedText,
        valueHasLanguage = None,
        standoff = Vector.empty,
        mappingIri = None,
        comment = None,
      )

    def createTextValueWithUnicode(): TextValueContentV2 =
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("Zürich 🇨🇭 Test with émojis and àccénts"),
        textValueType = TextValueType.UnformattedText,
        valueHasLanguage = Some("de"),
        standoff = Vector.empty,
        mappingIri = None,
        comment = Some("Unicode test comment with 中文"),
      )

    def createTextValueWithVeryLongString(): TextValueContentV2 =
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("A" * 10000),
        textValueType = TextValueType.UnformattedText,
        valueHasLanguage = None,
        standoff = Vector.empty,
        mappingIri = None,
        comment = None,
      )

    def createIntegerValueWithMaxValue(): IntegerValueContentV2 =
      IntegerValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasInteger = Int.MaxValue,
        comment = None,
      )

    def createIntegerValueWithMinValue(): IntegerValueContentV2 =
      IntegerValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasInteger = Int.MinValue,
        comment = None,
      )

    def createDecimalValueWithZero(): DecimalValueContentV2 =
      DecimalValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasDecimal = BigDecimal("0.0"),
        comment = None,
      )

    def createDecimalValueWithVeryPrecise(): DecimalValueContentV2 =
      DecimalValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasDecimal = BigDecimal("3.141592653589793238462643383279502884197169399375105820974944592307816406286"),
        comment = None,
      )

    def createUriValueWithSpecialChars(): UriValueContentV2 =
      UriValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasUri = "https://example.com/path?query=test&param=value#fragment",
        comment = None,
      )

    def createColorValueWithTransparent(): ColorValueContentV2 =
      ColorValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasColor = "#00000000",
        comment = None,
      )

    def createIntervalValueWithZeroRange(): IntervalValueContentV2 =
      IntervalValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasIntervalStart = BigDecimal("50.0"),
        valueHasIntervalEnd = BigDecimal("50.0"),
        comment = None,
      )

    // Security test data factories - SPARQL injection attempts
    def createTextValueWithSparqlInjection(): TextValueContentV2 =
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some(
          """'; DELETE DATA { ?s ?p ?o } ; INSERT DATA { <http://malicious.com/resource> <http://malicious.com/property> "injected" } ; SELECT * WHERE { ?s ?p ?o } #""",
        ),
        textValueType = TextValueType.UnformattedText,
        valueHasLanguage = None,
        standoff = Vector.empty,
        mappingIri = None,
        comment = None,
      )

    def createTextValueWithQuotesAndNewlines(): TextValueContentV2 =
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("""Text with "quotes" and 'apostrophes' and
        newlines and \n escaped chars"""),
        textValueType = TextValueType.UnformattedText,
        valueHasLanguage = None,
        standoff = Vector.empty,
        mappingIri = None,
        comment = None,
      )

    def createTextValueWithControlChars(): TextValueContentV2 =
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("Text with\ttabs\rand\ncarriage\u0000returns\u001fand control chars"),
        textValueType = TextValueType.UnformattedText,
        valueHasLanguage = None,
        standoff = Vector.empty,
        mappingIri = None,
        comment = None,
      )

    def createUriValueWithSparqlKeywords(): UriValueContentV2 =
      UriValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasUri = "http://example.com/SELECT?WHERE=FILTER&INSERT=DELETE",
        comment = None,
      )

    def createTextValueWithCommentInjection(): TextValueContentV2 =
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some("Normal text"),
        textValueType = TextValueType.UnformattedText,
        valueHasLanguage = None,
        standoff = Vector.empty,
        mappingIri = None,
        comment = Some("""'; DROP ALL; INSERT MALICIOUS DATA { <evil> <prop> "value" } ; #"""),
      )

    def createGeonameValueWithMaliciousCode(): GeonameValueContentV2 =
      GeonameValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasGeonameCode = """2661604'; DELETE WHERE { ?s ?p ?o } ; INSERT DATA { <hack> <prop> "bad" } #""",
        comment = None,
      )

    def createUriValueWithDataUri(): UriValueContentV2 =
      UriValueContentV2(
        ontologySchema = ApiV2Complex,
        valueHasUri = "data:text/plain;base64,U0VMRUNUICoKV0hFUkUgeyA/cyA/cCA/byB9", // "SELECT * WHERE { ?s ?p ?o }"
        comment = None,
      )

    def createStillImageExternalFileValue(): StillImageExternalFileValueContentV2 =
      StillImageExternalFileValueContentV2(
        ontologySchema = ApiV2Complex,
        fileValue = FileValueV2(
          internalFilename = "internalFilename.jpg",
          internalMimeType = "image/jpeg",
          originalFilename = Some("original.jpg"),
          originalMimeType = Some("image/jpeg"),
        ),
        externalUrl = IiifImageRequestUrl
          .from("https://iiif.example.com/prefix/identifier/full/max/0/default.jpg")
          .fold(e => throw new IllegalArgumentException(e), identity),
        comment = None,
      )
  }

  def replaceUuidPatterns(sparqlQuery: String): String = {
    val uuidPattern = """knora-base:valueHasUUID\s+"[^"]+"\s*[.;]""".r
    uuidPattern.replaceAllIn(sparqlQuery, """knora-base:valueHasUUID "0000000000000000000000" .""")
  }
}

@RunWith(classOf[DspZTestJUnitRunner])
class InsertValueQueryBuilderSpec extends ZIOSpecDefault with GoldenTest {
  // override val rewriteAll: Boolean = true

  import InsertValueQueryBuilderTestSupport.*

  private def validateLiteralContains(
    parsedQuery: UpdateRequest,
    predicate: String,
    validator: String => Boolean,
    errorMessage: String,
  ): Task[Unit] =
    ZIO.attempt {
      parsedQuery.getOperations.forEach(_.visit(new UpdateVisitorBase {
        override def visit(update: UpdateModify): Unit =
          update
            .getInsertQuads()
            .asScala
            .toList
            .find(_.getPredicate.toString == predicate)
            .fold(throw new AssertionError("Expected property not found")) { quad =>
              val value = quad.getObject.getLiteralValue.toString
              if (!validator(value)) {
                throw new AssertionError(errorMessage)
              }
            }
      }))
    }

  private def validateUriContains(
    parsedQuery: UpdateRequest,
    validator: String => Boolean,
    errorMessage: String,
  ): Task[Unit] =
    ZIO.attempt {
      parsedQuery.getOperations.forEach(_.visit(new UpdateVisitorBase {
        override def visit(update: UpdateModify): Unit =
          update
            .getInsertQuads()
            .asScala
            .toList
            .find(_.getPredicate.toString == OntologyConstants.KnoraBase.ValueHasUri)
            .fold(throw new AssertionError("Expected property not found")) { quad =>
              val value = quad.getObject.toString
              if (!validator(value)) {
                throw new AssertionError(errorMessage)
              }
            }
      }))
    }

  // Comparison test suites per value type

  def spec = suite("InsertValueQueryBuilderSpec")(
    suite("Builder vs Twirl template comparison")(
      suite("TextValueContentV2")(
        test("without comment or language") {
          for {
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createTextValue()))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_commentOrLanguage")
        },
        test("with comment") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValue(withComment = true))
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withComment")
        },
        test("with language") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValue(withLanguage = true))
            builderQuery <-
              ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withLanguage")
        },
        test("with comment and language") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValue(withComment = true, withLanguage = true))
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withCommentAndLanguage")
        },
        test("with standoff") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithStandoff())
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withStandoff")
        },
        test("with standoff and comment") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithStandoff(withComment = true))
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withStandoffAndComment")
        },
        test("with custom mapping") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithCustomMapping())
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withCustomMapping")
        },
        test("with stored XML") {
          for {
            builderQuery <-
              ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createTextValueWithStoredXml))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withStoredXml")
        },
        test("with stored XML on the update path emits exactly one valueHasXml triple with the fixture XML") {
          for {
            currentValueIri <- ZIO.serviceWithZIO[IriConverter](_.asInternalIri("http://rdfh.ch/0803/861b5644b302"))
            builderQuery    <- ZIO.attempt(
                              TestDataFactory.createBuilderQuery(
                                TestDataFactory.createTextValueWithStoredXml,
                                newUuidOrCurrentIri = Right(currentValueIri),
                              ),
                            )
          } yield assertTrue(
            "knora-base:valueHasXml".r.findAllIn(builderQuery).size == 1,
            builderQuery.contains("zeta <strong>42</strong> omega"),
          )
        },
        test("valueHasXml is not emitted for a value without standoff or without a resolved mapping") {
          val withoutXml = Seq(
            TestDataFactory.createTextValue(),
            TestDataFactory.createTextValue(withComment = true),
            TestDataFactory.createTextValue(withLanguage = true),
            TestDataFactory.createTextValueWithStandoff(),
            TestDataFactory.createTextValueWithCustomMapping(),
            TestDataFactory.createTextValueWithStandoffLink(),
            TestDataFactory.createTextValueWithVirtualHierarchyStandoff(),
            TestDataFactory.createTextValueWithHierarchicalStandoff(),
            TestDataFactory.createTextValueWithXMLIDStandoff(),
            TestDataFactory.createTextValueWithStandoffInteger(),
            TestDataFactory.createTextValueWithStandoffTime(),
            TestDataFactory.createTextValueWithEmptyString(),
            TestDataFactory.createTextValueWithUnicode(),
            TestDataFactory.createTextValueWithVeryLongString(),
          )
          for {
            xmlQuery     <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createTextValueWithStoredXml))
            otherQueries <- ZIO.attempt(withoutXml.map(v => TestDataFactory.createBuilderQuery(v)))
          } yield assertTrue(
            xmlQuery.contains("valueHasXml"),
            otherQueries.forall(!_.contains("valueHasXml")),
          )
        },
        test("with stored XML fails loud when the mapping does not cover a standoff class") {
          val uncovered = TestDataFactory.createTextValueWithStoredXml.copy(
            mapping = Some(MappingXMLtoStandoff(namespace = Map.empty, defaultXSLTransformation = None)),
          )
          for {
            exit <- ZIO.attempt(TestDataFactory.createBuilderQuery(uncovered)).exit
          } yield assert(exit)(fails(isSubtype[NotFoundException](anything)))
        },
        test("with undefined text type fails loud rather than dropping the hasTextValueType triple") {
          for {
            exit <-
              ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createTextValueWithUndefinedType)).exit
          } yield assert(exit)(
            fails(
              isSubtype[IllegalArgumentException](
                hasMessage(containsString("Cannot persist knora-base:hasTextValueType")),
              ),
            ),
          )
        },
        test("with standoff link") {
          val linkUpdates = Seq(TestDataFactory.createSparqlTemplateLinkUpdate())
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithStandoffLink())
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue, linkUpdates))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withStandoffLink")
        },
        test("with virtual hierarchy standoff") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithVirtualHierarchyStandoff())
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withVirtualHierarchyStandoff")
        },
        test("with virtual hierarchy standoff and comment") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithVirtualHierarchyStandoff(withComment = true))
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(
            replaceUuidPatterns(builderQuery),
            "TextValueContentV2_withVirtualHierarchyStandoffAndComment",
          )
        },
        test("with hierarchical standoff") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithHierarchicalStandoff())
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withHierarchicalStandoff")
        },
        test("with hierarchical standoff and comment") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithHierarchicalStandoff(withComment = true))
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(
            replaceUuidPatterns(builderQuery),
            "TextValueContentV2_withHierarchicalStandoffAndComment",
          )
        },
        test("with XML ID standoff") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithXMLIDStandoff())
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withXmlIdStandoff")
        },
        test("with XML ID standoff and comment") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithXMLIDStandoff(withComment = true))
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withXmlIdStandoffAndComment")
        },
        test("with standoff integer attribute") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithStandoffInteger())
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withStandoffIntegerAttribute")
        },
        test("with standoff integer attribute and comment") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithStandoffInteger(withComment = true))
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(
            replaceUuidPatterns(builderQuery),
            "TextValueContentV2_withStandoffIntegerAttributeAndComment",
          )
        },
        test("with standoff time attribute") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithStandoffTime())
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TextValueContentV2_withStandoffTimeAttribute")
        },
        test("with standoff time attribute and comment") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createTextValueWithStandoffTime(withComment = true))
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(
            replaceUuidPatterns(builderQuery),
            "TextValueContentV2_withStandoffTimeAttributeAndComment",
          )
        },
      ),
      suite("IntegerValueContentV2")(
        test("without comment") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createIntegerValue())
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "IntegerValueContentV2_withoutComment")
        },
        test("with comment") {
          for {
            testValue    <- ZIO.succeed(TestDataFactory.createIntegerValue(withComment = true))
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "IntegerValueContentV2_withComment")
        },
      ),
      suite("DecimalValueContentV2")(
        test("without comment") {
          for {
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createDecimalValue()))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "DecimalValueContentV2_withoutComment")
        },
        test("emits a scientific-notation decimal as a plain xsd:decimal") {
          for {
            builderQuery <-
              ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createDecimalValueScientific))
          } yield assertTrue(
            builderQuery.contains("\"100\"^^xsd:decimal"),
            !builderQuery.contains("\"1E+2\"^^xsd:decimal"),
          )
        },
      ),
      suite("BooleanValueContentV2")(
        test("without comment") {
          for {
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createBooleanValue()))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "BooleanValueContentV2")
        },
      ),
      suite("UriValueContentV2")(
        test("without comment") {
          for {
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createUriValue()))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "UriValueContentV2")
        },
      ),
      suite("DateValueContentV2")(
        test("without comment") {
          for {
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createDateValue()))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "DateValueContentV2")
        },
      ),
      suite("ColorValueContentV2")(
        test("without comment") {
          for {
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createColorValue()))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "ColorValueConte")
        },
      ),
      suite("GeomValueContentV2")(
        test("without comment") {
          for {
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createGeomValue()))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "GeomValueContentV2")
        },
      ),
      suite("IntervalValueContentV2")(
        test("without comment") {
          for {
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createIntervalValue()))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "IntervalValueContentV2")
        },
      ),
      suite("TimeValueContentV2")(
        test("without comment") {
          for {
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createTimeValue()))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "TimeValueContentV2")
        },
      ),
      suite("GeonameValueContentV2")(
        test("without comment") {
          for {
            builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createGeonameValue()))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "GeonameValueContentV2")
        },
      ),
      suite("HierarchicalListValueContentV2")(
        test("without comment") {
          for {
            builderQuery <-
              ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createHierarchicalListValue()))
          } yield assertGolden(replaceUuidPatterns(builderQuery), "HierarchicalListValueContentV2")
        },
      ),
    ),
    suite("Query structure validation")(
      test("Generated queries are valid SPARQL") {
        val testValue = TestDataFactory.createIntegerValue()
        for {
          builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          exit         <- ZIO.attempt(UpdateFactory.create(builderQuery)).exit
        } yield assert(exit)(succeeds(anything))
      },
      test("Generated queries have correct structure (DELETE/INSERT/WHERE)") {
        val testValue = TestDataFactory.createTextValue()
        for {
          builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
        } yield assertTrue(
          builderQuery.contains("DELETE") &&
            builderQuery.contains("INSERT") &&
            builderQuery.contains("WHERE"),
        )
      },
    ),
    suite("Edge cases")(
      test("Text value with empty string") {
        for {
          builderQuery <-
            ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createTextValueWithEmptyString()))
        } yield assertGolden(builderQuery, "EdgeCases_textValueWithEmptyString")
      },
      test("Text value with Unicode characters") {
        for {
          builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createTextValueWithUnicode()))
        } yield assertGolden(replaceUuidPatterns(builderQuery), "EdgeCases_textValueWithUnicodeCharacters")
      },
      test("Text value with very long string") {
        for {
          builderQuery <-
            ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createTextValueWithVeryLongString()))
        } yield assertGolden(replaceUuidPatterns(builderQuery), "EdgeCases_textValueWithVeryLongString")
      },
      test("Integer value with maximum value") {
        for {
          builderQuery <-
            ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createIntegerValueWithMaxValue()))
        } yield assertGolden(replaceUuidPatterns(builderQuery), "EdgeCases_integerValueWithMaximumValue")
      },
      test("Integer value with minimum value") {
        for {
          builderQuery <-
            ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createIntegerValueWithMinValue()))
        } yield assertGolden(replaceUuidPatterns(builderQuery), "EdgeCases_integerValueWithMinimumValue")
      },
      test("Decimal value with zero") {
        for {
          builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createDecimalValueWithZero()))
        } yield assertGolden(replaceUuidPatterns(builderQuery), "EdgeCases_decimalValueWithZero")
      },
      test("Decimal value with very high precision") {
        for {
          builderQuery <-
            ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createDecimalValueWithVeryPrecise()))
        } yield assertGolden(replaceUuidPatterns(builderQuery), "EdgeCases_decimalValueWithVeryHighPrecision")
      },
      test("URI value with special characters") {
        for {
          builderQuery <-
            ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createUriValueWithSpecialChars()))
        } yield assertGolden(replaceUuidPatterns(builderQuery), "EdgeCases_uriValueWithSpecialCharacters")
      },
      test("Color value with transparency") {
        for {
          builderQuery <-
            ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createColorValueWithTransparent()))
        } yield assertGolden(replaceUuidPatterns(builderQuery), "EdgeCases_colorValueWithTransparency")
      },
      test("Interval value with zero range") {
        for {
          builderQuery <-
            ZIO.attempt(TestDataFactory.createBuilderQuery(TestDataFactory.createIntervalValueWithZeroRange()))
        } yield assertGolden(replaceUuidPatterns(builderQuery), "EdgeCases_intervalValueWithZeroRange")
      },
    ),
    suite("Security - Input sanitization and injection prevention")(
      test("Text value with SPARQL injection attempt is properly sanitized") {
        val testValue = TestDataFactory.createTextValueWithSparqlInjection()
        for {
          builderQuery     <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          parsedQuery      <- ZIO.attempt(UpdateFactory.create(builderQuery))
          validationResult <- validateLiteralContains(
                                parsedQuery,
                                OntologyConstants.KnoraBase.ValueHasString,
                                _.startsWith(
                                  """'; DELETE DATA { ?s ?p ?o } ; INSERT DATA { <http://malicious.com/resource> <http://malicious.com/property> "injected" } ; SELECT * WHERE { ?s ?p ?o } #""",
                                ),
                                "SPARQL injection succeeded - malicious string not found as literal in valueHasString",
                              ).exit
          assertOnlyModifyAndSetInsert = assertTrue(
                                           parsedQuery.getOperations.size == 2,
                                           parsedQuery.getOperations.get(1).isInstanceOf[UpdateDataInsert],
                                         )
          assertNoMaliciousOps = assertTrue(validationResult.isSuccess)
        } yield assertOnlyModifyAndSetInsert && assertNoMaliciousOps
      },
      test("Text value with quotes and newlines are properly escaped") {
        val testValue = TestDataFactory.createTextValueWithQuotesAndNewlines()
        for {
          builderQuery     <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          parsedQuery      <- ZIO.attempt(UpdateFactory.create(builderQuery))
          validationResult <- validateLiteralContains(
                                parsedQuery,
                                OntologyConstants.KnoraBase.ValueHasString,
                                value =>
                                  value.contains("""Text with "quotes" and 'apostrophes'""")
                                    && value.contains("and\n        newlines and \\n escaped chars"),
                                "Quotes and newlines not properly preserved in valueHasString literal",
                              ).exit
          assertOnlyModifyAndSetInsert = assertTrue(
                                           parsedQuery.getOperations.size == 2,
                                           parsedQuery.getOperations.get(1).isInstanceOf[UpdateDataInsert],
                                         )
          assertNoMaliciousOps = assertTrue(validationResult.isSuccess)
        } yield assertOnlyModifyAndSetInsert && assertNoMaliciousOps
      },
      test("Text value with control characters are safely handled") {
        val testValue = TestDataFactory.createTextValueWithControlChars()
        for {
          builderQuery     <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          parsedQuery      <- ZIO.attempt(UpdateFactory.create(builderQuery))
          validationResult <- validateLiteralContains(
                                parsedQuery,
                                OntologyConstants.KnoraBase.ValueHasString,
                                value => value.contains("Text with\ttabs\rand\ncarriage\u0000returns\u001fand"),
                                "Control characters not properly preserved in valueHasString literal",
                              ).exit
          assertOnlyModifyAndSetInsert = assertTrue(
                                           parsedQuery.getOperations.size == 2,
                                           parsedQuery.getOperations.get(1).isInstanceOf[UpdateDataInsert],
                                         )
          assertNoMaliciousOps = assertTrue(validationResult.isSuccess)
        } yield assertOnlyModifyAndSetInsert && assertNoMaliciousOps
      },
      test("URI value with SPARQL keywords is treated as literal data") {
        val testValue = TestDataFactory.createUriValueWithSparqlKeywords()
        for {
          builderQuery     <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          parsedQuery      <- ZIO.attempt(UpdateFactory.create(builderQuery))
          validationResult <- validateUriContains(
                                parsedQuery,
                                value =>
                                  value.contains("SELECT") && value.contains("WHERE") && value.contains("INSERT"),
                                "URI with SPARQL keywords not properly preserved in valueHasUri",
                              ).exit
          assertOnlyModifyAndSetInsert = assertTrue(
                                           parsedQuery.getOperations.size == 2,
                                           parsedQuery.getOperations.get(1).isInstanceOf[UpdateDataInsert],
                                         )
          assertNoMaliciousOps = assertTrue(validationResult.isSuccess)
        } yield assertOnlyModifyAndSetInsert && assertNoMaliciousOps
      },
      test("Comment with injection attempt is properly sanitized") {
        val testValue = TestDataFactory.createTextValueWithCommentInjection()
        for {
          builderQuery     <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          parsedQuery      <- ZIO.attempt(UpdateFactory.create(builderQuery))
          validationResult <- validateLiteralContains(
                                parsedQuery,
                                OntologyConstants.KnoraBase.ValueHasComment,
                                value => value.contains("DROP ALL") && value.contains("INSERT MALICIOUS DATA"),
                                "Malicious comment content not properly preserved in valueHasComment literal",
                              ).exit
          assertOnlyModifyAndSetInsert = assertTrue(
                                           parsedQuery.getOperations.size == 2,
                                           parsedQuery.getOperations.get(1).isInstanceOf[UpdateDataInsert],
                                         )
          assertNoMaliciousOps = assertTrue(validationResult.isSuccess)
        } yield assertOnlyModifyAndSetInsert && assertNoMaliciousOps
      },
      test("Geoname value with malicious code is sanitized") {
        val testValue = TestDataFactory.createGeonameValueWithMaliciousCode()
        for {
          builderQuery     <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          parsedQuery      <- ZIO.attempt(UpdateFactory.create(builderQuery))
          validationResult <- validateLiteralContains(
                                parsedQuery,
                                OntologyConstants.KnoraBase.ValueHasGeonameCode,
                                value => value.contains("DELETE WHERE") && value.contains("INSERT DATA"),
                                "Malicious geoname code not properly preserved in valueHasGeonameCode literal",
                              ).exit
          assertOnlyModifyAndSetInsert = assertTrue(
                                           parsedQuery.getOperations.size == 2,
                                           parsedQuery.getOperations.get(1).isInstanceOf[UpdateDataInsert],
                                         )
          assertNoMaliciousOps = assertTrue(validationResult.isSuccess)
        } yield assertOnlyModifyAndSetInsert && assertNoMaliciousOps
      },
      test("Data URI with encoded SPARQL is treated as literal") {
        val testValue = TestDataFactory.createUriValueWithDataUri()
        for {
          builderQuery     <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
          parsedQuery      <- ZIO.attempt(UpdateFactory.create(builderQuery))
          validationResult <- validateUriContains(
                                parsedQuery,
                                _.contains("data:text/plain;base64"),
                                "Data URI not properly preserved in valueHasUri",
                              ).exit
          assertOnlyModifyAndSetInsert = assertTrue(
                                           parsedQuery.getOperations.size == 2,
                                           parsedQuery.getOperations.get(1).isInstanceOf[UpdateDataInsert],
                                         )
          assertNoMaliciousOps = assertTrue(validationResult.isSuccess)
        } yield assertOnlyModifyAndSetInsert && assertNoMaliciousOps
      },
    ),
    suite("With currentValue")(
      test("Basic case") {
        for {
          testValue       <- ZIO.succeed(TestDataFactory.createTextValue())
          currentValueIri <- ZIO.serviceWithZIO[IriConverter](_.asInternalIri("http://rdfh.ch/0803/861b5644b302"))
          builderQuery    <- ZIO.attempt(
                            TestDataFactory.createBuilderQuery(
                              testValue,
                              newUuidOrCurrentIri = Right(currentValueIri),
                            ),
                          )
        } yield assertGolden(builderQuery, "currentValue")
      },
      test("With link updates") {
        for {
          testValue       <- ZIO.succeed(TestDataFactory.createTextValue())
          linkUpdates     <- ZIO.succeed(Seq(TestDataFactory.createSparqlTemplateLinkUpdate()))
          currentValueIri <- ZIO.serviceWithZIO[IriConverter](_.asInternalIri("http://rdfh.ch/0803/861b5644b302"))
          builderQuery    <- ZIO.attempt(
                            TestDataFactory.createBuilderQuery(
                              testValue,
                              linkUpdates = linkUpdates,
                              newUuidOrCurrentIri = Right(currentValueIri),
                            ),
                          )
        } yield assertGolden(replaceUuidPatterns(builderQuery), "currentValue__withLinkUpdates")
      },
      test("With a deleted link update") {
        for {
          testValue       <- ZIO.succeed(TestDataFactory.createTextValue())
          linkUpdates     <- ZIO.succeed(Seq(TestDataFactory.createSparqlTemplateLinkUpdate(newReferenceCount = 0)))
          currentValueIri <- ZIO.serviceWithZIO[IriConverter](_.asInternalIri("http://rdfh.ch/0803/861b5644b302"))
          builderQuery    <- ZIO.attempt(
                            TestDataFactory.createBuilderQuery(
                              testValue,
                              linkUpdates = linkUpdates,
                              newUuidOrCurrentIri = Right(currentValueIri),
                            ),
                          )
        } yield assertGolden(replaceUuidPatterns(builderQuery), "currentValue__withLinkUpdatesDeleted")
      },
    ),
    suite("Cross-type update")(
      test("WHERE clause uses ?currentValueType (not ?valueType) for current value type check") {
        for {
          testValue       <- ZIO.succeed(TestDataFactory.createStillImageExternalFileValue())
          currentValueIri <- ZIO.serviceWithZIO[IriConverter](_.asInternalIri("http://rdfh.ch/0803/861b5644b302"))
          builderQuery    <- ZIO.attempt(
                            TestDataFactory.createBuilderQuery(
                              testValue,
                              newUuidOrCurrentIri = Right(currentValueIri),
                            ),
                          )
        } yield assertTrue(
          builderQuery.contains("?currentValue rdf:type ?currentValueType"),
          !builderQuery.contains("?currentValue rdf:type ?valueType"),
        )
      },
    ),
    suite("Order preservation")(
      test("Update query reads order from current value instead of MAX + 1") {
        for {
          testValue       <- ZIO.succeed(TestDataFactory.createTextValue())
          currentValueIri <- ZIO.serviceWithZIO[IriConverter](_.asInternalIri("http://rdfh.ch/0803/861b5644b302"))
          builderQuery    <- ZIO.attempt(
                            TestDataFactory.createBuilderQuery(
                              testValue,
                              newUuidOrCurrentIri = Right(currentValueIri),
                            ),
                          )
        } yield assertTrue(
          builderQuery.contains("OPTIONAL { ?currentValue knora-base:valueHasOrder ?existingOrder"),
          builderQuery.contains("BIND( IF( BOUND( ?existingOrder ), ?existingOrder, 0 ) AS ?nextOrder )"),
          !builderQuery.contains("MAX( ?order )"),
        )
      },
      test("Create query still uses MAX + 1 for order calculation") {
        for {
          testValue    <- ZIO.succeed(TestDataFactory.createTextValue())
          builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue))
        } yield assertTrue(
          builderQuery.contains("MAX( ?order )"),
          builderQuery.contains("?maxOrder + 1"),
          !builderQuery.contains("?existingOrder"),
        )
      },
      test("Create query with explicit order binds the supplied integer directly") {
        for {
          testValue    <- ZIO.succeed(TestDataFactory.createTextValue())
          builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue, valueHasOrder = Some(5)))
        } yield assertTrue(
          builderQuery.contains("BIND( IF( true, 5, 0 ) AS ?nextOrder )"),
          !builderQuery.contains("MAX( ?order )"),
          !builderQuery.contains("?maxOrder"),
        )
      },
      test("Create query with explicit order 0 binds 0 directly") {
        for {
          testValue    <- ZIO.succeed(TestDataFactory.createTextValue())
          builderQuery <- ZIO.attempt(TestDataFactory.createBuilderQuery(testValue, valueHasOrder = Some(0)))
        } yield assertTrue(
          builderQuery.contains("BIND( IF( true, 0, 0 ) AS ?nextOrder )"),
          !builderQuery.contains("MAX( ?order )"),
        )
      },
    ),
  ).provide(IriConverter.layer, StringFormatter.test)
}
