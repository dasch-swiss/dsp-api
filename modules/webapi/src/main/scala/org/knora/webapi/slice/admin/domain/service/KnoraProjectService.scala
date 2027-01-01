/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.service

import zio.Chunk
import zio.IO
import zio.NonEmptyChunk
import zio.Task
import zio.ZIO
import zio.ZLayer

import dsp.errors.BadRequestException
import dsp.errors.DuplicateValueException
import org.knora.webapi.slice.admin.domain.model.Authorship
import org.knora.webapi.slice.admin.domain.model.CopyrightHolder
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Description
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortname
import org.knora.webapi.slice.admin.domain.model.LicenseIri
import org.knora.webapi.slice.admin.domain.model.RestrictedView
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.api.admin.model.ProjectsEndpointsRequestsAndResponses.ProjectCreateRequest
import org.knora.webapi.slice.api.admin.model.ProjectsEndpointsRequestsAndResponses.ProjectUpdateRequest
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo

final case class KnoraProjectService(
  private val projectRepo: KnoraProjectRepo,
  private val licenseRepo: LicenseRepo,
  private val ontologyRepo: OntologyRepo,
) {
  def findById(id: ProjectIri): Task[Option[KnoraProject]]                          = projectRepo.findById(id)
  def existsById(id: ProjectIri): Task[Boolean]                                     = projectRepo.existsById(id)
  def enableLicense(license: LicenseIri, project: KnoraProject): Task[KnoraProject] =
    withProjectFromDb(project.id) { project =>
      projectRepo.save(project.copy(enabledLicenses = project.enabledLicenses.incl(license)))
    }
  def disableLicense(license: LicenseIri, project: KnoraProject): Task[KnoraProject] =
    withProjectFromDb(project.id) { project =>
      projectRepo.save(project.copy(enabledLicenses = project.enabledLicenses.excl(license)))
    }
  def findByShortcode(code: Shortcode): Task[Option[KnoraProject]]                                    = projectRepo.findByShortcode(code)
  def findByShortname(code: Shortname): Task[Option[KnoraProject]]                                    = projectRepo.findByShortname(code)
  def findAll(): Task[Chunk[KnoraProject]]                                                            = projectRepo.findAll()
  def setProjectRestrictedView(project: KnoraProject, settings: RestrictedView): Task[RestrictedView] =
    withProjectFromDb(project.id) { project =>
      val newSettings = settings match {
        case RestrictedView.Watermark(false) => RestrictedView.default
        case s                               => s
      }
      projectRepo.save(project.copy(restrictedView = Some(newSettings))).as(newSettings)
    }

  /** Removes the project-level restricted view setting, so the project follows the platform default again. */
  def clearProjectRestrictedView(project: KnoraProject): Task[Unit] =
    withProjectFromDb(project.id)(p => projectRepo.save(p.copy(restrictedView = None)).unit)

  def setResourceDescriptionsEnabled(project: KnoraProject, enabled: Boolean): Task[KnoraProject] =
    withProjectFromDb(project.id)(p => projectRepo.save(p.copy(resourceDescriptionsEnabled = enabled)))

  def createProject(req: ProjectCreateRequest): Task[KnoraProject] = AdminEntityLock.Projects.run(for {
    _            <- ensureShortcodeIsNotBlocked(req.shortcode)
    _            <- ZIO.foreachDiscard(req.id)(ensureIriIsUnique)
    _            <- ensureShortcodeIsUnique(req.shortcode)
    _            <- ensureShortnameIsUnique(req.shortname)
    descriptions <- toNonEmptyChunk(req.description)
    licenses     <- req.enabledLicenses match {
                  case Some(iris) =>
                    licenseRepo.findByIds(iris.toSeq).map(_.map(_.id)).flatMap { found =>
                      val notFound = iris.diff(found.toSet)
                      if (notFound.isEmpty) ZIO.succeed(found)
                      else ZIO.fail(BadRequestException("Licenses not found: " + notFound.mkString(", ")))
                    }
                  case None => licenseRepo.findRecommendedLicenses().map(_.map(_.id))
                }
    copyrightHolders = req.allowedCopyrightHolders.getOrElse(Set.empty) ++ CopyrightHolder.default
    project          = KnoraProject(
                req.id.getOrElse(ProjectIri.makeNew),
                req.shortname,
                req.shortcode,
                req.longname,
                descriptions,
                req.keywords,
                req.logo,
                req.selfjoin,
                None,
                copyrightHolders,
                licenses.toSet,
                resourceDescriptionsEnabled = true,
              )
    project <- projectRepo.save(project)
  } yield project)

  private def withProjectFromDb[A](id: ProjectIri)(task: KnoraProject => Task[A]): Task[A] =
    projectRepo
      .findById(id)
      .someOrFail(new IllegalArgumentException(s"Project with id: $id not found"))
      .flatMap(task)

  private def toNonEmptyChunk(descriptions: List[Description]) =
    ZIO
      .fail(new IllegalArgumentException("Descriptions may not be empty"))
      .when(descriptions.isEmpty)
      .as(NonEmptyChunk.fromIterable(descriptions.head, descriptions.tail))

  private def ensureIriIsUnique(id: ProjectIri) =
    ZIO
      .fail(BadRequestException(s"IRI: '${id.value}' already exists, try another one."))
      .whenZIO(projectRepo.existsById(id))

  def ensureShortcodeIsNotBlocked(shortcode: Shortcode): IO[BadRequestException, Unit] =
    ZIO
      .fail(BadRequestException(s"The shortcode '${shortcode.value}' is blocked and cannot be used for a project"))
      .when(shortcode.isBlocked)
      .unit

  private def ensureShortcodeIsUnique(shortcode: Shortcode) =
    projectRepo
      .existsByShortcode(shortcode)
      .negate
      .filterOrFail(identity)(
        DuplicateValueException(s"Project with the shortcode: '${shortcode.value}' already exists"),
      )

  private def ensureShortnameIsUnique(shortname: Shortname) =
    projectRepo
      .existsByShortname(shortname)
      .negate
      .filterOrFail(identity)(
        DuplicateValueException(s"Project with the shortname: '${shortname.value}' already exists"),
      )

  def erase(project: KnoraProject): Task[Unit] = projectRepo.delete(project)

  def updateProject(project: KnoraProject, updateReq: ProjectUpdateRequest): Task[KnoraProject] =
    withProjectFromDb(project.id) { project =>
      for {
        desc <- updateReq.description match {
                  case Some(value) => toNonEmptyChunk(value).map(Some(_))
                  case None        => ZIO.none
                }
        updated <- projectRepo.save(
                     project.copy(
                       longname = updateReq.longname.orElse(project.longname),
                       description = desc.getOrElse(project.description),
                       keywords = updateReq.keywords.getOrElse(project.keywords),
                       logo = updateReq.logo.orElse(project.logo),
                       selfjoin = updateReq.selfjoin.getOrElse(project.selfjoin),
                     ),
                   )
      } yield updated
    }

  def getNamedGraphsForProject(project: KnoraProject): Task[List[InternalIri]] =
    getOntologyGraphsForProject(project).map(_ :+ getDataGraphForProject(project))

  def getDataGraphForProject(project: KnoraProject): InternalIri =
    ProjectService.projectDataNamedGraphV2(project)

  def getOntologyGraphsForProject(project: KnoraProject): Task[List[InternalIri]] =
    ontologyRepo.findByProject(project.id).map(_.map(_.ontologyMetadata.ontologyIri.toInternalIri))

  def addCopyrightHolders(project: ProjectIri, addThese: Set[CopyrightHolder]): Task[KnoraProject] =
    withProjectFromDb(project) { project =>
      if (addThese.isEmpty) ZIO.succeed(project)
      else {
        val newAuthors = project.allowedCopyrightHolders ++ addThese
        projectRepo.save(project.copy(allowedCopyrightHolders = newAuthors))
      }
    }

  def replaceCopyrightHolder(
    projectIri: ProjectIri,
    oldValue: CopyrightHolder,
    newValue: CopyrightHolder,
  ): Task[KnoraProject] =
    withProjectFromDb(projectIri) { project =>
      if (!project.allowedCopyrightHolders.contains(oldValue)) ZIO.succeed(project)
      else {
        val newAuthors = project.allowedCopyrightHolders - oldValue + newValue
        projectRepo.save(project.copy(allowedCopyrightHolders = newAuthors))
      }
    }

  /**
   * Removes all copyright holders from the project.
   * This is not a use case for normal users and currently only used in tests
   * @param iri the project iri
   */
  def removeAllCopyrightHolder(iri: ProjectIri): Task[KnoraProject] =
    withProjectFromDb(iri) { project =>
      projectRepo.save(project.copy(allowedCopyrightHolders = Set.empty))
    }

  /**
   * Sets the resource-side (data) legal info of a project. Each value replaces the current one;
   * passing `None`/`List.empty` clears it.
   */
  def setResourceSideLegalInfo(
    projectIri: ProjectIri,
    dataLicense: Option[LicenseIri],
    dataCopyrightHolder: Option[CopyrightHolder],
    defaultDataAuthorship: List[Authorship],
  ): Task[KnoraProject] =
    withProjectFromDb(projectIri) { project =>
      projectRepo.save(
        project.copy(
          dataLicense = dataLicense,
          dataCopyrightHolder = dataCopyrightHolder,
          defaultDataAuthorship = defaultDataAuthorship,
        ),
      )
    }
}

object KnoraProjectService {
  val layer = ZLayer.derive[KnoraProjectService]

}
