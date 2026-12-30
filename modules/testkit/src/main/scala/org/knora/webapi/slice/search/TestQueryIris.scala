/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.search

import org.knora.webapi.messages.util.search.ConstructQuery
import org.knora.webapi.messages.util.search.gravsearch.GravsearchParser
import org.knora.webapi.slice.common.iri.ApiRef
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.DataIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter

object TestQueryIris {
  val converter: DefinitionIriConverter = DefinitionIriConverter("0.0.0.0:3333")

  def parseQuery(query: String): ConstructQuery[QueryIri] = GravsearchParser.parseQuery(query, converter)

  extension (iri: String) {
    def toQueryIri: QueryIri       = QueryIri.read(iri, converter).fold(msg => throw IllegalArgumentException(msg), identity)
    def toApiRef: ApiRef           = QueryIri.toApiRef(toQueryIri).get
    def toDataIri: DataIri         = DataIri.unsafeFrom(iri)
    def toClassRef: ClassRef       = ClassRef.unsafeFrom(iri)
    def toPropertyRef: PropertyRef = PropertyRef.unsafeFrom(iri)
  }
}
