/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3.`export`

import sttp.capabilities.zio.ZioStreams
import zio.*

import scala.language.strictEquality

import org.knora.webapi.ApiV2Complex
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.api.v3.*
import org.knora.webapi.slice.api.v3.NotFound
import org.knora.webapi.slice.api.v3.`export`.ExportRestService.NoShortcode
import org.knora.webapi.slice.api.v3.export_.ExportService
import org.knora.webapi.slice.api.v3.export_.ExportService.SelectedProperty
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.OntologyOwner
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo

final class ExportRestService(
  converter: DefinitionIriConverter,
  exportService: ExportService,
  projectService: KnoraProjectService,
  ontologyRepo: OntologyRepo,
  iris: RequestIris,
) {
  def exportResources(
    user: User,
  )(
    request: ExportRequest,
  ): IO[V3ErrorInfo, (String, ZioStreams.BinaryStream)] =
    for {
      classAndShortcode    <- readProjectClass(request.resourceClass)
      (classIri, shortcode) = classAndShortcode
      properties           <- ZIO.foreach(request.selectedProperties)(readProperty)
      resourceIris         <- ZIO.foreach(request.resourceIris)(parseResourceIris)

      project <-
        projectService.findByShortcode(shortcode).orDie.someOrFail(NotFound.resourceClass(request.resourceClass))
      _ <- ontologyRepo
             .findById(classIri.ontologyIri)
             .orDie
             .someOrFail(NotFound.ontology(request.resourceClass.takeWhile(_ != '#')))

      now    <- Clock.instant
      stream <- exportService
                  .exportResources(
                    project,
                    classIri,
                    properties,
                    user,
                    request.language,
                    request.includeIris,
                    request.includeArkUrls,
                    resourceIris,
                  )
                  .refineOrDie { case e: ExportService.ResourcesNotInClass => notInClass(classIri, e.iris) }
      contentDisposition =
        s"""attachment; filename="project_${shortcode.value}_resources_${classIri.name}_${now}.csv""""
    } yield (contentDisposition, stream)

  private def readProjectClass(iri: String): IO[BadRequest, (ClassIri, Shortcode)] =
    ZIO
      .fromEither(iris.classRef(iri).flatMap {
        case classIri: ClassIri =>
          classIri.ontologyIri.owner match {
            case OntologyOwner.Project(shortcode) => Right((classIri, shortcode))
            case OntologyOwner.BuiltIn            => Left(NoShortcode)
          }
        case _: ExternalIri => Left(NoShortcode)
      })
      .mapError(BadRequest(_))

  private def readProperty(iri: String): IO[BadRequest, SelectedProperty] =
    ZIO
      .fromEither(iris.propertyWithSchema(iri))
      .mapBoth(BadRequest(_), (propertyIri, _) => SelectedProperty(iri, propertyIri))

  private def notInClass(classIri: ClassIri, resourceIris: Set[ResourceIri]): BadRequest =
    BadRequest(
      s"These resources are not resources of class ${converter.write(classIri, ApiV2Complex)}: " +
        resourceIris.map(_.value).toList.sorted.mkString(", "),
    )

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
  private val NoShortcode = "No project shortcode in IRI"

  private[`export`] val layer = ZLayer.derive[ExportRestService]
}
