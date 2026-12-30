/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources

import zio.URLayer

import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.LegalInfoService
import org.knora.webapi.slice.common.service.ArkUrls
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.resources.repo.ResourceInfoRepoLive
import org.knora.webapi.slice.resources.service.*
import org.knora.webapi.store.iiif.api.SipiService
import org.knora.webapi.store.triplestore.api.TriplestoreService

object ResourcesModule { self =>
  type Dependencies =
    ArkUrls & DefinitionIriConverter & IriConverter & KnoraProjectService & LegalInfoService & SipiService &
      TriplestoreService
  type Provided = FileUseService & MetadataService & ResourceInfoRepoLive & ValueContentValidator
  val layer: URLayer[Dependencies, Provided] =
    FileUseService.layer >+> MetadataService.layer >+> ResourceInfoRepoLive.layer >+> ValueContentValidator.layer
}
