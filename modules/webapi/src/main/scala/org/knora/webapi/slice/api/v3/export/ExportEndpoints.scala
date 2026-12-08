/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3.`export`

import sttp.capabilities.zio.ZioStreams
import sttp.model.MediaType
import sttp.model.MediaTypes
import sttp.model.StatusCode
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.zio.jsonBody
import zio.ZLayer

import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.api.v3.ApiV3
import org.knora.webapi.slice.api.v3.EndpointHelper
import org.knora.webapi.slice.api.v3.V3BaseEndpoint
import org.knora.webapi.slice.api.v3.V3ErrorCode.*
import org.knora.webapi.slice.common.api.Policy

final case class ExportEndpoints(baseEndpoints: V3BaseEndpoint) extends EndpointHelper {

  val postExportResources = baseEndpoints
    .objectAccessPolicy(
      oneOf(
        notFoundVariant(project_not_found),
        notFoundVariant(ontology_not_found),
        notFoundVariant(resourceClass_not_found),
        badRequestVariant,
      ),
      "ExportService, per resource",
    )
    .post
    .in(ApiV3.basePath / "export" / "resources")
    .description(
      s"Export resources to CSV format. Exports the whole `resourceClass`, or only the resources in `resourceIris` " +
        s"(at most ${ExportRequest.MaxResourceIris}, all of `resourceClass` and readable by the caller, else 400). " +
        s"Publicly accessible. ${Policy.objectReadRequirement}",
    )
    .in(
      jsonBody[ExportRequest].example(
        ExportRequest(
          resourceClass = "classLink",
          selectedProperties = List(
            "http://www.knora.org/ontology/knora-base#hasStillImageFileValue",
          ),
        ),
      ),
    )
    .out(statusCode(StatusCode.Ok))
    .out(header[String]("Content-Disposition"))
    .out(streamBinaryBody(ZioStreams)(ExportEndpoints.Csv()))

  val postExportResourcesOai = baseEndpoints
    .systemAdminPolicy(
      oneOf(
        notFoundVariant(project_not_found),
      ),
    )
    .post
    .in(ApiV3.basePath / "export" / "resources" / "oai")
    .description(s"Export the resources of a project for OAI. ${Policy.SystemAdmin.requirement}")
    .in(jsonBody[ExportRequestOai].example(ExportRequestOai(shortcode = Shortcode.unsafeFrom("0803"))))
    .out(stringBody)
}

object ExportEndpoints {
  private[`export`] val layer = ZLayer.derive[ExportEndpoints]

  private[`export`] case class Csv() extends CodecFormat {
    override val mediaType: MediaType = new MediaTypes {}.TextCsv
  }
}
