/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.api

import sttp.client4.SttpClientException
import zio.*

import java.io.EOFException
import java.net.ConnectException
import java.net.SocketException
import java.net.UnknownHostException
import java.net.http.HttpConnectTimeoutException
import java.nio.channels.UnresolvedAddressException
import scala.annotation.tailrec

import org.knora.webapi.store.triplestore.errors.TriplestoreConnectionException
import org.knora.webapi.store.triplestore.errors.TriplestoreTimeoutException

/**
 * Whether Fuseki is serving requests, as far as this process can tell. It starts available: the API takes requests
 * only after startup has found Fuseki available, and a probe that failed before that check is cleared by the next
 * successful one.
 *
 * Only a failed connection counts against Fuseki: an answer of any kind, however slow and whatever its status, means
 * it is there. It goes down after [[FusekiAvailability.failedProbesToGoDown]] probes in a row could not connect, or at
 * once when a triplestore call finds Fuseki [[FusekiAvailability.ConnectionFailure.Unreachable]]. Any other connection
 * failure of a call ([[FusekiAvailability.ConnectionFailure.Lost]]) starts the next probe at once instead. One probe
 * that reaches Fuseki brings it back, unless a call found it unreachable while that probe ran.
 */
final class FusekiAvailability private (state: Ref[FusekiAvailability.State], probeNow: Queue[Unit]) {
  import FusekiAvailability.*

  def isAvailable: UIO[Boolean] = state.get.map(_.available)

  /**
   * Records a failed triplestore call: marks Fuseki unavailable if the call found it unreachable, and asks for a probe
   * at once if the connection failed in another way. Returns true when Fuseki already was unavailable, so the caller
   * can log the repeated failures of an outage quietly.
   */
  private[triplestore] def recordFailure(error: Throwable): UIO[Boolean] =
    connectionFailure(error) match {
      case None                                => ZIO.succeed(false)
      case Some(ConnectionFailure.Lost)        => probeNow.offer(()) *> isAvailable.map(!_)
      case Some(ConnectionFailure.Unreachable) =>
        state
          .getAndUpdate(s => s.copy(available = false, unreachableCalls = s.unreachableCalls + 1))
          .map(_.available)
          .tap(wasAvailable => ZIO.logWarning(s"Fuseki unavailable: ${error.getMessage}").when(wasAvailable))
          .map(!_)
    }

  /**
   * Probes until interrupted: one probe at a time, each bounded by [[probeTimeout]], [[probeInterval]] apart, or at
   * once when [[recordFailure]] asks for one. `check` fails with the HTTP client's exception when it could not reach
   * Fuseki, and is neither traced nor recorded by [[recordFailure]].
   */
  private[webapi] def keepProbing(check: Task[Unit]): UIO[Nothing] =
    (probe(check) *> probeNow.take.timeout(probeInterval)).forever

  private[triplestore] def probe(check: Task[Unit]): UIO[Unit] =
    state.get.map(_.unreachableCalls).flatMap { before =>
      check.timeout(probeTimeout).exit.map(outcome).flatMap(recordProbe(_, before))
    }

  private def recordProbe(result: ProbeResult, unreachableCallsBefore: Long): UIO[Unit] =
    state.modify { s =>
      val next = result match {
        case ProbeResult.Reached if s.unreachableCalls == unreachableCallsBefore =>
          s.copy(available = true, failedProbes = 0)
        case ProbeResult.NotConnected =>
          s.copy(
            available = s.available && s.failedProbes + 1 < failedProbesToGoDown,
            failedProbes = s.failedProbes + 1,
          )
        case _ => s
      }
      ((s.available, next.available), next)
    }.flatMap {
      case (false, true) => ZIO.logInfo("Fuseki available again")
      case (true, false) =>
        ZIO.logWarning(s"Fuseki unavailable: $failedProbesToGoDown probes in a row could not connect")
      case _ => ZIO.unit
    }
}

object FusekiAvailability {

  private final case class State(available: Boolean, failedProbes: Int, unreachableCalls: Long)

  private[webapi] val probeInterval: Duration   = 1.second
  private[webapi] val probeTimeout: Duration    = 2.seconds
  private[webapi] val failedProbesToGoDown: Int = 2

  /**
   * The connect timeout of the probe's HTTP client. Shorter than [[probeTimeout]], so a Fuseki that accepts no
   * connection fails the probe, while one that is connected but slow to answer leaves it inconclusive.
   */
  private[webapi] val probeConnectTimeout: Duration = 1.second

  /** How a triplestore call failed to talk to Fuseki. */
  private[triplestore] enum ConnectionFailure {

    /** The connection was refused, or not established in time: nothing answers at Fuseki's address. */
    case Unreachable

    /** The connection was reset or closed early, or Fuseki's host name did not resolve. */
    case Lost
  }

  private enum ProbeResult {

    /** Fuseki answered, whatever the answer, or the probe failed for a reason other than the connection. */
    case Reached

    /** The probe could not connect to Fuseki. */
    case NotConnected

    /** The probe ran out of time or died without a connection failure: it tells nothing about Fuseki. */
    case Inconclusive
  }

  private def outcome(exit: Exit[Throwable, Option[Unit]]): ProbeResult = exit match {
    case Exit.Success(Some(_)) => ProbeResult.Reached
    case Exit.Success(None)    => ProbeResult.Inconclusive
    case Exit.Failure(cause)   =>
      cause.failureOption match {
        case Some(e) if connectionFailure(e).isDefined => ProbeResult.NotConnected
        case Some(_)                                   => ProbeResult.Reached
        case None                                      => ProbeResult.Inconclusive
      }
  }

  /**
   * True if `error`, or an exception it wraps, is a triplestore failure caused by the connection itself: refused, reset,
   * closed early, not established in time, or to a host name that did not resolve. A read timeout or an error answer
   * from Fuseki is not.
   */
  def isConnectionLevel(error: Throwable): Boolean =
    causeChain(error).exists {
      case e: TriplestoreConnectionException => connectionFailure(e).isDefined
      case e: TriplestoreTimeoutException    => connectionFailure(e).isDefined
      case _                                 => false
    }

  /**
   * Matches a timeout of a query Fuseki was running, never a connect timeout: that is a lost triplestore, answered by
   * the shared `503` with `Retry-After` ([[isConnectionLevel]]), not a slow query.
   */
  object SlowQuery {
    def unapply(e: Throwable): Option[TriplestoreTimeoutException] = e match {
      case t: TriplestoreTimeoutException if !isConnectionLevel(t) => Some(t)
      case _                                                       => None
    }
  }

  /** How the HTTP client's `error`, or an exception it wraps, failed to talk to Fuseki, if it did. */
  private[triplestore] def connectionFailure(error: Throwable): Option[ConnectionFailure] = {
    val chain = causeChain(error)
    // The JDK client reports an unresolved host name as a ConnectException too.
    val unknownHost = chain.exists {
      case _: UnknownHostException | _: UnresolvedAddressException => true
      case _                                                       => false
    }
    val unreachable = chain.exists {
      case _: ConnectException | _: HttpConnectTimeoutException => true
      case _                                                    => false
    }
    if (unreachable && !unknownHost) Some(ConnectionFailure.Unreachable)
    else if (unknownHost || chain.exists(isLostConnection)) Some(ConnectionFailure.Lost)
    else None
  }

  private def isLostConnection(t: Throwable): Boolean = t match {
    case _: SocketException                      => true
    case _: EOFException                         => true
    case _: SttpClientException.ConnectException => true
    case _                                       => false
  }

  private[triplestore] def causeChain(t: Throwable): List[Throwable] = {
    @tailrec
    def loop(current: Throwable, acc: List[Throwable]): List[Throwable] =
      if (current == null || acc.exists(_ eq current)) acc.reverse else loop(current.getCause, current :: acc)
    loop(t, Nil)
  }

  val make: UIO[FusekiAvailability] =
    for {
      state    <- Ref.make(State(available = true, failedProbes = 0, unreachableCalls = 0))
      probeNow <- Queue.sliding[Unit](1)
    } yield new FusekiAvailability(state, probeNow)

  val layer: ULayer[FusekiAvailability] = ZLayer.fromZIO(make)
}
