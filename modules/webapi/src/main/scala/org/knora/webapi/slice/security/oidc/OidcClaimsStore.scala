/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import zio.*
import zio.json.ast.Json

import java.time.Instant

import org.knora.webapi.slice.admin.domain.model.UserIri

final case class OidcClaims(idToken: Json.Obj, accessToken: Option[Json.Obj], userInfo: Json.Obj, receivedAt: Instant)

final class OidcClaimsStore(entries: Ref[Map[UserIri, OidcClaims]]) {
  def put(user: UserIri, claims: OidcClaims): UIO[Unit] = entries.update(_.updated(user, claims))
  def get(user: UserIri): UIO[Option[OidcClaims]]       = entries.get.map(_.get(user))
}

object OidcClaimsStore {
  val make: UIO[OidcClaimsStore] = Ref.make(Map.empty[UserIri, OidcClaims]).map(OidcClaimsStore(_))

  val layer: ULayer[OidcClaimsStore] = ZLayer.fromZIO(make)
}
