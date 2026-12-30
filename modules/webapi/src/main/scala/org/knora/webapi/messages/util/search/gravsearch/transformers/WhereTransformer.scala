/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.transformers

import zio.*

import scala.language.strictEquality

import org.knora.webapi.messages.util.search.FilterPattern
import org.knora.webapi.messages.util.search.OrderCriterion
import org.knora.webapi.messages.util.search.QueryPattern
import org.knora.webapi.messages.util.search.StatementPattern
import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.search.SparqlIri

trait WhereTransformer[I <: StringValue] {

  /**
   * Optimises query patterns. Does not recurse. Must be called before `transformStatementInWhere`,
   * because optimisation might remove statements that would otherwise be expanded by `transformStatementInWhere`.
   *
   * @param patterns the query patterns to be optimised.
   * @return the optimised query patterns.
   */
  def optimiseQueryPatterns(patterns: Seq[QueryPattern[I]]): Task[Seq[QueryPattern[I]]]

  /**
   * Called before entering a UNION block.
   */
  def enteringUnionBlock(): Task[Unit]

  /**
   * Called before leaving a UNION block.
   */
  def leavingUnionBlock(): Task[Unit]

  /**
   * Transforms a [[StatementPattern]] in a WHERE clause into zero or more query patterns.
   *
   * @param statementPattern           the statement to be transformed.
   * @param inputOrderBy               the ORDER BY clause in the input query.
   * @param limitInferenceToOntologies a set of ontology IRIs, to which the simulated inference will be limited. If `None`, all possible inference will be done.
   * @return the result of the transformation.
   */
  def transformStatementInWhere(
    statementPattern: StatementPattern[I],
    inputOrderBy: Seq[OrderCriterion],
    limitInferenceToOntologies: Option[Set[OntologyIri]] = None,
  ): Task[Seq[QueryPattern[SparqlIri]]]

  /**
   * Transforms a [[FilterPattern]] in a WHERE clause into zero or more query patterns.
   *
   * @param filterPattern the filter to be transformed.
   * @return the result of the transformation.
   */
  def transformFilter(filterPattern: FilterPattern[I]): Task[Seq[QueryPattern[SparqlIri]]]

  def transformOther(pattern: QueryPattern[I]): Task[Seq[QueryPattern[SparqlIri]]]
}
