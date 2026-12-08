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
import org.knora.webapi.messages.util.rdf.JsonLDArray
import org.knora.webapi.messages.util.rdf.JsonLDKeywords
import org.knora.webapi.messages.util.rdf.JsonLDObject
import org.knora.webapi.messages.util.rdf.JsonLDUtil
import org.knora.webapi.sharedtestdata.SharedTestDataADM.anythingUser1
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraGroupRepo.builtIn
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.TestApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class ListingPermissionsCharacterizationE2ESpec extends E2EZSpec {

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

  private val iriPrefix     = "http://rdfh.ch/0877/permsearch-"
  private val crossPrefix   = "http://rdfh.ch/0001/permsearch-"
  private val projectHeader = "x-knora-accept-project"
  private val project0877   = "http://rdfh.ch/projects/0877"
  private val thingClass    = "http://0.0.0.0:3333/ontology/0001/anything/v2#Thing"

  private val permsearchMember = User(
    id = "http://rdfh.ch/users/permsearch-member",
    username = "permsearch.member",
    email = "permsearch.member@example.org",
    givenName = "Permsearch",
    familyName = "Member",
    status = true,
    lang = "en",
    permissions = PermissionsDataADM(
      groupsPerProject = Map(project0877 -> List(builtIn.ProjectMember.id.value)),
    ),
  )

  private def short(iri: String): String = iri.stripPrefix(iriPrefix).stripPrefix(crossPrefix)

  private def graphItems(jsonLd: String): List[JsonLDObject] = {
    val body = JsonLDUtil.parseJsonLD(jsonLd).body
    body.value.get(JsonLDKeywords.GRAPH) match {
      case Some(a: JsonLDArray) => a.value.toList.collect { case o: JsonLDObject => o }
      case _                    => if (body.value.contains(JsonLDKeywords.ID)) List(body) else Nil
    }
  }

  private def itemId(o: JsonLDObject): String = short(o.getRequiredString(JsonLDKeywords.ID).getOrElse("?"))

  private def resourcesByClass(page: Int, user: Option[User]) =
    TestApiClient
      .getJsonLd(uri"/v2/resources?resourceClass=$thingClass&page=$page", user, _.header(projectHeader, project0877))
      .flatMap(_.assert200)
      .map(graphItems(_).map(itemId))

  // Nodes and the edges (source -> target, per property) of the graph route.
  private def graph(start: String, direction: String, user: Option[User]) =
    TestApiClient
      .getJsonLd(uri"/v2/graph/$start?depth=1&direction=$direction", user, identity)
      .flatMap(_.assert200)
      .map(summary)

  private def summary(jsonLd: String): String = {
    val items = graphItems(jsonLd)
    val edges = items.flatMap { n =>
      n.value.toList.filterNot(_._1.startsWith("@")).flatMap { case (k, v) =>
        val vs = v match { case a: JsonLDArray => a.value.toList; case o => List(o) }
        vs.collect { case o: JsonLDObject => s"${itemId(n)} -${k.split('#').last}-> ${itemId(o)}" }
      }
    }
    s"nodes=${items.map(itemId)} edges=$edges"
  }

  private def ids(range: Range): List[String] = range.toList.map(i => f"r$i%02d")

  private val anonPage0 =
    List("r01", "r02", "r04", "r05", "r07", "r08", "r10", "r11", "r13", "r14", "r16", "r17", "r19", "r20", "r22", "r23")
  private val anonPage1  = List("r25", "r26", "r28", "r29", "r31", "r32", "r34", "r35")
  private val knownPage0 = List(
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
    "r24",
  )
  private val knownPage1 = List("r25", "r26", "r28", "r29", "r30", "r31", "r32", "r34", "r35")

  private val anonReadable  = anonPage0 ++ anonPage1
  private val knownReadable = knownPage0 ++ knownPage1

  override def e2eSpec = suite("listing readers over permission-restricted resources")(
    // The 36 anything:Thing resources of project 0877 are checked inside the query, before ORDER BY and LIMIT,
    // so a page is full whenever enough readable resources remain: anonymous 24 then 0, anythingUser1 25 then 5
    // (30 readable), the 0877 member 25 then 11.
    test("resources by class and project, anonymous: the check is inside the query, so the first page holds all 24") {
      for {
        p0 <- resourcesByClass(0, None)
        p1 <- resourcesByClass(1, None)
      } yield assertTrue(p0 == anonReadable, p0.size == 24, p1.isEmpty)
    },
    test("resources by class and project, known user outside 0877: pages are full, 25 then the remaining 5") {
      for {
        p0 <- resourcesByClass(0, Some(anythingUser1))
        p1 <- resourcesByClass(1, Some(anythingUser1))
      } yield assertTrue(p0 == knownReadable.take(25), p0.size == 25, p1 == knownReadable.drop(25), p1.size == 5)
    },
    test("resources by class and project, member of 0877: every resource is readable, so the pages are full") {
      for {
        p0 <- resourcesByClass(0, Some(permsearchMember))
        p1 <- resourcesByClass(1, Some(permsearchMember))
      } yield assertTrue(p0 == ids(0 to 24), p1 == ids(25 to 35))
    },
    // The graph route checks nodes and link values inside the query and keeps its Scala filter as a second check.
    // The fixture has fewer links than max-graph-breadth (50), so the result is the same as with the Scala filter alone.
    test("graph route, outbound from r02: a link target the user cannot read is left out") {
      for {
        anon  <- graph(s"${iriPrefix}r02", "outbound", None)
        known <- graph(s"${iriPrefix}r02", "outbound", Some(anythingUser1))
      } yield assertTrue(
        anon == "nodes=List(crossproject, r02) edges=List(r02 -hasOtherThing-> crossproject)",
        known == "nodes=List(crossproject, memberonly, r02) edges=List(r02 -hasOtherThing-> crossproject, " +
          "r02 -hasOtherThing-> memberonly)",
      )
    },
    test("graph route, inbound to the cross-project target: all sources are readable") {
      for {
        anon  <- graph(s"${crossPrefix}crossproject", "inbound", None)
        known <- graph(s"${crossPrefix}crossproject", "inbound", Some(anythingUser1))
      } yield assertTrue(
        anon == known,
        anon == "nodes=List(crossproject, r02, r23) edges=List(r02 -hasOtherThing-> crossproject, " +
          "r23 -hasOtherThing-> crossproject)",
      )
    },
    // r01 and the cross-project target are readable by anyone; only the link value r01 -> crossproject is
    // restricted to members of 0877, the project of the link's source r01. The member holds no role in 0001,
    // the project of the inbound start node, so seeing the inbound edge proves the link value is checked in
    // the source node's project: a check in the start node's project would hide it from the member.
    test("graph route, outbound from r01: a link value the user cannot read hides the edge, not the nodes") {
      for {
        anon   <- graph(s"${iriPrefix}r01", "outbound", None)
        member <- graph(s"${iriPrefix}r01", "outbound", Some(permsearchMember))
      } yield assertTrue(
        anon == "nodes=List(r01) edges=List()",
        member == "nodes=List(crossproject, r01) edges=List(r01 -hasThingDocument-> crossproject)",
      )
    },
    test("graph route, inbound to the cross-project target: a link value only a 0877 member can read") {
      for {
        anon   <- graph(s"${crossPrefix}crossproject", "inbound", None)
        member <- graph(s"${crossPrefix}crossproject", "inbound", Some(permsearchMember))
      } yield assertTrue(
        !anon.contains("r01"),
        member.contains("r01 -hasThingDocument-> crossproject"),
      )
    },
  )
}
