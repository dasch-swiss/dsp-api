/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import zio.URLayer
import zio.ZLayer

import scala.language.strictEquality
import scala.util.Try

import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.DefinitionIri
import org.knora.webapi.slice.common.iri.EntityIri
import org.knora.webapi.slice.common.iri.EntityName
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri

final class SmartIriBridge(converter: DefinitionIriConverter, stringFormatter: StringFormatter) {

  def toOntologyIri(iri: SmartIri): Either[String, OntologyIri] =
    converter.read(iri.toString).flatMap {
      case ReadIri.Ontology(ontologyIri, _) => Right(ontologyIri)
      case _                                => Left(s"<$iri> is not the IRI of an ontology of dsp-api")
    }

  def toClassIri(iri: SmartIri): Either[String, ClassIri] = toEntityIri(iri, ClassIri(_, _))

  def toPropertyIri(iri: SmartIri): Either[String, PropertyIri] = toEntityIri(iri, PropertyIri(_, _))

  private def toEntityIri[A <: EntityIri](iri: SmartIri, make: (OntologyIri, EntityName) => A): Either[String, A] =
    converter.read(iri.toString).flatMap {
      case ReadIri.Entity(ontologyIri, name, _) => Right(make(ontologyIri, name))
      case _                                    => Left(s"<$iri> is not the IRI of an ontology entity of dsp-api")
    }

  def toSmartIri(iri: DefinitionIri | ApiIri): SmartIri = stringFormatter.toSmartIri(iri.value)

  def toSmartIri(iri: ExternalIri): Either[String, SmartIri] =
    Try(stringFormatter.toSmartIri(iri.value)).toEither.left.map(_.getMessage)
}

object SmartIriBridge {
  val layer: URLayer[DefinitionIriConverter & StringFormatter, SmartIriBridge] = ZLayer.derive[SmartIriBridge]
}
