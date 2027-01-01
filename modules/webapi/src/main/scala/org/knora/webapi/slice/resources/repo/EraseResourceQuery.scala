/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.api.admin.model.Project
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

object EraseResourceQuery {

  /**
   * Every data pattern is scoped to the project's data graph; only the class-hierarchy patterns, whose triples live
   * in the ontology graphs, are not. Matched over the union of all graphs, this WHERE takes seconds even for a small
   * resource, and the triplestore holds its single write lock while an update's WHERE is evaluated.
   */
  def build(project: Project, resourceIri: ResourceIri): Update = {
    val graph = Iri.unsafeFrom(ProjectService.projectDataNamedGraphV2(project).value)
    Update(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
               |
               |DELETE {
               |  GRAPH $graph {
               |    $resourceIri ?resourcePred ?resourceObj .
               |    ?value ?valuePred ?valueObj .
               |    ?standoff ?standoffPred ?standoffObj .
               |    ${RemoveLinksToResourceQuery.deletedTriples(resourceIri)}
               |  }
               |}
               |WHERE {
               |  GRAPH $graph {
               |    $resourceIri a ?resourceClass .
               |  }
               |  ?resourceClass rdfs:subClassOf* knora-base:Resource .
               |  {
               |    GRAPH $graph {
               |      $resourceIri ?resourcePred ?resourceObj .
               |    }
               |  } UNION {
               |    GRAPH $graph {
               |      $resourceIri ?valueProp ?currentValue .
               |      ?currentValue a ?currentValueClass .
               |      ?currentValue knora-base:previousValue* ?value .
               |      ?value ?valuePred ?valueObj .
               |    }
               |    ?currentValueClass rdfs:subClassOf* knora-base:Value .
               |  } UNION {
               |    GRAPH $graph {
               |      $resourceIri ?valueProp ?currentTextValue .
               |      ?currentTextValue a knora-base:TextValue ;
               |        knora-base:previousValue* ?textValue .
               |      ?textValue knora-base:valueHasStandoff ?standoff .
               |      ?standoff ?standoffPred ?standoffObj .
               |    }
               |  } UNION
               |  ${RemoveLinksToResourceQuery.matchedTriples(graph, resourceIri)}
               |}""".render,
    )
  }
}
