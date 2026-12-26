/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.api

import zio.*

import scala.language.strictEquality

import dsp.errors.BadRequestException
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ApiRef
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.RequestedEntity

final case class ApiEntities(classes: Map[ApiRef, ApiClass], properties: Map[ApiIri, ApiProperty])

final class ApiEntityService(
  ontologyCacheHelpers: OntologyCacheHelpers,
  converter: DefinitionIriConverter,
  apiDefinitionMaker: ApiDefinitionMaker,
) {
  def findEntities(classes: Set[ApiIri] = Set.empty, properties: Set[ApiIri] = Set.empty): Task[ApiEntities] =
    for {
      requestedClasses    <- ZIO.foreach(classes)(requested)
      requestedProperties <- ZIO.foreach(properties)(requested)
      found               <- ontologyCacheHelpers.findEntities(requestedClasses.map(_._2), requestedProperties.map(_._2))
    } yield ApiEntities(
      classes = requestedClasses.map { (iri, requested) =>
        iri -> (found.classes(requested) match {
          case info: ClassInfo      => apiDefinitionMaker.makeClass(info, iri.schema)
          case definition: ApiClass => definition
        })
      }.toMap,
      properties = requestedProperties.map { (iri, requested) =>
        iri -> (found.properties(requested) match {
          case info: PropertyInfo      => apiDefinitionMaker.makeProperty(info, iri.schema)
          case definition: ApiProperty => definition
        })
      }.toMap,
    )

  private def requested(iri: ApiIri): IO[BadRequestException, (ApiIri, RequestedEntity)] =
    ZIO
      .fromOption(RequestedEntity.from(iri.value, converter))
      .mapBoth(_ => BadRequestException(s"<$iri> is not the IRI of an ontology entity"), iri -> _)
}

object ApiEntityService {
  val layer: URLayer[OntologyCacheHelpers & DefinitionIriConverter & ApiDefinitionMaker, ApiEntityService] =
    ZLayer.derive[ApiEntityService]
}
