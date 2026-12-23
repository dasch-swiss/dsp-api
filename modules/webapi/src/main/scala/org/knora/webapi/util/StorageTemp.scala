/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.util

import zio.*
import zio.nio.file.Files
import zio.nio.file.Path

import java.io.IOException

import org.knora.webapi.config.AppConfig

object StorageTemp {

  private val existingRoot: IO[IOException, Path] =
    AppConfig.config(_.storage.tempPath).tap(Files.createDirectories(_))

  def directory(prefix: String): IO[IOException, Path] =
    existingRoot.flatMap(Files.createTempDirectory(_, Some(prefix), Nil))

  def directoryScoped(prefix: String): ZIO[Scope, IOException, Path] =
    existingRoot.flatMap(Files.createTempDirectoryScoped(_, Some(prefix), Nil))

  def fileScoped(prefix: String, suffix: String): ZIO[Scope, IOException, java.nio.file.Path] =
    existingRoot.flatMap(Files.createTempFileInScoped(_, suffix, Some(prefix), Nil)).map(_.toFile.toPath)

  val deleteAll: UIO[Unit] =
    AppConfig.config(_.storage.tempPath).flatMap { root =>
      Files
        .deleteRecursive(root)
        .whenZIO(Files.exists(root))
        .foldCauseZIO(
          ZIO.logErrorCause(s"Could not delete the temp folder $root", _),
          count => ZIO.logInfo(s"Deleted the temp folder $root").when(count.isDefined).unit,
        )
    }
}
