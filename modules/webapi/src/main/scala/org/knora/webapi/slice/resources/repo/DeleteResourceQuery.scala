/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import java.time.Instant

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.api.admin.model.Project
import org.knora.webapi.slice.common.ResourceIri

object DeleteResourceQuery {

  def build(
    project: Project,
    resourceIri: ResourceIri,
    maybeDeleteComment: Option[String],
    currentTime: Instant,
    requestingUser: UserIri,
  ): String = {
    val dataGraph     = Iri.unsafeFrom(ProjectService.projectDataNamedGraphV2(project).value)
    val deletionDate  = Literal.dateTime(currentTime)
    val deleteComment = maybeDeleteComment.map(Literal.string)

    sparql"""|PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
              |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
              |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
              |
              |DELETE {
              |  GRAPH $dataGraph {
              |    $resourceIri knora-base:lastModificationDate ?resourceLastModificationDate .
              |    $resourceIri knora-base:isDeleted false .
              |  }
              |}
              |INSERT {
              |  GRAPH $dataGraph {
              |    $resourceIri knora-base:isDeleted true .
              |    $resourceIri knora-base:deletedBy $requestingUser .
              |    $resourceIri knora-base:deleteDate $deletionDate .
              |    ${deleteComment.whenSome(comment => sparql"$resourceIri knora-base:deleteComment $comment .")}
              |    $resourceIri knora-base:lastModificationDate $deletionDate .
              |  }
              |}
              |WHERE {
              |  $resourceIri rdf:type ?resourceClass .
              |  $resourceIri knora-base:isDeleted false .
              |  ?resourceClass rdfs:subClassOf* knora-base:Resource .
              |  OPTIONAL {
              |    $resourceIri knora-base:lastModificationDate ?resourceLastModificationDate .
              |  }
              |}""".render
  }
}
