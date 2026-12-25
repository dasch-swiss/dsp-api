/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.admin

import org.junit.runner.RunWith
import zio.*
import zio.test.*
import zio.test.Assertion.*

import java.util.UUID

import dsp.errors.BadRequestException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.admin.responder.listsmessages.ListGetResponseADM
import org.knora.webapi.responders.IriService
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListIri
import org.knora.webapi.slice.admin.domain.model.ListProperties.Position
import org.knora.webapi.slice.admin.domain.repo.KnoraProjectRepoInMemory
import org.knora.webapi.slice.admin.domain.service.KnoraGroupService
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.KnoraUserService
import org.knora.webapi.slice.admin.domain.service.PasswordService
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.service.KnoraGroupRepoInMemory
import org.knora.webapi.slice.admin.repo.service.KnoraUserRepoLive
import org.knora.webapi.slice.api.admin.Requests.ListChangePositionRequest
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.ProjectAdminGrant
import org.knora.webapi.slice.common.api.TestCandidates
import org.knora.webapi.slice.common.repo.service.PredicateObjectMapper
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoInMemory
import org.knora.webapi.store.triplestore.api.TestTripleStore
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class ListNodeWritesSpec extends ZIOSpecDefault {

  private final case class Entry(name: String, children: Entry*)

  private type Write = (ListsResponder, ProjectAdminGrant) => Task[Any]

  private val project = TestDataFactory.someProject

  private def iri(name: String): ListIri = ListIri.unsafeFrom(s"http://rdfh.ch/lists/0001/node-$name")

  private def childLinks(parent: String, children: Seq[(Entry, Int)]): String =
    children.map { case (child, _) => s"<${iri(parent)}> knora-base:hasSubListNode <${iri(child.name)}> ." }
      .mkString("\n")

  private def entryTriples(vocabulary: String, entry: Entry, position: Int): String =
    s"""<${iri(entry.name)}> a knora-base:ListNode ;
       |  knora-base:hasRootNode <${iri(vocabulary)}> ;
       |  knora-base:listNodePosition $position ;
       |  rdfs:label "${entry.name}"@en .
       |${childLinks(entry.name, entry.children.zipWithIndex)}
       |${entry.children.zipWithIndex.map(entryTriples(vocabulary, _, _)).mkString("\n")}
       |""".stripMargin

  private def vocabulary(name: String, entries: (Entry, Int)*): String =
    s"""<${iri(name)}> a knora-base:ListNode ;
       |  knora-base:isRootNode true ;
       |  knora-base:attachedToProject <${project.id}> ;
       |  rdfs:label "$name"@en .
       |${childLinks(name, entries)}
       |${entries.map(entryTriples(name, _, _)).mkString("\n")}
       |""".stripMargin

  private def store(turtle: String*) =
    ZIO.serviceWithZIO[KnoraProjectRepoInMemory](_.save(project)) *>
      TestTripleStore.setDatasetFromTriG(
        s"""@prefix knora-base: <http://www.knora.org/ontology/knora-base#> .
           |@prefix rdfs: <http://www.w3.org/2000/01/rdf-schema#> .
           |<http://www.knora.org/data/0001/shortname> {
           |${turtle.mkString("\n")}
           |}""".stripMargin,
      )

  private val statements = ZIO.serviceWithZIO[TestTripleStore](_.datasetStatements).map(_.map(_.toString).toSet)

  private def write[A](f: (ListsResponder, ProjectAdminGrant) => Task[A]) =
    for {
      grant <- ZIO.serviceWithZIO[AuthorizationRestService](
                 _.authorizeProjectAdminById(TestCandidates.of(TestDataFactory.User.rootUser), project.id),
               )
      result <- ZIO.serviceWithZIO[ListsResponder](f(_, grant))
    } yield result

  private def move(entry: String, position: Int, parent: String): Write = (responder, grant) =>
    responder.nodePositionChangeRequest(
      iri(entry),
      ListChangePositionRequest(Position.unsafeFrom(position), iri(parent)),
      grant,
      UUID.randomUUID,
    )

  private def entriesOf(vocabulary: String) =
    ZIO.serviceWithZIO[ListsResponder](_.listGetRequestADM(iri(vocabulary))).map {
      case ListGetResponseADM(list) =>
        list.children.map(child => (child.labels.stringLiterals.map(_.value).mkString, child.position)).toList
      case other => throw new AssertionError(s"$vocabulary is not a vocabulary: $other")
    }

  private def inOrder(names: String*): List[(String, Int)] = names.toList.zipWithIndex

  private val moves = suite("moving an entry")(
    test("reorders it among its siblings") {
      for {
        _       <- store(vocabulary("voc", Entry("a") -> 0, Entry("b") -> 1, Entry("c") -> 2))
        _       <- write(move("c", 0, "voc"))
        entries <- entriesOf("voc")
      } yield assertTrue(entries == inOrder("c", "a", "b"))
    },
    test("succeeds when two of its siblings share a position") {
      for {
        _       <- store(vocabulary("voc", Entry("a") -> 0, Entry("b") -> 1, Entry("c") -> 1, Entry("d") -> 2))
        _       <- write(move("d", 1, "voc"))
        entries <- entriesOf("voc")
      } yield assertTrue(entries.toSet == Set("a" -> 0, "d" -> 1, "b" -> 2, "c" -> 2))
    },
    suite("is refused without a change when the given parent is not the current one")(
      Seq(
        "a sibling"                      -> "b",
        "another vocabulary"             -> "other",
        "an entry of another vocabulary" -> "x",
        "an entry that does not exist"   -> "missing",
        "the entry itself"               -> "a",
        "an entry directly below it"     -> "a1",
        "an entry two levels below it"   -> "a11",
      ).map { case (description, parent) =>
        test(description) {
          for {
            _ <- store(
                   vocabulary("voc", Entry("a", Entry("a1", Entry("a11"))) -> 0, Entry("b") -> 1),
                   vocabulary("other", Entry("x")                          -> 0),
                 )
            before <- statements
            exit   <- write(move("a", -1, parent)).exit
            after  <- statements
          } yield assert(exit)(failsWithA[BadRequestException]) && assertTrue(after == before)
        }
      }*,
    ),
  )

  override val spec: Spec[Any, Any] = suite("Writes to vocabulary entries")(moves)
    .provide(
      AppConfig.layer,
      CacheManager.layer,
      AuthorizationRestService.layer,
      IriConverter.layer,
      IriService.layer,
      KnoraGroupRepoInMemory.layer,
      KnoraGroupService.layer,
      KnoraProjectRepoInMemory.layer,
      KnoraProjectService.layer,
      KnoraUserRepoLive.layer,
      KnoraUserService.layer,
      LicenseRepo.layer,
      ListsResponder.layer,
      OntologyRepoInMemory.emptyLayer,
      PasswordService.layer,
      PredicateObjectMapper.layer,
      TestStringFormatter.layer,
      TriplestoreServiceInMemory.emptyLayer,
    ) @@ TestAspect.sequential
}
