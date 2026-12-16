/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.api

import org.junit.runner.RunWith
import sttp.tapir.server.ziohttp.ZioHttpInterpreter
import sttp.tapir.server.ziohttp.ZioHttpServerOptions
import swiss.dasch.FetchAssetPermissionsMock
import swiss.dasch.api.ProjectsEndpointsResponses.AssetInfoResponse
import swiss.dasch.api.ProjectsEndpointsResponses.ProjectResponse
import swiss.dasch.config.Configuration.Features
import swiss.dasch.config.Configuration.StorageConfig
import swiss.dasch.domain.*
import swiss.dasch.domain.AugmentedPath.Conversions.given_Conversion_AugmentedPath_Path
import swiss.dasch.infrastructure.CommandExecutorLive
import swiss.dasch.test.SpecConfigurations
import swiss.dasch.test.SpecConstants.Projects.emptyProject
import swiss.dasch.test.SpecConstants.Projects.existingProject
import swiss.dasch.test.SpecConstants.Projects.nonExistentProject
import swiss.dasch.test.SpecPaths
import zio.Chunk
import zio.LogLevel
import zio.Promise
import zio.UIO
import zio.ZIO
import zio.ZLayer
import zio.durationInt
import zio.http.*
import zio.http.Header.ContentDisposition
import zio.http.Header.ContentDisposition.Attachment
import zio.http.Header.ContentType
import zio.json.*
import zio.nio.file.Files
import zio.stream.ZStream
import zio.test.Spec
import zio.test.TestAspect
import zio.test.ZIOSpecDefault
import zio.test.ZTestLogger
import zio.test.assertTrue

import scala.language.implicitConversions

import org.knora.bagit.BagIt
import org.knora.bagit.domain.Compression
import org.knora.bagit.domain.PayloadEntry
import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class ProjectsEndpointSpec extends ZIOSpecDefault {
  private def executeRequest(request: Request) = runRoutes(request).logError

  /** [[executeRequest]] without its error log, for specs that assert on what the handler itself logs. */
  private def runRoutes(request: Request) = for {
    app <- ZIO.serviceWith[ProjectsEndpointsHandler](handler =>
             ZioHttpInterpreter(ZioHttpServerOptions.default).toHttp(handler.endpoints),
           )
    response <- app.runZIO(request)
  } yield response

  import zio.Scope
  import zio.test.TestResult

  def testWithScope[E, Err](label: String)(assertion: => ZIO[E & Scope, Err, TestResult]): Spec[E, Err] =
    zio.test.test(label)(ZIO.scoped(assertion))

  private val projectExportSuite = {
    def postExport(shortcode: String | ProjectShortcode) = {
      val request = Request
        .post(URL(Path.root / "projects" / shortcode.toString / "export"), Body.empty)
        .updateHeaders(_.addHeader("Authorization", "Bearer fakeToken"))
      executeRequest(request)
    }
    suite("POST /projects/{shortcode}/export should,")(
      testWithScope("given the project does not exist, return 404") {
        for {
          response <- postExport(nonExistentProject)
          status    = response.status
        } yield {
          assertTrue(status == Status.NotFound)
        }
      },
      testWithScope("given the project shortcode is invalid, return 400") {
        for {
          response <- postExport("invalid-short-code")
          status    = response.status
        } yield {
          assertTrue(status == Status.BadRequest)
        }
      },
      testWithScope("given the project is valid, return 200 with correct headers") {
        for {
          response <- postExport(existingProject)
          status    = response.status
          headers   = response.headers
        } yield {
          assertTrue(
            status == Status.Ok,
            headers
              .get("Content-Disposition")
              .contains(s"attachment; filename=export-${existingProject.toString}.bagit.zip"),
            headers.get("Content-Type").contains("application/zip"),
          )
        }
      },
    )
  }

  private val projectImportSuite = {
    val validContentTypeHeaders = Headers(Header.ContentType(MediaType.application.zip))
    val bodyFromZipFile         = Body.fromFile(SpecPaths.testZip.toFile)
    val nonEmptyChunkBody       = Body.fromFile(SpecPaths.testTextFile.toFile)

    def postImport(
      shortcode: String | ProjectShortcode,
      body: Body,
      headers: Headers,
    ) = {
      val url     = URL(Path.root / "projects" / shortcode.toString / "import")
      val request = Request.post(url, body).updateHeaders(_ => headers.addHeader("Authorization", "Bearer fakeToken"))
      executeRequest(request)
    }

    def validateImportedProjectExists(
      storageConfig: StorageConfig,
      shortcode: String | ProjectShortcode,
    ): UIO[Boolean] = {
      val expectedFiles = List("info", "jp2", "jp2.orig").map("FGiLaT4zzuV-CqwbEDFAFeS." + _)
      val projectPath   = storageConfig.assetPath / shortcode.toString
      ZIO.foreach(expectedFiles)(file => Files.exists(projectPath / file)).map(_.forall(identity))
    }

    suite("POST /projects/{shortcode}/import should")(
      testWithScope("given the shortcode is invalid, return 400")(for {
        body     <- bodyFromZipFile
        response <- postImport("invalid-shortcode", body, validContentTypeHeaders)
        status    = response.status
      } yield {
        assertTrue(status == Status.BadRequest)
      }),
      testWithScope("given the Content-Type header is invalid, return correct error")(
        for {
          body                <- bodyFromZipFile
          responseWrongHeader <- postImport(emptyProject, body, Headers(Header.ContentType(MediaType.application.json)))
          status               = responseWrongHeader.status
        } yield {
          assertTrue(status == Status.UnsupportedMediaType)
        },
      ),
      testWithScope("given the Content-Type header is not-present, return correct error")(
        for {
          body             <- bodyFromZipFile
          responseNoHeader <- postImport(existingProject, body, Headers.empty)
          status            = responseNoHeader.status
        } yield {
          assertTrue(status == Status.BadRequest)
        },
      ),
      testWithScope("given the Body is empty, return 400")(for {
        response <- postImport(emptyProject, Body.empty, validContentTypeHeaders)
        status    = response.status
      } yield {
        assertTrue(status == Status.BadRequest)
      }),
      testWithScope("given the Body is a zip, return 200")(
        for {
          storageConfig <- ZIO.service[StorageConfig]
          // Create a valid BagIt zip from test data
          tmpDir <- ZIO.acquireRelease(
                      ZIO
                        .attemptBlockingIO(java.nio.file.Files.createTempDirectory("bagit-test"))
                        .map(zio.nio.file.Path.fromJava),
                    )(p => ZIO.attemptBlockingIO(org.apache.commons.io.FileUtils.deleteDirectory(p.toFile)).ignore)
          bagitZipPath = tmpDir / "test-import.bagit.zip"
          sourceDir    = SpecPaths.testFolder / "0001" / "fg"
          _           <- BagIt.create(
                 List(PayloadEntry.Directory(prefix = "fg", sourcePath = sourceDir, compression = Compression.Deflate)),
                 bagitZipPath,
               )
          body         <- Body.fromFile(bagitZipPath.toFile)
          response     <- postImport(emptyProject, body, validContentTypeHeaders)
          importExists <- Files.isDirectory(storageConfig.assetPath / emptyProject.toString)
                            && Files.isDirectory(storageConfig.assetPath / emptyProject.toString / "fg")
          status = response.status
        } yield {
          assertTrue(status == Status.Ok, importExists)
        },
      ),
      testWithScope("given the Body is not a zip, will return 400") {
        for {
          storageConfig      <- ZIO.service[StorageConfig]
          body               <- nonEmptyChunkBody
          response           <- postImport(emptyProject, body, validContentTypeHeaders)
          importDoesNotExist <- validateImportedProjectExists(storageConfig, emptyProject).map(!_)
          status              = response.status
        } yield {
          assertTrue(status == Status.BadRequest, importDoesNotExist)
        }
      },
    )
  }

  private val assetOriginalSuite =
    suite("/projects/<shortcode>/asset/<assetId>/original")(
      testWithScope("given the info file does not exist, it should return Not Found") {
        val req = Request
          .get(URL(Path.root / "projects" / "0666" / "assets" / "7l5QJAtPnv5-lLmBPfO7U40" / "original"))
          .addHeader("Authorization", "Bearer fakeToken")
        executeRequest(req).map(response => assertTrue(response.status == Status.NotFound))
      },
      testWithScope("return the original contents") {
        for {
          contents   <- ZIO.succeed("123".toList.map(_.toByte))
          contentType = Some(""""originalMimeType": "text/plain"""")
          ref        <- AssetInfoFileTestHelper.createInfoFile("txt", "txt", contentType, Some(contents)).map(_.assetRef)
          req         = Request
                  .get(URL(Path.root / "projects" / ref.belongsToProject.value / "assets" / ref.id.value / "original"))
                  .addHeader("Authorization", "Bearer fakeToken")
          response <- executeRequest(req)
          body     <- response.body.asString
        } yield assertTrue(
          response.status == Status.Ok,
          body == "123",
          response.header(ContentDisposition).get == Attachment(None),
          response.header(ContentType).get.mediaType.fullType == "text/plain",
        )
      },
    )

  private val assetOriginalSuiteDenied =
    suite("/projects/<shortcode>/asset/<assetId>/original")(
      // A streamed derivative is the case most likely to be misread as downloadable: the asset plays, but the
      // Original stays withheld. The two channels never merge, and this gate reads only `original`.
      testWithScope("refuse the original when dsp-api withholds it") {
        for {
          contents   <- ZIO.succeed("123".toList.map(_.toByte))
          contentType = Some(""""originalMimeType": "text/plain"""")
          ref        <- AssetInfoFileTestHelper.createInfoFile("txt", "txt", contentType, Some(contents)).map(_.assetRef)
          req         =
            Request.get(
              URL(Path.root / "projects" / ref.belongsToProject.value / "assets" / ref.id.value / "original"),
            )
          response <- executeRequest(req)
          body     <- response.body.asString
        } yield assertTrue(
          response.status == Status.Forbidden,
          body == """{"reason":"permission denied"}""",
        )
      },
    )

  private val assetInfoSuite =
    suite("/projects/<shortcode>/asset/<assetId>")(
      testWithScope("given the project folder does not exist should return Not Found") {
        val req = Request
          .get(URL(Path.root / "projects" / "0666" / "assets" / "7l5QJAtPnv5-lLmBPfO7U40"))
          .addHeader("Authorization", "Bearer fakeToken")
        executeRequest(req).map(response => assertTrue(response.status == Status.NotFound))
      },
      testWithScope("given the project folder exists but the asset info file does not exist should return Not Found") {
        val req = Request
          .get(URL(Path.root / "projects" / "0666" / "assets" / "7l5QJAtPnv5-lLmBPfO7U40"))
          .addHeader("Authorization", "Bearer fakeToken")
        StorageService
          .getProjectFolder(ProjectShortcode.unsafeFrom("0666"))
          .tap(StorageService.createDirectories(_)) *>
          executeRequest(req).map(response => assertTrue(response.status == Status.NotFound))
      },
      testWithScope("given a basic asset info file exists it should return the info") {
        for {
          ref <- AssetInfoFileTestHelper.createInfoFile("txt", "txt").map(_.assetRef)
          req  = Request
                  .get(URL(Path.root / "projects" / ref.belongsToProject.value / "assets" / ref.id.value))
                  .addHeader("Authorization", "Bearer fakeToken")
          // when
          response <- executeRequest(req)
          // then
          body <- response.body.asString
          info  = body.fromJson[AssetInfoResponse].getOrElse(throw new Exception("Invalid response"))
        } yield assertTrue(
          response.status == Status.Ok,
          info == AssetInfoResponse(
            internalFilename = s"${ref.id}.txt",
            originalInternalFilename = s"${ref.id}.txt.orig",
            originalFilename = "test.txt",
            checksumOriginal = AssetInfoFileTestHelper.testChecksumOriginal.value,
            checksumDerivative = AssetInfoFileTestHelper.testChecksumDerivative.value,
          ),
        )
      },
      testWithScope("given a still image asset info file exists it should return the info") {
        for {
          ref <- AssetInfoFileTestHelper
                   .createInfoFile(
                     originalFileExt = "png",
                     derivativeFileExt = "jpx",
                     customJsonProps = Some("""
                                              |"width": 640,
                                              |"height": 480,
                                              |"internalMimeType": "image/jpx",
                                              |"originalMimeType": "image/png"
                                              |""".stripMargin),
                   )
                   .map(_.assetRef)
          req = Request
                  .get(URL(Path.root / "projects" / ref.belongsToProject.value / "assets" / ref.id.value))
                  .addHeader("Authorization", "Bearer fakeToken")
          // when
          response <- executeRequest(req)
          // then
          body <- response.body.asString
          info  = body.fromJson[AssetInfoResponse].getOrElse(throw new Exception("Invalid response"))
        } yield assertTrue(
          response.status == Status.Ok,
          info == AssetInfoResponse(
            internalFilename = s"${ref.id}.jpx",
            originalInternalFilename = s"${ref.id}.png.orig",
            originalFilename = "test.png",
            checksumOriginal = AssetInfoFileTestHelper.testChecksumOriginal.value,
            checksumDerivative = AssetInfoFileTestHelper.testChecksumDerivative.value,
            width = Some(640),
            height = Some(480),
            internalMimeType = Some("image/jpx"),
            originalMimeType = Some("image/png"),
          ),
        )
      },
      testWithScope("given a moving image asset info file exists it should return the info") {
        for {
          ref <- AssetInfoFileTestHelper
                   .createInfoFile(
                     originalFileExt = "mp4",
                     derivativeFileExt = "mp4",
                     customJsonProps = Some("""
                                              |"width": 640,
                                              |"height": 480,
                                              |"fps": 60,
                                              |"duration": 3.14,
                                              |"internalMimeType": "video/mp4",
                                              |"originalMimeType": "video/mp4"
                                              |""".stripMargin),
                   )
                   .map(_.assetRef)
          req = Request
                  .get(URL(Path.root / "projects" / ref.belongsToProject.value / "assets" / ref.id.value))
                  .addHeader("Authorization", "Bearer fakeToken")
          // when
          response <- executeRequest(req)
          // then
          body <- response.body.asString
          info  = body.fromJson[AssetInfoResponse].getOrElse(throw new Exception("Invalid response"))
        } yield assertTrue(
          response.status == Status.Ok,
          info == AssetInfoResponse(
            internalFilename = s"${ref.id}.mp4",
            originalInternalFilename = s"${ref.id}.mp4.orig",
            originalFilename = "test.mp4",
            checksumOriginal = AssetInfoFileTestHelper.testChecksumOriginal.value,
            checksumDerivative = AssetInfoFileTestHelper.testChecksumDerivative.value,
            width = Some(640),
            height = Some(480),
            duration = Some(3.14),
            fps = Some(60),
            internalMimeType = Some("video/mp4"),
            originalMimeType = Some("video/mp4"),
          ),
        )
      },
    )

  private val assetIngestSuite =
    suite("/projects/<shortcode>/asset/ingest/<filename>.mp3")(
      testWithScope("should ingest successfully") {
        val req = Request
          .post(URL(Path.root / "projects" / "0666" / "assets" / "ingest" / "sample.mp3"), Body.fromString("tegxd"))
          .addHeader("Authorization", "Bearer fakeToken")
        executeRequest(req).map(response => assertTrue(response.status == Status.Ok))
      },
      testWithScope("should handle ingest denormalized filenames") {
        // A client may send a percent-encoded, Unicode-denormalized (NFD) filename in the path; macOS
        // clients in particular emit NFD. Here "a%CC%84.mp3" is "a" + COMBINING MACRON (U+0304). Building
        // the request via URL.decode runs the same path decoder the Netty server uses (Path.decodeRaw),
        // so this exercises the server-side percent-decode; AssetFilename.from must then normalize the
        // decoded NFD to NFC, so the stored original filename is the precomposed "ā.mp3" (U+0101).
        val url = URL.decode("/projects/0666/assets/ingest/a%CC%84.mp3").getOrElse(throw new Exception("Invalid URL"))
        val req = Request
          .post(url, Body.fromString("tegxd"))
          .addHeader("Authorization", "Bearer fakeToken")

        for {
          response <- executeRequest(req)
          body     <- response.body.asString
          info      = body.fromJson[AssetInfoResponse].getOrElse(throw new Exception("Invalid response"))
        } yield assertTrue(
          response.status == Status.Ok,
          info.originalFilename == "\u0101.mp3", // NFC "\u0101" = LATIN SMALL LETTER A WITH MACRON ("a" + U+0304)
        )
      },
      testWithScope("should answer 400 naming the unsupported extension and the supported ones") {
        val req = Request
          .post(
            URL(Path.root / "projects" / "0666" / "assets" / "ingest" / "m-ds-kirche-18_1.gif"),
            Body.fromString("x"),
          )
          .addHeader("Authorization", "Bearer fakeToken")
        for {
          response <- executeRequest(req)
          body     <- response.body.asString
          problem   = body.fromJson[ApiProblem.BadRequest]
        } yield assertTrue(
          response.status == Status.BadRequest,
          problem.exists(_.errors.map(_.argument) == List("filename")),
          problem.exists(_.errors.exists(e => e.reason.contains("'.gif'") && e.reason.contains("tif"))),
        )
      },
      testWithScope("should answer 400 with the path reason for a filename with an encoded slash") {
        val url = URL.decode("/projects/0666/assets/ingest/a%2Fb.tif").getOrElse(throw new Exception("Invalid URL"))
        val req = Request.post(url, Body.fromString("x")).addHeader("Authorization", "Bearer fakeToken")
        for {
          response <- executeRequest(req)
          body     <- response.body.asString
        } yield assertTrue(
          response.status == Status.BadRequest,
          body.contains("Filename must not contain any path information"),
        )
      },
      testWithScope("should refuse ingesting without content") {
        val req = Request
          .post(URL(Path.root / "projects" / "0666" / "assets" / "ingest" / "sample.mp3"), Body.empty)
          .addHeader("Authorization", "Bearer fakeToken")
        executeRequest(req).map(response => assertTrue(response.status.isClientError))
      },
      testWithScope("should answer nothing, log no error and keep no upload when its handler is interrupted") {
        val filename = "interrupted.mp3"
        for {
          receiving <- Promise.make[Nothing, Unit]
          // One full ChunkSize, so the handler writes it to the upload file before it waits for more.
          stream = ZStream.fromChunk(Chunk.fill(64 * 1024)(1.toByte)) ++
                     ZStream.fromZIO(receiving.succeed(()) *> ZIO.never).drain
          request = Request
                      .post(
                        URL(Path.root / "projects" / "0666" / "assets" / "ingest" / filename),
                        Body.fromStreamChunked(stream),
                      )
                      .addHeader("Authorization", "Bearer fakeToken")
          tempFolder <- ZIO.serviceWithZIO[StorageService](_.getTempFolder())
          handler    <- runRoutes(request).fork
          _          <- receiving.await
          // Retried: other specs delete their temp folders while the walk runs.
          upload <- Files.walk(tempFolder).filter(_.filename.toString == filename).runHead.retryN(5).someOrFailException
          size   <- Files.size(upload)
          exit   <- handler.interrupt
          errors <- ZTestLogger.logOutput.map(_.filter(_.logLevel == LogLevel.Error))
          // `<uuid>/<shortcode>-ingest/<filename>`: the request's own folder
          requestFolderLeft <- ZIO.foreach(upload.parent.flatMap(_.parent))(Files.exists(_))
        } yield assertTrue(size > 0, exit.isInterrupted, errors.isEmpty, requestFolderLeft.contains(false))
      } @@ TestAspect.timeout(30.seconds),
      testWithScope("should not answer 2xx nor log a defect when its handler interrupts itself") {
        val stream  = ZStream.fromChunk(Chunk.fromArray("tegxd".getBytes)) ++ ZStream.fromZIO(ZIO.interrupt).drain
        val request = Request
          .post(URL(Path.root / "projects" / "0666" / "assets" / "ingest" / "self.mp3"), Body.fromStreamChunked(stream))
          .addHeader("Authorization", "Bearer fakeToken")
        for {
          response <- runRoutes(request)
          body     <- response.body.asString
          errors   <- ZTestLogger.logOutput.map(_.filter(_.logLevel == LogLevel.Error))
        } yield assertTrue(
          !response.status.isSuccess,
          body.fromJson[ApiProblem.InternalServerError].isLeft,
          errors.isEmpty,
        )
      },
      testWithScope("should consult AuthService") {
        executeRequest(
          Request
            .post(URL(Path.root / "projects" / "0666" / "assets" / "ingest" / "sample.mp3"), Body.empty)
            .addHeader("Authorization", "Bearer intentionallyInvalid"),
        ).map { response =>
          assertTrue(response.status == Status.Unauthorized)
        }
      },
    )

  private val assetIngestFailureSuite = {
    def postAsset(filename: String, body: Body) =
      executeRequest(
        Request
          .post(URL(Path.root / "projects" / "0666" / "assets" / "ingest" / filename), body)
          .addHeader("Authorization", "Bearer fakeToken"),
      )

    suite("/projects/<shortcode>/asset/ingest/<filename> when ingest fails")(
      testWithScope("answer 500 with a correlation_id and error_code, without the exception message") {
        for {
          response <- postAsset("sample.mp3", Body.fromString("tegxd"))
          body     <- response.body.asString
          problem   = body.fromJson[ApiProblem.InternalServerError]
        } yield assertTrue(
          response.status == Status.InternalServerError,
          problem.exists(_.correlationId.matches("[0-9a-f]{32}")),
          problem.exists(_.errorCode == "internal"),
          !body.contains("/tmp/"),
          !body.contains("Command failed"),
        )
      },
      testWithScope("answer 422 with sipi's error_code when sipi cannot read the upload") {
        for {
          response <- postAsset("unreadable.jpg", Body.fromString("tegxd"))
          body     <- response.body.asString
          problem   = body.fromJson[ApiProblem.UnprocessableContent]
        } yield assertTrue(
          response.status == Status.UnprocessableEntity,
          problem.exists(_.correlationId == "0af7651916cd43dd8448eb211c80319c"),
          problem.exists(_.errorCode == "decode_failed"),
          problem.exists(_.message == "unreadable.jpg: not a JPEG"),
          !body.contains("/data/"),
        )
      },
      testWithScope("answer 500 with sipi_killed when sipi is killed") {
        for {
          response <- postAsset("killed.jpg", Body.fromString("tegxd"))
          body     <- response.body.asString
          problem   = body.fromJson[ApiProblem.InternalServerError]
        } yield assertTrue(
          response.status == Status.InternalServerError,
          problem.exists(_.errorCode == "sipi_killed"),
          !body.contains("/data/"),
        )
      },
      testWithScope("answer a JSON 500 and log the cause when the uploaded file is gone before its size is read") {
        val filename = "gone-before-size.mp3"
        for {
          tempFolder  <- ZIO.serviceWithZIO[StorageService](_.getTempFolder())
          deleteUpload = Files
                           .walk(tempFolder)
                           .filter(_.filename.toString == filename)
                           .runForeach(Files.delete(_))
                           .orDie
          stream = zio.stream.ZStream.fromChunk(Chunk.fromArray("tegxd".getBytes)) ++
                     zio.stream.ZStream.fromZIO(deleteUpload).drain
          response <- postAsset(filename, Body.fromStreamChunked(stream))
          body     <- response.body.asString
          logs     <- zio.test.ZTestLogger.logOutput
        } yield assertTrue(
          response.status == Status.InternalServerError,
          body.fromJson[ApiProblem.InternalServerError].isRight,
          logs.exists(_.cause.prettyPrint.contains("NoSuchFileException")),
        )
      },
    )
  }

  private val failingIngestService: ZLayer[Any, Nothing, IngestService] = ZLayer.succeed(
    new IngestService {
      def ingestFile(fileToIngest: zio.nio.file.Path, project: ProjectShortcode): zio.Task[Asset] =
        fileToIngest.filename.toString match {
          case name @ ("unreadable.jpg" | "killed.jpg") =>
            val code = if (name == "killed.jpg") SipiCliError.killed else "decode_failed"
            val path = "/data/0666/ab/1234.jpg.orig"
            ZIO.fail(
              SipiCliError(
                phase = if (name == "killed.jpg") SipiReport.Phase.Internal else SipiReport.Phase.Read,
                errorCode = code,
                correlationId = "0af7651916cd43dd8448eb211c80319c",
                target = SipiTarget.Upload,
                message = s"$path: not a JPEG",
                reportedPaths = List(path),
                imageMeta = None,
                exitCode = if (name == "killed.jpg") 137 else 1,
                uploadFilename = Some(name),
              ),
            )
          case _ =>
            ZIO.fail(new java.io.IOException("Command failed: '/sbin/sipi convert /tmp/x/y.orig' ProcessOutput(...)"))
        }
    },
  )

  private val projectsSuite = suite("/admin/projects/{shortcode}")(
    testWithScope("DELETE ./erase should delete the project folder") {
      val shortcode = ProjectShortcode.unsafeFrom("1111")
      for {
        prjFolder <- StorageService.getProjectFolder(shortcode)
        // given a project folder with a file exists
        assetFolder = prjFolder / "as" / "df"
        _          <- Files.createDirectories(assetFolder)
        _          <- Files.createFile(assetFolder / "asdf-test.txt")
        // when deleting the project via the api
        res <- executeRequest(
                 Request
                   .delete(URL(Path.root / "projects" / s"${shortcode.value}" / "erase"))
                   .addHeader("Authorization", "Bearer fakeToken"),
               )
        prjFolderWasDeleted <- Files.exists(prjFolder).negate
      } yield assertTrue(res.status == Status.Ok, prjFolderWasDeleted)
    },
  )

  val projectShouldListTest =
    testWithScope("GET /projects should list non-empty project in test folders") {
      val req = Request.get(URL(Path.root / "projects")).addHeader("Authorization", "Bearer fakeToken")
      for {
        response <- executeRequest(req)
        body     <- response.body.asString
        status    = response.status
      } yield {
        assertTrue(
          status == Status.Ok,
          body == Chunk(ProjectResponse("0001")).toJson,
        )
      }
    }

  val spec = suite("ProjectsEndpoint")(
    projectExportSuite,
    projectImportSuite,
    assetInfoSuite,
    assetIngestSuite,
    assetOriginalSuite,
    projectsSuite,
    projectShouldListTest,
  ).provide(
    AssetInfoServiceLive.layer,
    AuthServiceLive.layer,
    LoggedOutTokenCheck.none,
    AuthorizationHandlerLive.layer,
    BaseEndpoints.layer,
    BulkIngestService.layer,
    CommandExecutorLive.layer,
    CsvService.layer,
    FetchAssetPermissionsMock.layer(true),
    FileChecksumServiceLive.layer,
    ImportServiceLive.layer,
    IngestService.layer,
    MimeTypeGuesser.layer,
    MovingImageService.layer,
    OtherFilesService.layer,
    ProjectService.layer,
    ProjectsEndpoints.layer,
    ProjectsEndpointsHandler.layer,
    ReportService.layer,
    SipiClientMock.layer,
    SpecConfigurations.ingestConfigLayer,
    SpecConfigurations.ingestExecutorLayer,
    SpecConfigurations.jwtConfigDisableAuthLayer,
    SpecConfigurations.sipiConfigLayer,
    SpecConfigurations.storageConfigLayer,
    StillImageService.layer,
    StorageServiceLive.layer,
    ZLayer.succeed(Features(allowEraseProjects = true)),
  ) + suite("ProjectsEndpoint with the original withheld")(
    // NOTE: only difference in the provide()s is the denying FetchAssetPermissionsMock.
    assetOriginalSuiteDenied,
  ).provide(
    AssetInfoServiceLive.layer,
    AuthServiceLive.layer,
    LoggedOutTokenCheck.none,
    AuthorizationHandlerLive.layer,
    BaseEndpoints.layer,
    BulkIngestService.layer,
    CommandExecutorLive.layer,
    CsvService.layer,
    FileChecksumServiceLive.layer,
    ImportServiceLive.layer,
    IngestService.layer,
    MimeTypeGuesser.layer,
    MovingImageService.layer,
    OtherFilesService.layer,
    ProjectService.layer,
    ProjectsEndpoints.layer,
    ProjectsEndpointsHandler.layer,
    ReportService.layer,
    SipiClientMock.layer,
    SpecConfigurations.ingestConfigLayer,
    SpecConfigurations.ingestExecutorLayer,
    SpecConfigurations.jwtConfigDisableAuthLayer,
    SpecConfigurations.sipiConfigLayer,
    SpecConfigurations.storageConfigLayer,
    StillImageService.layer,
    StorageServiceLive.layer,
    ZLayer.succeed(Features(allowEraseProjects = true)),
    FetchAssetPermissionsMock.layer(false),
  ) + suite("ProjectsEndpoint with a failing ingest")(
    assetIngestFailureSuite,
  ).provide(
    AssetInfoServiceLive.layer,
    AuthServiceLive.layer,
    LoggedOutTokenCheck.none,
    AuthorizationHandlerLive.layer,
    BaseEndpoints.layer,
    BulkIngestService.layer,
    CsvService.layer,
    FileChecksumServiceLive.layer,
    ImportServiceLive.layer,
    failingIngestService,
    MimeTypeGuesser.layer,
    ProjectService.layer,
    ProjectsEndpoints.layer,
    ProjectsEndpointsHandler.layer,
    ReportService.layer,
    SpecConfigurations.ingestConfigLayer,
    SpecConfigurations.ingestExecutorLayer,
    SpecConfigurations.jwtConfigDisableAuthLayer,
    SpecConfigurations.storageConfigLayer,
    StorageServiceLive.layer,
    ZLayer.succeed(Features(allowEraseProjects = true)),
    FetchAssetPermissionsMock.layer(true),
  )
}
