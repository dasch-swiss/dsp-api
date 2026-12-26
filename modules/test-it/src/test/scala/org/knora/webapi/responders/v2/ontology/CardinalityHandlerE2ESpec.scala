/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2.ontology

import org.junit.runner.RunWith
import zio.ZIO
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.EntityName
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri

@RunWith(classOf[DspZTestJUnitRunner])
class CardinalityHandlerE2ESpec extends E2EZSpec {

  private val anything = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything")
  private val freetest = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/freetest")

  private val cardinalityHandler = ZIO.serviceWithZIO[CardinalityHandler]

  override val rdfDataObjects: List[RdfDataObject] = freetestRdfOntologyAndData ++ anythingRdfOntologyAndData

  override val e2eSpec: Spec[CardinalityHandler, Any] = suite("CardinalityHandler.isPropertyUsedInResources()")(
    test("detect that property is in use, when used in a resource") {
      val propertyIri = PropertyIri(freetest, EntityName.unsafeFrom("hasText"))
      val classIri    = ClassIri(freetest, EntityName.unsafeFrom("FreeTest"))
      cardinalityHandler(_.isPropertyUsedInResources(classIri, propertyIri))
        .map(isInUse => assertTrue(isInUse))
    },
    test("detect that property is not in use, when not used in a resource") {
      val propertyIri = PropertyIri(freetest, EntityName.unsafeFrom("hasText"))
      val classIri    = ClassIri(freetest, EntityName.unsafeFrom("FreeTestResourceClass"))
      cardinalityHandler(_.isPropertyUsedInResources(classIri, propertyIri))
        .map(isInUse => assertTrue(!isInUse))
    },
    test(
      "detect that property is not in use, " +
        "when not used in a resource of that class (even when used in another class)",
    ) {
      val propertyIri = PropertyIri(freetest, EntityName.unsafeFrom("hasIntegerProperty"))
      val classIri    = ClassIri(freetest, EntityName.unsafeFrom("FreeTest"))
      cardinalityHandler(_.isPropertyUsedInResources(classIri, propertyIri))
        .map(isInUse => assertTrue(!isInUse))
    },
    test("detect that link property is in use, when used in a resource") {
      val propertyIri = PropertyIri(anything, EntityName.unsafeFrom("isPartOfOtherThing"))
      val classIri    = ClassIri(anything, EntityName.unsafeFrom("Thing"))
      cardinalityHandler(_.isPropertyUsedInResources(classIri, propertyIri))
        .map(isInUse => assertTrue(isInUse))
    },
    test("detect that property is in use, when used in a resource of a subclass") {
      val propertyIri = PropertyIri(freetest, EntityName.unsafeFrom("hasDecimal"))
      val classIri    = ClassIri(freetest, EntityName.unsafeFrom("FreeTest"))
      cardinalityHandler(_.isPropertyUsedInResources(classIri, propertyIri))
        .map(isInUse => assertTrue(isInUse))
    },
  )
}
