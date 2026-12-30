/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.util
import zio.*

import java.time.Instant

import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo

object OntologyTestHelper {
  private val ontologyRepo                                                       = ZIO.serviceWithZIO[OntologyRepo]
  def lastModificationDate(ontologyIri: OntologyIri): RIO[OntologyRepo, Instant] =
    ontologyRepo(
      _.findById(ontologyIri)
        .someOrFail(IllegalStateException(s"Ontology $ontologyIri not found"))
        .map(_.metadata.lastModificationDate)
        .someOrFail(IllegalStateException(s"$ontologyIri has no last modification date")),
    ).orDie
}
