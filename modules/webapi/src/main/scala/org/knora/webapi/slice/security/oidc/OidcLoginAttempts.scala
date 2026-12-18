/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import zio.*

final case class LoginAttempt(nonce: String, codeVerifier: String, binding: SignInBinding)

final class OidcLoginAttempts(store: SingleUseStore[String, LoginAttempt]) {
  def put(state: String, attempt: LoginAttempt): IO[SingleUseStore.Full.type, Unit] = store.put(state, attempt)
  def take(state: String): UIO[Option[LoginAttempt]]                                = store.take(state)
}

object OidcLoginAttempts {
  val Ttl: Duration = 10.minutes

  def make(capacity: Int): UIO[OidcLoginAttempts] =
    SingleUseStore.make[String, LoginAttempt](Ttl, capacity).map(new OidcLoginAttempts(_))

  val layer: ULayer[OidcLoginAttempts] = ZLayer.fromZIO(make(capacity = 1000))
}
