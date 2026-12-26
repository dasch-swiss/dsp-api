/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security

import org.junit.runner.RunWith
import zio.Clock
import zio.Task
import zio.ZIO
import zio.durationInt
import zio.test.TestAspect
import zio.test.TestClock
import zio.test.ZIOSpecDefault
import zio.test.assertTrue

import java.time.Instant

import org.knora.sparqlbuilder.*
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.infrastructure.TokenId
import org.knora.webapi.store.triplestore.api.HeldFuseki
import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class LoggedOutTokensLiveSpec extends ZIOSpecDefault {

  /** A store as a freshly started API sees it: nothing in memory, only what the triplestore holds. */
  private val restarted = ZIO.scoped(LoggedOutTokensLive.layer.build).map(_.get[LoggedOutTokensLive])

  private def tokenId(id: String, expiresIn: Long = 3600): Task[TokenId] =
    Clock.instant.map(now => TokenId(id, now.plusSeconds(expiresIn)))

  private val graph     = LoggedOutTokensLive.graph
  private val expiresAt = Iri.unsafeFrom("http://www.knora.org/data/logged-out-tokens#expiresAt")

  private def loadedTokens(tokens: List[TokenId]): String = {
    val rows = tokens.map { token =>
      s"""{"token":{"type":"uri","value":"http://rdfh.ch/logged-out-tokens/${token.value}"},""" +
        s""""expiresAt":{"type":"literal","value":"${token.expiresAt}"}}"""
    }
    s"""{"head":{"vars":["token","expiresAt"]},"results":{"bindings":[${rows.mkString(",")}]}}"""
  }

  private val storedIds: ZIO[TriplestoreService, Throwable, Seq[String]] =
    ZIO.serviceWithZIO[TriplestoreService](
      _.query(Select(sparql"""|SELECT ?token
                              |WHERE {
                              |  GRAPH $graph {
                              |    ?token $expiresAt ?expiresAt .
                              |  }
                              |}""".render)).map(_.getCol("token")),
    )

  val spec = suite("LoggedOutTokensLive")(
    test("a logged-out token is still logged out after a restart") {
      for {
        token <- tokenId("token-1")
        _     <- restarted.flatMap(_.add(token))
        found <- restarted.flatMap(_.isLoggedOut("token-1"))
        other <- restarted.flatMap(_.isLoggedOut("token-2"))
      } yield assertTrue(found, !other)
    },
    test("an expired token is not loaded after a restart, and the next logout removes it from the graph and memory") {
      for {
        _             <- TestClock.setTime(Instant.parse("2026-12-16T12:00:00Z"))
        tokens        <- restarted
        _             <- tokenId("expiring", expiresIn = 60).flatMap(tokens.add)
        _             <- TestClock.adjust(2.minutes)
        loadedExpired <- restarted.flatMap(_.isLoggedOut("expiring"))
        storedBefore  <- storedIds
        _             <- tokenId("fresh").flatMap(tokens.add)
        storedAfter   <- storedIds
        keptExpired   <- tokens.isLoggedOut("expiring")
      } yield assertTrue(
        !loadedExpired,
        storedBefore.size == 1,
        storedAfter == Seq("http://rdfh.ch/logged-out-tokens/fresh"),
        !keptExpired,
      )
    },
    test("a token id that is not base64url is refused and not stored") {
      for {
        tokens <- restarted
        exit   <- tokenId("a> <b").flatMap(tokens.add).exit
        stored <- storedIds
      } yield assertTrue(exit.isFailure, stored.isEmpty)
    },
    test("clearing the caches drops the in-memory copy, so a reset triplestore is read again") {
      for {
        tokens      <- restarted
        _           <- tokenId("token-1").flatMap(tokens.add)
        _           <- ZIO.serviceWithZIO[TriplestoreService](_.query(Update(sparql"DROP GRAPH $graph".render)))
        beforeClear <- tokens.isLoggedOut("token-1")
        _           <- ZIO.serviceWithZIO[CacheManager](_.clearAll())
        afterClear  <- tokens.isLoggedOut("token-1")
      } yield assertTrue(beforeClear, !afterClear)
    },
    test("a logout with an unknown outcome is known to the instance once its write is done") {
      (for {
        held    <- ZIO.service[HeldFuseki]
        token   <- tokenId("token-1")
        _       <- held.answerReads(stored => loadedTokens(if (stored.isEmpty) Nil else List(token)))
        tokens  <- restarted
        running <- RequestWrites.recorded(tokens.add(token)).fork
        _       <- held.awaitReceived(1)
        _       <- TestClock.adjust(40.seconds)
        unknown <- running.await
        during  <- tokens.isLoggedOut("token-1")
        _       <- held.answer(HeldFuseki.Answer.Success)
        _       <- tokens.isLoggedOut("token-1").repeatUntil(identity)
      } yield assertTrue(unknown.isFailure, !during)).provide(HeldFuseki.layer, CacheManager.layer)
    } @@ TestAspect.timeout(30.seconds),
    test("a stored expiry that does not parse keeps its token logged out") {
      val subject = Iri.unsafeFrom("http://rdfh.ch/logged-out-tokens/no-time-zone")
      val noZone  = Literal.typed("2099-01-01T00:00:00", Iri.unsafeFrom("http://www.w3.org/2001/XMLSchema#dateTime"))
      val insert  = Update(sparql"""|INSERT DATA {
                                     |  GRAPH $graph {
                                     |    $subject $expiresAt $noZone .
                                     |  }
                                     |}""".render)
      for {
        _     <- ZIO.serviceWithZIO[TriplestoreService](_.query(insert))
        found <- restarted.flatMap(_.isLoggedOut("no-time-zone"))
      } yield assertTrue(found)
    },
  ).provide(CacheManager.layer, TriplestoreServiceInMemory.emptyLayer, TestStringFormatter.layer)
}
