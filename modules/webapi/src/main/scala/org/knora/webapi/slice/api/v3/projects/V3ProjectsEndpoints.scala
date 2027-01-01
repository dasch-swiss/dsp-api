/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3.projects

import sttp.capabilities.zio.ZioStreams
import sttp.model.*
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.zio.jsonBody
import sttp.tapir.ztapir.header
import zio.*
import zio.json.*

import java.time.Instant

import org.knora.webapi.slice.`export`.domain.CurrentDataTask
import org.knora.webapi.slice.`export`.domain.DataTaskId
import org.knora.webapi.slice.`export`.domain.DataTaskStatus
import org.knora.webapi.slice.`export`.domain.ProjectDataImportService
import org.knora.webapi.slice.`export`.domain.TaskCreator
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.api.PageAndSize
import org.knora.webapi.slice.api.PagedResponse
import org.knora.webapi.slice.api.admin.Codecs.TapirCodec
import org.knora.webapi.slice.api.v3.*
import org.knora.webapi.slice.common.api.ClosesOnUnreadBody
import org.knora.webapi.slice.common.api.ClosesOnUnreadBodyRoute
import org.knora.webapi.slice.common.api.Policy

final case class DataTaskStatusResponse(
  id: DataTaskId,
  projectIri: ProjectIri,
  status: DataTaskStatus,
  createdBy: TaskCreator,
  createdAt: Instant,
  errorMessage: Option[String] = None,
  // The project user imported data is attributed to. Set for data-graph imports; absent for exports/migration imports.
  onBehalfOf: Option[UserIri] = None,
  includesAdmin: Option[Boolean] = None,
  includesAssets: Option[Boolean] = None,
  sizeInBytes: Option[Long] = None,
)
final case class UnreferencedAssetResponse(
  assetId: String,
  internalFilename: String,
  originalFilename: String,
  referencedOnlyByDeletedResources: Boolean,
)
object UnreferencedAssetResponse {
  given JsonCodec[UnreferencedAssetResponse] = DeriveJsonCodec.gen[UnreferencedAssetResponse]

  val example: UnreferencedAssetResponse =
    UnreferencedAssetResponse("4sAf4AmPeeg-ZjDn3Tot1Zt", "4sAf4AmPeeg-ZjDn3Tot1Zt.jp2", "scan.tif", false)
}

object DataTaskStatusResponse {
  given JsonCodec[DataTaskStatusResponse] = DeriveJsonCodec.gen[DataTaskStatusResponse]

  def from(state: CurrentDataTask): DataTaskStatusResponse =
    DataTaskStatusResponse(
      state.id,
      state.projectIri,
      state.status,
      state.createdBy,
      state.createdAt,
      state.errorMessage,
      state.onBehalfOf,
      state.includesAdmin,
      state.includesAssets,
      state.sizeInBytes,
    )
}

class V3ProjectsEndpoints(base: V3BaseEndpoint) extends EndpointHelper { self =>

  private val basePath        = ApiV3.V3ProjectsProjectIri
  private val exportsBase     = basePath / "exports"
  private val importsBase     = basePath / "imports"
  private val dataImportsBase = basePath / "data-imports"

  private val ImportSlotNote =
    "Only one import (bulk import or migration import) runs at a time on this server. " +
      "While one runs, a new import of either kind gets 409 `import_running`, also where it would otherwise get `import_exists`. "

  private val shortcodePathVar = path[Shortcode](using TapirCodec.shortcode)
    .name("shortcode")
    .description("The shortcode of a project. Must be a 4 digit hexadecimal String.")
    .example(Shortcode.unsafeFrom("0001"))

  private val exportIdPathVar = path[DataTaskId]("exportId")
  private val importIdPathVar = path[DataTaskId]("importId")

  /** The streamed knora-api JSON-LD payload of a data-graph import. */
  private case object JsonLdCodecFormat extends CodecFormat {
    override val mediaType: MediaType = MediaType("application", "ld+json")
  }

  val getExports = self.base
    .systemAdminOrExportServicePolicy()
    .get
    .in(ApiV3.basePath / "projects" / "exports")
    .out(statusCode(StatusCode.Ok))
    .out(jsonBody[List[DataTaskStatusResponse]])
    .description(
      "Lists the exports of all projects on this server, newest first, in every state. " +
        "A trusted export service gets only the exports it created." +
        s" ${Policy.SystemAdminOrExportService.requirement}",
    )

  // trigger an export
  val postProjectIriExports = self.base
    .systemAdminOrExportServicePolicy(
      oneOf(
        notFoundVariant(V3ErrorCode.project_not_found),
        conflictVariant(V3ErrorCode.export_exists),
      ),
    )
    .post
    .in(exportsBase)
    .in(
      query[Boolean]("skipAssets")
        .default(false)
        .description("When true, binary assets are not included in the export."),
    )
    .in(
      query[Boolean]("includeAdmin")
        .default(false)
        .description(
          "When true, the export also holds the admin data (project record, groups, and users with email address and " +
            "password hash) and the permission data, which an import needs. " +
            "Only a system administrator may set it; a trusted export service gets 403 Forbidden.",
        ),
    )
    .out(statusCode(StatusCode.Accepted))
    .out(jsonBody[DataTaskStatusResponse])
    .description(
      "Initiates an export of the project. " +
        "The export will be performed asynchronously, and the response will contain an export ID that can be used to check the status of the export. " +
        "Only one export is generated at a time on this server: while one is in progress, a trigger gets 409 `export_exists`. " +
        "Exports of different projects or with different options coexist. Once completed, an export replaces the earlier ones of the same project, " +
        "options and owner (all users together, or one trusted service). " +
        "Completed exports beyond the server's disk budget are deleted automatically, oldest first. " +
        "By default the export holds the project's data, ontologies and assets, but no admin and permission data. " +
        "A trusted export service that sets `includeAdmin=true` gets 403 Forbidden and no export is created." +
        s" ${Policy.SystemAdminOrExportService.requirement}",
    )

  // get the status of an export
  val getProjectIriExportsExportId = self.base
    .systemAdminOrExportServicePolicy(oneOf(notFoundVariant(V3ErrorCode.export_not_found)))
    .get
    .in(exportsBase / exportIdPathVar)
    .out(statusCode(StatusCode.Ok))
    .out(jsonBody[DataTaskStatusResponse])
    .description(
      "Checks the status of an export. " +
        "The response will indicate whether the export is still in progress, has completed successfully, or has failed. " +
        "The `projectIri` in the path is not validated: the export is resolved by its id alone and need not belong to a project that still exists." +
        s" ${Policy.SystemAdminOrExportService.requirement}",
    )

  // delete an export
  val deleteProjectIriExportsExportId = self.base
    .systemAdminOrExportServicePolicy(
      oneOf(
        notFoundVariant(V3ErrorCode.export_not_found),
        conflictVariant(V3ErrorCode.export_in_progress),
      ),
    )
    .delete
    .in(exportsBase / exportIdPathVar)
    .out(statusCode(StatusCode.NoContent))
    .description(
      "Deletes an export irrevocably. " +
        "Only exports in state failed or completed can be deleted. " +
        "A running download does not prevent the deletion and still runs to its end. " +
        "The `projectIri` in the path is not validated: the export is resolved by its id alone and need not belong to a project that still exists." +
        s" ${Policy.SystemAdminOrExportService.requirement}",
    )

  // download an export
  val getProjectIriExportsExportIdDownload = self.base
    .systemAdminOrExportServicePolicy(
      oneOf(
        notFoundVariant(V3ErrorCode.export_not_found),
        conflictVariant(V3ErrorCode.export_in_progress, V3ErrorCode.export_failed),
      ),
    )
    .get
    .in(exportsBase / exportIdPathVar / "download")
    .out(statusCode(StatusCode.Ok))
    .out(header[String]("Content-Disposition"))
    .out(streamBinaryBody(ZioStreams)(CodecFormat.Zip()))
    .description(
      "Download an export. " +
        "An export can only be downloaded when it has completed successfully. " +
        "If it is still in progress or has failed, the response will be 409 Conflict. " +
        "The `projectIri` in the path is not validated: the export is resolved by its id alone and need not belong to a project that still exists." +
        s" ${Policy.SystemAdminOrExportService.requirement}",
    )

  // import an export
  val postProjectIriImports = self.base
    .systemAdminPolicy(
      oneOf(
        conflictVariant(V3ErrorCode.import_exists, V3ErrorCode.import_running),
      ),
    )
    .post
    .in(importsBase)
    .in(streamBinaryBody(ZioStreams)(CodecFormat.Zip()).description("The export zip file to import"))
    .out(statusCode(StatusCode.Accepted))
    .out(jsonBody[DataTaskStatusResponse])
    .attribute(ClosesOnUnreadBody.key, ClosesOnUnreadBodyRoute)
    .description(
      "Initiates an import of a project from an export zip file. " +
        "The import will be performed asynchronously, and the response will indicate that the import has been accepted. " +
        "An import can only be triggered when no other import exists. " +
        ImportSlotNote +
        s" ${Policy.SystemAdmin.requirement}",
    )

  // get the status of an import
  val getProjectIriImportsImportId = self.base
    .systemAdminPolicy(oneOf(notFoundVariant(V3ErrorCode.import_not_found)))
    .get
    .in(importsBase / importIdPathVar)
    .out(statusCode(StatusCode.Ok))
    .out(jsonBody[DataTaskStatusResponse])
    .description(
      "Checks the status of an import. " +
        "The response will indicate whether the import is still in progress, has completed successfully, or has failed." +
        s" ${Policy.SystemAdmin.requirement}",
    )

  // Four distinct 409s: `import_running` (another import of either kind runs on this server),
  // `import_exists` (a previous data-graph import task still exists - the per-kind task mutex),
  // `data_graph_exists` (the create-only precondition - the project already holds data other than list nodes), and
  // `project_ontologies_missing` (the project has no ontologies, so no data can be imported).
  val postProjectIriDataImports = self.base
    .systemAdminPolicy(
      oneOf(
        notFoundVariant(
          V3ErrorCode.project_not_found,
          V3ErrorCode.feature_missing,
          V3ErrorCode.on_behalf_of_user_not_found,
        ),
        badRequestVariant,
        conflictVariant(
          V3ErrorCode.import_exists,
          V3ErrorCode.import_running,
          V3ErrorCode.data_graph_exists,
          V3ErrorCode.project_ontologies_missing,
        ),
        payloadTooLargeVariant(V3ErrorCode.payload_too_large),
      ),
    )
    .post
    .in(dataImportsBase)
    .in(
      streamBinaryBody(ZioStreams)(JsonLdCodecFormat)
        .description("The project's data graph as knora-api (v2 external) JSON-LD"),
    )
    .in(extractFromRequest(_.contentLength))
    .in(
      query[String]("onBehalfOfUser")
        .description(
          "Required. The project user (email or username) every imported resource and value is attributed to, and " +
            "whose default object access permissions are applied. Must be an active member or admin of the project " +
            "and not a system admin.",
        ),
    )
    .out(statusCode(StatusCode.Accepted))
    .out(jsonBody[DataTaskStatusResponse])
    .attribute(ClosesOnUnreadBody.key, ClosesOnUnreadBodyRoute)
    .description(
      "Initiates an import of a project's data graph from a knora-api JSON-LD payload. " +
        "The import will be performed asynchronously, and the response will contain an import ID that can be used to check the status of the import. " +
        "Every imported resource and value is attributed to the `onBehalfOfUser`, not the triggering admin. " +
        "The import is create-only: it fails with 409 `data_graph_exists` if the project data graph already holds data other than list nodes. A graph containing only list nodes is permitted. " +
        "The project must have at least one ontology: an ontology-less project is rejected with 409 `project_ontologies_missing`, evaluated before the create-only check. " +
        "An import can only be triggered when no other data-graph import exists. " +
        ImportSlotNote +
        s"The raw request body is limited to ${ProjectDataImportService.humanLimit(ProjectDataImportService.maxPayloadBytes)}. " +
        "The client should send the `Content-Length` header: a larger declared length is rejected with 413 `payload_too_large`. " +
        "Without it, only the server's 1 MiB request cap applies, and a chunked body above 1 MiB is rejected with a bare 413. " +
        "A rejected request that declares more than 1 MiB closes the connection. " +
        "A body longer than its declared length that exceeds the limit is accepted with 202, and the import task then fails." +
        s" ${Policy.SystemAdmin.requirement}",
    )

  val getProjectIriDataImportsImportId = self.base
    .systemAdminPolicy(oneOf(notFoundVariant(V3ErrorCode.import_not_found, V3ErrorCode.feature_missing)))
    .get
    .in(dataImportsBase / importIdPathVar)
    .out(statusCode(StatusCode.Ok))
    .out(jsonBody[DataTaskStatusResponse])
    .description(
      "Checks the status of a data-graph import. " +
        "The response will indicate whether the import is still in progress, has completed successfully, or has failed." +
        s" ${Policy.SystemAdmin.requirement}",
    )

  val deleteProjectIriDataImportsImportId = self.base
    .systemAdminPolicy(
      oneOf(
        notFoundVariant(V3ErrorCode.import_not_found, V3ErrorCode.feature_missing),
        conflictVariant(V3ErrorCode.import_in_progress),
      ),
    )
    .delete
    .in(dataImportsBase / importIdPathVar)
    .out(statusCode(StatusCode.NoContent))
    .description(
      "Deletes a data-graph import. " +
        "Only imports in state failed or completed can be deleted. " +
        "If it is still in progress, the response will be 409 Conflict." +
        s" ${Policy.SystemAdmin.requirement}",
    )

  // delete an import
  val deleteProjectIriImportsImportId = self.base
    .systemAdminPolicy(
      oneOf(
        notFoundVariant(V3ErrorCode.import_not_found),
        conflictVariant(V3ErrorCode.import_in_progress),
      ),
    )
    .delete
    .in(importsBase / importIdPathVar)
    .out(statusCode(StatusCode.NoContent))
    .description(
      "Deletes an import. " +
        "Only imports in state failed or completed can be deleted. " +
        "If it is still in progress, the response will be 409 Conflict." +
        s" ${Policy.SystemAdmin.requirement}",
    )

  val getProjectShortcodeAssetsUnreferenced = self.base
    .systemAdminPolicy(oneOf(notFoundVariant(V3ErrorCode.project_not_found)))
    .get
    .in(ApiV3.basePath / "projects" / shortcodePathVar / "assets" / "unreferenced")
    .in(PageAndSize.queryParams())
    .out(
      jsonBody[PagedResponse[UnreferencedAssetResponse]]
        .example(PagedResponse.from(Seq(UnreferencedAssetResponse.example), 1, PageAndSize.Default)),
    )
    .description(
      "Lists the project's assets that no live resource references, sorted by `assetId`. " +
        "An asset is referenced when a file value in the project's data graph, a previous version included, " +
        "names an internal filename whose part before the first `.` is the asset ID. " +
        "An asset whose only references are held by deleted resources is listed with " +
        "`referencedOnlyByDeletedResources` set to true. The report changes nothing." +
        s" ${Policy.SystemAdmin.requirement}",
    )
}

object V3ProjectsEndpoints {
  val layer = ZLayer.derive[V3ProjectsEndpoints]
}
