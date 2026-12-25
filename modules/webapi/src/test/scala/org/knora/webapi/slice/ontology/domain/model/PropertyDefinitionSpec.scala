/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.model

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.PropertyIri

@RunWith(classOf[DspZTestJUnitRunner])
class PropertyDefinitionSpec extends ZIOSpecDefault {

  private val list        = "http://rdfh.ch/lists/0001/treeList"
  private val hasListItem = PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasListItem")

  private def property(objectType: ClassIri, guiAttributes: String*) =
    PropertyDefinition(
      propertyIri = hasListItem,
      predicates = Seq(
        Predicate(KnownIris.KnoraBase.ObjectClassConstraint, Seq(IriObject(objectType))),
        Predicate(KnownIris.SalsahGui.GuiAttribute, guiAttributes.map(StringLiteralV2.from)),
      ).map(predicate => predicate.predicateIri -> predicate).toMap,
    )

  override val spec = suite("PropertyDefinition.listRootNode should")(
    test("be the list in the `hlist` attribute, whatever the other attributes") {
      assertTrue(property(KnownIris.KnoraBase.ListValue, "size=5", s"hlist=<$list>").listRootNode.contains(list))
    },
    test("be empty if the property has no `hlist` attribute of its own") {
      assertTrue(property(KnownIris.KnoraBase.ListValue, "size=5").listRootNode.isEmpty)
    },
    test("be empty if the property is not for list values") {
      assertTrue(property(KnownIris.KnoraBase.TextValue, s"hlist=<$list>").listRootNode.isEmpty)
    },
  )
}
