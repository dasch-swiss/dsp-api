/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.iri

import scala.language.strictEquality

import dsp.constants.SalsahGui as SalsahGuiConstants
import org.knora.webapi.messages.OntologyConstants

object KnownIris {

  object Rdf {
    val Property: ExternalIri = ExternalIri.unsafeFrom(OntologyConstants.Rdf.Property)
    val Type: ExternalIri     = ExternalIri.unsafeFrom(OntologyConstants.Rdf.Type)
  }

  object Rdfs {
    val Comment: ExternalIri       = ExternalIri.unsafeFrom(OntologyConstants.Rdfs.Comment)
    val Datatype: ExternalIri      = ExternalIri.unsafeFrom(OntologyConstants.Rdfs.Datatype)
    val Label: ExternalIri         = ExternalIri.unsafeFrom(OntologyConstants.Rdfs.Label)
    val SubClassOf: ExternalIri    = ExternalIri.unsafeFrom(OntologyConstants.Rdfs.SubClassOf)
    val SubPropertyOf: ExternalIri = ExternalIri.unsafeFrom(OntologyConstants.Rdfs.SubPropertyOf)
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
    val DateTimeStamp: ExternalIri = ExternalIri.unsafeFrom(OntologyConstants.Xsd.DateTimeStamp)
    val String: ExternalIri        = ExternalIri.unsafeFrom(OntologyConstants.Xsd.String)
    val Uri: ExternalIri           = ExternalIri.unsafeFrom(OntologyConstants.Xsd.Uri)
  }

  object KnoraBase {
    val Ontology: OntologyIri                 = OntologyIri.unsafeFrom(OntologyConstants.KnoraBase.KnoraBaseOntologyIri)
    val BooleanValue: ClassIri                = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.BooleanValue)
    val LinkValue: ClassIri                   = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.LinkValue)
    val ListValue: ClassIri                   = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.ListValue)
    val Resource: ClassIri                    = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.Resource)
    val StandoffTag: ClassIri                 = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTag)
    val TextValue: ClassIri                   = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.TextValue)
    val Value: ClassIri                       = ClassIri.unsafeFrom(OntologyConstants.KnoraBase.Value)
    val CanBeInstantiated: PropertyIri        = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.CanBeInstantiated)
    val HasDescription: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasDescription)
    val HasFileValue: PropertyIri             = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasFileValue)
    val HasLinkTo: PropertyIri                = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasLinkTo)
    val HasLinkToValue: PropertyIri           = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasLinkToValue)
    val HasValue: PropertyIri                 = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasValue)
    val IsAudioSegmentOf: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsAudioSegmentOf)
    val IsAudioSegmentOfValue: PropertyIri    = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsAudioSegmentOfValue)
    val IsEditable: PropertyIri               = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsEditable)
    val IsPartOf: PropertyIri                 = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsPartOf)
    val IsPartOfValue: PropertyIri            = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsPartOfValue)
    val IsSegmentOf: PropertyIri              = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsSegmentOf)
    val IsSegmentOfValue: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsSegmentOfValue)
    val IsVideoSegmentOf: PropertyIri         = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsVideoSegmentOf)
    val IsVideoSegmentOfValue: PropertyIri    = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.IsVideoSegmentOfValue)
    val ObjectClassConstraint: PropertyIri    = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ObjectClassConstraint)
    val ObjectDatatypeConstraint: PropertyIri =
      PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ObjectDatatypeConstraint)
    val ResourceProperty: PropertyIri              = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.ResourceProperty)
    val StandoffParentClassConstraint: PropertyIri =
      PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffParentClassConstraint)
    val StandoffTagHasInternalReference: PropertyIri =
      PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.StandoffTagHasInternalReference)
    val SubjectClassConstraint: PropertyIri = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.SubjectClassConstraint)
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
}
