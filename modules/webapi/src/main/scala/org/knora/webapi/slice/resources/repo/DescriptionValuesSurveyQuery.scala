/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.SparqlTimeout

object DescriptionValuesSurveyQuery {

  /**
   * Selects every value of `property` in the project data graph: the current values and, through
   * `knora-base:previousValue`, their earlier versions. Per value it returns `?value`, `?isCurrent`,
   * `?isDeleted`, `?type` and, when present, `?mapping`; a plain-text value (`knora-base:TextValue` without a
   * mapping) also returns its `?string`.
   */
  def build(dataGraph: Iri, property: PropertyIri): Select =
    Select(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |
               |SELECT DISTINCT ?value ?isCurrent ?isDeleted ?type ?mapping ?string
               |WHERE {
               |  GRAPH $dataGraph {
               |    {
               |      ?res $property ?value .
               |      BIND(true AS ?isCurrent)
               |    } UNION {
               |      ?res $property ?current .
               |      ?current knora-base:previousValue+ ?value .
               |      BIND(false AS ?isCurrent)
               |    }
               |    ?value rdf:type ?type .
               |    OPTIONAL { ?value knora-base:isDeleted ?deletedFlag }
               |    OPTIONAL { ?value knora-base:valueHasMapping ?mapping }
               |    OPTIONAL {
               |      ?value knora-base:valueHasString ?string .
               |      FILTER ( ?type = knora-base:TextValue && !BOUND(?mapping) )
               |    }
               |    BIND(COALESCE(?deletedFlag, false) AS ?isDeleted)
               |  }
               |}""".render,
      SparqlTimeout.Maintenance,
    )
}
