/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.management

import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.zio.jsonBody
import zio.*
import zio.json.DeriveJsonCodec
import zio.json.JsonCodec

import org.knora.webapi.core.domain.AppState
import org.knora.webapi.http.version.BuildInfo
import org.knora.webapi.slice.common.api.BaseEndpoints
import org.knora.webapi.slice.common.api.Policy

final case class VersionResponse(
  webapi: String,
  buildCommit: String,
  buildTime: String,
  fuseki: String,
  scala: String,
  sipi: String,
  name: String = "version",
)

object VersionResponse {
  val current: VersionResponse = VersionResponse(
    BuildInfo.version,
    BuildInfo.buildCommit,
    BuildInfo.buildTime,
    BuildInfo.fuseki.split(":").last,
    BuildInfo.scalaVersion.split(":").last,
    BuildInfo.sipi.split(":").last,
  )

  // Not `current`: the spec is generated at build time, and stamped values would change it on every commit.
  val example: VersionResponse =
    VersionResponse("v41.1.0", "a1b2c3d4e", "2026-12-01T12:00:00Z", "6.2.0", "3.8.4", "v31.0.0")

  implicit val codec: JsonCodec[VersionResponse] = DeriveJsonCodec.gen[VersionResponse]
}

case class HealthResponse private (name: String, severity: String, status: Boolean, message: String)

object HealthResponse {

  private val healthy: HealthResponse =
    HealthResponse("AppState", "non fatal", true, "Application is healthy")

  private def unhealthy(message: String): HealthResponse =
    HealthResponse("AppState", "non fatal", false, message)

  def from(appState: AppState): HealthResponse = appState match {
    case AppState.Stopped                   => unhealthy("Stopped. Please retry later.")
    case AppState.WaitingForTriplestore     => unhealthy("Waiting for triplestore. Please retry later.")
    case AppState.TriplestoreReady          => unhealthy("Triplestore ready. Please retry later.")
    case AppState.UpdatingRepository        => unhealthy("Updating repository. Please retry later.")
    case AppState.RepositoryUpToDate        => unhealthy("Repository up to date. Please retry later.")
    case AppState.BackfillingPermissionSets => unhealthy("Backfilling permission sets. Please retry later.")
    case AppState.LoadingOntologies         => unhealthy("Loading ontologies. Please retry later.")
    case AppState.OntologiesReady           => unhealthy("Ontologies ready. Please retry later.")
    case AppState.MaintenanceMode           => unhealthy("Application is in maintenance mode. Please retry later.")
    case AppState.Running                   => healthy
  }

  implicit val encoder: JsonCodec[HealthResponse] = DeriveJsonCodec.gen[HealthResponse]
}

final case class ManagementEndpoints(baseEndpoints: BaseEndpoints) {

  private val publicReason      = "Operational status, no data."
  private val publicRequirement = Policy.Public(publicReason).requirement

  val getVersion = baseEndpoints
    .publicPolicyEndpoint(publicReason)
    .get
    .in("version")
    .out(jsonBody[VersionResponse].example(VersionResponse.example))
    .description(s"Get version information. $publicRequirement")

  val getHealth = baseEndpoints
    .publicPolicyEndpoint(publicReason)
    .get
    .in("health")
    .out(jsonBody[HealthResponse])
    .out(statusCode)
    .description(s"Get health status. $publicRequirement")

  val postStartCompaction = baseEndpoints.systemAdminPolicyEndpoint.post
    .in("start-compaction")
    .out(jsonBody[String])
    .out(statusCode)
    .description(s"Start triplestore compaction. ${Policy.SystemAdmin.requirement}")
}

object ManagementEndpoints {
  private[management] val layer = ZLayer.derive[ManagementEndpoints]
}
