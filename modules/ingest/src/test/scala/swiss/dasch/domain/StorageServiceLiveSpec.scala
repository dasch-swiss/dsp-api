/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.domain

import org.junit.runner.RunWith
import swiss.dasch.config.Configuration.StorageConfig
import swiss.dasch.test.SpecConfigurations
import swiss.dasch.test.SpecConstants.*
import swiss.dasch.test.SpecConstants.Projects.existingProject
import zio.*
import zio.json.DeriveJsonCodec
import zio.json.JsonCodec
import zio.nio.file.Files
import zio.test.*
import zio.test.Assertion.failsWithA

import java.nio.file.NoSuchFileException
import java.text.ParseException
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class StorageServiceLiveSpec extends ZIOSpecDefault {

  final private case class SomeJsonContent(value: String)
  private object SomeJsonContent {
    given codec: JsonCodec[SomeJsonContent] = DeriveJsonCodec.gen[SomeJsonContent]
  }

  val spec = suite("StorageServiceLiveSpec")(
    test("should return the path of the folder where the asset is stored") {
      for {
        assetPath <- ZIO.serviceWith[StorageConfig](_.assetPath)
        ref        = AssetRef("FGiLaT4zzuV-CqwbEDFAFeS".toAssetId, "0001".toProjectShortcode)
        actual    <- StorageService.getAssetFolder(ref)
      } yield assertTrue(
        actual.path == assetPath / "0001" / "fg" / "il",
        actual.shortcode == ref.belongsToProject,
        actual.assetId == ref.id,
      )
    },
    test("should return asset path") {
      for {
        expected <- ZIO.serviceWith[StorageConfig](_.assetPath)
        actual   <- StorageService.getAssetsBaseFolder()
      } yield assertTrue(actual.path == expected)
    },
    test("should return temp path") {
      for {
        expected <- ZIO.serviceWith[StorageConfig](_.tempPath)
        actual   <- StorageService.getTempFolder()
      } yield assertTrue(actual.path == expected)
    },
    test("should return project directory") {
      for {
        expected <- ZIO.serviceWith[StorageConfig](_.assetPath / existingProject.value)
        actual   <- StorageService.getProjectFolder(existingProject)
      } yield assertTrue(actual.path == expected, actual.shortcode == existingProject)
    },
    suite("create temp directory scoped")(
      test("should create a temp directory") {
        ZIO.scoped {
          for {
            now                <- Clock.instant
            _                  <- TestClock.setTime(now)
            testDirName        <- Random.nextUUID.map(_.toString)
            tempDir            <- StorageService.createTempDirectoryScoped(testDirName)
            exists             <- Files.isDirectory(tempDir)
            containsName        = tempDir.filename.toString == testDirName
            parentNameIsCorrect =
              tempDir.parent
                .flatMap(_.parent)
                .exists(
                  _.filename.toString == DateTimeFormatter
                    .ofPattern("yyyyMMdd_HHmmss")
                    .withZone(ZoneId.from(ZoneOffset.UTC))
                    .format(now),
                )
          } yield assertTrue(exists, containsName, parentNameIsCorrect)
        }
      },
      test("Should remove directory and content after scope") {
        for {
          testDirName <- Random.nextUUID.map(_.toString)
          tempDir     <-
            ZIO.scoped(
              StorageService.createTempDirectoryScoped(testDirName).tap(p => Files.createFile(p / "test.txt")),
            )
          isRemoved <- Files.notExists(tempDir)
        } yield assertTrue(isRemoved)
      },
      test("two scopes with the same name at the same instant get separate directories") {
        for {
          _              <- TestClock.setTime(Instant.parse("2026-11-27T10:00:00Z"))
          firstScope     <- Scope.make
          secondScope    <- Scope.make
          first          <- firstScope.extend[StorageService](StorageService.createTempDirectoryScoped("0001-ingest"))
          second         <- secondScope.extend[StorageService](StorageService.createTempDirectoryScoped("0001-ingest"))
          _              <- Files.createFile(first / "image.jpg") *> Files.createFile(second / "image.jpg")
          _              <- firstScope.close(Exit.unit)
          secondFileKept <- Files.exists(second / "image.jpg")
          _              <- secondScope.close(Exit.unit)
          scopeFolders    = List(first, second).flatMap(_.parent)
          leftOver       <- ZIO.filter(scopeFolders)(Files.exists(_))
        } yield assertTrue(first != second, scopeFolders.size == 2, secondFileKept, leftOver.isEmpty)
      },
    ),
    test("deleteLeftoverTempFolders deletes the request folders dated up to the start and keeps everything else") {
      ZIO.scoped {
        for {
          root     <- Files.createTempDirectoryScoped(None, List.empty)
          storage   = StorageServiceLive(StorageConfig((root / "assets").toString, (root / "temp").toString))
          temp      = root / "temp"
          _        <- TestClock.setTime(Instant.parse("2026-12-01T09:59:59Z"))
          leftover <- ZIO.foreach(None :: TempFolderPrefix.values.toList.map(Some(_)))(prefix =>
                        Scope.make.flatMap(_.extend(storage.createTempDirectoryScoped("0001-ingest", prefix))),
                      )
          _      <- ZIO.foreachDiscard(leftover)(dir => Files.createFile(dir / "image.jpg"))
          staging = temp / "import" / "0001"
          _      <- Files.createDirectories(staging / "sub") *> Files.createFile(staging / "sub" / "image.jpg")
          kept    = List(
                   temp / "import" / "mapping-0001.csv",
                   temp / "import" / "failed-0001.csv",
                   temp / "zipped" / "0001.zip",
                   temp / "reports" / "report.json",
                 )
          _     <- ZIO.foreachDiscard(kept)(f => Files.createDirectories(f.parent.get) *> Files.createFile(f))
          _     <- TestClock.setTime(Instant.parse("2026-12-01T10:00:01Z"))
          later <- Scope.make.flatMap(
                     _.extend(storage.createTempDirectoryScoped("0001-ingest", Some(TempFolderPrefix.Upload))),
                   )
          _             <- storage.deleteLeftoverTempFolders(Instant.parse("2026-12-01T10:00:00Z"))
          leftoverDated <- ZIO.foreach(leftover.flatMap(_.parent).flatMap(_.parent))(Files.exists(_))
          stagingKept   <- Files.exists(staging / "sub" / "image.jpg")
          keptFiles     <- ZIO.foreach(kept)(Files.exists(_))
          laterKept     <- Files.isDirectory(later)
        } yield assertTrue(
          leftoverDated.nonEmpty,
          !leftoverDated.contains(true),
          stagingKept,
          keptFiles.forall(identity),
          laterKept,
        )
      }
    },
    test("deleteLeftoverTempFolders does nothing when the temp folder does not exist") {
      ZIO.scoped {
        for {
          root <- Files.createTempDirectoryScoped(None, List.empty)
          _    <- StorageServiceLive(StorageConfig(root.toString, (root / "missing").toString))
                 .deleteLeftoverTempFolders(Instant.parse("2026-12-01T10:00:00Z"))
          logs <- ZTestLogger.logOutput.map(_.filter(_.logLevel == LogLevel.Error))
        } yield assertTrue(logs.isEmpty)
      }
    },
    suite("load and save json files")(
      test("should overwrite (i.e. create new) and load a json file") {
        ZIO.scoped {
          val expected = SomeJsonContent("test")
          for {
            tempDir <- Files.createTempDirectoryScoped(Some("test"), List.empty)
            testFile = tempDir / "create-new-test.json"
            _       <- StorageService.saveJsonFile(testFile, expected)
            actual  <- StorageService.loadJsonFile[SomeJsonContent](testFile)
          } yield assertTrue(actual == expected)
        }
      },
      test("should overwrite existing file and load a json file") {
        ZIO.scoped {
          val expected = SomeJsonContent("test-expected")
          for {
            tempDir <- Files.createTempDirectoryScoped(Some("test"), List.empty)
            testFile = tempDir / "overwrite-test.json"
            _       <- StorageService.saveJsonFile(testFile, SomeJsonContent("test-this-should-be-overwritten"))
            _       <- StorageService.saveJsonFile(testFile, expected)
            actual  <- StorageService.loadJsonFile[SomeJsonContent](testFile)
          } yield assertTrue(actual == expected)
        }
      },
      test("should fail to load a non-existing json file") {
        ZIO.scoped {
          for {
            tempDir <- Files.createTempDirectoryScoped(Some("test"), List.empty)
            testFile = tempDir / "this-does-not-exist.json"
            actual  <- StorageService.loadJsonFile[SomeJsonContent](testFile).exit
          } yield assert(actual)(failsWithA[NoSuchFileException])
        }
      },
      test("should fail to load a file which does not contain json") {
        ZIO.scoped {
          for {
            tempDir <- Files.createTempDirectoryScoped(Some("test"), List.empty)
            testFile = tempDir / "this-does-not-contain.json"
            _       <- Files.createFile(testFile) *> Files.writeLines(testFile, List("not a json file"))
            actual  <- StorageService.loadJsonFile[SomeJsonContent](testFile).exit
          } yield assert(actual)(failsWithA[ParseException])
        }
      },
    ),
  ).provide(StorageServiceLive.layer, SpecConfigurations.storageConfigLayer)
}
