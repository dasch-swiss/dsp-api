/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi

import zio.*

import org.knora.webapi.config.AppConfig.AppConfigurations
import org.knora.webapi.config.KnoraApi
import org.knora.webapi.core.*
import org.knora.webapi.slice.api.ApiModule
import org.knora.webapi.slice.api.admin.service.PendingMaintenanceService
import org.knora.webapi.slice.infrastructure.MetricsServer
import org.knora.webapi.slice.ingest.IngestModule
import org.knora.webapi.util.StorageTemp

object Main extends ZIOApp {

  override def environmentTag: EnvironmentTag[Environment] = EnvironmentTag[Environment]

  /**
   * The `Environment` that we require to exist at startup.
   */
  override type Environment = AppConfigurations & LayersLive.Environment & ApiModule.Provided

  /**
   * The layers provided to the application.
   */
  override def bootstrap: ULayer[Environment] = LayersLive.bootstrap >+> ApiModule.layer

  /**
   *  Entrypoint of our Application
   */
  override def run: ZIO[Environment & ZIOAppArgs & Scope, Any, Any] =
    (StorageTemp.deleteAll *> Clock.instant.flatMap(
      IngestModule.deleteLeftovers,
    ) *> Db.init *> DspApiServer.startup *>
      ZIO.serviceWithZIO[PendingMaintenanceService](_.logAll).forkScoped *> MetricsServer.make)
      .provideSomeAuto(DspApiServer.layer)

}
