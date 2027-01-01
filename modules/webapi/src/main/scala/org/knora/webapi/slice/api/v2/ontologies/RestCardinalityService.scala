/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.ontologies

import zio.IO
import zio.Task
import zio.ZIO
import zio.ZLayer

import scala.language.strictEquality

import dsp.errors.BadRequestException.invalidQueryParamValue
import dsp.errors.NotFoundException
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex.KnoraApiV2PrefixExpansion
import org.knora.webapi.messages.util.rdf.JsonLDArray
import org.knora.webapi.messages.util.rdf.JsonLDObject
import org.knora.webapi.messages.util.rdf.JsonLDString
import org.knora.webapi.messages.v2.responder.CanDoResponseV2
import org.knora.webapi.responders.v2.ontology.OntologyHelpers
import org.knora.webapi.slice.api.v2.ontologies.RestCardinalityService.classIriKey
import org.knora.webapi.slice.api.v2.ontologies.RestCardinalityService.newCardinalityKey
import org.knora.webapi.slice.api.v2.ontologies.RestCardinalityService.propertyIriKey
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.ProjectAdminGrant
import org.knora.webapi.slice.common.api.ProjectCandidate
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.ontology.domain.model.Cardinality
import org.knora.webapi.slice.ontology.domain.service.CardinalityService
import org.knora.webapi.slice.ontology.domain.service.ChangeCardinalityCheckResult.CanSetCardinalityCheckResult
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo

final class RestCardinalityService(
  auth: AuthorizationRestService,
  cardinalityService: CardinalityService,
  converter: DefinitionIriConverter,
  iris: RequestIris,
  ontologyRepo: OntologyRepo,
) {

  private val canSetResponsePrefix: String = s"${KnoraApiV2PrefixExpansion}canSetCardinality"

  private def authorizeForClass(candidate: ProjectCandidate, classIri: ClassIri): Task[ProjectAdminGrant] =
    for {
      _    <- OntologyHelpers.checkOntologyIriForUpdate(classIri.ontologyIri)
      onto <- ontologyRepo
                .findById(classIri.ontologyIri)
                .someOrFail(NotFoundException.notfound(classIri.ontologyIri))
      projectIri <- ZIO
                      .fromOption(onto.projectIri)
                      .orElseFail(NotFoundException.notfound(onto.ontologyIri))
      grant <- auth.authorizeProjectAdminById(candidate, projectIri)
    } yield grant

  def canSetCardinality(
    classIri: String,
    propertyIri: String,
    cardinality: String,
    candidate: ProjectCandidate,
  ): Task[CanDoResponseV2] =
    for {
      classIri       <- ZIO.fromEither(iris.ofClass(classIri)).orElseFail(invalidQueryParamValue(classIriKey))
      _              <- authorizeForClass(candidate, classIri)
      newCardinality <- parseCardinality(cardinality).orElseFail(invalidQueryParamValue(newCardinalityKey))
      propertyIri    <-
        ZIO.fromEither(iris.propertyWithSchema(propertyIri)).mapBoth(_ => invalidQueryParamValue(propertyIriKey), _._1)
      result <- cardinalityService.canSetCardinality(classIri, propertyIri, newCardinality)
    } yield toCanDoResponseV2(result)

  private def parseCardinality(cardinality: String): IO[Option[Nothing], Cardinality] =
    ZIO.fromOption(Cardinality.fromString(cardinality))

  private def toCanDoResponseV2(
    result: Either[List[CanSetCardinalityCheckResult.Failure], CanSetCardinalityCheckResult.Success.type],
  ): CanDoResponseV2 = result match {
    case Right(_)       => CanDoResponseV2.yes
    case Left(failures) =>
      CanDoResponseV2.no(
        failures.map(toExternalErrorMessage).mkString(" "),
        JsonLDObject(Map(s"${canSetResponsePrefix}CheckFailure" -> JsonLDArray(failures.map(toExternalContext)))),
      )
  }

  private def toExternalErrorMessage(failure: CanSetCardinalityCheckResult.Failure): String = {
    val externalIris = getExternalIris(failure).mkString(",")
    failure match {
      case _: CanSetCardinalityCheckResult.SubclassCheckFailure =>
        s"${failure.reason} Please fix subclasses first: $externalIris."
      case _: CanSetCardinalityCheckResult.SuperClassCheckFailure =>
        s"${failure.reason} Please fix super-classes first: $externalIris."
      case _: CanSetCardinalityCheckResult.CurrentClassFailure =>
        s"${failure.reason} Please fix cardinalities for class $externalIris first."
      case _ => s"${failure.reason}. Affected IRIs: $externalIris."
    }
  }

  private def getExternalIris(failure: CanSetCardinalityCheckResult.Failure): List[String] =
    failure.affectedClasses.map(converter.write(_, ApiV2Complex).value) ++ failure.affectedInstances.map(_.value)

  private def toExternalContext(failure: CanSetCardinalityCheckResult.Failure): JsonLDObject =
    JsonLDObject(Map(getMessageKeyKey(failure) -> JsonLDArray(getExternalIris(failure).map(iriValue))))

  private def getMessageKeyKey(failure: CanSetCardinalityCheckResult.Failure): String = {
    val middle = failure match {
      case CanSetCardinalityCheckResult.CurrentClassFailure(_, _) => "Persistence"
      case CanSetCardinalityCheckResult.KnoraOntologyCheckFailure => "KnoraOntology"
      case CanSetCardinalityCheckResult.SubclassCheckFailure(_)   => "OntologySubclass"
      case CanSetCardinalityCheckResult.SuperClassCheckFailure(_) => "OntologySuperClass"
      case _                                                      => ""
    }
    s"$canSetResponsePrefix${middle}CheckFailed"
  }

  private def iriValue(iri: String) = JsonLDObject(Map("@id" -> JsonLDString(iri)))
}

object RestCardinalityService {
  val classIriKey: String       = "classIri"
  val propertyIriKey: String    = "propertyIri"
  val newCardinalityKey: String = "newCardinality"

  private[ontologies] val layer = ZLayer.derive[RestCardinalityService]
}
