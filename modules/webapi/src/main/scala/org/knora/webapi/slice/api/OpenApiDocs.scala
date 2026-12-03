/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api

import sttp.apispec.openapi.Contact
import sttp.apispec.openapi.Info
import sttp.apispec.openapi.OpenAPI
import sttp.apispec.openapi.circe.yaml.*
import sttp.tapir.docs.openapi.OpenAPIDocsInterpreter
import sttp.tapir.docs.openapi.OpenAPIDocsOptions
import sttp.tapir.server.ServerEndpoint

/**
 * The one OpenAPI render of dsp-api's endpoints, shared by the docs served at runtime and the spec generated at build
 * time, so the app's client is generated from the paths and schemas the docs server serves. Callers add only what
 * differs between the two: the version and the servers.
 */
object OpenApiDocs {

  private def info(version: String): Info = Info(
    title = "DSP-API",
    version = version,
    summary = Some(
      "DSP-API is part of the DaSCH Service Platform, a repository for the long-term preservation and reuse of data in the humanities.",
    ),
    contact = Some(Contact(name = Some("DaSCH"), url = Some("https://www.dasch.swiss/"))),
  )

  def openApi(endpoints: List[ServerEndpoint[?, ?]], version: String): OpenAPI =
    OpenAPIDocsInterpreter(OpenAPIDocsOptions.default).toOpenAPI(endpoints.map(_.endpoint), info(version))

  def yaml(openApi: OpenAPI): String = openApi.toYaml
}
