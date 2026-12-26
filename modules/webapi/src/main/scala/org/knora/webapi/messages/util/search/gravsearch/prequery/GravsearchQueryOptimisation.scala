/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.prequery

import scala.language.strictEquality

import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.messages.util.search.gravsearch.prequery.RemoveEntitiesInferredFromProperty.removeEntitiesInferredFromProperty
import org.knora.webapi.messages.util.search.gravsearch.prequery.RemoveRedundantKnoraApiResource.removeRedundantKnoraApiResource
import org.knora.webapi.messages.util.search.gravsearch.prequery.StatementsFirst.statementsFirst
import org.knora.webapi.messages.util.search.gravsearch.types.GravsearchTypeInspectionResult
import org.knora.webapi.messages.util.search.gravsearch.types.GravsearchTypeInspectionUtil
import org.knora.webapi.messages.util.search.gravsearch.types.TypeableEntity
import org.knora.webapi.slice.search.QueryIri

/**
 * A feature factory that constructs Gravsearch query optimisation algorithms.
 */
object GravsearchQueryOptimisation {

  def optimiseQueryPatterns(
    patterns: Seq[QueryPattern[QueryIri]],
    typeInspectionResult: GravsearchTypeInspectionResult,
  ): Seq[QueryPattern[QueryIri]] = {
    val removedRedundant = removeRedundantKnoraApiResource(patterns)
    val removedEntities  = removeEntitiesInferredFromProperty(removedRedundant, typeInspectionResult)
    val result           = statementsFirst(removedEntities)
    result
  }
}

/**
 * Removes a statement with rdf:type knora-api:Resource if there is another rdf:type statement with the same subject
 * and a different type.
 */
private object RemoveRedundantKnoraApiResource {

  /**
   * If the specified statement has rdf:type with an IRI as object, returns that IRI, otherwise None.
   */
  private def getObjOfRdfType(statementPattern: StatementPattern[QueryIri]): Option[QueryIri] =
    statementPattern.pred match {
      case predicateIriRef: IriRef[QueryIri] =>
        if (predicateIriRef.iri.value == OntologyConstants.Rdf.Type) {
          statementPattern.obj match {
            case iriRef: IriRef[QueryIri] => Some(iriRef.iri)
            case _                        => None
          }
        } else {
          None
        }

      case _ => None
    }

  def removeRedundantKnoraApiResource(patterns: Seq[QueryPattern[QueryIri]]): Seq[QueryPattern[QueryIri]] = {
    // Make a Set of subjects that have rdf:type statements whose objects are not knora-api:Resource.
    val rdfTypesBySubj: Set[Entity[QueryIri]] = patterns
      .foldLeft(Set.empty[Entity[QueryIri]]) { case (acc, queryPattern: QueryPattern[QueryIri]) =>
        queryPattern match {
          case statementPattern: StatementPattern[QueryIri] =>
            getObjOfRdfType(statementPattern) match {
              case Some(typeIri) =>
                if (!OntologyConstants.KnoraApi.KnoraApiV2ResourceIris.contains(typeIri.value)) {
                  acc + statementPattern.subj
                } else {
                  acc
                }

              case None => acc
            }

          case _ => acc
        }
      }

    patterns.filterNot {
      case statementPattern: StatementPattern[QueryIri] =>
        // If this statement has rdf:type knora-api:Resource, and we also have another rdf:type statement
        // with the same subject and a different type, remove this statement.
        getObjOfRdfType(statementPattern) match {
          case Some(typeIri) =>
            OntologyConstants.KnoraApi.KnoraApiV2ResourceIris
              .contains(typeIri.value) && rdfTypesBySubj.contains(statementPattern.subj)

          case None => false
        }

      case _ => false
    }
  }
}

/**
 * Optimises a query by removing `rdf:type` statements that are known to be redundant. A redundant
 * `rdf:type` statement gives the type of a variable whose type is already restricted by its
 * use with a property that can only be used with that type (unless the property
 * statement is in an `OPTIONAL` block).
 */
private object RemoveEntitiesInferredFromProperty {

  def removeEntitiesInferredFromProperty(
    patterns: Seq[QueryPattern[QueryIri]],
    typeInspectionResult: GravsearchTypeInspectionResult,
  ): Seq[QueryPattern[QueryIri]] = {

    // Collect all entities which are used as subject or object of an OptionalPattern.
    val optionalEntities: Seq[TypeableEntity] = patterns.collect { case optionalPattern: OptionalPattern[QueryIri] =>
      optionalPattern
    }.flatMap {
      _.patterns.flatMap {
        case pattern: StatementPattern[QueryIri] =>
          GravsearchTypeInspectionUtil.maybeTypeableEntity(pattern.subj) ++ GravsearchTypeInspectionUtil
            .maybeTypeableEntity(pattern.obj)

        case _ => None
      }
    }

    // Remove statements whose predicate is rdf:type, type of subject is inferred from a property,
    // and the subject is not in optionalEntities.
    patterns.filterNot {
      case statementPattern: StatementPattern[QueryIri] =>
        // Is the predicate an IRI?
        statementPattern.pred match {
          case predicateIriRef: IriRef[QueryIri] =>
            // Yes. Is this an rdf:type statement?
            if (predicateIriRef.iri.value == OntologyConstants.Rdf.Type) {
              // Yes. Is the subject a typeable entity?
              val subjectAsTypeableEntity: Option[TypeableEntity] =
                GravsearchTypeInspectionUtil.maybeTypeableEntity(statementPattern.subj)

              subjectAsTypeableEntity match {
                case Some(typeableEntity) =>
                  // Yes. Was the type of the subject inferred from another predicate?
                  if (typeInspectionResult.entitiesInferredFromProperties.keySet.contains(typeableEntity)) {
                    // Yes. Is the subject in optional entities?
                    if (optionalEntities.contains(typeableEntity)) {
                      // Yes. Keep the statement.
                      false
                    } else {
                      // Remove the statement.
                      true
                    }
                  } else {
                    // The type of the subject was not inferred from another predicate. Keep the statement.
                    false
                  }

                case _ =>
                  // The subject isn't a typeable entity. Keep the statement.
                  false
              }
            } else {
              // This isn't an rdf:type statement. Keep it.
              false
            }

          case _ =>
            // The predicate isn't an IRI. Keep the statement.
            false
        }

      case _ =>
        // This isn't a statement pattern. Keep it.
        false
    }
  }
}

/**
 * Moves statement patterns ahead of other patterns at each nesting level. The real ordering (subject/object
 * connectivity, anchor tiers) is done afterwards by `PrequeryPatternOrdering` in
 * `QueryTraverser.transformSelectToSelect`, and that pass cannot subsume this partition: this one changes
 * which patterns get generated, not just their order. `GravsearchQueryOptimisation.optimiseQueryPatterns` is
 * reached from `AbstractPrequeryGenerator` via `QueryTraverser.transformWherePatterns`, which runs it before
 * the per-pattern transform loop in the same method, and `AbstractPrequeryGenerator` is stateful across that
 * loop. A FILTER or BIND handed to the generator before the statements it depends on therefore yields
 * different generated patterns. The regression goldens `filterBeforeStatementsInUnion` and
 * `dateFilterInUnionAndTopLevel` are the cases that fail if this partition is dropped.
 */
private object StatementsFirst {

  def statementsFirst(patterns: Seq[QueryPattern[QueryIri]]): Seq[QueryPattern[QueryIri]] = {
    val (statementPatterns, otherPatterns) = patterns.partition {
      case _: StatementPattern[QueryIri] => true
      case _                             => false
    }

    val sortedOtherPatterns = otherPatterns.map {
      case unionPattern: UnionPattern[QueryIri] =>
        UnionPattern(unionPattern.blocks.map(statementsFirst))
      case optionalPattern: OptionalPattern[QueryIri] =>
        OptionalPattern(statementsFirst(optionalPattern.patterns))
      case minusPattern: MinusPattern[QueryIri] =>
        MinusPattern(statementsFirst(minusPattern.patterns))
      case filterNotExistsPattern: FilterNotExistsPattern[QueryIri] =>
        FilterNotExistsPattern(statementsFirst(filterNotExistsPattern.patterns))
      case pattern: QueryPattern[QueryIri] => pattern
    }

    statementPatterns ++ sortedOtherPatterns
  }
}
