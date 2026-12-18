/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc.api

import zio.*

import org.knora.webapi.config.AppConfig
import org.knora.webapi.slice.common.api.BaseEndpoints
import org.knora.webapi.slice.security.oidc.OidcService
import org.knora.webapi.slice.security.oidc.OidcSettings

object OidcApiModule {
  type Dependencies =
    // format: off
    AppConfig &
    BaseEndpoints &
    OidcService &
    Option[OidcSettings]
    // format: on

  type Provided = OidcServerEndpoints

  val layer: URLayer[Dependencies, Provided] =
    ZLayer.makeSome[Dependencies, Provided](
      OidcEndpoints.layer,
      OidcRestService.layer,
      OidcServerEndpoints.layer,
    )
}
