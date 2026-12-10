/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.apache.jena.update.UpdateFactory
import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.slice.admin.domain.model.KnoraProject.*
import org.knora.webapi.slice.api.admin.model.Project
import org.knora.webapi.slice.common.ResourceIri

@RunWith(classOf[DspZTestJUnitRunner])
class EraseResourceQuerySpec extends ZIOSpecDefault {

  private def canonical(query: String): String = {
    val update = UpdateFactory.create(query)
    update.getPrefixMapping.clearNsPrefixMap()
    update.toString
  }

  private val testProject = Project(
    ProjectIri.unsafeFrom("http://rdfh.ch/projects/0001"),
    Shortname.unsafeFrom("anything"),
    Shortcode.unsafeFrom("0001"),
    None,
    Seq(StringLiteralV2.from("Test project")),
    List.empty,
    None,
    Seq.empty,
    SelfJoin.CannotJoin,
    Set.empty,
    Set.empty,
  )

  private val resourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/thing_with_history")

  override def spec: Spec[TestEnvironment, Any] = suite("EraseResourceQuery")(
    test("build should produce the expected SPARQL query") {
      val actual = EraseResourceQuery.build(testProject, resourceIri).sparql
      assertTrue(
        canonical(actual) == canonical(
          """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
            |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
            |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
            |DELETE { GRAPH <http://www.knora.org/data/0001/anything> { <http://rdfh.ch/0001/thing_with_history> ?resourcePred ?resourceObj .
            |?value ?valuePred ?valueObj .
            |?standoff ?standoffPred ?standoffObj . } }
            |WHERE { GRAPH <http://www.knora.org/data/0001/anything> { <http://rdfh.ch/0001/thing_with_history> a ?resourceClass . }
            |?resourceClass rdfs:subClassOf* knora-base:Resource .
            |{ GRAPH <http://www.knora.org/data/0001/anything> { <http://rdfh.ch/0001/thing_with_history> ?resourcePred ?resourceObj . } }
            |UNION { GRAPH <http://www.knora.org/data/0001/anything> { <http://rdfh.ch/0001/thing_with_history> ?valueProp ?currentValue .
            |?currentValue a ?currentValueClass .
            |?currentValue knora-base:previousValue* ?value .
            |?value ?valuePred ?valueObj . }
            |?currentValueClass rdfs:subClassOf* knora-base:Value . }
            |UNION { GRAPH <http://www.knora.org/data/0001/anything> { <http://rdfh.ch/0001/thing_with_history> ?valueProp ?currentTextValue .
            |?currentTextValue a knora-base:TextValue ;
            |    knora-base:previousValue* ?textValue .
            |?textValue knora-base:valueHasStandoff ?standoff .
            |?standoff ?standoffPred ?standoffObj . } } }""".stripMargin,
        ),
      )
    },
  )
}
