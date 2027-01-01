/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc.api

import org.junit.runner.RunWith
import sttp.tapir.server.ziohttp.ZioHttpInterpreter
import zio.*
import zio.http.Body
import zio.http.Header
import zio.http.Request
import zio.http.URL
import zio.json.*
import zio.json.ast.Json
import zio.test.*

import java.net.URI
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.config.AppConfig
import org.knora.webapi.config.OidcConfig
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.responders.IriService
import org.knora.webapi.slice.admin.domain.model.Email
import org.knora.webapi.slice.admin.domain.model.FamilyName
import org.knora.webapi.slice.admin.domain.model.GivenName
import org.knora.webapi.slice.admin.domain.model.GroupIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraUser
import org.knora.webapi.slice.admin.domain.model.Password
import org.knora.webapi.slice.admin.domain.model.SystemAdmin
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.admin.domain.model.UserStatus
import org.knora.webapi.slice.admin.domain.model.Username
import org.knora.webapi.slice.admin.domain.service.AdministrativePermissionService
import org.knora.webapi.slice.admin.domain.service.GroupService
import org.knora.webapi.slice.admin.domain.service.KnoraGroupService
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.KnoraUserRepo
import org.knora.webapi.slice.admin.domain.service.KnoraUserService
import org.knora.webapi.slice.admin.domain.service.KnoraUserToUserConverter
import org.knora.webapi.slice.admin.domain.service.PasswordService
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.admin.domain.service.UserService
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.service.AdministrativePermissionRepoLive
import org.knora.webapi.slice.admin.repo.service.KnoraGroupRepoLive
import org.knora.webapi.slice.admin.repo.service.KnoraProjectRepoLive
import org.knora.webapi.slice.admin.repo.service.KnoraUserRepoLive
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.BaseEndpoints
import org.knora.webapi.slice.common.api.Policy
import org.knora.webapi.slice.common.domain.LanguageCode
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.infrastructure.JwtService
import org.knora.webapi.slice.infrastructure.JwtServiceLive
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheFake
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoLive
import org.knora.webapi.slice.security.Authenticator
import org.knora.webapi.slice.security.AuthenticatorLive
import org.knora.webapi.slice.security.LoggedOutTokensLive
import org.knora.webapi.slice.security.ScopeResolver
import org.knora.webapi.slice.security.oidc.*
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class OidcEndpointsSpec extends ZIOSpecDefault {

  private val appCallback = "http://localhost:4200/auth/callback"
  private val Verifier    = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
  private val Binding     = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"

  private final case class Wire(status: Int, headers: List[(String, String)], body: String) {
    def header(name: String): Option[String] = headers.collectFirst { case (n, v) if n == name.toLowerCase => v }
    def location: String                     = header("location").getOrElse("")
    def fragment: String                     = location.stripPrefix(s"$appCallback#")
    def stateCookie: Option[String]          =
      header("set-cookie").map(_.takeWhile(_ != ';').stripPrefix(s"${OidcEndpoints.StateCookie}="))
  }

  private final class FakeProvider(
    idClaims: Json.Obj = Json.Obj("public_id" -> Json.Str("abc123")),
    userInfo: Json.Obj = Json.Obj(),
    validation: IO[OidcError, Unit] = ZIO.unit,
    exchange: UIO[Unit] = ZIO.unit,
    authorizationFails: Boolean = false,
    accessClaims: Option[Json.Obj] = Some(Json.Obj("scope" -> Json.Str("openid"))),
  ) extends OidcProvider {
    private val counter                     = new AtomicInteger()
    val seen: AtomicReference[List[String]] = new AtomicReference(Nil)

    def authorization: IO[OidcError, OidcAuthorization] =
      ZIO.fail(OidcError.ServerError).when(authorizationFails) *> ZIO.succeed {
        val n = counter.incrementAndGet()
        OidcAuthorization(
          URI.create(s"https://idp.example.org/authorize?n=$n"),
          s"state-$n",
          s"nonce-$n",
          s"verifier-$n",
        )
      }
    def exchangeCode(code: String, codeVerifier: String): IO[OidcError, OidcTokens] =
      ZIO.succeed(seen.updateAndGet(codeVerifier :: _)) *> exchange.as(OidcTokens("raw-id-token", "raw-access-token"))
    def validateIdToken(idToken: String, nonce: String): IO[OidcError, OidcIdToken] =
      ZIO.succeed(seen.updateAndGet(nonce :: _)) *> validation.as(OidcIdToken("subject-1", idClaims))
    def userInfo(accessToken: String, subject: String): IO[OidcError, Json.Obj] = ZIO.succeed(userInfo)
    def unverifiedAccessTokenClaims(accessToken: String): UIO[Option[Json.Obj]] = ZIO.succeed(accessClaims)
  }

  private def createUser(
    status: UserStatus,
    name: String = "username",
  ): ZIO[KnoraUserRepo & PasswordService, Throwable, UserIri] =
    for {
      hash <- ZIO.serviceWith[PasswordService](_.hashPassword(Password.unsafeFrom("secret")))
      user <- ZIO.serviceWithZIO[KnoraUserRepo](
                _.save(
                  KnoraUser(
                    UserIri.makeNew,
                    Username.unsafeFrom(name),
                    Email.unsafeFrom(s"$name@example.com"),
                    FamilyName.unsafeFrom("family"),
                    GivenName.unsafeFrom("given"),
                    hash,
                    LanguageCode.unsafeFrom("en"),
                    status,
                    Chunk.empty[ProjectIri],
                    Chunk.empty[GroupIri],
                    SystemAdmin.IsNotSystemAdmin,
                    Chunk.empty[ProjectIri],
                  ),
                ),
              )
    } yield user.id

  private def settings(mapping: Map[String, UserIri], redirectUri: String): OidcSettings =
    OidcSettings
      .from(
        OidcConfig(
          issuer = "https://idp.example.org:443/realms/test",
          authorizationEndpoint = "https://idp.example.org/realms/test/authorize",
          tokenEndpoint = "https://idp.example.org/realms/test/access_token",
          userinfoEndpoint = "https://idp.example.org/realms/test/userinfo",
          jwksUri = "https://idp.example.org/realms/test/jwk_uri",
          clientId = "test-client",
          clientSecret = Config.Secret("dummy-client-secret-for-tests"),
          scopes = "openid public_id",
          redirectUri = redirectUri,
          appCallbackUrl = appCallback,
          prompt = "login",
          userMapping = mapping.map { case (k, v) => s""""$k": "${v.value}"""" }.mkString("{", ",", "}"),
        ),
      )
      .fold(e => throw new IllegalArgumentException(e), identity)

  private final class Harness(val run: Request => Task[Wire])

  private def harness(
    provider: OidcProvider,
    mapping: Map[String, UserIri],
    attemptsCapacity: Int = 10,
    redirectUri: String = "http://localhost:3333/oidc/callback",
  ): URIO[AppConfig & Authenticator, Harness] =
    for {
      appConfig <- ZIO.service[AppConfig]
      auth      <- ZIO.service[Authenticator]
      attempts  <- OidcLoginAttempts.make(attemptsCapacity)
      codes     <- OidcHandoffCodes.make(10)
      store     <- OidcClaimsStore.make
      s          = Some(settings(mapping, redirectUri))
      service    = OidcService(s, provider, attempts, codes, store, auth)
      enabled    = appConfig.copy(features = appConfig.features.copy(allowEduIdLogin = true))
      base       = BaseEndpoints(auth, new AuthorizationRestService(null, null))
      endpoints  = OidcServerEndpoints(enabled, OidcEndpoints(base), OidcRestService(s, service))
      app        = ZioHttpInterpreter().toHttp(endpoints.serverEndpoints)
    } yield Harness(request =>
      ZIO.scoped(
        for {
          response <- app.runZIO(request)
          body     <- response.body.asString
        } yield Wire(
          response.status.code,
          response.headers.toList.map(h => h.headerName.toLowerCase -> h.renderedValue),
          body,
        ),
      ),
    )

  private def url(p: String): URL = URL.decode(p).getOrElse(throw new IllegalArgumentException(p))

  private def login(h: Harness, query: String = s"?binding=$Binding"): Task[Wire] =
    h.run(Request.get(url(s"/oidc/login$query")))

  private def callback(h: Harness, query: String, cookie: Option[String]): Task[Wire] =
    h.run(
      cookie.foldLeft(Request.get(url(s"/oidc/callback$query")))((r, c) =>
        r.addHeader(Header.Custom("Cookie", s"${OidcEndpoints.StateCookie}=$c")),
      ),
    )

  private def signIn(h: Harness, binding: String = Binding): Task[Wire] =
    login(h, s"?binding=$binding").flatMap(l =>
      callback(h, s"?code=the-code&state=${l.stateCookie.get}", l.stateCookie),
    )

  private def token(h: Harness, code: String, verifier: Option[String] = Some(Verifier)): Task[Wire] =
    h.run(
      Request.post(
        url("/oidc/token"),
        Body.fromString(
          Json.Obj(("code" -> Json.Str(code)) :: verifier.map("verifier" -> Json.Str(_)).toList*).toJson,
        ),
      ),
    )

  private def tokenOf(w: Wire): String = w.body.fromJson[OidcEndpoints.OidcTokenResponse].fold(identity, _.token)

  private def signedIn(h: Harness): Task[(Wire, String)] =
    signIn(h).flatMap(w => token(h, w.fragment.stripPrefix("code=")).map(t => (w, tokenOf(t))))

  private def claims(h: Harness, bearer: Option[String] = None, stateCookie: Option[String] = None): Task[Wire] =
    h.run(
      List(
        bearer.map(Header.Authorization.Bearer(_)),
        stateCookie.map(c => Header.Custom("Cookie", s"${OidcEndpoints.StateCookie}=$c")),
      ).flatten.foldLeft(Request.get(url("/oidc/claims")))(_.addHeader(_)),
    )

  private def hygienic(w: Wire): TestResult = assertTrue(
    w.status == 302,
    w.location.startsWith(s"$appCallback#"),
    w.header("set-cookie").exists(c => c.startsWith(s"${OidcEndpoints.StateCookie}=;") && c.contains("Max-Age=0")),
    w.header("cache-control").contains("no-store"),
    w.header("referrer-policy").contains("no-referrer"),
    !w.location.contains("raw-"),
    !w.location.contains("the-code"),
    !w.location.contains("idp-text"),
    !w.location.contains("access_denied"),
  )

  private def endsWith(error: String)(w: Wire): TestResult = hygienic(w) && assertTrue(w.fragment == s"error=$error")

  private val callbackFailures = suite("a callback that fails redirects with an error code")(
    test("without the state cookie") {
      for {
        h <- harness(new FakeProvider(), Map.empty)
        l <- login(h)
        w <- callback(h, s"?code=the-code&state=${l.stateCookie.get}", None)
      } yield endsWith("invalid_state")(w)
    },
    test("when the cookie and the state differ") {
      for {
        h <- harness(new FakeProvider(), Map.empty)
        l <- login(h)
        w <- callback(h, s"?code=the-code&state=${l.stateCookie.get}", Some("other"))
      } yield endsWith("invalid_state")(w)
    },
    test("when the state was already used") {
      for {
        user  <- createUser(UserStatus.Active)
        h     <- harness(new FakeProvider(), Map("abc123" -> user))
        l     <- login(h)
        query  = s"?code=the-code&state=${l.stateCookie.get}"
        first <- callback(h, query, l.stateCookie)
        again <- callback(h, query, l.stateCookie)
      } yield hygienic(first) && assertTrue(first.fragment.startsWith("code=")) && endsWith("invalid_state")(again)
    },
    test("when the login attempt expired") {
      for {
        h <- harness(new FakeProvider(), Map.empty)
        l <- login(h)
        _ <- TestClock.adjust(10.minutes)
        w <- callback(h, s"?code=the-code&state=${l.stateCookie.get}", l.stateCookie)
      } yield endsWith("invalid_state")(w)
    },
    test("on an IdP error with a valid state, and the attempt is consumed") {
      for {
        h     <- harness(new FakeProvider(), Map.empty)
        l     <- login(h)
        state  = l.stateCookie.get
        w     <- callback(h, s"?error=access_denied&error_description=idp-text&state=$state", l.stateCookie)
        again <- callback(h, s"?code=the-code&state=$state", l.stateCookie)
      } yield endsWith("idp_error")(w) && endsWith("invalid_state")(again)
    },
    test("on an IdP error without the cookie") {
      for {
        h <- harness(new FakeProvider(), Map.empty)
        l <- login(h)
        w <- callback(h, s"?error=access_denied&error_description=idp-text&state=${l.stateCookie.get}", None)
      } yield endsWith("invalid_state")(w)
    },
    test("without any query parameters") {
      for {
        h <- harness(new FakeProvider(), Map.empty)
        l <- login(h)
        w <- callback(h, "", l.stateCookie)
      } yield endsWith("invalid_state")(w)
    },
    test("on an invalid ID token") {
      for {
        h <- harness(new FakeProvider(validation = ZIO.fail(OidcError.InvalidToken)), Map.empty)
        w <- signIn(h)
      } yield endsWith("invalid_token")(w)
    },
    test("for an unmapped public_id, which the redirect carries") {
      for {
        h <- harness(new FakeProvider(), Map.empty)
        w <- signIn(h)
      } yield endsWith("unmapped_user&public_id=abc123")(w)
    },
    test("for a public_id outside the charset") {
      for {
        h <- harness(new FakeProvider(idClaims = Json.Obj("public_id" -> Json.Str("abc-123"))), Map.empty)
        w <- signIn(h)
      } yield endsWith("invalid_token")(w)
    },
    test("for a mapped user that does not exist") {
      for {
        h <- harness(new FakeProvider(), Map("abc123" -> UserIri.makeNew))
        w <- signIn(h)
      } yield endsWith("inactive_user")(w)
    },
    test("for an inactive mapped user") {
      for {
        user <- createUser(UserStatus.Inactive)
        h    <- harness(new FakeProvider(), Map("abc123" -> user))
        w    <- signIn(h)
      } yield endsWith("inactive_user")(w)
    },
    test("with server_error on a defect in the provider") {
      for {
        h <- harness(new FakeProvider(exchange = ZIO.die(new RuntimeException("raw-boom"))), Map.empty)
        w <- signIn(h)
      } yield endsWith("server_error")(w)
    },
  )

  private val publicIdSource = suite("the mapping key")(
    test("is the ID token's public_id, before the userinfo one") {
      for {
        user <- createUser(UserStatus.Active)
        h    <- harness(new FakeProvider(userInfo = Json.Obj("public_id" -> Json.Str("other1"))), Map("abc123" -> user))
        w    <- signIn(h)
      } yield hygienic(w) && assertTrue(w.fragment.startsWith("code="))
    },
    test("is the userinfo public_id when the ID token has none") {
      for {
        user <- createUser(UserStatus.Active)
        h    <- harness(
               new FakeProvider(idClaims = Json.Obj(), userInfo = Json.Obj("public_id" -> Json.Str("abc123"))),
               Map("abc123" -> user),
             )
        w <- signIn(h)
      } yield hygienic(w) && assertTrue(w.fragment.startsWith("code="))
    },
    test("missing in both ends in invalid_token") {
      for {
        h <- harness(new FakeProvider(idClaims = Json.Obj()), Map.empty)
        w <- signIn(h)
      } yield endsWith("invalid_token")(w)
    },
  )

  private val tokenExchange = suite("the one-time code")(
    test("is exchanged once, with the verifier of its binding, for a dsp-api token of the mapped user") {
      for {
        user     <- createUser(UserStatus.Active)
        provider  = new FakeProvider()
        h        <- harness(provider, Map("abc123" -> user))
        l        <- login(h)
        w        <- callback(h, s"?code=the-code&state=${l.stateCookie.get}", l.stateCookie)
        code      = w.fragment.stripPrefix("code=")
        first    <- token(h, code)
        jwt       = tokenOf(first)
        sub      <- ZIO.serviceWithZIO[JwtService](_.extractUserIriFromToken(jwt))
        second   <- token(h, code)
        unknown  <- token(h, "unknown")
        rejection = """{"message":"The code is unknown, used or expired."}"""
      } yield hygienic(w) && assertTrue(
        l.status == 302,
        l.location == "https://idp.example.org/authorize?n=1",
        l.header("set-cookie") == Some("DspOidcState=state-1; Path=/oidc; Max-Age=600; HTTPOnly; SameSite=Lax"),
        provider.seen.get == List("nonce-1", "verifier-1"),
        first.status == 200,
        first.header("cache-control").contains("no-store"),
        !w.location.contains(jwt),
        sub.contains(user.value),
        second.status == 400,
        second.body == rejection,
        unknown.status == 400,
        unknown.body == rejection,
      )
    },
  )

  private val browserBinding = suite("the one-time code is bound to the browser that started the sign-in")(
    test("and is refused with a wrong verifier, which spends it") {
      for {
        user     <- createUser(UserStatus.Active)
        h        <- harness(new FakeProvider(), Map("abc123" -> user))
        w        <- signIn(h)
        code      = w.fragment.stripPrefix("code=")
        wrong    <- token(h, code, Some(Verifier.reverse))
        right    <- token(h, code)
        rejection = """{"message":"The code is unknown, used or expired."}"""
      } yield assertTrue(wrong.status == 400, wrong.body == rejection, right.status == 400, right.body == rejection)
    },
    test("and is refused with a verifier outside the RFC 7636 charset or length, which spends it") {
      for {
        user     <- createUser(UserStatus.Active)
        h        <- harness(new FakeProvider(), Map("abc123" -> user))
        w        <- signIn(h)
        code      = w.fragment.stripPrefix("code=")
        empty    <- token(h, code, Some(""))
        right    <- token(h, code)
        rejection = """{"message":"The code is unknown, used or expired."}"""
      } yield assertTrue(empty.status == 400, empty.body == rejection, right.status == 400, right.body == rejection)
    },
    test("and is refused with a verifier that matches its binding but is empty or too short") {
      for {
        user      <- createUser(UserStatus.Active)
        h         <- harness(new FakeProvider(), Map("abc123" -> user))
        responses <-
          ZIO.foreach(List("", Verifier.take(42)))(v =>
            signIn(h, SignInBinding.challengeOf(v)).flatMap(w => token(h, w.fragment.stripPrefix("code="), Some(v))),
          )
      } yield assertTrue(
        responses.forall(r => r.status == 400 && r.body == """{"message":"The code is unknown, used or expired."}"""),
      )
    },
    test("and is refused without a verifier") {
      for {
        user <- createUser(UserStatus.Active)
        h    <- harness(new FakeProvider(), Map("abc123" -> user))
        w    <- signIn(h)
        t    <- token(h, w.fragment.stripPrefix("code="), None)
      } yield assertTrue(t.status == 400, t.body == """{"message":"The code is unknown, used or expired."}""")
    },
    test("so /oidc/login refuses a missing or malformed binding with 400 and starts no sign-in") {
      for {
        h         <- harness(new FakeProvider(), Map.empty)
        responses <- ZIO.foreach(
                       List(
                         "",
                         "?binding=",
                         s"?binding=${Binding.dropRight(1)}",
                         s"?binding=${Binding}A",
                         s"?binding=%2B${Binding.drop(1)}",
                       ),
                     )(login(h, _))
      } yield assertTrue(responses.forall(r => r.status == 400 && r.header("set-cookie").isEmpty))
    },
  )

  private val claimsView = suite("the claims of the last sign-in")(
    test("are returned to the mapped user and to no other user") {
      for {
        user     <- createUser(UserStatus.Active)
        other    <- createUser(UserStatus.Active, "other")
        h        <- harness(new FakeProvider(userInfo = Json.Obj("given_name" -> Json.Str("Jo"))), Map("abc123" -> user))
        session  <- signedIn(h)
        (w, jwt)  = session
        own      <- claims(h, bearer = Some(jwt))
        otherJwt <- ZIO.serviceWithZIO[Authenticator](_.issueToken(other)).map(_._2.jwtString)
        foreign  <- claims(h, bearer = Some(otherJwt))
        body      = own.body.fromJson[Json.Obj].getOrElse(Json.Obj())
      } yield assertTrue(
        own.status == 200,
        own.header("cache-control").contains("no-store"),
        body.get("idToken").contains(Json.Obj("public_id" -> Json.Str("abc123"))),
        body.get("accessToken").contains(Json.Obj("scope" -> Json.Str("openid"))),
        body.get("userInfo").contains(Json.Obj("given_name" -> Json.Str("Jo"))),
        body.get("receivedAt").isDefined,
        !own.body.contains("raw-"),
        !own.body.contains(jwt),
        !own.body.contains(w.fragment.stripPrefix("code=")),
        foreign.status == 404,
        foreign.body == """{"message":"No edu-ID sign-in is recorded for this user."}""",
      )
    },
    test("are refused to an anonymous request") {
      for {
        user <- createUser(UserStatus.Active)
        h    <- harness(new FakeProvider(), Map("abc123" -> user))
        _    <- signedIn(h)
        w    <- claims(h)
      } yield assertTrue(w.status == 401)
    },
    test("are refused to a request that carries only the state cookie") {
      for {
        user <- createUser(UserStatus.Active)
        h    <- harness(new FakeProvider(), Map("abc123" -> user))
        l    <- login(h)
        _    <- callback(h, s"?code=the-code&state=${l.stateCookie.get}", l.stateCookie)
        w    <- claims(h, stateCookie = l.stateCookie)
      } yield assertTrue(w.status == 401)
    },
    test("record an access token that is not a JWT without its claims, and the sign-in succeeds") {
      for {
        user    <- createUser(UserStatus.Active)
        h       <- harness(new FakeProvider(accessClaims = None), Map("abc123" -> user))
        session <- signedIn(h)
        (w, jwt) = session
        own     <- claims(h, bearer = Some(jwt))
        body     = own.body.fromJson[Json.Obj].getOrElse(Json.Obj())
      } yield hygienic(w) && assertTrue(
        w.fragment.startsWith("code="),
        own.status == 200,
        body.get("accessToken").isEmpty,
        body.get("idToken").isDefined,
      )
    },
  )

  private val routes = suite("the routes")(
    test("a provider failure on /oidc/login answers 500 without a cookie") {
      for {
        h <- harness(new FakeProvider(authorizationFails = true), Map.empty)
        w <- login(h)
      } yield assertTrue(
        w.status == 500,
        w.header("set-cookie").isEmpty,
        w.body == """{"message":"Internal server error"}""",
      )
    },
    test("the state cookie is Secure when the redirect URI is https") {
      for {
        h <- harness(new FakeProvider(), Map.empty, redirectUri = "https://api.example.org/oidc/callback")
        w <- login(h)
        c <- callback(h, "", w.stateCookie)
      } yield assertTrue(
        w.header("set-cookie").exists(_.contains("; Secure")),
        c.header("set-cookie").exists(_.contains("; Secure")),
      )
    },
    test("past the login-attempt capacity /oidc/login answers 503") {
      for {
        h      <- harness(new FakeProvider(), Map.empty, attemptsCapacity = 1)
        first  <- login(h)
        second <- login(h)
      } yield assertTrue(
        first.status == 302,
        second.status == 503,
        second.body == """{"message":"Too many sign-ins are in progress. Try again in a few minutes."}""",
      )
    },
    test("are registered only with the flag on") {
      for {
        appConfig <- ZIO.service[AppConfig]
        endpoints  = OidcEndpoints(BaseEndpoints(null, null))
        rest       = OidcRestService(None, null)
        off        = OidcServerEndpoints(appConfig, endpoints, rest).serverEndpoints
        enabled    = appConfig.copy(features = appConfig.features.copy(allowEduIdLogin = true))
        on         = OidcServerEndpoints(enabled, endpoints, rest).serverEndpoints.map(_.showShort)
      } yield assertTrue(
        !appConfig.features.allowEduIdLogin,
        off.isEmpty,
        on == List("GET /oidc/login", "GET /oidc/callback", "POST /oidc/token", "GET /oidc/claims"),
      )
    },
    test("each declares a public policy with a reason, and its description states the requirement") {
      val endpoints = OidcEndpoints(BaseEndpoints(null, null))
      val all       = List(endpoints.getLogin, endpoints.getCallback, endpoints.postToken)
      assertTrue(all.forall { e =>
        e.attribute(Policy.key) match {
          case Some(p @ Policy.Public(reason)) =>
            reason.nonEmpty && e.info.description.exists(_.contains(p.requirement))
          case _ => false
        }
      })
    },
    test("the claims route declares the authenticated policy with a reason, and its description states it") {
      val e = OidcEndpoints(BaseEndpoints(null, null)).getClaims.endpoint
      assertTrue(e.attribute(Policy.key) match {
        case Some(p @ Policy.Authenticated(reason)) =>
          reason.nonEmpty && e.info.description.exists(_.contains(p.requirement))
        case _ => false
      })
    },
  )

  val spec =
    suite("OidcEndpoints")(tokenExchange, browserBinding, callbackFailures, publicIdSource, claimsView, routes).provide(
      AdministrativePermissionRepoLive.layer,
      AdministrativePermissionService.layer,
      AppConfig.layer,
      AuthenticatorLive.layer,
      CacheManager.layer,
      GroupService.layer,
      IriConverter.layer,
      IriService.layer,
      JwtServiceLive.layer,
      KnoraGroupRepoLive.layer,
      KnoraGroupService.layer,
      KnoraProjectRepoLive.layer,
      KnoraProjectService.layer,
      KnoraUserRepoLive.layer,
      KnoraUserService.layer,
      KnoraUserToUserConverter.layer,
      LicenseRepo.layer,
      LoggedOutTokensLive.layer,
      OntologyCacheFake.emptyCache,
      OntologyRepoLive.layer,
      PasswordService.layer,
      ProjectService.layer,
      ScopeResolver.layer,
      TestStringFormatter.layer,
      TriplestoreServiceInMemory.emptyLayer,
      UserService.layer,
    ) @@ TestAspect.before(Live.live(Clock.instant).flatMap(now => TestClock.setTime(now)))
}
