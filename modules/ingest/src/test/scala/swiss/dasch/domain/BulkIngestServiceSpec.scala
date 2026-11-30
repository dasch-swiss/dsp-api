/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.domain

import eu.timepit.refined.types.string.NonEmptyString
import org.junit.runner.RunWith
import swiss.dasch.api.SipiClientMock
import swiss.dasch.domain.Asset.StillImageAsset
import swiss.dasch.domain.AugmentedPath.Conversions.given_Conversion_AugmentedPath_Path
import swiss.dasch.domain.AugmentedPath.JpxDerivativeFile
import swiss.dasch.domain.AugmentedPath.OrigFile
import swiss.dasch.infrastructure.CommandExecutorMock
import swiss.dasch.infrastructure.CorrelationId
import swiss.dasch.infrastructure.ProcessOutput
import swiss.dasch.test.SpecConfigurations
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path
import zio.stream.ZStream
import zio.test.TestAspect
import zio.test.TestClock
import zio.test.ZIOSpecDefault
import zio.test.ZTestLogger
import zio.test.assertCompletes
import zio.test.assertTrue

import scala.language.implicitConversions

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class BulkIngestServiceSpec extends ZIOSpecDefault {
  // accessor functions for testing
  private val storageService    = ZIO.serviceWithZIO[StorageService]
  private val bulkIngestService = ZIO.serviceWithZIO[BulkIngestService]

  private def getBulkIngestMappingCsv(shortcode: ProjectShortcode) =
    bulkIngestService(_.getBulkIngestMappingCsv(shortcode))

  private def getBulkIngestFailedCsv(shortcode: ProjectShortcode) =
    bulkIngestService(_.getBulkIngestFailedCsv(shortcode))

  private val shortcode = ProjectShortcode.unsafeFrom("0001")

  object TestData {
    val stillImageAsset: StillImageAsset = StillImageAsset(
      AssetRef(AssetId.unsafeFrom("aaaa"), ProjectShortcode.unsafeFrom("0001")),
      Original(OrigFile.unsafeFrom("original.jpg.orig"), NonEmptyString.unsafeFrom("original.jpg")),
      JpxDerivativeFile.unsafeFrom("original.jpx"),
      StillImageMetadata(Dimensions.unsafeFrom(6, 6), None, None),
    )
  }

  private val startBulkIngestSuite = suite("start ingest")(
    test("lock project while ingesting") {
      for {
        // given
        importDir <- storageService(_.getImportFolder(shortcode).tap(Files.createDirectories(_)))
        _         <- Files.createFile(importDir / "0001.tif")

        // when
        ingestFiber <- bulkIngestService(_.startBulkIngest(shortcode))
        failed      <- bulkIngestService(_.startBulkIngest(shortcode)).fork
        _           <- TestClock.adjust(700.second)

        // then
        failed        <- failed.join.exit
        ingestResult  <- ingestFiber.join
        projectDir    <- storageService(_.getProjectFolder(shortcode))
        projectExists <- Files.isDirectory(projectDir.path)
      } yield assertTrue(ingestResult == IngestResult.success, failed.isFailure, projectExists)
    },
    test("fail when import folder does not exist") {
      for {
        _    <- storageService(_.getImportFolder(shortcode).tap(Files.deleteIfExists(_)))
        exit <- bulkIngestService(_.startBulkIngest(shortcode)).exit
      } yield assertTrue(exit == Exit.fail(BulkIngestError.ImportFolderDoesNotExist))
    },
  )

  private val finalizeBulkIngestSuite = suite("finalize bulk ingest should")(
    test("remove all files") {
      for {
        // given
        importDir     <- storageService(_.getImportFolder(shortcode)).tap(Files.createDirectories(_))
        _             <- Files.createFile(importDir / "0001.tif")
        mappingCsvFile = importDir.parent.head / s"mapping-$shortcode.csv"
        _             <- Files.createFile(mappingCsvFile)
        failedCsvFile  = importDir.parent.head / s"failed-$shortcode.csv"
        _             <- Files.createFile(failedCsvFile)
        // when
        fork <- bulkIngestService(_.finalizeBulkIngest(shortcode))
        // then
        _                  <- fork.join
        importDirDeleted   <- Files.exists(importDir).negate
        mappingFileDeleted <- Files.exists(mappingCsvFile).negate
        failedFileDeleted  <- Files.exists(failedCsvFile).negate
      } yield assertTrue(importDirDeleted && mappingFileDeleted && failedFileDeleted)
    },
    test("fail when import folder does not exist") {
      for {
        _    <- storageService(_.getImportFolder(shortcode).tap(Files.deleteIfExists(_)))
        exit <- bulkIngestService(_.finalizeBulkIngest(shortcode)).exit
      } yield assertTrue(exit == Exit.fail(BulkIngestError.ImportFolderDoesNotExist))
    },
  )

  private val getBulkIngestMappingCsvSuite = suite("getBulkIngestMappingCsv")(test("return the mapping csv file") {
    val shortcode = ProjectShortcode.unsafeFrom("0001")
    for {
      // given
      importDir     <- storageService(_.getImportFolder(shortcode)).tap(Files.createDirectories(_))
      mappingCsvFile = importDir.parent.head / s"mapping-$shortcode.csv"
      _             <- Files.createFile(mappingCsvFile)
      _             <- Files.writeLines(mappingCsvFile, List("1,2,3"))
      // when
      mappingCsv <- getBulkIngestMappingCsv(shortcode)
      // then
      mappingCsvFileExists <- Files.exists(mappingCsvFile)
    } yield assertTrue(mappingCsvFileExists && mappingCsv.contains("1,2,3"))
  })

  private val checkSemaphoresReleased = suite("check semaphores released")(test("check semaphores") {
    for {
      shortcode <- ZIO.succeed(ProjectShortcode.unsafeFrom("0001"))
      importDir <- storageService(_.getImportFolder(shortcode)).tap(Files.createDirectories(_))
      _         <- Files.createFile(importDir.parent.head / s"mapping-$shortcode.csv")

      _ <- getBulkIngestMappingCsv(shortcode)
      _ <- bulkIngestService(_.finalizeBulkIngest(shortcode))
      _ <- getBulkIngestMappingCsv(shortcode)
      _ <- storageService(_.getImportFolder(shortcode)).tap(Files.createDirectories(_))
      _ <- bulkIngestService(_.finalizeBulkIngest(shortcode))
    } yield assertCompletes
  })

  private val postBulkIngestEndpointSuite = suite("postBulkIngestEndpoint")(test("test bulk-ingest individual upload") {
    val shortcode = ProjectShortcode.unsafeFrom("0001")
    for {
      // given
      importDir <- storageService(_.getImportFolder(shortcode))
      filepath   = "one/two/out.txt"
      // when
      _ <- ZIO.serviceWithZIO[BulkIngestService](_.uploadSingleFile(shortcode, filepath, ZStream(0)))
      // then
      file <- Files.readAllBytes(importDir / "one" / "two" / "out.txt")
    } yield assertTrue(file == Chunk(0))
  })

  val MockIngestServiceLayer: ULayer[IngestService] = ZLayer.succeed {
    new IngestService {
      override def ingestFile(fileToIngest: Path, project: ProjectShortcode): Task[Asset] =
        ZIO.sleep(Duration.fromMillis(600)).as(TestData.stillImageAsset)
    }
  }

  private val failingSipiSuite = (suite("bulk ingest with a failing Sipi transcode")(
    test("counts the failed file in IngestResult.failed and ingests the others") {
      for {
        _         <- SipiClientMock.setQueryImageDimensions(Dimensions.unsafeFrom(6, 6))
        _         <- SipiClientMock.failTranscoding(_.filename.toString.endsWith(".tif.orig"))
        importDir <- storageService(_.getImportFolder(shortcode).tap(Files.createDirectories(_)))
        _         <- ZIO.foreachDiscard(List("good.jpg", "broken.tif", "other.csv"))(name =>
               Files.writeBytes(importDir / name, Chunk.fromArray(name.getBytes)),
             )
        fiber   <- bulkIngestService(_.startBulkIngest(shortcode))
        result  <- fiber.join
        mapping <- getBulkIngestMappingCsv(shortcode).some
        failed  <- getBulkIngestFailedCsv(shortcode).some.map(_.split("\n").toList)
      } yield assertTrue(
        result == IngestResult(success = 2, failed = 1),
        mapping.contains("good.jpg"),
        mapping.contains("other.csv"),
        !mapping.contains("broken.tif"),
        failed.size == 2,
        failed.headOption.contains("original,error_code,message,correlation_id"),
        failed
          .lift(1)
          .exists(
            _.startsWith("broken.tif,internal,An internal error occurred. Report the correlation_id to DaSCH support.,"),
          ),
      )
    },
    test("list only the failures of the last run in the failure file") {
      for {
        _         <- SipiClientMock.setQueryImageDimensions(Dimensions.unsafeFrom(6, 6))
        importDir <- storageService(_.getImportFolder(shortcode))
        _         <- Files.deleteRecursive(importDir).whenZIO(Files.exists(importDir))
        _         <- Files.createDirectories(importDir)
        failedCsv  = importDir.parent.head / s"failed-$shortcode.csv"
        _         <- Files.writeLines(failedCsv, List("original,error_code,message,correlation_id", "old.tif,x,y,z"))
        _         <- Files.writeBytes(importDir / "good.jpg", Chunk.fromArray("good".getBytes))
        fiber     <- bulkIngestService(_.startBulkIngest(shortcode))
        _         <- fiber.join
        failed    <- getBulkIngestFailedCsv(shortcode)
      } yield assertTrue(failed.contains("original,error_code,message,correlation_id"))
    },
  ) @@ TestAspect.sequential).provide(
    AssetInfoServiceLive.layer,
    BulkIngestService.layer,
    CommandExecutorMock.layer,
    FileChecksumServiceLive.layer,
    IngestService.layer,
    MimeTypeGuesser.layer,
    MovingImageService.layer,
    OtherFilesService.layer,
    ProjectService.layer,
    SipiClientMock.layer,
    SpecConfigurations.ingestConfigLayer,
    SpecConfigurations.ingestExecutorLayer,
    SpecConfigurations.sipiConfigLayer,
    SpecConfigurations.storageConfigLayer,
    StillImageService.layer,
    StorageServiceLive.layer,
  )

  private val rejectingIngestServiceLayer: ULayer[IngestService] = ZLayer.succeed {
    new IngestService {
      override def ingestFile(fileToIngest: Path, project: ProjectShortcode): Task[Asset] =
        ZIO.fail(IngestRejected("unsupported_format", s"File ${fileToIngest.filename} is not a supported file."))
    }
  }

  private val failedFileLogSuite = suite("bulk ingest with a rejected file")(
    test("log each rejected file once as a warning with its name, its own correlation_id and its error_code") {
      for {
        importDir <- storageService(_.getImportFolder(shortcode).tap(Files.createDirectories(_)))
        _         <- ZIO.foreachDiscard(List("first.tif", "second.tif"))(name =>
               Files.writeBytes(importDir / name, Chunk.fromArray(name.getBytes)),
             )
        fiber   <- bulkIngestService(_.startBulkIngest(shortcode))
        result  <- fiber.join
        logs    <- ZTestLogger.logOutput.map(_.filter(_.logLevel == LogLevel.Warning))
        first    = logs.filter(_.message().contains("first.tif"))
        second   = logs.filter(_.message().contains("second.tif"))
        ids      = (first ++ second).flatMap(_.annotations.get(CorrelationId.annotationKey))
        rows    <- getBulkIngestFailedCsv(shortcode).some.map(_.split("\n").toList.tail)
        firstRow = rows.find(_.startsWith("first.tif,"))
      } yield assertTrue(
        result == IngestResult(success = 0, failed = 2),
        first.size == 1,
        second.size == 1,
        (first ++ second).forall(_.annotations.get("error_code").contains("unsupported_format")),
        ids.size == 2,
        ids.distinct.size == 2,
        rows.size == 2,
        firstRow.contains(
          s"first.tif,unsupported_format,File first.tif is not a supported file.,${first.headOption.flatMap(_.annotations.get(CorrelationId.annotationKey)).getOrElse("")}",
        ),
        rows.map(_.split(",").last).toSet == ids.toSet,
      )
    },
  ).provide(
    AssetInfoServiceLive.layer,
    BulkIngestService.layer,
    FileChecksumServiceLive.layer,
    MimeTypeGuesser.layer,
    ProjectService.layer,
    rejectingIngestServiceLayer,
    SpecConfigurations.ingestConfigLayer,
    SpecConfigurations.ingestExecutorLayer,
    SpecConfigurations.storageConfigLayer,
    StorageServiceLive.layer,
  )

  private val sipiErrorLogSuite = suite("bulk ingest with a sipi error report")(
    test("log a file whose content sipi rejects once as a warning with sipi's error_code") {
      val report = """{"status":"error","phase":"read","error_code":"decode_failed","error_message":"x"}"""
      for {
        _         <- CommandExecutorMock.setOutput(ProcessOutput(report, "", 1))
        importDir <- storageService(_.getImportFolder(shortcode).tap(Files.createDirectories(_)))
        _         <- Files.writeBytes(importDir / "broken.tif", Chunk.fromArray("broken".getBytes))
        fiber     <- bulkIngestService(_.startBulkIngest(shortcode))
        result    <- fiber.join
        logs      <- ZTestLogger.logOutput.map(_.filter(_.logLevel == LogLevel.Warning))
        failed     = logs.filter(_.message().contains("broken.tif"))
        rows      <- getBulkIngestFailedCsv(shortcode).some.map(_.split("\n").toList.tail)
      } yield assertTrue(
        rows.size == 1,
        rows.headOption.exists(_.startsWith("broken.tif,decode_failed,")),
        !rows.exists(_.contains(importDir.toString)),
        result == IngestResult(success = 0, failed = 1),
        failed.size == 1,
        failed.forall(_.annotations.get("error_code").contains("decode_failed")),
      )
    },
  ).provide(
    AssetInfoServiceLive.layer,
    BulkIngestService.layer,
    CommandExecutorMock.layer,
    FileChecksumServiceLive.layer,
    IngestService.layer,
    MimeTypeGuesser.layer,
    MovingImageService.layer,
    OtherFilesService.layer,
    ProjectService.layer,
    SipiClientLive.layer,
    SpecConfigurations.ingestConfigLayer,
    SpecConfigurations.ingestExecutorLayer,
    SpecConfigurations.sipiConfigLayer,
    SpecConfigurations.storageConfigLayer,
    StillImageService.layer,
    StorageServiceLive.layer,
  )

  private val deleteProjectFolder =
    storageService(_.getProjectFolder(shortcode)).tap(p => Files.deleteRecursive(p).whenZIO(Files.exists(p)))

  val spec = ((suite("BulkIngestServiceLive")(
    startBulkIngestSuite,
    finalizeBulkIngestSuite,
    getBulkIngestMappingCsvSuite,
    checkSemaphoresReleased,
    postBulkIngestEndpointSuite,
  ) @@ TestAspect.before(deleteProjectFolder)).provide(
    AssetInfoServiceLive.layer,
    MimeTypeGuesser.layer,
    BulkIngestService.layer,
    FileChecksumServiceLive.layer,
    MockIngestServiceLayer,
    ProjectService.layer,
    SpecConfigurations.ingestConfigLayer,
    SpecConfigurations.ingestExecutorLayer,
    SpecConfigurations.storageConfigLayer,
    StorageServiceLive.layer,
  ) + failingSipiSuite + failedFileLogSuite + sipiErrorLogSuite) @@ TestAspect.timeout(10.seconds)
}
