/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages

import org.junit.runner.RunWith
import zio.test.Spec
import zio.test.ZIOSpecDefault
import zio.test.assertTrue

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class SmartIrisSpec extends ZIOSpecDefault {

  private def nestedObjects(clazz: Class[?]): List[AnyRef] =
    clazz.getDeclaredClasses.toList
      .filter(_.getName.endsWith("$"))
      .flatMap(nested => nested.getField("MODULE$").get(null) :: nestedObjects(nested))

  private val constants: List[SmartIri] = {
    val enclosingClass = Class.forName(SmartIris.getClass.getName.stripSuffix("$"))
    (SmartIris :: nestedObjects(enclosingClass)).flatMap { obj =>
      obj.getClass.getDeclaredMethods.toList
        .filter(method => method.getReturnType == classOf[SmartIri] && method.getParameterCount == 0)
        .map(_.invoke(obj).asInstanceOf[SmartIri])
    }
  }

  private def isIndependentOfProjects(iri: SmartIri): Boolean =
    iri.isKnoraBuiltInDefinitionIri || (!iri.isKnoraDataIri && !iri.toString.contains("/ontology/"))

  override val spec: Spec[Any, Nothing] = suite("SmartIris")(
    test("reads the constants of all nested objects") {
      assertTrue(
        constants.contains(SmartIris.Rdf.Type),
        constants.contains(SmartIris.KnoraBase.IsDeleted),
        constants.contains(SmartIris.SalsahGui.External.GuiAttribute),
      )
    },
    test("contains no IRI of a project, which the StringFormatter without a hostname cannot convert to an API schema") {
      assertTrue(constants.filterNot(isIndependentOfProjects).isEmpty)
    },
  )
}
