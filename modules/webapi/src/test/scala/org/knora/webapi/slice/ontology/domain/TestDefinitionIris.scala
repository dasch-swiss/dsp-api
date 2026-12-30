/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.ontology.domain

import zio.ULayer
import zio.URLayer
import zio.ZLayer

import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.ontology.api.ApiDefinitionMaker
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.SmartIriBridge
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoLive
import org.knora.webapi.slice.ontology.smartiri.SmartIriEntityInfoService
import org.knora.webapi.slice.ontology.smartiri.SmartIriOntologyCache
import org.knora.webapi.slice.ontology.smartiri.SmartIriOntologyRepo

object TestDefinitionIris {

  val converter: DefinitionIriConverter = DefinitionIriConverter("0.0.0.0:3333")

  val bridge: SmartIriBridge = SmartIriBridge(converter, TestStringFormatter.instance)

  val requestIris: RequestIris = RequestIris(converter)

  val converterLayer: ULayer[DefinitionIriConverter & SmartIriBridge & RequestIris & ApiDefinitionMaker] =
    ZLayer.succeed(converter) ++ ZLayer.succeed(bridge) ++ ZLayer.succeed(requestIris) ++
      (ZLayer.succeed(converter) >>> ApiDefinitionMaker.layer)

  val smartIriViewLayer: URLayer[
    OntologyCache,
    SmartIriOntologyCache & SmartIriOntologyRepo & SmartIriEntityInfoService,
  ] =
    ZLayer.makeSome[OntologyCache, SmartIriOntologyCache & SmartIriOntologyRepo & SmartIriEntityInfoService](
      converterLayer,
      OntologyCacheHelpers.layer,
      OntologyRepoLive.layer,
      SmartIriEntityInfoService.layer,
      SmartIriOntologyCache.layer,
      SmartIriOntologyRepo.layer,
    )
}
