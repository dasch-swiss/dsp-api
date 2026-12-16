/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import zio.*

import java.time.Instant

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

/**
 * Removes a description property from its ontology once its values have moved to `knora-base:hasDescription`:
 * every cardinality on it, then its definition. Unlike [[DeletePropertyQuery]] it does not check that nothing
 * refers to the property.
 */
object FoldDescriptionPropertyQuery {

  def build(propertyIri: PropertyIri, lastModificationDate: Instant): UIO[Update] =
    Clock.instant.map { now =>
      val ontology     = Iri.unsafeFrom(propertyIri.ontologyIri.toInternalSchema.toIri)
      val property     = Iri.unsafeFrom(propertyIri.toInternalSchema.toIri)
      val previousDate = Literal.dateTime(lastModificationDate)
      val currentDate  = Literal.dateTime(now)

      // The date bump must stay last: the operations before it match on the previous date.
      Update(
        sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                 |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
                 |PREFIX owl: <http://www.w3.org/2002/07/owl#>
                 |
                 |DELETE {
                 |  GRAPH $ontology {
                 |    ?class rdfs:subClassOf ?restriction .
                 |    ?restriction ?restrictionPred ?restrictionObj .
                 |  }
                 |}
                 |WHERE {
                 |  GRAPH $ontology {
                 |    $ontology a owl:Ontology ;
                 |      knora-base:lastModificationDate $previousDate .
                 |    ?class rdfs:subClassOf ?restriction .
                 |    ?restriction a owl:Restriction ;
                 |      owl:onProperty $property ;
                 |      ?restrictionPred ?restrictionObj .
                 |    FILTER ( isBlank(?restriction) )
                 |  }
                 |} ;
                 |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                 |PREFIX owl: <http://www.w3.org/2002/07/owl#>
                 |
                 |DELETE {
                 |  GRAPH $ontology {
                 |    $property ?propertyPred ?propertyObj .
                 |  }
                 |}
                 |WHERE {
                 |  GRAPH $ontology {
                 |    $ontology a owl:Ontology ;
                 |      knora-base:lastModificationDate $previousDate .
                 |    $property ?propertyPred ?propertyObj .
                 |  }
                 |} ;
                 |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                 |PREFIX owl: <http://www.w3.org/2002/07/owl#>
                 |
                 |DELETE {
                 |  GRAPH $ontology {
                 |    $ontology knora-base:lastModificationDate $previousDate .
                 |  }
                 |}
                 |INSERT {
                 |  GRAPH $ontology {
                 |    $ontology knora-base:lastModificationDate $currentDate .
                 |  }
                 |}
                 |WHERE {
                 |  GRAPH $ontology {
                 |    $ontology a owl:Ontology ;
                 |      knora-base:lastModificationDate $previousDate .
                 |  }
                 |}""".render,
      )
    }
}
