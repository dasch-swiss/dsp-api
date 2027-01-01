/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.SparqlTimeout

object ResourcesWithDirectDescriptionQuery {

  /**
   * Selects the resources of the given resource classes that have a non-deleted `knora-base:hasDescription`
   * value of their own.
   */
  def build(dataGraph: Iri, resourceClasses: Seq[ClassIri]): Select = {
    val classes = Fragment.join(resourceClasses.map(c => sparql"$c"))
    Select(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |
               |SELECT DISTINCT ?res
               |WHERE {
               |  GRAPH $dataGraph {
               |    VALUES ?class { $classes }
               |    ?res rdf:type ?class ;
               |         knora-base:hasDescription ?description .
               |    FILTER NOT EXISTS { ?description knora-base:isDeleted true }
               |  }
               |}""".render,
      SparqlTimeout.Maintenance,
    )
  }
}
