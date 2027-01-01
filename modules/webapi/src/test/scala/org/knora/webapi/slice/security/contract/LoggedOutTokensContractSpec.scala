/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.contract

import org.junit.runner.RunWith
import zio.Clock
import zio.ZIO
import zio.test.Spec
import zio.test.ZIOSpecDefault
import zio.test.assertTrue

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.infrastructure.TokenId
import org.knora.webapi.slice.security.LoggedOutTokensLive
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

/** Runs the same behaviour against the real [[LoggedOutTokens]] and its double, so the double cannot drift. */
@RunWith(classOf[DspZTestJUnitRunner])
class LoggedOutTokensContractSpec extends ZIOSpecDefault {

  private def contractSuite[R](name: String, withLoggedOut: Set[String] => ZIO[R, Any, LoggedOutTokens]) =
    suite(name)(
      test("a logged-out token is logged out, any other token is not") {
        for {
          tokens    <- withLoggedOut(Set("logged-out"))
          loggedOut <- tokens.isLoggedOut("logged-out")
          other     <- tokens.isLoggedOut("other")
        } yield assertTrue(loggedOut, !other)
      },
    )

  private val live: Set[String] => ZIO[CacheManager & TriplestoreServiceInMemory, Any, LoggedOutTokens] = ids =>
    for {
      tokens <- ZIO.scoped(LoggedOutTokensLive.layer.build).map(_.get[LoggedOutTokensLive])
      now    <- Clock.instant
      _      <- ZIO.foreachDiscard(ids)(id => tokens.add(TokenId(id, now.plusSeconds(3600))))
    } yield tokens

  private val inMemory: Set[String] => ZIO[Any, Nothing, LoggedOutTokens] = ids =>
    ZIO.succeed(LoggedOutTokensInMemory(ids, unavailable = false))

  val spec: Spec[Any, Any] = suite("LoggedOutTokens contract")(
    contractSuite("LoggedOutTokensLive", live)
      .provide(CacheManager.layer, TriplestoreServiceInMemory.emptyLayer, TestStringFormatter.layer),
    contractSuite("LoggedOutTokensInMemory", inMemory),
  )
}
