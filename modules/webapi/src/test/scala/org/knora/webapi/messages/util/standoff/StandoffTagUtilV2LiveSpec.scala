/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.standoff

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import dsp.errors.InconsistentRepositoryDataException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.messages.OntologyConstants.Rdf
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.ClassInfoBuilder
import org.knora.webapi.slice.ontology.domain.service.EntityInfos
import org.knora.webapi.slice.ontology.domain.service.StandoffEntityInfoService

@RunWith(classOf[DspZTestJUnitRunner])
class StandoffTagUtilV2LiveSpec extends ZIOSpecDefault {

  private val rootTag = "http://www.knora.org/ontology/standoff#StandoffRootTag"
  private val wrong   = "http://example.org/ontology#Wrong"
  private val value   = "http://rdfh.ch/0001/a-thing/values/a-text"
  private val tagIri  = s"$value/standoff/3"

  private val entityInfoService = new StandoffEntityInfoService {
    override def findStandoffEntities(classes: Set[ClassIri], properties: Set[PropertyIri]): Task[EntityInfos] =
      ZIO.succeed(EntityInfos(classes.map(iri => iri -> ClassInfoBuilder.builder(iri).build).toMap, Map.empty))
  }

  private def assertions(startIndex: Int = 3): Map[String, String] = Map(
    Rdf.Type                           -> rootTag,
    KnoraBase.StandoffTagHasStartIndex -> startIndex.toString,
    KnoraBase.StandoffTagHasStart      -> "0",
    KnoraBase.StandoffTagHasEnd        -> "5",
    KnoraBase.StandoffTagHasUUID       -> "dGhpcyBpcyBhIHV1aWQhIQ",
  )

  private def read(iri: String, stored: Map[String, String]) =
    StandoffTagUtilV2Live(entityInfoService)
      .createStandoffTagsV2FromSelectResults(Map(iri -> stored), TestDataFactory.User.rootUser)

  private def failsNaming(iri: String) =
    Assertion.failsCause(
      Assertion.hasField(
        "failure or defect",
        (cause: Cause[Throwable]) => cause.squash,
        Assertion.isSubtype[InconsistentRepositoryDataException](
          Assertion.hasMessage(Assertion.containsString(iri)),
        ),
      ),
    )

  override val spec: Spec[Any, Any] = suite("StandoffTagUtilV2Live")(
    test("reads the start index of the parent tags from their IRIs") {
      for {
        tags <- read(
                  tagIri,
                  assertions() ++ Map(
                    KnoraBase.StandoffTagHasStartParent -> s"$value/standoff/1",
                    KnoraBase.StandoffTagHasEndParent   -> s"$value/standoff/2",
                  ),
                )
      } yield assertTrue(
        tags.map(tag => (tag.startIndex, tag.startParentIndex, tag.endParentIndex)) == Vector((3, Some(1), Some(2))),
      )
    },
    test("reads a parent that is not a standoff tag as no parent") {
      for {
        tags <- read(tagIri, assertions() + (KnoraBase.StandoffTagHasStartParent -> value))
      } yield assertTrue(tags.map(_.startParentIndex) == Vector(None))
    },
    test("fails for a tag whose IRI is not that of a standoff tag") {
      read(value, assertions()).exit.map(assert(_)(failsNaming(value)))
    },
    test("fails for a tag whose IRI and start index differ") {
      read(tagIri, assertions(startIndex = 4)).exit.map(assert(_)(failsNaming(tagIri)))
    },
    test("fails for a class IRI that cannot be read") {
      read(tagIri, assertions() + (Rdf.Type -> wrong)).exit.map(assert(_)(failsNaming(wrong)))
    },
    test("fails for a property IRI that cannot be read") {
      read(tagIri, assertions() + (wrong -> "x")).exit.map(assert(_)(failsNaming(wrong)))
    },
  )
}
