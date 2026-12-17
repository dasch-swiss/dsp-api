/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask

object IsPropertyUsedInResourcesQuery {

  def build(propertyIri: PropertyIri, classIri: ResourceClassIri): Ask = {
    val property      = Iri.unsafeFrom(propertyIri.smartIri.toInternalSchema.toIri)
    val resourceClass = Iri.unsafeFrom(classIri.smartIri.toInternalSchema.toIri)
    Ask(
      sparql"""|PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
               |
               |ASK
               |WHERE {
               |  {
               |    ?s $property ?o ;
               |      a $resourceClass .
               |  } UNION {
               |    ?s $property ?o ;
               |      a ?class .
               |    ?class rdfs:subClassOf* $resourceClass .
               |  }
               |}""".render,
    )
  }
}
