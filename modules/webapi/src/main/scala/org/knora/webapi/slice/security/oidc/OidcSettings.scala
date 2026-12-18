/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import com.nimbusds.openid.connect.sdk.Prompt
import zio.*
import zio.json.*

import java.net.URI
import scala.util.Try

import org.knora.webapi.config.AppConfig
import org.knora.webapi.config.OidcConfig
import org.knora.webapi.slice.admin.domain.model.UserIri

final case class OidcSettings(
  issuer: String,
  authorizationEndpoint: URI,
  tokenEndpoint: URI,
  userinfoEndpoint: URI,
  jwksUri: URI,
  clientId: String,
  clientSecret: Config.Secret,
  scopes: List[String],
  redirectUri: URI,
  appCallbackUrl: URI,
  prompt: Option[String],
  userMapping: Map[PublicId, UserIri],
)

object OidcSettings {

  private val Prefix = "app.oidc"

  val layer: URLayer[AppConfig, Option[OidcSettings]] = ZLayer.fromZIO(
    ZIO.serviceWithZIO[AppConfig](config =>
      if (config.features.allowEduIdLogin)
        ZIO.fromEither(from(config.oidc)).mapBoth(new IllegalArgumentException(_), Some(_)).orDie
      else ZIO.none,
    ),
  )

  def from(config: OidcConfig): Either[String, OidcSettings] =
    for {
      _              <- httpsUrl("issuer", config.issuer)
      authorization  <- httpsUrl("authorization-endpoint", config.authorizationEndpoint)
      token          <- httpsUrl("token-endpoint", config.tokenEndpoint)
      userinfo       <- httpsUrl("userinfo-endpoint", config.userinfoEndpoint)
      jwks           <- httpsUrl("jwks-uri", config.jwksUri)
      clientId       <- nonBlank("client-id", config.clientId)
      _              <- Either.cond(!config.clientSecret.stringValue.isBlank, (), s"$Prefix.client-secret must be set")
      scopes         <- parseScopes(config.scopes)
      redirectUri    <- httpsUnlessLocalhost("redirect-uri", config.redirectUri)
      appCallbackUrl <- withoutFragment("app-callback-url", config.appCallbackUrl)
      prompt         <- parsePrompt(config.prompt)
      mapping        <- parseMapping(config.userMapping)
    } yield OidcSettings(
      config.issuer,
      authorization,
      token,
      userinfo,
      jwks,
      clientId,
      config.clientSecret,
      scopes,
      redirectUri,
      appCallbackUrl,
      prompt,
      mapping,
    )

  private def nonBlank(field: String, value: String): Either[String, String] =
    Either.cond(!value.isBlank, value.trim, s"$Prefix.$field must not be blank")

  private def absoluteUrl(field: String, value: String): Either[String, URI] =
    Try(URI.create(value)).toOption
      .filter(uri =>
        Option(uri.getScheme).exists(s => s.equalsIgnoreCase("http") || s.equalsIgnoreCase("https")) &&
          Option(uri.getRawAuthority).exists(_.nonEmpty),
      )
      .toRight(s"$Prefix.$field must be an absolute URL")

  private def httpsUrl(field: String, value: String): Either[String, URI] =
    absoluteUrl(field, value).filterOrElse(_.getScheme.equalsIgnoreCase("https"), s"$Prefix.$field must use https")

  private def httpsUnlessLocalhost(field: String, value: String): Either[String, URI] =
    absoluteUrl(field, value).filterOrElse(
      uri => uri.getScheme.equalsIgnoreCase("https") || Option(uri.getHost).contains("localhost"),
      s"$Prefix.$field must use https unless its host is localhost",
    )

  private def withoutFragment(field: String, value: String): Either[String, URI] =
    httpsUnlessLocalhost(field, value).filterOrElse(
      _.getRawFragment == null,
      s"$Prefix.$field must not have a fragment",
    )

  private def parsePrompt(value: String): Either[String, Option[String]] =
    Option(value.trim).filter(_.nonEmpty) match {
      case None         => Right(None)
      case Some(prompt) =>
        Try(Prompt.parse(prompt)).toOption
          .map(_ => Some(prompt))
          .toRight(s"$Prefix.prompt must be empty or an OpenID Connect prompt value")
    }

  private def parseScopes(value: String): Either[String, List[String]] = {
    val scopes = value.split("\\s+").toList.filter(_.nonEmpty)
    Either.cond(scopes.contains("openid"), scopes, s"$Prefix.scopes must contain openid")
  }

  private def parseMapping(raw: String): Either[String, Map[PublicId, UserIri]] =
    if (raw.isBlank) Right(Map.empty)
    else
      raw
        .fromJson[Map[String, String]]
        .left
        .map(_ => s"$Prefix.user-mapping must be a JSON object of public_id to user IRI strings")
        .flatMap { entries =>
          entries.toList.partitionMap(mappingEntry) match {
            case (Nil, pairs) => Right(pairs.toMap)
            case (errors, _)  => Left(errors.mkString("; "))
          }
        }

  private def mappingEntry(publicId: String, userIri: String): Either[String, (PublicId, UserIri)] =
    for {
      key <- PublicId.from(publicId).left.map(_ => s"$Prefix.user-mapping has a key that is not a public_id")
      iri <- UserIri.from(userIri).left.map(_ => s"$Prefix.user-mapping maps a public_id to an invalid user IRI")
    } yield key -> iri
}
