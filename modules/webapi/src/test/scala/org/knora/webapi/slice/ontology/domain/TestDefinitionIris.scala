/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.ontology.domain

import zio.ULayer
import zio.ZLayer

import org.knora.webapi.slice.ontology.api.ApiDefinitionMaker
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.search.TestQueryIris

object TestDefinitionIris {

  val converter: DefinitionIriConverter = TestQueryIris.converter

  val requestIris: RequestIris = RequestIris(converter)

  val converterLayer: ULayer[DefinitionIriConverter & RequestIris & ApiDefinitionMaker] =
    ZLayer.succeed(converter) ++ ZLayer.succeed(requestIris) ++
      (ZLayer.succeed(converter) >>> ApiDefinitionMaker.layer)
}
