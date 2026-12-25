/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3

import sttp.tapir.*
import zio.*
import zio.telemetry.opentelemetry.tracing.Tracing

import org.knora.webapi.responders.v2.ResourceUtilV2
import org.knora.webapi.responders.v2.ResourcesResponderV2
import org.knora.webapi.responders.v2.ValuesResponderV2
import org.knora.webapi.slice.`export`.domain.ProjectDataImportService
import org.knora.webapi.slice.`export`.domain.ProjectMigrationExportService
import org.knora.webapi.slice.`export`.domain.ProjectMigrationImportService
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.UnreferencedAssetsService
import org.knora.webapi.slice.admin.domain.service.UserService
import org.knora.webapi.slice.api.admin.AdminPathVariables.projectIri
import org.knora.webapi.slice.api.v3.`export`.ExportServerEndpoints
import org.knora.webapi.slice.api.v3.export_.ExportService
import org.knora.webapi.slice.api.v3.ontology.OntologyMappingEndpoints
import org.knora.webapi.slice.api.v3.ontology.OntologyMappingRestService
import org.knora.webapi.slice.api.v3.ontology.OntologyMappingServerEndpoints
import org.knora.webapi.slice.api.v3.ontology.OntologyRestServiceV3
import org.knora.webapi.slice.api.v3.projects.*
import org.knora.webapi.slice.api.v3.resources.BatchChangesRestService
import org.knora.webapi.slice.api.v3.resources.ResourcesEndpointsV3
import org.knora.webapi.slice.api.v3.resources.ResourcesRestServiceV3
import org.knora.webapi.slice.api.v3.resources.ResourcesServerEndpointsV3
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.domain.service.SmartIriBridge
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.smartiri.SmartIriOntologyRepo
import org.knora.webapi.slice.resources.repo.service.ResourcesRepo
import org.knora.webapi.slice.resources.service.BatchEditService
import org.knora.webapi.slice.resources.service.ReadResourcesService
import org.knora.webapi.slice.security.Authenticator
import org.knora.webapi.slice.security.ServiceTokenVerifier
import org.knora.webapi.store.triplestore.api.TriplestoreService

object ApiV3Module {

  type Dependencies =
    // format: off
    Authenticator &
    AuthorizationRestService &
    ExportService &
    IriConverter &
    DefinitionIriConverter &
    RequestIris &
    SmartIriBridge &
    KnoraProjectService &
    OntologyCache &
    OntologyRepo &
    SmartIriOntologyRepo &
    ProjectDataImportService &
    ProjectMigrationExportService &
    ProjectMigrationImportService &
    ReadResourcesService &
    ResourceUtilV2 &
    ResourcesRepo &
    ResourcesResponderV2 &
    ServiceTokenVerifier &
    Tracing &
    TriplestoreService &
    UnreferencedAssetsService &
    UserService &
    ValuesResponderV2
    // format: on

  type Provided = ApiV3ServerEndpoints

  val layer: URLayer[Dependencies, ApiV3ServerEndpoints] =
    V3BaseEndpoint.layer >+>
      V3Authorizer.layer >+>
      OntologyRestServiceV3.layer >+>
      OntologyMappingRestService.layer >+>
      OntologyMappingEndpoints.layer >+>
      OntologyMappingServerEndpoints.layer >+>
      ExportServerEndpoints.layer >+>
      ResourcesEndpointsV3.layer >+>
      V3ProjectsEndpoints.layer >+>
      ResourcesRestServiceV3.layer >+>
      BatchEditService.layer >+>
      BatchChangesRestService.layer >+>
      V3ProjectsRestService.layer >+>
      ResourcesServerEndpointsV3.layer >+>
      V3ProjectsServerEndpoints.layer >>>
      ApiV3ServerEndpoints.layer
}

object ApiV3 {
  val basePath                                                     = "v3"
  val V3ProjectsProjectIri: EndpointInput[KnoraProject.ProjectIri] = ApiV3.basePath / "projects" / projectIri
}
