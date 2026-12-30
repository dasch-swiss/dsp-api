/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.e2e.v2.ontology

import eu.timepit.refined.types.string.NonEmptyString

import java.time.Instant

import org.knora.webapi.OntologySchema
import org.knora.webapi.messages.store.triplestoremessages.BooleanLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.IriLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri

type OntologyLiteralV2 = IriLiteralV2 | StringLiteralV2 | BooleanLiteralV2

final case class PredicateInfoV2(predicateIri: String, objects: Seq[OntologyLiteralV2] = Seq.empty) {

  override def hashCode(): Int = (predicateIri, objects.toSet).hashCode

  override def equals(that: Any): Boolean = that match {
    case other: PredicateInfoV2 => predicateIri == other.predicateIri && objects.toSet == other.objects.toSet
    case _                      => false
  }
}

sealed trait EntityInfoContentV2 {
  def predicates: Map[String, PredicateInfoV2]

  def getPredicateIriObject(predicateIri: String): Option[String] =
    predicates.get(predicateIri).flatMap(_.objects.collectFirst { case IriLiteralV2(iri) => iri })
}

final case class ClassInfoContentV2(
  classIri: String,
  predicates: Map[String, PredicateInfoV2] = Map.empty,
  directCardinalities: Map[String, KnoraCardinalityInfo] = Map.empty,
  subClassOf: Set[String] = Set.empty,
  ontologySchema: OntologySchema,
) extends EntityInfoContentV2

final case class PropertyInfoContentV2(
  propertyIri: String,
  predicates: Map[String, PredicateInfoV2] = Map.empty,
  subPropertyOf: Set[String] = Set.empty,
  ontologySchema: OntologySchema,
) extends EntityInfoContentV2

final case class IndividualInfoContentV2(
  individualIri: String,
  predicates: Map[String, PredicateInfoV2],
  ontologySchema: OntologySchema,
) extends EntityInfoContentV2

final case class OntologyMetadataV2(
  ontologyIri: String,
  projectIri: Option[ProjectIri] = None,
  label: Option[String] = None,
  comment: Option[NonEmptyString] = None,
  lastModificationDate: Option[Instant] = None,
)
