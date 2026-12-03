/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.prequery

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.sparqlbuilder.*
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.anythingRdfData
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select

/**
 * The inferred Lucene scope assumes a resource of a project class lies in that project's data graph. The scoped
 * prequery goldens and the equivalence spec rely on the test data keeping it.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class LuceneScopeFixtureInvariantSpec extends E2EZSpec {

  override val rdfDataObjects: List[RdfDataObject] = List(
    anythingRdfData,
    RdfDataObject(
      path = "test_data/project_data/incunabula-data.ttl",
      name = "http://www.knora.org/data/0803/incunabula",
    ),
  )

  /** The graph of every subject typed with a class of the ontology `namespace`, by subject. */
  private def graphsOfInstances(namespace: String) =
    ZIO.serviceWithZIO[TriplestoreService](
      _.query(
        Select(
          sparql"""|SELECT ?subject ?graph WHERE {
                   |    GRAPH ?graph {
                   |        ?subject a ?class .
                   |    }
                   |    FILTER(STRSTARTS(STR(?class), ${Literal.string(namespace)}))
                   |}""".render,
        ),
      ).map(_.map(row => row.getRequired("subject") -> row.getRequired("graph"))),
    )

  private def instancesLieInTheProjectGraph(namespace: String, dataGraph: String) =
    graphsOfInstances(namespace).map { instances =>
      val (inside, outside) = instances.partition((_, graph) => graph == dataGraph)
      assertTrue(inside.nonEmpty, outside.isEmpty)
    }

  override val e2eSpec = suite("The test data")(
    test("keeps every instance of an anything class in the anything data graph") {
      instancesLieInTheProjectGraph(
        "http://www.knora.org/ontology/0001/anything#",
        "http://www.knora.org/data/0001/anything",
      )
    },
    test("keeps every instance of an incunabula class in the incunabula data graph") {
      instancesLieInTheProjectGraph(
        "http://www.knora.org/ontology/0803/incunabula#",
        "http://www.knora.org/data/0803/incunabula",
      )
    },
  )
}
