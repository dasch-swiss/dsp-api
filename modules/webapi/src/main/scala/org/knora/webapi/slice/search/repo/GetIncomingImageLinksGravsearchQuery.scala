/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.search.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.ResourceIri

object GetIncomingImageLinksGravsearchQuery {

  def build(resourceIri: ResourceIri): String =
    sparql"""|PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
             |
             |CONSTRUCT {
             |  ?resource knora-api:isMainResource true .
             |  ?representation knora-api:isPartOf ?resource ;
             |    knora-api:hasStillImageFileValue ?fileValue .
             |} WHERE {
             |  BIND(${Iri.unsafeFrom(resourceIri.value)} AS ?resource)
             |  ?resource a knora-api:Resource .
             |  ?representation knora-api:isPartOf ?resource ;
             |    a knora-api:StillImageRepresentation ;
             |    knora-api:hasStillImageFileValue ?fileValue .
             |}""".render
}
