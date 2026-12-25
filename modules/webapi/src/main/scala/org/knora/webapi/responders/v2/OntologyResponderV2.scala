/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import eu.timepit.refined.types.string.NonEmptyString
import zio.*
import zio.prelude.Validation

import java.time.Instant
import java.util.UUID
import scala.language.strictEquality

import dsp.errors.*
import org.knora.webapi.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.v2.responder.CanDoResponseV2
import org.knora.webapi.messages.v2.responder.SuccessResponseV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.responders.IriLocker
import org.knora.webapi.responders.IriService
import org.knora.webapi.responders.admin.ListsResponder
import org.knora.webapi.responders.v2.ontology.CardinalityHandler
import org.knora.webapi.responders.v2.ontology.OntologyHelpers
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListIri
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.api.v2.ontologies.AddCardinalitiesToClassRequestV2
import org.knora.webapi.slice.api.v2.ontologies.CanDeleteCardinalitiesFromClassRequestV2
import org.knora.webapi.slice.api.v2.ontologies.ChangeClassLabelsOrCommentsRequestV2
import org.knora.webapi.slice.api.v2.ontologies.ChangeGuiOrderRequestV2
import org.knora.webapi.slice.api.v2.ontologies.ChangePropertyGuiElementRequest
import org.knora.webapi.slice.api.v2.ontologies.ChangePropertyLabelsOrCommentsRequestV2
import org.knora.webapi.slice.api.v2.ontologies.CreateClassRequestV2
import org.knora.webapi.slice.api.v2.ontologies.CreateOntologyRequestV2
import org.knora.webapi.slice.api.v2.ontologies.CreatePropertyRequestV2
import org.knora.webapi.slice.api.v2.ontologies.DeleteCardinalitiesFromClassRequestV2
import org.knora.webapi.slice.api.v2.ontologies.LastModificationDate
import org.knora.webapi.slice.api.v2.ontologies.ReplaceClassCardinalitiesRequestV2
import org.knora.webapi.slice.common.api.ProjectAdminGrant
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.IndividualIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.OntologyOwner
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.api.OntologyResponse
import org.knora.webapi.slice.ontology.domain.model.Cardinality
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.domain.model.OntologyMetadata
import org.knora.webapi.slice.ontology.domain.model.OntologyName
import org.knora.webapi.slice.ontology.domain.model.Predicate
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition
import org.knora.webapi.slice.ontology.domain.service.CardinalityService
import org.knora.webapi.slice.ontology.domain.service.ChangeCardinalityCheckResult.CanSetCardinalityCheckResult
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.domain.service.OntologyTriplestoreHelpers
import org.knora.webapi.slice.ontology.domain.service.RequestedEntity
import org.knora.webapi.slice.ontology.repo.AddCardinalitiesToClassQuery
import org.knora.webapi.slice.ontology.repo.ChangeClassLabelsOrCommentsQuery
import org.knora.webapi.slice.ontology.repo.ChangePropertyGuiElementQuery
import org.knora.webapi.slice.ontology.repo.ChangePropertyLabelsOrCommentsQuery
import org.knora.webapi.slice.ontology.repo.CreateClassQuery
import org.knora.webapi.slice.ontology.repo.CreateOntologyQuery
import org.knora.webapi.slice.ontology.repo.CreatePropertyQuery
import org.knora.webapi.slice.ontology.repo.DeleteClassCommentsQuery
import org.knora.webapi.slice.ontology.repo.DeleteClassQuery
import org.knora.webapi.slice.ontology.repo.DeleteOntologyCommentQuery
import org.knora.webapi.slice.ontology.repo.DeleteOntologyQuery
import org.knora.webapi.slice.ontology.repo.DeletePropertyCommentsQuery
import org.knora.webapi.slice.ontology.repo.DeletePropertyQuery
import org.knora.webapi.slice.ontology.repo.ReplaceClassCardinalitiesQuery
import org.knora.webapi.slice.ontology.repo.UpdateOntologyMetadataQuery
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.repo.service.OntologyCache.ONTOLOGY_CACHE_LOCK_IRI
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

/**
 * Responds to requests dealing with ontologies.
 */
final class OntologyResponderV2(
  cardinalityHandler: CardinalityHandler,
  cardinalityService: CardinalityService,
  iriService: IriService,
  listsResponder: ListsResponder,
  ontologyCache: OntologyCache,
  ontologyCacheHelpers: OntologyCacheHelpers,
  ontologyTriplestoreHelpers: OntologyTriplestoreHelpers,
  ontologyRepo: OntologyRepo,
  triplestoreService: TriplestoreService,
  converter: DefinitionIriConverter,
) {

  /**
   * Gets the metadata describing the ontologies that belong to selected projects, or to all projects.
   *
   * @param projectIris    the IRIs of the projects selected, or an empty set if all projects are selected.
   * @return a [[OntologyMetadata]].
   */
  def getOntologyMetadataForProjects(projectIris: Set[ProjectIri]): Task[Set[OntologyMetadata]] =
    getOntologyMetadataForAllProjects.map(_.filter(_.projectIri.exists(projectIris.contains)))

  def getOntologyMetadataForAllProjects: Task[Set[OntologyMetadata]] =
    ontologyRepo.findAll().map(_.map(_.metadata).toSet)

  /**
   * Gets all the definitions of an ontology.
   *
   * @param ontologyIri the ontology to be queried.
   * @param schema      the schema in which the definitions will be shown.
   * @param userLang    the language of the labels and comments, or none for all languages.
   */
  def getWholeOntology(
    ontologyIri: OntologyIri,
    schema: ApiV2Schema,
    userLang: Option[String],
  ): Task[OntologyResponse] =
    for {
      ontology <- getOntologyOrFailNotFound(ontologyIri)
      _        <- ZIO
             .fail(BadRequestException(s"The standoff ontology is not available in the API v2 simple schema"))
             .when(ontologyIri.name.value == "standoff" && schema == ApiV2Simple)
    } yield OntologyResponse(ontology, isWholeOntology = true, userLang = userLang)

  /**
   * Creates a new, empty ontology.
   *
   * @param createOntologyRequest the request message.
   * @return a [[SuccessResponseV2]].
   */
  def createOntology(
    createOntologyRequest: CreateOntologyRequestV2,
    grant: ProjectAdminGrant,
  ): Task[OntologyMetadata] = {
    def makeTaskFuture(ontologyIri: OntologyIri): Task[OntologyMetadata] =
      for {
        _ <- ontologyRepo
               .findById(ontologyIri)
               .filterOrFail(_.isEmpty)(
                 BadRequestException(
                   s"Ontology ${ontologyIri.shortName} cannot be created, because it already exists",
                 ),
               )

        // Create the ontology.
        result <- CreateOntologyQuery.build(
                    ontologyIri = ontologyIri,
                    projectIri = grant.project.id,
                    ontologyLabel = createOntologyRequest.label,
                    ontologyComment = createOntologyRequest.comment,
                  )
        (lastModDate, sparql) = result
        _                    <- save(sparql)
      } yield OntologyMetadata(
        ontologyIri = ontologyIri,
        projectIri = Some(grant.project.id),
        label = Some(createOntologyRequest.label),
        comment = createOntologyRequest.comment,
        lastModificationDate = Some(lastModDate.value),
      ).unescape

    for {
      // Check that the ontology name is valid.
      validOntologyName <-
        ZIO
          .fromEither(OntologyName.from(createOntologyRequest.ontologyName))
          .mapError(BadRequestException.apply)
          .filterOrFail(!_.isBuiltIn)(BadRequestException("A built in ontology cannot be created"))

      // Make the internal ontology IRI.
      ontologyIri <-
        ZIO
          .fromEither(OntologyIri.from(OntologyOwner.Project(grant.project.shortcode), validOntologyName))
          .mapError(BadRequestException.apply)

      // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
      taskResult <- IriLocker.runWithIriLock(createOntologyRequest.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
                      makeTaskFuture(ontologyIri),
                    )
    } yield taskResult
  }

  private def save(sparql: Update) = ontologyCache.refreshAfter(triplestoreService.query(sparql))

  /**
   * Changes ontology metadata.
   * @param ontologyIri           The IRI of the ontology to be updated.
   * @param label                 The new label for the ontology.
   * @param comment               The new comment for the ontology.
   * @param lastModificationDate  The last modification date of the ontology.
   * @param apiRequestID          The API request ID.
   * @param grant                 The grant for the project the ontology belongs to.
   * @return a [[OntologyMetadata]] containing the new metadata.
   */
  def changeOntologyMetadata(
    ontologyIri: OntologyIri,
    label: Option[String],
    comment: Option[NonEmptyString],
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[OntologyMetadata] = IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
    for {
      _           <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)
      ontology    <- ensureOntologyBelongsToGrant(ontologyIri, grant)
      _           <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(ontologyIri, lastModificationDate)
      updateQuery <- UpdateOntologyMetadataQuery.build(
                       ontologyIri = ontologyIri,
                       newLabel = label,
                       newComment = comment,
                       lastModificationDate = LastModificationDate.from(lastModificationDate),
                     )
      updated <- save(updateQuery)
    } yield OntologyMetadata(
      ontologyIri = ontologyIri,
      projectIri = Some(grant.project.id),
      label = label.orElse(ontology.metadata.label),
      comment = comment.orElse(ontology.metadata.comment),
      lastModificationDate = updated.ontologyLastModificationDate(ontologyIri).map(_.value),
    ).unescape,
  )

  private def getOntologyOrFailNotFound(iri: OntologyIri) =
    ontologyRepo.findById(iri).someOrFail(NotFoundException(s"Ontology not found: ${iri.shortName}"))

  private def ensureOntologyBelongsToGrant(ontologyIri: OntologyIri, grant: ProjectAdminGrant): Task[Ontology] =
    getOntologyOrFailNotFound(ontologyIri).filterOrFail(_.metadata.projectIri.contains(grant.project.id))(
      ForbiddenException(
        s"Ontology ${ontologyIri.shortName} does not belong to project ${grant.project.id.value}.",
      ),
    )

  private def isOntologyAdmin(ontologyIri: OntologyIri, user: User): Task[Boolean] = for {
    ontology <- ontologyRepo
                  .findById(ontologyIri)
                  .someOrFail(NotFoundException(s"Ontology ${ontologyIri.shortName} not found"))
    projectIri <- ZIO
                    .fromOption(ontology.projectIri)
                    .orElseFail(NotFoundException(s"Project IRI not found for ontology ${ontologyIri.shortName}"))
  } yield user.permissions.isSystemAdmin || user.permissions.isProjectAdmin(projectIri)

  def deleteOntologyComment(
    ontologyIri: OntologyIri,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[OntologyMetadata] = IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
    for {
      _           <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)
      ontology    <- ensureOntologyBelongsToGrant(ontologyIri, grant)
      lmd          = LastModificationDate.from(lastModificationDate)
      _           <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(ontologyIri, lmd)
      deleteQuery <- DeleteOntologyCommentQuery.build(ontologyIri, lmd)
      updated     <- save(deleteQuery)
    } yield OntologyMetadata(
      ontologyIri = ontologyIri,
      projectIri = Some(grant.project.id),
      label = ontology.metadata.label,
      comment = None,
      lastModificationDate = updated.ontologyLastModificationDate(ontologyIri).map(_.value),
    ).unescape,
  )

  /**
   * Creates a class in an existing ontology.
   *
   * @param createClassRequest the request to create the class.
   * @param grant              the grant for the project the ontology belongs to.
   * @return a [[Ontology]] in the internal schema, the containing the definition of the new class.
   */
  def createClass(createClassRequest: CreateClassRequestV2, grant: ProjectAdminGrant): Task[OntologyResponse] = {
    val task =
      for {
        predicates  = createClassRequest.classDefinition.predicates.values
        classIri    = createClassRequest.classDefinition.classIri
        ontologyIri = classIri.ontologyIri

        _ <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)

        // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
        _ <- ensureOntologyBelongsToGrant(ontologyIri, grant)
        _ <- Validation
               .validate(
                 Predicate.requiredStringsWithLang(KnownIris.Rdfs.Label, predicates),
                 Predicate.optionalStringsWithLang(KnownIris.Rdfs.Comment, predicates),
               )
               .mapError(BadRequestException.apply)
               .toZIO
        cacheData                        <- ontologyCache.getCacheData
        internalClassDef: ClassDefinition = createClassRequest.classDefinition

        // Check that the ontology exists and has not been updated by another user since the client last read it.
        _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(
               ontologyIri,
               createClassRequest.lastModificationDate,
             )
        // Check that the class's rdf:type is owl:Class.

        rdfType <- ZIO
                     .fromOption(internalClassDef.iriObject(KnownIris.Rdf.Type))
                     .orElseFail(BadRequestException(s"No rdf:type specified"))
        _ <- ZIO.when(rdfType != KnownIris.Owl.Class) {
               ZIO.fail(BadRequestException(s"Invalid rdf:type for property: ${rdfType.shortName}"))
             }

        ontology = cacheData.ontologies(ontologyIri)

        // Check that the class doesn't exist yet.
        _ <-
          ZIO.when(ontology.classes.contains(classIri)) {
            ZIO.fail(
              BadRequestException(s"Class ${createClassRequest.classDefinition.classIri.shortName} already exists"),
            )
          }

        // Check that the class's IRI isn't already used for something else.
        _ <-
          ZIO.when(ontology.isNameUsed(classIri)) {
            ZIO.fail(
              BadRequestException(s"IRI ${createClassRequest.classDefinition.classIri.shortName} is already used"),
            )
          }

        // Check that the base classes that have Knora IRIs are defined as Knora resource classes.
        missingBaseClasses =
          internalClassDef.subClassOf.collect { case iri: ClassIri => iri }
            .filter(baseClassIri => !OntologyHelpers.isResourceClass(baseClassIri, cacheData))
        _ <- ZIO.when(missingBaseClasses.nonEmpty) {
               val msg =
                 s"One or more specified base classes are invalid: ${missingBaseClasses.map(_.shortName).mkString(", ")}"
               ZIO.fail(BadRequestException(msg))
             }

        // Check for rdfs:subClassOf cycles.

        allBaseClassIrisWithoutSelf: Set[ClassRef] =
          internalClassDef.subClassOf.flatMap(cacheData.classToSuperClassLookup.getOrElse(_, Seq.empty[ClassRef]))

        _ <- ZIO.when(allBaseClassIrisWithoutSelf.contains(classIri)) {
               val msg =
                 s"Class ${createClassRequest.classDefinition.classIri.shortName} would have a cyclical rdfs:subClassOf"
               ZIO.fail(BadRequestException(msg))
             }

        // Check that the class is a subclass of knora-base:Resource.
        allBaseClassIris: Set[ClassRef] = allBaseClassIrisWithoutSelf + classIri
        _                              <- ZIO.when(!allBaseClassIris.contains(KnownIris.KnoraBase.Resource)) {
               val msg =
                 s"Class ${createClassRequest.classDefinition.classIri.shortName} would not be a subclass of knora-api:Resource"
               ZIO.fail(BadRequestException(msg))
             }

        // Check that the cardinalities are valid, and add any inherited cardinalities.
        cardinalitiesCheckResult <- OntologyHelpers
                                      .checkCardinalitiesBeforeAddingAndIfNecessaryAddLinkValueProperties(
                                        internalClassDef,
                                        allBaseClassIris.toSet,
                                        cacheData,
                                      )
                                      .toZIO
        (internalClassDefWithLinkValueProps, _) = cardinalitiesCheckResult

        // Check that the class definition doesn't refer to any ontologies of other projects.
        _ <- ZIO.attempt(
               OntologyCache.checkOntologyReferencesInClassDef(
                 cacheData,
                 internalClassDefWithLinkValueProps,
                 (msg: String) => throw BadRequestException(msg),
               ),
             )

        // Add the SPARQL-escaped class to the triplestore.
        query <- CreateClassQuery.build(internalClassDefWithLinkValueProps, createClassRequest.lastModificationDate)
        _     <- save(query)

        // Read the data back from the cache.
        response <- ontologyCacheHelpers.getClassDefinitions(
                      Set(RequestedEntity.internal(classIri)),
                      allLanguages = true,
                      grant.user,
                    )
      } yield response
    IriLocker.runWithIriLock(createClassRequest.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(task)
  }

  /**
   * Changes GUI orders in cardinalities in a class definition.
   *
   * @param changeGuiOrderRequest the request message.
   * @param grant                 the grant for the project the ontology belongs to.
   * @return the updated class definition.
   */
  def changeGuiOrder(
    changeGuiOrderRequest: ChangeGuiOrderRequestV2,
    grant: ProjectAdminGrant,
  ): Task[OntologyResponse] = {
    def makeTaskFuture(classIri: ClassIri, ontologyIri: OntologyIri): Task[OntologyResponse] =
      for {
        _                                <- ensureOntologyBelongsToGrant(ontologyIri, grant)
        cacheData                        <- ontologyCache.getCacheData
        internalClassDef: ClassDefinition = changeGuiOrderRequest.classDefinition

        // Check that the ontology exists and has not been updated by another user since the client last read it.
        _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(
               ontologyIri,
               changeGuiOrderRequest.lastModificationDate,
             )

        // Check that the class's rdf:type is owl:Class.
        rdfType <- ZIO
                     .fromOption(internalClassDef.iriObject(KnownIris.Rdf.Type))
                     .orElseFail(BadRequestException(s"No rdf:type specified"))
        _ <- ZIO.when(rdfType != KnownIris.Owl.Class) {
               ZIO.fail(BadRequestException(s"Invalid rdf:type for property: ${rdfType.shortName}"))
             }

        // Check that the class exists.
        ontology              = cacheData.ontologies(ontologyIri)
        currentReadClassInfo <-
          ZIO
            .fromOption(ontology.classes.get(classIri))
            .orElseFail(
              BadRequestException(s"Class ${changeGuiOrderRequest.classDefinition.classIri.shortName} does not exist"),
            )

        // Check that the properties submitted already have cardinalities.
        wrongProperties: Set[PropertyRef] =
          internalClassDef.directCardinalities.keySet -- currentReadClassInfo.definition.directCardinalities.keySet
        _ <- ZIO.when(wrongProperties.nonEmpty) {
               val msg =
                 s"One or more submitted properties do not have cardinalities in class ${changeGuiOrderRequest.classDefinition.classIri.shortName}: ${wrongProperties
                     .map(_.shortName)
                     .mkString(", ")}"
               ZIO.fail(BadRequestException(msg))
             }

        linkValuePropCardinalities = internalClassDef.directCardinalities.collect {
                                       case (propertyIri: PropertyIri, cardinality)
                                           if OntologyHelpers.isLinkProp(propertyIri, cacheData) =>
                                         propertyIri.toLinkValueProperty -> cardinality
                                     }

        internalClassDefWithLinkValueProps = internalClassDef.directCardinalities ++ linkValuePropCardinalities

        // Make an updated class definition.

        newReadClassInfo =
          currentReadClassInfo.copy(
            definition = currentReadClassInfo.definition.copy(
              directCardinalities = currentReadClassInfo.definition.directCardinalities.map {
                case (propertyIri: PropertyRef, cardinalityWithCurrentGuiOrder: KnoraCardinalityInfo) =>
                  internalClassDefWithLinkValueProps.get(propertyIri) match {
                    case Some(cardinalityWithNewGuiOrder) =>
                      propertyIri -> cardinalityWithCurrentGuiOrder.copy(guiOrder = cardinalityWithNewGuiOrder.guiOrder)

                    case None => propertyIri -> cardinalityWithCurrentGuiOrder
                  }
              },
            ),
          )

        // Replace the cardinalities in the class definition in the triplestore.

        currentTime <- Clock.instant

        updateQuery = ReplaceClassCardinalitiesQuery.build(
                        ontologyIri = ontologyIri,
                        classIri = classIri,
                        newCardinalities = newReadClassInfo.definition.directCardinalities,
                        lastModificationDate = changeGuiOrderRequest.lastModificationDate,
                        currentTime = currentTime,
                      )
        _ <- save(updateQuery)

        // Read the data back from the cache.
        response <- ontologyCacheHelpers.getClassDefinitions(
                      Set(RequestedEntity.internal(classIri)),
                      allLanguages = true,
                      grant.user,
                    )
      } yield response

    for {
      classIri   <- ZIO.succeed(changeGuiOrderRequest.classDefinition.classIri)
      ontologyIri = classIri.ontologyIri

      _ <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)

      // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
      taskResult <- IriLocker.runWithIriLock(changeGuiOrderRequest.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
                      makeTaskFuture(classIri, ontologyIri),
                    )
    } yield taskResult
  }

  /**
   * Adds cardinalities to an existing class definition.
   *
   * @param addCardinalitiesRequest the request to add the cardinalities.
   * @param grant                   the grant for the project the ontology belongs to.
   * @return a [[Ontology]] in the internal schema, containing the new class definition.
   */
  def addCardinalitiesToClass(
    addCardinalitiesRequest: AddCardinalitiesToClassRequestV2,
    grant: ProjectAdminGrant,
  ): Task[OntologyResponse] = {
    val task = for {
      classInfo       <- ZIO.succeed(addCardinalitiesRequest.classDefinition)
      resourceClassIri = classInfo.classIri
      ontologyIri      = resourceClassIri.ontologyIri

      _ <- OntologyHelpers.checkOntologyIriForUpdate(resourceClassIri.ontologyIri)
      _ <- ensureOntologyBelongsToGrant(ontologyIri, grant)

      cacheData                        <- ontologyCache.getCacheData
      internalClassDef: ClassDefinition = classInfo

      // Check that the ontology exists and has not been updated by another user since the client last read it.
      _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(
             ontologyIri,
             addCardinalitiesRequest.lastModificationDate,
           )

      // Check that the class's rdf:type is owl:Class.
      rdfType <- ZIO
                   .fromOption(internalClassDef.iriObject(KnownIris.Rdf.Type))
                   .orElseFail(BadRequestException(s"No rdf:type specified"))
      _ <- ZIO.when(rdfType != KnownIris.Owl.Class) {
             ZIO.fail(BadRequestException(s"Invalid rdf:type for property: ${rdfType.shortName}"))
           }

      // Check that cardinalities were submitted.
      _ <- ZIO.when(internalClassDef.directCardinalities.isEmpty) {
             ZIO.fail(BadRequestException("No cardinalities specified"))
           }

      // Check that the class exists, that it's a Knora resource class, and that the submitted cardinalities aren't for properties that already have cardinalities
      // directly defined on the class.
      ontology               = cacheData.ontologies(ontologyIri)
      existingReadClassInfo <-
        ZIO
          .fromOption(ontology.classes.get(resourceClassIri))
          .orElseFail(
            BadRequestException(s"Class ${classInfo.classIri.shortName} does not exist"),
          )

      existingClassDef: ClassDefinition = existingReadClassInfo.definition

      redundantCardinalities = existingClassDef.directCardinalities.keySet
                                 .intersect(internalClassDef.directCardinalities.keySet)

      _ <- ZIO.when(redundantCardinalities.nonEmpty) {
             val msg =
               s"The cardinalities of ${classInfo.classIri.shortName} already include the following property or properties: ${redundantCardinalities
                   .mkString(", ")}"
             ZIO.fail(BadRequestException(msg))
           }

      // Is there any property with minCardinality>0 or Cardinality=1?
      hasCardinality: Option[(PropertyRef, KnoraCardinalityInfo)] =
        classInfo.directCardinalities.find { case (_, constraint: KnoraCardinalityInfo) =>
          constraint.cardinality.min > 0
        }

      _ <- hasCardinality match {
             case Some((propIri: PropertyRef, cardinality: KnoraCardinalityInfo)) =>
               ZIO
                 .fail(
                   BadRequestException(
                     s"Cardinality ${cardinality.toString} for ${propIri.shortName} cannot be added to class ${classInfo.classIri.shortName}, because it is used in data",
                   ),
                 )
                 .whenZIO(iriService.isClassUsedInData(classInfo.classIri))
             case None => ZIO.unit
           }

      // Make an updated class definition.
      newInternalClassDef = existingClassDef.copy(
                              directCardinalities =
                                existingClassDef.directCardinalities ++ internalClassDef.directCardinalities,
                            )

      // Check that the new cardinalities are valid, and add any inherited cardinalities.

      allBaseClassIrisWithoutInternal = newInternalClassDef.subClassOf.toSeq.flatMap { baseClassIri =>
                                          cacheData.classToSuperClassLookup.getOrElse(
                                            baseClassIri,
                                            Seq.empty[ClassRef],
                                          )
                                        }

      allBaseClassIris                          = resourceClassIri +: allBaseClassIrisWithoutInternal
      existingLinkPropsToKeep: Set[PropertyIri] =
        existingReadClassInfo.definition.directCardinalities.keySet.collect {
          case iri: PropertyIri if OntologyHelpers.isLinkProp(iri, cacheData) => iri
        }

      cardinalityCheckResult <- OntologyHelpers
                                  .checkCardinalitiesBeforeAddingAndIfNecessaryAddLinkValueProperties(
                                    internalClassDef = newInternalClassDef,
                                    allBaseClassIris = allBaseClassIris.toSet,
                                    cacheData = cacheData,
                                    existingLinkPropsToKeep = existingLinkPropsToKeep,
                                  )
                                  .toZIO
      (newInternalClassDefWithLinkValueProps, _) = cardinalityCheckResult

      // Check that the class definition doesn't refer to any ontologies of other projects.
      _ <- ZIO.attempt(
             OntologyCache.checkOntologyReferencesInClassDef(
               cacheData,
               newInternalClassDefWithLinkValueProps,
               (msg: String) => throw BadRequestException(msg),
             ),
           )

      // Add the cardinalities to the class definition in the triplestore.
      currentTime        = Instant.now
      cardinalitiesToAdd =
        newInternalClassDefWithLinkValueProps.directCardinalities -- existingClassDef.directCardinalities.keySet

      updateQuery = AddCardinalitiesToClassQuery.build(
                      ontologyIri,
                      classIri = resourceClassIri,
                      cardinalitiesToAdd = cardinalitiesToAdd,
                      lastModificationDate = addCardinalitiesRequest.lastModificationDate,
                      currentTime = currentTime,
                    )
      _ <- save(updateQuery)
      // Read the data back from the cache.
      response <- ontologyCacheHelpers.getClassDefinitions(
                    Set(RequestedEntity.internal(resourceClassIri)),
                    allLanguages = true,
                    grant.user,
                  )
    } yield response
    IriLocker.runWithIriLock(addCardinalitiesRequest.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(task)
  }

  /**
   * Replace cardinalities of a particular class.
   *
   * Fails if any of the new cardinalities is not consistent with the ontology or if persistent data is not compatible.
   *
   * @param request the [[ReplaceClassCardinalitiesRequestV2]] defining the cardinalities.
   * @param grant   the grant for the project the ontology belongs to.
   * @return a [[Ontology]] in the internal schema, containing the new class definition.
   */
  def replaceClassCardinalities(
    request: ReplaceClassCardinalitiesRequestV2,
    grant: ProjectAdminGrant,
  ): Task[OntologyResponse] = {
    val task = for {
      _          <- ensureOntologyBelongsToGrant(request.classDefinition.classIri.ontologyIri, grant)
      models     <- makeUpdatedClassModel(request)
      validModel <- checkLastModificationDateAndCanCardinalitiesBeSet(request, models._1, models._2)
      response   <- replaceClassCardinalitiesInPersistence(request, validModel, grant.user)
    } yield response
    val classIriExternal    = request.classDefinition.classIri
    val ontologyIriExternal = classIriExternal.ontologyIri
    for {
      _        <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIriExternal)
      response <- IriLocker.runWithIriLock(request.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(task)
    } yield response
  }

  // Make an updated class definition.
  // Check that the new cardinalities are valid, and don't add any inherited cardinalities.
  // Check that the class definition doesn't refer to any ontologies of other projects.
  private def makeUpdatedClassModel(request: ReplaceClassCardinalitiesRequestV2): Task[(ClassDefinition, ClassInfo)] =
    for {
      newClassInfo <- checkRdfTypeOfClassIsClass(request.classDefinition)
      classIri      = newClassInfo.classIri
      ontologyIri   = classIri.ontologyIri
      cacheData    <- ontologyCache.getCacheData
      oldClassInfo <-
        ontologyRepo
          .findClassBy(classIri)
          .flatMap(ZIO.fromOption(_))
          .mapBoth(_ => BadRequestException(s"Class ${ontologyIri.shortName} does not exist"), _.definition)

      // Check that the new cardinalities are valid, and don't add any inherited cardinalities.
      newInternalClassDef             = oldClassInfo.copy(directCardinalities = newClassInfo.directCardinalities)
      allBaseClassIrisWithoutInternal = newInternalClassDef.subClassOf.toSeq.flatMap { baseClassIri =>
                                          cacheData.classToSuperClassLookup.getOrElse(
                                            baseClassIri,
                                            Seq.empty[ClassRef],
                                          )
                                        }

      allBaseClassIris = classIri +: allBaseClassIrisWithoutInternal

      cardinalityCheckResult <- OntologyHelpers
                                  .checkCardinalitiesBeforeAddingAndIfNecessaryAddLinkValueProperties(
                                    newInternalClassDef,
                                    allBaseClassIris.toSet,
                                    cacheData,
                                  )
                                  .toZIO
      (newInternalClassDefWithLinkValueProps, cardinalitiesForClassWithInheritance) = cardinalityCheckResult

      // Check that the class definition doesn't refer to any ontologies of other projects.
      _ <- ZIO.attempt(
             OntologyCache.checkOntologyReferencesInClassDef(
               cacheData,
               newInternalClassDefWithLinkValueProps,
               (msg: String) => throw BadRequestException(msg),
             ),
           )

      // Build the model
      inheritedCardinalities = cardinalitiesForClassWithInheritance.filterNot { case (propertyIri, _) =>
                                 newInternalClassDefWithLinkValueProps.directCardinalities.contains(propertyIri)
                               }
      propertyIrisOfAllCardinalitiesForClass =
        cardinalitiesForClassWithInheritance.keySet.collect { case iri: PropertyIri => iri }
      knoraResourceProperties =
        propertyIrisOfAllCardinalitiesForClass.filter(OntologyHelpers.isKnoraResourceProperty(_, cacheData))
      linkProperties      = propertyIrisOfAllCardinalitiesForClass.filter(OntologyHelpers.isLinkProp(_, cacheData))
      linkValueProperties = propertyIrisOfAllCardinalitiesForClass.filter(OntologyHelpers.isLinkValueProp(_, cacheData))
      fileValueProperties = propertyIrisOfAllCardinalitiesForClass.filter(OntologyHelpers.isFileValueProp(_, cacheData))
    } yield (
      oldClassInfo,
      ClassInfo(
        definition = newInternalClassDefWithLinkValueProps,
        allBaseClasses = allBaseClassIris,
        isResourceClass = true,
        canBeInstantiated = true,
        inheritedCardinalities = inheritedCardinalities,
        knoraResourceProperties = knoraResourceProperties,
        linkProperties = linkProperties,
        linkValueProperties = linkValueProperties,
        fileValueProperties = fileValueProperties,
      ),
    )

  private def checkRdfTypeOfClassIsClass(classInfo: ClassDefinition): Task[ClassDefinition] =
    for {
      rdfType <- ZIO
                   .fromOption(classInfo.iriObject(KnownIris.Rdf.Type))
                   .orElseFail(BadRequestException(s"No rdf:type specified"))
      _ <- ZIO.when(rdfType != KnownIris.Owl.Class) {
             ZIO.fail(BadRequestException(s"Invalid rdf:type of property: ${rdfType.shortName}."))
           }
    } yield classInfo

  private def checkLastModificationDateAndCanCardinalitiesBeSet(
    request: ReplaceClassCardinalitiesRequestV2,
    oldClass: ClassDefinition,
    newModel: ClassInfo,
  ): Task[ClassInfo] = {
    val classIriExternal     = request.classDefinition.classIri
    val classIri             = classIriExternal
    val ontologyIri          = classIri.ontologyIri
    val lastModificationDate = request.lastModificationDate
    for {
      _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(ontologyIri, lastModificationDate)
      _ <- checkCanCardinalitiesBeSet(newModel.definition).mapError(f => BadRequestException(f.mkString(" ")))
      _ <- ensureNoUsedPropertyIsLeftOut(oldClass, newModel)
    } yield newModel
  }

  private def ensureNoUsedPropertyIsLeftOut(oldClass: ClassDefinition, newModel: ClassInfo): Task[Unit] =
    for {
      cacheData <- ontologyCache.getCacheData
      leftOut    =
        (oldClass.directCardinalities.keySet -- newModel.allCardinalities.keySet).collect { case iri: PropertyIri =>
          iri
        }.filterNot(OntologyHelpers.isLinkValueProp(_, cacheData))
      used <- ZIO.filter(leftOut.toList)(cardinalityHandler.isPropertyUsedInResources(newModel.classIri, _))
      _    <- ZIO
             .fail(
               BadRequestException(
                 "Property is used in data. The cardinality cannot be deleted: " + used.map(_.shortName).mkString(", "),
               ),
             )
             .when(used.nonEmpty)
    } yield ()

  private def checkCanCardinalitiesBeSet(
    newModel: ClassDefinition,
  ): IO[List[CanSetCardinalityCheckResult.Failure], Unit] = {
    val cardinalitiesToCheck: List[(PropertyIri, Cardinality)] =
      newModel.directCardinalities.toList.collect { case (p: PropertyIri, c) => (p, c.cardinality) }
    for {
      resultsForEachCardinalityChecked <-
        ZIO
          .foreach(cardinalitiesToCheck) { case (p, c) =>
            cardinalityService.canSetCardinality(newModel.classIri, p, c)
          }
          .orDie
      errors =
        resultsForEachCardinalityChecked.foldLeft(List.empty)(
          (
            fails: List[CanSetCardinalityCheckResult.Failure],
            nextResult: Either[List[CanSetCardinalityCheckResult.Failure], CanSetCardinalityCheckResult.Success.type],
          ) => nextResult.fold(fails ::: _, _ => fails),
        )
      aggregatedResultMsg <- errors match {
                               case _ if errors.isEmpty => ZIO.unit
                               case errors              => ZIO.fail(errors)
                             }
    } yield aggregatedResultMsg
  }

  private def replaceClassCardinalitiesInPersistence(
    request: ReplaceClassCardinalitiesRequestV2,
    newReadClassInfo: ClassInfo,
    requestingUser: User,
  ): Task[OntologyResponse] = {
    val timeOfUpdate = Instant.now()
    val classIri     = request.classDefinition.classIri
    for {
      _ <- replaceClassCardinalitiesInTripleStore(request, newReadClassInfo, timeOfUpdate)
      // Return the response with the new data from the cache
      response <- ontologyCacheHelpers.getClassDefinitions(
                    Set(RequestedEntity.internal(classIri)),
                    allLanguages = true,
                    requestingUser,
                  )
    } yield response
  }

  private def replaceClassCardinalitiesInTripleStore(
    request: ReplaceClassCardinalitiesRequestV2,
    newReadClassInfo: ClassInfo,
    timeOfUpdate: Instant,
  ): Task[Unit] = {
    val classIri    = request.classDefinition.classIri
    val updateQuery = ReplaceClassCardinalitiesQuery.build(
      ontologyIri = classIri.ontologyIri,
      classIri = classIri,
      newCardinalities = newReadClassInfo.definition.directCardinalities,
      lastModificationDate = request.lastModificationDate,
      currentTime = timeOfUpdate,
    )
    save(updateQuery).unit
  }

  /**
   * FIXME(DSP-1856): Only works if a single cardinality is supplied.
   * Checks if cardinalities can be removed from a class.
   *
   * @param canDeleteCardinalitiesFromClassRequest the request to remove cardinalities.
   * @param grant                                  the grant for the project the ontology belongs to.
   * @return a [[CanDoResponseV2]] indicating whether a class's cardinalities can be deleted.
   */
  def canDeleteCardinalitiesFromClass(
    canDeleteCardinalitiesFromClassRequest: CanDeleteCardinalitiesFromClassRequestV2,
    grant: ProjectAdminGrant,
  ): Task[CanDoResponseV2] =
    for {
      classIri   <- ZIO.succeed(canDeleteCardinalitiesFromClassRequest.classDefinition.classIri)
      ontologyIri = classIri.ontologyIri

      _ <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)

      // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
      taskResult <-
        IriLocker.runWithIriLock(canDeleteCardinalitiesFromClassRequest.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
          ensureOntologyBelongsToGrant(ontologyIri, grant) *>
            cardinalityHandler.canDeleteCardinalitiesFromClass(
              deleteCardinalitiesFromClassRequest = canDeleteCardinalitiesFromClassRequest,
              classIri = classIri,
              ontologyIri = ontologyIri,
            ),
        )
    } yield taskResult

  /**
   * FIXME(DSP-1856): Only works if a single cardinality is supplied.
   * Removes cardinalities (from class to properties) from class if properties are not used inside data.
   *
   * @param deleteCardinalitiesFromClassRequest the request to remove cardinalities.
   * @param grant                               the grant for the project the ontology belongs to.
   * @return a [[Ontology]] in the internal schema, containing the new class definition.
   */
  def deleteCardinalitiesFromClass(
    deleteCardinalitiesFromClassRequest: DeleteCardinalitiesFromClassRequestV2,
    grant: ProjectAdminGrant,
  ): Task[OntologyResponse] =
    for {
      classIri   <- ZIO.succeed(deleteCardinalitiesFromClassRequest.classDefinition.classIri)
      ontologyIri = classIri.ontologyIri

      _ <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)

      // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
      taskResult <- IriLocker.runWithIriLock(deleteCardinalitiesFromClassRequest.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
                      ensureOntologyBelongsToGrant(ontologyIri, grant) *>
                        cardinalityHandler.deleteCardinalitiesFromClass(
                          deleteCardinalitiesFromClassRequest = deleteCardinalitiesFromClassRequest,
                          classIri = classIri,
                          ontologyIri = ontologyIri,
                          requestingUser = grant.user,
                        ),
                    )
    } yield taskResult

  /**
   * Checks whether a class can be deleted.
   *
   * @param classIri the IRI of the class to be deleted.
   * @param requestingUser the User making the request.
   * @return a [[CanDoResponseV2]].
   */
  def canDeleteClass(classIri: ClassIri, requestingUser: User): Task[CanDoResponseV2] = for {
    _ <- ontologyRepo
           .findClassBy(classIri)
           .someOrFail(BadRequestException(s"Class ${classIri.shortName} does not exist"))
    userCanUpdateOntology <- isOntologyAdmin(classIri.ontologyIri, requestingUser)
    classIsUsed           <- iriService.isEntityUsed(classIri)
  } yield CanDoResponseV2.of(userCanUpdateOntology && !classIsUsed)

  def deleteClass(
    classIri: ClassIri,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[OntologyMetadata] = {
    val ontologyIri = classIri.ontologyIri

    val deleteClassTask = for {
      _        <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)
      ontology <- ensureOntologyBelongsToGrant(classIri.ontologyIri, grant)

      // Check that the ontology has not been updated by another user since the client last read it.
      _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(ontologyIri, lastModificationDate)

      // Check that the class exists.
      _ <- ZIO
             .fromOption(ontology.classes.get(classIri))
             .orElseFail(BadRequestException(s"Class ${classIri.shortName} does not exist"))

      // Check that the class isn't used in data or ontologies.
      _ <- ZIO
             .whenZIO(iriService.isEntityUsed(classIri)) {
               val msg =
                 s"Class ${classIri.shortName} cannot be deleted, because it is used in data or ontologies"
               ZIO.fail(BadRequestException(msg))
             }

      // Delete the class from the triplestore.

      currentTimeAndQuery <- DeleteClassQuery.build(classIri, LastModificationDate.from(lastModificationDate))
      (currentTime, query) = currentTimeAndQuery
      _                   <- save(query)
      updatedOntology      = ontology.copy(
                          metadata = ontology.metadata.copy(
                            lastModificationDate = Some(currentTime.value),
                          ),
                          classes = ontology.classes - classIri,
                        )
    } yield updatedOntology.metadata

    IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(deleteClassTask)
  }

  /**
   * Checks whether a property can be deleted.
   *
   * @param propertyIri    the IRI of the property to be deleted.
   * @param requestingUser the user making the request.
   *
   * @return a [[CanDoResponseV2]] indicating whether the property can be deleted.
   */
  def canDeleteProperty(propertyIri: PropertyIri, requestingUser: User): Task[CanDoResponseV2] = {
    val ontologyIri = propertyIri.ontologyIri
    for {
      property <- ontologyRepo
                    .findProperty(propertyIri)
                    .someOrFail(BadRequestException(s"Ontology ${ontologyIri.shortName} does not exist"))
      _ <- ZIO.when(property.isLinkValueProp)(ZIO.fail {
             val msg =
               s"A link value property cannot be deleted directly; check the corresponding link property instead"
             BadRequestException(msg)
           })
      userCanUpdateOntology <- isOntologyAdmin(propertyIri.ontologyIri, requestingUser)
      propertyIsUsed        <- iriService.isEntityUsed(propertyIri)
    } yield CanDoResponseV2.of(userCanUpdateOntology && !propertyIsUsed)
  }

  /**
   * Deletes a property. If the property is a link property, the corresponding link value property is also deleted.
   *
   * @param propertyIri          the IRI of the property to be deleted.
   * @param lastModificationDate the ontology's last modification date.
   * @param apiRequestID         the ID of the API request.
   * @param grant                the grant for the project the ontology belongs to.
   * @return a [[OntologyMetadata]].
   */
  def deleteProperty(
    propertyIri: PropertyIri,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[OntologyMetadata] = {
    val ontologyIri = propertyIri.ontologyIri

    val deleteTask: Task[OntologyMetadata] = for {
      _         <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)
      _         <- ensureOntologyBelongsToGrant(propertyIri.ontologyIri, grant)
      cacheData <- ontologyCache.getCacheData
      _         <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(ontologyIri, lastModificationDate)
      // Check that the property exists.
      ontology     = cacheData.ontologies(ontologyIri)
      propertyDef <-
        ZIO
          .fromOption(ontology.properties.get(propertyIri))
          .orElseFail(BadRequestException(s"Property ${propertyIri.shortName} does not exist"))

      _ <- ZIO.when(propertyDef.isLinkValueProp) {
             val msg =
               s"A link value property cannot be deleted directly; delete the corresponding link property instead"
             ZIO.fail(BadRequestException(msg))
           }

      maybeInternalLinkValuePropertyIri: Option[PropertyIri] =
        if (propertyDef.isLinkProp) {
          Some(propertyIri.toLinkValueProperty)
        } else {
          None
        }

      _ <- // Check that the property isn't used in data or ontologies.
        ZIO.fail {
          BadRequestException(
            s"Property ${propertyIri.shortName} cannot be deleted, because it is used in data or ontologies",
          )
        }.whenZIO(iriService.isEntityUsed(propertyIri))

      _ <- maybeInternalLinkValuePropertyIri match {
             case Some(internalLinkValuePropertyIri) =>
               ZIO
                 .fail(
                   BadRequestException(
                     s"Property ${propertyIri.shortName} cannot be deleted, because the corresponding link value property, ${internalLinkValuePropertyIri.shortName}, is used in data or ontologies",
                   ),
                 )
                 .whenZIO(iriService.isEntityUsed(internalLinkValuePropertyIri))
             case None => ZIO.unit
           }

      // Delete the property from the triplestore.
      currentTimeAndQuery <- DeletePropertyQuery.build(
                               propertyIri,
                               maybeInternalLinkValuePropertyIri,
                               LastModificationDate.from(lastModificationDate),
                             )
      (currentTime, query) = currentTimeAndQuery
      _                   <- save(query)

      propertiesToRemoveFromCache = Set(propertyIri) ++ maybeInternalLinkValuePropertyIri
      updatedOntology             =
        ontology.copy(
          metadata = ontology.metadata.copy(
            lastModificationDate = Some(currentTime.value),
          ),
          properties = ontology.properties -- propertiesToRemoveFromCache,
        )
    } yield updatedOntology.metadata
    IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(deleteTask)
  }

  /**
   * Checks whether an ontology can be deleted.
   *
   * @param ontologyIri the ontology to delete.
   * @param requestingUser the user making the request.
   * @return a [[CanDoResponseV2]] indicating whether an ontology can be deleted.
   */
  def canDeleteOntology(ontologyIri: OntologyIri, requestingUser: User): Task[CanDoResponseV2] = for {
    ontology <- ontologyRepo
                  .findById(ontologyIri)
                  .someOrFail(BadRequestException(s"Ontology ${ontologyIri.shortName} does not exist"))
    userCanUpdateOntology <- isOntologyAdmin(ontologyIri, requestingUser)
    subjectsUsingOntology <- ontologyTriplestoreHelpers.getSubjectsUsingOntology(ontology)
  } yield CanDoResponseV2.of(userCanUpdateOntology && subjectsUsingOntology.isEmpty)

  def deleteOntology(
    ontologyIri: OntologyIri,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[SuccessResponseV2] = {
    val deleteTask: Task[SuccessResponseV2] =
      for {
        _                     <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)
        ontology              <- ensureOntologyBelongsToGrant(ontologyIri, grant)
        _                     <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(ontologyIri, lastModificationDate)
        subjectsUsingOntology <- ontologyTriplestoreHelpers.getSubjectsUsingOntology(ontology)
        _                     <- ZIO.when(subjectsUsingOntology.nonEmpty) {
               val sortedSubjects = subjectsUsingOntology.map(s => "<" + s + ">").toVector.sorted.mkString(", ")
               val msg            =
                 s"Ontology ${ontologyIri.shortName} cannot be deleted, because of subjects that refer to it: $sortedSubjects"
               ZIO.fail(BadRequestException(msg))
             }
        _ <- save(DeleteOntologyQuery.build(ontologyIri))
      } yield SuccessResponseV2(s"Ontology ${converter.write(ontologyIri, ApiV2Complex)} has been deleted")
    IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(deleteTask)
  }

  /**
   * Creates a property in an existing ontology.
   *
   * @param req   the request to create the property.
   * @param grant the grant for the project the ontology belongs to.
   * @return a [[Ontology]] in the internal schema, the containing the definition of the new property.
   */
  def createProperty(req: CreatePropertyRequestV2, grant: ProjectAdminGrant): Task[OntologyResponse] =
    createProperty(req.propertyDefinition, req.lastModificationDate, req.apiRequestID, grant)

  def createProperty(
    propertyDefinition: PropertyDefinition,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[OntologyResponse] = {
    def makeTaskFuture(propertyIri: PropertyIri, ontologyIri: OntologyIri): Task[OntologyResponse] = {
      val predicates = propertyDefinition.predicates.values
      for {
        _ <- ensureOntologyBelongsToGrant(ontologyIri, grant)
        _ <- Validation
               .validate(
                 Predicate.requiredStringsWithLang(KnownIris.Rdfs.Label, predicates),
                 Predicate.optionalStringsWithLang(KnownIris.Rdfs.Comment, predicates),
               )
               .mapError(BadRequestException(_))
               .toZIO
        cacheData          <- ontologyCache.getCacheData
        internalPropertyDef = propertyDefinition

        // Check that the ontology exists and has not been updated by another user since the client last read it.
        _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(
               ontologyIri,
               lastModificationDate,
             )

        // Check that the property's rdf:type is owl:ObjectProperty.
        rdfType <- ZIO
                     .fromOption(internalPropertyDef.iriObject(KnownIris.Rdf.Type))
                     .orElseFail(BadRequestException(s"No rdf:type specified"))
        _ <- ZIO.when(rdfType != KnownIris.Owl.ObjectProperty) {
               ZIO.fail(BadRequestException(s"Invalid rdf:type for property: ${rdfType.shortName}"))
             }

        // Check that the property doesn't exist yet.
        ontology = cacheData.ontologies(ontologyIri)
        _       <- ZIO.when(ontology.properties.contains(propertyIri)) {
               val msg = s"Property ${propertyDefinition.propertyIri.shortName} already exists"
               ZIO.fail(BadRequestException(msg))
             }

        // Check that the property's IRI isn't already used for something else.
        _ <- ZIO.when(
               ontology.isNameUsed(propertyIri),
             ) {
               ZIO.fail(
                 BadRequestException(s"IRI ${propertyDefinition.propertyIri.shortName} is already used"),
               )
             }

        // Check that the base properties that have Knora IRIs are defined as Knora resource properties.

        knoraSuperProperties   = internalPropertyDef.subPropertyOf.collect { case iri: PropertyIri => iri }
        invalidSuperProperties = knoraSuperProperties.filterNot(baseProperty =>
                                   OntologyHelpers.isKnoraResourceProperty(
                                     baseProperty,
                                     cacheData,
                                   ) && baseProperty.toString != OntologyConstants.KnoraBase.ResourceProperty,
                                 )

        _ <- ZIO.when(invalidSuperProperties.nonEmpty) {
               val msg =
                 s"One or more specified base properties are invalid: ${invalidSuperProperties.map(_.shortName).mkString(", ")}"
               ZIO.fail(BadRequestException(msg))
             }

        // Check for rdfs:subPropertyOf cycles.

        allKnoraSuperPropertyIrisWithoutSelf: Set[PropertyRef] = knoraSuperProperties.flatMap { superPropertyIri =>
                                                                   cacheData.subPropertyOfRelations.getOrElse(
                                                                     superPropertyIri,
                                                                     Set.empty[PropertyRef],
                                                                   )
                                                                 }

        _ <- ZIO.when(allKnoraSuperPropertyIrisWithoutSelf.contains(propertyIri)) {
               val msg =
                 s"Property ${propertyDefinition.propertyIri.shortName} would have a cyclical rdfs:subPropertyOf"
               ZIO.fail(BadRequestException(msg))
             }

        // Check the property is a subproperty of knora-base:hasValue or knora-base:hasLinkTo, but not both.

        allKnoraSuperPropertyIris: Set[PropertyRef] = allKnoraSuperPropertyIrisWithoutSelf + propertyIri

        isValueProp     = allKnoraSuperPropertyIris.contains(KnownIris.KnoraBase.HasValue)
        isLinkProp      = allKnoraSuperPropertyIris.contains(KnownIris.KnoraBase.HasLinkTo)
        isLinkValueProp = allKnoraSuperPropertyIris.contains(KnownIris.KnoraBase.HasLinkToValue)
        isFileValueProp = allKnoraSuperPropertyIris.contains(KnownIris.KnoraBase.HasFileValue)

        _ <- ZIO.when(!isValueProp && !isLinkProp) {
               val msg =
                 s"Property ${propertyDefinition.propertyIri.shortName} would not be a subproperty of knora-api:hasValue or knora-api:hasLinkTo"
               ZIO.fail(BadRequestException(msg))
             }

        _ <- ZIO.when(isValueProp && isLinkProp) {
               val msg =
                 s"Property ${propertyDefinition.propertyIri.shortName} would be a subproperty of both knora-api:hasValue and knora-api:hasLinkTo"
               ZIO.fail(BadRequestException(msg))
             }

        // Don't allow new file value properties to be created.
        _ <- ZIO.when(isFileValueProp)(ZIO.fail(BadRequestException("New file value properties cannot be created")))

        // Don't allow new link value properties to be created directly, because we do that automatically when creating a link property.
        _ <- ZIO.when(isLinkValueProp) {
               val msg = "New link value properties cannot be created directly. Create a link property instead."
               ZIO.fail(BadRequestException(msg))
             }

        // If we're creating a link property, make the definition of the corresponding link value property.
        maybeLinkValuePropertyDef <-
          if (isLinkProp) {
            val linkValuePropertyDef = OntologyHelpers.linkPropertyDefToLinkValuePropertyDef(internalPropertyDef)

            if (ontology.properties.contains(linkValuePropertyDef.propertyIri)) {
              ZIO.fail(
                BadRequestException(s"Link value property ${linkValuePropertyDef.propertyIri.shortName} already exists"),
              )
            } else {
              ZIO.some(linkValuePropertyDef)
            }
          } else { ZIO.none }

        // Check that the subject class constraint, if provided, designates a Knora resource class that exists.
        maybeSubjectClassConstraint <-
          ZIO.foreach(internalPropertyDef.predicates.get(KnownIris.KnoraBase.SubjectClassConstraint)) { predicate =>
            ZIO.fromOption(predicate.singleClass).orElseFail(BadRequestException("Invalid knora-api:subjectType"))
          }
        _ <- ZIO.foreachDiscard(maybeSubjectClassConstraint) { subjectClassConstraint =>
               ZIO.unless(OntologyHelpers.isResourceClass(subjectClassConstraint, cacheData)) {
                 val msg = s"Invalid subject class constraint: ${subjectClassConstraint.shortName}"
                 ZIO.fail(BadRequestException(msg))
               }
             }

        // Check that the object class constraint designates an appropriate class that exists.

        objectClassConstraint <-
          ZIO
            .fromOption(
              internalPropertyDef.predicates.get(KnownIris.KnoraBase.ObjectClassConstraint).flatMap(_.singleClass),
            )
            .orElseFail(BadRequestException(s"No knora-api:objectType specified"))

        // If this is a value property, ensure its object class constraint is not LinkValue or a file value class.
        _ <-
          ZIO.when(
            !isLinkProp &&
              (objectClassConstraint.toString == OntologyConstants.KnoraBase.LinkValue
                || OntologyConstants.KnoraBase.FileValueClasses.contains(objectClassConstraint.toString)),
          ) {
            val msg =
              s"Invalid object class constraint for value property: ${objectClassConstraint.shortName}"
            ZIO.fail(BadRequestException(msg))
          }

        // Check that the subject class, if provided, is a subclass of the subject classes of the base properties.
        _ <- ZIO.attempt(maybeSubjectClassConstraint match {
               case Some(subjectClassConstraint) =>
                 OntologyCache.checkPropertyConstraint(
                   cacheData = cacheData,
                   internalPropertyIri = propertyIri,
                   constraintPredicateIri = KnownIris.KnoraBase.SubjectClassConstraint,
                   constraintValueToBeChecked = subjectClassConstraint,
                   allSuperPropertyIris = allKnoraSuperPropertyIris,
                   errorFun = { (msg: String) => throw BadRequestException(msg) },
                 )

               case None => ()
             })

        // Check that the object class is a subclass of the object classes of the base properties.

        _ <- ZIO.attempt(
               OntologyCache.checkPropertyConstraint(
                 cacheData = cacheData,
                 internalPropertyIri = propertyIri,
                 constraintPredicateIri = KnownIris.KnoraBase.ObjectClassConstraint,
                 constraintValueToBeChecked = objectClassConstraint,
                 allSuperPropertyIris = allKnoraSuperPropertyIris,
                 errorFun = { (msg: String) => throw BadRequestException(msg) },
               ),
             )

        // Check that the property definition doesn't refer to any ontologies of other projects.
        _ <- ZIO.attempt(
               OntologyCache.checkOntologyReferencesInPropertyDef(
                 ontologyCacheData = cacheData,
                 propertyDef = internalPropertyDef,
                 errorFun = { (msg: String) => throw BadRequestException(msg) },
               ),
             )

        _ <- ZIO.foreachDiscard(internalPropertyDef.listRootNode)(ensureListExists)

        // Add the property (and the link value property if needed) to the triplestore.
        query <- CreatePropertyQuery.build(internalPropertyDef, maybeLinkValuePropertyDef, lastModificationDate)
        _     <- save(query)

        // Read the data back from the cache.
        response <- ontologyCacheHelpers.getPropertyDefinitions(
                      Set(RequestedEntity.internal(propertyIri)),
                      allLanguages = true,
                      grant.user,
                    )
      } yield response
    }

    for {
      propertyIri <- ZIO.succeed(propertyDefinition.propertyIri)
      ontologyIri  = propertyIri.ontologyIri

      _ <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)

      // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
      taskResult <- IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
                      makeTaskFuture(propertyIri, ontologyIri),
                    )
    } yield taskResult
  }

  private def ensureListExists(rootNode: IRI): Task[Unit] =
    ZIO
      .fail(BadRequestException(s"<$rootNode> is not the root node of an existing list."))
      .unlessZIO(
        ZIO
          .fromEither(ListIri.from(rootNode))
          .foldZIO(_ => ZIO.succeed(false), listsResponder.rootNodeExists),
      )
      .unit

  /**
   * Changes the values of `salsah-gui:guiElement` and `salsah-gui:guiAttribute` in a property definition.
   *
   * @param changePropertyGuiElementRequest the request to change the property's GUI element and GUI attribute.
   * @param grant                           the grant for the project the ontology belongs to.
   * @return a [[Ontology]] containing the modified property definition.
   */
  def changePropertyGuiElement(
    changePropertyGuiElementRequest: ChangePropertyGuiElementRequest,
    grant: ProjectAdminGrant,
  ): Task[OntologyResponse] = {
    def makeTaskFuture(propertyIri: PropertyIri, ontologyIri: OntologyIri): Task[OntologyResponse] = for {
      _         <- ensureOntologyBelongsToGrant(ontologyIri, grant)
      cacheData <- ontologyCache.getCacheData

      ontology = cacheData.ontologies(ontologyIri)

      currentReadPropertyInfo <-
        ZIO
          .fromOption(ontology.properties.get(propertyIri))
          .orElseFail(NotFoundException(s"Property ${changePropertyGuiElementRequest.propertyIri.shortName} not found"))

      // Check that the ontology exists and has not been updated by another user since the client last read it.
      _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(
             ontologyIri,
             changePropertyGuiElementRequest.lastModificationDate,
           )

      // If this is a link property, also change the GUI element and attribute of the corresponding link value property.
      maybeCurrentLinkValueReadPropertyInfo <-
        if (currentReadPropertyInfo.isLinkProp) {
          val linkValuePropertyIri = propertyIri.toLinkValueProperty
          ZIO
            .fromOption(ontology.properties.get(linkValuePropertyIri))
            .mapBoth(
              _ => InconsistentRepositoryDataException(s"Link value property $linkValuePropertyIri not found"),
              Some(_),
            )
        } else {
          ZIO.none
        }

      newGuiAttributes = Predicate(
                           KnownIris.SalsahGui.GuiAttribute,
                           changePropertyGuiElementRequest.newGuiObject.guiAttributes.toSeq
                             .map(attribute => StringLiteralV2.from(attribute.value)),
                         )
      currentProperty = currentReadPropertyInfo.definition
      newProperty     =
        currentProperty.copy(predicates =
          currentProperty.predicates + (newGuiAttributes.predicateIri -> newGuiAttributes),
        )
      _ <- ZIO.foreachDiscard(newProperty.listRootNode)(ensureListExists)

      // Do the update.
      currentTime      <- Clock.instant
      newGuiElementIri <-
        ZIO
          .foreach(changePropertyGuiElementRequest.newGuiObject.guiElement)(guiElement =>
            ZIO.fromEither(IndividualIri.from(guiElement.value)),
          )
          .mapError(BadRequestException.apply)
      newGuiAttributeIris =
        changePropertyGuiElementRequest.newGuiObject.guiAttributes.map(guiAttribute => guiAttribute.value)
      updateSparql = ChangePropertyGuiElementQuery.build(
                       ontologyIri = ontologyIri,
                       propertyIri = propertyIri,
                       maybeLinkValuePropertyIri = maybeCurrentLinkValueReadPropertyInfo.map(_.propertyIri),
                       maybeNewGuiElement = newGuiElementIri,
                       newGuiAttributes = newGuiAttributeIris,
                       lastModificationDate = changePropertyGuiElementRequest.lastModificationDate,
                       currentTime = currentTime,
                     )
      _ <- save(updateSparql)

      // Read the data back from the cache.
      response <- ontologyCacheHelpers.getPropertyDefinitions(
                    Set(RequestedEntity.internal(propertyIri)),
                    allLanguages = true,
                    grant.user,
                  )
    } yield response

    for {
      propertyIri <- ZIO.succeed(changePropertyGuiElementRequest.propertyIri)
      ontologyIri  = propertyIri.ontologyIri

      _ <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)

      // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
      taskResult <- IriLocker.runWithIriLock(changePropertyGuiElementRequest.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
                      makeTaskFuture(propertyIri, ontologyIri),
                    )
    } yield taskResult
  }

  /**
   * Changes the values of `rdfs:label` or `rdfs:comment` in a property definition.
   *
   * @param changeReq the request to change the property's labels or comments.
   * @param grant     the grant for the project the ontology belongs to.
   * @return a [[Ontology]] containing the modified property definition.
   */
  def changePropertyLabelsOrComments(
    changeReq: ChangePropertyLabelsOrCommentsRequestV2,
    grant: ProjectAdminGrant,
  ): Task[OntologyResponse] =
    IriLocker.runWithIriLock(changeReq.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI) {
      val ontologyIri = changeReq.propertyIri.ontologyIri
      for {
        _        <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)
        ontology <- ensureOntologyBelongsToGrant(ontologyIri, grant)

        currentReadPropertyInfo <-
          ZIO
            .fromOption(ontology.properties.get(changeReq.propertyIri))
            .orElseFail(NotFoundException(s"Property ${changeReq.propertyIri.shortName} not found"))

        // Check that the ontology exists and has not been updated by another user since the client last read it.
        lmd = LastModificationDate.from(changeReq.lastModificationDate)
        _  <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(changeReq.propertyIri.ontologyIri, lmd)

        // If this is a link property, also change the labels/comments of the corresponding link value property.
        maybeCurrentLinkValueReadPropertyInfo <-
          if (currentReadPropertyInfo.isLinkProp) {
            val linkValuePropertyIri = changeReq.propertyIri.toLinkValueProperty
            ZIO
              .fromOption(ontology.properties.get(linkValuePropertyIri))
              .mapBoth(
                _ => InconsistentRepositoryDataException(s"Link value property $linkValuePropertyIri not found"),
                Some(_),
              )
          } else {
            ZIO.none
          }

        // Do the update.
        update <- ChangePropertyLabelsOrCommentsQuery.build(
                    changeReq.propertyIri,
                    changeReq.predicateToUpdate,
                    changeReq.newObjects,
                    maybeCurrentLinkValueReadPropertyInfo.map(_.propertyIri),
                    lmd,
                  )
        _ <- save(update)

        // Read the data back from the cache.
        response <- ontologyCacheHelpers.getPropertyDefinitions(
                      Set(RequestedEntity.internal(changeReq.propertyIri)),
                      allLanguages = true,
                      grant.user,
                    )
      } yield response
    }

  /**
   * Changes the values of `rdfs:label` or `rdfs:comment` in a class definition.
   *
   * @param req   the request to change the class's labels or comments.
   * @param grant the grant for the project the ontology belongs to.
   * @return a [[Ontology]] containing the modified class definition.
   */
  def changeClassLabelsOrComments(
    req: ChangeClassLabelsOrCommentsRequestV2,
    grant: ProjectAdminGrant,
  ): Task[OntologyResponse] =
    IriLocker.runWithIriLock(req.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI) {
      val lmd = LastModificationDate.from(req.lastModificationDate)
      for {
        _ <- OntologyHelpers.checkOntologyIriForUpdate(req.classIri.ontologyIri)
        _ <- ensureOntologyBelongsToGrant(req.classIri.ontologyIri, grant)
        _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(req.classIri.ontologyIri, lmd)

        // Do the update.
        update <- ChangeClassLabelsOrCommentsQuery.build(req.classIri, req.predicateToUpdate, req.newObjects, lmd)
        _      <- save(update)

        // Read the data back from the cache.
        response <- ontologyCacheHelpers.getClassDefinitions(
                      Set(RequestedEntity.internal(req.classIri)),
                      allLanguages = true,
                      grant.user,
                    )
      } yield response
    }

  def deletePropertyComment(
    propertyIri: PropertyIri,
    lastModificationDate: LastModificationDate,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[OntologyResponse] = IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI) {
    val ontologyIri = propertyIri.ontologyIri
    for {
      _                <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)
      _                <- ensureOntologyBelongsToGrant(ontologyIri, grant)
      _                <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(ontologyIri, lastModificationDate)
      propertyToUpdate <- ontologyRepo
                            .findProperty(propertyIri)
                            .someOrFail(NotFoundException(s"Ontology ${ontologyIri.shortName} not found"))
      hasComment = propertyToUpdate.definition.predicates.contains(KnownIris.Rdfs.Comment)
      query     <- DeletePropertyCommentsQuery.build(propertyIri, propertyToUpdate.linkValueProperty, lastModificationDate)
      _         <- save(Update(query)).when(hasComment)
      response  <-
        ontologyCacheHelpers.getPropertyDefinitions(
          Set(RequestedEntity.internal(propertyIri)),
          allLanguages = true,
          grant.user,
        )
    } yield response
  }

  /**
   * Delete the `rdfs:comment` in a class definition.
   *
   * @param classIri             the IRI of the class to be modified.
   * @param lastModificationDate the last modification date of the ontology.
   * @param apiRequestID         the api request ID.
   * @param grant                the grant for the project the ontology belongs to.
   *
   * @return a [[Ontology]] containing the modified class definition.
   */
  def deleteClassComment(
    classIri: ClassIri,
    lastModificationDate: LastModificationDate,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[OntologyResponse] = IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI) {
    for {
      _             <- OntologyHelpers.checkOntologyIriForUpdate(classIri.ontologyIri)
      _             <- ensureOntologyBelongsToGrant(classIri.ontologyIri, grant)
      _             <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(classIri.ontologyIri, lastModificationDate)
      classToUpdate <- ontologyRepo
                         .findClassBy(classIri)
                         .someOrFail(NotFoundException(s"Class ${classIri.shortName} not found"))
      hasComment = classToUpdate.definition.predicates.contains(KnownIris.Rdfs.Comment)
      query     <- DeleteClassCommentsQuery.build(classIri, lastModificationDate)
      _         <- save(Update(query)).when(hasComment)
      response  <- ontologyCacheHelpers.getClassDefinitions(
                    Set(RequestedEntity.internal(classIri)),
                    allLanguages = true,
                    grant.user,
                  )
    } yield response
  }
}

object OntologyResponderV2 {
  val layer = ZLayer.derive[OntologyResponderV2]
}
