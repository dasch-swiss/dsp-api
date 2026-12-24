/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.apache.jena.query.DatasetFactory
import org.apache.jena.update.UpdateAction
import org.apache.jena.update.UpdateFactory
import org.junit.runner.RunWith
import zio.*
import zio.test.*

import java.time.Instant
import scala.jdk.CollectionConverters.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.IriConversions.ConvertibleIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.common.KnoraIris.OntologyIri
import org.knora.webapi.slice.common.KnoraIris.PropertyIri

@RunWith(classOf[DspZTestJUnitRunner])
class ReparentDescriptionPropertyQuerySpec extends ZIOSpecDefault {

  private given StringFormatter = TestStringFormatter.instance

  private val graphIri              = "http://www.knora.org/ontology/0001/anything"
  private val property: PropertyIri =
    OntologyIri.unsafeFrom("http://0.0.0.0:3333/ontology/0001/anything/v2".toSmartIri).makeProperty("hasNote")
  private val lmd = Instant.parse("2023-08-01T10:30:00Z")

  private val ontologyData =
    s"""PREFIX kb: <http://www.knora.org/ontology/knora-base#>
       |PREFIX owl: <http://www.w3.org/2002/07/owl#>
       |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
       |PREFIX sg: <http://www.knora.org/ontology/salsah-gui#>
       |PREFIX a: <http://www.knora.org/ontology/0001/anything#>
       |INSERT DATA { GRAPH <$graphIri> {
       |  <$graphIri> a owl:Ontology ; kb:lastModificationDate "2023-08-01T10:30:00Z"^^<http://www.w3.org/2001/XMLSchema#dateTime> .
       |  a:hasNote a owl:DatatypeProperty ; rdfs:label "note" ; rdfs:subPropertyOf kb:hasValue , <http://schema.org/description> ;
       |    sg:guiElement sg:Textarea ; sg:guiAttribute "rows=3" .
       |  a:hasOther a owl:DatatypeProperty .
       |  a:Thing a owl:Class ;
       |    rdfs:subClassOf [ a owl:Restriction ; owl:onProperty a:hasNote ; owl:maxCardinality 1 ; sg:guiOrder 1 ] ,
       |                    [ a owl:Restriction ; owl:onProperty a:hasOther ; owl:minCardinality 1 ; sg:guiOrder 2 ] .
       |} }""".stripMargin

  private def seeded = {
    val ds = DatasetFactory.create()
    UpdateAction.parseExecute(ontologyData, ds)
    ds
  }

  override def spec: Spec[TestEnvironment & Scope, Any] = suite("ReparentDescriptionPropertyQuerySpec")(
    test("renders one operation") {
      ReparentDescriptionPropertyQuery.build(property, lmd).map { update =>
        assertTrue(
          UpdateFactory.create(update.sparql).getOperations.size == 1,
          update.sparql.contains("rdfs:subPropertyOf knora-base:hasDescription"),
          update.sparql.contains("salsah-gui:guiElement salsah-gui:Richtext"),
        )
      }
    },
    test("replaces hasValue by hasDescription, swaps the GUI element, drops the attributes and keeps the rest") {
      ReparentDescriptionPropertyQuery.build(property, lmd).map { update =>
        val ds = seeded
        UpdateAction.parseExecute(update.sparql, ds)
        val m                   = ds.getNamedModel(graphIri)
        def p(s: String)        = m.createProperty(s)
        val note                = m.createResource("http://www.knora.org/ontology/0001/anything#hasNote")
        def objects(pr: String) = m.listObjectsOfProperty(note, p(pr)).asScala.map(_.toString).toSet
        assertTrue(
          objects("http://www.w3.org/2000/01/rdf-schema#subPropertyOf") ==
            Set(
              "http://www.knora.org/ontology/knora-base#hasDescription",
              "http://schema.org/description",
            ),
          objects("http://www.knora.org/ontology/salsah-gui#guiElement") ==
            Set("http://www.knora.org/ontology/salsah-gui#Richtext"),
          objects("http://www.knora.org/ontology/salsah-gui#guiAttribute").isEmpty,
          objects("http://www.w3.org/2000/01/rdf-schema#label") == Set("note"),
          m.listStatements(null, p("http://www.w3.org/2002/07/owl#onProperty"), null).toList.size == 2,
          m.contains(
            m.createResource(graphIri),
            p("http://www.knora.org/ontology/knora-base#lastModificationDate"),
            m.createTypedLiteral(Instant.EPOCH.toString, "http://www.w3.org/2001/XMLSchema#dateTime"),
          ),
        )
      }
    },
    test("changes nothing when the previous date is stale") {
      ReparentDescriptionPropertyQuery
        .build(property, Instant.parse("2020-01-01T00:00:00Z"))
        .map { update =>
          val ds = seeded
          UpdateAction.parseExecute(update.sparql, ds)
          assertTrue(ds.getNamedModel(graphIri).isIsomorphicWith(seeded.getNamedModel(graphIri)))
        }
    },
  )
}
