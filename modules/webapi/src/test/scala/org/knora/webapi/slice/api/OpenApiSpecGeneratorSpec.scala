/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class OpenApiSpecGeneratorSpec extends ZIOSpecDefault {

  override def spec: Spec[Any, Any] = suite("OpenApiSpecGeneratorSpec")(
    test("renders every endpoint group and the configuration-gated endpoints, the same bytes every time") {
      for {
        yaml  <- OpenApiSpecGenerator.render
        again <- OpenApiSpecGenerator.render
      } yield assertTrue(
        yaml == again,
        yaml.contains("\n  /admin/"),
        yaml.contains("\n  /v2/"),
        yaml.contains("\n  /v3/"),
        yaml.contains("\n  /ingest/"),
        yaml.contains("\n  /fair/"),
        yaml.contains("\n  /version:"),
        yaml.contains("operationId: postAdminSparqlQuery"),
        yaml.contains("operationId: postAdminStoreResettriplestorecontent"),
      )
    },
  )
}
