/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.service

import zio.Chunk
import zio.IO
import zio.Task
import zio.UIO
import zio.ZIO
import zio.ZLayer

import dsp.errors.DuplicateValueException
import dsp.errors.NotFoundException
import org.knora.webapi.responders.IriService
import org.knora.webapi.slice.admin.domain.model.Email
import org.knora.webapi.slice.admin.domain.model.FamilyName
import org.knora.webapi.slice.admin.domain.model.GivenName
import org.knora.webapi.slice.admin.domain.model.Group
import org.knora.webapi.slice.admin.domain.model.GroupIri
import org.knora.webapi.slice.admin.domain.model.KnoraGroup
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraUser
import org.knora.webapi.slice.admin.domain.model.Password
import org.knora.webapi.slice.admin.domain.model.PasswordHash
import org.knora.webapi.slice.admin.domain.model.SystemAdmin
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.admin.domain.model.UserStatus
import org.knora.webapi.slice.admin.domain.model.Username
import org.knora.webapi.slice.admin.domain.service.KnoraUserService.Errors.IsGroupMember
import org.knora.webapi.slice.admin.domain.service.KnoraUserService.Errors.IsProjectAdminMember
import org.knora.webapi.slice.admin.domain.service.KnoraUserService.Errors.IsProjectMember
import org.knora.webapi.slice.admin.domain.service.KnoraUserService.Errors.NotGroupMember
import org.knora.webapi.slice.admin.domain.service.KnoraUserService.Errors.NotProjectAdminMember
import org.knora.webapi.slice.admin.domain.service.KnoraUserService.Errors.NotProjectMember
import org.knora.webapi.slice.admin.domain.service.KnoraUserService.UserChangeRequest
import org.knora.webapi.slice.api.admin.UsersEndpoints.Requests.UserCreateRequest
import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.slice.common.domain.LanguageCode

case class KnoraUserService(
  private val userRepo: KnoraUserRepo,
  private val groupRepo: KnoraGroupRepo,
  private val iriService: IriService,
  private val passwordService: PasswordService,
) {
  def findById(userIri: UserIri): Task[Option[KnoraUser]]                    = userRepo.findById(userIri)
  def findByEmail(email: Email): Task[Option[KnoraUser]]                     = userRepo.findByEmail(email)
  def findByUsername(username: Username): Task[Option[KnoraUser]]            = userRepo.findByUsername(username)
  def findAllRegularUsers(): Task[Seq[KnoraUser]]                            = userRepo.findAll().map(_.filter(_.id.isRegularUser))
  def findByProjectMembership(project: KnoraProject): Task[Chunk[KnoraUser]] =
    userRepo.findByProjectMembership(project.id)
  def findByProjectAdminMembership(project: KnoraProject): Task[Chunk[KnoraUser]] =
    userRepo.findByProjectAdminMembership(project.id)

  def findByGroupMembership(group: KnoraGroup): Task[Chunk[KnoraUser]] =
    findByGroupMembership(group.id)
  def findByGroupMembership(groupIri: GroupIri): Task[Chunk[KnoraUser]] =
    userRepo.findByGroupMembership(groupIri)

  def updateSystemAdminStatus(knoraUser: KnoraUser, status: SystemAdmin): Task[KnoraUser] =
    updateUser(knoraUser, UserChangeRequest(systemAdmin = Some(status)))

  def updateUserStatus(knoraUser: KnoraUser, status: UserStatus): Task[KnoraUser] =
    updateUser(knoraUser, UserChangeRequest(status = Some(status)))

  def updateUser(
    knoraUser: KnoraUser,
    username: Option[Username] = None,
    email: Option[Email],
    givenName: Option[GivenName] = None,
    familyName: Option[FamilyName] = None,
    lang: Option[LanguageCode] = None,
  ): Task[KnoraUser] = {
    val theUpdate =
      UserChangeRequest(username = username, email = email, givenName = givenName, familyName = familyName, lang = lang)
    updateUser(knoraUser, theUpdate)
  }

  private def updateUser(kUser: KnoraUser, update: UserChangeRequest): Task[KnoraUser] =
    AdminEntityLock.Users.run(
      ZIO.foreachDiscard(update.email)(ensureEmailDoesNotExist) *>
        ZIO.foreachDiscard(update.username)(ensureUsernameDoesNotExist) *>
        findCurrent(kUser).flatMap(current =>
          userRepo.save(
            current.copy(
              username = update.username.getOrElse(current.username),
              email = update.email.getOrElse(current.email),
              givenName = update.givenName.getOrElse(current.givenName),
              familyName = update.familyName.getOrElse(current.familyName),
              status = update.status.getOrElse(current.status),
              password = update.passwordHash.getOrElse(current.password),
              preferredLanguage = update.lang.getOrElse(current.preferredLanguage),
              isInSystemAdminGroup = update.systemAdmin.getOrElse(current.isInSystemAdminGroup),
            ),
          ),
        ),
    )

  private def updateMemberships[E](kUser: KnoraUser)(change: KnoraUser => Either[E, KnoraUser]): IO[E, KnoraUser] =
    updateMembershipsZIO(kUser)(current => ZIO.fromEither(change(current)))

  private def updateMembershipsZIO[E](kUser: KnoraUser)(change: KnoraUser => IO[E, KnoraUser]): IO[E, KnoraUser] =
    AdminEntityLock.Users
      .run(findCurrent(kUser).flatMap(change(_).foldZIO(ZIO.left(_), userRepo.save(_).asRight)))
      .orDie
      .absolve

  private def findCurrent(kUser: KnoraUser): Task[KnoraUser] =
    userRepo.findById(kUser.id).someOrFail(NotFoundException(s"User with iri ${kUser.id.value} not found."))

  private def ensureEmailDoesNotExist(email: Email) =
    ZIO.whenZIO(userRepo.existsByEmail(email))(
      ZIO.fail(DuplicateValueException(s"User with the email '${email.value}' already exists")),
    )

  private def ensureUsernameDoesNotExist(username: Username) =
    ZIO.whenZIO(userRepo.existsByUsername(username))(
      ZIO.fail(DuplicateValueException(s"User with the username '${username.value}' already exists")),
    )

  def deleteUser(user: KnoraUser): UIO[KnoraUser] =
    updateUser(user, UserChangeRequest(status = Some(UserStatus.Inactive))).orDie

  def createNewUser(req: UserCreateRequest): Task[KnoraUser] = {
    val passwordHash = passwordService.hashPassword(req.password)
    AdminEntityLock.Users.run(for {
      _       <- ensureUsernameDoesNotExist(req.username)
      _       <- ensureEmailDoesNotExist(req.email)
      userIri <- iriService.checkOrCreateNewUserIri(req.id)
      newUser  = KnoraUser(
                  userIri,
                  req.username,
                  req.email,
                  req.familyName,
                  req.givenName,
                  passwordHash,
                  req.lang,
                  req.status,
                  Chunk.empty,
                  Chunk.empty,
                  req.systemAdmin,
                  Chunk.empty,
                )
      userCreated <- userRepo.save(newUser)
    } yield userCreated)
  }

  def addUserToGroup(user: KnoraUser, group: Group): IO[IsGroupMember, KnoraUser] =
    updateMemberships(user)(current =>
      Either.cond(
        !current.isInGroup.contains(group.groupIri),
        current.copy(isInGroup = current.isInGroup :+ group.groupIri),
        IsGroupMember(user.id, group.groupIri),
      ),
    )

  def addUserToGroup(user: KnoraUser, group: KnoraGroup): UIO[KnoraUser] =
    updateMemberships(user)(current => Right(current.copy(isInGroup = (current.isInGroup :+ group.id).distinct)))

  def removeUserFromGroup(user: User, group: Group): IO[NotGroupMember, KnoraUser] =
    userRepo.findById(user.userIri).someOrFailException.orDie.flatMap(removeUserFromGroup(_, group))

  def removeUserFromGroup(user: KnoraUser, group: Group): IO[NotGroupMember, KnoraUser] =
    updateMemberships(user)(current =>
      Either.cond(
        current.isInGroup.contains(group.groupIri),
        current.copy(isInGroup = current.isInGroup.filterNot(_ == group.groupIri)),
        NotGroupMember(user.id, group.groupIri),
      ),
    )

  def removeUsersFromKnoraGroup(users: Seq[KnoraUser], group: KnoraGroup): UIO[Unit] =
    ZIO.foreachDiscard(users)(removeUserFromKnoraGroup(_, group.id))

  def removeUserFromKnoraGroup(user: KnoraUser, groupIri: GroupIri): UIO[KnoraUser] =
    updateMemberships(user)(current => Right(current.copy(isInGroup = current.isInGroup.filterNot(_ == groupIri))))

  def addUserToProject(user: KnoraUser, project: KnoraProject): IO[IsProjectMember, KnoraUser] =
    updateMemberships(user)(current =>
      Either.cond(
        !current.isInProject.contains(project.id),
        current.copy(isInProject = current.isInProject :+ project.id),
        IsProjectMember(user.id, project.id),
      ),
    )

  /**
   * Removes a user from a project, from its project admin group and from all groups that belong to the project.
   *
   * @param user    The user to remove from the project
   * @param project The project to remove the user from
   * @return        The updated user. If the user is not a member of the project, an error is returned.
   */
  def removeUserFromProject(user: KnoraUser, project: KnoraProject): IO[NotProjectMember, KnoraUser] =
    removeUserFromProject(user, project.id)

  def removeUsersFromProject(users: Seq[KnoraUser], project: KnoraProject): UIO[Unit] =
    ZIO.foreachDiscard(users)(removeUserFromProject(_, project.id).ignore)

  private def removeUserFromProject(user: KnoraUser, iri: ProjectIri): IO[NotProjectMember, KnoraUser] =
    updateMembershipsZIO(user)(current =>
      for {
        _             <- ZIO.fail(NotProjectMember(user.id, iri)).unless(current.isInProject.contains(iri))
        projectGroups <- groupRepo.findByProjectIri(iri).map(_.map(_.id)).orDie
      } yield current.copy(
        isInProject = current.isInProject.filterNot(_ == iri),
        isInProjectAdminGroup = current.isInProjectAdminGroup.filterNot(_ == iri),
        isInGroup = current.isInGroup.filterNot(projectGroups.contains),
      ),
    )

  /**
   * Adds a user to the project admin group of a project.
   * The user must already be a regular member of the project.
   *
   * @param user    The user to add to the project admin group.
   * @param project The project to which the user is to be added as project admin.
   * @return        The updated user. If the user is not a regular member of the project, an error is returned.
   */
  def addUserToProjectAsAdmin(
    user: KnoraUser,
    project: KnoraProject,
  ): IO[IsProjectAdminMember | NotProjectMember, KnoraUser] =
    updateMemberships(user)(current =>
      if (current.isInProjectAdminGroup.contains(project.id)) Left(IsProjectAdminMember(user.id, project.id))
      else if (!current.isInProject.contains(project.id)) Left(NotProjectMember(user.id, project.id))
      else Right(current.copy(isInProjectAdminGroup = current.isInProjectAdminGroup :+ project.id)),
    )

  /**
   * Removes a user from the project admin group of a project.
   * The user must already be an admin member of the project.
   *
   * @param user    The user to remove from the project admin group.
   * @param project The project from which the user is to be removed as project admin.
   * @return        The updated user. If the user is not an admin member of the project, an error is returned.
   */
  def removeUserFromProjectAsAdmin(user: KnoraUser, project: KnoraProject): IO[NotProjectAdminMember, KnoraUser] =
    removeUserFromProjectIriAsAdmin(user, project.id)

  def removeUsersFromProjectAsAdmin(users: Seq[KnoraUser], project: KnoraProject): UIO[Unit] =
    ZIO.foreachDiscard(users)(removeUserFromProjectIriAsAdmin(_, project.id).ignore)

  private def removeUserFromProjectIriAsAdmin(user: KnoraUser, projectIri: ProjectIri) =
    updateMemberships(user)(current =>
      Either.cond(
        current.isInProjectAdminGroup.contains(projectIri),
        current.copy(isInProjectAdminGroup = current.isInProjectAdminGroup.filterNot(_ == projectIri)),
        NotProjectAdminMember(user.id, projectIri),
      ),
    )

  def changePassword(knoraUser: KnoraUser, newPassword: Password): UIO[KnoraUser] = {
    val newPasswordHash = passwordService.hashPassword(newPassword)
    val theChange       = UserChangeRequest(passwordHash = Some(newPasswordHash))
    updateUser(knoraUser, theChange).orDie
  }
}

object KnoraUserService {
  private final case class UserChangeRequest(
    username: Option[Username] = None,
    email: Option[Email] = None,
    givenName: Option[GivenName] = None,
    familyName: Option[FamilyName] = None,
    status: Option[UserStatus] = None,
    lang: Option[LanguageCode] = None,
    passwordHash: Option[PasswordHash] = None,
    systemAdmin: Option[SystemAdmin] = None,
  )

  object Errors {
    sealed trait UserServiceError {
      def message: String
    }

    private def msg(userIri: UserIri, reason: String, value: StringValue) =
      s"User ${userIri.value} is $reason ${value.value}."

    final case class NotGroupMember(userIri: UserIri, groupIri: GroupIri) extends UserServiceError {
      override def message: String = msg(userIri, "not member of group", groupIri)
    }
    final case class IsGroupMember(userIri: UserIri, groupIri: GroupIri) extends UserServiceError {
      override def message: String = msg(userIri, "already member of group", groupIri)
    }
    final case class NotProjectMember(userIri: UserIri, projectIri: ProjectIri) extends UserServiceError {
      override def message: String = msg(userIri, "not member of project", projectIri)
    }
    final case class IsProjectMember(userIri: UserIri, projectIri: ProjectIri) extends UserServiceError {
      override def message: String = msg(userIri, "already member of project", projectIri)
    }
    final case class NotProjectAdminMember(userIri: UserIri, projectIri: ProjectIri) extends UserServiceError {
      override def message: String = msg(userIri, "not admin of project", projectIri)
    }
    final case class IsProjectAdminMember(userIri: UserIri, projectIri: ProjectIri) extends UserServiceError {
      override def message: String = msg(userIri, "already admin of project", projectIri)
    }
  }

  val layer = ZLayer.derive[KnoraUserService]
}
