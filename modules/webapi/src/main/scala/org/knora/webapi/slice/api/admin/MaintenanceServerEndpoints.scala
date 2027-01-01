/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin

import sttp.tapir.ztapir.*
import zio.*

import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.api.admin.service.MaintenanceRestService

final class MaintenanceServerEndpoints(
  endpoints: MaintenanceEndpoints,
  restService: MaintenanceRestService,
) {
  val serverEndpoints: List[ZServerEndpoint[Any, Any]] = List(
    endpoints.getPendingMaintenance.serverLogic(_ => _ => restService.pendingMaintenance),
    endpoints.postMaintenance.serverLogic(user =>
      (action, params) => restService.executeMaintenanceAction(user)(action, params),
    ),
    endpoints.postReplaceUserIri.serverLogic(restService.replaceUserIri),
    endpoints.postReplaceUserIriInProject.serverLogic(restService.replaceUserIriInProject),
    endpoints.postLiftDescriptionProperty.serverLogic(restService.liftDescriptionProperty),
  )
}
object MaintenanceServerEndpoints {
  val layer = ZLayer.derive[MaintenanceServerEndpoints]
}
