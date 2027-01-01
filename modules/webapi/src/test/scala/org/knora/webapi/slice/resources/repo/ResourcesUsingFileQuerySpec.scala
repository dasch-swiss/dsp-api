/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.resources.repo

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.GoldenTest

@RunWith(classOf[DspZTestJUnitRunner])
class ResourcesUsingFileQuerySpec extends ZIOSpecDefault with GoldenTest {

  override def spec: Spec[TestEnvironment, Any] = suite("ResourcesUsingFileQuery should")(
    test("start from the filenames, the most selective pattern") {
      assertGolden(
        ResourcesUsingFileQuery.build(List("3KtDiJm4XxY-1PUUCffsF4S.jpx", "1e9pDiEswJP-bTH4rX7X8pV.pdf")).sparql,
        "build",
      )
    },
  )
}
