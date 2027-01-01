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
import org.knora.webapi.slice.common.iri.ClassIri

@RunWith(classOf[DspZTestJUnitRunner])
class ResourcesWithDirectDescriptionQuerySpec extends ZIOSpecDefault {

  private val graph   = Iri.unsafeFrom("http://www.knora.org/data/0001/anything")
  private val thing   = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing")
  private val another = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Another")

  override def spec: Spec[TestEnvironment, Any] = suite("ResourcesWithDirectDescriptionQuerySpec")(
    test("renders the class set and the non-deleted description filter") {
      val sparql = ResourcesWithDirectDescriptionQuery.build(graph, Seq(thing, another)).sparql
      val query  = QueryFactory.create(sparql)
      assertTrue(
        query.isSelectType,
        sparql.contains(
          "VALUES ?class { <http://www.knora.org/ontology/0001/anything#Thing> <http://www.knora.org/ontology/0001/anything#Another> }",
        ),
        sparql.contains("GRAPH <http://www.knora.org/data/0001/anything> {"),
        sparql.contains("knora-base:hasDescription ?description"),
        sparql.contains("FILTER NOT EXISTS { ?description knora-base:isDeleted true }"),
      )
    },
  )
}
