/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.v2.responder.ontologymessages

import org.eclipse.rdf4j.model.vocabulary.OWL
import org.eclipse.rdf4j.model.vocabulary.RDF
import org.eclipse.rdf4j.model.vocabulary.RDFS
import org.eclipse.rdf4j.model.vocabulary.XSD

import org.knora.webapi.*
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex as KA
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.*
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadPropertyInfoV2Builder.makeOwlAnnotationProperty
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadPropertyInfoV2Builder.makeOwlDatatypeProperty
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadPropertyInfoV2Builder.makeOwlObjectProperty
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadPropertyInfoV2Builder.makeRdfProperty
import org.knora.webapi.slice.admin.domain.service.KnoraProjectRepo
import org.knora.webapi.slice.common.domain.LanguageCode.*
import org.knora.webapi.slice.ontology.domain.model.Cardinality
import org.knora.webapi.slice.ontology.domain.model.Cardinality.*

/**
 * Rules for converting `knora-base` (or an ontology based on it) into `knora-api` in the [[ApiV2Complex]] schema.
 * See also [[OntologyConstants.CorrespondingIris]].
 */
object KnoraBaseToApiV2ComplexTransformationRules extends OntologyTransformationRules {
  private implicit val sf: StringFormatter = StringFormatter.getInstanceForConstantOntologies

  override val ontologyMetadata: OntologyMetadataV2 = OntologyMetadataV2(
    ontologyIri = KA.KnoraApiOntologyIri.toSmartIri,
    projectIri = Some(KnoraProjectRepo.builtIn.SystemProject.id),
    label = Some("The knora-api ontology in the complex schema"),
  )

  private val Label = ReadPropertyInfoV2Builder.make(RDFS.LABEL, OWL.DATATYPEPROPERTY)

  private val Result = makeOwlDatatypeProperty(KA.Result, XSD.STRING)
    .withRdfLabel(
      Map(
        DE -> "Ergebnis",
        EN -> "result",
        FR -> "résultat",
        IT -> "risultato",
      ),
    )
    .withRdfCommentEn("Provides a message indicating that an operation was successful")

  private val Error = makeOwlDatatypeProperty(KA.Error, XSD.STRING)
    .withRdfLabelEn("error")
    .withRdfCommentEn("Provides an error message")

  private val CanDo = makeOwlDatatypeProperty(KA.CanDo, XSD.BOOLEAN)
    .withRdfLabelEn("can do")
    .withRdfCommentEn("Indicates whether an operation can be performed")

  private val MayHaveMoreResults = makeOwlDatatypeProperty(KA.MayHaveMoreResults, XSD.BOOLEAN)
    .withRdfLabelEn("May have more results")
    .withRdfCommentEn("Indicates whether more results may be available for a search query")

  private val UserHasPermission = makeOwlDatatypeProperty(KA.UserHasPermission, XSD.STRING)
    .withRdfLabelEn("user has permission")
    .withRdfCommentEn("Provides the requesting user's maximum permission on a resource or value.")

  private val ArkUrl = makeOwlDatatypeProperty(KA.ArkUrl, XSD.ANYURI)
    .withRdfLabelEn("ARK URL")
    .withRdfCommentEn("Provides the ARK URL of a resource or value.")

  private val VersionArkUrl = makeOwlDatatypeProperty(KA.VersionArkUrl, XSD.ANYURI)
    .withRdfLabelEn("version ARK URL")
    .withRdfCommentEn("Provides the ARK URL of a particular version of a resource or value.")

  private val VersionDate = makeOwlDatatypeProperty(KA.VersionDate, XSD.ANYURI)
    .withRdfLabelEn("version date")
    .withRdfCommentEn("Provides the date of a particular version of a resource.")

  private val Author = makeOwlObjectProperty(KA.Author, KA.User)
    .withRdfLabelEn("author")
    .withRdfCommentEn("Specifies the author of a particular version of a resource.")

  private val IsShared = makeOwlDatatypeProperty(KA.IsShared, XSD.BOOLEAN)
    .withRdfLabelEn("is shared")
    .withRdfCommentEn("Indicates whether an ontology can be shared by multiple projects")

  private val IsBuiltIn = makeOwlDatatypeProperty(KA.IsBuiltIn, XSD.BOOLEAN)
    .withRdfLabelEn("is shared")
    .withRdfCommentEn("Indicates whether an ontology is built into Knora")

  private val IsEditable = makeOwlAnnotationProperty(KA.IsEditable, XSD.BOOLEAN)
    .withSubjectType(RDF.PROPERTY)
    .withRdfLabelEn("is editable")
    .withRdfCommentEn("Indicates whether a property's values can be updated via the Knora API.")

  private val IsResourceClass = makeOwlAnnotationProperty(KA.IsResourceClass, XSD.BOOLEAN)
    .withSubjectType(OWL.CLASS)
    .withRdfLabelEn("is resource class")
    .withRdfCommentEn("Indicates whether class is a subclass of Resource.")

  private val IsValueClass = makeOwlAnnotationProperty(KA.IsValueClass, XSD.BOOLEAN)
    .withSubjectType(OWL.CLASS)
    .withRdfLabelEn("is value class")
    .withRdfCommentEn("Indicates whether class is a subclass of Value.")

  private val IsStandoffClass = makeOwlAnnotationProperty(KA.IsStandoffClass, XSD.BOOLEAN)
    .withSubjectType(OWL.CLASS)
    .withRdfLabelEn("is standoff class")
    .withRdfCommentEn("Indicates whether class is a subclass of StandoffTag.")

  private val IsLinkProperty = makeOwlAnnotationProperty(KA.IsLinkProperty, XSD.BOOLEAN)
    .withSubjectType(OWL.OBJECTPROPERTY)
    .withRdfLabelEn("is link property")
    .withRdfCommentEn("Indicates whether a property points to a resource")

  private val IsLinkValueProperty = makeOwlAnnotationProperty(KA.IsLinkValueProperty, XSD.BOOLEAN)
    .withSubjectType(OWL.OBJECTPROPERTY)
    .withRdfLabelEn("is link value property")
    .withRdfCommentEn("Indicates whether a property points to a link value (reification)")

  private val IsInherited = makeOwlAnnotationProperty(KA.IsInherited, XSD.BOOLEAN)
    .withSubjectType(OWL.RESTRICTION)
    .withRdfLabelEn("is inherited")
    .withRdfCommentEn("Indicates whether a cardinality has been inherited from a base class")

  private val NewModificationDate = makeOwlDatatypeProperty(KA.NewModificationDate, XSD.DATETIMESTAMP)
    .withRdfLabelEn("new modification date")
    .withRdfCommentEn("Specifies the new modification date of a resource")

  private val OntologyName = makeOwlDatatypeProperty(KA.OntologyName, XSD.STRING)
    .withRdfLabelEn("ontology name")
    .withRdfCommentEn("Represents the short name of an ontology")

  private val MappingHasName = makeOwlDatatypeProperty(KA.MappingHasName, XSD.STRING)
    .withRdfLabelEn("Name of a mapping (will be part of the mapping's Iri)")
    .withRdfCommentEn("Represents the name of a mapping")

  private val HasIncomingLinkValue = makeOwlObjectProperty(KA.HasIncomingLinkValue, KA.LinkValue)
    .withRdfCommentEn("Indicates that this resource referred to by another resource")
    .withRdfLabel(
      Map(
        DE -> "hat eingehenden Verweis",
        EN -> "has incoming link",
        FR -> "liens entrants",
      ),
    )
    .withSubjectType(KA.Resource)
    .withSubPropertyOf(KA.HasLinkToValue)
    .withIsResourceProp()
    .withIsLinkValueProp()

  private val HasCopyrightHolder = makeOwlDatatypeProperty(KA.HasCopyrightHolder, XSD.STRING)
    .withRdfLabelEn("has copyright holder")
    .withRdfCommentEn("The copyright holder.")
    .withSubjectType(KA.FileValue)

  private val HasAuthorship = makeOwlDatatypeProperty(KA.HasAuthorship, XSD.STRING)
    .withRdfLabelEn("has authorship")
    .withRdfCommentEn("Credit, Moral Rights, Author(s)")
    .withSubjectType(KA.FileValue)

  private val HasLicense = makeOwlObjectProperty(KA.HasLicense, KA.License)
    .withRdfLabelEn("has license")
    .withRdfCommentEn("Specifies the license under which a work can be used.")
    .withSubjectType(KA.FileValue)

  private val HasResourceAuthorship = makeOwlDatatypeProperty(KA.HasResourceAuthorship, XSD.STRING)
    .withRdfLabelEn("has resource authorship")
    .withRdfCommentEn("Credit, Moral Rights, Author(s) of the resource record (data side)")
    .withSubjectType(KA.Resource)

  private val ValueAsString = makeOwlDatatypeProperty(KA.ValueAsString, XSD.STRING)
    .withSubjectType(KA.Value)
    .withRdfCommentEn("A plain string representation of a value")

  private val SubjectType = makeRdfProperty(KA.SubjectType)
    .withRdfLabelEn("Subject type")
    .withRdfCommentEn("Specifies the required type of the subjects of a property")

  private val ObjectType = makeRdfProperty(KA.ObjectType)
    .withRdfLabelEn("Object type")
    .withRdfCommentEn("Specifies the required type of the objects of a property")

  private val TextValueHasMarkup = makeOwlDatatypeProperty(KA.TextValueHasMarkup, XSD.BOOLEAN)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.TextValue)
    .withRdfLabelEn("text value has markup")
    .withRdfCommentEn("True if a text value has markup.")

  private val TextValueHasStandoff = makeOwlObjectProperty(KA.TextValueHasStandoff, KA.StandoffTag)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.TextValue)
    .withRdfLabelEn("text value has standoff")
    .withRdfCommentEn("Standoff markup attached to a text value.")

  private val TextValueHasMaxStandoffStartIndex =
    makeOwlDatatypeProperty(KA.TextValueHasMaxStandoffStartIndex, XSD.INTEGER)
      .withSubPropertyOf(KA.ValueHas)
      .withSubjectType(KA.TextValue)
      .withRdfLabelEn("text value has max standoff start index")
      .withRdfCommentEn("The maximum knora-api:standoffTagHasStartIndex in a text value.")

  private val NextStandoffStartIndex = makeOwlDatatypeProperty(KA.NextStandoffStartIndex, XSD.INTEGER)
    .withRdfLabelEn("next standoff start index")
    .withRdfCommentEn("The next available knora-api:standoffTagHasStartIndex in a sequence of pages of standoff.")

  private val StandoffTagHasStartParentIndex = makeOwlDatatypeProperty(KA.StandoffTagHasStartParentIndex, XSD.INTEGER)
    .withSubjectType(KA.StandoffTag)
    .withRdfLabelEn("standoff tag has start parent index")
    .withRdfCommentEn("The next knora-api:standoffTagHasStartIndex of the start parent tag of a standoff tag.")

  private val StandoffTagHasEndParentIndex = makeOwlDatatypeProperty(KA.StandoffTagHasEndParentIndex, XSD.INTEGER)
    .withSubjectType(KA.StandoffTag)
    .withRdfLabelEn("standoff tag has end parent index")
    .withRdfCommentEn("The next knora-api:standoffTagHasStartIndex of the end parent tag of a standoff tag.")

  private val TextValueHasLanguage = makeOwlDatatypeProperty(KA.TextValueHasLanguage, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.TextValue)
    .withRdfLabelEn("text value has language")
    .withRdfCommentEn("Language code attached to a text value.")

  private val TextValueAsXml = makeOwlDatatypeProperty(KA.TextValueAsXml, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.TextValue)
    .withRdfLabelEn("Text value as XML")
    .withRdfCommentEn("A Text value represented in XML.")

  private val TextValueAsHtml = makeOwlDatatypeProperty(KA.TextValueAsHtml, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.TextValue)
    .withRdfLabelEn("Text value as HTML")
    .withRdfCommentEn("A text value represented in HTML.")

  private val TextValueHasMapping = makeOwlObjectProperty(KA.TextValueHasMapping, KA.XMLToStandoffMapping)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.TextValue)
    .withRdfLabelEn("Text value has mapping")
    .withRdfCommentEn("Indicates the mapping that is used to convert a text value's markup from from XML to standoff.")

  private val DateValueHasStartYear = makeOwlDatatypeProperty(KA.DateValueHasStartYear, XSD.INTEGER)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.DateBase)
    .withRdfLabelEn("Date value has start year")
    .withRdfCommentEn("Represents the start year of a date value.")

  private val DateValueHasEndYear = makeOwlDatatypeProperty(KA.DateValueHasEndYear, XSD.INTEGER)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.DateBase)
    .withRdfLabelEn("Date value has end year")
    .withRdfCommentEn("Represents the end year of a date value.")

  private val DateValueHasStartMonth = makeOwlDatatypeProperty(KA.DateValueHasStartMonth, XSD.INTEGER)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.DateBase)
    .withRdfLabelEn("Date value has start month")
    .withRdfCommentEn("Represents the start month of a date value.")

  private val DateValueHasEndMonth = makeOwlDatatypeProperty(KA.DateValueHasEndMonth, XSD.INTEGER)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.DateBase)
    .withRdfLabelEn("Date value has end month")
    .withRdfCommentEn("Represents the end month of a date value.")

  private val DateValueHasStartDay = makeOwlDatatypeProperty(KA.DateValueHasStartDay, XSD.INTEGER)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.DateBase)
    .withRdfLabelEn("Date value has start day")
    .withRdfCommentEn("Represents the start day of a date value.")

  private val DateValueHasEndDay = makeOwlDatatypeProperty(KA.DateValueHasEndDay, XSD.INTEGER)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.DateBase)
    .withRdfLabelEn("Date value has end day")
    .withRdfCommentEn("Represents the end day of a date value.")

  private val DateValueHasStartEra = makeOwlDatatypeProperty(KA.DateValueHasStartEra, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.DateBase)
    .withRdfLabelEn("Date value has start era")
    .withRdfCommentEn("Represents the start era of a date value.")

  private val DateValueHasEndEra = makeOwlDatatypeProperty(KA.DateValueHasEndEra, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.DateBase)
    .withRdfLabelEn("Date value has end era")
    .withRdfCommentEn("Represents the end era of a date value.")

  private val DateValueHasCalendar = makeOwlDatatypeProperty(KA.DateValueHasCalendar, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.DateBase)
    .withRdfLabelEn("Date value has calendar")
    .withRdfCommentEn("Represents the calendar of a date value.")

  private val LinkValueHasSource = makeOwlObjectProperty(KA.LinkValueHasSource, KA.Resource)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.LinkValue)
    .withRdfLabelEn("Link value has source")
    .withRdfCommentEn("Represents the source resource of a link value.")

  private val LinkValueHasSourceIri = makeOwlDatatypeProperty(KA.LinkValueHasSourceIri, XSD.ANYURI)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.LinkValue)
    .withRdfLabelEn("Link value has source IRI")
    .withRdfCommentEn("Represents the IRI of the source resource of a link value.")

  private val LinkValueHasTarget = makeOwlObjectProperty(KA.LinkValueHasTarget, KA.Resource)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.LinkValue)
    .withRdfLabelEn("Link value has target")
    .withRdfCommentEn("Represents the target resource of a link value.")

  private val LinkValueHasTargetIri = makeOwlDatatypeProperty(KA.LinkValueHasTargetIri, XSD.ANYURI)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.LinkValue)
    .withRdfLabelEn("Link value has target IRI")
    .withRdfCommentEn("Represents the IRI of the target resource of a link value.")

  private val IntValueAsInt = makeOwlDatatypeProperty(KA.IntValueAsInt, XSD.INTEGER)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.IntBase)
    .withRdfLabelEn("Integer value as integer")
    .withRdfCommentEn("Represents the literal integer value of an IntValue.")

  private val DecimalValueAsDecimal = makeOwlDatatypeProperty(KA.DecimalValueAsDecimal, XSD.DECIMAL)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.DecimalBase)
    .withRdfLabelEn("Decimal value as decimal")
    .withRdfCommentEn("Represents the literal decimal value of a DecimalValue.")

  private val IntervalValueHasStart = makeOwlDatatypeProperty(KA.IntervalValueHasStart, XSD.DECIMAL)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.IntervalBase)
    .withRdfLabelEn("interval value has start")
    .withRdfCommentEn("Represents the start position of an interval.")

  private val IntervalValueHasEnd = makeOwlDatatypeProperty(KA.IntervalValueHasEnd, XSD.DECIMAL)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.IntervalBase)
    .withRdfLabelEn("interval value has end")
    .withRdfCommentEn("Represents the end position of an interval.")

  private val BooleanValueAsBoolean = makeOwlDatatypeProperty(KA.BooleanValueAsBoolean, XSD.BOOLEAN)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.BooleanBase)
    .withRdfLabelEn("Boolean value as decimal")
    .withRdfCommentEn("Represents the literal boolean value of a BooleanValue.")

  private val GeometryValueAsGeometry = makeOwlDatatypeProperty(KA.GeometryValueAsGeometry, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.GeomValue)
    .withRdfLabelEn("Geometry value as JSON")
    .withRdfCommentEn("Represents a 2D geometry value as JSON.")

  private val ListValueAsListNode = makeOwlObjectProperty(KA.ListValueAsListNode, KA.ListNode)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.ListValue)
    .withRdfLabelEn("Hierarchical list value as list node")
    .withRdfCommentEn("Represents a reference to a hierarchical list node.")

  private val ColorValueAsColor = makeOwlDatatypeProperty(KA.ColorValueAsColor, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.ColorBase)
    .withRdfLabelEn("Color value as color")
    .withRdfCommentEn("Represents the literal RGB value of a ColorValue.")

  private val UriValueAsUri = makeOwlDatatypeProperty(KA.UriValueAsUri, XSD.ANYURI)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.UriBase)
    .withRdfLabelEn("URI value as URI")
    .withRdfCommentEn("Represents the literal URI value of a UriValue.")

  private val GeonameValueAsGeonameCode = makeOwlDatatypeProperty(KA.GeonameValueAsGeonameCode, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.GeonameValue)
    .withRdfLabelEn("Geoname value as Geoname code")
    .withRdfCommentEn("Represents the literal Geoname code of a GeonameValue.")

  private val GeolocationValueAsGeolocation = makeOwlDatatypeProperty(KA.GeolocationValueAsGeolocation, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.GeolocationValue)
    .withRdfLabelEn("Geolocation value as geolocation")
    .withRdfCommentEn(
      "Represents the literal geolocation of a GeolocationValue as an OGC GeoSPARQL wktLiteral: a coordinate reference system definition IRI in angle brackets, whitespace, then a WKT geometry. " +
        "A third ordinate (POINT Z) is the elevation in metres above mean sea level (vertical CRS EPSG:5714, http://www.opengis.net/def/crs/EPSG/0/5714), whatever the horizontal coordinate reference system; it is not a height above the ellipsoid.",
    )

  private val GeolocationValueHasCrs = makeOwlDatatypeProperty(KA.GeolocationValueHasCrs, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.GeolocationValue)
    .withRdfLabelEn("geolocation value has CRS")
    .withRdfCommentEn("The definition IRI of the geolocation's coordinate reference system (computed on read).")

  private val GeolocationValueHasShape = makeOwlDatatypeProperty(KA.GeolocationValueHasShape, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.GeolocationValue)
    .withRdfLabelEn("geolocation value has shape")
    .withRdfCommentEn(
      "The geolocation's geometry shape, e.g. 'Point' (computed on read), so that a client need not parse the literal to determine it.",
    )

  private val GeolocationValueHasCoordinates = makeOwlDatatypeProperty(KA.GeolocationValueHasCoordinates, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.GeolocationValue)
    .withRdfLabelEn("geolocation value has coordinates")
    .withRdfCommentEn(
      "The geolocation's bare coordinates, without the CRS prefix or geometry wrapper (computed on read).",
    )

  private val GeolocationValueHasVerticalCrs = makeOwlDatatypeProperty(KA.GeolocationValueHasVerticalCrs, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.GeolocationValue)
    .withRdfLabelEn("geolocation value has vertical CRS")
    .withRdfCommentEn(
      "The definition IRI of the vertical coordinate reference system of the geolocation's elevation, always http://www.opengis.net/def/crs/EPSG/0/5714, metres above mean sea level (computed on read, present only when the value has an elevation).",
    )

  private val FileValueAsUrl = makeOwlDatatypeProperty(KA.FileValueAsUrl, XSD.ANYURI)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.FileValue)
    .withRdfLabelEn("File value as URL")
    .withRdfCommentEn("The URL at which the file can be accessed.")

  private val FileValueHasFilename = makeOwlDatatypeProperty(KA.FileValueHasFilename, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.FileValue)
    .withRdfLabelEn("File value has filename")
    .withRdfCommentEn("The name of the file that a file value represents.")

  private val StillImageFileValueHasDimX = makeOwlDatatypeProperty(KA.StillImageFileValueHasDimX, XSD.INTEGER)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.StillImageFileValue)
    .withRdfLabelEn("Still image file value has X dimension")
    .withRdfCommentEn(
      "The native width in pixels of the stored image file. A user may be served a smaller image, so do not " +
        "size requests, tiles or regions from it: take the served size from the info.json of the service " +
        "that knora-api:stillImageFileValueHasIIIFImageService names, when present.",
    )

  private val StillImageFileValueHasDimY = makeOwlDatatypeProperty(KA.StillImageFileValueHasDimY, XSD.INTEGER)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.StillImageFileValue)
    .withRdfLabelEn("Still image file value has Y dimension")
    .withRdfCommentEn(
      "The native height in pixels of the stored image file. A user may be served a smaller image, so do not " +
        "size requests, tiles or regions from it: take the served size from the info.json of the service " +
        "that knora-api:stillImageFileValueHasIIIFImageService names, when present.",
    )

  private val StillImageFileValueHasIIIFBaseUrl =
    makeOwlDatatypeProperty(KA.StillImageFileValueHasIIIFBaseUrl, XSD.ANYURI)
      .withSubPropertyOf(KA.ValueHas)
      .withSubjectType(KA.StillImageFileValue)
      .withRdfLabelEn("Still image file value has IIIF base URL")
      .withRdfCommentEn(
        "The IIIF base URL of a still image file value. For images stored in DSP, " +
          "use knora-api:stillImageFileValueHasIIIFImageService instead.",
      )

  private val StillImageFileValueHasIIIFImageService =
    makeOwlDatatypeProperty(KA.StillImageFileValueHasIIIFImageService, XSD.ANYURI)
      .withSubPropertyOf(KA.ValueHas)
      .withSubjectType(KA.StillImageFileValue)
      .withRdfLabelEn("Still image file value has IIIF image service")
      .withRdfCommentEn(
        "The id of the IIIF Image API service that serves this still image file. " +
          "Append /info.json to read the sizes the service offers to the requesting user. " +
          "The id names the service; it does not grant access to the image.",
      )

  private val StillImageFileValueHasExternalUrl =
    makeOwlDatatypeProperty(KA.StillImageFileValueHasExternalUrl, XSD.ANYURI)
      .withSubPropertyOf(KA.ValueHas)
      .withSubjectType(KA.StillImageExternalFileValue)
      .withRdfLabelEn("External Url to the image")
      .withRdfCommentEn("External Url to the image")

  // knora-base declares externalUrl as xsd:string because all stored data uses plain string literals.
  // Storing xsd:anyURI would require a migration of every existing value in the database. As an accepted
  // compromise, the API keeps xsd:anyURI, and this definition overrides the one derived from knora-base.
  private val ExternalUrl =
    makeOwlDatatypeProperty(KA.ExternalUrl, XSD.ANYURI)
      .withSubPropertyOf(KA.ValueHas)
      .withSubjectType(KA.StillImageExternalFileValue)
      .withRdfLabelEn("external URL")

  // Runtime (computed-on-read) fields of a region preview value. They are declared here as knora-api-only
  // properties (never stored in knora-base), so a read instance validates against the served ontology.
  private val HasPreviewUrl = makeOwlDatatypeProperty(KA.HasPreviewUrl, XSD.ANYURI)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.RegionPreviewValue)
    .withRdfLabelEn("has region preview URL")
    .withRdfCommentEn("IIIF URL of the region's bounding-box crop image (computed on read; any geometry).")

  private val HasThumbnailUrl = makeOwlDatatypeProperty(KA.HasThumbnailUrl, XSD.ANYURI)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.RegionPreviewValue)
    .withRdfLabelEn("has region preview thumbnail URL")
    .withRdfCommentEn("IIIF URL of the full-page thumbnail the region is on (computed on read).")

  private val HasHighlightBoxX = makeOwlDatatypeProperty(KA.HasHighlightBoxX, XSD.DECIMAL)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.RegionPreviewValue)
    .withRdfLabelEn("has region preview highlight box X")
    .withRdfCommentEn("X percentage (0..100) of the region's bounding box (computed on read; any geometry).")

  private val HasHighlightBoxY = makeOwlDatatypeProperty(KA.HasHighlightBoxY, XSD.DECIMAL)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.RegionPreviewValue)
    .withRdfLabelEn("has region preview highlight box Y")
    .withRdfCommentEn("Y percentage (0..100) of the region's bounding box (computed on read; any geometry).")

  private val HasHighlightBoxW = makeOwlDatatypeProperty(KA.HasHighlightBoxW, XSD.DECIMAL)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.RegionPreviewValue)
    .withRdfLabelEn("has region preview highlight box width")
    .withRdfCommentEn("Width percentage (0..100) of the region's bounding box (computed on read; any geometry).")

  private val HasHighlightBoxH = makeOwlDatatypeProperty(KA.HasHighlightBoxH, XSD.DECIMAL)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.RegionPreviewValue)
    .withRdfLabelEn("has region preview highlight box height")
    .withRdfCommentEn("Height percentage (0..100) of the region's bounding box (computed on read; any geometry).")

  private val HasPreviewColor = makeOwlDatatypeProperty(KA.HasPreviewColor, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.RegionPreviewValue)
    .withRdfLabelEn("has region preview color")
    .withRdfCommentEn("The region's color (its knora-base:hasColor, computed on read; geometry-independent).")

  private val HasFullImage = makeOwlObjectProperty(KA.HasFullImage, KA.Resource)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.RegionPreviewValue)
    .withRdfLabelEn("has region preview full image")
    .withRdfCommentEn("The still image resource the region is part of (computed on read).")

  // Legal metadata of the full image, dedicated to the region preview value. Unlike FileValue's
  // hasCopyrightHolder/hasAuthorship/hasLicense (which describe the subject file value), these state the
  // legal metadata of the linked still image the preview points at. Cardinalities mirror StillImageFileValue's
  // (copyright holder / license max 1, authorship unbounded).
  private val HasFullImageCopyrightHolder = makeOwlDatatypeProperty(KA.HasFullImageCopyrightHolder, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.RegionPreviewValue)
    .withRdfLabelEn("has full image copyright holder")
    .withRdfCommentEn("The copyright holder of the still image the region is part of (computed on read).")

  private val HasFullImageAuthorship = makeOwlDatatypeProperty(KA.HasFullImageAuthorship, XSD.STRING)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.RegionPreviewValue)
    .withRdfLabelEn("has full image authorship")
    .withRdfCommentEn("The authorship of the still image the region is part of (computed on read).")

  private val HasFullImageLicense = makeOwlObjectProperty(KA.HasFullImageLicense, KA.License)
    .withSubPropertyOf(KA.ValueHas)
    .withSubjectType(KA.RegionPreviewValue)
    .withRdfLabelEn("has full image license")
    .withRdfCommentEn("The license of the still image the region is part of (computed on read).")

  // All computed fields except the legal metadata are ExactlyOne, because knora-base:Region requires them:
  // hasGeometry (min 1) => bounding-box crop URL + highlight box; isRegionOf/isRegionOfValue (1) => the still
  // image always resolves => thumbnail URL + full-image reference; hasColor (1) => the region colour. So on a
  // complex-schema read they are always present. Only the still image's legal metadata stays optional, because
  // it is optional on the file value itself (copyright holder / license 0..1, authorship 0..n).
  private val RegionPreviewValueCardinalities = Map(
    KA.HasPreviewUrl               -> ExactlyOne,
    KA.HasThumbnailUrl             -> ExactlyOne,
    KA.HasHighlightBoxX            -> ExactlyOne,
    KA.HasHighlightBoxY            -> ExactlyOne,
    KA.HasHighlightBoxW            -> ExactlyOne,
    KA.HasHighlightBoxH            -> ExactlyOne,
    KA.HasPreviewColor             -> ExactlyOne,
    KA.HasFullImage                -> ExactlyOne,
    KA.HasFullImageCopyrightHolder -> ZeroOrOne,
    KA.HasFullImageAuthorship      -> Unbounded,
    KA.HasFullImageLicense         -> ZeroOrOne,
  )

  private val ResourceCardinalities = Map(
    KA.HasIncomingLinkValue -> Unbounded,
    KA.ArkUrl               -> ExactlyOne,
    KA.VersionArkUrl        -> ExactlyOne,
    KA.VersionDate          -> ZeroOrOne,
    KA.UserHasPermission    -> ExactlyOne,
    KA.IsDeleted            -> ZeroOrOne,
  )

  private val DateBaseCardinalities = Map(
    KA.DateValueHasStartYear  -> ExactlyOne,
    KA.DateValueHasEndYear    -> ExactlyOne,
    KA.DateValueHasStartMonth -> ZeroOrOne,
    KA.DateValueHasEndMonth   -> ZeroOrOne,
    KA.DateValueHasStartDay   -> ZeroOrOne,
    KA.DateValueHasEndDay     -> ZeroOrOne,
    KA.DateValueHasStartEra   -> ExactlyOne,
    KA.DateValueHasEndEra     -> ExactlyOne,
    KA.DateValueHasCalendar   -> ExactlyOne,
  )

  private val UriBaseCardinalities = Map(
    KA.UriValueAsUri -> ExactlyOne,
  )

  private val BooleanBaseCardinalities = Map(
    KA.BooleanValueAsBoolean -> ExactlyOne,
  )

  private val IntBaseCardinalities = Map(
    KA.IntValueAsInt -> ExactlyOne,
  )

  private val DecimalBaseCardinalities = Map(
    KA.DecimalValueAsDecimal -> ExactlyOne,
  )

  private val IntervalBaseCardinalities = Map(
    KA.IntervalValueHasStart -> ExactlyOne,
    KA.IntervalValueHasEnd   -> ExactlyOne,
  )

  private val ColorBaseCardinalities = Map(
    KA.ColorValueAsColor -> ExactlyOne,
  )

  private val ValueCardinalities = Map(
    KA.ValueAsString     -> ZeroOrOne,
    KA.HasPermissions    -> ExactlyOne,
    KA.UserHasPermission -> ExactlyOne,
    KA.ArkUrl            -> ExactlyOne,
    KA.VersionArkUrl     -> ExactlyOne,
    KA.IsDeleted         -> ZeroOrOne,
    KA.ValueHasUUID      -> ExactlyOne,
  )

  private val TextValueCardinalities = Map(
    KA.TextValueHasStandoff              -> Unbounded,
    KA.TextValueHasMarkup                -> ZeroOrOne,
    KA.TextValueHasLanguage              -> ZeroOrOne,
    KA.TextValueAsXml                    -> ZeroOrOne,
    KA.TextValueAsHtml                   -> ZeroOrOne,
    KA.TextValueHasMapping               -> ZeroOrOne,
    KA.TextValueHasMaxStandoffStartIndex -> ZeroOrOne,
  )

  private val StandoffTagCardinalities = Map(
    KA.StandoffTagHasStartParentIndex -> ZeroOrOne,
    KA.StandoffTagHasEndParentIndex   -> ZeroOrOne,
  )

  private val LinkValueCardinalities = Map(
    KA.LinkValueHasSource    -> ZeroOrOne,
    KA.LinkValueHasTarget    -> ZeroOrOne,
    KA.LinkValueHasSourceIri -> ZeroOrOne,
    KA.LinkValueHasTargetIri -> ZeroOrOne,
  )

  private val GeomValueCardinalities = Map(
    KA.GeometryValueAsGeometry -> ExactlyOne,
  )

  private val ListValueCardinalities = Map(
    KA.ListValueAsListNode -> ExactlyOne,
  )

  private val GeonameValueCardinalities = Map(
    KA.GeonameValueAsGeonameCode -> ExactlyOne,
  )

  // Only the literal is required: a create request supplies it alone, and the four derived fields are
  // read-only projections the server computes. Declaring them ExactlyOne compiles and passes unit tests,
  // and fails InstanceChecker validation.
  private val GeolocationValueCardinalities = Map(
    KA.GeolocationValueAsGeolocation  -> ExactlyOne,
    KA.GeolocationValueHasCrs         -> ZeroOrOne,
    KA.GeolocationValueHasShape       -> ZeroOrOne,
    KA.GeolocationValueHasCoordinates -> ZeroOrOne,
    KA.GeolocationValueHasVerticalCrs -> ZeroOrOne,
  )

  private val FileValueCardinalities = Map(
    KA.FileValueAsUrl       -> ExactlyOne,
    KA.FileValueHasFilename -> ExactlyOne,
  )

  private val StillImageFileValueCardinalities = Map(
    KA.StillImageFileValueHasDimX        -> ExactlyOne,
    KA.StillImageFileValueHasDimY        -> ExactlyOne,
    KA.StillImageFileValueHasIIIFBaseUrl -> ExactlyOne,
    // ZeroOrOne: placeholder file values have no image service.
    KA.StillImageFileValueHasIIIFImageService -> ZeroOrOne,
  )

  private val StillImageExternalFileValueCardinalities = Map(
    KA.StillImageFileValueHasIIIFBaseUrl -> ExactlyOne,
    KA.StillImageFileValueHasExternalUrl -> ExactlyOne,
  )

  // No additional properties beyond inherited FileValue cardinalities — SVG has no IIIF dimensions or external URL.
  private val StillImageVectorFileValueCardinalities = Map.empty[IRI, Cardinality]

  /**
   * Properties to remove from `knora-base` before converting it to the [[ApiV2Complex]] schema.
   * See also [[OntologyConstants.CorrespondingIris]].
   */
  override val internalPropertiesToRemove: Set[SmartIri] = Set(
    RDF.SUBJECT.toString,
    RDF.PREDICATE.toString,
    RDF.OBJECT.toString,
    OntologyConstants.KnoraBase.OntologyVersion,
    OntologyConstants.KnoraBase.ObjectCannotBeMarkedAsDeleted,
    OntologyConstants.KnoraBase.ObjectDatatypeConstraint,
    OntologyConstants.KnoraBase.ObjectClassConstraint,
    OntologyConstants.KnoraBase.SubjectClassConstraint,
    OntologyConstants.KnoraBase.StandoffParentClassConstraint,
    OntologyConstants.KnoraBase.TargetHasOriginalXMLID,
    OntologyConstants.KnoraBase.ValueHasStandoff,
    OntologyConstants.KnoraBase.ValueHasLanguage,
    OntologyConstants.KnoraBase.ValueHasMapping,
    OntologyConstants.KnoraBase.ValueHasXml,
    OntologyConstants.KnoraBase.HasMappingElement,
    OntologyConstants.KnoraBase.MappingHasStandoffClass,
    OntologyConstants.KnoraBase.MappingHasStandoffProperty,
    OntologyConstants.KnoraBase.MappingHasXMLClass,
    OntologyConstants.KnoraBase.MappingHasXMLNamespace,
    OntologyConstants.KnoraBase.MappingHasXMLTagname,
    OntologyConstants.KnoraBase.MappingHasXMLAttribute,
    OntologyConstants.KnoraBase.MappingHasXMLAttributename,
    OntologyConstants.KnoraBase.MappingHasDefaultXSLTransformation,
    OntologyConstants.KnoraBase.MappingHasStandoffDataTypeClass,
    OntologyConstants.KnoraBase.MappingElementRequiresSeparator,
    OntologyConstants.KnoraBase.IsRootNode,
    OntologyConstants.KnoraBase.HasRootNode,
    OntologyConstants.KnoraBase.HasSubListNode,
    OntologyConstants.KnoraBase.ListNodeName,
    OntologyConstants.KnoraBase.ListNodePosition,
    OntologyConstants.KnoraBase.ValueHasMapping,
    OntologyConstants.KnoraBase.ValueHasMaxStandoffStartIndex,
    OntologyConstants.KnoraBase.ValueHasCalendar,
    OntologyConstants.KnoraBase.ValueHasColor,
    OntologyConstants.KnoraBase.ValueHasStartJDN,
    OntologyConstants.KnoraBase.ValueHasEndJDN,
    OntologyConstants.KnoraBase.ValueHasStartPrecision,
    OntologyConstants.KnoraBase.ValueHasEndPrecision,
    OntologyConstants.KnoraBase.ValueHasDecimal,
    OntologyConstants.KnoraBase.ValueHasGeometry,
    OntologyConstants.KnoraBase.ValueHasGeonameCode,
    OntologyConstants.KnoraBase.ValueHasGeolocation,
    OntologyConstants.KnoraBase.ValueHasInteger,
    OntologyConstants.KnoraBase.ValueHasBoolean,
    OntologyConstants.KnoraBase.ValueHasUri,
    OntologyConstants.KnoraBase.ValueHasIntervalStart,
    OntologyConstants.KnoraBase.ValueHasIntervalEnd,
    OntologyConstants.KnoraBase.ValueHasListNode,
    OntologyConstants.KnoraBase.Duration,
    OntologyConstants.KnoraBase.DimX,
    OntologyConstants.KnoraBase.DimY,
    OntologyConstants.KnoraBase.Fps,
    OntologyConstants.KnoraBase.InternalFilename,
    OntologyConstants.KnoraBase.InternalMimeType,
    OntologyConstants.KnoraBase.OriginalFilename,
    OntologyConstants.KnoraBase.OriginalMimeType,
    OntologyConstants.KnoraBase.ValueHasOrder,
    OntologyConstants.KnoraBase.PreviousValue,
    OntologyConstants.KnoraBase.ValueHasRefCount,
    OntologyConstants.KnoraBase.ValueHasString,
    OntologyConstants.KnoraBase.PreviousValue,
    OntologyConstants.KnoraBase.HasExtResValue,
    OntologyConstants.KnoraBase.ExtResAccessInfo,
    OntologyConstants.KnoraBase.ExtResId,
    OntologyConstants.KnoraBase.ExtResProvider,
  ).map(_.toSmartIri)

  /**
   * Classes to remove from `knora-base` before converting it to the [[ApiV2Complex]] schema.
   */
  override val internalClassesToRemove: Set[SmartIri] = Set(
    OntologyConstants.KnoraBase.MappingElement,
    OntologyConstants.KnoraBase.MappingComponent,
    OntologyConstants.KnoraBase.MappingStandoffDataTypeClass,
    OntologyConstants.KnoraBase.MappingXMLAttribute,
    OntologyConstants.KnoraBase.XMLToStandoffMapping,
    OntologyConstants.KnoraBase.ExternalResource,
    OntologyConstants.KnoraBase.ExternalResValue,
  ).map(_.toSmartIri)

  /**
   * After `knora-base` has been converted to the [[ApiV2Complex]] schema, these cardinalities must be
   * added to the specified classes to obtain `knora-api`.
   */
  override val externalCardinalitiesToAdd: Map[SmartIri, Map[SmartIri, KnoraCardinalityInfo]] = Map(
    KA.Resource                    -> ResourceCardinalities,
    KA.DateBase                    -> DateBaseCardinalities,
    KA.UriBase                     -> UriBaseCardinalities,
    KA.BooleanBase                 -> BooleanBaseCardinalities,
    KA.IntBase                     -> IntBaseCardinalities,
    KA.DecimalBase                 -> DecimalBaseCardinalities,
    KA.IntervalBase                -> IntervalBaseCardinalities,
    KA.ColorBase                   -> ColorBaseCardinalities,
    KA.Value                       -> ValueCardinalities,
    KA.TextValue                   -> TextValueCardinalities,
    KA.StandoffTag                 -> StandoffTagCardinalities,
    KA.LinkValue                   -> LinkValueCardinalities,
    KA.GeomValue                   -> GeomValueCardinalities,
    KA.ListValue                   -> ListValueCardinalities,
    KA.GeonameValue                -> GeonameValueCardinalities,
    KA.GeolocationValue            -> GeolocationValueCardinalities,
    KA.FileValue                   -> FileValueCardinalities,
    KA.StillImageFileValue         -> StillImageFileValueCardinalities,
    KA.StillImageExternalFileValue -> StillImageExternalFileValueCardinalities,
    KA.StillImageVectorFileValue   -> StillImageVectorFileValueCardinalities,
    KA.RegionPreviewValue          -> RegionPreviewValueCardinalities,
  ).map { case (classIri, cardinalities) =>
    classIri.toSmartIri -> cardinalities.map { case (propertyIri, cardinality) =>
      propertyIri.toSmartIri -> KnoraCardinalityInfo(cardinality)
    }
  }

  /**
   * Classes that need to be added to `knora-base`, after converting it to the [[ApiV2Complex]] schema, to obtain `knora-api`.
   */
  override val externalClassesToAdd: Map[SmartIri, ReadClassInfoV2] = Map.empty[SmartIri, ReadClassInfoV2]

  /**
   * Properties that need to be added to `knora-base`, after converting it to the [[ApiV2Complex]] schema, to obtain `knora-api`.
   * See also [[OntologyConstants.CorrespondingIris]].
   */
  override val externalPropertiesToAdd: Map[SmartIri, ReadPropertyInfoV2] = Set(
    ArkUrl,
    Author,
    BooleanValueAsBoolean,
    CanDo,
    ColorValueAsColor,
    DateValueHasCalendar,
    DateValueHasEndDay,
    DateValueHasEndEra,
    DateValueHasEndMonth,
    DateValueHasEndYear,
    DateValueHasStartDay,
    DateValueHasStartEra,
    DateValueHasStartMonth,
    DateValueHasStartYear,
    DecimalValueAsDecimal,
    Error,
    ExternalUrl,
    FileValueAsUrl,
    FileValueHasFilename,
    GeometryValueAsGeometry,
    GeonameValueAsGeonameCode,
    GeolocationValueAsGeolocation,
    GeolocationValueHasCrs,
    GeolocationValueHasShape,
    GeolocationValueHasCoordinates,
    GeolocationValueHasVerticalCrs,
    HasCopyrightHolder,
    HasAuthorship,
    HasIncomingLinkValue,
    HasLicense,
    HasPreviewUrl,
    HasThumbnailUrl,
    HasHighlightBoxX,
    HasHighlightBoxY,
    HasHighlightBoxW,
    HasHighlightBoxH,
    HasPreviewColor,
    HasFullImage,
    HasFullImageCopyrightHolder,
    HasFullImageAuthorship,
    HasFullImageLicense,
    HasResourceAuthorship,
    IntValueAsInt,
    IntervalValueHasEnd,
    IntervalValueHasStart,
    IsBuiltIn,
    IsEditable,
    IsInherited,
    IsLinkProperty,
    IsLinkValueProperty,
    IsResourceClass,
    IsShared,
    IsStandoffClass,
    IsValueClass,
    Label,
    LinkValueHasSource,
    LinkValueHasSourceIri,
    LinkValueHasTarget,
    LinkValueHasTargetIri,
    ListValueAsListNode,
    MappingHasName,
    MayHaveMoreResults,
    NewModificationDate,
    NextStandoffStartIndex,
    ObjectType,
    OntologyName,
    Result,
    StandoffTagHasEndParentIndex,
    StandoffTagHasStartParentIndex,
    StillImageFileValueHasDimX,
    StillImageFileValueHasDimY,
    StillImageFileValueHasExternalUrl,
    StillImageFileValueHasIIIFBaseUrl,
    StillImageFileValueHasIIIFImageService,
    SubjectType,
    TextValueAsHtml,
    TextValueAsXml,
    TextValueHasLanguage,
    TextValueHasMapping,
    TextValueHasMarkup,
    TextValueHasMaxStandoffStartIndex,
    TextValueHasStandoff,
    UriValueAsUri,
    UserHasPermission,
    ValueAsString,
    VersionArkUrl,
    VersionDate,
  ).map(_.build()).map(info => info.entityInfoContent.propertyIri -> info).toMap
}
