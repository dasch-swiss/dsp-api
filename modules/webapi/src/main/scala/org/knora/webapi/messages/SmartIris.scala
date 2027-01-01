/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages

import dsp.constants.SalsahGui as SalsahGuiConstants
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.IRI

object SmartIris {

  private def smartIri(iri: IRI): SmartIri = StringFormatter.getInstanceForConstantOntologies.toSmartIri(iri)

  object Rdf {
    val Object: SmartIri   = smartIri(OntologyConstants.Rdf.Object)
    val Property: SmartIri = smartIri(OntologyConstants.Rdf.Property)
    val Subject: SmartIri  = smartIri(OntologyConstants.Rdf.Subject)
    val Type: SmartIri     = smartIri(OntologyConstants.Rdf.Type)
  }

  object Rdfs {
    val Comment: SmartIri       = smartIri(OntologyConstants.Rdfs.Comment)
    val Datatype: SmartIri      = smartIri(OntologyConstants.Rdfs.Datatype)
    val Label: SmartIri         = smartIri(OntologyConstants.Rdfs.Label)
    val SubClassOf: SmartIri    = smartIri(OntologyConstants.Rdfs.SubClassOf)
    val SubPropertyOf: SmartIri = smartIri(OntologyConstants.Rdfs.SubPropertyOf)
  }

  object Owl {
    val AnnotationProperty: SmartIri = smartIri(OntologyConstants.Owl.AnnotationProperty)
    val Class: SmartIri              = smartIri(OntologyConstants.Owl.Class)
    val DatatypeProperty: SmartIri   = smartIri(OntologyConstants.Owl.DatatypeProperty)
    val EquivalentClass: SmartIri    = smartIri(OntologyConstants.Owl.EquivalentClass)
    val ObjectProperty: SmartIri     = smartIri(OntologyConstants.Owl.ObjectProperty)
    val OnProperty: SmartIri         = smartIri(OntologyConstants.Owl.OnProperty)
    val OneOf: SmartIri              = smartIri(OntologyConstants.Owl.OneOf)
    val TransitiveProperty: SmartIri = smartIri(OntologyConstants.Owl.TransitiveProperty)
  }

  object Xsd {
    val Boolean: SmartIri       = smartIri(OntologyConstants.Xsd.Boolean)
    val DateTime: SmartIri      = smartIri(OntologyConstants.Xsd.DateTime)
    val DateTimeStamp: SmartIri = smartIri(OntologyConstants.Xsd.DateTimeStamp)
    val Integer: SmartIri       = smartIri(OntologyConstants.Xsd.Integer)
    val String: SmartIri        = smartIri(OntologyConstants.Xsd.String)
    val Uri: SmartIri           = smartIri(OntologyConstants.Xsd.Uri)
  }

  object KnoraBase {
    val ArchiveFileValue: SmartIri                = smartIri(OntologyConstants.KnoraBase.ArchiveFileValue)
    val AttachedToProject: SmartIri               = smartIri(OntologyConstants.KnoraBase.AttachedToProject)
    val AttachedToUser: SmartIri                  = smartIri(OntologyConstants.KnoraBase.AttachedToUser)
    val AudioFileValue: SmartIri                  = smartIri(OntologyConstants.KnoraBase.AudioFileValue)
    val BooleanValue: SmartIri                    = smartIri(OntologyConstants.KnoraBase.BooleanValue)
    val CanBeInstantiated: SmartIri               = smartIri(OntologyConstants.KnoraBase.CanBeInstantiated)
    val ColorValue: SmartIri                      = smartIri(OntologyConstants.KnoraBase.ColorValue)
    val CreationDate: SmartIri                    = smartIri(OntologyConstants.KnoraBase.CreationDate)
    val DateValue: SmartIri                       = smartIri(OntologyConstants.KnoraBase.DateValue)
    val DecimalValue: SmartIri                    = smartIri(OntologyConstants.KnoraBase.DecimalValue)
    val DeleteComment: SmartIri                   = smartIri(OntologyConstants.KnoraBase.DeleteComment)
    val DeleteDate: SmartIri                      = smartIri(OntologyConstants.KnoraBase.DeleteDate)
    val DeletedResource: SmartIri                 = smartIri(OntologyConstants.KnoraBase.DeletedResource)
    val DeletedValue: SmartIri                    = smartIri(OntologyConstants.KnoraBase.DeletedValue)
    val DimX: SmartIri                            = smartIri(OntologyConstants.KnoraBase.DimX)
    val DimY: SmartIri                            = smartIri(OntologyConstants.KnoraBase.DimY)
    val DocumentFileValue: SmartIri               = smartIri(OntologyConstants.KnoraBase.DocumentFileValue)
    val ExternalUrl: SmartIri                     = smartIri(OntologyConstants.KnoraBase.ExternalUrl)
    val GeolocationValue: SmartIri                = smartIri(OntologyConstants.KnoraBase.GeolocationValue)
    val GeomValue: SmartIri                       = smartIri(OntologyConstants.KnoraBase.GeomValue)
    val GeonameValue: SmartIri                    = smartIri(OntologyConstants.KnoraBase.GeonameValue)
    val HasAuthorship: SmartIri                   = smartIri(OntologyConstants.KnoraBase.HasAuthorship)
    val HasCopyrightHolder: SmartIri              = smartIri(OntologyConstants.KnoraBase.HasCopyrightHolder)
    val HasDescription: SmartIri                  = smartIri(OntologyConstants.KnoraBase.HasDescription)
    val HasFileValue: SmartIri                    = smartIri(OntologyConstants.KnoraBase.HasFileValue)
    val HasIncomingLinkValue: SmartIri            = smartIri(OntologyConstants.KnoraBase.HasIncomingLinkValue)
    val HasLicense: SmartIri                      = smartIri(OntologyConstants.KnoraBase.HasLicense)
    val HasLinkTo: SmartIri                       = smartIri(OntologyConstants.KnoraBase.HasLinkTo)
    val HasLinkToValue: SmartIri                  = smartIri(OntologyConstants.KnoraBase.HasLinkToValue)
    val HasPermissions: SmartIri                  = smartIri(OntologyConstants.KnoraBase.HasPermissions)
    val HasResourceAuthorship: SmartIri           = smartIri(OntologyConstants.KnoraBase.HasResourceAuthorship)
    val HasRootNode: SmartIri                     = smartIri(OntologyConstants.KnoraBase.HasRootNode)
    val HasStandoffLinkTo: SmartIri               = smartIri(OntologyConstants.KnoraBase.HasStandoffLinkTo)
    val HasStillImageFileValue: SmartIri          = smartIri(OntologyConstants.KnoraBase.HasStillImageFileValue)
    val HasSubListNode: SmartIri                  = smartIri(OntologyConstants.KnoraBase.HasSubListNode)
    val HasTextFileValue: SmartIri                = smartIri(OntologyConstants.KnoraBase.HasTextFileValue)
    val HasTextValueType: SmartIri                = smartIri(OntologyConstants.KnoraBase.HasTextValueType)
    val HasValue: SmartIri                        = smartIri(OntologyConstants.KnoraBase.HasValue)
    val IntValue: SmartIri                        = smartIri(OntologyConstants.KnoraBase.IntValue)
    val InternalFilename: SmartIri                = smartIri(OntologyConstants.KnoraBase.InternalFilename)
    val InternalMimeType: SmartIri                = smartIri(OntologyConstants.KnoraBase.InternalMimeType)
    val IntervalValue: SmartIri                   = smartIri(OntologyConstants.KnoraBase.IntervalValue)
    val IsAudioSegmentOf: SmartIri                = smartIri(OntologyConstants.KnoraBase.IsAudioSegmentOf)
    val IsAudioSegmentOfValue: SmartIri           = smartIri(OntologyConstants.KnoraBase.IsAudioSegmentOfValue)
    val IsDeleted: SmartIri                       = smartIri(OntologyConstants.KnoraBase.IsDeleted)
    val IsEditable: SmartIri                      = smartIri(OntologyConstants.KnoraBase.IsEditable)
    val IsMainResource: SmartIri                  = smartIri(OntologyConstants.KnoraBase.IsMainResource)
    val IsPartOf: SmartIri                        = smartIri(OntologyConstants.KnoraBase.IsPartOf)
    val IsPartOfValue: SmartIri                   = smartIri(OntologyConstants.KnoraBase.IsPartOfValue)
    val IsRegionOfValue: SmartIri                 = smartIri(OntologyConstants.KnoraBase.IsRegionOfValue)
    val IsRegionPreviewOf: SmartIri               = smartIri(OntologyConstants.KnoraBase.IsRegionPreviewOf)
    val IsRootNode: SmartIri                      = smartIri(OntologyConstants.KnoraBase.IsRootNode)
    val IsSegmentOf: SmartIri                     = smartIri(OntologyConstants.KnoraBase.IsSegmentOf)
    val IsSegmentOfValue: SmartIri                = smartIri(OntologyConstants.KnoraBase.IsSegmentOfValue)
    val IsVideoSegmentOf: SmartIri                = smartIri(OntologyConstants.KnoraBase.IsVideoSegmentOf)
    val IsVideoSegmentOfValue: SmartIri           = smartIri(OntologyConstants.KnoraBase.IsVideoSegmentOfValue)
    val KnoraBaseOntologyIri: SmartIri            = smartIri(OntologyConstants.KnoraBase.KnoraBaseOntologyIri)
    val LastModificationDate: SmartIri            = smartIri(OntologyConstants.KnoraBase.LastModificationDate)
    val LinkValue: SmartIri                       = smartIri(OntologyConstants.KnoraBase.LinkValue)
    val ListNode: SmartIri                        = smartIri(OntologyConstants.KnoraBase.ListNode)
    val ListNodeName: SmartIri                    = smartIri(OntologyConstants.KnoraBase.ListNodeName)
    val ListNodePosition: SmartIri                = smartIri(OntologyConstants.KnoraBase.ListNodePosition)
    val ListValue: SmartIri                       = smartIri(OntologyConstants.KnoraBase.ListValue)
    val MovingImageFileValue: SmartIri            = smartIri(OntologyConstants.KnoraBase.MovingImageFileValue)
    val ObjectClassConstraint: SmartIri           = smartIri(OntologyConstants.KnoraBase.ObjectClassConstraint)
    val ObjectDatatypeConstraint: SmartIri        = smartIri(OntologyConstants.KnoraBase.ObjectDatatypeConstraint)
    val OriginalFilename: SmartIri                = smartIri(OntologyConstants.KnoraBase.OriginalFilename)
    val OriginalMimeType: SmartIri                = smartIri(OntologyConstants.KnoraBase.OriginalMimeType)
    val PageCount: SmartIri                       = smartIri(OntologyConstants.KnoraBase.PageCount)
    val PreviousValue: SmartIri                   = smartIri(OntologyConstants.KnoraBase.PreviousValue)
    val Region: SmartIri                          = smartIri(OntologyConstants.KnoraBase.Region)
    val RegionPreviewValue: SmartIri              = smartIri(OntologyConstants.KnoraBase.RegionPreviewValue)
    val Resource: SmartIri                        = smartIri(OntologyConstants.KnoraBase.Resource)
    val ResourceProperty: SmartIri                = smartIri(OntologyConstants.KnoraBase.ResourceProperty)
    val StandoffTag: SmartIri                     = smartIri(OntologyConstants.KnoraBase.StandoffTag)
    val StandoffTagHasEnd: SmartIri               = smartIri(OntologyConstants.KnoraBase.StandoffTagHasEnd)
    val StandoffTagHasEndIndex: SmartIri          = smartIri(OntologyConstants.KnoraBase.StandoffTagHasEndIndex)
    val StandoffTagHasEndParent: SmartIri         = smartIri(OntologyConstants.KnoraBase.StandoffTagHasEndParent)
    val StandoffTagHasInternalReference: SmartIri = smartIri(
      OntologyConstants.KnoraBase.StandoffTagHasInternalReference,
    )
    val StandoffTagHasLink: SmartIri            = smartIri(OntologyConstants.KnoraBase.StandoffTagHasLink)
    val StandoffTagHasOriginalXMLID: SmartIri   = smartIri(OntologyConstants.KnoraBase.StandoffTagHasOriginalXMLID)
    val StandoffTagHasStart: SmartIri           = smartIri(OntologyConstants.KnoraBase.StandoffTagHasStart)
    val StandoffTagHasStartIndex: SmartIri      = smartIri(OntologyConstants.KnoraBase.StandoffTagHasStartIndex)
    val StandoffTagHasStartParent: SmartIri     = smartIri(OntologyConstants.KnoraBase.StandoffTagHasStartParent)
    val StandoffTagHasUUID: SmartIri            = smartIri(OntologyConstants.KnoraBase.StandoffTagHasUUID)
    val StillImageExternalFileValue: SmartIri   = smartIri(OntologyConstants.KnoraBase.StillImageExternalFileValue)
    val StillImageFileValue: SmartIri           = smartIri(OntologyConstants.KnoraBase.StillImageFileValue)
    val StillImageVectorFileValue: SmartIri     = smartIri(OntologyConstants.KnoraBase.StillImageVectorFileValue)
    val SubjectClassConstraint: SmartIri        = smartIri(OntologyConstants.KnoraBase.SubjectClassConstraint)
    val TargetHasOriginalXMLID: SmartIri        = smartIri(OntologyConstants.KnoraBase.TargetHasOriginalXMLID)
    val TextFileValue: SmartIri                 = smartIri(OntologyConstants.KnoraBase.TextFileValue)
    val TextValue: SmartIri                     = smartIri(OntologyConstants.KnoraBase.TextValue)
    val TimeValue: SmartIri                     = smartIri(OntologyConstants.KnoraBase.TimeValue)
    val UriValue: SmartIri                      = smartIri(OntologyConstants.KnoraBase.UriValue)
    val Value: SmartIri                         = smartIri(OntologyConstants.KnoraBase.Value)
    val ValueCreationDate: SmartIri             = smartIri(OntologyConstants.KnoraBase.ValueCreationDate)
    val ValueHasBoolean: SmartIri               = smartIri(OntologyConstants.KnoraBase.ValueHasBoolean)
    val ValueHasCalendar: SmartIri              = smartIri(OntologyConstants.KnoraBase.ValueHasCalendar)
    val ValueHasColor: SmartIri                 = smartIri(OntologyConstants.KnoraBase.ValueHasColor)
    val ValueHasComment: SmartIri               = smartIri(OntologyConstants.KnoraBase.ValueHasComment)
    val ValueHasDecimal: SmartIri               = smartIri(OntologyConstants.KnoraBase.ValueHasDecimal)
    val ValueHasEndJDN: SmartIri                = smartIri(OntologyConstants.KnoraBase.ValueHasEndJDN)
    val ValueHasEndPrecision: SmartIri          = smartIri(OntologyConstants.KnoraBase.ValueHasEndPrecision)
    val ValueHasGeolocation: SmartIri           = smartIri(OntologyConstants.KnoraBase.ValueHasGeolocation)
    val ValueHasGeometry: SmartIri              = smartIri(OntologyConstants.KnoraBase.ValueHasGeometry)
    val ValueHasGeonameCode: SmartIri           = smartIri(OntologyConstants.KnoraBase.ValueHasGeonameCode)
    val ValueHasInteger: SmartIri               = smartIri(OntologyConstants.KnoraBase.ValueHasInteger)
    val ValueHasIntervalEnd: SmartIri           = smartIri(OntologyConstants.KnoraBase.ValueHasIntervalEnd)
    val ValueHasIntervalStart: SmartIri         = smartIri(OntologyConstants.KnoraBase.ValueHasIntervalStart)
    val ValueHasLanguage: SmartIri              = smartIri(OntologyConstants.KnoraBase.ValueHasLanguage)
    val ValueHasListNode: SmartIri              = smartIri(OntologyConstants.KnoraBase.ValueHasListNode)
    val ValueHasMapping: SmartIri               = smartIri(OntologyConstants.KnoraBase.ValueHasMapping)
    val ValueHasMaxStandoffStartIndex: SmartIri = smartIri(OntologyConstants.KnoraBase.ValueHasMaxStandoffStartIndex)
    val ValueHasOrder: SmartIri                 = smartIri(OntologyConstants.KnoraBase.ValueHasOrder)
    val ValueHasRefCount: SmartIri              = smartIri(OntologyConstants.KnoraBase.ValueHasRefCount)
    val ValueHasStandoff: SmartIri              = smartIri(OntologyConstants.KnoraBase.ValueHasStandoff)
    val ValueHasStartJDN: SmartIri              = smartIri(OntologyConstants.KnoraBase.ValueHasStartJDN)
    val ValueHasStartPrecision: SmartIri        = smartIri(OntologyConstants.KnoraBase.ValueHasStartPrecision)
    val ValueHasString: SmartIri                = smartIri(OntologyConstants.KnoraBase.ValueHasString)
    val ValueHasTimeStamp: SmartIri             = smartIri(OntologyConstants.KnoraBase.ValueHasTimeStamp)
    val ValueHasUUID: SmartIri                  = smartIri(OntologyConstants.KnoraBase.ValueHasUUID)
    val ValueHasUri: SmartIri                   = smartIri(OntologyConstants.KnoraBase.ValueHasUri)
    val ValueHasXml: SmartIri                   = smartIri(OntologyConstants.KnoraBase.ValueHasXml)
    val XMLToStandoffMapping: SmartIri          = smartIri(OntologyConstants.KnoraBase.XMLToStandoffMapping)
  }

  object KnoraApiV2Complex {
    val AttachedToProject: SmartIri   = smartIri(OntologyConstants.KnoraApiV2Complex.AttachedToProject)
    val FileValue: SmartIri           = smartIri(OntologyConstants.KnoraApiV2Complex.FileValue)
    val KnoraApiOntologyIri: SmartIri = smartIri(OntologyConstants.KnoraApiV2Complex.KnoraApiOntologyIri)
    val ObjectType: SmartIri          = smartIri(OntologyConstants.KnoraApiV2Complex.ObjectType)
    val Resource: SmartIri            = smartIri(OntologyConstants.KnoraApiV2Complex.Resource)
    val ResourceIcon: SmartIri        = smartIri(OntologyConstants.KnoraApiV2Complex.ResourceIcon)
    val StandoffTag: SmartIri         = smartIri(OntologyConstants.KnoraApiV2Complex.StandoffTag)
    val SubjectType: SmartIri         = smartIri(OntologyConstants.KnoraApiV2Complex.SubjectType)
    val TextValue: SmartIri           = smartIri(OntologyConstants.KnoraApiV2Complex.TextValue)
  }

  object KnoraApiV2Simple {
    val File: SmartIri                = smartIri(OntologyConstants.KnoraApiV2Simple.File)
    val KnoraApiOntologyIri: SmartIri = smartIri(OntologyConstants.KnoraApiV2Simple.KnoraApiOntologyIri)
    val ObjectType: SmartIri          = smartIri(OntologyConstants.KnoraApiV2Simple.ObjectType)
    val Resource: SmartIri            = smartIri(OntologyConstants.KnoraApiV2Simple.Resource)
    val ResourceIcon: SmartIri        = smartIri(OntologyConstants.KnoraApiV2Simple.ResourceIcon)
    val SubjectType: SmartIri         = smartIri(OntologyConstants.KnoraApiV2Simple.SubjectType)
  }

  object Standoff {
    val StandoffFootnoteTag: SmartIri           = smartIri(OntologyConstants.Standoff.StandoffFootnoteTag)
    val StandoffFootnoteTagHasContent: SmartIri = smartIri(OntologyConstants.Standoff.StandoffFootnoteTagHasContent)
  }

  object SalsahGui {
    val GuiAttribute: SmartIri   = smartIri(SalsahGuiConstants.GuiAttribute)
    val GuiElementProp: SmartIri = smartIri(SalsahGuiConstants.GuiElementProp)
    val GuiOrder: SmartIri       = smartIri(SalsahGuiConstants.GuiOrder)

    object External {
      val GuiAttribute: SmartIri   = smartIri(SalsahGuiConstants.External.GuiAttribute)
      val GuiElementProp: SmartIri = smartIri(SalsahGuiConstants.External.GuiElementProp)
    }
  }

  object Fuseki {
    val luceneQueryPredicate: SmartIri = smartIri(OntologyConstants.Fuseki.luceneQueryPredicate)
  }

  object KnoraApi {
    def getSubjectTypePredicate(schema: ApiV2Schema): SmartIri = schema match {
      case ApiV2Simple  => KnoraApiV2Simple.SubjectType
      case ApiV2Complex => KnoraApiV2Complex.SubjectType
    }

    def getObjectTypePredicate(schema: ApiV2Schema): SmartIri = schema match {
      case ApiV2Simple  => KnoraApiV2Simple.ObjectType
      case ApiV2Complex => KnoraApiV2Complex.ObjectType
    }
  }
}
