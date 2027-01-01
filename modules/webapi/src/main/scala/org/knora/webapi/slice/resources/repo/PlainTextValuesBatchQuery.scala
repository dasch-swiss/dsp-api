/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.SparqlTimeout

object PlainTextValuesBatchQuery {

  /**
   * Selects up to `limit` plain-text values of `property`, current values and earlier versions, deleted ones
   * included. A plain-text value is a `knora-base:TextValue` without a mapping, whatever its
   * `knora-base:hasTextValueType` says. Converted values drop out of the result, so repeated calls drain it.
   */
  def build(dataGraph: Iri, property: PropertyIri, limit: Int): Select =
    Select(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |
               |SELECT DISTINCT ?value ?string ?language ?comment
               |WHERE {
               |  GRAPH $dataGraph {
               |    {
               |      ?res $property ?value .
               |    } UNION {
               |      ?res $property ?current .
               |      ?current knora-base:previousValue+ ?value .
               |    }
               |    ?value a knora-base:TextValue ;
               |           knora-base:valueHasString ?string .
               |    FILTER NOT EXISTS { ?value knora-base:valueHasMapping ?mapping }
               |    OPTIONAL { ?value knora-base:valueHasLanguage ?language }
               |    OPTIONAL { ?value knora-base:valueHasComment ?comment }
               |  }
               |}
               |ORDER BY ?value
               |LIMIT ${Literal.int(limit)}""".render,
      SparqlTimeout.Maintenance,
    )
}
