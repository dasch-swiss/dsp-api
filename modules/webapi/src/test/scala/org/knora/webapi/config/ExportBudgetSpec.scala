/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.config

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class ExportBudgetSpec extends ZIOSpecDefault {

  def spec: Spec[Any, Any] = suite("ExportBudget")(
    test("GB counts in powers of ten, GiB in powers of two") {
      assertTrue(
        ExportBudget.from("200 GB").map(_.bytes) == Right(200_000_000_000L),
        ExportBudget.from("1 GiB").map(_.bytes) == Right(1_073_741_824L),
        ExportBudget.from(" 5kB ").map(_.bytes) == Right(5_000L),
      )
    },
    test("zero needs no unit") {
      assertTrue(List("0", " 0 ", "0 GB", "0B").forall(ExportBudget.from(_).map(_.bytes) == Right(0L)))
    },
    test("a blank value is the default") {
      assertTrue(List("", "  ").forall(ExportBudget.from(_).map(_.bytes) == Right(200_000_000_000L)))
    },
    test("refuses a negative size, a number without a unit and anything else, and names the value") {
      val refused = List("-5 GB", "-1", "200", "a lot", "200 GX", "99999999999 TB")
      assertTrue(refused.forall(value => ExportBudget.from(value).left.exists(_.contains(s"'$value'"))))
    },
  )
}
