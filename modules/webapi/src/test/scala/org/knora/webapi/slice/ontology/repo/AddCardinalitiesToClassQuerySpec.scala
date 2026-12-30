/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.apache.jena.update.UpdateFactory
import org.junit.runner.RunWith
import zio.test.*

import java.time.Instant

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.model.Cardinality

@RunWith(classOf[DspZTestJUnitRunner])
class AddCardinalitiesToClassQuerySpec extends ZIOSpecDefault {

  private def canonical(query: String): String = {
    val update = UpdateFactory.create(query)
    update.getPrefixMapping.clearNsPrefixMap()
    update.toString
  }

  private val testOntologyIri: OntologyIri =
    OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything")
  private val testClassIri =
    ClassIri.unsafeFrom(s"$testOntologyIri#TestClass")
  private val testLastModificationDate =
    Instant.parse("2023-08-01T10:30:00Z")
  private val testCurrentTime =
    Instant.parse("2023-08-02T12:00:00Z")

  override val spec: Spec[Any, Nothing] = suite("AddCardinalitiesToClassQuery")(
    test("should produce correct query with multiple cardinalities") {
      val cardinalities = Map[PropertyRef, KnoraCardinalityInfo](
        PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasText") ->
          OwlCardinality.KnoraCardinalityInfo(cardinality = Cardinality.ExactlyOne, guiOrder = Some(1)),
        PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasInteger") ->
          OwlCardinality.KnoraCardinalityInfo(cardinality = Cardinality.ZeroOrOne),
      )

      val actual = AddCardinalitiesToClassQuery.build(
        ontologyIri = testOntologyIri,
        classIri = testClassIri,
        cardinalitiesToAdd = cardinalities,
        lastModificationDate = testLastModificationDate,
        currentTime = testCurrentTime,
      )

      assertTrue(
        canonical(actual.sparql) == canonical(
          """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
            |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
            |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
            |PREFIX xsd: <http://www.w3.org/2001/XMLSchema#>
            |PREFIX owl: <http://www.w3.org/2002/07/owl#>
            |PREFIX anything: <http://www.knora.org/ontology/0001/anything#>
            |PREFIX salsah-gui: <http://www.knora.org/ontology/salsah-gui#>
            |DELETE { GRAPH <http://www.knora.org/ontology/0001/anything> { <http://www.knora.org/ontology/0001/anything> knora-base:lastModificationDate "2023-08-01T10:30:00Z"^^xsd:dateTime . } }
            |INSERT { GRAPH <http://www.knora.org/ontology/0001/anything> { <http://www.knora.org/ontology/0001/anything> knora-base:lastModificationDate "2023-08-02T12:00:00Z"^^xsd:dateTime .
            |anything:TestClass rdfs:subClassOf _:node1 .
            |_:node1 a owl:Restriction .
            |_:node1 owl:onProperty anything:hasText .
            |_:node1 owl:cardinality "1"^^xsd:nonNegativeInteger .
            |_:node1 salsah-gui:guiOrder "1"^^xsd:nonNegativeInteger .
            |anything:TestClass rdfs:subClassOf _:node2 .
            |_:node2 a owl:Restriction .
            |_:node2 owl:onProperty anything:hasInteger .
            |_:node2 owl:maxCardinality "1"^^xsd:nonNegativeInteger . } }
            |WHERE { GRAPH <http://www.knora.org/ontology/0001/anything> { <http://www.knora.org/ontology/0001/anything> a owl:Ontology ;
            |    knora-base:lastModificationDate "2023-08-01T10:30:00Z"^^xsd:dateTime .
            |anything:TestClass a owl:Class . } }""".stripMargin,
        ),
      )
    },
    test("should produce correct query with single cardinality without guiOrder") {
      val cardinalities = Map[PropertyRef, KnoraCardinalityInfo](
        PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasName") ->
          OwlCardinality.KnoraCardinalityInfo(cardinality = Cardinality.Unbounded),
      )

      val actual = AddCardinalitiesToClassQuery.build(
        ontologyIri = testOntologyIri,
        classIri = testClassIri,
        cardinalitiesToAdd = cardinalities,
        lastModificationDate = testLastModificationDate,
        currentTime = testCurrentTime,
      )

      assertTrue(
        canonical(actual.sparql) == canonical(
          """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
            |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
            |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
            |PREFIX xsd: <http://www.w3.org/2001/XMLSchema#>
            |PREFIX owl: <http://www.w3.org/2002/07/owl#>
            |PREFIX anything: <http://www.knora.org/ontology/0001/anything#>
            |PREFIX salsah-gui: <http://www.knora.org/ontology/salsah-gui#>
            |DELETE { GRAPH <http://www.knora.org/ontology/0001/anything> { <http://www.knora.org/ontology/0001/anything> knora-base:lastModificationDate "2023-08-01T10:30:00Z"^^xsd:dateTime . } }
            |INSERT { GRAPH <http://www.knora.org/ontology/0001/anything> { <http://www.knora.org/ontology/0001/anything> knora-base:lastModificationDate "2023-08-02T12:00:00Z"^^xsd:dateTime .
            |anything:TestClass rdfs:subClassOf _:node1 .
            |_:node1 a owl:Restriction .
            |_:node1 owl:onProperty anything:hasName .
            |_:node1 owl:minCardinality "0"^^xsd:nonNegativeInteger . } }
            |WHERE { GRAPH <http://www.knora.org/ontology/0001/anything> { <http://www.knora.org/ontology/0001/anything> a owl:Ontology ;
            |    knora-base:lastModificationDate "2023-08-01T10:30:00Z"^^xsd:dateTime .
            |anything:TestClass a owl:Class . } }""".stripMargin,
        ),
      )
    },
  )
}
