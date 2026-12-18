/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import zio.*
import zio.json.ast.Json

import java.net.URI

final case class OidcAuthorization(url: URI, state: String, nonce: String, codeVerifier: String)

final case class OidcTokens(idToken: String, accessToken: String)

final case class OidcIdToken(subject: String, claims: Json.Obj)

trait OidcProvider {
  def authorization: IO[OidcError, OidcAuthorization]
  def exchangeCode(code: String, codeVerifier: String): IO[OidcError, OidcTokens]
  def validateIdToken(idToken: String, nonce: String): IO[OidcError, OidcIdToken]
  def userInfo(accessToken: String, subject: String): IO[OidcError, Json.Obj]
  def unverifiedAccessTokenClaims(accessToken: String): UIO[Option[Json.Obj]]
}
