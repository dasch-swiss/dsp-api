/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2.resources

import zio.*

import dsp.errors.*
import org.knora.webapi.*
import org.knora.webapi.messages.*
import org.knora.webapi.messages.v2.responder.ontologymessages.*
import org.knora.webapi.messages.v2.responder.resourcemessages.*
import org.knora.webapi.messages.v2.responder.valuemessages.*
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.ontology.smartiri.SmartIriOntologyRepo

object CheckObjectClassConstraints {

  /**
   * Checks that values to be created in a new resource are compatible with the object class constraints
   * of the resource's properties.
   *
   * @param values                a map of property IRIs to values to be created.
   * @param linkTargetClasses     a map of resources that are link targets to the IRIs of those resource's classes.
   * @param entityInfo            an [[EntityInfoGetResponseV2]] containing definitions of the classes that all the link targets
   *                              belong to.
   * @param clientResourceIDs     a map of IRIs of resources to be created to client IDs for the same resources, if any.
   * @param resourceIDForErrorMsg something that can be prepended to an error message to specify the client's ID for the
   *                              resource to be created, if any.
   */
  def apply(
    propertyIri: SmartIri,
    valuesToCreate: Seq[CreateValueInNewResourceV2],
    linkTargetClasses: Map[IRI, SmartIri],
    entityInfo: EntityInfoGetResponseV2,
    clientResourceIDs: Map[IRI, String],
    resourceIdForErrorMsg: IRI,
    ontologyRepo: SmartIriOntologyRepo,
  ): Task[Unit] =
    for {
      propertyInfo      <- ZIO.succeed(entityInfo.propertyInfoMap(propertyIri))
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
              linkTargetClass     = linkTargetClasses(linkValueContentV2.referredResourceIri.value)
              linkTargetClassInfo = entityInfo.classInfoMap(linkTargetClass)
              _                  <-
                ZIO
                  .fail(targetDeleted(resourceIdForErrorMsg, linkValueContentV2.referredResourceIri, propertyIri))
                  .when(linkTargetClass == SmartIris.KnoraBase.DeletedResource)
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
                ZIO.when(!objectConstraints.exists(_.toString == rpvc.valueType.value)) {
                  propertyRequiresValue(resourceIdForErrorMsg, propertyIri, objectConstraints)
                }
              regionClass     = SmartIris.KnoraBase.Region
              targetClass     = linkTargetClasses(rpvc.regionIri.value)
              targetClassInfo = entityInfo.classInfoMap(targetClass)
              _              <-
                ZIO.when(!targetClassInfo.allBaseClasses.contains(regionClass)) {
                  ZIO.fail(
                    if (targetClass == SmartIris.KnoraBase.DeletedResource)
                      targetDeleted(resourceIdForErrorMsg, rpvc.regionIri, propertyIri)
                    else
                      OntologyConstraintException(
                        s"${resourceIdForErrorMsg}The target of the region preview value for property <${propertyIri.toComplexSchema}> must be a <${regionClass.toComplexSchema}>, but resource <${rpvc.regionIri.value}> is not.",
                      ),
                  )
                }
            } yield ()

          case other: ValueContentV2 =>
            // It's not a link value. Check that its type is equal to the property's object class constraint.
            ZIO.when(!objectConstraints.exists(_.toString == other.valueType.value)) {
              propertyRequiresValue(resourceIdForErrorMsg, propertyIri, objectConstraints)
            }
        }
    } yield ()

  private def propertysObjectConstraint(
    propertyIri: SmartIri,
    entityInfo: EntityInfoGetResponseV2,
    propertyInfo: ReadPropertyInfoV2,
    ontologyRepo: SmartIriOntologyRepo,
  ): Task[List[SmartIri]] = {
    // * Represents an OWL property definition as returned in an API response.
    // Get the property's object class constraint. If this is a link value property, we want the object
    // class constraint of the corresponding link property instead.
    val propertyInfoLinked: ReadPropertyInfoV2 =
      if (propertyInfo.isLinkValueProp)
        entityInfo.propertyInfoMap(propertyIri.fromLinkValuePropToLinkProp)
      else
        propertyInfo

    for {
      objectConstraint <-
        ZIO
          .fromOption(
            propertyInfoLinked.entityInfoContent.getIriObject(SmartIris.KnoraBase.ObjectClassConstraint),
          )
          .orElseFail(objectTypeMissing(propertyInfoLinked.entityInfoContent.propertyIri))

      objectConstraintInfos <- ontologyRepo.findDirectSubclassesBy(objectConstraint)
      // `findDirectSubclassesBy` already includes the class itself (a class is a subclass of itself in
      // the ontology cache), so prepending `objectConstraint` would list it twice.
    } yield (objectConstraint +: objectConstraintInfos.map(_.entityInfoContent.classIri)).distinct
  }

  private def invalidPropUseLinkProp(
    resourceIDForErrorMsg: IRI,
    propertyIri: SmartIri,
  ): BadRequestException =
    BadRequestException(
      s"${resourceIDForErrorMsg}Invalid property <${propertyIri.toComplexSchema}>. Use a link value property to submit a link.",
    )

  private def objectTypeMissing(
    property: SmartIri,
  ): InconsistentRepositoryDataException =
    InconsistentRepositoryDataException(s"Property <$property> has no knora-api:objectType")

  private[resources] def formatObjectClassConstraints(objectClassConstraints: List[SmartIri]): String =
    objectClassConstraints.map(iri => s"<${iri.toComplexSchema}>").mkString(", ")

  private def propertyRequiresValue(
    resourceIdForErrorMsg: IRI,
    propertyIri: SmartIri,
    objectClassConstraints: List[SmartIri],
  ): Task[OntologyConstraintException] =
    ZIO.fail(
      OntologyConstraintException(
        s"${resourceIdForErrorMsg}Property <${propertyIri.toComplexSchema}> requires a value of one of the following types: ${formatObjectClassConstraints(objectClassConstraints)}",
      ),
    )

  private def targetDeleted(
    resourceIdForErrorMsg: IRI,
    target: ResourceIri,
    propertyIri: SmartIri,
  ): OntologyConstraintException =
    OntologyConstraintException(
      s"${resourceIdForErrorMsg}Resource <$target> has been deleted and cannot be the target of property <${propertyIri.toComplexSchema}>",
    )

  private def propertyInvalid(
    resourceIdForErrorMsg: IRI,
    linkValueContentV2: LinkValueContentV2,
    clientResourceIDs: Map[IRI, String],
    propertyIriForObjectClassConstraint: SmartIri,
    objectClassConstraints: List[SmartIri],
  ): OntologyConstraintException = {
    val resourceID = if (linkValueContentV2.referredResourceExists) {
      s"<${linkValueContentV2.referredResourceIri.value}>"
    } else {
      s"'${clientResourceIDs.apply(linkValueContentV2.referredResourceIri.value)}'" // unsafe apply, present before refactoring
    }

    OntologyConstraintException(
      s"${resourceIdForErrorMsg}Resource $resourceID cannot be the object of property <${propertyIriForObjectClassConstraint.toComplexSchema}>, because it does not belong to any of the following classes: ${formatObjectClassConstraints(objectClassConstraints)}",
    )
  }
}
