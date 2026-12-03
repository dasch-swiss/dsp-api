/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.domain

import org.apache.commons.io.FileUtils
import swiss.dasch.config.Configuration.StorageConfig
import swiss.dasch.domain.AugmentedPath.AssetFolder
import swiss.dasch.domain.AugmentedPath.AssetsBaseFolder
import swiss.dasch.domain.AugmentedPath.Conversions.given_Conversion_AugmentedPath_Path
import swiss.dasch.domain.AugmentedPath.ProjectFolder
import swiss.dasch.domain.AugmentedPath.TempFolder
import zio.*
import zio.json.DecoderOps
import zio.json.EncoderOps
import zio.json.JsonDecoder
import zio.json.JsonEncoder
import zio.nio.file.Files
import zio.nio.file.Path
import zio.stream.ZStream

import java.io.IOException
import java.nio.file.CopyOption
import java.nio.file.DirectoryNotEmptyException
import java.nio.file.StandardCopyOption.*
import java.nio.file.StandardOpenOption.*
import java.nio.file.attribute.FileAttribute
import java.text.ParseException
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.UUID
import scala.language.implicitConversions

/** A folder under the temp folder that [[StorageService.createTempDirectoryScoped]] may put its folders in. */
enum TempFolderPrefix(val folderName: String) {
  case Upload extends TempFolderPrefix("upload")
  case Import extends TempFolderPrefix("import")
}

trait StorageService {
  def createProjectFolder(projectShortcode: ProjectShortcode): IO[IOException, ProjectFolder]
  def getProjectFolder(projectShortcode: ProjectShortcode): UIO[ProjectFolder]
  def getAssetFolder(asset: AssetRef): UIO[AssetFolder]
  def getAssetsBaseFolder(): UIO[AssetsBaseFolder]
  def getTempFolder(): UIO[TempFolder]
  def getImportFolder(shortcode: ProjectShortcode): UIO[Path] =
    getTempFolder().map(_ / "import" / shortcode.value)
  def fileExists(path: Path): IO[IOException, Boolean]

  /**
   * Creates `<temp>[/<prefix>]/<yyyyMMdd_HHmmss>/<uuid>/<directoryName>` and deletes its `<uuid>` folder when the
   * scope closes. Every call gets its own folder, so concurrent callers may pass the same name.
   */
  def createTempDirectoryScoped(
    directoryName: String,
    prefix: Option[TempFolderPrefix] = None,
  ): ZIO[Scope, IOException, Path]

  /**
   * Deletes the `<yyyyMMdd_HHmmss>` folders of [[createTempDirectoryScoped]] dated at or before `startedAt`, with
   * everything in them, under the temp folder and each [[TempFolderPrefix]], and logs each one. Nothing else in the
   * temp folder is touched: `import/<shortcode>/` is bulk-ingest staging that outlives a process.
   *
   * Only safe before the server takes requests, and while no other process uses the temp folder: a folder of a
   * running request is dated at or before `startedAt` too.
   */
  def deleteLeftoverTempFolders(startedAt: Instant): UIO[Unit]

  def loadJsonFile[A](file: Path)(implicit decoder: JsonDecoder[A]): Task[A]

  /**
   * Saves an A as json in a file.
   * The file is created if it does not exist, otherwise it is overwritten.
   *
   * @param file the path to the file to save
   * @param content the content to save
   * @param encoder the encoder to use to encode the content
   * @tparam A the type of the content, must have a corresponding [[zio.json.JsonEncoder]]
   * @return a task that completes when the file is saved
   */
  def saveJsonFile[A](file: Path, content: A)(implicit encoder: JsonEncoder[A]): Task[Unit]

  def copyFile(source: Path, target: Path, copyOption: CopyOption*): IO[IOException, Unit]

  def createDirectories(path: Path, attrs: FileAttribute[?]*): IO[IOException, Unit]

  /**
   * Deletes a regular file.
   *
   * @param file the path to the file to delete
   *
   * @return A task that completes when the file is deleted.
   *        Fails with an [[java.io.IOException]] if the file is not a regular file or does not exist.
   */
  def delete(file: Path): IO[IOException, Unit]

  /**
   * Deletes a file tree recursively.
   *
   * @param path the root of the file tree to delete
   * @return the number of files deleted
   */
  def deleteRecursive(path: Path): IO[IOException, Long]

  def deleteDirectoryIfEmpty(directory: Path): IO[IOException, Unit]

  def calculateSizeInBytes(path: Path): Task[FileSize]

  def copyDirectory(source: Path, target: Path): IO[IOException, Unit]
}

object StorageService {
  def findInPath(
    path: Path,
    filter: FileFilter,
    maxDepth: Int = Int.MaxValue,
  ): ZStream[Any, IOException, Path] =
    Files.walk(path, maxDepth).filterZIO(filter)
  def maxParallelism(): Int                                                                    = 10
  def getProjectFolder(projectShortcode: ProjectShortcode): RIO[StorageService, ProjectFolder] =
    ZIO.serviceWithZIO[StorageService](_.getProjectFolder(projectShortcode))
  def getAssetFolder(asset: AssetRef): RIO[StorageService, AssetFolder] =
    ZIO.serviceWithZIO[StorageService](_.getAssetFolder(asset))
  def getAssetsBaseFolder(): RIO[StorageService, AssetsBaseFolder] =
    ZIO.serviceWithZIO[StorageService](_.getAssetsBaseFolder())
  def getTempFolder(): RIO[StorageService, TempFolder] =
    ZIO.serviceWithZIO[StorageService](_.getTempFolder())
  def createDirectories(path: AugmentedFolder, attrs: FileAttribute[?]*): ZIO[StorageService, IOException, Unit] =
    ZIO.serviceWithZIO[StorageService](_.createDirectories(path, attrs*))
  def createTempDirectoryScoped(
    directoryName: String,
    prefix: Option[TempFolderPrefix] = None,
  ): ZIO[Scope & StorageService, IOException, Path] =
    ZIO.serviceWithZIO[StorageService](_.createTempDirectoryScoped(directoryName, prefix))
  def loadJsonFile[A](file: Path)(implicit decoder: JsonDecoder[A]): ZIO[StorageService, Throwable, A] =
    ZIO.serviceWithZIO[StorageService](_.loadJsonFile(file)(using decoder))
  def saveJsonFile[A](file: Path, content: A)(implicit encoder: JsonEncoder[A]): ZIO[StorageService, Throwable, Unit] =
    ZIO.serviceWithZIO[StorageService](_.saveJsonFile(file, content)(using encoder))
}

final case class StorageServiceLive(config: StorageConfig) extends StorageService {

  private val tempFolderTimeFormat =
    DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss") `withZone` ZoneId.from(ZoneOffset.UTC)

  override def getTempFolder(): UIO[TempFolder] =
    ZIO.succeed(TempFolder.from(config))

  override def fileExists(path: Path): IO[IOException, Boolean] =
    Files.exists(path)

  override def getAssetsBaseFolder(): UIO[AssetsBaseFolder] =
    ZIO.succeed(AssetsBaseFolder.from(config))

  override def createProjectFolder(shortcode: ProjectShortcode): IO[IOException, ProjectFolder] =
    getProjectFolder(shortcode).tap(f => createDirectories(f.path))

  override def getProjectFolder(shortcode: ProjectShortcode): UIO[ProjectFolder] =
    getAssetsBaseFolder().map(assetDir => ProjectFolder.unsafeFrom(assetDir / shortcode.toString))

  override def getAssetFolder(ref: AssetRef): UIO[AssetFolder] =
    getProjectFolder(ref.belongsToProject).map(_.assetFolder(ref.id))

  override def createTempDirectoryScoped(
    directoryName: String,
    prefix: Option[TempFolderPrefix],
  ): ZIO[Scope, IOException, Path] = {
    val basePath = prefix.map(config.tempPath / _.folderName).getOrElse(config.tempPath)
    for {
      now <- Clock.instant
      // Not ZIO's Random: TestRandom's fixed seed would give parallel tests the same folder.
      uuid         <- ZIO.succeed(UUID.randomUUID())
      scopeFolder   = basePath / tempFolderTimeFormat.format(now) / uuid.toString
      directoryPath = scopeFolder / directoryName
      _            <- ZIO.acquireRelease(Files.createDirectories(directoryPath))(_ =>
             ZIO.attemptBlockingIO(FileUtils.deleteDirectory(scopeFolder.toFile)).logError.ignore,
           )
    } yield directoryPath
  }

  override def deleteLeftoverTempFolders(startedAt: Instant): UIO[Unit] =
    ZIO.foreachDiscard(config.tempPath :: TempFolderPrefix.values.toList.map(config.tempPath / _.folderName)) { base =>
      Files
        .list(base)
        .filter(folder => tempFolderTime(folder).exists(!_.isAfter(startedAt)))
        .filterZIO(Files.isDirectory(_))
        .mapZIO(folder =>
          Files
            .deleteRecursive(folder)
            .foldZIO(
              e => ZIO.logErrorCause(s"Could not delete the leftover temp folder $folder", Cause.fail(e)),
              _ => ZIO.logInfo(s"Deleted the leftover temp folder $folder"),
            ),
        )
        .runDrain
        .whenZIO(Files.isDirectory(base))
        .catchAll(e => ZIO.logErrorCause(s"Could not list the temp folder $base", Cause.fail(e)))
    }

  private def tempFolderTime(folder: Path): Option[Instant] = {
    val name = folder.filename.toString
    Option.when(name.matches("\\d{8}_\\d{6}"))(name).flatMap { n =>
      try Some(Instant.from(tempFolderTimeFormat.parse(n)))
      catch { case _: DateTimeParseException => None }
    }
  }

  def loadJsonFile[A](file: Path)(implicit decoder: JsonDecoder[A]): Task[A] =
    Files
      .readAllLines(file)
      .flatMap(lines =>
        ZIO
          .fromEither(lines.mkString.fromJson[A])
          .mapError(e => new ParseException(s"Unable to parse $file, reason: $e", -1)),
      )

  /** Writes to a sibling temp file and renames it over the target, so a reader never sees a partial file. */
  override def saveJsonFile[A](file: Path, content: A)(implicit encoder: JsonEncoder[A]): Task[Unit] = {
    val bytes = Chunk.fromIterable((content.toJsonPretty + "\n").getBytes)
    val dir   = Option(file.parent.orNull).getOrElse(Path("."))
    ZIO.scoped {
      Files.createTempFileInScoped(dir, ".tmp", Some(s".${file.filename}")).flatMap { tmp =>
        Files.writeBytes(tmp, bytes, WRITE, TRUNCATE_EXISTING) *>
          Files.move(tmp, file, ATOMIC_MOVE, REPLACE_EXISTING)
      }
    }
  }

  override def copyFile(source: Path, target: Path, copyOption: CopyOption*): IO[IOException, Unit] =
    Files.copy(source, target, copyOption*)

  override def createDirectories(dir: Path, attrs: FileAttribute[?]*): IO[IOException, Unit] =
    Files.createDirectories(dir, attrs*)

  override def delete(file: Path): IO[IOException, Unit] =
    Files
      .delete(file)
      .whenZIO(Files.isRegularFile(file))
      .someOrFail(new IOException(s"File $file is not a regular file"))
      .unit

  override def deleteRecursive(path: Path): IO[IOException, Long] =
    Files.deleteRecursive(path)

  override def deleteDirectoryIfEmpty(directory: Path): IO[IOException, Unit] =
    Files
      .delete(directory)
      .catchSome { case _: DirectoryNotEmptyException => ZIO.unit }
      .whenZIO(Files.isDirectory(directory))
      .unit

  /**
   * Returns the size of a non hidden regular file or the total size of all non hidden files in a directory in bytes.
   * @param path the path to the file or directory
   * @return the size in bytes, or 0 if the file is neither a non hidden regular file or a directory
   */
  override def calculateSizeInBytes(path: Path): Task[FileSize] =
    Files.isDirectory(path).flatMap {
      case true  => calculateDirectorySize(path)
      case false => calculateFileSize(path)
    }

  override def copyDirectory(source: Path, target: Path): IO[IOException, Unit] =
    Files
      .walk(source)
      .mapZIO { srcPath =>
        val destPath = target / source.relativize(srcPath)
        Files.isDirectory(srcPath).flatMap {
          case true  => Files.createDirectories(destPath)
          case false =>
            ZIO.foreachDiscard(destPath.parent)(Files.createDirectories(_)) *>
              Files.copy(srcPath, destPath)
        }
      }
      .runDrain

  private def calculateDirectorySize(path: Path): ZIO[Any, IOException, FileSize] =
    Files
      .walk(path)
      .filterZIO(p => FileFilters.isNonHiddenRegularFile(p))
      .mapZIO(Files.size)
      .map(FileSize.apply)
      .runFold(FileSize.zero)(_ + _)

  private def calculateFileSize(path: Path): ZIO[Any, IOException, FileSize] =
    FileFilters.isNonHiddenRegularFile.apply(path).flatMap {
      case false => ZIO.succeed(FileSize.zero)
      case true  => Files.size(path).map(FileSize.apply)
    }
}

object StorageServiceLive {
  val layer: URLayer[StorageConfig, StorageService] = ZLayer.derive[StorageServiceLive]
}
