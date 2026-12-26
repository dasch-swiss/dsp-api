/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.core

import io.opentelemetry.api
import swiss.dasch.config.Configuration as IngestConfiguration
import zio.*
import zio.metrics.connectors.prometheus
import zio.metrics.connectors.prometheus.PrometheusPublisher
import zio.telemetry.opentelemetry.context.ContextStorage
import zio.telemetry.opentelemetry.tracing.Tracing

import org.knora.webapi.config.AppConfig
import org.knora.webapi.config.AppConfig.AppConfigurations
import org.knora.webapi.config.DspIngestConfig
import org.knora.webapi.config.FairConfig
import org.knora.webapi.config.GraphRoute
import org.knora.webapi.config.JwtConfig
import org.knora.webapi.config.KnoraApi
import org.knora.webapi.config.Resources
import org.knora.webapi.config.ServiceIdentityConfig
import org.knora.webapi.config.Sipi
import org.knora.webapi.config.Triplestore
import org.knora.webapi.messages.util.*
import org.knora.webapi.messages.util.search.gravsearch.transformers.OntologyInferencer
import org.knora.webapi.messages.util.standoff.StandoffTagUtilV2
import org.knora.webapi.messages.util.standoff.StandoffTagUtilV2Live
import org.knora.webapi.responders.IriService
import org.knora.webapi.responders.admin.*
import org.knora.webapi.responders.v2.*
import org.knora.webapi.responders.v2.ontology.CardinalityHandler
import org.knora.webapi.responders.v2.resources.CreateResourceV2Handler
import org.knora.webapi.slice.`export`.api.ExportApiModule
import org.knora.webapi.slice.`export`.domain.ExportModule
import org.knora.webapi.slice.admin.AdminModule
import org.knora.webapi.slice.admin.domain.service.*
import org.knora.webapi.slice.api.ApiModule
import org.knora.webapi.slice.common.ApiComplexV2JsonLdRequestParser
import org.knora.webapi.slice.common.CommonModule
import org.knora.webapi.slice.common.api.*
import org.knora.webapi.slice.common.repo.service.PredicateObjectMapper
import org.knora.webapi.slice.infrastructure.InfrastructureModule
import org.knora.webapi.slice.infrastructure.OtelSetup
import org.knora.webapi.slice.ingest.IngestModule
import org.knora.webapi.slice.ontology.DoapResolverLive
import org.knora.webapi.slice.ontology.IdSourceLive
import org.knora.webapi.slice.ontology.OntologyModule
import org.knora.webapi.slice.ontology.OntologyTransformer
import org.knora.webapi.slice.ontology.domain.service.FairClassesLive
import org.knora.webapi.slice.ontology.domain.service.LiftDescriptionPropertyService
import org.knora.webapi.slice.ontology.gateways.DescriptionValuesLive
import org.knora.webapi.slice.resources.ResourcesModule
import org.knora.webapi.slice.resources.access.ObjectAccess
import org.knora.webapi.slice.resources.access.ObjectLoader
import org.knora.webapi.slice.resources.repo.service.ResourcesRepo
import org.knora.webapi.slice.resources.repo.service.ResourcesRepoLive
import org.knora.webapi.slice.resources.repo.service.StandoffLinkRefCountRepo
import org.knora.webapi.slice.resources.repo.service.StandoffLinkRefCountRepoLive
import org.knora.webapi.slice.resources.repo.service.ValueHasXmlBackfillRepo
import org.knora.webapi.slice.resources.repo.service.ValueHasXmlBackfillRepoLive
import org.knora.webapi.slice.resources.service.DescriptionValuesContractLive
import org.knora.webapi.slice.resources.service.FairResourcesLive
import org.knora.webapi.slice.resources.service.LinksToErasedResourcesService
import org.knora.webapi.slice.resources.service.ReadResourcesService
import org.knora.webapi.slice.resources.service.ReadResourcesServiceLive
import org.knora.webapi.slice.resources.service.StandoffLinkRefCountService
import org.knora.webapi.slice.resources.service.ValueHasXmlBackfillService
import org.knora.webapi.slice.resources.service.ValueHasXmlRenderer
import org.knora.webapi.slice.resources.service.ValueHasXmlRendererLive
import org.knora.webapi.slice.security.LoggedOutTokensLive
import org.knora.webapi.slice.security.SecurityModule
import org.knora.webapi.slice.security.oidc.OidcModule
import org.knora.webapi.slice.standoff.service.StandoffMappingService
import org.knora.webapi.slice.standoff.service.StandoffMappingServiceLive
import org.knora.webapi.store.iiif.api.SipiService
import org.knora.webapi.store.iiif.impl.FairAssetsLive
import org.knora.webapi.store.iiif.impl.SipiServiceLive
import org.knora.webapi.store.triplestore.upgrade.RepositoryUpdater
import org.knora.webapi.util.Logger

object LayersLive { self =>

  /**
   * The `Environment` that we require to exist at startup.
   */
  type Environment =
    // format: off
    ApiModule.Dependencies &
    AdminModule.Provided &
    ApiComplexV2JsonLdRequestParser &
    AssetPermissionsResponder &
    AuthorizationRestService &
    CardinalityHandler &
    ContextStorage &
    Tracing &
    CommonModule.Provided &
    ConstructResponseUtilV2 &
    CreateResourceV2Handler &
    DefaultObjectAccessPermissionService &
    InfrastructureModule.Provided &
    LiftDescriptionPropertyService &
    IngestModule.Internals &
    IriService &
    ListsResponder &
    ObjectAccess &
    OntologyInferencer &
    OntologyModule.Provided &
    OntologyResponderV2 &
    OntologyTransformer &
    PermissionUtilADM &
    PermissionsResponder &
    PrometheusPublisher &
    ExportModule.Provided &
    ProjectExportService &
    ReadResourcesService &
    RepositoryUpdater &
    ResourceUtilV2 &
    ResourcesRepo &
    ResourcesResponderV2 &
    SearchResponderV2Module.Provided &
    SecurityModule.Provided &
    SipiService &
    StandoffLinkRefCountRepo &
    LinksToErasedResourcesService &
    StandoffLinkRefCountService &
    StandoffMappingService &
    StandoffResponderV2 &
    StandoffTagUtilV2 &
    State &
    Tracing &
    ValueHasXmlBackfillRepo &
    ValueHasXmlBackfillService &
    ValueHasXmlRenderer &
    ValuesResponderV2 &
    io.opentelemetry.api.OpenTelemetry
    // format: on

  def remainingLayer(
    otelLayer: ULayer[api.OpenTelemetry & Tracing & ContextStorage] = OtelSetup.layer,
    sipiServiceLayer: URLayer[Tracing & DspIngestClient, SipiService] = SipiServiceLive.layer,
    ingestConfigLayer: URLayer[AppConfig, IngestConfiguration.IngestConfigs] = IngestModule.configLayer,
  ): URLayer[AppConfigurations, Environment] =
    ZLayer.makeSome[
      AppConfig & DspIngestConfig & FairConfig & KnoraApi & Sipi & Triplestore & GraphRoute & Resources & JwtConfig &
        ServiceIdentityConfig,
      self.Environment,
    ](
      // ZLayer.Debug.mermaid,
      AdminModule.layer,
      ApiComplexV2JsonLdRequestParser.layer,
      AssetPermissionsCache.layer,
      AssetPermissionsResponder.layer,
      AuthorizationRestService.layer,
      BaseEndpoints.layer,
      CardinalityHandler.layer,
      CommonModule.layer,
      ConstructResponseUtilV2.layer,
      CreateResourceV2Handler.layer,
      // Wired here (not in OntologyModule) for the same reason as OntologyTransformer below: it depends on the
      // legacy PermissionsResponder + PermissionUtilADM, which sit outside OntologyModule.Dependencies.
      DoapResolverLive.layer,
      ExportModule.layer,
      ExportApiModule.layer,
      FairAssetsLive.layer,
      FairClassesLive.layer,
      FairProjectsLive.layer,
      FairResourcesLive.layer,
      IdSourceLive.layer,
      DescriptionValuesContractLive.layer,
      DescriptionValuesLive.layer,
      InfrastructureModule.layer,
      ingestConfigLayer,
      IngestModule.layer,
      IngestModule.endpointsLayer,
      IriService.layer,
      KnoraResponseRenderer.layer,
      LiftDescriptionPropertyService.layer,
      ListsResponder.layer,
      // Not inside SecurityModule: IngestModule needs it, and SecurityModule needs admin services that need IngestModule.
      LoggedOutTokensLive.layer,
      ObjectAccess.layer,
      ObjectLoader.layer,
      OidcModule.layer,
      OntologyModule.layer,
      OntologyResponderV2.layer,
      // OntologyTransformer belongs to the ontology slice but depends on StandoffMappingService (standoff slice) and
      // SipiService (store.iiif slice), so it is wired here rather than inside OntologyModule. No layer cycle: standoff
      // services depend on the lean StandoffEntityInfoService, not on OntologyResponderV2.
      OntologyTransformer.layer,
      otelLayer,
      PermissionUtilADMLive.layer,
      PermissionsResponder.layer,
      PredicateObjectMapper.layer,
      ProjectDataGraphsLive.layer,
      ProjectExportServiceLive.layer,
      prometheus.publisherLayer,
      ReadResourcesServiceLive.layer,
      RepositoryUpdater.layer,
      ResourceUtilV2.layer,
      ResourcesModule.layer,
      ResourcesRepoLive.layer,
      ResourcesResponderV2.layer,
      SearchResponderV2Module.layer,
      SecurityModule.layer,
      sipiServiceLayer,
      StandoffLinkRefCountRepoLive.layer,
      LinksToErasedResourcesService.layer,
      StandoffLinkRefCountService.layer,
      StandoffMappingServiceLive.layer,
      StandoffResponderV2.layer,
      StandoffTagUtilV2Live.layer,
      State.layer,
      ValueHasXmlBackfillRepoLive.layer,
      ValueHasXmlBackfillService.layer,
      ValueHasXmlRendererLive.layer,
      ValuesResponderV2.layer,
    )

  private val loggerAndConfig: ULayer[AppConfigurations] = Logger.fromEnv() >>> AppConfig.layer

  val bootstrap: ULayer[AppConfigurations & Environment] = loggerAndConfig >+> LayersLive.remainingLayer()
}
