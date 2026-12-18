/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.api

import zio.UIO
import zio.ULayer
import zio.ZIO
import zio.ZLayer

/** Whether a token, by its id (`jti`), was logged out. dsp-api provides it: it holds the logged-out tokens. */
trait LoggedOutTokenCheck {
  def isLoggedOut(tokenId: String): UIO[Boolean]
}

object LoggedOutTokenCheck {

  /** For tests that do not log tokens out. */
  val none: ULayer[LoggedOutTokenCheck] = ZLayer.succeed(new LoggedOutTokenCheck {
    def isLoggedOut(tokenId: String): UIO[Boolean] = ZIO.succeed(false)
  })
}
