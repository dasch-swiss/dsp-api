/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.apache.jena.update.UpdateFactory
import org.junit.runner.RunWith
import zio.*
import zio.test.*

import java.time.Instant

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.IriConversions.ConvertibleIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.api.v2.ontologies.LastModificationDate
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri

@RunWith(classOf[DspZTestJUnitRunner])
class DeleteClassCommentsQuerySpec extends ZIOSpecDefault {

  private def canonical(query: String): String = {
    val update = UpdateFactory.create(query)
    update.getPrefixMapping.clearNsPrefixMap()
    update.toString
  }

  private implicit val sf: StringFormatter = TestStringFormatter.instance

  private val testClassIri = ResourceClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing".toSmartIri)
  private val testLmd      = LastModificationDate.from(Instant.parse("2024-01-15T10:30:00Z"))

  override def spec: Spec[TestEnvironment, Any] = suite("DeleteClassCommentsQuerySpec")(
    test("should produce correct query for class comments deletion") {
      for {
        query   <- DeleteClassCommentsQuery.build(testClassIri, testLmd)
        actual   = query
        instant <- Clock.instant
      } yield assertTrue(
        canonical(actual) == canonical(
          s"""PREFIX xsd: <http://www.w3.org/2001/XMLSchema#>
             |PREFIX owl: <http://www.w3.org/2002/07/owl#>
             |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
             |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |PREFIX anything: <http://www.knora.org/ontology/0001/anything#>
             |DELETE { GRAPH <http://www.knora.org/ontology/0001/anything> { anything:Thing rdfs:comment ?comments .
             |<http://www.knora.org/ontology/0001/anything> knora-base:lastModificationDate "2024-01-15T10:30:00Z"^^xsd:dateTime . } }
             |INSERT { GRAPH <http://www.knora.org/ontology/0001/anything> { <http://www.knora.org/ontology/0001/anything> knora-base:lastModificationDate "$instant"^^xsd:dateTime . } }
             |WHERE { GRAPH <http://www.knora.org/ontology/0001/anything> { <http://www.knora.org/ontology/0001/anything> a owl:Ontology ;
             |    knora-base:lastModificationDate "2024-01-15T10:30:00Z"^^xsd:dateTime .
             |anything:Thing rdfs:comment ?comments . } }""".stripMargin,
        ),
      )
    },
    test("should produce correct query for different ontology") {
      val differentClassIri =
        ResourceClassIri.unsafeFrom("http://www.knora.org/ontology/0803/incunabula#Book".toSmartIri)
      val differentLmd = LastModificationDate.from(Instant.parse("2024-06-20T14:45:30Z"))

      for {
        query   <- DeleteClassCommentsQuery.build(differentClassIri, differentLmd)
        actual   = query
        instant <- Clock.instant
      } yield assertTrue(
        canonical(actual) == canonical(
          s"""PREFIX xsd: <http://www.w3.org/2001/XMLSchema#>
             |PREFIX owl: <http://www.w3.org/2002/07/owl#>
             |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
             |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |PREFIX incunabula: <http://www.knora.org/ontology/0803/incunabula#>
             |DELETE { GRAPH <http://www.knora.org/ontology/0803/incunabula> { incunabula:Book rdfs:comment ?comments .
             |<http://www.knora.org/ontology/0803/incunabula> knora-base:lastModificationDate "2024-06-20T14:45:30Z"^^xsd:dateTime . } }
             |INSERT { GRAPH <http://www.knora.org/ontology/0803/incunabula> { <http://www.knora.org/ontology/0803/incunabula> knora-base:lastModificationDate "$instant"^^xsd:dateTime . } }
             |WHERE { GRAPH <http://www.knora.org/ontology/0803/incunabula> { <http://www.knora.org/ontology/0803/incunabula> a owl:Ontology ;
             |    knora-base:lastModificationDate "2024-06-20T14:45:30Z"^^xsd:dateTime .
             |incunabula:Book rdfs:comment ?comments . } }""".stripMargin,
        ),
      )
    },
    test("should produce correct query with different last modification date") {
      val differentLmd = LastModificationDate.from(Instant.parse("2025-03-10T08:15:45Z"))

      for {
        query   <- DeleteClassCommentsQuery.build(testClassIri, differentLmd)
        actual   = query
        instant <- Clock.instant
      } yield assertTrue(
        canonical(actual) == canonical(
          s"""PREFIX xsd: <http://www.w3.org/2001/XMLSchema#>
             |PREFIX owl: <http://www.w3.org/2002/07/owl#>
             |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
             |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |PREFIX anything: <http://www.knora.org/ontology/0001/anything#>
             |DELETE { GRAPH <http://www.knora.org/ontology/0001/anything> { anything:Thing rdfs:comment ?comments .
             |<http://www.knora.org/ontology/0001/anything> knora-base:lastModificationDate "2025-03-10T08:15:45Z"^^xsd:dateTime . } }
             |INSERT { GRAPH <http://www.knora.org/ontology/0001/anything> { <http://www.knora.org/ontology/0001/anything> knora-base:lastModificationDate "$instant"^^xsd:dateTime . } }
             |WHERE { GRAPH <http://www.knora.org/ontology/0001/anything> { <http://www.knora.org/ontology/0001/anything> a owl:Ontology ;
             |    knora-base:lastModificationDate "2025-03-10T08:15:45Z"^^xsd:dateTime .
             |anything:Thing rdfs:comment ?comments . } }""".stripMargin,
        ),
      )
    },
  )
}
