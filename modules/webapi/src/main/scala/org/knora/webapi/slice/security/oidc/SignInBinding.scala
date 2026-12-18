/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import java.nio.charset.StandardCharsets.US_ASCII
import java.nio.charset.StandardCharsets.UTF_8
import java.security.MessageDigest
import java.util.Base64
import scala.util.matching.Regex

import org.knora.webapi.slice.common.StringValueCompanion
import org.knora.webapi.slice.common.Value.StringValue

final case class SignInBinding private (override val value: String) extends StringValue {
  def isBoundTo(verifier: String): Boolean =
    SignInBinding.VerifierPattern.matches(verifier) && MessageDigest.isEqual(
      value.getBytes(US_ASCII),
      SignInBinding.challengeOf(verifier).getBytes(US_ASCII),
    )
}

object SignInBinding extends StringValueCompanion[SignInBinding] {

  private val Pattern: Regex = "^[A-Za-z0-9_-]{43}$".r

  private val VerifierPattern: Regex = "^[A-Za-z0-9._~-]{43,128}$".r

  def from(value: String): Either[String, SignInBinding] =
    if (Pattern.matches(value)) Right(SignInBinding(value))
    else Left("A binding must be 43 unpadded base64url characters.")

  def challengeOf(verifier: String): String =
    Base64.getUrlEncoder.withoutPadding.encodeToString(
      MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(UTF_8)),
    )
}
