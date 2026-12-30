/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.v2.responder.ontologymessages

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.InternalSchema
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.SmartIris
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.store.triplestoremessages.SmartIriLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2

@RunWith(classOf[DspZTestJUnitRunner])
class PropertyInfoContentV2Spec extends ZIOSpecDefault {

  private val list        = "http://rdfh.ch/lists/0001/treeList"
  private val hasListItem =
    TestStringFormatter.instance.toSmartIri("http://www.knora.org/ontology/0001/anything#hasListItem")

  private def property(objectType: SmartIri, guiAttributes: String*) =
    PropertyInfoContentV2(
      propertyIri = hasListItem,
      predicates = Seq(
        PredicateInfoV2(SmartIris.KnoraBase.ObjectClassConstraint, Seq(SmartIriLiteralV2(objectType))),
        PredicateInfoV2(SmartIris.SalsahGui.GuiAttribute, guiAttributes.map(StringLiteralV2.from)),
      ).map(predicate => predicate.predicateIri -> predicate).toMap,
      subPropertyOf = Set(hasListItem),
      ontologySchema = InternalSchema,
    )

  override val spec = suite("PropertyInfoContentV2.listRootNode should")(
    test("be the list in the `hlist` attribute, whatever the other attributes") {
      assertTrue(
        property(SmartIris.KnoraBase.ListValue, "size=5", s"hlist=<$list>").listRootNode.contains(list),
      )
    },
    test("be empty if the property has no `hlist` attribute of its own") {
      assertTrue(property(SmartIris.KnoraBase.ListValue, "size=5").listRootNode.isEmpty)
    },
    test("be empty if the property is not for list values") {
      assertTrue(property(SmartIris.KnoraBase.TextValue, s"hlist=<$list>").listRootNode.isEmpty)
    },
  )
}
