/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.models.filemodels

import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.v2.responder.valuemessages.*
import org.knora.webapi.slice.admin.domain.model.Authorship
import org.knora.webapi.slice.admin.domain.model.CopyrightHolder
import org.knora.webapi.slice.admin.domain.model.LicenseIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.resources.IiifImageRequestUrl

object FileModelUtil {
  private implicit val stringFormatter: StringFormatter = TestStringFormatter.instance

  def getFileRepresentationClassIri(fileType: FileType): ClassIri = fileType match {
    case FileType.DocumentFile(_, _, _)     => ClassIri.unsafeFrom(OntologyConstants.KnoraBase.DocumentRepresentation)
    case FileType.StillImageFile(_, _)      => ClassIri.unsafeFrom(OntologyConstants.KnoraBase.StillImageRepresentation)
    case FileType.StillImageExternalFile(_) => ClassIri.unsafeFrom(OntologyConstants.KnoraBase.StillImageRepresentation)
    case FileType.StillImageVectorFile      => ClassIri.unsafeFrom(OntologyConstants.KnoraBase.StillImageRepresentation)
    case FileType.MovingImageFile(_, _)     => ClassIri.unsafeFrom(OntologyConstants.KnoraBase.MovingImageRepresentation)
    case FileType.TextFile                  => ClassIri.unsafeFrom(OntologyConstants.KnoraBase.TextRepresentation)
    case FileType.AudioFile                 => ClassIri.unsafeFrom(OntologyConstants.KnoraBase.AudioRepresentation)
    case FileType.ArchiveFile               => ClassIri.unsafeFrom(OntologyConstants.KnoraBase.ArchiveRepresentation)
  }

  def getFileRepresentationPropertyIri(fileType: FileType): PropertyIri = fileType match {
    case FileType.DocumentFile(_, _, _)     => PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasDocumentFileValue)
    case FileType.StillImageFile(_, _)      => PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasStillImageFileValue)
    case FileType.StillImageExternalFile(_) =>
      PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasStillImageFileValue)
    case FileType.StillImageVectorFile  => PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasStillImageFileValue)
    case FileType.MovingImageFile(_, _) => PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasMovingImageFileValue)
    case FileType.TextFile              => PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasTextFileValue)
    case FileType.AudioFile             => PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasAudioFileValue)
    case FileType.ArchiveFile           => PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasArchiveFileValue)
  }

  def getFileValuePropertyName(fileType: FileType): String = fileType match {
    case FileType.DocumentFile(_, _, _)     => "knora-api:hasDocumentFileValue"
    case FileType.StillImageFile(_, _)      => "knora-api:hasStillImageFileValue"
    case FileType.StillImageExternalFile(_) => "knora-api:hasStillImageFileValue"
    case FileType.StillImageVectorFile      => "knora-api:hasStillImageFileValue"
    case FileType.MovingImageFile(_, _)     => "knora-api:hasMovingImageFileValue"
    case FileType.TextFile                  => "knora-api:hasTextFileValue"
    case FileType.AudioFile                 => "knora-api:hasAudioFileValue"
    case FileType.ArchiveFile               => "knora-api:hasArchiveFileValue"
  }

  def getDefaultClassName(fileType: FileType): String = fileType match {
    case FileType.DocumentFile(_, _, _)     => "DocumentRepresentation"
    case FileType.StillImageFile(_, _)      => "StillImageRepresentation"
    case FileType.StillImageExternalFile(_) => "StillImageRepresentation"
    case FileType.StillImageVectorFile      => "StillImageRepresentation"
    case FileType.MovingImageFile(_, _)     => "MovingImageRepresentation"
    case FileType.TextFile                  => "TextRepresentation"
    case FileType.AudioFile                 => "AudioRepresentation"
    case FileType.ArchiveFile               => "ArchiveRepresentation"
  }

  def getFileValueType(fileType: FileType): String = fileType match {
    case FileType.DocumentFile(_, _, _)     => "knora-api:DocumentFileValue"
    case FileType.StillImageFile(_, _)      => "knora-api:StillImageFileValue"
    case FileType.StillImageExternalFile(_) => "knora-api:StillImageExternalFileValue"
    case FileType.StillImageVectorFile      => "knora-api:StillImageVectorFileValue"
    case FileType.MovingImageFile(_, _)     => "knora-api:MovingImageFileValue"
    case FileType.TextFile                  => "knora-api:TextFileValue"
    case FileType.AudioFile                 => "knora-api:AudioFileValue"
    case FileType.ArchiveFile               => "knora-api:ArchiveFileValue"
  }

  def getFileValueTypeIRI(fileType: FileType): SmartIri = fileType match {
    case FileType.DocumentFile(_, _, _)     => OntologyConstants.KnoraApiV2Complex.DocumentFileValue.toSmartIri
    case FileType.StillImageFile(_, _)      => OntologyConstants.KnoraApiV2Complex.StillImageFileValue.toSmartIri
    case FileType.StillImageExternalFile(_) =>
      OntologyConstants.KnoraApiV2Complex.StillImageExternalFileValue.toSmartIri
    case FileType.StillImageVectorFile  => OntologyConstants.KnoraApiV2Complex.StillImageVectorFileValue.toSmartIri
    case FileType.MovingImageFile(_, _) => OntologyConstants.KnoraApiV2Complex.MovingImageFileValue.toSmartIri
    case FileType.TextFile              => OntologyConstants.KnoraApiV2Complex.TextFileValue.toSmartIri
    case FileType.AudioFile             => OntologyConstants.KnoraApiV2Complex.AudioFileValue.toSmartIri
    case FileType.ArchiveFile           => OntologyConstants.KnoraApiV2Complex.AudioFileValue.toSmartIri
  }

  def getFileValueContent(
    fileType: FileType,
    internalFilename: String,
    internalMimeType: Option[String],
    originalFilename: Option[String],
    originalMimeType: Option[String],
    copyrightHolder: Option[CopyrightHolder] = None,
    authorship: Option[List[Authorship]] = None,
    licenseIri: Option[LicenseIri] = None,
    comment: Option[String] = None,
  ): FileValueContentV2 =
    fileType match {
      case FileType.DocumentFile(pageCount, dimX, dimY) =>
        DocumentFileValueContentV2(
          fileValue = FileValueV2(
            internalFilename = internalFilename,
            internalMimeType = internalMimeType.getOrElse("application/pdf"),
            originalFilename = originalFilename,
            originalMimeType = Some(originalMimeType.getOrElse("application/pdf")),
            copyrightHolder = copyrightHolder,
            authorship = authorship,
            licenseIri = licenseIri,
          ),
          pageCount = pageCount,
          dimX = dimX,
          dimY = dimY,
          comment = comment,
        )
      case FileType.StillImageFile(dimX, dimY) =>
        StillImageFileValueContentV2(
          fileValue = FileValueV2(
            internalFilename = internalFilename,
            internalMimeType = internalMimeType.getOrElse("image/jp2"),
            originalFilename = originalFilename,
            originalMimeType = originalMimeType,
            copyrightHolder = copyrightHolder,
            authorship = authorship,
            licenseIri = licenseIri,
          ),
          dimX = dimX,
          dimY = dimY,
          comment = comment,
        )
      case FileType.StillImageExternalFile(externalUrl) =>
        StillImageExternalFileValueContentV2(
          fileValue = FileValueV2(
            internalFilename = internalFilename,
            internalMimeType = internalMimeType.getOrElse("image/jp2"),
            originalFilename = originalFilename,
            originalMimeType = originalMimeType,
            copyrightHolder = copyrightHolder,
            authorship = authorship,
            licenseIri = licenseIri,
          ),
          externalUrl = externalUrl,
          comment = comment,
        )
      case FileType.StillImageVectorFile =>
        StillImageVectorFileValueContentV2(
          fileValue = FileValueV2(
            internalFilename = internalFilename,
            internalMimeType = internalMimeType.getOrElse("image/svg+xml"),
            originalFilename = originalFilename,
            originalMimeType = originalMimeType,
            copyrightHolder = copyrightHolder,
            authorship = authorship,
            licenseIri = licenseIri,
          ),
          comment = comment,
        )
      case FileType.MovingImageFile(_, _) =>
        MovingImageFileValueContentV2(
          fileValue = FileValueV2(
            internalFilename = internalFilename,
            internalMimeType = internalMimeType.get,
            originalFilename = originalFilename,
            originalMimeType = internalMimeType,
            copyrightHolder = copyrightHolder,
            authorship = authorship,
            licenseIri = licenseIri,
          ),
        )
      case FileType.TextFile =>
        TextFileValueContentV2(
          fileValue = FileValueV2(
            internalFilename = internalFilename,
            internalMimeType = internalMimeType.get,
            originalFilename = originalFilename,
            originalMimeType = internalMimeType,
            copyrightHolder = copyrightHolder,
            authorship = authorship,
            licenseIri = licenseIri,
          ),
        )
      case FileType.AudioFile =>
        AudioFileValueContentV2(
          fileValue = FileValueV2(
            internalFilename = internalFilename,
            internalMimeType = internalMimeType.get,
            originalFilename = originalFilename,
            originalMimeType = internalMimeType,
            copyrightHolder = copyrightHolder,
            authorship = authorship,
            licenseIri = licenseIri,
          ),
        )
      case FileType.ArchiveFile =>
        ArchiveFileValueContentV2(
          fileValue = FileValueV2(
            internalFilename = internalFilename,
            internalMimeType = internalMimeType.getOrElse("application/zip"),
            originalFilename = originalFilename,
            originalMimeType = internalMimeType,
            copyrightHolder = copyrightHolder,
            authorship = authorship,
            licenseIri = licenseIri,
          ),
          comment = comment,
        )
    }

  def getJsonLdContext(ontology: String, ontologyIRI: Option[String] = None): String = {
    val ontologies = ontology match {
      case "anything" =>
        FileModelConstants.defaultJsonLdContextMap + ("anything" -> "http://0.0.0.0:3333/ontology/0001/anything/v2#")
      case prefix =>
        ontologyIRI match {
          case Some(iri) => FileModelConstants.defaultJsonLdContextMap + (prefix -> iri)
          case None      => FileModelConstants.defaultJsonLdContextMap
        }
    }
    val lines = ontologies.toList
      .map(x => s"""    "${x._1}": "${x._2}\"""")
      .reduce((a, b) => a + ",\n" + b)
    s"""|"@context" : {
        |$lines
        |  }
        |""".stripMargin
  }
}

/**
 * Constants for use in FileModels.
 */
object FileModelConstants {
  val documentRepresentation    = "DocumentRepresentation"
  val textRepresentation        = "TextRepresentation"
  val stillImageRepresentation  = "StillImageRepresentation"
  val movingImageRepresentation = "MovingImageRepresentation"
  val audioRepresentation       = "AudioRepresentation"
  val archiveRepresentation     = "ArchiveRepresentation"
  val knoraApiPrefix            = "knora-api"
  val anythingShortcode         = "0001"
  val defaultJsonLdContextMap   = Map(
    "rdf"       -> "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
    "knora-api" -> "http://api.knora.org/ontology/knora-api/v2#",
    "rdfs"      -> "http://www.w3.org/2000/01/rdf-schema#",
    "xsd"       -> "http://www.w3.org/2001/XMLSchema#",
  )
}

sealed trait FileType
object FileType {
  case class DocumentFile(
    pageCount: Option[Int] = Some(1),
    dimX: Option[Int] = Some(100),
    dimY: Option[Int] = Some(100),
  ) extends FileType
  case class StillImageFile(dimX: Int = 100, dimY: Int = 100)         extends FileType
  case class StillImageExternalFile(externalUrl: IiifImageRequestUrl) extends FileType
  case object StillImageVectorFile                                    extends FileType
  case class MovingImageFile(dimX: Int = 100, dimY: Int = 100)        extends FileType
  case object TextFile                                                extends FileType
  case object AudioFile                                               extends FileType
  case object ArchiveFile                                             extends FileType
}
