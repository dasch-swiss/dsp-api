/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.search

import sttp.model.MediaType
import zio.*

import scala.annotation.unused

import dsp.errors.BadRequestException
import org.knora.webapi.responders.v2.SearchResponderV2
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.api.v2.StoredXmlServing
import org.knora.webapi.slice.api.v2.search.SearchEndpointsInputs.InputIri
import org.knora.webapi.slice.api.v2.search.SearchEndpointsInputs.Offset
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.api.KnoraResponseRenderer
import org.knora.webapi.slice.common.api.KnoraResponseRenderer.FormatOptions
import org.knora.webapi.slice.common.api.KnoraResponseRenderer.RenderedResponse
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.search.SearchTimeoutException
import org.knora.webapi.store.triplestore.api.FusekiAvailability

final class SearchRestService(
  searchResponderV2: SearchResponderV2,
  renderer: KnoraResponseRenderer,
  iriConverter: IriConverter,
  storedXmlServing: StoredXmlServing,
) {

  def searchResourcesByLabelV2(user: User)(
    query: String,
    opts: FormatOptions,
    offset: Offset,
    project: Option[ProjectIri],
    limitByResourceClass: Option[InputIri],
  ): Task[(RenderedResponse, MediaType)] = for {
    resourceClass <- ZIO.foreach(limitByResourceClass.map(_.value))(iri =>
                       iriConverter.asResourceClassIri(iri).mapError(BadRequestException(_)),
                     )
    searchResult <-
      searchResponderV2.searchResourcesByLabelV2(query, offset.value, project, resourceClass, opts.schema, user)
    response <- renderer.render(searchResult, opts)
  } yield response

  def searchResourcesByLabelCountV2(@unused ignored: User)(
    query: String,
    opts: FormatOptions,
    project: Option[ProjectIri],
    limitByResourceClass: Option[InputIri],
  ): Task[(RenderedResponse, MediaType)] = for {
    resourceClass <- ZIO.foreach(limitByResourceClass.map(_.value))(iri =>
                       iriConverter.asResourceClassIri(iri).mapError(BadRequestException(_)),
                     )
    searchResult <-
      searchResponderV2.searchResourcesByLabelCountV2(query, project, resourceClass)
    response <- renderer.render(searchResult, opts)
  } yield response

  def gravsearch(user: User)(
    query: String,
    opts: FormatOptions,
    limitToProject: Option[ProjectIri],
  ): Task[(RenderedResponse, MediaType)] = {
    val readOptions = storedXmlServing(opts)
    for {
      searchResult <- searchResponderV2
                        .gravsearchV2(query, readOptions.schemaRendering, user, limitToProject)
                        .catchSome(translateGravsearchTimeout)
      response <- renderer.render(searchResult, opts)
    } yield response
  }

  def gravsearchCount(user: User)(
    query: String,
    opts: FormatOptions,
    limitToProject: Option[ProjectIri],
  ): Task[(RenderedResponse, MediaType)] = for {
    searchResult <-
      searchResponderV2.gravsearchCountV2(query, user, limitToProject).catchSome(translateGravsearchTimeout)
    response <- renderer.render(searchResult, opts)
  } yield response

  // Translated here, not in the responder, so the responder's other Gravsearch callers keep the store-layer
  // exception. Every Gravsearch method here must apply it; the fulltext methods must not, as SearchResponderV2
  // already translates their timeouts with the fulltext message.
  private val translateGravsearchTimeout: PartialFunction[Throwable, Task[Nothing]] = {
    case FusekiAvailability.SlowQuery(_) =>
      ZIO.fail(SearchTimeoutException(SearchTimeoutException.gravsearchMessage))
  }

  def searchIncomingLinks(user: User)(
    resourceIri: InputIri,
    offset: Offset,
    opts: FormatOptions,
    limitToProject: Option[ProjectIri],
  ): Task[(RenderedResponse, MediaType)] = {
    val readOptions = storedXmlServing(opts)
    for {
      resIri       <- ZIO.fromEither(ResourceIri.from(resourceIri.value)).mapError(BadRequestException(_))
      searchResult <-
        searchResponderV2.searchIncomingLinksV2(
          resIri,
          offset.value,
          readOptions.schemaRendering,
          user,
          limitToProject,
        )
      response <- renderer.render(searchResult, opts)
    } yield response
  }

  def getSearchStillImageRepresentations(user: User)(
    resourceIri: InputIri,
    offset: Offset,
    opts: FormatOptions,
    limitToProject: Option[ProjectIri],
  ): Task[(RenderedResponse, MediaType)] = {
    val readOptions = storedXmlServing(opts)
    for {
      resIri <- ZIO.fromEither(ResourceIri.from(resourceIri.value)).mapError(BadRequestException(_))
      result <- searchResponderV2.searchStillImageRepresentationsV2(
                  resIri,
                  offset.value,
                  readOptions.schemaRendering,
                  user,
                  limitToProject,
                )
      response <- renderer.render(result, opts)
    } yield response
  }

  def getSearchStillImageRepresentationsCount(user: User)(
    resourceIri: InputIri,
    opts: FormatOptions,
    limitToProject: Option[ProjectIri],
  ): Task[(RenderedResponse, MediaType)] =
    for {
      resIri <- ZIO.fromEither(ResourceIri.from(resourceIri.value)).mapError(BadRequestException(_))
      result <- searchResponderV2.searchStillImageRepresentationsCountV2(
                  resIri,
                  user,
                  limitToProject,
                )
      response <- renderer.render(result, opts)
    } yield response

  def searchIncomingRegions(user: User)(
    resourceIri: InputIri,
    offset: Offset,
    opts: FormatOptions,
    limitToProject: Option[ProjectIri],
  ): Task[(RenderedResponse, MediaType)] = {
    val readOptions = storedXmlServing(opts)
    for {
      resIri       <- ZIO.fromEither(ResourceIri.from(resourceIri.value)).mapError(BadRequestException(_))
      searchResult <- searchResponderV2.searchIncomingRegionsV2(
                        resIri,
                        offset.value,
                        readOptions.schemaRendering,
                        user,
                        limitToProject,
                      )
      response <- renderer.render(searchResult, opts)
    } yield response
  }

  def fullTextSearch(user: User)(
    query: RenderedResponse,
    opts: FormatOptions,
    offset: Offset,
    project: Option[ProjectIri],
    resourceClass: Option[InputIri],
    standoffClass: Option[InputIri],
    returnFiles: Boolean,
  ): Task[(RenderedResponse, MediaType)] = {
    val readOptions = storedXmlServing(opts)
    for {
      resourceClass <- ZIO
                         .foreach(resourceClass.map(_.value))(iri =>
                           iriConverter.asResourceClassIri(iri).mapError(BadRequestException(_)),
                         )
      standoffClass <-
        ZIO.foreach(standoffClass.map(_.value))(iriConverter.asSmartIri).mapError(BadRequestException.apply)
      searchResult <- searchResponderV2.fulltextSearchV2(
                        query,
                        offset.value,
                        project,
                        resourceClass,
                        standoffClass,
                        returnFiles,
                        readOptions.schemaRendering,
                        user,
                      )
      response <- renderer.render(searchResult, opts)
    } yield response
  }

  def fullTextSearchCount(@unused ignored: User)(
    query: RenderedResponse,
    opts: FormatOptions,
    project: Option[ProjectIri],
    resourceClass: Option[InputIri],
    standoffClass: Option[InputIri],
  ): Task[
    (KnoraResponseRenderer.RenderedResponse, MediaType),
  ] = for {
    resourceClass <- ZIO
                       .foreach(resourceClass.map(_.value))(iri =>
                         iriConverter.asResourceClassIri(iri).mapError(BadRequestException(_)),
                       )
    standoffClass <-
      ZIO.foreach(standoffClass.map(_.value))(iriConverter.asSmartIri).mapError(BadRequestException.apply)
    searchResult <- searchResponderV2.fulltextSearchCountV2(query, project, resourceClass, standoffClass)
    response     <- renderer.render(searchResult, opts)
  } yield response
}
object SearchRestService {
  private[search] val layer = ZLayer.derive[SearchRestService]
}
