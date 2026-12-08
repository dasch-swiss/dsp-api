/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.GoldenTest
import org.knora.webapi.slice.resources.domain.PermissionSet

@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetTriplesSpec extends ZIOSpecDefault with GoldenTest {

  override def spec: Spec[TestEnvironment, Any] = suite("PermissionSetTriples")(
    test("renders the type and one triple per grant, sorted") {
      val set = PermissionSet.unsafeFrom(
        "CR knora-admin:Creator,knora-admin:ProjectAdmin|M http://rdfh.ch/groups/0001/thing-searcher|V knora-admin:KnownUser|RV knora-admin:UnknownUser",
      )
      assertGolden(PermissionSetTriples(set).render, "grantsPerLevel")
    },
  )
}
