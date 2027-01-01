/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3.projects

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

@RunWith(classOf[DspZTestJUnitRunner])
class ProjectDataImportFilesE2ESpec extends E2EZSpec with ViolationImportSupport {

  override protected def sipiServiceLayer = BulkImportParityFakeSipiService.layer

  private val graphs = "test_data/bulk-import-parity/initial-db-graphs/"

  override def rdfDataObjects: List[RdfDataObject] = List(
    RdfDataObject(graphs + "admin.ttl", "http://www.knora.org/data/admin"),
    RdfDataObject(graphs + "permissions.ttl", "http://www.knora.org/data/permissions"),
    RdfDataObject(graphs + "onto.ttl", "http://www.knora.org/ontology/9999/onto"),
    RdfDataObject(graphs + "in-built.ttl", "http://www.knora.org/ontology/9999/in-built"),
    RdfDataObject(graphs + "second-onto.ttl", "http://www.knora.org/ontology/9999/second-onto"),
    RdfDataObject(graphs + "data.ttl", "http://www.knora.org/data/9999/core-validation"),
  )

  override protected val projectIri: String     = "http://rdfh.ch/projects/Rt2eOA19Q16vMYb_cIkw2g"
  override protected val onBehalfOfUser: String = "testerKnownUser"

  private val image         = "4u6NKBRcL3P-alABlxHHBJg.jpx"
  private val imageResource = "http://rdfh.ch/9999/u6mcZkEiQhWKFQtj6RDuZw"
  private val otherImage    = "5v7OLCSdM4Q-bmBCmyIICKh.jpx"
  private val otherResource = "http://rdfh.ch/9999/68K01LHmTo2JQJCWxOLLug"
  private val video         = "7bQ2mNpXk4R-cDeFgHiJkLm.mp4"
  private val audio         = "8cR3nOqYl5S-dEfGhIjKlMn.mp3"

  private val payload = ZIO.attemptBlocking(
    scala.io.Source.fromResource("test_data/bulk-import-parity/bulk-import/data.jsonld").mkString,
  )

  private val storeResourceWithVideo = ZIO.serviceWithZIO[TriplestoreService](
    _.query(
      Update(
        s"""PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
           |INSERT DATA { GRAPH <http://www.knora.org/data/0001/anything> {
           |  <http://rdfh.ch/0001/existing> knora-base:attachedToProject <http://rdfh.ch/projects/0001> ;
           |    knora-base:hasMovingImageFileValue <http://rdfh.ch/0001/existing/values/file> .
           |  <http://rdfh.ch/0001/existing/values/file> knora-base:internalFilename "$video" .
           |} }""".stripMargin,
      ),
    ),
  )

  override val e2eSpec: Spec[env, Any] = suite("The files of a project data import")(
    test("belong to one resource: the import fails, names every other case, and writes nothing") {
      for {
        _          <- storeResourceWithVideo
        ended      <- payload.map(_.replace(otherImage, image)).flatMap(importAndWait)
        notWritten <- resourceNotFound(imageResource)
      } yield assertTrue(
        ended.accepted,
        ended.failed,
        ended.reports(s"The file '$image' is used by several resources: <$otherResource>, <$imageResource>."),
        ended.reports(s"The file '$video', used by"),
        ended.reports("already belongs to <http://rdfh.ch/0001/existing>."),
        ended.errorMessage.linesIterator.size == 2,
        notWritten,
      )
    },
    test("have the name that their upload returned: the import fails, names every other case, and writes nothing") {
      for {
        ended <- payload
                   .map(_.replace(image, image.replace(".jpx", ".jp2")).replace(audio, audio.replace(".mp3", ".wav")))
                   .flatMap(importAndWait)
        notWritten <- resourceNotFound(imageResource)
      } yield assertTrue(
        ended.failed,
        ended.reports(s"The filename '${image.replace(".jpx", ".jp2")}' of"),
        ended.reports(s"The filename '${audio.replace(".mp3", ".wav")}' of"),
        notWritten,
      )
    },
  ) @@ TestAspect.sequential
}
