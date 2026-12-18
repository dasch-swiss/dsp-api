/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import zio.*
import zio.json.ast.Json

import java.net.URI
import java.nio.charset.StandardCharsets.UTF_8
import java.security.MessageDigest

import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.security.Authenticator
import org.knora.webapi.slice.security.AuthenticatorError

enum OidcLoginError {
  case TooManyAttempts
  case Unavailable
}

final case class OidcCallback(
  cookieState: Option[String],
  state: Option[String],
  code: Option[String],
  error: Option[String],
)

final class OidcService(
  settings: Option[OidcSettings],
  provider: OidcProvider,
  attempts: OidcLoginAttempts,
  handoffCodes: OidcHandoffCodes,
  claimsStore: OidcClaimsStore,
  authenticator: Authenticator,
) {

  def login(binding: SignInBinding): IO[OidcLoginError, OidcAuthorization] =
    provider.authorization
      .tapError(e => ZIO.logError(s"OIDC authorization failed with ${e.code}"))
      .orElseFail(OidcLoginError.Unavailable)
      .tap(a =>
        attempts.put(a.state, LoginAttempt(a.nonce, a.codeVerifier, binding)).orElseFail(OidcLoginError.TooManyAttempts),
      )

  def callback(request: OidcCallback): UIO[URI] =
    ZIO
      .fromOption(settings)
      .orDieWith(_ => IllegalStateException("the edu-ID routes are registered without OIDC settings"))
      .flatMap(config =>
        complete(config, request).either
          .catchAllDefect(defect =>
            ZIO.logError(s"OIDC callback failed with ${defect.getClass.getName}").as(Left(OidcError.ServerError)),
          )
          .tap(outcome => ZIO.logInfo(s"OIDC callback ended with ${outcome.fold(_.code, _ => "success")}"))
          .map(redirect(config.appCallbackUrl, _)),
      )

  def redeem(handoffCode: String, verifier: Option[String]): UIO[Option[String]] =
    handoffCodes.redeem(handoffCode, verifier)

  def claims(user: UserIri): UIO[Option[OidcClaims]] = claimsStore.get(user)

  private def complete(config: OidcSettings, request: OidcCallback): IO[OidcError, String] =
    for {
      attempt  <- takeAttempt(request.cookieState, request.state)
      _        <- ZIO.fail(OidcError.IdpError).when(request.error.isDefined)
      code     <- ZIO.fromOption(request.code).orElseFail(OidcError.IdpError)
      tokens   <- provider.exchangeCode(code, attempt.codeVerifier)
      idToken  <- provider.validateIdToken(tokens.idToken, attempt.nonce)
      userInfo <- provider.userInfo(tokens.accessToken, idToken.subject)
      publicId <- publicIdOf(idToken.claims, userInfo)
      userIri  <- ZIO.fromOption(config.userMapping.get(publicId)).orElseFail(OidcError.UnmappedUser(publicId))
      jwt      <- authenticator.issueToken(userIri).mapBoth(issueError, _._2)
      access   <- provider.unverifiedAccessTokenClaims(tokens.accessToken)
      now      <- Clock.instant
      _        <- claimsStore.put(userIri, OidcClaims(idToken.claims, access, userInfo, now))
      handoff  <- handoffCodes.issue(Handoff(jwt.jwtString, attempt.binding)).orElseFail(OidcError.ServerError)
    } yield handoff

  private def takeAttempt(cookieState: Option[String], state: Option[String]): IO[OidcError, LoginAttempt] =
    (cookieState, state) match {
      case (Some(cookie), Some(s)) if MessageDigest.isEqual(cookie.getBytes(UTF_8), s.getBytes(UTF_8)) =>
        attempts.take(s).someOrFail(OidcError.InvalidState)
      case _ => ZIO.fail(OidcError.InvalidState)
    }

  private def publicIdOf(idToken: Json.Obj, userInfo: Json.Obj): IO[OidcError, PublicId] =
    ZIO
      .fromOption(claim(idToken, "public_id").orElse(claim(userInfo, "public_id")).flatMap(_.asString))
      .flatMap(value => ZIO.fromEither(PublicId.from(value)))
      .orElseFail(OidcError.InvalidToken)

  private def claim(claims: Json.Obj, name: String): Option[Json] =
    claims.fields.collectFirst { case (`name`, value) => value }

  private def issueError(error: AuthenticatorError): OidcError = error match {
    case AuthenticatorError.UserNotFound | AuthenticatorError.UserNotActive => OidcError.InactiveUser
    case AuthenticatorError.BadCredentials                                  => OidcError.ServerError
  }

  private def redirect(appCallbackUrl: URI, outcome: Either[OidcError, String]): URI = {
    val fragment = outcome match {
      case Right(handoffCode)                   => s"code=$handoffCode"
      case Left(e @ OidcError.UnmappedUser(id)) => s"error=${e.code}&public_id=${id.value}"
      case Left(e)                              => s"error=${e.code}"
    }
    URI.create(s"$appCallbackUrl#$fragment")
  }
}

object OidcService {
  val layer = ZLayer.derive[OidcService]
}
