/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.ontology.smartiri

import zio.*

import scala.language.strictEquality

import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadOntologyV2
import org.knora.webapi.slice.ontology.domain.service.SmartIriBridge
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCache

final case class SmartIriOntologyCacheData(
  ontologies: Map[SmartIri, ReadOntologyV2],
  standoffProperties: Set[SmartIri],
)

final class SmartIriOntologyCache(
  ontologyCache: OntologyCache,
  bridge: SmartIriBridge,
  latest: Ref.Synchronized[Option[(OntologyCacheData, SmartIriOntologyCacheData)]],
) {

  def getCacheData: Task[SmartIriOntologyCacheData] =
    ontologyCache.getCacheData.flatMap { data =>
      latest.get.flatMap {
        case Some((source, view)) if source eq data => ZIO.succeed(view)
        case _                                      =>
          latest.modifyZIO {
            case current @ Some((source, view)) if source eq data => ZIO.succeed((view, current))
            case _                                                => ZIO.attempt(convert(data)).map(view => (view, Some((data, view))))
          }
      }
    }

  private def convert(data: OntologyCacheData): SmartIriOntologyCacheData = {
    val definitions = SmartIriDefinitions(bridge)
    import definitions.iri
    SmartIriOntologyCacheData(
      ontologies = data.ontologies.map((ontologyIri, ontology) => iri(ontologyIri) -> definitions.ontology(ontology)),
      standoffProperties = data.standoffProperties.map(iri),
    )
  }
}

object SmartIriOntologyCache {
  val layer: URLayer[OntologyCache & SmartIriBridge, SmartIriOntologyCache] = ZLayer.fromZIO(
    for {
      cache  <- ZIO.service[OntologyCache]
      bridge <- ZIO.service[SmartIriBridge]
      latest <- Ref.Synchronized.make(Option.empty[(OntologyCacheData, SmartIriOntologyCacheData)])
    } yield SmartIriOntologyCache(cache, bridge, latest),
  )
}
