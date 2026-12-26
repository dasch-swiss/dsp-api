/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.transformers

import scala.language.strictEquality

import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.slice.common.iri.DefinitionIri
import org.knora.webapi.slice.search.QueriedEntity
import org.knora.webapi.slice.search.QueryIri
import org.knora.webapi.slice.search.SparqlIri

object SparqlIriTranslation {
  def toSparqlIris(expression: Expression[QueryIri]): Expression[SparqlIri] = expression match {
    case entity: (IriRef[QueryIri] | XsdLiteral[QueryIri] | SelectQueryColumn) => fromEntity(entity, _.asProperty)
    case CompareExpression(left, operator, right)                              =>
      CompareExpression(toSparqlIris(left), operator, toSparqlIris(right))
    case AndExpression(left, right)                  => AndExpression(toSparqlIris(left), toSparqlIris(right))
    case OrExpression(left, right)                   => OrExpression(toSparqlIris(left), toSparqlIris(right))
    case ArithmeticExpression(left, operator, right) =>
      ArithmeticExpression(toSparqlIris(left), operator, toSparqlIris(right))
    case RegexFunction(text, pattern, modifier) => RegexFunction(toSparqlIris(text), pattern, modifier)
    case SubStrFunction(text, start, length)    => SubStrFunction(text, toSparqlIris(start), toSparqlIris(length))
    case FunctionCallExpression(function, args) =>
      FunctionCallExpression(fromIriRef(function, _.asIndividual), args.map(fromEntity(_, _.asProperty)))
    case CoalesceFunction(args)                               => CoalesceFunction(args.map(fromEntity(_, _.asProperty)))
    case other: (IntegerLiteral | LangFunction | StrFunction) => other
  }

  def toSparqlIris(statement: StatementPattern[QueryIri]): StatementPattern[SparqlIri] = StatementPattern(
    subj = resourceToSparqlIri(statement.subj),
    pred = fromEntity(statement.pred, _.asProperty),
    obj = statement.pred match {
      case IriRef(pred, _) if pred.value == OntologyConstants.Rdf.Type => fromEntity(statement.obj, _.asClass)
      case _                                                           => resourceToSparqlIri(statement.obj)
    },
  )

  def resourceToSparqlIri(entity: Entity[QueryIri]): Entity[SparqlIri] = fromEntity(entity, _.asIndividual)

  private def fromEntity(entity: Entity[QueryIri], translate: QueriedEntity => DefinitionIri): Entity[SparqlIri] =
    entity match {
      case iriRef: IriRef[QueryIri]    => fromIriRef(iriRef, translate)
      case XsdLiteral(value, datatype) => XsdLiteral(value, SparqlIri.from(datatype, _.asClass))
      case column: SelectQueryColumn   => column
    }

  private def fromIriRef(iriRef: IriRef[QueryIri], translate: QueriedEntity => DefinitionIri): IriRef[SparqlIri] =
    IriRef(SparqlIri.from(iriRef.iri, translate), iriRef.propertyPathOperator)
}
