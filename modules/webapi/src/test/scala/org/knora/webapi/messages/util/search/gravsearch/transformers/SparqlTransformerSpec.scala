/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.transformers

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.search.SparqlIri
import org.knora.webapi.slice.search.TestQueryIris.toClassRef
import org.knora.webapi.slice.search.TestQueryIris.toDataIri
import org.knora.webapi.slice.search.TestQueryIris.toPropertyRef

@RunWith(classOf[DspZTestJUnitRunner])
class SparqlTransformerSpec extends ZIOSpecDefault {

  private val thingIRI         = "http://www.knora.org/ontology/0001/anything#Thing".toClassRef
  private val hasOtherThingIRI = "http://www.knora.org/ontology/0001/anything#hasOtherThing".toPropertyRef
  private val hasTextIRI       = "http://www.knora.org/ontology/0001/anything#hasText".toPropertyRef

  override val spec = suite("SparqlTransformer")(
    test("create a syntactically valid base name from a given variable") {
      val baseName = SparqlTransformer.escapeEntityForVariable(QueryVariable("book"))
      assertTrue(baseName == "book")
    },
    test("create a syntactically valid base name from a given data IRI") {
      val baseName = SparqlTransformer.escapeEntityForVariable(IriRef("http://rdfh.ch/users/91e19f1e01".toDataIri))
      assertTrue(baseName == "httprdfhchusers91e19f1e01")
    },
    test("create a syntactically valid base name from a given ontology IRI") {
      val baseName = SparqlTransformer.escapeEntityForVariable(
        IriRef("http://www.knora.org/ontology/0803/incunabula#book".toPropertyRef),
      )
      assertTrue(baseName == "httpwwwknoraorgontology0803incunabulabook")
    },
    test("create a syntactically valid base name from a given string literal") {
      val baseName =
        SparqlTransformer.escapeEntityForVariable(XsdLiteral("dumm", KnownIris.Xsd.String))
      assertTrue(baseName == "dumm")
    },
    test("create a unique variable name based on an entity and a property") {
      val generatedQueryVar =
        SparqlTransformer.createUniqueVariableNameFromEntityAndProperty(
          QueryVariable("linkingProp1"),
          OntologyConstants.KnoraBase.HasLinkToValue,
        )
      assertTrue(generatedQueryVar == QueryVariable("linkingProp1__hasLinkToValue"))
    },
    test("optimise knora-base:isDeleted") {
      val typeStatement: StatementPattern[SparqlIri] = StatementPattern(
        subj = QueryVariable("foo"),
        pred = IriRef(KnownIris.Rdf.Type),
        obj = IriRef(thingIRI),
      )
      val isDeletedStatement: StatementPattern[SparqlIri] = StatementPattern(
        subj = QueryVariable("foo"),
        pred = IriRef(KnownIris.KnoraBase.IsDeleted),
        obj = XsdLiteral(value = "false", datatype = KnownIris.Xsd.Boolean),
      )
      val linkStatement: StatementPattern[SparqlIri] = StatementPattern(
        subj = QueryVariable("foo"),
        pred = IriRef(hasOtherThingIRI),
        obj = IriRef("http://rdfh.ch/0001/a-thing".toDataIri),
      )
      val patterns: Seq[StatementPattern[SparqlIri]] = Seq(
        typeStatement,
        isDeletedStatement,
        linkStatement,
      )
      val optimisedPatterns = SparqlTransformer.optimiseIsDeletedWithFilter(patterns)
      val expectedPatterns  = Seq(
        typeStatement,
        linkStatement,
        FilterNotExistsPattern(
          Seq(
            StatementPattern(
              subj = QueryVariable("foo"),
              pred = IriRef(KnownIris.KnoraBase.IsDeleted),
              obj = XsdLiteral(value = "true", datatype = KnownIris.Xsd.Boolean),
            ),
          ),
        ),
      )
      assertTrue(optimisedPatterns == expectedPatterns)
    },
    test("create an inference variable whose name is a valid SPARQL VARNAME even for an illegal-character object") {
      val statement: StatementPattern[SparqlIri] = StatementPattern(
        subj = QueryVariable("foo"),
        pred = IriRef(hasTextIRI),
        obj = XsdLiteral(value = "(DE-588)118531379", datatype = KnownIris.Xsd.String),
      )
      val generatedQueryVar = SparqlTransformer.createInferenceVariable(statement, "resTypes")
      assertTrue(generatedQueryVar.variableName.matches("^[A-Za-z0-9_]+$"))
    },
    test("create different inference variables for statements colliding under escapeEntityForVariable") {
      val statementA: StatementPattern[SparqlIri] = StatementPattern(
        subj = IriRef("http://www.knora.org/ontology/0001/ab#cd".toPropertyRef),
        pred = IriRef(KnownIris.Rdf.Type),
        obj = IriRef(thingIRI),
      )
      val statementB: StatementPattern[SparqlIri] = StatementPattern(
        subj = IriRef("http://www.knora.org/ontology/0001/abc#d".toPropertyRef),
        pred = IriRef(KnownIris.Rdf.Type),
        obj = IriRef(thingIRI),
      )
      val varA = SparqlTransformer.createInferenceVariable(statementA, "resTypes")
      val varB = SparqlTransformer.createInferenceVariable(statementB, "resTypes")
      assertTrue(varA != varB)
    },
    test("create the same inference variable for the same statement") {
      val statement: StatementPattern[SparqlIri] = StatementPattern(
        subj = QueryVariable("foo"),
        pred = IriRef(KnownIris.Rdf.Type),
        obj = IriRef(thingIRI),
      )
      val varA = SparqlTransformer.createInferenceVariable(statement, "resTypes")
      val varB = SparqlTransformer.createInferenceVariable(statement, "resTypes")
      assertTrue(varA == varB)
    },
  )
}
