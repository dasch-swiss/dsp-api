/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.api

import eu.timepit.refined.types.string.NonEmptyString

import java.time.Instant
import scala.language.strictEquality

import dsp.constants.SalsahGui
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Simple
import org.knora.webapi.messages.store.triplestoremessages.BooleanLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.LanguageTaggedStringLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.PlainStringLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralSequenceV2
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.util.rdf.OntologyPrefix
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ApiRef
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyOwner

final case class ApiIriObject(iri: ApiRef)

type ApiPredicateObject = ApiIriObject | StringLiteralV2 | BooleanLiteralV2

final case class ApiPredicate(predicateIri: ApiRef, objects: Seq[ApiPredicateObject] = Seq.empty)

sealed trait ApiEntity {
  def iri: ApiRef
  def predicates: Map[ApiRef, ApiPredicate]

  final def rdfTypes: Seq[ApiRef] = iriObjects(KnownIris.Rdf.Type).distinct.sortBy(_.value)

  final def iriObjects(predicateIri: ApiRef): Seq[ApiRef] =
    objects(predicateIri).collect { case ApiIriObject(iri) => iri }

  final def plainStrings(predicateIri: ApiRef): Seq[String] =
    objects(predicateIri).collect { case PlainStringLiteralV2(str) => str }

  final def stringsByLanguage(predicateIri: ApiRef): Map[String, String] =
    objects(predicateIri).collect { case LanguageTaggedStringLiteralV2(str, lang) => lang.value -> str }.toMap

  final def stringInPreferredLanguage(predicateIri: ApiRef, userLang: String, fallbackLang: String): Option[String] =
    StringLiteralSequenceV2(objects(predicateIri).collect { case literal: StringLiteralV2 => literal }.toVector)
      .getPreferredLanguage(userLang, fallbackLang)

  private def objects(predicateIri: ApiRef): Seq[ApiPredicateObject] =
    predicates.get(predicateIri).toSeq.flatMap(_.objects)
}

final case class ApiDatatype(onDatatype: ExternalIri, pattern: Option[String] = None)

final case class ApiClass(
  iri: ApiRef,
  predicates: Map[ApiRef, ApiPredicate],
  directCardinalities: Map[ApiRef, KnoraCardinalityInfo] = Map.empty,
  inheritedCardinalities: Map[ApiRef, KnoraCardinalityInfo] = Map.empty,
  subClassOf: Set[ApiRef] = Set.empty,
  allBaseClasses: Seq[ApiRef] = Seq.empty,
  datatype: Option[ApiDatatype] = None,
  isResourceClass: Boolean = false,
  isStandoffClass: Boolean = false,
  isValueClass: Boolean = false,
  canBeInstantiated: Boolean = false,
) extends ApiEntity {
  def allCardinalities: Map[ApiRef, KnoraCardinalityInfo] = inheritedCardinalities ++ directCardinalities
}

final case class ApiProperty(
  iri: ApiRef,
  predicates: Map[ApiRef, ApiPredicate],
  subPropertyOf: Set[ApiRef] = Set.empty,
  isResourceProp: Boolean = false,
  isEditable: Boolean = false,
  isLinkProp: Boolean = false,
  isLinkValueProp: Boolean = false,
  isFileValueProp: Boolean = false,
) extends ApiEntity

final case class ApiIndividual(iri: ApiRef, predicates: Map[ApiRef, ApiPredicate]) extends ApiEntity

final case class ApiOntologyMetadata(
  iri: ApiRef,
  owner: OntologyOwner,
  projectIri: Option[ProjectIri] = None,
  label: Option[String] = None,
  comment: Option[NonEmptyString] = None,
  lastModificationDate: Option[Instant] = None,
)

final case class ApiOntology(
  schema: ApiV2Schema,
  metadata: ApiOntologyMetadata,
  entities: Seq[ApiEntity],
  prefixes: Set[OntologyPrefix],
  userLang: Option[String],
)

final case class ApiVocabulary(schema: ApiV2Schema, prefixExpansion: String) {
  val subjectType: ApiRef  = ApiIri(s"${prefixExpansion}subjectType", schema)
  val objectType: ApiRef   = ApiIri(s"${prefixExpansion}objectType", schema)
  val resourceIcon: ApiRef = ApiIri(s"${prefixExpansion}resourceIcon", schema)
  val guiElement: ApiRef   = ApiIri(SalsahGui.External.GuiElementProp, schema)
  val guiAttribute: ApiRef = ApiIri(SalsahGui.External.GuiAttribute, schema)
}

object ApiVocabulary {
  private val Simple  = ApiVocabulary(ApiV2Simple, KnoraApiV2Simple.KnoraApiV2PrefixExpansion)
  private val Complex = ApiVocabulary(ApiV2Complex, KnoraApiV2Complex.KnoraApiV2PrefixExpansion)

  def of(schema: ApiV2Schema): ApiVocabulary = schema match {
    case ApiV2Simple  => Simple
    case ApiV2Complex => Complex
  }
}
