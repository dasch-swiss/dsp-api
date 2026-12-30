/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.api
import org.junit.runner.RunWith
import sttp.client4.UriContext
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.admin.domain.model.LegalInfo
import org.knora.webapi.slice.admin.domain.service.KnoraUserRepo
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.testservices.ResponseOps.*
import org.knora.webapi.testservices.TestApiClient
import org.knora.webapi.testservices.TestDspIngestClient
import org.knora.webapi.testservices.TestMetadataApiClient
import org.knora.webapi.testservices.TestResourcesApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class MetadataEndpointsE2ESpec extends E2EZSpec {

  override def rdfDataObjects: List[RdfDataObject] = List(anythingRdfOntology)

  private val createThingPicture = for {
    file     <- TestDspIngestClient.createImageAsset(anythingShortcode)
    response <- TestResourcesApiClient.createStillImageRepresentation(
                  anythingShortcode,
                  anythingOntologyIri,
                  "ThingPicture",
                  file,
                  anythingAdminUser,
                  LegalInfo.empty,
                )
    _ <- response.assert200
  } yield ()

  val e2eSpec = suite("MetadataEndpointsE2ESpec")(
    test("getResourcesMetadata should return metadata for resources in a project") {
      val noResources = 10
      createThingPicture.repeatN(noResources - 1) *> TestMetadataApiClient
        .getResourcesMetadata(anythingShortcode, anythingAdminUser)
        .flatMap(_.assert200)
        .map(seq => assertTrue(seq.size == noResources))
    },
    test("getResourcesMetadata should return the class and a built-in creator in the API v2 complex schema") {
      val resourceIri = "http://rdfh.ch/0001/made-by-the-system"
      val insert      = Update(
        s"""PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
           |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
           |PREFIX xsd: <http://www.w3.org/2001/XMLSchema#>
           |INSERT DATA { GRAPH <http://www.knora.org/data/0001/anything> {
           |  <$resourceIri> a <http://www.knora.org/ontology/0001/anything#Thing> ;
           |    rdfs:label "Made by the system" ;
           |    knora-base:attachedToUser <${KnoraUserRepo.builtIn.SystemUser.id}> ;
           |    knora-base:creationDate "2026-01-01T00:00:00Z"^^xsd:dateTime .
           |} }""".stripMargin,
      )
      for {
        _        <- ZIO.serviceWithZIO[TriplestoreService](_.query(insert))
        metadata <-
          TestMetadataApiClient.getResourcesMetadata(anythingShortcode, anythingAdminUser).flatMap(_.assert200)
        resource = metadata.find(_.resourceIri == resourceIri)
      } yield assertTrue(
        resource.map(_.resourceClassIri).contains("http://0.0.0.0:3333/ontology/0001/anything/v2#Thing"),
        resource.map(_.resourceCreatorIri).contains("http://api.knora.org/ontology/knora-admin/v2#SystemUser"),
      )
    },
    test("getResourcesMetadata should refuse the IRI of an ontology as a class") {
      val ontologyIri = "http://0.0.0.0:3333/ontology/0001/anything/v2"
      TestApiClient
        .getJsonLd(uri"/v2/metadata/projects/$anythingShortcode/resources?classIris=$ontologyIri", anythingAdminUser)
        .flatMap(_.assert400)
        .map(message => assertTrue(message.contains(ontologyIri)))
    },
  )
}
