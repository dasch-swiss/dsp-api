/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.prequery

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.messages.util.search.gravsearch.prequery.LuceneScopeInference.Derived
import org.knora.webapi.messages.util.search.gravsearch.prequery.LuceneScopeInference.Scope
import org.knora.webapi.messages.util.search.gravsearch.prequery.LuceneScopeInference.Source
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.DataIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.search.DataGraphs
import org.knora.webapi.slice.search.QueriedEntity
import org.knora.webapi.slice.search.QueryIri
import org.knora.webapi.slice.search.TestQueryIris.toQueryIri

@RunWith(classOf[DspZTestJUnitRunner])
class LuceneScopeInferenceSpec extends ZIOSpecDefault {

  private val mainRes = QueryVariable("mainRes")
  private val other   = QueryVariable("other")

  private val anythingGraph   = InternalIri("http://www.knora.org/data/0001/anything")
  private val incunabulaGraph = InternalIri("http://www.knora.org/data/0803/incunabula")

  private val thing     = IriRef("http://0.0.0.0:3333/ontology/0001/anything/simple/v2#Thing".toQueryIri)
  private val blueThing = IriRef("http://0.0.0.0:3333/ontology/0001/anything/simple/v2#BlueThing".toQueryIri)
  private val book      = IriRef("http://0.0.0.0:3333/ontology/0803/incunabula/simple/v2#book".toQueryIri)
  private val resource  = IriRef("http://api.knora.org/ontology/knora-api/simple/v2#Resource".toQueryIri)

  private val rdfType = IriRef(KnownIris.Rdf.Type)
  private val hasText = IriRef("http://0.0.0.0:3333/ontology/0001/anything/simple/v2#hasText".toQueryIri)

  // Classes of a made-up ontology, each in its own graph, more of them than maxInferredGraphs.
  private val manyClasses = (0 to LuceneScopeInference.maxInferredGraphs + 4).map { i =>
    IriRef(s"http://0.0.0.0:3333/ontology/0001/many/simple/v2#C$i".toQueryIri) ->
      InternalIri(s"http://www.knora.org/data/0001/g$i")
  }

  private val classGraphs: Map[IriRef[QueryIri], InternalIri] =
    Map(thing -> anythingGraph, blueThing -> anythingGraph, book -> incunabulaGraph) ++ manyClasses

  private val classRefGraphs: Map[ClassRef, InternalIri] =
    classGraphs.map((cls, graph) => classRef(cls) -> graph)

  private def classRef(cls: IriRef[QueryIri]): ClassRef = cls.iri match {
    case entity: QueriedEntity    => entity.asClass
    case externalIri: ExternalIri => externalIri
    case dataIri: DataIri         => throw IllegalArgumentException(s"$dataIri is not a class")
  }

  private def typed(cls: IriRef[QueryIri], variable: QueryVariable = mainRes) = StatementPattern(variable, rdfType, cls)

  private val matchFulltext = FilterPattern(
    FunctionCallExpression(
      IriRef(OntologyConstants.KnoraApiV2Complex.MatchFulltextFunction.toQueryIri),
      Seq(mainRes, XsdLiteral("term", KnownIris.Xsd.String)),
    ),
  )

  private def infer(patterns: QueryPattern[QueryIri]*): Scope =
    LuceneScopeInference.infer(patterns, mainRes, classRefGraphs.get)

  private def graphs(first: InternalIri, rest: InternalIri*) = Scope.Graphs(DataGraphs(first, rest*))

  private val ruleTable = suite("one case per row of the rule table")(
    test("a top-level project class scopes to its project's graph") {
      assertTrue(infer(typed(thing), matchFulltext) == graphs(anythingGraph))
    },
    test("a UNION whose every branch types the main resource scopes to the union of the branches' graphs") {
      assertTrue(
        infer(UnionPattern(Seq(Seq(typed(thing)), Seq(typed(book)))), matchFulltext) ==
          graphs(anythingGraph, incunabulaGraph),
      )
    },
    test("two top-level classes of different projects intersect to the empty scope") {
      assertTrue(infer(typed(thing), typed(book)) == Scope.Empty)
    },
    test("a type only inside OPTIONAL, MINUS or FILTER NOT EXISTS restricts nothing") {
      assertTrue(
        infer(OptionalPattern(Seq(typed(thing))), matchFulltext) == Scope.Unscoped,
        infer(MinusPattern(Seq(typed(thing))), matchFulltext) == Scope.Unscoped,
        infer(FilterNotExistsPattern(Seq(typed(thing))), matchFulltext) == Scope.Unscoped,
      )
    },
    test("a built-in class leaves the query unscoped") {
      assertTrue(infer(typed(resource)) == Scope.Unscoped)
    },
    test("a type variable leaves the query unscoped") {
      assertTrue(infer(StatementPattern(mainRes, rdfType, QueryVariable("t"))) == Scope.Unscoped)
    },
    test("limitToProject intersects with the inferred scope") {
      val union = infer(UnionPattern(Seq(Seq(typed(thing)), Seq(typed(book)))))
      assertTrue(
        LuceneScopeInference.combine(Some(anythingGraph), union) == Derived(graphs(anythingGraph), Source.Both),
        LuceneScopeInference.combine(Some(incunabulaGraph), graphs(anythingGraph)) == Derived(Scope.Empty, Source.Both),
        LuceneScopeInference.combine(Some(anythingGraph), Scope.Empty) == Derived(Scope.Empty, Source.Both),
        LuceneScopeInference.combine(Some(anythingGraph), Scope.Unscoped) ==
          Derived(graphs(anythingGraph), Source.LimitToProject),
        LuceneScopeInference.combine(None, union) == Derived(union, Source.Inferred),
        LuceneScopeInference.combine(None, Scope.Unscoped) == Derived(Scope.Unscoped, Source.NoRestriction),
      )
    },
  )

  private val lattice = suite("the lattice")(
    test("a project class together with a built-in class scopes to the project class") {
      assertTrue(infer(typed(thing), typed(resource)) == graphs(anythingGraph))
    },
    test("two classes of the same project keep the project's graph") {
      assertTrue(infer(typed(thing), typed(blueThing)) == graphs(anythingGraph))
    },
    test("a UNION with one branch that does not type the main resource is unscoped") {
      val untypedBranch = Seq(StatementPattern(mainRes, hasText, QueryVariable("text")))
      assertTrue(infer(UnionPattern(Seq(Seq(typed(thing)), untypedBranch))) == Scope.Unscoped)
    },
    test("a UNION with one branch typed by a built-in class is unscoped") {
      assertTrue(infer(UnionPattern(Seq(Seq(typed(thing)), Seq(typed(resource))))) == Scope.Unscoped)
    },
    test("a nested UNION in a branch's own top level types the main resource in every branch") {
      val nested = UnionPattern(Seq(Seq(typed(blueThing)), Seq(typed(book))))
      assertTrue(
        infer(UnionPattern(Seq(Seq(typed(thing)), Seq(nested)))) == graphs(anythingGraph, incunabulaGraph),
      )
    },
    test("a UNION intersects with a top-level type") {
      assertTrue(infer(typed(book), UnionPattern(Seq(Seq(typed(thing)), Seq(typed(book))))) == graphs(incunabulaGraph))
    },
    test("a matchFulltext inside a UNION branch is scoped by the type at top level") {
      val union = UnionPattern(Seq(Seq(matchFulltext), Seq(StatementPattern(mainRes, hasText, QueryVariable("t")))))
      assertTrue(infer(typed(thing), union) == graphs(anythingGraph))
    },
    test("a variable other than the main resource typed with a project class gives no scope") {
      assertTrue(infer(typed(thing, other), matchFulltext) == Scope.Unscoped)
    },
    test("a class the resolver does not know gives no scope") {
      val unknown = IriRef("http://0.0.0.0:3333/ontology/0001/anything/simple/v2#NoSuchClass".toQueryIri)
      assertTrue(infer(typed(unknown)) == Scope.Unscoped)
    },
    test("more than maxInferredGraphs graphs is unscoped, exactly maxInferredGraphs is scoped") {
      def unionOf(n: Int) = UnionPattern(manyClasses.take(n).map((cls, _) => Seq(typed(cls))))
      assertTrue(
        infer(unionOf(LuceneScopeInference.maxInferredGraphs + 1)) == Scope.Unscoped,
        infer(unionOf(LuceneScopeInference.maxInferredGraphs)).isInstanceOf[Scope.Graphs],
      )
    },
  )

  private val classes = suite("mainResourceClasses")(
    test("collects the main resource's classes where infer reads them, and no other variable's") {
      val where = Seq(
        typed(thing),
        typed(book, other),
        UnionPattern(Seq(Seq(typed(blueThing)), Seq(OptionalPattern(Seq(typed(resource)))))),
        typed(manyClasses.head._1),
        MinusPattern(Seq(typed(manyClasses.last._1))),
      )
      assertTrue(
        LuceneScopeInference.mainResourceClasses(where, mainRes) == Set(
          classRef(thing),
          classRef(blueThing),
          classRef(manyClasses.head._1),
        ),
      )
    },
  )

  override def spec: Spec[TestEnvironment, Any] = suite("LuceneScopeInference")(ruleTable, lattice, classes)
}
