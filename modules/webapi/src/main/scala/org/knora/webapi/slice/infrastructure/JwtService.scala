/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.infrastructure

import zio.Clock
import zio.Duration
import zio.IO
import zio.Random
import zio.Task
import zio.UIO
import zio.ZIO
import zio.ZLayer
import zio.durationInt
import zio.json.ast.Json

import java.time.Instant
import scala.util.Success

import dsp.errors.BadCredentialsException
import dsp.valueobjects.Iri
import dsp.valueobjects.UuidUtil
import org.knora.jwt.JwtClaim
import org.knora.jwt.JwtCodec
import org.knora.jwt.JwtHeader
import org.knora.webapi.IRI
import org.knora.webapi.config.DspIngestConfig
import org.knora.webapi.config.JwtConfig
import org.knora.webapi.slice.admin.domain.model.UserIri

case class Jwt(jwtString: String, expiration: Long)

/** The id (`jti` claim) and expiry of a token that validates. */
final case class TokenId(value: String, expiresAt: Instant)

/**
 * Provides functions for creating, decoding, and validating JWT tokens.
 */
trait JwtService {

  /**
   * Creates a JWT.
   *
   * @param user the user IRI that will be encoded into the token.
   * @param content   any other content to be included in the token.
   * @return a [[String]] containing the JWT.
   */
  def createJwt(user: UserIri, scope: Scope, content: Map[String, Json] = Map.empty): UIO[Jwt]

  def createJwtForDspIngest(): UIO[Jwt]

  /**
   * Validates a JWT and makes sure that the required headers and claims are present. Logged-out tokens still
   * validate here: `Authenticator` rejects them.
   *
   * @param token  the JWT.
   * @return the Jwt or fails with BadCredentialsException.
   */
  def parseToken(token: String): IO[BadCredentialsException, Jwt]

  /** Validates a JWT like [[parseToken]] and returns its id and expiry. */
  def tokenId(token: String): IO[BadCredentialsException, TokenId]

  /**
   * Extracts the encoded user IRI. This method also makes sure that the required headers and claims are present.
   *
   * @param token  the JWT.
   * @return an optional [[IRI]].
   */
  def extractUserIriFromToken(token: String): Task[Option[IRI]]
}

final case class JwtServiceLive(
  private val jwtConfig: JwtConfig,
  private val dspIngestConfig: DspIngestConfig,
) extends JwtService {
  private val header: String = """{"typ":"JWT","alg":"HS256"}"""
  private val audience       = Set("Knora", "Sipi", dspIngestConfig.audience)
  private val secretBytes    = jwtConfig.secret.getBytes(java.nio.charset.StandardCharsets.UTF_8)

  override def createJwt(userIri: UserIri, scope: Scope, content: Map[String, Json] = Map.empty): UIO[Jwt] =
    createJwtToken(jwtConfig.issuerAsString(), userIri.value, audience, scope, Some(Json.Obj(content.toSeq*)))

  override def createJwtForDspIngest(): UIO[Jwt] =
    createJwtToken(
      jwtConfig.issuerAsString(),
      jwtConfig.issuerAsString(),
      Set(dspIngestConfig.audience),
      Scope.admin,
      expiration = Some(10.minutes),
    )

  private def createJwtToken(
    issuer: IRI,
    subject: IRI,
    audience: Set[IRI],
    scope: Scope,
    content: Option[Json.Obj] = None,
    expiration: Option[Duration] = None,
  ) =
    for {
      now  <- Clock.instant
      uuid <- Random.nextUUID
      exp   = now.plus(expiration.getOrElse(jwtConfig.expiration))
      claim = JwtClaim(
                content = content.getOrElse(Json.Obj()).toString,
                issuer = Some(issuer),
                subject = Some(subject),
                audience = Some(audience),
                issuedAt = Some(now.getEpochSecond),
                expiration = Some(exp.getEpochSecond),
                jwtId = Some(UuidUtil.base64Encode(uuid)),
              ) + ("scope", scope.toScopeString)
    } yield Jwt(JwtCodec.encode(header, claim.toJson, secretBytes), exp.getEpochSecond)

  override def parseToken(str: String): IO[BadCredentialsException, Jwt] =
    decodeToken(str) match {
      case Some((_, claim)) => ZIO.succeed(Jwt(str, claim.expiration.getOrElse(0L)))
      case None             => ZIO.fail(BadCredentialsException("Invalid JWT token"))
    }

  override def tokenId(str: String): IO[BadCredentialsException, TokenId] =
    decodeToken(str).flatMap { case (_, claim) =>
      claim.jwtId.zip(claim.expiration).map((id, exp) => TokenId(id, Instant.ofEpochSecond(exp)))
    } match {
      case Some(id) => ZIO.succeed(id)
      case None     => ZIO.fail(BadCredentialsException("Invalid JWT token"))
    }

  /**
   * Extracts the encoded user IRI. This method also makes sure that the required headers and claims are present.
   *
   * @param token  the JWT.
   * @return an optional [[IRI]].
   */
  override def extractUserIriFromToken(token: String): Task[Option[IRI]] =
    ZIO.attempt(decodeToken(token)).map(_.flatMap { case (_, claims) => claims.subject })

  /**
   * Decodes and validates a JWT token.
   *
   * @param token  the token to be decoded.
   * @return the token's header and claim, or `None` if the token is invalid.
   */
  private def decodeToken(token: String): Option[(JwtHeader, JwtClaim)] =
    JwtCodec.decodeAll(token, secretBytes) match {
      case Success((header: JwtHeader, claim: JwtClaim, _)) =>
        val missingRequiredContent: Boolean = Set(
          header.typ.isDefined,
          claim.issuer == jwtConfig.issuer,
          claim.subject.isDefined,
          claim.jwtId.isDefined,
          claim.issuedAt.isDefined,
          claim.expiration.isDefined,
          claim.audience.isDefined,
        ).contains(false)

        if (!missingRequiredContent) {
          claim.subject.flatMap(iri => Iri.validateAndEscapeIri(iri).toOption.map(_ => (header, claim)))
        } else {
          None
        }

      case _ => None
    }
}

object JwtServiceLive {
  val layer = ZLayer.derive[JwtServiceLive]
}
