/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import scala.language.strictEquality

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask

object IsClassUsedInDataQuery {

  def build(classIri: ClassIri): Ask = {
    val resourceClass = Iri.unsafeFrom(classIri.value)
    Ask(
      sparql"""|PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
               |
               |ASK
               |WHERE {
               |  {
               |    ?resourceInstance a $resourceClass .
               |  } UNION {
               |    ?subClass rdfs:subClassOf* $resourceClass .
               |    ?resourceInstance a ?subClass .
               |  }
               |}""".render,
    )
  }
}
