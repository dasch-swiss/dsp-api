/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.proc.SecurityContext
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.nimbusds.oauth2.sdk.util.URLUtils
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.runner.RunWith
import zio.*
import zio.json.ast.Json
import zio.test.*

import java.net.InetSocketAddress
import java.net.URI
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.Date
import java.util.concurrent.atomic.AtomicReference
import scala.jdk.CollectionConverters.*

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class OidcProviderLiveSpec extends ZIOSpecDefault {

  private val issuer   = "https://idp.example.org:443/realms/test"
  private val clientId = "test-client"
  private val nonce    = "test-nonce"

  private val settings = OidcSettings(
    issuer = issuer,
    authorizationEndpoint = URI.create("https://idp.example.org/realms/test/authorize"),
    tokenEndpoint = URI.create("https://idp.example.org/realms/test/access_token"),
    userinfoEndpoint = URI.create("https://idp.example.org/realms/test/userinfo"),
    jwksUri = URI.create("https://idp.example.org/realms/test/jwk_uri"),
    clientId = clientId,
    clientSecret = Config.Secret("dummy-client-secret"),
    scopes = List("openid", "profile", "public_id"),
    redirectUri = URI.create("http://localhost:3333/oidc/callback"),
    appCallbackUrl = URI.create("http://localhost:4200/auth/callback"),
    prompt = Some("login"),
    userMapping = Map.empty,
  )

  private val signingKey: RSAKey  = new RSAKeyGenerator(2048).keyID("known").generate()
  private val unknownKey: RSAKey  = new RSAKeyGenerator(2048).keyID("unknown").generate()
  private val impostorKey: RSAKey = new RSAKeyGenerator(2048).keyID("known").generate()

  private def provider(s: OidcSettings = settings) =
    new OidcProviderLive(Some(s), _ => new ImmutableJWKSet[SecurityContext](new JWKSet(signingKey.toPublicJWK)))

  private def idToken(
    iss: String = issuer,
    aud: String = clientId,
    expiresAt: Instant = Instant.now().plusSeconds(300),
    tokenNonce: String = nonce,
    key: RSAKey = signingKey,
  ): String = {
    val claims = new JWTClaimsSet.Builder()
      .issuer(iss)
      .subject("subject-1")
      .audience(aud)
      .issueTime(Date.from(Instant.now()))
      .expirationTime(Date.from(expiresAt))
      .claim("nonce", tokenNonce)
      .claim("public_id", "abc123")
      .build()
    val jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID).build(), claims)
    jwt.sign(new RSASSASigner(key))
    jwt.serialize()
  }

  private def rejected(token: String) =
    provider().validateIdToken(token, nonce).exit.map(exit => assertTrue(exit == Exit.fail(OidcError.InvalidToken)))

  private def queryOf(uri: URI): Map[String, List[String]] =
    URLUtils.parseParameters(uri.getRawQuery).asScala.view.mapValues(_.asScala.toList).toMap

  private final case class Recorded(path: String, authorization: Option[String], body: String)

  private def idpServer(status: Int, body: String): ZIO[Scope, Throwable, (URI, AtomicReference[Option[Recorded]])] = {
    val recorded = new AtomicReference[Option[Recorded]](None)
    ZIO
      .acquireRelease(ZIO.attempt {
        val server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext(
          "/",
          (exchange: HttpExchange) => {
            val requestBody = new String(exchange.getRequestBody.readAllBytes(), StandardCharsets.UTF_8)
            recorded.set(
              Some(
                Recorded(
                  exchange.getRequestURI.getPath,
                  Option(exchange.getRequestHeaders.getFirst("Authorization")),
                  requestBody,
                ),
              ),
            )
            val bytes = body.getBytes(StandardCharsets.UTF_8)
            exchange.getResponseHeaders.add("Content-Type", "application/json")
            if (status == 302) exchange.getResponseHeaders.add("Location", "http://127.0.0.1:1/elsewhere")
            exchange.sendResponseHeaders(status, bytes.length.toLong)
            exchange.getResponseBody.write(bytes)
            exchange.close()
          },
        )
        server.start()
        server
      })(server => ZIO.succeed(server.stop(0)))
      .map(server => (URI.create(s"http://127.0.0.1:${server.getAddress.getPort}"), recorded))
  }

  private def providerAt(base: URI) =
    provider(settings.copy(tokenEndpoint = base.resolve("/token"), userinfoEndpoint = base.resolve("/userinfo")))

  private val tokenResponse =
    s"""{"access_token":"opaque-access-token","token_type":"Bearer","expires_in":300,"id_token":"${idToken()}"}"""

  def spec: Spec[Any, Any] = suite("OidcProviderLive")(
    suite("exchangeCode")(
      test("post the code, the exact redirect URI and the code verifier with client_secret_post") {
        ZIO.scoped(
          for {
            (base, recorded) <- idpServer(200, tokenResponse)
            tokens           <- providerAt(base).exchangeCode("the-code", "the-code-verifier-0123456789012345678901234")
            form              =
              recorded.get.map(r => URLUtils.parseParameters(r.body).asScala.view.mapValues(_.asScala.toList).toMap)
          } yield assertTrue(
            tokens.accessToken == "opaque-access-token",
            tokens.idToken.nonEmpty,
            recorded.get.exists(r => r.path == "/token" && r.authorization.isEmpty),
            form.flatMap(_.get("grant_type")).contains(List("authorization_code")),
            form.flatMap(_.get("code")).contains(List("the-code")),
            form.flatMap(_.get("redirect_uri")).contains(List("http://localhost:3333/oidc/callback")),
            form.flatMap(_.get("code_verifier")).contains(List("the-code-verifier-0123456789012345678901234")),
            form.flatMap(_.get("client_id")).contains(List(clientId)),
            form.flatMap(_.get("client_secret")).contains(List("dummy-client-secret")),
          ),
        )
      },
      test("fail with IdpError when the token endpoint answers with an error") {
        ZIO
          .scoped(
            idpServer(400, """{"error":"invalid_grant","error_description":"code expired"}""").flatMap((base, _) =>
              providerAt(base).exchangeCode("the-code", "the-code-verifier-0123456789012345678901234").exit,
            ),
          )
          .map(exit => assertTrue(exit == Exit.fail(OidcError.IdpError)))
      },
      test("fail with IdpError on an empty code without calling the token endpoint") {
        ZIO.scoped(for {
          (base, recorded) <- idpServer(200, tokenResponse)
          exit             <- providerAt(base).exchangeCode("", "the-code-verifier-0123456789012345678901234").exit
        } yield assertTrue(exit == Exit.fail(OidcError.IdpError), recorded.get.isEmpty))
      },
      test("do not follow a redirect from the token endpoint") {
        ZIO
          .scoped(
            idpServer(302, "").flatMap((base, _) =>
              providerAt(base).exchangeCode("the-code", "the-code-verifier-0123456789012345678901234").exit,
            ),
          )
          .map(exit => assertTrue(exit == Exit.fail(OidcError.IdpError)))
      },
      test("fail with InvalidToken when the response has no ID token") {
        ZIO
          .scoped(
            idpServer(200, """{"access_token":"opaque-access-token","token_type":"Bearer"}""").flatMap((base, _) =>
              providerAt(base).exchangeCode("the-code", "the-code-verifier-0123456789012345678901234").exit,
            ),
          )
          .map(exit => assertTrue(exit == Exit.fail(OidcError.InvalidToken)))
      },
    ),
    suite("userInfo")(
      test("return the claims, sending the access token as a bearer token") {
        ZIO.scoped(
          for {
            (base, recorded) <- idpServer(200, """{"sub":"subject-1","public_id":"abc123"}""")
            claims           <- providerAt(base).userInfo("opaque-access-token", "subject-1")
          } yield assertTrue(
            claims.get("public_id").contains(Json.Str("abc123")),
            recorded.get.exists(r => r.path == "/userinfo" && r.authorization.contains("Bearer opaque-access-token")),
          ),
        )
      },
      test("fail with InvalidToken when the userinfo sub differs from the ID token sub") {
        ZIO
          .scoped(
            idpServer(200, """{"sub":"someone-else","public_id":"abc123"}""")
              .flatMap((base, _) => providerAt(base).userInfo("opaque-access-token", "subject-1").exit),
          )
          .map(exit => assertTrue(exit == Exit.fail(OidcError.InvalidToken)))
      },
      test("fail with InvalidToken on an empty access token without calling the userinfo endpoint") {
        ZIO.scoped(for {
          (base, recorded) <- idpServer(200, """{"sub":"subject-1"}""")
          exit             <- providerAt(base).userInfo("", "subject-1").exit
        } yield assertTrue(exit == Exit.fail(OidcError.InvalidToken), recorded.get.isEmpty))
      },
      test("fail with IdpError when the userinfo endpoint rejects the access token") {
        ZIO
          .scoped(
            idpServer(401, """{"error":"invalid_token"}""")
              .flatMap((base, _) => providerAt(base).userInfo("opaque-access-token", "subject-1").exit),
          )
          .map(exit => assertTrue(exit == Exit.fail(OidcError.IdpError)))
      },
    ),
    suite("validateIdToken")(
      test("accept a token whose iss is the configured issuer with its :443") {
        provider()
          .validateIdToken(idToken(), nonce)
          .map(token =>
            assertTrue(
              token.subject == "subject-1",
              token.claims.get("public_id").contains(Json.Str("abc123")),
            ),
          )
      },
      test("reject the same token with the issuer without :443") {
        rejected(idToken(iss = "https://idp.example.org/realms/test"))
      },
      test("reject a token for another audience") {
        rejected(idToken(aud = "another-client"))
      },
      test("reject an expired token") {
        rejected(idToken(expiresAt = Instant.now().minusSeconds(3600)))
      },
      test("reject a token with another nonce") {
        rejected(idToken(tokenNonce = "another-nonce"))
      },
      test("reject a token signed with a key the JWK set does not hold") {
        rejected(idToken(key = unknownKey))
      },
      test("reject a token signed with another key under the known key ID") {
        rejected(idToken(key = impostorKey))
      },
      test("reject any token when the expected nonce is empty") {
        provider()
          .validateIdToken(idToken(), "")
          .exit
          .map(exit => assertTrue(exit == Exit.fail(OidcError.InvalidToken)))
      },
      test("reject a value that is not a JWT") {
        rejected("not-a-jwt")
      },
    ),
    suite("authorization")(
      test("carry PKCE S256, the exact redirect URI, the scopes, state, nonce and prompt=login") {
        provider().authorization.map { auth =>
          val query = queryOf(auth.url)
          assertTrue(
            auth.url.toString.startsWith("https://idp.example.org/realms/test/authorize?"),
            query.get("response_type").contains(List("code")),
            query.get("client_id").contains(List(clientId)),
            query.get("code_challenge_method").contains(List("S256")),
            query.get("code_challenge").exists(_.head.nonEmpty),
            query.get("redirect_uri").contains(List("http://localhost:3333/oidc/callback")),
            query.get("scope").contains(List("openid profile public_id")),
            query.get("state").contains(List(auth.state)),
            query.get("nonce").contains(List(auth.nonce)),
            query.get("prompt").contains(List("login")),
            !query.contains("code_verifier"),
          )
        }
      },
      test("carry no prompt parameter when none is configured") {
        provider(settings.copy(prompt = None)).authorization.map(auth =>
          assertTrue(!queryOf(auth.url).contains("prompt")),
        )
      },
      test("use a fresh state, nonce and code verifier for each attempt") {
        for {
          first  <- provider().authorization
          second <- provider().authorization
        } yield assertTrue(
          first.state != second.state,
          first.nonce != second.nonce,
          first.codeVerifier != second.codeVerifier,
        )
      },
    ),
    suite("unverifiedAccessTokenClaims")(
      test("decode the claims of a JWT access token") {
        provider()
          .unverifiedAccessTokenClaims(idToken())
          .map(claims => assertTrue(claims.exists(_.get("sub").contains(Json.Str("subject-1")))))
      },
      test("give None for an opaque access token") {
        provider().unverifiedAccessTokenClaims("opaque-token-value").map(claims => assertTrue(claims.isEmpty))
      },
    ),
    test("every call fails with ServerError when the OIDC settings are absent") {
      val absent = new OidcProviderLive(None, _ => new ImmutableJWKSet[SecurityContext](new JWKSet()))
      for {
        auth     <- absent.authorization.exit
        exchange <- absent.exchangeCode("code", "verifier").exit
        token    <- absent.validateIdToken(idToken(), nonce).exit
        info     <- absent.userInfo("token", "subject-1").exit
      } yield assertTrue(List(auth, exchange, token, info).forall(_ == Exit.fail(OidcError.ServerError)))
    },
  )
}
