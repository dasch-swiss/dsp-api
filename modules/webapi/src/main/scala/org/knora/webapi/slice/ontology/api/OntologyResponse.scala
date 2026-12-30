/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.api

import scala.language.strictEquality

import org.knora.webapi.slice.common.iri.ApiRef
import org.knora.webapi.slice.ontology.domain.model.Ontology

final case class OntologyResponse(
  ontology: Ontology,
  apiOnlyClasses: Map[ApiRef, ApiClass] = Map.empty,
  apiOnlyProperties: Map[ApiRef, ApiProperty] = Map.empty,
  isWholeOntology: Boolean = false,
  userLang: Option[String] = None,
)
