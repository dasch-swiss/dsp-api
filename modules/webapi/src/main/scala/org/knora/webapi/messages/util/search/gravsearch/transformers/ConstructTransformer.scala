/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.transformers

import zio.*

import scala.language.strictEquality

import org.knora.webapi.messages.util.search.*
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.search.SparqlIri
final case class ConstructTransformer(inferencer: OntologyInferencer) {

  /**
   * Transforms a CONSTRUCT query, by applying opimization and inference.
   *
   * @param inputQuery                 the query to be transformed.
   * @param limitInferenceToOntologies a set of ontology IRIs, to which the simulated inference will be limited. If `None`, all possible inference will be done.
   * @return the transformed query.
   */
  def transform(
    inputQuery: ConstructQuery[SparqlIri],
    limitInferenceToOntologies: Option[Set[OntologyIri]] = None,
  ): Task[ConstructQuery[SparqlIri]] =
    for {
      patterns <- optimizeAndTransformPatterns(inputQuery.whereClause.patterns, limitInferenceToOntologies)
    } yield inputQuery.copy(whereClause = WhereClause(patterns))

  /**
   * The main-query (CONSTRUCT) path deliberately has no pattern-ordering pass: no `BindPattern`, no Lucene
   * `text:query` statement and no `GroupPattern` / `SubSelectPattern` / `GraphPattern` can reach it, because those
   * are introduced only by the prequery generator. Ordering for the prequery lives in `PrequeryPatternOrdering`.
   */
  private def optimizeAndTransformPatterns(
    patterns: Seq[QueryPattern[SparqlIri]],
    limit: Option[Set[OntologyIri]],
  ): Task[Seq[QueryPattern[SparqlIri]]] = for {
    optimisedPatterns <-
      ZIO.attempt(SparqlTransformer.optimiseIsDeletedWithFilter(patterns))
    transformedPatterns <- ZIO.foreach(optimisedPatterns)(transformPattern(_, limit))
  } yield transformedPatterns.flatten

  private def transformPattern(
    pattern: QueryPattern[SparqlIri],
    limit: Option[Set[OntologyIri]],
  ): Task[Seq[QueryPattern[SparqlIri]]] =
    pattern match {
      case statementPattern: StatementPattern[SparqlIri] =>
        inferencer.transformStatementInWhere(
          statementPattern = statementPattern,
          simulateInference = true,
          limitInferenceToOntologies = limit,
        )
      case FilterNotExistsPattern(patterns) => transformInner(patterns, limit, FilterNotExistsPattern.apply)
      case MinusPattern(patterns)           => transformInner(patterns, limit, MinusPattern.apply)
      case OptionalPattern(patterns)        => transformInner(patterns, limit, OptionalPattern.apply)
      case UnionPattern(blocks)             =>
        ZIO.foreach(blocks)(optimizeAndTransformPatterns(_, limit)).map(block => Seq(UnionPattern(block)))
      case pattern: QueryPattern[SparqlIri] => ZIO.succeed(Seq(pattern))
    }

  private def transformInner[Outer <: QueryPattern[SparqlIri]](
    inner: Seq[QueryPattern[SparqlIri]],
    limit: Option[Set[OntologyIri]],
    outer: Seq[QueryPattern[SparqlIri]] => Outer,
  ): Task[Seq[Outer]] =
    ZIO.foreach(inner)(transformPattern(_, limit)).map(t => Seq(outer.apply(t.flatten)))

}

object ConstructTransformer {
  val layer: URLayer[OntologyInferencer, ConstructTransformer] =
    ZLayer.fromFunction(ConstructTransformer.apply)
}
