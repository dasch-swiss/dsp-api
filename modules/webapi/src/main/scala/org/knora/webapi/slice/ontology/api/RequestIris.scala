/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.ontology.api

import zio.*

import scala.language.strictEquality

import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.OntologySchema
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.IriParts
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.model.OntologyName
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.ReadIri

final class RequestIris(converter: DefinitionIriConverter) {

  def ontologyWithSchema(iri: String): Either[String, (OntologyIri, OntologySchema)] =
    read(iri).flatMap {
      case ReadIri.Ontology(ontologyIri, schema) => Right((ontologyIri, schema))
      case _                                     => Left(s"<$iri> is not a Knora ontology IRI")
    }

  def ontologyAtUrlPath(urlPath: String): Either[String, (OntologyIri, OntologySchema)] =
    converter
      .ontologyAtUrlPath(urlPath)
      .toRight(s"Invalid or unknown URL path for external ontology: $urlPath")
      .flatMap(ontologyWithSchema)

  def ontology(iri: String): Either[String, OntologyIri] = ontologyWithSchema(iri).map(_._1)

  def hasInternalOntologyName(iri: String): Boolean =
    IriParts.of(iri).ontologyPath.exists(_.exists(segment => OntologyName(segment).isInternal))

  def complexOntology(iri: String): Either[String, OntologyIri] =
    ontologyWithSchema(iri).flatMap((ontologyIri, schema) => onlyComplex(iri, schema).map(_ => ontologyIri))

  def classWithSchema(iri: String): Either[String, (ClassIri, OntologySchema)] =
    entity(iri).map(it => (ClassIri(it.ontologyIri, it.name), it.schema))

  def ofClass(iri: String): Either[String, ClassIri] =
    classWithSchema(iri).flatMap((classIri, schema) => notSimple(iri, schema).map(_ => classIri))

  def complexClass(iri: String): Either[String, ClassIri] =
    complexEntity(iri).map(it => ClassIri(it.ontologyIri, it.name))

  def classRef(iri: String): Either[String, ClassRef] =
    entityOrExternal(iri).map {
      case external: ExternalIri => external
      case it: ReadIri.Entity    => ClassIri(it.ontologyIri, it.name)
    }

  def propertyWithSchema(iri: String): Either[String, (PropertyIri, OntologySchema)] =
    entity(iri).map(it => (PropertyIri(it.ontologyIri, it.name), it.schema))

  def property(iri: String): Either[String, PropertyIri] =
    propertyWithSchema(iri).flatMap((propertyIri, schema) => notSimple(iri, schema).map(_ => propertyIri))

  def complexProperty(iri: String): Either[String, PropertyIri] =
    complexEntity(iri).map(it => PropertyIri(it.ontologyIri, it.name))

  def propertyRef(iri: String): Either[String, PropertyRef] =
    entityOrExternal(iri).map {
      case external: ExternalIri => external
      case it: ReadIri.Entity    => PropertyIri(it.ontologyIri, it.name)
    }

  private def complexEntity(iri: String): Either[String, ReadIri.Entity] =
    entityOrExternal(iri).flatMap {
      case it: ReadIri.Entity => onlyComplex(iri, it.schema).map(_ => it)
      case _: ExternalIri     => Left(notComplex(iri))
    }

  private def entity(iri: String): Either[String, ReadIri.Entity] =
    entityOrExternal(iri).flatMap {
      case it: ReadIri.Entity => Right(it)
      case _: ExternalIri     => Left(notAnEntity(iri))
    }

  private def entityOrExternal(iri: String): Either[String, ReadIri.Entity | ExternalIri] =
    read(iri).flatMap {
      case it: ReadIri.Entity            => Right(it)
      case ReadIri.External(externalIri) => Right(externalIri)
      case _: ReadIri.Ontology           => Left(notAnEntity(iri))
    }

  private def read(iri: String): Either[String, ReadIri] =
    converter.read(iri).left.map(_ => s"Couldn't parse IRI: $iri")

  private def onlyComplex(iri: String, schema: OntologySchema): Either[String, Unit] =
    Either.cond(schema == ApiV2Complex, (), notComplex(iri))

  private def notSimple(iri: String, schema: OntologySchema): Either[String, Unit] =
    Either.cond(schema != ApiV2Simple, (), notComplex(iri))

  private def notComplex(iri: String)  = s"Not an API v2 complex IRI $iri"
  private def notAnEntity(iri: String) = s"<$iri> is not the IRI of a class or property of dsp-api"
}

object RequestIris {
  val layer: URLayer[DefinitionIriConverter, RequestIris] = ZLayer.derive[RequestIris]
}
