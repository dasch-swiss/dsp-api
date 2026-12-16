/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ingest.gateways

import swiss.dasch.api.LoggedOutTokenCheck
import zio.UIO
import zio.URLayer
import zio.ZLayer

import org.knora.webapi.slice.security.contract.LoggedOutTokens

/** Ingest's logout check, answered by security. An unavailable answer is a defect (500), never a pass. */
final class LoggedOutTokenCheckLive(loggedOutTokens: LoggedOutTokens) extends LoggedOutTokenCheck {
  def isLoggedOut(tokenId: String): UIO[Boolean] =
    loggedOutTokens.isLoggedOut(tokenId).orDieWith(e => IllegalStateException(s"Logged-out tokens unavailable: $e"))
}

object LoggedOutTokenCheckLive {
  val layer: URLayer[LoggedOutTokens, LoggedOutTokenCheck] = ZLayer.fromFunction(LoggedOutTokenCheckLive(_))
}
