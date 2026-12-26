/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select

object ResourcesUsingFileQuery {

  def build(internalFilename: String): Select = {
    val filename = Literal.string(internalFilename)
    Select(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |
               |SELECT DISTINCT ?resource
               |WHERE {
               |  ?fileValue knora-base:internalFilename $filename .
               |  ?currentFileValue knora-base:previousValue* ?fileValue .
               |  ?resource ?prop ?currentFileValue ;
               |    knora-base:attachedToProject ?project .
               |}""".render,
    )
  }
}
