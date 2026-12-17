/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListIri

@RunWith(classOf[DspZTestJUnitRunner])
class ListQueriesSpec extends ZIOSpecDefault {

  private val listIri = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/a-list")

  override val spec: Spec[Any, Nothing] = suite("list queries")(
    test("a list is in use when a value points to it or to any node below it") {
      assertTrue(
        IsListInUseQuery.build(listIri).sparql ==
          """|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |
             |ASK
             |WHERE {
             |  <http://rdfh.ch/lists/0001/a-list> knora-base:hasSubListNode* ?childNode .
             |  ?someResource knora-base:valueHasListNode ?childNode .
             |}""".stripMargin,
      )
    },
    test("any list node exists") {
      assertTrue(
        ListNodeExistsQuery.anyNodeExists(listIri).sparql ==
          """|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |
             |ASK
             |WHERE {
             |  <http://rdfh.ch/lists/0001/a-list> a knora-base:ListNode .
             |}""".stripMargin,
      )
    },
    test("a root node exists only when it is marked as a root node") {
      assertTrue(
        ListNodeExistsQuery.rootNodeExists(listIri).sparql ==
          """|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |
             |ASK
             |WHERE {
             |  <http://rdfh.ch/lists/0001/a-list> a knora-base:ListNode ;
             |    knora-base:isRootNode true .
             |}""".stripMargin,
      )
    },
  )
}
