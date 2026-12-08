/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import org.apache.jena.query.QueryFactory
import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.GoldenTest
import org.knora.webapi.messages.IriConversions.ConvertibleIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.admin.responder.permissionsmessages.PermissionsDataADM
import org.knora.webapi.messages.util.KnoraSystemInstances.Users.SystemUser
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraGroupRepo.builtIn
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.search.DataGraphs
import org.knora.webapi.util.FusekiLucenceQuery

@RunWith(classOf[DspZTestJUnitRunner])
class SearchQueriesSpec extends ZIOSpecDefault with GoldenTest {

  implicit val sf: StringFormatter = StringFormatter.getInitializedTestInstance

  private val luceneQuery     = FusekiLucenceQuery.unsafeFrom("Anton*")
  private val anything        = InternalIri("http://www.knora.org/data/0001/anything")
  private val scopedToProject = Some(DataGraphs(anything))
  // Given out of IRI order, so the golden also pins that the graphs render sorted.
  private val scopedToTwoProjects =
    Some(DataGraphs(InternalIri("http://www.knora.org/data/0803/incunabula"), anything))
  private val knownUser = User(
    id = "http://rdfh.ch/users/known",
    username = "u",
    email = "u@example.com",
    givenName = "u",
    familyName = "u",
    status = true,
    lang = "en",
    permissions = PermissionsDataADM(Map.empty, Map.empty),
  )
  private val projectMember = knownUser.copy(
    permissions = PermissionsDataADM(
      groupsPerProject = Map("http://rdfh.ch/projects/0001" -> Seq(builtIn.ProjectMember.id.value)),
    ),
  )

  private val resourceClassIri =
    ResourceClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing".toSmartIri)

  // The legacy `SearchQueriesSpec__*.txt` fixtures (those read by `legacy`, not the `assertGolden` ones) are the
  // verbatim output of the string-interpolating predecessor of SearchQueries — they are kept byte-unchanged and are
  // compared after canonicalisation by Jena, which normalises whitespace and prefix expansion but nothing else. Every
  // invariant listed below is visible in the canonical form, so it is still pinned.
  private def legacy(name: String): String = {
    val resource = s"org/knora/webapi/responders/v2/SearchQueriesSpec__$name.txt"
    val stream   = Option(getClass.getClassLoader.getResourceAsStream(resource))
      .getOrElse(throw new IllegalStateException(s"Legacy query fixture not found on the classpath: $resource"))
    try new String(stream.readAllBytes(), "UTF-8")
    finally stream.close()
  }

  private def canonical(query: String): String = {
    val parsed = QueryFactory.create(query)
    parsed.getPrefixMapping.clearNsPrefixMap()
    parsed.toString
  }

  // The predecessor emitted `attachedToProject` for a project limit; the builders no longer do (a known project is a
  // data graph, an unknown one never reaches the builders). The fixtures that carry the join are compared without that
  // one statement, so every other part of them stays pinned.
  private val legacyProjectJoin =
    "?resource <http://www.knora.org/ontology/knora-base#attachedToProject> <http://rdfh.ch/projects/0001> ."

  private def matchesLegacyWithoutProjectJoin(actual: String, name: String) = {
    val fixture = legacy(name)
    assertTrue(
      fixture.contains(legacyProjectJoin),
      canonical(actual) == canonical(fixture.replace(legacyProjectJoin, "")),
    )
  }

  // Invariants these fixtures exist to protect. All were once broken silently, because a fixture pins the query
  // and cannot tell a correct query from a plausible one — check them by eye when changing a query:
  //
  //  - The text:query list must carry an explicit hit limit. Without one Jena caps the Lucene lookup at 10'000
  //    hits and silently drops matches before the project/class filters apply (DEV-6822).
  //  - The class restriction must use rdfs:subClassOf* — never subClassOf?. The subclass closure is not
  //    materialised and there is no query-time inference, so zero-or-one silently excluded every class more than
  //    one hop below the target, returning no results at all for deeper hierarchies (DEV-6833).
  //  - Standoff must be excluded by predicate (?valueObjectProperty != knora-base:valueHasStandoff), not by the
  //    object's type. `?valueObjectValue a knora-base:StandoffTag` matches nothing: standoff nodes carry concrete
  //    subclass types and nothing infers the base class (DEV-6833).
  //  - The count query asserts resource-ness via knora-base:creationDate rather than a subClassOf* walk to
  //    knora-base:Resource; see the note on selectCountByLabel and DEV-6850.
  //  - A data graph wraps only the text:query statement in GRAPH <dataGraph> { }, in the count and page queries
  //    alike, and no attachedToProject restriction is emitted. The class walk and every other pattern stay outside:
  //    the class walk reads ontology graphs, so a wider GRAPH returns no rows. Without a data graph the lookup is
  //    unscoped (docs/adr/0012-graph-scoped-lucene-text-lookups.md). Several data graphs render as a UNION of such
  //    GRAPH blocks, one per graph in IRI order, around the same statement.
  //
  // New cases use exact-text goldens (`GoldenTest`), not legacy fixtures.
  override def spec: Spec[TestEnvironment, Any] = suite("SearchQueriesSpec")(
    test(
      "selectCountByLabel should produce the correct query with a resource class filter (legacy fixture without the project join)",
    ) {
      val query = SearchQueries.selectCountByLabel(luceneQuery, None, Some(resourceClassIri), SystemUser)
      matchesLegacyWithoutProjectJoin(query.sparql, "countWithProjectAndClass")
    },
    test("selectCountByLabel should produce the correct query without filters") {
      val query = SearchQueries.selectCountByLabel(luceneQuery, None, None, SystemUser)
      assertTrue(canonical(query.sparql) == canonical(legacy("countNoFilters")))
    },
    test(
      "constructSearchByLabel should produce the correct query with a resource class filter (legacy fixture without the project join)",
    ) {
      val query = SearchQueries.constructSearchByLabel(luceneQuery, None, Some(resourceClassIri), 25, 0, SystemUser)
      matchesLegacyWithoutProjectJoin(query.sparql, "searchWithProjectAndClass")
    },
    test("constructSearchByLabel should produce the correct query without filters") {
      val query = SearchQueries.constructSearchByLabel(luceneQuery, None, None, 25, 0, SystemUser)
      assertTrue(canonical(query.sparql) == canonical(legacy("searchNoFilters")))
    },
    test("search terms are SPARQL-escaped exactly once") {
      // FusekiLucenceQuery.getQueryString is already SPARQL-escaped; the DSL literal must escape the raw value.
      val query = SearchQueries.selectCountByLabel(FusekiLucenceQuery.unsafeFrom("O'Brien*"), None, None, SystemUser)
      assertTrue(
        query.sparql.contains("""(rdfs:label "O\'Brien*" """),
        !query.sparql.contains("""\\'"""),
      )
    },
    suite("for a user who is not a system admin")(
      test("count query") {
        val query = SearchQueries.selectCountByLabel(luceneQuery, None, None, knownUser)
        assertGolden(query.sparql, "permissionCheckedCount")
      },
      test("page query") {
        val query = SearchQueries.constructSearchByLabel(luceneQuery, None, None, 25, 0, knownUser)
        assertGolden(query.sparql, "permissionCheckedSearch")
      },
    ),
    suite("scoped to a known project")(
      test("count query with class limit") {
        val query = SearchQueries.selectCountByLabel(luceneQuery, scopedToProject, Some(resourceClassIri), SystemUser)
        assertGolden(query.sparql, "scopedCountWithClass")
      },
      test("page query with class limit") {
        val query =
          SearchQueries.constructSearchByLabel(luceneQuery, scopedToProject, Some(resourceClassIri), 25, 0, SystemUser)
        assertGolden(query.sparql, "scopedSearchWithClass")
      },
      test("count query for a project member") {
        val query = SearchQueries.selectCountByLabel(luceneQuery, scopedToProject, None, projectMember)
        assertGolden(query.sparql, "scopedPermissionCheckedCount")
      },
      test("page query for a project member") {
        val query = SearchQueries.constructSearchByLabel(luceneQuery, scopedToProject, None, 25, 0, projectMember)
        assertGolden(query.sparql, "scopedPermissionCheckedSearch")
      },
    ),
    test("count query scoped to two projects") {
      val query = SearchQueries.selectCountByLabel(luceneQuery, scopedToTwoProjects, Some(resourceClassIri), SystemUser)
      assertGolden(query.sparql, "twoGraphsCountWithClass")
    },
  )
}
