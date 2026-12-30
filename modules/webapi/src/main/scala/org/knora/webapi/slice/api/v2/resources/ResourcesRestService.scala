/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.resources

import sttp.model.MediaType
import zio.*

import scala.language.strictEquality

import dsp.errors.BadRequestException
import org.knora.webapi.responders.v2.ResourcesResponderV2
import org.knora.webapi.responders.v2.SearchResponderV2
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.api.v2.GraphDirection
import org.knora.webapi.slice.api.v2.IriDto
import org.knora.webapi.slice.api.v2.StoredXmlServing
import org.knora.webapi.slice.api.v2.VersionDate
import org.knora.webapi.slice.common.ApiComplexV2JsonLdRequestParser
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.KnoraResponseRenderer
import org.knora.webapi.slice.common.api.KnoraResponseRenderer.FormatOptions
import org.knora.webapi.slice.common.api.KnoraResponseRenderer.RenderedResponse
import org.knora.webapi.slice.common.api.ProjectCandidate
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.resources.service.ReadResourcesService

final case class ResourcesRestService(
  private val auth: AuthorizationRestService,
  private val resourcesService: ResourcesResponderV2,
  private val searchService: SearchResponderV2,
  private val requestIris: RequestIris,
  private val requestParser: ApiComplexV2JsonLdRequestParser,
  private val renderer: KnoraResponseRenderer,
  private val readResources: ReadResourcesService,
  private val storedXmlServing: StoredXmlServing,
) {
  def getResourcesIiifManifest(user: User)(
    resourceIri: IriDto,
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] =
    for {
      resIri   <- parseResourceIri(resourceIri)
      result   <- resourcesService.getIiifManifestV2(resIri, user)
      response <- renderer.render(result, formatOptions)
    } yield response

  def getResourcesPreview(user: User)(
    resourceIris: List[String],
    formatOptions: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] =
    for {
      resIris  <- ZIO.foreach(resourceIris)(parseResourceIri)
      response <- readResources
                    .getResourcePreviewWithDeletedResource(resIris, withDeleted = true, formatOptions.schema, user)
                    .flatMap(renderer.render(_, formatOptions))
    } yield response

  def getResourcesProjectHistoryEvents(
    user: User,
  )(projectIri: ProjectIri, formatOptions: FormatOptions): Task[(RenderedResponse, MediaType)] =
    resourcesService
      .getProjectResourceHistoryEvents(projectIri, user)
      .flatMap(renderer.render(_, formatOptions))

  def getResourcesHistoryEvents(
    user: User,
  )(resourceIri: IriDto, formatOptions: FormatOptions): Task[(RenderedResponse, MediaType)] =
    for {
      resIri   <- parseResourceIri(resourceIri)
      result   <- resourcesService.getResourceHistoryEvents(resIri, user)
      response <- renderer.render(result, formatOptions)
    } yield response

  def searchResourcesByProjectAndClass(user: User)(
    resourceClass: IriDto,
    orderByProperty: Option[IriDto],
    page: Int,
    projectIri: ProjectIri,
    format: FormatOptions,
  ): Task[(RenderedResponse, MediaType)] = for {
    resourceClass <- ZIO.fromEither(requestedClass(resourceClass.value)).mapError(BadRequestException.apply)
    order         <- ZIO
               .foreach(orderByProperty)(it => ZIO.fromEither(requestedProperty(it.value)))
               .mapError(BadRequestException.apply)
    readOptions = storedXmlServing(format)
    result     <-
      searchService.searchResourcesByProjectAndClassV2(
        projectIri,
        resourceClass,
        order,
        page,
        readOptions.schemaRendering,
        user,
      )
    response <- renderer.render(result, format)
  } yield response

  def getResourceHistory(user: User)(
    resourceIri: IriDto,
    formatOptions: FormatOptions,
    startDate: Option[VersionDate],
    endDate: Option[VersionDate],
  ): Task[(RenderedResponse, MediaType)] =
    for {
      resIri   <- parseResourceIri(resourceIri)
      result   <- resourcesService.getResourceHistory(resIri, startDate, endDate, user)
      response <- renderer.render(result, formatOptions)
    } yield response

  def getResources(user: User)(
    resourceIris: List[String],
    formatOptions: FormatOptions,
    versionDate: Option[VersionDate],
  ): Task[(RenderedResponse, MediaType)] =
    for {
      resIris  <- ZIO.foreach(resourceIris)(parseResourceIri)
      response <- readAndRender(resIris, versionDate, formatOptions, user)
    } yield response

  def getResourcesBatch(user: User)(
    request: ResourcesBatchRequest,
    formatOptions: FormatOptions,
    versionDate: Option[VersionDate],
  ): Task[(RenderedResponse, MediaType)] =
    // Batch size (1..max-batch-size) and non-emptiness are enforced at the request boundary by the
    // Tapir schema on ResourcesBatchRequest.
    for {
      resIris  <- ZIO.foreach(request.resourceIris)(parseResourceIri).map(_.distinct)
      response <- readAndRender(resIris, versionDate, formatOptions, user)
    } yield response

  /**
   * Shared read-and-render used by both the single/multi GET and the batch POST, so
   *  the two endpoints stay behaviourally in lock-step.
   */
  private def readAndRender(
    resourceIris: List[ResourceIri],
    versionDate: Option[VersionDate],
    formatOptions: FormatOptions,
    user: User,
  ): Task[(RenderedResponse, MediaType)] = {
    val readOptions = storedXmlServing(formatOptions)
    readResources
      .getResourcesWithDeletedResource(
        resourceIris,
        propertyIri = None,
        valueUuid = None,
        versionDate,
        withDeleted = true,
        showDeletedValues = false,
        readOptions.schema,
        readOptions.rendering,
        user,
      )
      .flatMap(renderer.render(_, formatOptions))
  }

  def getResourcesGraph(user: User)(
    resourceIri: IriDto,
    formatOptions: FormatOptions,
    depth: Int,
    direction: GraphDirection,
    excludeProperty: Option[IriDto],
  ): Task[(RenderedResponse, MediaType)] = for {
    excludeProperty <-
      ZIO
        .foreach(excludeProperty)(it => ZIO.fromEither(requestIris.propertyRef(it.value)))
        .mapError(BadRequestException.apply)
    resIri   <- parseResourceIri(resourceIri)
    result   <- resourcesService.getGraphDataResponseV2(resIri, depth, direction, excludeProperty, user)
    response <- renderer.render(result, formatOptions)
  } yield response

  def getResourceAsTeiV2(user: User)(
    resourceIri: IriDto,
    mappingIri: Option[IriDto],
    textProperty: IriDto,
    gravsearchTemplateIri: Option[IriDto],
    headerXSLTIri: Option[IriDto],
  ) = for {
    textProp           <- ZIO.fromEither(requestIris.propertyRef(textProperty.value)).mapError(BadRequestException.apply)
    resIri             <- parseResourceIri(resourceIri)
    mapping             = mappingIri.map(_.value)
    gravsearchTemplate <- ZIO.foreach(gravsearchTemplateIri)(parseResourceIri)
    headerXslt          = headerXSLTIri.map(_.value)
    result             <- resourcesService.getResourceAsTeiV2(resIri, textProp, mapping, gravsearchTemplate, headerXslt, user)
  } yield (result.toXML, MediaType.ApplicationXml)

  def eraseResource(
    candidate: ProjectCandidate,
  )(formatOptions: FormatOptions, jsonLd: String): Task[(RenderedResponse, MediaType)] =
    for {
      uuid         <- Random.nextUUID
      eraseRequest <- requestParser.eraseResourceRequestV2(jsonLd, uuid).mapError(BadRequestException.apply)
      grant        <- auth.authorizeProjectAdminByShortcode(candidate, eraseRequest.resourceIri.shortcode)
      result       <- resourcesService.eraseResourceV2(eraseRequest, grant)
      response     <- renderer.render(result, formatOptions)
    } yield response

  def canDeleteResource(user: User)(formatOptions: FormatOptions, jsonLd: String): Task[(RenderedResponse, MediaType)] =
    for {
      uuid         <- Random.nextUUID
      eraseRequest <- requestParser
                        .deleteOrEraseResourceRequestV2(jsonLd, user, uuid)
                        .mapError(BadRequestException.apply)
      result   <- resourcesService.canDeleteResource(eraseRequest)
      response <- renderer.render(result, formatOptions)
    } yield response

  def deleteResource(user: User)(formatOptions: FormatOptions, jsonLd: String): Task[(RenderedResponse, MediaType)] =
    for {
      uuid         <- Random.nextUUID
      eraseRequest <- requestParser
                        .deleteOrEraseResourceRequestV2(jsonLd, user, uuid)
                        .mapError(BadRequestException.apply)
      result   <- resourcesService.markResourceAsDeletedV2(eraseRequest)
      response <- renderer.render(result, formatOptions)
    } yield response

  def createResource(user: User)(formatOptions: FormatOptions, jsonLd: String): Task[(RenderedResponse, MediaType)] =
    for {
      uuid          <- Random.nextUUID
      createRequest <- requestParser.createResourceRequestV2(jsonLd, user, uuid).mapError(BadRequestException.apply)
      result        <- resourcesService.createResource(createRequest)
      response      <- renderer.render(result, formatOptions)
    } yield response

  def updateResourceMetadata(
    user: User,
  )(formatOptions: FormatOptions, jsonLd: String): Task[(RenderedResponse, MediaType)] =
    for {
      uuid         <- Random.nextUUID
      eraseRequest <- requestParser
                        .updateResourceMetadataRequestV2(jsonLd, user, uuid)
                        .mapError(BadRequestException.apply)
      result   <- resourcesService.updateResourceMetadataV2(eraseRequest)
      response <- renderer.render(result, formatOptions)
    } yield response

  def updateResourceAuthorship(
    user: User,
  )(formatOptions: FormatOptions, jsonLd: String): Task[(RenderedResponse, MediaType)] =
    for {
      uuid    <- Random.nextUUID
      request <- requestParser
                   .updateResourceAuthorshipRequestV2(jsonLd, user, uuid)
                   .mapError(BadRequestException.apply)
      result   <- resourcesService.updateResourceAuthorshipV2(request)
      response <- renderer.render(result, formatOptions)
    } yield response

  private def requestedClass(iri: String): Either[String, ClassIri] =
    requestIris.classRef(iri).flatMap {
      case classIri: ClassIri    => Right(classIri)
      case external: ExternalIri => Left(notOurs(external))
    }

  private def requestedProperty(iri: String): Either[String, PropertyIri] =
    requestIris.propertyRef(iri).flatMap {
      case propertyIri: PropertyIri => Right(propertyIri)
      case external: ExternalIri    => Left(notOurs(external))
    }

  private def notOurs(iri: ExternalIri): String = s"Some requested entities are not Knora entities: $iri"

  private def parseResourceIri(iri: String): IO[BadRequestException, ResourceIri] =
    ZIO.fromEither(ResourceIri.from(iri)).mapError(BadRequestException.apply)

  private def parseResourceIri(iri: IriDto): IO[BadRequestException, ResourceIri] = parseResourceIri(iri.value)
}

object ResourcesRestService {
  private[resources] val layer = ZLayer.derive[ResourcesRestService]
}
