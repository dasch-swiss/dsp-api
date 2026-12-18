/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.infrastructure

import org.junit.runner.RunWith
import zio.IO
import zio.Scope
import zio.ZIO
import zio.ZLayer
import zio.json.DecoderOps
import zio.json.DeriveJsonDecoder
import zio.json.JsonDecoder
import zio.json.ast.Json
import zio.test.Gen
import zio.test.Spec
import zio.test.TestAspect
import zio.test.TestEnvironment
import zio.test.ZIOSpecDefault
import zio.test.assertCompletes
import zio.test.assertTrue
import zio.test.check

import java.time.Duration
import java.time.Instant
import java.util.UUID

import dsp.valueobjects.UuidUtil
import org.knora.jwt.JwtClaim
import org.knora.jwt.JwtCodec
import org.knora.jwt.JwtHeader
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.config.DspIngestConfig
import org.knora.webapi.config.JwtConfig
import org.knora.webapi.messages.admin.responder.permissionsmessages.PermissionsDataADM
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.infrastructure.Scope as AuthScope

final case class ScopeJs(scope: String)
object ScopeJs {
  implicit val decoder: JsonDecoder[ScopeJs] = DeriveJsonDecoder.gen[ScopeJs]
}

@RunWith(classOf[DspZTestJUnitRunner])
class JwtServiceLiveSpec extends ZIOSpecDefault {

  private val JwtService = ZIO.serviceWithZIO[JwtService]

  private val user: User =
    User(
      id = UserIri.makeNew.value,
      username = "testuser",
      email = "test@example.com",
      givenName = "given",
      familyName = "family",
      status = true,
      lang = "en",
      password = None,
      groups = Seq.empty,
      projects = Seq.empty,
      permissions = PermissionsDataADM(),
    )

  private val dspIngestAudience = "https://dsp-ingest/audience"
  private val dspApiIssuer      = "https://dsp-api"

  private val dspIngestConfigLayer =
    ZLayer.succeed(DspIngestConfig(dspIngestAudience))

  private val jwtConfigLayer = ZLayer.succeed(
    JwtConfig("n76lPIwWKNeTodFfZPPPYFn7V24R14aE63A+XgS8MMA=", Duration.ofSeconds(10), Some(dspApiIssuer)),
  )

  private val expectedAudience: Set[String] =
    Set("Knora", "Sipi", dspIngestAudience)

  private def decodeToken(token: String): ZIO[JwtConfig, Nothing, (JwtHeader, JwtClaim, String)] =
    ZIO.serviceWithZIO[JwtConfig] { jwtConfig =>
      ZIO.fromTry(JwtCodec.decodeAll(token, jwtConfig.secret.getBytes(java.nio.charset.StandardCharsets.UTF_8))).orDie
    }

  private def getClaim[A](token: String, extract: JwtClaim => A) =
    decodeToken(token).map { case (_, claims, _) => extract(claims) }

  private def getClaimZIO[A](token: String, extract: JwtClaim => IO[String, A]) =
    decodeToken(token).flatMap { case (_, claims, _) => extract(claims).mapError(new Exception(_)) }

  private def getScopeClaimValue(token: String) =
    getClaimZIO(token, c => ZIO.fromEither(c.content.fromJson[ScopeJs](using ScopeJs.decoder))).map(_.scope)

  val spec: Spec[TestEnvironment & Scope, Any] = (suite("JwtService")(
    test("create a token") {
      for {
        token    <- JwtService(_.createJwt(user.userIri, AuthScope.empty, Map("foo" -> Json.Str("bar"))))
        userIri  <- getClaim(token.jwtString, _.subject)
        audience <- getClaim(token.jwtString, _.audience.getOrElse(Set.empty))
        scope    <- getScopeClaimValue(token.jwtString)
      } yield assertTrue(
        userIri.contains(user.id),
        audience == expectedAudience,
        scope == "",
      )
    },
    test("create a token with admin scope for system admins") {
      for {
        token <- JwtService(_.createJwt(user.userIri, AuthScope.admin))
        scope <- getScopeClaimValue(token.jwtString)
      } yield assertTrue(scope == "admin")
    },
    test("create a token for dspIngest") {
      for {
        token <- JwtService(_.createJwtForDspIngest())
        scope <- getScopeClaimValue(token.jwtString)
      } yield assertTrue(scope == "admin")
    },
    test("create a token with admin scope for project admins") {
      for {
        token <- JwtService(_.createJwt(user.userIri, AuthScope.write(Shortcode.unsafeFrom("0001"))))
        scope <- getScopeClaimValue(token.jwtString)
      } yield assertTrue(scope == "write:project:0001")
    },
    test("create a token with dsp-ingest audience for sys admins") {
      for {
        token            <- JwtService(_.createJwt(user.userIri, AuthScope.admin))
        userIriByService <- JwtService(_.extractUserIriFromToken(token.jwtString))
        userIri          <- getClaim(token.jwtString, _.subject)
        audience         <- getClaim(token.jwtString, _.audience.getOrElse(Set.empty))
      } yield assertTrue(
        userIriByService == userIri,
        userIri.contains(user.id),
        audience.contains("https://dsp-ingest/audience"),
      )
    },
    test("create a token for dsp-ingest") {
      for {
        token    <- JwtService(_.createJwtForDspIngest())
        userIri  <- getClaim(token.jwtString, _.subject)
        audience <- getClaim(token.jwtString, _.audience.getOrElse(Set.empty))
        scope    <- getScopeClaimValue(token.jwtString)
      } yield assertTrue(
        userIri.contains(dspApiIssuer),
        audience == Set(dspIngestAudience),
        scope == "admin",
      )
    },
    test("validate a self issued token") {
      for {
        token <- JwtService(_.createJwt(user.userIri, AuthScope.empty))
        _     <- ZIO.serviceWith[JwtService](_.parseToken(token.jwtString))
      } yield assertCompletes
    },
    test("return the id and expiry of a self issued token") {
      for {
        token   <- JwtService(_.createJwt(user.userIri, AuthScope.empty))
        tokenId <- ZIO.serviceWithZIO[JwtService](_.tokenId(token.jwtString))
        jti     <- getClaim(token.jwtString, _.jwtId)
      } yield assertTrue(
        jti.contains(tokenId.value),
        tokenId.expiresAt == Instant.ofEpochSecond(token.expiration),
      )
    },
    test("fail to return the id of an invalid token") {
      for {
        exit <- ZIO.serviceWithZIO[JwtService](_.tokenId("not a token").exit)
      } yield assertTrue(exit.isFailure)
    },
    test("fail to validate an invalid token") {
      def createClaim(
        issuer: Option[String] = Some(dspApiIssuer),
        subject: Option[String] = Some(UserIri.makeNew.value),
        audience: Option[Set[String]] = Some(expectedAudience),
        issuedAt: Option[Long] = Some(Instant.now.getEpochSecond),
        expiration: Option[Long] = Some(Instant.now.plusSeconds(10).getEpochSecond),
        jwtId: Option[String] = Some(UuidUtil.base64Encode(UUID.randomUUID())),
      ) = JwtClaim(
        issuer = issuer,
        subject = subject,
        audience = audience,
        issuedAt = issuedAt,
        expiration = expiration,
        jwtId = jwtId,
      )
      val issuerMissing   = createClaim(issuer = None)
      val invalidSubject  = createClaim(subject = Some("is-invalid"))
      val missingAudience = createClaim(audience = None)
      val missingIat      = createClaim(issuedAt = None)
      val expired         = createClaim(expiration = Some(Instant.now.minusSeconds(10).getEpochSecond))
      val missingJwtId    = createClaim(jwtId = None)
      check(
        Gen.fromIterable(Seq(issuerMissing, invalidSubject, missingAudience, missingIat, expired, missingJwtId)),
      ) { claim =>
        for {
          secret <- ZIO.serviceWith[JwtConfig](_.secret.getBytes(java.nio.charset.StandardCharsets.UTF_8))
          token   = JwtCodec.encode("""{"typ":"JWT","alg":"HS256"}""", claim.toJson, secret)
          exit   <- ZIO.serviceWithZIO[JwtService](_.parseToken(token).exit)
        } yield assertTrue(exit.isFailure)
      }
    },
  ) @@ TestAspect.withLiveEnvironment)
    .provide(
      JwtServiceLive.layer,
      dspIngestConfigLayer,
      jwtConfigLayer,
    )
}
