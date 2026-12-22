/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.api

import zio.*

import dsp.errors.ForbiddenException
import org.knora.webapi.slice.admin.domain.model.GroupIri
import org.knora.webapi.slice.admin.domain.model.KnoraGroup
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortname
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.admin.domain.service.KnoraGroupService
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.common.api.AuthorizationRestService.isActive
import org.knora.webapi.slice.common.api.AuthorizationRestService.isNotAnonymous
import org.knora.webapi.slice.common.api.AuthorizationRestService.isProjectMember
import org.knora.webapi.slice.common.api.AuthorizationRestService.isSystemAdminOrProjectAdminInAnyProject
import org.knora.webapi.slice.common.api.AuthorizationRestService.isSystemAdminOrUser
import org.knora.webapi.slice.common.api.AuthorizationRestService.isSystemOrProjectAdmin

final class AuthorizationRestService(
  knoraProjectService: KnoraProjectService,
  knoraGroupService: KnoraGroupService,
) {
  def ensureUserIsNotAnonymous(user: User): IO[ForbiddenException, Unit] =
    checkActiveUser(user, isNotAnonymous, "Anonymous users aren't allowed to perform this operation.")

  def ensureSystemAdmin(user: User): IO[ForbiddenException, Unit] = {
    lazy val msg =
      s"You are logged in with username '${user.username}', but only a system administrator has permissions for this operation."
    checkActiveUser(user, isSystemAdminOrUser, msg)
  }

  def ensureSelfOrSystemAdmin(user: User, target: UserIri): IO[ForbiddenException, Unit] = {
    lazy val msg =
      s"You are logged in with username '${user.username}', but only the user themselves or a system administrator has permissions for this operation."
    checkActiveUser(user, u => isNotAnonymous(u) && (u.userIri == target || isSystemAdminOrUser(u)), msg)
  }

  private def ensureSystemAdminOrProjectAdminOfGroup(
    user: User,
    groupIri: GroupIri,
  ): IO[ForbiddenException, (KnoraGroup, KnoraProject)] =
    for {
      group <- knoraGroupService
                 .findById(groupIri)
                 .orDie
                 .someOrFail(ForbiddenException(s"Group with IRI '${groupIri.value}' not found"))
      projectIri <- ZIO
                      .succeed(group.belongsToProject)
                      .someOrFail(ForbiddenException(s"Group with IRI '${groupIri.value}' not found"))
      project <- ensureSystemAdminOrProjectAdminById(user, projectIri)
    } yield (group, project)

  private def ensureSystemAdminOrProjectAdminById(
    user: User,
    projectIri: ProjectIri,
  ): IO[ForbiddenException, KnoraProject] =
    knoraProjectService
      .findById(projectIri)
      .orDie
      .someOrFail(ForbiddenException(s"Project with id ${projectIri.value} not found."))
      .tap(ensureSystemAdminOrProjectAdmin(user, _))

  private def ensureSystemAdminOrProjectAdminByShortcode(
    user: User,
    shortcode: Shortcode,
  ): IO[ForbiddenException, KnoraProject] =
    ensureProject(shortcode).tap(ensureSystemAdminOrProjectAdmin(user, _))

  private def ensureProject(shortcode: Shortcode): IO[ForbiddenException, KnoraProject] =
    knoraProjectService
      .findByShortcode(shortcode)
      .orDie
      .someOrFail(ForbiddenException(s"Project with shortcode ${shortcode.value} not found."))

  private def ensureSystemAdminOrProjectAdminByShortname(
    user: User,
    shortname: Shortname,
  ): IO[ForbiddenException, KnoraProject] =
    knoraProjectService
      .findByShortname(shortname)
      .orDie
      .someOrFail(ForbiddenException(s"Project with shortname ${shortname.value} not found."))
      .tap(ensureSystemAdminOrProjectAdmin(user, _))

  private def ensureSystemAdminOrProjectAdmin(user: User, project: KnoraProject): IO[ForbiddenException, Unit] = {
    lazy val msg =
      s"You are logged in with username '${user.username}', but only a system administrator or project administrator has permissions for this operation."
    checkActiveUser(user, isSystemOrProjectAdmin(project), msg)
  }

  def authorizeProjectAdminById(
    candidate: ProjectCandidate,
    projectIri: ProjectIri,
  ): IO[ForbiddenException, ProjectAdminGrant] =
    ensureSystemAdminOrProjectAdminById(candidate.user, projectIri).map(ProjectAdminGrant(candidate.user, _))

  def authorizeProjectAdminByShortcode(
    candidate: ProjectCandidate,
    shortcode: Shortcode,
  ): IO[ForbiddenException, ProjectAdminGrant] =
    ensureSystemAdminOrProjectAdminByShortcode(candidate.user, shortcode).map(ProjectAdminGrant(candidate.user, _))

  /** For a route guarded by the SystemAdmin policy, which hands the handler a [[User]] instead of a candidate. */
  def authorizeSystemAdminForProjectByShortcode(
    user: User,
    shortcode: Shortcode,
  ): IO[ForbiddenException, ProjectAdminGrant] =
    ensureSystemAdmin(user) *> ensureProject(shortcode).map(ProjectAdminGrant(user, _))

  def authorizeProjectAdminByShortname(
    candidate: ProjectCandidate,
    shortname: Shortname,
  ): IO[ForbiddenException, ProjectAdminGrant] =
    ensureSystemAdminOrProjectAdminByShortname(candidate.user, shortname).map(ProjectAdminGrant(candidate.user, _))

  def authorizeProjectAdminOfGroup(
    candidate: ProjectCandidate,
    groupIri: GroupIri,
  ): IO[ForbiddenException, (KnoraGroup, ProjectAdminGrant)] =
    ensureSystemAdminOrProjectAdminOfGroup(candidate.user, groupIri).map { case (group, project) =>
      (group, ProjectAdminGrant(candidate.user, project))
    }

  def authorizeProjectMemberByShortcode(
    candidate: ProjectCandidate,
    shortcode: Shortcode,
  ): IO[ForbiddenException, ProjectMemberGrant] =
    ensureProjectMember(candidate.user, shortcode).map(ProjectMemberGrant(candidate.user, _))

  def ensureSystemAdminOrProjectAdminInAnyProject(requestingUser: User): IO[ForbiddenException, Unit] = {
    val msg = "ProjectAdmin or SystemAdmin permissions are required."
    checkActiveUser(requestingUser, isSystemAdminOrProjectAdminInAnyProject, msg)
  }

  private def ensureProjectMember(user: User, shortcode: Shortcode): IO[ForbiddenException, KnoraProject] =
    ensureProject(shortcode).tap(ensureProjectMember(user, _))

  private def ensureProjectMember(user: User, project: KnoraProject): IO[ForbiddenException, KnoraProject] = {
    lazy val msg = s"User '${user.username}' is not a member of project '${project.shortcode.value}'."
    checkActiveUser(user, isProjectMember(project.id), msg).as(project)
  }

  private def checkActiveUser(
    user: User,
    condition: User => Boolean,
    errorMsg: String,
  ): IO[ForbiddenException, Unit] =
    ensureIsActive(user) *> ZIO.fail(ForbiddenException(errorMsg)).unless(condition(user)).unit

  private def ensureIsActive(user: User): IO[ForbiddenException, Unit] = {
    lazy val msg = s"The account with username '${user.username}' is not active."
    ZIO.fail(ForbiddenException(msg)).unless(isActive(user)).unit
  }
}

object AuthorizationRestService {
  def isActive(userADM: User): Boolean                                      = userADM.status
  def isSystemAdminOrUser(user: User): Boolean                              = user.isSystemAdmin || user.isSystemUser
  def isProjectAdmin(user: User, project: KnoraProject): Boolean            = user.isProjectAdmin(project.id)
  def isSystemOrProjectAdmin(project: KnoraProject)(userADM: User): Boolean =
    isSystemAdminOrUser(userADM) || isProjectAdmin(userADM, project)
  def isSystemAdminOrProjectAdminInAnyProject(user: User): Boolean =
    isSystemAdminOrUser(user) || user.permissions.isProjectAdminInAnyProject()
  def isNotAnonymous(user: User): Boolean = !user.isAnonymousUser

  def isProjectMember(projectIri: ProjectIri): User => Boolean =
    user => user.isProjectMember(projectIri) || user.isProjectAdmin(projectIri) || isSystemAdminOrUser(user)

  val layer = ZLayer.derive[AuthorizationRestService]
}
