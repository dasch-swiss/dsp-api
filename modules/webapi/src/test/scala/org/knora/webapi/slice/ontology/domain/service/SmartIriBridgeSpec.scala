/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.InternalSchema
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.common.iri.ExternalIri

@RunWith(classOf[DspZTestJUnitRunner])
class SmartIriBridgeSpec extends ZIOSpecDefault {

  private val formatter = TestStringFormatter.instance
  private val bridge    = SmartIriBridge(DefinitionIriConverter("0.0.0.0:3333"), formatter)

  private val ontology  = formatter.toSmartIri("http://www.knora.org/ontology/0001/anything")
  private val classIri  = formatter.toSmartIri("http://www.knora.org/ontology/0001/anything#Thing")
  private val property  = formatter.toSmartIri("http://www.knora.org/ontology/knora-base#valueHasString")
  private val rdfsLabel = formatter.toSmartIri("http://www.w3.org/2000/01/rdf-schema#label")
  private val dataIri   = formatter.toSmartIri("http://rdfh.ch/0001/a-thing")

  private def inAllSchemas(iri: SmartIri): List[SmartIri] =
    List(InternalSchema, ApiV2Simple, ApiV2Complex).map(iri.toOntologySchema)

  override val spec: Spec[Any, Nothing] = suite("SmartIriBridge")(
    test("converts an IRI in any schema to the new type and back to the internal IRI") {
      assertTrue(
        inAllSchemas(ontology).map(bridge.toOntologyIri(_).map(bridge.toSmartIri)) == List.fill(3)(Right(ontology)),
        inAllSchemas(classIri).map(bridge.toClassIri(_).map(bridge.toSmartIri)) ==
          List.fill(3)(Right(classIri)),
        inAllSchemas(property).map(bridge.toPropertyIri(_).map(bridge.toSmartIri)) == List.fill(3)(Right(property)),
      )
    },
    test("converts an external IRI to a SmartIri") {
      assertTrue(ExternalIri.from(rdfsLabel.toString).flatMap(bridge.toSmartIri) == Right(rdfsLabel))
    },
    test("refuses an IRI of another kind") {
      assertTrue(
        List(classIri, rdfsLabel, dataIri).filter(bridge.toOntologyIri(_).isRight).isEmpty,
        List(ontology, rdfsLabel, dataIri).filter(bridge.toClassIri(_).isRight).isEmpty,
        List(ontology, rdfsLabel, dataIri).filter(bridge.toPropertyIri(_).isRight).isEmpty,
      )
    },
    test("refuses an external IRI that SmartIri does not accept") {
      val iri = ExternalIri.from("http://0.0.0.0:3333/ontology/images/v2")
      assertTrue(iri.isRight, iri.flatMap(bridge.toSmartIri).isLeft)
    },
  )
}
