/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.repo.service

import org.junit.runner.RunWith
import zio.Chunk
import zio.RIO
import zio.ZIO
import zio.test.Gen
import zio.test.Spec
import zio.test.TestAspect
import zio.test.ZIOSpecDefault
import zio.test.assertTrue
import zio.test.check

import org.knora.sparqlbuilder.*
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.TestDataFactory.User.*
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.admin.AdminConstants.adminDataNamedGraph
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
import org.knora.webapi.slice.admin.domain.service.*
import org.knora.webapi.slice.common.domain.LanguageCode
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.store.triplestore.api.TestTripleStore
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class KnoraUserRepoLiveSpec extends ZIOSpecDefault {

  private val KnoraUserRepo = ZIO.serviceWithZIO[KnoraUserRepo]

  private def createUserQuery(u: KnoraUser): Update = {
    val user              = Iri.unsafeFrom(u.id.value)
    val isInProject       = u.isInProject.map(p => sparql"$user knora-admin:isInProject ${Iri.unsafeFrom(p.value)} .")
    val isInGroup         = u.isInGroup.map(g => sparql"$user knora-admin:isInGroup ${Iri.unsafeFrom(g.value)} .")
    val isInProjectAdmins =
      u.isInProjectAdminGroup.map(p => sparql"$user knora-admin:isInProjectAdminGroup ${Iri.unsafeFrom(p.value)} .")
    Update(
      sparql"""|PREFIX knora-admin: <http://www.knora.org/ontology/knora-admin#>
               |
               |INSERT DATA {
               |  GRAPH ${Iri.unsafeFrom(adminDataNamedGraph.value)} {
               |    $user a knora-admin:User ;
               |      knora-admin:username ${Literal.string(u.username.value)} ;
               |      knora-admin:email ${Literal.string(u.email.value)} ;
               |      knora-admin:givenName ${Literal.string(u.givenName.value)} ;
               |      knora-admin:familyName ${Literal.string(u.familyName.value)} ;
               |      knora-admin:preferredLanguage ${Literal.string(u.preferredLanguage.value)} ;
               |      knora-admin:status ${Literal.bool(u.status.value)} ;
               |      knora-admin:password ${Literal.string(u.password.value)} ;
               |      knora-admin:isInSystemAdminGroup ${Literal.bool(u.isInSystemAdminGroup.value)} .
               |    ${(isInProject ++ isInGroup ++ isInProjectAdmins).joinLines}
               |  }
               |}""".render,
    )
  }

  def storeUsersInTripleStore(users: KnoraUser*): RIO[TriplestoreService, Unit] =
    ZIO.foreach(users)(user => ZIO.serviceWithZIO[TriplestoreService](_.query(createUserQuery(user)))).unit

  val builtInUsers: Chunk[KnoraUser] = Chunk(
    KnoraUser(
      UserIri.unsafeFrom("http://www.knora.org/ontology/knora-admin#SystemUser"),
      Username.unsafeFrom("System".toLowerCase),
      Email.unsafeFrom(s"${"System".toLowerCase}@localhost"),
      FamilyName.unsafeFrom("System"),
      GivenName.unsafeFrom("Knora"),
      PasswordHash.unsafeFrom("youcannotloginwiththispassword"),
      LanguageCode.EN,
      UserStatus.Active,
      Chunk.empty[ProjectIri],
      Chunk.empty[GroupIri],
      SystemAdmin.IsNotSystemAdmin,
      Chunk.empty[ProjectIri],
    ),
    KnoraUser(
      UserIri.unsafeFrom("http://www.knora.org/ontology/knora-admin#AnonymousUser"),
      Username.unsafeFrom("Anonymous".toLowerCase),
      Email.unsafeFrom(s"${"Anonymous".toLowerCase}@localhost"),
      FamilyName.unsafeFrom("Anonymous"),
      GivenName.unsafeFrom("Knora"),
      PasswordHash.unsafeFrom("youcannotloginwiththispassword"),
      LanguageCode.EN,
      UserStatus.Active,
      Chunk.empty[ProjectIri],
      Chunk.empty[GroupIri],
      SystemAdmin.IsNotSystemAdmin,
      Chunk.empty[ProjectIri],
    ),
  )

  val spec: Spec[Any, Any] = suite("UserRepoLiveSpec")(
    suite("findById")(
      test("findById given an existing user should return that user") {
        for {
          _    <- storeUsersInTripleStore(testUser)
          user <- KnoraUserRepo(_.findById(testUser.id))
        } yield assertTrue(user.contains(testUser))
      },
      test("findById given a non existing user should return None") {
        for {
          _    <- storeUsersInTripleStore(testUser, testUserWithoutAnyGroups)
          user <- KnoraUserRepo(_.findById(UserIri.unsafeFrom("http://rdfh.ch/users/doesNotExist")))
        } yield assertTrue(user.isEmpty)
      },
      test("find all built in users") {
        check(Gen.fromIterable(builtInUsers)) { user =>
          for {
            found <- KnoraUserRepo(_.findById(user.id))
          } yield assertTrue(found.contains(user))
        }
      },
    ),
    suite("findByEmail")(
      test("findByEmail given an existing user should return that user") {
        for {
          _    <- storeUsersInTripleStore(testUser, testUserWithoutAnyGroups)
          user <- KnoraUserRepo(_.findByEmail(testUser.email))
        } yield assertTrue(user.contains(testUser))
      },
      test("findByEmail given a non existing user should return None") {
        for {
          _    <- storeUsersInTripleStore(testUser, testUserWithoutAnyGroups)
          user <- KnoraUserRepo(_.findByEmail(Email.unsafeFrom("doesNotExist@example.com")))
        } yield assertTrue(user.isEmpty)
      },
      test("find a built in users") {
        check(Gen.fromIterable(builtInUsers)) { user =>
          for {
            found <- KnoraUserRepo(_.findByEmail(user.email))
          } yield assertTrue(found.contains(user))
        }
      },
    ),
    suite("findByUsername")(
      test("findByUsername given an existing user should return that user") {
        for {
          _    <- storeUsersInTripleStore(testUser, testUserWithoutAnyGroups)
          user <- KnoraUserRepo(_.findByUsername(testUserWithoutAnyGroups.username))
        } yield assertTrue(user.contains(testUserWithoutAnyGroups))
      },
      test("findByUsername given a non existing user should return None") {
        for {
          _    <- storeUsersInTripleStore(testUser, testUserWithoutAnyGroups)
          user <- KnoraUserRepo(_.findByUsername(Username.unsafeFrom("doesNotExistUsername")))
        } yield assertTrue(user.isEmpty)
      },
      test("find all built in user") {
        check(Gen.fromIterable(builtInUsers)) { user =>
          for {
            found <- KnoraUserRepo(_.findByUsername(user.username))
          } yield assertTrue(found.contains(user))
        }
      },
    ),
    suite("findAll")(
      test("given existing users should return all user") {
        for {
          _     <- storeUsersInTripleStore(testUser, testUserWithoutAnyGroups)
          users <- KnoraUserRepo(_.findAll())
        } yield assertTrue(
          users.sortBy(_.id.value) ==
            (builtInUsers ++ Chunk(testUser, testUserWithoutAnyGroups)).sortBy(_.id.value),
        )
      },
      test("given no users present should return only built in users") {
        for {
          users <- KnoraUserRepo(_.findAll())
        } yield assertTrue(users.sortBy(_.id.value) == builtInUsers.sortBy(_.id.value))
      },
      test("skip a user subject missing a required property (username), and still return the valid ones") {
        val brokenQuery = Update(
          sparql"""|PREFIX knora-admin: <http://www.knora.org/ontology/knora-admin#>
                   |
                   |INSERT DATA {
                   |  GRAPH ${Iri.unsafeFrom(adminDataNamedGraph.value)} {
                   |    <http://rdfh.ch/users/missingUsername> a knora-admin:User ;
                   |      knora-admin:email "broken@example.com" ;
                   |      knora-admin:givenName "Broken" ;
                   |      knora-admin:familyName "User" ;
                   |      knora-admin:preferredLanguage "en" ;
                   |      knora-admin:status true ;
                   |      knora-admin:password "hash" ;
                   |      knora-admin:isInSystemAdminGroup false .
                   |  }
                   |}""".render,
        )
        for {
          _     <- storeUsersInTripleStore(testUser)
          _     <- ZIO.serviceWithZIO[TriplestoreService](_.query(brokenQuery))
          users <- KnoraUserRepo(_.findAll())
        } yield assertTrue(
          users.sortBy(_.id.value) == (builtInUsers ++ Chunk(testUser)).sortBy(_.id.value),
        )
      },
    ),
    suite("save")(
      test("should create and find user") {
        for {
          savedUser <- KnoraUserRepo(_.save(testUser))
          foundUser <- KnoraUserRepo(_.findById(savedUser.id)).someOrFailException
        } yield assertTrue(savedUser == testUser, foundUser == testUser)
      },
      test("should update an existing user's username find user with new username") {
        for {
          _           <- KnoraUserRepo(_.save(testUser)) // create the user
          updated     <-
            KnoraUserRepo(_.save(testUser.copy(username = Username.unsafeFrom("newUsername")))) // update the username
          updatedUser <- KnoraUserRepo(_.findByUsername(updated.username)).someOrFailException
        } yield assertTrue(updatedUser.username == Username.unsafeFrom("newUsername"))
      },
      test("should update an existing user isInProject ") {
        for {
          _           <- KnoraUserRepo(_.save(testUserWithoutAnyGroups)) // create the user
          userUpdate   = testUserWithoutAnyGroups.copy(isInProject = Chunk(TestDataFactory.someProject.id))
          _           <- KnoraUserRepo(_.save(userUpdate))
          updatedUser <- KnoraUserRepo(_.findById(testUserWithoutAnyGroups.id)).someOrFailException
        } yield assertTrue(updatedUser == userUpdate)
      },
      test("should update an existing user isInProject and remove them") {
        for {
          _           <- KnoraUserRepo(_.save(testUserWithoutAnyGroups)) // create the user
          _           <- TestTripleStore.printDataset("After creating user: ")
          _           <- KnoraUserRepo(_.save(testUserWithoutAnyGroups.copy(isInProject = Chunk(TestDataFactory.someProject.id))))
          _           <- TestTripleStore.printDataset("After adding isInProject: ")
          _           <- KnoraUserRepo(_.save(testUserWithoutAnyGroups.copy(isInProject = Chunk.empty)))
          _           <- TestTripleStore.printDataset("After removing isInProject: ")
          updatedUser <- KnoraUserRepo(_.findById(testUserWithoutAnyGroups.id)).someOrFailException
        } yield assertTrue(updatedUser.isInProject.isEmpty)
      },
      test("should update an existing user isInProjectAdminGroup") {
        for {
          _           <- KnoraUserRepo(_.save(testUserWithoutAnyGroups)) // create the user
          userUpdate   = testUserWithoutAnyGroups.copy(isInProjectAdminGroup = Chunk(TestDataFactory.someProject.id))
          _           <- KnoraUserRepo(_.save(userUpdate))
          updatedUser <- KnoraUserRepo(_.findById(testUserWithoutAnyGroups.id)).someOrFailException
        } yield assertTrue(updatedUser == userUpdate)
      },
      test("should update an existing user isInProjectAdminGroup and remove them") {
        for {
          _ <- KnoraUserRepo(_.save(testUserWithoutAnyGroups)) // create the user
          _ <- KnoraUserRepo(
                 _.save(testUserWithoutAnyGroups.copy(isInProjectAdminGroup = Chunk(TestDataFactory.someProject.id))),
               )
          _           <- KnoraUserRepo(_.save(testUserWithoutAnyGroups.copy(isInProjectAdminGroup = Chunk.empty)))
          updatedUser <- KnoraUserRepo(_.findById(testUserWithoutAnyGroups.id)).someOrFailException
        } yield assertTrue(updatedUser.isInProjectAdminGroup.isEmpty)
      },
      test("should update an existing user isInGroup ") {
        val groupIri = GroupIri.unsafeFrom("http://rdfh.ch/groups/0001/1234")
        for {
          _           <- KnoraUserRepo(_.save(testUserWithoutAnyGroups)) // create the user
          _           <- KnoraUserRepo(_.save(testUserWithoutAnyGroups.copy(isInGroup = Chunk(groupIri))))
          updatedUser <- KnoraUserRepo(_.findById(testUserWithoutAnyGroups.id)).someOrFailException
        } yield assertTrue(updatedUser.isInGroup == Chunk(groupIri))
      },
      test("should update an existing user isInGroup and remove them") {
        val groupIri = GroupIri.unsafeFrom("http://rdfh.ch/groups/0001/1234")
        for {
          _           <- KnoraUserRepo(_.save(testUserWithoutAnyGroups)) // create the user
          _           <- KnoraUserRepo(_.save(testUserWithoutAnyGroups.copy(isInGroup = Chunk(groupIri))))
          _           <- KnoraUserRepo(_.save(testUserWithoutAnyGroups.copy(isInGroup = Chunk.empty)))
          updatedUser <- KnoraUserRepo(_.findById(testUserWithoutAnyGroups.id)).someOrFailException
        } yield assertTrue(updatedUser.isInGroup.isEmpty)
      },
      test("die for built in users") {
        check(Gen.fromIterable(builtInUsers)) { user =>
          for {
            exit <- KnoraUserRepo(_.save(user)).exit
          } yield assertTrue(exit.isFailure)
        }
      },
      test("after save and a read should retrieve user from cache") {
        for {
          _        <- KnoraUserRepo(_.save(testUser))
          _        <- KnoraUserRepo(_.findById(testUser.id))
          _        <- TestTripleStore.setEmptyDataset()
          userById <- KnoraUserRepo(_.findById(testUser.id)).someOrFailException
        } yield assertTrue(userById == testUser)
      },
    ) @@ TestAspect.before(ZIO.serviceWith[CacheManager](_.clearAll())) @@ TestAspect.sequential,
    suite("find members")(
      test("find project members given a project should return all members") {
        for {
          _     <- storeUsersInTripleStore(testUser, testUser3, testUserWithoutAnyGroups)
          users <- KnoraUserRepo(_.findByProjectMembership(ProjectIri.unsafeFrom("http://rdfh.ch/projects/0002")))
        } yield assertTrue(users.sortBy(_.id.value) == Chunk(testUser, testUser3).sortBy(_.id.value))
      },
      test("not find project members given no members") {
        for {
          _     <- storeUsersInTripleStore(testUserWithoutAnyGroups)
          users <- KnoraUserRepo(_.findByProjectMembership(testUser.isInProject.head))
        } yield assertTrue(users == Chunk.empty)
      },
      test("find project admin members given a project should return all members") {
        for {
          _     <- storeUsersInTripleStore(testUser, testUser3, testUserWithoutAnyGroups)
          users <- KnoraUserRepo(_.findByProjectAdminMembership(ProjectIri.unsafeFrom("http://rdfh.ch/projects/0003")))
        } yield assertTrue(users == Chunk(testUser3))
      },
      test("not find project admin members given no members") {
        for {
          _     <- storeUsersInTripleStore(testUserWithoutAnyGroups)
          users <- KnoraUserRepo(_.findByProjectAdminMembership(testUser.isInProjectAdminGroup.head))
        } yield assertTrue(users == Chunk.empty)
      },
    ),
  ).provide(
    KnoraUserRepoLive.layer,
    CacheManager.layer,
    TriplestoreServiceInMemory.emptyLayer,
    TestStringFormatter.layer,
  )
}
