/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask

object ListNodeExistsQuery {

  def anyNodeExists(listIri: ListIri): Ask =
    Ask(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |
               |ASK
               |WHERE {
               |  ${Iri.unsafeFrom(listIri.value)} a knora-base:ListNode .
               |}""".render,
    )

  def rootNodeExists(listIri: ListIri): Ask =
    Ask(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |
               |ASK
               |WHERE {
               |  ${Iri.unsafeFrom(listIri.value)} a knora-base:ListNode ;
               |    knora-base:isRootNode true .
               |}""".render,
    )

  def nodeExistsInBranch(nodeIri: ListIri, branchIri: ListIri): Ask =
    Ask(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |
               |ASK
               |WHERE {
               |  ${Iri.unsafeFrom(nodeIri.value)} ^knora-base:hasSubListNode* ${Iri.unsafeFrom(branchIri.value)} .
               |}""".render,
    )
}
