/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import zio.*
import zio.json.DecoderOps
import zio.json.DeriveJsonCodec
import zio.json.JsonCodec
import zio.nio.file.Files
import zio.nio.file.Path

import java.io.IOException
import java.nio.file.LinkOption
import java.nio.file.NoSuchFileException
import java.nio.file.StandardCopyOption
import java.time.Instant

import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.UserIri

final case class PersistedDataTask(
  id: DataTaskId,
  projectIri: ProjectIri,
  status: DataTaskStatus,
  createdBy: TaskCreator,
  createdAt: Instant,
  errorMessage: Option[String] = None,
  // Optional so a task file written before this field still deserializes (decodes to `None`).
  onBehalfOf: Option[UserIri] = None,
  includesAdmin: Option[Boolean] = None,
  includesAssets: Option[Boolean] = None,
  sizeInBytes: Option[Long] = None,
  finishedAt: Option[Instant] = None,
)

object PersistedDataTask {
  given JsonCodec[PersistedDataTask] = DeriveJsonCodec.gen[PersistedDataTask]

  def from(task: CurrentDataTask): PersistedDataTask =
    PersistedDataTask(
      id = task.id,
      projectIri = task.projectIri,
      status = task.status,
      createdBy = task.createdBy,
      createdAt = task.createdAt,
      errorMessage = task.errorMessage,
      onBehalfOf = task.onBehalfOf,
      includesAdmin = task.includesAdmin,
      includesAssets = task.includesAssets,
      sizeInBytes = task.sizeInBytes,
      finishedAt = task.finishedAt,
    )

  def toCurrentDataTask(persisted: PersistedDataTask): CurrentDataTask =
    CurrentDataTask.restore(
      persisted.id,
      persisted.projectIri,
      persisted.status,
      persisted.createdBy,
      persisted.createdAt,
      persisted.errorMessage,
      persisted.onBehalfOf,
      persisted.includesAdmin,
      persisted.includesAssets,
      persisted.sizeInBytes,
      persisted.finishedAt,
    )
}

final class FilesystemDataTaskPersistence(basePath: Path) extends DataTaskPersistence {

  private def taskDir(taskId: DataTaskId): Path      = basePath / taskId.value
  private def taskJsonPath(taskId: DataTaskId): Path = taskDir(taskId) / "task.json"

  def onChanged(task: CurrentDataTask): UIO[Unit] = write(task).ignore

  def onDeleted(taskId: DataTaskId): UIO[Unit] = {
    val target = taskJsonPath(taskId)
    Files.deleteIfExists(target).logError(s"Failed to delete task.json for $taskId").ignore
  }

  def deleteFolder(taskId: DataTaskId): UIO[Unit] =
    onDeleted(taskId) *> deleteTree(taskDir(taskId))

  def keepOnlyTaskJson(taskId: DataTaskId): UIO[Unit] =
    Files
      .list(taskDir(taskId))
      .filter(_ != taskJsonPath(taskId))
      .runCollect
      .foldZIO(
        e => ZIO.logErrorCause(s"$taskId: Could not list the files of the task", Cause.fail(e)),
        ZIO.foreachDiscard(_)(deleteTree),
      )

  private def deleteTree(path: Path): UIO[Unit] =
    Files
      .isDirectory(path, LinkOption.NOFOLLOW_LINKS)
      .flatMap(if (_) Files.deleteRecursive(path) else Files.deleteIfExists(path))
      .unit
      .catchAllCause(ZIO.logErrorCause(s"Could not delete $path", _))

  def lastWrittenAt(taskId: DataTaskId): IO[IOException, Instant] =
    Files.getLastModifiedTime(taskJsonPath(taskId)).map(_.toInstant)

  def write(task: CurrentDataTask): IO[IOException, Unit] = {
    val json    = zio.json.EncoderOps(PersistedDataTask.from(task)).toJson
    val dir     = taskDir(task.id)
    val target  = taskJsonPath(task.id)
    val tmpFile = dir / "task.json.tmp"
    (for {
      _ <- Files.createDirectories(dir).unlessZIO(Files.exists(dir))
      _ <- Files.writeBytes(tmpFile, Chunk.fromArray(json.getBytes("UTF-8")))
      _ <- Files.move(tmpFile, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    } yield ()).onError(_ => deleteTree(tmpFile)).logError(s"Failed to persist task ${task.id}")
  }

  def restoreAtStart: UIO[List[CurrentDataTask]] =
    Files
      .list(basePath)
      .filterZIO(Files.isDirectory(_))
      .runCollect
      .whenZIO(Files.exists(basePath))
      .foldZIO(
        e => ZIO.logErrorCause(s"Failed to restore tasks from $basePath", Cause.fail(e)).as(Nil),
        dirs => ZIO.foreach(dirs.toList.flatten)(restoreFolder).map(_.flatten),
      )

  private def restoreFolder(dir: Path): UIO[Option[CurrentDataTask]] =
    Files
      .readAllBytes(dir / "task.json")
      .map(bytes => new String(bytes.toArray, "UTF-8").fromJson[PersistedDataTask])
      .foldZIO(
        {
          case _: NoSuchFileException =>
            ZIO.logWarning(s"Deleting $dir: it has no task.json") *> deleteTree(dir).as(None)
          case e => ZIO.logErrorCause(s"Skipping $dir: its task.json cannot be read", Cause.fail(e)).as(None)
        },
        {
          case Left(e)     => ZIO.logWarning(s"Deleting $dir: its task.json is invalid: $e") *> deleteTree(dir).as(None)
          case Right(task) => removeLeftovers(PersistedDataTask.toCurrentDataTask(task)).asSome
        },
      )

  private def removeLeftovers(task: CurrentDataTask): UIO[CurrentDataTask] =
    if (task.isInProgress) {
      for {
        _     <- ZIO.logWarning(s"${task.id}: Marking a task that was in progress as failed due to service restart")
        _     <- keepOnlyTaskJson(task.id)
        now   <- Clock.instant
        failed = task.fail(now, "Marked as failed due to service restart").getOrElse(task)
        _     <- onChanged(failed)
      } yield failed
    } else deleteTree(taskDir(task.id) / "temp").as(task)
}

object FilesystemDataTaskPersistence {
  def importLayer: URLayer[ProjectMigrationStorageService, DataTaskState] =
    ZLayer(ZIO.serviceWithZIO[ProjectMigrationStorageService](_.importsDir).flatMap(restoredState))
  def dataImportLayer: URLayer[ProjectDataImportStorageService, DataTaskState] =
    ZLayer(ZIO.serviceWithZIO[ProjectDataImportStorageService](_.dataImportsDir).flatMap(restoredState))

  private def restoredState(basePath: Path): UIO[DataTaskState] = {
    val persistence = make(basePath)
    for {
      tasks <- persistence.restoreAtStart
      _     <- ZIO.when(tasks.size > 1)(
             ZIO.logWarning(s"Multiple task.json files found in $basePath, only the newest task will be restored"),
           )
      ref <- Ref.make(tasks.maxByOption(task => (task.createdAt, task.id.value)))
    } yield new DataTaskState(ref, persistence)
  }

  def make(basePath: Path): FilesystemDataTaskPersistence = new FilesystemDataTaskPersistence(basePath)
}
