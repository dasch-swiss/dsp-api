/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.e2e.v2

import org.junit.runner.RunWith
import sttp.client4.UriContext
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.e2e.v2.SearchEndpointE2ESpecHelper.postGravsearchQuery
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.util.rdf.JsonLDArray
import org.knora.webapi.messages.util.rdf.JsonLDKeywords
import org.knora.webapi.messages.util.rdf.JsonLDObject
import org.knora.webapi.messages.util.rdf.JsonLDUtil
import org.knora.webapi.sharedtestdata.SharedTestDataADM.anythingUser1
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.TestApiClient

/**
 * Pins what Gravsearch, full-text search and label search return over a fixture of 36 resources in project 0877 plus one in
 * project 0001, 12 of them hidden from an anonymous user, with a page size of 25.
 *
 * Gravsearch cases pin today's DEV-7718 behaviour, wrong values included: counts ignore permissions and pages are cut
 * before permissions are filtered. Full-text and label search check read access inside the query, so their counts are
 * the 24 (full-text) and 21 (label) resources the anonymous user can read, and page 1 is empty. r22 is readable but
 * matches full-text only through a value the anonymous user cannot read, so full-text search leaves it out.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class SearchPermissionsCharacterizationE2ESpec extends E2EZSpec {

  override val rdfDataObjects: List[RdfDataObject] = List(
    RdfDataObject(
      path = "test_data/generated_test_data/e2e.v2.SearchPermissionsCharacterizationE2ESpec/permsearch-admin.ttl",
      name = "http://www.knora.org/data/admin",
    ),
    RdfDataObject(
      path = "test_data/generated_test_data/e2e.v2.SearchPermissionsCharacterizationE2ESpec/permsearch-data.ttl",
      name = "http://www.knora.org/data/0877/permsearch",
    ),
  )

  private final case class Observed(count: Int, pages: List[List[String]])

  private val iriPrefix = "http://rdfh.ch/0877/permsearch-"

  private def gravsearch(orderBy: Boolean, offset: Int): String = {
    val (label, order) =
      if orderBy then ("?thing rdfs:label ?label .", "ORDER BY ?label") else ("", "")
    s"""PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
       |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
       |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
       |CONSTRUCT {
       |    ?thing knora-api:isMainResource true .
       |} WHERE {
       |    ?thing a anything:Thing .
       |    $label
       |}
       |$order
       |OFFSET $offset""".stripMargin
  }

  // Main resource ids of a result page, in response order, without the fixture's IRI prefix.
  private def pageIds(jsonLd: String): List[String] = {
    val body    = JsonLDUtil.parseJsonLD(jsonLd).body
    val element = body.value.getOrElse(JsonLDKeywords.GRAPH, body)
    val items   = element match {
      case obj: JsonLDObject if obj.value.isEmpty || !obj.value.contains(JsonLDKeywords.ID) => Seq.empty
      case array: JsonLDArray                                                               => array.value
      case other                                                                            => Seq(other)
    }
    items.toList.collect { case o: JsonLDObject => o.getRequiredString(JsonLDKeywords.ID).toOption }.flatten
      .map(_.stripPrefix(iriPrefix))
  }

  private def count(uri: sttp.model.Uri, user: Option[User]) =
    for {
      response <- TestApiClient.getJsonLdDocument(uri, user, identity)
      jsonLd   <- response.assert200
      n        <- ZIO.fromEither(jsonLd.body.getRequiredInt(OntologyConstants.SchemaOrg.NumberOfItems))
    } yield n

  private def getPage(uri: sttp.model.Uri, user: Option[User]) =
    TestApiClient.getJsonLd(uri, user, identity).flatMap(_.assert200).map(pageIds)

  private def observeGravsearch(orderBy: Boolean, user: Option[User]) =
    for {
      countResponse <- TestApiClient.postJsonLdDocument(
                         uri"/v2/searchextended/count",
                         gravsearch(orderBy, 0),
                         user,
                         identity,
                       )
      n <- countResponse.assert200.flatMap(d =>
             ZIO.fromEither(d.body.getRequiredInt(OntologyConstants.SchemaOrg.NumberOfItems)),
           )
      pages <- ZIO.foreach(List(0, 1)) { offset =>
                 postGravsearchQuery(gravsearch(orderBy, offset), user).flatMap(_.assert200).map(pageIds)
               }
    } yield Observed(n, pages)

  private def observeFulltext(term: String, user: Option[User]) =
    for {
      n     <- count(uri"/v2/search/count/$term", user)
      pages <- ZIO.foreach(List(0, 1))(p => getPage(uri"/v2/search/$term?offset=$p", user))
    } yield Observed(n, pages)

  private def observeLabel(term: String, user: Option[User]) =
    for {
      n     <- count(uri"/v2/searchbylabel/count/$term", user)
      pages <- ZIO.foreach(List(0, 1))(p => getPage(uri"/v2/searchbylabel/$term?offset=$p", user))
    } yield Observed(n, pages)

  private val crossProject = "http://rdfh.ch/0001/permsearch-crossproject"

  override def e2eSpec = suite("search over permission-restricted resources")(
    test("Gravsearch, anonymous") {
      observeGravsearch(orderBy = false, None).map { observed =>
        assertTrue(
          observed == Observed(
            37,
            List(
              List(
                crossProject,
                "r01",
                "r02",
                "r04",
                "r05",
                "r07",
                "r08",
                "r10",
                "r11",
                "r13",
                "r14",
                "r16",
                "r17",
                "r19",
                "r20",
                "r22",
                "r23",
              ),
              List("r25", "r26", "r28", "r29", "r31", "r32", "r34", "r35"),
            ),
          ),
        )
      }
    },
    test("Gravsearch ordered by label, anonymous") {
      observeGravsearch(orderBy = true, None).map { observed =>
        assertTrue(
          observed == Observed(
            37,
            List(
              List(
                "r22",
                "r31",
                "r04",
                "r13",
                crossProject,
                "r26",
                "r07",
                "r05",
                "r20",
                "r01",
                "r35",
                "r16",
                "r14",
                "r29",
                "r10",
                "r08",
                "r25",
                "r23",
              ),
              List("r02", "r19", "r17", "r34", "r32", "r11", "r28"),
            ),
          ),
        )
      }
    },
    test("Gravsearch, known non-member") {
      observeGravsearch(orderBy = false, Some(anythingUser1)).map { observed =>
        assertTrue(
          observed == Observed(
            37,
            List(
              List(
                crossProject,
                "r00",
                "r01",
                "r02",
                "r04",
                "r05",
                "r06",
                "r07",
                "r08",
                "r10",
                "r11",
                "r12",
                "r13",
                "r14",
                "r16",
                "r17",
                "r18",
                "r19",
                "r20",
                "r22",
                "r23",
              ),
              List("r24", "r25", "r26", "r28", "r29", "r30", "r31", "r32", "r34", "r35"),
            ),
          ),
        )
      }
    },
    test("full-text search, anonymous") {
      observeFulltext("Qzpermsearch", None).map { observed =>
        assertTrue(
          observed == Observed(
            24,
            List(
              List(
                crossProject,
                "r01",
                "r02",
                "r04",
                "r05",
                "r07",
                "r08",
                "r10",
                "r11",
                "r13",
                "r14",
                "r16",
                "r17",
                "r19",
                "r20",
                "r23",
                "r25",
                "r26",
                "r28",
                "r29",
                "r31",
                "r32",
                "r34",
                "r35",
              ),
              List(),
            ),
          ),
        )
      }
    },
    test("search by label, anonymous") {
      observeLabel("Qzpermsearch", None).map { observed =>
        assertTrue(
          observed == Observed(
            21,
            List(
              List(
                crossProject,
                "r01",
                "r02",
                "r05",
                "r07",
                "r08",
                "r10",
                "r11",
                "r14",
                "r16",
                "r17",
                "r19",
                "r20",
                "r23",
                "r25",
                "r26",
                "r28",
                "r29",
                "r32",
                "r34",
                "r35",
              ),
              List(),
            ),
          ),
        )
      }
    },
  )
}
