/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.standoff.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import dsp.errors.BadRequestException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.service.KnoraProjectRepoLive
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.ontology.domain.service.StandoffEntityInfoServiceLive
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheLive
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoLive
import org.knora.webapi.store.iiif.impl.SipiServiceMock
import org.knora.webapi.store.triplestore.TestDatasetBuilder.emptyDataset
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory
import org.knora.webapi.store.triplestore.defaults.BuiltInGraphs

/** Unit spec for the caches of [[StandoffMappingServiceLive]]; counting loaders stand in for the triplestore and Sipi. */
@RunWith(classOf[DspZTestJUnitRunner])
class StandoffMappingServiceLiveSpec extends ZIOSpecDefault {

  // A failed load expires at the instant it completed, and zio-cache treats an entry as expired only once the clock
  // is strictly after that instant; the TestClock stands still unless it is moved.
  private val tick = TestClock.adjust(1.nano)

  def spec: Spec[Any, Any] = suite("StandoffMappingServiceLive")(cachesSuite, layerSuite)

  private val cachesSuite = suite("caches")(
    test("serve a second request without loading again") {
      for {
        loads <- Ref.make(0)
        cache <- ZIO.serviceWithZIO[CacheManager](StandoffMappingServiceLive.makeCache[String, String](_) { key =>
                   loads.update(_ + 1).as(s"value of $key")
                 })
        first  <- cache.get("k")
        _      <- tick
        second <- cache.get("k")
        count  <- loads.get
      } yield assertTrue(first == "value of k", second == "value of k", count == 1)
    },
    test("do not keep a failed or missing lookup, so a value that appears later is found") {
      for {
        loads <- Ref.make(0)
        cache <- ZIO.serviceWithZIO[CacheManager](StandoffMappingServiceLive.makeCache[String, String](_) { _ =>
                   loads.updateAndGet(_ + 1).flatMap {
                     case 1 => ZIO.fail(BadRequestException("not found"))
                     case 2 => ZIO.die(BadRequestException("mapping does not exist"))
                     case _ => ZIO.succeed("created later")
                   }
                 })
        failed <- cache.get("k").exit
        _      <- tick
        died   <- cache.get("k").exit
        _      <- tick
        found  <- cache.get("k")
      } yield assertTrue(failed.isFailure, died.isFailure, found == "created later")
    },
    test("are emptied by CacheManager.clearAll") {
      for {
        loads   <- Ref.make(0)
        manager <- ZIO.service[CacheManager]
        cache   <- StandoffMappingServiceLive.makeCache[String, String](manager)(_ => loads.update(_ + 1).as("v"))
        _       <- cache.get("k")
        _       <- manager.clearAll()
        size    <- cache.size
        _       <- cache.get("k")
        count   <- loads.get
      } yield assertTrue(size == 0, count == 2)
    },
    test("an interrupted first caller does not fail a concurrent caller waiting for the same key") {
      for {
        loads   <- Ref.make(0)
        entered <- Promise.make[Nothing, Unit]
        release <- Promise.make[Nothing, Unit]
        cache   <- ZIO.serviceWithZIO[CacheManager](StandoffMappingServiceLive.makeCache[String, String](_) { _ =>
                   loads.update(_ + 1) *> entered.succeed(()) *> release.await.as("v")
                 })
        first  <- cache.get("k").fork
        _      <- entered.await
        waiter <- cache.get("k").fork
        // the waiter has found the pending lookup once it counts as a hit
        _ <- cache.cacheStats.repeatUntil(_.hits == 1)
        _ <- first.interruptFork
        // give the interruption time to reach the first caller while its lookup is still running
        _      <- Live.live(ZIO.sleep(100.millis))
        _      <- release.succeed(())
        waited <- waiter.join
        count  <- loads.get
      } yield assertTrue(waited == "v", count == 1)
    },
  ).provide(CacheManager.layer)

  private val getStandardMapping =
    ZIO.serviceWithZIO[StandoffMappingService](_.getMappingV2(StandoffMappingIri.StandardMapping))

  private val WrongIri = "http://example.org/ontology#Wrong"

  private def failsNaming(iri: String)(classIri: String, propertyIri: String) = {
    val mappingIri = "http://rdfh.ch/projects/0001/mappings/Stored"
    val insert     =
      s"""|PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
          |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
          |INSERT DATA { GRAPH <http://www.knora.org/data/0001/anything> {
          |  <$mappingIri> a knora-base:XMLToStandoffMapping ;
          |    rdfs:label "stored" ;
          |    knora-base:hasMappingElement <$mappingIri/elements/e> .
          |  <$mappingIri/elements/e> a knora-base:MappingElement ;
          |    knora-base:mappingHasXMLTagname "text" ;
          |    knora-base:mappingHasXMLNamespace "noNamespace" ;
          |    knora-base:mappingHasXMLClass "noClass" ;
          |    knora-base:mappingHasStandoffClass <$classIri> ;
          |    knora-base:mappingElementRequiresSeparator false ;
          |    knora-base:mappingHasXMLAttribute <$mappingIri/elements/a> .
          |  <$mappingIri/elements/a> a knora-base:MappingXMLAttribute ;
          |    knora-base:mappingHasXMLAttributename "a" ;
          |    knora-base:mappingHasXMLNamespace "noNamespace" ;
          |    knora-base:mappingHasStandoffProperty <$propertyIri> .
          |} }""".stripMargin
    for {
      _    <- ZIO.serviceWithZIO[TriplestoreService](_.query(Update(insert)))
      exit <- ZIO.serviceWithZIO[StandoffMappingService](_.getMappingV2(StandoffMappingIri.unsafeFrom(mappingIri))).exit
    } yield assert(exit)(
      Assertion.fails(Assertion.isSubtype[BadRequestException](Assertion.hasMessage(Assertion.containsString(iri)))),
    )
  }

  private val layerSuite = suite("layer")(
    test("serves a mapping from its cache until CacheManager.clearAll") {
      for {
        triplestore <- ZIO.service[TriplestoreService]
        _           <- triplestore.insertDataIntoTriplestore(BuiltInGraphs.versionGraphLast, prependDefaults = false)
        _           <- ZIO.serviceWithZIO[OntologyCache](_.refreshCache())
        loaded      <- getStandardMapping
        _           <- triplestore.dropDataGraphByGraph()
        cached      <- getStandardMapping
        _           <- ZIO.serviceWithZIO[CacheManager](_.clearAll())
        afterClear  <- getStandardMapping.exit
      } yield assertTrue(cached.mapping == loaded.mapping, afterClear.isFailure)
    },
    test("fails with a BadRequestException, not a defect, for a mapping that does not exist") {
      val unknownMappingIri = StandoffMappingIri.unsafeFrom("http://rdfh.ch/projects/0001/mappings/DoesNotExist")
      for {
        exit <- ZIO.serviceWithZIO[StandoffMappingService](_.getMappingV2(unknownMappingIri)).exit
      } yield assert(exit)(
        Assertion.fails(
          Assertion.isSubtype[BadRequestException](
            Assertion.hasMessage(Assertion.containsString("does not exist in triplestore")),
          ),
        ),
      )
    },
    test("fails with a BadRequestException, not a defect, for a stored class IRI that cannot be read") {
      failsNaming(WrongIri)(classIri = WrongIri, propertyIri = KnownIris.KnoraBase.StandoffTagHasLink.value)
    },
    test("fails with a BadRequestException, not a defect, for a stored property IRI that cannot be read") {
      failsNaming(WrongIri)(classIri = KnownIris.Standoff.StandoffFootnoteTag.value, propertyIri = WrongIri)
    },
  ).provide(
    AppConfig.layer,
    CacheManager.layer,
    emptyDataset,
    KnoraProjectRepoLive.layer,
    KnoraProjectService.layer,
    LicenseRepo.layer,
    OntologyCacheLive.layer,
    OntologyRepoLive.layer,
    SipiServiceMock.layer,
    StandoffEntityInfoServiceLive.layer,
    StandoffMappingServiceLive.layer,
    TestStringFormatter.layer,
    TriplestoreServiceInMemory.layer,
  )
}
