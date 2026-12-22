/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.service

import cats.syntax.traverse.*
import zio.*

import org.knora.sparqlbuilder.Iri
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.rdf.VariableResultsRow
import org.knora.webapi.messages.v2.responder.standoffmessages.GetMappingResponseV2
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.common.contract.ContractFailure
import org.knora.webapi.slice.common.contract.ContractFailure.Refused
import org.knora.webapi.slice.common.contract.ContractFailure.Unavailable
import org.knora.webapi.slice.resources.contract.DescriptionValuesContract
import org.knora.webapi.slice.resources.contract.DescriptionValuesSurvey
import org.knora.webapi.slice.resources.contract.PlainTextCounts
import org.knora.webapi.slice.resources.domain.PlainTextToRichtext
import org.knora.webapi.slice.resources.repo.ConvertTextValuesQuery
import org.knora.webapi.slice.resources.repo.DescriptionValuesSurveyQuery
import org.knora.webapi.slice.resources.repo.MoveValuesToDescriptionQuery
import org.knora.webapi.slice.resources.repo.PlainTextValuesBatchQuery
import org.knora.webapi.slice.resources.repo.ResourcesWithDirectDescriptionQuery
import org.knora.webapi.slice.standoff.service.StandoffMappingService
import org.knora.webapi.store.triplestore.api.TriplestoreService

final case class DescriptionValuesContractLive(
  projectService: KnoraProjectService,
  triplestore: TriplestoreService,
  mappingService: StandoffMappingService,
) extends DescriptionValuesContract {

  private val TextValue = OntologyConstants.KnoraBase.TextValue

  override def survey(
    caller: User,
    shortcode: Shortcode,
    property: PropertyIri,
    classesToCheckForDirectDescriptions: Set[ResourceClassIri],
  ): IO[ContractFailure, DescriptionValuesSurvey] =
    for {
      graph     <- authorizeAndFindGraph(caller, shortcode)
      prop      <- toIri(property.toInternalSchema.toIri)
      rows      <- unavailable(triplestore.query(DescriptionValuesSurveyQuery.build(graph, prop)).map(_.results.bindings))
      classes   <- ZIO.foreach(classesToCheckForDirectDescriptions.toSeq)(c => toIri(c.toInternalSchema.toIri))
      resources <- if (classes.isEmpty) ZIO.succeed(Seq.empty[String])
                   else
                     unavailable(
                       triplestore.query(ResourcesWithDirectDescriptionQuery.build(graph, classes)).map(_.getCol("res")),
                     )
      mapping <- unavailable(mappingService.getMappingV2(StandoffMappingIri.StandardMapping))
      result  <- summarise(rows, resources, mapping)
    } yield result

  override def convertPlainText(
    caller: User,
    shortcode: Shortcode,
    property: PropertyIri,
    batchSize: Int,
  ): IO[ContractFailure, Int] =
    for {
      graph   <- authorizeAndFindGraph(caller, shortcode)
      _       <- ZIO.fail(Refused(s"The batch size must be positive, got $batchSize")).when(batchSize < 1)
      prop    <- toIri(property.toInternalSchema.toIri)
      mapping <- unavailable(mappingService.getMappingV2(StandoffMappingIri.StandardMapping))
      total   <- convertBatches(graph, prop, batchSize, mapping, 0, Set.empty)
    } yield total

  override def moveToDescription(
    caller: User,
    shortcode: Shortcode,
    property: PropertyIri,
  ): IO[ContractFailure, Int] =
    for {
      graph <- authorizeAndFindGraph(caller, shortcode)
      prop  <- toIri(property.toInternalSchema.toIri)
      count <- unavailable(
                 triplestore
                   .query(MoveValuesToDescriptionQuery.count(graph, prop))
                   .map(_.getFirstRowOrThrow.getRequired("count").toInt),
               )
      now <- Clock.instant
      _   <- unavailable(triplestore.query(MoveValuesToDescriptionQuery.build(graph, prop, now))).when(count > 0)
    } yield count

  private def convertBatches(
    graph: Iri,
    property: Iri,
    batchSize: Int,
    mapping: GetMappingResponseV2,
    converted: Int,
    previous: Set[String],
  ): IO[ContractFailure, Int] =
    for {
      rows <- unavailable(
                triplestore.query(PlainTextValuesBatchQuery.build(graph, property, batchSize)).map(_.results.bindings),
              )
      values = rows.map(_.getRequired("value")).distinct
      total <-
        if (values.isEmpty) ZIO.succeed(converted)
        else
          for {
            _ <- ZIO
                   .fail(
                     Refused(s"Converting the values made no progress; the batch starting at ${values.head} came back"),
                   )
                   .when(values.toSet == previous)
            update <- ZIO.fromEither(batchUpdate(graph, rows, mapping)).mapError(Refused(_))
            _      <- unavailable(triplestore.query(update))
            n      <- convertBatches(graph, property, batchSize, mapping, converted + values.size, values.toSet)
          } yield n
    } yield total

  /** The update converting every row of the batch, or the reason the first unconvertible row cannot be. */
  private def batchUpdate(
    graph: Iri,
    rows: Seq[VariableResultsRow],
    mapping: GetMappingResponseV2,
  ) =
    for {
      contents <- rows.distinctBy(_.getRequired("value")).traverse { row =>
                    val value = row.getRequired("value")
                    for {
                      iri     <- Iri.from(value)
                      content <- PlainTextToRichtext
                                   .toFormattedTextValue(
                                     row.getRequired("string"),
                                     row.get("language"),
                                     row.get("comment"),
                                     mapping,
                                   )
                                   .left
                                   .map(e => s"The text of value $value cannot be converted to richtext: $e")
                    } yield iri -> content
                  }
      update <- ConvertTextValuesQuery.build(graph, contents)
    } yield update

  private def summarise(
    rows: Seq[VariableResultsRow],
    resources: Seq[String],
    mapping: GetMappingResponseV2,
  ): IO[ContractFailure, DescriptionValuesSurvey] = {
    val standard = OntologyConstants.KnoraBase.StandardMapping
    val plain    = rows.filter(r => r.get("type").contains(TextValue) && r.get("mapping").isEmpty)
    val counts   = PlainTextCounts(
      current = plain.count(r => isCurrent(r) && !isDeleted(r)),
      earlierVersions = plain.count(r => !isCurrent(r) && !isDeleted(r)),
      deleted = plain.count(isDeleted),
    )
    val unconvertible = plain
      .filter(r => PlainTextToRichtext.toTextWithStandoff(r.get("string").getOrElse(""), mapping).isLeft)
      .map(_.getRequired("value"))
    val nonText = rows.filterNot(_.get("type").contains(TextValue)).map(_.getRequired("value"))
    val custom  = rows.filter(r => r.get("mapping").exists(_ != standard)).map(_.getRequired("value"))
    for {
      unconvertibleIris <- ZIO.foreach(unconvertible.distinct)(parse(ValueIri.from, _))
      nonTextIris       <- ZIO.foreach(nonText.distinct)(parse(ValueIri.from, _))
      customIris        <- ZIO.foreach(custom.distinct)(parse(ValueIri.from, _))
      resourceIris      <- ZIO.foreach(resources.distinct)(parse(ResourceIri.from, _))
    } yield DescriptionValuesSurvey(
      rows.filter(isCurrent).map(_.getRequired("value")).distinct.size,
      counts,
      unconvertibleIris,
      nonTextIris,
      customIris,
      resourceIris,
    )
  }

  private def isCurrent(row: VariableResultsRow): Boolean = row.get("isCurrent").contains("true")
  private def isDeleted(row: VariableResultsRow): Boolean = row.get("isDeleted").contains("true")

  private def parse[A](from: String => Either[String, A], value: String): IO[ContractFailure, A] =
    ZIO.fromEither(from(value)).mapError(e => Refused(s"Unexpected IRI in the project data: $e"))

  private def toIri(value: String): IO[ContractFailure, Iri] =
    ZIO.fromEither(Iri.from(value)).mapError(e => Refused(s"Not a usable IRI: $e"))

  private def authorizeAndFindGraph(caller: User, shortcode: Shortcode): IO[ContractFailure, Iri] =
    for {
      _       <- ZIO.fail(Refused("Only a system administrator may do this")).unless(caller.isSystemAdmin)
      project <- unavailable(projectService.findByShortcode(shortcode))
                   .someOrFail(Refused(s"Project ${shortcode.value} not found"))
      graph <- toIri(projectService.getDataGraphForProject(project: KnoraProject).value)
    } yield graph

  private def unavailable[A](task: Task[A]): IO[ContractFailure, A] =
    task.mapError(e => Unavailable(Option(e.getMessage).getOrElse(e.getClass.getSimpleName)))
}

object DescriptionValuesContractLive {
  val layer = ZLayer.derive[DescriptionValuesContractLive]
}
