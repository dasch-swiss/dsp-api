/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.metadata

import com.github.tototoshi.csv.CSVFormat
import com.github.tototoshi.csv.TSVFormat
import sttp.model.MediaType
import zio.Clock
import zio.IO
import zio.ZIO
import zio.ZLayer
import zio.json.EncoderOps

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

import dsp.errors.BadRequestException
import dsp.errors.RequestRejectedException
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.api.v2.IriDto
import org.knora.webapi.slice.api.v2.metadata.ExportFormat
import org.knora.webapi.slice.api.v2.metadata.ExportFormat.*
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.ProjectCandidate
import org.knora.webapi.slice.infrastructure.CsvService
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.resources.service.MetadataService

final class MetadataRestService(
  auth: AuthorizationRestService,
  requestIris: RequestIris,
  metadataService: MetadataService,
  csvService: CsvService,
) {

  private val formatForFilename: Instant => String =
    _.atZone(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmssX"))

  def getResourcesMetadata(
    candidate: ProjectCandidate,
  )(
    shortcode: Shortcode,
    format: ExportFormat,
    classIris: List[IriDto],
  ): IO[RequestRejectedException, (MediaType, String, String)] = for {
    grant <- auth.authorizeProjectAdminByShortcode(candidate, shortcode)
    iris  <- ZIO
              .foreach(classIris)(it => ZIO.fromEither(requestIris.classRef(it.value)))
              .mapError(BadRequestException.apply)
    data   <- metadataService.getResourcesMetadata(grant.project, iris).orDie
    result <- format match {
                case JSON => ZIO.succeed(data.toJson)
                case CSV  => ZIO.scoped(csvService.writeToString(data).orDie)
                case TSV  =>
                  given CSVFormat = new TSVFormat {}
                  ZIO.scoped(csvService.writeToString(data).orDie)
              }
    now <- Clock.instant.map(formatForFilename)
  } yield (
    format.mediaType,
    s"attachment; filename=project_${shortcode.value}_metadata_resources_${now}.${format.ext}",
    result,
  )
}

object MetadataRestService {
  private[metadata] val layer = ZLayer.derive[MetadataRestService]
}
