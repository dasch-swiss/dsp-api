/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.junit.runner.RunWith
import zio.*
import zio.nio.file.Files
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.common.PlaceholderIri
import org.knora.webapi.slice.resources.service.FileUseService
import org.knora.webapi.store.iiif.impl.SipiServiceMock
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class ImportedFileUseSpec extends ZIOSpecDefault {

  private val kb    = "http://www.knora.org/ontology/knora-base#"
  private val one   = "http://rdfh.ch/0001/resource-one"
  private val two   = "http://rdfh.ch/0001/resource-two"
  private val three = "http://rdfh.ch/0001/resource-three"

  private def file(
    resource: String,
    filename: String,
    value: String = "file",
    valueClass: String = "StillImageFileValue",
  ) =
    s"""<$resource> <${kb}hasStillImageFileValue> <$resource/values/$value> <http://www.knora.org/data/0001/anything> .
       |<$resource/values/$value> <http://www.w3.org/1999/02/22-rdf-syntax-ns#type> <$kb$valueClass> <http://www.knora.org/data/0001/anything> .
       |<$resource/values/$value> <${kb}internalFilename> "$filename" <http://www.knora.org/data/0001/anything> .
       |""".stripMargin

  private def problems(files: String*): RIO[ImportedFileUse, List[String]] = ZIO.scoped {
    for {
      data   <- Files.createTempFileScoped(".nq", None, Seq.empty)
      _      <- Files.writeBytes(data, Chunk.fromArray(files.mkString.getBytes("UTF-8")))
      result <- ZIO.serviceWithZIO[ImportedFileUse](_.problems(data))
    } yield result
  }

  private val existing = "http://rdfh.ch/0002/existing"

  private def storeExisting(resource: String, filename: String) = ZIO.serviceWithZIO[TriplestoreService](
    _.query(
      Update(
        s"""INSERT DATA { GRAPH <http://www.knora.org/data/0002/other> {
           |  <$resource> <${kb}attachedToProject> <http://rdfh.ch/projects/0002> ;
           |    <${kb}isDeleted> true ;
           |    <${kb}hasStillImageFileValue> <$resource/values/file> .
           |  <$resource/values/file> <${kb}internalFilename> "$filename" .
           |} }""".stripMargin,
      ),
    ),
  )

  override def spec: Spec[TestEnvironment, Any] = suite("ImportedFileUse should")(
    test("find no problem when every resource has its own file") {
      problems(file(one, "one.jpx"), file(two, "two.jpx")).map(found => assertTrue(found.isEmpty))
    },
    test("report every file that several resources of the payload use, with those resources") {
      problems(file(one, "a.jpx"), file(two, "a.jpx"), file(one, "b.jpx", "other"), file(three, "b.jpx")).map(found =>
        assertTrue(
          found == List(
            s"The file 'a.jpx' is used by several resources: <$one>, <$two>.",
            s"The file 'b.jpx' is used by several resources: <$one>, <$three>.",
          ),
        ),
      )
    },
    test("report a file of an existing resource, with that resource, also one that is marked as deleted") {
      for {
        _     <- storeExisting(existing, "existing.jpx")
        found <- problems(file(one, "existing.jpx"), file(two, "two.jpx"))
      } yield assertTrue(
        found == List(s"The file 'existing.jpx', used by <$one>, already belongs to <$existing>."),
      )
    },
    test("name all existing resources that have the file, sorted and without those of the payload") {
      for {
        _     <- ZIO.foreachDiscard(List(s"$existing-b", one, s"$existing-a"))(storeExisting(_, "existing.jpx"))
        found <- problems(file(one, "existing.jpx"))
      } yield assertTrue(
        found == List(s"The file 'existing.jpx', used by <$one>, already belongs to <$existing-a>, <$existing-b>."),
      )
    },
    test("name the existing resources of each file separately") {
      for {
        _     <- storeExisting(s"$existing-a", "a.jpx") *> storeExisting(s"$existing-b", "b.jpx")
        found <- problems(file(one, "b.jpx"), file(two, "a.jpx"), file(three, "a.jpx"))
      } yield assertTrue(
        found == List(
          s"The file 'a.jpx' is used by several resources: <$three>, <$two>.",
          s"The file 'a.jpx', used by <$three>, <$two>, already belongs to <$existing-a>.",
          s"The file 'b.jpx', used by <$one>, already belongs to <$existing-b>.",
        ),
      )
    },
    test("allow one resource to use its file in two values") {
      problems(file(one, "a.jpx"), file(one, "a.jpx", "other")).map(found => assertTrue(found.isEmpty))
    },
    test("allow the placeholder and external images to any number of resources") {
      val placeholder = PlaceholderIri.instance.value
      val external    = "StillImageExternalFileValue"
      problems(
        file(one, placeholder),
        file(two, placeholder),
        file(one, "internalFilename", "external", external),
        file(two, "internalFilename", "external", external),
      ).map(found => assertTrue(found.isEmpty))
    },
  ).provide(
    ImportedFileUse.layer,
    FileUseService.layer,
    SipiServiceMock.layer,
    TriplestoreServiceInMemory.emptyLayer,
    TestStringFormatter.layer,
  )
}
