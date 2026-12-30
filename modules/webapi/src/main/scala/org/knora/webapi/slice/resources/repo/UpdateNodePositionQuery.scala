/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListIri
import org.knora.webapi.slice.admin.domain.model.ListProperties.Position
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

object UpdateNodePositionQuery {

  def build(
    project: KnoraProject,
    nodeIri: ListIri,
    parentIri: ListIri,
    currentPosition: Int,
    newPosition: Position,
  ): Update = {
    val graph         = Iri.unsafeFrom(ProjectService.projectDataNamedGraphV2(project).value)
    val node          = Iri.unsafeFrom(nodeIri.value)
    val parent        = Iri.unsafeFrom(parentIri.value)
    val position      = newPosition.value
    val shiftSiblings =
      if (currentPosition < position) SiblingPositions.shift(graph, parent, currentPosition + 1, Some(position), -1)
      else SiblingPositions.shift(graph, parent, position, Some(currentPosition - 1), 1)
    Update(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |
               |$shiftSiblings ;
               |
               |WITH $graph
               |DELETE {
               |  $node knora-base:listNodePosition ?o .
               |}
               |INSERT {
               |  $node knora-base:listNodePosition ${Literal.int(position)} .
               |}
               |WHERE {
               |  $node a knora-base:ListNode ;
               |    knora-base:listNodePosition ?o .
               |}""".render,
    )
  }

  def buildForNewParent(
    project: KnoraProject,
    nodeIri: ListIri,
    currentParentIri: ListIri,
    newParentIri: ListIri,
    freedPosition: Option[Int],
    newPosition: Position,
  ): Update = {
    val graph         = Iri.unsafeFrom(ProjectService.projectDataNamedGraphV2(project).value)
    val node          = Iri.unsafeFrom(nodeIri.value)
    val currentParent = Iri.unsafeFrom(currentParentIri.value)
    val newParent     = Iri.unsafeFrom(newParentIri.value)
    val position      = newPosition.value
    Update(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |
               |${freedPosition.whenSome(freed =>
          sparql"${SiblingPositions.shift(graph, currentParent, freed + 1, None, -1)} ;",
        )}
               |
               |${SiblingPositions.shift(graph, newParent, position, None, 1)} ;
               |
               |WITH $graph
               |DELETE {
               |  $currentParent knora-base:hasSubListNode $node .
               |  $node knora-base:listNodePosition ?o .
               |}
               |INSERT {
               |  $newParent knora-base:hasSubListNode $node .
               |  $node knora-base:listNodePosition ${Literal.int(position)} .
               |}
               |WHERE {
               |  $currentParent knora-base:hasSubListNode $node .
               |  $node a knora-base:ListNode ;
               |    knora-base:listNodePosition ?o .
               |}""".render,
    )
  }
}
