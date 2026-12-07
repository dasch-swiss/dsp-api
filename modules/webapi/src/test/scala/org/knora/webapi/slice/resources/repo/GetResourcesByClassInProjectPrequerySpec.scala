/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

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

@RunWith(classOf[DspZTestJUnitRunner])
class GetResourcesByClassInProjectPrequerySpec extends ZIOSpecDefault with GoldenTest {

  private def canonical(query: String): String = {
    val parsed = QueryFactory.create(query)
    parsed.getPrefixMapping.clearNsPrefixMap()
    parsed.toString
  }

  implicit val sf: StringFormatter = StringFormatter.getInitializedTestInstance

  private val testProjectIri       = "http://rdfh.ch/projects/0001"
  private val testResourceClassIri = "http://www.knora.org/ontology/0001/anything#Thing".toSmartIri
  private val testOrderByProperty  = "http://www.knora.org/ontology/0001/anything#hasInteger".toSmartIri
  private val testValuePredicate   = "http://www.knora.org/ontology/knora-base#valueHasInteger".toSmartIri

  private val projectMember = User(
    id = "http://rdfh.ch/users/member",
    username = "u",
    email = "u@example.com",
    givenName = "u",
    familyName = "u",
    status = true,
    lang = "en",
    permissions = PermissionsDataADM(
      groupsPerProject = Map("http://rdfh.ch/projects/0001" -> Seq(builtIn.ProjectMember.id.value)),
    ),
  )

  override def spec: Spec[Any, Any] = suite("GetResourcesByClassInProjectPrequery")(
    test("build without orderByProperty should produce the expected SPARQL query") {
      val actual = GetResourcesByClassInProjectPrequery
        .build(
          projectIri = testProjectIri,
          resourceClassIri = testResourceClassIri,
          maybeOrderByProperty = None,
          maybeOrderByValuePredicate = None,
          offset = 0,
          limit = 25,
          user = SystemUser,
        )
        .sparql
      val expected =
        """|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
           |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
           |SELECT DISTINCT ?resource
           |WHERE { ?resource knora-base:attachedToProject <http://rdfh.ch/projects/0001> ;
           |    rdf:type <http://www.knora.org/ontology/0001/anything#Thing> .
           |FILTER NOT EXISTS { ?resource knora-base:isDeleted true . } }
           |ORDER BY ASC( ?resource )
           |LIMIT 25
           |OFFSET 0""".stripMargin
      assertTrue(canonical(actual) == canonical(expected))
    },
    test("build with orderByProperty should produce the expected SPARQL query") {
      val actual = GetResourcesByClassInProjectPrequery
        .build(
          projectIri = testProjectIri,
          resourceClassIri = testResourceClassIri,
          maybeOrderByProperty = Some(testOrderByProperty),
          maybeOrderByValuePredicate = Some(testValuePredicate),
          offset = 0,
          limit = 25,
          user = SystemUser,
        )
        .sparql
      val expected =
        """|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
           |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
           |SELECT DISTINCT ?resource
           |WHERE { ?resource knora-base:attachedToProject <http://rdfh.ch/projects/0001> ;
           |    rdf:type <http://www.knora.org/ontology/0001/anything#Thing> .
           |FILTER NOT EXISTS { ?resource knora-base:isDeleted true . }
           |OPTIONAL { ?resource <http://www.knora.org/ontology/0001/anything#hasInteger> ?orderByValue .
           |?orderByValue knora-base:valueHasInteger ?orderByValueLiteral .
           |FILTER NOT EXISTS { ?resource <http://www.knora.org/ontology/0001/anything#hasInteger> ?otherOrderByValue .
           |{ ?otherOrderByValue knora-base:valueHasInteger ?otherOrderByValueLiteral .
           |FILTER ( ?otherOrderByValueLiteral < ?orderByValueLiteral ) } } } }
           |ORDER BY ASC( ?orderByValueLiteral ) ASC( ?resource )
           |LIMIT 25
           |OFFSET 0""".stripMargin
      assertTrue(canonical(actual) == canonical(expected))
    },
    test("build with non-zero offset should include correct offset") {
      val actual = GetResourcesByClassInProjectPrequery
        .build(
          projectIri = testProjectIri,
          resourceClassIri = testResourceClassIri,
          maybeOrderByProperty = None,
          maybeOrderByValuePredicate = None,
          offset = 50,
          limit = 25,
          user = SystemUser,
        )
        .sparql
      val expected =
        """|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
           |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
           |SELECT DISTINCT ?resource
           |WHERE { ?resource knora-base:attachedToProject <http://rdfh.ch/projects/0001> ;
           |    rdf:type <http://www.knora.org/ontology/0001/anything#Thing> .
           |FILTER NOT EXISTS { ?resource knora-base:isDeleted true . } }
           |ORDER BY ASC( ?resource )
           |LIMIT 25
           |OFFSET 50""".stripMargin
      assertTrue(canonical(actual) == canonical(expected))
    },
    test("build for a project member checks read access before ORDER BY, OFFSET and LIMIT") {
      val actual = GetResourcesByClassInProjectPrequery
        .build(
          projectIri = testProjectIri,
          resourceClassIri = testResourceClassIri,
          maybeOrderByProperty = Some(testOrderByProperty),
          maybeOrderByValuePredicate = Some(testValuePredicate),
          offset = 25,
          limit = 25,
          user = projectMember,
        )
        .sparql
      assertGolden(actual, "permissionChecked")
    },
  )
}
