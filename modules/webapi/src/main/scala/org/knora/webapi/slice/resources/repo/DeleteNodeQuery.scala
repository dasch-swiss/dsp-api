/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListIri
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

object DeleteNodeQuery {

  def deleteRootNode(nodeIri: ListIri, project: KnoraProject): Update =
    Update(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |
               |${deleteWithAllLevelsBelow(nodeIri, project)}""".render,
    )

  def deleteChildNode(nodeIri: ListIri, parentIri: ListIri, position: Int, project: KnoraProject): Update = {
    val parent = Iri.unsafeFrom(parentIri.value)
    Update(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |
               |${deleteWithAllLevelsBelow(nodeIri, project)} ;
               |
               |${SiblingPositions.shift(graphOf(project), parent, position + 1, None, -1)}""".render,
    )
  }

  private def graphOf(project: KnoraProject): Iri =
    Iri.unsafeFrom(ProjectService.projectDataNamedGraphV2(project).value)

  private def deleteWithAllLevelsBelow(nodeIri: ListIri, project: KnoraProject): Fragment = {
    val node = Iri.unsafeFrom(nodeIri.value)
    sparql"""|WITH ${graphOf(project)}
             |DELETE {
             |  ?node ?p ?o .
             |  ?parentNode knora-base:hasSubListNode $node .
             |}
             |WHERE {
             |  $node knora-base:hasSubListNode* ?node .
             |  ?node a knora-base:ListNode ;
             |    ?p ?o .
             |  OPTIONAL {
             |    ?parentNode knora-base:hasSubListNode $node .
             |  }
             |}"""
  }
}
