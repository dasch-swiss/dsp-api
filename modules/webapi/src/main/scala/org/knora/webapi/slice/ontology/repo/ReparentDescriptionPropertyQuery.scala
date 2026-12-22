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
 * Makes a description property a sub-property of `knora-base:hasDescription` in place of `knora-base:hasValue`,
 * with the Richtext GUI element, leaving its labels, comments, other super-properties and cardinalities as they are.
 */
object ReparentDescriptionPropertyQuery {

  def build(propertyIri: PropertyIri, lastModificationDate: Instant): UIO[Update] =
    Clock.instant.map { now =>
      val ontology     = Iri.unsafeFrom(propertyIri.ontologyIri.toInternalSchema.toIri)
      val property     = Iri.unsafeFrom(propertyIri.toInternalSchema.toIri)
      val previousDate = Literal.dateTime(lastModificationDate)
      val currentDate  = Literal.dateTime(now)

      Update(
        sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                 |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
                 |PREFIX owl: <http://www.w3.org/2002/07/owl#>
                 |PREFIX salsah-gui: <http://www.knora.org/ontology/salsah-gui#>
                 |
                 |DELETE {
                 |  GRAPH $ontology {
                 |    $ontology knora-base:lastModificationDate $previousDate .
                 |    $property rdfs:subPropertyOf knora-base:hasValue .
                 |    $property salsah-gui:guiElement ?oldGuiElement .
                 |    $property salsah-gui:guiAttribute ?oldGuiAttribute .
                 |  }
                 |}
                 |INSERT {
                 |  GRAPH $ontology {
                 |    $ontology knora-base:lastModificationDate $currentDate .
                 |    $property rdfs:subPropertyOf knora-base:hasDescription ;
                 |      salsah-gui:guiElement salsah-gui:Richtext .
                 |  }
                 |}
                 |WHERE {
                 |  GRAPH $ontology {
                 |    $ontology a owl:Ontology ;
                 |      knora-base:lastModificationDate $previousDate .
                 |    FILTER EXISTS { $property a ?propertyType }
                 |    OPTIONAL { $property salsah-gui:guiElement ?oldGuiElement . }
                 |    OPTIONAL { $property salsah-gui:guiAttribute ?oldGuiAttribute . }
                 |  }
                 |}""".render,
      )
    }
}
