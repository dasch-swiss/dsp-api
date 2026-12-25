/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import org.junit.runner.RunWith
import zio.*
import zio.test.*
import zio.test.Assertion.failsWithA

import dsp.errors.BadRequestException
import dsp.errors.NotFoundException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.ontology.smartiri.SmartIriOntologyRepo

@RunWith(classOf[DspZTestJUnitRunner])
class ResourceUtilV2Spec extends E2EZSpec {

  private val resourceUtil = ZIO.serviceWithZIO[ResourceUtilV2]

  override val rdfDataObjects: List[RdfDataObject] = List(anythingRdfData)

  private def property(name: String) =
    ZIO.serviceWithZIO[SmartIriOntologyRepo](
      _.findProperty(PropertyIri.unsafeFrom(s"http://www.knora.org/ontology/0001/anything#$name".toSmartIri))
        .someOrFail(new AssertionError(s"$name not found"))
        .map(_.entityInfoContent),
    )

  private def checkListNode(node: String, properties: String*) =
    ZIO
      .foreach(properties)(property)
      .flatMap(infos => resourceUtil(_.checkListNode(s"http://rdfh.ch/lists/0001/$node", infos)))

  override val e2eSpec = suite("ResourceUtil")(
    suite("checkListNode should")(
      test("accept a node of the list that the property names") {
        checkListNode("otherTreeList01", "hasOtherListItem").as(assertCompletes)
      },
      test("accept a node on a lower level of the list") {
        checkListNode("treeList10", "hasListItem").as(assertCompletes)
      },
      test("accept any node for a property that names no list") {
        checkListNode("otherTreeList01", "hasText").as(assertCompletes)
      },
      test("refuse a node of another list") {
        checkListNode("otherTreeList01", "hasListItem").exit.map(assert(_)(failsWithA[BadRequestException]))
      },
      test("refuse a node that belongs to the list of only one of the properties") {
        checkListNode("otherTreeList01", "hasOtherListItem", "hasListItem").exit
          .map(assert(_)(failsWithA[BadRequestException]))
      },
      test("refuse a root node, also of the list that the property names") {
        checkListNode("otherTreeList", "hasOtherListItem").exit.map(assert(_)(failsWithA[BadRequestException]))
      },
      test("not find a nonexistent node") {
        checkListNode("otherTreeList77", "hasOtherListItem").exit.map(assert(_)(failsWithA[NotFoundException]))
      },
      test("refuse a malformed node IRI") {
        checkListNode("a b", "hasOtherListItem").exit.map(assert(_)(failsWithA[BadRequestException]))
      },
    ),
  )
}
