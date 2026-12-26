/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.e2e.v2

import org.junit.runner.RunWith
import sttp.client4.UriContext
import sttp.model.Uri
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.testservices.TestApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class GravsearchExternalPropertyE2ESpec extends E2EZSpec {

  private val endpoints: Seq[(String, Uri)] =
    Seq("search" -> uri"/v2/searchextended", "count" -> uri"/v2/searchextended/count")

  private val schemas: Seq[(String, String)] = Seq(
    "simple"  -> "http://api.knora.org/ontology/knora-api/simple/v2#",
    "complex" -> "http://api.knora.org/ontology/knora-api/v2#",
  )

  private val typeInformation: Seq[(String, String)] = Seq(
    "an inferred type"  -> "",
    "an annotated type" -> "rdfs:seeAlso knora-api:objectType knora-api:Resource .",
  )

  private def linkQuery(knoraApi: String, annotation: String): String =
    s"""PREFIX knora-api: <$knoraApi>
       |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
       |CONSTRUCT {
       |  ?source knora-api:isMainResource true .
       |} WHERE {
       |  ?source a knora-api:Resource .
       |  ?source rdfs:seeAlso ?target .
       |  $annotation
       |  ?target a knora-api:Resource .
       |}""".stripMargin

  override def e2eSpec = suite("Gravsearch with a property of another vocabulary between two resources")(
    for {
      (endpointName, uri)    <- endpoints
      (schemaName, knoraApi) <- schemas
      (typeName, annotation) <- typeInformation
    } yield test(s"is rejected with the name of the property: $endpointName, $schemaName schema, $typeName") {
      TestApiClient.postSparql(uri, linkQuery(knoraApi, annotation)).map { response =>
        assertTrue(
          response.code.code == 400,
          response.body.left.exists(_.contains("<http://www.w3.org/2000/01/rdf-schema#seeAlso>")),
        )
      }
    },
  )
}
