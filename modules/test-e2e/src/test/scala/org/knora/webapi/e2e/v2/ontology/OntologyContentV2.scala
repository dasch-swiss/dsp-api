/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.e2e.v2.ontology

import eu.timepit.refined.types.string.NonEmptyString

import java.time.Instant

import org.knora.webapi.IRI
import org.knora.webapi.OntologySchema
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.store.triplestoremessages.BooleanLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri

final case class SmartIriLiteralV2(value: SmartIri) {
  override def toString: IRI = value.toString
}

type OntologyLiteralV2 = SmartIriLiteralV2 | StringLiteralV2 | BooleanLiteralV2

final case class PredicateInfoV2(predicateIri: SmartIri, objects: Seq[OntologyLiteralV2] = Seq.empty) {

  override def hashCode(): Int = (predicateIri, objects.toSet).hashCode

  override def equals(that: Any): Boolean = that match {
    case other: PredicateInfoV2 => predicateIri == other.predicateIri && objects.toSet == other.objects.toSet
    case _                      => false
  }
}

sealed trait EntityInfoContentV2 {
  def predicates: Map[SmartIri, PredicateInfoV2]

  def getPredicateIriObject(predicateIri: SmartIri): Option[SmartIri] =
    predicates.get(predicateIri).flatMap(_.objects.collectFirst { case SmartIriLiteralV2(iri) => iri })
}

final case class ClassInfoContentV2(
  classIri: SmartIri,
  predicates: Map[SmartIri, PredicateInfoV2] = Map.empty,
  directCardinalities: Map[SmartIri, KnoraCardinalityInfo] = Map.empty,
  subClassOf: Set[SmartIri] = Set.empty,
  ontologySchema: OntologySchema,
) extends EntityInfoContentV2

final case class PropertyInfoContentV2(
  propertyIri: SmartIri,
  predicates: Map[SmartIri, PredicateInfoV2] = Map.empty,
  subPropertyOf: Set[SmartIri] = Set.empty,
  ontologySchema: OntologySchema,
) extends EntityInfoContentV2

final case class IndividualInfoContentV2(
  individualIri: SmartIri,
  predicates: Map[SmartIri, PredicateInfoV2],
  ontologySchema: OntologySchema,
) extends EntityInfoContentV2

final case class OntologyMetadataV2(
  ontologyIri: SmartIri,
  projectIri: Option[ProjectIri] = None,
  label: Option[String] = None,
  comment: Option[NonEmptyString] = None,
  lastModificationDate: Option[Instant] = None,
)
