/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.transformers

import zio.*

import scala.language.strictEquality

import org.knora.webapi.messages.util.search.*
import org.knora.webapi.messages.util.search.gravsearch.transformers.SparqlTransformer.*
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.search.SparqlIri

class SelectTransformer(
  simulateInference: Boolean,
  inferencer: OntologyInferencer,
  mainRes: QueryVariable,
) extends WhereTransformer[SparqlIri] {

  override def enteringUnionBlock(): Task[Unit] = ZIO.unit

  override def leavingUnionBlock(): Task[Unit] = ZIO.unit

  override def transformFilter(filterPattern: FilterPattern[SparqlIri]): Task[Seq[QueryPattern[SparqlIri]]] =
    ZIO.succeed(Seq(filterPattern))

  override def transformStatementInWhere(
    statementPattern: StatementPattern[SparqlIri],
    inputOrderBy: Seq[OrderCriterion],
    limitInferenceToOntologies: Option[Set[OntologyIri]] = None,
  ): Task[Seq[QueryPattern[SparqlIri]]] =
    inferencer.transformStatementInWhere(
      statementPattern = statementPattern,
      simulateInference = simulateInference,
      limitInferenceToOntologies = limitInferenceToOntologies,
    )

  override def transformOther(pattern: QueryPattern[SparqlIri]): Task[Seq[QueryPattern[SparqlIri]]] =
    ZIO.succeed(Seq(pattern))

  override def optimiseQueryPatterns(patterns: Seq[QueryPattern[SparqlIri]]): Task[Seq[QueryPattern[SparqlIri]]] =
    ZIO.attempt(optimiseIsDeletedWithFilter(patterns))

  def limitToProjectPattern(projectIri: SparqlIri) = StatementPattern(
    subj = mainRes,
    pred = IriRef(KnownIris.KnoraBase.AttachedToProject),
    obj = IriRef(projectIri),
  )
}
