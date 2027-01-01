/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.impl

import org.junit.runner.RunWith
import zio.*
import zio.stream.ZStream
import zio.test.*

import java.nio.file.Files

import dsp.errors.ApplicationLockException
import dsp.errors.DuplicateValueException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.responders.IriLocker
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.store.triplestore.api.HeldFuseki
import org.knora.webapi.store.triplestore.api.HeldFuseki.Answer
import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.SparqlTimeout
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.errors.TriplestoreConnectionException
import org.knora.webapi.store.triplestore.errors.TriplestoreResponseException
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteNotSentException
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteOutcomeUnknownException

@RunWith(classOf[DspZTestJUnitRunner])
class TriplestoreWriteQueueSpec extends ZIOSpecDefault {

  private val held                    = ZIO.serviceWithZIO[HeldFuseki]
  private def write(name: String)     = ZIO.serviceWithZIO[TriplestoreService](_.query(Update(name)))
  private def slowWrite(name: String) =
    ZIO.serviceWithZIO[TriplestoreService](_.query(Update(name, SparqlTimeout.Maintenance)))
  private val bulkWrites = {
    val store     = ZIO.serviceWithZIO[TriplestoreService]
    val emptyFile = ZIO.attempt(Files.createTempFile("write-queue-spec", ".nq"))
    List(
      "maintenance update" -> slowWrite("maintenance"),
      "uploadNQuads"       -> store(_.uploadNQuads(ZStream.empty)),
      "replaceGraph"       -> store(_.replaceGraph(InternalIri("http://example.com/graph"), "")),
      "insert"             -> emptyFile.flatMap { file =>
        store(_.insertDataIntoTriplestore(List(RdfDataObject(file.toString, "http://example.com/graph")), false))
      },
      "compact" -> store(_.compact()).unit,
    )
  }
  private def queued(count: Int) = ZIO.serviceWithZIO[TriplestoreWriteQueue](_.waiting.repeatUntil(_ == count))

  private def isNotSent(exit: Exit[Throwable, Any]) =
    exit.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[TriplestoreWriteNotSentException])
  private def isUnknown(exit: Exit[Throwable, Any]) =
    exit.causeOption.flatMap(_.failureOption).contains(TriplestoreWriteOutcomeUnknownException())

  private type Env    = HeldFuseki & TriplestoreService & TriplestoreWriteQueue
  private type Region = RIO[Env, Unit] => RIO[Env, Unit]

  private def limits(name: String, region: Region) = suite(name)(
    test("a write whose turn does not come within the queue limit is refused and never sent") {
      for {
        first      <- region(slowWrite("first")).fork
        _          <- held(_.awaitReceived(1))
        second     <- region(write("second")).fork
        _          <- queued(1)
        _          <- TestClock.adjust(19.seconds)
        stillWaits <- second.poll.map(_.isEmpty)
        _          <- TestClock.adjust(1.second)
        refused    <- second.await
        _          <- queued(0)
        _          <- held(_.answer(Answer.Success)) *> first.join
        third      <- region(write("third")).fork
        _          <- held(_.answer(Answer.Success)) *> third.join
        received   <- held(_.receivedWrites)
      } yield assertTrue(stillWaits, isNotSent(refused), received == Chunk("first", "third"))
    },
    test("a write that is not answered in time has an unknown outcome and keeps its slot until it is answered") {
      for {
        first      <- region(write("first")).fork
        _          <- held(_.awaitReceived(1))
        _          <- TestClock.adjust(39.seconds)
        stillWaits <- first.poll.map(_.isEmpty)
        _          <- TestClock.adjust(1.second)
        unknown    <- first.await
        second     <- region(write("second")).fork
        _          <- queued(1)
        during     <- held(_.receivedWrites)
        _          <- held(_.answer(Answer.Success))
        _          <- held(_.awaitReceived(2))
        _          <- held(_.answer(Answer.Success))
        _          <- second.join
      } yield assertTrue(stillWaits, isUnknown(unknown), during == Chunk("first"))
    },
  )

  private val sending = suite("sending")(
    test("the second of two writes is sent once the first is answered, and reads are not held up") {
      for {
        first    <- write("first").fork
        _        <- held(_.awaitReceived(1))
        second   <- write("second").fork
        _        <- queued(1)
        _        <- ZIO.serviceWithZIO[TriplestoreService](_.query(Select("SELECT")))
        during   <- held(_.receivedWrites)
        _        <- held(_.answer(Answer.Success)) *> first.join
        _        <- held(_.awaitReceived(2))
        _        <- held(_.answer(Answer.Success)) *> second.join
        received <- held(_.receivedWrites)
      } yield assertTrue(during == Chunk("first"), received == Chunk("first", "second"))
    },
    test("a queued write whose caller is interrupted is never sent, and the queue moves on") {
      for {
        first    <- write("first").fork
        _        <- held(_.awaitReceived(1))
        second   <- write("second").fork
        _        <- queued(1)
        _        <- second.interrupt
        _        <- queued(0)
        third    <- write("third").fork
        _        <- queued(1)
        _        <- held(_.answer(Answer.Success)) *> first.join
        _        <- held(_.answer(Answer.Success)) *> third.join
        received <- held(_.receivedWrites)
      } yield assertTrue(received == Chunk("first", "third"))
    },
    test("a queued write whose uninterruptible caller is interrupted ends at the queue limit and is never sent") {
      for {
        first    <- slowWrite("first").fork
        _        <- held(_.awaitReceived(1))
        second   <- write("second").uninterruptible.fork
        _        <- queued(1)
        _        <- second.interruptFork
        _        <- TestClock.adjust(19.seconds)
        waits    <- second.poll.map(_.isEmpty)
        _        <- TestClock.adjust(1.second)
        ended    <- second.await
        _        <- held(_.answer(Answer.Success)) *> first.join
        third    <- write("third").fork
        _        <- held(_.answer(Answer.Success)) *> third.join
        received <- held(_.receivedWrites)
      } yield assertTrue(
        waits,
        ended.causeOption.exists(_.failures.exists(_.isInstanceOf[TriplestoreWriteNotSentException])),
        received == Chunk("first", "third"),
      )
    },
    test("a sent write whose caller is interrupted keeps its slot until it is answered") {
      for {
        first  <- write("first").fork
        _      <- held(_.awaitReceived(1))
        _      <- first.interrupt
        second <- write("second").fork
        _      <- queued(1)
        during <- held(_.receivedWrites)
        _      <- held(_.answer(Answer.Success))
        _      <- held(_.awaitReceived(2))
        _      <- held(_.answer(Answer.Success)) *> second.join
      } yield assertTrue(during == Chunk("first"))
    },
    test("a sent write that fails after its caller was interrupted is logged") {
      for {
        first  <- write("first").fork
        _      <- held(_.awaitReceived(1))
        _      <- first.interrupt
        _      <- held(_.answer(Answer.Error))
        logged <- ZTestLogger.logOutput.map(_.map(_.message())).repeatUntil(_.exists(_.contains("its caller had gone")))
      } yield assertTrue(logged.contains("Triplestore write has failed after its caller had gone"))
    },
    test("an uninterruptible caller of a sent write waits for its end when it is interrupted") {
      for {
        first <- write("first").uninterruptible.fork
        _     <- held(_.awaitReceived(1))
        _     <- first.interruptFork
        _     <- TestClock.adjust(39.seconds)
        waits <- first.poll.map(_.isEmpty)
        _     <- held(_.answer(Answer.Success))
        _     <- first.await
      } yield assertTrue(waits)
    },
    test("a write that fails, by an error answer or a lost connection, frees the slot") {
      for {
        _     <- held(h => h.answer(Answer.Error) *> h.answer(Answer.LostConnection) *> h.answer(Answer.Success))
        error <- write("first").flip
        lost  <- write("second").flip
        _     <- write("third")
      } yield assertTrue(
        error.isInstanceOf[TriplestoreResponseException],
        lost.isInstanceOf[TriplestoreConnectionException],
      )
    },
  )

  private val bulk = suite("uploads, maintenance updates and compaction")(
    test("wait for their turn for almost an hour, and are then sent") {
      ZIO
        .foreach(bulkWrites) { (name, bulkWrite) =>
          (for {
            first  <- slowWrite("first").fork
            _      <- held(_.awaitReceived(1))
            bulk   <- bulkWrite.fork
            _      <- queued(1)
            _      <- TestClock.adjust(59.minutes)
            before <- held(_.receivedWrites).map(_.size)
            _      <- held(h => h.answer(Answer.Success) *> h.awaitReceived(2) *> h.answer(Answer.Success))
            _      <- held(_.answerTaskCheck(Answer.Success))
            _      <- bulk.join
            _      <- first.await
          } yield Option.when(before != 1)(name)).provide(HeldFuseki.layer)
        }
        .map(notQueued => assertTrue(notQueued.flatten.isEmpty))
    },
    test("a maintenance update is refused when its turn does not come within an hour") {
      for {
        first   <- ZIO.serviceWithZIO[TriplestoreService](_.uploadNQuads(ZStream.empty)).fork
        _       <- held(_.awaitReceived(1))
        second  <- slowWrite("second").fork
        _       <- queued(1)
        _       <- TestClock.adjust(1.hour)
        refused <- second.await
        _       <- first.await
      } yield assertTrue(isNotSent(refused))
    },
    test("a maintenance update that is not answered within the maintenance timeout has an unknown outcome") {
      for {
        update     <- slowWrite("update").fork
        _          <- held(_.awaitReceived(1))
        _          <- TestClock.adjust(119.seconds)
        stillWaits <- update.poll.map(_.isEmpty)
        _          <- TestClock.adjust(1.second)
        exit       <- update.await
      } yield assertTrue(stillWaits, isUnknown(exit))
    },
    test("an upload that is not answered within an hour has an unknown outcome") {
      for {
        upload <- ZIO.serviceWithZIO[TriplestoreService](_.uploadNQuads(ZStream.empty)).fork
        _      <- held(_.awaitReceived(1))
        _      <- TestClock.adjust(1.hour)
        exit   <- upload.await
      } yield assertTrue(isUnknown(exit))
    },
    test("every kind of write has a read timeout longer than its caller waits") {
      val writes = write("update") :: bulkWrites.map(_._2)
      for {
        _        <- ZIO.foreachDiscard(writes)(_ => held(_.answer(Answer.Success)))
        _        <- held(_.answerTaskCheck(Answer.Success))
        _        <- ZIO.foreachDiscard(writes)(identity)
        timeouts <- held(_.readTimeouts)
      } yield assertTrue(timeouts.size == writes.size, timeouts.forall(_ > 1.hour))
    },
    test("a compaction keeps the slot until it is finished, also when a check of its state fails") {
      for {
        compaction <- ZIO.serviceWithZIO[TriplestoreService](_.compact()).fork
        _          <- held(h => h.answer(Answer.Success) *> h.awaitReceived(1))
        next       <- write("next").fork
        _          <- queued(1)
        _          <- held(h => h.answerTaskCheck(Answer.Error) *> h.answerTaskCheck(Answer.LostConnection))
        _          <- TestClock.adjust(20.seconds)
        refused    <- next.await
        _          <- held(_.answerTaskCheck(Answer.Success))
        _          <- TestClock.adjust(40.seconds)
        finished   <- compaction.join
        _          <- held(_.answer(Answer.Success)) *> write("last")
        received   <- held(_.receivedWrites)
      } yield assertTrue(isNotSent(refused), finished, received.size == 2, received.last == "last")
    },
    test("a compaction whose state cannot be checked for an hour fails, is logged and frees the slot") {
      for {
        _          <- held(h => h.answer(Answer.Success) *> h.answerTaskCheck(Answer.Error).repeatN(200))
        compaction <- ZIO.serviceWithZIO[TriplestoreService](_.compact()).fork
        _          <- held(_.awaitReceived(1))
        _          <- TestClock.adjust(59.minutes)
        stillRuns  <- compaction.poll.map(_.isEmpty)
        _          <- TestClock.adjust(1.minute)
        exit       <- compaction.await
        logged     <- ZTestLogger.logOutput.map(_.filter(_.logLevel == LogLevel.Error).map(_.message()))
        _          <- held(_.answer(Answer.Success)) *> write("next")
      } yield assertTrue(stillRuns, exit.isFailure, logged.exists(_.contains("could not be checked since")))
    },
    test("a compaction whose checks fail now and then goes on for longer than an hour") {
      val anHourOfChecks = List.fill(100)(Answer.Error) ::: Answer.Unfinished :: List.fill(100)(Answer.Error)
      for {
        _          <- held(h => h.answer(Answer.Success) *> ZIO.foreachDiscard(anHourOfChecks)(h.answerTaskCheck))
        _          <- held(_.answerTaskCheck(Answer.Success))
        compaction <- ZIO.serviceWithZIO[TriplestoreService](_.compact()).fork
        _          <- held(_.awaitReceived(1))
        _          <- TestClock.adjust(70.minutes)
        finished   <- compaction.join
      } yield assertTrue(finished)
    },
    test("an uninterruptible caller of a compaction stays with it when it is interrupted") {
      for {
        compaction <- ZIO.serviceWithZIO[TriplestoreService](_.compact()).uninterruptible.fork
        _          <- held(_.awaitReceived(1))
        _          <- compaction.interruptFork
        _          <- TestClock.adjust(1.minute)
        stillWaits <- compaction.poll.map(_.isEmpty)
        _          <- held(h => h.answer(Answer.Success) *> h.answerTaskCheck(Answer.Success))
        _          <- compaction.await
      } yield assertTrue(stillWaits)
    },
    test("a compaction that Fuseki no longer knows frees the slot") {
      for {
        _    <- held(h => h.answer(Answer.Success) *> h.answerTaskCheck(Answer.Unknown))
        exit <- ZIO.serviceWithZIO[TriplestoreService](_.compact()).exit
        _    <- held(_.answer(Answer.Success)) *> write("next")
      } yield assertTrue(exit.isFailure)
    },
  )

  private val requests = suite("the writes of a request")(
    test("a refusal says whether its own request has sent a write, on a forked fiber or not") {
      for {
        firstSent   <- Promise.make[Nothing, Unit]
        blocked     <- Promise.make[Nothing, Unit]
        _           <- held(_.answer(Answer.Success))
        writesTwice <-
          RequestWrites
            .recorded(
              write("first").fork.flatMap(_.join) *> firstSent.succeed(()) *> blocked.await *> write("second"),
            )
            .flip
            .fork
        _          <- firstSent.await
        blocker    <- slowWrite("blocker").fork
        _          <- held(_.awaitReceived(2)) *> blocked.succeed(())
        writesOnce <- RequestWrites.recorded(write("third")).flip.fork
        _          <- queued(2)
        _          <- TestClock.adjust(20.seconds)
        twice      <- writesTwice.join
        once       <- writesOnce.join
        _          <- held(_.answer(Answer.Success)) *> blocker.join
      } yield assertTrue(
        twice == TriplestoreWriteNotSentException(requestSentWrite = true),
        once == TriplestoreWriteNotSentException(requestSentWrite = false),
      )
    },
    test("detached work does not hold back what the request does once its own writes are done") {
      RequestWrites.recorded {
        for {
          store    <- ZIO.service[TriplestoreService]
          released <- Ref.make(false)
          _        <- RequestWrites.forkDetached(store.query(Update("detached")).ignore)
          _        <- held(_.awaitReceived(1))
          anySent  <- RequestWrites.anySent
          _        <- RequestWrites.onceWritten(released.set(true))
          atOnce   <- released.get
        } yield assertTrue(atOnce, !anySent)
      }
    },
    test("a create with an unknown outcome keeps its lock until it ends, and is then refused as a duplicate") {
      val iri    = "http://rdfh.ch/0001/write-queue-spec"
      val create = Random.nextUUID.flatMap { requestId =>
        RequestWrites.recorded(
          ZIO.serviceWithZIO[TriplestoreService] { store =>
            IriLocker.runWithIriLock(requestId, iri)(
              ZIO.fail(DuplicateValueException()).whenZIO(store.query(Ask("exists"))) *> store.query(Update("create")),
            )
          },
        )
      }
      for {
        _        <- held(_.answerReads(committed => s"""{"boolean":${committed.nonEmpty}}"""))
        first    <- create.fork
        _        <- held(_.awaitReceived(1))
        _        <- TestClock.adjust(40.seconds)
        unknown  <- first.await
        second   <- create.fork
        _        <- TestClock.adjust(15.seconds)
        locked   <- second.await
        _        <- held(_.answer(Answer.Success))
        third    <- create.fork
        _        <- TestClock.adjust(1.second)
        repeated <- third.await
        received <- held(_.receivedWrites)
      } yield assertTrue(
        isUnknown(unknown),
        locked.causeOption.flatMap(_.failureOption).exists {
          case e: ApplicationLockException => !e.requestSentWrite
          case _                           => false
        },
        repeated == Exit.fail(DuplicateValueException()),
        received == Chunk("create"),
      )
    },
  )

  val spec: Spec[Any, Any] = suite("TriplestoreWriteQueue")(
    limits("limits", identity),
    limits("limits of an uninterruptible caller", _.uninterruptible),
    sending,
    bulk,
    requests,
  ).provide(HeldFuseki.layer) @@ TestAspect.timeout(60.seconds)
}
