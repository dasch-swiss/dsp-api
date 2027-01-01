/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import zio.*
import zio.nio.file.Files
import zio.stream.ZStream

import java.io.IOException
import java.nio.file.NoSuchFileException

import org.knora.webapi.config.AppConfig
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri

final class ExportStore private (
  state: Ref.Synchronized[ExportStore.State],
  files: FilesystemDataTaskPersistence,
  storage: ProjectMigrationStorageService,
  diskSpace: DiskSpace,
  budgetInBytes: Long,
) {
  import ExportStore.*

  private def change[E, A](f: State => IO[E, (A, State)]): IO[E, A] =
    state.modifyZIO(f).uninterruptible

  def start(
    projectIri: ProjectIri,
    createdBy: TaskCreator,
    includesAssets: Boolean,
    includesAdmin: Boolean,
  ): IO[ExportExistsError, CurrentDataTask] =
    change { s =>
      s.exports.values.find(_.isInProgress) match {
        case Some(running) => ZIO.fail(ExportExistsError(running))
        case None          =>
          CurrentDataTask
            .makeNew(
              projectIri,
              createdBy,
              includesAdmin = Some(includesAdmin),
              includesAssets = Some(includesAssets),
            )
            .tap(files.onChanged)
            .map(task => (task, s.updated(task)))
      }
    }

  def find(id: DataTaskId): IO[Option[Nothing], CurrentDataTask] =
    state.get.map(_.exports.get(id)).some

  def listNewestFirst: UIO[List[CurrentDataTask]] =
    state.get.map(_.exports.values.toList.sorted(using ExportRetention.byAge.reverse))

  def complete(id: DataTaskId, sizeInBytes: Long): IO[IOException, Unit] =
    Clock.instant.flatMap(now => finish(id)(_.complete(now, Some(sizeInBytes)).toOption, files.write))

  def fail(id: DataTaskId, message: String): UIO[Unit] =
    Clock.instant.flatMap(now =>
      finish(id)(_.fail(now, message).toOption, failed => files.keepOnlyTaskJson(id) *> files.onChanged(failed)),
    )

  private def finish[E](id: DataTaskId)(
    end: CurrentDataTask => Option[CurrentDataTask],
    record: CurrentDataTask => IO[E, Unit],
  ): IO[E, Unit] =
    change { s =>
      s.exports.get(id).filter(_.isInProgress).flatMap(end) match {
        case Some(ended) => record(ended) *> retained(s.updated(ended))
        case None        => ZIO.succeed(((), s))
      }
    }

  def makeRoom(neededBytes: Long): IO[IOException, Unit] =
    for {
      exportsDir <- storage.exportsDir
      hasDeleted <- change { s =>
                      for {
                        missing <- diskSpace.missingBytes(neededBytes, exportsDir)
                        toDelete = ExportRetention.toMakeRoom(s.exports.values, s.downloading, missing)
                        after   <- deleted(s, toDelete, "to make room for a new one")
                      } yield (toDelete.nonEmpty, after)
                    }
      fits = diskSpace.require("export", neededBytes, exportsDir)
      _   <- if (hasDeleted) fits.retry(Schedule.spaced(1.second).upTo(TimeToFree)) else fits
    } yield ()

  def delete(id: DataTaskId): IO[Option[ExportInProgressError], Unit] =
    change { s =>
      s.exports.get(id) match {
        case None                            => ZIO.fail(None)
        case Some(task) if task.isInProgress => ZIO.fail(Some(ExportInProgressError(task)))
        case Some(_)                         => files.deleteFolder(id) *> retained(s.without(id))
      }
    }

  def download(
    id: DataTaskId,
  ): IO[Option[ExportInProgressError | ExportFailedError], ZStream[Any, Throwable, Byte]] =
    (for {
      zipFile <- storage.exportBagItZipPath(id)
      key     <- change { s =>
               s.exports.get(id) match {
                 case None                            => ZIO.fail(None)
                 case Some(task) if task.isInProgress => ZIO.fail(Some(ExportInProgressError(task)))
                 case Some(task) if task.isFailed     => ZIO.fail(Some(ExportFailedError(task)))
                 case Some(_)                         =>
                   Files
                     .exists(zipFile)
                     .filterOrDie(identity)(new RuntimeException(s"Export file not found for export id $id"))
                     .as((s.nextKey, s.withDownload(s.nextKey, Download(id, opened = false))))
               }
             }
      _ <- (ZIO.sleep(TimeToOpen).interruptible *> endDownload(key)(!_.opened)).forkDaemon
    } yield ZStream.acquireReleaseWith(openDownload(key, id))(_ => endDownload(key)(_ => true)) *>
      ZStream.fromFile(zipFile.toFile)).uninterruptible

  private def openDownload(key: Long, id: DataTaskId): UIO[Unit] =
    change(s => ZIO.succeed(((), s.withDownload(key, Download(id, opened = true)))))

  private def endDownload(key: Long)(condition: Download => Boolean): UIO[Unit] =
    change { s =>
      s.downloads.get(key).filter(condition) match {
        case None           => ZIO.succeed(((), s))
        case Some(download) =>
          files.deleteFolder(download.exportId).unless(s.exports.contains(download.exportId)) *>
            retained(s.withoutDownload(key))
      }
    }

  private def retained(s: State): UIO[(Unit, State)] =
    for {
      now     <- Clock.instant
      toDelete =
        ExportRetention.toDelete(s.exports.values, s.downloading, budgetInBytes, now)
      after <- deleted(s, toDelete, "replaced by a newer one, expired or over the budget")
    } yield ((), after)

  private def deleted(s: State, ids: Set[DataTaskId], reason: String): UIO[State] =
    ZIO
      .foreachDiscard(ids)(id => ZIO.logInfo(s"$id: Deleting the export: $reason") *> files.deleteFolder(id))
      .as(ids.foldLeft(s)(_.without(_)))
}

object ExportStore {

  val TimeToOpen: Duration = 1.minute

  private val TimeToFree: Duration = 1.minute

  private val CheckInterval: Duration = 1.hour

  private final case class Download(exportId: DataTaskId, opened: Boolean)

  private final case class State(
    exports: Map[DataTaskId, CurrentDataTask],
    downloads: Map[Long, Download],
    nextKey: Long,
  ) {
    val downloading: Set[DataTaskId] = downloads.values.map(_.exportId).toSet

    def updated(task: CurrentDataTask): State              = copy(exports = exports.updated(task.id, task))
    def without(id: DataTaskId): State                     = copy(exports = exports - id)
    def withDownload(key: Long, download: Download): State =
      copy(downloads = downloads.updated(key, download), nextKey = nextKey.max(key + 1))
    def withoutDownload(key: Long): State = copy(downloads = downloads - key)
  }

  def make(
    exports: List[CurrentDataTask],
    storage: ProjectMigrationStorageService,
    diskSpace: DiskSpace,
    budgetInBytes: Long,
  ): UIO[ExportStore] =
    for {
      exportsDir <- storage.exportsDir
      state      <- Ref.Synchronized.make(State(exports.map(task => task.id -> task).toMap, Map.empty, 0L))
      store       = new ExportStore(state, FilesystemDataTaskPersistence.make(exportsDir), storage, diskSpace, budgetInBytes)
      _          <- store.change(store.retained)
    } yield store

  val layer: URLayer[ProjectMigrationStorageService & DiskSpace, ExportStore] = ZLayer.scoped {
    for {
      storage   <- ZIO.service[ProjectMigrationStorageService]
      diskSpace <- ZIO.service[DiskSpace]
      files     <- storage.exportsDir.map(FilesystemDataTaskPersistence.make)
      restored  <- files.restoreAtStart.flatMap(ZIO.foreach(_)(checked(files, storage, _))).map(_.flatten)
      budget    <- AppConfig.config(_.storage.exportBudget.bytes)
      store     <- make(restored, storage, diskSpace, budget)
      _         <- store.change(store.retained).delay(CheckInterval).forever.forkScoped
    } yield store
  }

  private def checked(
    files: FilesystemDataTaskPersistence,
    storage: ProjectMigrationStorageService,
    restored: CurrentDataTask,
  ): UIO[Option[CurrentDataTask]] = {
    val task = restored.countingUnrecordedContentAsIncluded
    if (task.isFailed)
      files.keepOnlyTaskJson(task.id) *>
        files.lastWrittenAt(task.id).fold(_ => Some(task), written => Some(task.withUnrecorded(written)))
    else
      storage
        .exportBagItZipPath(task.id)
        .flatMap(zipFile => Files.size(zipFile) <*> Files.getLastModifiedTime(zipFile))
        .foldZIO(
          {
            case _: NoSuchFileException =>
              ZIO.logWarning(s"${task.id}: Dropping a completed export without a file") *>
                files.deleteFolder(task.id).as(None)
            case e =>
              ZIO.logErrorCause(s"${task.id}: Skipping an export whose file cannot be read", Cause.fail(e)).as(None)
          },
          (size, modified) => ZIO.some(task.withUnrecorded(modified.toInstant, Some(size))),
        )
  }
}
