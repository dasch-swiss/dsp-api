/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3.`export`

import sttp.capabilities.zio.ZioStreams
import zio.*

import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.api.v3.*
import org.knora.webapi.slice.api.v3.NotFound
import org.knora.webapi.slice.api.v3.export_.ExportService
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.ontology.smartiri.SmartIriOntologyRepo

final class ExportRestService(
  iriConverter: IriConverter,
  exportService: ExportService,
  projectService: KnoraProjectService,
  ontologyService: SmartIriOntologyRepo,
) {
  def exportResources(
    user: User,
  )(
    request: ExportRequest,
  ): IO[V3ErrorInfo, (String, ZioStreams.BinaryStream)] =
    for {
      resourceClassIri <- iriConverter.asResourceClassIri(request.resourceClass).mapError(BadRequest(_))
      shortcode        <- ZIO.fromEither(resourceClassIri.smartIri.getProjectShortcode).mapError(BadRequest(_))
      properties       <- ZIO.foreach(request.selectedProperties)(iriConverter.asPropertyIri).mapError(BadRequest(_))
      resourceIris     <- ZIO.foreach(request.resourceIris)(parseResourceIris)

      project <-
        projectService.findByShortcode(shortcode).orDie.someOrFail(NotFound.resourceClass(resourceClassIri.toString))
      ontologyIri = resourceClassIri.ontologyIri
      _          <- ontologyService.findById(ontologyIri.smartIri).orDie.someOrFail(NotFound.ontology(ontologyIri.toString))

      now    <- Clock.instant
      stream <- exportService
                  .exportResources(
                    project,
                    resourceClassIri,
                    properties,
                    user,
                    request.language,
                    request.includeIris,
                    request.includeArkUrls,
                    resourceIris,
                  )
                  .refineOrDie { case e: ExportService.ResourcesNotInClass => BadRequest(e.getMessage) }
      contentDisposition =
        s"""attachment; filename="project_${shortcode.value}_resources_${resourceClassIri.name}_${now}.csv""""
    } yield (contentDisposition, stream)

  private def parseResourceIris(iris: List[String]): IO[BadRequest, Set[ResourceIri]] =
    if iris.size > ExportRequest.MaxResourceIris then
      ZIO.fail(
        BadRequest(
          s"At most ${ExportRequest.MaxResourceIris} resourceIris can be exported at once, got ${iris.size}. " +
            "Export the whole class instead.",
        ),
      )
    else ZIO.foreach(iris)(iri => ZIO.fromEither(ResourceIri.from(iri)).mapError(BadRequest(_))).map(_.toSet)

  def exportResourcesOai(
    user: User,
  )(
    request: ExportRequestOai,
  ): IO[V3ErrorInfo, String] =
    (for {
      project <- projectService
                   .findByShortcode(request.shortcode)
                   .orDie
                   .someOrFail(NotFound.byShortcode(request.shortcode.value))
      out <- exportService.exportResourcesOai(project, user).orDie
    } yield out)
}

object ExportRestService {
  private[`export`] val layer = ZLayer.derive[ExportRestService]
}
