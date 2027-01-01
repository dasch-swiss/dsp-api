/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.api

import zio.*

import org.knora.webapi.store.triplestore.api.RequestWrites.State

final class RequestWrites private (private val state: Ref[State]) {

  private def started: UIO[Unit] =
    state.update(s => State(anySent = true, onEnd = s.onEnd.orElse(Some(Chunk.empty))))

  private def ended: UIO[Unit] =
    state.modify { s =>
      s.onEnd.flatMap(actions => actions.headOption.map(_ -> actions.tail)) match {
        case Some((next, rest)) =>
          val run = next.catchAllCause(ZIO.logErrorCause("An action that waited for a triplestore write failed", _))
          (run *> ended, s.copy(onEnd = Some(rest)))
        case None => (ZIO.unit, s.copy(onEnd = None))
      }
    }.flatten

  private def onceWritten(action: UIO[Unit]): UIO[Unit] =
    state.modify { s =>
      s.onEnd match {
        case Some(actions) => (ZIO.unit, s.copy(onEnd = Some(actions :+ action)))
        case None          => (action, s)
      }
    }.flatten
}

object RequestWrites {

  private final case class State(anySent: Boolean, onEnd: Option[Chunk[UIO[Unit]]])

  private val current: FiberRef[Option[RequestWrites]] =
    Unsafe.unsafe(implicit u => FiberRef.unsafe.make(Option.empty[RequestWrites]))

  def recorded[R, E, A](request: ZIO[R, E, A]): ZIO[R, E, A] =
    Ref.make(State(anySent = false, onEnd = None)).flatMap { state =>
      current.locally(Some(new RequestWrites(state)))(request)
    }

  def forkDetached(work: UIO[Any]): UIO[Unit] = recorded(work).forkDaemon.unit

  val anySent: UIO[Boolean] = current.get.flatMap {
    case Some(writes) => writes.state.get.map(_.anySent)
    case None         => ZIO.succeed(true)
  }

  def onceWritten(action: UIO[Unit]): UIO[Unit] = current.get.flatMap {
    case Some(writes) => writes.onceWritten(action)
    case None         => action
  }

  private[triplestore] def whileSending[A](write: Task[A]): Task[A] = current.get.flatMap {
    case Some(writes) => ZIO.acquireReleaseWith(writes.started)(_ => writes.ended)(_ => write)
    case None         => write
  }
}
