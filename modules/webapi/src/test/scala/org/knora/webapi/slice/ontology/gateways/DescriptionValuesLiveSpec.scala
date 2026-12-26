/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.gateways

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.contract.ContractFailure
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris.bridge
import org.knora.webapi.slice.resources.contract.DescriptionValuesContract
import org.knora.webapi.slice.resources.contract.DescriptionValuesContractInMemory
import org.knora.webapi.slice.resources.contract.DescriptionValuesContractSuite
import org.knora.webapi.slice.resources.contract.DescriptionValuesFixture
import org.knora.webapi.store.triplestore.api.WriteFailure
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteOutcomeUnknownException

@RunWith(classOf[DspZTestJUnitRunner])
class DescriptionValuesLiveSpec extends ZIOSpecDefault {

  private given StringFormatter = TestStringFormatter.instance

  private val shortcode = Shortcode.unsafeFrom("0001")
  private val fx        = DescriptionValuesContractSuite.fixture(shortcode)
  private val admin     = TestDataFactory.User.rootUser
  private val nonAdmin  = TestDataFactory.User.nonAdmin

  private def propertyOf(fixture: DescriptionValuesFixture) =
    ZIO.fromEither(bridge.toPropertyIri(fixture.property.smartIri))
  private def checkedClassOf(fixture: DescriptionValuesFixture) =
    ZIO.fromEither(bridge.toClassIri(fixture.checkedClass.smartIri))

  private val gateway = DescriptionValuesContractInMemory.make(fx).map(DescriptionValuesLive(_, bridge))

  override def spec: Spec[TestEnvironment & Scope, Any] = suite("DescriptionValuesLiveSpec")(
    test("survey translates the contract's survey") {
      for {
        property     <- propertyOf(fx)
        checkedClass <- checkedClassOf(fx)
        g            <- gateway
        s            <- g.survey(admin, shortcode, property, Set(checkedClass))
      } yield assertTrue(
        s.currentValues == 5,
        s.plainTextValues == PlainTextValues(1, 1, 1),
        s.unconvertibleValues.isEmpty,
        s.nonTextValues.size == 1,
        s.customMappingValues.size == 1,
        s.resourcesWithDescription == Seq(fx.resources.head.iri),
      )
    },
    test("convertPlainText and moveToDescriptions pass through the counts") {
      for {
        property     <- propertyOf(fx)
        checkedClass <- checkedClassOf(fx)
        g            <- gateway
        converted    <- g.convertPlainText(admin, shortcode, property, 2)
        moved        <- g.moveToDescriptions(admin, shortcode, property)
        after        <- g.survey(admin, shortcode, property, Set(checkedClass))
      } yield assertTrue(converted == 3, moved == 5, after.currentValues == 0)
    },
    test("survey carries the unconvertible values") {
      val (bad, badValue) = fx.withUnconvertible
      for {
        property     <- propertyOf(bad)
        checkedClass <- checkedClassOf(bad)
        g            <- DescriptionValuesContractInMemory.make(bad).map(DescriptionValuesLive(_, bridge))
        s            <- g.survey(admin, shortcode, property, Set(checkedClass))
      } yield assertTrue(s.unconvertibleValues == Seq(badValue))
    },
    test("a refusal of the contract comes through unchanged") {
      for {
        property <- propertyOf(fx)
        g        <- gateway
        exit     <- g.moveToDescriptions(nonAdmin, shortcode, property).exit
      } yield assertTrue(exit.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[DescriptionValuesRefused]))
    },
    test("a write with an unknown outcome is still known as such after the contract") {
      val unknown = ZIO.fail(ContractFailure.unavailable(TriplestoreWriteOutcomeUnknownException()))
      val g       = DescriptionValuesLive(
        new DescriptionValuesContract {
          override def survey(
            caller: User,
            shortcode: Shortcode,
            property: PropertyIri,
            classes: Set[ResourceClassIri],
          ) =
            unknown
          override def convertPlainText(caller: User, shortcode: Shortcode, property: PropertyIri, batchSize: Int) =
            unknown
          override def moveToDescription(caller: User, shortcode: Shortcode, property: PropertyIri) = unknown
        },
        bridge,
      )
      for {
        property <- propertyOf(fx)
        failure  <- g.moveToDescriptions(admin, shortcode, property).flip
      } yield assertTrue(failure match {
        case e: DescriptionValuesUnavailableException => WriteFailure.of(e).contains(WriteFailure.OutcomeUnknown)
        case _: DescriptionValuesRefused              => false
      })
    },
  )
}
