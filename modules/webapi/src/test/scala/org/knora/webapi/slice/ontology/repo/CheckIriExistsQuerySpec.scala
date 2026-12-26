/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask

@RunWith(classOf[DspZTestJUnitRunner])
class CheckIriExistsQuerySpec extends ZIOSpecDefault {

  override def spec: Spec[TestEnvironment, Any] = suite("CheckIriExistsQuerySpec")(
    test("should produce correct ASK query") {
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
