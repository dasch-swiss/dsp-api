/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import java.time.Instant

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.SparqlTimeout
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

object MoveValuesToDescriptionQuery {

  /** Counts, as `?count`, the values of `property` that [[build]] would move. */
  def count(dataGraph: Iri, property: PropertyIri): Select =
    Select(
      sparql"""|SELECT (COUNT(DISTINCT ?value) AS ?count)
               |WHERE {
               |  GRAPH $dataGraph {
               |    ?res $property ?value .
               |  }
               |}""".render,
      SparqlTimeout.Maintenance,
    )

  /**
   * Moves every value of `property`, deleted ones included, to `knora-base:hasDescription` and stamps the
   * resources with `modifiedAt`. Each moved value's order becomes the resource's greatest existing description
   * order + 1 + its old order, so the moved values follow the resource's own descriptions. Nothing matches once
   * the values are moved, so a re-run changes nothing.
   */
  def build(dataGraph: Iri, property: PropertyIri, modifiedAt: Instant): Update = {
    val date = Literal.dateTime(modifiedAt)
    Update(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |
               |DELETE {
               |  GRAPH $dataGraph {
               |    ?res knora-base:lastModificationDate ?oldDate .
               |  }
               |}
               |INSERT {
               |  GRAPH $dataGraph {
               |    ?res knora-base:lastModificationDate $date .
               |  }
               |}
               |WHERE {
               |  GRAPH $dataGraph {
               |    ?res $property ?value .
               |    OPTIONAL { ?res knora-base:lastModificationDate ?oldDate }
               |  }
               |} ;
               |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |
               |DELETE {
               |  GRAPH $dataGraph {
               |    ?res $property ?value .
               |    ?value knora-base:valueHasOrder ?oldOrder .
               |  }
               |}
               |INSERT {
               |  GRAPH $dataGraph {
               |    ?res knora-base:hasDescription ?value .
               |    ?value knora-base:valueHasOrder ?newOrder .
               |  }
               |}
               |WHERE {
               |  GRAPH $dataGraph {
               |    ?res $property ?value .
               |    OPTIONAL { ?value knora-base:valueHasOrder ?oldOrder }
               |  }
               |  OPTIONAL {
               |    SELECT ?res (MAX(?order) AS ?maxOrder)
               |    WHERE {
               |      GRAPH $dataGraph {
               |        ?res knora-base:hasDescription ?description .
               |        ?description knora-base:valueHasOrder ?order .
               |      }
               |    }
               |    GROUP BY ?res
               |  }
               |  BIND(COALESCE(?maxOrder, -1) + 1 + COALESCE(?oldOrder, 0) AS ?newOrder)
               |}""".render,
      SparqlTimeout.Maintenance,
    )
  }
}
