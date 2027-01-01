/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import zio.*
import zio.nio.file.Path

import java.io.IOException
import java.nio.file.Files

trait DiskSpace {
  def usableBytes(path: Path): IO[IOException, Long]

  def onSameDevice(a: Path, b: Path): IO[IOException, Boolean] = {
    def device(path: Path) = Files.getAttribute(path.toFile.toPath, "unix:dev")
    ZIO.attemptBlockingIO(device(a) == device(b))
  }
}

object DiskSpace {

  val ReserveInBytes: Long = 1024L * 1024L * 1024L

  final case class NotEnoughDiskSpace(operation: String, needed: Long, usable: Long)
      extends IOException(
        s"Not enough disk space: the $operation needs up to ${humanSize(needed)}, but only ${humanSize(usable)} are free, " +
          s"of which ${humanSize(ReserveInBytes)} must stay free.",
      )

  def diskFullMessage(operation: String): String =
    s"The disk ran full during the $operation. Make room, for example by deleting exports, and try again."

  extension (diskSpace: DiskSpace) {
    def missingBytes(neededBytes: Long, path: Path): IO[IOException, Long] =
      diskSpace.usableBytes(path).map(usable => neededBytes - (usable - ReserveInBytes))

    def require(operation: String, neededBytes: Long, path: Path): IO[IOException, Long] =
      diskSpace.usableBytes(path).flatMap { usable =>
        val available = usable - ReserveInBytes
        if (neededBytes > available) ZIO.fail(NotEnoughDiskSpace(operation, neededBytes, usable))
        else ZIO.succeed(available)
      }
  }

  def isDiskFull(t: Throwable): Boolean =
    Iterator.iterate(t)(_.getCause).takeWhile(_ != null).take(20).exists {
      case e: IOException =>
        Option(e.getMessage).exists(m => m.contains("No space left on device") || m.contains("Disk quota exceeded"))
      case _ => false
    }

  private[domain] def humanSize(bytes: Long): String =
    List("GiB" -> 30, "MiB" -> 20, "KiB" -> 10).collectFirst {
      case (unit, shift) if bytes >= (1L << shift) =>
        String.format(java.util.Locale.ROOT, "%.1f %s", bytes.toDouble / (1L << shift), unit)
    }.getOrElse(s"$bytes B")

  val layer: ULayer[DiskSpace] =
    ZLayer.succeed(path => ZIO.attemptBlockingIO(Files.getFileStore(path.toFile.toPath).getUsableSpace))
}
