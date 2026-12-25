/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.ontology.smartiri

import zio.*

import scala.language.strictEquality

import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadClassInfoV2
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadOntologyV2
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadPropertyInfoV2
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.service.SmartIriBridge
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCache

final case class SmartIriOntologyCacheData(
  ontologies: Map[SmartIri, ReadOntologyV2],
  classes: Map[ClassIri, ReadClassInfoV2],
  properties: Map[PropertyIri, ReadPropertyInfoV2],
  classToSuperClassLookup: Map[SmartIri, Seq[SmartIri]],
  classToSubclassLookup: Map[SmartIri, Set[SmartIri]],
  superPropertyOfRelations: Map[SmartIri, Set[SmartIri]],
  classDefinedInOntology: Map[SmartIri, SmartIri],
  propertyDefinedInOntology: Map[SmartIri, SmartIri],
  entityDefinedInOntology: Map[SmartIri, SmartIri],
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
    val ontologies =
      data.ontologies.map((ontologyIri, ontology) => iri(ontologyIri) -> definitions.ontology(ontology))
    SmartIriOntologyCacheData(
      ontologies = ontologies,
      classes = data.ontologies.values
        .flatMap(it => it.classes.keys.map(cls => cls -> ontologies(iri(it.ontologyIri)).classes(iri(cls))))
        .toMap,
      properties = data.ontologies.values
        .flatMap(it => it.properties.keys.map(prop => prop -> ontologies(iri(it.ontologyIri)).properties(iri(prop))))
        .toMap,
      classToSuperClassLookup =
        data.classToSuperClassLookup.map((cls, superClasses) => iri(cls) -> superClasses.map(iri)),
      classToSubclassLookup = data.classToSubclassLookup.map((cls, subclasses) => iri(cls) -> subclasses.map(iri)),
      superPropertyOfRelations =
        data.superPropertyOfRelations.map((property, subProperties) => iri(property) -> subProperties.map(iri)),
      classDefinedInOntology = data.classDefinedInOntology.map((cls, ontologyIri) => iri(cls) -> iri(ontologyIri)),
      propertyDefinedInOntology =
        data.propertyDefinedInOntology.map((property, ontologyIri) => iri(property) -> iri(ontologyIri)),
      entityDefinedInOntology =
        data.entityDefinedInOntology.map((entity, ontologyIri) => iri(entity) -> iri(ontologyIri)),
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
