/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.ontologies

import eu.timepit.refined.types.string.NonEmptyString
import org.eclipse.rdf4j.model.vocabulary.RDFS

import java.time.Instant
import java.util.UUID
import scala.language.strictEquality

import dsp.valueobjects.Schema
import org.knora.webapi.messages.store.triplestoremessages.LanguageTaggedStringLiteralV2
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition

/**
 * Requests a check if the user can remove class's cardinalities. A successful response will be a [[CanDoResponseV2]].
 *
 * @param classDefinition     a [[ClassDefinition]] containing the cardinalities to be removed.
 * @param lastModificationDate the ontology's last modification date.
 * @param apiRequestID         the ID of the API request.
 */
final case class CanDeleteCardinalitiesFromClassRequestV2(
  classDefinition: ClassDefinition,
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

/**
 * Requests that a class's labels or comments are changed. A successful response will be a [[Ontology]].
 *
 * @param classIri             the IRI of the property.
 * @param predicateToUpdate    `rdfs:label` or `rdfs:comment`.
 * @param newObjects           the class's new labels or comments.
 * @param lastModificationDate the ontology's last modification date.
 * @param apiRequestID         the ID of the API request.
 */
case class ChangeClassLabelsOrCommentsRequestV2(
  classIri: ClassIri,
  predicateToUpdate: LabelOrComment,
  newObjects: Seq[LanguageTaggedStringLiteralV2],
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

/**
 * Requests that the `salsah-gui:guiElement` and `salsah-gui:guiAttribute` of a property are changed.
 *
 * @param propertyIri          the IRI of the property to be changed.
 * @param newGuiObject         the GUI object with the new GUI element and/or GUI attributes.
 * @param lastModificationDate the ontology's last modification date.
 * @param apiRequestID         the ID of the API request.
 */
case class ChangePropertyGuiElementRequest(
  propertyIri: PropertyIri,
  newGuiObject: Schema.GuiObject,
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

/**
 * Requests the creation of an empty ontology. A successful response will be a [[Ontology]].
 *
 * @param ontologyName   the name of the ontology to be created.
 * @param projectIri     the IRI of the project that the ontology will belong to.
 * @param label          the label of the ontology.
 * @param comment        the optional comment that described the ontology to be created.
 * @param apiRequestID   the ID of the API request.
 */
case class CreateOntologyRequestV2(
  ontologyName: String,
  projectIri: ProjectIri,
  label: String,
  comment: Option[NonEmptyString],
  apiRequestID: UUID,
)

/**
 * Requests the addition of a property to an ontology. A successful response will be a [[Ontology]].
 *
 * @param propertyDefinition  a [[PropertyDefinition]] containing the property definition.
 * @param lastModificationDate the ontology's last modification date.
 * @param apiRequestID         the ID of the API request.
 */
case class CreatePropertyRequestV2(
  propertyDefinition: PropertyDefinition,
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

/**
 * Requests the removal of a class's cardinalities. A successful response will be a [[Ontology]].
 *
 * @param classDefinition     a [[ClassDefinition]] containing the cardinalities to be removed.
 * @param lastModificationDate the ontology's last modification date.
 * @param apiRequestID         the ID of the API request.
 */
final case class DeleteCardinalitiesFromClassRequestV2(
  classDefinition: ClassDefinition,
  lastModificationDate: Instant,
  apiRequestID: UUID,
)

enum LabelOrComment derives CanEqual {
  case Label
  case Comment

  override def toString: String = this match {
    case Label   => RDFS.LABEL.toString
    case Comment => RDFS.COMMENT.toString
  }
}

object LabelOrComment {
  def fromString(str: String): Option[LabelOrComment] =
    LabelOrComment.values.find(_.toString == str)
}
