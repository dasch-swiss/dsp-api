/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3.projects

import zio.*

import dsp.errors.NotFoundException
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.AssetId
import org.knora.webapi.store.iiif.api.FileMetadataSipiResponse
import org.knora.webapi.store.iiif.api.SipiService

/**
 * A [[SipiService]] double for the bulk-import parity E2E test. Both the bulk-import path and the
 * v2 create path fetch file-value metadata through `getFileMetadataFromDspIngest`, so serving a
 * fixed per-asset response makes the file-value triples identical across the two runs without any
 * asset bytes or a running dsp-ingest.
 *
 * The keys are the internal filenames with their extension stripped: `AssetId` forbids a dot,
 * so both write paths pass the stripped id. The IIIF external image carries its URL and needs no
 * fetch, so it has no entry here. An unknown asset fails with [[NotFoundException]], the error type
 * the transformer maps to a "must be pre-ingested" message.
 */
object BulkImportParityFakeSipiService {

  private def response(
    internalFilename: String,
    internalMimeType: String,
    width: Option[Int] = None,
    height: Option[Int] = None,
    duration: Option[BigDecimal] = None,
    fps: Option[BigDecimal] = None,
  ): FileMetadataSipiResponse =
    FileMetadataSipiResponse(
      internalFilename = internalFilename,
      originalFilename = Some(s"original.$internalMimeType".replace('/', '_')),
      originalMimeType = Some(internalMimeType),
      internalMimeType = internalMimeType,
      width = width,
      height = height,
      // The live SipiService hardcodes numpages = None (dsp-ingest does not report a page count), so
      // neither write path ever persists knora-base:pageCount. Keep the fake faithful to that.
      numpages = None,
      duration = duration,
      fps = fps,
    )

  private val metadataByAssetId: Map[String, FileMetadataSipiResponse] = List(
    response("4u6NKBRcL3P-alABlxHHBJg.jpx", "image/jp2", width = Some(100), height = Some(200)),
    response("5v7OLCSdM4Q-bmBCmyIICKh.jpx", "image/jp2", width = Some(100), height = Some(200)),
    response("6w8PMDTeN5R-cnCDnzJJDLi.jpx", "image/jp2", width = Some(100), height = Some(200)),
    response("7x9QNEUfO6S-doDEoAKKEMj.jpx", "image/jp2", width = Some(100), height = Some(200)),
    response("8y1ROFVgP7T-epEFpBLLFNk.jpx", "image/jp2", width = Some(100), height = Some(200)),
    response("3gV7rSuCp9W-hIjKlMnOpQr.svg", "image/svg+xml", width = Some(100), height = Some(200)),
    response(
      "7bQ2mNpXk4R-cDeFgHiJkLm.mp4",
      "video/mp4",
      width = Some(100),
      height = Some(200),
      duration = Some(BigDecimal("10.5")),
      fps = Some(BigDecimal("25")),
    ),
    response("8cR3nOqYl5S-dEfGhIjKlMn.mp3", "audio/mpeg", duration = Some(BigDecimal("10.5"))),
    response("9dS4oPrZm6T-eFgHiJkLmNo.pdf", "application/pdf"),
    response("1eT5pQsAn7U-fGhIjKlMnOp.zip", "application/zip"),
    response("2fU6qRtBo8V-gHiJkLmNoPq.txt", "text/plain"),
  ).map(metadata => metadata.internalFilename.takeWhile(_ != '.') -> metadata).toMap

  private object Impl extends SipiService {

    override def getFileMetadataFromDspIngest(
      shortcode: Shortcode,
      assetId: AssetId,
    ): Task[FileMetadataSipiResponse] =
      ZIO
        .fromOption(metadataByAssetId.get(assetId.value))
        .orElseFail(NotFoundException(s"No fake file metadata for asset '${assetId.value}'"))

    override def getTextFileRequest(fileUrl: String, senderName: String): Task[String] =
      ZIO.fail(NotFoundException(s"getTextFileRequest is not stubbed in the parity test (fileUrl=$fileUrl)"))
  }

  val layer: ULayer[SipiService] = ZLayer.succeed(Impl)
}
