/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.gateways

import zio.*

import scala.language.strictEquality

import dsp.errors.InternalServerException
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.common.KnoraIris.PropertyIri as ContractPropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.common.contract.ContractFailure
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.service.SmartIriBridge
import org.knora.webapi.slice.resources.contract.DescriptionValuesContract
import org.knora.webapi.slice.resources.contract.DescriptionValuesSurvey

/**
 * What a project's data holds under a description property that is not what the lift can move as it is.
 *
 * @param currentValues             the number of values the property has, deleted ones included
 * @param plainTextValues           the plain-text values a conversion to richtext would rewrite
 * @param unconvertibleValues       plain-text values whose text cannot be converted to richtext
 * @param nonTextValues             values that are not text
 * @param customMappingValues       text values with a mapping other than the standard mapping
 * @param resourcesWithDescription  resources of the checked classes that already have a description of their own
 */
final case class PropertyValuesSurvey(
  currentValues: Int,
  plainTextValues: PlainTextValues,
  unconvertibleValues: Seq[ValueIri],
  nonTextValues: Seq[ValueIri],
  customMappingValues: Seq[ValueIri],
  resourcesWithDescription: Seq[ResourceIri],
)

/** Plain-text values by where they sit: current values, earlier versions of them, deleted values. */
final case class PlainTextValues(current: Int, earlierVersions: Int, deleted: Int) {
  def total: Int = current + earlierVersions + deleted
}

/** Why `DescriptionValues` could not do what was asked. */
sealed trait DescriptionValuesFailure

/** The data declined the operation; asking again gives the same answer. */
final case class DescriptionValuesRefused(reason: String) extends DescriptionValuesFailure

/** The description-data store could not answer; the same request can be retried. */
final case class DescriptionValuesUnavailableException(message: String, cause: Option[Throwable] = None)
    extends InternalServerException(message, cause)
    with DescriptionValuesFailure

/** Data Model's access to the values of a project's description property, held in the project's data graph. */
trait DescriptionValues {

  def survey(
    caller: User,
    shortcode: Shortcode,
    property: PropertyIri,
    classesToCheck: Set[ClassIri],
  ): IO[DescriptionValuesFailure, PropertyValuesSurvey]

  /** Converts the property's plain text to richtext, `batchSize` values at a time; returns the number converted. */
  def convertPlainText(
    caller: User,
    shortcode: Shortcode,
    property: PropertyIri,
    batchSize: Int,
  ): IO[DescriptionValuesFailure, Int]

  /** Moves the property's values to the resources' descriptions; returns the number moved. */
  def moveToDescriptions(caller: User, shortcode: Shortcode, property: PropertyIri): IO[DescriptionValuesFailure, Int]
}

final case class DescriptionValuesLive(contract: DescriptionValuesContract, bridge: SmartIriBridge)
    extends DescriptionValues {

  override def survey(
    caller: User,
    shortcode: Shortcode,
    property: PropertyIri,
    classesToCheck: Set[ClassIri],
  ): IO[DescriptionValuesFailure, PropertyValuesSurvey] =
    contract
      .survey(caller, shortcode, contractIri(property), classesToCheck.map(contractIri(_)))
      .mapError(translate)
      .map { (s: DescriptionValuesSurvey) =>
        PropertyValuesSurvey(
          s.currentValues,
          PlainTextValues(
            s.plainTextToConvert.current,
            s.plainTextToConvert.earlierVersions,
            s.plainTextToConvert.deleted,
          ),
          s.unconvertibleValues,
          s.nonTextValues,
          s.customMappingValues,
          s.resourcesWithDirectDescription,
        )
      }

  override def convertPlainText(
    caller: User,
    shortcode: Shortcode,
    property: PropertyIri,
    batchSize: Int,
  ): IO[DescriptionValuesFailure, Int] =
    contract.convertPlainText(caller, shortcode, contractIri(property), batchSize).mapError(translate)

  override def moveToDescriptions(
    caller: User,
    shortcode: Shortcode,
    property: PropertyIri,
  ): IO[DescriptionValuesFailure, Int] =
    contract.moveToDescription(caller, shortcode, contractIri(property)).mapError(translate)

  private def contractIri(iri: PropertyIri): ContractPropertyIri =
    ContractPropertyIri.unsafeFrom(bridge.toSmartIri(iri))
  private def contractIri(iri: ClassIri): ResourceClassIri = ResourceClassIri.unsafeFrom(bridge.toSmartIri(iri))

  private def translate(failure: ContractFailure): DescriptionValuesFailure = failure match {
    case ContractFailure.Refused(reason)            => DescriptionValuesRefused(reason)
    case ContractFailure.Unavailable(reason, cause) => DescriptionValuesUnavailableException(reason, cause)
  }
}

object DescriptionValuesLive {
  val layer: URLayer[DescriptionValuesContract & SmartIriBridge, DescriptionValues] =
    ZLayer.derive[DescriptionValuesLive]
}
