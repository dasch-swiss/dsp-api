/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.model

import zio.Chunk
import zio.Task

import org.knora.webapi.messages.admin.responder.permissionsmessages.PermissionADM
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.repo.service.EntityWithId
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.repo.service.CrudRepository

final case class AdministrativePermission(
  id: PermissionIri,
  forGroup: GroupIri,
  forProject: ProjectIri,
  permissions: Chunk[AdministrativePermissionPart],
) extends EntityWithId[PermissionIri]

sealed trait AdministrativePermissionPart {
  def permission: Permission.Administrative
}

object AdministrativePermissionPart {

  final case class Simple private (permission: Permission.Administrative) extends AdministrativePermissionPart

  object Simple {

    def unsafeFrom(permission: Permission.Administrative): Simple =
      from(permission).fold(e => throw new IllegalArgumentException(e), identity)

    def from(permission: Permission.Administrative): Either[String, Simple] =
      if permission.isRestricted then Left(s"Permission $permission needs to be restricted with additional information")
      else Right(AdministrativePermissionPart.Simple(permission))
  }

  final case class ResourceCreateRestricted(resourceClassIris: Chunk[InternalIri])
      extends AdministrativePermissionPart {
    val permission: Permission.Administrative = Permission.Administrative.ProjectResourceCreateRestricted
  }

  final case class ProjectAdminGroupRestricted(groupIris: Chunk[GroupIri]) extends AdministrativePermissionPart {
    val permission: Permission.Administrative = Permission.Administrative.ProjectResourceCreateRestricted
  }

  def from(
    adm: PermissionADM,
    readClass: String => Either[String, ClassRef],
  ): Either[String, AdministrativePermissionPart] =
    Permission.Administrative
      .fromToken(adm.name)
      .toRight(
        s"Invalid value for name parameter of hasPermissions: ${adm.name}, it should be one of ${Permission.Administrative.allTokens.mkString(", ")}",
      )
      .flatMap { perm =>
        (perm, adm.additionalInformation) match {
          case (p, None) if perm.isSimple                                              => Right(Simple.unsafeFrom(p))
          case (Permission.Administrative.ProjectResourceCreateRestricted, Some(info)) =>
            readClass(info).map(classRef => ResourceCreateRestricted(Chunk(InternalIri(classRef.value))))
          case (Permission.Administrative.ProjectAdminGroupRestricted, Some(info)) =>
            GroupIri.from(info).map(groupIri => ProjectAdminGroupRestricted(Chunk(groupIri)))
          case _ => Left(s"Invalid administrative permission data: $adm")
        }
      }
}

trait AdministrativePermissionRepo extends CrudRepository[AdministrativePermission, PermissionIri] {

  def findByGroupAndProject(groupIri: GroupIri, projectIri: ProjectIri): Task[Option[AdministrativePermission]]

  def findByProject(projectIri: ProjectIri): Task[Chunk[AdministrativePermission]]

  final def findByProject(project: KnoraProject): Task[Chunk[AdministrativePermission]] = findByProject(project.id)
}
