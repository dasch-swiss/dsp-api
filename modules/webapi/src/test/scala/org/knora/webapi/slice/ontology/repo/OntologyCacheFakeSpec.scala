/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.junit.runner.RunWith
import zio.ZIO
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheFake
@RunWith(classOf[DspZTestJUnitRunner])
class OntologyCacheFakeSpec extends ZIOSpecDefault {
  val spec: Spec[Any, Throwable] = suite("OntologyCacheFake")(
    suite("with empty cache")(test("should return empty") {
      for {
        actual <- ZIO.serviceWithZIO[OntologyCache](_.getCacheData)
      } yield assertTrue(actual == OntologyCacheFake.emptyData)
    }).provide(OntologyCacheFake.emptyCache),
    suite("with empty cache when setting new data")(test("should return set cache") {
      val somePropertyIri = InternalIri("http://www.knora.org/ontology/knora-base#mappingHasXMLAttribute")
      for {
        someIri <- ZIO.serviceWithZIO[IriConverter](_.asInternalSmartIri(somePropertyIri))
        newData  = OntologyCacheFake.emptyData.copy(standoffProperties = Set(someIri))
        _       <- OntologyCacheFake.set(newData)
        actual  <- ZIO.serviceWithZIO[OntologyCache](_.getCacheData)
      } yield assertTrue(actual == newData)
    }).provide(OntologyCacheFake.emptyCache, IriConverter.layer, TestStringFormatter.layer),
  )
}
