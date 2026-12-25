/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import zio.*

import java.time.Instant

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.repo.OntologyLiteralFragments.cardinalityTriples
import org.knora.webapi.slice.ontology.repo.OntologyLiteralFragments.predicateTriples
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

object CreateClassQuery {

  def build(classDef: ClassDefinition, lastModificationDate: Instant): UIO[Update] = Clock.instant.map { now =>
    val ontologyIri  = classDef.classIri.ontologyIri
    val ontology     = Iri.unsafeFrom(ontologyIri.value)
    val classIri     = Iri.unsafeFrom(classDef.classIri.value)
    val previousDate = Literal.dateTime(lastModificationDate)
    val currentDate  = Literal.dateTime(now)

    Update(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
               |PREFIX xsd: <http://www.w3.org/2001/XMLSchema#>
               |PREFIX owl: <http://www.w3.org/2002/07/owl#>
               |PREFIX salsah-gui: <http://www.knora.org/ontology/salsah-gui#>
               |
               |DELETE {
               |  GRAPH $ontology {
               |    $ontology knora-base:lastModificationDate $previousDate .
               |  }
               |}
               |INSERT {
               |  GRAPH $ontology {
               |    $ontology knora-base:lastModificationDate $currentDate .
               |    ${classDef.subClassOf.toSeq
          .map(superClass => sparql"$classIri rdfs:subClassOf ${Iri.unsafeFrom(superClass.value)} .")
          .joinLines}
               |    ${predicateTriples(classIri, classDef.predicates.values)}
               |    ${cardinalityTriples(classIri, classDef.directCardinalities)}
               |  }
               |}
               |WHERE {
               |  GRAPH $ontology {
               |    $ontology a owl:Ontology ;
               |      knora-base:lastModificationDate $previousDate .
               |  }
               |  FILTER NOT EXISTS { $classIri a ?existingClassType . }
               |}""".render,
    )
  }
}
