/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.junit.runner.RunWith
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.core.TestAppConfig
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.common.domain.ServiceName

@RunWith(classOf[DspZTestJUnitRunner])
class FilesystemDataTaskPersistenceSpec extends ZIOSpecDefault {

  private val projectIri = ProjectIri.unsafeFrom("http://rdfh.ch/projects/0001")
  private val user       = TestDataFactory.User.rootUser
  private val creator    = TaskCreator.ByUser(user.userIri)

  private def withTempDir(test: Path => ZIO[Any, Throwable, TestResult]): ZIO[Any, Throwable, TestResult] =
    Files.createTempDirectory(Some("fs-persistence-test-"), Seq.empty).flatMap { tmpDir =>
      test(tmpDir).ensuring(Files.deleteRecursive(tmpDir).ignore)
    }

  private def makePersistence(basePath: Path): FilesystemDataTaskPersistence =
    FilesystemDataTaskPersistence.make(basePath)

  private def makeTask(status: DataTaskStatus = DataTaskStatus.InProgress): UIO[CurrentDataTask] =
    for {
      id  <- DataTaskId.makeNew
      now <- Clock.instant
    } yield CurrentDataTask.restore(id, projectIri, status, creator, now)

  def spec: Spec[Any, Any] = suite("FilesystemDataTaskPersistence")(
    suite("onChanged")(
      test("should write task.json when a task is created") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          for {
            task   <- makeTask()
            _      <- persistence.onChanged(task)
            exists <- Files.exists(tmpDir / task.id.value / "task.json")
          } yield assertTrue(exists)
        }
      },
      test("should write valid JSON that can be read back") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          for {
            task   <- makeTask()
            _      <- persistence.onChanged(task)
            bytes  <- Files.readAllBytes(tmpDir / task.id.value / "task.json")
            json    = new String(bytes.toArray, "UTF-8")
            parsed <-
              ZIO.fromEither(zio.json.DecoderOps(json).fromJson[PersistedDataTask]).mapError(new RuntimeException(_))
            roundTrip = PersistedDataTask.toCurrentDataTask(parsed)
          } yield assertTrue(
            roundTrip.id == task.id,
            roundTrip.projectIri == task.projectIri,
            roundTrip.status == task.status,
            roundTrip.createdAt == task.createdAt,
          )
        }
      },
      test("should update task.json when status changes") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          for {
            task     <- makeTask()
            _        <- persistence.onChanged(task)
            completed = CurrentDataTask.restore(
                          task.id,
                          task.projectIri,
                          DataTaskStatus.Completed,
                          task.createdBy,
                          task.createdAt,
                        )
            _      <- persistence.onChanged(completed)
            bytes  <- Files.readAllBytes(tmpDir / task.id.value / "task.json")
            json    = new String(bytes.toArray, "UTF-8")
            parsed <-
              ZIO.fromEither(zio.json.DecoderOps(json).fromJson[PersistedDataTask]).mapError(new RuntimeException(_))
          } yield assertTrue(parsed.status == DataTaskStatus.Completed)
        }
      },
    ),
    suite("onDeleted")(
      test("should delete task.json") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          for {
            task         <- makeTask()
            _            <- persistence.onChanged(task)
            existsBefore <- Files.exists(tmpDir / task.id.value / "task.json")
            _            <- persistence.onDeleted(task.id)
            existsAfter  <- Files.exists(tmpDir / task.id.value / "task.json")
          } yield assertTrue(existsBefore, !existsAfter)
        }
      },
      test("should not fail when task.json does not exist") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          for {
            taskId <- DataTaskId.makeNew
            _      <- persistence.onDeleted(taskId)
          } yield assertCompletes
        }
      },
    ),
    suite("restore")(
      test("should return nothing when base directory does not exist") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir / "nonexistent")
          for {
            result <- persistence.restoreAtStart
          } yield assertTrue(result.isEmpty)
        }
      },
      test("should return nothing when base directory is empty") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          for {
            result <- persistence.restoreAtStart
          } yield assertTrue(result.isEmpty)
        }
      },
      test("should restore a completed task") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          for {
            task     <- makeTask(DataTaskStatus.Completed)
            _        <- persistence.onChanged(task)
            restored <- persistence.restoreAtStart
          } yield assertTrue(
            restored.nonEmpty,
            restored.head.id == task.id,
            restored.head.status == DataTaskStatus.Completed,
            restored.head.projectIri == task.projectIri,
          )
        }
      },
      test("should restore a failed task") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          for {
            task     <- makeTask(DataTaskStatus.Failed)
            _        <- persistence.onChanged(task)
            restored <- persistence.restoreAtStart
          } yield assertTrue(
            restored.nonEmpty,
            restored.head.status == DataTaskStatus.Failed,
          )
        }
      },
      test("restores a task that was in progress as failed") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          for {
            task     <- makeTask(DataTaskStatus.InProgress)
            _        <- persistence.onChanged(task)
            restored <- persistence.restoreAtStart
          } yield assertTrue(
            restored.nonEmpty,
            restored.head.status == DataTaskStatus.Failed,
          )
        }
      },
      test("deletes a folder whose task.json does not parse") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          for {
            taskId <- DataTaskId.makeNew
            dir     = tmpDir / taskId.value
            _      <- Files.createDirectories(dir)
            _      <- Files.writeBytes(dir / "task.json", Chunk.fromArray("not valid json".getBytes("UTF-8")))
            result <- persistence.restoreAtStart
            exists <- Files.exists(dir)
          } yield assertTrue(result.isEmpty, !exists)
        }
      },
      test("deletes a folder without a task.json") {
        withTempDir { tmpDir =>
          for {
            _      <- Files.createDirectories(tmpDir / "leftover" / "temp")
            _      <- Files.writeBytes(tmpDir / "leftover" / "temp" / "admin.nq", Chunk(1, 2, 3))
            result <- makePersistence(tmpDir).restoreAtStart
            exists <- Files.exists(tmpDir / "leftover")
          } yield assertTrue(result.isEmpty, !exists)
        }
      },
      test("skips and keeps a folder whose task.json cannot be read") {
        withTempDir { tmpDir =>
          val unreadable = tmpDir / "unreadable" / "task.json"
          for {
            _      <- Files.createDirectories(unreadable)
            result <- makePersistence(tmpDir).restoreAtStart
            kept   <- Files.exists(unreadable)
          } yield assertTrue(result.isEmpty, kept)
        }
      },
      test("deletes the temp folder of a finished task and nothing else") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          for {
            task <- makeTask(DataTaskStatus.Completed)
            dir   = tmpDir / task.id.value
            _    <- persistence.onChanged(task)
            _    <- Files.createDirectories(dir / "temp" / "bag")
            _    <- Files.writeBytes(dir / "bagit.zip", Chunk(1, 2, 3))
            _    <- persistence.restoreAtStart
            left <- Files.list(dir).map(_.filename.toString).runCollect
          } yield assertTrue(left.toSet == Set("task.json", "bagit.zip"))
        }
      },
      test("an import that was cut off is failed after a restart and keeps only its task.json, for both kinds") {
        ZIO
          .foreach(
            List[(Path => Path, ULayer[DataTaskState])](
              (_ / "migration" / "imports", migrationImports),
              (_ / "data-imports", dataImports),
            ),
          ) { case (baseDir, layer) =>
            withTempDir { tmpDir =>
              for {
                task     <- makeTask()
                dir       = baseDir(tmpDir) / task.id.value
                _        <- makePersistence(baseDir(tmpDir)).onChanged(task)
                _        <- Files.createDirectories(dir / "temp" / "data" / "rdf")
                _        <- Files.writeBytes(dir / "temp" / "data" / "rdf" / "admin.nq", Chunk(1, 2, 3))
                _        <- Files.writeBytes(dir / "bagit.zip", Chunk(1, 2, 3))
                restored <- restartedTask(tmpDir, task.id, layer)
                again    <- restartedTask(tmpDir, task.id, layer)
                left     <- Files.list(dir).map(_.filename.toString).runCollect
              } yield assertTrue(restored.isFailed, again == restored, left == Chunk("task.json"))
            }
          }
          .map(TestResult.allSuccesses(_))
      },
      test("of several import tasks the newest is restored") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir / "migration" / "imports")
          for {
            tasks <- ZIO.foreach(List(3, 9, 5))(age =>
                       (DataTaskId.makeNew <*> Clock.instant).map((id, now) =>
                         CurrentDataTask.restore(id, projectIri, DataTaskStatus.Failed, creator, now.minusSeconds(age)),
                       ),
                     )
            _        <- ZIO.foreachDiscard(tasks)(persistence.onChanged)
            restored <- restartedTask(tmpDir, tasks.head.id, migrationImports)
          } yield assertTrue(restored == tasks.head)
        }
      },
    ),
    suite("onBehalfOf field")(
      test("decodes a task.json written before the field (no onBehalfOf key) as None") {
        for {
          id        <- DataTaskId.makeNew
          now       <- Clock.instant
          legacyJson =
            s"""{"id":"${id.value}","projectIri":"${projectIri.value}","status":"in_progress","createdBy":"${user.userIri.value}","createdAt":"${now.toString}"}"""
          parsed <-
            ZIO
              .fromEither(zio.json.DecoderOps(legacyJson).fromJson[PersistedDataTask])
              .mapError(new RuntimeException(_))
        } yield assertTrue(
          parsed.onBehalfOf.isEmpty,
          parsed.id == id,
          parsed.status == DataTaskStatus.InProgress,
        )
      },
      test("persists and restores the onBehalfOf subject") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          val subject     = UserIri.unsafeFrom("http://rdfh.ch/users/incunabulaMemberUser")
          for {
            id  <- DataTaskId.makeNew
            now <- Clock.instant
            task =
              CurrentDataTask.restore(id, projectIri, DataTaskStatus.Completed, creator, now, None, Some(subject))
            _        <- persistence.onChanged(task)
            restored <- persistence.restoreAtStart
          } yield assertTrue(
            restored.nonEmpty,
            restored.head.onBehalfOf.contains(subject),
            restored.head.createdBy == creator,
          )
        }
      },
    ),
    suite("fields that only exports have")(
      test("an import task stored without the field has none") {
        withTempDir { tmpDir =>
          for {
            id       <- DataTaskId.makeNew
            _        <- writeTaskFile(tmpDir / "migration" / "imports", id, s""""createdBy":"${user.userIri.value}"""")
            restored <- restartedTask(tmpDir, id, migrationImports)
          } yield assertTrue(
            restored.includesAdmin.isEmpty,
            restored.includesAssets.isEmpty,
            restored.sizeInBytes.isEmpty,
          )
        }
      },
    ),
    suite("createdBy field")(
      test("restores a task file whose createdBy is a bare user IRI") {
        withTempDir { tmpDir =>
          for {
            id       <- DataTaskId.makeNew
            _        <- writeTaskFile(tmpDir, id, s""""createdBy":"${user.userIri.value}"""")
            restored <- makePersistence(tmpDir).restoreAtStart
          } yield assertTrue(
            restored.map(_.id).contains(id),
            restored.map(_.createdBy).contains(creator),
            restored.forall(_.onBehalfOf.isEmpty),
          )
        }
      },
      test("restores a task file whose createdBy is a bare user IRI, with onBehalfOf") {
        withTempDir { tmpDir =>
          val subject = UserIri.unsafeFrom("http://rdfh.ch/users/incunabulaMemberUser")
          for {
            id <- DataTaskId.makeNew
            _  <- writeTaskFile(
                   tmpDir,
                   id,
                   s""""createdBy":"${user.userIri.value}","onBehalfOf":"${subject.value}"""",
                 )
            restored <- makePersistence(tmpDir).restoreAtStart
          } yield assertTrue(
            restored.map(_.createdBy).contains(creator),
            restored.flatMap(_.onBehalfOf) == List(subject),
          )
        }
      },
      test("persists and restores a service creator") {
        withTempDir { tmpDir =>
          val persistence = makePersistence(tmpDir)
          val service     = TaskCreator.ByService(ServiceName.unsafeFrom("dsp-repository"))
          for {
            id       <- DataTaskId.makeNew
            now      <- Clock.instant
            _        <- persistence.onChanged(CurrentDataTask.restore(id, projectIri, DataTaskStatus.Completed, service, now))
            bytes    <- Files.readAllBytes(tmpDir / id.value / "task.json")
            restored <- persistence.restoreAtStart
          } yield assertTrue(
            new String(bytes.toArray, "UTF-8").contains(""""createdBy":"urn:dsp:service:dsp-repository""""),
            restored.map(_.createdBy).contains(service),
          )
        }
      },
      test("treats a task file whose createdBy is a service with an invalid name as corrupt") {
        withTempDir { tmpDir =>
          for {
            id       <- DataTaskId.makeNew
            _        <- writeTaskFile(tmpDir, id, """"createdBy":"urn:dsp:service:Not_Valid"""")
            restored <- makePersistence(tmpDir).restoreAtStart
          } yield assertTrue(restored.isEmpty)
        }
      },
    ),
  )

  private val migrationImports: ULayer[DataTaskState] =
    ProjectMigrationStorageService.layer >>> FilesystemDataTaskPersistence.importLayer

  private val dataImports: ULayer[DataTaskState] =
    ProjectDataImportStorageService.layer >>> FilesystemDataTaskPersistence.dataImportLayer

  private def restartedTask(
    dataDir: Path,
    id: DataTaskId,
    layer: ULayer[DataTaskState],
  ): Task[CurrentDataTask] =
    ZIO
      .serviceWithZIO[DataTaskState](_.find(id))
      .orElseFail(new RuntimeException(s"Task $id was not restored"))
      .provide(TestAppConfig.layer("app.storage.dir" -> dataDir.toString) >>> layer)

  /** Writes a completed task's `task.json` by hand, with `createdBy` (and any further fields) given as raw JSON. */
  private def writeTaskFile(baseDir: Path, id: DataTaskId, createdByFields: String): Task[Unit] =
    for {
      now <- Clock.instant
      json =
        s"""{"id":"${id.value}","projectIri":"${projectIri.value}","status":"completed",$createdByFields,"createdAt":"$now"}"""
      dir = baseDir / id.value
      _  <- Files.createDirectories(dir)
      _  <- Files.writeBytes(dir / "task.json", Chunk.fromArray(json.getBytes("UTF-8")))
    } yield ()
}
