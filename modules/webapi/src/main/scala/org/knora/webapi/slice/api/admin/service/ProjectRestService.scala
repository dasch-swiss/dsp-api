/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin.service

import zio.*
import zio.nio.file.Files
import zio.stream.ZStream

import scala.annotation.unused

import dsp.errors.BadRequestException
import dsp.errors.ForbiddenException
import dsp.errors.NotFoundException
import org.knora.webapi.config.AppConfig
import org.knora.webapi.responders.admin.PermissionsResponder
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortname
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.ProjectEraseService
import org.knora.webapi.slice.admin.domain.service.ProjectExportService
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.admin.domain.service.UserService
import org.knora.webapi.slice.api.admin.model.*
import org.knora.webapi.slice.api.admin.model.ProjectsEndpointsRequestsAndResponses.ProjectCreateRequest
import org.knora.webapi.slice.api.admin.model.ProjectsEndpointsRequestsAndResponses.ProjectUpdateRequest
import org.knora.webapi.slice.api.admin.model.ProjectsEndpointsRequestsAndResponses.SetResourceDescriptionsRequest
import org.knora.webapi.slice.api.admin.model.ProjectsEndpointsRequestsAndResponses.SetRestrictedViewRequest
import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.KnoraResponseRenderer
import org.knora.webapi.slice.common.api.ProjectCandidate
import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.api.TriplestoreService

final class ProjectRestService(
  format: KnoraResponseRenderer,
  projectService: ProjectService,
  knoraProjectService: KnoraProjectService,
  permissionResponder: PermissionsResponder,
  projectEraseService: ProjectEraseService,
  projectExportService: ProjectExportService,
  userService: UserService,
  auth: AuthorizationRestService,
  triplestore: TriplestoreService,
) {

  /**
   * Returns all projects as a [[ProjectsGetResponse]].
   *
   * @return
   *     '''success''': information about the projects as a [[ProjectsGetResponse]]
   *
   *     '''failure''': [[dsp.errors.NotFoundException]] when no project was found
   */
  def listAllProjects(@unused ignored: Unit): Task[ProjectsGetResponse] = for {
    internal <- projectService.findAllRegularProjects
    projects  = internal.filter(_.id.isRegularProjectIri)
    external <- format.toExternal(ProjectsGetResponse(projects))
  } yield external

  def findById(id: ProjectIri): Task[ProjectGetResponse] =
    toExternalProjectGetResponse(projectService.findById(id), id)

  def findByShortcode(shortcode: Shortcode): Task[ProjectGetResponse] =
    toExternalProjectGetResponse(projectService.findByShortcode(shortcode), shortcode)

  def findByShortname(shortname: Shortname): Task[ProjectGetResponse] =
    toExternalProjectGetResponse(projectService.findByShortname(shortname), shortname)

  private def toExternalProjectGetResponse(prjTask: Task[Option[Project]], id: StringValue): Task[ProjectGetResponse] =
    prjTask
      .someOrFail(NotFoundException(s"Project '${id.value}' not found."))
      .map(ProjectGetResponse.apply)
      .flatMap(format.toExternal)

  /**
   * Creates a project from the given payload.
   *
   * @param createReq the [[ProjectCreateRequest]] from which to create the project
   * @return
   *     '''success''': information about the created project as a [[ProjectOperationResponseADM]]
   *
   *     '''failure''': [[dsp.errors.NotFoundException]] when no project for the given [[ProjectIri]]
   *                    can be found, if one was provided with the [[ProjectCreateRequest]]
   */
  def createProject(createReq: ProjectCreateRequest): Task[ProjectOperationResponseADM] = for {
    _ <- ZIO.fail(BadRequestException("Project description is required.")).when(createReq.description.isEmpty)
    _ <- ZIO
           .fail(
             BadRequestException(s"IRI: '${createReq.id.map(_.value).getOrElse("")}' already exists, try another one."),
           )
           .whenZIO(
             createReq.id match {
               case Some(id) => knoraProjectService.existsById(id)
               case None     => ZIO.succeed(false)
             },
           )
    internal     <- projectService.createProject(createReq).map(ProjectOperationResponseADM.apply)
    knoraProject <- knoraProjectService
                      .findById(internal.project.id)
                      .someOrFail(
                        NotFoundException(s"Project '${internal.project.id.value}' not found after creation."),
                      )
    _        <- permissionResponder.createPermissionsForAdminsAndMembersOfNewProject(knoraProject)
    external <- format.toExternal(internal)
  } yield external

  def eraseProject(user: User)(shortcode: Shortcode, keepAssets: Boolean): Task[ProjectOperationResponseADM] =
    for {
      _ <- ZIO.unlessZIO(AppConfig.features(_.allowEraseProjects))(
             ZIO.fail(ForbiddenException("The feature to erase projects is not enabled.")),
           )
      internal <- projectService
                    .findByShortcode(shortcode)
                    .someOrFail(NotFoundException(s"$shortcode not found"))
      project <- knoraProjectService
                   .findByShortcode(shortcode)
                   .someOrFail(NotFoundException(s"$shortcode not found"))
      _ <- ZIO
             .fail(BadRequestException(s"Built-in project ${project.id} cannot be erased."))
             .when(project.id.isBuiltInProjectIri)
      _        <- ZIO.logInfo(s"${user.userIri} erases project $shortcode")
      _        <- projectEraseService.eraseProject(project, keepAssets)
      external <- format.toExternal(ProjectOperationResponseADM(internal))
      _        <- ZIO.whenZIO(AppConfig.features(_.triggerCompactionAfterProjectErasure))(
             RequestWrites.forkDetached(
               triplestore.compact().catchAllCause(ZIO.logErrorCause("The compaction after a project erase failed", _)),
             ),
           )
    } yield external

  /**
   * Updates a project, identified by its [[ProjectIri]].
   *
   * @param candidate  the caller, not yet authorized for the project
   * @param projectIri the [[ProjectIri]] of the project
   * @param updateReq  the [[ProjectUpdateRequest]]
   * @return
   *     '''success''': information about the project as a [[ProjectOperationResponseADM]]
   *
   *     '''failure''': [[dsp.errors.ForbiddenException]] when the project does not exist or the caller is not
   *                    allowed to perform the operation
   */
  def updateProject(candidate: ProjectCandidate)(
    projectIri: ProjectIri,
    updateReq: ProjectUpdateRequest,
  ): Task[ProjectOperationResponseADM] = for {
    grant    <- auth.authorizeProjectAdminById(candidate, projectIri)
    internal <- projectService.updateProject(grant.project, updateReq).map(ProjectOperationResponseADM.apply)
    external <- format.toExternal(internal)
  } yield external

  /**
   * Returns all data of a specific project, identified by its [[ProjectIri]].
   *
   * @param candidate the caller, not yet authorized for the project
   * @param id        the [[ProjectIri]] of the project
   * @return
   *     '''success''': data of the project for download as a stream of bytes, along with a suggested filename and a MIME type
   *
   *     '''failure''': [[dsp.errors.ForbiddenException]] when the project does not exist or the caller is not
   *                    allowed to perform the operation
   */
  def getAllProjectData(
    candidate: ProjectCandidate,
  )(id: ProjectIri): Task[(String, String, ZStream[Any, Throwable, Byte])] =
    for {
      grant <- auth.authorizeProjectAdminById(candidate, id)
      path  <- projectExportService.exportProjectTriples(grant.project)
      stream = ZStream.fromPath(path.toFile.toPath).ensuringWith(_ => ZIO.attempt(Files.deleteIfExists(path)).ignore)
    } yield (s"attachment; filename=project-data.trig", "application/octet-stream", stream)

  def getProjectMembersById(candidate: ProjectCandidate)(id: ProjectIri): Task[ProjectMembersGetResponseADM] =
    auth.authorizeProjectAdminById(candidate, id).flatMap(grant => findProjectMembers(grant.project))
  def getProjectMembersByShortcode(candidate: ProjectCandidate)(id: Shortcode): Task[ProjectMembersGetResponseADM] =
    auth.authorizeProjectAdminByShortcode(candidate, id).flatMap(grant => findProjectMembers(grant.project))
  def getProjectMembersByShortname(candidate: ProjectCandidate)(id: Shortname): Task[ProjectMembersGetResponseADM] =
    auth.authorizeProjectAdminByShortname(candidate, id).flatMap(grant => findProjectMembers(grant.project))
  private def findProjectMembers(project: KnoraProject) =
    userService.findByProjectMembership(project).map(ProjectMembersGetResponseADM.from).flatMap(format.toExternal)

  def getProjectAdminMembersById(candidate: ProjectCandidate)(id: ProjectIri): Task[ProjectAdminMembersGetResponseADM] =
    auth.authorizeProjectAdminById(candidate, id).flatMap(grant => findProjectAdminMembers(grant.project))
  def getProjectAdminMembersByShortcode(candidate: ProjectCandidate)(
    id: Shortcode,
  ): Task[ProjectAdminMembersGetResponseADM] =
    auth.authorizeProjectAdminByShortcode(candidate, id).flatMap(grant => findProjectAdminMembers(grant.project))
  def getProjectAdminMembersByShortname(candidate: ProjectCandidate)(
    id: Shortname,
  ): Task[ProjectAdminMembersGetResponseADM] =
    auth.authorizeProjectAdminByShortname(candidate, id).flatMap(grant => findProjectAdminMembers(grant.project))
  private def findProjectAdminMembers(project: KnoraProject) =
    userService
      .findByProjectAdminMembership(project)
      .map(ProjectAdminMembersGetResponseADM.from)
      .flatMap(format.toExternal)

  /**
   * Returns all keywords of all projects.
   *
   * @return
   *     '''success''': list of all keywords as a [[ProjectsKeywordsGetResponse]]
   *
   *     '''failure''': [[dsp.errors.NotFoundException]] when no project was found
   */
  def listAllKeywords(@unused ignored: Unit): Task[ProjectsKeywordsGetResponse] = for {
    projects <- knoraProjectService.findAll()
    internal  = ProjectsKeywordsGetResponse(projects.flatMap(_.keywords.map(_.value)).distinct.sorted)
    external <- format.toExternal(internal)
  } yield external

  /**
   * Returns all keywords of a specific project, identified by its [[ProjectIri]].
   *
   * @param iri      the [[ProjectIri]] of the project
   * @return
   *     '''success''': ist of all keywords as a [[ProjectKeywordsGetResponse]]
   *
   *     '''failure''': [[dsp.errors.NotFoundException]] when no project for the given [[ProjectIri]] can be found
   */
  def getKeywordsByProjectIri(iri: ProjectIri): Task[ProjectKeywordsGetResponse] = for {
    internal <- knoraProjectService
                  .findById(iri)
                  .someOrFail(NotFoundException(s"Project '${iri.value}' not found."))
                  .map(_.keywords.map(_.value))
                  .map(ProjectKeywordsGetResponse.apply)
    external <- format.toExternal(internal)
  } yield external

  def getProjectRestrictedViewSettingsById(id: ProjectIri): Task[ProjectRestrictedViewSettingsGetResponseADM] =
    for {
      project <-
        knoraProjectService.findById(id).someOrFail(NotFoundException(s"Project with id ${id.value} not found."))
      external <- format.toExternal(ProjectRestrictedViewSettingsGetResponseADM.from(project.restrictedView))
    } yield external

  def getProjectRestrictedViewSettingsByShortcode(id: Shortcode): Task[ProjectRestrictedViewSettingsGetResponseADM] =
    for {
      project <- knoraProjectService
                   .findByShortcode(id)
                   .someOrFail(NotFoundException(s"Project with shortcode ${id.value} not found."))
      external <- format.toExternal(ProjectRestrictedViewSettingsGetResponseADM.from(project.restrictedView))
    } yield external

  def getProjectRestrictedViewSettingsByShortname(id: Shortname): Task[ProjectRestrictedViewSettingsGetResponseADM] =
    for {
      project <- knoraProjectService
                   .findByShortname(id)
                   .someOrFail(NotFoundException(s"Project with shortname ${id.value} not found."))
      external <- format.toExternal(ProjectRestrictedViewSettingsGetResponseADM.from(project.restrictedView))
    } yield external

  def updateProjectRestrictedViewSettingsByShortcode(candidate: ProjectCandidate)(
    id: Shortcode,
    req: SetRestrictedViewRequest,
  ): Task[ProjectRestrictedViewSettingsGetResponseADM] =
    auth
      .authorizeProjectAdminByShortcode(candidate, id)
      .flatMap(grant => updateRestrictedViewSettings(grant.project, req))

  def updateProjectRestrictedViewSettingsById(candidate: ProjectCandidate)(
    id: ProjectIri,
    req: SetRestrictedViewRequest,
  ): Task[ProjectRestrictedViewSettingsGetResponseADM] =
    auth.authorizeProjectAdminById(candidate, id).flatMap(grant => updateRestrictedViewSettings(grant.project, req))

  private def updateRestrictedViewSettings(project: KnoraProject, req: SetRestrictedViewRequest) =
    for {
      restrictedView <- req.toRestrictedView
      newSettings    <- knoraProjectService.setProjectRestrictedView(project, restrictedView)
      external       <- format.toExternal(ProjectRestrictedViewSettingsGetResponseADM.from(Some(newSettings)))
    } yield external

  def setResourceDescriptionsById(
    id: ProjectIri,
    req: SetResourceDescriptionsRequest,
  ): Task[ProjectOperationResponseADM] =
    knoraProjectService
      .findById(id)
      .someOrFail(NotFoundException(s"Project with IRI ${id.value} not found."))
      .flatMap(setResourceDescriptions(_, req))

  def setResourceDescriptionsByShortcode(
    id: Shortcode,
    req: SetResourceDescriptionsRequest,
  ): Task[ProjectOperationResponseADM] =
    knoraProjectService
      .findByShortcode(id)
      .someOrFail(NotFoundException(s"Project with shortcode ${id.value} not found."))
      .flatMap(setResourceDescriptions(_, req))

  private def setResourceDescriptions(project: KnoraProject, req: SetResourceDescriptionsRequest) =
    for {
      _ <- ZIO
             .fail(BadRequestException(s"Built-in project ${project.id} has no resource descriptions setting."))
             .when(project.id.isBuiltInProjectIri)
      _        <- knoraProjectService.setResourceDescriptionsEnabled(project, req.enabled)
      updated  <- projectService.findById(project.id).someOrFail(NotFoundException(s"Project ${project.id} not found."))
      external <- format.toExternal(ProjectOperationResponseADM(updated))
    } yield external

  def clearProjectRestrictedViewSettingsByShortcode(candidate: ProjectCandidate)(
    id: Shortcode,
  ): Task[ProjectRestrictedViewSettingsGetResponseADM] =
    auth.authorizeProjectAdminByShortcode(candidate, id).flatMap(grant => clearRestrictedViewSettings(grant.project))

  def clearProjectRestrictedViewSettingsById(candidate: ProjectCandidate)(
    id: ProjectIri,
  ): Task[ProjectRestrictedViewSettingsGetResponseADM] =
    auth.authorizeProjectAdminById(candidate, id).flatMap(grant => clearRestrictedViewSettings(grant.project))

  private def clearRestrictedViewSettings(project: KnoraProject) =
    knoraProjectService.clearProjectRestrictedView(project) *>
      format.toExternal(ProjectRestrictedViewSettingsGetResponseADM.from(None))
}

object ProjectRestService {
  val layer = ZLayer.derive[ProjectRestService]
}
