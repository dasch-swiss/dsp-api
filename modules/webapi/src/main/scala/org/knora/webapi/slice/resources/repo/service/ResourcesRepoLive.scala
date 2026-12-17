/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo.service

import org.apache.jena.rdf.model.Resource
import zio.*

import java.time.Instant
import java.util.UUID
import scala.jdk.CollectionConverters.IteratorHasAsScala
import scala.util.Try

import dsp.valueobjects.UuidUtil
import org.knora.sparqlbuilder.*
import org.knora.webapi.messages.OntologyConstants.Xsd
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.ValuesValidator
import org.knora.webapi.messages.util.PermissionUtilADM
import org.knora.webapi.messages.util.rdf.SparqlSelectResult
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueType
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.Permission.ObjectAccess
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.common.KnoraIris.OntologyIri
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.resources.repo.model.FileValueTypeSpecificInfo
import org.knora.webapi.slice.resources.repo.model.FormattedTextValueType
import org.knora.webapi.slice.resources.repo.model.ResourceReadyToCreate
import org.knora.webapi.slice.resources.repo.model.StandoffAttributeValue
import org.knora.webapi.slice.resources.repo.model.StandoffLinkValueInfo
import org.knora.webapi.slice.resources.repo.model.StandoffTagInfo
import org.knora.webapi.slice.resources.repo.model.TypeSpecificValueInfo
import org.knora.webapi.slice.resources.repo.model.TypeSpecificValueInfo.*
import org.knora.webapi.slice.resources.repo.model.ValueInfo
import org.knora.webapi.slice.resources.repo.service.ResourceModel.ActiveResource
import org.knora.webapi.slice.resources.repo.service.ResourceModel.DeletedResource
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

trait ResourcesRepo {
  def createNewResource(
    dataGraphIri: InternalIri,
    resource: ResourceReadyToCreate,
    userIri: InternalIri,
    projectIri: InternalIri,
  ): Task[Unit]

  def findValues(id: ResourceIri): Task[Map[PropertyIri, Seq[ValueIri]]]
  def findLinks(id: ResourceIri): Task[Map[PropertyIri, Seq[ResourceIri]]]

  def findById(id: ResourceIri): Task[Option[ResourceModel]]
  final def findActiveById(id: ResourceIri): Task[Option[ActiveResource]] =
    findById(id).map(_.collect { case r: ActiveResource => r })
  final def findDeletedById(id: ResourceIri): Task[Option[DeletedResource]] =
    findById(id).map(_.collect { case r: DeletedResource => r })

  def countByResourceClasses(classIris: List[ResourceClassIri], project: KnoraProject): Task[Map[ResourceClassIri, Int]]
}

sealed trait ResourceModel {
  def iri: ResourceIri
  def label: String
  def resourceClassIri: ResourceClassIri
  def hasStandoffLinkTo: Option[ResourceIri]
  def hasStandoffLinkToValue: Option[ValueIri]
  def attachedToUser: UserIri
  def attachedToProject: ProjectIri
  def creationDate: Instant
  def lastModificationDate: Option[Instant]
  def hasPermissions: Map[ObjectAccess, Set[InternalIri]]
  final def shortcode: KnoraProject.Shortcode = iri.shortcode
  final def ontologyIri: OntologyIri          = resourceClassIri.ontologyIri
}
object ResourceModel {

  final case class ActiveResource(
    iri: ResourceIri,
    label: String,
    resourceClassIri: ResourceClassIri,
    hasStandoffLinkTo: Option[ResourceIri],
    hasStandoffLinkToValue: Option[ValueIri],
    attachedToUser: UserIri,
    attachedToProject: ProjectIri,
    creationDate: Instant,
    lastModificationDate: Option[Instant],
    hasPermissions: Map[ObjectAccess, Set[InternalIri]],
  ) extends ResourceModel

  final case class DeletedResource(
    iri: ResourceIri,
    label: String,
    resourceClassIri: ResourceClassIri,
    hasStandoffLinkTo: Option[ResourceIri],
    hasStandoffLinkToValue: Option[ValueIri],
    attachedToUser: UserIri,
    attachedToProject: ProjectIri,
    creationDate: Instant,
    lastModificationDate: Option[Instant],
    hasPermissions: Map[ObjectAccess, Set[InternalIri]],
    deleteDate: Option[Instant],
    deleteComment: Option[String],
    deletedBy: Option[UserIri],
  ) extends ResourceModel
}

final case class ResourcesRepoLive(triplestore: TriplestoreService)(implicit val sf: StringFormatter)
    extends ResourcesRepo {
  import org.knora.webapi.messages.IriConversions.ConvertibleIri

  def createNewResource(
    dataGraphIri: InternalIri,
    resource: ResourceReadyToCreate,
    userIri: InternalIri,
    projectIri: InternalIri,
  ): Task[Unit] =
    ZIO
      .attempt(ResourcesRepoLive.createNewResourceQuery(dataGraphIri, resource, projectIri, userIri))
      .orDie
      .flatMap(query => triplestore.query(query))

  def findValues(id: ResourceIri): Task[Map[PropertyIri, Seq[ValueIri]]] =
    for {
      rdfModel <- triplestore.queryRdfModel(ResourceQueries.findValues(id))
      resource <- rdfModel.getResource(id.value)
      result    = resource.map(_.res).map(mapPropertyValues).getOrElse(Map.empty)
    } yield result

  def findLinks(id: ResourceIri): Task[Map[PropertyIri, Seq[ResourceIri]]] =
    for {
      rdfModel <- triplestore.queryRdfModel(ResourceQueries.findLinks(id))
      resource <- rdfModel.getResource(id.value)
      result    = resource.map(_.res).map(mapPropertyResources).getOrElse(Map.empty)
    } yield result

  private def mapPropertyResources(res: Resource): Map[PropertyIri, Seq[ResourceIri]] = res
    .listProperties()
    .asScala
    .map { stmt =>
      val p = PropertyIri.unsafeFrom(stmt.getPredicate.toString.toSmartIri)
      val v = ResourceIri.unsafeFrom(stmt.getObject.toString)
      (p, v)
    }
    .toList
    .groupMap((p, _) => p)((_, v) => v)

  private def mapPropertyValues(res: Resource): Map[PropertyIri, Seq[ValueIri]] = res
    .listProperties()
    .asScala
    .map { stmt =>
      val p = PropertyIri.unsafeFrom(stmt.getPredicate.toString.toSmartIri)
      val v = ValueIri.unsafeFrom(stmt.getObject.toString)
      (p, v)
    }
    .toList
    .groupMap((p, _) => p)((_, v) => v)

  def findById(id: ResourceIri): Task[Option[ResourceModel]] =
    triplestore
      .query(ResourceQueries.findById(id))
      .map(result => if result.nonEmpty then Some(mapToResource(id, result)) else None)

  private def mapToResource(iri: ResourceIri, result: SparqlSelectResult): ResourceModel = {
    val row                    = result.getFirstRowOrThrow
    val isDeleted              = row.getRequired("isDeleted", s => Right(s.toBoolean))
    val label                  = row.getRequired("label")
    val resourceClassIri       = row.getRequired("clazz", s => ResourceClassIri.from(s.toSmartIri))
    val hasStandoffLinkTo      = row.get("hasStandoffLinkTo", s => ResourceIri.from(s))
    val hasStandoffLinkToValue = row.get("hasStandoffLinkToValue", s => ValueIri.from(s))
    val attachedToUser         = row.getRequired("attachedToUser", UserIri.from)
    val creationDate           = row.getRequired("creationDate", s => Try(Instant.parse(s)).toEither.left.map(_.getMessage))
    val attachedToProject      = row.getRequired("attachedToProject", ProjectIri.from)
    val lastModificationDate   =
      row.get("lastModificationDate", s => Try(Instant.parse(s)).toEither.left.map(_.getMessage))
    val hasPermissions = PermissionUtilADM
      .parsePermissions(row.getRequired("hasPermissions"))
      .map { case (k, v) => k -> v.map(InternalIri.apply) }
    if isDeleted then
      val deleteDate    = row.get("deleteDate", s => Try(Instant.parse(s)).toEither.left.map(_.getMessage))
      val deleteComment = row.get("deleteComment")
      val deletedBy     = row.get("deletedBy", UserIri.from)
      DeletedResource(
        iri,
        label,
        resourceClassIri,
        hasStandoffLinkTo,
        hasStandoffLinkToValue,
        attachedToUser,
        attachedToProject,
        creationDate,
        lastModificationDate,
        hasPermissions,
        deleteDate,
        deleteComment,
        deletedBy,
      )
    else
      ActiveResource(
        iri,
        label,
        resourceClassIri,
        hasStandoffLinkTo,
        hasStandoffLinkToValue,
        attachedToUser,
        attachedToProject,
        creationDate,
        lastModificationDate,
        hasPermissions,
      )
  }

  def countByResourceClasses(
    classIris: List[ResourceClassIri],
    project: KnoraProject,
  ): Task[Map[ResourceClassIri, Int]] =
    if (classIris.isEmpty) ZIO.succeed(Map.empty)
    else
      val graph = ProjectService.projectDataNamedGraphV2(project)
      ZIO
        .foreachPar(classIris) { c =>
          triplestore
            .query(ResourceQueries.countByResourceClass(c, graph))
            .map(_.getFirst("count").map(_.toInt).getOrElse(0))
            .map(c -> _)
        }
        .withParallelism(4)
        .map(_.toMap)
}

object ResourcesRepoLive {
  val layer = ZLayer.derive[ResourcesRepoLive]

  private[service] def createNewResourceQuery(
    dataGraphIri: InternalIri,
    resourceToCreate: ResourceReadyToCreate,
    projectIri: InternalIri,
    creatorIri: InternalIri,
  ): Update = {
    val resource = Iri.unsafeFrom(resourceToCreate.resourceIri.value)
    val created  = Literal.dateTime(resourceToCreate.creationDate)

    Update(
      sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
               |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
               |
               |INSERT DATA {
               |  GRAPH ${Iri.unsafeFrom(dataGraphIri.value)} {
               |    $resource a ${Iri.unsafeFrom(resourceToCreate.resourceClassIri.value)} ;
               |      rdfs:label ${Literal.string(resourceToCreate.resourceLabel)} ;
               |      knora-base:isDeleted false ;
               |      knora-base:attachedToUser ${Iri.unsafeFrom(creatorIri.value)} ;
               |      knora-base:attachedToProject ${Iri.unsafeFrom(projectIri.value)} ;
               |      knora-base:hasPermissions ${Literal.string(resourceToCreate.permissions)} ;
               |      knora-base:creationDate $created .
               |    ${resourceToCreate.authorship
          .map(a => sparql"$resource knora-base:hasResourceAuthorship ${Literal.string(a)} .")
          .joinLines}
               |    ${resourceToCreate.valueInfos.map(valueTriples(resource, _)).joinLines}
               |    ${resourceToCreate.standoffLinks.map(standoffLinkTriples(resource, created, _)).joinLines}
               |  }
               |}""".render,
    )
  }

  private def standoffLinkTriples(resource: Iri, created: Literal, link: StandoffLinkValueInfo): Fragment = {
    val linkProperty      = Iri.unsafeFrom(link.linkPropertyIri.value)
    val linkValueProperty = Iri.unsafeFrom(link.linkPropertyIri.value + "Value")
    val linkValue         = Iri.unsafeFrom(link.newLinkValueIri.value)
    val target            = Iri.unsafeFrom(link.linkTargetIri.value)
    sparql"""|$resource $linkProperty $target ;
             |  $linkValueProperty $linkValue .
             |$linkValue a knora-base:LinkValue ;
             |  rdf:subject $resource ;
             |  rdf:predicate $linkProperty ;
             |  rdf:object $target ;
             |  knora-base:valueHasString ${Literal.string(link.linkTargetIri.value)} ;
             |  knora-base:valueHasRefCount ${Literal.int(link.newReferenceCount)} ;
             |  knora-base:isDeleted false ;
             |  knora-base:valueCreationDate $created ;
             |  knora-base:attachedToUser ${Iri.unsafeFrom(link.newLinkValueCreator.value)} ;
             |  knora-base:hasPermissions ${Literal.string(link.newLinkValuePermissions)} ;
             |  knora-base:valueHasUUID ${Literal.string(link.valueUuid)} ."""
  }

  private def valueTriples(resource: Iri, info: ValueInfo): Fragment = {
    val property = Iri.unsafeFrom(info.propertyIri.value)
    val value    = Iri.unsafeFrom(info.valueIri.value)
    sparql"""|$resource $property $value .
             |$value a ${Iri.unsafeFrom(info.valueTypeIri.value)} ;
             |  knora-base:isDeleted false ;
             |  knora-base:valueHasString ${Literal.string(info.valueHasString)} ;
             |  knora-base:valueHasUUID ${uuidLiteral(info.valueUUID)} ;
             |  knora-base:attachedToUser ${Iri.unsafeFrom(info.creator.value)} ;
             |  knora-base:hasPermissions ${Literal.string(info.permissions)} ;
             |  knora-base:valueHasOrder ${Literal.int(info.valueHasOrder)} ;
             |  knora-base:valueCreationDate ${Literal.dateTime(info.creationDate)} .
             |${info.comment.whenSome(c => sparql"$value knora-base:valueHasComment ${Literal.string(c)} .")}
             |${typeSpecificTriples(resource, info.propertyIri, value, info.value)}"""
  }

  private def typeSpecificTriples(
    resource: Iri,
    propertyIri: InternalIri,
    value: Iri,
    info: TypeSpecificValueInfo,
  ): Fragment = info match {
    case LinkValueInfo(target)              => linkValueTriples(resource, propertyIri, value, target)
    case UnformattedTextValueInfo(language) =>
      Fragments.combine(
        Some(textValueTypeTriple(value, TextValueType.UnformattedText)),
        language.map(l => sparql"$value knora-base:valueHasLanguage ${Literal.string(l)} ."),
      )
    case v: FormattedTextValueInfo => formattedTextTriples(value, v)
    case IntegerValueInfo(integer) => sparql"$value knora-base:valueHasInteger ${Literal.int(integer)} ."
    case DecimalValueInfo(decimal) => sparql"$value knora-base:valueHasDecimal ${canonicalDecimal(decimal)} ."
    case BooleanValueInfo(boolean) => sparql"$value knora-base:valueHasBoolean ${Literal.bool(boolean)} ."
    case UriValueInfo(uri)         => sparql"$value knora-base:valueHasUri ${Literal.anyUri(uri)} ."
    case v: DateValueInfo          =>
      sparql"""|$value knora-base:valueHasStartJDN ${Literal.int(v.valueHasStartJDN)} ;
               |  knora-base:valueHasEndJDN ${Literal.int(v.valueHasEndJDN)} ;
               |  knora-base:valueHasStartPrecision ${Literal.string(v.valueHasStartPrecision.toString)} ;
               |  knora-base:valueHasEndPrecision ${Literal.string(v.valueHasEndPrecision.toString)} ;
               |  knora-base:valueHasCalendar ${Literal.string(v.valueHasCalendar.toString)} ."""
    case ColorValueInfo(color)               => sparql"$value knora-base:valueHasColor ${Literal.string(color)} ."
    case GeomValueInfo(geometry)             => sparql"$value knora-base:valueHasGeometry ${Literal.string(geometry)} ."
    case v: FileValueTypeSpecificInfo        => fileTriples(value, v)
    case HierarchicalListValueInfo(listNode) =>
      sparql"$value knora-base:valueHasListNode ${Iri.unsafeFrom(listNode.value)} ."
    case IntervalValueInfo(start, end) =>
      sparql"""|$value knora-base:valueHasIntervalStart ${canonicalDecimal(start)} ;
               |  knora-base:valueHasIntervalEnd ${canonicalDecimal(end)} ."""
    case TimeValueInfo(timeStamp)          => sparql"$value knora-base:valueHasTimeStamp ${Literal.dateTime(timeStamp)} ."
    case GeonameValueInfo(code)            => sparql"$value knora-base:valueHasGeonameCode ${Literal.string(code)} ."
    case GeolocationValueInfo(geolocation) =>
      sparql"$value knora-base:valueHasGeolocation ${Literal.string(geolocation)} ."
    case RegionPreviewValueInfo(region) =>
      sparql"$value knora-base:isRegionPreviewOf ${Iri.unsafeFrom(region.value)} ."
  }

  private def linkValueTriples(
    resource: Iri,
    linkValuePropertyIri: InternalIri,
    value: Iri,
    targetIri: InternalIri,
  ): Fragment = {
    val linkProperty = Iri.unsafeFrom(linkValuePropertyIri.value.stripSuffix("Value"))
    val target       = Iri.unsafeFrom(targetIri.value)
    sparql"""|$resource $linkProperty $target .
             |$value rdf:subject $resource ;
             |  rdf:predicate $linkProperty ;
             |  rdf:object $target ;
             |  knora-base:valueHasRefCount 1 ."""
  }

  private def textValueTypeTriple(value: Iri, textValueType: TextValueType): Fragment =
    sparql"$value knora-base:hasTextValueType ${Iri.unsafeFrom(TextValueType.hasTextValueTypeIri(textValueType))} ."

  private def formattedTextTriples(value: Iri, text: FormattedTextValueInfo): Fragment = {
    val textValueType = text.textValueType match {
      case FormattedTextValueType.StandardMapping           => TextValueType.FormattedText
      case FormattedTextValueType.CustomMapping(mappingIri) => TextValueType.CustomFormattedText(mappingIri)
    }
    sparql"""|${textValueTypeTriple(value, textValueType)}
             |$value knora-base:valueHasMapping ${Iri.unsafeFrom(text.mappingIri.value)} ;
             |  knora-base:valueHasMaxStandoffStartIndex ${Literal.int(text.maxStandoffStartIndex)} .
             |${text.valueHasXml.whenSome(xml => sparql"$value knora-base:valueHasXml ${Literal.string(xml)} .")}
             |${text.valueHasLanguage.whenSome(l => sparql"$value knora-base:valueHasLanguage ${Literal.string(l)} .")}
             |${text.standoff.map(standoffTagTriples(value, _)).joinLines}"""
  }

  private def standoffTagTriples(value: Iri, tag: StandoffTagInfo): Fragment = {
    val tagIri = Iri.unsafeFrom(tag.standoffTagInstanceIri.value)
    Fragments.combine(
      Some(
        sparql"""|$value knora-base:valueHasStandoff $tagIri .
                 |$tagIri a ${Iri.unsafeFrom(tag.standoffTagClassIri.value)} ;
                 |  knora-base:standoffTagHasStartIndex ${Literal.int(tag.startIndex)} ;
                 |  knora-base:standoffTagHasUUID ${uuidLiteral(tag.uuid)} ;
                 |  knora-base:standoffTagHasStart ${Literal.int(tag.startPosition)} ;
                 |  knora-base:standoffTagHasEnd ${Literal.int(tag.endPosition)} .""",
      ),
      tag.startParentIri.map(p => sparql"$tagIri knora-base:standoffTagHasStartParent ${Iri.unsafeFrom(p.value)} ."),
      tag.endParentIri.map(p => sparql"$tagIri knora-base:standoffTagHasEndParent ${Iri.unsafeFrom(p.value)} ."),
      tag.endIndex.map(i => sparql"$tagIri knora-base:standoffTagHasEndIndex ${Literal.int(i)} ."),
      tag.originalXMLID.map(id => sparql"$tagIri knora-base:standoffTagHasOriginalXMLID ${Literal.string(id)} ."),
      Option.when(tag.attributes.nonEmpty)(
        tag.attributes
          .map(a => sparql"$tagIri ${Iri.unsafeFrom(a.propertyIri.value)} ${attributeValue(a.value)} .")
          .joinLines,
      ),
    )
  }

  private def attributeValue(value: StandoffAttributeValue): Iri | Literal = value match {
    case StandoffAttributeValue.IriAttribute(iri)               => Iri.unsafeFrom(iri.value)
    case StandoffAttributeValue.UriAttribute(uri)               => Literal.anyUri(uri)
    case StandoffAttributeValue.InternalReferenceAttribute(iri) => Iri.unsafeFrom(iri.value)
    case StandoffAttributeValue.StringAttribute(string)         => Literal.string(string)
    case StandoffAttributeValue.IntegerAttribute(integer)       => Literal.int(integer)
    case StandoffAttributeValue.DecimalAttribute(decimal)       => Literal.decimal(decimal)
    case StandoffAttributeValue.BooleanAttribute(boolean)       => Literal.bool(boolean)
    case StandoffAttributeValue.TimeAttribute(instant)          => Literal.dateTime(instant)
  }

  private def fileTriples(value: Iri, info: FileValueTypeSpecificInfo): Fragment = {
    val file              = info.fileValue
    val (dimX, dimY)      = dimensions(info)
    val externalUrl       = Option(info).collect { case v: StillImageExternalFileValueInfo => v.externalUrl }
    val pageCount         = Option(info).collect { case v: DocumentFileValueInfo => v.pageCount }.flatten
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
      externalUrl.map(u => sparql"$value knora-base:externalUrl ${Literal.string(u)} ."),
      pageCount.map(c => sparql"$value knora-base:pageCount ${Literal.int(c)} ."),
    ).flatten ++ authorshipTriples).joinLines
  }

  private def dimensions(info: FileValueTypeSpecificInfo): (Option[Int], Option[Int]) = info match {
    case v: StillImageFileValueInfo                                 => (Some(v.dimX), Some(v.dimY))
    case v: DocumentFileValueInfo                                   => (v.dimX, v.dimY)
    case _: StillImageExternalFileValueInfo | _: OtherFileValueInfo => (None, None)
  }

  private def canonicalDecimal(value: BigDecimal): Literal =
    Literal.typed(ValuesValidator.canonicalDecimal(value), Iri.unsafeFrom(Xsd.Decimal))

  private def uuidLiteral(uuid: UUID): Literal = Literal.string(UuidUtil.base64Encode(uuid))
}
