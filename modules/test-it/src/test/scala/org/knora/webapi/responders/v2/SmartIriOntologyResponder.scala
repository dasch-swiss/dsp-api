/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import eu.timepit.refined.types.string.NonEmptyString
import zio.*

import java.time.Instant
import java.util.UUID

import dsp.errors.BadRequestException
import dsp.valueobjects.Schema
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.InternalSchema
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.store.triplestoremessages.BooleanLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.LanguageTaggedStringLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.SmartIriLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.v2.responder.CanDoResponseV2
import org.knora.webapi.messages.v2.responder.SuccessResponseV2
import org.knora.webapi.messages.v2.responder.ontologymessages.ClassInfoContentV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OntologyMetadataV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.messages.v2.responder.ontologymessages.PredicateInfoV2
import org.knora.webapi.messages.v2.responder.ontologymessages.PropertyInfoContentV2
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadOntologyV2
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.api.v2.ontologies.AddCardinalitiesToClassRequestV2 as AddCardinalitiesToClass
import org.knora.webapi.slice.api.v2.ontologies.CanDeleteCardinalitiesFromClassRequestV2 as CanDeleteCardinalitiesFromClass
import org.knora.webapi.slice.api.v2.ontologies.ChangeClassLabelsOrCommentsRequestV2 as ChangeClassLabelsOrComments
import org.knora.webapi.slice.api.v2.ontologies.ChangeGuiOrderRequestV2 as ChangeGuiOrder
import org.knora.webapi.slice.api.v2.ontologies.ChangePropertyGuiElementRequest as ChangePropertyGuiElement
import org.knora.webapi.slice.api.v2.ontologies.ChangePropertyLabelsOrCommentsRequestV2 as ChangePropertyLabelsOrComments
import org.knora.webapi.slice.api.v2.ontologies.CreateClassRequestV2 as CreateClass
import org.knora.webapi.slice.api.v2.ontologies.CreateOntologyRequestV2
import org.knora.webapi.slice.api.v2.ontologies.DeleteCardinalitiesFromClassRequestV2 as DeleteCardinalitiesFromClass
import org.knora.webapi.slice.api.v2.ontologies.LabelOrComment
import org.knora.webapi.slice.api.v2.ontologies.LastModificationDate
import org.knora.webapi.slice.api.v2.ontologies.ReplaceClassCardinalitiesRequestV2 as ReplaceClassCardinalities
import org.knora.webapi.slice.common.KnoraIris.OntologyIri
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.api.ProjectAdminGrant
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.api.ApiClass
import org.knora.webapi.slice.ontology.api.ApiDefinitionMaker
import org.knora.webapi.slice.ontology.api.ApiProperty
import org.knora.webapi.slice.ontology.api.OntologyResponse
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.OntologyMetadata
import org.knora.webapi.slice.ontology.domain.model.Predicate
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.RequestedEntity
import org.knora.webapi.slice.ontology.domain.service.SmartIriBridge
import org.knora.webapi.slice.ontology.smartiri.SmartIriDefinitions

final case class AddCardinalitiesToClassRequestV2(
  classInfoContent: ClassInfoContentV2,
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

final case class CanDeleteCardinalitiesFromClassRequestV2(
  classInfoContent: ClassInfoContentV2,
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

final case class ChangeClassLabelsOrCommentsRequestV2(
  classIri: ResourceClassIri,
  predicateToUpdate: LabelOrComment,
  newObjects: Seq[LanguageTaggedStringLiteralV2],
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

final case class ChangeGuiOrderRequestV2(
  classInfoContent: ClassInfoContentV2,
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

final case class ChangePropertyGuiElementRequest(
  propertyIri: PropertyIri,
  newGuiObject: Schema.GuiObject,
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

final case class ChangePropertyLabelsOrCommentsRequestV2(
  propertyIri: PropertyIri,
  predicateToUpdate: LabelOrComment,
  newObjects: Seq[LanguageTaggedStringLiteralV2],
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

final case class CreateClassRequestV2(
  classInfoContent: ClassInfoContentV2,
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

final case class DeleteCardinalitiesFromClassRequestV2(
  classInfoContent: ClassInfoContentV2,
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

final case class ReplaceClassCardinalitiesRequestV2(
  classInfoContent: ClassInfoContentV2,
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

final case class SmartIriOntologyResponse(
  response: OntologyResponse,
  definitions: SmartIriDefinitions,
  maker: ApiDefinitionMaker,
) {
  private val internal = definitions.ontology(response.ontology)

  export internal.classes
  export internal.ontologyMetadata
  export internal.properties

  def ontologyIri: OntologyIri = OntologyIri.unsafeFrom(ontologyMetadata.ontologyIri)

  def toOntologySchema(schema: ApiV2Schema): ReadOntologyV2 = {
    val entities = maker.makeOntology(response, schema).entities
    ReadOntologyV2(
      ontologyMetadata = SmartIriOntologyMetadata(Set(ontologyMetadata)).toOntologySchema(schema).ontologies.head,
      classes = entities.collect { case it: ApiClass =>
        val classIri   = definitions.iri(it.iri)
        val properties = internal.classes
          .get(classIri.toOntologySchema(InternalSchema))
          .map(_.knoraResourceProperties.map(_.toOntologySchema(schema)))
          .getOrElse(Set.empty)
        classIri -> definitions.apiClass(it, schema).copy(knoraResourceProperties = properties)
      }.toMap,
      properties = entities.collect { case it: ApiProperty =>
        definitions.iri(it.iri) -> definitions.apiProperty(it, schema)
      }.toMap,
    )
  }
}

final case class SmartIriOntologyMetadata(ontologies: Set[OntologyMetadataV2]) {
  def toOntologySchema(schema: ApiV2Schema): SmartIriOntologyMetadata =
    SmartIriOntologyMetadata(ontologies.map(it => it.copy(ontologyIri = it.ontologyIri.toOntologySchema(schema))))
}

final class SmartIriOntologyResponder(
  responder: OntologyResponderV2,
  cacheHelpers: OntologyCacheHelpers,
  maker: ApiDefinitionMaker,
  bridge: SmartIriBridge,
) {
  private val definitions = SmartIriDefinitions(bridge)

  private def orBadRequest[A](value: Either[String, A]): IO[BadRequestException, A] =
    ZIO.fromEither(value).mapError(BadRequestException(_))

  private def internal(iri: SmartIri): String = iri.toOntologySchema(InternalSchema).toString

  private def propertyRef(iri: SmartIri) = orBadRequest(PropertyRef.from(internal(iri)))

  private def classRef(iri: SmartIri) = orBadRequest(ClassRef.from(internal(iri)))

  private def predicates(infos: Map[SmartIri, PredicateInfoV2]): Task[Map[PropertyRef, Predicate]] =
    ZIO
      .foreach(infos.toSeq) { (iri, info) =>
        for {
          predicateIri <- propertyRef(iri)
          objects      <- ZIO.foreach(info.objects) {
                       case SmartIriLiteralV2(objectIri) =>
                         orBadRequest(Predicate.iriObject(predicateIri, internal(objectIri)))
                       case it: (StringLiteralV2 | BooleanLiteralV2) => ZIO.succeed(it)
                     }
        } yield predicateIri -> Predicate(predicateIri, objects)
      }
      .map(_.toMap)

  private def cardinalities(
    infos: Map[SmartIri, KnoraCardinalityInfo],
  ): Task[Map[PropertyRef, KnoraCardinalityInfo]] =
    ZIO.foreach(infos.toSeq)((iri, info) => propertyRef(iri).map(_ -> info)).map(_.toMap)

  private def classDefinition(content: ClassInfoContentV2): Task[ClassDefinition] = for {
    classIri            <- orBadRequest(bridge.toClassIri(content.classIri))
    predicates          <- predicates(content.predicates)
    directCardinalities <- cardinalities(content.directCardinalities)
    subClassOf          <- ZIO.foreach(content.subClassOf)(classRef)
  } yield ClassDefinition(classIri, predicates, directCardinalities, subClassOf)

  private def propertyDefinition(content: PropertyInfoContentV2): Task[PropertyDefinition] = for {
    propertyIri   <- orBadRequest(bridge.toPropertyIri(content.propertyIri))
    predicates    <- predicates(content.predicates)
    subPropertyOf <- ZIO.foreach(content.subPropertyOf)(propertyRef)
  } yield PropertyDefinition(propertyIri, predicates, subPropertyOf)

  private def ontology(response: OntologyResponse) = SmartIriOntologyResponse(response, definitions, maker)

  private def metadata(ontologies: Set[OntologyMetadata]) = SmartIriOntologyMetadata(
    ontologies.map(it =>
      OntologyMetadataV2(
        definitions.iri(it.ontologyIri),
        it.projectIri,
        it.label,
        it.comment,
        it.lastModificationDate,
        it.ontologyVersion,
      ),
    ),
  )

  private def withClass(content: ClassInfoContentV2)(
    f: ClassDefinition => Task[OntologyResponse],
  ): Task[SmartIriOntologyResponse] = classDefinition(content).flatMap(f).map(ontology)

  def getOntologyMetadataForAllProjects: Task[SmartIriOntologyMetadata] =
    responder.getOntologyMetadataForAllProjects.map(metadata)

  def getOntologyMetadataForProject(projectIri: ProjectIri): Task[SmartIriOntologyMetadata] =
    responder.getOntologyMetadataForProjects(Set(projectIri)).map(metadata)

  def getPropertiesFromOntologyV2(
    propertyIris: Set[PropertyIri],
    allLanguages: Boolean,
    requestingUser: User,
  ): Task[SmartIriOntologyResponse] = for {
    iris     <- ZIO.foreach(propertyIris)(it => orBadRequest(bridge.toPropertyIri(it.smartIri)))
    response <- cacheHelpers.getPropertyDefinitions(iris.map(RequestedEntity.internal), allLanguages, requestingUser)
  } yield ontology(response)

  def createOntology(request: CreateOntologyRequestV2, grant: ProjectAdminGrant): Task[SmartIriOntologyMetadata] =
    responder.createOntology(request, grant).map(it => metadata(Set(it)))

  def changeOntologyMetadata(
    ontologyIri: OntologyIri,
    label: Option[String],
    comment: Option[NonEmptyString],
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyMetadata] = for {
    iri      <- orBadRequest(bridge.toOntologyIri(ontologyIri.smartIri))
    response <- responder.changeOntologyMetadata(iri, label, comment, lastModificationDate, apiRequestID, grant)
  } yield metadata(Set(response))

  def deleteOntologyComment(
    ontologyIri: OntologyIri,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyMetadata] = for {
    iri      <- orBadRequest(bridge.toOntologyIri(ontologyIri.smartIri))
    response <- responder.deleteOntologyComment(iri, lastModificationDate, apiRequestID, grant)
  } yield metadata(Set(response))

  def deleteOntology(
    ontologyIri: OntologyIri,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[SuccessResponseV2] =
    orBadRequest(bridge.toOntologyIri(ontologyIri.smartIri))
      .flatMap(responder.deleteOntology(_, lastModificationDate, apiRequestID, grant))

  def createClass(request: CreateClassRequestV2, grant: ProjectAdminGrant): Task[SmartIriOntologyResponse] =
    withClass(request.classInfoContent)(it =>
      responder.createClass(CreateClass(it, request.lastModificationDate, request.apiRequestID), grant),
    )

  def addCardinalitiesToClass(
    request: AddCardinalitiesToClassRequestV2,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyResponse] =
    withClass(request.classInfoContent)(it =>
      responder.addCardinalitiesToClass(
        AddCardinalitiesToClass(it, request.lastModificationDate, request.apiRequestID),
        grant,
      ),
    )

  def replaceClassCardinalities(
    request: ReplaceClassCardinalitiesRequestV2,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyResponse] =
    withClass(request.classInfoContent)(it =>
      responder.replaceClassCardinalities(
        ReplaceClassCardinalities(it, request.lastModificationDate, request.apiRequestID),
        grant,
      ),
    )

  def changeGuiOrder(request: ChangeGuiOrderRequestV2, grant: ProjectAdminGrant): Task[SmartIriOntologyResponse] =
    withClass(request.classInfoContent)(it =>
      responder.changeGuiOrder(ChangeGuiOrder(it, request.lastModificationDate, request.apiRequestID), grant),
    )

  def deleteCardinalitiesFromClass(
    request: DeleteCardinalitiesFromClassRequestV2,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyResponse] =
    withClass(request.classInfoContent)(it =>
      responder.deleteCardinalitiesFromClass(
        DeleteCardinalitiesFromClass(it, request.lastModificationDate, request.apiRequestID),
        grant,
      ),
    )

  def canDeleteCardinalitiesFromClass(
    request: CanDeleteCardinalitiesFromClassRequestV2,
    grant: ProjectAdminGrant,
  ): Task[CanDoResponseV2] =
    classDefinition(request.classInfoContent).flatMap(it =>
      responder.canDeleteCardinalitiesFromClass(
        CanDeleteCardinalitiesFromClass(it, request.lastModificationDate, request.apiRequestID),
        grant,
      ),
    )

  def changeClassLabelsOrComments(
    request: ChangeClassLabelsOrCommentsRequestV2,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyResponse] = for {
    iri      <- orBadRequest(bridge.toClassIri(request.classIri.smartIri))
    response <- responder.changeClassLabelsOrComments(
                  ChangeClassLabelsOrComments(
                    iri,
                    request.predicateToUpdate,
                    request.newObjects,
                    request.lastModificationDate,
                    request.apiRequestID,
                  ),
                  grant,
                )
  } yield ontology(response)

  def deleteClass(
    classIri: ResourceClassIri,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyMetadata] = for {
    iri      <- orBadRequest(bridge.toClassIri(classIri.smartIri))
    response <- responder.deleteClass(iri, lastModificationDate, apiRequestID, grant)
  } yield metadata(Set(response))

  def deleteClassComment(
    classIri: ResourceClassIri,
    lastModificationDate: LastModificationDate,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyResponse] = for {
    iri      <- orBadRequest(bridge.toClassIri(classIri.smartIri))
    response <- responder.deleteClassComment(iri, lastModificationDate, apiRequestID, grant)
  } yield ontology(response)

  def createProperty(
    propertyInfoContent: PropertyInfoContentV2,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyResponse] = for {
    definition <- propertyDefinition(propertyInfoContent)
    response   <- responder.createProperty(definition, lastModificationDate, apiRequestID, grant)
  } yield ontology(response)

  def changePropertyGuiElement(
    request: ChangePropertyGuiElementRequest,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyResponse] = for {
    iri      <- orBadRequest(bridge.toPropertyIri(request.propertyIri.smartIri))
    response <-
      responder.changePropertyGuiElement(
        ChangePropertyGuiElement(iri, request.newGuiObject, request.lastModificationDate, request.apiRequestID),
        grant,
      )
  } yield ontology(response)

  def changePropertyLabelsOrComments(
    request: ChangePropertyLabelsOrCommentsRequestV2,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyResponse] = for {
    iri      <- orBadRequest(bridge.toPropertyIri(request.propertyIri.smartIri))
    response <- responder.changePropertyLabelsOrComments(
                  ChangePropertyLabelsOrComments(
                    iri,
                    request.predicateToUpdate,
                    request.newObjects,
                    request.lastModificationDate,
                    request.apiRequestID,
                  ),
                  grant,
                )
  } yield ontology(response)

  def deleteProperty(
    propertyIri: PropertyIri,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyMetadata] = for {
    iri      <- orBadRequest(bridge.toPropertyIri(propertyIri.smartIri))
    response <- responder.deleteProperty(iri, lastModificationDate, apiRequestID, grant)
  } yield metadata(Set(response))

  def deletePropertyComment(
    propertyIri: PropertyIri,
    lastModificationDate: LastModificationDate,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[SmartIriOntologyResponse] = for {
    iri      <- orBadRequest(bridge.toPropertyIri(propertyIri.smartIri))
    response <- responder.deletePropertyComment(iri, lastModificationDate, apiRequestID, grant)
  } yield ontology(response)
}

object SmartIriOntologyResponder {
  type Deps = OntologyResponderV2 & OntologyCacheHelpers & ApiDefinitionMaker & SmartIriBridge

  def use[A](f: SmartIriOntologyResponder => Task[A]): RIO[Deps, A] = for {
    responder    <- ZIO.service[OntologyResponderV2]
    cacheHelpers <- ZIO.service[OntologyCacheHelpers]
    maker        <- ZIO.service[ApiDefinitionMaker]
    bridge       <- ZIO.service[SmartIriBridge]
    result       <- f(SmartIriOntologyResponder(responder, cacheHelpers, maker, bridge))
  } yield result
}
