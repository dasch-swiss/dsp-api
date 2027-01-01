/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import zio.URLayer
import zio.ZLayer

import scala.language.strictEquality
import scala.util.matching.Regex

import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.InternalSchema
import org.knora.webapi.OntologySchema
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.OntologyConstants.BuiltInOntologyLabels
import org.knora.webapi.messages.OntologyConstants.CorrespondingIris
import org.knora.webapi.messages.OntologyConstants.KnoraApi
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Simple
import org.knora.webapi.messages.XmlPatterns
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ApiRef
import org.knora.webapi.slice.common.iri.DefinitionIri
import org.knora.webapi.slice.common.iri.DefinitionRef
import org.knora.webapi.slice.common.iri.EntityIri
import org.knora.webapi.slice.common.iri.EntityName
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.IriParts
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.OntologyOwner

enum ReadIri {
  case Ontology(iri: OntologyIri, schema: OntologySchema)
  case Entity(ontologyIri: OntologyIri, name: EntityName, schema: OntologySchema)
  case External(iri: ExternalIri)
}

final class DefinitionIriConverter(projectOntologiesHost: String) {

  def read(iri: String): Either[String, ReadIri] = {
    val parts = IriParts.of(iri)
    parts.host match {
      case IriParts.InternalHost =>
        DefinitionIri.fromInternal(parts).map((ontologyIri, name) => readIri(ontologyIri, name, InternalSchema))
      case IriParts.CentralApiHost | `projectOntologiesHost` => readApiIri(parts).left.map(parts.invalid)
      case _                                                 => ExternalIri.from(iri).map(ReadIri.External(_))
    }
  }

  def write(iri: DefinitionRef, schema: ApiV2Schema): ApiRef = iri match {
    case externalIri: ExternalIri => externalIri
    case ontologyIri: OntologyIri => ApiIri(writeOntology(ontologyIri, schema), schema)
    case entityIri: EntityIri     =>
      DefinitionIriConverter.renamedInApi
        .getOrElse(
          (schema, entityIri.value),
          ApiIri(writeEntity(entityIri.ontologyIri, entityIri.name, schema), schema),
        )
  }

  def ontologyAtUrlPath(urlPath: String): Option[String] = urlPath match {
    case DefinitionIriConverter.OntologyUrlPath(name) if BuiltInOntologyLabels.contains(name) =>
      Some(s"${KnoraApi.ApiOntologyHostname}$urlPath")
    case DefinitionIriConverter.OntologyUrlPath(_) => Some(s"http://$projectOntologiesHost$urlPath")
    case _                                         => None
  }

  private def readApiIri(parts: IriParts): Either[String, ReadIri] =
    for {
      path             <- parts.ontologyPath
      schemaAndPath    <- splitSchema(path)
      (schema, ownPath) = schemaAndPath
      ontologyIri      <- OntologyIri.fromPath(ownPath, _.asInternal)
      _                <- checkHost(parts.host, ontologyIri.owner)
      name             <- parts.entityName
    } yield name
      .flatMap(it => DefinitionIriConverter.renamedEntities.get(writeEntity(ontologyIri, it, schema)))
      .fold(readIri(ontologyIri, name, schema))((renamedOntologyIri, renamed) =>
        readIri(renamedOntologyIri, renamed, schema),
      )

  private def readIri(ontologyIri: OntologyIri, name: Option[EntityName], schema: OntologySchema): ReadIri =
    name.fold(ReadIri.Ontology(ontologyIri, schema))(ReadIri.Entity(ontologyIri, _, schema))

  private def splitSchema(path: List[String]): Either[String, (ApiV2Schema, List[String])] = path match {
    case ownPath :+ "simple" :+ "v2" => Right((ApiV2Simple, ownPath))
    case ownPath :+ "v2"             => Right((ApiV2Complex, ownPath))
    case _                           => Left("the version segment is missing")
  }

  private def checkHost(host: String, owner: OntologyOwner): Either[String, Unit] = owner match {
    case OntologyOwner.Project(_) if host == IriParts.CentralApiHost =>
      Left("a project ontology cannot be on the host of the built-in ontologies")
    case OntologyOwner.BuiltIn if !IriParts.ReservedHosts.contains(host) =>
      Left("a built-in ontology cannot be on the host of the project ontologies")
    case _ => Right(())
  }

  private def writeEntity(ontologyIri: OntologyIri, name: EntityName, schema: ApiV2Schema): String =
    s"${writeOntology(ontologyIri, schema)}#$name"

  private def writeOntology(iri: OntologyIri, schema: ApiV2Schema): String = {
    val start = iri.owner match {
      case OntologyOwner.BuiltIn            => KnoraApi.ApiOntologyStart
      case OntologyOwner.Project(shortcode) => s"http://$projectOntologiesHost/ontology/$shortcode/"
    }
    val versionSegment = schema match {
      case ApiV2Simple  => KnoraApiV2Simple.VersionSegment
      case ApiV2Complex => KnoraApiV2Complex.VersionSegment
    }
    s"$start${iri.name.asExternal}$versionSegment"
  }
}

object DefinitionIriConverter {
  def of(config: AppConfig): DefinitionIriConverter =
    DefinitionIriConverter(config.knoraApi.externalOntologyIriHostAndPort)

  private val OntologyUrlPath: Regex =
    s"^/ontology/(?:\\p{XDigit}{4}/)?(${XmlPatterns.nCNamePattern})(?:/simple)?/v2$$".r

  private val renamedInApi: Map[(ApiV2Schema, String), ApiRef] = for {
    case ((InternalSchema, schema: ApiV2Schema), renamed) <- CorrespondingIris
    (internalIri, apiIri) <- renamed
    isInApi                = apiIri.startsWith(KnoraApi.ApiOntologyStart)
  } yield (schema, internalIri) -> (if isInApi then ApiIri(apiIri, schema) else ExternalIri.unsafeFrom(apiIri))

  private val renamedEntities: Map[String, (OntologyIri, Option[EntityName])] = for {
    ((_, targetSchema), renamed) <- CorrespondingIris if targetSchema == InternalSchema
    (apiIri, internalIri)        <- renamed
    target                       <- DefinitionIri.fromInternal(IriParts.of(internalIri)).toOption
  } yield apiIri -> target

  val layer: URLayer[AppConfig, DefinitionIriConverter] =
    ZLayer.fromFunction(of(_))
}
