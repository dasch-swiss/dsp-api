/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain

import zio.URLayer
import zio.ZLayer

import org.knora.webapi.config.AppConfig
import org.knora.webapi.responders.IriService
import org.knora.webapi.slice.admin.domain.model.AdministrativePermissionRepo
import org.knora.webapi.slice.admin.domain.model.DefaultObjectAccessPermissionRepo
import org.knora.webapi.slice.admin.domain.service.*
import org.knora.webapi.slice.admin.domain.service.maintenance.MaintenanceService
import org.knora.webapi.slice.admin.domain.service.maintenance.ReplaceUserIriAction
import org.knora.webapi.slice.admin.domain.service.maintenance.ReplaceUserIriInProjectAction
import org.knora.webapi.slice.admin.repo.AssetReferencesRepo
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.ViewRestrictionsByPropertyRepo
import org.knora.webapi.slice.admin.repo.ViewRestrictionsRepo
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.smartiri.SmartIriOntologyRepo
import org.knora.webapi.store.triplestore.api.TriplestoreService

object AdminDomainModule { self =>

  type Dependencies =
      // format: off
      AdministrativePermissionRepo &
      AppConfig &
      CacheManager &
      DefaultObjectAccessPermissionRepo &
      DspIngestClient &
      IriService &
      KnoraGroupRepo &
      KnoraProjectRepo &
      KnoraUserRepo &
      LicenseRepo &
      OntologyCache &
      OntologyRepo &
      SmartIriOntologyRepo &
      TriplestoreService
      // format: on

  type Provided =
      // format: off
      AdministrativePermissionService &
      DefaultObjectAccessPermissionService &
      GroupService &
      KnoraGroupService &
      KnoraProjectService &
      KnoraUserService &
      KnoraUserToUserConverter &
      LegalInfoService &
      MaintenanceService &
      PasswordService &
      ProjectEraseService &
      ProjectService &
      UnreferencedAssetsService &
      UserService &
      ViewRestrictionsService &
      ViewRestrictionsByPropertyService
      // format: on

  val layer: URLayer[self.Dependencies, self.Provided] =
    (AdministrativePermissionService.layer ++ DefaultObjectAccessPermissionService.layer ++
      KnoraProjectService.layer ++ PasswordService.layer ++ ReplaceUserIriAction.layer) >+>
      ReplaceUserIriInProjectAction.layer >+>
      (KnoraUserService.layer ++ LegalInfoService.layer ++ MaintenanceService.layer ++ ProjectService.layer) >+>
      KnoraGroupService.layer >+>
      (ProjectEraseService.layer ++ GroupService.layer) >+>
      KnoraUserToUserConverter.layer >+>
      (ViewRestrictionsRepo.layer >+> ViewRestrictionsRowCache.layer >+> ViewRestrictionsService.layer) >+>
      (ViewRestrictionsByPropertyRepo.layer >+> ViewRestrictionsByPropertyService.layer) >+>
      (AssetReferencesRepo.layer >+> UnreferencedAssetsService.layer) >+>
      UserService.layer
}
