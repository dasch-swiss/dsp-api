/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.ontology.repo.service

import zio.*

import scala.annotation.tailrec
import scala.language.strictEquality

import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.domain.model.RepresentationClass
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData

final case class OntologyRepoLive(private val ontologyCache: OntologyCache) extends OntologyRepo {

  private def fromCache[A](f: OntologyCacheData => A): Task[A] = ontologyCache.getCacheData.map(f)

  override def findById(ontologyIri: OntologyIri): Task[Option[Ontology]] = fromCache(_.ontologies.get(ontologyIri))

  override def findAll(): Task[Chunk[Ontology]] = fromCache(cache => Chunk.fromIterable(cache.ontologies.values))

  override def findByProject(projectIri: ProjectIri): Task[List[Ontology]] =
    fromCache(_.ontologies.values.filter(_.projectIri.contains(projectIri)).toList)

  override def findClassBy(classIri: ClassIri): Task[Option[ClassInfo]] = fromCache(findClassBy(classIri, _))

  private def findClassBy(classIri: ClassIri, cache: OntologyCacheData): Option[ClassInfo] =
    cache.ontologies.get(classIri.ontologyIri).flatMap(_.classes.get(classIri))

  override def findDirectSubclassesBy(classIri: ClassIri): Task[List[ClassInfo]] =
    fromCache(findDirectSubclassesBy(classIri, _))

  private def findDirectSubclassesBy(classIri: ClassIri, cache: OntologyCacheData): List[ClassInfo] =
    cache.ontologies.values.flatMap(_.classes.values.filter(_.allBaseClasses.exists(_ == classIri))).toList

  override def findAllSubclassesBy(classIri: ClassIri): Task[List[ClassInfo]] =
    fromCache(cache => findRelatives(List(classIri), List.empty, findDirectSubclassesBy(_, cache)))

  override def findDirectSuperClassesBy(classIri: ClassIri): Task[List[ClassInfo]] =
    fromCache(findDirectSuperClassesBy(classIri, _))

  private def findDirectSuperClassesBy(classIri: ClassIri, cache: OntologyCacheData): List[ClassInfo] =
    findClassBy(classIri, cache).toList
      .flatMap(_.allBaseClasses)
      .collect { case baseClass: ClassIri => baseClass }
      .flatMap(findClassBy(_, cache))

  override def findAllSuperClassesBy(classIri: ClassIri): Task[List[ClassInfo]] =
    fromCache(cache => findRelatives(List(classIri), List.empty, findDirectSuperClassesBy(_, cache)))

  override def findAllSuperClassesBy(classIris: List[ClassIri], upToClass: ClassIri): Task[List[ClassInfo]] =
    fromCache { cache =>
      findRelatives(
        classIris,
        List.empty,
        findDirectSuperClassesBy(_, cache).filter(_.classIri != upToClass),
      ).distinct
    }

  @tailrec
  private def findRelatives(
    classIris: List[ClassIri],
    acc: List[ClassInfo],
    findDirect: ClassIri => List[ClassInfo],
  ): List[ClassInfo] =
    classIris.flatMap(findDirect).filterNot(it => classIris.exists(_ == it.classIri)) match {
      case Nil       => acc
      case relatives => findRelatives(relatives.map(_.classIri), acc ::: relatives, findDirect)
    }

  override def findRepresentationClass(classIri: ClassIri): Task[RepresentationClass] =
    findAllSuperClassesBy(classIri).map(
      _.map(_.classIri)
        .flatMap(RepresentationClass.from)
        .headOption
        .getOrElse(RepresentationClass.WithoutRepresentation),
    )

  override def findProperty(propertyIri: PropertyIri): Task[Option[PropertyInfo]] =
    fromCache(_.ontologies.get(propertyIri.ontologyIri).flatMap(_.properties.get(propertyIri)))
}

object OntologyRepoLive {
  val layer: URLayer[OntologyCache, OntologyRepoLive] = ZLayer.fromFunction(OntologyRepoLive.apply)
}
