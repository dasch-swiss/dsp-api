/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc.api

import sttp.model.headers.Cookie.SameSite
import sttp.model.headers.CookieValueWithMeta
import zio.*

import java.time.Instant

import dsp.errors.NotFoundException
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.security.oidc.OidcCallback
import org.knora.webapi.slice.security.oidc.OidcLoginAttempts
import org.knora.webapi.slice.security.oidc.OidcLoginError
import org.knora.webapi.slice.security.oidc.OidcService
import org.knora.webapi.slice.security.oidc.OidcSettings
import org.knora.webapi.slice.security.oidc.SignInBinding
import org.knora.webapi.slice.security.oidc.api.OidcEndpoints.*

final class OidcRestService(settings: Option[OidcSettings], service: OidcService) {

  private val secure = settings.exists(_.redirectUri.getScheme.equalsIgnoreCase("https"))

  private val clearedCookie = stateCookie("", 0).copy(expires = Some(Instant.EPOCH))

  def login(binding: SignInBinding): IO[OidcLoginError, (String, CookieValueWithMeta)] =
    service
      .login(binding)
      .map(authorization =>
        (authorization.url.toString, stateCookie(authorization.state, OidcLoginAttempts.Ttl.toSeconds)),
      )

  def callback(
    code: Option[String],
    state: Option[String],
    error: Option[String],
    cookieState: Option[String],
  ): UIO[(String, CookieValueWithMeta)] =
    service.callback(OidcCallback(cookieState, state, code, error)).map(uri => (uri.toString, clearedCookie))

  def token(request: OidcTokenRequest): IO[InvalidHandoffCode.type, OidcTokenResponse] =
    service.redeem(request.code, request.verifier).someOrFail(InvalidHandoffCode).map(OidcTokenResponse(_))

  def claims(user: User): IO[NotFoundException, OidcClaimsResponse] =
    service
      .claims(user.userIri)
      .someOrFail(NotFoundException("No edu-ID sign-in is recorded for this user."))
      .map(c => OidcClaimsResponse(c.idToken, c.accessToken, c.userInfo, c.receivedAt))

  private def stateCookie(value: String, maxAgeSeconds: Long): CookieValueWithMeta =
    CookieValueWithMeta.unsafeApply(
      value = value,
      maxAge = Some(maxAgeSeconds),
      path = Some(s"/$Base"),
      secure = secure,
      httpOnly = true,
      sameSite = Some(SameSite.Lax),
    )
}

object OidcRestService {
  val layer = ZLayer.derive[OidcRestService]
}
