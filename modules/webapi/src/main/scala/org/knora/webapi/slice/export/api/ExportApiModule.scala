/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.api

import swiss.dasch.domain.AssetInfoService
import zio.URLayer

import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.util.ConstructResponseUtilV2
import org.knora.webapi.responders.admin.ListsResponder
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.api.v3.export_.ExportService
import org.knora.webapi.slice.api.v3.export_.FindResourcesService
import org.knora.webapi.slice.common.service.ArkUrls
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.infrastructure.CsvService
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.smartiri.SmartIriOntologyRepo
import org.knora.webapi.slice.resources.service.ReadResourcesService
import org.knora.webapi.store.triplestore.api.TriplestoreService

object ExportApiModule { self =>
  type Dependencies =
    // format: off
    AppConfig &
    ArkUrls &
    AssetInfoService &
    ConstructResponseUtilV2 &
    CsvService &
    IriConverter &
    KnoraProjectService &
    ListsResponder &
    OntologyRepo &
    SmartIriOntologyRepo &
    ReadResourcesService &
    TriplestoreService
    // format: on

  type Provided =
    // format: off
    ExportService
    // format: on

  val layer: URLayer[self.Dependencies, self.Provided] =
    FindResourcesService.layer >+> ExportService.layer
}
