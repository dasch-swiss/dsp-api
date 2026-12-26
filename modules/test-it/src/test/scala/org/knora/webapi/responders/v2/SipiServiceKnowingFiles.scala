/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import zio.*

import dsp.errors.NotFoundException
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.AssetId
import org.knora.webapi.store.iiif.api.FileMetadataSipiResponse
import org.knora.webapi.store.iiif.api.SipiService

final class SipiServiceKnowingFiles(filenames: Seq[String]) extends SipiService {

  override def getFileMetadataFromDspIngest(shortcode: Shortcode, assetId: AssetId): Task[FileMetadataSipiResponse] =
    ZIO
      .fromOption(filenames.find(_.startsWith(s"$assetId.")))
      .mapBoth(
        _ => NotFoundException(s"No file for asset $assetId"),
        FileMetadataSipiResponse(_, None, None, "application/octet-stream", None, None, None, None, None),
      )

  override def getTextFileRequest(fileUrl: String, senderName: String): Task[String] = ZIO.dieMessage("not used")
}

object SipiServiceKnowingFiles {
  def layer(filenames: String*): ULayer[SipiService] = ZLayer.succeed(new SipiServiceKnowingFiles(filenames))
}
