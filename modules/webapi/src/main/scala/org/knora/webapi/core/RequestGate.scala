/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.core

import zio.*
import zio.http.*
import zio.json.EncoderOps
import zio.metrics.Metric

import org.knora.webapi.config.KnoraApi
import org.knora.webapi.slice.common.api.BaseEndpoints.ErrorResponse
import org.knora.webapi.slice.common.api.BaseEndpoints.notProcessedHeader
import org.knora.webapi.slice.common.api.BaseEndpoints.retryAfterSeconds
import org.knora.webapi.slice.common.api.BaseEndpoints.serviceUnavailableCode
import org.knora.webapi.store.triplestore.api.FusekiAvailability
import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.api.TriplestoreService

/**
 * Refuses requests with `503` while the API is stopping or Fuseki is unreachable. A refusal did no work, so it carries
 * `DSP-Not-Processed: true` (client contract: `docs/03-endpoints/service-unavailable.md`). [[drain]] waits for admitted
 * requests only until their handler returns; a streamed body still writing after that is left to zio-http's
 * `gracefulShutdownTimeout`.
 */
final class RequestGate private (draining: Ref[Boolean], inFlight: Ref[Int], fuseki: FusekiAvailability) {

  /** Answers outside tapir, so a refusal carries its own CORS headers, or a browser could not read it. */
  val middleware: Middleware[Any] = new Middleware[Any] {
    override def apply[Env1 <: Any, Err](routes: Routes[Env1, Err]): Routes[Env1, Err] =
      routes.transform { h =>
        Handler.scoped[Env1] {
          Handler.fromFunctionZIO[Request] { (req: Request) =>
            RequestWrites.recorded(if (RequestGate.isExempt(req)) h(req) else admit(req)(h(req)))
          }
        }
      }
  }

  // The count goes up before the flag is read, and drain sets the flag before it reads the count, so a request that
  // finds the gate open is always seen by drain.
  private def admit[R, E](req: Request)(handle: ZIO[R, E, Response]): ZIO[R, E, Response] =
    ZIO.uninterruptibleMask { restore =>
      inFlight.update(_ + 1) *> draining.get.zip(fuseki.isAvailable).flatMap {
        case (false, true)   => restore(handle).ensuring(inFlight.update(_ - 1))
        case (isDraining, _) =>
          inFlight.update(_ - 1) *> RequestGate.refuse(req, if (isDraining) "draining" else "fuseki")
      }
    }

  /**
   * Closes the gate, then waits until no admitted request runs or `budget` has passed. It runs as an uninterruptible
   * finalizer, so the deadline lives in the schedule: a `timeout` or `race` here would wait for the loser.
   */
  private[core] def drain(budget: Duration): UIO[Unit] =
    for {
      _       <- draining.set(true)
      running <- inFlight.get
      _       <- ZIO.logInfo(s"Stopping: refusing new requests, waiting up to $budget for $running running")
      _       <- inFlight.get.repeat(Schedule.spaced(50.millis) && Schedule.recurWhile[Int](_ > 0) && Schedule.upTo(budget))
      left    <- inFlight.get
      _       <- if (left == 0) ZIO.logInfo("Stopping: no request running")
           else ZIO.logWarning(s"Stopping: drain budget of $budget spent with $left request(s) still running")
    } yield ()
}

object RequestGate {

  /** The headers a browser may read on a credentialed response; the `*` serves non-credentialed callers. */
  private[core] val exposedHeaders: List[String] = List("Retry-After", notProcessedHeader, "*")

  /** The paths that keep answering while the gate refuses, with or without a trailing slash. */
  private[webapi] val exemptPaths: Set[List[String]] = Set(
    List("health"),
    List("version"),
    List("ingest", "health"),
    List("ingest", "info"),
    List("ingest", "metrics"),
  )

  // A preflight does no work, and a refused one would fail CORS so the browser never sees the 503.
  private def isExempt(req: Request): Boolean =
    req.method == Method.OPTIONS || exemptPaths.contains(req.path.segments.toList)

  private val refusals = Metric.counter("dsp_gate_refusals_total")

  private val refusalMessage =
    s"DSP-API is not accepting requests right now and did not process this one. Retry after $retryAfterSeconds seconds."

  /** The error shape of ADR-0010: a `message`, and the same problem with a code an app can translate in `errors`. */
  private[core] val refusalBody: String =
    ErrorResponse.coded(serviceUnavailableCode, refusalMessage).toJson

  private def refuse(req: Request, reason: String): UIO[Response] =
    refusals.tagged("reason", reason).increment.as {
      Response
        .json(refusalBody)
        .status(Status.ServiceUnavailable)
        .addHeaders(
          Headers(
            "Retry-After"      -> retryAfterSeconds.toString,
            notProcessedHeader -> "true",
            "Connection"       -> "close",
          ) ++ corsHeaders(req),
        )
    }

  // Mirrors the CORS policy of DspApiServer.serverOptions; change both together.
  private def corsHeaders(req: Request): Headers =
    req.headers.get("Origin").fold(Headers.empty) { origin =>
      Headers(
        "Access-Control-Allow-Origin"      -> origin,
        "Access-Control-Allow-Credentials" -> "true",
        "Access-Control-Expose-Headers"    -> exposedHeaders.mkString(", "),
        "Vary"                             -> "Origin",
      )
    }

  /**
   * The gate, draining when its scope closes, and probing Fuseki while it is open. It requires `Server` so that, the
   * layer being built after the server, its finalizer runs before the server's: the listener stays open while the gate
   * answers `503`. Wire it only through `DspApiServer.gatedServerLayer`, which builds both in that order.
   */
  private[core] val layer: URLayer[Server & KnoraApi & FusekiAvailability & TriplestoreService, RequestGate] =
    ZLayer.scoped {
      for {
        _           <- ZIO.service[Server]
        budget      <- ZIO.serviceWith[KnoraApi](_.shutdown.drainBudget)
        fuseki      <- ZIO.service[FusekiAvailability]
        triplestore <- ZIO.service[TriplestoreService]
        gate        <- Ref.make(false).zipWith(Ref.make(0))(new RequestGate(_, _, fuseki))
        // Interruptible, or the probe's own timeout could not stop a hanging check when the layer is built in an
        // uninterruptible region.
        _ <- fuseki.keepProbing(triplestore.probeConnection()).interruptible.forkScoped
        _ <- ZIO.addFinalizer(gate.drain(budget))
      } yield gate
    }
}
