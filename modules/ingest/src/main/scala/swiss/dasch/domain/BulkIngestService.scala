/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.domain

import swiss.dasch.api.ApiProblem
import swiss.dasch.api.ApiProblem.BadRequest
import swiss.dasch.api.IngestFailure
import swiss.dasch.api.ProjectsEndpointsResponses.UploadResponse
import swiss.dasch.config.Configuration.IngestConfig
import swiss.dasch.domain.BulkIngestError.*
import swiss.dasch.infrastructure.CorrelationId
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path
import zio.stm.TMap
import zio.stm.TSemaphore
import zio.stm.ZSTM
import zio.stream.ZSink
import zio.stream.ZStream

import java.io.IOException
import java.nio.file.StandardOpenOption

case class IngestResult(success: Int = 0, failed: Int = 0) {
  def +(other: IngestResult): IngestResult = IngestResult(success + other.success, failed + other.failed)
}

object IngestResult {
  val success: IngestResult = IngestResult(success = 1)
  val failed: IngestResult  = IngestResult(failed = 1)
}

sealed trait BulkIngestError
object BulkIngestError {
  case class ImportFolderDoesNotExist() extends BulkIngestError
  case class BulkIngestInProgress()     extends BulkIngestError
  case class IoError(msg: String)       extends BulkIngestError
}

final case class BulkIngestService(
  storage: StorageService,
  ingestService: IngestService,
  config: IngestConfig,
  projectService: ProjectService,
  semaphoresPerProject: TMap[ProjectShortcode, TSemaphore],
) {

  private def acquireSemaphore(key: ProjectShortcode): ZSTM[Any, Nothing, TSemaphore] =
    for {
      semaphore <- semaphoresPerProject.getOrElseSTM(key, TSemaphore.make(1))
      _         <- semaphoresPerProject.put(key, semaphore)
      _         <- semaphore.acquire
    } yield semaphore

  private def withSemaphoreDaemon[E, A](key: ProjectShortcode)(
    zio: IO[E, A],
  ): IO[Unit, Fiber.Runtime[E, A]] =
    acquireSemaphore(key).commit
      .timeout(Duration.fromMillis(400))
      .someOrFail(())
      .flatMap(sem => zio.logError.ensuring(sem.release.commit).forkDaemon)
      .orElseFail(())

  private def withSemaphore[E, A](key: ProjectShortcode)(zio: IO[E, A]): IO[Option[E], A] =
    withSemaphoreDaemon(key)(zio).orElseFail(None: Option[Nothing]).flatMap(f => f.join.asSomeError)

  def startBulkIngest(
    shortcode: ProjectShortcode,
  ): IO[ImportFolderDoesNotExist.type | BulkIngestInProgress.type, Fiber.Runtime[IoError, IngestResult]] = for {
    _     <- ensureImportFolderExists(shortcode)
    fiber <- withSemaphoreDaemon(shortcode)(
               doBulkIngest(shortcode).orElseFail(IoError("Unable to access file system")),
             ).orElseFail(BulkIngestInProgress)
  } yield fiber

  private def ensureImportFolderExists(shortcode: ProjectShortcode) =
    storage
      .getImportFolder(shortcode)
      .flatMap(Files.isDirectory(_))
      .filterOrFail(identity)(ImportFolderDoesNotExist)

  private def doBulkIngest(project: ProjectShortcode): IO[IOException, IngestResult] =
    for {
      _           <- ZIO.logInfo(s"Starting bulk ingest for project $project.")
      importDir   <- storage.getImportFolder(project)
      _           <- ZIO.fail(new IOException(s"Import directory '$importDir' does not exist")).unlessZIO(Files.exists(importDir))
      mappingFile <- createMappingFile(project, importDir)
      failedFile  <- createFailedFile(project, importDir)
      lock        <- Semaphore.make(1)
      resultFiles  = ResultFiles(importDir, mappingFile, failedFile, lock)
      _           <- ZIO.logInfo(s"Import dir: $importDir, mapping file: $mappingFile, failed file: $failedFile")
      total       <- StorageService.findInPath(importDir, FileFilters.isNonHiddenRegularFile).runCount
      _           <- ZIO.logInfo(s"Found $total ingest candidates.")
      _           <- projectService.findOrCreateProject(project)
      sum         <-
        StorageService
          .findInPath(importDir, FileFilters.isSupported)
          .mapZIOPar(config.bulkMaxParallel)(file => ingestFileAndRecordResult(project, resultFiles, file))
          .runFold(IngestResult())(_ + _)
      _ <- {
        val countAssets  = sum.success + sum.failed
        val countSuccess = sum.success
        val countFailed  = sum.failed
        val countSkipped = total - countAssets
        ZIO.logInfo(
          s"Finished bulk ingest for project $project. " +
            s"Found $countAssets assets from $total files. " +
            s"Ingested $countSuccess assets successfully, failed $countFailed and skipped $countSkipped files (See logs above for more details).",
        )
      }
    } yield sum

  private def createMappingFile(project: ProjectShortcode, importDir: Path): IO[IOException, Path] = {
    val mappingFile = getMappingCsvFile(importDir, project)
    ZIO
      .unlessZIO(Files.exists(mappingFile))(
        Files.createFile(mappingFile) *> Files.writeLines(mappingFile, List("original,derivative")),
      )
      .as(mappingFile)
  }

  /** Lists the failures of the last bulk ingest only, so a file that a rerun ingests is no longer listed. */
  private def createFailedFile(project: ProjectShortcode, importDir: Path): IO[IOException, Path] = {
    val failedFile = getFailedCsvFile(importDir, project)
    Files.writeLines(failedFile, List("original,error_code,message,correlation_id")).as(failedFile)
  }

  private def getMappingCsvFile(importDir: Path, project: ProjectShortcode) =
    importDir.parent.head / s"mapping-$project.csv"

  private def getFailedCsvFile(importDir: Path, project: ProjectShortcode) =
    importDir.parent.head / s"failed-$project.csv"

  private def ingestFileAndRecordResult(
    project: ProjectShortcode,
    resultFiles: ResultFiles,
    file: Path,
  ): UIO[IngestResult] =
    CorrelationId.withNew {
      ingestService
        .ingestFile(file, project)
        .flatMap(asset => resultFiles.addIngested(file, asset))
        .as(IngestResult.success)
        .catchAllCause { cause =>
          val relative = resultFiles.importDir.relativize(file)
          cause.failureOrCause match {
            case _ if cause.isInterruptedOnly              => ZIO.interrupt
            case Left(e) if IngestFailure.isClientError(e) =>
              ZIO.logAnnotate("error_code", IngestFailure.errorCode(e))(ZIO.logWarning(s"Rejected file $relative")) *>
                recordFailure(resultFiles, file, e)
            case _ =>
              val e = cause.squash
              ZIO.logAnnotate("error_code", IngestFailure.errorCode(e))(
                ZIO.logErrorCause(s"Error ingesting file $relative", cause),
              ) *> recordFailure(resultFiles, file, e)
          }
        }
    }

  private def recordFailure(resultFiles: ResultFiles, file: Path, e: Throwable): UIO[IngestResult] =
    IngestFailure
      .correlationId(e)
      .flatMap(id => resultFiles.addFailed(file, IngestFailure.errorCode(e), IngestFailure.clientMessage(e), id))
      .catchAll(io =>
        ZIO.logErrorCause(s"Unable to record failed file ${resultFiles.importDir.relativize(file)}", Cause.fail(io)),
      )
      .as(IngestResult.failed)

  /** The result files of one bulk ingest; `lock` serialises the appends of files ingested in parallel. */
  private final case class ResultFiles(importDir: Path, mapping: Path, failed: Path, lock: Semaphore) {

    def addIngested(file: Path, asset: Asset): IO[IOException, Unit] =
      ZIO.logInfo(s"Updating mapping file $mapping, $asset") *>
        append(mapping, Seq(importDir.relativize(file).toString, asset.derivative.filename.toString))

    def addFailed(file: Path, errorCode: String, message: String, id: CorrelationId): IO[IOException, Unit] =
      append(failed, Seq(importDir.relativize(file).toString, errorCode, message, id.value))

    private def append(csv: Path, row: Seq[String]): IO[IOException, Unit] =
      lock.withPermit(
        Files.writeLines(
          csv,
          Seq(row.map(CsvUtil.escapeCsvValue).mkString(",")),
          openOptions = Set(StandardOpenOption.APPEND),
        ),
      )
  }

  def finalizeBulkIngest(
    shortcode: ProjectShortcode,
  ): IO[ImportFolderDoesNotExist.type | BulkIngestInProgress.type, Fiber.Runtime[IoError, Unit]] =
    ensureImportFolderExists(shortcode) *>
      withSemaphoreDaemon(shortcode) {
        doFinalize(shortcode).orElseFail(IoError("Unable to access file system"))
      }.orElseFail(BulkIngestInProgress)

  private def doFinalize(shortcode: ProjectShortcode): ZIO[Any, IOException, Unit] =
    for {
      _         <- ZIO.logInfo(s"Finalizing bulk ingest for project $shortcode")
      importDir <- storage.getImportFolder(shortcode)
      mappingCsv = getMappingCsvFile(importDir, shortcode)
      _         <- storage.deleteRecursive(importDir)
      _         <- storage.delete(mappingCsv)
      _         <- Files.deleteIfExists(getFailedCsvFile(importDir, shortcode))
      _         <- ZIO.logInfo(s"Finished finalizing bulk ingest for project $shortcode")
    } yield ()

  def getBulkIngestMappingCsv(shortcode: ProjectShortcode): IO[Option[IOException], Option[String]] =
    readResultCsv(shortcode, getMappingCsvFile)

  def getBulkIngestFailedCsv(shortcode: ProjectShortcode): IO[Option[IOException], Option[String]] =
    readResultCsv(shortcode, getFailedCsvFile)

  private def readResultCsv(
    shortcode: ProjectShortcode,
    csvFile: (Path, ProjectShortcode) => Path,
  ): IO[Option[IOException], Option[String]] =
    withSemaphore(shortcode) {
      for {
        importDir <- storage.getImportFolder(shortcode)
        csv        = csvFile(importDir, shortcode)
        content   <- ZIO.whenZIO(Files.exists(csv))(Files.readAllLines(csv).map(_.mkString("\n")))
      } yield content
    }

  private val ChunkSize = 64 * 1024 // larger chunk size; better for larger files
  def uploadSingleFile(
    shortcode: ProjectShortcode,
    filename: String,
    stream: ZStream[Any, Throwable, Byte],
  ): IO[Option[ApiProblem], UploadResponse] = withSemaphore(shortcode) {
    for {
      path <-
        ZIO
          .fromEither(PathOps.fromString(filename))
          .map(_.normalize)
          .filterOrFail(!_.toString.startsWith(".."))("Cannot traverse out of the upload directory")
          .filterOrFail(_.elements.nonEmpty)("Is empty")
          .tap(p => ZIO.fromEither(AssetFilename.fromPath(p)))
          .mapError(msg => BadRequest.invalidPathVariable("filename", filename, msg))
      file <- storage.getImportFolder(shortcode).map(_ / path)
      _    <- ZIO.foreachDiscard(file.parent)(Files.createDirectories(_)).orDie
      _    <- stream.rechunk(ChunkSize).run(ZSink.fromFile(file.toFile)).orDie
    } yield UploadResponse()
  }
}

object BulkIngestService {
  val layer = ZLayer.fromZIO(TMap.empty[ProjectShortcode, TSemaphore].commit) >>> ZLayer.derive[BulkIngestService]
}
