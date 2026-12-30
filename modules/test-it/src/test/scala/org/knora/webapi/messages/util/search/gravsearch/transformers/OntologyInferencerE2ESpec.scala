/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.transformers

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.util.search.IriRef
import org.knora.webapi.messages.util.search.QueryVariable
import org.knora.webapi.messages.util.search.StatementPattern
import org.knora.webapi.messages.util.search.ValuesPattern
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.search.SparqlIri
import org.knora.webapi.slice.search.TestQueryIris.toClassRef
import org.knora.webapi.slice.search.TestQueryIris.toPropertyRef

@RunWith(classOf[DspZTestJUnitRunner])
class OntologyInferencerE2ESpec extends E2EZSpec {

  private val ontologyInferencer = ZIO.serviceWithZIO[OntologyInferencer]

  private val thingIRI         = "http://www.knora.org/ontology/0001/anything#Thing".toClassRef
  private val blueThingIRI     = "http://www.knora.org/ontology/0001/anything#BlueThing".toClassRef
  private val hasOtherThingIRI = "http://www.knora.org/ontology/0001/anything#hasOtherThing".toPropertyRef
  private val hasTextIRI       = "http://www.knora.org/ontology/0001/anything#hasText".toPropertyRef

  override val e2eSpec = suite("OntologyInferencer")(
    suite("transformStatementInWhere")(
      test("not simulate any RDF inference for a class, if there are no known subclasses") {
        val typeStatement = StatementPattern(
          subj = QueryVariable("foo"),
          pred = IriRef(KnownIris.Rdf.Type),
          obj = IriRef(blueThingIRI),
        )
        val expectedStatements = Seq(
          StatementPattern(
            subj = QueryVariable("foo"),
            pred = IriRef(KnownIris.Rdf.Type),
            obj = IriRef(blueThingIRI),
          ),
        )
        ontologyInferencer(_.transformStatementInWhere(statementPattern = typeStatement, simulateInference = true))
          .map(expandedStatements => assertTrue(expandedStatements == expectedStatements))
      },
      test("not simulate any RDF inference for a property, if there are no known subproperties") {
        val hasValueStatement =
          StatementPattern(
            subj = QueryVariable("foo"),
            pred = IriRef(hasTextIRI),
            obj = QueryVariable("text"),
          )
        val expectedStatements: Seq[StatementPattern[SparqlIri]] = Seq(
          StatementPattern(
            subj = QueryVariable(variableName = "foo"),
            pred = IriRef(
              iri = hasTextIRI,
              propertyPathOperator = None,
            ),
            obj = QueryVariable(variableName = "text"),
          ),
        )
        ontologyInferencer(_.transformStatementInWhere(statementPattern = hasValueStatement, simulateInference = true))
          .map(expandedStatements => assertTrue(expandedStatements == expectedStatements))
      },
      test("create a values pattern to simulate RDF inference for a class, if there are known subclasses") {
        val typeStatement = StatementPattern(
          subj = QueryVariable("foo"),
          pred = IriRef(KnownIris.Rdf.Type),
          obj = IriRef(thingIRI),
        )
        val expected = List(
          ValuesPattern(
            QueryVariable("foo__resTypes__5e1b183d"),
            Set(
              IriRef("http://www.knora.org/ontology/0001/something#Something".toClassRef),
              IriRef("http://www.knora.org/ontology/0001/anything#BlueThing".toClassRef),
              IriRef("http://www.knora.org/ontology/0001/anything#Thing".toClassRef),
              IriRef("http://www.knora.org/ontology/0001/anything#ThingWithSeqnum".toClassRef),
            ),
          ),
          StatementPattern(
            QueryVariable("foo"),
            IriRef("http://www.w3.org/1999/02/22-rdf-syntax-ns#type".toClassRef),
            QueryVariable("foo__resTypes__5e1b183d"),
          ),
        )
        ontologyInferencer(
          _.transformStatementInWhere(
            statementPattern = typeStatement,
            simulateInference = true,
          ),
        ).map(expandedStatements => assertTrue(expandedStatements == expected))
      },
      test("create a values pattern to simulate RDF inference for a property, if there are known subproperties") {
        val hasValueStatement =
          StatementPattern(
            subj = QueryVariable("foo"),
            pred = IriRef(hasOtherThingIRI),
            obj = QueryVariable("text"),
          )
        val expected = List(
          ValuesPattern(
            QueryVariable("foo__subProp__ff4c495b"),
            Set(
              IriRef("http://www.knora.org/ontology/0001/something#hasOtherSomething".toPropertyRef),
              IriRef("http://www.knora.org/ontology/0001/anything#hasOtherThing".toPropertyRef),
              IriRef("http://www.knora.org/ontology/0001/anything#hasBlueThing".toPropertyRef),
            ),
          ),
          StatementPattern(QueryVariable("foo"), QueryVariable("foo__subProp__ff4c495b"), QueryVariable("text")),
        )
        ontologyInferencer(
          _.transformStatementInWhere(
            statementPattern = hasValueStatement,
            simulateInference = true,
          ),
        ).map(expandedStatements => assertTrue(expandedStatements == expected))
      },
    ),
  )
}
