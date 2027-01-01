/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import dsp.errors.NotFoundException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.ClassInfoBuilder
import org.knora.webapi.slice.ontology.domain.OntologyBuilder
import org.knora.webapi.slice.ontology.domain.OntologyCacheDataBuilder
import org.knora.webapi.slice.ontology.domain.PropertyInfoBuilder
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheFake

@RunWith(classOf[DspZTestJUnitRunner])
class StandoffEntityInfoServiceLiveSpec extends ZIOSpecDefault {

  private val ontologyIri = "http://www.knora.org/ontology/0001/anything"
  private val eventTag    = ClassIri.unsafeFrom(s"$ontologyIri#StandoffEventTag")
  private val thing       = ClassIri.unsafeFrom(s"$ontologyIri#Thing")
  private val description = PropertyIri.unsafeFrom(s"$ontologyIri#standoffEventTagHasDescription")
  private val hasText     = PropertyIri.unsafeFrom(s"$ontologyIri#hasText")

  private val eventTagInfo    = ClassInfoBuilder.builder(eventTag).build.copy(isStandoffClass = true)
  private val descriptionInfo = PropertyInfoBuilder.builder(description).build

  private val data = OntologyCacheDataBuilder.builder
    .addOntology(
      OntologyBuilder
        .builder(OntologyIri.unsafeFrom(ontologyIri))
        .addClassInfo(eventTagInfo)
        .addClassInfo(ClassInfoBuilder.builder(thing))
        .addPropertyInfo(descriptionInfo)
        .addPropertyInfo(PropertyInfoBuilder.builder(hasText).build),
    )
    .build
    .copy(standoffProperties = Set(description))

  private def find(classes: Set[ClassIri] = Set.empty, properties: Set[PropertyIri] = Set.empty) =
    OntologyCacheFake.set(data) *>
      ZIO.serviceWithZIO[StandoffEntityInfoService](_.findStandoffEntities(classes, properties))

  private def assertNotFound(message: String) =
    Assertion.fails(Assertion.isSubtype[NotFoundException](Assertion.hasMessage(Assertion.equalTo(message))))

  override val spec: Spec[Any, Throwable] = suite("StandoffEntityInfoServiceLive")(
    test("finds standoff classes and standoff properties") {
      for {
        found <- find(Set(eventTag), Set(description))
      } yield assertTrue(found == EntityInfos(Map(eventTag -> eventTagInfo), Map(description -> descriptionInfo)))
    },
    test("fails for a class that exists but is not a standoff class") {
      for {
        exit <- find(classes = Set(eventTag, thing)).exit
      } yield assert(exit)(assertNotFound(s"Some requested standoff classes were not found: $thing"))
    },
    test("fails for a property that exists but is not a standoff property") {
      for {
        exit <- find(properties = Set(description, hasText)).exit
      } yield assert(exit)(assertNotFound(s"Some requested standoff properties were not found: $hasText"))
    },
    test("fails for a class of an ontology that does not exist") {
      val unknown = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/nope#StandoffEventTag")
      for {
        exit <- find(classes = Set(unknown)).exit
      } yield assert(exit)(assertNotFound(s"Some requested standoff classes were not found: $unknown"))
    },
  ).provide(OntologyCacheFake.emptyCache, StandoffEntityInfoServiceLive.layer)
}
