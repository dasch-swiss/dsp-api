/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.IriConversions.ConvertibleIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri

@RunWith(classOf[DspZTestJUnitRunner])
class ClassAndPropertyUsageQueriesSpec extends ZIOSpecDefault {

  implicit val sf: StringFormatter = TestStringFormatter.instance

  private val classIri =
    ResourceClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing".toSmartIri)
  private val propertyIri =
    PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasText".toSmartIri)

  override val spec: Spec[Any, Nothing] = suite("class and property usage queries")(
    test("a class is used by its own instances and by instances of its subclasses") {
      assertTrue(
        IsClassUsedInDataQuery.build(classIri).sparql ==
          """|PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
             |
             |ASK
             |WHERE {
             |  {
             |    ?resourceInstance a <http://www.knora.org/ontology/0001/anything#Thing> .
             |  } UNION {
             |    ?subClass rdfs:subClassOf* <http://www.knora.org/ontology/0001/anything#Thing> .
             |    ?resourceInstance a ?subClass .
             |  }
             |}""".stripMargin,
      )
    },
    test("a property is used by instances of the class and of its subclasses") {
      assertTrue(
        IsPropertyUsedInResourcesQuery.build(propertyIri, classIri).sparql ==
          """|PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
             |
             |ASK
             |WHERE {
             |  {
             |    ?s <http://www.knora.org/ontology/0001/anything#hasText> ?o ;
             |      a <http://www.knora.org/ontology/0001/anything#Thing> .
             |  } UNION {
             |    ?s <http://www.knora.org/ontology/0001/anything#hasText> ?o ;
             |      a ?class .
             |    ?class rdfs:subClassOf* <http://www.knora.org/ontology/0001/anything#Thing> .
             |  }
             |}""".stripMargin,
      )
    },
  )
}
