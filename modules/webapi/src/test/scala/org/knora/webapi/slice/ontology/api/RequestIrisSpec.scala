/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.api

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris.requestIris

@RunWith(classOf[DspZTestJUnitRunner])
class RequestIrisSpec extends ZIOSpecDefault {

  private val ontology = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything")
  private val thing    = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing")
  private val hasText  = PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasText")

  private val complex  = "http://0.0.0.0:3333/ontology/0001/anything/v2"
  private val simple   = "http://0.0.0.0:3333/ontology/0001/anything/simple/v2"
  private val external = "https://schema.org/name"

  override val spec: Spec[Any, Nothing] = suite("RequestIris")(
    test("reads the IRIs of an ontology, a class and a property, with their schema") {
      assertTrue(
        requestIris.ontologyWithSchema(simple) == Right((ontology, ApiV2Simple)),
        requestIris.classWithSchema(s"$complex#Thing") == Right((thing, ApiV2Complex)),
        requestIris.propertyWithSchema(s"$simple#hasText") == Right((hasText, ApiV2Simple)),
      )
    },
    test("reads the ontology that a URL path names") {
      val otherPath = "/ontology/0001/anything"
      val noName    = "/ontology/0001/owl/v2"
      assertTrue(
        requestIris.ontologyAtUrlPath("/ontology/0001/anything/simple/v2") == Right((ontology, ApiV2Simple)),
        requestIris.ontologyAtUrlPath("/ontology/knora-api/v2") ==
          OntologyIri.from("http://www.knora.org/ontology/knora-base").map((_, ApiV2Complex)),
        requestIris.ontologyAtUrlPath(otherPath) ==
          Left(s"Invalid or unknown URL path for external ontology: $otherPath"),
        requestIris.ontologyAtUrlPath(noName) == Left(s"Couldn't parse IRI: http://0.0.0.0:3333$noName"),
      )
    },
    test("accepts an external IRI only where another vocabulary may occur") {
      assertTrue(
        requestIris.classRef(external) == ExternalIri.from(external),
        requestIris.propertyRef(external) == ExternalIri.from(external),
        requestIris.ofClass(external) == Left(s"<$external> is not the IRI of a class or property of dsp-api"),
        requestIris.property(external) == Left(s"<$external> is not the IRI of a class or property of dsp-api"),
      )
    },
    test("refuses another schema where the complex schema is required") {
      assertTrue(
        requestIris.complexOntology(simple) == Left(s"Not an API v2 complex IRI $simple"),
        requestIris.complexClass(s"$simple#Thing") == Left(s"Not an API v2 complex IRI $simple#Thing"),
        requestIris.complexProperty(hasText.value) == Left(s"Not an API v2 complex IRI ${hasText.value}"),
        requestIris.complexProperty(external) == Left(s"Not an API v2 complex IRI $external"),
      )
    },
    test("reads an internal IRI but refuses the simple schema where definitions are changed") {
      assertTrue(
        requestIris.ofClass(thing.value) == Right(thing),
        requestIris.property(hasText.value) == Right(hasText),
        requestIris.ofClass(s"$simple#Thing") == Left(s"Not an API v2 complex IRI $simple#Thing"),
        requestIris.property(s"$simple#hasText") == Left(s"Not an API v2 complex IRI $simple#hasText"),
      )
    },
    test("refuses the IRI of an ontology where a class is required, and the reverse") {
      assertTrue(
        requestIris.ofClass(complex) == Left(s"<$complex> is not the IRI of a class or property of dsp-api"),
        requestIris.ontology(s"$complex#Thing") == Left(s"<$complex#Thing> is not a Knora ontology IRI"),
      )
    },
    test("recognises the names of ontologies that are not published in the API") {
      val names = List("knora-base", "knora-admin", "knora-api", "standoff")
      assertTrue(
        names.filter(it => requestIris.hasInternalOntologyName(s"http://api.knora.org/ontology/$it/v2")) ==
          List("knora-base", "knora-admin"),
      )
    },
    test("says which IRI cannot be parsed") {
      assertTrue(requestIris.classRef("not an IRI") == Left("Couldn't parse IRI: not an IRI"))
    },
  )
}
