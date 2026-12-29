/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.apache.jena.update.UpdateFactory
import org.junit.runner.RunWith
import zio.NonEmptyChunk
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.*
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListIri

@RunWith(classOf[DspZTestJUnitRunner])
class DeleteNodeQuerySpec extends ZIOSpecDefault {

  private def canonical(query: String): String = {
    val update = UpdateFactory.create(query)
    update.getPrefixMapping.clearNsPrefixMap()
    update.toString
  }

  private val testProject = KnoraProject(
    ProjectIri.unsafeFrom("http://rdfh.ch/projects/0001"),
    Shortname.unsafeFrom("anything"),
    Shortcode.unsafeFrom("0001"),
    None,
    NonEmptyChunk(Description.unsafeFrom(StringLiteralV2.from("Test project"))),
    List.empty,
    None,
    SelfJoin.CannotJoin,
    None,
    Set.empty,
    Set.empty,
  )

  private val testNodeIri = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/test-node")

  override def spec: Spec[TestEnvironment, Any] = suite("DeleteNodeQuerySpec")(
    test("should delete a root node, all nodes below it and the link from its parent") {
      val actual = DeleteNodeQuery.deleteRootNode(testNodeIri, testProject).sparql
      assertTrue(
        canonical(actual) == canonical(
          """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
            |WITH <http://www.knora.org/data/0001/anything>
            |DELETE { ?node ?p ?o .
            |?parentNode knora-base:hasSubListNode <http://rdfh.ch/lists/0001/test-node> . }
            |WHERE { <http://rdfh.ch/lists/0001/test-node> knora-base:hasSubListNode* ?node .
            |?node a knora-base:ListNode ;
            |    ?p ?o .
            |OPTIONAL { ?parentNode knora-base:hasSubListNode <http://rdfh.ch/lists/0001/test-node> . } }""".stripMargin,
        ),
      )
    },
    test("should also shift the siblings after a child node to the left") {
      val actual = DeleteNodeQuery
        .deleteChildNode(testNodeIri, ListIri.unsafeFrom("http://rdfh.ch/lists/0001/parent"), 2, testProject)
        .sparql
      assertTrue(
        canonical(actual) == canonical(
          """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
            |WITH <http://www.knora.org/data/0001/anything>
            |DELETE { ?node ?p ?o .
            |?parentNode knora-base:hasSubListNode <http://rdfh.ch/lists/0001/test-node> . }
            |WHERE { <http://rdfh.ch/lists/0001/test-node> knora-base:hasSubListNode* ?node .
            |?node a knora-base:ListNode ;
            |    ?p ?o .
            |OPTIONAL { ?parentNode knora-base:hasSubListNode <http://rdfh.ch/lists/0001/test-node> . } } ;
            |WITH <http://www.knora.org/data/0001/anything>
            |DELETE { ?sibling knora-base:listNodePosition ?position . }
            |INSERT { ?sibling knora-base:listNodePosition ?shiftedPosition . }
            |WHERE { <http://rdfh.ch/lists/0001/parent> knora-base:hasSubListNode ?sibling .
            |?sibling knora-base:listNodePosition ?position .
            |FILTER(?position >= 3)
            |BIND(?position + -1 AS ?shiftedPosition) }""".stripMargin,
        ),
      )
    },
    test("should delete from the graph of the given project") {
      val otherProject = testProject.copy(
        shortcode = Shortcode.unsafeFrom("0803"),
        shortname = Shortname.unsafeFrom("incunabula"),
      )
      val nodeIri = ListIri.unsafeFrom("http://rdfh.ch/lists/0803/book-list-node")
      val actual  = DeleteNodeQuery.deleteRootNode(nodeIri, otherProject).sparql
      assertTrue(
        canonical(actual) == canonical(
          """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
            |WITH <http://www.knora.org/data/0803/incunabula>
            |DELETE { ?node ?p ?o .
            |?parentNode knora-base:hasSubListNode <http://rdfh.ch/lists/0803/book-list-node> . }
            |WHERE { <http://rdfh.ch/lists/0803/book-list-node> knora-base:hasSubListNode* ?node .
            |?node a knora-base:ListNode ;
            |    ?p ?o .
            |OPTIONAL { ?parentNode knora-base:hasSubListNode <http://rdfh.ch/lists/0803/book-list-node> . } }""".stripMargin,
        ),
      )
    },
  )
}
