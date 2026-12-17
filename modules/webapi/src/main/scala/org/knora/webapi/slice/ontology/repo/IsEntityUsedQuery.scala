/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask

object IsEntityUsedQuery {

  def build(
    entityIri: SmartIri,
    ignoreKnoraConstraints: Boolean = false,
    ignoreRdfSubjectAndObject: Boolean = false,
  ): Ask =
    Ask(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |
               |ASK
               |WHERE {
               |  ?s ?p ${Iri.unsafeFrom(entityIri.toInternalSchema.toIri)} .
               |  ${sparql"FILTER(!(?p = knora-base:subjectClassConstraint || ?p = knora-base:objectClassConstraint))"
          .when(ignoreKnoraConstraints)}
               |  ${sparql"FILTER(!(?p = rdf:subject || ?p = rdf:object))".when(ignoreRdfSubjectAndObject)}
               |}""".render,
    )
}
