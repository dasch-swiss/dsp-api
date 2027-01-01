/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.apache.jena.query.QueryFactory
import org.junit.runner.RunWith
import zio.test.*

import org.knora.sparqlbuilder.Iri
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.common.iri.PropertyIri

@RunWith(classOf[DspZTestJUnitRunner])
class DescriptionValuesSurveyQuerySpec extends ZIOSpecDefault {

  private val graph    = Iri.unsafeFrom("http://www.knora.org/data/0001/anything")
  private val property = PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasDescriptionText")

  override def spec: Spec[TestEnvironment, Any] = suite("DescriptionValuesSurveyQuerySpec")(
    test("renders current values and earlier versions in the data graph") {
      val sparql = DescriptionValuesSurveyQuery.build(graph, property).sparql
      val query  = QueryFactory.create(sparql)
      assertTrue(
        query.isSelectType,
        query.getResultVars.size == 6,
        sparql.contains("GRAPH <http://www.knora.org/data/0001/anything> {"),
        sparql.contains(
          "?res <http://www.knora.org/ontology/0001/anything#hasDescriptionText> ?value .\n      BIND(true AS ?isCurrent)",
        ),
        sparql.contains("?current knora-base:previousValue+ ?value ."),
        sparql.contains("BIND(false AS ?isCurrent)"),
        sparql.contains("OPTIONAL { ?value knora-base:valueHasMapping ?mapping }"),
      )
    },
  )
}
