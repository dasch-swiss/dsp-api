/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.contract

import zio.IO
import zio.ULayer
import zio.ZIO
import zio.ZLayer

/** The test double of [[LoggedOutTokens]]: `LoggedOutTokensContractSpec` runs it against the real implementation. */
final class LoggedOutTokensInMemory(loggedOut: Set[String], unavailable: Boolean) extends LoggedOutTokens {
  def isLoggedOut(tokenId: String): IO[LoggedOutTokensError, Boolean] =
    if (unavailable) ZIO.fail(LoggedOutTokensError.Unavailable("test double set to unavailable"))
    else ZIO.succeed(loggedOut.contains(tokenId))
}

object LoggedOutTokensInMemory {
  def layer(loggedOut: Set[String] = Set.empty): ULayer[LoggedOutTokens] =
    ZLayer.succeed(LoggedOutTokensInMemory(loggedOut, unavailable = false))

  val unavailable: ULayer[LoggedOutTokens] = ZLayer.succeed(LoggedOutTokensInMemory(Set.empty, unavailable = true))
}
