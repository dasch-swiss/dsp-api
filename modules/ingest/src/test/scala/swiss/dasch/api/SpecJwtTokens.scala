/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.api

import swiss.dasch.api.AuthService.*
import swiss.dasch.config.Configuration.JwtConfig
import zio.*
import zio.json.*

import java.time.Instant
import java.util.UUID

import org.knora.jwt.JwtClaim
import org.knora.jwt.JwtCodec

object SpecJwtTokens {
  def validToken(): URIO[JwtConfig, String]                      = createToken()
  def expiredToken(expiration: Instant): URIO[JwtConfig, String] = createToken(expiration = Some(expiration))
  def tokenWithInvalidSignature(): URIO[JwtConfig, String]       =
    createToken(secret = Some("invalid-secret".getBytes(java.nio.charset.StandardCharsets.UTF_8)))
  def tokenWithInvalidAudience(): URIO[JwtConfig, String] = createToken(audience = Some(Set("invalid-audience")))
  def tokenWithInvalidIssuer(): URIO[JwtConfig, String]   = createToken(issuer = Some("invalid-issuer"))
  def tokenWithMissingSubject(): URIO[JwtConfig, String]  = createToken(subject = None)
  def createToken(
    issuer: Option[String] = None,
    subject: Option[String] = Some("some-subject"),
    audience: Option[Set[String]] = None,
    expiration: Option[Instant] = None,
    secret: Option[Array[Byte]] = None,
    scope: Option[String] = None,
    jwtId: Option[String] = Some(UUID.randomUUID().toString),
  ): URIO[JwtConfig, String] =
    for {
      now       <- Clock.instant
      jwtConfig <- ZIO.service[JwtConfig]
      claim      = JwtClaim(
                content = JwtContents(scope).toJson,
                issuer = issuer.orElse(Some(jwtConfig.issuer)),
                subject = subject,
                audience = audience.orElse(Some(Set(jwtConfig.audience))),
                issuedAt = Some(now.getEpochSecond),
                expiration = expiration.orElse(Some(now.plusSeconds(3600))).map(_.getEpochSecond),
                jwtId = jwtId,
              )
    } yield JwtCodec.encode(claim, secret.getOrElse(jwtConfig.secret.getBytes(java.nio.charset.StandardCharsets.UTF_8)))
}
