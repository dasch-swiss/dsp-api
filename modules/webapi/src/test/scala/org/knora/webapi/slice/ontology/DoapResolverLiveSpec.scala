/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology

import org.junit.runner.RunWith
import zio.Exit
import zio.test.*

import dsp.errors.BadRequestException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris

@RunWith(classOf[DspZTestJUnitRunner])
class DoapResolverLiveSpec extends ZIOSpecDefault {

  private val resolver = DoapResolverLive(null, null, TestDefinitionIris.requestIris)
  private val project  = TestDataFactory.someProject
  private val user     = TestDataFactory.User.rootUser
  private val thing    = "http://www.knora.org/ontology/0001/anything#Thing"
  private val resource = "http://rdfh.ch/0001/a-thing"

  override def spec = suite("DoapResolverLive")(
    test("names the IRI that is not a resource class") {
      for {
        forResource <- resolver.resourceDoap(project, user, resource).exit
        forValue    <- resolver.valueDoap(project, user, resource, s"$thing#hasText").exit
        expected     = Exit.fail(BadRequestException(s"Invalid resource class IRI: $resource"))
      } yield assertTrue(forResource == expected, forValue == expected)
    },
    test("names the IRI that is not a property") {
      for {
        exit <- resolver.valueDoap(project, user, thing, resource).exit
      } yield assertTrue(exit == Exit.fail(BadRequestException(s"Invalid property IRI: $resource")))
    },
  )
}
