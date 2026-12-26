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
import org.knora.webapi.slice.admin.domain.model.GroupIri
import org.knora.webapi.slice.admin.domain.model.KnoraGroup
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraUser
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.admin.repo.service.KnoraGroupRepoInMemory
import org.knora.webapi.slice.admin.repo.service.KnoraUserRepoInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class KnoraUserServiceSpec extends ZIOSpecDefault {

  private val project      = TestDataFactory.someProject
  private val otherProject = ProjectIri.unsafeFrom("http://rdfh.ch/projects/0002")

  private def group(iri: String, belongsTo: ProjectIri): KnoraGroup =
    TestDataFactory.UserGroup.testUserGroup
      .copy(id = GroupIri.unsafeFrom(iri), belongsToProject = Some(belongsTo))

  private val firstGroup        = group("http://rdfh.ch/groups/0001/first", project.id)
  private val secondGroup       = group("http://rdfh.ch/groups/0001/second", project.id)
  private val otherProjectGroup = group("http://rdfh.ch/groups/0002/other", otherProject)

  private val member = TestDataFactory.User.testUser.copy(
    isInProject = Chunk(project.id, otherProject),
    isInProjectAdminGroup = Chunk(project.id, otherProject),
    isInGroup = Chunk(firstGroup.id, otherProjectGroup.id, secondGroup.id),
  )
  private val secondMember = member.copy(id = UserIri.unsafeFrom("http://rdfh.ch/users/second"))

  private def withoutProject(user: KnoraUser) = user.copy(
    isInProject = Chunk(otherProject),
    isInProjectAdminGroup = Chunk(otherProject),
    isInGroup = Chunk(otherProjectGroup.id),
  )

  private final class RecordingUserRepo(users: Ref[Chunk[KnoraUser]], val saved: Ref[Chunk[KnoraUser]])
      extends KnoraUserRepoInMemory(users) {
    override def save(user: KnoraUser): Task[KnoraUser] = saved.update(_ :+ user) *> super.save(user)
  }

  private val setup = for {
    users  <- Ref.make(Chunk(member, secondMember))
    saved  <- Ref.make(Chunk.empty[KnoraUser])
    groups <- Ref.make(Chunk(firstGroup, secondGroup, otherProjectGroup))
    repo    = RecordingUserRepo(users, saved)
  } yield (KnoraUserService(repo, KnoraGroupRepoInMemory(groups), null, null), repo)

  override def spec: Spec[Any, Any] = suite("KnoraUserService")(
    test("removing a member from a project ends all their roles in it, and none elsewhere, in a single save") {
      for {
        (service, repo) <- setup
        actual          <- service.removeUserFromProject(member, project)
        saved           <- repo.saved.get
      } yield assertTrue(actual == withoutProject(member), saved == Chunk(withoutProject(member)))
    },
    test("removing several members from a project ends all their roles in it, and none elsewhere") {
      for {
        (service, repo) <- setup
        _               <- service.removeUsersFromProject(Seq(member, secondMember), project)
        saved           <- repo.saved.get
      } yield assertTrue(saved == Chunk(withoutProject(member), withoutProject(secondMember)))
    },
    test("removing a member from a project also ends the roles they got after they were looked up") {
      for {
        (service, repo) <- setup
        lookedUp         = member.copy(isInProjectAdminGroup = Chunk.empty, isInGroup = Chunk.empty)
        actual          <- service.removeUserFromProject(lookedUp, project)
        saved           <- repo.saved.get
      } yield assertTrue(actual == withoutProject(member), saved == Chunk(withoutProject(member)))
    },
    test("adding a former member to the project again does not restore their groups") {
      for {
        (service, _) <- setup
        removed      <- service.removeUserFromProject(member, project)
        actual       <- service.addUserToProject(removed, project)
      } yield assertTrue(
        actual.isInProject.contains(project.id),
        actual.isInGroup == Chunk(otherProjectGroup.id),
      )
    },
  ) @@ TestAspect.sequential
}
