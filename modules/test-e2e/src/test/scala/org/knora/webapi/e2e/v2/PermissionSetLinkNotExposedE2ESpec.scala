/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.e2e.v2

import org.junit.runner.RunWith
import sttp.client4.UriContext
import sttp.model.Uri
import zio.*
import zio.test.*

import org.knora.sparqlbuilder.*
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.anythingUser1
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.TestApiClient

/**
 * `knora-base:hasPermissionSet` is an internal link: no v2 read response may carry it. Reads the same resource, a
 * label search and a full-text search before and after the links are removed from the data graph; no response may
 * mention the link or the permission-set graph, and the resource reads must be identical.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetLinkNotExposedE2ESpec extends E2EZSpec {

  override val rdfDataObjects: List[RdfDataObject] = List(
    RdfDataObject(path = "test_data/project_data/anything-data.ttl", name = "http://www.knora.org/data/0001/anything"),
    RdfDataObject(
      path = "test_data/project_ontologies/anything-onto.ttl",
      name = "http://www.knora.org/ontology/0001/anything",
    ),
  )

  private val dataGraph      = Iri.unsafeFrom("http://www.knora.org/data/0001/anything")
  private val hasPermSet     = Iri.unsafeFrom("http://www.knora.org/ontology/knora-base#hasPermissionSet")
  private val thingWithLabel = "http://rdfh.ch/0001/H6gBWUuJSuuO-CilHV8kQw"

  private def resourceUri(schema: String): Uri = uri"/v2/resources/$thingWithLabel?schema=$schema"

  // The flag marks the reads whose response must not change when the links are removed. Searches check access
  // through the link, so they may.
  private val reads: List[(String, Uri, Boolean)] = List(
    ("resource, complex schema", resourceUri("complex"), true),
    ("resource, simple schema", resourceUri("simple"), true),
    ("label search", uri"/v2/searchbylabel/testding", false),
    ("full-text search", uri"/v2/search/testding", false),
  )

  private def readAll: ZIO[TestApiClient, Throwable, List[(String, String)]] =
    ZIO.foreach(reads) { case (name, uri, _) =>
      TestApiClient.getJsonLd(uri, anythingUser1).flatMap(_.assert200).map(name -> _)
    }

  private val askLinks = sparql"ASK { GRAPH $dataGraph { ?s $hasPermSet ?o } }"

  private def linksExist: ZIO[TriplestoreService, Throwable, Boolean] =
    ZIO.serviceWithZIO[TriplestoreService](_.query(Ask(askLinks.render)))

  private val removePermissionSetLinks = Update(
    sparql"""|DELETE { GRAPH $dataGraph { ?s $hasPermSet ?o } }
             |WHERE  { GRAPH $dataGraph { ?s $hasPermSet ?o } }""".render,
  )

  override def e2eSpec = suite("hasPermissionSet is not exposed by v2 reads")(
    test("resource reads are identical with and without the link, and no read mentions it") {
      for {
        linksBefore <- linksExist
        before      <- readAll
        _           <- ZIO.serviceWithZIO[TriplestoreService](_.query(removePermissionSetLinks))
        linksAfter  <- linksExist
        after       <- readAll
      } yield assertTrue(linksBefore, !linksAfter) &&
        assertTrue(before.forall(_._2.contains("testding"))) &&
        TestResult.allSuccesses(
          before.zip(after).zip(reads.map(_._3)).map { case (((name, b), (_, a)), identicalWithoutLink) =>
            (if (identicalWithoutLink) assertTrue(b == a) ?? name else assertCompletes) &&
            assertTrue(!b.contains("hasPermissionSet"), !b.contains("permissionsets")) ?? name
          },
        )
    },
  )
}
