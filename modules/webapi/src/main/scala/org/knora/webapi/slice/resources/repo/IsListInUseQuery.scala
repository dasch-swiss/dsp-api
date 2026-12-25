/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask

object IsListInUseQuery {

  def build(listIri: ListIri): Ask = {
    val list = Iri.unsafeFrom(listIri.value)
    Ask(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX salsah-gui: <http://www.knora.org/ontology/salsah-gui#>
               |
               |ASK
               |WHERE {
               |  {
               |    $list knora-base:hasSubListNode* ?node .
               |    ?value knora-base:valueHasListNode ?node .
               |  } UNION {
               |    $list knora-base:hasSubListNode* ?node .
               |    BIND(CONCAT("hlist=<", STR(?node), ">") AS ?guiAttribute)
               |    ?property salsah-gui:guiAttribute ?guiAttribute .
               |  }
               |}""".render,
    )
  }
}
