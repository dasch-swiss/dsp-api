/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.SparqlTimeout
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

object RemoveLinksToResourceQuery {

  private val linkValue = Variable("linkValue")

  private def removableLinkValue(target: ValidIri): Fragment =
    sparql"""|?linkValue rdf:object $target ;
             |  rdf:subject ?linkSource ;
             |  knora-base:isDeleted ?linkIsDeleted .
             |?linkSource ?linkValueProp ?linkValue ;
             |  knora-base:isDeleted ?linkSourceIsDeleted .
             |FILTER(?linkIsDeleted = true || ?linkSourceIsDeleted = true)"""

  def deletedTriples(target: ValidIri): Fragment =
    sparql"""|?linkValueVersion ?linkValuePred ?linkValueObj .
             |?linkSource ?linkValueProp ?linkValue ;
             |  ?directLinkProp $target ."""

  def matchedTriples(graph: Iri, target: ValidIri): Fragment =
    sparql"""|{
             |  GRAPH $graph {
             |    ${removableLinkValue(target)}
             |    ?linkValue knora-base:previousValue* ?linkValueVersion .
             |    ?linkValueVersion ?linkValuePred ?linkValueObj .
             |  }
             |} UNION {
             |  GRAPH $graph {
             |    ${removableLinkValue(target)}
             |    ${DirectLinkPatterns.directLinkOf(linkValue, target)}
             |    FILTER(?linkSourceIsDeleted = true || NOT EXISTS {
             |      ${DirectLinkPatterns.otherCurrentLinkValue(linkValue, target)}
             |    })
             |  }
             |}"""

  def selectMissingTargets(graph: Iri): Select =
    Select(
      sparql"""|PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |
               |SELECT ?target
               |WHERE {
               |  {
               |    SELECT DISTINCT ?target
               |    WHERE {
               |      GRAPH $graph { ?linkValue rdf:object ?target . }
               |    }
               |  }
               |  FILTER NOT EXISTS { GRAPH ?anyGraph { ?target ?targetPred ?targetObj . } }
               |}
               |ORDER BY ?target""".render,
      SparqlTimeout.Maintenance,
    )

  def selectRemovableLinkValues(graph: Iri, target: ValidIri): Select =
    Select(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |
               |SELECT ?linkSource ?linkValueProp ?linkValue (COUNT(?linkValueVersion) AS ?versions)
               |WHERE {
               |  GRAPH $graph {
               |    ${removableLinkValue(target)}
               |    ?linkValue knora-base:previousValue* ?linkValueVersion .
               |  }
               |}
               |GROUP BY ?linkSource ?linkValueProp ?linkValue
               |ORDER BY ?linkValue""".render,
    )

  def removeLinksToMissing(graph: Iri, target: ValidIri): Update =
    Update(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |
               |DELETE {
               |  GRAPH $graph {
               |    ${deletedTriples(target)}
               |  }
               |}
               |WHERE {
               |  ${matchedTriples(graph, target)}
               |  FILTER NOT EXISTS { GRAPH ?anyGraph { $target ?targetPred ?targetObj . } }
               |}""".render,
      SparqlTimeout.Maintenance,
    )
}
