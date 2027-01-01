/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin.service

import zio.IO
import zio.Task
import zio.ZIO
import zio.ZLayer
import zio.json.JsonDecoder
import zio.json.ast.Json

import dsp.errors.BadRequestException
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.maintenance.MaintenanceService
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.LiftDescriptionPropertyRequest
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.LiftDescriptionPropertyResponse
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.LiftModeDto
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.PendingMaintenanceActionDto
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.PendingMaintenanceResponse
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.PlainTextValuesDto
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.RelaxedCardinalityDto
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.ReplaceUserIriRequest
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.ProjectsWithBakfilesReport
import org.knora.webapi.slice.api.admin.service.MaintenanceRestService.backfillValueHasXmlAction
import org.knora.webapi.slice.api.admin.service.MaintenanceRestService.checkStandoffLinkRefCountsAction
import org.knora.webapi.slice.api.admin.service.MaintenanceRestService.fixTopLeftAction
import org.knora.webapi.slice.api.admin.service.MaintenanceRestService.removeLinksToErasedResourcesAction
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.ontology.domain.model.LiftMode
import org.knora.webapi.slice.ontology.domain.model.LiftReport
import org.knora.webapi.slice.ontology.domain.service.LiftDescriptionPropertyService
import org.knora.webapi.slice.resources.service.LinksToErasedResourcesService
import org.knora.webapi.slice.resources.service.StandoffLinkRefCountService
import org.knora.webapi.slice.resources.service.ValueHasXmlBackfillService
import org.knora.webapi.store.triplestore.api.RequestWrites

final case class MaintenanceRestService(
  private val maintenanceService: MaintenanceService,
  private val projectService: KnoraProjectService,
  private val valueHasXmlBackfillService: ValueHasXmlBackfillService,
  private val standoffLinkRefCountService: StandoffLinkRefCountService,
  private val linksToErasedResourcesService: LinksToErasedResourcesService,
  private val authorizationRestService: AuthorizationRestService,
  private val iriConverter: IriConverter,
  private val liftDescriptionPropertyService: LiftDescriptionPropertyService,
  private val pendingMaintenanceService: PendingMaintenanceService,
) {

  def pendingMaintenance: Task[PendingMaintenanceResponse] =
    pendingMaintenanceService.checkAll.map { checks =>
      def collect(projects: MaintenanceCheck => List[Shortcode]) =
        checks.collect {
          case check if projects(check).nonEmpty =>
            PendingMaintenanceActionDto(check.action, projects(check).map(_.value))
        }
      PendingMaintenanceResponse(collect(_.needed), collect(_.failed))
    }

  def executeMaintenanceAction(user: User)(action: String, jsonMaybe: Option[Json]): Task[Unit] =
    action match {
      case `fixTopLeftAction`                   => executeTopLeftAction(jsonMaybe)
      case `backfillValueHasXmlAction`          => backfillValueHasXml
      case `checkStandoffLinkRefCountsAction`   => checkStandoffLinkRefCounts(user)
      case `removeLinksToErasedResourcesAction` => removeLinksToErasedResources(user)
      case _                                    => ZIO.fail(BadRequestException(s"Unknown action $action"))
    }

  private def getParamsAs[A](paramsMaybe: Option[Json], actionName: String)(implicit
    a: JsonDecoder[A],
  ): IO[BadRequestException, A] = {
    val missingArgsMsg                 = s"Missing arguments for $actionName"
    def invalidArgsMsg(reason: String) = s"Invalid arguments for $actionName: $reason"
    for {
      json   <- ZIO.fromOption(paramsMaybe).orElseFail(BadRequestException(missingArgsMsg))
      parsed  = JsonDecoder[A].fromJsonAST(json)
      result <- ZIO.fromEither(parsed).mapError(e => BadRequestException(invalidArgsMsg(e)))
    } yield result
  }

  private def executeTopLeftAction(topLeftParams: Option[Json]): IO[BadRequestException, Unit] =
    for {
      report <- getParamsAs[ProjectsWithBakfilesReport](topLeftParams, fixTopLeftAction)
      _      <- RequestWrites.forkDetached(maintenanceService.fixTopLeftDimensions(report).logError.ignore)
    } yield ()

  def replaceUserIri(user: User)(req: ReplaceUserIriRequest): Task[Unit] =
    for {
      _ <- ZIO.when(req.oldIri.isBuiltInUser || req.newIri.isBuiltInUser)(
             ZIO.fail(BadRequestException("Cannot replace built-in user IRIs.")),
           )
      _ <- ZIO.when(req.oldIri == req.newIri)(
             ZIO.fail(BadRequestException("oldIri and newIri must be different.")),
           )
      _ <- ZIO.when(req.oldIri == user.userIri)(
             ZIO.fail(BadRequestException("A user cannot replace their own IRI.")),
           )
      _ <- maintenanceService.replaceUserIri(req.oldIri, req.newIri, user)
    } yield ()

  def replaceUserIriInProject(user: User)(input: (Shortcode, ReplaceUserIriRequest)): Task[Unit] =
    val (shortcode, req) = input
    for {
      _ <- ZIO.when(req.oldIri == req.newIri)(
             ZIO.fail(BadRequestException("oldIri and newIri must be different.")),
           )
      // No isBuiltInUser guard is applied here: a built-in oldIri is intentionally accepted, since
      // re-attributing references stamped under SystemUser/AnonymousUser to a real project member is a
      // valid use case. A built-in newIri is rejected downstream by the membership check.
      _ <- maintenanceService.replaceUserIriInProject(shortcode, req.oldIri, req.newIri, user)
    } yield ()

  def liftDescriptionProperty(
    user: User,
  )(input: (Shortcode, LiftDescriptionPropertyRequest)): Task[LiftDescriptionPropertyResponse] = {
    val (shortcode, req) = input
    for {
      grant       <- authorizationRestService.authorizeSystemAdminForProjectByShortcode(user, shortcode)
      propertyIri <- iriConverter
                       .asPropertyIriApiV2Complex(req.propertyIri.value)
                       .mapError(BadRequestException(_))
      mode = req.mode match {
               case LiftModeDto.Fold     => LiftMode.Fold
               case LiftModeDto.Reparent => LiftMode.Reparent
             }
      report <- liftDescriptionPropertyService.lift(
                  grant,
                  propertyIri,
                  mode,
                  req.lastModificationDate,
                  req.dryRun.getOrElse(false),
                )
    } yield toResponse(report)
  }

  private def toResponse(report: LiftReport): LiftDescriptionPropertyResponse =
    LiftDescriptionPropertyResponse(
      report.mode match {
        case LiftMode.Fold     => LiftModeDto.Fold
        case LiftMode.Reparent => LiftModeDto.Reparent
      },
      report.valuesToMove,
      PlainTextValuesDto(
        report.plainTextToConvert.current,
        report.plainTextToConvert.earlierVersions,
        report.plainTextToConvert.deleted,
      ),
      report.relaxedCardinalities
        .map(c => RelaxedCardinalityDto(c.classIri.toComplexSchema.toString, c.cardinality, c.guiOrder))
        .toList,
      report.warnings.toList,
      report.refusals.toList,
      report.converted,
      report.moved,
      report.ontologyChanged,
    )

  private def backfillValueHasXml: Task[Unit] =
    projectService.findAll().flatMap(valueHasXmlBackfillService.start)

  private def checkStandoffLinkRefCounts(user: User): Task[Unit] =
    for {
      _        <- ZIO.logInfo(s"standoff link reference count check requested: user=${user.userIri.value}")
      projects <- projectService.findAll()
      _        <- standoffLinkRefCountService.startCheck(projects)
    } yield ()

  private def removeLinksToErasedResources(user: User): Task[Unit] =
    for {
      _        <- ZIO.logInfo(s"removal of links to erased resources requested: user=${user.userIri.value}")
      projects <- projectService.findAll()
      _        <- linksToErasedResourcesService.start(projects)
    } yield ()
}

object MaintenanceRestService {
  val layer = ZLayer.derive[MaintenanceRestService]

  val fixTopLeftAction                   = "fix-top-left"
  val backfillValueHasXmlAction          = "backfill-value-has-xml"
  val checkStandoffLinkRefCountsAction   = "check-standoff-link-ref-counts"
  val removeLinksToErasedResourcesAction = "remove-links-to-erased-resources"

  val allActions: List[String] = List(
    fixTopLeftAction,
    backfillValueHasXmlAction,
    checkStandoffLinkRefCountsAction,
    removeLinksToErasedResourcesAction,
  )
}
