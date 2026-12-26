/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.admin

import org.junit.runner.RunWith
import zio.*
import zio.test.*
import zio.test.Assertion.*

import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy
import java.util.UUID

import dsp.errors.BadRequestException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.admin.responder.listsmessages.ChildNodeDeleteResponseADM
import org.knora.webapi.messages.admin.responder.listsmessages.ListGetResponseADM
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.responders.IriService
import org.knora.webapi.slice.admin.domain.model.ListProperties.Labels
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
import org.knora.webapi.slice.api.admin.Requests.ListCreateChildNodeRequest
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.ProjectAdminGrant
import org.knora.webapi.slice.common.api.TestCandidates
import org.knora.webapi.slice.common.domain.LanguageCode.EN
import org.knora.webapi.slice.common.repo.service.PredicateObjectMapper
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoInMemory
import org.knora.webapi.store.triplestore.api.TestTripleStore
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class ListNodeWritesSpec extends ZIOSpecDefault {

  private given StringFormatter = TestStringFormatter.instance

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

  private def valueUsing(name: String): String =
    s"<http://rdfh.ch/0001/a-thing/values/a-value> knora-base:valueHasListNode <${iri(name)}> ."

  private def propertyNaming(name: String): String =
    s"""<http://www.knora.org/ontology/0001/anything#hasListItem> salsah-gui:guiAttribute "hlist=<${iri(name)}>" ."""

  private def store(turtle: String*) =
    ZIO.serviceWithZIO[KnoraProjectRepoInMemory](_.save(project)) *>
      TestTripleStore.setDatasetFromTriG(
        s"""@prefix knora-base: <http://www.knora.org/ontology/knora-base#> .
           |@prefix rdfs: <http://www.w3.org/2000/01/rdf-schema#> .
           |@prefix salsah-gui: <http://www.knora.org/ontology/salsah-gui#> .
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

  private def delete(entry: String): Write = (responder, grant) =>
    responder.deleteListItemRequestADM(iri(entry), grant, UUID.randomUUID)

  private def create(label: String, position: Int, parent: String): Write = (responder, grant) =>
    responder.listCreateChildNode(
      ListCreateChildNodeRequest(
        id = None,
        comments = None,
        labels = Labels.unsafeFrom(Seq(StringLiteralV2.from(label, EN))),
        name = None,
        parentNodeIri = iri(parent),
        position = Some(Position.unsafeFrom(position)),
        projectIri = project.id,
      ),
      grant,
      UUID.randomUUID,
    )

  private def canDelete(entry: String) =
    ZIO.serviceWithZIO[ListsResponder](_.canDeleteList(iri(entry))).map(_.canDeleteList)

  private def entriesOf(vocabulary: String) =
    ZIO.serviceWithZIO[ListsResponder](_.listGetRequestADM(iri(vocabulary))).map {
      case ListGetResponseADM(list) =>
        list.children.map(child => (child.labels.stringLiterals.map(_.value).mkString, child.position)).toList
      case other => throw new AssertionError(s"$vocabulary is not a vocabulary: $other")
    }

  private def beforeUpdate(store: TriplestoreService, action: UIO[Any]): TriplestoreService = {
    val handler: InvocationHandler = (_, method, args) => {
      args match {
        case Array(update: Update) => action *> store.query(update)
        case _                     => method.invoke(store, args*)
      }
    }
    Proxy
      .newProxyInstance(classOf[TriplestoreService].getClassLoader, Array(classOf[TriplestoreService]), handler)
      .asInstanceOf[TriplestoreService]
  }

  private def secondWhileFirstIsWriting(first: Write, second: Write) =
    for {
      paused          <- Promise.make[Nothing, Unit]
      resume          <- Promise.make[Nothing, Unit]
      store           <- ZIO.service[TestTripleStore]
      pausedResponder <-
        ZIO.serviceWith[ListsResponder](
          _.copy(triplestore = beforeUpdate(store, paused.succeed(()) *> resume.await)),
        )
      firstFiber  <- write((_, grant) => first(pausedResponder, grant)).fork
      _           <- paused.await
      secondFiber <- write(second).fork
      _           <- secondFiber.await.unit.race(TestClock.sleeps.repeatUntil(_.nonEmpty).unit)
      _           <- resume.succeed(())
      _           <- firstFiber.join
      _           <- TestClock.adjust(1.second)
      _           <- secondFiber.join
    } yield ()

  private val eightEntries = vocabulary("voc", (0 to 7).map(i => Entry(s"n$i") -> i)*)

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
    suite("keeps the positions it does not touch when they have gaps or duplicates")(
      Seq(
        ("to the right past a duplicate", "a", 2, Set("b" -> 0, "c" -> 0, "a" -> 2, "d" -> 4)),
        ("to the left before a gap", "d", 0, Set("d" -> 0, "a" -> 1, "b" -> 2, "c" -> 2)),
        ("away from a sibling with the same position", "b", 0, Set("b" -> 0, "a" -> 1, "c" -> 1, "d" -> 4)),
        (
          "to the last index, before an entry that a gap put further back",
          "a",
          -1,
          Set("b" -> 0, "c" -> 0, "a" -> 3, "d" -> 4),
        ),
      ).map { case (description, entry, position, expected) =>
        test(description) {
          for {
            _       <- store(vocabulary("voc", Entry("a") -> 0, Entry("b") -> 1, Entry("c") -> 1, Entry("d") -> 4))
            _       <- write(move(entry, position, "voc"))
            entries <- entriesOf("voc")
          } yield assertTrue(entries.toSet == expected)
        }
      }*,
    ),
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

  private val fourLevels =
    vocabulary("voc", Entry("a", Entry("b", Entry("c", Entry("d")))) -> 0, Entry("sibling") -> 1)

  private val deletions = suite("deleting an entry")(
    suite("is refused without a change, as the check beforehand says")(
      (for {
        used           <- Seq("a", "b", "c", "d")
        (kind, triple) <- Seq("a value uses" -> valueUsing(used), "a property names" -> propertyNaming(used))
        deleted        <- Seq("a", "voc")
      } yield test(s"deleting $deleted when $kind $used") {
        for {
          _       <- store(fourLevels, triple)
          before  <- statements
          allowed <- canDelete(deleted)
          exit    <- write(delete(deleted)).exit
          after   <- statements
        } yield assert(exit)(fails(isSubtype[BadRequestException](hasMessage(containsString("in use"))))) &&
          assertTrue(!allowed, after == before)
      })*,
    ),
    test("removes all levels below it and closes the gap, when only another entry is in use") {
      for {
        _          <- store(fourLevels, valueUsing("sibling"), propertyNaming("sibling"))
        allowed    <- canDelete("a")
        response   <- write(delete("a"))
        remaining  <- entriesOf("voc")
        statements <- statements
      } yield assertTrue(
        allowed,
        response.isInstanceOf[ChildNodeDeleteResponseADM],
        remaining == inOrder("sibling"),
        Seq("a", "b", "c", "d").forall(name => !statements.exists(_.contains(iri(name).value))),
      )
    },
    test("removes all levels of a whole vocabulary") {
      for {
        _          <- store(fourLevels, vocabulary("other", Entry("x") -> 0))
        _          <- write(delete("voc"))
        remaining  <- entriesOf("other")
        statements <- statements
      } yield assertTrue(
        remaining == inOrder("x"),
        Seq("voc", "a", "b", "c", "d", "sibling").forall(name => !statements.exists(_.contains(iri(name).value))),
      )
    },
    test("succeeds when two of its siblings share a position") {
      for {
        _         <- store(vocabulary("voc", Entry("a") -> 0, Entry("b") -> 2, Entry("c") -> 2, Entry("d") -> 3))
        _         <- write(delete("a"))
        remaining <- entriesOf("voc")
      } yield assertTrue(remaining.toSet == Set("b" -> 1, "c" -> 1, "d" -> 2))
    },
  )

  private val creations = suite("creating an entry at a position")(
    test("shifts the entries from there on") {
      for {
        _       <- store(vocabulary("voc", Entry("a") -> 0, Entry("b") -> 1))
        _       <- write(create("new", 0, "voc"))
        entries <- entriesOf("voc")
      } yield assertTrue(entries == inOrder("new", "a", "b"))
    },
    test("gives no two entries the same position when there was a gap") {
      for {
        _       <- store(vocabulary("voc", Entry("a") -> 0, Entry("b") -> 2, Entry("c") -> 3))
        _       <- write(create("new", 1, "voc"))
        entries <- entriesOf("voc")
      } yield assertTrue(entries == List("a" -> 0, "new" -> 1, "b" -> 3, "c" -> 4))
    },
    suite("puts it last when no position is given")(
      Seq(
        "without gaps"           -> Seq("a" -> 0, "b" -> 1),
        "with a gap"             -> Seq("a" -> 0, "b" -> 2, "c" -> 3),
        "with a duplicate"       -> Seq("a" -> 0, "b" -> 1, "c" -> 1),
        "in an empty vocabulary" -> Seq.empty,
      ).map { case (description, siblings) =>
        test(description) {
          for {
            _              <- store(vocabulary("voc", siblings.map((name, position) => Entry(name) -> position)*))
            _              <- write(create("new", -1, "voc"))
            entries        <- entriesOf("voc")
            (added, others) = entries.partition(_._1 == "new")
          } yield assertTrue(
            others.toSet == siblings.toSet,
            added.map(_._2).forall(position => siblings.forall(_._2 < position)),
            added.size == 1,
          )
        }
      }*,
    ),
  )

  private val singleUpdate = suite("changes the entry and its siblings in one update")(
    Seq[(String, Write)](
      "moving"   -> move("n1", 6, "voc"),
      "deleting" -> delete("n1"),
      "creating" -> create("new", 1, "voc"),
    ).map { case (description, change) =>
      test(description) {
        for {
          _         <- store(eightEntries)
          updates   <- Ref.make(0)
          store     <- ZIO.service[TestTripleStore]
          responder <- ZIO.serviceWith[ListsResponder](_.copy(triplestore = beforeUpdate(store, updates.update(_ + 1))))
          _         <- write((_, grant) => change(responder, grant))
          count     <- updates.get
        } yield assertTrue(count == 1)
      }
    }*,
  )

  private val simultaneousWrites = suite("a write that arrives while another one is running starts after it")(
    test("a move during a move") {
      for {
        _       <- store(eightEntries)
        _       <- secondWhileFirstIsWriting(move("n1", 6, "voc"), move("n0", 7, "voc"))
        entries <- entriesOf("voc")
      } yield assertTrue(entries == inOrder("n2", "n3", "n4", "n5", "n6", "n1", "n7", "n0"))
    },
    test("a deletion during a move") {
      for {
        _       <- store(eightEntries)
        _       <- secondWhileFirstIsWriting(move("n1", 6, "voc"), delete("n3"))
        entries <- entriesOf("voc")
      } yield assertTrue(entries == inOrder("n0", "n2", "n4", "n5", "n6", "n1", "n7"))
    },
    test("a move during a deletion") {
      for {
        _       <- store(eightEntries)
        _       <- secondWhileFirstIsWriting(delete("n3"), move("n1", 5, "voc"))
        entries <- entriesOf("voc")
      } yield assertTrue(entries == inOrder("n0", "n2", "n4", "n5", "n6", "n1", "n7"))
    },
    test("a move during a creation") {
      for {
        _       <- store(eightEntries)
        _       <- secondWhileFirstIsWriting(create("new", 2, "voc"), move("n7", 0, "voc"))
        entries <- entriesOf("voc")
      } yield assertTrue(entries == inOrder("n7", "n0", "n1", "new", "n2", "n3", "n4", "n5", "n6"))
    },
    test("a deletion during a creation") {
      for {
        _       <- store(eightEntries)
        _       <- secondWhileFirstIsWriting(create("new", 8, "voc"), delete("n5"))
        entries <- entriesOf("voc")
      } yield assertTrue(entries == inOrder("n0", "n1", "n2", "n3", "n4", "n6", "n7", "new"))
    },
  )

  override val spec: Spec[Any, Any] = suite("Writes to vocabulary entries")(
    moves,
    deletions,
    creations,
    singleUpdate,
    simultaneousWrites,
  )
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
