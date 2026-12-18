/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import com.nimbusds.jose.JOSEException
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.KeySourceException
import com.nimbusds.jose.jwk.source.JWKSource
import com.nimbusds.jose.jwk.source.JWKSourceBuilder
import com.nimbusds.jose.proc.BadJOSEException
import com.nimbusds.jose.proc.JWSVerificationKeySelector
import com.nimbusds.jose.proc.SecurityContext
import com.nimbusds.jose.util.DefaultResourceRetriever
import com.nimbusds.jose.util.JSONObjectUtils
import com.nimbusds.jwt.JWTParser
import com.nimbusds.oauth2.sdk.AuthorizationCode
import com.nimbusds.oauth2.sdk.AuthorizationCodeGrant
import com.nimbusds.oauth2.sdk.ParseException as OAuthParseException
import com.nimbusds.oauth2.sdk.ResponseType
import com.nimbusds.oauth2.sdk.Scope
import com.nimbusds.oauth2.sdk.TokenRequest
import com.nimbusds.oauth2.sdk.auth.ClientSecretPost
import com.nimbusds.oauth2.sdk.auth.Secret
import com.nimbusds.oauth2.sdk.http.HTTPRequest
import com.nimbusds.oauth2.sdk.http.HTTPResponse
import com.nimbusds.oauth2.sdk.id.ClientID
import com.nimbusds.oauth2.sdk.id.Issuer
import com.nimbusds.oauth2.sdk.id.State
import com.nimbusds.oauth2.sdk.pkce.CodeChallengeMethod
import com.nimbusds.oauth2.sdk.pkce.CodeVerifier
import com.nimbusds.oauth2.sdk.token.BearerAccessToken
import com.nimbusds.openid.connect.sdk.AuthenticationRequest
import com.nimbusds.openid.connect.sdk.Nonce
import com.nimbusds.openid.connect.sdk.OIDCTokenResponse
import com.nimbusds.openid.connect.sdk.OIDCTokenResponseParser
import com.nimbusds.openid.connect.sdk.Prompt
import com.nimbusds.openid.connect.sdk.UserInfoRequest
import com.nimbusds.openid.connect.sdk.UserInfoResponse
import com.nimbusds.openid.connect.sdk.validators.IDTokenValidator
import zio.*
import zio.json.*
import zio.json.ast.Json

import java.text.ParseException
import scala.util.Try

final class OidcProviderLive(settings: Option[OidcSettings], jwkSource: OidcSettings => JWKSource[SecurityContext])
    extends OidcProvider {

  private val validator: Option[IDTokenValidator] = settings.map(s =>
    new IDTokenValidator(
      new Issuer(s.issuer),
      new ClientID(s.clientId),
      new JWSVerificationKeySelector[SecurityContext](JWSAlgorithm.RS256, jwkSource(s)),
      null,
    ),
  )

  private val configured: IO[OidcError, OidcSettings] = ZIO.fromOption(settings).orElseFail(OidcError.ServerError)

  def authorization: IO[OidcError, OidcAuthorization] =
    configured.flatMap(s =>
      ZIO.attempt {
        val state    = new State()
        val nonce    = new Nonce()
        val verifier = new CodeVerifier()
        val builder  = new AuthenticationRequest.Builder(
          ResponseType.CODE,
          new Scope(s.scopes*),
          new ClientID(s.clientId),
          s.redirectUri,
        ).endpointURI(s.authorizationEndpoint)
          .state(state)
          .nonce(nonce)
          .codeChallenge(verifier, CodeChallengeMethod.S256)
        val request = s.prompt.fold(builder)(p => builder.prompt(Prompt.parse(p))).build()
        OidcAuthorization(request.toURI, state.getValue, nonce.getValue, verifier.getValue)
      }.flatMapError(unexpected),
    )

  def exchangeCode(code: String, codeVerifier: String): IO[OidcError, OidcTokens] =
    configured.flatMap(s =>
      attemptBlocking {
        val grant =
          new AuthorizationCodeGrant(new AuthorizationCode(code), s.redirectUri, new CodeVerifier(codeVerifier))
        val auth    = new ClientSecretPost(new ClientID(s.clientId), new Secret(s.clientSecret.stringValue))
        val request = new TokenRequest.Builder(s.tokenEndpoint, auth, grant).build().toHTTPRequest
        OIDCTokenResponseParser.parse(send(request))
      } { case _: OAuthParseException | _: IllegalArgumentException => OidcError.IdpError }.flatMap {
        case response: OIDCTokenResponse =>
          val tokens = response.getOIDCTokens
          ZIO
            .fromOption(Option(tokens.getIDTokenString))
            .orElseFail(OidcError.InvalidToken)
            .map(OidcTokens(_, tokens.getAccessToken.getValue))
        case response if response.indicatesSuccess() => ZIO.fail(OidcError.InvalidToken)
        case _                                       => ZIO.fail(OidcError.IdpError)
      },
    )

  def validateIdToken(idToken: String, nonce: String): IO[OidcError, OidcIdToken] =
    ZIO
      .fromOption(validator)
      .orElseFail(OidcError.ServerError)
      .flatMap(v =>
        attemptBlocking(v.validate(JWTParser.parse(idToken), new Nonce(nonce))) {
          case _: KeySourceException                                                                    => OidcError.ServerError
          case _: BadJOSEException | _: JOSEException | _: ParseException | _: IllegalArgumentException =>
            OidcError.InvalidToken
        },
      )
      .flatMap(claims => toJson(claims.toJSONString).map(OidcIdToken(claims.getSubject.getValue, _)))

  def userInfo(accessToken: String, subject: String): IO[OidcError, Json.Obj] =
    configured.flatMap(s =>
      attemptBlocking {
        UserInfoResponse.parse(
          send(new UserInfoRequest(s.userinfoEndpoint, new BearerAccessToken(accessToken)).toHTTPRequest),
        )
      } {
        case _: OAuthParseException      => OidcError.IdpError
        case _: IllegalArgumentException => OidcError.InvalidToken
      }.flatMap { response =>
        if (!response.indicatesSuccess()) ZIO.fail(OidcError.IdpError)
        else
          ZIO
            .fromOption(Option(response.toSuccessResponse.getUserInfo))
            .orElseFail(OidcError.InvalidToken)
            .filterOrFail(_.getSubject.getValue == subject)(OidcError.InvalidToken)
            .flatMap(info => toJson(info.toJSONString))
      },
    )

  def unverifiedAccessTokenClaims(accessToken: String): UIO[Option[Json.Obj]] =
    ZIO.succeed(
      Try(JSONObjectUtils.toJSONString(JWTParser.parse(accessToken).getJWTClaimsSet.toJSONObject)).toOption
        .flatMap(_.fromJson[Json.Obj].toOption),
    )

  private def send(request: HTTPRequest): HTTPResponse = {
    request.setConnectTimeout(OidcProviderLive.TimeoutMillis)
    request.setReadTimeout(OidcProviderLive.TimeoutMillis)
    request.setFollowRedirects(false)
    request.send()
  }

  private def toJson(raw: String): IO[OidcError, Json.Obj] =
    ZIO.fromEither(raw.fromJson[Json.Obj]).orElseFail(OidcError.InvalidToken)

  private def attemptBlocking[A](f: => A)(errors: PartialFunction[Throwable, OidcError]): IO[OidcError, A] =
    ZIO.attemptBlocking(f).flatMapError(e => errors.lift(e).fold(unexpected(e))(ZIO.succeed(_)))

  private def unexpected(e: Throwable): UIO[OidcError] =
    ZIO.logWarning(s"OIDC provider call failed with ${e.getClass.getName}").as(OidcError.ServerError)
}

object OidcProviderLive {

  private val TimeoutMillis = 5000
  private val JwksSizeLimit = 512000

  private def remoteJwkSource(settings: OidcSettings): JWKSource[SecurityContext] =
    JWKSourceBuilder
      .create[SecurityContext](
        settings.jwksUri.toURL,
        new DefaultResourceRetriever(TimeoutMillis, TimeoutMillis, JwksSizeLimit),
      )
      .build()

  val layer: URLayer[Option[OidcSettings], OidcProvider] =
    ZLayer.fromFunction((settings: Option[OidcSettings]) => new OidcProviderLive(settings, remoteJwkSource))
}
