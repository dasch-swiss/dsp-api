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
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.domain.service.SmartIriBridge

final class SmartIriOntologyRepo(ontologyRepo: OntologyRepo, cache: SmartIriOntologyCache, bridge: SmartIriBridge) {

  def findById(ontologyIri: SmartIri): Task[Option[ReadOntologyV2]] =
    cache.getCacheData.map(_.ontologies.get(ontologyIri.toInternalSchema))

  def findAll(): Task[Chunk[ReadOntologyV2]] = cache.getCacheData.map(it => Chunk.fromIterable(it.ontologies.values))

  def findByProject(project: KnoraProject): Task[List[ReadOntologyV2]] = findByProject(project.id)

  def findByProject(projectIri: ProjectIri): Task[List[ReadOntologyV2]] =
    cache.getCacheData.map(_.ontologies.values.filter(_.projectIri.contains(projectIri)).toList)

  def findClassBy(classIri: ResourceClassIri): Task[Option[ReadClassInfoV2]] =
    cache.getCacheData.map(
      _.ontologies.get(classIri.ontologyIri.toInternalSchema).flatMap(_.classes.get(classIri.toInternalSchema)),
    )

  def findProperty(propertyIri: PropertyIri): Task[Option[ReadPropertyInfoV2]] =
    cache.getCacheData.map(
      _.ontologies.get(propertyIri.ontologyIri.toInternalSchema).flatMap(_.properties.get(propertyIri.toInternalSchema)),
    )

  def findAllSubclassesBy(classIri: ResourceClassIri): Task[List[ReadClassInfoV2]] =
    findClasses(classIri.smartIri, ontologyRepo.findAllSubclassesBy)

  def findDirectSubclassesBy(classIri: SmartIri): Task[List[ReadClassInfoV2]] =
    findClasses(classIri, ontologyRepo.findDirectSubclassesBy)

  private def findClasses(
    smartIri: SmartIri,
    find: ClassIri => Task[List[ClassInfo]],
  ): Task[List[ReadClassInfoV2]] =
    bridge
      .toClassIri(smartIri)
      .fold(_ => ZIO.succeed(List.empty), find)
      .flatMap(infos => cache.getCacheData.map(view => infos.flatMap(it => view.classes.get(it.classIri))))
}

object SmartIriOntologyRepo {
  val layer: URLayer[OntologyRepo & SmartIriOntologyCache & SmartIriBridge, SmartIriOntologyRepo] =
    ZLayer.derive[SmartIriOntologyRepo]
}
