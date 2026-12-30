/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin.service

import zio.*

import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.api.admin.service.MaintenanceRestService.backfillValueHasXmlAction
import org.knora.webapi.slice.api.admin.service.MaintenanceRestService.removeLinksToErasedResourcesAction
import org.knora.webapi.slice.resources.service.LinksToErasedResourcesService
import org.knora.webapi.slice.resources.service.ValueHasXmlBackfillService

final case class MaintenanceCheck(action: String, needed: List[Shortcode], failed: List[Shortcode])

final class PendingMaintenanceService(
  projectService: KnoraProjectService,
  linksToErasedResources: LinksToErasedResourcesService,
  valueHasXmlBackfill: ValueHasXmlBackfillService,
) {

  private val checks: List[(String, KnoraProject => Task[Boolean])] = List(
    removeLinksToErasedResourcesAction -> linksToErasedResources.isNeeded,
    backfillValueHasXmlAction          -> valueHasXmlBackfill.isNeeded,
  )

  val checkedActions: List[String] = checks.map(_._1)

  def checkAll: Task[List[MaintenanceCheck]] =
    projectService.findAll().map(_.toList.sortBy(_.shortcode.value)).flatMap { projects =>
      ZIO.foreach(checks) { (action, isNeeded) =>
        ZIO
          .foreach(projects)(project => check(action, isNeeded, project).map(project.shortcode -> _))
          .map { results =>
            MaintenanceCheck(
              action,
              needed = results.collect { case (shortcode, Some(true)) => shortcode },
              failed = results.collect { case (shortcode, None) => shortcode },
            )
          }
      }
    }

  def logAll: UIO[Unit] =
    checkAll.foldCauseZIO(
      cause => ZIO.logError(s"maintenance checks failed: error=${cause.squash.getClass.getName}"),
      ZIO.foreachDiscard(_) { check =>
        if (check.needed.nonEmpty)
          ZIO.logWarning(
            s"maintenance pending: action=${check.action} projects=${check.needed.map(_.value).mkString(",")}",
          )
        else if (check.failed.isEmpty) ZIO.logInfo(s"maintenance not needed: action=${check.action}")
        else ZIO.unit
      },
    )

  private def check(action: String, isNeeded: KnoraProject => Task[Boolean], project: KnoraProject) =
    isNeeded(project).foldCauseZIO(
      cause =>
        ZIO
          .logError(
            s"maintenance check failed: action=$action project=${project.shortcode.value} " +
              s"error=${cause.squash.getClass.getName}",
          )
          .as(None),
      ZIO.some(_),
    )
}

object PendingMaintenanceService {
  val layer = ZLayer.derive[PendingMaintenanceService]
}
