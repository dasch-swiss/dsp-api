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
final case class PermissionSetBackfillSummary(literals: Int, sets: Int, objects: Long, unparseable: Int)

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
      start   <- Clock.nanoTime
      iri     <- ZIO.foreach(graph)(g => ZIO.fromEither(Iri.from(g.value)).mapError(new IllegalArgumentException(_)))
      pending <- triplestore.query(PermissionSetBackfillQuery.selectUnlinkedLiterals(iri))
      counts   = pending.results.bindings.map(r => r.rowMap("p") -> r.rowMap("n").toLong)
      parsed   = counts.map((literal, n) => (literal, n, PermissionSet.from(literal)))
      _       <- ZIO.foreachDiscard(parsed) {
             case (literal, n, Left(reason)) =>
               ZIO.logWarning(
                 s"Permission set backfill: skipped $n objects with an unparseable literal '$literal': $reason",
               )
             case _ => ZIO.unit
           }
      valid = parsed.collect { case (literal, n, Right(set)) => (literal, n, set) }
      _    <- ZIO.foreachDiscard(valid.map(_._3).distinctBy(_.iri).grouped(PermissionSetBackfill.SetsPerInsert).toSeq)(
             sets => triplestore.query(PermissionSetBackfillQuery.insertSets(sets)),
           )
      _ <- ZIO.foldLeft(valid)(maxUpdates) { case (budget, (literal, _, set)) =>
             linkAll(iri, literal, set, batchSize, budget)
           }
      end    <- Clock.nanoTime
      summary = PermissionSetBackfillSummary(
                  literals = counts.size,
                  sets = valid.map(_._3.iri).distinct.size,
                  objects = valid.map(_._2).sum,
                  unparseable = counts.size - valid.size,
                )
      _ <- ZIO.logInfo(
             s"Permission set backfill: ${summary.literals} literals, ${summary.sets} sets, " +
               s"${summary.objects} objects, ${summary.unparseable} unparseable literals, " +
               s"${Duration.fromNanos(end - start).render}",
           )
    } yield summary

  /** Links the objects of one literal in bounded updates until none is left or the budget is spent; returns the budget left. */
  private def linkAll(
    graph: Option[Iri],
    literal: String,
    set: PermissionSet,
    batchSize: Int,
    budget: Int,
  ): Task[Int] = {
    val value                      = Literal.string(literal)
    def loop(left: Int): Task[Int] =
      if (left <= 0) ZIO.succeed(left)
      else
        triplestore.query(PermissionSetBackfillQuery.askUnlinked(graph, Some(value))).flatMap {
          case false => ZIO.succeed(left)
          case true  =>
            triplestore.query(PermissionSetBackfillQuery.link(graph, value, set, batchSize)) *> loop(left - 1)
        }
    loop(budget)
  }
}

object PermissionSetBackfill {
  val BatchSize: Int                                            = 250000
  private[service] val SetsPerInsert                            = 500
  val layer: URLayer[TriplestoreService, PermissionSetBackfill] = ZLayer.derive[PermissionSetBackfill]
}
