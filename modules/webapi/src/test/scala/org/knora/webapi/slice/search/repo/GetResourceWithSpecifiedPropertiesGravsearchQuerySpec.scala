/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.search.repo

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris

@RunWith(classOf[DspZTestJUnitRunner])
class GetResourceWithSpecifiedPropertiesGravsearchQuerySpec extends ZIOSpecDefault {

  implicit val sf: StringFormatter = TestStringFormatter.instance

  private val resourceIri  = ResourceIri.unsafeFrom("http://rdfh.ch/0001/a-thing")
  private val propertyIris = Seq(
    PropertyIri.unsafeFrom("http://www.knora.org/ontology/knora-base#hasStillImageFileValue"),
    PropertyIri.unsafeFrom("http://www.knora.org/ontology/knora-base#hasStandoffLinkTo"),
  )

  override val spec: Spec[Any, Nothing] = suite("GetResourceWithSpecifiedPropertiesGravsearchQuery")(
    test("writes internal property IRIs in the API v2 complex schema, because Gravsearch parses the query") {
      val actual =
        GetResourceWithSpecifiedPropertiesGravsearchQuery.build(resourceIri, propertyIris, TestDefinitionIris.converter)
      assertTrue(
        actual ==
          """|PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
             |
             |CONSTRUCT {
             |  ?resource knora-api:isMainResource true .
             |  ?resource <http://api.knora.org/ontology/knora-api/v2#hasStillImageFileValue> ?propertyObj0 .
             |  ?resource <http://api.knora.org/ontology/knora-api/v2#hasStandoffLinkTo> ?propertyObj1 .
             |} WHERE {
             |  BIND(<http://rdfh.ch/0001/a-thing> AS ?resource)
             |  ?resource a knora-api:Resource .
             |  OPTIONAL {
             |    ?resource <http://api.knora.org/ontology/knora-api/v2#hasStillImageFileValue> ?propertyObj0 .
             |  }
             |  OPTIONAL {
             |    ?resource <http://api.knora.org/ontology/knora-api/v2#hasStandoffLinkTo> ?propertyObj1 .
             |  }
             |}""".stripMargin,
      )
    },
    test("build should produce the expected Gravsearch CONSTRUCT query with no properties") {
      val actual =
        GetResourceWithSpecifiedPropertiesGravsearchQuery.build(resourceIri, Seq.empty, TestDefinitionIris.converter)
      assertTrue(
        actual ==
          """|PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
             |
             |CONSTRUCT {
             |  ?resource knora-api:isMainResource true .
             |} WHERE {
             |  BIND(<http://rdfh.ch/0001/a-thing> AS ?resource)
             |  ?resource a knora-api:Resource .
             |}""".stripMargin,
      )
    },
    test("build should produce the expected Gravsearch CONSTRUCT query with a single property") {
      val singlePropertyIri = Seq(
        PropertyIri.unsafeFrom("http://www.knora.org/ontology/knora-base#hasStillImageFileValue"),
      )
      val actual = GetResourceWithSpecifiedPropertiesGravsearchQuery.build(
        resourceIri,
        singlePropertyIri,
        TestDefinitionIris.converter,
      )
      assertTrue(
        actual ==
          """|PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
             |
             |CONSTRUCT {
             |  ?resource knora-api:isMainResource true .
             |  ?resource <http://api.knora.org/ontology/knora-api/v2#hasStillImageFileValue> ?propertyObj0 .
             |} WHERE {
             |  BIND(<http://rdfh.ch/0001/a-thing> AS ?resource)
             |  ?resource a knora-api:Resource .
             |  OPTIONAL {
             |    ?resource <http://api.knora.org/ontology/knora-api/v2#hasStillImageFileValue> ?propertyObj0 .
             |  }
             |}""".stripMargin,
      )
    },
  )
}
