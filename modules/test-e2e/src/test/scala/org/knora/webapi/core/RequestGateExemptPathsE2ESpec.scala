/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.core

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.slice.api.Endpoints

/** The paths [[RequestGate]] keeps answering name real routes, so a renamed route cannot silently lose its exemption. */
@RunWith(classOf[DspZTestJUnitRunner])
class RequestGateExemptPathsE2ESpec extends E2EZSpec {

  override def e2eSpec = suite("RequestGate's exempt paths")(
    test("each is the path of a GET route the API serves") {
      ZIO.serviceWith[Endpoints] { endpoints =>
        val getPaths = endpoints.serverEndpoints
          .map(_.endpoint)
          .filter(_.method.exists(_.method == "GET"))
          .map(_.showPathTemplate(showQueryParam = None, showQueryParamsAs = None))
          .toSet
        val missing = RequestGate.exemptPaths.map(_.mkString("/", "/", "")).filterNot(getPaths.contains)
        assertTrue(missing.isEmpty) ?? s"no GET route serves these exempt paths: ${missing.mkString(", ")}"
      }
    },
  )
}
