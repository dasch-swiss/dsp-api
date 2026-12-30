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
import org.knora.webapi.slice.admin.domain.model.ListProperties.Position

@RunWith(classOf[DspZTestJUnitRunner])
class UpdateNodePositionQuerySpec extends ZIOSpecDefault {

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

  private val node      = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/node")
  private val parent    = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/parent")
  private val newParent = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/new-parent")

  private val makeRoom =
    """WITH <http://www.knora.org/data/0001/anything>
      |DELETE { ?sibling knora-base:listNodePosition ?position . }
      |INSERT { ?sibling knora-base:listNodePosition ?shiftedPosition . }
      |WHERE { <http://rdfh.ch/lists/0001/new-parent> knora-base:hasSubListNode ?sibling .
      |?sibling knora-base:listNodePosition ?position .
      |FILTER(?position >= 3)
      |BIND(?position + 1 AS ?shiftedPosition) } ;
      |WITH <http://www.knora.org/data/0001/anything>
      |DELETE { <http://rdfh.ch/lists/0001/parent> knora-base:hasSubListNode <http://rdfh.ch/lists/0001/node> .
      |  <http://rdfh.ch/lists/0001/node> knora-base:listNodePosition ?o . }
      |INSERT { <http://rdfh.ch/lists/0001/new-parent> knora-base:hasSubListNode <http://rdfh.ch/lists/0001/node> .
      |  <http://rdfh.ch/lists/0001/node> knora-base:listNodePosition 3 . }
      |WHERE { <http://rdfh.ch/lists/0001/parent> knora-base:hasSubListNode <http://rdfh.ch/lists/0001/node> .
      |  <http://rdfh.ch/lists/0001/node> a knora-base:ListNode ;
      |    knora-base:listNodePosition ?o . }""".stripMargin

  override def spec: Spec[TestEnvironment, Any] = suite("UpdateNodePositionQuerySpec")(
    test("should shift the siblings in between to the left when the node moves to the right") {
      val actual = UpdateNodePositionQuery.build(testProject, node, parent, 1, Position.unsafeFrom(3)).sparql
      assertTrue(
        canonical(actual) == canonical(
          """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
            |WITH <http://www.knora.org/data/0001/anything>
            |DELETE { ?sibling knora-base:listNodePosition ?position . }
            |INSERT { ?sibling knora-base:listNodePosition ?shiftedPosition . }
            |WHERE { <http://rdfh.ch/lists/0001/parent> knora-base:hasSubListNode ?sibling .
            |?sibling knora-base:listNodePosition ?position .
            |FILTER(?position >= 2)
            |FILTER(?position <= 3)
            |BIND(?position + -1 AS ?shiftedPosition) } ;
            |WITH <http://www.knora.org/data/0001/anything>
            |DELETE { <http://rdfh.ch/lists/0001/node> knora-base:listNodePosition ?o . }
            |INSERT { <http://rdfh.ch/lists/0001/node> knora-base:listNodePosition 3 . }
            |WHERE { <http://rdfh.ch/lists/0001/node> a knora-base:ListNode ;
            |    knora-base:listNodePosition ?o . }""".stripMargin,
        ),
      )
    },
    test("should shift the siblings in between to the right when the node moves to the left") {
      val actual = UpdateNodePositionQuery.build(testProject, node, parent, 3, Position.unsafeFrom(0)).sparql
      assertTrue(
        canonical(actual) == canonical(
          """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
            |WITH <http://www.knora.org/data/0001/anything>
            |DELETE { ?sibling knora-base:listNodePosition ?position . }
            |INSERT { ?sibling knora-base:listNodePosition ?shiftedPosition . }
            |WHERE { <http://rdfh.ch/lists/0001/parent> knora-base:hasSubListNode ?sibling .
            |?sibling knora-base:listNodePosition ?position .
            |FILTER(?position >= 0)
            |FILTER(?position <= 2)
            |BIND(?position + 1 AS ?shiftedPosition) } ;
            |WITH <http://www.knora.org/data/0001/anything>
            |DELETE { <http://rdfh.ch/lists/0001/node> knora-base:listNodePosition ?o . }
            |INSERT { <http://rdfh.ch/lists/0001/node> knora-base:listNodePosition 0 . }
            |WHERE { <http://rdfh.ch/lists/0001/node> a knora-base:ListNode ;
            |    knora-base:listNodePosition ?o . }""".stripMargin,
        ),
      )
    },
    test("should close the gap at the old parent and make room at the new one when the parent changes") {
      val actual = UpdateNodePositionQuery
        .buildForNewParent(testProject, node, parent, newParent, Some(1), Position.unsafeFrom(3))
        .sparql
      assertTrue(
        canonical(actual) == canonical(
          s"""PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |WITH <http://www.knora.org/data/0001/anything>
             |DELETE { ?sibling knora-base:listNodePosition ?position . }
             |INSERT { ?sibling knora-base:listNodePosition ?shiftedPosition . }
             |WHERE { <http://rdfh.ch/lists/0001/parent> knora-base:hasSubListNode ?sibling .
             |?sibling knora-base:listNodePosition ?position .
             |FILTER(?position >= 2)
             |BIND(?position + -1 AS ?shiftedPosition) } ;
             |$makeRoom""".stripMargin,
        ),
      )
    },
    test("should leave the old siblings when the parent changes and there is no gap to close") {
      val actual = UpdateNodePositionQuery
        .buildForNewParent(testProject, node, parent, newParent, None, Position.unsafeFrom(3))
        .sparql
      assertTrue(
        canonical(actual) == canonical(
          s"""PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |$makeRoom""".stripMargin,
        ),
      )
    },
  )
}
