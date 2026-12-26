/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search

import zio.*

import scala.language.strictEquality

import dsp.errors.AssertionException
import dsp.errors.GravsearchOptimizationException
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.search.gravsearch.prequery.AbstractPrequeryGenerator
import org.knora.webapi.messages.util.search.gravsearch.transformers.PrequeryPatternOrdering
import org.knora.webapi.messages.util.search.gravsearch.transformers.SelectTransformer
import org.knora.webapi.messages.util.search.gravsearch.transformers.SparqlIriTranslation
import org.knora.webapi.messages.util.search.gravsearch.transformers.WhereTransformer
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.search.QueryIri
import org.knora.webapi.slice.search.SparqlIri

/**
 * A trait for classes that visit statements and filters in WHERE clauses, accumulating some result.
 *
 * @tparam Acc the type of the accumulator.
 */
trait WhereVisitor[Acc] {

  /**
   * Visits a statement in a WHERE clause.
   *
   * @param statementPattern the pattern to be visited.
   * @param acc              the accumulator.
   * @return the accumulator.
   */
  def visitStatementInWhere(statementPattern: StatementPattern[QueryIri], acc: Acc): Acc

  /**
   * Visits a FILTER in a WHERE clause.
   *
   * @param filterPattern the pattern to be visited.
   * @param acc           the accumulator.
   * @return the accumulator.
   */
  def visitFilter(filterPattern: FilterPattern[QueryIri], acc: Acc): Acc
}

/**
 * Returned by `ConstructToSelectTransformer.getOrderBy` to represent a transformed ORDER BY as well
 * as any additional statement patterns that should be added to the WHERE clause to support the ORDER BY.
 *
 * @param statementPatterns any additional WHERE clause statements required by the ORDER BY.
 * @param orderBy           the ORDER BY criteria.
 */
case class TransformedOrderBy(
  statementPatterns: Seq[StatementPattern[SparqlIri]] = Vector.empty,
  orderBy: Seq[OrderCriterion] = Vector.empty[OrderCriterion],
)

/**
 * Assists in the transformation of CONSTRUCT queries by traversing the query, delegating work to a [[AbstractPrequeryGenerator]].
 */
final class QueryTraverser {

  /**
   * Traverses a WHERE clause, delegating transformation tasks to a [[WhereTransformer]], and returns the transformed query patterns.
   *
   * @param patterns                   the input query patterns.
   * @param inputOrderBy               the ORDER BY expression in the input query.
   * @param whereTransformer           a [[WhereTransformer]].
   * @param limitInferenceToOntologies a set of ontology IRIs, to which the simulated inference will be limited. If `None`, all possible inference will be done.
   * @return the transformed query patterns.
   */
  private def transformWherePatterns[I <: StringValue](
    patterns: Seq[QueryPattern[I]],
    inputOrderBy: Seq[OrderCriterion],
    whereTransformer: WhereTransformer[I],
    limitInferenceToOntologies: Option[Set[OntologyIri]],
  ): Task[Seq[QueryPattern[SparqlIri]]] =
    for {
      // Optimization has to be called before WhereTransformer.transformStatementInWhere,
      // because optimisation might remove statements that would otherwise be expanded by transformStatementInWhere.
      optimisedPatterns   <- whereTransformer.optimiseQueryPatterns(patterns)
      transformedPatterns <- ZIO.foreach(optimisedPatterns) {
                               case statementPattern: StatementPattern[I] =>
                                 whereTransformer.transformStatementInWhere(
                                   statementPattern = statementPattern,
                                   inputOrderBy = inputOrderBy,
                                   limitInferenceToOntologies = limitInferenceToOntologies,
                                 )

                               case filterPattern: FilterPattern[I] =>
                                 whereTransformer.transformFilter(filterPattern)

                               case filterNotExistsPattern: FilterNotExistsPattern[I] =>
                                 transformWherePatterns(
                                   patterns = filterNotExistsPattern.patterns,
                                   whereTransformer = whereTransformer,
                                   inputOrderBy = inputOrderBy,
                                   limitInferenceToOntologies = limitInferenceToOntologies,
                                 ).map(patterns => Seq(FilterNotExistsPattern(patterns)))

                               case minusPattern: MinusPattern[I] =>
                                 transformWherePatterns(
                                   patterns = minusPattern.patterns,
                                   whereTransformer = whereTransformer,
                                   inputOrderBy = inputOrderBy,
                                   limitInferenceToOntologies = limitInferenceToOntologies,
                                 ).map(patterns => Seq(MinusPattern(patterns)))

                               case optionalPattern: OptionalPattern[I] =>
                                 transformWherePatterns(
                                   patterns = optionalPattern.patterns,
                                   whereTransformer = whereTransformer,
                                   inputOrderBy = inputOrderBy,
                                   limitInferenceToOntologies = limitInferenceToOntologies,
                                 ).map(patterns => Seq(OptionalPattern(patterns)))

                               case unionPattern: UnionPattern[I] =>
                                 val transformedBlocks: Seq[Task[Seq[QueryPattern[SparqlIri]]]] =
                                   unionPattern.blocks.map { (blockPatterns: Seq[QueryPattern[I]]) =>
                                     whereTransformer
                                       .enteringUnionBlock()
                                       .zipRight(
                                         transformWherePatterns(
                                           patterns = blockPatterns,
                                           whereTransformer = whereTransformer,
                                           inputOrderBy = inputOrderBy,
                                           limitInferenceToOntologies = limitInferenceToOntologies,
                                         ),
                                       )
                                       .zipLeft(
                                         whereTransformer.leavingUnionBlock(),
                                       )
                                   }
                                 ZIO.collectAll(transformedBlocks).map(blocks => Seq(UnionPattern(blocks)))

                               case other: (BindPattern[I] | ValuesPattern | GroupPattern | SubSelectPattern |
                                     GraphPattern) =>
                                 whereTransformer.transformOther(other)
                             }
    } yield transformedPatterns.flatten

  /**
   * Traverses a WHERE clause, delegating transformation tasks to a [[WhereVisitor]].
   *
   * @param patterns     the input query patterns.
   * @param whereVisitor a [[WhereVisitor]].
   * @param initialAcc   the visitor's initial accumulator.
   * @tparam Acc the type of the accumulator.
   * @return the accumulator.
   */
  def visitWherePatterns[Acc](
    patterns: Seq[QueryPattern[QueryIri]],
    whereVisitor: WhereVisitor[Acc],
    initialAcc: Acc,
  ): Acc =
    patterns.foldLeft(initialAcc) {
      case (acc, statementPattern: StatementPattern[QueryIri]) =>
        whereVisitor.visitStatementInWhere(statementPattern, acc)

      case (acc, filterPattern: FilterPattern[QueryIri]) =>
        whereVisitor.visitFilter(filterPattern, acc)

      case (acc, filterNotExistsPattern: FilterNotExistsPattern[QueryIri]) =>
        visitWherePatterns(
          patterns = filterNotExistsPattern.patterns,
          whereVisitor = whereVisitor,
          initialAcc = acc,
        )

      case (acc, minusPattern: MinusPattern[QueryIri]) =>
        visitWherePatterns(
          patterns = minusPattern.patterns,
          whereVisitor = whereVisitor,
          initialAcc = acc,
        )

      case (acc, optionalPattern: OptionalPattern[QueryIri]) =>
        visitWherePatterns(
          patterns = optionalPattern.patterns,
          whereVisitor = whereVisitor,
          initialAcc = acc,
        )

      case (acc, unionPattern: UnionPattern[QueryIri]) =>
        unionPattern.blocks.foldLeft(acc) { case (unionAcc, blockPatterns: Seq[QueryPattern[QueryIri]]) =>
          visitWherePatterns(
            patterns = blockPatterns,
            whereVisitor = whereVisitor,
            initialAcc = unionAcc,
          )
        }

      case (acc, _) => acc
    }

  /**
   * Extracts the [[StatementPattern]] containing the type definition of the `knora-base:isMainResource`
   * from a construct query.
   * Prefers more specific types over `knora-base:Resource`, if available.
   * If multiple types are present, the first one is returned.
   *
   * @param query the input query.
   * @return the [[StatementPattern]] containing the type definition, if one is found; None otherwise.
   */
  private def findMainResourceType(query: ConstructQuery[QueryIri]): Option[StatementPattern[SparqlIri]] = {
    val typeStatements = query.whereClause.patterns.collect {
      case statement @ StatementPattern(QueryVariable(_), IriRef(pred, _), IriRef(_, _))
          if pred.value == OntologyConstants.Rdf.Type =>
        SparqlIriTranslation.toSparqlIris(statement)
    }
    typeStatements.find {
      case StatementPattern(_, _, IriRef(iri, _)) => iri.value != OntologyConstants.KnoraBase.Resource
      case _                                      => false
    }.orElse(typeStatements.headOption)
  }

  /**
   * Ensures that the query contains at least one pattern that is not a negation pattern (MINUS or FILTER NOT EXISTS).
   * It does so by adding a type statement, if that is the case.
   *
   * @param patterns the optimized patterns, potentially containing only negations.
   * @param inputQuery the initial input query.
   * @return succeeds with a sequence of [[QueryPattern]]s or fails with a [[GravsearchOptimizationException]].
   */
  private def ensureNotOnlyNegationPatterns(
    patterns: Seq[QueryPattern[SparqlIri]],
    inputQuery: ConstructQuery[QueryIri],
  ): Task[Seq[QueryPattern[SparqlIri]]] =
    patterns match {
      case MinusPattern(_) +: Nil =>
        ZIO
          .fromOption(findMainResourceType(inputQuery))
          .mapBoth(
            _ =>
              GravsearchOptimizationException(
                s"Query consisted only of a MINUS pattern after optimization, which always returns empty results. Query: ${inputQuery.asText}",
              ),
            { statement =>
              val notDeletedPattern = StatementPattern(
                subj = statement.subj,
                pred = IriRef(KnownIris.KnoraBase.IsDeleted),
                obj = XsdLiteral(value = "false", datatype = KnownIris.Xsd.Boolean),
              )
              patterns.appendedAll(Seq(statement, notDeletedPattern))
            },
          )
      case FilterNotExistsPattern(_) +: Nil =>
        ZIO
          .fromOption(findMainResourceType(inputQuery))
          .mapBoth(
            _ =>
              GravsearchOptimizationException(
                s"Query consisted only of a FILTER NOT EXISTS pattern after optimization, which always returns empty results. Query: ${inputQuery.asText}",
              ),
            { statement =>
              val notDeletedPattern = StatementPattern(
                subj = statement.subj,
                pred = IriRef(KnownIris.KnoraBase.IsDeleted),
                obj = XsdLiteral(value = "false", datatype = KnownIris.Xsd.Boolean),
              )
              patterns.appendedAll(Seq(statement, notDeletedPattern))
            },
          )
      case _ => ZIO.succeed(patterns)
    }

  /**
   * Traverses a SELECT query, delegating transformation tasks to a [[AbstractPrequeryGenerator]], and returns the transformed query.
   *
   * @param inputQuery                 the query to be transformed.
   * @param transformer                the [[AbstractPrequeryGenerator]] to be used.
   * @param limitInferenceToOntologies a set of ontology IRIs, to which the simulated inference will be limited. If `None`, all possible inference will be done.
   * @return the transformed query.
   */
  def transformConstructToSelect(
    inputQuery: ConstructQuery[QueryIri],
    transformer: AbstractPrequeryGenerator,
    limitInferenceToOntologies: Option[Set[OntologyIri]] = None,
  ): Task[SelectQuery] = for {
    transformedWherePatterns <- transformWherePatterns(
                                  patterns = inputQuery.whereClause.patterns,
                                  inputOrderBy = inputQuery.orderBy,
                                  whereTransformer = transformer,
                                  limitInferenceToOntologies = limitInferenceToOntologies,
                                )
    transformedOrderBy              <- transformer.getOrderBy(inputQuery.orderBy)
    patterns                         = transformedWherePatterns ++ transformedOrderBy.statementPatterns
    patternsEnsuringNotOnlyNegation <- ensureNotOnlyNegationPatterns(patterns, inputQuery)
    groupBy                         <- transformer.getGroupBy(transformedOrderBy)
    limit                           <- transformer.getLimit
    offset                          <- transformer.getOffset(inputQuery.offset, limit)
    variables                       <- transformer.getSelectColumns
  } yield SelectQuery(
    variables = variables,
    whereClause = WhereClause(patterns = patternsEnsuringNotOnlyNegation),
    groupBy = groupBy,
    orderBy = transformedOrderBy.orderBy,
    limit = Some(limit),
    offset = offset,
  )

  def transformSelectToSelect(
    inputQuery: SelectQuery,
    transformer: SelectTransformer,
    limitInferenceToOntologies: Option[Set[OntologyIri]],
    limitResultsToProject: Option[ProjectIri],
  ): Task[SelectQuery] =
    for {
      limitStatement <- ZIO.foreach(limitResultsToProject)(projectIri =>
                          ZIO
                            .fromEither(SparqlIri.from(projectIri))
                            .mapBoth(AssertionException(_), transformer.limitToProjectPattern),
                        )
      patternsWithProjectLimit = inputQuery.whereClause.patterns ++ limitStatement
      patterns                <- transformWherePatterns(
                    patterns = patternsWithProjectLimit,
                    inputOrderBy = inputQuery.orderBy,
                    whereTransformer = transformer,
                    limitInferenceToOntologies = limitInferenceToOntologies,
                  )
      // The prequery's ordering seam: PrequeryPatternOrdering decides the order of the statement and
      // GroupPattern units, and the placement of BIND / VALUES / blocks / filters / FILTER NOT EXISTS
      // relative to those units. It does not decide the relative order within the filter group, the
      // block group or the FILTER NOT EXISTS group, nor the order inside a GroupPattern (which it
      // treats as an opaque leaf); those are inherited from StatementsFirst and
      // SparqlTransformer.optimiseIsDeletedWithFilter, which run at every nesting level earlier in
      // the pipeline.
      whereClause = WhereClause(PrequeryPatternOrdering.order(patterns))
    } yield inputQuery.copy(fromClause = None, whereClause = whereClause)
}

object QueryTraverser {
  val layer = ZLayer.derive[QueryTraverser]
}
