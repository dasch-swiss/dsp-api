/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.contract

import zio.*

import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.common.contract.ContractFailure

/**
 * How many plain-text values of a property a conversion to richtext would touch. A deleted value counts as
 * deleted whatever its version; of the others, a value that is the head of its version chain is current and the
 * rest are earlier versions.
 */
final case class PlainTextCounts(current: Int, earlierVersions: Int, deleted: Int) {
  def total: Int = current + earlierVersions + deleted
}

/**
 * What a project holds under one property, as far as lifting the property to `knora-base:hasDescription` is
 * concerned.
 *
 * @param currentValues                  the current values of the property, deleted ones included: what a move would move
 * @param plainTextToConvert             the plain-text values (`knora-base:TextValue` without a mapping) a conversion would rewrite
 * @param unconvertibleValues            plain-text values, earlier versions and deleted ones included, whose text cannot be
 *                                       converted to richtext (e.g. control characters XML 1.0 does not allow)
 * @param nonTextValues                  values that are not `knora-base:TextValue`
 * @param customMappingValues            values with a mapping other than the standard mapping
 * @param resourcesWithDirectDescription resources of the checked classes that have a non-deleted `knora-base:hasDescription` value
 */
final case class DescriptionValuesSurvey(
  currentValues: Int,
  plainTextToConvert: PlainTextCounts,
  unconvertibleValues: Seq[ValueIri],
  nonTextValues: Seq[ValueIri],
  customMappingValues: Seq[ValueIri],
  resourcesWithDirectDescription: Seq[ResourceIri],
)

/**
 * What Resources & Values offers other contexts for turning a project's own description property into
 * `knora-base:hasDescription`. Every operation is for system administrators only.
 */
trait DescriptionValuesContract {

  /** Surveys the values of `property` in the project. */
  def survey(
    caller: User,
    shortcode: Shortcode,
    property: PropertyIri,
    classesToCheckForDirectDescriptions: Set[ResourceClassIri],
  ): IO[ContractFailure, DescriptionValuesSurvey]

  /**
   * Rewrites the plain-text values of `property`, earlier versions and deleted ones included, into standard-mapping
   * richtext, `batchSize` values at a time. Returns the number converted; what a partial run left is converted by
   * the next run. A value that cannot be converted is refused by its IRI.
   */
  def convertPlainText(
    caller: User,
    shortcode: Shortcode,
    property: PropertyIri,
    batchSize: Int,
  ): IO[ContractFailure, Int]

  /**
   * Moves every value of `property`, deleted ones included, to `knora-base:hasDescription`, after the resource's own
   * descriptions. Returns the number of values moved.
   */
  def moveToDescription(
    caller: User,
    shortcode: Shortcode,
    property: PropertyIri,
  ): IO[ContractFailure, Int]
}
