/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.contract

import zio.IO
import zio.ZIO
import zio.test.*

import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.contract.ContractFailure
import org.knora.webapi.slice.common.contract.ContractFailure.Refused

/**
 * The cases every [[DescriptionValuesContract]] implementation must pass. An implementation's spec supplies
 * `prepare`, which seeds a fresh project with the fixture and returns the contract to test; every case calls it
 * once, so cases do not see each other's changes. `admin` is a system admin, `nonAdmin` is not.
 */
object DescriptionValuesContractSuite {

  private given sf: StringFormatter = TestStringFormatter.instance

  /** The fixture seeded for the suite: project `shortcode`, its property, its checked class and one other class. */
  def fixture(shortcode: Shortcode): DescriptionValuesFixture =
    DescriptionValuesFixture.standard(
      shortcode,
      PropertyIri.unsafeFrom(sf.toSmartIri(s"http://www.knora.org/ontology/${shortcode.value}/anything#hasNote")),
      ResourceClassIri.unsafeFrom(sf.toSmartIri(s"http://www.knora.org/ontology/${shortcode.value}/anything#Thing")),
      ResourceClassIri.unsafeFrom(sf.toSmartIri(s"http://www.knora.org/ontology/${shortcode.value}/anything#Other")),
    )

  def tests[R](
    shortcode: Shortcode,
    prepare: DescriptionValuesFixture => ZIO[R, Throwable, DescriptionValuesContract],
    admin: User,
    nonAdmin: User,
  ): Spec[R, Any] = {
    val fx      = fixture(shortcode)
    val unknown = Shortcode.unsafeFrom("FFFE")

    def withContract[A](f: DescriptionValuesContract => ZIO[Any, Throwable | ContractFailure, A]) =
      prepare(fx).flatMap(f)

    def survey(c: DescriptionValuesContract) =
      c.survey(admin, fx.shortcode, fx.property, Set(fx.checkedClass))

    def isRefused[E](effect: IO[E, Any]) =
      effect.exit.map(exit => assertTrue(exit.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[Refused])))

    suite("DescriptionValuesContract")(
      suite("refuses a caller who is not a system admin")(
        test("survey")(
          withContract(c => isRefused(c.survey(nonAdmin, fx.shortcode, fx.property, Set(fx.checkedClass)))),
        ),
        test("convertPlainText")(
          withContract(c => isRefused(c.convertPlainText(nonAdmin, fx.shortcode, fx.property, 10))),
        ),
        test("moveToDescription")(
          withContract(c => isRefused(c.moveToDescription(nonAdmin, fx.shortcode, fx.property))),
        ),
      ),
      suite("refuses an unknown project")(
        test("survey")(
          withContract(c => isRefused(c.survey(admin, unknown, fx.property, Set(fx.checkedClass)))),
        ),
        test("convertPlainText")(
          withContract(c => isRefused(c.convertPlainText(admin, unknown, fx.property, 10))),
        ),
        test("moveToDescription")(
          withContract(c => isRefused(c.moveToDescription(admin, unknown, fx.property))),
        ),
      ),
      test("survey counts the values and names the offending ones") {
        withContract(survey).map { s =>
          val customValue = fx.values.find(_.text.isInstanceOf[SeedText.CustomMapping]).map(_.iri).toSeq
          val nonText     = fx.values.filter(_.text == SeedText.NonText).map(_.iri)
          assertTrue(
            s.currentValues == 5,
            s.plainTextToConvert == PlainTextCounts(current = 1, earlierVersions = 1, deleted = 1),
            s.unconvertibleValues.isEmpty,
            s.nonTextValues == nonText,
            s.customMappingValues == customValue,
            s.resourcesWithDirectDescription == Seq(fx.resources.head.iri),
          )
        }
      },
      test("survey names the plain values whose text cannot be converted") {
        val (bad, badValue) = fx.withUnconvertible
        prepare(bad).flatMap(_.survey(admin, bad.shortcode, bad.property, Set(bad.checkedClass))).map { s =>
          assertTrue(s.unconvertibleValues == Seq(badValue))
        }
      },
      test("convertPlainText refuses an unconvertible value and converts nothing of its batch") {
        val (bad, _) = fx.withUnconvertible
        prepare(bad).flatMap { c =>
          for {
            exit  <- c.convertPlainText(admin, bad.shortcode, bad.property, 10).exit
            after <- c.survey(admin, bad.shortcode, bad.property, Set(bad.checkedClass))
          } yield assertTrue(
            exit.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[Refused]),
            after.plainTextToConvert == PlainTextCounts(current = 2, earlierVersions = 1, deleted = 1),
          )
        }
      },
      test("convertPlainText converts current, earlier and deleted values, and a second run converts none") {
        withContract { c =>
          for {
            first  <- c.convertPlainText(admin, fx.shortcode, fx.property, 2)
            second <- c.convertPlainText(admin, fx.shortcode, fx.property, 2)
            after  <- survey(c)
          } yield assertTrue(first == 3, second == 0, after.plainTextToConvert == PlainTextCounts(0, 0, 0))
        }
      },
      test("moveToDescription moves every value, and a second run moves none") {
        withContract { c =>
          for {
            first  <- c.moveToDescription(admin, fx.shortcode, fx.property)
            second <- c.moveToDescription(admin, fx.shortcode, fx.property)
            after  <- survey(c)
          } yield assertTrue(first == 5, second == 0, after.currentValues == 0)
        }
      },
    )
  }
}
