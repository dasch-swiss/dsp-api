/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import com.typesafe.config.ConfigFactory
import org.junit.runner.RunWith
import zio.*
import zio.config.*
import zio.config.typesafe.TypesafeConfigProvider
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.config.AppConfig
import org.knora.webapi.config.OidcConfig
import org.knora.webapi.slice.admin.domain.model.UserIri

@RunWith(classOf[DspZTestJUnitRunner])
class OidcSettingsSpec extends ZIOSpecDefault {

  private val secret = "dummy-client-secret-for-tests"

  private val valid = OidcConfig(
    issuer = "https://idp.example.org:443/realms/test",
    authorizationEndpoint = "https://idp.example.org/realms/test/authorize",
    tokenEndpoint = "https://idp.example.org/realms/test/access_token",
    userinfoEndpoint = "https://idp.example.org/realms/test/userinfo",
    jwksUri = "https://idp.example.org/realms/test/jwk_uri",
    clientId = "test-client",
    clientSecret = Config.Secret(secret),
    scopes = "openid profile public_id",
    redirectUri = "http://localhost:3333/oidc/callback",
    appCallbackUrl = "http://localhost:4200/auth/callback",
    prompt = "login",
    userMapping = """{"abc123": "http://rdfh.ch/users/root"}""",
  )

  private def failsWith(config: OidcConfig, expected: String) = {
    val result = OidcSettings.from(config)
    assertTrue(result.left.exists(_.contains(expected)), result.left.forall(!_.contains(secret)))
  }

  private def settingsLayerWith(overrides: String) =
    read(
      AppConfig.config from TypesafeConfigProvider.fromTypesafeConfig(
        ConfigFactory.parseString(overrides).withFallback(ConfigFactory.load()).getConfig("app").resolve,
      ),
    ).orDie.flatMap(config =>
      ZIO.serviceWith[Option[OidcSettings]](identity).provide(OidcSettings.layer, ZLayer.succeed(config)),
    )

  def spec: Spec[Any, Any] = suite("OidcSettings")(
    test("with the flag on, the layer fails on invalid settings without showing the secret") {
      settingsLayerWith(
        s"""app.features.allow-edu-id-login = true
           |app.oidc.client-secret = "$secret"
           |app.oidc.user-mapping = "not json"""".stripMargin,
      ).exit.map(exit =>
        assertTrue(
          exit.causeOption.flatMap(_.dieOption).exists(_.getMessage.contains("app.oidc.user-mapping")),
          exit.causeOption.flatMap(_.dieOption).forall(!_.getMessage.contains(secret)),
        ),
      )
    },
    test("with the flag off, the layer provides no settings without validating them") {
      settingsLayerWith(
        """app.features.allow-edu-id-login = false
          |app.oidc.client-secret = ""
          |app.oidc.user-mapping = "not json"""".stripMargin,
      ).map(settings => assertTrue(settings.isEmpty))
    },
    test("with the flag on, the layer provides the settings") {
      settingsLayerWith(
        s"""app.features.allow-edu-id-login = true
           |app.oidc.client-secret = "$secret"""".stripMargin,
      ).map(settings => assertTrue(settings.isDefined))
    },
    test("accept the valid settings, keeping the issuer verbatim") {
      val result = OidcSettings.from(valid)
      assertTrue(
        result.map(_.issuer) == Right("https://idp.example.org:443/realms/test"),
        result.map(_.scopes) == Right(List("openid", "profile", "public_id")),
        result.map(_.prompt) == Right(Some("login")),
        result.map(_.userMapping) == Right(
          Map(PublicId.unsafeFrom("abc123") -> UserIri.unsafeFrom("http://rdfh.ch/users/root")),
        ),
      )
    },
    test("an empty prompt means no prompt parameter") {
      assertTrue(OidcSettings.from(valid.copy(prompt = "")).map(_.prompt) == Right(None))
    },
    test("an https app callback URL on any host is accepted") {
      assertTrue(OidcSettings.from(valid.copy(appCallbackUrl = "https://app.dev.dasch.swiss/auth/callback")).isRight)
    },
    test("reject a blank client secret") {
      failsWith(valid.copy(clientSecret = Config.Secret("  ")), "app.oidc.client-secret must be set")
    },
    test("reject a URL that is not absolute") {
      failsWith(valid.copy(tokenEndpoint = "/realms/test/access_token"), "app.oidc.token-endpoint")
    },
    test("reject an issuer that is not https") {
      failsWith(valid.copy(issuer = "http://idp.example.org:443/realms/test"), "app.oidc.issuer must use https")
    },
    test("reject an IdP endpoint that is not https") {
      failsWith(valid.copy(jwksUri = "http://idp.example.org/realms/test/jwk_uri"), "app.oidc.jwks-uri must use https")
    },
    test("reject an http redirect URI on a host other than localhost") {
      failsWith(valid.copy(redirectUri = "http://api.dev.dasch.swiss/oidc/callback"), "app.oidc.redirect-uri")
    },
    test("reject a prompt that is not an OpenID Connect prompt value") {
      failsWith(valid.copy(prompt = "logn"), "app.oidc.prompt")
    },
    test("reject an http app callback URL on a host other than localhost") {
      failsWith(valid.copy(appCallbackUrl = "http://app.dev.dasch.swiss/auth/callback"), "app.oidc.app-callback-url")
    },
    test("reject an app callback URL with a fragment, as the sign-in outcome is passed in the fragment") {
      failsWith(valid.copy(appCallbackUrl = "http://localhost:4200/auth/callback#x"), "must not have a fragment")
    },
    test("reject an app callback URL with an empty fragment") {
      failsWith(valid.copy(appCallbackUrl = "http://localhost:4200/auth/callback#"), "must not have a fragment")
    },
    test("an app callback URL with a query is accepted") {
      assertTrue(OidcSettings.from(valid.copy(appCallbackUrl = "http://localhost:4200/auth/callback?a=b")).isRight)
    },
    test("reject scopes without openid") {
      failsWith(valid.copy(scopes = "profile public_id"), "app.oidc.scopes")
    },
    test("reject a mapping that is not a JSON object of strings") {
      failsWith(valid.copy(userMapping = """["abc123"]"""), "app.oidc.user-mapping must be a JSON object")
    },
    test("reject a mapping key outside the public_id charset") {
      failsWith(valid.copy(userMapping = """{"abc-123": "http://rdfh.ch/users/root"}"""), "not a public_id")
    },
    test("reject a mapping value that is not a user IRI") {
      failsWith(valid.copy(userMapping = """{"abc123": "http://rdfh.ch/projects/0001"}"""), "invalid user IRI")
    },
    test("no error message echoes a configured value, so a secret pasted into the wrong setting stays hidden") {
      failsWith(valid.copy(userMapping = s"""{"abc123": "$secret"}"""), "invalid user IRI")
    },
  )
}
