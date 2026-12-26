/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.smartiri

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.ontology.domain.ClassInfoBuilder
import org.knora.webapi.slice.ontology.domain.OntologyBuilder
import org.knora.webapi.slice.ontology.domain.OntologyCacheDataBuilder
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheFake

@RunWith(classOf[DspZTestJUnitRunner])
class SmartIriOntologyCacheSpec extends ZIOSpecDefault {

  private val ontologyIri = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything")
  private val thing       = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing")
  private val formatter   = TestStringFormatter.instance

  private val data = OntologyCacheDataBuilder.builder
    .addOntology(OntologyBuilder.builder(ontologyIri).addClassInfo(ClassInfoBuilder.builder(thing)))
    .build

  private val view = ZIO.serviceWithZIO[SmartIriOntologyCache](_.getCacheData)

  override val spec: Spec[Any, Throwable] = suite("SmartIriOntologyCache")(
    test("holds the same classes under their SmartIri and their ClassIri") {
      for {
        _    <- OntologyCacheFake.set(data)
        seen <- view
      } yield assertTrue(
        seen.classes(thing).entityInfoContent.classIri == formatter.toSmartIri(thing.value),
        seen.ontologies(formatter.toSmartIri(ontologyIri.value)).classes.values.toSeq == seen.classes.values.toSeq,
      )
    },
    test("converts the cache once, until the cache changes") {
      for {
        _      <- OntologyCacheFake.set(data)
        first  <- view
        second <- view
        _      <- OntologyCacheFake.set(OntologyCacheFake.emptyData)
        third  <- view
      } yield assertTrue(first eq second, third.ontologies.isEmpty)
    },
  ).provide(OntologyCacheFake.emptyCache, TestDefinitionIris.smartIriViewLayer)
}
