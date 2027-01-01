/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.iri

import scala.language.strictEquality

import dsp.constants.SalsahGui as SalsahGuiConstants
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.messages.OntologyConstants

object KnownIris {

  object Rdf {
    val Object: ExternalIri   = ExternalIri.unsafeFrom(OntologyConstants.Rdf.Object)
    val Property: ExternalIri = ExternalIri.unsafeFrom(OntologyConstants.Rdf.Property)
    val Type: ExternalIri     = ExternalIri.unsafeFrom(OntologyConstants.Rdf.Type)
    val Subject: ExternalIri  = ExternalIri.unsafeFrom(OntologyConstants.Rdf.Subject)
  }

  object Rdfs {
    val Comment: ExternalIri       = ExternalIri.unsafeFrom(OntologyConstants.Rdfs.Comment)
    val Datatype: ExternalIri      = ExternalIri.unsafeFrom(OntologyConstants.Rdfs.Datatype)
    val Label: ExternalIri         = ExternalIri.unsafeFrom(OntologyConstants.Rdfs.Label)
    val SubClassOf: ExternalIri    = ExternalIri.unsafeFrom(OntologyConstants.Rdfs.SubClassOf)
    val SubPropertyOf: ExternalIri = ExternalIri.unsafeFrom(OntologyConstants.Rdfs.SubPropertyOf)
  }

  object Standoff {
    val StandoffFootnoteTag: ClassIri              = ClassIri.unsafeFrom(OntologyConstants.Standoff.StandoffFootnoteTag)
    val StandoffFootnoteTagHasContent: PropertyIri =
      PropertyIri.unsafeFrom(OntologyConstants.Standoff.StandoffFootnoteTagHasContent)
  }

  object Owl {
    val AnnotationProperty: ExternalIri = ExternalIri.unsafeFrom(OntologyConstants.Owl.AnnotationProperty)
    val Class: ExternalIri              = ExternalIri.unsafeFrom(OntologyConstants.Owl.Class)
    val DatatypeProperty: ExternalIri   = ExternalIri.unsafeFrom(OntologyConstants.Owl.DatatypeProperty)
    val EquivalentClass: ExternalIri    = ExternalIri.unsafeFrom(OntologyConstants.Owl.EquivalentClass)
    val NamedIndividual: ExternalIri    = ExternalIri.unsafeFrom(OntologyConstants.Owl.NamedIndividual)
    val ObjectProperty: ExternalIri     = ExternalIri.unsafeFrom(OntologyConstants.Owl.ObjectProperty)
    val OnProperty: ExternalIri         = ExternalIri.unsafeFrom(OntologyConstants.Owl.OnProperty)
    val OneOf: ExternalIri              = ExternalIri.unsafeFrom(OntologyConstants.Owl.OneOf)
    val TransitiveProperty: ExternalIri = ExternalIri.unsafeFrom(OntologyConstants.Owl.TransitiveProperty)
  }

  object Xsd {
    val Boolean: ExternalIri       = ExternalIri.unsafeFrom(OntologyConstants.Xsd.Boolean)
    val DateTime: ExternalIri      = ExternalIri.unsafeFrom(OntologyConstants.Xsd.DateTime)
    val DateTimeStamp: ExternalIri = ExternalIri.unsafeFrom(OntologyConstants.Xsd.DateTimeStamp)
    val Decimal: ExternalIri       = ExternalIri.unsafeFrom(OntologyConstants.Xsd.Decimal)
    val Integer: ExternalIri       = ExternalIri.unsafeFrom(OntologyConstants.Xsd.Integer)
    val String: ExternalIri        = ExternalIri.unsafeFrom(OntologyConstants.Xsd.String)
    val Uri: ExternalIri           = ExternalIri.unsafeFrom(OntologyConstants.Xsd.Uri)
  }

  object KnoraBase {
    val Ontology: OntologyIri                 = OntologyIri.unsafeFrom(OntologyConstants.KnoraBase.KnoraBaseOntologyIri)
    val BooleanValue: ClassIri                = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.BooleanValue)
    val LinkValue: ClassIri                   = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.LinkValue)
    val ListNode: ClassIri                    = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.ListNode)
    val ListValue: ClassIri                   = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.ListValue)
    val Resource: ClassIri                    = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.Resource)
    val StandoffTag: ClassIri                 = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTag)
    val TextValue: ClassIri                   = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.TextValue)
    val Value: ClassIri                       = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.Value)
    val AttachedToProject: PropertyIri        = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.AttachedToProject)
    val CanBeInstantiated: PropertyIri        = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.CanBeInstantiated)
    val CreationDate: PropertyIri             = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.CreationDate)
    val HasDescription: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasDescription)
    val HasFileValue: PropertyIri             = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasFileValue)
    val HasLinkTo: PropertyIri                = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasLinkTo)
    val HasLinkToValue: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasLinkToValue)
    val HasStandoffLinkTo: PropertyIri        = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasStandoffLinkTo)
    val HasStandoffLinkToValue: PropertyIri   = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasStandoffLinkToValue)
    val Region: ClassIri                      = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.Region)
    val RegionPreviewValue: ClassIri          = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.RegionPreviewValue)
    val HasRootNode: PropertyIri              = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasRootNode)
    val HasSubListNode: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasSubListNode)
    val HasValue: PropertyIri                 = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasValue)
    val IsAudioSegmentOf: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsAudioSegmentOf)
    val IsAudioSegmentOfValue: PropertyIri    = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsAudioSegmentOfValue)
    val IsDeleted: PropertyIri                = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsDeleted)
    val IsEditable: PropertyIri               = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsEditable)
    val IsMainResource: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsMainResource)
    val IsPartOf: PropertyIri                 = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsPartOf)
    val IsPartOfValue: PropertyIri            = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsPartOfValue)
    val IsRootNode: PropertyIri               = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsRootNode)
    val IsSegmentOf: PropertyIri              = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsSegmentOf)
    val IsSegmentOfValue: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsSegmentOfValue)
    val IsVideoSegmentOf: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsVideoSegmentOf)
    val IsVideoSegmentOfValue: PropertyIri    = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsVideoSegmentOfValue)
    val ListNodeName: PropertyIri             = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ListNodeName)
    val ListNodePosition: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ListNodePosition)
    val ObjectClassConstraint: PropertyIri    = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ObjectClassConstraint)
    val ObjectDatatypeConstraint: PropertyIri =
      PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ObjectDatatypeConstraint)
    val ResourceProperty: PropertyIri              = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ResourceProperty)
    val StandoffParentClassConstraint: PropertyIri =
      PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffParentClassConstraint)
    val StandoffTagHasEnd: PropertyIri               = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTagHasEnd)
    val StandoffTagHasInternalReference: PropertyIri =
      PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTagHasInternalReference)
    val StandoffTagHasLink: PropertyIri          = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTagHasLink)
    val StandoffTagHasOriginalXMLID: PropertyIri =
      PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTagHasOriginalXMLID)
    val StandoffTagHasStart: PropertyIri     = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTagHasStart)
    val StandoffTagHasEndIndex: PropertyIri  = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTagHasEndIndex)
    val StandoffTagHasEndParent: PropertyIri =
      PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTagHasEndParent)
    val StandoffTagHasUUID: PropertyIri       = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTagHasUUID)
    val XMLToStandoffMapping: ClassIri        = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.XMLToStandoffMapping)
    val StandoffTagHasStartIndex: PropertyIri =
      PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTagHasStartIndex)
    val StandoffTagHasStartParent: PropertyIri =
      PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTagHasStartParent)
    val SubjectClassConstraint: PropertyIri   = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.SubjectClassConstraint)
    val TargetHasOriginalXMLID: PropertyIri   = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.TargetHasOriginalXMLID)
    val ValueCreationDate: PropertyIri        = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueCreationDate)
    val ValueHasBoolean: PropertyIri          = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasBoolean)
    val ValueHasColor: PropertyIri            = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasColor)
    val ValueHasDecimal: PropertyIri          = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasDecimal)
    val ValueHasEndJDN: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasEndJDN)
    val ValueHasGeonameCode: PropertyIri      = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasGeonameCode)
    val ValueHasInteger: PropertyIri          = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasInteger)
    val ValueHasLanguage: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasLanguage)
    val ValueHasListNode: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasListNode)
    val ValueHasStandoff: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasStandoff)
    val ValueHasStartJDN: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasStartJDN)
    val ValueHasString: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasString)
    val ValueHasTimeStamp: PropertyIri        = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasTimeStamp)
    val ValueHasUri: PropertyIri              = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasUri)
    val ValueHasXml: PropertyIri              = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasXml)
    val ArchiveFileValue: ClassIri            = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.ArchiveFileValue)
    val AttachedToUser: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.AttachedToUser)
    val AudioFileValue: ClassIri              = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.AudioFileValue)
    val ColorValue: ClassIri                  = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.ColorValue)
    val DateValue: ClassIri                   = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.DateValue)
    val DecimalValue: ClassIri                = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.DecimalValue)
    val DeleteComment: PropertyIri            = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.DeleteComment)
    val DeleteDate: PropertyIri               = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.DeleteDate)
    val DeletedResource: ClassIri             = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.DeletedResource)
    val DeletedValue: ClassIri                = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.DeletedValue)
    val DimX: PropertyIri                     = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.DimX)
    val DimY: PropertyIri                     = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.DimY)
    val DocumentFileValue: ClassIri           = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.DocumentFileValue)
    val ExternalUrl: PropertyIri              = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ExternalUrl)
    val GeolocationValue: ClassIri            = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.GeolocationValue)
    val GeomValue: ClassIri                   = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.GeomValue)
    val GeonameValue: ClassIri                = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.GeonameValue)
    val HasAuthorship: PropertyIri            = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasAuthorship)
    val HasCopyrightHolder: PropertyIri       = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasCopyrightHolder)
    val HasIncomingLinkValue: PropertyIri     = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasIncomingLinkValue)
    val HasLicense: PropertyIri               = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasLicense)
    val HasPermissions: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasPermissions)
    val HasResourceAuthorship: PropertyIri    = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasResourceAuthorship)
    val HasTextValueType: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasTextValueType)
    val IntValue: ClassIri                    = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.IntValue)
    val InternalFilename: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.InternalFilename)
    val InternalMimeType: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.InternalMimeType)
    val IntervalValue: ClassIri               = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.IntervalValue)
    val IsRegionOfValue: PropertyIri          = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsRegionOfValue)
    val IsRegionPreviewOf: PropertyIri        = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsRegionPreviewOf)
    val LastModificationDate: PropertyIri     = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.LastModificationDate)
    val MovingImageFileValue: ClassIri        = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.MovingImageFileValue)
    val OriginalFilename: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.OriginalFilename)
    val OriginalMimeType: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.OriginalMimeType)
    val PageCount: PropertyIri                = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.PageCount)
    val PreviousValue: PropertyIri            = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.PreviousValue)
    val StillImageExternalFileValue: ClassIri =
      ClassIri.unsafeFrom(OntologyConstants.KnoraBase.StillImageExternalFileValue)
    val StillImageFileValue: ClassIri              = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.StillImageFileValue)
    val StillImageVectorFileValue: ClassIri        = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.StillImageVectorFileValue)
    val TextFileValue: ClassIri                    = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.TextFileValue)
    val TimeValue: ClassIri                        = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.TimeValue)
    val UriValue: ClassIri                         = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.UriValue)
    val ValueHasCalendar: PropertyIri              = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasCalendar)
    val ValueHasComment: PropertyIri               = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasComment)
    val ValueHasEndPrecision: PropertyIri          = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasEndPrecision)
    val ValueHasGeolocation: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasGeolocation)
    val ValueHasGeometry: PropertyIri              = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasGeometry)
    val ValueHasIntervalEnd: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasIntervalEnd)
    val ValueHasIntervalStart: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasIntervalStart)
    val ValueHasMapping: PropertyIri               = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasMapping)
    val ValueHasMaxStandoffStartIndex: PropertyIri =
      PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasMaxStandoffStartIndex)
    val ValueHasOrder: PropertyIri          = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasOrder)
    val ValueHasRefCount: PropertyIri       = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasRefCount)
    val ValueHasStartPrecision: PropertyIri = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasStartPrecision)
    val ValueHasUUID: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ValueHasUUID)
    val HasTextFileValue: PropertyIri       = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasTextFileValue)
    val HasStillImageFileValue: PropertyIri = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasStillImageFileValue)
  }

  object KnoraAdmin {
    val Ontology: OntologyIri = OntologyIri.unsafeFrom(OntologyConstants.KnoraAdmin.KnoraAdminOntologyIri)
  }

  object SalsahGui {
    val Ontology: OntologyIri       = OntologyIri.unsafeFrom(SalsahGuiConstants.SalsahGuiOntologyIri)
    val GuiAttribute: PropertyIri   = PropertyIri.unsafeFrom(SalsahGuiConstants.GuiAttribute)
    val GuiElementProp: PropertyIri = PropertyIri.unsafeFrom(SalsahGuiConstants.GuiElementProp)
    val GuiOrder: PropertyIri       = PropertyIri.unsafeFrom(SalsahGuiConstants.GuiOrder)
  }

  object KnoraApiV2Simple {
    val File: ApiIri     = ApiIri(OntologyConstants.KnoraApiV2Simple.File, ApiV2Simple)
    val Resource: ApiIri = ApiIri(OntologyConstants.KnoraApiV2Simple.Resource, ApiV2Simple)
  }

  object KnoraApiV2Complex {
    val FileValue: ApiIri   = ApiIri(OntologyConstants.KnoraApiV2Complex.FileValue, ApiV2Complex)
    val Resource: ApiIri    = ApiIri(OntologyConstants.KnoraApiV2Complex.Resource, ApiV2Complex)
    val StandoffTag: ApiIri = ApiIri(OntologyConstants.KnoraApiV2Complex.StandoffTag, ApiV2Complex)
    val TextValue: ApiIri   = ApiIri(OntologyConstants.KnoraApiV2Complex.TextValue, ApiV2Complex)
  }

  object Fuseki {
    val LuceneQuery: ExternalIri = ExternalIri.unsafeFrom(OntologyConstants.Fuseki.luceneQueryPredicate)
  }
}
