/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.api

import sttp.tapir.PublicEndpoint
import sttp.tapir.generic.auto.*
import sttp.tapir.json.zio.jsonBody
import sttp.tapir.ztapir.*
import swiss.dasch.infrastructure.AggregatedHealth
import swiss.dasch.infrastructure.Health
import swiss.dasch.version.BuildInfo
import zio.*
import zio.json.DeriveJsonCodec
import zio.json.JsonCodec

case class InfoEndpointResponse(
  name: String = BuildInfo.name,
  version: String = BuildInfo.version,
  scalaVersion: String = BuildInfo.scalaVersion,
  sbtVersion: String = BuildInfo.sbtVersion,
  buildTime: String = BuildInfo.buildTime,
  gitCommit: String = BuildInfo.gitCommit,
)

object InfoEndpointResponse {

  val instance: InfoEndpointResponse = InfoEndpointResponse()
  // Not `instance`: dsp-api's OpenAPI spec is generated at build time, and stamped values would change it on every commit.
  val example: InfoEndpointResponse =
    InfoEndpointResponse("dsp-ingest", "v41.1.0", "3.8.4", "bazel", "2026-12-01T12:00:00Z", "a1b2c3d4e")
  given code: JsonCodec[InfoEndpointResponse] = DeriveJsonCodec.gen[InfoEndpointResponse]
}

final case class MonitoringEndpoints(base: BaseEndpoints) {

  private val monitoring = "monitoring"

  val infoEndpoint: PublicEndpoint[Unit, ApiProblem, InfoEndpointResponse, Any] =
    base.publicEndpoint.get
      .in("info")
      .out(jsonBody[InfoEndpointResponse].example(InfoEndpointResponse.example))
      .tag(monitoring)
      .description("Get build and version information. Publicly accessible.")

  val healthEndpoint: PublicEndpoint[Unit, ApiProblem, AggregatedHealth, Any] =
    base.publicEndpoint.get
      .in("health")
      .out(jsonBody[AggregatedHealth].example(AggregatedHealth(Health.Status.UP, None)))
      .tag(monitoring)
      .description("Get health status. Publicly accessible.")

  val metricsEndpoint: PublicEndpoint[Unit, ApiProblem, String, Any] =
    base.publicEndpoint.get
      .in("metrics")
      .out(stringBody)
      .tag(monitoring)
      .description("Get Prometheus metrics. Publicly accessible.")

  val endpoints = List(infoEndpoint, healthEndpoint, metricsEndpoint)
}
object MonitoringEndpoints {
  val layer = ZLayer.derive[MonitoringEndpoints]
}
