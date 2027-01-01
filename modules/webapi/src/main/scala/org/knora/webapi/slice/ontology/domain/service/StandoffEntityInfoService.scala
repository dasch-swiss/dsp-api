/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import zio.*

import scala.language.strictEquality

import dsp.errors.NotFoundException
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.DefinitionIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.repo.service.OntologyCache

trait StandoffEntityInfoService {
  def findStandoffEntities(
    classes: Set[ClassIri] = Set.empty,
    properties: Set[PropertyIri] = Set.empty,
  ): Task[EntityInfos]
}

final class StandoffEntityInfoServiceLive(ontologyCache: OntologyCache) extends StandoffEntityInfoService {

  override def findStandoffEntities(classes: Set[ClassIri], properties: Set[PropertyIri]): Task[EntityInfos] =
    for {
      cache       <- ontologyCache.getCacheData
      foundClasses = (for {
                       iri      <- classes
                       ontology <- cache.ontologies.get(iri.ontologyIri)
                       info     <- ontology.classes.get(iri) if info.isStandoffClass
                     } yield iri -> info).toMap
      foundProperties = (for {
                          iri      <- properties.filter(cache.standoffProperties.contains)
                          ontology <- cache.ontologies.get(iri.ontologyIri)
                          info     <- ontology.properties.get(iri)
                        } yield iri -> info).toMap
      _ <- failIfAny("classes", classes -- foundClasses.keySet)
      _ <- failIfAny("properties", properties -- foundProperties.keySet)
    } yield EntityInfos(foundClasses, foundProperties)

  private def failIfAny(kind: String, missing: Set[? <: DefinitionIri]): IO[NotFoundException, Unit] =
    ZIO
      .fail(NotFoundException(s"Some requested standoff $kind were not found: ${missing.mkString(", ")}"))
      .when(missing.nonEmpty)
      .unit
}

object StandoffEntityInfoServiceLive {
  val layer: URLayer[OntologyCache, StandoffEntityInfoService] = ZLayer.derive[StandoffEntityInfoServiceLive]
}
