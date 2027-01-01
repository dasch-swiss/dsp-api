/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.messages.IriConversions.ConvertibleIri
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask

@RunWith(classOf[DspZTestJUnitRunner])
class CheckIriExistsQuerySpec extends ZIOSpecDefault {

  implicit val sf: StringFormatter = TestStringFormatter.instance

  private val testSmartIri: SmartIri = "http://www.knora.org/ontology/0001/anything#Thing".toSmartIri

  override def spec: Spec[TestEnvironment, Any] = suite("CheckIriExistsQuerySpec")(
    test("should produce correct ASK query with internal SmartIri input") {
      val actual: Ask = CheckIriExistsQuery.build(testSmartIri.toInternalSchema)
      assertTrue(actual.sparql == """ASK { <http://www.knora.org/ontology/0001/anything#Thing> ?p ?o . }""")
    },
    test("should produce correct ASK query with complex v2 SmartIri input") {
      val actual: Ask = CheckIriExistsQuery.build(testSmartIri.toComplexSchema)
      assertTrue(actual.sparql == """ASK { <http://www.knora.org/ontology/0001/anything#Thing> ?p ?o . }""")
    },
    test("should produce correct ASK query with simple v2 SmartIri input") {
      val actual: Ask = CheckIriExistsQuery.build(testSmartIri.toOntologySchema(ApiV2Simple))
      assertTrue(actual.sparql == """ASK { <http://www.knora.org/ontology/0001/anything#Thing> ?p ?o . }""")
    },
    test("should produce correct ASK query with String IRI input") {
      val testIri: String = "http://www.knora.org/ontology/knora-base#Resource"
      val actual: Ask     = CheckIriExistsQuery.build(testIri)

      assertTrue(actual.sparql == """ASK { <http://www.knora.org/ontology/knora-base#Resource> ?p ?o . }""")
    },
    test("should handle IRI with special characters") {
      val testIri: String = "http://example.org/ontology/test-class-with-hyphen"
      val actual: Ask     = CheckIriExistsQuery.build(testIri)

      assertTrue(actual.sparql == """ASK { <http://example.org/ontology/test-class-with-hyphen> ?p ?o . }""")
    },
    test("should reject a String IRI that could break out of the IRIREF") {
      val result = scala.util.Try(CheckIriExistsQuery.build("http://example.org/a> ?x ?y . <http://example.org/b"))
      assertTrue(result.isFailure)
    },
  )
}
