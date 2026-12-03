/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.SparqlTimeout

/** The queries of the permission-set consistency check; they scan the same data graphs as the backfill. */
object PermissionSetConsistencyQuery {

  import PermissionSetBackfillQuery.dataGraphsOnly
  import PermissionSetBackfillQuery.hasLink
  import PermissionSetBackfillQuery.hasPermissions

  /** Every distinct pair of a literal and the set it is linked to (`?literal`, `?set`). */
  val selectPairs: Select =
    Select(
      sparql"""|SELECT DISTINCT ?literal ?set
               |WHERE {
               |  GRAPH ?g { ?o $hasPermissions ?literal . ?o $hasLink ?set }
               |  $dataGraphsOnly
               |}""".render,
      SparqlTimeout.PermissionSetBackfill,
    )

  /** The objects with a literal but no link (`?withoutLink`) and with a link but no literal (`?withoutLiteral`). */
  val countOneSided: Select =
    Select(
      sparql"""|SELECT ?withoutLink ?withoutLiteral
               |WHERE {
               |  {
               |    SELECT (COUNT(DISTINCT ?o) AS ?withoutLink)
               |    WHERE {
               |      GRAPH ?g { ?o $hasPermissions ?p }
               |      $dataGraphsOnly
               |      FILTER NOT EXISTS { GRAPH ?g { ?o $hasLink ?x } }
               |    }
               |  }
               |  {
               |    SELECT (COUNT(DISTINCT ?o) AS ?withoutLiteral)
               |    WHERE {
               |      GRAPH ?g { ?o $hasLink ?s }
               |      $dataGraphsOnly
               |      FILTER NOT EXISTS { GRAPH ?g { ?o $hasPermissions ?x } }
               |    }
               |  }
               |}""".render,
      SparqlTimeout.PermissionSetBackfill,
    )
}
