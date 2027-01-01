/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.v2.responder.ontologymessages

import dsp.errors.InconsistentRepositoryDataException
import org.knora.webapi.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.slice.ontology.domain.model.Cardinality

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
