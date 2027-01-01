/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*
import zio.test.Assertion.*

import dsp.errors.ApplicationLockException
import dsp.errors.NotFoundException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.responders.IriService
import org.knora.webapi.slice.admin.domain.model.*
import org.knora.webapi.slice.admin.domain.model.KnoraProject.*
import org.knora.webapi.slice.admin.domain.service.maintenance.ReplaceUserIriAction
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.service.KnoraGroupRepoLive
import org.knora.webapi.slice.admin.repo.service.KnoraProjectRepoLive
import org.knora.webapi.slice.admin.repo.service.KnoraUserRepoLive
import org.knora.webapi.slice.api.admin.GroupsRequests.GroupCreateRequest
import org.knora.webapi.slice.api.admin.GroupsRequests.GroupUpdateRequest
import org.knora.webapi.slice.api.admin.UsersEndpoints.Requests.UserCreateRequest
import org.knora.webapi.slice.api.admin.model.ProjectsEndpointsRequestsAndResponses.ProjectCreateRequest
import org.knora.webapi.slice.common.domain.LanguageCode
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheLive
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoLive
import org.knora.webapi.store.triplestore.api.HeldFuseki
import org.knora.webapi.store.triplestore.api.HeldFuseki.Answer
import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteOutcomeUnknownException

@RunWith(classOf[DspZTestJUnitRunner])
class AdminEntityLockSpec extends ZIOSpecDefault {

  private type Env          = HeldFuseki & KnoraUserService & KnoraGroupService & KnoraProjectService & ReplaceUserIriAction
  private type Request      = RIO[Env, Any]
  private type RunningFiber = Fiber[Throwable, Any]

  private final case class Clash(name: String, first: Request, second: Request, existing: List[Request] = Nil)

  private val held = ZIO.serviceWithZIO[HeldFuseki]

  private def createUser(name: String, email: String, id: Option[UserIri] = None): Request =
    ZIO.serviceWithZIO[KnoraUserService](
      _.createNewUser(
        UserCreateRequest(
          id = id,
          username = Username.unsafeFrom(name),
          email = Email.unsafeFrom(s"$email@example.org"),
          givenName = GivenName.unsafeFrom("given"),
          familyName = FamilyName.unsafeFrom("family"),
          password = Password.unsafeFrom("password"),
          status = UserStatus.Active,
          lang = LanguageCode.EN,
          systemAdmin = SystemAdmin.IsNotSystemAdmin,
        ),
      ),
    )

  private def changeUser(name: String)(username: Option[String] = None, email: Option[String] = None): Request =
    ZIO.serviceWithZIO[KnoraUserService](users =>
      users
        .findByUsername(Username.unsafeFrom(name))
        .someOrFailException
        .flatMap(
          users.updateUser(
            _,
            username = username.map(Username.unsafeFrom),
            email = email.map(it => Email.unsafeFrom(s"$it@example.org")),
          ),
        ),
    )

  private def changeUserIri(oldIri: UserIri, newIri: UserIri): Request =
    ZIO.serviceWithZIO[ReplaceUserIriAction](_.execute(oldIri, newIri, TestDataFactory.User.rootUser))

  private val descriptions = GroupDescriptions.unsafeFrom(Seq(StringLiteralV2.from("description", LanguageCode.EN)))

  private def createGroup(name: String): Request =
    ZIO.serviceWithZIO[KnoraGroupService](
      _.createGroup(
        GroupCreateRequest(
          name = GroupName.unsafeFrom(name),
          descriptions = descriptions,
          project = TestDataFactory.someProject.id,
          status = GroupStatus.active,
          selfjoin = GroupSelfJoin.disabled,
        ),
        TestDataFactory.someProject,
      ),
    )

  private def renameGroup(name: String, newName: String): Request =
    ZIO.serviceWithZIO[KnoraGroupService](groups =>
      groups
        .findByName(GroupName.unsafeFrom(name))
        .someOrFailException
        .flatMap(groups.updateGroup(_, GroupUpdateRequest(name = Some(GroupName.unsafeFrom(newName))))),
    )

  private def user(name: String): RIO[Env, KnoraUser] =
    ZIO.serviceWithZIO[KnoraUserService](_.findByUsername(Username.unsafeFrom(name)).someOrFailException)

  private def group(name: String): RIO[Env, KnoraGroup] =
    ZIO.serviceWithZIO[KnoraGroupService](_.findByName(GroupName.unsafeFrom(name)).someOrFailException)

  private val project = TestDataFactory.someProject

  private val otherProject =
    project.copy(id = ProjectIri.unsafeFrom("http://rdfh.ch/projects/0002"), shortcode = Shortcode.unsafeFrom("0002"))

  private val someGroup =
    KnoraGroup(
      GroupIri.unsafeFrom("http://rdfh.ch/groups/0001/abcdefghijklmnopqrstuv"),
      GroupName.unsafeFrom("some group"),
      descriptions,
      GroupStatus.active,
      Some(project.id),
      GroupSelfJoin.disabled,
    )

  private final case class UserUpdate(name: String)(
    val prepare: (KnoraUserService, KnoraUser) => Task[KnoraUser],
    val update: (KnoraUserService, KnoraUser) => Task[KnoraUser],
    val isUpdated: KnoraUser => Boolean,
  )

  private def member(users: KnoraUserService, user: KnoraUser): Task[KnoraUser] =
    users.addUserToProject(user, project).mapError(e => new IllegalStateException(e.message))

  private def admin(users: KnoraUserService, user: KnoraUser): Task[KnoraUser] =
    member(users, user)
      .flatMap(users.addUserToProjectAsAdmin(_, project).mapError(e => new IllegalStateException(e.toString)))

  private val userUpdates = List(
    UserUpdate("given name")(
      (_, user) => ZIO.succeed(user),
      (users, user) => users.updateUser(user, email = None, givenName = Some(GivenName.unsafeFrom("new"))),
      _.givenName.value == "new",
    ),
    UserUpdate("password")(
      (_, user) => ZIO.succeed(user),
      (users, user) => users.changePassword(user, Password.unsafeFrom("new password")),
      user =>
        PasswordService(PasswordStrength.unsafeFrom(12)).matches(Password.unsafeFrom("new password"), user.password),
    ),
    UserUpdate("status")(
      (_, user) => ZIO.succeed(user),
      (users, user) => users.updateUserStatus(user, UserStatus.Inactive),
      !_.status.value,
    ),
    UserUpdate("deactivation")(
      (_, user) => ZIO.succeed(user),
      (users, user) => users.deleteUser(user),
      !_.status.value,
    ),
    UserUpdate("system administrator")(
      (_, user) => ZIO.succeed(user),
      (users, user) => users.updateSystemAdminStatus(user, SystemAdmin.IsSystemAdmin),
      _.isInSystemAdminGroup.value,
    ),
    UserUpdate("new project membership")((_, user) => ZIO.succeed(user), member, _.isInProject.contains(project.id)),
    UserUpdate("new project administrator")(
      member,
      (users, user) =>
        users.addUserToProjectAsAdmin(user, project).mapError(e => new IllegalStateException(e.toString)),
      _.isInProjectAdminGroup.contains(project.id),
    ),
    UserUpdate("removed project administrator")(
      admin,
      (users, user) => users.removeUsersFromProjectAsAdmin(Seq(user), project).as(user),
      _.isInProjectAdminGroup.isEmpty,
    ),
    UserUpdate("removed project membership")(
      admin,
      (users, user) => users.removeUsersFromProject(Seq(user), project).as(user),
      user => user.isInProject.isEmpty && user.isInProjectAdminGroup.isEmpty,
    ),
    UserUpdate("new group membership")(
      (_, user) => ZIO.succeed(user),
      (users, user) => users.addUserToGroup(user, someGroup),
      _.isInGroup.contains(someGroup.id),
    ),
    UserUpdate("removed group membership")(
      (users, user) => users.addUserToGroup(user, someGroup),
      (users, user) => users.removeUserFromKnoraGroup(user, someGroup.id),
      _.isInGroup.isEmpty,
    ),
  )

  private val groupUpdates = List[(String, (KnoraGroupService, KnoraGroup) => Task[KnoraGroup], KnoraGroup => Boolean)](
    (
      "selfjoin",
      (groups, group) => groups.updateGroup(group, GroupUpdateRequest(selfjoin = Some(GroupSelfJoin.enabled))),
      _.hasSelfJoinEnabled.value,
    ),
    ("status", (groups, group) => groups.updateGroupStatus(group, GroupStatus.inactive), !_.status.value),
  )

  private val answerAll = held(_.answer(Answer.Success)).repeatN(9)

  private def createProject(shortcode: String, shortname: String, id: Option[String] = None): Request =
    ZIO.serviceWithZIO[KnoraProjectService](
      _.createProject(
        ProjectCreateRequest(
          id = id.map(ProjectIri.unsafeFrom),
          shortname = Shortname.unsafeFrom(shortname),
          shortcode = Shortcode.unsafeFrom(shortcode),
          description = List(Description.unsafeFrom("description", Some("en"))),
        ),
      ),
    )

  private val projectIri = Some("http://rdfh.ch/projects/abcdefghijklmnopqrstuv")

  private val annIri  = UserIri.unsafeFrom("http://rdfh.ch/users/annannannannannannanna")
  private val bobIri  = UserIri.unsafeFrom("http://rdfh.ch/users/bobbobbobbobbobbobbobA")
  private val nextIri = UserIri.unsafeFrom("http://rdfh.ch/users/newnewnewnewnewnewnewA")

  private val clashes = List(
    Clash("the same user created twice", createUser("ann", "ann"), createUser("ann", "ann")),
    Clash("two users created with one username", createUser("ann", "ann"), createUser("ann", "other")),
    Clash("two users created with one email", createUser("ann", "ann"), createUser("other", "ann")),
    Clash(
      "a username changed to that of a user being created",
      createUser("ann", "ann"),
      changeUser("bob")(username = Some("ann")),
      List(createUser("bob", "bob")),
    ),
    Clash(
      "two emails changed to the same one",
      changeUser("bob")(email = Some("new")),
      changeUser("eve")(email = Some("new")),
      List(createUser("bob", "bob"), createUser("eve", "eve")),
    ),
    Clash(
      "two user IRIs changed to the same one",
      changeUserIri(annIri, nextIri),
      changeUserIri(bobIri, nextIri),
      List(createUser("ann", "ann", Some(annIri)), createUser("bob", "bob", Some(bobIri))),
    ),
    Clash("the same group created twice", createGroup("editors"), createGroup("editors")),
    Clash(
      "a group created with the name another one is changed to",
      renameGroup("readers", "editors"),
      createGroup("editors"),
      List(createGroup("readers")),
    ),
    Clash("the same project created twice", createProject("0123", "one"), createProject("0123", "one")),
    Clash("two projects created with one shortcode", createProject("0123", "one"), createProject("0123", "two")),
    Clash("two projects created with one shortname", createProject("0123", "one"), createProject("0124", "one")),
    Clash(
      "two projects created with one IRI",
      createProject("0123", "one", projectIri),
      createProject("0124", "two", projectIri),
    ),
  )

  private def start(request: Request): URIO[Env, RunningFiber] = RequestWrites.recorded(request).fork

  private def ended(running: RunningFiber): UIO[Exit[Throwable, Any]] =
    running.poll.flatMap {
      case Some(exit) => ZIO.succeed(exit)
      case None       => TestClock.adjust(100.millis) *> ended(running)
    }

  private def startAndHold(clash: Clash): RIO[Env, RunningFiber] =
    for {
      _     <- ZIO.foreachDiscard(clash.existing)(held(_.answer(Answer.Success)) *> _)
      first <- start(clash.first)
      _     <- held(_.awaitReceived(clash.existing.size + 1))
    } yield first

  private val nameIsTaken = failsCause(
    hasField("message", (c: Cause[Throwable]) => c.squash.getMessage, containsString("already exists")),
  )

  override val spec: Spec[Any, Any] = suite("AdminEntityLock")(
    suite("the second of two requests is refused when it runs while the first one is being saved")(
      clashes.map(clash =>
        test(clash.name) {
          for {
            first    <- startAndHold(clash)
            second   <- start(clash.second)
            _        <- TestClock.adjust(1.second)
            _        <- held(_.answer(Answer.Success)).repeatN(1)
            _        <- ended(first).flatten
            refused  <- ended(second)
            received <- held(_.receivedWrites)
          } yield assertTrue(received.size == clash.existing.size + 1) && assert(refused)(nameIsTaken)
        },
      )*,
    ),
    suite("while it is unknown whether the first request was saved, the second one is not processed")(
      clashes.map(clash =>
        test(clash.name) {
          for {
            first    <- startAndHold(clash)
            _        <- TestClock.adjust(120.seconds)
            unknown  <- first.await
            second   <- start(clash.second)
            _        <- TestClock.adjust(15.seconds)
            during   <- ended(second)
            _        <- held(_.answer(Answer.Success)).repeatN(1)
            third    <- start(clash.second)
            after    <- ended(third)
            received <- held(_.receivedWrites)
          } yield assertTrue(received.size == clash.existing.size + 1) &&
            assert(unknown)(failsWithA[TriplestoreWriteOutcomeUnknownException]) &&
            assert(during)(fails(isSubtype[ApplicationLockException](hasField("sent", _.requestSentWrite, isFalse)))) &&
            assert(after)(nameIsTaken)
        },
      )*,
    ),
    test("a request about another name is carried out once the first one is saved") {
      for {
        first  <- startAndHold(Clash("", createUser("ann", "ann"), ZIO.unit))
        second <- start(createUser("bob", "bob"))
        _      <- TestClock.adjust(1.second)
        _      <- held(_.answer(Answer.Success)).repeatN(1)
        _      <- ended(first).flatten
        _      <- ended(second).flatten
        users  <- ZIO.serviceWithZIO[KnoraUserService](_.findAllRegularUsers())
      } yield assertTrue(users.map(_.username.value).toSet == Set("ann", "bob"))
    },
    suite("an update that began before a username and an email were changed keeps the new ones")(
      userUpdates.map(update =>
        test(update.name) {
          for {
            _        <- answerAll
            users    <- ZIO.service[KnoraUserService]
            _        <- createUser("ann", "ann")
            before   <- user("ann").flatMap(update.prepare(users, _))
            _        <- changeUser("ann")(username = Some("eve"), email = Some("eve"))
            _        <- createUser("ann", "ann")
            _        <- update.update(users, before)
            eve      <- user("eve")
            allUsers <- users.findAllRegularUsers()
          } yield assertTrue(
            eve.id == before.id,
            eve.email.value == "eve@example.org",
            update.isUpdated(eve),
            allUsers.map(_.username.value).sorted == Seq("ann", "eve"),
            allUsers.map(_.email.value).sorted == Seq("ann@example.org", "eve@example.org"),
          )
        },
      )*,
    ),
    suite("an update that began before a group name was changed keeps the new one")(
      groupUpdates.map { case (name, update, isUpdated) =>
        test(name) {
          for {
            _         <- answerAll
            groups    <- ZIO.service[KnoraGroupService]
            _         <- createGroup("readers")
            before    <- group("readers")
            _         <- renameGroup("readers", "editors")
            _         <- createGroup("readers")
            _         <- update(groups, before)
            editors   <- group("editors")
            allGroups <- groups.findAllRegularGroups()
          } yield assertTrue(
            editors.id == before.id,
            isUpdated(editors),
            allGroups.map(_.groupName.value).sorted == Chunk("editors", "readers"),
          )
        }
      }*,
    ),
    test("a username is changed while another update of the user is being saved, and both take effect") {
      for {
        users  <- ZIO.service[KnoraUserService]
        _      <- held(_.answer(Answer.Success)) *> createUser("ann", "ann")
        before <- user("ann")
        first  <- start(users.updateUserStatus(before, UserStatus.Inactive))
        _      <- held(_.awaitReceived(2))
        second <- start(changeUser("ann")(username = Some("eve")))
        _      <- TestClock.adjust(1.second)
        _      <- answerAll
        _      <- ended(first).flatten *> ended(second).flatten
        eve    <- user("eve")
      } yield assertTrue(eve.id == before.id, !eve.status.value)
    },
    test("two memberships that are added at the same time are both saved") {
      for {
        users  <- ZIO.service[KnoraUserService]
        _      <- held(_.answer(Answer.Success)) *> createUser("ann", "ann")
        before <- user("ann")
        first  <- start(member(users, before))
        _      <- held(_.awaitReceived(2))
        second <-
          start(users.addUserToProject(before, otherProject).mapError(e => new IllegalStateException(e.message)))
        _     <- TestClock.adjust(1.second)
        _     <- answerAll
        _     <- ended(first).flatten *> ended(second).flatten
        after <- user("ann")
      } yield assertTrue(after.isInProject.toSet == Set(project.id, otherProject.id))
    },
    test("an update of a group that overlaps its deletion does not bring the group back") {
      for {
        groups  <- ZIO.service[KnoraGroupService]
        _       <- held(_.answer(Answer.Success)) *> createGroup("readers")
        before  <- group("readers")
        first   <- start(groups.deleteAll(Seq(before)))
        _       <- held(_.awaitReceived(2))
        second  <- start(groups.updateGroup(before, GroupUpdateRequest(selfjoin = Some(GroupSelfJoin.enabled))))
        _       <- TestClock.adjust(1.second)
        _       <- answerAll
        _       <- ended(first).flatten
        refused <- ended(second)
        after   <- groups.findAllRegularGroups()
      } yield assertTrue(after.isEmpty) && assert(refused)(failsWithA[NotFoundException])
    },
    test("runWithAll lets a request for projects run while it waits for the users") {
      for {
        entered <- Promise.make[Nothing, Unit]
        release <- Promise.make[Nothing, Unit]
        holder  <- AdminEntityLock.Users.run(entered.succeed(()) *> release.await).fork
        _       <- entered.await
        all     <- AdminEntityLock.runWithAll(ZIO.unit).fork
        _       <- TestClock.adjust(10.seconds)
        request <- AdminEntityLock.Projects.run(ZIO.unit).fork
        _       <- TestClock.adjust(100.millis).repeatN(130)
        result  <- request.poll
        _       <- release.succeed(()) *> holder.join *> ended(all)
      } yield assertTrue(result.exists(_.isSuccess))
    },
    suite("runWithAll")(
      AdminEntityLock.values.toList.map(lock =>
        test(s"waits longer than a request for $lock, then runs its task once") {
          for {
            entered <- Promise.make[Nothing, Unit]
            release <- Promise.make[Nothing, Unit]
            runs    <- Ref.make(0)
            holder  <- lock.run(entered.succeed(()) *> release.await).fork
            _       <- entered.await
            all     <- AdminEntityLock.runWithAll(runs.update(_ + 1)).fork
            _       <- TestClock.adjust(16.seconds)
            before  <- runs.get
            _       <- release.succeed(()) *> holder.join
            _       <- ended(all)
            after   <- runs.get
          } yield assertTrue(before == 0, after == 1)
        },
      )*,
    ),
  ).provide(
    AppConfig.layer,
    CacheManager.layer,
    HeldFuseki.withDataLayer,
    IriConverter.layer,
    IriService.layer,
    KnoraGroupRepoLive.layer,
    KnoraGroupService.layer,
    KnoraProjectRepoLive.layer,
    KnoraProjectService.layer,
    KnoraUserRepoLive.layer,
    KnoraUserService.layer,
    LicenseRepo.layer,
    OntologyCacheLive.layer,
    OntologyRepoLive.layer,
    PasswordService.layer,
    ReplaceUserIriAction.layer,
    TestStringFormatter.layer,
  ) @@ TestAspect.sequential @@ TestAspect.timeout(60.seconds)
}
