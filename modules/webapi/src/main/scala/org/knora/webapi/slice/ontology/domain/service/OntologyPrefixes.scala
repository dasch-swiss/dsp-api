/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import scala.language.strictEquality

import org.knora.webapi.ApiV2Schema
import org.knora.webapi.messages.util.rdf.OntologyPrefix
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.OntologyOwner

object OntologyPrefixes {
  def of(iri: OntologyIri, schema: ApiV2Schema, converter: DefinitionIriConverter): OntologyPrefix = {
    val label    = iri.name.asExternal.value
    val codePart = iri.owner match {
      case OntologyOwner.BuiltIn            => ""
      case OntologyOwner.Project(shortcode) => s"p$shortcode-"
    }
    OntologyPrefix(label, s"$codePart$label", s"${converter.write(iri, schema)}#")
  }

  def ofProjectOntologies(
    iris: Set[OntologyIri],
    schema: ApiV2Schema,
    converter: DefinitionIriConverter,
  ): Set[OntologyPrefix] =
    iris.filterNot(_.isBuiltIn).map(of(_, schema, converter))
}
