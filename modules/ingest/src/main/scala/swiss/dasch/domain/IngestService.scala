/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.domain

import eu.timepit.refined.api.Refined
import eu.timepit.refined.types.string.NonEmptyString
import org.apache.commons.io.FilenameUtils
import swiss.dasch.config.Configuration.SipiConfig
import swiss.dasch.domain.Asset.MovingImageAsset
import swiss.dasch.domain.Asset.StillImageAsset
import swiss.dasch.domain.AugmentedPath.AssetFolder
import swiss.dasch.domain.AugmentedPath.AudioDerivativeFile
import swiss.dasch.domain.AugmentedPath.Conversions.given_Conversion_AugmentedPath_Path
import swiss.dasch.domain.AugmentedPath.OrigFile
import swiss.dasch.domain.AugmentedPath.OtherDerivativeFile
import swiss.dasch.domain.AugmentedPath.SvgDerivativeFile
import swiss.dasch.domain.PathOps.fileExtension
import swiss.dasch.domain.SupportedFileType.Audio
import swiss.dasch.domain.SupportedFileType.MovingImage
import swiss.dasch.domain.SupportedFileType.OtherFiles
import swiss.dasch.domain.SupportedFileType.StillImage
import swiss.dasch.domain.SupportedFileType.SvgImage
import zio.IO
import zio.Task
import zio.ZIO
import zio.ZLayer
import zio.nio.file.Files
import zio.nio.file.Path

import java.io.IOException
import scala.language.implicitConversions

trait IngestService {
  def ingestFile(fileToIngest: Path, project: ProjectShortcode): Task[Asset]
}

class IngestServiceLive(
  assetInfo: AssetInfoService,
  movingImageService: MovingImageService,
  otherFilesService: OtherFilesService,
  stillImageService: StillImageService,
  projectService: ProjectService,
  storage: StorageService,
  sipiConfig: SipiConfig,
) extends IngestService {

  def ingestFile(fileToIngest: Path, project: ProjectShortcode): Task[Asset] =
    for {
      _ <- ZIO.logInfo(s"Ingesting file $fileToIngest")
      _ <- ZIO.unlessZIO(FileFilters.isSupported(fileToIngest))(
             ZIO.fail(IngestRejected("unsupported_format", s"File ${fileToIngest.filename} is not a supported file.")),
           )
      ref      <- AssetRef.makeNew(project)
      _        <- projectService.findOrCreateProject(ref.belongsToProject)
      assetDir <- ensureAssetDirectoryExists(ref)
      asset    <- ingestAsset(fileToIngest, assetDir)
                 // onError, not tapError: it also runs when the ingest is interrupted, e.g. while the API drains.
                 .onError(_ => tryCleanup(assetDir).logError.ignore)
                 .mapError {
                   case e: SipiCliError => e.copy(uploadFilename = Some(fileToIngest.filename.toString))
                   case e               => e
                 }
      _ <- ZIO.logInfo(s"Successfully ingesting file $fileToIngest as ${asset.ref}")
    } yield asset

  private def ingestAsset(fileToIngest: Path, assetDir: AssetFolder): ZIO[Any, Throwable, Asset] =
    for {
      original <- createOriginalFileInAssetDir(fileToIngest, assetDir)
      asset    <- ZIO
                 .fromOption(SupportedFileType.fromPath(fileToIngest))
                 .orElseFail(
                   IngestRejected("unsupported_format", s"File ${fileToIngest.filename} has an unsupported file type."),
                 )
                 .flatMap {
                   case StillImage  => handleImageFile(original, assetDir)
                   case MovingImage => handleMovingImageFile(original, assetDir)
                   case Audio       => handleAudioFile(original, assetDir)
                   case SvgImage    => handleSvgFile(original, assetDir)
                   case OtherFiles  => handleOtherFile(original, assetDir)
                 }
      _ <- assetInfo.createAssetInfo(asset).tap(assetInfo.save).logError
      _ <- storage.delete(fileToIngest)
    } yield asset

  private def ensureAssetDirectoryExists(assetRef: AssetRef): IO[IOException, AssetFolder] =
    storage.getAssetFolder(assetRef).tap(storage.createDirectories(_))

  private def createOriginalFileInAssetDir(file: Path, assetDir: AssetFolder) =
    ZIO.logInfo(s"Creating original for $file, ${assetDir.assetRef}") *> {
      val orig             = OrigFile.unsafeFrom(assetDir / s"${assetDir.assetId}.${file.fileExtension}.orig")
      val originalFileName = NonEmptyString.unsafeFrom(file.filename.toString)
      storage.copyFile(file, orig).as(Original(orig, originalFileName))
    }

  private def handleImageFile(original: Original, assetDir: AssetFolder): Task[StillImageAsset] =
    ZIO.logInfo(s"Creating derivative for image $original, ${assetDir.assetRef}") *> {
      for {
        _          <- checkPixelLimit(original)
        derivative <- stillImageService.createDerivative(original.file)
        metadata   <- stillImageService.extractMetadata(original, derivative)
      } yield Asset.makeStillImage(assetDir.assetRef, original, derivative, metadata)
    }

  private def checkPixelLimit(original: Original): Task[Unit] =
    ImageHeaderReader.read(original.file).flatMap {
      case None =>
        sipiConfig.maxImagePixels match {
          case None =>
            ZIO.logInfo(s"Image ${original.originalFilename}: no dimensions in the header, Sipi decides")
          case Some(limit) =>
            ZIO.fail(
              IngestRejected(
                "image_header_unreadable",
                s"The size of ${original.originalFilename} cannot be read from its header; the limit is $limit pixels",
              ),
            )
        }
      case Some(dim) =>
        val pixels = dim.width.value.toLong * dim.height.value.toLong
        ZIO.logInfo(s"Image ${original.originalFilename} has ${dim.width} x ${dim.height} pixels") *>
          ZIO.foreachDiscard(sipiConfig.maxImagePixels.filter(pixels > _)) { limit =>
            ZIO.fail(
              IngestRejected(
                "image_too_large",
                s"${original.originalFilename} has ${dim.width} x ${dim.height} = $pixels pixels; the limit is $limit",
              ),
            )
          }
    }

  private def handleAudioFile(original: Original, assetDir: AssetFolder) =
    ZIO.logInfo(s"Creating derivative for audio $original, ${assetDir.assetRef}") *> {
      val fileExtension = FilenameUtils.getExtension(original.originalFilename.toString)
      val derivative    = AudioDerivativeFile.unsafeFrom(assetDir / s"${assetDir.assetId}.$fileExtension")
      handleAudioAndOtherFile(original, assetDir, derivative)
    }

  private def handleSvgFile(original: Original, assetDir: AssetFolder) =
    ZIO.logInfo(s"Creating derivative for vector image $original, ${assetDir.assetRef}") *> {
      val derivative = SvgDerivativeFile.unsafeFrom(assetDir / s"${assetDir.assetId}.svg")
      for {
        _        <- storage.copyFile(original.file, derivative)
        metadata <- otherFilesService.extractMetadata(original, derivative)
      } yield Asset.makeOther(assetDir.assetRef, original, derivative, metadata)
    }

  private def handleOtherFile(original: Original, assetDir: AssetFolder) =
    ZIO.logInfo(s"Creating derivative for other $original, ${assetDir.assetRef}") *> {
      val fileExtension = FilenameUtils.getExtension(original.originalFilename.toString)
      val derivative    = OtherDerivativeFile.unsafeFrom(assetDir / s"${assetDir.assetId}.$fileExtension")
      handleAudioAndOtherFile(original, assetDir, derivative)
    }

  private def handleAudioAndOtherFile(
    original: Original,
    assetDir: AssetFolder,
    derivative: AudioDerivativeFile | OtherDerivativeFile,
  ) =
    for {
      _        <- storage.copyFile(original.file, derivative)
      metadata <- otherFilesService.extractMetadata(original, derivative)
    } yield Asset.makeOther(assetDir.assetRef, original, derivative, metadata)

  private def handleMovingImageFile(original: Original, assetDir: AssetFolder): Task[MovingImageAsset] =
    ZIO.logInfo(s"Creating derivative for moving image $original, ${assetDir.assetRef}") *> {
      for {
        derivative <- movingImageService.createDerivative(original, assetDir.assetRef)
        meta       <- movingImageService.extractMetadata(original, derivative)
      } yield Asset.makeMovingImageAsset(assetDir.assetRef, original, derivative, meta)
    }

  private def tryCleanup(assetDir: AssetFolder) =
    // remove all files and folders which start with the asset id and remove empty assetDir
    ZIO.logInfo(s"Failed ingest for ${assetDir.assetRef} cleaning up in directory ${assetDir.path}") *>
      StorageService
        .findInPath(assetDir, p => ZIO.succeed(p.filename.toString.startsWith(assetDir.assetId.value)), maxDepth = 1)
        .mapZIO(p => ZIO.ifZIO(Files.isDirectory(p))(storage.deleteRecursive(p).unit, storage.delete(p)))
        .runDrain *> storage.deleteDirectoryIfEmpty(assetDir) *> storage.deleteDirectoryIfEmpty(assetDir.parent.head)
}

object IngestService {
  def ingestFile(fileToIngest: Path, project: ProjectShortcode): ZIO[IngestService, Throwable, Asset] =
    ZIO.serviceWithZIO[IngestService](_.ingestFile(fileToIngest, project))

  def layer = ZLayer.derive[IngestServiceLive]
}
