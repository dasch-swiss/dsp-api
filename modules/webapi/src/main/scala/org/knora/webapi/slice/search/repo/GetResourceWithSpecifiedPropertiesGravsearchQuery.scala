/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.search.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.ResourceIri

object GetResourceWithSpecifiedPropertiesGravsearchQuery {

  def build(resourceIri: ResourceIri, propertyIris: Seq[PropertyIri]): String = {
    val propertyPatterns = propertyIris.zipWithIndex.map { (propertyIri, index) =>
      sparql"?resource ${Iri.unsafeFrom(propertyIri.toComplexSchema.toIri)} ${Variable(s"propertyObj$index")} ."
    }

    sparql"""|PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
             |
             |CONSTRUCT {
             |  ?resource knora-api:isMainResource true .
             |  ${propertyPatterns.joinLines}
             |} WHERE {
             |  BIND(${Iri.unsafeFrom(resourceIri.value)} AS ?resource)
             |  ?resource a knora-api:Resource .
             |  ${propertyPatterns.map(Fragments.optional).joinLines}
             |}""".render
  }
}
