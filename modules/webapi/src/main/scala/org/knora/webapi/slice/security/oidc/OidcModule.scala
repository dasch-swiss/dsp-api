/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import zio.*

import org.knora.webapi.config.AppConfig
import org.knora.webapi.slice.security.Authenticator

object OidcModule {
  type Dependencies = AppConfig & Authenticator

  type Provided = OidcService & Option[OidcSettings]

  val layer: URLayer[Dependencies, Provided] =
    ZLayer.makeSome[Dependencies, Provided](
      OidcClaimsStore.layer,
      OidcHandoffCodes.layer,
      OidcLoginAttempts.layer,
      OidcProviderLive.layer,
      OidcService.layer,
      OidcSettings.layer,
    )
}
