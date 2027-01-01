/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.junit.runner.RunWith
import zio.test.*

import org.knora.sparqlbuilder.Iri
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.GoldenTest

@RunWith(classOf[DspZTestJUnitRunner])
class RemoveLinksToResourceQuerySpec extends ZIOSpecDefault with GoldenTest {

  private val graph  = Iri.unsafeFrom("http://www.knora.org/data/0001/anything")
  private val target = Iri.unsafeFrom("http://rdfh.ch/0001/erased-thing")

  override def spec: Spec[TestEnvironment, Any] = suite("RemoveLinksToResourceQuery")(
    test("hasRemovableLinks") {
      assertGolden(RemoveLinksToResourceQuery.hasRemovableLinks(graph).sparql, "hasRemovableLinks")
    },
    test("selectMissingTargets") {
      assertGolden(RemoveLinksToResourceQuery.selectMissingTargets(graph).sparql, "selectMissingTargets")
    },
    test("selectRemovableLinkValues") {
      assertGolden(
        RemoveLinksToResourceQuery.selectRemovableLinkValues(graph, target).sparql,
        "selectRemovableLinkValues",
      )
    },
    test("removeLinksToMissing") {
      assertGolden(RemoveLinksToResourceQuery.removeLinksToMissing(graph, target).sparql, "removeLinksToMissing")
    },
  )
}
