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

/**
 * Pins what Gravsearch, full-text search and label search return over a fixture of 36 resources in project 0877 plus two
 * in project 0001, 12 of them hidden from an anonymous user, with a page size of 25. The second 0001 resource is
 * readable only by members of 0001, such as anythingUser1.
 *
 * All three check read access inside the query, so counts and pages cover only what the user can read: Gravsearch
 * counts the 25 resources the anonymous user can read (32 for anythingUser1, a member of 0001 only), full-text search 24 and label search
 * 21, and the first page is full, so page 1 holds only what exceeds 25. r22 is readable but matches full-text only
 * through a value the anonymous user cannot read, so full-text search leaves it out.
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

  // The main resources of a result page, in response order.
  private def pageItems(jsonLd: String): List[JsonLDObject] = {
    val body    = JsonLDUtil.parseJsonLD(jsonLd).body
    val element = body.value.getOrElse(JsonLDKeywords.GRAPH, body)
    val items   = element match {
      case obj: JsonLDObject if obj.value.isEmpty || !obj.value.contains(JsonLDKeywords.ID) => Seq.empty
      case array: JsonLDArray                                                               => array.value
      case other                                                                            => Seq(other)
    }
    items.toList.collect { case o: JsonLDObject => o }
  }

  private def idOf(o: JsonLDObject): Option[String] =
    o.getRequiredString(JsonLDKeywords.ID).toOption.map(_.stripPrefix(iriPrefix))

  // Main resource ids of a result page, in response order, without the fixture's IRI prefix.
  private def pageIds(jsonLd: String): List[String] = pageItems(jsonLd).flatMap(idOf)

  private def hasProperty(o: JsonLDObject, localName: String): Boolean =
    o.value.keys.exists(_.endsWith(localName))

  private val permsearchPrefixes =
    """PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
      |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
      |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>""".stripMargin

  // A Gravsearch query over anything:Thing; `construct` and `where` are added to the main resource's patterns.
  private def thingQuery(construct: String, where: String, orderBy: String = "")(offset: Int): String =
    s"""$permsearchPrefixes
       |CONSTRUCT {
       |    ?thing knora-api:isMainResource true .
       |    $construct
       |} WHERE {
       |    ?thing a anything:Thing .
       |    $where
       |}
       |$orderBy
       |OFFSET $offset""".stripMargin

  // The count and the main resources of the first page of a Gravsearch query.
  private def observeFirstPage(query: Int => String, user: Option[User]) =
    for {
      n <- TestApiClient
             .postJsonLdDocument(uri"/v2/searchextended/count", query(0), user, identity)
             .flatMap(_.assert200)
             .flatMap(d => ZIO.fromEither(d.body.getRequiredInt(OntologyConstants.SchemaOrg.NumberOfItems)))
      items <- postGravsearchQuery(query(0), user).flatMap(_.assert200).map(pageItems)
    } yield (n, items)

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

  // A member of project 0877 only (permsearch-admin.ttl), not of 0001.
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

  private val crossProject = "http://rdfh.ch/0001/permsearch-crossproject"
  private val memberOnly   = "http://rdfh.ch/0001/permsearch-memberonly"

  // Resources the anonymous user can read whose text value it can read as well.
  private val visibleTextIds = List(
    "r01",
    "r04",
    "r05",
    "r07",
    "r08",
    "r10",
    "r11",
    "r13",
    "r16",
    "r17",
    "r19",
    "r20",
    "r23",
    "r25",
    "r28",
    "r29",
    "r31",
    "r32",
    "r35",
  )

  private def linkTargetWhere(label: String, optional: Boolean): String = {
    val patterns =
      s"""?thing anything:hasOtherThing ?other .
         |?other rdfs:label ?otherLabel .
         |FILTER(?otherLabel = "$label")""".stripMargin
    if optional then s"OPTIONAL { $patterns }" else patterns
  }

  private val memberOnlyOptional   = linkTargetWhere("Qzpermsearch member-only target", optional = true)
  private val memberOnlyRequired   = linkTargetWhere("Qzpermsearch member-only target", optional = false)
  private val crossProjectRequired = linkTargetWhere("Qzpermsearch cross-project target", optional = false)

  private val unionWhere =
    s"""{ ?thing anything:hasText ?text . }
       |UNION
       |{ $memberOnlyRequired }""".stripMargin

  // Gravsearch rejects an OPTIONAL inside a UNION branch.
  private val optionalInUnionWhere =
    s"""{
       |  ?thing anything:hasOtherThing ?x .
       |  ?x rdfs:label ?xLabel .
       |  FILTER(?xLabel = "Qzpermsearch cross-project target")
       |  $memberOnlyOptional
       |} UNION {
       |  ?thing anything:hasText ?text .
       |}""".stripMargin

  // Unbound text first (the resource without one and the 5 with a hidden one, in IRI order), then by text value.
  private val orderedByText: List[String] = List(
    crossProject,
    "r02",
    "r14",
    "r22",
    "r26",
    "r34",
    "r10",
    "r07",
    "r05",
    "r20",
    "r01",
    "r35",
    "r16",
    "r31",
    "r29",
    "r08",
    "r25",
    "r23",
    "r04",
    "r19",
    "r17",
    "r32",
    "r13",
    "r11",
    "r28",
  )

  override def e2eSpec = suite("search over permission-restricted resources")(
    test("Gravsearch, anonymous") {
      observeGravsearch(orderBy = false, None).map { observed =>
        assertTrue(
          observed == Observed(
            25,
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
    test("Gravsearch ordered by label, anonymous") {
      observeGravsearch(orderBy = true, None).map { observed =>
        assertTrue(
          observed == Observed(
            25,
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
                "r02",
                "r19",
                "r17",
                "r34",
                "r32",
                "r11",
                "r28",
              ),
              List(),
            ),
          ),
        )
      }
    },
    test("Gravsearch, known non-member") {
      observeGravsearch(orderBy = false, Some(anythingUser1)).map { observed =>
        assertTrue(
          observed == Observed(
            32,
            List(
              List(
                crossProject,
                memberOnly,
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
                "r25",
                "r26",
              ),
              List(
                "r28",
                "r29",
                "r30",
                "r31",
                "r32",
                "r34",
                "r35",
              ),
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
    test("Gravsearch, required value, anonymous: resources whose value is hidden are not returned") {
      observeFirstPage(thingQuery("?thing anything:hasText ?text .", "?thing anything:hasText ?text ."), None).map {
        case (n, items) =>
          assertTrue(
            n == 19,
            items.flatMap(idOf) == visibleTextIds,
            items.forall(hasProperty(_, "hasText")),
          )
      }
    },
    test("Gravsearch, optional value, anonymous: a hidden value leaves the variable unbound") {
      observeFirstPage(
        thingQuery("?thing anything:hasText ?text .", "OPTIONAL { ?thing anything:hasText ?text . }"),
        None,
      ).map { case (n, items) =>
        val (withText, withoutText) = items.partition(hasProperty(_, "hasText"))
        assertTrue(
          n == 25,
          withText.flatMap(idOf) == visibleTextIds,
          withoutText.flatMap(idOf) == List(crossProject, "r02", "r14", "r22", "r26", "r34"),
        )
      }
    },
    test("Gravsearch, optional link target, anonymous: a hidden target leaves the variable unbound") {
      observeFirstPage(thingQuery("?thing anything:hasOtherThing ?other .", memberOnlyOptional), None).map {
        case (n, items) =>
          assertTrue(n == 25, items.size == 25, !items.exists(hasProperty(_, "hasOtherThingValue")))
      }
    },
    test("Gravsearch, optional link target, member of the target's project: the target is bound") {
      observeFirstPage(
        thingQuery("?thing anything:hasOtherThing ?other .", memberOnlyOptional),
        Some(anythingUser1),
      ).map { case (n, items) =>
        assertTrue(
          n == 32,
          items.size == 25,
          items.filter(hasProperty(_, "hasOtherThingValue")).flatMap(idOf) == List("r02"),
        )
      }
    },
    test("Gravsearch, required link target in another project, anonymous: the target's own grants decide") {
      for {
        hidden  <- observeFirstPage(thingQuery("?thing anything:hasOtherThing ?other .", memberOnlyRequired), None)
        visible <- observeFirstPage(thingQuery("?thing anything:hasOtherThing ?other .", crossProjectRequired), None)
      } yield assertTrue(
        hidden._1 == 0,
        hidden._2.isEmpty,
        visible._1 == 2,
        visible._2.flatMap(idOf) == List("r02", "r23"),
      )
    },
    test("Gravsearch, required link target in another project, member of the target's project but not the source's") {
      observeFirstPage(
        thingQuery("?thing anything:hasOtherThing ?other .", memberOnlyRequired),
        Some(anythingUser1),
      ).map { case (n, items) =>
        assertTrue(n == 1, items.flatMap(idOf) == List("r02"))
      }
    },
    test("Gravsearch, UNION branch with a hidden link target, anonymous: only the other branch matches") {
      observeFirstPage(thingQuery("?thing anything:hasOtherThing ?other .", unionWhere), None).map { case (n, items) =>
        assertTrue(n == 19, items.flatMap(idOf) == visibleTextIds)
      }
    },
    test("Gravsearch, UNION branch with a link target in another project, member of the target's project") {
      observeFirstPage(thingQuery("?thing anything:hasOtherThing ?other .", unionWhere), Some(anythingUser1)).map {
        case (n, items) => assertTrue(n == 26, items.size == 25, items.flatMap(idOf).contains("r02"))
      }
    },
    test("Gravsearch, OPTIONAL inside a UNION branch is rejected, so no check has to cover that shape") {
      postGravsearchQuery(thingQuery("?thing anything:hasOtherThing ?other .", optionalInUnionWhere)(0), None).map {
        response =>
          assertTrue(response.code.code == 400, response.body.left.exists(_.contains("Nested blocks are not allowed")))
      }
    },
    test("Gravsearch, link target in project 0001, member of 0877 only: a target readable by 0001 members is hidden") {
      for {
        hidden <- observeFirstPage(
                    thingQuery("?thing anything:hasOtherThing ?other .", memberOnlyRequired),
                    Some(permsearchMember),
                  )
        optional <- observeFirstPage(
                      thingQuery("?thing anything:hasOtherThing ?other .", memberOnlyOptional),
                      Some(permsearchMember),
                    )
        visible <- observeFirstPage(
                     thingQuery("?thing anything:hasOtherThing ?other .", crossProjectRequired),
                     Some(permsearchMember),
                   )
      } yield assertTrue(
        hidden._1 == 0,
        hidden._2.isEmpty,
        !optional._2.exists(hasProperty(_, "hasOtherThingValue")),
        visible._1 == 2,
        visible._2.flatMap(idOf) == List("r02", "r23"),
      )
    },
    test("Gravsearch, FILTER NOT EXISTS, anonymous: a hidden value still excludes the resource") {
      observeFirstPage(thingQuery("", "FILTER NOT EXISTS { ?thing anything:hasText ?text . }"), None).map {
        case (n, items) => assertTrue(n == 1, items.flatMap(idOf) == List(crossProject))
      }
    },
    test("Gravsearch, ORDER BY a value, anonymous: a hidden value sorts as unbound") {
      observeFirstPage(
        thingQuery(
          "?thing anything:hasText ?text .",
          "OPTIONAL { ?thing anything:hasText ?text . }",
          "ORDER BY ?text",
        ),
        None,
      ).map { case (n, items) =>
        assertTrue(n == 25, items.flatMap(idOf) == orderedByText)
      }
    },
    test("the Scala post-filter removes nothing the query returned") {
      val users = List(None, Some(anythingUser1))
      ZIO
        .foreach(users) { user =>
          for {
            gravsearch <- observeGravsearch(orderBy = false, user)
            fulltext   <- observeFulltext("Qzpermsearch", user)
            label      <- observeLabel("Qzpermsearch", user)
            required   <- observeFirstPage(
                          thingQuery("?thing anything:hasText ?text .", "?thing anything:hasText ?text ."),
                          user,
                        )
          } yield List(gravsearch, fulltext, label).map(o => o.count == o.pages.flatten.size) :+
            (required._1 == required._2.size && required._2.forall(hasProperty(_, "hasText")))
        }
        .map(results => assertTrue(results.flatten.forall(identity), results.flatten.size == 8))
    },
  )
}
