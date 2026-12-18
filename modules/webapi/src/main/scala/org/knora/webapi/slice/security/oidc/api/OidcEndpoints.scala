/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc.api

import sttp.model.HeaderNames
import sttp.model.StatusCode
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.zio.jsonBody
import sttp.tapir.json.zio.schemaForZioJsonObject
import zio.*
import zio.json.*
import zio.json.ast.Json

import java.time.Instant

import org.knora.webapi.slice.common.api.BaseEndpoints
import org.knora.webapi.slice.common.api.Policy
import org.knora.webapi.slice.security.oidc.OidcLoginError
import org.knora.webapi.slice.security.oidc.SignInBinding

final class OidcEndpoints(baseEndpoints: BaseEndpoints) {
  import OidcEndpoints.{*, given}

  val getLogin = baseEndpoints
    .publicPolicyEndpoint(loginErrors, loginReason)
    .get
    .in(Base / "login")
    .in(
      query[SignInBinding]("binding")
        .description(
          "The unpadded base64url SHA-256 hash of a random verifier the app keeps; redeeming the one-time code needs that verifier.",
        )
        .example(SignInBinding.unsafeFrom("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM")),
    )
    .out(statusCode(StatusCode.Found))
    .out(header[String](HeaderNames.Location))
    .out(setCookie(StateCookie))
    .tag(Tag)
    .description(
      s"Starts a sign-in with edu-ID: redirects to the identity provider. A prototype, served only when the edu-ID sign-in is switched on. ${requirement(loginReason)}",
    )

  val getCallback = baseEndpoints
    .publicPolicyEndpoint(callbackErrors, callbackReason)
    .get
    .in(Base / "callback")
    .in(query[Option[String]]("code"))
    .in(query[Option[String]]("state"))
    .in(query[Option[String]]("error"))
    .in(cookie[Option[String]](StateCookie))
    .out(statusCode(StatusCode.Found))
    .out(header[String](HeaderNames.Location))
    .out(setCookie(StateCookie))
    .out(header(HeaderNames.CacheControl, "no-store"))
    .out(header("Referrer-Policy", "no-referrer"))
    .tag(Tag)
    .description(
      s"Completes a sign-in with edu-ID and redirects to the app, with a one-time code or an error code in the fragment. ${requirement(callbackReason)}",
    )

  val postToken = baseEndpoints
    .publicPolicyEndpoint(tokenErrors, tokenReason)
    .post
    .in(Base / "token")
    .in(
      jsonBody[OidcTokenRequest].example(
        OidcTokenRequest("one-time-code", Some("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk")),
      ),
    )
    .out(header(HeaderNames.CacheControl, "no-store"))
    .out(jsonBody[OidcTokenResponse].example(OidcTokenResponse("eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9")))
    .tag(Tag)
    .description(
      s"Exchanges the one-time code of an edu-ID sign-in, with the verifier whose hash started it, for a dsp-api token; a code is valid once, for 60 seconds. ${requirement(tokenReason)}",
    )

  val getClaims = baseEndpoints
    .authenticatedPolicyEndpoint(claimsReason)
    .get
    .in(Base / "claims")
    .out(header(HeaderNames.CacheControl, "no-store"))
    .out(jsonBody[OidcClaimsResponse].example(OidcClaimsResponse.example))
    .tag(Tag)
    .description(
      s"Returns the claims of the requesting user's last edu-ID sign-in since the server started: those of the ID token, of the access token when it is a JWT, and of userinfo. Answers 404 when there are none. ${Policy.Authenticated(claimsReason).requirement}",
    )
}

object OidcEndpoints {
  val layer = ZLayer.derive[OidcEndpoints]

  val StateCookie = "DspOidcState"
  val Base        = "oidc"

  private val Tag = "OIDC"

  private val loginReason    = "Anonymous by nature: starts a sign-in."
  private val callbackReason = "Anonymous by nature: the identity provider returns the browser here."
  private val tokenReason    = "Anonymous by nature: the one-time code is the credential."
  private val claimsReason   = "A user sees only the claims of their own edu-ID sign-in."

  private def requirement(reason: String) = Policy.Public(reason).requirement

  given Codec[String, SignInBinding, CodecFormat.TextPlain] = Codec.string.mapEither(SignInBinding.from)(_.value)

  final case class OidcTokenRequest(code: String, verifier: Option[String])
  object OidcTokenRequest {
    given JsonCodec[OidcTokenRequest] = DeriveJsonCodec.gen[OidcTokenRequest]
  }

  final case class OidcTokenResponse(token: String)
  object OidcTokenResponse {
    given JsonCodec[OidcTokenResponse] = DeriveJsonCodec.gen[OidcTokenResponse]
  }

  final case class OidcClaimsResponse(
    idToken: Json.Obj,
    accessToken: Option[Json.Obj],
    userInfo: Json.Obj,
    receivedAt: Instant,
  )
  object OidcClaimsResponse {
    given JsonCodec[OidcClaimsResponse] = DeriveJsonCodec.gen[OidcClaimsResponse]

    val example: OidcClaimsResponse = OidcClaimsResponse(
      Json.Obj("sub" -> Json.Str("a1b2c3"), "public_id" -> Json.Str("123456789")),
      Some(Json.Obj("scope" -> Json.Arr(Json.Str("openid"), Json.Str("public_id")))),
      Json.Obj("preferred_username" -> Json.Str("jdoe")),
      Instant.parse("2026-12-18T10:00:00Z"),
    )
  }

  final case class OidcErrorResponse(message: String)
  object OidcErrorResponse {
    given JsonCodec[OidcErrorResponse] = DeriveJsonCodec.gen[OidcErrorResponse]
  }

  case object InvalidHandoffCode

  private def fixed(status: StatusCode, message: String): EndpointOutput[Unit] =
    statusCode(status).and(jsonBody[OidcErrorResponse].map(_ => ())(_ => OidcErrorResponse(message)))

  private val loginErrors: EndpointOutput[OidcLoginError] = oneOf[OidcLoginError](
    oneOfVariantSingletonMatcher(
      fixed(StatusCode.ServiceUnavailable, "Too many sign-ins are in progress. Try again in a few minutes."),
    )(OidcLoginError.TooManyAttempts),
    oneOfVariantSingletonMatcher(fixed(StatusCode.InternalServerError, "Internal server error"))(
      OidcLoginError.Unavailable,
    ),
  )

  private val callbackErrors: EndpointOutput[Unit] = statusCode(StatusCode.InternalServerError)

  private val tokenErrors: EndpointOutput[InvalidHandoffCode.type] =
    fixed(StatusCode.BadRequest, "The code is unknown, used or expired.")
      .map(_ => InvalidHandoffCode)(_ => ())
}
