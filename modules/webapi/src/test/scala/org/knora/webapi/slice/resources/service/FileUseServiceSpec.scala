/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.resources.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import java.util.UUID

import dsp.errors.BadRequestException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.v2.responder.valuemessages.*
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.AssetId
import org.knora.webapi.slice.common.PlaceholderIri
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.resources.IiifImageRequestUrl
import org.knora.webapi.store.iiif.api.FileMetadataSipiResponse
import org.knora.webapi.store.iiif.api.SipiService
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class FileUseServiceSpec extends ZIOSpecDefault {

  private val shortcode = Shortcode.unsafeFrom("0001")

  private val one     = ResourceIri.unsafeFrom("http://rdfh.ch/0001/resource-one")
  private val another = ResourceIri.unsafeFrom("http://rdfh.ch/0001/resource-another")
  private val file    = "3KtDiJm4XxY-1PUUCffsF4S.jpx"
  private val newer   = "1e9pDiEswJP-bTH4rX7X8pV.jpx"
  private val renamed = "3KtDiJm4XxY-1PUUCffsF4S.jp2"

  private val ingestWithJpxFiles = ZLayer.succeed(new SipiService {
    override def getFileMetadataFromDspIngest(shortcode: Shortcode, assetId: AssetId) =
      ZIO.succeed(FileMetadataSipiResponse(s"$assetId.jpx", None, None, "image/jp2", None, None, None, None, None))
    override def getTextFileRequest(fileUrl: String, senderName: String) = ZIO.dieMessage("not used")
  })

  private def image(filename: String) = StillImageFileValueContentV2(ApiV2Complex, stored(filename), 1, 1)

  private def stored(filename: String) = FileValueV2(filename, "image/jp2")

  private def external(filename: String) = StillImageExternalFileValueContentV2(
    ApiV2Complex,
    stored(filename),
    IiifImageRequestUrl.unsafeFrom("https://iiif.example.org/image/abc/full/max/0/default.jpg"),
  )

  private def everyKindOfFile(filename: String): List[FileValueContentV2] = List(
    image(filename),
    StillImageVectorFileValueContentV2(ApiV2Complex, stored(filename)),
    DocumentFileValueContentV2(ApiV2Complex, stored(filename), None, None, None),
    ArchiveFileValueContentV2(ApiV2Complex, stored(filename)),
    TextFileValueContentV2(ApiV2Complex, stored(filename)),
    AudioFileValueContentV2(ApiV2Complex, stored(filename)),
    MovingImageFileValueContentV2(ApiV2Complex, stored(filename)),
  )

  private def insert(triples: String): RIO[TriplestoreService, Unit] =
    ZIO.serviceWithZIO[TriplestoreService](
      _.query(
        Update(
          s"""PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |INSERT DATA { GRAPH <http://www.knora.org/data/0001/anything> { $triples } }""".stripMargin,
        ),
      ),
    )

  private def store(
    resource: ResourceIri,
    filename: String,
    resourceDeleted: Boolean = false,
    valueDeleted: Boolean = false,
  ): RIO[TriplestoreService, Unit] =
    insert(
      s"""<$resource> knora-base:attachedToProject <http://rdfh.ch/projects/0001> ;
         |  knora-base:isDeleted $resourceDeleted ;
         |  knora-base:hasStillImageFileValue <$resource/values/current> .
         |<$resource/values/current> knora-base:internalFilename "$filename" ;
         |  knora-base:isDeleted $valueDeleted .""".stripMargin,
    )

  private def storeOlderVersion(resource: ResourceIri, filename: String): RIO[TriplestoreService, Unit] =
    insert(
      s"""<$resource/values/current> knora-base:previousValue <$resource/values/older> .
         |<$resource/values/older> knora-base:internalFilename "$filename" ; knora-base:isDeleted false .""".stripMargin,
    )

  private def write(resource: ResourceIri, contents: ValueContentV2*): RIO[FileUseService, Boolean] =
    use(resource, contents)(ZIO.unit).as(true).catchSome { case _: BadRequestException => ZIO.succeed(false) }

  private def use[R](resource: ResourceIri, contents: Seq[ValueContentV2])(
    effect: RIO[R, Unit],
  ): RIO[R & FileUseService, Unit] =
    for {
      env     <- ZIO.environment[R]
      service <- ZIO.service[FileUseService]
      _       <- service.withSoleUse(UUID.randomUUID, shortcode, resource, contents)(effect.provideEnvironment(env))
    } yield ()

  override def spec: Spec[TestEnvironment, Any] = suite("FileUseService should")(
    test("allow a file that no resource uses") {
      write(one, image(file)).map(allowed => assertTrue(allowed))
    },
    test("refuse a file of another resource, for every kind of file value") {
      for {
        _       <- store(another, file)
        allowed <- ZIO.foreach(everyKindOfFile(file))(write(one, _))
      } yield assertTrue(allowed.forall(!_))
    },
    test("name the file, but not the resource that uses it, in the refusal") {
      for {
        _     <- store(another, file)
        error <- use(one, Seq(image(file)))(ZIO.unit).flip
      } yield assertTrue(error.getMessage.contains(file), !error.getMessage.contains(another.value))
    },
    test("not run the write when one of several files belongs to another resource") {
      for {
        _       <- store(another, file)
        written <- Ref.make(false)
        _       <- use(one, Seq(image(newer), image(file)))(written.set(true)).ignore
        ran     <- written.get
      } yield assertTrue(!ran)
    },
    test("refuse a file of an older version of another resource's file value") {
      for {
        _       <- store(another, newer) *> storeOlderVersion(another, file)
        allowed <- write(one, image(file))
      } yield assertTrue(!allowed)
    },
    test("refuse a file of a resource that is marked as deleted") {
      for {
        _       <- store(another, file, resourceDeleted = true)
        allowed <- write(one, image(file))
      } yield assertTrue(!allowed)
    },
    test("refuse a file of another resource's value that is marked as deleted") {
      for {
        _       <- store(another, file, valueDeleted = true)
        allowed <- write(one, image(file))
      } yield assertTrue(!allowed)
    },
    test("allow a resource its current file and the file of an older version") {
      for {
        _       <- store(one, newer) *> storeOlderVersion(one, file)
        current <- write(one, image(newer))
        older   <- write(one, image(file))
      } yield assertTrue(current, older)
    },
    test("allow resources that already share a file to keep it, and refuse it to a third one") {
      for {
        _      <- store(one, file) *> store(another, file)
        first  <- write(one, image(file))
        second <- write(another, image(file))
        third  <- write(ResourceIri.unsafeFrom("http://rdfh.ch/0001/resource-third"), image(file))
      } yield assertTrue(first, second, !third)
    },
    test("allow the placeholder and external images, which stand for no stored file, to any number of resources") {
      val placeholder = PlaceholderIri.instance.value
      for {
        _ <- store(another, placeholder) *> insert(s"""<$another/values/current>
                                                      | knora-base:internalFilename "internalFilename" .""".stripMargin)
        placeholders <- write(one, image(placeholder))
        externals    <- write(one, external("internalFilename"))
      } yield assertTrue(placeholders, externals)
    },
    test("allow only the filename that ingest reports, for every kind of file value") {
      for {
        refused <- ZIO.foreach(everyKindOfFile(renamed))(content => use(one, Seq(content))(ZIO.unit).flip)
        allowed <- ZIO.foreach(everyKindOfFile(file))(write(one, _))
      } yield assertTrue(
        refused.forall(_.isInstanceOf[BadRequestException]),
        refused.forall(_.getMessage.contains(renamed)),
        allowed.forall(identity),
      )
    },
    test("allow a resource to keep a filename that ingest does not report") {
      for {
        _       <- store(one, renamed)
        allowed <- write(one, image(renamed))
      } yield assertTrue(allowed)
    },
    test("find the resources of many files at once") {
      val unknown = List.tabulate(2500)(n => s"unknown-$n.jpx")
      for {
        _     <- store(one, file) *> store(another, file) *> storeOlderVersion(another, newer)
        users <- ZIO.serviceWithZIO[FileUseService](_.resourcesUsing((file :: newer :: unknown).toSet))
      } yield assertTrue(users == Map(file -> Set(one.value, another.value), newer -> Set(another.value)))
    },
    test("give a file to only one of several simultaneous requests") {
      val resources = List.tabulate(5)(n => ResourceIri.unsafeFrom(s"http://rdfh.ch/0001/simultaneous-$n"))
      for {
        results <- ZIO.foreachPar(resources)(resource =>
                     use(resource, Seq(image(file)))(ZIO.sleep(50.millis) *> store(resource, file)).either,
                   )
      } yield assertTrue(
        results.count(_.isRight) == 1,
        results.flatMap(_.left.toOption).forall(_.isInstanceOf[BadRequestException]),
      )
    },
    test("not make requests for different files wait for each other") {
      for {
        bothRunning <- Promise.make[Nothing, Unit]
        running     <- Ref.make(0)
        meet         = running.updateAndGet(_ + 1).flatMap(n => bothRunning.succeed(()).when(n == 2)) *> bothRunning.await
        result      <- (use(one, Seq(image(file)))(meet) <&> use(another, Seq(image(newer)))(meet)).timeout(10.seconds)
      } yield assertTrue(result.isDefined)
    },
  ).provide(
    FileUseService.layer,
    ingestWithJpxFiles,
    TriplestoreServiceInMemory.emptyLayer,
    TestStringFormatter.layer,
  ) @@ TestAspect.sequential @@ TestAspect.withLiveClock
}
