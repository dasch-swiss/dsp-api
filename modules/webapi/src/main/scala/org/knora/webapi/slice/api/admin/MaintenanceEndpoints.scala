/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin

import sttp.model.StatusCode
import sttp.tapir.*
import sttp.tapir.EndpointIO.Example
import sttp.tapir.json.zio.jsonBody
import zio.ZLayer
import zio.json.*
import zio.json.ast.*

import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.PermissionSetConsistencyResponse
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.ReplaceUserIriRequest
import org.knora.webapi.slice.api.admin.service.MaintenanceRestService
import org.knora.webapi.slice.common.api.BaseEndpoints
import org.knora.webapi.slice.common.api.Policy
import org.knora.webapi.slice.resources.repo.PermissionSetConsistencyReport

final class MaintenanceEndpoints(baseEndpoints: BaseEndpoints) {

  private val maintenanceBase = "admin" / "maintenance"

  given Schema[Option[Json]] =
    Schema.schemaForOption[Json](using Schema.string.map((str: String) => str.fromJson[Json].toOption)(_.toJson))

  val postMaintenance = baseEndpoints.systemAdminPolicyEndpoint.post
    .in(
      maintenanceBase / path[String]
        .name("action-name")
        .description("""The name of the maintenance action to be executed.
                       |Maintenance actions are executed asynchronously in the background.
                       |""".stripMargin)
        .examples(MaintenanceRestService.allActions.map(Example.of(_))),
    )
    .in(
      jsonBody[Option[Json]]
        .description("""The optional parameters as json for the maintenance action.
                       |May be required by certain actions.
                       |""".stripMargin),
    )
    .out(statusCode(StatusCode.Accepted))
    .description(s"Execute a maintenance action. ${Policy.SystemAdmin.requirement}")

  val getPermissionSetConsistency = baseEndpoints.systemAdminPolicyEndpoint.get
    .in(maintenanceBase / "permission-sets" / "consistency")
    .out(jsonBody[PermissionSetConsistencyResponse])
    .description(
      "Check that every object has a permission-set link if and only if it has a permissions literal, and that the " +
        "linked set is the one of the literal. The check scans the data graphs of the whole triplestore and the " +
        "request waits for it: on a large store it can take minutes (bounded by " +
        "`app.triplestore.permission-set-backfill-timeout`, default 10 minutes). `consistent` is true when nothing is " +
        s"wrong. The mismatches are listed up to a limit of ${PermissionSetConsistencyResponse.ExampleLimit}; " +
        s"`mismatchedCount` is the full number. ${Policy.SystemAdmin.requirement}",
    )

  val postReplaceUserIri = baseEndpoints.systemAdminPolicyEndpoint.post
    .in(maintenanceBase / "users" / "replace-iri")
    .in(jsonBody[ReplaceUserIriRequest])
    .out(statusCode(StatusCode.NoContent))
    .description(
      "Replace a user IRI across the entire database (admin graph + all project data graphs). " +
        s"${Policy.SystemAdmin.requirement} Irreversible -- no undo mechanism. Not idempotent: retrying after success returns 404.",
    )

  val postReplaceUserIriInProject = baseEndpoints.systemAdminPolicyEndpoint.post
    .in(maintenanceBase / "projects" / AdminPathVariables.projectShortcode / "replace-user-iri")
    .in(jsonBody[ReplaceUserIriRequest])
    .out(statusCode(StatusCode.NoContent))
    .description(
      "Re-attribute all references to a user IRI within a single project's data graph. " +
        s"Both user accounts remain intact. ${Policy.SystemAdmin.requirement} Not idempotent: retrying after success returns 404.",
    )
}

object MaintenanceEndpoints {
  val layer = ZLayer.derive[MaintenanceEndpoints]

  final case class PermissionSetMismatch(literal: String, linked: String, expected: Option[String])
  object PermissionSetMismatch {
    given JsonCodec[PermissionSetMismatch] = DeriveJsonCodec.gen
    given Schema[PermissionSetMismatch]    = Schema.derived
  }

  final case class PermissionSetConsistencyResponse(
    consistent: Boolean,
    mismatchedCount: Int,
    mismatched: List[PermissionSetMismatch],
    literalsWithoutLink: Long,
    linksWithoutLiteral: Long,
  )
  object PermissionSetConsistencyResponse {
    val ExampleLimit = 100

    def from(report: PermissionSetConsistencyReport): PermissionSetConsistencyResponse =
      PermissionSetConsistencyResponse(
        report.isConsistent,
        report.mismatched.size,
        report.mismatched.take(ExampleLimit).map(m => PermissionSetMismatch(m.literal, m.linked, m.expected)),
        report.literalsWithoutLink,
        report.linksWithoutLiteral,
      )

    given JsonCodec[PermissionSetConsistencyResponse] = DeriveJsonCodec.gen
    given Schema[PermissionSetConsistencyResponse]    = Schema.derived
  }

  final case class ReplaceUserIriRequest(oldIri: UserIri, newIri: UserIri)
  object ReplaceUserIriRequest {
    given JsonCodec[ReplaceUserIriRequest] = DeriveJsonCodec.gen
    given Schema[ReplaceUserIriRequest]    = Schema.derived
  }
}
