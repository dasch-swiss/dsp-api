/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import zio.*
import zio.telemetry.opentelemetry.tracing.Tracing

import org.knora.webapi.*
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.util.ConstructResponseUtilV2
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.messages.util.search.gravsearch.prequery.InferenceOptimizationService
import org.knora.webapi.messages.util.search.gravsearch.transformers.ConstructTransformer
import org.knora.webapi.messages.util.search.gravsearch.transformers.OntologyInferencer
import org.knora.webapi.messages.util.search.gravsearch.types.*
import org.knora.webapi.messages.util.standoff.StandoffTagUtilV2
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.ontology.api.ApiEntityService
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.smartiri.SmartIriEntityInfoService
import org.knora.webapi.slice.search.FulltextBreadthGuard
import org.knora.webapi.slice.search.ports.ProjectDataGraphs
import org.knora.webapi.store.triplestore.api.TriplestoreService

object SearchResponderV2Module {
  type Dependencies = StandoffTagUtilV2 & AppConfig & TriplestoreService & ConstructResponseUtilV2 & OntologyCache &
    OntologyRepo & ApiEntityService & DefinitionIriConverter & SmartIriEntityInfoService & IriConverter &
    StringFormatter & ProjectService & ProjectDataGraphs & Tracing

  type Provided = GravsearchTypeInspectionRunner & InferenceOptimizationService & InferringGravsearchTypeInspector &
    OntologyInferencer & QueryTraverser & SearchResponderV2Live

  val layer: URLayer[Dependencies, Provided] =
    (OntologyInferencer.layer ++ QueryTraverser.layer ++ InferenceOptimizationService.layer) >+>
      (ConstructTransformer.layer ++ InferringGravsearchTypeInspector.layer) >+>
      GravsearchTypeInspectionRunner.layer >+>
      FulltextBreadthGuard.layer >+>
      ZLayer.derive[SearchResponderV2Live]
}
