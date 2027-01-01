/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin

import org.junit.runner.RunWith
import sttp.client4.*
import sttp.model.StatusCode
import zio.*
import zio.json.ast.Json
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.e2ez.LinkTestSupport.*
import org.knora.webapi.e2ez.ValueHasXmlTestSupport.*
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.PendingMaintenanceResponse
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.TestApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class MaintenanceRemoveLinksToErasedResourcesE2ESpec extends E2EZSpec {

  private val actionUri    = uri"/admin/maintenance/remove-links-to-erased-resources"
  private val pollSchedule = Schedule.spaced(100.millis) && Schedule.recurs(300)

  private def postAction(user: User) = TestApiClient.postJson[Json](actionUri, user).map(_.code)

  private val projectsWithPendingRemoval =
    TestApiClient
      .getJson[PendingMaintenanceResponse](uri"/admin/maintenance", rootUser)
      .flatMap(_.assert200)
      .map(_.pending.filter(_.action == "remove-links-to-erased-resources").flatMap(_.projects))

  private def eraseWithoutItsLinks(resource: String) =
    update(s"DELETE WHERE { GRAPH <$dataGraph> { <$resource> ?p ?o } }")

  override val e2eSpec: Spec[env, Any] = suite("POST /admin/maintenance/remove-links-to-erased-resources")(
    test("returns 403 when the authenticated user is not a SystemAdmin") {
      postAction(anythingAdminUser).map(code => assertTrue(code == StatusCode.Forbidden))
    },
    test("removes the links to a missing resource, and keeps the deleted link to an existing one") {
      for {
        source       <- createThing()
        deleted      <- createThing()
        gone         <- createThing()
        existing     <- createThing()
        toGone       <- createLink(source, gone)
        _            <- deleteLink(source, toGone)
        toExisting   <- createLink(source, existing)
        _            <- deleteLink(source, toExisting)
        _            <- createLink(deleted, gone)
        _            <- deleteThing(deleted)
        keptBefore   <- linkValuesTo(existing)
        _            <- eraseWithoutItsLinks(gone)
        brokenBefore <- linkValuesTo(gone)
        pending      <- projectsWithPendingRemoval
        code         <- postAction(rootUser)
        _            <- mentionedAnywhere(gone).filterOrFail(!_)(new RuntimeException("links are left")).retry(pollSchedule)
        keptAfter    <- linkValuesTo(existing)
        pendingAfter <- projectsWithPendingRemoval
      } yield assertTrue(
        code == StatusCode.Accepted,
        brokenBefore.size == 3,
        keptBefore.size == 2,
        keptAfter == keptBefore,
        pending == List("0001"),
        pendingAfter.isEmpty,
      )
    },
  )
}
