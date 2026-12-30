/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.ontology.domain.service

import zio.*

import scala.language.strictEquality

import dsp.errors.BadRequestException
import dsp.errors.NotFoundException
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.responders.v2.ontology.OntologyHelpers
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.EntityIri
import org.knora.webapi.slice.common.iri.EntityName
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.api.ApiClass
import org.knora.webapi.slice.ontology.api.ApiOntologyRules
import org.knora.webapi.slice.ontology.api.ApiProperty
import org.knora.webapi.slice.ontology.api.OntologyResponse
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCache

final case class RequestedEntity(ontologyIri: OntologyIri, name: EntityName, apiIri: Option[ApiIri]) {
  def classIri: ClassIri        = ClassIri(ontologyIri, name)
  def propertyIri: PropertyIri  = PropertyIri(ontologyIri, name)
  override def toString: String = apiIri.fold(classIri.value)(_.value)
}

object RequestedEntity {
  def from(iri: String, converter: DefinitionIriConverter): Option[RequestedEntity] =
    converter.read(iri).toOption.collect { case ReadIri.Entity(ontologyIri, name, schema) =>
      RequestedEntity(ontologyIri, name, Option(schema).collect { case it: ApiV2Schema => ApiIri(iri, it) })
    }

  def internal(iri: EntityIri): RequestedEntity = RequestedEntity(iri.ontologyIri, iri.name, None)
}

type FoundClass    = ClassInfo | ApiClass
type FoundProperty = PropertyInfo | ApiProperty

final case class FoundEntities(
  classes: Map[RequestedEntity, FoundClass],
  properties: Map[RequestedEntity, FoundProperty],
) {
  def toResponse(ontology: Ontology, userLang: Option[String]): OntologyResponse = OntologyResponse(
    ontology = Ontology(
      metadata = ontology.metadata,
      classes = classes.values.collect { case it: ClassInfo => it.classIri -> it }.toMap,
      properties = properties.values.collect { case it: PropertyInfo => it.propertyIri -> it }.toMap,
    ),
    apiOnlyClasses = classes.values.collect { case it: ApiClass => it.iri -> it }.toMap,
    apiOnlyProperties = properties.values.collect { case it: ApiProperty => it.iri -> it }.toMap,
    userLang = userLang,
  )
}

final case class EntityInfos(classes: Map[ClassIri, ClassInfo], properties: Map[PropertyIri, PropertyInfo])

final case class OntologyCacheHelpers(ontologyCache: OntologyCache, converter: DefinitionIriConverter) {

  def getClassDefinitions(
    requested: Set[RequestedEntity],
    allLanguages: Boolean,
    requestingUser: User,
  ): Task[OntologyResponse] = for {
    ontologyIri <- singleOntology(requested)
    found       <- findEntities(classes = requested)
    ontology    <- findOntology(ontologyIri).someOrFail(NotFoundException(s"Ontology $ontologyIri not found"))
  } yield found.toResponse(ontology, Option.unless(allLanguages)(requestingUser.lang))

  def getPropertyDefinitions(
    requested: Set[RequestedEntity],
    allLanguages: Boolean,
    requestingUser: User,
  ): Task[OntologyResponse] = for {
    ontologyIri <- singleOntology(requested)
    ontology    <- findOntology(ontologyIri).someOrFail(
                  NotFoundException(s"Ontology not found: ${converter.write(ontologyIri, ApiV2Complex)}"),
                )
    found <- findEntities(properties = requested)
  } yield found.toResponse(ontology, Option.unless(allLanguages)(requestingUser.lang))

  private def singleOntology(requested: Set[RequestedEntity]): IO[BadRequestException, OntologyIri] =
    requested.map(_.ontologyIri).toList match {
      case List(ontologyIri) => ZIO.succeed(ontologyIri)
      case _                 => ZIO.fail(BadRequestException(s"Only one ontology may be queried per request"))
    }

  private def findOntology(ontologyIri: OntologyIri): UIO[Option[Ontology]] =
    ontologyCache.getCacheData.map(_.ontologies.get(ontologyIri))

  def findEntities(
    classes: Set[RequestedEntity] = Set.empty,
    properties: Set[RequestedEntity] = Set.empty,
  ): Task[FoundEntities] =
    for {
      cache          <- ontologyCache.getCacheData
      _              <- failIfAny(classes.filterNot(isInSchema) ++ properties.filterNot(isInSchema(_, cache)))
      foundClasses    = classes.flatMap(it => findClass(it, cache).map(it -> _)).toMap
      foundProperties = properties.flatMap(it => findProperty(it, cache).map(it -> _)).toMap
      _              <- failIfAny((classes -- foundClasses.keySet) ++ (properties -- foundProperties.keySet))
    } yield FoundEntities(foundClasses, foundProperties)

  def findInfos(
    classes: Set[ClassIri] = Set.empty,
    properties: Set[PropertyIri] = Set.empty,
  ): Task[EntityInfos] =
    findEntities(classes.map(RequestedEntity.internal(_)), properties.map(RequestedEntity.internal(_))).map(found =>
      EntityInfos(
        found.classes.values.collect { case it: ClassInfo => it.classIri -> it }.toMap,
        found.properties.values.collect { case it: PropertyInfo => it.propertyIri -> it }.toMap,
      ),
    )

  def isSubClass(subClass: ClassIri, superClass: ClassRef): Task[Boolean] =
    ontologyCache.getCacheData.flatMap(cache =>
      ZIO
        .fromOption(cache.classToSuperClassLookup.get(subClass))
        .mapBoth(_ => BadRequestException(s"Class $subClass not found"), _.contains(superClass)),
    )

  private def failIfAny(notFound: Set[RequestedEntity]): IO[NotFoundException, Unit] =
    ZIO
      .fail(NotFoundException(s"Some requested entities were not found: ${notFound.mkString(", ")}"))
      .when(notFound.nonEmpty)
      .unit

  private def isInSchema(requested: RequestedEntity): Boolean =
    requested.apiIri.forall { iri =>
      val rules = ApiOntologyRules.of(iri.schema)
      rules.externalClassesToAdd.contains(iri) || !rules.internalClassesToRemove.contains(requested.classIri)
    }

  private def isInSchema(requested: RequestedEntity, cache: OntologyCacheData): Boolean =
    requested.apiIri.forall { iri =>
      val rules = ApiOntologyRules.of(iri.schema)
      rules.externalPropertiesToAdd.contains(iri) ||
      !(rules.internalPropertiesToRemove.contains(requested.propertyIri) ||
        (iri.schema == ApiV2Simple && OntologyHelpers.isLinkValueProp(requested.propertyIri, cache)))
    }

  private def findClass(requested: RequestedEntity, cache: OntologyCacheData): Option[FoundClass] =
    requested.apiIri
      .flatMap(iri => ApiOntologyRules.of(iri.schema).externalClassesToAdd.get(iri))
      .orElse(cache.ontologies.get(requested.ontologyIri).flatMap(_.classes.get(requested.classIri)))

  private def findProperty(requested: RequestedEntity, cache: OntologyCacheData): Option[FoundProperty] =
    requested.apiIri
      .flatMap(iri => ApiOntologyRules.of(iri.schema).externalPropertiesToAdd.get(iri))
      .orElse(cache.ontologies.get(requested.ontologyIri).flatMap(_.properties.get(requested.propertyIri)))
}

object OntologyCacheHelpers {
  val layer = ZLayer.derive[OntologyCacheHelpers]
}
