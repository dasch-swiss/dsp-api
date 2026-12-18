/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import zio.*

import java.security.SecureRandom
import java.util.Base64

final case class Handoff(token: String, binding: SignInBinding)

final class OidcHandoffCodes(store: SingleUseStore[String, Handoff]) {

  def issue(handoff: Handoff): IO[SingleUseStore.Full.type, String] =
    ZIO.succeed(OidcHandoffCodes.newCode()).tap(store.put(_, handoff))

  def redeem(code: String, verifier: Option[String]): UIO[Option[String]] =
    store.take(code).map(_.collect { case Handoff(token, binding) if verifier.exists(binding.isBoundTo) => token })
}

object OidcHandoffCodes {
  private val random = new SecureRandom()

  private def newCode(): String = {
    val bytes = new Array[Byte](32)
    random.nextBytes(bytes)
    Base64.getUrlEncoder.withoutPadding.encodeToString(bytes)
  }

  def make(capacity: Int): UIO[OidcHandoffCodes] =
    SingleUseStore.make[String, Handoff](60.seconds, capacity).map(new OidcHandoffCodes(_))

  val layer: ULayer[OidcHandoffCodes] = ZLayer.fromZIO(make(capacity = 1000))
}
