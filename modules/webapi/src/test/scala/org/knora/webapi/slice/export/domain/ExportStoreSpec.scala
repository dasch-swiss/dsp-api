/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.junit.runner.RunWith
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path
import zio.stream.ZStream
import zio.test.*

import java.io.IOException
import java.time.Instant

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.core.TestAppConfig
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.domain.ServiceName

@RunWith(classOf[DspZTestJUnitRunner])
class ExportStoreSpec extends ZIOSpecDefault {

  private val user     = TaskCreator.ByUser(TestDataFactory.User.rootUser.userIri)
  private val service  = TaskCreator.ByService(ServiceName.unsafeFrom("dsp-repository"))
  private val projectA = ProjectIri.unsafeFrom("http://rdfh.ch/projects/000A")
  private val projectB = ProjectIri.unsafeFrom("http://rdfh.ch/projects/000B")
  private val projectC = ProjectIri.unsafeFrom("http://rdfh.ch/projects/000C")
  private val content  = Chunk.fromArray(Array.tabulate[Byte](100_000)(_.toByte))
  private val size     = content.size.toLong

  private final case class Env(store: ExportStore, exportsDir: Path) {
    def folder(id: DataTaskId): Path = exportsDir / id.value

    def files(id: DataTaskId): Task[Set[String]] =
      Files
        .list(folder(id))
        .runCollect
        .whenZIO(Files.exists(folder(id)))
        .map(_.toList.flatten.map(_.filename.toString).toSet)

    def start(project: ProjectIri, creator: TaskCreator = user): Task[DataTaskId] =
      TestClock.adjust(1.second) *> store
        .start(project, creator, includesAssets = true, includesAdmin = false)
        .mapBoth(e => new RuntimeException(e.toString), _.id)

    def completed(project: ProjectIri, creator: TaskCreator = user): Task[DataTaskId] =
      start(project, creator).tap(id => Files.writeBytes(folder(id) / "bagit.zip", content) *> store.complete(id, size))

    val ids: UIO[List[DataTaskId]] = store.listNewestFirst.map(_.map(_.id))

    def download(id: DataTaskId): Task[ZStream[Any, Throwable, Byte]] =
      store.download(id).mapError(e => new RuntimeException(e.toString))
  }

  private def config(storageDir: Path, budget: Long) =
    TestAppConfig.layer("app.storage.dir" -> storageDir.toString, "app.storage.export-budget" -> s"$budget B")

  private def disk(capacity: Long, freeingDelay: Duration): DiskSpace = new DiskSpace {
    private def usedIn(dir: Path)                      = Files.walk(dir).filter(_.filename.toString == "bagit.zip").mapZIO(Files.size).runSum
    def usableBytes(path: Path): IO[IOException, Long] =
      for {
        free <- usedIn(path).map(DiskSpace.ReserveInBytes + capacity - _)
        now  <- Clock.instant
        ready = !now.isBefore(Instant.EPOCH.plus(freeingDelay))
      } yield if (ready) free else DiskSpace.ReserveInBytes
  }

  private def startedIn(
    storageDir: Path,
    budget: Long = Long.MaxValue,
    diskSpace: DiskSpace = disk(Long.MaxValue / 2, Duration.Zero),
  ): URIO[Scope, Env] =
    (config(storageDir, budget) >+>
      ((ProjectMigrationStorageService.layer ++ ZLayer.succeed(diskSpace)) >>> ExportStore.layer)).build
      .map(env => Env(env.get[ExportStore], storageDir / "migration" / "exports"))

  private val storageDir: ZIO[Scope, Throwable, Path] = Files.createTempDirectoryScoped(Some("export-store"), Nil)

  private def fresh(budget: Long = Long.MaxValue): ZIO[Scope, Throwable, Env] = storageDir.flatMap(startedIn(_, budget))

  private def writeTask(dir: Path, task: CurrentDataTask): UIO[Unit] =
    FilesystemDataTaskPersistence.make(dir / "migration" / "exports").onChanged(task)

  private val generationSuite = suite("generation")(
    test("a second export starts only after the first has ended, successfully or not") {
      for {
        env     <- fresh()
        first   <- env.start(projectA)
        refused <- env.store.start(projectB, user, true, false).flip
        _       <- env.store.fail(first, "boom")
        second  <- env.start(projectB)
        _       <- env.store.complete(second, 1)
        third   <- env.start(projectC)
        ids     <- env.ids
      } yield assertTrue(refused.t.id == first, ids == List(third, second, first))
    },
    test("of two concurrent triggers one wins") {
      for {
        env     <- fresh()
        results <- ZIO.foreachPar(List(projectA, projectB))(env.store.start(_, user, true, false).either)
      } yield assertTrue(results.count(_.isRight) == 1)
    },
    test("a failed export keeps only its task.json") {
      for {
        env    <- fresh()
        id     <- env.start(projectA)
        _      <- Files.createDirectories(env.folder(id) / "temp" / "rdf")
        _      <- Files.writeBytes(env.folder(id) / "temp" / "rdf" / "admin.nq", content)
        _      <- Files.writeBytes(env.folder(id) / "bagit.zip", content)
        _      <- env.store.fail(id, "boom")
        files  <- env.files(id)
        failed <- env.store.find(id).option
      } yield assertTrue(files == Set("task.json"), failed.flatMap(_.errorMessage).contains("boom"))
    },
    test("the previous export of a kind stays until the new one has completed, and also when that fails") {
      for {
        env       <- fresh()
        previous  <- env.completed(projectA)
        failing   <- env.start(projectA)
        during    <- env.ids
        _         <- env.store.fail(failing, "boom")
        afterFail <- env.ids
        next      <- env.completed(projectA)
        after     <- env.ids
        files     <- env.files(previous)
      } yield assertTrue(
        during.toSet == Set(previous, failing),
        afterFail.toSet == Set(previous, failing),
        after == List(next),
        files.isEmpty,
      )
    },
    test("an export whose completion cannot be recorded does not complete, and the previous one stays") {
      for {
        dir      <- storageDir
        env      <- startedIn(dir)
        previous <- env.completed(projectA)
        id       <- env.start(projectA)
        _        <- Files.createDirectories(env.folder(id) / "task.json.tmp")
        result   <- env.store.complete(id, size).exit
        task     <- env.store.find(id).option
        after    <- startedIn(dir).flatMap(_.store.listNewestFirst)
        files    <- env.files(previous)
      } yield assertTrue(
        result.isFailure,
        task.exists(_.isInProgress),
        after.map(t => (t.id, t.status)) ==
          List((id, DataTaskStatus.Failed), (previous, DataTaskStatus.Completed)),
        files == Set("bagit.zip", "task.json"),
      )
    },
    test("completing an export deletes the oldest beyond the budget, with their files") {
      for {
        env   <- fresh(budget = 2 * size)
        a     <- env.completed(projectA)
        b     <- env.completed(projectB)
        c     <- env.completed(projectC)
        ids   <- env.ids
        files <- env.files(a)
      } yield assertTrue(ids == List(c, b), files.isEmpty)
    },
  )

  private val downloadSuite = suite("download and deletion")(
    test("a completed export is downloaded in full") {
      for {
        env   <- fresh()
        id    <- env.completed(projectA)
        bytes <- env.download(id).flatMap(_.runCollect)
      } yield assertTrue(bytes == content)
    },
    test("an unknown, a running and a failed export cannot be downloaded") {
      for {
        env     <- fresh()
        unknown <- DataTaskId.makeNew.flatMap(env.store.download(_).flip)
        id      <- env.start(projectA)
        running <- env.store.download(id).flip
        _       <- env.store.fail(id, "boom")
        failed  <- env.store.download(id).flip
      } yield assertTrue(
        unknown.isEmpty,
        running.exists(_.isInstanceOf[ExportInProgressError]),
        failed.exists(_.isInstanceOf[ExportFailedError]),
      )
    },
    test("an export that is replaced while it is downloaded goes when the download ends") {
      for {
        env       <- fresh()
        old       <- env.completed(projectA)
        stream    <- env.download(old)
        replaced  <- Promise.make[Nothing, DataTaskId]
        whileOpen <- Ref.make(List.empty[DataTaskId])
        bytes     <- stream.chunks
                   .mapZIO(chunk =>
                     (env.completed(projectA).flatMap(replaced.succeed) *> env.ids.flatMap(whileOpen.set))
                       .unlessZIO(replaced.isDone)
                       .as(chunk),
                   )
                   .flattenChunks
                   .runCollect
        next   <- replaced.await
        during <- whileOpen.get
        after  <- env.ids
        files  <- env.files(old)
      } yield assertTrue(bytes == content, during == List(next, old), after == List(next), files.isEmpty)
    },
    test("two downloads protect until the last one ends") {
      for {
        env    <- fresh()
        old    <- env.completed(projectA)
        first  <- env.download(old)
        second <- env.download(old)
        next   <- env.completed(projectA)
        _      <- first.runDrain
        during <- env.ids
        _      <- second.runDrain
        after  <- env.ids
      } yield assertTrue(during == List(next, old), after == List(next))
    },
    test("a download whose stream is not opened protects for one minute only") {
      for {
        env    <- fresh()
        old    <- env.completed(projectA)
        _      <- env.download(old)
        next   <- env.completed(projectA)
        _      <- TestClock.adjust(50.seconds)
        during <- env.ids
        _      <- TestClock.adjust(10.seconds)
        _      <- Live.live(ZIO.sleep(20.millis)).repeatUntilZIO(_ => env.ids.map(_.size == 1))
        after  <- env.ids
      } yield assertTrue(during == List(next, old), after == List(next))
    },
    test("an open stream protects beyond that minute, while a later download that was not opened no longer does") {
      for {
        env       <- fresh()
        old       <- env.completed(projectA)
        unopened  <- env.completed(projectB)
        stream    <- env.download(old)
        remaining <- Ref.make(List.empty[DataTaskId])
        _         <- stream.chunks
               .take(1)
               .mapZIO(_ =>
                 for {
                   _ <- env.completed(projectA)
                   _ <- env.download(unopened)
                   _ <- env.completed(projectB)
                   _ <- TestClock.adjust(59.seconds)
                   _ <- TestClock.adjust(1.minute)
                   _ <- Live.live(ZIO.sleep(20.millis)).repeatUntilZIO(_ => env.ids.map(!_.contains(unopened)))
                   _ <- env.ids.flatMap(remaining.set)
                 } yield (),
               )
               .runDrain
        ids <- remaining.get
      } yield assertTrue(ids.contains(old))
    },
    test("a deletion during a download succeeds at once, and the download still runs to its end") {
      for {
        env        <- fresh()
        id         <- env.completed(projectA)
        stream     <- env.download(id)
        afterwards <- Ref.make(Option.empty[CurrentDataTask])
        bytes      <- stream.chunks
                   .mapZIO(chunk =>
                     (env.store.delete(id) *> env.store.find(id).option.flatMap(afterwards.set)).option.as(chunk),
                   )
                   .flattenChunks
                   .runCollect
        found <- afterwards.get
        files <- env.files(id)
      } yield assertTrue(bytes == content, found.isEmpty, files.isEmpty)
    },
    test("the end of a download removes what a deletion had to leave behind") {
      for {
        env    <- fresh()
        id     <- env.completed(projectA)
        stream <- env.download(id)
        _      <- stream.chunks
               .take(1)
               .mapZIO(_ =>
                 env.store.delete(id).option *> Files.createDirectories(env.folder(id)) *>
                   Files.writeBytes(env.folder(id) / ".nfs0001", content),
               )
               .runDrain
        files <- env.files(id)
      } yield assertTrue(files.isEmpty)
    },
    test("an export in progress cannot be deleted, an unknown one is not found") {
      for {
        env     <- fresh()
        id      <- env.start(projectA)
        running <- env.store.delete(id).flip
        unknown <- DataTaskId.makeNew.flatMap(env.store.delete(_).flip)
        ids     <- env.ids
      } yield assertTrue(running.exists(_.t.id == id), unknown.isEmpty, ids == List(id))
    },
  )

  private val startSuite = suite("start")(
    test("exports survive a restart unchanged") {
      for {
        dir    <- storageDir
        env    <- startedIn(dir)
        _      <- env.completed(projectA)
        _      <- env.completed(projectB, service)
        _      <- env.start(projectC).flatMap(env.store.fail(_, "boom"))
        before <- env.store.listNewestFirst
        after  <- startedIn(dir).flatMap(_.store.listNewestFirst)
      } yield assertTrue(before.size == 3, after == before)
    },
    test("an export that was cut off becomes failed, keeps only its task.json and does not block the next one") {
      for {
        dir       <- storageDir
        env       <- startedIn(dir)
        id        <- env.start(projectA)
        _         <- Files.createDirectories(env.folder(id) / "temp")
        _         <- Files.writeBytes(env.folder(id) / "temp" / "admin.nq", content)
        _         <- Files.writeBytes(env.folder(id) / "bagit.zip", content)
        restarted <- startedIn(dir)
        task      <- restarted.store.find(id).option
        files     <- restarted.files(id)
        next      <- restarted.start(projectB)
      } yield assertTrue(task.exists(_.isFailed), files == Set("task.json"), next != id)
    },
    test("a completed export without its file is dropped, and one with a leftover temp folder loses only that") {
      for {
        dir       <- storageDir
        env       <- startedIn(dir)
        noFile    <- env.completed(projectA)
        whole     <- env.completed(projectB)
        _         <- Files.delete(env.folder(noFile) / "bagit.zip")
        _         <- Files.createDirectories(env.folder(whole) / "temp")
        restarted <- startedIn(dir)
        ids       <- restarted.ids
        dropped   <- restarted.files(noFile)
        kept      <- restarted.files(whole)
      } yield assertTrue(ids == List(whole), dropped.isEmpty, kept == Set("bagit.zip", "task.json"))
    },
    test("an export stored without the newer fields counts as complete, with the size and time of its file") {
      for {
        dir      <- storageDir
        id       <- DataTaskId.makeNew
        now      <- Clock.instant
        old       = CurrentDataTask.restore(id, projectA, DataTaskStatus.Completed, user, now)
        _        <- writeTask(dir, old)
        zip       = dir / "migration" / "exports" / id.value / "bagit.zip"
        _        <- Files.writeBytes(zip, content)
        time     <- Files.getLastModifiedTime(zip)
        env      <- startedIn(dir)
        restored <- env.store.find(id).option
      } yield assertTrue(
        restored.flatMap(_.includesAdmin).contains(true),
        restored.flatMap(_.includesAssets).contains(true),
        restored.flatMap(_.sizeInBytes).contains(size),
        restored.flatMap(_.finishedAt).contains(time.toInstant),
      )
    },
    test("a smaller budget takes effect at the start") {
      for {
        dir <- storageDir
        env <- startedIn(dir)
        _   <- env.completed(projectA)
        b   <- env.completed(projectB)
        ids <- startedIn(dir, budget = size).flatMap(_.ids)
      } yield assertTrue(ids == List(b))
    },
    test("an export goes 30 days after it finished, although nobody calls the server") {
      for {
        env    <- fresh()
        failed <- env.start(projectB).tap(env.store.fail(_, "boom"))
        done   <- env.completed(projectA)
        _      <- TestClock.adjust(719.hours)
        before <- env.ids
        _      <- TestClock.adjust(2.hours)
        _      <- Live.live(ZIO.sleep(20.millis)).repeatUntilZIO(_ => env.ids.map(_.isEmpty))
        after  <- env.ids
        files  <- ZIO.foreach(List(failed, done))(env.files)
      } yield assertTrue(before.toSet == Set(failed, done), after.isEmpty, files.forall(_.isEmpty))
    },
    test("a failed export stored without the time of its end counts from its last change") {
      for {
        dir      <- storageDir
        id       <- DataTaskId.makeNew
        now      <- Clock.instant
        _        <- writeTask(dir, CurrentDataTask.restore(id, projectA, DataTaskStatus.Failed, user, now))
        written  <- Files.getLastModifiedTime(dir / "migration" / "exports" / id.value / "task.json")
        env      <- startedIn(dir)
        restored <- env.store.find(id).option
      } yield assertTrue(restored.flatMap(_.finishedAt).contains(written.toInstant))
    },
    test("a deleted export does not come back") {
      for {
        dir       <- storageDir
        env       <- startedIn(dir)
        id        <- env.completed(projectA)
        _         <- env.store.delete(id).option
        _         <- Files.createDirectories(env.folder(id)) *> Files.writeBytes(env.folder(id) / ".nfs0001", content)
        restarted <- startedIn(dir)
        ids       <- restarted.ids
        files     <- restarted.files(id)
      } yield assertTrue(ids.isEmpty, files.isEmpty)
    },
  )

  private val roomSuite = suite("making room for an export that does not fit on the disk")(
    test("the oldest completed exports go until it fits, the previous one of the same kind and their files included") {
      for {
        env    <- storageDir.flatMap(startedIn(_, diskSpace = disk(3 * size, Duration.Zero)))
        oldest <- env.completed(projectA)
        middle <- env.completed(projectB)
        newest <- env.completed(projectC)
        next   <- env.start(projectA)
        _      <- env.store.makeRoom(2 * size)
        ids    <- env.ids
        gone   <- ZIO.foreach(List(oldest, middle))(env.files)
      } yield assertTrue(ids == List(next, newest), gone.forall(_.isEmpty))
    },
    test("nothing goes when it fits") {
      for {
        env  <- storageDir.flatMap(startedIn(_, diskSpace = disk(3 * size, Duration.Zero)))
        one  <- env.completed(projectA)
        next <- env.start(projectB)
        _    <- env.store.makeRoom(2 * size)
        ids  <- env.ids
      } yield assertTrue(ids == List(next, one))
    },
    test("nothing goes, and it fails, when it would not fit without the exports either") {
      for {
        env    <- storageDir.flatMap(startedIn(_, diskSpace = disk(2 * size, Duration.Zero)))
        one    <- env.completed(projectA)
        two    <- env.completed(projectB)
        next   <- env.start(projectC)
        result <- env.store.makeRoom(2 * size + 1).either
        ids    <- env.ids
        kept   <- ZIO.foreach(List(one, two))(env.files)
      } yield assertTrue(
        result.left.exists(_.getMessage.startsWith("Not enough disk space")),
        ids == List(next, two, one),
        kept.forall(_.contains("bagit.zip")),
      )
    },
    test("an export that is being downloaded stays") {
      for {
        env     <- storageDir.flatMap(startedIn(_, diskSpace = disk(2 * size, Duration.Zero)))
        one     <- env.completed(projectA)
        _       <- env.completed(projectB)
        stream  <- env.download(one)
        next    <- env.start(projectC)
        _       <- env.store.makeRoom(size)
        ids     <- env.ids
        content <- stream.runCollect
      } yield assertTrue(ids == List(next, one), content.size.toLong == size)
    },
    test("it waits up to a minute for a file system that frees the space late") {
      for {
        env     <- storageDir.flatMap(startedIn(_, diskSpace = disk(size, 30.seconds)))
        _       <- env.completed(projectA)
        next    <- env.start(projectB)
        waiting <- env.store.makeRoom(size).fork
        _       <- TestClock.adjust(1.minute)
        _       <- waiting.join
        ids     <- env.ids
      } yield assertTrue(ids == List(next))
    },
  )

  def spec: Spec[TestEnvironment & Scope, Any] =
    suite("ExportStore")(generationSuite, downloadSuite, roomSuite, startSuite) @@ TestAspect.withLiveRandom @@
      TestAspect.timeout(60.seconds)
}
