/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import scala.language.strictEquality

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select

object GetResourcesByClassInProjectPrequery {

  def build(
    projectIri: ProjectIri,
    resourceClassIri: ClassIri,
    maybeOrderByProperty: Option[PropertyIri],
    maybeOrderByValuePredicate: Option[PropertyIri],
    offset: Int,
    limit: Int,
  ): Select =
    // When ordering is requested, the OPTIONAL block binds the resource's lowest value for the
    // order-by property (the inner FILTER NOT EXISTS rules out any smaller one), and the query is
    // ordered by that literal first. The inner group braces are inert: NOT EXISTS substitutes the
    // outer bindings before evaluating.
    Select(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |
               |SELECT DISTINCT ?resource
               |WHERE {
               |  ?resource knora-base:attachedToProject $projectIri ;
               |    rdf:type $resourceClassIri .
               |  FILTER NOT EXISTS { ?resource knora-base:isDeleted true . }
               |  ${maybeOrderByProperty.whenSome { orderByProperty =>
          val valuePred = maybeOrderByValuePredicate.get
          sparql"""|OPTIONAL {
                   |  ?resource $orderByProperty ?orderByValue .
                   |  ?orderByValue $valuePred ?orderByValueLiteral .
                   |  FILTER NOT EXISTS {
                   |    ?resource $orderByProperty ?otherOrderByValue .
                   |    {
                   |      ?otherOrderByValue $valuePred ?otherOrderByValueLiteral .
                   |      FILTER(?otherOrderByValueLiteral < ?orderByValueLiteral)
                   |    }
                   |  }
                   |}"""
        }}
               |}
               |ORDER BY ${maybeOrderByProperty.fold(sparql"ASC(?resource)")(_ =>
          sparql"ASC(?orderByValueLiteral) ASC(?resource)",
        )}
               |OFFSET ${Literal.int(offset)}
               |LIMIT ${Literal.int(limit)}""".render,
    )
}
