/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo.service

import org.apache.jena.rdf.model.Resource
import zio.*

import java.time.Instant
import java.util.UUID
import scala.language.implicitConversions

import dsp.errors.BadRequestException
import dsp.errors.InconsistentRepositoryDataException
import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.v2.responder.valuemessages.ValueContentV2
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.jena.JenaConversions.given_Conversion_String_Property
import org.knora.webapi.slice.common.jena.ResourceOps.*
import org.knora.webapi.slice.resources.repo.CheckDuplicateOrderQuery
import org.knora.webapi.slice.resources.repo.model.SparqlTemplateLinkUpdate
import org.knora.webapi.slice.resources.repo.service.value.queries.InsertValueQueryBuilder
import org.knora.webapi.store.triplestore.api.TriplestoreService

sealed trait ValueModel {
  def iri: ValueIri
  def valueClass: InternalIri
  def lastModificationDate: Option[Instant]
}
final case class ActiveValue(
  iri: ValueIri,
  valueClass: InternalIri,
  previousValue: Option[ValueIri],
  lastModificationDate: Option[Instant],
) extends ValueModel
final case class DeletedValue(
  iri: ValueIri,
  valueClass: InternalIri,
  previousValue: Option[ValueIri],
  lastModificationDate: Option[Instant],
) extends ValueModel

final case class ValueRepo(triplestore: TriplestoreService)(implicit val sf: StringFormatter) {

  def findActiveById(iri: ValueIri): Task[Option[ActiveValue]] =
    findById(iri).map(_.collect { case v: ActiveValue => v })

  def findDeletedById(iri: ValueIri): Task[Option[DeletedValue]] =
    findById(iri).map(_.collect { case v: DeletedValue => v })

  def findByIds(iris: Seq[ValueIri]) = ZIO.foreach(iris)(findById)

  def findById(iri: ValueIri): Task[Option[ValueModel]] =
    triplestore
      .queryRdfModel(ValueQueries.findById(iri))
      .flatMap(_.getResource(iri.value).map(_.map(_.res)))
      .flatMap(mapResult)

  private def mapResult(maybe: Option[Resource]): Task[Option[ValueModel]] =
    maybe match
      case None           => ZIO.none
      case Some(resource) =>
        ZIO
          .fromEither(
            for {
              valueIri      <- resource.uri.fold(Left("Value IRI not found"))(s => ValueIri.from(s))
              lastModified  <- resource.objectInstantOption(KnoraBase.LastModificationDate)
              isDeleted     <- resource.objectBooleanOption(KnoraBase.IsDeleted).map(_.getOrElse(false))
              valueClassIri <- resource.rdfType.fold(Left("Value class IRI not found"))(s => Right(InternalIri(s)))
              previousValue <- resource.objectUriOption(KnoraBase.PreviousValue, s => ValueIri.from(s))
            } yield
              if isDeleted then Some(DeletedValue(valueIri, valueClassIri, previousValue, lastModified))
              else Some(ActiveValue(valueIri, valueClassIri, previousValue, lastModified)),
          )
          .mapError(s => InconsistentRepositoryDataException(s))

  def findAllPrevious(valueIri: ValueIri): Task[Seq[ValueIri]] = {
    def loop(valueIri: ValueIri, acc: Seq[ValueIri]): Task[Seq[ValueIri]] =
      findPreviousValue(valueIri).flatMap {
        case Some(previousValueIri) => loop(previousValueIri, acc :+ previousValueIri)
        case None                   => ZIO.succeed(acc)
      }
    loop(valueIri, Seq.empty)
  }

  def findPreviousValue(valueIri: ValueIri): Task[Option[ValueIri]] =
    for {
      result        <- triplestore.query(ValueQueries.findPreviousValue(valueIri)).map(_.getFirstRow)
      previousIriStr = result.flatMap(_.rowMap.get("previous"))
      previousIri   <- ZIO
                       .foreach(previousIriStr)(s =>
                         ZIO.fromEither(ValueIri.from(s)).mapError(InconsistentRepositoryDataException.apply),
                       )
    } yield previousIri

  def eraseValue(project: KnoraProject)(valueIri: ValueIri): Task[Unit] =
    ZIO
      .foreachDiscard(ValueQueries.eraseValue(ProjectService.projectDataNamedGraphV2(project), valueIri))(
        triplestore.query,
      )

  /* Deletes the subject/predicate/object triple pointed to by a LinkValue. */
  def eraseValueDirectLink(project: KnoraProject)(valueIri: ValueIri): Task[Unit] =
    triplestore
      .query(ValueQueries.eraseValueDirectLink(ProjectService.projectDataNamedGraphV2(project), valueIri))
      .unit

  def updateValuePermissions(
    projectDataGraph: InternalIri,
    resourceIri: InternalIri,
    valueIri: ValueIri,
    newPermissions: String,
    currentTime: Instant,
  ): Task[Unit] =
    triplestore
      .query(
        ValueQueries.updateValuePermissions(projectDataGraph, resourceIri, valueIri, newPermissions, currentTime),
      )
      .unit

  def reorderValues(
    projectDataGraph: InternalIri,
    resourceIri: InternalIri,
    slots: List[(ValueIri, Int)],
    currentTime: Instant,
  ): Task[Unit] =
    triplestore
      .query(ValueQueries.reorderValues(projectDataGraph, resourceIri, slots, currentTime))
      .unit

  def createValue(
    dataNamedGraph: InternalIri,
    resourceIri: InternalIri,
    propertyIri: SmartIri,
    newValueIri: InternalIri,
    newValueUUID: UUID,
    value: ValueContentV2,
    linkUpdates: Seq[SparqlTemplateLinkUpdate],
    valueCreator: InternalIri,
    valuePermissions: String,
    creationDate: Instant,
    valueHasOrder: Option[Int] = None,
  ): Task[Unit] =
    for {
      // IriLocker serialises concurrent writes per resource IRI within a single JVM instance,
      // making the ASK check + INSERT effectively atomic under single-instance deployment.
      // Multi-instance deployments do not share this lock; a race window exists there.
      _ <- ZIO.foreach(valueHasOrder)(order => checkDuplicateOrder(resourceIri, propertyIri, order))
      // Wrap the pure builder so TextValueType.hasTextValueTypeIri's invariant throw and computedValueHasXml's NotFoundException
      // (uncovered standoff class) become explicit defects (500), not a 404.
      _ <- ZIO
             .attempt(
               InsertValueQueryBuilder.createValueQuery(
                 dataNamedGraph,
                 resourceIri,
                 propertyIri,
                 newValueIri,
                 Left(newValueUUID),
                 value,
                 linkUpdates,
                 valueCreator,
                 valuePermissions,
                 creationDate,
                 valueHasOrder,
               ),
             )
             .orDie
             .flatMap(update => triplestore.query(update))
    } yield ()

  def checkDuplicateOrder(resourceIri: InternalIri, propertyIri: SmartIri, order: Int): Task[Unit] =
    triplestore
      .query(CheckDuplicateOrderQuery.build(resourceIri, propertyIri, order))
      .flatMap(exists =>
        ZIO
          .fail(
            BadRequestException(
              s"A non-deleted value for property <$propertyIri> on resource <${resourceIri.value}> already has knora-api:valueHasOrder $order",
            ),
          )
          .when(exists),
      )
      .unit

  def updateValue(
    dataNamedGraph: InternalIri,
    resourceIri: InternalIri,
    propertyIri: SmartIri,
    currentValueIri: InternalIri,
    newValueIri: InternalIri,
    value: ValueContentV2,
    valueCreator: InternalIri,
    valuePermissions: String,
    linkUpdates: Seq[SparqlTemplateLinkUpdate],
    creationDate: Instant,
  ): Task[Unit] =
    // Wrap the pure builder so TextValueType.hasTextValueTypeIri's invariant throw and computedValueHasXml's NotFoundException
    // (uncovered standoff class) become explicit defects (500), not a 404.
    ZIO
      .attempt(
        InsertValueQueryBuilder.createValueQuery(
          dataNamedGraph,
          resourceIri,
          propertyIri,
          newValueIri,
          Right(currentValueIri),
          value,
          linkUpdates,
          valueCreator,
          valuePermissions,
          creationDate,
        ),
      )
      .orDie
      .flatMap(update => triplestore.query(update))
}

object ValueRepo {
  val layer = ZLayer.derive[ValueRepo]
}
