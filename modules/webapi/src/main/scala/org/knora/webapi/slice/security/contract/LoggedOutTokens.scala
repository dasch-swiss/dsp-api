/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.contract

import zio.IO

/**
 * Security's contract for other contexts: whether a token was logged out. A token is identified by its id (the `jti`
 * claim). The operation takes no caller, because it is asked while the caller is being authenticated.
 */
trait LoggedOutTokens {
  def isLoggedOut(tokenId: String): IO[LoggedOutTokensError, Boolean]
}

/** No refusal case: anyone may ask. */
enum LoggedOutTokensError {
  case Unavailable(reason: String)
}
