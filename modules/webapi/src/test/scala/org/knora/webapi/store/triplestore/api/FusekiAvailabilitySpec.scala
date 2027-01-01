/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.api

import org.junit.runner.RunWith
import sttp.client4.*
import sttp.client4.httpclient.zio.HttpClientZioBackend
import zio.*
import zio.test.*

import java.net.ConnectException
import java.net.SocketException
import java.net.UnknownHostException
import java.net.http.HttpConnectTimeoutException
import java.net.http.HttpTimeoutException

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.config.AppConfig
import org.knora.webapi.config.Triplestore
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.RawSparqlRequest
import org.knora.webapi.store.triplestore.errors.TriplestoreConnectionException
import org.knora.webapi.store.triplestore.errors.TriplestoreTimeoutException
import org.knora.webapi.store.triplestore.impl.TriplestoreServiceLive
import org.knora.webapi.store.triplestore.impl.TriplestoreWriteQueue

@RunWith(classOf[DspZTestJUnitRunner])
class FusekiAvailabilitySpec extends ZIOSpecDefault {

  private val sttpRequest = basicRequest.get(uri"http://localhost:3030/$$/ping")

  private val refusedError        = new SttpClientException.ConnectException(sttpRequest, new ConnectException("refused"))
  private val unknownHostError    = new SttpClientException.ConnectException(sttpRequest, new UnknownHostException("db"))
  private val resetError          = new SttpClientException.ReadException(sttpRequest, new SocketException("reset"))
  private val connectTimeoutError =
    new SttpClientException.TimeoutException(sttpRequest, new HttpConnectTimeoutException("connect timed out"))
  private val readTimeoutError =
    new SttpClientException.TimeoutException(sttpRequest, new HttpTimeoutException("request timed out"))

  private val refused: Task[Unit]     = ZIO.fail(refusedError)
  private val reset: Task[Unit]       = ZIO.fail(resetError)
  private val unknownHost: Task[Unit] = ZIO.fail(unknownHostError)
  private val answered: Task[Unit]    = ZIO.unit
  // The probe client fails on a Fuseki answer it cannot read; that is still an answer.
  private val answeredOddly: Task[Unit] = ZIO.fail(new RuntimeException("unexpected answer"))
  private val hanging: Task[Unit]       = ZIO.never

  /** A triplestore whose every HTTP call throws `error` from the client, as the real one does when Fuseki is gone. */
  private def triplestoreFailingWith(error: Exception, fuseki: FusekiAvailability) =
    ZIO.service[Triplestore].zipWith(TriplestoreWriteQueue.make) { (config, writeQueue) =>
      val backend = HttpClientZioBackend.stub.whenAnyRequest.thenThrow(error)
      TriplestoreServiceLive(config, backend, fuseki, TriplestoreServiceLive.ProbeBackend(backend), writeQueue)
    }

  private def flipsAfterRequestFailingWith(error: Exception) =
    for {
      fuseki      <- FusekiAvailability.make
      triplestore <- triplestoreFailingWith(error, fuseki)
      _           <- triplestore.checkTriplestore()
      available   <- fuseki.isAvailable
    } yield !available

  /** Whether a call failing with `error` starts a probe without waiting for the probe interval. */
  private def probesAtOnceAfterRequestFailingWith(error: Exception) =
    for {
      fuseki      <- FusekiAvailability.make
      triplestore <- triplestoreFailingWith(error, fuseki)
      probes      <- Ref.make(0)
      second      <- Promise.make[Nothing, Unit]
      check        = probes.updateAndGet(_ + 1).flatMap(n => second.succeed(()).when(n == 2)).unit
      _           <- fuseki.keepProbing(check).fork
      _           <- probes.get.repeatUntil(_ == 1)
      _           <- triplestore.checkTriplestore()
      // The test clock does not move, so the probe interval never passes: only a probe asked for runs.
      probedAgain <- Live.live(second.await.timeout(5.seconds)).map(_.isDefined)
      available   <- fuseki.isAvailable
    } yield (probedAgain, available)

  private def hangingProbe(fuseki: FusekiAvailability) =
    fuseki.probe(hanging).fork.flatMap(f => TestClock.adjust(FusekiAvailability.probeTimeout) *> f.join)

  private val probes = suite("probes")(
    test("go down after two probes in a row could not connect, not after one, and come back after one answer") {
      for {
        fuseki    <- FusekiAvailability.make
        _         <- fuseki.probe(refused)
        afterOne  <- fuseki.isAvailable
        _         <- fuseki.probe(refused)
        afterTwo  <- fuseki.isAvailable
        _         <- fuseki.probe(refused)
        afterMore <- fuseki.isAvailable
        _         <- fuseki.probe(answered)
        recovered <- fuseki.isAvailable
      } yield assertTrue(afterOne, !afterTwo, !afterMore, recovered)
    },
    test("count a reset connection and an unknown host as failed probes") {
      for {
        fuseki <- FusekiAvailability.make
        _      <- fuseki.probe(reset) *> fuseki.probe(unknownHost)
        down   <- fuseki.isAvailable
      } yield assertTrue(!down)
    },
    test("count an answer between two failures as resetting the count") {
      for {
        fuseki    <- FusekiAvailability.make
        _         <- fuseki.probe(refused) *> fuseki.probe(answered) *> fuseki.probe(refused)
        available <- fuseki.isAvailable
      } yield assertTrue(available)
    },
    test("count any answer, even one the client could not read, as reaching Fuseki") {
      for {
        fuseki    <- FusekiAvailability.make
        _         <- fuseki.probe(answeredOddly) *> fuseki.probe(answeredOddly)
        stillUp   <- fuseki.isAvailable
        _         <- fuseki.probe(refused) *> fuseki.probe(refused)
        _         <- fuseki.probe(answeredOddly)
        recovered <- fuseki.isAvailable
      } yield assertTrue(stillUp, recovered)
    },
    test("count a slow answer neither as a failure nor as a recovery") {
      for {
        fuseki      <- FusekiAvailability.make
        _           <- hangingProbe(fuseki) *> hangingProbe(fuseki)
        stillUp     <- fuseki.isAvailable
        _           <- fuseki.probe(refused) *> fuseki.probe(refused)
        _           <- hangingProbe(fuseki)
        stillDown   <- fuseki.isAvailable
        _           <- fuseki.probe(refused) *> hangingProbe(fuseki) *> fuseki.probe(answered)
        recoveredUp <- fuseki.isAvailable
      } yield assertTrue(stillUp, !stillDown, recoveredUp)
    },
    test("count a probe that dies as inconclusive, and keep probing") {
      val dies: Task[Unit] = ZIO.die(new IllegalStateException("bug in the check"))
      for {
        fuseki    <- FusekiAvailability.make
        _         <- fuseki.probe(refused) *> fuseki.probe(dies) *> fuseki.probe(refused)
        down      <- fuseki.isAvailable
        _         <- fuseki.probe(answered)
        recovered <- fuseki.isAvailable
      } yield assertTrue(!down, recovered)
    },
    test("do not clear an unreachable Fuseki recorded while the successful probe ran") {
      val refusedCall = TriplestoreConnectionException("refused", Some(new ConnectException("refused")))
      for {
        fuseki    <- FusekiAvailability.make
        started   <- Promise.make[Nothing, Unit]
        answer    <- Promise.make[Nothing, Unit]
        running   <- fuseki.probe(started.succeed(()) *> answer.await).fork
        _         <- started.await *> fuseki.recordFailure(refusedCall)
        _         <- answer.succeed(()) *> running.join
        stillDown <- fuseki.isAvailable
        _         <- fuseki.probe(answered)
        recovered <- fuseki.isAvailable
      } yield assertTrue(!stillDown, recovered)
    },
  )

  private val requests = suite("a failed triplestore call")(
    test("flips the flag at once when the connection is refused") {
      flipsAfterRequestFailingWith(refusedError).map(flipped => assertTrue(flipped))
    },
    test("flips the flag at once when the connection is not established in time") {
      flipsAfterRequestFailingWith(connectTimeoutError).map(flipped => assertTrue(flipped))
    },
    test("probes at once instead of flipping the flag when the connection is reset") {
      probesAtOnceAfterRequestFailingWith(resetError).map { case (probed, available) =>
        assertTrue(probed, available)
      }
    },
    test("probes at once instead of flipping the flag when Fuseki's host name does not resolve") {
      probesAtOnceAfterRequestFailingWith(unknownHostError).map { case (probed, available) =>
        assertTrue(probed, available)
      }
    },
    test("does not flip the flag on a read timeout") {
      flipsAfterRequestFailingWith(readTimeoutError).map(flipped => assertTrue(!flipped))
    },
    test("does not flip the flag on an error that is not about the connection") {
      flipsAfterRequestFailingWith(new IllegalStateException("unexpected")).map(flipped => assertTrue(!flipped))
    },
    test("flips the flag at once when the SPARQL passthrough's connection is refused") {
      for {
        fuseki      <- FusekiAvailability.make
        triplestore <- triplestoreFailingWith(refusedError, fuseki)
        _           <- triplestore.rawQuery(RawSparqlRequest("ASK {}", None, Map.empty)).exit
        available   <- fuseki.isAvailable
      } yield assertTrue(!available)
    },
    test("is cleared by one successful probe") {
      for {
        fuseki      <- FusekiAvailability.make
        triplestore <- triplestoreFailingWith(new ConnectException("refused"), fuseki)
        _           <- triplestore.checkTriplestore()
        down        <- fuseki.isAvailable
        _           <- fuseki.probe(answered)
        up          <- fuseki.isAvailable
      } yield assertTrue(!down, up)
    },
  ).provideLayer(AppConfig.layer)

  private val classification = suite("isConnectionLevel")(
    test("finds the connection failure under a wrapping exception") {
      val wrapped = new RuntimeException(
        "wrapped",
        TriplestoreConnectionException("refused", Some(new ConnectException("refused"))),
      )
      assertTrue(FusekiAvailability.isConnectionLevel(wrapped))
    },
    test("counts a reset connection and an unknown host") {
      assertTrue(
        FusekiAvailability.isConnectionLevel(TriplestoreConnectionException("reset", Some(resetError))),
        FusekiAvailability.isConnectionLevel(TriplestoreConnectionException("unknown", Some(unknownHostError))),
      )
    },
    test("ignores a connection exception outside a triplestore failure") {
      assertTrue(!FusekiAvailability.isConnectionLevel(new ConnectException("to some other service")))
    },
    test("ignores a triplestore timeout without a connection cause") {
      assertTrue(!FusekiAvailability.isConnectionLevel(TriplestoreTimeoutException("Query timed out")))
    },
  )

  private val slowQuery = suite("SlowQuery")(
    test("matches a query that timed out") {
      val timeout = TriplestoreTimeoutException("Query timed out", new HttpTimeoutException("request timed out"))
      assertTrue(FusekiAvailability.SlowQuery.unapply(timeout).contains(timeout))
    },
    test("does not match a connect timeout") {
      val timeout = TriplestoreTimeoutException("not connected", new HttpConnectTimeoutException("connect timed out"))
      assertTrue(FusekiAvailability.SlowQuery.unapply(timeout).isEmpty)
    },
  )

  val spec: Spec[Any, Any] = suite("FusekiAvailability")(probes, requests, classification, slowQuery)
}
