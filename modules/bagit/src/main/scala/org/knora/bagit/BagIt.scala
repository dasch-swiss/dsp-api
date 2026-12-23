/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.bagit

import zio.*
import zio.nio.file.Path

import java.io.IOException
import java.util.zip.ZipFile
import scala.jdk.CollectionConverters.*

import org.knora.bagit.domain.*
import org.knora.bagit.internal.*

object BagIt {

  def create(
    payloadEntries: List[PayloadEntry],
    outputZipPath: Path,
    algorithms: List[ChecksumAlgorithm] = List(ChecksumAlgorithm.SHA512),
    bagInfo: Option[BagInfo] = None,
  ): IO[IOException, Path] =
    BagCreator.createBag(payloadEntries, algorithms, bagInfo, outputZipPath)

  def readAndValidateZip(
    zipPath: Path,
    outputDir: Option[Path] = None,
    limits: ExtractionLimits = ExtractionLimits.default,
  ): ZIO[Scope, IOException | BagItError, (Bag, Path)] =
    for {
      result        <- BagReader.readFromZip(zipPath, limits, outputDir)
      (bag, bagRoot) = result
      _             <- BagValidator.validate(bag, bagRoot)
    } yield (bag, bagRoot)

  def uncompressedSize(zipPath: Path): IO[IOException, Long] =
    ZIO.scoped {
      ZIO
        .fromAutoCloseable(ZIO.attemptBlockingIO(new ZipFile(zipPath.toFile)))
        .flatMap(zip => ZIO.attemptBlockingIO(sumOfSizes(zip.stream().iterator().asScala.map(_.getSize))))
        .flatMap(ZIO.fromEither(_))
    }

  private[bagit] def sumOfSizes(sizes: Iterator[Long]): Either[IOException, Long] =
    sizes.foldLeft[Either[IOException, Long]](Right(0L)) {
      case (Right(sum), size) if size >= 0 && size <= Long.MaxValue - sum => Right(sum + size)
      case _                                                              => Left(new IOException("The zip states an impossible size for its files"))
    }
}
