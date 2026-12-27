/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import scala.language.strictEquality

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.iri.EntityRef
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask

object IsEntityUsedQuery {

  def build(
    entityIri: EntityRef,
    ignoreRdfSubjectAndObject: Boolean = false,
  ): Ask =
    Ask(
      sparql"""|PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |
               |ASK
               |WHERE {
               |  ?s ?p ${Iri.unsafeFrom(entityIri.value)} .
               |  ${sparql"FILTER(!(?p = rdf:subject || ?p = rdf:object))".when(ignoreRdfSubjectAndObject)}
               |}""".render,
    )
}
