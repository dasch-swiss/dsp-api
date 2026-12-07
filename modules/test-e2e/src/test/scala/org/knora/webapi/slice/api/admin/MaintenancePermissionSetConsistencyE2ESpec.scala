/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin

import org.junit.runner.RunWith
import sttp.client4.UriContext
import sttp.model.StatusCode
import zio.json.ast.Json
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.PermissionSetConsistencyResponse
import org.knora.webapi.testservices.TestApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class MaintenancePermissionSetConsistencyE2ESpec extends E2EZSpec {

  private val endpoint = uri"/admin/maintenance/permission-sets/consistency"

  val e2eSpec: Spec[env, Any] = suite("GET /admin/maintenance/permission-sets/consistency")(
    test("returns 401 when no authentication is provided") {
      TestApiClient.getJson[Json](endpoint).map(r => assertTrue(r.code == StatusCode.Unauthorized))
    },
    test("returns 403 when the authenticated user is not a SystemAdmin") {
      TestApiClient.getJson[Json](endpoint, normalUser).map(r => assertTrue(r.code == StatusCode.Forbidden))
    },
    test("reports a consistent store for a SystemAdmin") {
      TestApiClient
        .getJson[PermissionSetConsistencyResponse](endpoint, rootUser)
        .map { r =>
          val body = r.body.toOption
          assertTrue(
            r.code == StatusCode.Ok,
            body.contains(PermissionSetConsistencyResponse(true, 0, Nil, 0L, 0L)),
          )
        }
    },
  )
}
