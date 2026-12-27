/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3.ontology

import zio.*

import scala.language.strictEquality

import org.knora.webapi.ApiV2Complex
import org.knora.webapi.slice.api.v3.LanguageStringDto
import org.knora.webapi.slice.api.v3.NotFound
import org.knora.webapi.slice.api.v3.OntologyDto
import org.knora.webapi.slice.api.v3.ResourceClassDto
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.DefinitionIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo

class OntologyRestServiceV3(ontologyRepo: OntologyRepo, converter: DefinitionIriConverter) {

  private def show(iri: DefinitionIri): String = converter.write(iri, ApiV2Complex).value

  def asOntologyDto(iri: OntologyIri): IO[NotFound, OntologyDto] = for {
    onto <- ontologyRepo.findById(iri).orDie.someOrFail(NotFound.ontology(show(iri)))
    meta  = onto.metadata
  } yield OntologyDto(show(iri), meta.label.getOrElse(""), meta.comment.map(_.toString).getOrElse(""))

  def asResourceClassDto(classIri: ClassIri): IO[NotFound, ResourceClassDto] = for {
    readClassInfo  <- ontologyRepo.findClassBy(classIri).orDie.someOrFail(NotFound.resourceClass(show(classIri)))
    representation <- ontologyRepo.findRepresentationClass(classIri).orDie
    label           = languageString(readClassInfo, KnownIris.Rdfs.Label)
    comment         = languageString(readClassInfo, KnownIris.Rdfs.Comment)
  } yield ResourceClassDto(show(classIri), representation, label, comment)

  private def languageString(classInfo: ClassInfo, predicateIri: PropertyRef): List[LanguageStringDto] =
    classInfo.definition.predicates.get(predicateIri).flatMap(LanguageStringDto.from).toList
}

object OntologyRestServiceV3 {
  val layer = ZLayer.derive[OntologyRestServiceV3]
}
