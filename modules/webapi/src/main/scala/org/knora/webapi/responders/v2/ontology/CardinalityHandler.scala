/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2.ontology

import zio.*

import java.time.Instant
import scala.language.strictEquality

import dsp.errors.BadRequestException
import org.knora.webapi.messages.v2.responder.CanDoResponseV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.api.v2.ontologies.CanDeleteCardinalitiesFromClassRequestV2
import org.knora.webapi.slice.api.v2.ontologies.DeleteCardinalitiesFromClassRequestV2
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.EntityRef
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.api.OntologyResponse
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.OntologyTriplestoreHelpers
import org.knora.webapi.slice.ontology.domain.service.RequestedEntity
import org.knora.webapi.slice.ontology.repo.IsPropertyUsedInResourcesQuery
import org.knora.webapi.slice.ontology.repo.ReplaceClassCardinalitiesQuery
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.store.triplestore.api.TriplestoreService

/**
 * Contains methods used for dealing with cardinalities on a class
 */
final case class CardinalityHandler(
  ontologyCache: OntologyCache,
  triplestoreService: TriplestoreService,
  ontologyCacheHelpers: OntologyCacheHelpers,
  ontologyTriplestoreHelpers: OntologyTriplestoreHelpers,
) {

  /**
   * @param deleteCardinalitiesFromClassRequest the requested cardinalities to be deleted.
   * @param classIri the Class from which the cardinalities are deleted.
   * @param ontologyIri the Ontology of which the Class and Cardinalities are part of.
   * @return a [[CanDoResponseV2]] indicating whether a class's cardinalities can be deleted.
   */
  def canDeleteCardinalitiesFromClass(
    deleteCardinalitiesFromClassRequest: CanDeleteCardinalitiesFromClassRequestV2,
    classIri: ClassIri,
    ontologyIri: OntologyIri,
  ): Task[CanDoResponseV2] = {
    val internalClassInfo = deleteCardinalitiesFromClassRequest.classDefinition
    for {
      cacheData <- ontologyCache.getCacheData

      _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(
             ontologyIri,
             deleteCardinalitiesFromClassRequest.lastModificationDate,
           )

      _ <- getRdfTypeAndEnsureSingleCardinality(internalClassInfo)

      // Check that the class exists
      currentClassDefinition <- classExists(cacheData, internalClassInfo, classIri, ontologyIri)

      // Check that the submitted cardinality to delete is defined on this class
      cardinalitiesToDelete: Map[PropertyRef, OwlCardinality.KnoraCardinalityInfo] =
        internalClassInfo.directCardinalities
      isDefinedOnClassList <- ZIO.foreach(cardinalitiesToDelete.toList) { case (k, v) =>
                                isCardinalityDefinedOnClass(cacheData, k, v, classIri, ontologyIri)
                              }
      atLeastOneCardinalityNotDefinedOnClass: Boolean = isDefinedOnClassList.contains(false)

      // Check if property is used in resources of this class

      submittedPropertyToDelete <- asPropertyIri(cardinalitiesToDelete.head._1)
      propertyIsUsed            <- isPropertyUsedInResources(
                          classIri,
                          submittedPropertyToDelete,
                        )

      // Make an update class definition in which the cardinality to delete is removed

      submittedPropertyToDeleteIsLinkProperty = OntologyHelpers.isLinkProp(submittedPropertyToDelete, cacheData)

      newClassDefinitionWithRemovedCardinality =
        currentClassDefinition.copy(
          directCardinalities = {
            val cardinalities = currentClassDefinition.directCardinalities - submittedPropertyToDelete
            if (submittedPropertyToDeleteIsLinkProperty) {
              // if we want to remove a link property,
              // then we also need to remove the corresponding link property value
              cardinalities - submittedPropertyToDelete.toLinkValueProperty
            } else cardinalities
          },
        )

      // Check that the new cardinalities are valid, and don't add any inherited cardinalities.

      allBaseClassIrisWithoutInternal =
        newClassDefinitionWithRemovedCardinality.subClassOf.toSeq.flatMap { baseClassIri =>
          cacheData.classToSuperClassLookup.getOrElse(
            baseClassIri,
            Seq.empty[ClassRef],
          )
        }

      allBaseClassIris = classIri +: allBaseClassIrisWithoutInternal

      (newInternalClassDefWithLinkValueProps, _) =
        OntologyHelpers
          .checkCardinalitiesBeforeAddingAndIfNecessaryAddLinkValueProperties(
            internalClassDef = newClassDefinitionWithRemovedCardinality,
            allBaseClassIris = allBaseClassIris.toSet,
            cacheData = cacheData,
            // since we only want to delete (and have already removed what we want), the rest of the link properties
            // need to be marked as wanting to keep.
            existingLinkPropsToKeep = newClassDefinitionWithRemovedCardinality.directCardinalities.keySet.collect {
              case iri: PropertyIri if OntologyHelpers.isLinkProp(iri, cacheData) => iri
            },
          )
          .fold(e => throw e.head, v => v)

      // Check that the class definition doesn't refer to any ontologies of other projects.
      _ <- ZIO.attempt(
             OntologyCache.checkOntologyReferencesInClassDef(
               cacheData,
               newInternalClassDefWithLinkValueProps,
               msg => throw BadRequestException(msg),
             ),
           )

      // response is true only when property is not used in data and cardinality is defined directly on that class
    } yield CanDoResponseV2.of(!propertyIsUsed && !atLeastOneCardinalityNotDefinedOnClass)
  }

  /**
   * Check that the class's rdf:type is owl:Class.
   * Check that cardinalities were submitted.
   * Check that only one cardinality was submitted.
   * @param classInfo the submitted class Info
   * @return the rdfType
   *
   *         [[BadRequestException]] if no rdf:type was specified
   *
   *         [[BadRequestException]] if no invalid rdf:type was specified
   *
   *         [[BadRequestException]] if no cardinalities was specified
   *
   *         [[BadRequestException]] if more than one one cardinality was specified
   */
  private def getRdfTypeAndEnsureSingleCardinality(classInfo: ClassDefinition): Task[EntityRef] =
    for {
      rdfType <- ZIO
                   .fromOption(classInfo.iriObject(KnownIris.Rdf.Type))
                   .orElseFail(BadRequestException(s"No rdf:type specified"))
      // Check that the class's rdf:type is owl:Class.
      _ <- ZIO
             .fail(BadRequestException(s"Invalid rdf:type for property: ${rdfType.shortName}"))
             .when(rdfType != KnownIris.Owl.Class)
      // Check that cardinalities were submitted.
      _ <- ZIO
             .fail(BadRequestException("No cardinalities specified"))
             .when(classInfo.directCardinalities.isEmpty)
      // Check that only one cardinality was submitted.
      _ <- ZIO
             .fail(BadRequestException("Only one cardinality is allowed to be submitted."))
             .when(classInfo.directCardinalities.size > 1)
    } yield rdfType

  /**
   * FIXME(DSP-1856): Only works if a single cardinality is supplied.
   * Deletes the supplied cardinalities from a class, if the referenced properties are not used in instances
   * of the class and any subclasses.
   *
   * @param deleteCardinalitiesFromClassRequest the requested cardinalities to be deleted.
   * @param classIri the Class from which the cardinalities are deleted.
   * @param ontologyIri the Ontology of which the Class and Cardinalities are part of.
   * @param requestingUser the user making the request.
   * @return a [[Ontology]] in the internal schema, containing the new class definition.
   */
  def deleteCardinalitiesFromClass(
    deleteCardinalitiesFromClassRequest: DeleteCardinalitiesFromClassRequestV2,
    classIri: ClassIri,
    ontologyIri: OntologyIri,
    requestingUser: User,
  ): Task[OntologyResponse] = {
    val internalClassInfo = deleteCardinalitiesFromClassRequest.classDefinition
    for {
      cacheData <- ontologyCache.getCacheData

      // Check that the ontology exists and has not been updated by another user since the client last read it.
      _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(
             ontologyIri,
             deleteCardinalitiesFromClassRequest.lastModificationDate,
           )
      _ <- getRdfTypeAndEnsureSingleCardinality(internalClassInfo)

      // Check that the class exists
      currentClassDefinition <- classExists(cacheData, internalClassInfo, classIri, ontologyIri)

      // Check that the submitted cardinality to delete is defined on this class
      cardinalitiesToDelete: Map[PropertyRef, OwlCardinality.KnoraCardinalityInfo] =
        internalClassInfo.directCardinalities
      isDefinedOnClassList <- ZIO.foreach(cardinalitiesToDelete.toList) { case (k, v) =>
                                isCardinalityDefinedOnClass(cacheData, k, v, classIri, ontologyIri)
                              }
      _ <- ZIO
             .fail(BadRequestException("The cardinality is not defined directly on the class and cannot be deleted."))
             .when(isDefinedOnClassList.contains(false))

      // Check if property is used in resources of this class

      submittedPropertyToDelete <- asPropertyIri(cardinalitiesToDelete.head._1)
      propertyIsUsed            <- isPropertyUsedInResources(
                          classIri,
                          submittedPropertyToDelete,
                        )
      _ <- ZIO
             .fail(BadRequestException("Property is used in data. The cardinality cannot be deleted."))
             .when(propertyIsUsed)

      // Make an update class definition in which the cardinality to delete is removed

      submittedPropertyToDeleteIsLinkProperty = OntologyHelpers.isLinkProp(submittedPropertyToDelete, cacheData)

      newClassDefinitionWithRemovedCardinality =
        currentClassDefinition.copy(
          directCardinalities = {
            val cardinalities = currentClassDefinition.directCardinalities - submittedPropertyToDelete
            if (submittedPropertyToDeleteIsLinkProperty) {
              // if we want to remove a link property,
              // then we also need to remove the corresponding link property value
              cardinalities - submittedPropertyToDelete.toLinkValueProperty
            } else cardinalities
          },
        )

      // Check that the new cardinalities are valid, and don't add any inherited cardinalities.

      allBaseClassIrisWithoutInternal =
        newClassDefinitionWithRemovedCardinality.subClassOf.toSeq.flatMap { baseClassIri =>
          cacheData.classToSuperClassLookup.getOrElse(
            baseClassIri,
            Seq.empty[ClassRef],
          )
        }

      allBaseClassIris = classIri +: allBaseClassIrisWithoutInternal

      (newInternalClassDefWithLinkValueProps, _) =
        OntologyHelpers
          .checkCardinalitiesBeforeAddingAndIfNecessaryAddLinkValueProperties(
            internalClassDef = newClassDefinitionWithRemovedCardinality,
            allBaseClassIris = allBaseClassIris.toSet,
            cacheData = cacheData,
            // since we only want to delete (and have already removed what we want), the rest of the link properties
            // need to be marked as wanting to keep.
            existingLinkPropsToKeep = newClassDefinitionWithRemovedCardinality.directCardinalities.keySet.collect {
              case iri: PropertyIri if OntologyHelpers.isLinkProp(iri, cacheData) => iri
            },
          )
          .fold(e => throw e.head, v => v)

      // Check that the class definition doesn't refer to any ontologies of other projects.
      _ <- ZIO.attempt(
             OntologyCache.checkOntologyReferencesInClassDef(
               cacheData,
               newInternalClassDefWithLinkValueProps,
               msg => throw BadRequestException(msg),
             ),
           )

      // Add the cardinalities to the class definition in the triplestore.
      currentTime: Instant = Instant.now
      updateQuery          = ReplaceClassCardinalitiesQuery.build(
                      ontologyIri = ontologyIri,
                      classIri = classIri,
                      newCardinalities = newInternalClassDefWithLinkValueProps.directCardinalities,
                      lastModificationDate = deleteCardinalitiesFromClassRequest.lastModificationDate,
                      currentTime = currentTime,
                    )

      _ <- ontologyCache.refreshAfter(triplestoreService.query(updateQuery))

      // Read the data back from the cache.
      response <- ontologyCacheHelpers.getClassDefinitions(
                    Set(RequestedEntity.internal(classIri)),
                    allLanguages = true,
                    requestingUser,
                  )
    } yield response
  }

  /**
   * Check if a property entity is used in resource instances. Returns `true` if
   * it is used, and `false` if it is not used.
   *
   * @param classIri the IRI of the class that is being checked for usage.
   * @param propertyIri the IRI of the entity that is being checked for usage.
   *
   * @return a [[Boolean]] denoting if the property entity is used.
   */
  def isPropertyUsedInResources(classIri: ClassIri, propertyIri: PropertyIri): Task[Boolean] =
    triplestoreService.query(IsPropertyUsedInResourcesQuery.build(propertyIri, classIri))

  /**
   * Checks if the class is defined inside the ontology found in the cache.
   *
   * @param cacheData the cached ontology data
   * @param submittedClassDefinition the submitted class information
   * @param classIri the internal class IRI
   * @param ontologyIri the internal ontology IRI
   * @return `true` if the class is defined inside the ontology found in the cache, otherwise throws an exception.
   */
  private def classExists(
    cacheData: OntologyCacheData,
    submittedClassDefinition: ClassDefinition,
    classIri: ClassIri,
    ontologyIri: OntologyIri,
  ): Task[ClassDefinition] =
    ZIO
      .fromOption(cacheData.ontologies(ontologyIri).classes.get(classIri))
      .mapBoth(
        _ => BadRequestException(s"Class ${submittedClassDefinition.classIri.shortName} does not exist"),
        _.definition,
      )

  private def asPropertyIri(ref: PropertyRef): IO[BadRequestException, PropertyIri] = ref match {
    case iri: PropertyIri => ZIO.succeed(iri)
    case iri: ExternalIri => ZIO.fail(BadRequestException(s"${iri.shortName} is not a property of dsp-api."))
  }

  private def isCardinalityDefinedOnClass(
    cacheData: OntologyCacheData,
    propertyIri: PropertyRef,
    cardinalityInfo: OwlCardinality.KnoraCardinalityInfo,
    classIri: ClassIri,
    ontologyIri: OntologyIri,
  ): Task[Boolean] = ZIO
    .fromOption(cacheData.ontologies(ontologyIri).classes.get(classIri))
    .orElseFail(BadRequestException(s"Class ${classIri.shortName} does not exist"))
    .flatMap { readClassInfo =>
      // if cardinality is inherited, it's not directly defined on that class
      if (readClassInfo.inheritedCardinalities.keySet.contains(propertyIri)) {
        ZIO.succeed(false)
      } else {
        readClassInfo.definition.directCardinalities.get(propertyIri) match {
          case Some(cardinality) =>
            if (cardinality.cardinality.equals(cardinalityInfo.cardinality)) {
              ZIO.succeed(true)
            } else {
              ZIO.fail(
                BadRequestException(
                  s"Submitted cardinality for property ${propertyIri.shortName} does not match existing cardinality.",
                ),
              )
            }
          case None =>
            ZIO.fail(
              BadRequestException(
                s"Submitted cardinality for property ${propertyIri.shortName} is not defined for class ${classIri.shortName}.",
              ),
            )
        }
      }
    }
}

object CardinalityHandler {
  val layer = ZLayer.derive[CardinalityHandler]
}
