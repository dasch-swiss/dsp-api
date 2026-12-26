/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common

import org.knora.webapi.config.Sipi
import org.knora.webapi.messages.OntologyConstants.KnoraBase

object FileValueMimeTypes {

  private val vectorImageMimeType = "image/svg+xml"

  def isSupported(config: Sipi, valueClass: String, mimeType: String): Boolean =
    valueClass match {
      case KnoraBase.StillImageFileValue       => config.imageMimeTypes.contains(mimeType)
      case KnoraBase.StillImageVectorFileValue => mimeType == vectorImageMimeType
      case KnoraBase.DocumentFileValue         => config.documentMimeTypes.contains(mimeType)
      case KnoraBase.ArchiveFileValue          => config.archiveMimeTypes.contains(mimeType)
      case KnoraBase.TextFileValue             => config.textMimeTypes.contains(mimeType)
      case KnoraBase.AudioFileValue            => config.audioMimeTypes.contains(mimeType)
      case KnoraBase.MovingImageFileValue      => config.videoMimeTypes.contains(mimeType)
      case _                                   => true
    }
}
