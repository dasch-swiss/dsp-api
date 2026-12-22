/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security

import zio.Clock
import zio.IO
import zio.Ref
import zio.Task
import zio.UIO
import zio.URLayer
import zio.ZIO
import zio.ZLayer

import java.time.Instant
import scala.util.Try

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.infrastructure.TokenId
import org.knora.webapi.slice.security.contract.LoggedOutTokens
import org.knora.webapi.slice.security.contract.LoggedOutTokensError
import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

/**
 * The ids of logged-out tokens with their expiry, in the graph [[LoggedOutTokensLive.graph]], so a logout outlasts a
 * restart. Requests check an in-memory copy, loaded on first use (`RequestGate` refuses requests while Fuseki is
 * unreachable) and dropped by `CacheManager.clearAll`. A logout writes the graph before the copy: a failed write fails
 * the logout and drops the copy, so that the graph decides whether the token is still valid.
 */
final class LoggedOutTokensLive private (
  triplestore: TriplestoreService,
  copy: Ref.Synchronized[Option[Map[String, Instant]]],
) extends LoggedOutTokens {

  def isLoggedOut(tokenId: String): IO[LoggedOutTokensError, Boolean] =
    loaded.mapBoth(e => LoggedOutTokensError.Unavailable(e.getMessage), _.contains(tokenId))

  def add(token: TokenId): Task[Unit] =
    for {
      _ <- ZIO
             .fail(IllegalArgumentException(s"Not a token id: ${token.value}"))
             .unless(LoggedOutTokensLive.tokenIdPattern.matches(token.value))
      _   <- loaded
      now <- Clock.instant
      _   <- triplestore
             .query(LoggedOutTokensLive.addQuery(token, now))
             .onError(_ => RequestWrites.onceWritten(forget))
      _ <- copy.update(_.map(_.filter((_, expiry) => expiry.isAfter(now)) + (token.value -> token.expiresAt)))
    } yield ()

  private def forget: UIO[Unit] = copy.set(None)

  private def loaded: Task[Map[String, Instant]] =
    copy.get.flatMap {
      case Some(ids) => ZIO.succeed(ids)
      case None      =>
        copy.modifyZIO {
          case Some(ids) => ZIO.succeed((ids, Some(ids)))
          case None      => LoggedOutTokensLive.load(triplestore).map(ids => (ids, Some(ids)))
        }
    }
}

object LoggedOutTokensLive {

  val graph: Iri                = Iri.unsafeFrom("http://www.knora.org/data/logged-out-tokens")
  private val expiresAt         = Iri.unsafeFrom("http://www.knora.org/data/logged-out-tokens#expiresAt")
  private val tokenIriNamespace = "http://rdfh.ch/logged-out-tokens/"

  /** Token ids are dsp-api's base64url UUIDs; the check keeps any other value out of the IRI. */
  private val tokenIdPattern = "[A-Za-z0-9_-]{1,64}".r

  /** A stored expiry that does not parse keeps its token logged out: one bad row must not stop authentication. */
  private def load(triplestore: TriplestoreService): Task[Map[String, Instant]] =
    for {
      now  <- Clock.instant
      rows <- triplestore.query(Select(loadQuery(now)))
      ids  <- ZIO.foreach(rows.flatMap(row => row.rowMap.get("token").zip(row.rowMap.get("expiresAt")))) {
               (iri, expiry) =>
                 val tokenId = iri.stripPrefix(tokenIriNamespace)
                 Try(Instant.parse(expiry)).toOption match {
                   case Some(instant) => ZIO.succeed(tokenId -> instant)
                   case None          =>
                     ZIO
                       .logWarning(s"Logged-out token $tokenId has an unreadable expiry '$expiry'")
                       .as(tokenId -> Instant.MAX)
                 }
             }
    } yield ids.toMap

  private def loadQuery(now: Instant): String = {
    val nowLiteral = Literal.dateTime(now)
    sparql"""|SELECT ?token ?expiresAt
             |WHERE {
             |  GRAPH $graph {
             |    ?token $expiresAt ?expiresAt .
             |  }
             |  FILTER(?expiresAt > $nowLiteral)
             |}""".render
  }

  private def addQuery(token: TokenId, now: Instant): Update = {
    val subject    = Iri.unsafeFrom(tokenIriNamespace + token.value)
    val expiry     = Literal.dateTime(token.expiresAt)
    val nowLiteral = Literal.dateTime(now)
    Update(
      sparql"""|DELETE {
               |  GRAPH $graph {
               |    ?expired $expiresAt ?expiredAt .
               |  }
               |}
               |WHERE {
               |  GRAPH $graph {
               |    ?expired $expiresAt ?expiredAt .
               |  }
               |  FILTER(?expiredAt <= $nowLiteral)
               |} ;
               |INSERT DATA {
               |  GRAPH $graph {
               |    $subject $expiresAt $expiry .
               |  }
               |}""".render,
    )
  }

  val layer: URLayer[TriplestoreService & CacheManager, LoggedOutTokensLive & LoggedOutTokens] =
    ZLayer.fromZIO(
      for {
        triplestore <- ZIO.service[TriplestoreService]
        copy        <- Ref.Synchronized.make(Option.empty[Map[String, Instant]])
        tokens       = new LoggedOutTokensLive(triplestore, copy)
        _           <- ZIO.serviceWithZIO[CacheManager](_.onClearAll(tokens.forget))
      } yield tokens,
    ) >+> ZLayer.service[LoggedOutTokensLive].map(env => env.add[LoggedOutTokens](env.get))
}
