/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.e2e

import org.junit.runner.RunWith
import sttp.client4.UriContext
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.admin.responder.permissionsmessages.PermissionsDataADM
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.anythingUser1
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraGroupRepo.builtIn
import org.knora.webapi.slice.api.v3.OntologyAndResourceClasses
import org.knora.webapi.slice.api.v3.`export`.ExportRequest
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.TestApiClient
import org.knora.webapi.testservices.TestExportApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class ProjectListingPermissionsCharacterizationE2ESpec extends E2EZSpec {

  override val rdfDataObjects: List[RdfDataObject] = List(
    RdfDataObject(
      path = "test_data/generated_test_data/e2e.v2.SearchPermissionsCharacterizationE2ESpec/permsearch-admin.ttl",
      name = "http://www.knora.org/data/admin",
    ),
    RdfDataObject(
      path = "test_data/generated_test_data/e2e.v2.SearchPermissionsCharacterizationE2ESpec/permsearch-data.ttl",
      name = "http://www.knora.org/data/0001/anything",
    ),
  )

  private val thingClass    = "http://0.0.0.0:3333/ontology/0001/anything/v2#Thing"
  private val anythingOnto  = "http://0.0.0.0:3333/ontology/0001/anything/v2"
  private val somethingOnto = "http://0.0.0.0:3333/ontology/0001/something/v2"

  // A member of 0877 only (permsearch-admin.ttl), not of 0001.
  private val permsearchMember = User(
    id = "http://rdfh.ch/users/permsearch-member",
    username = "permsearch.member",
    email = "permsearch.member@example.org",
    givenName = "Permsearch",
    familyName = "Member",
    status = true,
    lang = "en",
    permissions = PermissionsDataADM(
      groupsPerProject = Map("http://rdfh.ch/projects/0877" -> List(builtIn.ProjectMember.id.value)),
    ),
  )

  // The IRIs of the CSV rows in response order, without the header.
  private def exportedIris(user: User) =
    TestExportApiClient
      .postExportResources(ExportRequest(thingClass, List.empty, includeIris = true), user)
      .flatMap(_.assert200)
      .map(_.trim.split("\r\n").toList.drop(1).map(_.takeWhile(_ != ',')))

  private def perOntology(user: Option[User]) =
    user
      .fold(TestApiClient.getJson[List[OntologyAndResourceClasses]](perOntologyUri))(
        TestApiClient.getJson[List[OntologyAndResourceClasses]](perOntologyUri, _),
      )
      .flatMap(_.assert200)
      .map(
        _.map(o => o.ontology.iri -> o.classesAndCount.map(c => c.resourceClass.iri -> c.itemCount).filter(_._2 != 0)),
      )

  private val perOntologyUri = uri"/v3/projects/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/resourcesPerOntology"

  private val hiddenFromKnownUsers =
    List("r03", "r09", "r15", "r21", "r27", "r33").map("http://rdfh.ch/0877/permsearch-" + _)

  override def e2eSpec = suite("project listing readers over permission-restricted resources")(
    // The fixture graph is loaded as project 0001's data graph, because the export finds its project by the class's
    // shortcode. It holds 38 live anything:Thing resources: 36 of project 0877, two of project 0001.
    // Pins today's counts, which ignore permissions. After the check, the count is what the user can read:
    // anonymous 25, anythingUser1 32, the 0877 member 37.
    test("resourcesPerOntology counts every live resource whatever the user may read") {
      for {
        anon    <- perOntology(None)
        known   <- perOntology(Some(anythingUser1))
        member  <- perOntology(Some(permsearchMember))
        expected = List(anythingOnto -> List(s"$anythingOnto#Thing" -> 38), somethingOnto -> List.empty)
      } yield assertTrue(anon == expected, known == expected, member == expected)
    },
    // Today the IDs of all 38 resources come from the query and the Scala read of the batch drops those the user
    // cannot read, so the CSV lists only readable ones. The check inside the query must leave the CSV unchanged.
    test("export of a class, known user outside 0877: the CSV lists the 32 resources the user can read") {
      exportedIris(anythingUser1).map { iris =>
        assertTrue(
          iris.size == 32,
          iris.distinct.size == 32,
          iris.contains("http://rdfh.ch/0001/permsearch-memberonly"),
          iris.contains("http://rdfh.ch/0001/permsearch-crossproject"),
          !iris.exists(hiddenFromKnownUsers.contains),
        )
      }
    },
    test("export of a class, member of 0877 only: the CSV lists the 37 resources the member can read") {
      exportedIris(permsearchMember).map { iris =>
        assertTrue(
          iris.size == 37,
          iris.distinct.size == 37,
          iris.contains("http://rdfh.ch/0001/permsearch-crossproject"),
          !iris.contains("http://rdfh.ch/0001/permsearch-memberonly"),
        )
      }
    },
  )
}
