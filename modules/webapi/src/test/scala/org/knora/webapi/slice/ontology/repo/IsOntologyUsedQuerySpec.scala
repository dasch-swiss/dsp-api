/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.IriConversions.ConvertibleIri
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter

@RunWith(classOf[DspZTestJUnitRunner])
class IsOntologyUsedQuerySpec extends ZIOSpecDefault {

  implicit val sf: StringFormatter = TestStringFormatter.instance

  private val ontologyGraphIri: SmartIri = "http://www.knora.org/ontology/0001/anything".toSmartIri
  private val propertyIri: SmartIri      = "http://www.knora.org/ontology/0001/anything#hasText".toSmartIri
  private val classIri: SmartIri         = "http://www.knora.org/ontology/0001/anything#Thing".toSmartIri

  override def spec: Spec[TestEnvironment, Any] = suite("IsOntologyUsedQuery")(
    test("looks for properties and classes in the data and in other ontologies") {
      val actual = IsOntologyUsedQuery.build(ontologyGraphIri, Set(classIri), Set(propertyIri))
      assertTrue(
        actual.sparql ==
          """|PREFIX owl: <http://www.w3.org/2002/07/owl#>
             |
             |SELECT DISTINCT ?s
             |WHERE {
             |  {
             |    ?s <http://www.knora.org/ontology/0001/anything#hasText> ?o .
             |  } UNION {
             |    GRAPH ?g {
             |      ?ontology a owl:Ontology .
             |      ?s ?pred <http://www.knora.org/ontology/0001/anything#hasText> .
             |    }
             |    FILTER(?g != <http://www.knora.org/ontology/0001/anything>)
             |  } UNION {
             |    ?s a <http://www.knora.org/ontology/0001/anything#Thing> .
             |  } UNION {
             |    GRAPH ?g {
             |      ?ontology a owl:Ontology .
             |      ?s ?pred <http://www.knora.org/ontology/0001/anything#Thing> .
             |    }
             |    FILTER(?g != <http://www.knora.org/ontology/0001/anything>)
             |  }
             |}
             |LIMIT 100""".stripMargin,
      )
    },
    test("looks only for properties when the ontology has no classes") {
      val actual = IsOntologyUsedQuery.build(ontologyGraphIri, Set.empty, Set(propertyIri))
      assertTrue(
        actual.sparql ==
          """|PREFIX owl: <http://www.w3.org/2002/07/owl#>
             |
             |SELECT DISTINCT ?s
             |WHERE {
             |  {
             |    ?s <http://www.knora.org/ontology/0001/anything#hasText> ?o .
             |  } UNION {
             |    GRAPH ?g {
             |      ?ontology a owl:Ontology .
             |      ?s ?pred <http://www.knora.org/ontology/0001/anything#hasText> .
             |    }
             |    FILTER(?g != <http://www.knora.org/ontology/0001/anything>)
             |  }
             |}
             |LIMIT 100""".stripMargin,
      )
    },
    test("looks only for classes when the ontology has no properties") {
      val actual = IsOntologyUsedQuery.build(ontologyGraphIri, Set(classIri), Set.empty)
      assertTrue(
        actual.sparql ==
          """|PREFIX owl: <http://www.w3.org/2002/07/owl#>
             |
             |SELECT DISTINCT ?s
             |WHERE {
             |  {
             |    ?s a <http://www.knora.org/ontology/0001/anything#Thing> .
             |  } UNION {
             |    GRAPH ?g {
             |      ?ontology a owl:Ontology .
             |      ?s ?pred <http://www.knora.org/ontology/0001/anything#Thing> .
             |    }
             |    FILTER(?g != <http://www.knora.org/ontology/0001/anything>)
             |  }
             |}
             |LIMIT 100""".stripMargin,
      )
    },
    test("has no union branches for an ontology without entities") {
      val actual = IsOntologyUsedQuery.build(ontologyGraphIri, Set.empty, Set.empty)
      assertTrue(
        actual.sparql ==
          """|PREFIX owl: <http://www.w3.org/2002/07/owl#>
             |
             |SELECT DISTINCT ?s
             |WHERE {
             |}
             |LIMIT 100""".stripMargin,
      )
    },
  )
}
