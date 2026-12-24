/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo.service

import org.junit.runner.RunWith
import zio.*
import zio.test.ZIOSpecDefault
import zio.test.assertTrue

import java.time.Instant

import dsp.errors.InconsistentRepositoryDataException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.IriConversions.ConvertibleIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.slice.common.KnoraIris.OntologyIri
import org.knora.webapi.slice.ontology.repo.ReparentDescriptionPropertyQuery
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

/**
 * This spec is used to test [[org.knora.webapi.slice.ontology.repo.service.OntologyCache]].
 */
@RunWith(classOf[DspZTestJUnitRunner])
class OntologyCacheLiveSpec extends ZIOSpecDefault {

  private val rdfDataObjects: List[RdfDataObject] = List(
    RdfDataObject(
      path = "test_data/project_ontologies/books-onto.ttl",
      name = "http://www.knora.org/ontology/0001/books",
    ),
    RdfDataObject(
      path = "test_data/project_data/books-data.ttl",
      name = "http://www.knora.org/data/0001/books",
    ),
  )

  private given StringFormatter = TestStringFormatter.instance

  // The stored date ends in a zero, which the store returns as 00.12Z.
  private val liftOntology = RdfDataObject(
    path = "test_data/project_ontologies/lift-description-onto.ttl",
    name = "http://www.knora.org/ontology/0001/liftdesc",
  )
  private val liftOntologyIri = OntologyIri.unsafeFrom("http://0.0.0.0:3333/ontology/0001/liftdesc/v2".toSmartIri)
  private val liftDate        = Instant.parse("2026-12-01T10:00:00.120Z")

  private def loadFailureAfterReparent(property: String, date: Instant) =
    for {
      _      <- ZIO.serviceWithZIO[TriplestoreService](_.resetTripleStoreContent(List(liftOntology)))
      update <- ReparentDescriptionPropertyQuery.build(liftOntologyIri.makeProperty(property), date)
      result <- ZIO.serviceWithZIO[OntologyCache](_.loadFailureAfter(liftOntologyIri, update))
    } yield result

  override val spec = suite("OntologyCache")(
    test("should return an error if the cache is not available") {
      for {
        _     <- ZIO.serviceWithZIO[TriplestoreService](_.resetTripleStoreContent(rdfDataObjects))
        _     <- ZIO.serviceWithZIO[OntologyCache](_.refreshCache())
        cache <- ZIO.serviceWithZIO[OntologyCache](_.getCacheData.map(_.ontologies))
      } yield assertTrue(cache.size == 13)
    },
    suite("loadFailureAfter")(
      test("reports why an update would leave the ontologies unloadable, despite a canonicalised date") {
        loadFailureAfterReparent("hasBothNote", liftDate).map(failure => assertTrue(failure.isDefined))
      },
      test("reports nothing for an update after which the ontologies load") {
        loadFailureAfterReparent("hasRichNote", liftDate).map(failure => assertTrue(failure.isEmpty))
      },
      test("fails when the update changes nothing, rather than reporting that the ontologies load") {
        loadFailureAfterReparent("hasBothNote", Instant.parse("2020-01-01T00:00:00Z")).exit.map(exit =>
          assertTrue(
            exit.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[InconsistentRepositoryDataException]),
          ),
        )
      },
    ),
  ).provide(OntologyCacheLive.layer, TriplestoreServiceInMemory.emptyLayer, TestStringFormatter.layer)
}
