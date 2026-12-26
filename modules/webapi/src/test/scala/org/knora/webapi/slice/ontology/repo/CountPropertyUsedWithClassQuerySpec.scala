/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.apache.jena.query.QueryFactory
import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri

@RunWith(classOf[DspZTestJUnitRunner])
class CountPropertyUsedWithClassQuerySpec extends ZIOSpecDefault {

  private def canonical(query: String): String = {
    val parsed = QueryFactory.create(query)
    parsed.getPrefixMapping.clearNsPrefixMap()
    parsed.toString
  }

  private val testPropertyIri: PropertyIri =
    PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasText")

  private val testClassIri: ClassIri =
    ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing")

  override def spec: Spec[TestEnvironment, Any] = suite("CountPropertyUsedWithClassQuerySpec")(
    test("should produce correct SELECT query counting property usage with class") {
      val query  = CountPropertyUsedWithClassQuery.build(testPropertyIri, testClassIri)
      val actual = query.sparql
      assertTrue(
        canonical(actual) == canonical(
          """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
            |SELECT ?subject ( COUNT( ?object ) AS ?count )
            |WHERE { ?subject a <http://www.knora.org/ontology/0001/anything#Thing> .
            |MINUS { ?subject knora-base:isDeleted true . }
            |OPTIONAL { ?subject <http://www.knora.org/ontology/0001/anything#hasText> ?object .
            |MINUS { ?object knora-base:isDeleted true . } } }
            |GROUP BY ?subject
            |""".stripMargin,
        ),
      )
    },
    test("should handle property and class from different ontologies") {
      val propertyIri =
        PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/images#hasTitle")
      val classIri =
        ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/images#Image")

      val query  = CountPropertyUsedWithClassQuery.build(propertyIri, classIri)
      val actual = query.sparql
      assertTrue(
        canonical(actual) == canonical(
          """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
            |SELECT ?subject ( COUNT( ?object ) AS ?count )
            |WHERE { ?subject a <http://www.knora.org/ontology/0001/images#Image> .
            |MINUS { ?subject knora-base:isDeleted true . }
            |OPTIONAL { ?subject <http://www.knora.org/ontology/0001/images#hasTitle> ?object .
            |MINUS { ?object knora-base:isDeleted true . } } }
            |GROUP BY ?subject
            |""".stripMargin,
        ),
      )
    },
    test("should handle knora-base property and class") {
      val propertyIri =
        PropertyIri.unsafeFrom("http://www.knora.org/ontology/knora-base#hasComment")
      val classIri =
        ClassIri.unsafeFrom("http://www.knora.org/ontology/knora-base#Resource")

      val query  = CountPropertyUsedWithClassQuery.build(propertyIri, classIri)
      val actual = query.sparql
      assertTrue(
        canonical(actual) == canonical(
          """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
            |SELECT ?subject ( COUNT( ?object ) AS ?count )
            |WHERE { ?subject a knora-base:Resource .
            |MINUS { ?subject knora-base:isDeleted true . }
            |OPTIONAL { ?subject knora-base:hasComment ?object .
            |MINUS { ?object knora-base:isDeleted true . } } }
            |GROUP BY ?subject
            |""".stripMargin,
        ),
      )
    },
  )
}
