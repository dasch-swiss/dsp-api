/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.impl

import zio.*
import zio.metrics.Metric

import java.time.temporal.ChronoUnit

import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteNotSentException
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteOutcomeUnknownException
import org.knora.webapi.store.triplestore.impl.TriplestoreWriteQueue.*

final class TriplestoreWriteQueue private (permit: Semaphore) {

  def submit[A](limits: Limits)(send: Task[A]): Task[A] =
    for {
      turn <- Ref.make(Turn.Waiting)
      sent <- Promise.make[Nothing, Unit]
      write = permit.withPermit(
                ZIO.ifZIO(turn.modify(leaveWaiting(Turn.Sent)))(
                  RequestWrites.whileSending(sent.succeed(()) *> send),
                  ZIO.interrupt,
                ),
              )
      answer <- ZIO.uninterruptibleMask { restore =>
                  ZIO.interruptible(write).forkDaemon.flatMap { running =>
                    val withdraw = ZIO.ifZIO(turn.modify(leaveWaiting(Turn.Withdrawn)))(
                      running.interruptFork.as(true),
                      sent.await.as(false),
                    )
                    for {
                      inTime <- restore(awaitWithin(sent.await, limits.queue))
                                  .onInterrupt(ZIO.unlessZIO(withdraw)(logLateEnd(running))) @@ queueTimer.trackDuration
                      _      <- ZIO.whenZIO(if (inTime.isEmpty) withdraw else ZIO.succeed(false))(refuse(limits.queue))
                      answer <- restore(awaitAnswer(running, limits.answer)).onInterrupt(logLateEnd(running))
                    } yield answer
                  }
                }
    } yield answer

  private[triplestore] def waiting: UIO[Long] = permit.awaiting

  private def refuse(limit: Duration): Task[Nothing] =
    refusals.increment *>
      ZIO.logWarning(s"Triplestore write not sent: its turn did not come within ${limit.render}") *>
      RequestWrites.anySent.flatMap(sent => ZIO.fail(TriplestoreWriteNotSentException(sent)))

  private def awaitAnswer[A](running: Fiber[Throwable, A], limit: Option[Duration]): Task[A] =
    limit match {
      case None    => running.await.flatten
      case Some(d) =>
        awaitWithin(running.await, d).flatMap {
          case Some(e) => e
          case None    =>
            ZIO.logWarning(s"Triplestore write not answered within ${d.render}, its outcome is unknown") *>
              logLateEnd(running) *>
              ZIO.fail(TriplestoreWriteOutcomeUnknownException())
        }
    }

  private def awaitWithin[A](end: UIO[A], limit: Duration): UIO[Option[A]] =
    ZIO.interruptible(end.timeout(limit)).forkDaemon.flatMap(wait => wait.join.onInterrupt(wait.interruptFork))

  private def logLateEnd(running: Fiber[Throwable, Any]): UIO[Unit] =
    running.await.flatMap {
      case Exit.Success(_)     => ZIO.logInfo("Triplestore write has succeeded after its caller had gone")
      case Exit.Failure(cause) => ZIO.logWarningCause("Triplestore write has failed after its caller had gone", cause)
    }.forkDaemon.unit
}

object TriplestoreWriteQueue {

  final case class Limits(queue: Duration, answer: Option[Duration])

  private enum Turn {
    case Waiting, Sent, Withdrawn
  }

  private def leaveWaiting(next: Turn)(turn: Turn): (Boolean, Turn) =
    if (turn == Turn.Waiting) (true, next) else (false, turn)

  private val queueTimer =
    Metric.timer("fuseki_write_queue_duration", ChronoUnit.MILLIS, Chunk.iterate(10.0, 6)(_ * 10))

  private val refusals = Metric.counter("fuseki_write_queue_refusals_total")

  val make: UIO[TriplestoreWriteQueue] = Semaphore.make(1).map(new TriplestoreWriteQueue(_))

  val layer: ULayer[TriplestoreWriteQueue] = ZLayer.fromZIO(make)
}
