/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.service

import zio.*

import org.knora.sparqlbuilder.Iri
import org.knora.sparqlbuilder.Literal
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.slice.resources.repo.PermissionSetBackfillQuery
import org.knora.webapi.store.triplestore.api.TriplestoreService

/** What a [[PermissionSetBackfill]] run did. */
final case class PermissionSetBackfillSummary(literals: Int, sets: Int, unparseable: Int)

/**
 * Links every object that has a permissions literal but no permission-set link to the
 * set of that literal, writing missing sets first. Each update links a bounded number of objects, and an object
 * is linked only if it has no link yet, so an interrupted run resumes and a repeated run changes nothing.
 * A literal that does not parse is logged and its objects stay unlinked.
 */
final class PermissionSetBackfill(triplestore: TriplestoreService) {

  /** Runs the backfill over the data graphs, unless every object is linked already. */
  def runIfNeeded: Task[Option[PermissionSetBackfillSummary]] =
    triplestore
      .query(PermissionSetBackfillQuery.askUnlinked(None, None))
      .flatMap(needed => if (needed) run().asSome else ZIO.logInfo("Permission set backfill: nothing to do").as(None))

  /**
   * @param graph      limits the run to one data graph
   * @param batchSize  the most objects one update links
   * @param maxUpdates stops the run after this many link updates, as an interruption would
   */
  def run(
    graph: Option[InternalIri] = None,
    batchSize: Int = PermissionSetBackfill.BatchSize,
    maxUpdates: Int = Int.MaxValue,
  ): Task[PermissionSetBackfillSummary] =
    for {
      start    <- Clock.nanoTime
      iri      <- ZIO.foreach(graph)(g => ZIO.fromEither(Iri.from(g.value)).mapError(new IllegalArgumentException(_)))
      literals <- triplestore.query(PermissionSetBackfillQuery.selectLiterals(iri))
      counts   <- ZIO.foreach(literals.results.bindings.map(_.rowMap("p"))) { literal =>
                  triplestore
                    .query(PermissionSetBackfillQuery.countObjects(iri, Literal.string(literal)))
                    .map(r => literal -> r.results.bindings.headOption.fold(0L)(_.rowMap("n").toLong))
                }
      parsed = counts.map((literal, n) => (literal, n, PermissionSet.from(literal)))
      _     <- ZIO.foreachDiscard(parsed) {
             case (literal, n, Left(reason)) =>
               ZIO.logWarning(
                 s"Permission set backfill: skipped up to $n objects with an unparseable literal '$literal': $reason",
               )
             case _ => ZIO.unit
           }
      valid = parsed.collect { case (literal, n, Right(set)) => (literal, n, set) }
      _    <- ZIO.foreachDiscard(valid.map(_._3).distinctBy(_.iri).grouped(PermissionSetBackfill.SetsPerInsert).toSeq)(
             sets => triplestore.query(PermissionSetBackfillQuery.insertSets(sets)),
           )
      left <- ZIO.foldLeft(valid)(maxUpdates) { case (budget, (literal, n, set)) =>
                linkPlanned(iri, literal, n, set, batchSize, budget)
              }
      // An object written during the run, or a count below the objects linked, leaves some unlinked.
      rest <- triplestore.query(PermissionSetBackfillQuery.askUnlinked(iri, None)).when(left > 0).map(_.contains(true))
      _    <- ZIO
             .foldLeft(valid)(left) { case (budget, (literal, _, set)) => drain(iri, literal, set, batchSize, budget) }
             .when(rest)
      end    <- Clock.nanoTime
      summary = PermissionSetBackfillSummary(
                  literals = counts.size,
                  sets = valid.map(_._3.iri).distinct.size,
                  unparseable = counts.size - valid.size,
                )
      _ <- ZIO.logInfo(
             s"Permission set backfill: ${summary.literals} literals, ${summary.sets} sets, " +
               s"${summary.unparseable} unparseable literals, " +
               s"${Duration.fromNanos(end - start).render}",
           )
    } yield summary

  private def link(graph: Option[Iri], literal: String, set: PermissionSet, batchSize: Int) =
    triplestore.query(PermissionSetBackfillQuery.link(graph, Literal.string(literal), set, batchSize))

  /** Runs as many bounded updates as `objects` needs, without checking in between; returns the budget left. */
  private def linkPlanned(
    graph: Option[Iri],
    literal: String,
    objects: Long,
    set: PermissionSet,
    batchSize: Int,
    budget: Int,
  ): Task[Int] = {
    val planned = math.min(((objects + batchSize - 1) / batchSize).toInt, budget)
    link(graph, literal, set, batchSize).repeatN(planned - 1).when(planned > 0).as(budget - planned)
  }

  /** Links the rest of one literal's objects, checking before each update; returns the budget left. */
  private def drain(graph: Option[Iri], literal: String, set: PermissionSet, batchSize: Int, budget: Int): Task[Int] =
    if (budget <= 0) ZIO.succeed(budget)
    else
      triplestore.query(PermissionSetBackfillQuery.askUnlinked(graph, Some(Literal.string(literal)))).flatMap {
        case false => ZIO.succeed(budget)
        case true  => link(graph, literal, set, batchSize) *> drain(graph, literal, set, batchSize, budget - 1)
      }
}

object PermissionSetBackfill {
  val BatchSize: Int                                            = 1000000
  private[service] val SetsPerInsert                            = 500
  val layer: URLayer[TriplestoreService, PermissionSetBackfill] = ZLayer.derive[PermissionSetBackfill]
}
