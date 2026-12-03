/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.api

import sttp.client4.SttpClientException
import sttp.client4.httpclient.zio.HttpClientZioBackend
import sttp.client4.testing.ResponseStub
import zio.*

import java.net.ConnectException

import org.knora.webapi.config.AppConfig
import org.knora.webapi.config.Triplestore
import org.knora.webapi.store.triplestore.impl.TriplestoreServiceLive

/**
 * A Fuseki that can be switched off and on, behind the real triplestore client. While up it answers the server check
 * with the configured dataset and every query with an empty result; while down it refuses every connection.
 */
final class StubFuseki private (up: Ref[Boolean]) {
  val goDown: UIO[Unit]   = up.set(false)
  val comeBack: UIO[Unit] = up.set(true)

  private def client(config: Triplestore, fuseki: FusekiAvailability): TriplestoreService = {
    val server =
      s"""{"version":"stub","startDateTime":"","uptime":0,"datasets":[""" +
        s"""{"ds.name":"/${config.fuseki.repositoryName}","ds.state":true,"ds.services":[]}]}"""
    val emptyResult = """{"head":{"vars":[]},"results":{"bindings":[]}}"""
    val backend     = HttpClientZioBackend.stub.whenAnyRequest.thenRespondF { request =>
      up.get.flatMap {
        case true =>
          val isServerCheck = request.uri.path.lastOption.contains("server")
          ZIO.succeed(ResponseStub.adjust(if (isServerCheck) server else emptyResult))
        case false =>
          ZIO.fail(new SttpClientException.ConnectException(request, new ConnectException("Connection refused")))
      }
    }
    TriplestoreServiceLive(config, backend, fuseki, TriplestoreServiceLive.ProbeBackend(backend))
  }
}

object StubFuseki {

  /** The stub, its client and the availability flag the client reports to; the stub starts up. */
  val layer: ULayer[StubFuseki & TriplestoreService & FusekiAvailability] =
    AppConfig.layer >>> ZLayer.fromZIOEnvironment {
      for {
        config <- ZIO.service[Triplestore]
        fuseki <- FusekiAvailability.make
        stub   <- Ref.make(true).map(new StubFuseki(_))
      } yield ZEnvironment(stub, stub.client(config, fuseki), fuseki)
    }
}
