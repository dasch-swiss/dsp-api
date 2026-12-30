/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo.model

import scala.language.strictEquality

import org.knora.webapi.IRI
import org.knora.webapi.slice.common.StandoffMappingElementIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri

/**
 * Represents a standoff datatype class of an XML tag.
 *
 * @param datatype                               the IRI of the standoff datatype class.
 * @param attributeName                          the XML attribute that holds the typed value.
 * @param mappingStandoffDataTypeClassElementIri the IRI of the standoff datatype element (to be used to create the element in the triplestore).
 */
case class MappingStandoffDatatypeClass(
  datatype: IRI,
  attributeName: String,
  mappingStandoffDataTypeClassElementIri: StandoffMappingElementIri,
)

/**
 * Represents an attribute of an XML tag.
 *
 * @param attributeName                 the name of the XML attribute.
 * @param namespace                     the namespace of the XML attribute.
 * @param standoffProperty              the IRI of standoff property the XML attribute is mapped to.
 * @param mappingXMLAttributeElementIri the IRI of the attribute element (to be used to create the element in the triplestore).
 */
case class MappingXMLAttribute(
  attributeName: String,
  namespace: String,
  standoffProperty: PropertyIri,
  mappingXMLAttributeElementIri: StandoffMappingElementIri,
)

/**
 * Represents an element of an XML to standoff mapping.
 *
 * @param tagName               the name of the XML tag.
 * @param namespace             the namespace of the XML tag.
 * @param className             the classname of the XML tag.
 * @param standoffClass         the IRI of the standoff class the XML tag is mapped to.
 * @param attributes            the attributes of the XML tag.
 * @param standoffDataTypeClass the standoff data type class of the xml tag.
 * @param mappingElementIri     the IRI of the mapping element (to be used to create the element in the triplestore).
 */
case class MappingElement(
  tagName: String,
  namespace: String,
  className: String,
  standoffClass: ClassIri,
  attributes: Seq[MappingXMLAttribute] = Seq.empty[MappingXMLAttribute],
  standoffDataTypeClass: Option[MappingStandoffDatatypeClass] = None,
  mappingElementIri: StandoffMappingElementIri,
  separatorRequired: Boolean,
)
