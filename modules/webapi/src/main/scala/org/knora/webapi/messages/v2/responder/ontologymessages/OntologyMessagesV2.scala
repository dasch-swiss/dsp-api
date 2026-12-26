/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.v2.responder.ontologymessages

import eu.timepit.refined.types.string.NonEmptyString

import java.time.Instant

import dsp.errors.InconsistentRepositoryDataException
import org.knora.webapi.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.SmartIris
import org.knora.webapi.messages.store.triplestoremessages.LanguageTaggedStringLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.OntologyLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.PlainStringLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.SmartIriLiteralV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.messages.v2.responder.standoffmessages.StandoffDataTypeClasses
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.KnoraIris.OntologyIri
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.ontology.domain.model.Cardinality
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition

case class EntityInfoGetResponseV2(
  classInfoMap: Map[SmartIri, ReadClassInfoV2],
  propertyInfoMap: Map[SmartIri, ReadPropertyInfoV2],
)

case class StandoffEntityInfoGetResponseV2(
  standoffClassInfoMap: Map[SmartIri, ReadClassInfoV2],
  standoffPropertyInfoMap: Map[SmartIri, ReadPropertyInfoV2],
)

case class ReadOntologyV2(
  ontologyMetadata: OntologyMetadataV2,
  classes: Map[SmartIri, ReadClassInfoV2] = Map.empty,
  properties: Map[SmartIri, ReadPropertyInfoV2] = Map.empty,
) {
  def projectIri: Option[ProjectIri]            = ontologyMetadata.projectIri
  def ontologyIri: OntologyIri                  = OntologyIri.unsafeFrom(ontologyMetadata.ontologyIri)
  def resourceClassIris: List[ResourceClassIri] =
    classes.filter((_, it) => it.isResourceClass).keys.map(ResourceClassIri.unsafeFrom).toList
}

case class PredicateInfoV2(predicateIri: SmartIri, objects: Seq[OntologyLiteralV2] = Seq.empty) {

  def getIriObject(): Option[SmartIri] = objects match {
    case Seq(SmartIriLiteralV2(iri)) => Some(iri)
    case _                           => None
  }

  override def hashCode(): Int = (predicateIri, objects.toSet).hashCode

  override def equals(that: Any): Boolean = that match {
    case other: PredicateInfoV2 => predicateIri == other.predicateIri && objects.toSet == other.objects.toSet
    case _                      => false
  }
}

/**
 * Represents the OWL cardinalities that Knora supports.
 */
object OwlCardinality extends Enumeration {

  /**
   * Represents information about an OWL cardinality.
   *
   * @param owlCardinalityIri   the IRI of the OWL cardinality, which must be a member of the set
   *                            [[OntologyConstants.Owl.cardinalityOWLRestrictions]].
   * @param owlCardinalityValue the value of the OWL cardinality, which must be 0 or 1.
   * @param guiOrder            the SALSAH GUI order.
   * @return a [[Value]].
   */
  case class OwlCardinalityInfo(owlCardinalityIri: IRI, owlCardinalityValue: Int, guiOrder: Option[Int] = None) {
    if (!OntologyConstants.Owl.cardinalityOWLRestrictions.contains(owlCardinalityIri)) {
      throw InconsistentRepositoryDataException(s"Invalid OWL cardinality property: $owlCardinalityIri")
    }

    if (!(owlCardinalityValue == 0 || owlCardinalityValue == 1)) {
      throw InconsistentRepositoryDataException(s"Invalid OWL cardinality value: $owlCardinalityValue")
    }

    override def toString: String = s"<$owlCardinalityIri> $owlCardinalityValue"

    def equalsWithoutGuiOrder(that: OwlCardinalityInfo): Boolean =
      owlCardinalityIri == that.owlCardinalityIri && owlCardinalityValue == that.owlCardinalityValue
  }

  /**
   * Represents a Knora cardinality with an optional SALSAH GUI order.
   *
   * @param cardinality the Knora cardinality.
   * @param guiOrder    the SALSAH GUI order.
   */
  case class KnoraCardinalityInfo(cardinality: Cardinality, guiOrder: Option[Int] = None) {
    self =>
    override def toString: String = guiOrder match {
      case Some(definedGuiOrder) => s"${cardinality.toString} (guiOrder $definedGuiOrder)"
      case None                  => cardinality.toString
    }

    def equalsWithoutGuiOrder(that: KnoraCardinalityInfo): Boolean =
      that.cardinality == cardinality

    def isRequired: Boolean = cardinality.isRequired
  }

  /**
   * The valid mappings between Knora cardinalities and OWL cardinalities.
   */
  private val knoraCardinality2OwlCardinalityMap: Map[Cardinality, OwlCardinalityInfo] =
    Cardinality.allCardinalities.map(c => (c, Cardinality.toOwl(c))).toMap

  private val owlCardinality2KnoraCardinalityMap: Map[OwlCardinalityInfo, Cardinality] =
    knoraCardinality2OwlCardinalityMap.map(_.swap)

  /**
   * Converts information about an OWL cardinality restriction to a [[Value]] of this enumeration.
   *
   * @param propertyIri    the IRI of the property that the OWL cardinality applies to.
   * @param owlCardinality information about an OWL cardinality.
   * @return a [[Value]].
   */
  def owlCardinality2KnoraCardinality(propertyIri: IRI, owlCardinality: OwlCardinalityInfo): KnoraCardinalityInfo = {
    val cardinality = owlCardinality2KnoraCardinalityMap.getOrElse(
      owlCardinality.copy(guiOrder = None),
      throw InconsistentRepositoryDataException(s"Invalid OWL cardinality $owlCardinality for $propertyIri"),
    )

    KnoraCardinalityInfo(
      cardinality = cardinality,
      guiOrder = owlCardinality.guiOrder,
    )
  }

  /**
   * Converts a [[Value]] of this enumeration to information about an OWL cardinality restriction.
   *
   * @param knoraCardinality a [[Value]].
   * @return an [[OwlCardinalityInfo]].
   */
  def knoraCardinality2OwlCardinality(knoraCardinality: KnoraCardinalityInfo): OwlCardinalityInfo =
    knoraCardinality2OwlCardinalityMap(knoraCardinality.cardinality).copy(guiOrder = knoraCardinality.guiOrder)

}

sealed trait EntityInfoContentV2 {
  def predicates: Map[SmartIri, PredicateInfoV2]

  def getIriObject(predicateIri: SmartIri): Option[SmartIri] = predicates.get(predicateIri).flatMap(_.getIriObject())

  def getPredicateIriObject(predicateIri: SmartIri): Option[SmartIri] =
    predicates.get(predicateIri).flatMap(_.objects.collectFirst { case SmartIriLiteralV2(iri) => iri })

  def getPredicateObjectsWithLangs(predicateIri: SmartIri): Map[String, String] =
    predicates
      .get(predicateIri)
      .toSeq
      .flatMap(_.objects)
      .collect { case LanguageTaggedStringLiteralV2(str, lang) => lang.value -> str }
      .toMap
}

case class ReadClassInfoV2(
  entityInfoContent: ClassInfoContentV2,
  allBaseClasses: Seq[SmartIri],
  isResourceClass: Boolean = false,
  isStandoffClass: Boolean = false,
  isValueClass: Boolean = false,
  canBeInstantiated: Boolean = false,
  inheritedCardinalities: Map[SmartIri, KnoraCardinalityInfo] = Map.empty,
  standoffDataType: Option[StandoffDataTypeClasses.Value] = None,
  knoraResourceProperties: Set[SmartIri] = Set.empty,
  linkProperties: Set[SmartIri] = Set.empty,
  linkValueProperties: Set[SmartIri] = Set.empty,
  fileValueProperties: Set[SmartIri] = Set.empty,
) {
  def resourceClassIri: ResourceClassIri = ResourceClassIri.unsafeFrom(entityInfoContent.classIri)

  lazy val allCardinalities: Map[SmartIri, KnoraCardinalityInfo] =
    inheritedCardinalities ++ entityInfoContent.directCardinalities

  lazy val allResourcePropertyCardinalities: Map[SmartIri, KnoraCardinalityInfo] =
    allCardinalities.filter((propertyIri, _) => knoraResourceProperties.contains(propertyIri))
}

case class ReadPropertyInfoV2(
  entityInfoContent: PropertyInfoContentV2,
  isResourceProp: Boolean = false,
  isEditable: Boolean = false,
  isLinkProp: Boolean = false,
  isLinkValueProp: Boolean = false,
  isFileValueProp: Boolean = false,
  isStandoffInternalReferenceProperty: Boolean = false,
) {
  def propertyIri: PropertyIri = PropertyIri.unsafeFrom(entityInfoContent.propertyIri)

  def linkValueProperty: Option[PropertyIri] = Option.when(isLinkProp)(propertyIri.fromLinkPropToLinkValueProp)
}

case class ClassInfoContentV2(
  classIri: SmartIri,
  predicates: Map[SmartIri, PredicateInfoV2] = Map.empty,
  directCardinalities: Map[SmartIri, KnoraCardinalityInfo] = Map.empty,
  subClassOf: Set[SmartIri] = Set.empty,
  ontologySchema: OntologySchema,
) extends EntityInfoContentV2

case class PropertyInfoContentV2(
  propertyIri: SmartIri,
  predicates: Map[SmartIri, PredicateInfoV2] = Map.empty,
  subPropertyOf: Set[SmartIri] = Set.empty,
  ontologySchema: OntologySchema,
) extends EntityInfoContentV2 {

  def listRootNode: Option[IRI] =
    predicates
      .get(SmartIris.SalsahGui.GuiAttribute)
      .filter(_ =>
        getPredicateIriObject(SmartIris.KnoraBase.ObjectClassConstraint).contains(SmartIris.KnoraBase.ListValue),
      )
      .flatMap(_.objects.collectFirst { case PlainStringLiteralV2(PropertyDefinition.HListAttribute(root)) => root })
}

case class IndividualInfoContentV2(
  individualIri: SmartIri,
  predicates: Map[SmartIri, PredicateInfoV2],
  ontologySchema: OntologySchema,
) extends EntityInfoContentV2

case class OntologyMetadataV2(
  ontologyIri: SmartIri,
  projectIri: Option[ProjectIri] = None,
  label: Option[String] = None,
  comment: Option[NonEmptyString] = None,
  lastModificationDate: Option[Instant] = None,
  ontologyVersion: Option[String] = None,
)
