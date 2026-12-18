/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc.api

import sttp.tapir.ztapir.*
import zio.*

import org.knora.webapi.config.AppConfig

final class OidcServerEndpoints(appConfig: AppConfig, endpoints: OidcEndpoints, rest: OidcRestService) {

  val serverEndpoints: List[ZServerEndpoint[Any, Any]] =
    if (appConfig.features.allowEduIdLogin)
      List(
        endpoints.getLogin.zServerLogic(_ => rest.login),
        endpoints.getCallback.zServerLogic((rest.callback).tupled),
        endpoints.postToken.zServerLogic(rest.token),
        endpoints.getClaims.serverLogic(user => _ => rest.claims(user)),
      )
    else List.empty
}

object OidcServerEndpoints {
  val layer = ZLayer.derive[OidcServerEndpoints]
}
