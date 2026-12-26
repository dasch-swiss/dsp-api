/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.apache.jena.query.DatasetFactory
import org.apache.jena.rdf.model.Model
import org.apache.jena.sparql.modify.request.UpdateDataInsert
import org.apache.jena.update.UpdateAction
import org.apache.jena.update.UpdateFactory
import org.junit.runner.RunWith
import zio.*
import zio.NonEmptyChunk
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.*
import org.knora.webapi.slice.admin.domain.model.ListProperties.Comments
import org.knora.webapi.slice.admin.domain.model.ListProperties.Labels
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListIri
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListName
import org.knora.webapi.slice.admin.domain.model.ListProperties.Position
import org.knora.webapi.slice.common.domain.LanguageCode.DE
import org.knora.webapi.slice.common.domain.LanguageCode.EN
import org.knora.webapi.slice.common.domain.LanguageCode.FR
import org.knora.webapi.slice.common.domain.LanguageCode.IT
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

/**
 * The query builder emits an `INSERT DATA` statement, whereas the legacy implementation
 * emitted an `INSERT { GRAPH … } WHERE {}` statement. The shapes therefore differ on purpose;
 * equivalence is asserted at the data level by running both against identical empty datasets.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class CreateListNodeQuerySpec extends ZIOSpecDefault {

  private val anythingGraph = "http://www.knora.org/data/0001/anything"
  private val imagesGraph   = "http://www.knora.org/data/00FF/images"

  /** Run `update` against a fresh empty dataset and return the resulting named graph. */
  private def execute(update: String, graph: String): Model = {
    val dataset = DatasetFactory.create()
    UpdateAction.parseExecute(update, dataset)
    dataset.getNamedModel(graph)
  }

  /** Run the legacy and the new rendering against identical datasets and compare the outcome. */
  private def assertSameData(
    legacy: String,
    actual: Update,
    graph: String = anythingGraph,
    shiftsSiblings: Boolean = false,
  ) = {
    val legacyResult = execute(legacy, graph)
    val actualResult = execute(actual.sparql, graph)
    val operations   = UpdateFactory.create(actual.sparql).getOperations
    assertTrue(
      actualResult.isIsomorphicWith(legacyResult),
      // guards against both updates inserting nothing at all
      !actualResult.isEmpty,
      operations.size == (if (shiftsSiblings) 2 else 1),
      operations.getLast.isInstanceOf[UpdateDataInsert],
    )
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

  private val rootNodeIri   = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/root-node")
  private val childNodeIri  = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/child-node")
  private val parentNodeIri = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/parent-node")

  override def spec: Spec[TestEnvironment, Any] = suite("CreateListNodeQuerySpec")(
    test("should produce correct query for root node with name, labels, and comments") {
      val listName = ListName.unsafeFrom("testList")
      val labels   = Labels.unsafeFrom(
        List(
          StringLiteralV2.from("Test List", EN),
          StringLiteralV2.from("Liste de test", FR),
        ),
      )
      val comments = Comments.unsafeFrom(
        List(
          StringLiteralV2.from("This is a test list", EN),
          StringLiteralV2.from("Ceci est une liste de test", FR),
        ),
      )

      val query = CreateListNodeQuery.createRootNode(
        project = testProject,
        node = rootNodeIri,
        name = Some(listName),
        labels = labels,
        comments = comments,
      )

      assertSameData(
        """PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
          |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
          |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
          |INSERT { GRAPH <http://www.knora.org/data/0001/anything> { <http://rdfh.ch/lists/0001/root-node> a knora-base:ListNode .
          |<http://rdfh.ch/lists/0001/root-node> knora-base:attachedToProject <http://rdfh.ch/projects/0001> ;
          |    knora-base:isRootNode true .
          |<http://rdfh.ch/lists/0001/root-node> knora-base:listNodeName "testList" .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:label "Test List"@en .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:label "Liste de test"@fr .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:comment "This is a test list"@en .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:comment "Ceci est une liste de test"@fr . } }
          |WHERE {}""".stripMargin,
        query,
      )
    },
    test("should produce correct query for root node with labels and comments") {
      val labels = Labels.unsafeFrom(
        List(
          StringLiteralV2.from("Simple List", EN),
        ),
      )
      val comments = Comments.unsafeFrom(
        List(
          StringLiteralV2.from("A simple list", EN),
        ),
      )

      val query = CreateListNodeQuery.createRootNode(
        project = testProject,
        node = rootNodeIri,
        name = None,
        labels = labels,
        comments = comments,
      )

      assertSameData(
        """PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
          |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
          |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
          |INSERT { GRAPH <http://www.knora.org/data/0001/anything> { <http://rdfh.ch/lists/0001/root-node> a knora-base:ListNode .
          |<http://rdfh.ch/lists/0001/root-node> knora-base:attachedToProject <http://rdfh.ch/projects/0001> ;
          |    knora-base:isRootNode true .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:label "Simple List"@en .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:comment "A simple list"@en . } }
          |WHERE {}""".stripMargin,
        query,
      )
    },
    test("should produce correct query for child node with parent, position, name, labels, and comments") {
      val listName = ListName.unsafeFrom("childNode")
      val labels   = Labels.unsafeFrom(
        List(
          StringLiteralV2.from("Child Node", EN),
        ),
      )
      val comments = Comments.unsafeFrom(
        List(
          StringLiteralV2.from("A child node", EN),
        ),
      )
      val position = Position.unsafeFrom(0)

      val query = CreateListNodeQuery.createChildNode(
        project = testProject,
        node = childNodeIri,
        parentNode = parentNodeIri,
        rootNode = rootNodeIri,
        position = position,
        name = Some(listName),
        labels = labels,
        comments = Some(comments),
      )

      assertSameData(
        """PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
          |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
          |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
          |INSERT { GRAPH <http://www.knora.org/data/0001/anything> { <http://rdfh.ch/lists/0001/child-node> a knora-base:ListNode .
          |<http://rdfh.ch/lists/0001/parent-node> knora-base:hasSubListNode <http://rdfh.ch/lists/0001/child-node> .
          |<http://rdfh.ch/lists/0001/child-node> knora-base:hasRootNode <http://rdfh.ch/lists/0001/root-node> ;
          |    knora-base:listNodePosition 0 .
          |<http://rdfh.ch/lists/0001/child-node> knora-base:listNodeName "childNode" .
          |<http://rdfh.ch/lists/0001/child-node> rdfs:label "Child Node"@en .
          |<http://rdfh.ch/lists/0001/child-node> rdfs:comment "A child node"@en . } }
          |WHERE {}""".stripMargin,
        query,
        shiftsSiblings = true,
      )
    },
    test("should produce correct query for child node at position 5") {
      val labels   = Labels.unsafeFrom(List(StringLiteralV2.from("Node Five", EN)))
      val comments = Comments.unsafeFrom(List(StringLiteralV2.from("Fifth node", EN)))
      val position = Position.unsafeFrom(5)

      val query = CreateListNodeQuery.createChildNode(
        project = testProject,
        node = childNodeIri,
        parentNode = parentNodeIri,
        rootNode = rootNodeIri,
        position = position,
        name = None,
        labels = labels,
        comments = Some(comments),
      )

      assertSameData(
        """PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
          |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
          |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
          |INSERT { GRAPH <http://www.knora.org/data/0001/anything> { <http://rdfh.ch/lists/0001/child-node> a knora-base:ListNode .
          |<http://rdfh.ch/lists/0001/parent-node> knora-base:hasSubListNode <http://rdfh.ch/lists/0001/child-node> .
          |<http://rdfh.ch/lists/0001/child-node> knora-base:hasRootNode <http://rdfh.ch/lists/0001/root-node> ;
          |    knora-base:listNodePosition 5 .
          |<http://rdfh.ch/lists/0001/child-node> rdfs:label "Node Five"@en .
          |<http://rdfh.ch/lists/0001/child-node> rdfs:comment "Fifth node"@en . } }
          |WHERE {}""".stripMargin,
        query,
        shiftsSiblings = true,
      )
    },
    test("should produce correct query for root node with multilingual labels and comments") {
      val labels = Labels.unsafeFrom(
        List(
          StringLiteralV2.from("English Label", EN),
          StringLiteralV2.from("Deutsche Bezeichnung", DE),
          StringLiteralV2.from("Étiquette française", FR),
          StringLiteralV2.from("Etichetta italiana", IT),
        ),
      )
      val comments = Comments.unsafeFrom(
        List(
          StringLiteralV2.from("English comment", EN),
          StringLiteralV2.from("Deutscher Kommentar", DE),
          StringLiteralV2.from("Commentaire français", FR),
        ),
      )

      val query = CreateListNodeQuery.createRootNode(
        project = testProject,
        node = rootNodeIri,
        name = Some(ListName.unsafeFrom("multilingualList")),
        labels = labels,
        comments = comments,
      )

      assertSameData(
        """PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
          |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
          |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
          |INSERT { GRAPH <http://www.knora.org/data/0001/anything> { <http://rdfh.ch/lists/0001/root-node> a knora-base:ListNode .
          |<http://rdfh.ch/lists/0001/root-node> knora-base:attachedToProject <http://rdfh.ch/projects/0001> ;
          |    knora-base:isRootNode true .
          |<http://rdfh.ch/lists/0001/root-node> knora-base:listNodeName "multilingualList" .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:label "English Label"@en .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:label "Deutsche Bezeichnung"@de .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:label "Étiquette française"@fr .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:label "Etichetta italiana"@it .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:comment "English comment"@en .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:comment "Deutscher Kommentar"@de .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:comment "Commentaire français"@fr . } }
          |WHERE {}""".stripMargin,
        query,
      )
    },
    test("should produce correct query for different project") {
      val otherProject = KnoraProject(
        ProjectIri.unsafeFrom("http://rdfh.ch/projects/00FF"),
        Shortname.unsafeFrom("images"),
        Shortcode.unsafeFrom("00FF"),
        None,
        NonEmptyChunk(Description.unsafeFrom(StringLiteralV2.from("Images project"))),
        List.empty,
        None,
        SelfJoin.CannotJoin,
        None,
        Set.empty,
        Set.empty,
      )
      val nodeIri  = ListIri.unsafeFrom("http://rdfh.ch/lists/00FF/image-types")
      val labels   = Labels.unsafeFrom(List(StringLiteralV2.from("Image Types", EN)))
      val comments = Comments.unsafeFrom(List(StringLiteralV2.from("Types of images", EN)))

      val query = CreateListNodeQuery.createRootNode(
        project = otherProject,
        node = nodeIri,
        name = Some(ListName.unsafeFrom("imageTypes")),
        labels = labels,
        comments = comments,
      )

      assertSameData(
        """PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
          |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
          |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
          |INSERT { GRAPH <http://www.knora.org/data/00FF/images> { <http://rdfh.ch/lists/00FF/image-types> a knora-base:ListNode .
          |<http://rdfh.ch/lists/00FF/image-types> knora-base:attachedToProject <http://rdfh.ch/projects/00FF> ;
          |    knora-base:isRootNode true .
          |<http://rdfh.ch/lists/00FF/image-types> knora-base:listNodeName "imageTypes" .
          |<http://rdfh.ch/lists/00FF/image-types> rdfs:label "Image Types"@en .
          |<http://rdfh.ch/lists/00FF/image-types> rdfs:comment "Types of images"@en . } }
          |WHERE {}""".stripMargin,
        query,
        imagesGraph,
      )
    },
    test("should handle labels with special characters") {
      val labels = Labels.unsafeFrom(
        List(
          StringLiteralV2.from("Label with \"quotes\" and 'apostrophes'", EN),
        ),
      )
      val comments = Comments.unsafeFrom(
        List(
          StringLiteralV2.from("Comment with special chars", EN),
        ),
      )

      val query = CreateListNodeQuery.createRootNode(
        project = testProject,
        node = rootNodeIri,
        name = None,
        labels = labels,
        comments = comments,
      )

      assertSameData(
        """PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
          |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
          |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
          |INSERT { GRAPH <http://www.knora.org/data/0001/anything> { <http://rdfh.ch/lists/0001/root-node> a knora-base:ListNode .
          |<http://rdfh.ch/lists/0001/root-node> knora-base:attachedToProject <http://rdfh.ch/projects/0001> ;
          |    knora-base:isRootNode true .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:label "Label with \"quotes\" and \'apostrophes\'"@en .
          |<http://rdfh.ch/lists/0001/root-node> rdfs:comment "Comment with special chars"@en . } }
          |WHERE {}""".stripMargin,
        query,
      )
    },
  )
}
