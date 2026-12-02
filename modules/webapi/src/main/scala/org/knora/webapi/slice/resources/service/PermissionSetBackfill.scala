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

/**
 * Links every object that has a permissions literal but no permission-set link to the
 * set of that literal, writing missing sets first. Each update links a bounded number of objects, and an object
 * is linked only if it has no link yet, so an interrupted run resumes and a repeated run changes nothing.
 * A literal that does not parse is logged and its objects stay unlinked.
 */
final class PermissionSetBackfill(triplestore: TriplestoreService) {

  /** Runs the backfill over the data graphs, unless every object is linked already. */
  def runIfNeeded: Task[Unit] =
    triplestore
      .query(PermissionSetBackfillQuery.askUnlinked(None, None))
      .flatMap(needed => if (needed) run() else ZIO.logInfo("Permission set backfill: nothing to do"))

  /**
   * @param graph      limits the run to one data graph
   * @param batchSize  the most objects one update links
   */
  def run(graph: Option[InternalIri] = None, batchSize: Int = PermissionSetBackfill.BatchSize): Task[Unit] =
    for {
      start    <- Clock.nanoTime
      iri      <- ZIO.foreach(graph)(g => ZIO.fromEither(Iri.from(g.value)).mapError(new IllegalArgumentException(_)))
      literals <- triplestore.query(PermissionSetBackfillQuery.selectLiterals(iri))
      parsed    = literals.results.bindings.map(_.rowMap("p")).map(l => l -> PermissionSet.from(l))
      _        <- ZIO.foreachDiscard(parsed.collect { case (literal, Left(reason)) => (literal, reason) }) {
             (literal, reason) =>
               ZIO.logWarning(
                 s"Permission set backfill: skipped an unparseable literal '${literal.take(200)}': $reason",
               )
           }
      pending <- ZIO.filter(parsed.collect { case (literal, Right(set)) => (literal, set) }) { (literal, _) =>
                   triplestore.query(PermissionSetBackfillQuery.askUnlinked(iri, Some(Literal.string(literal))))
                 }
      _ <- ZIO.foreachDiscard(pending.map(_._2).distinctBy(_.iri).grouped(PermissionSetBackfill.SetsPerInsert).toSeq)(
             sets => triplestore.query(PermissionSetBackfillQuery.insertSets(sets)),
           )
      _   <- ZIO.foreachDiscard(pending)((literal, set) => linkLiteral(iri, literal, set, batchSize))
      end <- Clock.nanoTime
      _   <- ZIO.logInfo(
             s"Permission set backfill: ${parsed.size} literals, ${pending.size} linked, " +
               s"${parsed.count(_._2.isLeft)} unparseable, ${Duration.fromNanos(end - start).render}",
           )
    } yield ()

  private def link(graph: Option[Iri], literal: String, set: PermissionSet, batchSize: Int) =
    triplestore.query(PermissionSetBackfillQuery.link(graph, Literal.string(literal), set, batchSize))

  private def hasUnlinked(graph: Option[Iri], literal: String) =
    triplestore.query(PermissionSetBackfillQuery.askUnlinked(graph, Some(Literal.string(literal))))

  /**
   * Runs the updates the object count plans without checking in between, then checks before each further update.
   * An object written during the run, or a count below the objects to link, leaves some unlinked; the further
   * updates are capped so a literal that never gets linked cannot loop.
   */
  private def linkLiteral(graph: Option[Iri], literal: String, set: PermissionSet, batchSize: Int): Task[Unit] =
    for {
      count  <- triplestore.query(PermissionSetBackfillQuery.countObjects(graph, Literal.string(literal)))
      objects = count.results.bindings.headOption.fold(0L)(_.rowMap("n").toLong)
      planned = math.max(1, ((objects + batchSize - 1) / batchSize).toInt)
      _      <- link(graph, literal, set, batchSize).repeatN(planned - 1)
      _      <- drain(graph, literal, set, batchSize, planned)
    } yield ()

  private def drain(
    graph: Option[Iri],
    literal: String,
    set: PermissionSet,
    batchSize: Int,
    remaining: Int,
  ): Task[Unit] =
    hasUnlinked(graph, literal).flatMap {
      case false                  => ZIO.unit
      case true if remaining <= 0 =>
        ZIO.logWarning(s"Permission set backfill: objects of the literal '$literal' are still unlinked, giving up")
      case true => link(graph, literal, set, batchSize) *> drain(graph, literal, set, batchSize, remaining - 1)
    }
}

object PermissionSetBackfill {
  val BatchSize: Int                                            = 1000000
  private[service] val SetsPerInsert                            = 500
  val layer: URLayer[TriplestoreService, PermissionSetBackfill] = ZLayer.derive[PermissionSetBackfill]
}
