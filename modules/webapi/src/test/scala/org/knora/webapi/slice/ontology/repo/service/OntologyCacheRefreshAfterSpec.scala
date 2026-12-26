/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.responders.IriLocker
import org.knora.webapi.slice.common.KnoraIris.OntologyIri
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteNotSentException
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteOutcomeUnknownException
import org.knora.webapi.store.triplestore.impl.TriplestoreWriteQueue
import org.knora.webapi.store.triplestore.impl.TriplestoreWriteQueue.Limits

@RunWith(classOf[DspZTestJUnitRunner])
class OntologyCacheRefreshAfterSpec extends ZIOSpecDefault {

  private val books =
    RdfDataObject("test_data/project_ontologies/books-onto.ttl", "http://www.knora.org/ontology/0001/books")
  private val limits      = Limits(20.seconds, Some(40.seconds))
  private val eraseBooks  = Update("DROP GRAPH <http://www.knora.org/ontology/0001/books>")
  private val hasBooks    = (data: OntologyCacheData) => data.ontologies.keys.exists(_.toString.endsWith("/0001/books"))
  private val refreshLost = "The ontology cache could not be refreshed"

  private def cacheWith(refresh: Task[Any]): OntologyCache = new OntologyCache {
    override def refreshCache(): Task[OntologyCacheData]                                          = refresh.as(OntologyCacheData.Empty)
    override def getCacheData: UIO[OntologyCacheData]                                             = ZIO.succeed(OntologyCacheData.Empty)
    override def loadFailureAfter(ontologyIri: OntologyIri, update: Update): Task[Option[String]] = ZIO.none
  }

  private def ontologyRequest[A](task: Task[A]): Task[A] =
    Random.nextUUID.flatMap { id =>
      RequestWrites.recorded(IriLocker.runWithIriLock(id, OntologyCache.ONTOLOGY_CACHE_LOCK_IRI)(task))
    }

  private def isUnknown(exit: Exit[Throwable, Any]): Boolean =
    exit.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[TriplestoreWriteOutcomeUnknownException])

  private def afterUnknownOutcome(refresh: Task[Any]) =
    for {
      queue    <- TriplestoreWriteQueue.make
      answered <- Promise.make[Throwable, Unit]
      change   <- ontologyRequest(cacheWith(refresh).refreshAfter(queue.submit(limits)(answered.await))).fork
      _        <- TestClock.adjust(40.seconds)
      unknown  <- change.await
      _        <- answered.succeed(())
    } yield (queue, unknown)

  private val nextOntologyRequest = ontologyRequest(ZIO.unit).fork.tap(_ => TestClock.adjust(1.second)).flatMap(_.join)

  val spec: Spec[Any, Any] = suite("OntologyCache.refreshAfter")(
    test("after an unknown outcome, the next change sees the new state once it has the lock") {
      for {
        store    <- ZIO.service[TriplestoreService]
        cache    <- ZIO.service[OntologyCache]
        queue    <- TriplestoreWriteQueue.make
        answered <- Promise.make[Nothing, Unit]
        _        <- store.resetTripleStoreContent(List(books))
        before   <- cache.refreshCache()
        change   <- ontologyRequest(
                    cache.refreshAfter(queue.submit(limits)(answered.await *> store.query(eraseBooks))),
                  ).fork
        _       <- TestClock.adjust(40.seconds)
        unknown <- change.await
        during  <- cache.getCacheData
        next    <- ontologyRequest(cache.getCacheData).fork
        _       <- TestClock.adjust(1.second)
        locked  <- next.poll.map(_.isEmpty)
        _       <- answered.succeed(())
        after   <- (TestClock.adjust(100.millis) *> next.poll).repeatUntil(_.isDefined) *> next.join
      } yield assertTrue(hasBooks(before), isUnknown(unknown), hasBooks(during), locked, !hasBooks(after))
    }.provide(OntologyCacheLive.layer, TriplestoreServiceInMemory.emptyLayer, TestStringFormatter.layer),
    test("a request that ends while its late refresh runs keeps the lock until the refresh is done") {
      for {
        queue      <- TriplestoreWriteQueue.make
        answered   <- Promise.make[Nothing, Unit]
        failed     <- Promise.make[Nothing, Unit]
        end        <- Promise.make[Nothing, Unit]
        refreshing <- Promise.make[Nothing, Unit]
        refreshed  <- Promise.make[Nothing, Unit]
        cache       = cacheWith(refreshing.succeed(()) *> refreshed.await)
        change     <- ontologyRequest(
                    cache
                      .refreshAfter(queue.submit(limits)(answered.await))
                      .onError(_ => failed.succeed(()) *> end.await),
                  ).fork
        _       <- TestClock.adjust(40.seconds)
        _       <- failed.await
        _       <- answered.succeed(()) *> refreshing.await
        _       <- end.succeed(())
        unknown <- change.await
        next    <- ontologyRequest(ZIO.unit).fork
        _       <- TestClock.adjust(10.seconds)
        locked  <- next.poll.map(_.isEmpty)
        _       <- refreshed.succeed(())
        _       <- (TestClock.adjust(100.millis) *> next.poll).repeatUntil(_.isDefined) *> next.join
      } yield assertTrue(isUnknown(unknown), locked)
    },
    test("a change whose write is done refreshes the cache whenever it is interrupted") {
      ZIO
        .foreach(Chunk.range(0, 5000)) { i =>
          for {
            written   <- Ref.make(false)
            refreshed <- Ref.make(false)
            change    <- cacheWith(refreshed.set(true)).refreshAfter(written.set(true)).fork
            _         <- ZIO.yieldNow.repeatN(i % 5)
            _         <- change.interrupt
            stale     <- written.get.zipWith(refreshed.get)(_ && !_)
          } yield stale
        }
        .map(stale => assertTrue(!stale.contains(true)))
    },
    test("a write that is answered in time refreshes the cache once") {
      for {
        queue     <- TriplestoreWriteQueue.make
        refreshes <- Ref.make(0)
        _         <- ontologyRequest(cacheWith(refreshes.update(_ + 1)).refreshAfter(queue.submit(limits)(ZIO.unit)))
        count     <- refreshes.get
      } yield assertTrue(count == 1)
    },
    test("a write with an unknown outcome refreshes the cache once, after it is done") {
      for {
        refreshes <- Ref.make(0)
        (_, exit) <- afterUnknownOutcome(refreshes.update(_ + 1))
        _         <- nextOntologyRequest
        count     <- refreshes.get
      } yield assertTrue(isUnknown(exit), count == 1)
    },
    test("a write that is not sent does not refresh the cache") {
      for {
        refreshes <- Ref.make(0)
        cache      = cacheWith(refreshes.update(_ + 1))
        exit      <- ontologyRequest(cache.refreshAfter(ZIO.fail(TriplestoreWriteNotSentException(false)))).exit
        count     <- refreshes.get
      } yield assertTrue(exit.isFailure, count == 0)
    },
    test("a change that fails after a part of it was written refreshes the cache") {
      for {
        queue     <- TriplestoreWriteQueue.make
        refreshes <- Ref.make(0)
        write      = queue.submit(limits)(ZIO.unit) *> ZIO.fail(TriplestoreWriteNotSentException(true))
        exit      <- ontologyRequest(cacheWith(refreshes.update(_ + 1)).refreshAfter(write)).exit
        count     <- refreshes.get
      } yield assertTrue(exit.isFailure, count == 1)
    },
    test("a change that is interrupted while it refreshes the cache still refreshes it") {
      for {
        queue     <- TriplestoreWriteQueue.make
        started   <- Promise.make[Nothing, Unit]
        refreshes <- Ref.make(0)
        refresh    = ZIO.ifZIO(started.succeed(()))(ZIO.never, refreshes.update(_ + 1))
        change    <- ontologyRequest(cacheWith(refresh).refreshAfter(queue.submit(limits)(ZIO.unit))).fork
        _         <- started.await
        _         <- change.interrupt
        count     <- refreshes.get
      } yield assertTrue(count == 1)
    },
    test("a late refresh that fails is logged and frees the lock and the slot") {
      for {
        (queue, _) <- afterUnknownOutcome(ZIO.fail(new RuntimeException("refresh")))
        _          <- queue.submit(limits)(ZIO.unit)
        _          <- nextOntologyRequest
        logged     <- ZTestLogger.logOutput.map(_.map(_.message()))
      } yield assertTrue(logged.contains(refreshLost))
    },
    test("a late refresh keeps the lock; one that does not end is given up, is logged and frees the lock and the slot") {
      for {
        started    <- Promise.make[Nothing, Unit]
        (queue, _) <- afterUnknownOutcome(started.succeed(()) *> ZIO.never)
        _          <- started.await
        refused    <- ontologyRequest(ZIO.unit).fork
        _          <- TestClock.adjust(15.seconds)
        locked     <- refused.await
        _          <- TestClock.adjust(105.seconds)
        _          <- queue.submit(limits)(ZIO.unit)
        _          <- nextOntologyRequest
        logged     <- ZTestLogger.logOutput.map(_.map(_.message()))
      } yield assertTrue(locked.isFailure, logged.contains(refreshLost))
    },
  ) @@ TestAspect.sequential @@ TestAspect.timeout(60.seconds)
}
