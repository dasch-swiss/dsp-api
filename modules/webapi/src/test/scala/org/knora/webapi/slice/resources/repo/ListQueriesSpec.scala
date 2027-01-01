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
    test("a list is in use when a value or a property points to it or to any node below it") {
      assertTrue(
        IsListInUseQuery.build(listIri).sparql ==
          """|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |PREFIX salsah-gui: <http://www.knora.org/ontology/salsah-gui#>
             |
             |ASK
             |WHERE {
             |  {
             |    <http://rdfh.ch/lists/0001/a-list> knora-base:hasSubListNode* ?node .
             |    ?value knora-base:valueHasListNode ?node .
             |  } UNION {
             |    <http://rdfh.ch/lists/0001/a-list> knora-base:hasSubListNode* ?node .
             |    BIND(CONCAT("hlist=<", STR(?node), ">") AS ?guiAttribute)
             |    ?property salsah-gui:guiAttribute ?guiAttribute .
             |  }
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
    test("a node exists in a branch when it is the top node of the branch or on any level below it") {
      val nodeIri = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/a-node")
      assertTrue(
        ListNodeExistsQuery.nodeExistsInBranch(nodeIri, listIri).sparql ==
          """|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |
             |ASK
             |WHERE {
             |  <http://rdfh.ch/lists/0001/a-node> ^knora-base:hasSubListNode* <http://rdfh.ch/lists/0001/a-list> .
             |}""".stripMargin,
      )
    },
  )
}
