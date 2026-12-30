/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.ontologies

import sttp.model.MediaType
import zio.*

import scala.annotation.unused
import scala.language.strictEquality

import dsp.errors.BadRequestException
import dsp.errors.NotFoundException
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.OntologySchema
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.responders.v2.OntologyResponderV2
import org.knora.webapi.responders.v2.ontology.OntologyHelpers
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.api.v2.IriDto
import org.knora.webapi.slice.api.v2.ontologies.LastModificationDate
import org.knora.webapi.slice.api.v2.ontologies.OntologyV2RequestParser
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.KnoraResponseRenderer
import org.knora.webapi.slice.common.api.KnoraResponseRenderer.FormatOptions
import org.knora.webapi.slice.common.api.KnoraResponseRenderer.RenderedResponse
import org.knora.webapi.slice.common.api.ProjectAdminGrant
import org.knora.webapi.slice.common.api.ProjectCandidate
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.ontology.api.ApiDefinitionMaker
import org.knora.webapi.slice.ontology.api.ApiOntologyDocument
import org.knora.webapi.slice.ontology.api.ApiOntologyMetadataDocument
import org.knora.webapi.slice.ontology.api.OntologyResponse
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.domain.model.OntologyMetadata
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.domain.service.RequestedEntity

final class OntologiesRestService(
  auth: AuthorizationRestService,
  iris: RequestIris,
  definitionMaker: ApiDefinitionMaker,
  ontologiesRepo: OntologyRepo,
  ontologyResponder: OntologyResponderV2,
  ontologyCacheHelpers: OntologyCacheHelpers,
  restCardinalityService: RestCardinalityService,
  requestParser: OntologyV2RequestParser,
  renderer: KnoraResponseRenderer,
  sf: StringFormatter,
  appConfig: AppConfig,
) {

  def dereferenceOntologyIri(user: User)(
    @unused ignored: List[String],
    allLanguages: Boolean,
    formatOptions: FormatOptions,
    serverUri: sttp.model.Uri,
  ): Task[(RenderedResponse, MediaType)] = {
    val urlPath = serverUri.pathToString
    for {
      iri <- if (sf.isBuiltInApiV2OntologyUrlPath(urlPath)) {
               ZIO.succeed(OntologyConstants.KnoraApi.ApiOntologyHostname + urlPath)
             } else if (sf.isProjectSpecificApiV2OntologyUrlPath(urlPath)) {
               ZIO.succeed("http://" + appConfig.knoraApi.externalOntologyIriHostAndPort + urlPath)
             } else {
               ZIO.fail(BadRequestException(s"Invalid or unknown URL path for external ontology: $urlPath"))
             }
      requested                  <- ZIO.fromEither(iris.ontologyWithSchema(iri)).mapError(BadRequestException.apply)
      ontologyIriAndSchema       <- withApiSchema(requested, s"Invalid external ontology IRI: ${serverUri.toString}")
      (ontologyIri, targetSchema) = ontologyIriAndSchema
      result                     <- ontologyResponder.getWholeOntology(ontologyIri, targetSchema, userLang(allLanguages, user))
      response                   <- renderDefinitions(result, formatOptions.copy(schema = targetSchema))
    } yield response
  }

  def changeOntologyMetadata(candidate: ProjectCandidate)(
    jsonLd: String,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    uuid   <- Random.nextUUID
    req    <- requestParser.changeOntologyMetadataRequestV2(jsonLd, uuid).mapError(BadRequestException.apply)
    grant  <- authorizeForOntology(candidate, req.ontologyIri)
    result <- ontologyResponder.changeOntologyMetadata(
                req.ontologyIri,
                req.label,
                req.comment,
                req.lastModificationDate,
                uuid,
                grant,
              )
    response <- renderMetadata(Set(result), formatOptions)
  } yield response

  def getOntologyMetadataByProjectOption(
    projectIri: Option[ProjectIri],
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] =
    getOntologyMetadataBy(projectIri.toSet, formatOptions)

  def getOntologyMetadataByProjects(
    projectIris: List[String],
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = ZIO
    .foreach(projectIris.toSet)(iri => ZIO.fromEither(ProjectIri.from(iri)).mapError(BadRequestException.apply))
    .flatMap(projectIris => getOntologyMetadataBy(projectIris, formatOptions))

  private def getOntologyMetadataBy(projectIris: Set[ProjectIri], formatOptions: FormatOptions) = for {
    result   <- ontologyResponder.getOntologyMetadataForProjects(projectIris)
    response <- renderMetadata(result, formatOptions)
  } yield response

  def getOntologyEntities(user: User)(
    ontologyIriDto: IriDto,
    allLanguages: Boolean,
    opts: FormatOptions,
  ): Task[(String, MediaType)] = for {
    requested                  <- ZIO.fromEither(iris.ontologyWithSchema(ontologyIriDto.value)).mapError(BadRequestException.apply)
    invalid                     = s"Invalid external ontology IRI: ${ontologyIriDto.value}"
    ontologyIriAndSchema       <- withApiSchema(requested, invalid)
    (ontologyIri, targetSchema) = ontologyIriAndSchema
    _                          <- ZIO.fail(BadRequestException(invalid)).when(iris.hasInternalOntologyName(ontologyIriDto.value))
    result                     <- ontologyResponder.getWholeOntology(ontologyIri, targetSchema, userLang(allLanguages, user))
    response                    = ApiOntologyDocument(definitionMaker.makeOntology(result, targetSchema))
                 .format(opts.copy(schema = targetSchema), appConfig)(using sf)
  } yield (response, MediaType("application", "ld+json"))

  def createClass(candidate: ProjectCandidate)(
    jsonLd: String,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    uuid      <- Random.nextUUID
    createReq <- requestParser.createClassRequestV2(jsonLd, uuid).mapError(BadRequestException.apply)
    grant     <- authorizeForOntology(candidate, createReq.classDefinition.classIri.ontologyIri)
    result    <- ontologyResponder.createClass(createReq, grant)
    response  <- renderDefinitions(result, formatOptions)
  } yield response

  def changeClassLabelsOrComments(candidate: ProjectCandidate)(
    jsonLd: String,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    uuid      <- Random.nextUUID
    updateReq <- requestParser.changeClassLabelsOrCommentsRequestV2(jsonLd, uuid).mapError(BadRequestException.apply)
    grant     <- authorizeForOntology(candidate, updateReq.classIri.ontologyIri)
    result    <- ontologyResponder.changeClassLabelsOrComments(updateReq, grant)
    response  <- renderDefinitions(result, formatOptions)
  } yield response

  def deleteClassComment(candidate: ProjectCandidate)(
    classIri: IriDto,
    lastModificationDate: LastModificationDate,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    classIri <- ZIO.fromEither(iris.ofClass(classIri.value)).mapError(BadRequestException.apply)
    grant    <- authorizeForOntology(candidate, classIri.ontologyIri)
    uuid     <- Random.nextUUID
    result   <- ontologyResponder.deleteClassComment(classIri, lastModificationDate, uuid, grant)
    response <- renderDefinitions(result, formatOptions)
  } yield response

  def addCardinalities(candidate: ProjectCandidate)(
    jsonLd: String,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    uuid      <- Random.nextUUID
    createReq <- requestParser.addCardinalitiesToClassRequestV2(jsonLd, uuid).mapError(BadRequestException.apply)
    grant     <- authorizeForOntology(candidate, createReq.classDefinition.classIri.ontologyIri)
    result    <- ontologyResponder.addCardinalitiesToClass(createReq, grant)
    response  <- renderDefinitions(result, formatOptions)
  } yield response

  def canSetCardinality(
    candidate: ProjectCandidate,
  )(
    classIri: IriDto,
    propertyIri: IriDto,
    newCardinality: String,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    result   <- restCardinalityService.canSetCardinality(classIri.value, propertyIri.value, newCardinality, candidate)
    response <- renderer.render(result, formatOptions)
  } yield response

  def replaceCardinalities(
    candidate: ProjectCandidate,
  )(jsonLd: String, formatOptions: FormatOptions): Task[(RenderedResponse, MediaType)] = for {
    uuid      <- Random.nextUUID
    updateReq <- requestParser.replaceClassCardinalitiesRequestV2(jsonLd, uuid).mapError(BadRequestException.apply)
    grant     <- authorizeForOntology(candidate, updateReq.classDefinition.classIri.ontologyIri)
    result    <- ontologyResponder.replaceClassCardinalities(updateReq, grant)
    response  <- renderDefinitions(result, formatOptions)
  } yield response

  def canDeleteCardinalitiesFromClass(
    candidate: ProjectCandidate,
  )(jsonLd: String, formatOptions: FormatOptions): Task[(RenderedResponse, MediaType)] = for {
    uuid      <- Random.nextUUID
    updateReq <-
      requestParser.canDeleteCardinalitiesFromClassRequestV2(jsonLd, uuid).mapError(BadRequestException.apply)
    grant    <- authorizeForOntology(candidate, updateReq.classDefinition.classIri.ontologyIri)
    result   <- ontologyResponder.canDeleteCardinalitiesFromClass(updateReq, grant)
    response <- renderer.render(result, formatOptions)
  } yield response

  def deleteCardinalitiesFromClass(
    candidate: ProjectCandidate,
  )(jsonLd: String, formatOptions: FormatOptions): Task[(RenderedResponse, MediaType)] = for {
    uuid      <- Random.nextUUID
    updateReq <- requestParser.deleteCardinalitiesFromClassRequestV2(jsonLd, uuid).mapError(BadRequestException.apply)
    grant     <- authorizeForOntology(candidate, updateReq.classDefinition.classIri.ontologyIri)
    result    <- ontologyResponder.deleteCardinalitiesFromClass(updateReq, grant)
    response  <- renderDefinitions(result, formatOptions)
  } yield response

  def changeGuiOrder(
    candidate: ProjectCandidate,
  )(jsonLd: String, formatOptions: FormatOptions): Task[(RenderedResponse, MediaType)] =
    for {
      uuid      <- Random.nextUUID
      updateReq <- requestParser.changeGuiOrderRequestV2(jsonLd, uuid).mapError(BadRequestException.apply)
      grant     <- authorizeForOntology(candidate, updateReq.classDefinition.classIri.ontologyIri)
      result    <- ontologyResponder.changeGuiOrder(updateReq, grant)
      response  <- renderDefinitions(result, formatOptions)
    } yield response

  def findClassByIri(user: User)(
    classIriDto: IriDto,
    allLanguages: Boolean,
    formatOptions: FormatOptions,
  ) = for {
    requested          <- ZIO.fromEither(iris.classWithSchema(classIriDto.value)).mapError(BadRequestException.apply)
    iriAndSchema       <- withApiSchema(requested, s"Class IRI must have an API V2 schema: $classIriDto")
    (entityIri, schema) = iriAndSchema
    result             <- ontologyCacheHelpers.getClassDefinitions(
                Set(RequestedEntity(entityIri.ontologyIri, entityIri.name, Some(ApiIri(classIriDto.value, schema)))),
                allLanguages,
                user,
              )
    response <- renderDefinitions(result, formatOptions.copy(schema = schema))
  } yield response

  def canDeleteClass(user: User)(
    resourceClassIri: IriDto,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    classIri <- ZIO.fromEither(iris.complexClass(resourceClassIri.value)).mapError(BadRequestException.apply)
    result   <- ontologyResponder.canDeleteClass(classIri, user)
    response <- renderer.render(result, formatOptions)
  } yield response

  def deleteClass(candidate: ProjectCandidate)(
    resourceClassIri: IriDto,
    lastModificationDate: LastModificationDate,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    classIri <-
      ZIO
        .fromEither(iris.complexClass(resourceClassIri.value))
        .mapError(BadRequestException.apply)
    grant    <- authorizeForOntology(candidate, classIri.ontologyIri)
    uuid     <- Random.nextUUID
    result   <- ontologyResponder.deleteClass(classIri, lastModificationDate.value, uuid, grant)
    response <- renderMetadata(Set(result), formatOptions)
  } yield response

  def deleteOntologyComment(candidate: ProjectCandidate)(
    ontologyIri: IriDto,
    lastModificationDate: LastModificationDate,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    uuid        <- Random.nextUUID
    ontologyIri <- ZIO
                     .fromEither(iris.complexOntology(ontologyIri.value))
                     .mapError(BadRequestException.apply)
    grant    <- authorizeForOntology(candidate, ontologyIri)
    result   <- ontologyResponder.deleteOntologyComment(ontologyIri, lastModificationDate.value, uuid, grant)
    response <- renderMetadata(Set(result), formatOptions)
  } yield response

  def createProperty(candidate: ProjectCandidate)(
    jsonLd: String,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    uuid      <- Random.nextUUID
    createReq <- requestParser.createPropertyRequestV2(jsonLd, uuid).mapError(BadRequestException.apply)
    grant     <- authorizeForOntology(
               candidate,
               createReq.propertyDefinition.propertyIri.ontologyIri,
             )
    result   <- ontologyResponder.createProperty(createReq, grant)
    response <- renderDefinitions(result, formatOptions)
  } yield response

  def changePropertyLabelsOrComments(candidate: ProjectCandidate)(
    jsonLd: String,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    uuid      <- Random.nextUUID
    updateReq <- requestParser.changePropertyLabelsOrCommentsRequestV2(jsonLd, uuid).mapError(BadRequestException.apply)
    grant     <- authorizeForOntology(candidate, updateReq.propertyIri.ontologyIri)
    result    <- ontologyResponder.changePropertyLabelsOrComments(updateReq, grant)
    response  <- renderDefinitions(result, formatOptions)
  } yield response

  def deletePropertyComment(candidate: ProjectCandidate)(
    propertyIri: IriDto,
    lastModificationDate: LastModificationDate,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    propertyIri <- ZIO.fromEither(iris.property(propertyIri.value)).mapError(BadRequestException.apply)
    grant       <- authorizeForOntology(candidate, propertyIri.ontologyIri)
    uuid        <- Random.nextUUID
    result      <- ontologyResponder.deletePropertyComment(propertyIri, lastModificationDate, uuid, grant)
    response    <- renderDefinitions(result, formatOptions)
  } yield response

  def changePropertyGuiElement(
    candidate: ProjectCandidate,
  )(jsonLd: String, formatOptions: FormatOptions): Task[(RenderedResponse, MediaType)] = for {
    uuid      <- Random.nextUUID
    updateReq <- requestParser.changePropertyGuiElementRequest(jsonLd, uuid).mapError(BadRequestException.apply)
    grant     <- authorizeForOntology(candidate, updateReq.propertyIri.ontologyIri)
    result    <- ontologyResponder.changePropertyGuiElement(updateReq, grant)
    response  <- renderDefinitions(result, formatOptions)
  } yield response

  def findPropertyByIri(user: User)(
    propertyIri: IriDto,
    allLanguages: Boolean,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    requested          <- ZIO.fromEither(iris.propertyWithSchema(propertyIri.value)).mapError(BadRequestException.apply)
    iriAndSchema       <- withApiSchema(requested, s"Property IRI must have an API V2 schema: $propertyIri")
    (entityIri, schema) = iriAndSchema
    result             <- ontologyCacheHelpers.getPropertyDefinitions(
                Set(RequestedEntity(entityIri.ontologyIri, entityIri.name, Some(ApiIri(propertyIri.value, schema)))),
                allLanguages,
                user,
              )
    response <- renderDefinitions(result, formatOptions.copy(schema = schema))
  } yield response

  def canDeleteProperty(
    user: User,
  )(propertyIri: IriDto, formatOptions: FormatOptions): Task[(RenderedResponse, MediaType)] = for {
    propertyIri <- ZIO.fromEither(iris.property(propertyIri.value)).mapError(BadRequestException.apply)
    result      <- ontologyResponder.canDeleteProperty(propertyIri, user)
    response    <- renderer.render(result, formatOptions)
  } yield response

  def deleteProperty(candidate: ProjectCandidate)(
    propertyIri: IriDto,
    formatOptions: FormatOptions,
    lastModificationDate: LastModificationDate,
  ): Task[(RenderedResponse, MediaType)] = for {
    propertyIri <- ZIO.fromEither(iris.property(propertyIri.value)).mapError(BadRequestException.apply)
    grant       <- authorizeForOntology(candidate, propertyIri.ontologyIri)
    uuid        <- Random.nextUUID
    result      <- ontologyResponder.deleteProperty(propertyIri, lastModificationDate.value, uuid, grant)
    response    <- renderMetadata(Set(result), formatOptions)
  } yield response

  def createOntology(candidate: ProjectCandidate)(
    jsonLd: String,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] =
    for {
      uuid      <- Random.nextUUID
      createReq <- requestParser.createOntologyRequestV2(jsonLd, uuid).mapError(BadRequestException.apply)
      grant     <- auth.authorizeProjectAdminById(candidate, createReq.projectIri)
      result    <- ontologyResponder.createOntology(createReq, grant)
      response  <- renderMetadata(Set(result), formatOptions)
    } yield response

  def deleteOntology(candidate: ProjectCandidate)(
    ontologyIri: IriDto,
    formatOptions: FormatOptions,
    lastModificationDate: LastModificationDate,
  ): Task[(RenderedResponse, MediaType)] = for {
    onto       <- ensureOntologyExists(ontologyIri)
    projectIri <- ZIO
                    .fromOption(onto.projectIri)
                    .orElseFail(NotFoundException.notfound(onto.ontologyIri))
    grant    <- auth.authorizeProjectAdminById(candidate, projectIri)
    uuid     <- Random.nextUUID
    result   <- ontologyResponder.deleteOntology(onto.ontologyIri, lastModificationDate.value, uuid, grant)
    response <- renderer.render(result, formatOptions)
  } yield response

  def canDeleteOntology(
    user: User,
  )(ontologyIri: IriDto, formatOptions: FormatOptions): Task[(RenderedResponse, MediaType)] = for {
    ontologyIri <- asOntologyIri(ontologyIri)
    result      <- ontologyResponder.canDeleteOntology(ontologyIri, user)
    response    <- renderer.render(result, formatOptions)
  } yield response

  private def renderDefinitions(result: OntologyResponse, options: FormatOptions): Task[(RenderedResponse, MediaType)] =
    renderer.render(ApiOntologyDocument(definitionMaker.makeOntology(result, options.schema)), options)

  private def renderMetadata(
    result: Set[OntologyMetadata],
    options: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] =
    renderer.render(
      ApiOntologyMetadataDocument(options.schema, result.toSeq.map(definitionMaker.makeMetadata(_, options.schema))),
      options,
    )

  private def withApiSchema[A](
    requested: (A, OntologySchema),
    message: String,
  ): IO[BadRequestException, (A, ApiV2Schema)] = requested match {
    case (iri, schema: ApiV2Schema) => ZIO.succeed((iri, schema))
    case _                          => ZIO.fail(BadRequestException(message))
  }

  private def userLang(allLanguages: Boolean, user: User): Option[String] = Option.unless(allLanguages)(user.lang)

  private def ensureOntologyExists(ontologyIri: IriDto): Task[Ontology] =
    asOntologyIri(ontologyIri).flatMap(ensureOntologyExists)

  private def ensureOntologyExists(ontologyIri: OntologyIri): Task[Ontology] =
    ontologiesRepo
      .findById(ontologyIri)
      .someOrFail(NotFoundException.notfound(ontologyIri))

  private def authorizeForOntology(candidate: ProjectCandidate, ontologyIri: OntologyIri): Task[ProjectAdminGrant] =
    for {
      _          <- OntologyHelpers.checkOntologyIriForUpdate(ontologyIri)
      onto       <- ensureOntologyExists(ontologyIri)
      projectIri <- ZIO
                      .fromOption(onto.projectIri)
                      .orElseFail(NotFoundException.notfound(onto.ontologyIri))
      grant <- auth.authorizeProjectAdminById(candidate, projectIri)
    } yield grant

  private def asOntologyIri(iri: IriDto) = ZIO.fromEither(iris.ontology(iri.value)).mapError(BadRequestException.apply)
}

object OntologiesRestService {
  private[ontologies] val layer = ZLayer.derive[OntologiesRestService]
}
