/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api
import zio.*

import org.knora.webapi.slice.api.admin.AdminApiModule
import org.knora.webapi.slice.api.management.ManagementServerEndpoints
import org.knora.webapi.slice.api.v2.ApiV2Module
import org.knora.webapi.slice.api.v3.ApiV3Module
import org.knora.webapi.slice.api.v3.ApiV3ServerEndpoints
import org.knora.webapi.slice.fair.api.FairApiModule
import org.knora.webapi.slice.ingest.IngestServerEndpoints
import org.knora.webapi.slice.security.oidc.api.OidcApiModule

object ApiModule {

  // OpenApiSpecGenerator (modules/webapi/src/openapi) provides every member of this type by hand, real or stubbed.
  type Dependencies =
    // format: off
    AdminApiModule.Dependencies &
    ApiV2Module.Dependencies &
    ApiV3Module.Dependencies &
    FairApiModule.Dependencies &
    IngestServerEndpoints &
    ManagementServerEndpoints.Dependencies &
    OidcApiModule.Dependencies
    // format: on

  type Provided = Endpoints & AdminApiModule.Provided

  val layer: URLayer[Dependencies, Provided] =
    (AdminApiModule.layer ++ ManagementServerEndpoints.layer ++ ApiV2Module.layer ++ ApiV3Module.layer ++ FairApiModule.layer ++ OidcApiModule.layer) >+>
      Endpoints.layer
}
