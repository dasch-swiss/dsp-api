/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.model

import scala.language.strictEquality

import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.ontology.gateways.PlainTextValues

/** How a description property is lifted to `knora-base:hasDescription`. */
enum LiftMode derives CanEqual {

  /** The property's values move to `knora-base:hasDescription` and the property is removed. */
  case Fold

  /** The property stays and becomes a sub-property of `knora-base:hasDescription`. */
  case Reparent
}

/** A class whose cardinality on the lifted property goes, and the cardinality it had. */
final case class RelaxedCardinality(classIri: ClassIri, cardinality: String, guiOrder: Option[Int])

/**
 * What a lift would do (dry run) or did (real run).
 *
 * @param valuesToMove       the values that move to `knora-base:hasDescription`; 0 for a re-parent
 * @param plainTextToConvert the plain-text values that are rewritten to richtext
 * @param relaxedCardinalities the classes whose cardinality on the property goes
 * @param warnings           consequences the caller should know about
 * @param refusals           every reason the lift cannot run
 * @param converted          the number of values converted; 0 on a dry run
 * @param moved              the number of values moved; 0 on a dry run
 * @param ontologyChanged    whether the ontology was changed; false on a dry run
 */
final case class LiftReport(
  mode: LiftMode,
  valuesToMove: Int,
  plainTextToConvert: PlainTextValues,
  relaxedCardinalities: Seq[RelaxedCardinality],
  warnings: Seq[String],
  refusals: Seq[String],
  converted: Int,
  moved: Int,
  ontologyChanged: Boolean,
)
