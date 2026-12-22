/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import dsp.valueobjects.UuidUtil
import org.knora.sparqlbuilder.*
import org.knora.webapi.InternalSchema
import org.knora.webapi.messages.v2.responder.standoffmessages.*
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueType
import org.knora.webapi.slice.resources.domain.PlainTextToRichtext
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.SparqlTimeout
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

object ConvertTextValuesQuery {

  private val XsdDecimal  = Iri.unsafeFrom("http://www.w3.org/2001/XMLSchema#decimal")
  private val XsdDateTime = Iri.unsafeFrom("http://www.w3.org/2001/XMLSchema#dateTime")

  /**
   * Rewrites each value in place into the given standard-mapping richtext content, keeping its IRI and every
   * other triple. The triples written equal what `InsertValueQueryBuilder` writes for a created text value, plus
   * the new `knora-base:valueHasString`. A value that already has a mapping, or is absent, is left untouched.
   *
   * Forcing the content's XML can throw when a standoff class is not covered by its mapping; that is a `Left`.
   */
  def build(dataGraph: Iri, values: Seq[(Iri, TextValueContentV2)]): Either[String, Update] =
    PlainTextToRichtext.attempt(render(dataGraph, values))

  private def render(dataGraph: Iri, values: Seq[(Iri, TextValueContentV2)]): Update = {
    val operations = values.map { case (value, initial) =>
      val content    = initial.toOntologySchema(InternalSchema)
      val textType   = Iri.unsafeFrom(TextValueType.hasTextValueTypeIri(content.textValueType))
      val newString  = Literal.string(content.valueHasString)
      val standoff   = content.prepareForSparqlInsert(value.value)
      val mapping    = content.mappingIri.map(m => Iri.unsafeFrom(m.toString))
      val maxIndex   = content.computedMaxStandoffStartIndex.map(Literal.int)
      val xml        = content.computedValueHasXml.map(Literal.string)
      val withMarkup = content.standoff.nonEmpty
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |
               |DELETE {
               |  GRAPH $dataGraph {
               |    $value knora-base:valueHasString ?oldString .
               |    $value knora-base:hasTextValueType ?oldType .
               |  }
               |}
               |INSERT {
               |  GRAPH $dataGraph {
               |    $value knora-base:valueHasString $newString .
               |    $value knora-base:hasTextValueType $textType .
               |    ${mapping.whenSome(m => sparql"$value knora-base:valueHasMapping $m .").when(withMarkup)}
               |    ${maxIndex
          .whenSome(i => sparql"$value knora-base:valueHasMaxStandoffStartIndex $i .")
          .when(withMarkup)}
               |    ${xml.whenSome(x => sparql"$value knora-base:valueHasXml $x .").when(withMarkup)}
               |    ${standoff.map { tag =>
          val node = Iri.unsafeFrom(tag.standoffTagInstanceIri)
          val n    = tag.standoffNode
          sparql"""|$value knora-base:valueHasStandoff $node .
                               |${tag.startParentIri.whenSome(p =>
              sparql"$node knora-base:standoffTagHasStartParent ${Iri.unsafeFrom(p)} .",
            )}
                               |${n.originalXMLID.whenSome(id =>
              sparql"$node knora-base:standoffTagHasOriginalXMLID ${Literal.string(id)} .",
            )}
                               |${n.endIndex.whenSome(i =>
              sparql"$node knora-base:standoffTagHasEndIndex ${Literal.int(i)} .",
            )}
                               |${tag.endParentIri.whenSome(p =>
              sparql"$node knora-base:standoffTagHasEndParent ${Iri.unsafeFrom(p)} .",
            )}
                               |${n.attributes
              .map(a => sparql"$node ${Iri.unsafeFrom(a.standoffPropertyIri.toString)} ${attributeObject(a)} .")
              .joinLines}
                               |$node knora-base:standoffTagHasStartIndex ${Literal.int(n.startIndex)} ;
                               |  knora-base:standoffTagHasUUID ${Literal.string(UuidUtil.base64Encode(n.uuid))} ;
                               |  knora-base:standoffTagHasStart ${Literal.int(n.startPosition)} ;
                               |  knora-base:standoffTagHasEnd ${Literal.int(n.endPosition)} ;
                               |  rdf:type ${Iri.unsafeFrom(n.standoffTagClassIri.toString)} ."""
        }.joinLines}
               |  }
               |}
               |WHERE {
               |  GRAPH $dataGraph {
               |    $value knora-base:valueHasString ?oldString .
               |    OPTIONAL { $value knora-base:hasTextValueType ?oldType }
               |    FILTER NOT EXISTS { $value knora-base:valueHasMapping ?existingMapping }
               |  }
               |}"""
    }
    Update(Fragment.join(operations, Fragment.raw(" ;\n")).render, SparqlTimeout.Maintenance)
  }

  private def attributeObject(attribute: StandoffTagAttributeV2): SparqlValue = attribute match {
    case a: StandoffTagIriAttributeV2               => Iri.unsafeFrom(a.value)
    case a: StandoffTagUriAttributeV2               => Literal.anyUri(a.value)
    case a: StandoffTagInternalReferenceAttributeV2 => Iri.unsafeFrom(a.value)
    case a: StandoffTagStringAttributeV2            => Literal.string(a.value)
    case a: StandoffTagIntegerAttributeV2           => Literal.int(a.value)
    case a: StandoffTagDecimalAttributeV2           => Literal.typed(a.value.toString, XsdDecimal)
    case a: StandoffTagBooleanAttributeV2           => Literal.bool(a.value)
    case a: StandoffTagTimeAttributeV2              => Literal.typed(a.value.toString, XsdDateTime)
  }
}
