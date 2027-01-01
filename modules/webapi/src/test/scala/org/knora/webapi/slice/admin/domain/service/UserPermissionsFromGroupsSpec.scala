/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.util.PermissionUtilADM
import org.knora.webapi.responders.IriService
import org.knora.webapi.slice.admin.domain.model.AdministrativePermission
import org.knora.webapi.slice.admin.domain.model.AdministrativePermissionPart
import org.knora.webapi.slice.admin.domain.model.AdministrativePermissionRepoInMemory
import org.knora.webapi.slice.admin.domain.model.GroupStatus
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.admin.domain.model.PermissionIri
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.repo.KnoraProjectRepoInMemory
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.service.KnoraGroupRepoInMemory
import org.knora.webapi.slice.admin.repo.service.KnoraUserRepoInMemory
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoInMemory
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class UserPermissionsFromGroupsSpec extends ZIOSpecDefault {

  private val project = TestDataFactory.someProject
  private val group   = TestDataFactory.UserGroup.testUserGroup
  private val member  = TestDataFactory.User.testUser.copy(
    isInProject = Chunk.empty,
    isInProjectAdminGroup = Chunk.empty,
    isInGroup = Chunk(group.id),
  )
  private val mayCreateResources = AdministrativePermission(
    PermissionIri.makeNew(project.shortcode),
    group.id,
    project.id,
    Chunk(AdministrativePermissionPart.Simple.unsafeFrom(Permission.Administrative.ProjectResourceCreateAll)),
  )

  private def memberOfGroupWith(status: GroupStatus) = for {
    _    <- ZIO.serviceWithZIO[KnoraGroupRepoInMemory](_.save(group.copy(status = status)))
    _    <- ZIO.serviceWithZIO[AdministrativePermissionRepoInMemory](_.save(mayCreateResources))
    user <- ZIO.serviceWithZIO[KnoraUserToUserConverter](_.toUser(member))
  } yield user

  private def accessToResourceOfGroup(user: User) =
    PermissionUtilADM.getUserPermissionADM(
      entityCreator = "http://rdfh.ch/users/creator",
      entityProject = project.id.value,
      entityPermissionLiteral = s"V ${group.id.value}",
      requestingUser = user,
    )

  override def spec: Spec[Any, Any] = suite("The permissions a user gets from a group")(
    test("are given by an active group") {
      memberOfGroupWith(GroupStatus.active).map(user =>
        assertTrue(
          user.permissions.administrativePermissionsPerProject.contains(project.id.value),
          accessToResourceOfGroup(user).contains(Permission.ObjectAccess.View),
        ),
      )
    },
    test("are not given by a deactivated group, which still lists the user as a member") {
      memberOfGroupWith(GroupStatus.inactive).map(user =>
        assertTrue(
          user.permissions.administrativePermissionsPerProject.isEmpty,
          user.permissions.groupsPerProject.isEmpty,
          accessToResourceOfGroup(user).isEmpty,
          user.groups.map(_.id) == Seq(group.id.value),
        ),
      )
    },
  ).provide(
    AdministrativePermissionRepoInMemory.layer,
    AdministrativePermissionService.layer,
    AppConfig.layer,
    GroupService.layer,
    IriConverter.layer,
    IriService.layer,
    KnoraGroupRepoInMemory.layer,
    KnoraGroupService.layer,
    KnoraProjectRepoInMemory.layer,
    KnoraProjectService.layer,
    KnoraUserRepoInMemory.layer,
    KnoraUserService.layer,
    KnoraUserToUserConverter.layer,
    LicenseRepo.layer,
    OntologyRepoInMemory.emptyLayer,
    PasswordService.layer,
    ProjectService.layer,
    TestStringFormatter.layer,
    TriplestoreServiceInMemory.emptyLayer,
  )
}
