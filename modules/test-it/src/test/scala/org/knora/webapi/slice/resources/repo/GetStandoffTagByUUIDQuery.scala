/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import java.util.UUID

import dsp.valueobjects.UuidUtil
import org.knora.sparqlbuilder.*
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select

object GetStandoffTagByUUIDQuery {
  def build(uuid: UUID): Select =
    Select(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |
               |SELECT DISTINCT ?standoffTag
               |WHERE {
               |  ?standoffTag knora-base:standoffTagHasUUID ${Literal.string(UuidUtil.base64Encode(uuid))} .
               |}""".render,
    )
}
