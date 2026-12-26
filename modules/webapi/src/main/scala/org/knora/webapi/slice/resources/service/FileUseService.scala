/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.service

import zio.*

import java.util.UUID

import dsp.errors.BadRequestException
import org.knora.webapi.messages.v2.responder.valuemessages.FileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.StillImageExternalFileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.ValueContentV2
import org.knora.webapi.responders.IriLocker
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.resources.repo.ResourcesUsingFileQuery
import org.knora.webapi.store.iiif.api.SipiService
import org.knora.webapi.store.triplestore.api.TriplestoreService

final class FileUseService(triplestore: TriplestoreService, sipiService: SipiService) {

  def withSoleUse[A](
    apiRequestId: UUID,
    shortcode: Shortcode,
    resource: ResourceIri,
    contents: Iterable[ValueContentV2],
  )(write: Task[A]): Task[A] =
    storedFilenames(contents).foldRight(write)((filename, next) =>
      IriLocker.runWithIriLock(apiRequestId, filename)(ensureUsable(shortcode, resource, filename) *> next),
    )

  private def storedFilenames(contents: Iterable[ValueContentV2]): List[String] =
    contents.collect {
      case file: FileValueContentV2 if hasStoredFile(file) => file.fileValue.internalFilename
    }.toList.distinct.sorted

  private def hasStoredFile(file: FileValueContentV2): Boolean = file match {
    case _: StillImageExternalFileValueContentV2 => false
    case _                                       => !file.hasPlaceholderAsset
  }

  private def ensureUsable(shortcode: Shortcode, resource: ResourceIri, filename: String): Task[Unit] =
    triplestore.query(ResourcesUsingFileQuery.build(filename)).map(_.getCol("resource")).flatMap {
      case users if users.contains(resource.value) => ZIO.unit
      case users if users.nonEmpty                 =>
        ZIO.fail(
          BadRequestException(
            s"The file '$filename' already belongs to another resource. " +
              "A file can belong to only one resource: upload the file again to use it here.",
          ),
        )
      case _ => ensureNameFromUpload(shortcode, filename)
    }

  private def ensureNameFromUpload(shortcode: Shortcode, filename: String): Task[Unit] =
    ValueContentV2
      .fileInfoFromExternal(Some(filename), shortcode)
      .provideEnvironment(ZEnvironment(sipiService))
      .filterOrFail(_.exists(_.metadata.internalFilename == filename))(
        BadRequestException(
          s"The filename '$filename' is not the internal filename that the upload of the file returned.",
        ),
      )
      .unit
}

object FileUseService {
  val layer = ZLayer.derive[FileUseService]
}
