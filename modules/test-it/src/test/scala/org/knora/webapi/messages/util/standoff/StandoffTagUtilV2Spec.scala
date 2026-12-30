/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.standoff

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import java.util.UUID

import dsp.valueobjects.UuidUtil
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.v2.responder.standoffmessages.*
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri

@RunWith(classOf[DspZTestJUnitRunner])
class StandoffTagUtilV2Spec extends E2EZSpec {
  val standoff1: Vector[StandoffTagV2] = Vector(
    StandoffTagV2(
      endParentIndex = None,
      originalXMLID = None,
      uuid = UUID.fromString("e8c2c060-a41d-4403-ac7d-d0f84f772378"),
      endPosition = 5,
      startParentIndex = None,
      attributes = Nil,
      startIndex = 0,
      endIndex = None,
      dataType = None,
      startPosition = 0,
      standoffTagClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/standoff#StandoffRootTag"),
    ),
    StandoffTagV2(
      endParentIndex = None,
      originalXMLID = None,
      uuid = UUID.fromString("1d250370-9692-497f-a28b-bd20ebafe171"),
      endPosition = 4,
      startParentIndex = Some(0),
      attributes = Vector(
        StandoffTagStringAttributeV2(
          standoffPropertyIri =
            PropertyIri.unsafeFrom("http://www.knora.org/ontology/0113/lumieres-lausanne#standoffEditionTagHasFix"),
          value = "correction",
        ),
        StandoffTagStringAttributeV2(
          standoffPropertyIri =
            PropertyIri.unsafeFrom("http://www.knora.org/ontology/0113/lumieres-lausanne#standoffEditionTagHasTitle"),
          value = "titre",
        ),
      ),
      startIndex = 1,
      endIndex = None,
      dataType = None,
      startPosition = 0,
      standoffTagClassIri =
        ClassIri.unsafeFrom("http://www.knora.org/ontology/0113/lumieres-lausanne#StandoffEditionTag"),
    ),
  )

  val standoff2: Vector[StandoffTagV2] = Vector(
    StandoffTagV2(
      endParentIndex = None,
      originalXMLID = None,
      uuid = UUID.fromString("e8c2c060-a41d-4403-ac7d-d0f84f772378"),
      endPosition = 5,
      startParentIndex = None,
      attributes = Nil,
      startIndex = 0,
      endIndex = None,
      dataType = None,
      startPosition = 0,
      standoffTagClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/standoff#StandoffRootTag"),
    ),
    StandoffTagV2(
      endParentIndex = None,
      originalXMLID = None,
      uuid = UUID.fromString("1d250370-9692-497f-a28b-bd20ebafe171"),
      endPosition = 4,
      startParentIndex = Some(0),
      attributes = Vector(
        StandoffTagStringAttributeV2(
          standoffPropertyIri =
            PropertyIri.unsafeFrom("http://www.knora.org/ontology/0113/lumieres-lausanne#standoffEditionTagHasTitle"),
          value = "titre",
        ),
        StandoffTagStringAttributeV2(
          standoffPropertyIri =
            PropertyIri.unsafeFrom("http://www.knora.org/ontology/0113/lumieres-lausanne#standoffEditionTagHasFix"),
          value = "correction",
        ),
      ),
      startIndex = 1,
      endIndex = None,
      dataType = None,
      startPosition = 0,
      standoffTagClassIri =
        ClassIri.unsafeFrom("http://www.knora.org/ontology/0113/lumieres-lausanne#StandoffEditionTag"),
    ),
  )

  val sparqlResultsV1 = Map(
    "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/3" -> Map(
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartParent"       -> "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/2",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartIndex"        -> "3",
      "http://www.knora.org/ontology/knora-base#standoffTagHasEnd"               -> "247",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStart"             -> "235",
      "http://www.knora.org/ontology/knora-base#standoffTagHasUUID"              -> "JPyErhf2RVmq0QYTIAKwYw",
      "http://www.knora.org/ontology/knora-base#standoffTagHasInternalReference" -> "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/1",
      "http://www.w3.org/1999/02/22-rdf-syntax-ns#type"                          -> "http://www.knora.org/ontology/knora-base#StandoffInternalReferenceTag",
    ),
    "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/0" -> Map(
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartIndex"     -> "0",
      "http://www.knora.org/ontology/knora-base#standoffTagHasEnd"            -> "297",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStart"          -> "0",
      "http://www.knora.org/ontology/knora-base#standoffTagHasUUID"           -> "PQ2Xgu4mTSywsqHM8um1Tg",
      "http://www.knora.org/ontology/standoff#standoffRootTagHasDocumentType" -> "letter",
      "http://www.w3.org/1999/02/22-rdf-syntax-ns#type"                       -> "http://www.knora.org/ontology/standoff#StandoffRootTag",
    ),
    "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/2" -> Map(
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartParent" -> "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/0",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartIndex"  -> "2",
      "http://www.knora.org/ontology/knora-base#standoffTagHasEnd"         -> "295",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStart"       -> "75",
      "http://www.knora.org/ontology/knora-base#standoffTagHasUUID"        -> "ysmmZTLdQEGP6dWtGOmZlg",
      "http://www.w3.org/1999/02/22-rdf-syntax-ns#type"                    -> "http://www.knora.org/ontology/standoff#StandoffParagraphTag",
    ),
    "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/1" -> Map(
      "http://www.knora.org/ontology/knora-base#standoffTagHasOriginalXMLID" -> "first",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartParent"   -> "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/0",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartIndex"    -> "1",
      "http://www.knora.org/ontology/knora-base#standoffTagHasEnd"           -> "69",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStart"         -> "5",
      "http://www.knora.org/ontology/knora-base#standoffTagHasUUID"          -> "98NJtln8QtaS5u7ahxeUfg",
      "http://www.w3.org/1999/02/22-rdf-syntax-ns#type"                      -> "http://www.knora.org/ontology/standoff#StandoffParagraphTag",
    ),
  )

  val sparqlResultsV2 = Map(
    "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/2" -> Map(
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartParent" -> "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/0",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartIndex"  -> "2",
      "http://www.knora.org/ontology/knora-base#standoffTagHasEnd"         -> "295",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStart"       -> "75",
      "http://www.knora.org/ontology/knora-base#standoffTagHasUUID"        -> "ysmmZTLdQEGP6dWtGOmZlg",
      "http://www.w3.org/1999/02/22-rdf-syntax-ns#type"                    -> "http://www.knora.org/ontology/standoff#StandoffParagraphTag",
    ),
    "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/1" -> Map(
      "http://www.knora.org/ontology/knora-base#standoffTagHasOriginalXMLID" -> "first",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartParent"   -> "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/0",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartIndex"    -> "1",
      "http://www.knora.org/ontology/knora-base#standoffTagHasEnd"           -> "69",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStart"         -> "5",
      "http://www.knora.org/ontology/knora-base#standoffTagHasUUID"          -> "98NJtln8QtaS5u7ahxeUfg",
      "http://www.w3.org/1999/02/22-rdf-syntax-ns#type"                      -> "http://www.knora.org/ontology/standoff#StandoffParagraphTag",
    ),
    "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/0" -> Map(
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartIndex"     -> "0",
      "http://www.knora.org/ontology/knora-base#standoffTagHasEnd"            -> "297",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStart"          -> "0",
      "http://www.knora.org/ontology/knora-base#standoffTagHasUUID"           -> "PQ2Xgu4mTSywsqHM8um1Tg",
      "http://www.knora.org/ontology/standoff#standoffRootTagHasDocumentType" -> "letter",
      "http://www.w3.org/1999/02/22-rdf-syntax-ns#type"                       -> "http://www.knora.org/ontology/standoff#StandoffRootTag",
    ),
    "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/3" -> Map(
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartParent"       -> "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/2",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStartIndex"        -> "3",
      "http://www.knora.org/ontology/knora-base#standoffTagHasEnd"               -> "247",
      "http://www.knora.org/ontology/knora-base#targetHasOriginalXMLID"          -> "first",
      "http://www.knora.org/ontology/knora-base#standoffTagHasStart"             -> "235",
      "http://www.knora.org/ontology/knora-base#standoffTagHasUUID"              -> "JPyErhf2RVmq0QYTIAKwYw",
      "http://www.knora.org/ontology/knora-base#standoffTagHasInternalReference" -> "http://rdfh.ch/0001/a-thing/values/QJ0z7WgkTziowCAi-aGyWg/standoff/1",
      "http://www.w3.org/1999/02/22-rdf-syntax-ns#type"                          -> "http://www.knora.org/ontology/knora-base#StandoffInternalReferenceTag",
    ),
  )

  val expectedStandoffTagsV1: Vector[StandoffTagV2] = Vector(
    StandoffTagV2(
      endParentIndex = None,
      originalXMLID = None,
      uuid = UuidUtil.decode("PQ2Xgu4mTSywsqHM8um1Tg"),
      endPosition = 297,
      startParentIndex = None,
      attributes = Vector(
        StandoffTagStringAttributeV2(
          standoffPropertyIri =
            PropertyIri.unsafeFrom("http://www.knora.org/ontology/standoff#standoffRootTagHasDocumentType"),
          value = "letter",
        ),
      ),
      startIndex = 0,
      endIndex = None,
      dataType = None,
      startPosition = 0,
      standoffTagClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/standoff#StandoffRootTag"),
    ),
    StandoffTagV2(
      endParentIndex = None,
      originalXMLID = Some("first"),
      uuid = UuidUtil.decode("98NJtln8QtaS5u7ahxeUfg"),
      endPosition = 69,
      startParentIndex = Some(0),
      attributes = Nil,
      startIndex = 1,
      endIndex = None,
      dataType = None,
      startPosition = 5,
      standoffTagClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/standoff#StandoffParagraphTag"),
    ),
    StandoffTagV2(
      endParentIndex = None,
      originalXMLID = None,
      uuid = UuidUtil.decode("ysmmZTLdQEGP6dWtGOmZlg"),
      endPosition = 295,
      startParentIndex = Some(0),
      attributes = Nil,
      startIndex = 2,
      endIndex = None,
      dataType = None,
      startPosition = 75,
      standoffTagClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/standoff#StandoffParagraphTag"),
    ),
    StandoffTagV2(
      endParentIndex = None,
      originalXMLID = None,
      uuid = UuidUtil.decode("JPyErhf2RVmq0QYTIAKwYw"),
      endPosition = 247,
      startParentIndex = Some(2),
      attributes = Vector(
        StandoffTagInternalReferenceAttributeV2(
          standoffPropertyIri =
            PropertyIri.unsafeFrom("http://www.knora.org/ontology/knora-base#standoffTagHasInternalReference"),
          value = "first",
        ),
      ),
      startIndex = 3,
      endIndex = None,
      dataType = Some(StandoffDataTypeClasses.StandoffInternalReferenceTag),
      startPosition = 235,
      standoffTagClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/knora-base#StandoffInternalReferenceTag"),
    ),
  )

  val expectedStandoffTagsV2 = Vector(
    StandoffTagV2(
      endParentIndex = None,
      originalXMLID = None,
      uuid = UuidUtil.decode("PQ2Xgu4mTSywsqHM8um1Tg"),
      endPosition = 297,
      startParentIndex = None,
      attributes = Vector(
        StandoffTagStringAttributeV2(
          standoffPropertyIri =
            PropertyIri.unsafeFrom("http://www.knora.org/ontology/standoff#standoffRootTagHasDocumentType"),
          value = "letter",
        ),
      ),
      startIndex = 0,
      endIndex = None,
      dataType = None,
      startPosition = 0,
      standoffTagClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/standoff#StandoffRootTag"),
    ),
    StandoffTagV2(
      endParentIndex = None,
      originalXMLID = Some("first"),
      uuid = UuidUtil.decode("98NJtln8QtaS5u7ahxeUfg"),
      endPosition = 69,
      startParentIndex = Some(0),
      attributes = Nil,
      startIndex = 1,
      endIndex = None,
      dataType = None,
      startPosition = 5,
      standoffTagClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/standoff#StandoffParagraphTag"),
    ),
    StandoffTagV2(
      endParentIndex = None,
      originalXMLID = None,
      uuid = UuidUtil.decode("ysmmZTLdQEGP6dWtGOmZlg"),
      endPosition = 295,
      startParentIndex = Some(0),
      attributes = Nil,
      startIndex = 2,
      endIndex = None,
      dataType = None,
      startPosition = 75,
      standoffTagClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/standoff#StandoffParagraphTag"),
    ),
    StandoffTagV2(
      endParentIndex = None,
      originalXMLID = None,
      uuid = UuidUtil.decode("JPyErhf2RVmq0QYTIAKwYw"),
      endPosition = 247,
      startParentIndex = Some(2),
      attributes = Vector(
        StandoffTagInternalReferenceAttributeV2(
          standoffPropertyIri =
            PropertyIri.unsafeFrom("http://www.knora.org/ontology/knora-base#standoffTagHasInternalReference"),
          value = "first",
        ),
      ),
      startIndex = 3,
      endIndex = None,
      dataType = Some(StandoffDataTypeClasses.StandoffInternalReferenceTag),
      startPosition = 235,
      standoffTagClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/knora-base#StandoffInternalReferenceTag"),
    ),
  )
  private val standoffTagUtilV2 = ZIO.serviceWithZIO[StandoffTagUtilV2]

  override val e2eSpec = suite("StandoffTagUtilV2")(
    test("should create the correct StandoffTagV2 from SPARQL query results") {
      for {
        standoffTagsV1 <- standoffTagUtilV2(_.createStandoffTagsV2FromSelectResults(sparqlResultsV1, anythingUser1))
        standoffTagsV2 <- standoffTagUtilV2(_.createStandoffTagsV2FromSelectResults(sparqlResultsV2, anythingUser1))
      } yield assertTrue(standoffTagsV1 == expectedStandoffTagsV1, standoffTagsV2 == expectedStandoffTagsV2)
    },
  )
}
