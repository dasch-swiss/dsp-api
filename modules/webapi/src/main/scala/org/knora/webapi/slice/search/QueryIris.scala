/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.search

import scala.language.strictEquality

import org.knora.webapi.ApiV2Schema
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ApiRef
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.DataIri
import org.knora.webapi.slice.common.iri.DefinitionIri
import org.knora.webapi.slice.common.iri.DefinitionRef
import org.knora.webapi.slice.common.iri.EntityName
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.IndividualIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.ReadIri

type QueryIri = DataIri | ExternalIri | QueriedEntity

type SparqlIri = DataIri | DefinitionRef

final case class QueriedEntity(apiIri: ApiIri, ontologyIri: OntologyIri, name: EntityName) extends StringValue
    derives CanEqual {
  override val value: String = apiIri.value
  override def hashCode: Int = value.hashCode

  def schema: ApiV2Schema         = apiIri.schema
  def asClass: ClassIri           = ClassIri(ontologyIri, name)
  def asProperty: PropertyIri     = PropertyIri(ontologyIri, name)
  def asIndividual: IndividualIri = IndividualIri(ontologyIri, name)
}

object QueriedEntity {
  given CanEqual[QueryIri, QueryIri] = CanEqual.derived
}

object QueryIri {
  def read(iri: String, converter: DefinitionIriConverter): Either[String, QueryIri] =
    if DataIri.isDataIri(iri) then DataIri.from(iri)
    else
      converter.read(iri).flatMap {
        case ReadIri.External(externalIri)                          => Right(externalIri)
        case ReadIri.Entity(ontologyIri, name, schema: ApiV2Schema) =>
          Right(QueriedEntity(ApiIri(iri, schema), ontologyIri, name))
        case ReadIri.Entity(_, _, _) => Left(s"Ontology schema not allowed in Gravsearch query: $iri")
        case ReadIri.Ontology(_, _)  => Left(s"Ontology IRI not allowed in Gravsearch query: $iri")
      }

  def isInSchema(iri: QueryIri, schema: ApiV2Schema): Boolean = iri match {
    case entity: QueriedEntity       => entity.schema == schema
    case _: DataIri | _: ExternalIri => true
  }

  def toApiRef(iri: QueryIri): Option[ApiRef] = iri match {
    case entity: QueriedEntity    => Some(entity.apiIri)
    case externalIri: ExternalIri => Some(externalIri)
    case _: DataIri               => None
  }

  def isInSchema(iri: ApiRef, schema: ApiV2Schema): Boolean = iri match {
    case apiIri: ApiIri => apiIri.schema == schema
    case _: ExternalIri => true
  }
}

object SparqlIri {
  def from(projectIri: ProjectIri): Either[String, SparqlIri] =
    DataIri.from(projectIri.value).orElse(IndividualIri.from(projectIri.value))

  def from(iri: QueryIri, translate: QueriedEntity => DefinitionIri): SparqlIri = iri match {
    case entity: QueriedEntity    => translate(entity)
    case dataIri: DataIri         => dataIri
    case externalIri: ExternalIri => externalIri
  }
}
