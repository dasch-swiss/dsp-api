/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.contract

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode

@RunWith(classOf[DspZTestJUnitRunner])
class DescriptionValuesContractInMemorySpec extends ZIOSpecDefault {

  private given StringFormatter = TestStringFormatter.instance

  private val shortcode = Shortcode.unsafeFrom("0001")

  override def spec: Spec[TestEnvironment & Scope, Any] =
    suite("DescriptionValuesContractInMemorySpec")(
      DescriptionValuesContractSuite.tests(
        shortcode,
        DescriptionValuesContractInMemory.make(_),
        TestDataFactory.User.rootUser,
        TestDataFactory.User.nonAdmin,
      ),
      test("moveToDescription appends the moved values after the resource's own descriptions") {
        val fx = DescriptionValuesContractSuite.fixture(shortcode)
        for {
          c     <- DescriptionValuesContractInMemory.make(fx)
          _     <- c.moveToDescription(TestDataFactory.User.rootUser, shortcode, fx.property)
          moved <- c.values
          orders = moved
                     .filter(_.resource == fx.resources.head.iri)
                     .filter(_.version == SeedVersion.Current)
                     .map(_.order)
                     .sorted
        } yield assertTrue(orders == Vector(0, 1))
      },
    )
}
