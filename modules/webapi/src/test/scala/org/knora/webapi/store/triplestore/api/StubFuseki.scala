/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.api

import sttp.client4.StringBody
import sttp.client4.SttpClientException
import sttp.client4.httpclient.zio.HttpClientZioBackend
import sttp.client4.testing.ResponseStub
import zio.*

import java.net.ConnectException

import org.knora.webapi.config.AppConfig
import org.knora.webapi.config.Triplestore
import org.knora.webapi.store.triplestore.impl.TriplestoreServiceLive
import org.knora.webapi.store.triplestore.impl.TriplestoreWriteQueue

/**
 * A Fuseki that can be switched off and on, behind the real triplestore client. While up it answers the server check
 * with the configured dataset and every query with an empty result; while down it refuses every connection.
 */
final class StubFuseki private (up: Ref[Boolean], unanswered: Promise[Nothing, Unit]) {
  val awaitUnanswered: UIO[Unit] = unanswered.await
  val goDown: UIO[Unit]          = up.set(false)
  val comeBack: UIO[Unit]        = up.set(true)

  private def client(
    config: Triplestore,
    fuseki: FusekiAvailability,
    queue: TriplestoreWriteQueue,
  ): TriplestoreService = {
    val server =
      s"""{"version":"stub","startDateTime":"","uptime":0,"datasets":[""" +
        s"""{"ds.name":"/${config.fuseki.repositoryName}","ds.state":true,"ds.services":[]}]}"""
    val emptyResult = """{"head":{"vars":[]},"results":{"bindings":[]}}"""
    val backend     = HttpClientZioBackend.stub.whenAnyRequest.thenRespondF { request =>
      val isUnanswered = request.body match {
        case StringBody(text, _, _) => text == StubFuseki.unansweredUpdate
        case _                      => false
      }
      if (isUnanswered) unanswered.succeed(()) *> ZIO.never
      else
        up.get.flatMap {
          case true =>
            val isServerCheck = request.uri.path.lastOption.contains("server")
            ZIO.succeed(ResponseStub.adjust(if (isServerCheck) server else emptyResult))
          case false =>
            ZIO.fail(new SttpClientException.ConnectException(request, new ConnectException("Connection refused")))
        }
    }
    TriplestoreServiceLive(config, backend, fuseki, TriplestoreServiceLive.ProbeBackend(backend), queue)
  }
}

object StubFuseki {

  val unansweredUpdate = "UNANSWERED"

  /** The stub, its client and the availability flag the client reports to; the stub starts up. */
  val layer: ULayer[StubFuseki & TriplestoreService & FusekiAvailability] =
    AppConfig.layer >>> ZLayer.fromZIOEnvironment {
      for {
        config <- ZIO.serviceWith[Triplestore](_.copy(writeQueueTimeout = 500.millis))
        fuseki <- FusekiAvailability.make
        queue  <- TriplestoreWriteQueue.make
        stub   <- Ref.make(true).zipWith(Promise.make[Nothing, Unit])(new StubFuseki(_, _))
      } yield ZEnvironment(stub, stub.client(config, fuseki, queue), fuseki)
    }
}
