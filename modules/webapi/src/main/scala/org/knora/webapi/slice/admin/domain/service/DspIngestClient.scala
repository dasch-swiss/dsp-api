/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.service

import swiss.dasch.api.ProjectsEndpointsResponses.AssetInfoResponse as IngestAssetInfoResponse
import swiss.dasch.config.Configuration.Features
import swiss.dasch.domain.AssetInfoService
import swiss.dasch.domain.AssetPlacementService
import swiss.dasch.domain.AssetRef
import swiss.dasch.domain.ProjectService as IngestProjectService
import swiss.dasch.domain.ProjectShortcode
import swiss.dasch.domain.StorageService
import swiss.dasch.infrastructure.IngestExecutor
import zio.Chunk
import zio.Task
import zio.UIO
import zio.ZIO
import zio.ZLayer
import zio.nio.file.Path

import dsp.errors.NotFoundException
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.AssetId

final case class AssetInfoResponse(
  internalFilename: String,
  originalInternalFilename: String,
  originalFilename: String,
  checksumOriginal: String,
  checksumDerivative: String,
  sizeOriginal: Option[Long] = None,
  sizeDerivative: Option[Long] = None,
  width: Option[Int] = None,
  height: Option[Int] = None,
  duration: Option[Double] = None,
  fps: Option[Double] = None,
  internalMimeType: Option[String] = None,
  originalMimeType: Option[String] = None,
)

/** An asset as ingest stores it; `assetId` is the internal filename without its extension. */
final case class IngestAsset(assetId: String, internalFilename: String, originalFilename: String)

trait DspIngestClient {
  def getAssetInfo(shortcode: Shortcode, assetId: AssetId): Task[AssetInfoResponse]

  /** Every asset in the project's folder; empty when the project has no folder. */
  def listAssets(shortcode: Shortcode): Task[Chunk[IngestAsset]]

  def assetsSizeInBytes(shortcode: Shortcode): Task[Long]

  def withAssetFolder[A](shortcode: Shortcode)(use: Option[Path] => Task[A]): Task[A]
  def eraseProject(shortcode: Shortcode): Task[Unit]

  def assetsBaseFolder: UIO[Path]

  def ensureAssetsPlaceable(shortcode: Shortcode, projectIri: ProjectIri): Task[Unit]
  def placeAssets(shortcode: Shortcode, projectIri: ProjectIri, source: Path): Task[Unit]
  def confirmAssets(shortcode: Shortcode, projectIri: ProjectIri): Task[Unit]
  def clearImportMarker(shortcode: Shortcode): Task[Unit]
}

final class DspIngestClientLive(
  assetInfos: AssetInfoService,
  projects: IngestProjectService,
  placement: AssetPlacementService,
  storage: StorageService,
  features: Features,
  executor: IngestExecutor,
) extends DspIngestClient {

  private def ingestShortcode(shortcode: Shortcode): Task[ProjectShortcode] =
    ZIO.fromEither(ProjectShortcode.from(shortcode.value)).mapError(IllegalArgumentException(_))

  def getAssetInfo(shortcode: Shortcode, assetId: AssetId): Task[AssetInfoResponse] =
    for {
      code <- ingestShortcode(shortcode)
      info <- assetInfos
                .findByAssetRef(AssetRef(assetId, code))
                .someOrFail(NotFoundException(s"Asset $assetId not found in project $shortcode"))
      r = IngestAssetInfoResponse.from(info)
    } yield AssetInfoResponse(
      r.internalFilename,
      r.originalInternalFilename,
      r.originalFilename,
      r.checksumOriginal,
      r.checksumDerivative,
      r.sizeOriginal,
      r.sizeDerivative,
      r.width,
      r.height,
      r.duration,
      r.fps,
      r.internalMimeType,
      r.originalMimeType,
    )

  def listAssets(shortcode: Shortcode): Task[Chunk[IngestAsset]] = executor.run {
    ingestShortcode(shortcode).flatMap(
      projects
        .findAssetInfosOfProject(_)
        .map(info => IngestAsset(info.assetRef.id.value, info.derivative.filename.value, info.originalFilename.value))
        .runCollect,
    )
  }

  def assetsSizeInBytes(shortcode: Shortcode): Task[Long] = executor.run {
    ingestShortcode(shortcode).flatMap(projects.sizeInBytes)
  }

  def withAssetFolder[A](shortcode: Shortcode)(use: Option[Path] => Task[A]): Task[A] = executor.run {
    ingestShortcode(shortcode).flatMap(code =>
      executor.withPermit(projects.findProjectWithFiles(code).flatMap(folder => use(folder.map(_.path)))),
    )
  }

  def eraseProject(shortcode: Shortcode): Task[Unit] = executor.run {
    if (features.allowEraseProjects) ingestShortcode(shortcode).flatMap(projects.deleteProject)
    else ZIO.logWarning(s"Not erasing the assets of project $shortcode: allow-erase-projects is off in ingest")
  }

  def assetsBaseFolder: UIO[Path] = storage.getAssetsBaseFolder().map(_.path)

  def ensureAssetsPlaceable(shortcode: Shortcode, projectIri: ProjectIri): Task[Unit] = executor.run {
    ingestShortcode(shortcode).flatMap(placement.ensurePlaceable(_, projectIri.value))
  }

  def placeAssets(shortcode: Shortcode, projectIri: ProjectIri, source: Path): Task[Unit] = executor.run {
    ingestShortcode(shortcode).flatMap(placement.place(_, projectIri.value, source))
  }

  def confirmAssets(shortcode: Shortcode, projectIri: ProjectIri): Task[Unit] = executor.run {
    ingestShortcode(shortcode).flatMap(placement.confirm(_, projectIri.value))
  }

  def clearImportMarker(shortcode: Shortcode): Task[Unit] = executor.run {
    ingestShortcode(shortcode).flatMap(placement.clearMarker)
  }
}

object DspIngestClientLive {
  val layer = ZLayer.derive[DspIngestClientLive]
}
