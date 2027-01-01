/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*

private[repo] object SiblingPositions {

  def shift(graph: Iri, parent: ValidIri, from: Int, to: Option[Int], by: Int): Fragment =
    sparql"""|WITH $graph
             |DELETE {
             |  ?sibling knora-base:listNodePosition ?position .
             |}
             |INSERT {
             |  ?sibling knora-base:listNodePosition ?shiftedPosition .
             |}
             |WHERE {
             |  $parent knora-base:hasSubListNode ?sibling .
             |  ?sibling knora-base:listNodePosition ?position .
             |  FILTER(?position >= ${Literal.int(from)})
             |  ${to.whenSome(last => sparql"FILTER(?position <= ${Literal.int(last)})")}
             |  BIND(?position + ${Literal.int(by)} AS ?shiftedPosition)
             |}"""
}
