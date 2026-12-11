/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.domain

import org.junit.runner.RunWith
import swiss.dasch.api.ApiProblem.UnprocessableContent
import swiss.dasch.api.IngestFailure
import swiss.dasch.api.SipiClientMock
import swiss.dasch.api.SipiClientMockMethodInvocation.TranscodeImageFile
import swiss.dasch.config.Configuration.SipiConfig
import swiss.dasch.config.Configuration.StorageConfig
import swiss.dasch.infrastructure.CommandExecutorLive
import swiss.dasch.infrastructure.CommandExecutorMock
import swiss.dasch.infrastructure.IngestExecutor
import swiss.dasch.infrastructure.ProcessOutput
import swiss.dasch.test.ImageFixtures
import swiss.dasch.test.SpecConfigurations
import swiss.dasch.test.SpecConstants.Projects.existingProject
import swiss.dasch.test.SpecConstants.Projects.nonExistentProject
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path
import zio.stream.ZStream
import zio.test.Spec
import zio.test.TestAspect
import zio.test.TestClock
import zio.test.ZIOSpecDefault
import zio.test.assertTrue

import java.io.IOException
import java.time.Instant

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class IngestServiceSpec extends ZIOSpecDefault {

  private def writeFile(dir: Path, name: String): IO[IOException, Path] =
    Files.writeBytes(dir / name, Chunk.fromArray(name.getBytes)).as(dir / name)

  private def writeBytes(dir: Path, name: String, bytes: Array[Byte]): IO[IOException, Path] =
    Files.writeBytes(dir / name, Chunk.fromArray(bytes)).as(dir / name)

  private def ingestImage(name: String, bytes: Array[Byte]) =
    ZIO.scoped {
      for {
        _       <- SipiClientMock.setQueryImageDimensions(Dimensions.unsafeFrom(6, 6))
        tempDir <- StorageService.createTempDirectoryScoped("test", None)
        file    <- writeBytes(tempDir, name, bytes)
        exit    <- IngestService.ingestFile(file, existingProject).exit
        calls   <- SipiClientMock.getInvocations()
      } yield (exit, calls.exists(_.isInstanceOf[TranscodeImageFile]))
    }

  private def withPixelLimit(limit: Option[Long]) = ZLayer.make[IngestService & SipiClientMock & StorageService](
    ZLayer.succeed(SipiConfig(useLocalDev = true, localDevImage = "daschswiss/knora-sipi:latest", limit)),
    AssetInfoServiceLive.layer,
    CommandExecutorLive.layer,
    FileChecksumServiceLive.layer,
    IngestService.layer,
    MimeTypeGuesser.layer,
    MovingImageService.layer,
    OtherFilesService.layer,
    ProjectService.layer,
    SipiClientMock.layer,
    SpecConfigurations.ingestExecutorLayer,
    SpecConfigurations.storageConfigLayer,
    StillImageService.layer,
    StorageServiceLive.layer,
  )

  private val hugeTiff = ImageFixtures.stripTiff(100000, 100000)

  private val pixelLimitSuite = suite("IngestService with max-image-pixels")(
    test("rejects an image whose header declares more pixels than the limit, without running Sipi") {
      ingestImage("huge.tif", hugeTiff).map { case (exit, transcoded) =>
        val rejected = exit.causeOption.flatMap(_.failureOption).collect { case r: IngestRejected => r }
        assertTrue(
          rejected.exists(_.errorCode == "image_too_large"),
          rejected.exists(
            _.message == "huge.tif has 100000 x 100000 = 10000000000 pixels; the limit is 1000000",
          ),
          !transcoded,
        )
      }
    }.provide(withPixelLimit(Some(1_000_000L))),
    test("passes an image within the limit to Sipi") {
      ingestImage("small.tif", ImageFixtures.stripTiff(1000, 1000)).map { case (exit, transcoded) =>
        assertTrue(exit.isSuccess, transcoded)
      }
    }.provide(withPixelLimit(Some(1_000_000L))),
    test("passes the image to Sipi when no limit is set") {
      ingestImage("huge.tif", hugeTiff).map { case (_, transcoded) => assertTrue(transcoded) }
    }.provide(withPixelLimit(None)),
    test("rejects a BigTIFF over the limit, without running Sipi") {
      ingestImage("huge.tif", ImageFixtures.bigTiff(38000, 38000)).map { case (exit, transcoded) =>
        val rejected = exit.causeOption.flatMap(_.failureOption).collect { case r: IngestRejected => r }
        assertTrue(rejected.exists(_.errorCode == "image_too_large"), !transcoded)
      }
    }.provide(withPixelLimit(Some(1_000_000L))),
    test("passes a BigTIFF within the limit to Sipi") {
      ingestImage("small.tif", ImageFixtures.bigTiff(1000, 1000)).map { case (exit, transcoded) =>
        assertTrue(exit.isSuccess, transcoded)
      }
    }.provide(withPixelLimit(Some(1_000_000L))),
    test("rejects an image with an unreadable header when a limit is set, without running Sipi") {
      ingestImage("broken.jpg", "not an image".getBytes).map { case (exit, transcoded) =>
        val rejected = exit.causeOption.flatMap(_.failureOption).collect { case r: IngestRejected => r }
        assertTrue(
          rejected.exists(_.errorCode == "image_header_unreadable"),
          rejected.exists(
            _.message == "The size of broken.jpg cannot be read from its header; the limit is 1000000 pixels",
          ),
          !transcoded,
        )
      }
    }.provide(withPixelLimit(Some(1_000_000L))),
    test("passes an image with an unreadable header to Sipi when no limit is set") {
      ingestImage("broken.jpg", "not an image".getBytes).map { case (_, transcoded) => assertTrue(transcoded) }
    }.provide(withPixelLimit(None)),
  ) @@ TestAspect.timeout(30.seconds)

  private val onePermitSuite = suite("IngestService with an IngestExecutor of one permit")(
    test("a project export and import, and an image ingest with Sipi mocked, complete under one permit") {
      ZIO.scoped {
        for {
          executor <- ZIO.service[IngestExecutor]
          _        <- SipiClientMock.setQueryImageDimensions(Dimensions.unsafeFrom(6, 6))
          tempDir  <- StorageService.createTempDirectoryScoped("test", None)
          image    <- writeFile(tempDir, "image.jpg")
          asset    <- executor.run(IngestService.ingestFile(image, existingProject))
          zip      <- executor.run(ProjectService.zipProject(existingProject)).someOrFailException
          _        <- executor.run(ImportService.importZipStream(nonExistentProject, ZStream.fromFile(zip.toFile).orDie))
          imported <- ProjectService.findProject(nonExistentProject)
        } yield assertTrue(asset.metadata.isInstanceOf[StillImageMetadata], imported.isDefined)
      }
    } @@ TestAspect.timeout(30.seconds),
    test("a failing Sipi transcode fails only its own ingest and leaves a concurrent one unaffected") {
      ZIO.scoped {
        for {
          _       <- SipiClientMock.setQueryImageDimensions(Dimensions.unsafeFrom(6, 6))
          _       <- SipiClientMock.failTranscoding(_.filename.toString.endsWith(".tif.orig"))
          tempDir <- StorageService.createTempDirectoryScoped("test", None)
          broken  <- writeFile(tempDir, "broken.tif")
          good    <- writeFile(tempDir, "good.jpg")
          exits   <- IngestService.ingestFile(broken, existingProject).exit <&>
                     IngestService.ingestFile(good, existingProject).exit
          (brokenExit, goodExit) = exits
          goodInfo              <- ZIO.foreach(goodExit.toEither.toOption)(asset => AssetInfoService.findByAssetRef(asset.ref))
        } yield assertTrue(brokenExit.isFailure, goodInfo.flatten.exists(_.originalFilename.value == "good.jpg"))
      }
    } @@ TestAspect.timeout(30.seconds),
  ).provide(
    AssetInfoServiceLive.layer,
    CommandExecutorLive.layer,
    FileChecksumServiceLive.layer,
    ImportServiceLive.layer,
    IngestService.layer,
    MimeTypeGuesser.layer,
    MovingImageService.layer,
    OtherFilesService.layer,
    ProjectService.layer,
    SipiClientMock.layer,
    SpecConfigurations.sipiConfigLayer,
    SpecConfigurations.storageConfigLayer,
    StillImageService.layer,
    StorageServiceLive.layer,
    ZLayer.scoped(IngestExecutor.make(1)),
  )

  private val sipiReportSuite = suite("IngestService with sipi's JSON error report")(
    test("an unparseable IPTC block answers 422 whose message names the upload and no server path") {
      val report =
        """{"status":"error","phase":"read","error_code":"metadata_parse_failed","correlation_id":"sipi-id",""" +
          """"error_message":"/data/x/1234.jpg.orig: IPTC block does not parse","input_file":"/data/x/1234.jpg.orig",""" +
          """"output_file":"/data/x/1234.jpx","output_format":"jpx","file_size_bytes":4}"""
      ZIO.scoped {
        for {
          _       <- CommandExecutorMock.setOutput(ProcessOutput(report, "", 1))
          tempDir <- StorageService.createTempDirectoryScoped("test", None)
          image   <- writeFile(tempDir, "photo.jpg")
          error   <- IngestService.ingestFile(image, existingProject).flip
          problem <- IngestFailure.toApiProblem(error)
        } yield assertTrue(problem match {
          case UnprocessableContent("sipi-id", "metadata_parse_failed", message) =>
            message == "photo.jpg: IPTC block does not parse"
          case _ => false
        })
      }
    },
  ).provide(
    AssetInfoServiceLive.layer,
    CommandExecutorMock.layer,
    FileChecksumServiceLive.layer,
    IngestService.layer,
    MimeTypeGuesser.layer,
    MovingImageService.layer,
    OtherFilesService.layer,
    ProjectService.layer,
    SipiClientLive.layer,
    SpecConfigurations.ingestExecutorLayer,
    SpecConfigurations.sipiConfigLayer,
    SpecConfigurations.storageConfigLayer,
    StillImageService.layer,
    StorageServiceLive.layer,
  )

  /** Runs before each transcode of [[hookedSipi]], with the `.orig` it was given. */
  final private case class BeforeTranscode(hook: Ref[Path => IO[IOException, Unit]])

  /** Sipi as [[SipiClientMock]], but each transcode first runs the [[BeforeTranscode]] hook. */
  private val hookedSipi: ULayer[SipiClient & BeforeTranscode] =
    SipiClientMock.layer >>> ZLayer.fromZIOEnvironment(
      for {
        mock <- ZIO.service[SipiClientMock]
        _    <- mock.setQueryImageDimensions(Dimensions.unsafeFrom(6, 6))
        hook <- Ref.make[Path => IO[IOException, Unit]](_ => ZIO.unit)
      } yield ZEnvironment[SipiClient, BeforeTranscode](
        new SipiClient {
          def applyTopLeftCorrection(fileIn: Path, fileOut: Path)                            = mock.applyTopLeftCorrection(fileIn, fileOut)
          def queryImageFile(file: Path)                                                     = mock.queryImageFile(file)
          def transcodeImageFile(fileIn: Path, fileOut: Path, outputFormat: SipiImageFormat) =
            hook.get.flatMap(_(fileIn)) *> mock.transcodeImageFile(fileIn, fileOut, outputFormat)
        },
        BeforeTranscode(hook),
      ),
    )

  private def ingestImageWith(beforeTranscode: Path => IO[IOException, Unit]) =
    ZIO.serviceWithZIO[BeforeTranscode](_.hook.set(beforeTranscode)) *>
      ZIO.scoped(for {
        tempDir <- StorageService.createTempDirectoryScoped("test", None)
        file    <- writeFile(tempDir, "image.jpg")
        exit    <- IngestService.ingestFile(file, existingProject).exit
      } yield exit)

  /** The files of the asset whose `.orig` is `orig` that are still in its asset folder. */
  private def assetFiles(orig: Path) = {
    val assetId = orig.filename.toString.takeWhile(_ != '.')
    orig.parent match {
      case Some(dir) =>
        ZIO.ifZIO(Files.isDirectory(dir))(
          Files.list(dir).map(_.filename.toString).filter(_.startsWith(assetId)).runCollect,
          ZIO.succeed(Chunk.empty),
        )
      case None => ZIO.succeed(Chunk.empty)
    }
  }

  private val cleanupSuite = suite("IngestService cleans up the asset folder")(
    test("when the ingest is interrupted after the .orig was written") {
      for {
        transcoding <- Promise.make[Nothing, Path]
        ingest      <- ingestImageWith(orig => transcoding.succeed(orig) *> ZIO.never).fork
        orig        <- transcoding.await
        origWritten <- Files.exists(orig)
        _           <- ingest.interrupt
        left        <- assetFiles(orig)
      } yield assertTrue(origWritten, left.isEmpty)
    },
    test("when the ingest fails and is interrupted at once") {
      for {
        transcoded <- Promise.make[Nothing, Path]
        exit       <- ingestImageWith(orig =>
                  transcoded.succeed(orig) *> ZIO.fiberIdWith(id =>
                    ZIO.failCause(Cause.Then(Cause.fail(new IOException("sipi failed")), Cause.interrupt(id))),
                  ),
                )
        orig <- transcoded.await
        left <- assetFiles(orig)
      } yield assertTrue(exit.isFailure, left.isEmpty)
    },
    test("but not when the ingest succeeds") {
      for {
        transcoded <- Promise.make[Nothing, Path]
        exit       <- ingestImageWith(orig => transcoded.succeed(orig).unit)
        orig       <- transcoded.await
        left       <- assetFiles(orig)
        assetId     = orig.filename.toString.takeWhile(_ != '.')
      } yield assertTrue(
        exit.isSuccess,
        left.toSet == Set(s"$assetId.jpg.orig", s"$assetId.jpx", s"$assetId.info"),
      )
    },
  ).provide(
    AssetInfoServiceLive.layer,
    CommandExecutorLive.layer,
    FileChecksumServiceLive.layer,
    hookedSipi,
    IngestService.layer,
    MimeTypeGuesser.layer,
    MovingImageService.layer,
    OtherFilesService.layer,
    ProjectService.layer,
    SpecConfigurations.ingestExecutorLayer,
    SpecConfigurations.sipiConfigLayer,
    SpecConfigurations.storageConfigLayer,
    StillImageService.layer,
    StorageServiceLive.layer,
  ) @@ TestAspect.sequential @@ TestAspect.timeout(30.seconds)

  val spec: Spec[Any, Any] = pixelLimitSuite + onePermitSuite + sipiReportSuite + cleanupSuite + suite("IngestService")(
    test("two uploads of the same file name to one project in the same second both succeed") {
      val shortcode = ProjectShortcode.unsafeFrom("0001")
      for {
        _             <- TestClock.setTime(Instant.parse("2026-11-27T10:00:00Z"))
        secondWritten <- Promise.make[Nothing, Unit]
        firstClosed   <- Promise.make[Nothing, Unit]
        second        <- ZIO.scoped {
                    for {
                      dir   <- StorageService.createTempDirectoryScoped(s"$shortcode-ingest")
                      file  <- writeFile(dir, "data.csv")
                      _     <- secondWritten.succeed(())
                      _     <- firstClosed.await
                      asset <- IngestService.ingestFile(file, shortcode)
                    } yield asset
                  }.fork
        _     <- secondWritten.await
        first <- ZIO.scoped {
                   for {
                     dir   <- StorageService.createTempDirectoryScoped(s"$shortcode-ingest")
                     file  <- writeFile(dir, "data.csv")
                     asset <- IngestService.ingestFile(file, shortcode)
                   } yield asset
                 }
        _           <- firstClosed.succeed(())
        secondAsset <- second.join
      } yield assertTrue(first.ref != secondAsset.ref)
    } @@ TestAspect.timeout(30.seconds),
    test("should ingest a simple csv file") {
      val shortcode = ProjectShortcode.unsafeFrom("0001")
      ZIO.scoped {
        for {
          // given
          tempDir     <- StorageService.createTempDirectoryScoped("test", None)
          fileToIngest = tempDir / "test.csv"
          _           <- Files.createFile(fileToIngest) *> Files.writeLines(fileToIngest, List("one,two", "1,2"))
          checksum    <- FileChecksumService.createSha256Hash(fileToIngest)
          size        <- SizeInBytes.of(fileToIngest)
          // when
          asset <- IngestService.ingestFile(fileToIngest, shortcode)
          // then
          info              <- AssetInfoService.findByAssetRef(asset.ref).map(_.head)
          assetDir          <- StorageService.getAssetFolder(asset.ref)
          originalFilename   = s"${asset.id}.csv.orig"
          derivativeFilename = s"${asset.id}.csv"
          originalExists    <- Files.exists(assetDir / originalFilename)
          derivativeExists  <- Files.exists(assetDir / derivativeFilename)
        } yield assertTrue(
          asset.belongsToProject == shortcode,
          asset.metadata.originalMimeType.map(_.value).contains("text/csv"),
          asset.metadata.internalMimeType.map(_.value).contains("text/csv"),
          info.originalFilename.toString == fileToIngest.filename.toString,
          info.originalFilename == asset.original.originalFilename,
          info.assetRef == asset.ref,
          info.original.checksum == checksum,
          info.original.size.contains(size),
          info.original.filename.toString == originalFilename,
          info.original.filename == asset.original.internalFilename,
          info.derivative.checksum == checksum,
          info.derivative.size.contains(size),
          info.derivative.filename.toString == derivativeFilename,
          info.derivative.filename == asset.derivative.filename,
          originalExists,
          derivativeExists,
        )
      }
    },
    test("should ingest a svg file") {
      val shortcode = ProjectShortcode.unsafeFrom("0001")
      ZIO.scoped {
        for {
          // given
          tempDir     <- StorageService.createTempDirectoryScoped("test", None)
          fileToIngest = tempDir / "test.svg"
          _           <- Files.createFile(fileToIngest) *>
                 Files.writeLines(fileToIngest, List("""<svg xmlns="http://www.w3.org/2000/svg"/>"""))
          checksum <- FileChecksumService.createSha256Hash(fileToIngest)
          size     <- SizeInBytes.of(fileToIngest)
          // when
          asset <- IngestService.ingestFile(fileToIngest, shortcode)
          // then
          info              <- AssetInfoService.findByAssetRef(asset.ref).map(_.head)
          assetDir          <- StorageService.getAssetFolder(asset.ref)
          originalFilename   = s"${asset.id}.svg.orig"
          derivativeFilename = s"${asset.id}.svg"
          originalExists    <- Files.exists(assetDir / originalFilename)
          derivativeExists  <- Files.exists(assetDir / derivativeFilename)
        } yield assertTrue(
          asset.belongsToProject == shortcode,
          asset.metadata.originalMimeType.map(_.value).contains("image/svg+xml"),
          asset.metadata.internalMimeType.map(_.value).contains("image/svg+xml"),
          info.originalFilename.toString == fileToIngest.filename.toString,
          info.original.checksum == checksum,
          info.original.size.contains(size),
          info.original.filename.toString == originalFilename,
          info.derivative.checksum == checksum,
          info.derivative.size.contains(size),
          info.derivative.filename.toString == derivativeFilename,
          originalExists,
          derivativeExists,
        )
      }
    },
  ).provide(
    AssetInfoServiceLive.layer,
    CommandExecutorLive.layer,
    FileChecksumServiceLive.layer,
    IngestService.layer,
    MimeTypeGuesser.layer,
    MovingImageService.layer,
    OtherFilesService.layer,
    ProjectService.layer,
    SipiClientMock.layer,
    SpecConfigurations.ingestExecutorLayer,
    SpecConfigurations.sipiConfigLayer,
    SpecConfigurations.storageConfigLayer,
    StillImageService.layer,
    StorageServiceLive.layer,
  )
}
