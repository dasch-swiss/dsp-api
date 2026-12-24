/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi

import org.apache.jena.query.QueryFactory
import org.apache.jena.sparql.algebra.Algebra
import org.apache.jena.sparql.algebra.Op
import org.apache.jena.sparql.algebra.OpVisitorBase
import org.apache.jena.sparql.algebra.OpWalker
import org.apache.jena.sparql.algebra.op.Op1
import org.apache.jena.sparql.algebra.op.Op2
import org.apache.jena.sparql.algebra.op.OpBGP
import org.apache.jena.sparql.algebra.op.OpFilter
import org.apache.jena.sparql.algebra.op.OpLateral
import org.apache.jena.sparql.algebra.op.OpLeftJoin
import org.apache.jena.sparql.algebra.op.OpN
import org.apache.jena.sparql.expr.E_NotExists
import org.apache.jena.sparql.expr.Expr
import org.junit.runner.RunWith
import zio.test.*

import scala.jdk.CollectionConverters.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.util.search.IriRef
import org.knora.webapi.messages.util.search.gravsearch.mainquery.GravsearchMainQueryGenerator
import org.knora.webapi.slice.resources.repo.GetResourcePropertiesAndValuesQuery
import org.knora.webapi.slice.resources.repo.SearchResultResourcesQuery

/**
 * Guards the placement rule of [[StandoffLink]] against the optimizer: the NOT EXISTS filter must be applied to
 * the link scan alone, not to the join with the standoff node properties, and it must not turn the values
 * OPTIONAL into a left join that is evaluated for every resource in the store.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class StandoffLinkAlgebraSpec extends ZIOSpecDefault {

  private given StringFormatter = TestStringFormatter.instance

  private val valueHasStandoff = OntologyConstants.KnoraBase.ValueHasStandoff

  private def isStoredXmlCheck(expr: Expr): Boolean =
    expr.isInstanceOf[E_NotExists] && expr.toString.contains("valueHasXml")

  /** The sub-operators of every `FILTER NOT EXISTS` on `valueHasXml` in the optimized algebra of the query. */
  private def notExistsFilterSubOps(sparql: String): List[Op] = {
    val optimized = Algebra.optimize(Algebra.compile(QueryFactory.create(sparql)))
    val found     = scala.collection.mutable.ListBuffer.empty[Op]
    OpWalker.walk(
      optimized,
      new OpVisitorBase {
        override def visit(opFilter: OpFilter): Unit =
          if (opFilter.getExprs.getList.asScala.exists(isStoredXmlCheck)) found += opFilter.getSubOp
      },
    )
    found.toList
  }

  private def optimized(sparql: String): Op = Algebra.optimize(Algebra.compile(QueryFactory.create(sparql)))

  private def containsStoredXmlCheck(op: Op): Boolean = {
    var found = false
    OpWalker.walk(
      op,
      new OpVisitorBase {
        override def visit(opFilter: OpFilter): Unit =
          if (opFilter.getExprs.getList.asScala.exists(isStoredXmlCheck)) found = true
      },
    )
    found
  }

  /**
   * The left joins outside a LATERAL whose right side holds the stored-XML check. Jena evaluates the right side
   * of such a join on its own, without the resource bound from the left side, so it reads the values of every
   * resource in the store. Inside a LATERAL the right side is evaluated once per row of the left side.
   */
  private def uncorrelatedLeftJoins(op: Op, inLateral: Boolean = false): Int = op match {
    case lateral: OpLateral =>
      uncorrelatedLeftJoins(lateral.getLeft, inLateral) + uncorrelatedLeftJoins(lateral.getRight, inLateral = true)
    case leftJoin: OpLeftJoin =>
      val here = if (!inLateral && containsStoredXmlCheck(leftJoin.getRight)) 1 else 0
      here + uncorrelatedLeftJoins(leftJoin.getLeft, inLateral) + uncorrelatedLeftJoins(leftJoin.getRight, inLateral)
    case op2: Op2 => uncorrelatedLeftJoins(op2.getLeft, inLateral) + uncorrelatedLeftJoins(op2.getRight, inLateral)
    case op1: Op1 => uncorrelatedLeftJoins(op1.getSubOp, inLateral)
    case opN: OpN => opN.getElements.asScala.map(uncorrelatedLeftJoins(_, inLateral)).sum
    case _        => 0
  }

  private def isOnlyTheLinkTriple(op: Op): Boolean = op match {
    case bgp: OpBGP =>
      val triples = bgp.getPattern.getList.asScala.toList
      triples.size == 1 && triples.head.getPredicate.getURI == valueHasStandoff
    case _ => false
  }

  private val getResourcePropertiesAndValues: String =
    GetResourcePropertiesAndValuesQuery
      .build(
        resourceIris = Seq("http://rdfh.ch/0001/resource1"),
        preview = false,
        withDeleted = false,
        standoff = StandoffSelection.OnlyWithoutStoredXml,
      )
      .sparql

  private val versionedResourcePropertiesAndValues: String =
    GetResourcePropertiesAndValuesQuery
      .build(
        resourceIris = Seq("http://rdfh.ch/0001/resource1"),
        preview = false,
        withDeleted = false,
        standoff = StandoffSelection.OnlyWithoutStoredXml,
        maybeVersionDate = Some(java.time.Instant.parse("2026-01-01T00:00:00Z")),
      )
      .sparql

  private val searchResultResources: String =
    SearchResultResourcesQuery
      .build(Seq("http://rdfh.ch/0001/resource1"), StandoffSelection.OnlyWithoutStoredXml)
      .sparql

  private val gravsearchMainQuery: String =
    GravsearchMainQueryGenerator
      .createMainQuery(
        Set(IriRef("http://rdfh.ch/0001/resource1".toSmartIri)),
        Set.empty,
        Set("http://rdfh.ch/0001/resource1/values/value1"),
        StandoffSelection.OnlyWithoutStoredXml,
      )
      .toSparql

  val spec: Spec[Any, Nothing] = suite("StandoffLink optimized algebra")(
    test("GetResourcePropertiesAndValuesQuery filters the link scan alone") {
      val subOps = notExistsFilterSubOps(getResourcePropertiesAndValues)
      assertTrue(subOps.size == 1, subOps.forall(isOnlyTheLinkTriple))
    },
    test("GravsearchMainQueryGenerator filters the link scan alone") {
      val subOps = notExistsFilterSubOps(gravsearchMainQuery)
      assertTrue(subOps.size == 1, subOps.forall(isOnlyTheLinkTriple))
    },
    test("GetResourcePropertiesAndValuesQuery keeps the values OPTIONAL correlated with the resource") {
      assertTrue(uncorrelatedLeftJoins(optimized(getResourcePropertiesAndValues)) == 0)
    },
    test("the versioned GetResourcePropertiesAndValuesQuery keeps the values OPTIONAL correlated with the resource") {
      assertTrue(uncorrelatedLeftJoins(optimized(versionedResourcePropertiesAndValues)) == 0)
    },
    test("SearchResultResourcesQuery keeps the values OPTIONAL correlated with the resource") {
      assertTrue(uncorrelatedLeftJoins(optimized(searchResultResources)) == 0)
    },
    test("GravsearchMainQueryGenerator keeps the values OPTIONAL correlated with the resource") {
      assertTrue(uncorrelatedLeftJoins(optimized(gravsearchMainQuery)) == 0)
    },
  )
}
