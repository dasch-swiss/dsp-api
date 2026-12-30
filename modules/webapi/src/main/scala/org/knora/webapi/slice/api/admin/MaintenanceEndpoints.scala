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

import java.time.Instant

import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.LiftDescriptionPropertyRequest
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.LiftDescriptionPropertyResponse
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.PendingMaintenanceResponse
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.ReplaceUserIriRequest
import org.knora.webapi.slice.api.admin.service.MaintenanceRestService
import org.knora.webapi.slice.api.v2.IriDto
import org.knora.webapi.slice.common.api.BaseEndpoints
import org.knora.webapi.slice.common.api.Policy

final class MaintenanceEndpoints(baseEndpoints: BaseEndpoints) {

  private val maintenanceBase = "admin" / "maintenance"

  given Schema[Option[Json]] =
    Schema.schemaForOption[Json](using Schema.string.map((str: String) => str.fromJson[Json].toOption)(_.toJson))

  val getPendingMaintenance = baseEndpoints.systemAdminPolicyEndpoint.get
    .in(maintenanceBase)
    .out(jsonBody[PendingMaintenanceResponse].example(MaintenanceEndpoints.pendingResponseExample))
    .description(
      "List the maintenance actions that the data still needs, with the projects concerned. " +
        "`failedChecks` names the projects for which this could not be found out. " +
        s"The data is checked on each request, which can take a minute on a large server. ${Policy.SystemAdmin.requirement}",
    )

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

  val postLiftDescriptionProperty = baseEndpoints.systemAdminPolicyEndpoint.post
    .in(maintenanceBase / "projects" / AdminPathVariables.projectShortcode / "lift-description-property")
    .in(jsonBody[LiftDescriptionPropertyRequest].example(MaintenanceEndpoints.liftRequestExample))
    .out(jsonBody[LiftDescriptionPropertyResponse].example(MaintenanceEndpoints.liftResponseExample))
    .description(
      "Lift one description property of a project to `knora-base:hasDescription`. " +
        "Mode `fold` moves the property's values to `knora-base:hasDescription` and removes the property; " +
        "mode `reparent` keeps the property and makes it a sub-property of `knora-base:hasDescription`. " +
        "Plain text values are converted to Richtext. " +
        s"${Policy.SystemAdmin.requirement} A dry run (`dryRun: true`) changes nothing and only reports what would happen. " +
        "If a request fails part-way, sending it again finishes the lift.",
    )
}

object MaintenanceEndpoints {
  val layer = ZLayer.derive[MaintenanceEndpoints]

  final case class PendingMaintenanceActionDto(action: String, projects: List[String])
  object PendingMaintenanceActionDto {
    given JsonCodec[PendingMaintenanceActionDto] = DeriveJsonCodec.gen
    given Schema[PendingMaintenanceActionDto]    = Schema.derived
  }

  final case class PendingMaintenanceResponse(
    pending: List[PendingMaintenanceActionDto],
    failedChecks: List[PendingMaintenanceActionDto],
  )
  object PendingMaintenanceResponse {
    given JsonCodec[PendingMaintenanceResponse] = DeriveJsonCodec.gen
    given Schema[PendingMaintenanceResponse]    = Schema.derived
  }

  final case class ReplaceUserIriRequest(oldIri: UserIri, newIri: UserIri)
  object ReplaceUserIriRequest {
    given JsonCodec[ReplaceUserIriRequest] = DeriveJsonCodec.gen
    given Schema[ReplaceUserIriRequest]    = Schema.derived
  }

  enum LiftModeDto(val value: String) {
    case Fold     extends LiftModeDto("fold")
    case Reparent extends LiftModeDto("reparent")
  }
  object LiftModeDto {
    given JsonCodec[LiftModeDto] =
      JsonCodec.string.transformOrFail(
        str => LiftModeDto.values.find(_.value == str).toRight(s"Unknown mode '$str', expected 'fold' or 'reparent'"),
        _.value,
      )
    given Schema[LiftModeDto] =
      Schema.string[LiftModeDto].validate(Validator.enumeration(LiftModeDto.values.toList, m => Some(m.value)))
  }

  final case class LiftDescriptionPropertyRequest(
    propertyIri: IriDto,
    mode: LiftModeDto,
    lastModificationDate: Instant,
    dryRun: Option[Boolean],
  )
  object LiftDescriptionPropertyRequest {
    given JsonCodec[LiftDescriptionPropertyRequest] = DeriveJsonCodec.gen
    given Schema[LiftDescriptionPropertyRequest]    = Schema.derived
  }

  final case class PlainTextValuesDto(current: Int, earlierVersions: Int, deleted: Int)
  object PlainTextValuesDto {
    given JsonCodec[PlainTextValuesDto] = DeriveJsonCodec.gen
    given Schema[PlainTextValuesDto]    = Schema.derived
  }

  final case class RelaxedCardinalityDto(
    @jsonField("class") @Schema.annotations.encodedName("class") classIri: String,
    cardinality: String,
    guiOrder: Option[Int],
  )
  object RelaxedCardinalityDto {
    given JsonCodec[RelaxedCardinalityDto] = DeriveJsonCodec.gen
    given Schema[RelaxedCardinalityDto]    = Schema.derived
  }

  final case class LiftDescriptionPropertyResponse(
    mode: LiftModeDto,
    valuesToMove: Int,
    plainTextToConvert: PlainTextValuesDto,
    relaxedCardinalities: List[RelaxedCardinalityDto],
    warnings: List[String],
    refusals: List[String],
    converted: Int,
    moved: Int,
    ontologyChanged: Boolean,
  )
  object LiftDescriptionPropertyResponse {
    given JsonCodec[LiftDescriptionPropertyResponse] = DeriveJsonCodec.gen
    given Schema[LiftDescriptionPropertyResponse]    = Schema.derived
  }

  private val pendingResponseExample = PendingMaintenanceResponse(
    List(
      PendingMaintenanceActionDto(
        MaintenanceRestService.removeLinksToErasedResourcesAction,
        List("0001"),
      ),
    ),
    List.empty,
  )

  private val liftRequestExample = LiftDescriptionPropertyRequest(
    IriDto("http://0.0.0.0:3333/ontology/0001/anything/v2#hasNote"),
    LiftModeDto.Fold,
    Instant.parse("2026-12-10T10:00:00Z"),
    Some(true),
  )

  private val liftResponseExample = LiftDescriptionPropertyResponse(
    LiftModeDto.Fold,
    12,
    PlainTextValuesDto(10, 1, 1),
    List(RelaxedCardinalityDto("http://0.0.0.0:3333/ontology/0001/anything/v2#Thing", "0-1", Some(2))),
    List(
      "The property http://0.0.0.0:3333/ontology/0001/anything/v2#hasNote will no longer exist after the lift; " +
        "saved queries and clients that use it stop working.",
    ),
    List.empty,
    0,
    0,
    false,
  )
}
