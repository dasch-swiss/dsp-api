/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.domain

import org.apache.commons.io.FileUtils
import swiss.dasch.domain.AugmentedPath.AssetsBaseFolder
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path

import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.NoSuchFileException
import java.nio.file.StandardCopyOption.ATOMIC_MOVE

final case class AssetsBelongToAnother(shortcode: ProjectShortcode, projectIri: String)
    extends Exception(
      s"There are already assets for the shortcode $shortcode, and they were not left by a failed import of " +
        s"$projectIri. Nothing was changed. Erase them or move them away before importing the project.",
    )

final class AssetPlacementService(projects: ProjectService, storage: StorageService) {

  def ensurePlaceable(shortcode: ProjectShortcode, projectIri: String): Task[Unit] =
    projects
      .findProjectWithFiles(shortcode)
      .flatMap(ZIO.foreachDiscard(_) { _ =>
        ZIO.fail(AssetsBelongToAnother(shortcode, projectIri)).unlessZIO(isMarkedFor(shortcode, projectIri))
      })

  def place(shortcode: ProjectShortcode, projectIri: String, source: Path): Task[Unit] =
    for {
      base    <- storage.getAssetsBaseFolder()
      project <- storage.getProjectFolder(shortcode).map(_.path)
      staging  = base / AssetPlacementService.stagingName(shortcode)
      _       <- (deleteTree(staging) *>
             moveFiles(source, staging) *>
             ensurePlaceable(shortcode, projectIri) *>
             writeMarker(shortcode, projectIri) *>
             deleteTree(project) *>
             Files.move(staging, project, ATOMIC_MOVE)).onError(_ => deleteTree(staging).logError.ignore)
    } yield ()

  def confirm(shortcode: ProjectShortcode, projectIri: String): Task[Unit] =
    markerPath(shortcode)
      .flatMap(Files.deleteIfExists(_))
      .whenZIO(isMarkedFor(shortcode, projectIri))
      .unit

  def clearMarker(shortcode: ProjectShortcode): IO[IOException, Unit] =
    markerPath(shortcode).flatMap(Files.deleteIfExists(_)).unit

  def deleteLeftoverStagingFolders: UIO[Unit] =
    storage
      .getAssetsBaseFolder()
      .flatMap(base =>
        Files
          .list(base.path)
          .filter(AssetPlacementService.isStaging)
          .filterZIO(Files.isDirectory(_, NOFOLLOW_LINKS))
          .runCollect
          .flatMap(ZIO.foreachDiscard(_)(deleteLeftover))
          .whenZIO(Files.isDirectory(base.path))
          .unit
          .catchAll(e => ZIO.logErrorCause(s"Could not list the asset folder ${base.path}", Cause.fail(e))),
      )

  private def deleteLeftover(folder: Path): UIO[Unit] =
    deleteTree(folder).foldZIO(
      e => ZIO.logErrorCause(s"Could not delete the leftover import folder $folder", Cause.fail(e)),
      _ => ZIO.logInfo(s"Deleted the leftover import folder $folder"),
    )

  private def moveFiles(source: Path, target: Path): IO[IOException, Unit] =
    for {
      _     <- Files.createDirectories(target)
      files <- Files.walk(source).filterZIO(Files.isDirectory(_, NOFOLLOW_LINKS).negate).runCollect
      _     <- ZIO.foreachDiscard(files) { file =>
             val destination = target / source.relativize(file)
             ZIO
               .fail(new IOException(s"Not a regular file: ${source.relativize(file)}"))
               .unlessZIO(Files.isRegularFile(file, NOFOLLOW_LINKS)) *>
               ZIO.foreachDiscard(destination.parent)(Files.createDirectories(_)) *>
               Files.move(file, destination)
           }
    } yield ()

  private def markerPath(shortcode: ProjectShortcode): UIO[Path] =
    storage.getAssetsBaseFolder().map(AssetPlacementService.markerPath(_, shortcode))

  private def isMarkedFor(shortcode: ProjectShortcode, projectIri: String): IO[IOException, Boolean] =
    markerPath(shortcode)
      .flatMap(Files.readAllBytes(_))
      .map(bytes => new String(bytes.toArray, StandardCharsets.UTF_8) == projectIri)
      .catchSome { case _: NoSuchFileException => ZIO.succeed(false) }

  private def writeMarker(shortcode: ProjectShortcode, projectIri: String): IO[IOException, Unit] =
    markerPath(shortcode)
      .flatMap(Files.writeBytes(_, Chunk.fromArray(projectIri.getBytes(StandardCharsets.UTF_8))))
      .unlessZIO(isMarkedFor(shortcode, projectIri))
      .unit

  private def deleteTree(folder: Path): IO[IOException, Unit] =
    ZIO.attemptBlockingIO(FileUtils.deleteDirectory(folder.toFile))
}

object AssetPlacementService {

  private val stagingPrefix = ".import-"

  private def stagingName(shortcode: ProjectShortcode): String = s"$stagingPrefix$shortcode"

  private def isStaging(path: Path): Boolean = {
    val name = path.filename.toString
    ProjectShortcode.from(name.stripPrefix(stagingPrefix)).exists(stagingName(_) == name)
  }

  private[domain] def markerPath(base: AssetsBaseFolder, shortcode: ProjectShortcode): Path =
    base / s".imported-$shortcode"

  val layer = ZLayer.derive[AssetPlacementService]
}
