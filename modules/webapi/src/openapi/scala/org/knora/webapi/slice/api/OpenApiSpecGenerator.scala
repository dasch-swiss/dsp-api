/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api

import com.typesafe.config.ConfigFactory
import com.typesafe.config.ConfigResolveOptions
import com.typesafe.config.ConfigValueFactory
import zio.*
import zio.config.*
import zio.config.typesafe.*
import zio.telemetry.opentelemetry.tracing.Tracing

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Paths

import org.knora.webapi.config.AppConfig
import org.knora.webapi.core.State
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.responders.admin.AssetPermissionsCache
import org.knora.webapi.responders.admin.ListsResponder
import org.knora.webapi.responders.admin.PermissionsResponder
import org.knora.webapi.responders.v2.OntologyResponderV2
import org.knora.webapi.responders.v2.ResourceUtilV2
import org.knora.webapi.responders.v2.ResourcesResponderV2
import org.knora.webapi.responders.v2.SearchResponderV2
import org.knora.webapi.responders.v2.StandoffResponderV2
import org.knora.webapi.responders.v2.ValuesResponderV2
import org.knora.webapi.slice.`export`.domain.ProjectDataImportService
import org.knora.webapi.slice.`export`.domain.ProjectMigrationExportService
import org.knora.webapi.slice.`export`.domain.ProjectMigrationImportService
import org.knora.webapi.slice.admin.domain.service.AdministrativePermissionService
import org.knora.webapi.slice.admin.domain.service.GroupService
import org.knora.webapi.slice.admin.domain.service.IngestFetchAssetPermissions
import org.knora.webapi.slice.admin.domain.service.KnoraGroupService
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.KnoraUserService
import org.knora.webapi.slice.admin.domain.service.KnoraUserToUserConverter
import org.knora.webapi.slice.admin.domain.service.LegalInfoService
import org.knora.webapi.slice.admin.domain.service.PasswordService
import org.knora.webapi.slice.admin.domain.service.ProjectEraseService
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.admin.domain.service.UnreferencedAssetsService
import org.knora.webapi.slice.admin.domain.service.UserService
import org.knora.webapi.slice.admin.domain.service.ViewRestrictionsByPropertyService
import org.knora.webapi.slice.admin.domain.service.ViewRestrictionsService
import org.knora.webapi.slice.admin.domain.service.maintenance.MaintenanceService
import org.knora.webapi.slice.api.Stubs.*
import org.knora.webapi.slice.api.v3.export_.ExportService
import org.knora.webapi.slice.common.ApiComplexV2JsonLdRequestParser
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.BaseEndpoints
import org.knora.webapi.slice.common.api.KnoraResponseRenderer
import org.knora.webapi.slice.common.service.ArkUrls
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.fair.ports.FairAssets
import org.knora.webapi.slice.fair.ports.FairClasses
import org.knora.webapi.slice.fair.ports.FairProjects
import org.knora.webapi.slice.fair.ports.FairResources
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.infrastructure.CsvService
import org.knora.webapi.slice.infrastructure.JwtService
import org.knora.webapi.slice.ingest.IngestServerEndpoints
import org.knora.webapi.slice.ontology.api.ApiDefinitionMaker
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.ontology.domain.service.CardinalityService
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.LiftDescriptionPropertyService
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.domain.service.SmartIriBridge
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.smartiri.SmartIriOntologyRepo
import org.knora.webapi.slice.resources.domain.ResourceInfoRepo
import org.knora.webapi.slice.resources.repo.service.ResourcesRepo
import org.knora.webapi.slice.resources.service.LinksToErasedResourcesService
import org.knora.webapi.slice.resources.service.MetadataService
import org.knora.webapi.slice.resources.service.ReadResourcesService
import org.knora.webapi.slice.resources.service.StandoffLinkRefCountService
import org.knora.webapi.slice.resources.service.ValueHasXmlBackfillService
import org.knora.webapi.slice.security.Authenticator
import org.knora.webapi.slice.security.AuthenticatorLive
import org.knora.webapi.slice.security.LoggedOutTokensLive
import org.knora.webapi.slice.security.ScopeResolver
import org.knora.webapi.slice.security.ServiceTokenVerifier
import org.knora.webapi.slice.security.oidc.OidcService
import org.knora.webapi.slice.security.oidc.OidcSettings
import org.knora.webapi.slice.standoff.service.StandoffMappingService
import org.knora.webapi.store.triplestore.api.TriplestoreService

/**
 * Renders dsp-api's full OpenAPI spec without a server, a database or a network.
 *
 * Do not break:
 *  - Configuration comes from the checked-in `application.conf` defaults, never from the environment: its values reach
 *    the spec (validators, descriptions), so an environment-dependent value would change the generated client.
 *  - Only the config-gated endpoint groups are switched on (see [[overrides]]); the external host and port keep their
 *    defaults because they fix the cookie security scheme's name.
 *  - [[Stubs]] throw when called. The endpoint classes only capture their services in closures, and a stub that is
 *    called while the spec is built must fail the build.
 *  - `Authenticator` is the real `AuthenticatorLive`: the endpoint constructor calls `calculateCookieName()`, so a stub
 *    would change the cookie parameter name silently.
 */
object OpenApiSpecGenerator extends ZIOAppDefault {

  /** The spec's `info.version`; a stamped build version would change every generated client file on every commit. */
  private val specVersion: String = "dev"

  private val overrides: Map[String, Any] = Map(
    "app.allow-sparql-passthrough"    -> true,
    "app.allow-reload-over-http"      -> true,
    "app.fair.app-external-base-url"  -> "http://localhost:4200",
    "app.features.allow-edu-id-login" -> true,
  )

  private val appConfig: Task[AppConfig] = ZIO.attempt {
    val unresolved = overrides.foldLeft(ConfigFactory.parseResources("application.conf")) { case (c, (path, value)) =>
      c.withValue(path, ConfigValueFactory.fromAnyRef(value))
    }
    unresolved.resolve(ConfigResolveOptions.defaults().setUseSystemEnvironment(false)).getConfig("app")
  }.flatMap(c =>
    read(AppConfig.config from TypesafeConfigProvider.fromTypesafeConfig(c)).mapError(e => Exception(e.toString)),
  )

  private val ingest: URLayer[AssetPermissionsCache & Authenticator, IngestServerEndpoints] =
    ZLayer.makeSome[AssetPermissionsCache & Authenticator, IngestServerEndpoints](
      IngestServerEndpoints.layer,
      IngestFetchAssetPermissions.layer,
      swiss.dasch.api.BaseEndpoints.layer,
      swiss.dasch.api.MonitoringEndpoints.layer,
      swiss.dasch.api.MonitoringEndpointsHandler.layer,
      swiss.dasch.api.ProjectsEndpoints.layer,
      swiss.dasch.api.ProjectsEndpointsHandler.layer,
      swiss.dasch.api.MaintenanceEndpoints.layer,
      swiss.dasch.api.MaintenanceEndpointsHandler.layer,
      swiss.dasch.api.ReportEndpoints.layer,
      swiss.dasch.api.ReportEndpointsHandler.layer,
      stubLayer[swiss.dasch.infrastructure.IngestExecutor],
      stubLayer[swiss.dasch.infrastructure.HealthCheckService],
      stubLayer[zio.metrics.connectors.prometheus.PrometheusPublisher],
      stubLayer[swiss.dasch.api.AuthService],
      stubLayer[swiss.dasch.domain.FileChecksumService],
      stubLayer[swiss.dasch.domain.StillImageService],
      stubLayer[swiss.dasch.domain.MaintenanceActions],
      stubLayer[swiss.dasch.domain.ProjectService],
      stubLayer[swiss.dasch.domain.SipiClient],
      stubLayer[swiss.dasch.api.AuthorizationHandler],
      stubLayer[swiss.dasch.domain.ReportService],
      stubLayer[swiss.dasch.domain.BulkIngestService],
      stubLayer[swiss.dasch.domain.IngestService],
      stubLayer[swiss.dasch.domain.ImportService],
      stubLayer[swiss.dasch.domain.StorageService],
      stubLayer[swiss.dasch.domain.AssetInfoService],
      stubLayer[swiss.dasch.config.Configuration.Features],
    )

  private val wiring: ULayer[ApiModule.Provided] =
    ZLayer
      .make[ApiModule.Provided](
        ApiModule.layer,
        AppConfig.projectAppConfigurations(ZLayer.fromZIO(appConfig).orDie),
        BaseEndpoints.layer,
        AuthenticatorLive.layer,
        ingest,
        stubLayer[AdministrativePermissionService],
        stubLayer[AssetPermissionsCache],
        stubLayer[AuthorizationRestService],
        stubLayer[CacheManager],
        stubLayer[GroupService],
        stubLayer[KnoraGroupService],
        stubLayer[KnoraProjectService],
        stubLayer[KnoraResponseRenderer],
        stubLayer[KnoraUserService],
        stubLayer[KnoraUserToUserConverter],
        stubLayer[LegalInfoService],
        stubLayer[ListsResponder],
        stubLayer[MaintenanceService],
        stubLayer[OntologyCache],
        PasswordService.layer,
        stubLayer[PermissionsResponder],
        stubLayer[ProjectEraseService],
        stubLayer[ProjectService],
        stubLayer[LinksToErasedResourcesService],
        stubLayer[StandoffLinkRefCountService],
        stubLayer[Tracing],
        stubLayer[TriplestoreService],
        stubLayer[UserService],
        stubLayer[ValueHasXmlBackfillService],
        stubLayer[ViewRestrictionsService],
        stubLayer[ViewRestrictionsByPropertyService],
        stubLayer[IriConverter],
        stubLayer[MetadataService],
        stubLayer[CsvService],
        stubLayer[ApiComplexV2JsonLdRequestParser],
        stubLayer[ReadResourcesService],
        stubLayer[ResourcesResponderV2],
        stubLayer[SearchResponderV2],
        stubLayer[ResourceInfoRepo],
        stubLayer[ApiDefinitionMaker],
        stubLayer[CardinalityService],
        stubLayer[DefinitionIriConverter],
        stubLayer[LiftDescriptionPropertyService],
        stubLayer[OntologyCacheHelpers],
        stubLayer[OntologyRepo],
        stubLayer[OntologyResponderV2],
        stubLayer[RequestIris],
        stubLayer[SmartIriBridge],
        stubLayer[SmartIriOntologyRepo],
        StringFormatter.live,
        ArkUrls.layer,
        stubLayer[StandoffResponderV2],
        stubLayer[StandoffMappingService],
        stubLayer[ValuesResponderV2],
        ExportService.layer,
        stubLayer[org.knora.webapi.slice.api.v3.export_.FindResourcesService],
        stubLayer[swiss.dasch.domain.AssetInfoService],
        stubLayer[ProjectDataImportService],
        stubLayer[ProjectMigrationExportService],
        stubLayer[ProjectMigrationImportService],
        stubLayer[ResourceUtilV2],
        stubLayer[ResourcesRepo],
        stubLayer[ServiceTokenVerifier],
        stubLayer[UnreferencedAssetsService],
        stubLayer[FairAssets],
        stubLayer[FairClasses],
        stubLayer[FairProjects],
        stubLayer[FairResources],
        stubLayer[State],
        stubLayer[JwtService],
        stubLayer[ScopeResolver],
        stubLayer[LoggedOutTokensLive],
        stubLayer[OidcService],
        ZLayer.succeed(Option.empty[OidcSettings]),
      )

  def render: Task[String] =
    ZIO
      .serviceWith[Endpoints](_.serverEndpoints)
      .provideLayer(wiring)
      .map(endpoints => OpenApiDocs.yaml(OpenApiDocs.openApi(endpoints, specVersion)))

  override def run: ZIO[ZIOAppArgs, Throwable, Unit] =
    for {
      args <- getArgs
      path <- ZIO.fromOption(args.headOption).orElseFail(Exception("usage: OpenApiSpecGenerator <output-file>"))
      yaml <- render
      _    <- ZIO.attemptBlocking(Files.write(Paths.get(path), yaml.getBytes(StandardCharsets.UTF_8)))
    } yield ()
}
