/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology
import zio.URLayer
import zio.ZLayer

import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.slice.ontology.api.ApiDefinitionMaker
import org.knora.webapi.slice.ontology.api.ApiEntityService
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.ontology.domain.service.CardinalityService
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.domain.service.OntologyTriplestoreHelpers
import org.knora.webapi.slice.ontology.domain.service.SmartIriBridge
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheLive
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoLive
import org.knora.webapi.slice.ontology.repo.service.PredicateRepositoryLive
import org.knora.webapi.slice.ontology.smartiri.SmartIriEntityInfoService
import org.knora.webapi.slice.ontology.smartiri.SmartIriOntologyCache
import org.knora.webapi.slice.ontology.smartiri.SmartIriOntologyRepo
import org.knora.webapi.slice.ontology.smartiri.StandoffEntityInfoService
import org.knora.webapi.slice.ontology.smartiri.StandoffEntityInfoServiceLive
import org.knora.webapi.slice.resources.repo.service.ValueRepo
import org.knora.webapi.store.triplestore.api.TriplestoreService

object OntologyModule { self =>

  type Dependencies = AppConfig & StringFormatter & TriplestoreService

  // This module exposes StandoffEntityInfoService, a lean OntologyCache-only standoff lookup that standoff
  // callers (StandoffMappingService, StandoffTagUtilV2) depend on instead of the full responder.
  // StandoffMappingService and OntologyTransformer belong to other slices and stay wired in core/LayersLive.
  type Provided =
    // format: off
    ApiDefinitionMaker &
    ApiEntityService &
    CardinalityService &
    DefinitionIriConverter &
    OntologyCache &
    OntologyCacheHelpers &
    OntologyRepo &
    OntologyTriplestoreHelpers &
    RequestIris &
    SmartIriBridge &
    SmartIriEntityInfoService &
    SmartIriOntologyCache &
    SmartIriOntologyRepo &
    StandoffEntityInfoService &
    ValueRepo
    // format: on

  val layer: URLayer[self.Dependencies, self.Provided] =
    DefinitionIriConverter.layer >+>
      (OntologyCacheLive.layer ++ PredicateRepositoryLive.layer ++ ValueRepo.layer ++ SmartIriBridge.layer ++
        ApiDefinitionMaker.layer ++ RequestIris.layer) >+>
      (OntologyRepoLive.layer ++ SmartIriOntologyCache.layer) >+>
      (CardinalityService.layer ++ OntologyCacheHelpers.layer ++ OntologyTriplestoreHelpers.layer ++
        StandoffEntityInfoServiceLive.layer ++ SmartIriOntologyRepo.layer) >+>
      (SmartIriEntityInfoService.layer ++ ApiEntityService.layer)
}
