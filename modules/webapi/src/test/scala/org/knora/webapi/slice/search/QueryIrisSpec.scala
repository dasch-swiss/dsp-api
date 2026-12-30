/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.search

import org.junit.runner.RunWith
import zio.test.*

import scala.compiletime.testing.Error
import scala.compiletime.testing.typeCheckErrors
import scala.language.strictEquality

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.messages.util.search.gravsearch.transformers.SparqlIriTranslation.toSparqlIris
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.IndividualIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.search.TestQueryIris.toDataIri
import org.knora.webapi.slice.search.TestQueryIris.toQueryIri

@RunWith(classOf[DspZTestJUnitRunner])
class QueryIrisSpec extends ZIOSpecDefault {

  private val simple    = "http://api.knora.org/ontology/knora-api/simple/v2#"
  private val complex   = "http://api.knora.org/ontology/knora-api/v2#"
  private val anything  = "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  private val internal  = "http://www.knora.org/ontology/0001/anything#"
  private val dataIri   = "http://rdfh.ch/0001/a-thing"
  private val foaf      = "http://xmlns.com/foaf/0.1/Person"
  private val xsdString = "http://www.w3.org/2001/XMLSchema#string"
  private val thing     = QueryVariable("thing")

  private object WithSmartIri {
    case class IriRef(iri: SmartIri, propertyPathOperator: Option[Char] = None)
  }

  private val reading = suite("QueryIri.read")(
    test("keeps every IRI as it was sent, also where its definition has another IRI in the schema") {
      val iris = List(
        simple + "TextValue",
        simple + "StillImageFileValue",
        simple + "File",
        simple + "arkUrl",
        simple + "objectType",
        complex + "objectType",
        complex + "arkUrl",
        anything + "Thing",
        dataIri,
        foaf,
        xsdString,
      )
      assertTrue(iris.forall(iri => iri.toQueryIri.value == iri))
    },
    test("rejects the IRI of an ontology, an internal IRI and text that is no IRI") {
      val iris = List("http://0.0.0.0:3333/ontology/0001/anything/v2", internal + "Thing", "not an IRI")
      assertTrue(iris.forall(QueryIri.read(_, TestQueryIris.converter).isLeft))
    },
    test("a definition belongs to one schema, data and external IRIs to both") {
      assertTrue(
        QueryIri.isInSchema((simple + "Resource").toQueryIri, ApiV2Simple),
        !QueryIri.isInSchema((simple + "Resource").toQueryIri, ApiV2Complex),
        List(dataIri, foaf).forall(iri => QueryIri.isInSchema(iri.toQueryIri, ApiV2Simple)),
        List(dataIri, foaf).forall(iri => QueryIri.isInSchema(iri.toQueryIri, ApiV2Complex)),
      )
    },
    test("a set of IRIs iterates in the order of the set of SmartIris of the same IRIs") {
      val iris =
        (1 to 200).map(i => s"${anything}hasProperty$i") ++ (1 to 50).map(i => s"http://rdfh.ch/0001/r$i") :+ foaf
      val typed = iris.map(iri => IriRef(iri.toQueryIri): Entity[QueryIri]).toSet
      val smart = iris.map(TestStringFormatter.instance.toSmartIri(_)).map(WithSmartIri.IriRef(_)).toSet
      assertTrue(typed.toSeq.map(_.asText) == smart.toSeq.map(it => s"<${it.iri}>"))
    },
  )

  private val translating = suite("SparqlIriTranslation")(
    test("the position in a statement decides which kind of definition an IRI names") {
      val typeStatement  = StatementPattern(thing, IriRef(KnownIris.Rdf.Type), IriRef((anything + "Thing").toQueryIri))
      val valueStatement =
        StatementPattern(IriRef(dataIri.toQueryIri), IriRef((anything + "hasText").toQueryIri), QueryVariable("text"))
      val individual =
        StatementPattern(thing, IriRef((anything + "hasText").toQueryIri), IriRef((anything + "X").toQueryIri))
      assertTrue(
        toSparqlIris(typeStatement) ==
          StatementPattern(thing, IriRef(KnownIris.Rdf.Type), IriRef(ClassIri.unsafeFrom(internal + "Thing"))),
        toSparqlIris(valueStatement) == StatementPattern[SparqlIri](
          IriRef(dataIri.toDataIri),
          IriRef(PropertyIri.unsafeFrom(internal + "hasText")),
          QueryVariable("text"),
        ),
        toSparqlIris(individual).obj == IriRef(IndividualIri.unsafeFrom(internal + "X")),
      )
    },
    test("simple-schema IRIs that are defined under another IRI there keep their own internal IRI") {
      val statement =
        StatementPattern(thing, IriRef(KnownIris.Rdf.Type), IriRef((simple + "StillImageFileValue").toQueryIri))
      assertTrue(
        toSparqlIris(statement).toSparql ==
          "?thing <http://www.w3.org/1999/02/22-rdf-syntax-ns#type> <http://www.knora.org/ontology/knora-base#StillImageFileValue> .\n",
      )
    },
    test("no API IRI is left in an expression, neither in a literal nor in a function call") {
      val expression = CompareExpression(
        FunctionCallExpression(IriRef((complex + "toSimpleDate").toQueryIri), Seq(thing)),
        CompareExpressionOperator.EQUALS,
        XsdLiteral("GREGORIAN:1500", (simple + "Date").toQueryIri),
      )
      assertTrue(expression.asText.contains("/v2#"), !toSparqlIris(expression).toSparql.contains("/v2#"))
    },
  )

  private def isTypeMismatch(error: Error): Boolean = error.message.contains("Required: ")

  private val guarantee = suite("a query that has not been translated")(
    test("cannot be rendered as SPARQL") {
      val query = TestQueryIris.parseQuery(
        s"""CONSTRUCT { ?thing <${simple}isMainResource> true . }
           |WHERE { ?thing a <${simple}Resource> . }""".stripMargin,
      )
      val untranslated = typeCheckErrors("query.toSparql")
      assertTrue(query.asText.nonEmpty, untranslated.exists(_.message.contains("Cannot prove")))
    },
    test("cannot contain a pattern that only the translation to SPARQL makes") {
      val statement = StatementPattern(thing, IriRef((anything + "hasText").toQueryIri), QueryVariable("text"))
      assertTrue(
        statement.asText.nonEmpty,
        typeCheckErrors("GroupPattern(Seq(statement))").exists(isTypeMismatch),
        typeCheckErrors("SubSelectPattern(thing, Seq(statement))").exists(isTypeMismatch),
        typeCheckErrors("ValuesPattern(thing, Set(IriRef((anything + \"Thing\").toQueryIri)))").exists(isTypeMismatch),
      )
    },
  )

  override def spec: Spec[TestEnvironment, Any] = suite("Gravsearch IRIs")(reading, translating, guarantee)
}
