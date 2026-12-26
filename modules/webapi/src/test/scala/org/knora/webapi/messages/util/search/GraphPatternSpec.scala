/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search

import org.junit.runner.RunWith
import zio.test.*

import scala.util.Try

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.search.DataGraphs

@RunWith(classOf[DspZTestJUnitRunner])
class GraphPatternSpec extends ZIOSpecDefault {

  private implicit val sf: StringFormatter = TestStringFormatter.instance

  private val luceneStatement = StatementPattern(
    QueryVariable("mainRes"),
    IriRef(OntologyConstants.Fuseki.luceneQueryPredicate.toSmartIri),
    LuceneQueryArgs("Zeitglöcklein", 10000),
  )

  private val incunabula = InternalIri("http://www.knora.org/data/0803/incunabula")
  private val anything   = InternalIri("http://www.knora.org/data/0001/anything")

  override def spec: Spec[TestEnvironment, Any] = suite("GraphPattern.toSparql")(
    test("wraps the statement in a GRAPH block naming the graph") {
      val pattern = GraphPattern(DataGraphs(incunabula), luceneStatement)
      assertTrue(
        pattern.toSparql ==
          """GRAPH <http://www.knora.org/data/0803/incunabula> {
            |?mainRes <http://jena.apache.org/text#query> ("Zeitglöcklein" 10000) .
            |}
            |""".stripMargin,
      )
    },
    // Pinned as text: the prequery goldens' shape summary labels every GraphPattern "GRAPH", whatever it renders.
    test("renders several graphs as a UNION of GRAPH blocks around the same statement, in IRI order") {
      val pattern = GraphPattern(DataGraphs(incunabula, anything), luceneStatement)
      assertTrue(
        pattern.toSparql ==
          """{
            |GRAPH <http://www.knora.org/data/0001/anything> {
            |?mainRes <http://jena.apache.org/text#query> ("Zeitglöcklein" 10000) .
            |}
            |} UNION {
            |GRAPH <http://www.knora.org/data/0803/incunabula> {
            |?mainRes <http://jena.apache.org/text#query> ("Zeitglöcklein" 10000) .
            |}
            |}
            |""".stripMargin,
      )
    },
    test("renders the same graphs identically whatever order they are given in") {
      val forward  = GraphPattern(DataGraphs(anything, incunabula), luceneStatement)
      val backward = GraphPattern(DataGraphs(incunabula, anything), luceneStatement)
      assertTrue(forward == backward, forward.toSparql == backward.toSparql)
    },
    test("rejects a statement other than a Lucene lookup") {
      val typeStatement = StatementPattern(
        QueryVariable("mainRes"),
        IriRef(OntologyConstants.Rdf.Type.toSmartIri),
        IriRef(OntologyConstants.KnoraBase.Resource.toSmartIri),
      )
      val result = Try(GraphPattern(DataGraphs(incunabula), typeStatement))
      assertTrue(result.isFailure)
    },
  )
}
