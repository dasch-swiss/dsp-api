/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ingest.gateways

import org.junit.runner.RunWith
import swiss.dasch.api.LoggedOutTokenCheck
import zio.ZIO
import zio.test.ZIOSpecDefault
import zio.test.assertTrue

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.security.contract.LoggedOutTokensInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class LoggedOutTokenCheckLiveSpec extends ZIOSpecDefault {

  private def isLoggedOut(tokenId: String) = ZIO.serviceWithZIO[LoggedOutTokenCheck](_.isLoggedOut(tokenId))

  val spec = suite("LoggedOutTokenCheckLive")(
    test("answers what security answers") {
      for {
        loggedOut <- isLoggedOut("logged-out")
        other     <- isLoggedOut("other")
      } yield assertTrue(loggedOut, !other)
    }.provide(LoggedOutTokenCheckLive.layer, LoggedOutTokensInMemory.layer(Set("logged-out"))),
    test("dies when security cannot answer, so the token is never let through") {
      for {
        exit <- isLoggedOut("any").exit
      } yield assertTrue(exit.isFailure)
    }.provide(LoggedOutTokenCheckLive.layer, LoggedOutTokensInMemory.unavailable),
  )
}
