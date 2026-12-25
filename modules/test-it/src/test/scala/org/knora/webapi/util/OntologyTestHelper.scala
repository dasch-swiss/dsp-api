/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.util
import zio.*

import java.time.Instant

import org.knora.webapi.slice.common.KnoraIris.OntologyIri
import org.knora.webapi.slice.ontology.smartiri.SmartIriOntologyRepo

object OntologyTestHelper {
  private val ontologyRepo                                                               = ZIO.serviceWithZIO[SmartIriOntologyRepo]
  def lastModificationDate(ontologyIri: OntologyIri): RIO[SmartIriOntologyRepo, Instant] =
    ontologyRepo(
      _.findById(ontologyIri.smartIri)
        .someOrFail(IllegalStateException(s"Ontology $ontologyIri not found"))
        .map(_.ontologyMetadata.lastModificationDate)
        .someOrFail(IllegalStateException(s"$ontologyIri has no last modification date")),
    ).orDie
}
