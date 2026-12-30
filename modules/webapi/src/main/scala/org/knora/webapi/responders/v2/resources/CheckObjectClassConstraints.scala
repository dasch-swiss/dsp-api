/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2.resources

import zio.*

import scala.language.strictEquality

import dsp.errors.*
import org.knora.webapi.*
import org.knora.webapi.messages.v2.responder.resourcemessages.*
import org.knora.webapi.messages.v2.responder.valuemessages.*
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.DefinitionRef
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.EntityInfos
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo

object CheckObjectClassConstraints {

  /**
   * Checks that values to be created in a new resource are compatible with the object class constraints
   * of the resource's properties.
   *
   * @param values                a map of property IRIs to values to be created.
   * @param linkTargetClasses     a map of resources that are link targets to the IRIs of those resource's classes.
   * @param entityInfo            an [[EntityInfos]] containing definitions of the classes that all the link targets
   *                              belong to.
   * @param clientResourceIDs     a map of IRIs of resources to be created to client IDs for the same resources, if any.
   * @param resourceIDForErrorMsg something that can be prepended to an error message to specify the client's ID for the
   *                              resource to be created, if any.
   */
  def apply(
    propertyIri: PropertyIri,
    valuesToCreate: Seq[CreateValueInNewResourceV2],
    linkTargetClasses: Map[IRI, ClassIri],
    entityInfo: EntityInfos,
    clientResourceIDs: Map[IRI, String],
    resourceIdForErrorMsg: IRI,
    ontologyRepo: OntologyRepo,
  )(using converter: DefinitionIriConverter): Task[Unit] =
    for {
      propertyInfo      <- findProperty(propertyIri, entityInfo)
      _                 <- ZIO.when(propertyInfo.isLinkProp)(ZIO.fail(invalidPropUseLinkProp(resourceIdForErrorMsg, propertyIri)))
      objectConstraints <- propertysObjectConstraint(propertyIri, entityInfo, propertyInfo, ontologyRepo)

      // Check each value.
      _ <-
        ZIO.foreachDiscard(valuesToCreate.map(_.valueContent)) {
          case linkValueContentV2: LinkValueContentV2 =>
            // It's a link value.
            for {
              _ <-
                ZIO.when(!propertyInfo.isLinkValueProp) {
                  propertyRequiresValue(resourceIdForErrorMsg, propertyIri, objectConstraints)
                }

              // Does the resource that's the target of the link belongs to a subclass of the
              // link property's object class constraint?
              linkTargetClass      = linkTargetClasses(linkValueContentV2.referredResourceIri.value)
              linkTargetClassInfo <- findClass(linkTargetClass, entityInfo)
              _                   <-
                ZIO
                  .fail(targetDeleted(resourceIdForErrorMsg, linkValueContentV2.referredResourceIri, propertyIri))
                  .when(linkTargetClass == KnownIris.KnoraBase.DeletedResource)
              _ <-
                ZIO.when(!linkTargetClassInfo.allBaseClasses.exists(objectConstraints.contains)) {
                  // No. If the target resource already exists, use its IRI in the error message.
                  // Otherwise, use the client's ID for the resource.
                  ZIO.fail(
                    propertyInvalid(
                      resourceIdForErrorMsg,
                      linkValueContentV2,
                      clientResourceIDs,
                      propertyIri,
                      objectConstraints,
                    ),
                  )
                }
            } yield ()

          case rpvc: RegionPreviewValueContentV2 =>
            // A region preview is an ordinary value, so its own type must satisfy the property's object class
            // constraint (RegionPreviewValue). In addition, the resource it points at must be a Region: the
            // property constraint here is RegionPreviewValue (the value type), so key on knora-base:Region
            // directly (the objectClassConstraint of isRegionPreviewOf).
            for {
              _ <-
                ZIO.when(!objectConstraints.contains(rpvc.valueType)) {
                  propertyRequiresValue(resourceIdForErrorMsg, propertyIri, objectConstraints)
                }
              regionClass      = KnownIris.KnoraBase.Region
              targetClass      = linkTargetClasses(rpvc.regionIri.value)
              targetClassInfo <- findClass(targetClass, entityInfo)
              _               <-
                ZIO.when(!targetClassInfo.allBaseClasses.contains(regionClass)) {
                  ZIO.fail(
                    if (targetClass == KnownIris.KnoraBase.DeletedResource)
                      targetDeleted(resourceIdForErrorMsg, rpvc.regionIri, propertyIri)
                    else
                      OntologyConstraintException(
                        s"${resourceIdForErrorMsg}The target of the region preview value for property <${show(propertyIri)}> must be a <${show(regionClass)}>, but resource <${rpvc.regionIri.value}> is not.",
                      ),
                  )
                }
            } yield ()

          case other: ValueContentV2 =>
            // It's not a link value. Check that its type is equal to the property's object class constraint.
            ZIO.when(!objectConstraints.contains(other.valueType)) {
              propertyRequiresValue(resourceIdForErrorMsg, propertyIri, objectConstraints)
            }
        }
    } yield ()

  private def findProperty(propertyIri: PropertyIri, entityInfo: EntityInfos): Task[PropertyInfo] =
    ZIO
      .fromOption(entityInfo.properties.get(propertyIri))
      .orElseFail(InconsistentRepositoryDataException(s"Property $propertyIri not found"))

  private def findClass(classIri: ClassIri, entityInfo: EntityInfos): Task[ClassInfo] =
    ZIO
      .fromOption(entityInfo.classes.get(classIri))
      .orElseFail(InconsistentRepositoryDataException(s"Resource class $classIri not found"))

  private def propertysObjectConstraint(
    propertyIri: PropertyIri,
    entityInfo: EntityInfos,
    propertyInfo: PropertyInfo,
    ontologyRepo: OntologyRepo,
  ): Task[List[ClassRef]] = {
    // Get the property's object class constraint. If this is a link value property, we want the object
    // class constraint of the corresponding link property instead.
    val linkedPropertyInfo: Task[PropertyInfo] =
      if (propertyInfo.isLinkValueProp)
        ZIO
          .fromEither(propertyIri.toLinkProperty)
          .mapError(InconsistentRepositoryDataException(_))
          .flatMap(findProperty(_, entityInfo))
      else ZIO.succeed(propertyInfo)

    for {
      info             <- linkedPropertyInfo
      objectConstraint <-
        ZIO.fromOption(info.definition.objectClassConstraint).orElseFail(objectTypeMissing(info.propertyIri))

      objectConstraintInfos <- objectConstraint match {
                                 case classIri: ClassIri => ontologyRepo.findDirectSubclassesBy(classIri)
                                 case _: ExternalIri     => ZIO.succeed(List.empty)
                               }
      // `findDirectSubclassesBy` already includes the class itself (a class is a subclass of itself in
      // the ontology cache), so prepending `objectConstraint` would list it twice.
    } yield (objectConstraint +: objectConstraintInfos.map(_.classIri)).distinct
  }

  private def invalidPropUseLinkProp(
    resourceIDForErrorMsg: IRI,
    propertyIri: PropertyIri,
  )(using DefinitionIriConverter): BadRequestException =
    BadRequestException(
      s"${resourceIDForErrorMsg}Invalid property <${show(propertyIri)}>. Use a link value property to submit a link.",
    )

  private def objectTypeMissing(
    property: PropertyIri,
  ): InconsistentRepositoryDataException =
    InconsistentRepositoryDataException(s"Property <$property> has no knora-api:objectType")

  private def show(iri: DefinitionRef)(using converter: DefinitionIriConverter): String =
    converter.write(iri, ApiV2Complex).value

  private[resources] def formatObjectClassConstraints(objectClassConstraints: List[ClassRef])(using
    DefinitionIriConverter,
  ): String =
    objectClassConstraints.map(iri => s"<${show(iri)}>").mkString(", ")

  private def propertyRequiresValue(
    resourceIdForErrorMsg: IRI,
    propertyIri: PropertyIri,
    objectClassConstraints: List[ClassRef],
  )(using DefinitionIriConverter): Task[OntologyConstraintException] =
    ZIO.fail(
      OntologyConstraintException(
        s"${resourceIdForErrorMsg}Property <${show(propertyIri)}> requires a value of one of the following types: ${formatObjectClassConstraints(objectClassConstraints)}",
      ),
    )

  private def targetDeleted(
    resourceIdForErrorMsg: IRI,
    target: ResourceIri,
    propertyIri: PropertyIri,
  )(using DefinitionIriConverter): OntologyConstraintException =
    OntologyConstraintException(
      s"${resourceIdForErrorMsg}Resource <$target> has been deleted and cannot be the target of property <${show(propertyIri)}>",
    )

  private def propertyInvalid(
    resourceIdForErrorMsg: IRI,
    linkValueContentV2: LinkValueContentV2,
    clientResourceIDs: Map[IRI, String],
    propertyIriForObjectClassConstraint: PropertyIri,
    objectClassConstraints: List[ClassRef],
  )(using DefinitionIriConverter): OntologyConstraintException = {
    val resourceID = if (linkValueContentV2.referredResourceExists) {
      s"<${linkValueContentV2.referredResourceIri.value}>"
    } else {
      s"'${clientResourceIDs.apply(linkValueContentV2.referredResourceIri.value)}'" // unsafe apply, present before refactoring
    }

    OntologyConstraintException(
      s"${resourceIdForErrorMsg}Resource $resourceID cannot be the object of property <${show(propertyIriForObjectClassConstraint)}>, because it does not belong to any of the following classes: ${formatObjectClassConstraints(objectClassConstraints)}",
    )
  }
}
