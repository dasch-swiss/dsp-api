/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.junit.runner.RunWith
import zio.test.*

import org.knora.sparqlbuilder.Variable
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.GoldenTest
import org.knora.webapi.messages.admin.responder.permissionsmessages.PermissionADM
import org.knora.webapi.messages.admin.responder.permissionsmessages.PermissionsDataADM
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraGroupRepo.builtIn
import org.knora.webapi.slice.admin.domain.service.KnoraProjectRepo
import org.knora.webapi.slice.admin.domain.service.KnoraUserRepo

@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetReadCheckSpec extends ZIOSpecDefault with GoldenTest {

  private val projectA = "http://rdfh.ch/projects/0001"
  private val projectB = "http://rdfh.ch/projects/0002"
  private val groupOfA = "http://rdfh.ch/groups/0001/thing-searcher"

  private def user(
    id: String,
    groups: Map[String, Seq[String]] = Map.empty,
    admin: Map[String, Set[Permission.Administrative]] = Map.empty,
  ): User =
    User(
      id = id,
      username = "u",
      email = "u@example.com",
      givenName = "u",
      familyName = "u",
      status = true,
      lang = "en",
      permissions = PermissionsDataADM(groups, admin.view.mapValues(_.map(PermissionADM.from)).toMap),
    )

  private val member = builtIn.ProjectMember.id.value

  private def check(u: User) = {
    val r = PermissionSetReadCheck(Variable("res"), Variable("project"), u).render;
    java.nio.file.Files.writeString(
      java.nio.file.Paths.get(
        "/private/tmp/claude-501/-Users-raitisveinbahs-work-dsp-api/55ca13cb-51ef-4245-a61e-036c3a657171/scratchpad/g" + u.id.hashCode + ".txt",
      ),
      r + "\n#" + u.id,
    );
    r
  }

  override def spec: Spec[TestEnvironment, Any] = suite("PermissionSetReadCheck")(
    test("anonymous user: only the UnknownUser grants")(
      assertGolden(check(user(KnoraUserRepo.builtIn.AnonymousUser.id.value)), "anonymous"),
    ),
    test("known user without memberships")(
      assertGolden(check(user("http://rdfh.ch/users/known")), "knownNoMemberships"),
    ),
    test("custom group in one project, membership in another")(
      assertGolden(
        check(user("http://rdfh.ch/users/member", Map(projectA -> Seq(member, groupOfA), projectB -> Seq(member)))),
        "memberships",
      ),
    ),
    test("ProjectAdminAll on one project")(
      assertGolden(
        check(
          user(
            "http://rdfh.ch/users/admin",
            Map(projectA -> Seq(member, builtIn.ProjectAdmin.id.value)),
            Map(
              projectA -> Set(Permission.Administrative.ProjectAdminAll),
              projectB -> Set(Permission.Administrative.ProjectResourceCreateAll),
            ),
          ),
        ),
        "projectAdminAll",
      ),
    ),
    test("SystemAdmin and SystemUser are not checked")(
      assertTrue(
        check(
          user(
            "http://rdfh.ch/users/root",
            Map(KnoraProjectRepo.builtIn.SystemProject.id.value -> Seq(builtIn.SystemAdmin.id.value)),
          ),
        ).isEmpty,
        check(user(KnoraUserRepo.builtIn.SystemUser.id.value)).isEmpty,
      ),
    ),
  )
}
