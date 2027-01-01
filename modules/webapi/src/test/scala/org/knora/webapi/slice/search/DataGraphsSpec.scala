/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.search

import org.junit.runner.RunWith
import zio.test.*

import scala.util.Try

import org.knora.sparqlbuilder.*
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.util.search.GraphPattern
import org.knora.webapi.messages.util.search.IriRef
import org.knora.webapi.messages.util.search.LuceneQueryArgs
import org.knora.webapi.messages.util.search.QueryVariable
import org.knora.webapi.messages.util.search.StatementPattern
import org.knora.webapi.slice.common.domain.InternalIri

@RunWith(classOf[DspZTestJUnitRunner])
class DataGraphsSpec extends ZIOSpecDefault {

  private implicit val sf: StringFormatter = TestStringFormatter.instance

  private val anything   = InternalIri("http://www.knora.org/data/0001/anything")
  private val beol       = InternalIri("http://www.knora.org/data/0801/beol")
  private val incunabula = InternalIri("http://www.knora.org/data/0803/incunabula")

  private val luceneStatement = StatementPattern(
    QueryVariable("mainRes"),
    IriRef(OntologyConstants.Fuseki.luceneQueryPredicate.toSmartIri),
    LuceneQueryArgs("Zeitglöcklein", 10000),
  )
  private val lookup = Fragment.raw(luceneStatement.toSparql.trim)

  private def withoutWhitespace(sparql: String): String = sparql.replaceAll("\\s+", "")

  override def spec: Spec[TestEnvironment, Any] = suite("DataGraphs")(
    test("holds each graph once, sorted by IRI") {
      val graphs = DataGraphs(incunabula, anything, incunabula, beol)
      assertTrue(
        graphs.graphs.toList == List(anything, beol, incunabula),
        graphs == DataGraphs(beol, anything, incunabula),
      )
    },
    test("scopes a lookup to one graph with a single GRAPH block") {
      assertTrue(
        DataGraphs(anything).scope(lookup).render ==
          """GRAPH <http://www.knora.org/data/0001/anything> {
            |    ?mainRes <http://jena.apache.org/text#query> ("Zeitglöcklein" 10000) .
            |}""".stripMargin,
      )
    },
    // The Gravsearch AST renders the scope separately; the two may differ in layout only.
    test("renders the same SPARQL as GraphPattern, up to whitespace, for one and for several graphs") {
      val scopes = List(DataGraphs(anything), DataGraphs(incunabula, anything, beol))
      assertTrue(scopes.forall { graphs =>
        withoutWhitespace(graphs.scope(lookup).render) == withoutWhitespace(
          GraphPattern(graphs, luceneStatement).toSparql,
        )
      })
    },
    test("rejects a graph IRI that would break out of the GRAPH clause") {
      val result = Try(DataGraphs(anything, InternalIri("http://example.org/g> { ?s ?p ?o } <x")))
      assertTrue(result.failed.toOption.exists(_.isInstanceOf[IllegalArgumentException]))
    },
  )
}
