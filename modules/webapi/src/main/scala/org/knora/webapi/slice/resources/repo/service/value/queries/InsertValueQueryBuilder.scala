/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo.service.value.queries

import java.time.Instant
import java.util.UUID

import dsp.valueobjects.UuidUtil
import org.knora.sparqlbuilder.*
import org.knora.webapi.InternalSchema
import org.knora.webapi.messages.OntologyConstants.Xsd
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.ValuesValidator
import org.knora.webapi.messages.v2.responder.standoffmessages.*
import org.knora.webapi.messages.v2.responder.valuemessages.*
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.resources.repo.model.SparqlTemplateLinkUpdate
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

object InsertValueQueryBuilder {

  def createValueQuery(
    dataNamedGraph: InternalIri,
    resourceIri: InternalIri,
    propertyIri: SmartIri,
    newValueIri: InternalIri,
    newUuidOrCurrentIri: Either[UUID, InternalIri],
    valueInitial: ValueContentV2,
    linkUpdates: Seq[SparqlTemplateLinkUpdate],
    valueCreator: InternalIri,
    valuePermissions: String,
    creationDate: Instant,
    valueHasOrder: Option[Int] = None,
  ): Update = {
    val value        = valueInitial.toOntologySchema(InternalSchema)
    val valueType    = value.valueType.toIri
    val resource     = Iri.unsafeFrom(resourceIri.value)
    val property     = Iri.unsafeFrom(propertyIri.toIri)
    val newValue     = Iri.unsafeFrom(newValueIri.value)
    val creator      = Iri.unsafeFrom(valueCreator.value)
    val created      = Literal.dateTime(creationDate)
    val currentValue = newUuidOrCurrentIri.toOption
    val valueUuid    = newUuidOrCurrentIri.fold(uuidLiteral, _ => Variable("currentValueUuid"))
    val links        = linkUpdates.zipWithIndex.map(LinkUpdate(_, _))

    Update(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
               |PREFIX owl: <http://www.w3.org/2002/07/owl#>
               |
               |DELETE {
               |  GRAPH ?dataNamedGraph {
               |    ?resource knora-base:lastModificationDate ?resourceLastModificationDate .
               |    ${sparql"""|?resource $property ?currentValue .
                               |?currentValue knora-base:valueHasUUID ?currentValueUuid ;
                               |  knora-base:hasPermissions ?currentValuePermissions .""".when(currentValue.isDefined)}
               |    ${links.flatMap(deletedLinkTriples).joinLines}
               |  }
               |}
               |INSERT {
               |  GRAPH ?dataNamedGraph {
               |    ?resource knora-base:lastModificationDate $created .
               |    $resource $property $newValue .
               |    $newValue a ${Iri.unsafeFrom(valueType)} ;
               |      knora-base:isDeleted false ;
               |      knora-base:valueHasString ${Literal.string(value.valueHasString)} ;
               |      knora-base:attachedToUser $creator ;
               |      knora-base:hasPermissions ${Literal.string(valuePermissions)} ;
               |      knora-base:valueHasOrder ?nextOrder ;
               |      knora-base:valueCreationDate $created ;
               |      knora-base:valueHasUUID $valueUuid .
               |    ${sparql"$newValue knora-base:previousValue ?currentValue .".when(currentValue.isDefined)}
               |    ${value.comment.whenSome(c => sparql"$newValue knora-base:valueHasComment ${Literal.string(c)} .")}
               |    ${typeSpecificTriples(newValue, value)}
               |    ${links.flatMap(insertedLinkTriples(_, resource, created, creator)).joinLines}
               |  }
               |}
               |WHERE {
               |  BIND(IRI(${Literal.string(dataNamedGraph.value)}) AS ?dataNamedGraph)
               |  BIND(IRI(${Literal.string(resourceIri.value)}) AS ?resource)
               |  ${currentValue.whenSome(iri => sparql"BIND(IRI(${Literal.string(iri.value)}) AS ?currentValue)")}
               |  ?resource a ?resourceClass ;
               |    knora-base:isDeleted false .
               |  ?resourceClass rdfs:subClassOf* knora-base:Resource .
               |  OPTIONAL { ?resource knora-base:lastModificationDate ?resourceLastModificationDate . }
               |  BIND(IRI(${Literal.string(propertyIri.toIri)}) AS ?property)
               |  BIND(IRI(${Literal.string(valueType)}) AS ?valueType)
               |  ?property knora-base:objectClassConstraint ?propertyRange .
               |  ?valueType rdfs:subClassOf* ?propertyRange .
               |  ?resourceClass rdfs:subClassOf* ?restriction .
               |  ?restriction a owl:Restriction ;
               |    owl:onProperty ?property .
               |  ${sparql"""|?resource ?property ?currentValue .
                             |?currentValue a ?currentValueType .
                             |?currentValueType rdfs:subClassOf* knora-base:Value .
                             |?currentValue knora-base:isDeleted false ;
                             |  knora-base:valueHasUUID ?currentValueUuid ;
                             |  knora-base:hasPermissions ?currentValuePermissions .""".when(currentValue.isDefined)}
               |  ${listNodeExists(value)}
               |  ${links.filter(_.update.linkTargetExists).flatMap(linkPreconditions).joinLines}
               |  ${(currentValue, valueHasOrder) match {
          case (Some(_), _)        => keepCurrentOrder
          case (None, Some(order)) => sparql"BIND(${Literal.int(order)} AS ?nextOrder)"
          case (None, None)        => appendAfterHighestOrder(resource, property)
        }}
               |}""".render,
    )
  }

  private val keepCurrentOrder: Fragment =
    sparql"""|OPTIONAL { ?currentValue knora-base:valueHasOrder ?existingOrder . }
             |BIND(IF(BOUND(?existingOrder), ?existingOrder, 0) AS ?nextOrder)"""

  private def appendAfterHighestOrder(resource: Iri, property: Iri): Fragment =
    sparql"""|{
             |  SELECT (MAX(?order) AS ?maxOrder) (IF(BOUND(?maxOrder), ?maxOrder + 1, 0) AS ?nextOrder)
             |  WHERE {
             |    $resource $property ?otherValue .
             |    ?otherValue knora-base:valueHasOrder ?order ;
             |      knora-base:isDeleted false .
             |  }
             |}"""

  private def listNodeExists(value: ValueContentV2): Fragment = value match {
    case list: HierarchicalListValueContentV2 =>
      sparql"${Iri.unsafeFrom(list.valueHasListNode)} a knora-base:ListNode ."
    case _ => Fragment.empty
  }

  private final case class LinkUpdate(update: SparqlTemplateLinkUpdate, index: Int) {
    val property: Iri                  = Iri.unsafeFrom(update.linkPropertyIri.toIri)
    val linkValueProperty: Iri         = Iri.unsafeFrom(update.linkPropertyIri.toIri + "Value")
    val target: Iri                    = Iri.unsafeFrom(update.linkTargetIri)
    val newLinkValue: Iri              = Iri.unsafeFrom(update.newLinkValueIri.value)
    val linkValue: Variable            = Variable(s"linkValue$index")
    val linkValueUuid: Variable        = Variable(s"linkValueUUID$index")
    val linkValuePermissions: Variable = Variable(s"linkValuePermissions$index")
  }

  private def deletedLinkTriples(link: LinkUpdate): List[Fragment] = {
    import link.*
    List(
      Option.when(update.deleteDirectLink)(sparql"?resource $property $target ."),
      Option.when(update.linkValueExists)(
        sparql"""|?resource $linkValueProperty $linkValue .
                 |$linkValue knora-base:valueHasUUID $linkValueUuid ;
                 |  knora-base:hasPermissions $linkValuePermissions .""",
      ),
    ).flatten
  }

  private def insertedLinkTriples(
    link: LinkUpdate,
    resource: Iri,
    created: Literal,
    valueCreator: Iri,
  ): List[Fragment] = {
    import link.*
    val isDeleted = update.newReferenceCount == 0
    val uuid      = if (update.linkValueExists) linkValueUuid else Literal.string(UuidUtil.makeRandomBase64EncodedUuid)
    List(
      Option.when(update.insertDirectLink)(sparql"$resource $property $target ."),
      Some(
        sparql"""|$resource $linkValueProperty $newLinkValue .
                 |$newLinkValue a knora-base:LinkValue ;
                 |  rdf:subject $resource ;
                 |  rdf:predicate $property ;
                 |  rdf:object $target ;
                 |  knora-base:valueHasString ${Literal.string(update.linkTargetIri)} ;
                 |  knora-base:valueHasRefCount ${Literal.int(update.newReferenceCount)} ;
                 |  knora-base:isDeleted ${Literal.bool(isDeleted)} ;
                 |  knora-base:valueCreationDate $created ;
                 |  knora-base:attachedToUser ${Iri.unsafeFrom(update.newLinkValueCreator)} ;
                 |  knora-base:hasPermissions ${Literal.string(update.newLinkValuePermissions)} ;
                 |  knora-base:valueHasUUID $uuid .""",
      ),
      Option.when(update.linkValueExists)(sparql"$newLinkValue knora-base:previousValue $linkValue ."),
      Option.when(isDeleted)(
        sparql"""|$newLinkValue knora-base:deleteDate $created ;
                 |  knora-base:deletedBy $valueCreator .""",
      ),
    ).flatten
  }

  private def linkPreconditions(link: LinkUpdate): List[Fragment] = {
    import link.*
    List(
      Option.when(update.insertDirectLink)(targetHasExpectedClass(link)),
      Some(
        if (update.directLinkExists) sparql"?resource $property $target ."
        else sparql"MINUS { ?resource $property $target . }",
      ),
      Some(if (update.linkValueExists) currentLinkValueMatches(link) else linkValueIsAbsent(link)),
    ).flatten
  }

  private def targetHasExpectedClass(link: LinkUpdate): Fragment = {
    import link.*
    val targetClass   = Variable(s"linkTargetClass$index")
    val expectedClass = Variable(s"expectedTargetClass$index")
    sparql"""|$target a $targetClass ;
             |  knora-base:isDeleted false .
             |$targetClass rdfs:subClassOf* knora-base:Resource .
             |$property knora-base:objectClassConstraint $expectedClass .
             |$targetClass rdfs:subClassOf* $expectedClass ."""
  }

  private def currentLinkValueMatches(link: LinkUpdate): Fragment = {
    import link.*
    sparql"""|?resource $linkValueProperty $linkValue .
             |$linkValue a knora-base:LinkValue ;
             |  rdf:subject ?resource ;
             |  rdf:predicate $property ;
             |  rdf:object $target ;
             |  knora-base:valueHasRefCount ${Literal.int(update.currentReferenceCount)} ;
             |  knora-base:isDeleted false ;
             |  knora-base:valueHasUUID $linkValueUuid ;
             |  knora-base:hasPermissions $linkValuePermissions ."""
  }

  private def linkValueIsAbsent(link: LinkUpdate): Fragment = {
    import link.*
    sparql"""|MINUS {
             |  ?resource $linkValueProperty $linkValue .
             |  $linkValue a knora-base:LinkValue ;
             |    rdf:subject ?resource ;
             |    rdf:predicate $property ;
             |    rdf:object $target ;
             |    knora-base:isDeleted false .
             |}"""
  }

  private def typeSpecificTriples(value: Iri, content: ValueContentV2): Fragment = content match {
    case v: TextValueContentV2    => textTriples(value, v)
    case v: IntegerValueContentV2 => sparql"$value knora-base:valueHasInteger ${Literal.int(v.valueHasInteger)} ."
    case v: DecimalValueContentV2 =>
      sparql"$value knora-base:valueHasDecimal ${canonicalDecimal(v.valueHasDecimal)} ."
    case v: BooleanValueContentV2 => sparql"$value knora-base:valueHasBoolean ${Literal.bool(v.valueHasBoolean)} ."
    case v: UriValueContentV2     => sparql"$value knora-base:valueHasUri ${Literal.anyUri(v.valueHasUri)} ."
    case v: DateValueContentV2    =>
      sparql"""|$value knora-base:valueHasStartJDN ${Literal.int(v.valueHasStartJDN)} ;
               |  knora-base:valueHasEndJDN ${Literal.int(v.valueHasEndJDN)} ;
               |  knora-base:valueHasStartPrecision ${Literal.string(v.valueHasStartPrecision.toString)} ;
               |  knora-base:valueHasEndPrecision ${Literal.string(v.valueHasEndPrecision.toString)} ;
               |  knora-base:valueHasCalendar ${Literal.string(v.valueHasCalendar.toString)} ."""
    case v: ColorValueContentV2            => sparql"$value knora-base:valueHasColor ${Literal.string(v.valueHasColor)} ."
    case v: GeomValueContentV2             => sparql"$value knora-base:valueHasGeometry ${Literal.string(v.valueHasGeometry)} ."
    case v: FileValueContentV2             => fileTriples(value, v)
    case v: HierarchicalListValueContentV2 =>
      sparql"$value knora-base:valueHasListNode ${Iri.unsafeFrom(v.valueHasListNode)} ."
    case v: IntervalValueContentV2 =>
      sparql"""|$value knora-base:valueHasIntervalStart ${canonicalDecimal(v.valueHasIntervalStart)} ;
               |  knora-base:valueHasIntervalEnd ${canonicalDecimal(v.valueHasIntervalEnd)} ."""
    case v: TimeValueContentV2    => sparql"$value knora-base:valueHasTimeStamp ${Literal.dateTime(v.valueHasTimeStamp)} ."
    case v: GeonameValueContentV2 =>
      sparql"$value knora-base:valueHasGeonameCode ${Literal.string(v.valueHasGeonameCode)} ."
    case v: GeolocationValueContentV2 =>
      sparql"$value knora-base:valueHasGeolocation ${Literal.string(v.valueHasGeolocation)} ."
    case v: RegionPreviewValueContentV2 =>
      sparql"$value knora-base:isRegionPreviewOf ${Iri.unsafeFrom(v.regionIri.value)} ."
    case _: LinkValueContentV2 | _: DeletedValueContentV2 => Fragment.empty
  }

  // Package-private so the converted-text-value equivalence test can compare this canonical RDF against
  // ConvertTextValuesQuery.
  private[webapi] def textTriples(value: Iri, text: TextValueContentV2): Fragment = {
    val textValueType = Iri.unsafeFrom(TextValueType.hasTextValueTypeIri(text.textValueType))
    val markup        = Option.when(text.standoff.nonEmpty)(text)
    Fragments.combine(
      Some(sparql"$value knora-base:hasTextValueType $textValueType ."),
      text.valueHasLanguage.map(l => sparql"$value knora-base:valueHasLanguage ${Literal.string(l)} ."),
      markup.flatMap(_.mappingIri).map(m => sparql"$value knora-base:valueHasMapping ${Iri.unsafeFrom(m.value)} ."),
      markup
        .flatMap(_.computedMaxStandoffStartIndex)
        .map(i => sparql"$value knora-base:valueHasMaxStandoffStartIndex ${Literal.int(i)} ."),
      markup
        .flatMap(_.computedValueHasXml)
        .map(xml => sparql"$value knora-base:valueHasXml ${Literal.string(xml)} ."),
      markup.map(standoffTriples(value, _)),
    )
  }

  private[webapi] def standoffTriples(value: Iri, text: TextValueContentV2): Fragment =
    text
      .prepareForSparqlInsert(value.value)
      .map { tag =>
        val node   = tag.standoffNode
        val tagIri = Iri.unsafeFrom(tag.standoffTagInstanceIri)
        Fragments.combine(
          Some(
            sparql"""|$value knora-base:valueHasStandoff $tagIri .
                     |$tagIri a ${Iri.unsafeFrom(node.standoffTagClassIri.toIri)} ;
                     |  knora-base:standoffTagHasStartIndex ${Literal.int(node.startIndex)} ;
                     |  knora-base:standoffTagHasUUID ${uuidLiteral(node.uuid)} ;
                     |  knora-base:standoffTagHasStart ${Literal.int(node.startPosition)} ;
                     |  knora-base:standoffTagHasEnd ${Literal.int(node.endPosition)} .""",
          ),
          tag.startParentIri.map(p => sparql"$tagIri knora-base:standoffTagHasStartParent ${Iri.unsafeFrom(p)} ."),
          tag.endParentIri.map(p => sparql"$tagIri knora-base:standoffTagHasEndParent ${Iri.unsafeFrom(p)} ."),
          node.endIndex.map(i => sparql"$tagIri knora-base:standoffTagHasEndIndex ${Literal.int(i)} ."),
          node.originalXMLID.map(id => sparql"$tagIri knora-base:standoffTagHasOriginalXMLID ${Literal.string(id)} ."),
          Option.when(node.attributes.nonEmpty)(
            node.attributes
              .map(a => sparql"$tagIri ${Iri.unsafeFrom(a.standoffPropertyIri.toIri)} ${attributeValue(a)} .")
              .joinLines,
          ),
        )
      }
      .joinLines

  private def attributeValue(attribute: StandoffTagAttributeV2): Iri | Literal = attribute match {
    case a: StandoffTagIriAttributeV2               => Iri.unsafeFrom(a.value)
    case a: StandoffTagUriAttributeV2               => Literal.anyUri(a.value)
    case a: StandoffTagInternalReferenceAttributeV2 => Iri.unsafeFrom(a.value)
    case a: StandoffTagStringAttributeV2            => Literal.string(a.value)
    case a: StandoffTagIntegerAttributeV2           => Literal.int(a.value)
    case a: StandoffTagDecimalAttributeV2           => Literal.decimal(a.value)
    case a: StandoffTagBooleanAttributeV2           => Literal.bool(a.value)
    case a: StandoffTagTimeAttributeV2              => Literal.dateTime(a.value)
  }

  private def fileTriples(value: Iri, content: FileValueContentV2): Fragment = {
    val file              = content.fileValue
    val (dimX, dimY)      = dimensions(content)
    val externalUrl       = Option(content).collect { case v: StillImageExternalFileValueContentV2 => v.externalUrl }
    val pageCount         = Option(content).collect { case v: DocumentFileValueContentV2 => v.pageCount }.flatten
    val authorshipTriples =
      file.authorship.toList.flatten.map(a => sparql"$value knora-base:hasAuthorship ${Literal.string(a.value)} .")
    (List(
      Some(
        sparql"""|$value knora-base:internalFilename ${Literal.string(file.internalFilename)} ;
                 |  knora-base:internalMimeType ${Literal.string(file.internalMimeType)} .""",
      ),
      file.originalFilename.map(n => sparql"$value knora-base:originalFilename ${Literal.string(n)} ."),
      file.originalMimeType.map(m => sparql"$value knora-base:originalMimeType ${Literal.string(m)} ."),
      file.copyrightHolder.map(c => sparql"$value knora-base:hasCopyrightHolder ${Literal.string(c.value)} ."),
      file.licenseIri.map(l => sparql"$value knora-base:hasLicense ${Iri.unsafeFrom(l.value)} ."),
      dimX.map(x => sparql"$value knora-base:dimX ${Literal.int(x)} ."),
      dimY.map(y => sparql"$value knora-base:dimY ${Literal.int(y)} ."),
      externalUrl.map(u => sparql"$value knora-base:externalUrl ${Literal.string(u.value.toString)} ."),
      pageCount.map(c => sparql"$value knora-base:pageCount ${Literal.int(c)} ."),
    ).flatten ++ authorshipTriples).joinLines
  }

  private def dimensions(content: FileValueContentV2): (Option[Int], Option[Int]) = content match {
    case v: StillImageFileValueContentV2 => (Some(v.dimX), Some(v.dimY))
    case v: DocumentFileValueContentV2   => (v.dimX, v.dimY)
    case _                               => (None, None)
  }

  private def canonicalDecimal(value: BigDecimal): Literal =
    Literal.typed(ValuesValidator.canonicalDecimal(value), Iri.unsafeFrom(Xsd.Decimal))

  private def uuidLiteral(uuid: UUID): Literal = Literal.string(UuidUtil.base64Encode(uuid))
}
