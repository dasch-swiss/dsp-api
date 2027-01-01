/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.service

import org.junit.runner.RunWith
import zio.Chunk
import zio.ZIO
import zio.prelude.ForEachOps
import zio.test.assertTrue

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.IRI
import org.knora.webapi.sharedtestdata.SharedTestDataADM
import org.knora.webapi.sharedtestdata.SharedTestDataADM.imagesProjectIri
import org.knora.webapi.sharedtestdata.SharedTestDataADM2
import org.knora.webapi.slice.admin.domain.model.Email
import org.knora.webapi.slice.admin.domain.model.FamilyName
import org.knora.webapi.slice.admin.domain.model.GivenName
import org.knora.webapi.slice.admin.domain.model.GroupIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraUser
import org.knora.webapi.slice.admin.domain.model.PasswordHash
import org.knora.webapi.slice.admin.domain.model.SystemAdmin
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.admin.domain.model.UserStatus
import org.knora.webapi.slice.admin.domain.model.Username
import org.knora.webapi.slice.common.domain.LanguageCode

@RunWith(classOf[DspZTestJUnitRunner])
class KnoraUserToUserConverterSpec extends E2EZSpec {

  private def createDummyUser(
    isInProject: Iterable[IRI],
    isInGroup: Iterable[IRI],
    systemAdmin: SystemAdmin,
    isInProjectAdminGroup: Iterable[IRI],
  ) = KnoraUser(
    UserIri.unsafeFrom("http://rdfh.ch/users/dummy"),
    Username.unsafeFrom("dummy"),
    Email.unsafeFrom("dummy@example.com"),
    FamilyName.unsafeFrom("dummy"),
    GivenName.unsafeFrom("dummy"),
    PasswordHash.unsafeFrom("dummy"),
    LanguageCode.EN,
    UserStatus.Active,
    isInProject.map(ProjectIri.unsafeFrom).toChunk,
    isInGroup.map(GroupIri.unsafeFrom).toChunk,
    systemAdmin,
    isInProjectAdminGroup.map(ProjectIri.unsafeFrom).toChunk,
  )

  private val knoraUserToUserConverter = ZIO.serviceWithZIO[KnoraUserToUserConverter]

  override def e2eSpec =
    suite("KnoraUserToUserConverter, given a KnoraUser")(
      test("return the permissions profile (root user)") {
        val user = createDummyUser(
          SharedTestDataADM2.rootUser.projects_info.keys,
          SharedTestDataADM2.rootUser.groups,
          SystemAdmin.IsSystemAdmin,
          Chunk.empty,
        )
        for {
          actual <- knoraUserToUserConverter(_.toUser(user))
        } yield assertTrue(
          actual.permissions == SharedTestDataADM2.rootUser.permissionData,
          actual.systemAdmin.contains(true),
        )
      },
      test("say that a member of the SystemAdmin group is a system admin, whatever the stored flag") {
        val user = createDummyUser(
          Chunk.empty,
          Chunk(KnoraGroupRepo.builtIn.SystemAdmin.id.value),
          SystemAdmin.IsNotSystemAdmin,
          Chunk.empty,
        )
        for {
          actual <- knoraUserToUserConverter(_.toUser(user))
        } yield assertTrue(actual.isSystemAdmin, actual.systemAdmin.contains(true))
      },
      test("return the permissions profile (multi group user)") {
        val user = createDummyUser(
          SharedTestDataADM2.multiuserUser.projects_info.keys,
          SharedTestDataADM2.multiuserUser.groups,
          SystemAdmin.IsNotSystemAdmin,
          Chunk(SharedTestDataADM.incunabulaProjectIri.value, imagesProjectIri.value),
        )
        for {
          actual <- knoraUserToUserConverter(_.toUser(user))
        } yield assertTrue(
          actual.permissions == SharedTestDataADM2.multiuserUser.permissionData,
          actual.systemAdmin.contains(false),
        )
      },
      test("return the permissions profile (incunabula project admin user)") {
        val user =
          createDummyUser(
            SharedTestDataADM2.incunabulaProjectAdminUser.projects_info.keys,
            SharedTestDataADM2.incunabulaProjectAdminUser.groups,
            SystemAdmin.IsNotSystemAdmin,
            Chunk(SharedTestDataADM.incunabulaProjectIri.value),
          )
        for {
          actual <- knoraUserToUserConverter(_.toUser(user))
        } yield assertTrue(actual.permissions == SharedTestDataADM2.incunabulaProjectAdminUser.permissionData)
      },
      test("return the permissions profile (incunabula creator user)") {
        val user =
          createDummyUser(
            SharedTestDataADM2.incunabulaProjectAdminUser.projects_info.keys,
            SharedTestDataADM2.incunabulaCreatorUser.groups,
            SystemAdmin.IsNotSystemAdmin,
            Chunk.empty,
          )
        for {
          actual <- knoraUserToUserConverter(_.toUser(user))
        } yield assertTrue(actual.permissions == SharedTestDataADM2.incunabulaCreatorUser.permissionData)
      },
      test("return the permissions profile (incunabula normal project member user)") {
        val user = createDummyUser(
          SharedTestDataADM2.incunabulaProjectAdminUser.projects_info.keys,
          SharedTestDataADM2.incunabulaMemberUser.groups,
          SystemAdmin.IsNotSystemAdmin,
          Chunk.empty,
        )
        for { actual <- knoraUserToUserConverter(_.toUser(user)) } yield assertTrue(
          actual.permissions == SharedTestDataADM2.incunabulaMemberUser.permissionData,
        )
      },
      test("return the permissions profile (images user 01)") {
        val user =
          createDummyUser(
            SharedTestDataADM2.imagesUser01.projects_info.keys,
            SharedTestDataADM2.imagesUser01.groups,
            SystemAdmin.IsNotSystemAdmin,
            Chunk(imagesProjectIri.value),
          )
        for {
          actual <- knoraUserToUserConverter(_.toUser(user))
        } yield assertTrue(actual.permissions == SharedTestDataADM2.imagesUser01.permissionData)
      },
      test("return the permissions profile (images-reviewer-user)") {
        val user = createDummyUser(
          SharedTestDataADM2.imagesReviewerUser.projects_info.keys,
          SharedTestDataADM2.imagesReviewerUser.groups,
          SystemAdmin.IsNotSystemAdmin,
          Chunk.empty,
        )
        for {
          actual <- knoraUserToUserConverter(_.toUser(user))
        } yield assertTrue(actual.permissions == SharedTestDataADM2.imagesReviewerUser.permissionData)
      },
      test("return the permissions profile (anything user 01)") {
        val user = createDummyUser(
          SharedTestDataADM2.anythingUser1.projects_info.keys,
          SharedTestDataADM2.anythingUser1.groups,
          SystemAdmin.IsNotSystemAdmin,
          Chunk.empty,
        )
        for { actual <- knoraUserToUserConverter(_.toUser(user)) } yield assertTrue(
          actual.permissions == SharedTestDataADM2.anythingUser1.permissionData,
        )
      },
    )
}
