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

import dsp.errors.*
import org.knora.webapi.*
import org.knora.webapi.messages.*
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.OntologyConstants.Rdfs
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.v2.responder.CanDoResponseV2
import org.knora.webapi.messages.v2.responder.SuccessResponseV2
import org.knora.webapi.messages.v2.responder.ontologymessages.*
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
import org.knora.webapi.slice.common.KnoraIris.OntologyIri
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.api.ProjectAdminGrant
import org.knora.webapi.slice.ontology.domain.model.Cardinality
import org.knora.webapi.slice.ontology.domain.model.OntologyName
import org.knora.webapi.slice.ontology.domain.service.CardinalityService
import org.knora.webapi.slice.ontology.domain.service.ChangeCardinalityCheckResult.CanSetCardinalityCheckResult
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.domain.service.OntologyTriplestoreHelpers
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
 *
 * The API v2 ontology responder reads ontologies from two sources:
 *
 * - The triplestore.
 * - The constant knora-api v2 ontologies that are defined in Scala rather than in the triplestore, [[KnoraBaseToApiV2SimpleTransformationRules]] and [[KnoraBaseToApiV2ComplexTransformationRules]].
 *
 * It maintains an in-memory cache of all ontology data. This cache can be refreshed by using [[OntologyCache.refreshCache]].
 *
 * Read requests to the ontology responder may contain internal or external IRIs as needed. Response messages from the
 * ontology responder will contain internal IRIs and definitions, unless a constant API v2 ontology was requested,
 * in which case the response will be in the requested API v2 schema.
 *
 * In API v2, the ontology responder can also create and update ontologies. Update requests must contain
 * [[ApiV2Complex]] IRIs and definitions.
 *
 * The API v1 ontology responder, which is read-only, delegates most of its work to this responder.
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
)(implicit val stringFormatter: StringFormatter) {

  /**
   * Checks whether a certain Knora resource or value class is a subclass of another class.
   *
   * @param subClassIri   the IRI of the resource or value class whose subclassOf relations have to be checked.
   * @param superClassIri the IRI of the resource or value class to check for (whether it is a super class of `subClassIri` or not).
   * @return a [[CheckSubClassResponseV2]].
   */
  def checkSubClassV2(subClassIri: SmartIri, superClassIri: SmartIri): Task[CheckSubClassResponseV2] =
    for {
      cacheData  <- ontologyCache.getCacheData
      isSubClass <- ZIO
                      .fromOption(cacheData.classToSuperClassLookup.get(subClassIri))
                      .mapBoth(_ => BadRequestException(s"Class $subClassIri not found"), _.contains(superClassIri))
    } yield CheckSubClassResponseV2(isSubClass)

  /**
   * Gets the metadata describing the ontologies that belong to selected projects, or to all projects.
   *
   * @param projectIris    the IRIs of the projects selected, or an empty set if all projects are selected.
   * @return a [[ReadOntologyMetadataV2]].
   */
  def getOntologyMetadataForProjects(projectIris: Set[ProjectIri]): Task[ReadOntologyMetadataV2] = for {
    allOntologies <- ontologyRepo.findAll().map(_.map(_.ontologyMetadata).toSet)
    ontologies     = allOntologies.filter(ontology => projectIris.contains(ontology.projectIri.orNull))
  } yield ReadOntologyMetadataV2(ontologies)

  def getOntologyMetadataForProject(projectIris: ProjectIri): Task[ReadOntologyMetadataV2] =
    getOntologyMetadataForProjects(Set(projectIris))

  def getOntologyMetadataForAllProjects: Task[ReadOntologyMetadataV2] =
    ontologyRepo.findAll().map(_.map(_.ontologyMetadata).toSet).map(ReadOntologyMetadataV2.apply)

  /**
   * Requests the entities defined in the given ontology.
   *
   * @param ontologyIri    the IRI (internal or external) of the ontology to be queried.
   * @param requestingUser the user making the request.
   * @return a [[ReadOntologyV2]].
   */
  def getOntologyEntitiesV2(
    ontologyIri: OntologyIri,
    allLanguages: Boolean,
    requestingUser: User,
  ): Task[ReadOntologyV2] =
    for {
      ontology <- getOntologyOrFailNotFound(ontologyIri)
      _        <- ZIO
             .fail(BadRequestException(s"The standoff ontology is not available in the API v2 simple schema"))
             .when(
               ontologyIri.ontologyName.value == "standoff" &&
                 ontologyIri.smartIri.getOntologySchema.contains(ApiV2Simple),
             )
      // Are we returning data in the user's preferred language, or in all available languages?
      userLang = Some(requestingUser.lang).filter(_ => !allLanguages)
    } yield ontology.copy(userLang = userLang)

  def getPropertyFromOntologyV2(
    propertyIri: PropertyIri,
    allLanguages: Boolean,
    requestingUser: User,
  ): Task[ReadOntologyV2] =
    getPropertyDefinitionsFromOntologyV2(Set(propertyIri.smartIri), allLanguages, requestingUser)

  /**
   * Requests information about properties in a single ontology.
   *
   * @param propertyIris   the IRIs (internal or external) of the properties to query for.
   * @param requestingUser the user making the request.
   * @return a [[ReadOntologyV2]].
   */
  def getPropertiesFromOntologyV2(
    propertyIris: Set[PropertyIri],
    allLanguages: Boolean,
    requestingUser: User,
  ): Task[ReadOntologyV2] =
    getPropertyDefinitionsFromOntologyV2(propertyIris.map(_.smartIri), allLanguages, requestingUser)

  def getPropertyDefinitionsFromOntologyV2(
    propertyIris: Set[SmartIri],
    allLanguages: Boolean,
    requestingUser: User,
  ): Task[ReadOntologyV2] =
    for {
      ontologyIri <- ZIO
                       .succeed(propertyIris.map(_.ontologyIri))
                       .filterOrFail(_.size == 1)(BadRequestException(s"Only one ontology may be queried per request"))
                       .map(_.head)
      ontology             <- getOntologyOrFailNotFound(ontologyIri)
      propertyInfoResponse <- ontologyCacheHelpers.getEntityInfoResponseV2(propertyIris = propertyIris)
      userLang              = if allLanguages then None else Some(requestingUser.lang)
    } yield ReadOntologyV2(
      ontologyMetadata = ontology.ontologyMetadata,
      properties = propertyInfoResponse.propertyInfoMap,
      userLang = userLang,
    )

  /**
   * Creates a new, empty ontology.
   *
   * @param createOntologyRequest the request message.
   * @return a [[SuccessResponseV2]].
   */
  def createOntology(
    createOntologyRequest: CreateOntologyRequestV2,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyMetadataV2] = {
    def makeTaskFuture(ontologyIri: OntologyIri): Task[ReadOntologyMetadataV2] =
      for {
        _ <- ontologyRepo
               .findById(ontologyIri)
               .filterOrFail(_.isEmpty)(
                 BadRequestException(
                   s"Ontology ${ontologyIri.toComplexSchema.toIri} cannot be created, because it already exists",
                 ),
               )

        // If this is a shared ontology, make sure it's in the default shared ontologies project.
        _ <-
          ZIO.when(
            createOntologyRequest.isShared && grant.project.id != OntologyConstants.KnoraAdmin.DefaultSharedOntologiesProject,
          ) {
            val msg =
              s"Shared ontologies must be created in project <${OntologyConstants.KnoraAdmin.DefaultSharedOntologiesProject}>"
            ZIO.fail(BadRequestException(msg))
          }

        // If it's in the default shared ontologies project, make sure it's a shared ontology.
        _ <-
          ZIO.when(
            !createOntologyRequest.isShared && grant.project.id == OntologyConstants.KnoraAdmin.DefaultSharedOntologiesProject,
          ) {
            val msg =
              s"Ontologies created in project <${OntologyConstants.KnoraAdmin.DefaultSharedOntologiesProject}> must be shared"
            ZIO.fail(BadRequestException(msg))
          }

        // Create the ontology.
        result <- CreateOntologyQuery.build(
                    ontologyIri = ontologyIri,
                    projectIri = grant.project.id,
                    isShared = createOntologyRequest.isShared,
                    ontologyLabel = createOntologyRequest.label,
                    ontologyComment = createOntologyRequest.comment,
                  )
        (lastModDate, sparql) = result
        _                    <- save(sparql)
      } yield ReadOntologyMetadataV2(ontologies =
        Set(
          OntologyMetadataV2(
            ontologyIri = ontologyIri.smartIri,
            projectIri = Some(grant.project.id),
            label = Some(createOntologyRequest.label),
            comment = createOntologyRequest.comment,
            lastModificationDate = Some(lastModDate.value),
          ).unescape,
        ),
      )

    for {
      // Check that the ontology name is valid.
      validOntologyName <-
        ZIO
          .fromEither(OntologyName.from(createOntologyRequest.ontologyName))
          .mapError(BadRequestException.apply)
          .filterOrFail(!_.isBuiltIn)(BadRequestException("A built in ontology cannot be created"))

      // Make the internal ontology IRI.
      ontologyIri: OntologyIri =
        OntologyIri.makeNew(
          validOntologyName,
          createOntologyRequest.isShared,
          Some(grant.project.shortcode),
          stringFormatter,
        )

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
   * @return a [[ReadOntologyMetadataV2]] containing the new metadata.
   */
  def changeOntologyMetadata(
    ontologyIri: OntologyIri,
    label: Option[String],
    comment: Option[NonEmptyString],
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyMetadataV2] = IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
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
    } yield ReadOntologyMetadataV2(
      Set(
        OntologyMetadataV2(
          ontologyIri = ontologyIri.toInternalSchema,
          projectIri = Some(grant.project.id),
          label = label.orElse(ontology.ontologyMetadata.label),
          comment = comment.orElse(ontology.ontologyMetadata.comment),
          lastModificationDate = updated.ontologyLastModificationDate(ontologyIri).map(_.value),
        ).unescape,
      ),
    ),
  )

  private def getOntologyOrFailNotFound(iri: OntologyIri) =
    ontologyRepo.findById(iri).someOrFail(NotFoundException(s"Ontology not found: ${iri.toComplexSchema}"))

  private def ensureOntologyBelongsToGrant(ontologyIri: OntologyIri, grant: ProjectAdminGrant): Task[ReadOntologyV2] =
    getOntologyOrFailNotFound(ontologyIri).filterOrFail(_.ontologyMetadata.projectIri.contains(grant.project.id))(
      ForbiddenException(
        s"Ontology ${ontologyIri.toComplexSchema} does not belong to project ${grant.project.id.value}.",
      ),
    )

  private def isOntologyAdmin(ontologyIri: OntologyIri, user: User): Task[Boolean] = for {
    ontology <- ontologyRepo
                  .findById(ontologyIri)
                  .someOrFail(NotFoundException(s"Ontology ${ontologyIri.toComplexSchema} not found"))
    projectIri <- ZIO
                    .fromOption(ontology.projectIri)
                    .orElseFail(NotFoundException(s"Project IRI not found for ontology ${ontologyIri.toComplexSchema}"))
  } yield user.permissions.isSystemAdmin || user.permissions.isProjectAdmin(projectIri)

  def deleteOntologyComment(
    ontologyIri: OntologyIri,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyMetadataV2] = IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
    for {
      _           <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)
      ontology    <- ensureOntologyBelongsToGrant(ontologyIri, grant)
      lmd          = LastModificationDate.from(lastModificationDate)
      _           <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(ontologyIri, lmd)
      deleteQuery <- DeleteOntologyCommentQuery.build(ontologyIri, lmd)
      updated     <- save(deleteQuery)
    } yield ReadOntologyMetadataV2(
      Set(
        OntologyMetadataV2(
          ontologyIri = ontologyIri.toInternalSchema,
          projectIri = Some(grant.project.id),
          label = ontology.ontologyMetadata.label,
          comment = None,
          lastModificationDate = updated.ontologyLastModificationDate(ontologyIri).map(_.value),
        ).unescape,
      ),
    ),
  )

  /**
   * Creates a class in an existing ontology.
   *
   * @param createClassRequest the request to create the class.
   * @param grant              the grant for the project the ontology belongs to.
   * @return a [[ReadOntologyV2]] in the internal schema, the containing the definition of the new class.
   */
  def createClass(createClassRequest: CreateClassRequestV2, grant: ProjectAdminGrant): Task[ReadOntologyV2] = {
    val task =
      for {
        predicates          = createClassRequest.classInfoContent.predicates.values
        externalClassIri    = createClassRequest.classInfoContent.classIri
        externalOntologyIri = externalClassIri.getOntologyFromEntity

        _ <- ontologyCacheHelpers.validateOntologyAndEntityIrisForUpdate(externalOntologyIri, externalClassIri)

        internalClassIri    = externalClassIri.toOntologySchema(InternalSchema)
        internalOntologyIri = externalOntologyIri.toOntologySchema(InternalSchema)

        // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
        _ <- ensureOntologyBelongsToGrant(OntologyIri.unsafeFrom(internalOntologyIri), grant)
        _ <- Validation
               .validate(
                 PredicateInfoV2.checkRequiredStringLiteralWithLanguageTag(Rdfs.Label, predicates),
                 PredicateInfoV2.checkOptionalStringLiteralWithLanguageTag(Rdfs.Comment, predicates),
               )
               .mapError(BadRequestException.apply)
               .toZIO
        cacheData                           <- ontologyCache.getCacheData
        internalClassDef: ClassInfoContentV2 = createClassRequest.classInfoContent.toOntologySchema(InternalSchema)

        // Check that the ontology exists and has not been updated by another user since the client last read it.
        _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(
               internalOntologyIri,
               createClassRequest.lastModificationDate,
             )
        // Check that the class's rdf:type is owl:Class.

        rdfType <- ZIO
                     .fromOption(internalClassDef.getIriObject(SmartIris.Rdf.Type))
                     .orElseFail(BadRequestException(s"No rdf:type specified"))
        _ <- ZIO.when(rdfType != SmartIris.Owl.Class) {
               ZIO.fail(BadRequestException(s"Invalid rdf:type for property: $rdfType"))
             }

        ontology = cacheData.ontologies(internalOntologyIri)

        // Check that the class doesn't exist yet.
        _ <- ZIO.when(ontology.classes.contains(internalClassIri)) {
               ZIO.fail(BadRequestException(s"Class ${createClassRequest.classInfoContent.classIri} already exists"))
             }

        // Check that the class's IRI isn't already used for something else.
        _ <-
          ZIO.when(ontology.properties.contains(internalClassIri) || ontology.individuals.contains(internalClassIri)) {
            ZIO.fail(BadRequestException(s"IRI ${createClassRequest.classInfoContent.classIri} is already used"))
          }

        // Check that the base classes that have Knora IRIs are defined as Knora resource classes.
        missingBaseClasses =
          internalClassDef.subClassOf
            .filter(_.isKnoraInternalEntityIri)
            .filter(baseClassIri => !OntologyHelpers.isKnoraInternalResourceClass(baseClassIri, cacheData))
        _ <- ZIO.when(missingBaseClasses.nonEmpty) {
               val msg = s"One or more specified base classes are invalid: ${missingBaseClasses.mkString(", ")}"
               ZIO.fail(BadRequestException(msg))
             }

        // Check for rdfs:subClassOf cycles.

        allBaseClassIrisWithoutSelf: Set[SmartIri] = internalClassDef.subClassOf.flatMap { baseClassIri =>
                                                       cacheData.classToSuperClassLookup
                                                         .getOrElse(baseClassIri, Set.empty[SmartIri])
                                                         .toSet
                                                     }

        _ <- ZIO.when(allBaseClassIrisWithoutSelf.contains(internalClassIri)) {
               val msg = s"Class ${createClassRequest.classInfoContent.classIri} would have a cyclical rdfs:subClassOf"
               ZIO.fail(BadRequestException(msg))
             }

        // Check that the class is a subclass of knora-base:Resource.
        allBaseClassIris: Seq[SmartIri] = internalClassIri +: allBaseClassIrisWithoutSelf.toSeq
        _                              <- ZIO.when(!allBaseClassIris.contains(SmartIris.KnoraBase.Resource)) {
               val msg =
                 s"Class ${createClassRequest.classInfoContent.classIri} would not be a subclass of knora-api:Resource"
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

        // Check that the class definition doesn't refer to any non-shared ontologies in other projects.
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
        response <- ontologyCacheHelpers.getClassDefinitionsFromOntologyV2(
                      classIris = Set(internalClassIri),
                      allLanguages = true,
                      requestingUser = grant.user,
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
  def changeGuiOrder(changeGuiOrderRequest: ChangeGuiOrderRequestV2, grant: ProjectAdminGrant): Task[ReadOntologyV2] = {
    def makeTaskFuture(internalClassIri: SmartIri, internalOntologyIri: SmartIri): Task[ReadOntologyV2] =
      for {
        _                                   <- ensureOntologyBelongsToGrant(OntologyIri.unsafeFrom(internalOntologyIri), grant)
        cacheData                           <- ontologyCache.getCacheData
        internalClassDef: ClassInfoContentV2 = changeGuiOrderRequest.classInfoContent.toOntologySchema(InternalSchema)

        // Check that the ontology exists and has not been updated by another user since the client last read it.
        _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(
               internalOntologyIri,
               changeGuiOrderRequest.lastModificationDate,
             )

        // Check that the class's rdf:type is owl:Class.
        rdfType <- ZIO
                     .fromOption(internalClassDef.getIriObject(SmartIris.Rdf.Type))
                     .orElseFail(BadRequestException(s"No rdf:type specified"))
        _ <- ZIO.when(rdfType != SmartIris.Owl.Class) {
               ZIO.fail(BadRequestException(s"Invalid rdf:type for property: $rdfType"))
             }

        // Check that the class exists.
        ontology              = cacheData.ontologies(internalOntologyIri)
        currentReadClassInfo <-
          ZIO
            .fromOption(ontology.classes.get(internalClassIri))
            .orElseFail(BadRequestException(s"Class ${changeGuiOrderRequest.classInfoContent.classIri} does not exist"))

        // Check that the properties submitted already have cardinalities.
        wrongProperties: Set[SmartIri] =
          internalClassDef.directCardinalities.keySet -- currentReadClassInfo.entityInfoContent.directCardinalities.keySet
        _ <- ZIO.when(wrongProperties.nonEmpty) {
               val msg =
                 s"One or more submitted properties do not have cardinalities in class ${changeGuiOrderRequest.classInfoContent.classIri}: ${wrongProperties
                     .map(_.toOntologySchema(ApiV2Complex))
                     .mkString(", ")}"
               ZIO.fail(BadRequestException(msg))
             }

        linkValuePropCardinalities = internalClassDef.directCardinalities.filter {
                                       case (propertyIri: SmartIri, _: KnoraCardinalityInfo) =>
                                         val propertyDef = cacheData
                                           .ontologies(propertyIri.getOntologyFromEntity)
                                           .properties(propertyIri)
                                         propertyDef.isLinkProp
                                     }.map {
                                       case (
                                             propertyIri: SmartIri,
                                             cardinalityWithCurrentGuiOrder: KnoraCardinalityInfo,
                                           ) =>
                                         propertyIri.fromLinkPropToLinkValueProp -> cardinalityWithCurrentGuiOrder
                                     }

        internalClassDefWithLinkValueProps = internalClassDef.directCardinalities ++ linkValuePropCardinalities

        // Make an updated class definition.

        newReadClassInfo =
          currentReadClassInfo.copy(
            entityInfoContent = currentReadClassInfo.entityInfoContent.copy(
              directCardinalities = currentReadClassInfo.entityInfoContent.directCardinalities.map {
                case (propertyIri: SmartIri, cardinalityWithCurrentGuiOrder: KnoraCardinalityInfo) =>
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
                        ontologyIri = OntologyIri.unsafeFrom(internalOntologyIri),
                        classIri = internalClassIri,
                        newCardinalities = newReadClassInfo.entityInfoContent.directCardinalities,
                        lastModificationDate = changeGuiOrderRequest.lastModificationDate,
                        currentTime = currentTime,
                      )
        _ <- save(updateQuery)

        // Read the data back from the cache.
        response <- ontologyCacheHelpers.getClassDefinitionsFromOntologyV2(
                      classIris = Set(internalClassIri),
                      allLanguages = true,
                      requestingUser = grant.user,
                    )
      } yield response

    for {
      externalClassIri   <- ZIO.succeed(changeGuiOrderRequest.classInfoContent.classIri)
      externalOntologyIri = externalClassIri.getOntologyFromEntity

      _ <- ontologyCacheHelpers.validateOntologyAndEntityIrisForUpdate(externalOntologyIri, externalClassIri)

      internalClassIri    = externalClassIri.toOntologySchema(InternalSchema)
      internalOntologyIri = externalOntologyIri.toOntologySchema(InternalSchema)

      // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
      taskResult <- IriLocker.runWithIriLock(changeGuiOrderRequest.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
                      makeTaskFuture(internalClassIri, internalOntologyIri),
                    )
    } yield taskResult
  }

  /**
   * Adds cardinalities to an existing class definition.
   *
   * @param addCardinalitiesRequest the request to add the cardinalities.
   * @param grant                   the grant for the project the ontology belongs to.
   * @return a [[ReadOntologyV2]] in the internal schema, containing the new class definition.
   */
  def addCardinalitiesToClass(
    addCardinalitiesRequest: AddCardinalitiesToClassRequestV2,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyV2] = {
    val task = for {
      classInfo       <- ZIO.succeed(addCardinalitiesRequest.classInfoContent)
      resourceClassIri = classInfo.resourceClassIri
      ontologyIri      = resourceClassIri.ontologyIri

      _ <- ontologyCacheHelpers.validateOntologyAndEntityIrisForUpdate(resourceClassIri)
      _ <- ensureOntologyBelongsToGrant(ontologyIri, grant)

      cacheData                           <- ontologyCache.getCacheData
      internalClassDef: ClassInfoContentV2 = classInfo.toOntologySchema(InternalSchema)

      // Check that the ontology exists and has not been updated by another user since the client last read it.
      _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(
             ontologyIri,
             addCardinalitiesRequest.lastModificationDate,
           )

      // Check that the class's rdf:type is owl:Class.
      rdfType <- ZIO
                   .fromOption(internalClassDef.getIriObject(SmartIris.Rdf.Type))
                   .orElseFail(BadRequestException(s"No rdf:type specified"))
      _ <- ZIO.when(rdfType != SmartIris.Owl.Class) {
             ZIO.fail(BadRequestException(s"Invalid rdf:type for property: $rdfType"))
           }

      // Check that cardinalities were submitted.
      _ <- ZIO.when(internalClassDef.directCardinalities.isEmpty) {
             ZIO.fail(BadRequestException("No cardinalities specified"))
           }

      // Check that the class exists, that it's a Knora resource class, and that the submitted cardinalities aren't for properties that already have cardinalities
      // directly defined on the class.
      ontology               = cacheData.ontologies(ontologyIri.toInternalSchema)
      existingReadClassInfo <-
        ZIO
          .fromOption(ontology.classes.get(resourceClassIri.toInternalSchema))
          .orElseFail(
            BadRequestException(s"Class ${classInfo.classIri} does not exist"),
          )

      existingClassDef: ClassInfoContentV2 = existingReadClassInfo.entityInfoContent

      redundantCardinalities = existingClassDef.directCardinalities.keySet
                                 .intersect(internalClassDef.directCardinalities.keySet)

      _ <- ZIO.when(redundantCardinalities.nonEmpty) {
             val msg =
               s"The cardinalities of ${classInfo.classIri} already include the following property or properties: ${redundantCardinalities
                   .mkString(", ")}"
             ZIO.fail(BadRequestException(msg))
           }

      // Is there any property with minCardinality>0 or Cardinality=1?
      hasCardinality: Option[(SmartIri, KnoraCardinalityInfo)] =
        classInfo.directCardinalities.find { case (_, constraint: KnoraCardinalityInfo) =>
          constraint.cardinality.min > 0
        }

      _ <- hasCardinality match {
             case Some((propIri: SmartIri, cardinality: KnoraCardinalityInfo)) =>
               ZIO
                 .fail(
                   BadRequestException(
                     s"Cardinality ${cardinality.toString} for $propIri cannot be added to class ${classInfo.classIri}, because it is used in data",
                   ),
                 )
                 .whenZIO(iriService.isClassUsedInData(ResourceClassIri.unsafeFrom(classInfo.classIri)))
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
                                            Seq.empty[SmartIri],
                                          )
                                        }

      allBaseClassIris                       = resourceClassIri.toInternalSchema +: allBaseClassIrisWithoutInternal
      existingLinkPropsToKeep: Set[SmartIri] =
        existingReadClassInfo.entityInfoContent.directCardinalities.keySet
          .flatMap(p => cacheData.ontologies(p.getOntologyFromEntity).properties.get(p))
          .filter(_.isLinkProp)
          .map(_.entityInfoContent.propertyIri)

      cardinalityCheckResult <- OntologyHelpers
                                  .checkCardinalitiesBeforeAddingAndIfNecessaryAddLinkValueProperties(
                                    internalClassDef = newInternalClassDef,
                                    allBaseClassIris = allBaseClassIris.toSet,
                                    cacheData = cacheData,
                                    existingLinkPropsToKeep = existingLinkPropsToKeep,
                                  )
                                  .toZIO
      (newInternalClassDefWithLinkValueProps, _) = cardinalityCheckResult

      // Check that the class definition doesn't refer to any non-shared ontologies in other projects.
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
                      classIri = resourceClassIri.toInternalSchema,
                      cardinalitiesToAdd = cardinalitiesToAdd,
                      lastModificationDate = addCardinalitiesRequest.lastModificationDate,
                      currentTime = currentTime,
                    )
      _ <- save(updateQuery)
      // Read the data back from the cache.
      response <- ontologyCacheHelpers.getClassDefinitionsFromOntologyV2(
                    classIris = Set(resourceClassIri.toInternalSchema),
                    allLanguages = true,
                    requestingUser = grant.user,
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
   * @return a [[ReadOntologyV2]] in the internal schema, containing the new class definition.
   */
  def replaceClassCardinalities(
    request: ReplaceClassCardinalitiesRequestV2,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyV2] = {
    val task = for {
      _          <- ensureOntologyBelongsToGrant(request.classInfoContent.resourceClassIri.ontologyIri, grant)
      models     <- makeUpdatedClassModel(request)
      validModel <- checkLastModificationDateAndCanCardinalitiesBeSet(request, models._1, models._2)
      response   <- replaceClassCardinalitiesInPersistence(request, validModel, grant.user)
    } yield response
    val classIriExternal    = request.classInfoContent.classIri
    val ontologyIriExternal = classIriExternal.getOntologyFromEntity
    for {
      _        <- ontologyCacheHelpers.validateOntologyAndEntityIrisForUpdate(ontologyIriExternal, classIriExternal)
      response <- IriLocker.runWithIriLock(request.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(task)
    } yield response
  }

  // Make an updated class definition.
  // Check that the new cardinalities are valid, and don't add any inherited cardinalities.
  // Check that the class definition doesn't refer to any non-shared ontologies in other projects.
  private def makeUpdatedClassModel(
    request: ReplaceClassCardinalitiesRequestV2,
  ): Task[(ClassInfoContentV2, ReadClassInfoV2)] =
    for {
      newClassInfo       <- checkRdfTypeOfClassIsClass(request.classInfoContent.toOntologySchema(InternalSchema))
      classIriExternal    = newClassInfo.classIri
      classIri            = classIriExternal.toOntologySchema(InternalSchema)
      ontologyIriExternal = classIri.getOntologyFromEntity
      cacheData          <- ontologyCache.getCacheData
      oldClassInfo       <-
        ontologyRepo
          .findClassBy(classIri.toInternalIri)
          .flatMap(ZIO.fromOption(_))
          .mapBoth(_ => BadRequestException(s"Class $ontologyIriExternal does not exist"), _.entityInfoContent)

      // Check that the new cardinalities are valid, and don't add any inherited cardinalities.
      newInternalClassDef             = oldClassInfo.copy(directCardinalities = newClassInfo.directCardinalities)
      allBaseClassIrisWithoutInternal = newInternalClassDef.subClassOf.toSeq.flatMap { baseClassIri =>
                                          cacheData.classToSuperClassLookup.getOrElse(
                                            baseClassIri,
                                            Seq.empty[SmartIri],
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

      // Check that the class definition doesn't refer to any non-shared ontologies in other projects.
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
      propertyIrisOfAllCardinalitiesForClass = cardinalitiesForClassWithInheritance.keySet
      knoraResourceProperties                =
        propertyIrisOfAllCardinalitiesForClass.filter(OntologyHelpers.isKnoraResourceProperty(_, cacheData))
      linkProperties      = propertyIrisOfAllCardinalitiesForClass.filter(OntologyHelpers.isLinkProp(_, cacheData))
      linkValueProperties = propertyIrisOfAllCardinalitiesForClass.filter(OntologyHelpers.isLinkValueProp(_, cacheData))
      fileValueProperties = propertyIrisOfAllCardinalitiesForClass.filter(OntologyHelpers.isFileValueProp(_, cacheData))
    } yield (
      oldClassInfo,
      ReadClassInfoV2(
        entityInfoContent = newInternalClassDefWithLinkValueProps,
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

  private def checkRdfTypeOfClassIsClass(classInfo: ClassInfoContentV2): Task[ClassInfoContentV2] =
    for {
      rdfType <- ZIO
                   .fromOption(classInfo.getIriObject(SmartIris.Rdf.Type))
                   .orElseFail(BadRequestException(s"No rdf:type specified"))
      _ <- ZIO.when(rdfType != SmartIris.Owl.Class) {
             ZIO.fail(BadRequestException(s"Invalid rdf:type of property: $rdfType."))
           }
    } yield classInfo

  private def checkLastModificationDateAndCanCardinalitiesBeSet(
    request: ReplaceClassCardinalitiesRequestV2,
    oldClass: ClassInfoContentV2,
    newModel: ReadClassInfoV2,
  ): Task[ReadClassInfoV2] = {
    val classIriExternal     = request.classInfoContent.classIri
    val classIri             = classIriExternal.toOntologySchema(InternalSchema)
    val ontologyIri          = classIri.getOntologyFromEntity
    val lastModificationDate = request.lastModificationDate
    for {
      _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(ontologyIri, lastModificationDate)
      _ <- checkCanCardinalitiesBeSet(newModel.entityInfoContent).mapError(f => BadRequestException(f.mkString(" ")))
      _ <- ensureNoUsedPropertyIsLeftOut(oldClass, newModel)
    } yield newModel
  }

  private def ensureNoUsedPropertyIsLeftOut(oldClass: ClassInfoContentV2, newModel: ReadClassInfoV2): Task[Unit] = {
    val classIri = newModel.entityInfoContent.resourceClassIri
    for {
      cacheData <- ontologyCache.getCacheData
      leftOut    =
        (oldClass.directCardinalities.keySet -- newModel.allCardinalities.keySet)
          .filterNot(OntologyHelpers.isLinkValueProp(_, cacheData))
      used <- ZIO.filter(leftOut.toList)(p =>
                cardinalityHandler.isPropertyUsedInResources(classIri, PropertyIri.unsafeFrom(p)),
              )
      _ <- ZIO
             .fail(
               BadRequestException(
                 "Property is used in data. The cardinality cannot be deleted: " +
                   used.map(_.toOntologySchema(ApiV2Complex)).mkString(", "),
               ),
             )
             .when(used.nonEmpty)
    } yield ()
  }

  private def checkCanCardinalitiesBeSet(
    newModel: ClassInfoContentV2,
  ): IO[List[CanSetCardinalityCheckResult.Failure], Unit] = {
    val cardinalitiesToCheck: List[(PropertyIri, Cardinality)] =
      newModel.directCardinalities.toList.map { case (p, c) => (PropertyIri.unsafeFrom(p), c.cardinality) }
    for {
      resultsForEachCardinalityChecked <-
        ZIO
          .foreach(cardinalitiesToCheck) { case (p, c) =>
            cardinalityService.canSetCardinality(newModel.resourceClassIri, p, c)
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
    newReadClassInfo: ReadClassInfoV2,
    requestingUser: User,
  ): Task[ReadOntologyV2] = {
    val timeOfUpdate = Instant.now()
    val classIri     = request.classInfoContent.classIri.toOntologySchema(InternalSchema)
    for {
      _ <- replaceClassCardinalitiesInTripleStore(request, newReadClassInfo, timeOfUpdate)
      // Return the response with the new data from the cache
      response <- ontologyCacheHelpers.getClassDefinitionsFromOntologyV2(
                    classIris = Set(classIri),
                    allLanguages = true,
                    requestingUser = requestingUser,
                  )
    } yield response
  }

  private def replaceClassCardinalitiesInTripleStore(
    request: ReplaceClassCardinalitiesRequestV2,
    newReadClassInfo: ReadClassInfoV2,
    timeOfUpdate: Instant,
  ): Task[Unit] = {
    val classIri    = request.classInfoContent.classIri.toOntologySchema(InternalSchema)
    val updateQuery = ReplaceClassCardinalitiesQuery.build(
      ontologyIri = classIri.ontologyIri,
      classIri = classIri,
      newCardinalities = newReadClassInfo.entityInfoContent.directCardinalities,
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
      externalClassIri   <- ZIO.succeed(canDeleteCardinalitiesFromClassRequest.classInfoContent.classIri)
      externalOntologyIri = externalClassIri.getOntologyFromEntity

      _ <- ontologyCacheHelpers.validateOntologyAndEntityIrisForUpdate(externalOntologyIri, externalClassIri)

      internalClassIri    = externalClassIri.toOntologySchema(InternalSchema)
      internalOntologyIri = externalOntologyIri.toOntologySchema(InternalSchema)

      // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
      taskResult <-
        IriLocker.runWithIriLock(canDeleteCardinalitiesFromClassRequest.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
          ensureOntologyBelongsToGrant(OntologyIri.unsafeFrom(internalOntologyIri), grant) *>
            cardinalityHandler.canDeleteCardinalitiesFromClass(
              deleteCardinalitiesFromClassRequest = canDeleteCardinalitiesFromClassRequest,
              internalClassIri = internalClassIri,
              internalOntologyIri = internalOntologyIri,
            ),
        )
    } yield taskResult

  /**
   * FIXME(DSP-1856): Only works if a single cardinality is supplied.
   * Removes cardinalities (from class to properties) from class if properties are not used inside data.
   *
   * @param deleteCardinalitiesFromClassRequest the request to remove cardinalities.
   * @param grant                               the grant for the project the ontology belongs to.
   * @return a [[ReadOntologyV2]] in the internal schema, containing the new class definition.
   */
  def deleteCardinalitiesFromClass(
    deleteCardinalitiesFromClassRequest: DeleteCardinalitiesFromClassRequestV2,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyV2] =
    for {
      externalClassIri   <- ZIO.succeed(deleteCardinalitiesFromClassRequest.classInfoContent.classIri)
      externalOntologyIri = externalClassIri.getOntologyFromEntity

      _ <- ontologyCacheHelpers.validateOntologyAndEntityIrisForUpdate(externalOntologyIri, externalClassIri)

      internalClassIri    = externalClassIri.toOntologySchema(InternalSchema)
      internalOntologyIri = externalOntologyIri.toOntologySchema(InternalSchema)

      // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
      taskResult <- IriLocker.runWithIriLock(deleteCardinalitiesFromClassRequest.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
                      ensureOntologyBelongsToGrant(OntologyIri.unsafeFrom(internalOntologyIri), grant) *>
                        cardinalityHandler.deleteCardinalitiesFromClass(
                          deleteCardinalitiesFromClassRequest = deleteCardinalitiesFromClassRequest,
                          internalClassIri = internalClassIri,
                          internalOntologyIri = internalOntologyIri,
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
  def canDeleteClass(classIri: ResourceClassIri, requestingUser: User): Task[CanDoResponseV2] = for {
    _ <- ontologyRepo
           .findClassBy(classIri)
           .someOrFail(BadRequestException(s"Class $classIri does not exist"))
    userCanUpdateOntology <- isOntologyAdmin(classIri.ontologyIri, requestingUser)
    classIsUsed           <- iriService.isEntityUsed(classIri.toInternalSchema)
  } yield CanDoResponseV2.of(userCanUpdateOntology && !classIsUsed)

  def deleteClass(
    classIri: ResourceClassIri,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyMetadataV2] = {
    val internalClassIri    = classIri.toInternalSchema
    val internalOntologyIri = internalClassIri.getOntologyFromEntity
    val externalClassIri    = classIri.toComplexSchema
    val externalOntologyIri = externalClassIri.getOntologyFromEntity

    val deleteClassTask = for {
      _        <- ontologyCacheHelpers.validateOntologyAndEntityIrisForUpdate(externalOntologyIri, externalClassIri)
      ontology <- ensureOntologyBelongsToGrant(classIri.ontologyIri, grant)

      // Check that the ontology has not been updated by another user since the client last read it.
      _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(internalOntologyIri, lastModificationDate)

      // Check that the class exists.
      _ <- ZIO
             .fromOption(ontology.classes.get(classIri.toInternalSchema))
             .orElseFail(BadRequestException(s"Class $classIri does not exist"))

      // Check that the class isn't used in data or ontologies.
      _ <- ZIO
             .whenZIO(iriService.isEntityUsed(internalClassIri)) {
               val msg =
                 s"Class $classIri cannot be deleted, because it is used in data or ontologies"
               ZIO.fail(BadRequestException(msg))
             }

      // Delete the class from the triplestore.

      currentTimeAndQuery <- DeleteClassQuery.build(classIri, LastModificationDate.from(lastModificationDate))
      (currentTime, query) = currentTimeAndQuery
      _                   <- save(query)
      updatedOntology      = ontology.copy(
                          ontologyMetadata = ontology.ontologyMetadata.copy(
                            lastModificationDate = Some(currentTime.value),
                          ),
                          classes = ontology.classes - internalClassIri,
                        )
    } yield ReadOntologyMetadataV2(Set(updatedOntology.ontologyMetadata))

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
    val externalPropertyIri = propertyIri.toComplexSchema
    val internalPropertyIri = propertyIri.toInternalSchema
    val externalOntologyIri = externalPropertyIri.getOntologyFromEntity
    for {
      property <- ontologyRepo
                    .findProperty(propertyIri)
                    .someOrFail(BadRequestException(s"Ontology $externalOntologyIri does not exist"))
      _ <- ZIO.when(property.isLinkValueProp)(ZIO.fail {
             val msg =
               s"A link value property cannot be deleted directly; check the corresponding link property instead"
             BadRequestException(msg)
           })
      userCanUpdateOntology <- isOntologyAdmin(propertyIri.ontologyIri, requestingUser)
      propertyIsUsed        <- iriService.isEntityUsed(internalPropertyIri)
    } yield CanDoResponseV2.of(userCanUpdateOntology && !propertyIsUsed)
  }

  /**
   * Deletes a property. If the property is a link property, the corresponding link value property is also deleted.
   *
   * @param propertyIri          the IRI of the property to be deleted.
   * @param lastModificationDate the ontology's last modification date.
   * @param apiRequestID         the ID of the API request.
   * @param grant                the grant for the project the ontology belongs to.
   * @return a [[ReadOntologyMetadataV2]].
   */
  def deleteProperty(
    propertyIri: PropertyIri,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyMetadataV2] = {
    val internalPropertyIri = propertyIri.toInternalSchema
    val externalPropertyIri = propertyIri.toComplexSchema
    val externalOntologyIri = externalPropertyIri.getOntologyFromEntity
    val internalOntologyIri = externalOntologyIri.toInternalSchema

    val deleteTask: Task[ReadOntologyMetadataV2] = for {
      _         <- ontologyCacheHelpers.validateOntologyAndEntityIrisForUpdate(externalOntologyIri, externalPropertyIri)
      _         <- ensureOntologyBelongsToGrant(propertyIri.ontologyIri, grant)
      cacheData <- ontologyCache.getCacheData
      _         <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(internalOntologyIri, lastModificationDate)
      // Check that the property exists.
      ontology     = cacheData.ontologies(internalOntologyIri)
      propertyDef <-
        ZIO
          .fromOption(ontology.properties.get(internalPropertyIri))
          .orElseFail(BadRequestException(s"Property $propertyIri does not exist"))

      _ <- ZIO.when(propertyDef.isLinkValueProp) {
             val msg =
               s"A link value property cannot be deleted directly; delete the corresponding link property instead"
             ZIO.fail(BadRequestException(msg))
           }

      maybeInternalLinkValuePropertyIri: Option[SmartIri] =
        if (propertyDef.isLinkProp) {
          Some(internalPropertyIri.fromLinkPropToLinkValueProp)
        } else {
          None
        }

      _ <- // Check that the property isn't used in data or ontologies.
        ZIO.fail {
          BadRequestException(s"Property $propertyIri cannot be deleted, because it is used in data or ontologies")
        }.whenZIO(iriService.isEntityUsed(internalPropertyIri))

      _ <- maybeInternalLinkValuePropertyIri match {
             case Some(internalLinkValuePropertyIri) =>
               ZIO
                 .fail(
                   BadRequestException(
                     s"Property $propertyIri cannot be deleted, because the corresponding link value property, ${internalLinkValuePropertyIri
                         .toOntologySchema(ApiV2Complex)}, is used in data or ontologies",
                   ),
                 )
                 .whenZIO(iriService.isEntityUsed(internalLinkValuePropertyIri))
             case None => ZIO.unit
           }

      // Delete the property from the triplestore.
      currentTimeAndQuery <- DeletePropertyQuery.build(
                               propertyIri,
                               maybeInternalLinkValuePropertyIri.map(PropertyIri.unsafeFrom),
                               LastModificationDate.from(lastModificationDate),
                             )
      (currentTime, query) = currentTimeAndQuery
      _                   <- save(query)

      propertiesToRemoveFromCache = Set(internalPropertyIri) ++ maybeInternalLinkValuePropertyIri
      updatedOntology             =
        ontology.copy(
          ontologyMetadata = ontology.ontologyMetadata.copy(
            lastModificationDate = Some(currentTime.value),
          ),
          properties = ontology.properties -- propertiesToRemoveFromCache,
        )
    } yield ReadOntologyMetadataV2(Set(updatedOntology.ontologyMetadata))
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
                  .someOrFail(BadRequestException(s"Ontology ${ontologyIri.toComplexSchema.toIri} does not exist"))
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
                 s"Ontology ${ontologyIri.toComplexSchema} cannot be deleted, because of subjects that refer to it: $sortedSubjects"
               ZIO.fail(BadRequestException(msg))
             }
        _ <- save(DeleteOntologyQuery.build(ontologyIri))
      } yield SuccessResponseV2(s"Ontology ${ontologyIri.toComplexSchema} has been deleted")
    IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(deleteTask)
  }

  /**
   * Creates a property in an existing ontology.
   *
   * @param req   the request to create the property.
   * @param grant the grant for the project the ontology belongs to.
   * @return a [[ReadOntologyV2]] in the internal schema, the containing the definition of the new property.
   */
  def createProperty(req: CreatePropertyRequestV2, grant: ProjectAdminGrant): Task[ReadOntologyV2] =
    createProperty(req.propertyInfoContent, req.lastModificationDate, req.apiRequestID, grant)

  def createProperty(
    propertyInfoContent: PropertyInfoContentV2,
    lastModificationDate: Instant,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyV2] = {
    def makeTaskFuture(internalPropertyIri: SmartIri, internalOntologyIri: SmartIri): Task[ReadOntologyV2] = {
      val predicates = propertyInfoContent.predicates.values
      for {
        _ <- ensureOntologyBelongsToGrant(OntologyIri.unsafeFrom(internalOntologyIri), grant)
        _ <- Validation
               .validate(
                 PredicateInfoV2.checkRequiredStringLiteralWithLanguageTag(Rdfs.Label, predicates),
                 PredicateInfoV2.checkOptionalStringLiteralWithLanguageTag(Rdfs.Comment, predicates),
               )
               .mapError(BadRequestException(_))
               .toZIO
        cacheData          <- ontologyCache.getCacheData
        internalPropertyDef = propertyInfoContent.toOntologySchema(InternalSchema)

        // Check that the ontology exists and has not been updated by another user since the client last read it.
        _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(
               internalOntologyIri,
               lastModificationDate,
             )

        // Check that the property's rdf:type is owl:ObjectProperty.
        rdfType <- ZIO
                     .fromOption(internalPropertyDef.getIriObject(SmartIris.Rdf.Type))
                     .orElseFail(BadRequestException(s"No rdf:type specified"))
        _ <- ZIO.when(rdfType != SmartIris.Owl.ObjectProperty) {
               ZIO.fail(BadRequestException(s"Invalid rdf:type for property: $rdfType"))
             }

        // Check that the property doesn't exist yet.
        ontology = cacheData.ontologies(internalOntologyIri)
        _       <- ZIO.when(ontology.properties.contains(internalPropertyIri)) {
               val msg = s"Property ${propertyInfoContent.propertyIri} already exists"
               ZIO.fail(BadRequestException(msg))
             }

        // Check that the property's IRI isn't already used for something else.
        _ <- ZIO.when(
               ontology.classes.contains(internalPropertyIri) || ontology.individuals.contains(internalPropertyIri),
             ) {
               ZIO.fail(
                 BadRequestException(s"IRI ${propertyInfoContent.propertyIri} is already used"),
               )
             }

        // Check that the base properties that have Knora IRIs are defined as Knora resource properties.

        knoraSuperProperties   = internalPropertyDef.subPropertyOf.filter(_.isKnoraInternalEntityIri)
        invalidSuperProperties = knoraSuperProperties.filterNot(baseProperty =>
                                   OntologyHelpers.isKnoraResourceProperty(
                                     baseProperty,
                                     cacheData,
                                   ) && baseProperty.toString != OntologyConstants.KnoraBase.ResourceProperty,
                                 )

        _ <- ZIO.when(invalidSuperProperties.nonEmpty) {
               val msg = s"One or more specified base properties are invalid: ${invalidSuperProperties.mkString(", ")}"
               ZIO.fail(BadRequestException(msg))
             }

        // Check for rdfs:subPropertyOf cycles.

        allKnoraSuperPropertyIrisWithoutSelf: Set[SmartIri] = knoraSuperProperties.flatMap { superPropertyIri =>
                                                                cacheData.subPropertyOfRelations.getOrElse(
                                                                  superPropertyIri,
                                                                  Set.empty[SmartIri],
                                                                )
                                                              }

        _ <- ZIO.when(allKnoraSuperPropertyIrisWithoutSelf.contains(internalPropertyIri)) {
               val msg =
                 s"Property ${propertyInfoContent.propertyIri} would have a cyclical rdfs:subPropertyOf"
               ZIO.fail(BadRequestException(msg))
             }

        // Check the property is a subproperty of knora-base:hasValue or knora-base:hasLinkTo, but not both.

        allKnoraSuperPropertyIris: Set[SmartIri] = allKnoraSuperPropertyIrisWithoutSelf + internalPropertyIri

        isValueProp     = allKnoraSuperPropertyIris.contains(SmartIris.KnoraBase.HasValue)
        isLinkProp      = allKnoraSuperPropertyIris.contains(SmartIris.KnoraBase.HasLinkTo)
        isLinkValueProp = allKnoraSuperPropertyIris.contains(SmartIris.KnoraBase.HasLinkToValue)
        isFileValueProp = allKnoraSuperPropertyIris.contains(SmartIris.KnoraBase.HasFileValue)

        _ <- ZIO.when(!isValueProp && !isLinkProp) {
               val msg =
                 s"Property ${propertyInfoContent.propertyIri} would not be a subproperty of knora-api:hasValue or knora-api:hasLinkTo"
               ZIO.fail(BadRequestException(msg))
             }

        _ <- ZIO.when(isValueProp && isLinkProp) {
               val msg =
                 s"Property ${propertyInfoContent.propertyIri} would be a subproperty of both knora-api:hasValue and knora-api:hasLinkTo"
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
              ZIO.fail(BadRequestException(s"Link value property ${linkValuePropertyDef.propertyIri} already exists"))
            } else {
              ZIO.some(linkValuePropertyDef)
            }
          } else { ZIO.none }

        // Check that the subject class constraint, if provided, designates a Knora resource class that exists.
        maybeSubjectClassConstraint <-
          ZIO.attempt(
            internalPropertyDef.predicates
              .get(SmartIris.KnoraBase.SubjectClassConstraint)
              .map(_.requireIriObject(throw BadRequestException("Invalid knora-api:subjectType"))),
          )
        _ <- ZIO.foreachDiscard(maybeSubjectClassConstraint) { subjectClassConstraint =>
               ZIO.unless(OntologyHelpers.isKnoraInternalResourceClass(subjectClassConstraint, cacheData)) {
                 val msg = s"Invalid subject class constraint: ${subjectClassConstraint.toOntologySchema(ApiV2Complex)}"
                 ZIO.fail(BadRequestException(msg))
               }
             }

        // Check that the object class constraint designates an appropriate class that exists.

        objectClassConstraint <-
          ZIO
            .fromOption(internalPropertyDef.getIriObject(SmartIris.KnoraBase.ObjectClassConstraint))
            .orElseFail(BadRequestException(s"No knora-api:objectType specified"))

        // If this is a value property, ensure its object class constraint is not LinkValue or a file value class.
        _ <-
          ZIO.when(
            !isLinkProp &&
              (objectClassConstraint.toString == OntologyConstants.KnoraBase.LinkValue
                || OntologyConstants.KnoraBase.FileValueClasses.contains(objectClassConstraint.toString)),
          ) {
            val msg =
              s"Invalid object class constraint for value property: ${objectClassConstraint.toOntologySchema(ApiV2Complex)}"
            ZIO.fail(BadRequestException(msg))
          }

        // Check that the subject class, if provided, is a subclass of the subject classes of the base properties.
        _ <- ZIO.attempt(maybeSubjectClassConstraint match {
               case Some(subjectClassConstraint) =>
                 OntologyCache.checkPropertyConstraint(
                   cacheData = cacheData,
                   internalPropertyIri = internalPropertyIri,
                   constraintPredicateIri = SmartIris.KnoraBase.SubjectClassConstraint,
                   constraintValueToBeChecked = subjectClassConstraint,
                   allSuperPropertyIris = allKnoraSuperPropertyIris,
                   errorSchema = ApiV2Complex,
                   errorFun = { (msg: String) => throw BadRequestException(msg) },
                 )

               case None => ()
             })

        // Check that the object class is a subclass of the object classes of the base properties.

        _ <- ZIO.attempt(
               OntologyCache.checkPropertyConstraint(
                 cacheData = cacheData,
                 internalPropertyIri = internalPropertyIri,
                 constraintPredicateIri = SmartIris.KnoraBase.ObjectClassConstraint,
                 constraintValueToBeChecked = objectClassConstraint,
                 allSuperPropertyIris = allKnoraSuperPropertyIris,
                 errorSchema = ApiV2Complex,
                 errorFun = { (msg: String) => throw BadRequestException(msg) },
               ),
             )

        // Check that the property definition doesn't refer to any non-shared ontologies in other projects.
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
        response <- getPropertyDefinitionsFromOntologyV2(
                      propertyIris = Set(internalPropertyIri),
                      allLanguages = true,
                      requestingUser = grant.user,
                    )
      } yield response
    }

    for {
      externalPropertyIri <- ZIO.succeed(propertyInfoContent.propertyIri)
      externalOntologyIri  = externalPropertyIri.getOntologyFromEntity

      _ <- ontologyCacheHelpers.validateOntologyAndEntityIrisForUpdate(externalOntologyIri, externalPropertyIri)

      internalPropertyIri = externalPropertyIri.toOntologySchema(InternalSchema)
      internalOntologyIri = externalOntologyIri.toOntologySchema(InternalSchema)

      // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
      taskResult <- IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
                      makeTaskFuture(internalPropertyIri, internalOntologyIri),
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
   * @return a [[ReadOntologyV2]] containing the modified property definition.
   */
  def changePropertyGuiElement(
    changePropertyGuiElementRequest: ChangePropertyGuiElementRequest,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyV2] = {
    def makeTaskFuture(internalPropertyIri: SmartIri, internalOntologyIri: SmartIri): Task[ReadOntologyV2] = for {
      _         <- ensureOntologyBelongsToGrant(OntologyIri.unsafeFrom(internalOntologyIri), grant)
      cacheData <- ontologyCache.getCacheData

      ontology = cacheData.ontologies(internalOntologyIri)

      currentReadPropertyInfo <-
        ZIO
          .fromOption(ontology.properties.get(internalPropertyIri))
          .orElseFail(NotFoundException(s"Property ${changePropertyGuiElementRequest.propertyIri} not found"))

      // Check that the ontology exists and has not been updated by another user since the client last read it.
      _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(
             internalOntologyIri,
             changePropertyGuiElementRequest.lastModificationDate,
           )

      // If this is a link property, also change the GUI element and attribute of the corresponding link value property.
      maybeCurrentLinkValueReadPropertyInfo <-
        if (currentReadPropertyInfo.isLinkProp) {
          val linkValuePropertyIri = internalPropertyIri.fromLinkPropToLinkValueProp
          ZIO
            .fromOption(ontology.properties.get(linkValuePropertyIri))
            .mapBoth(
              _ => InconsistentRepositoryDataException(s"Link value property $linkValuePropertyIri not found"),
              Some(_),
            )
        } else {
          ZIO.none
        }

      newGuiAttributes = PredicateInfoV2(
                           SmartIris.SalsahGui.GuiAttribute,
                           changePropertyGuiElementRequest.newGuiObject.guiAttributes.toSeq
                             .map(attribute => StringLiteralV2.from(attribute.value)),
                         )
      currentProperty = currentReadPropertyInfo.entityInfoContent
      newProperty     =
        currentProperty.copy(predicates =
          currentProperty.predicates + (newGuiAttributes.predicateIri -> newGuiAttributes),
        )
      _ <- ZIO.foreachDiscard(newProperty.listRootNode)(ensureListExists)

      // Do the update.
      currentTime     <- Clock.instant
      newGuiElementIri =
        changePropertyGuiElementRequest.newGuiObject.guiElement.map(guiElement => guiElement.value.toSmartIri)
      newGuiAttributeIris =
        changePropertyGuiElementRequest.newGuiObject.guiAttributes.map(guiAttribute => guiAttribute.value)
      updateSparql = ChangePropertyGuiElementQuery.build(
                       ontologyIri = OntologyIri.unsafeFrom(internalOntologyIri),
                       propertyIri = PropertyIri.unsafeFrom(internalPropertyIri),
                       maybeLinkValuePropertyIri = maybeCurrentLinkValueReadPropertyInfo.map(p =>
                         PropertyIri.unsafeFrom(p.entityInfoContent.propertyIri),
                       ),
                       maybeNewGuiElement = newGuiElementIri,
                       newGuiAttributes = newGuiAttributeIris,
                       lastModificationDate = changePropertyGuiElementRequest.lastModificationDate,
                       currentTime = currentTime,
                     )
      _ <- save(updateSparql)

      // Read the data back from the cache.
      response <- getPropertyDefinitionsFromOntologyV2(
                    propertyIris = Set(internalPropertyIri),
                    allLanguages = true,
                    requestingUser = grant.user,
                  )
    } yield response

    for {
      externalPropertyIri <- ZIO.succeed(changePropertyGuiElementRequest.propertyIri.smartIri)
      externalOntologyIri  = externalPropertyIri.getOntologyFromEntity

      _ <- ontologyCacheHelpers.validateOntologyAndEntityIrisForUpdate(externalOntologyIri, externalPropertyIri)

      internalPropertyIri = externalPropertyIri.toInternalSchema
      internalOntologyIri = externalOntologyIri.toInternalSchema

      // Do the remaining pre-update checks and the update while holding a global ontology cache lock.
      taskResult <- IriLocker.runWithIriLock(changePropertyGuiElementRequest.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI)(
                      makeTaskFuture(internalPropertyIri, internalOntologyIri),
                    )
    } yield taskResult
  }

  /**
   * Changes the values of `rdfs:label` or `rdfs:comment` in a property definition.
   *
   * @param changeReq the request to change the property's labels or comments.
   * @param grant     the grant for the project the ontology belongs to.
   * @return a [[ReadOntologyV2]] containing the modified property definition.
   */
  def changePropertyLabelsOrComments(
    changeReq: ChangePropertyLabelsOrCommentsRequestV2,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyV2] =
    IriLocker.runWithIriLock(changeReq.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI) {
      val ontologyIri = changeReq.propertyIri.ontologyIri
      for {
        _        <- ontologyCacheHelpers.validateOntologyAndPropertyIrisForUpdate(ontologyIri, changeReq.propertyIri)
        ontology <- ensureOntologyBelongsToGrant(ontologyIri, grant)

        currentReadPropertyInfo <-
          ZIO
            .fromOption(ontology.properties.get(changeReq.propertyIri.toInternalSchema))
            .orElseFail(NotFoundException(s"Property ${changeReq.propertyIri} not found"))

        // Check that the ontology exists and has not been updated by another user since the client last read it.
        lmd = LastModificationDate.from(changeReq.lastModificationDate)
        _  <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(changeReq.propertyIri.ontologyIri, lmd)

        // If this is a link property, also change the labels/comments of the corresponding link value property.
        maybeCurrentLinkValueReadPropertyInfo <-
          if (currentReadPropertyInfo.isLinkProp) {
            val linkValuePropertyIri = changeReq.propertyIri.toInternalSchema.fromLinkPropToLinkValueProp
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
        response <- getPropertyDefinitionsFromOntologyV2(
                      propertyIris = Set(changeReq.propertyIri.toInternalSchema),
                      allLanguages = true,
                      requestingUser = grant.user,
                    )
      } yield response
    }

  /**
   * Changes the values of `rdfs:label` or `rdfs:comment` in a class definition.
   *
   * @param req   the request to change the class's labels or comments.
   * @param grant the grant for the project the ontology belongs to.
   * @return a [[ReadOntologyV2]] containing the modified class definition.
   */
  def changeClassLabelsOrComments(
    req: ChangeClassLabelsOrCommentsRequestV2,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyV2] =
    IriLocker.runWithIriLock(req.apiRequestID, ONTOLOGY_CACHE_LOCK_IRI) {
      val lmd = LastModificationDate.from(req.lastModificationDate)
      for {
        _ <- ontologyCacheHelpers.validateOntologyAndEntityIrisForUpdate(req.classIri)
        _ <- ensureOntologyBelongsToGrant(req.classIri.ontologyIri, grant)
        _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(req.classIri.ontologyIri, lmd)

        // Do the update.
        update <- ChangeClassLabelsOrCommentsQuery.build(req.classIri, req.predicateToUpdate, req.newObjects, lmd)
        _      <- save(update)

        // Read the data back from the cache.
        response <- ontologyCacheHelpers.getClassDefinitionsFromOntologyV2(
                      classIris = Set(req.classIri.toInternalSchema),
                      allLanguages = true,
                      requestingUser = grant.user,
                    )
      } yield response
    }

  def deletePropertyComment(
    propertyIri: PropertyIri,
    lastModificationDate: LastModificationDate,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyV2] = IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI) {
    val ontologyIri = propertyIri.ontologyIri
    for {
      _                <- ontologyCacheHelpers.validateOntologyAndPropertyIrisForUpdate(ontologyIri, propertyIri)
      _                <- ensureOntologyBelongsToGrant(ontologyIri, grant)
      _                <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(ontologyIri, lastModificationDate)
      propertyToUpdate <- ontologyRepo
                            .findProperty(propertyIri)
                            .someOrFail(NotFoundException(s"Ontology ${ontologyIri.toComplexSchema.toIri} not found"))
      hasComment = propertyToUpdate.entityInfoContent.predicates.contains(SmartIris.Rdfs.Comment)
      query     <- DeletePropertyCommentsQuery.build(propertyIri, propertyToUpdate.linkValueProperty, lastModificationDate)
      _         <- save(Update(query)).when(hasComment)
      response  <-
        getPropertiesFromOntologyV2(Set(propertyIri), allLanguages = true, requestingUser = grant.user)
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
   * @return a [[ReadOntologyV2]] containing the modified class definition.
   */
  def deleteClassComment(
    classIri: ResourceClassIri,
    lastModificationDate: LastModificationDate,
    apiRequestID: UUID,
    grant: ProjectAdminGrant,
  ): Task[ReadOntologyV2] = IriLocker.runWithIriLock(apiRequestID, ONTOLOGY_CACHE_LOCK_IRI) {
    for {
      _             <- ontologyCacheHelpers.validateOntologyAndEntityIrisForUpdate(classIri)
      _             <- ensureOntologyBelongsToGrant(classIri.ontologyIri, grant)
      _             <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(classIri.ontologyIri, lastModificationDate)
      classToUpdate <- ontologyRepo
                         .findClassBy(classIri)
                         .someOrFail(NotFoundException(s"Class ${classIri.toComplexSchema} not found"))
      hasComment = classToUpdate.entityInfoContent.predicates.contains(SmartIris.Rdfs.Comment)
      query     <- DeleteClassCommentsQuery.build(classIri, lastModificationDate)
      _         <- save(Update(query)).when(hasComment)
      response  <- ontologyCacheHelpers.getClassAsReadOntologyV2(classIri, allLanguages = true, grant.user)
    } yield response
  }
}

object OntologyResponderV2 {
  val layer = ZLayer.derive[OntologyResponderV2]
}
