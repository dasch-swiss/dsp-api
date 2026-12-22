/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.service.maintenance

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.AssetId
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.SparqlTimeout

@RunWith(classOf[DspZTestJUnitRunner])
class TopLeftCorrectionActionSpec extends ZIOSpecDefault {

  private val project = TestDataFactory.someProject
  private val graph   = s"http://www.knora.org/data/${project.shortcode.value}/${project.shortname.value}"

  override val spec: Spec[Any, Nothing] = suite("TopLeftCorrectionAction queries")(
    test("the dimensions are read from the project data graph only") {
      assertTrue(
        TopLeftCorrectionAction.checkDimensionsQuery(project, AssetId.unsafeFrom("some-asset-id")).sparql ==
          s"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
              |
              |SELECT ?valueIri ?dimX ?dimY
              |FROM <$graph>
              |WHERE {
              |  ?valueIri a knora-base:StillImageFileValue .
              |  ?valueIri knora-base:internalFilename ?filename .
              |  FILTER(STRSTARTS(STR(?filename), "some-asset-id"))
              |  ?valueIri knora-base:dimX ?dimX .
              |  ?valueIri knora-base:dimY ?dimY .
              |}""".stripMargin,
      )
    },
    test("the update may wait for its turn as long as a maintenance write") {
      val update =
        TopLeftCorrectionAction.transposeUpdate(project, InternalIri("http://rdfh.ch/0001/resource/values/v"))
      assertTrue(update.timeout == SparqlTimeout.Maintenance)
    },
    test("the update swaps dimX and dimY") {
      val valueIri = InternalIri("http://rdfh.ch/0001/resource/values/value")
      assertTrue(
        TopLeftCorrectionAction.transposeUpdate(project, valueIri).sparql ==
          s"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
              |
              |WITH <$graph>
              |DELETE {
              |  ?r knora-base:dimX ?oldX .
              |  ?r knora-base:dimY ?oldY .
              |}
              |INSERT {
              |  ?r knora-base:dimX ?oldY .
              |  ?r knora-base:dimY ?oldX .
              |}
              |WHERE {
              |  BIND(<http://rdfh.ch/0001/resource/values/value> AS ?r)
              |  ?r knora-base:dimX ?oldX .
              |  ?r knora-base:dimY ?oldY .
              |}""".stripMargin,
      )
    },
  )
}
