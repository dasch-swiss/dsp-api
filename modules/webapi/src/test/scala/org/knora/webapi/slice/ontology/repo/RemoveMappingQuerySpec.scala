/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.apache.jena.update.UpdateFactory
import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.IriConversions.ConvertibleIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.common.KnoraIris.OntologyIri
import org.knora.webapi.slice.ontology.domain.model.OntologyMappingExternalIri

@RunWith(classOf[DspZTestJUnitRunner])
class RemoveMappingQuerySpec extends ZIOSpecDefault {

  private def canonical(query: String): String = {
    val update = UpdateFactory.create(query)
    update.getPrefixMapping.clearNsPrefixMap()
    update.toString
  }

  private implicit val sf: StringFormatter = TestStringFormatter.instance

  private val ontologyIri                       = OntologyIri.unsafeFrom("http://0.0.0.0:3333/ontology/0001/anything/v2".toSmartIri)
  private val classIri                          = ontologyIri.makeClass("Thing").smartIri
  private val propertyIri                       = ontologyIri.makeProperty("hasName").smartIri
  private val externalIri                       = OntologyMappingExternalIri.unsafeFrom("http://schema.org/Thing")
  private val propExtIri                        = OntologyMappingExternalIri.unsafeFrom("http://purl.org/dc/terms/title")
  override def spec: Spec[TestEnvironment, Any] = suite("RemoveMappingQuerySpec")(
    test("should produce the same UPDATE as the legacy builder") {
      val knownInstant = java.time.Instant.parse("2026-01-01T00:00:00Z")
      for {
        _      <- TestClock.setTime(knownInstant)
        update <- RemoveMappingQuery.build(ontologyIri, classIri, MappingPredicate.SubClassOf, externalIri)
      } yield assertTrue(
        canonical(update.sparql) == canonical(
          """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
            |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
            |PREFIX xsd: <http://www.w3.org/2001/XMLSchema#>
            |PREFIX anything: <http://www.knora.org/ontology/0001/anything#>
            |DELETE { GRAPH <http://www.knora.org/ontology/0001/anything> { anything:Thing rdfs:subClassOf <http://schema.org/Thing> .
            |<http://www.knora.org/ontology/0001/anything> knora-base:lastModificationDate ?oldDate . } }
            |INSERT { GRAPH <http://www.knora.org/ontology/0001/anything> { <http://www.knora.org/ontology/0001/anything> knora-base:lastModificationDate "2026-01-01T00:00:00Z"^^xsd:dateTime . } }
            |WHERE { OPTIONAL { <http://www.knora.org/ontology/0001/anything> knora-base:lastModificationDate ?oldDate . } }""".stripMargin,
        ),
      )
    },
    // -- SUBCLASSOF (class mappings) -------------------------------------------
    suite("rdfs:subClassOf predicate")(
      test("query contains the subClassOf triple in the DELETE clause") {
        for {
          update <- RemoveMappingQuery.build(ontologyIri, classIri, MappingPredicate.SubClassOf, externalIri)
        } yield assertTrue(
          update.sparql.contains("rdf-schema#subClassOf>"),
          update.sparql.contains("http://schema.org/Thing"),
        )
      },
      test("query rotates lastModificationDate (present in DELETE and INSERT)") {
        val knownInstant = java.time.Instant.parse("2026-01-01T00:00:00Z")
        for {
          _      <- TestClock.setTime(knownInstant)
          update <- RemoveMappingQuery.build(ontologyIri, classIri, MappingPredicate.SubClassOf, externalIri)
        } yield assertTrue(
          update.sparql.contains("knora-base:lastModificationDate"),
          update.sparql.contains(knownInstant.toString),
          // appears in both DELETE and INSERT
          update.sparql.indexOf("lastModificationDate") != update.sparql.lastIndexOf("lastModificationDate"),
        )
      },
      test("removed subClassOf triple does NOT appear in INSERT clause") {
        for {
          update <- RemoveMappingQuery.build(ontologyIri, classIri, MappingPredicate.SubClassOf, externalIri)
        } yield {
          val insertSection = update.sparql.substring(update.sparql.indexOf("INSERT"))
          assertTrue(!insertSection.contains("rdf-schema#subClassOf>"))
        }
      },
      test("removed triple is fully specified in DELETE (no variables for the subClassOf triple)") {
        for {
          update <- RemoveMappingQuery.build(ontologyIri, classIri, MappingPredicate.SubClassOf, externalIri)
        } yield {
          val sparql        = update.sparql
          val deleteSection = sparql.substring(sparql.indexOf("DELETE"), sparql.indexOf("INSERT"))
          assertTrue(
            deleteSection.contains("rdf-schema#subClassOf>"),
            deleteSection.contains("http://schema.org/Thing"),
            !deleteSection.contains("?externalIri"),
          )
        }
      },
    ),
    // -- SUBPROPERTYOF (property mappings) ------------------------------------
    suite("rdfs:subPropertyOf predicate")(
      test("query uses rdfs:subPropertyOf (not subClassOf)") {
        for {
          update <- RemoveMappingQuery.build(ontologyIri, propertyIri, MappingPredicate.SubPropertyOf, propExtIri)
        } yield assertTrue(
          update.sparql.contains("rdf-schema#subPropertyOf>"),
          !update.sparql.contains("rdf-schema#subClassOf>"),
        )
      },
      test("removed subPropertyOf triple does NOT appear in INSERT clause") {
        for {
          update <- RemoveMappingQuery.build(ontologyIri, propertyIri, MappingPredicate.SubPropertyOf, propExtIri)
        } yield {
          val insertSection = update.sparql.substring(update.sparql.indexOf("INSERT"))
          assertTrue(!insertSection.contains("rdf-schema#subPropertyOf>"))
        }
      },
      test("removed triple is fully specified in DELETE (no variables for the subPropertyOf triple)") {
        for {
          update <- RemoveMappingQuery.build(ontologyIri, propertyIri, MappingPredicate.SubPropertyOf, propExtIri)
        } yield {
          val sparql        = update.sparql
          val deleteSection = sparql.substring(sparql.indexOf("DELETE"), sparql.indexOf("INSERT"))
          assertTrue(
            deleteSection.contains("rdf-schema#subPropertyOf>"),
            deleteSection.contains("http://purl.org/dc/terms/title"),
            !deleteSection.contains("?externalIri"),
          )
        }
      },
    ),
    // -- Common structural checks ----------------------------------------------
    suite("common structural checks")(
      test("query uses OPTIONAL in WHERE clause (idempotent on missing lastModificationDate)") {
        for {
          update <- RemoveMappingQuery.build(ontologyIri, classIri, MappingPredicate.SubClassOf, externalIri)
        } yield assertTrue(update.sparql.contains("OPTIONAL"))
      },
      test("query targets the correct ontology graph") {
        for {
          update <- RemoveMappingQuery.build(ontologyIri, classIri, MappingPredicate.SubClassOf, externalIri)
        } yield assertTrue(update.sparql.contains("http://www.knora.org/ontology/0001/anything"))
      },
    ),
    suite("percent-encoded injection chars produce valid SPARQL output")(
      test("percent-encoded '|' (%7C) in mapping IRI succeeds") {
        val encodedIri = OntologyMappingExternalIri.unsafeFrom("http://example.org/Thing%7Cinjection")
        for {
          exit <- RemoveMappingQuery.build(ontologyIri, classIri, MappingPredicate.SubClassOf, encodedIri).exit
        } yield assertTrue(exit.isSuccess)
      },
      test("percent-encoded '}' (%7D) in mapping IRI succeeds") {
        val encodedIri = OntologyMappingExternalIri.unsafeFrom("http://example.org/Thing%7Dinjection")
        for {
          exit <- RemoveMappingQuery.build(ontologyIri, classIri, MappingPredicate.SubClassOf, encodedIri).exit
        } yield assertTrue(exit.isSuccess)
      },
    ),
  )
}
