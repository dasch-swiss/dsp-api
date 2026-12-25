/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin.model
import zio.json.DeriveJsonCodec
import zio.json.JsonCodec

import org.knora.webapi.messages.admin.responder.permissionsmessages.PermissionsDataADM
import org.knora.webapi.slice.admin.domain.model.Group
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.model.UserIri

final case class UserDto(
  id: String,
  username: String,
  email: String,
  givenName: String,
  familyName: String,
  status: Boolean,
  lang: String,
  groups: Seq[Group],
  projects: Seq[Project],
  permissions: PermissionsDataADM,
  systemAdmin: Option[Boolean],
) {
  def userIri: UserIri = UserIri.unsafeFrom(id)
}
object UserDto {

  given JsonCodec[UserDto] = DeriveJsonCodec.gen[UserDto]

  def from(user: User): UserDto =
    UserDto(
      user.id,
      user.username,
      user.email,
      user.givenName,
      user.familyName,
      user.status,
      user.lang,
      user.groups,
      user.projects,
      user.permissions,
      user.systemAdmin,
    )
}
