/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.EntityIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.ReadIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask

@RunWith(classOf[DspZTestJUnitRunner])
class IsEntityUsedQuerySpec extends ZIOSpecDefault {

  private val testEntityIri: ClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing")

  override def spec: Spec[TestEnvironment, Any] = suite("IsEntityUsedQuerySpec")(
    test("should produce correct ASK query without any filters") {
      val actual: Ask = IsEntityUsedQuery.build(testEntityIri)
      assertTrue(
        actual.sparql ==
          """|PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
             |
             |ASK
             |WHERE {
             |  ?s ?p <http://www.knora.org/ontology/0001/anything#Thing> .
             |}""".stripMargin,
      )
    },
    test("should produce correct ASK query with ignoreRdfSubjectAndObject flag") {
      val actual: Ask = IsEntityUsedQuery.build(testEntityIri, ignoreRdfSubjectAndObject = true)
      assertTrue(
        actual.sparql ==
          """|PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
             |
             |ASK
             |WHERE {
             |  ?s ?p <http://www.knora.org/ontology/0001/anything#Thing> .
             |  FILTER(!(?p = rdf:subject || ?p = rdf:object))
             |}""".stripMargin,
      )
    },
    test("should handle internal definition IRI") {
      val internalIri: EntityIri = testEntityIri
      val actual: Ask            = IsEntityUsedQuery.build(internalIri)
      assertTrue(
        actual.sparql ==
          """|PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
             |
             |ASK
             |WHERE {
             |  ?s ?p <http://www.knora.org/ontology/0001/anything#Thing> .
             |}""".stripMargin,
      )
    },
    test("should handle definition IRI read from the complex v2 schema") {
      val converter = DefinitionIriConverter("0.0.0.0:3333")
      val actual    = converter
        .read("http://0.0.0.0:3333/ontology/0001/anything/v2#Thing")
        .map {
          case ReadIri.Entity(ontologyIri, name, _) => Some(IsEntityUsedQuery.build(ClassIri(ontologyIri, name)))
          case _                                    => None
        }
      assertTrue(
        actual.map(_.map(_.sparql)) == Right(Some("""|PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                                                     |
                                                     |ASK
                                                     |WHERE {
                                                     |  ?s ?p <http://www.knora.org/ontology/0001/anything#Thing> .
                                                     |}""".stripMargin)),
      )
    },
    test("should handle IRI with special characters") {
      val specialIri: ExternalIri = ExternalIri.unsafeFrom("http://example.org/ontology/test-class-with-hyphen")
      val actual: Ask             = IsEntityUsedQuery.build(specialIri)
      assertTrue(
        actual.sparql ==
          """|PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
             |
             |ASK
             |WHERE {
             |  ?s ?p <http://example.org/ontology/test-class-with-hyphen> .
             |}""".stripMargin,
      )
    },
  )
}
