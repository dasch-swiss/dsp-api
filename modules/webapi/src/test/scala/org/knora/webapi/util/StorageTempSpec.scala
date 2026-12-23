/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.util

import org.junit.runner.RunWith
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.core.TestAppConfig

@RunWith(classOf[DspZTestJUnitRunner])
class StorageTempSpec extends ZIOSpecDefault {

  private def withStorage[A](use: Path => ZIO[Scope, Throwable, A]): Task[A] =
    ZIO.scoped {
      Files.createTempDirectoryScoped(None, Nil).map(_ / "storage").flatMap { storage =>
        use(storage).provideSomeLayer[Scope](TestAppConfig.layer("app.storage.dir" -> storage.toString))
      }
    }

  val spec = suite("StorageTemp")(
    test("puts files and folders into <storage>/temp, also in a storage location that does not exist yet") {
      withStorage { storage =>
        for {
          file   <- StorageTemp.fileScoped("prefix-", ".nq")
          scoped <- StorageTemp.directoryScoped("prefix-")
          dir    <- StorageTemp.directory("prefix-")
          all    <- Files.list(storage / "temp").runCollect
        } yield assertTrue(all.toSet == Set(Path.fromJava(file), scoped, dir))
      }
    },
    test("deleteAll removes everything in <storage>/temp and nothing beside it") {
      withStorage { storage =>
        val waitingForIngest = storage / "ingest" / "import" / "0001" / "image.tif"
        val exported         = storage / "migration" / "exports" / "some-id" / "bagit.zip"
        for {
          _ <- ZIO.foreachDiscard(List(waitingForIngest, exported)) { file =>
                 ZIO.foreachDiscard(file.parent)(Files.createDirectories(_)) *> Files.createFile(file)
               }
          leftover <- StorageTemp.directory("repository-upgrade")
          _        <- Files.createFile(leftover / "downloaded-repository.nq")
          _        <- StorageTemp.deleteAll
          gone     <- Files.notExists(leftover)
          kept     <- Files.exists(waitingForIngest) && Files.exists(exported)
        } yield assertTrue(gone, kept)
      }
    },
    test("deleteAll succeeds in a storage location that does not exist yet") {
      withStorage(_ => StorageTemp.deleteAll.as(assertCompletes))
    },
  )
}
