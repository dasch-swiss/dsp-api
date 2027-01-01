/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.apache.jena.query.DatasetFactory
import org.apache.jena.rdf.model.Model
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
class FoldDescriptionPropertyQuerySpec extends ZIOSpecDefault {

  private given StringFormatter = TestStringFormatter.instance

  private val graphIri              = "http://www.knora.org/ontology/0001/anything"
  private val property: PropertyIri =
    OntologyIri.unsafeFrom("http://0.0.0.0:3333/ontology/0001/anything/v2".toSmartIri).makeProperty("hasNote")
  private val date = Instant.parse("2023-08-01T10:30:00Z")
  private val lmd  = date

  private val ontologyData =
    s"""PREFIX kb: <http://www.knora.org/ontology/knora-base#>
       |PREFIX owl: <http://www.w3.org/2002/07/owl#>
       |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
       |PREFIX sg: <http://www.knora.org/ontology/salsah-gui#>
       |PREFIX a: <http://www.knora.org/ontology/0001/anything#>
       |INSERT DATA { GRAPH <$graphIri> {
       |  <$graphIri> a owl:Ontology ; kb:lastModificationDate "2023-08-01T10:30:00Z"^^<http://www.w3.org/2001/XMLSchema#dateTime> .
       |  a:hasNote a owl:DatatypeProperty ; rdfs:label "note" ; sg:guiElement sg:Textarea ; sg:guiAttribute "rows=3" .
       |  a:hasOther a owl:DatatypeProperty .
       |  a:Thing a owl:Class ;
       |    rdfs:subClassOf [ a owl:Restriction ; owl:onProperty a:hasNote ; owl:maxCardinality 1 ; sg:guiOrder 1 ] ,
       |                    [ a owl:Restriction ; owl:onProperty a:hasOther ; owl:minCardinality 1 ; sg:guiOrder 2 ] .
       |  a:Named a owl:Restriction ; owl:onProperty a:hasNote .
       |  a:Other a owl:Class ; rdfs:subClassOf a:Named .
       |} }""".stripMargin

  private def seeded = {
    val ds = DatasetFactory.create()
    UpdateAction.parseExecute(ontologyData, ds)
    ds
  }

  private def mentions(m: Model, iri: String): Boolean =
    m.listStatements().asScala.exists { s =>
      s.getSubject.toString == iri || s.getPredicate.toString == iri || s.getObject.toString == iri
    }

  override def spec: Spec[TestEnvironment & Scope, Any] = suite("FoldDescriptionPropertyQuerySpec")(
    test("renders three operations with the date bump last") {
      FoldDescriptionPropertyQuery.build(property, lmd).map { update =>
        val ops = UpdateFactory.create(update.sparql).getOperations
        assertTrue(
          ops.size == 3,
          update.sparql.contains("FILTER ( isBlank(?restriction) )"),
          update.sparql.lastIndexOf("lastModificationDate") > update.sparql.indexOf("?propertyPred"),
        )
      }
    },
    test("removes the property's restriction and definition and bumps the date") {
      FoldDescriptionPropertyQuery.build(property, lmd).map { update =>
        val ds = seeded
        UpdateAction.parseExecute(update.sparql, ds)
        val m = ds.getNamedModel(graphIri)
        assertTrue(
          !m.listStatements(
            null,
            m.createProperty("http://www.w3.org/2002/07/owl#onProperty"),
            m.createResource("http://www.knora.org/ontology/0001/anything#hasNote"),
          ).toList
            .asScala
            .exists(_.getSubject.isAnon),
          m.contains(
            m.createResource("http://www.knora.org/ontology/0001/anything#Named"),
            null,
            null: org.apache.jena.rdf.model.RDFNode,
          ),
          !m.contains(
            m.createResource("http://www.knora.org/ontology/0001/anything#hasNote"),
            null,
            null: org.apache.jena.rdf.model.RDFNode,
          ),
          mentions(m, "http://www.knora.org/ontology/0001/anything#hasOther"),
          m.listStatements(null, m.createProperty("http://www.w3.org/2000/01/rdf-schema#subClassOf"), null)
            .toList
            .size == 2,
          m.listStatements(m.createResource("http://www.knora.org/ontology/0001/anything#Thing"), null, null)
            .toList
            .size == 2,
          m.contains(
            m.createResource(graphIri),
            m.createProperty("http://www.knora.org/ontology/knora-base#lastModificationDate"),
            m.createTypedLiteral(Instant.EPOCH.toString, "http://www.w3.org/2001/XMLSchema#dateTime"),
          ),
          m.listStatements(null, m.createProperty("http://www.knora.org/ontology/salsah-gui#guiOrder"), null)
            .toList
            .size == 1,
        )
      }
    },
    test("changes nothing when the previous date is stale") {
      FoldDescriptionPropertyQuery
        .build(property, Instant.parse("2020-01-01T00:00:00Z"))
        .map { update =>
          val ds = seeded
          UpdateAction.parseExecute(update.sparql, ds)
          assertTrue(ds.getNamedModel(graphIri).isIsomorphicWith(seeded.getNamedModel(graphIri)))
        }
    },
  )
}
