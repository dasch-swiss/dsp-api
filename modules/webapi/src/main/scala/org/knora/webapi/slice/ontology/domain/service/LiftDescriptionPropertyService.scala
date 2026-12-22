/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import zio.*

import java.time.Instant

import dsp.errors.BadRequestException
import dsp.errors.EditConflictException
import dsp.errors.ForbiddenException
import dsp.errors.NotFoundException
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadClassInfoV2
import org.knora.webapi.responders.IriLocker
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.api.ProjectAdminGrant
import org.knora.webapi.slice.ontology.domain.model.LiftMode
import org.knora.webapi.slice.ontology.domain.model.LiftReport
import org.knora.webapi.slice.ontology.domain.model.RelaxedCardinality
import org.knora.webapi.slice.ontology.gateways.DescriptionValues
import org.knora.webapi.slice.ontology.gateways.DescriptionValuesFailure
import org.knora.webapi.slice.ontology.gateways.DescriptionValuesRefused
import org.knora.webapi.slice.ontology.gateways.DescriptionValuesUnavailableException
import org.knora.webapi.slice.ontology.gateways.PlainTextValues
import org.knora.webapi.slice.ontology.gateways.PropertyValuesSurvey
import org.knora.webapi.slice.ontology.repo.FoldDescriptionPropertyQuery
import org.knora.webapi.slice.ontology.repo.ReparentDescriptionPropertyQuery
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.repo.service.OntologyCache.ONTOLOGY_CACHE_LOCK_IRI
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

/**
 * Lifts a description property to `knora-base:hasDescription`: converts its plain text to richtext, for a fold moves
 * its values to the resources' descriptions, then changes the ontology. Every step can be repeated, so a lift that
 * failed part-way is finished by sending the same request again.
 *
 * The ontology lock is held while the lift is assessed and again while the ontology changes, not while the values
 * are written; values written in between are caught by the second assessment.
 */
final case class LiftDescriptionPropertyService(
  ontologyCache: OntologyCache,
  ontologyCacheHelpers: OntologyCacheHelpers,
  ontologyTriplestoreHelpers: OntologyTriplestoreHelpers,
  descriptionValues: DescriptionValues,
  triplestoreService: TriplestoreService,
  stringFormatter: StringFormatter,
) {
  import LiftDescriptionPropertyService.*

  private given StringFormatter = stringFormatter

  def lift(
    grant: ProjectAdminGrant,
    propertyIri: PropertyIri,
    mode: LiftMode,
    lastModificationDate: Instant,
    dryRun: Boolean,
  ): Task[LiftReport] =
    Random.nextUUID.flatMap { requestId =>
      def locked[A](task: Task[A]): Task[A] = IriLocker.runWithIriLock(requestId, ONTOLOGY_CACHE_LOCK_IRI)(task)
      val steps                             = stepsFor(mode, propertyIri, lastModificationDate)
      locked(assess(grant, propertyIri, mode, lastModificationDate, steps)).flatMap { assessed =>
        if dryRun then ZIO.succeed(assessed.report)
        else if assessed.report.refusals.nonEmpty then
          ZIO.fail(BadRequestException(s"The property cannot be lifted: ${assessed.report.refusals.mkString("; ")}"))
        else
          for {
            written <- writeValues(grant, propertyIri, steps)
            _       <- locked(changeOntology(grant, propertyIri, lastModificationDate, assessed.classes, steps))
            // Value writes do not take the ontology lock: one can land between the last survey and the change.
            swept <- writeValues(grant, propertyIri, steps)
          } yield assessed.report.copy(
            converted = written._1 + swept._1,
            moved = written._2 + swept._2,
            ontologyChanged = true,
          )
      }
    }

  /** Everything that depends on the mode. */
  private final case class Steps(
    moveValues: (User, Shortcode, PropertyIri) => Task[Int],
    valuesLeft: PropertyValuesSurvey => Boolean,
    update: UIO[Update],
    isLifted: (OntologyCacheData, SmartIri) => Boolean,
  )

  private def stepsFor(mode: LiftMode, propertyIri: PropertyIri, lastModificationDate: Instant): Steps = mode match {
    case LiftMode.Fold =>
      Steps(
        (user, shortcode, property) =>
          descriptionValues.moveToDescriptions(user, shortcode, property).mapError(failure),
        s => s.currentValues > 0 || s.plainTextValues.total > 0,
        FoldDescriptionPropertyQuery.build(propertyIri, lastModificationDate),
        (cache, property) => !cache.allPropertyDefs.contains(property),
      )
    case LiftMode.Reparent =>
      Steps(
        (_, _, _) => ZIO.succeed(0),
        _.plainTextValues.total > 0,
        ReparentDescriptionPropertyQuery.build(propertyIri, lastModificationDate),
        isDescriptionProperty(_, _),
      )
  }

  private final case class Assessment(report: LiftReport, classes: Seq[ReadClassInfoV2])

  /** Validates the request and reports what the lift would do and what forbids it. Runs under the ontology lock. */
  private def assess(
    grant: ProjectAdminGrant,
    propertyIri: PropertyIri,
    mode: LiftMode,
    lastModificationDate: Instant,
    steps: Steps,
  ): Task[Assessment] = {
    val ontologyIri = propertyIri.ontologyIri
    val property    = propertyIri.toInternalSchema
    for {
      _        <- ontologyCacheHelpers.validateOntologyAndPropertyIrisForUpdate(ontologyIri, propertyIri)
      cache    <- ontologyCache.getCacheData
      ontology <- ZIO
                    .fromOption(cache.ontologies.get(ontologyIri.toInternalSchema))
                    .orElseFail(NotFoundException(s"Ontology ${ontologyIri.toComplexSchema} not found"))
      _ <- ZIO
             .fail(
               ForbiddenException(
                 s"Ontology ${ontologyIri.toComplexSchema} does not belong to project ${grant.project.id.value}.",
               ),
             )
             .unless(ontology.projectIri.contains(grant.project.id))
      _ <- ZIO
             .fromOption(ontology.properties.get(property))
             .orElseFail(NotFoundException(s"Property ${propertyIri.toComplexSchema} does not exist"))
      _ <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(ontologyIri, lastModificationDate)

      classes            = affectedClasses(cache, property)
      loadFailure       <- loadFailureAfter(propertyIri, steps)
      ontologyRefusals   = schemaRefusals(cache, property, grant.project.id, mode) ++ loadFailure
      surveyed          <- survey(grant, propertyIri, classes)
      (values, refusals) = surveyed match {
                             case Right(s)     => (s, ontologyRefusals ++ surveyRefusals(s, mode))
                             case Left(reason) => (emptySurvey, ontologyRefusals :+ reason)
                           }
    } yield Assessment(
      describe(mode, property, classes, values, refusals, externalSuperProperties(cache, property)),
      classes,
    )
  }

  /** Why the ontologies would no longer load after the ontology change, which is refused then. */
  private def loadFailureAfter(propertyIri: PropertyIri, steps: Steps): Task[Option[String]] =
    steps.update
      .flatMap(ontologyCache.loadFailureAfter(propertyIri.ontologyIri, _))
      .map(_.map(reason => s"The ontologies would no longer load after the lift: $reason"))

  /** The survey, or the reason the data refuses to be surveyed. */
  private def survey(
    grant: ProjectAdminGrant,
    propertyIri: PropertyIri,
    classes: Seq[ReadClassInfoV2],
  ): Task[Either[String, PropertyValuesSurvey]] =
    descriptionValues
      .survey(grant.user, grant.project.shortcode, propertyIri, classes.map(_.resourceClassIri).toSet)
      .map(Right(_))
      .catchAll {
        case DescriptionValuesRefused(reason)         => ZIO.succeed(Left(reason))
        case u: DescriptionValuesUnavailableException => ZIO.fail(u)
      }

  /** Converts the plain text and, for a fold, moves the values; returns the numbers converted and moved. Not locked. */
  private def writeValues(grant: ProjectAdminGrant, propertyIri: PropertyIri, steps: Steps): Task[(Int, Int)] =
    for {
      converted <- descriptionValues
                     .convertPlainText(grant.user, grant.project.shortcode, propertyIri, ConversionBatchSize)
                     .mapError(failure)
      moved <- steps.moveValues(grant.user, grant.project.shortcode, propertyIri)
    } yield (converted, moved)

  /**
   * Refuses when values were written to the property since the assessment, or when the ontologies would no longer
   * load after the change, then changes the ontology and checks from the refreshed cache that the change took. Runs
   * under the ontology lock.
   */
  private def changeOntology(
    grant: ProjectAdminGrant,
    propertyIri: PropertyIri,
    lastModificationDate: Instant,
    classes: Seq[ReadClassInfoV2],
    steps: Steps,
  ): Task[Unit] = {
    val property = propertyIri.toInternalSchema
    for {
      _        <- ontologyTriplestoreHelpers.checkOntologyLastModificationDate(propertyIri.ontologyIri, lastModificationDate)
      surveyed <- survey(grant, propertyIri, classes)
      _        <- ZIO.foreachDiscard(surveyed.toOption)(s =>
             ZIO
               .fail(
                 BadRequestException(
                   s"Values were written to ${external(property)} while it was being lifted; send the request again.",
                 ),
               )
               .when(steps.valuesLeft(s)),
           ) // a refused survey cannot happen here: the first one was accepted
      _      <- loadFailureAfter(propertyIri, steps).flatMap(ZIO.foreachDiscard(_)(r => ZIO.fail(BadRequestException(r))))
      update <- steps.update
      _      <- triplestoreService.query(update) *> ontologyCache.refreshCache()
      cache  <- ontologyCache.getCacheData
      _      <- ZIO
             .fail(
               EditConflictException(
                 s"The ontology ${propertyIri.ontologyIri.toComplexSchema} was changed by someone else; " +
                   s"${external(property)} was not lifted. Reload the ontology and send the request again.",
               ),
             )
             .unless(steps.isLifted(cache, property))
    } yield ()
  }
}

object LiftDescriptionPropertyService {

  val layer = ZLayer.derive[LiftDescriptionPropertyService]

  private val ConversionBatchSize = 500

  private val emptySurvey =
    PropertyValuesSurvey(0, PlainTextValues(0, 0, 0), Seq.empty, Seq.empty, Seq.empty, Seq.empty)

  private def failure(f: DescriptionValuesFailure): Throwable = f match {
    case DescriptionValuesRefused(reason)         => BadRequestException(reason)
    case u: DescriptionValuesUnavailableException => u
  }

  private def external(iri: SmartIri): String = iri.toOntologySchema(ApiV2Complex).toString

  private def hasDescription(using StringFormatter): SmartIri =
    summon[StringFormatter].toSmartIri(OntologyConstants.KnoraBase.HasDescription, requireInternal = true)

  private def hasValue(using StringFormatter): SmartIri =
    summon[StringFormatter].toSmartIri(OntologyConstants.KnoraBase.HasValue, requireInternal = true)

  private def isDescriptionProperty(cache: OntologyCacheData, property: SmartIri)(using StringFormatter): Boolean =
    cache.subPropertyOfRelations.get(property).exists(_.contains(hasDescription))

  private def directSuperProperties(cache: OntologyCacheData, property: SmartIri): Set[SmartIri] =
    cache.allPropertyDefs.get(property).map(_.subPropertyOf).getOrElse(Set.empty)

  /** The property's mappings to vocabularies outside dsp-api, such as `dcterms:description`. */
  def externalSuperProperties(cache: OntologyCacheData, property: SmartIri): Seq[SmartIri] =
    directSuperProperties(cache, property).filterNot(_.isKnoraDefinitionIri).toSeq.sortBy(_.toString)

  /** The resource classes with a cardinality on `property`, own or inherited. */
  def affectedClasses(cache: OntologyCacheData, property: SmartIri): Seq[ReadClassInfoV2] =
    cache.ontologies.values
      .flatMap(_.classes.values)
      .filter(c => c.isResourceClass && c.allCardinalities.contains(property))
      .toSeq
      .sortBy(_.entityInfoContent.classIri.toString)

  /** Every reason the ontology forbids the lift, in either mode. */
  def schemaRefusals(
    cache: OntologyCacheData,
    property: SmartIri,
    projectIri: ProjectIri,
    mode: LiftMode,
  )(using StringFormatter): Seq[String] = {
    val name    = external(property)
    val classes = affectedClasses(cache, property)

    val notText = cache.allPropertyDefs
      .get(property)
      .flatMap(
        _.getPredicateIriObject(summon[StringFormatter].toSmartIri(OntologyConstants.KnoraBase.ObjectClassConstraint)),
      )
      .filterNot(_.toString == OntologyConstants.KnoraBase.TextValue)
      .map(c => s"Property $name does not take text values; its object class constraint is ${external(c)}.")

    val foreignClasses = cache.ontologies.values
      .filterNot(_.projectIri.contains(projectIri))
      .flatMap(_.classes.values)
      .filter(_.allCardinalities.contains(property))
      .map(c => s"Class ${external(c.entityInfoContent.classIri)} of another project has a cardinality on $name.")
      .toSeq
      .sorted

    val subProperties = cache.superPropertyOfRelations.get(property).getOrElse(Set.empty[SmartIri]) - property
    val withSub       =
      if subProperties.isEmpty then Seq.empty
      else
        Seq(
          s"Property $name has subproperties (${subProperties.map(external).toSeq.sorted.mkString(", ")}) and cannot be lifted.",
        )

    val otherSupers = directSuperProperties(cache, property)
      .filter(s => s.isKnoraDefinitionIri && s != hasValue && s != hasDescription)
      .map(s =>
        s"Property $name is a subproperty of ${external(s)}; only a subproperty of knora-base:hasValue can be lifted.",
      )
      .toSeq
      .sorted

    val modeRefusals = mode match {
      case LiftMode.Fold =>
        val clashing = classes.flatMap { c =>
          (c.allCardinalities.keySet - property - hasDescription)
            .filter(isDescriptionProperty(cache, _))
            .toSeq
            .sortBy(_.toString)
            .map { other =>
              s"Class ${external(c.entityInfoContent.classIri)} has a cardinality on $name and on the description property ${external(other)}."
            }
        }
        val ownOntology = property.getOntologyFromEntity
        val elsewhere   =
          cache.ontologies
            .filter((iri, o) => iri != ownOntology && o.projectIri.contains(projectIri))
            .values
            .flatMap(_.classes.values)
            .filter(_.entityInfoContent.directCardinalities.contains(property))
            .map(c =>
              s"Class ${external(c.entityInfoContent.classIri)} in another ontology has a cardinality on $name; a fold removes only the cardinalities in the property's own ontology.",
            )
            .toSeq
            .sorted
        clashing ++ elsewhere
      case LiftMode.Reparent =>
        if isDescriptionProperty(cache, property) then
          Seq(s"Property $name is already a subproperty of knora-base:hasDescription.")
        else Seq.empty
    }

    notText.toSeq ++ foreignClasses ++ withSub ++ otherSupers ++ modeRefusals
  }

  /** Every reason the project's values forbid the lift. */
  def surveyRefusals(survey: PropertyValuesSurvey, mode: LiftMode): Seq[String] = {
    val nonText =
      if survey.nonTextValues.isEmpty then Seq.empty
      else Seq(s"These values are not text: ${survey.nonTextValues.map(_.value).mkString(", ")}.")
    val customMapping =
      if survey.customMappingValues.isEmpty then Seq.empty
      else
        Seq(s"These values use a custom standoff mapping: ${survey.customMappingValues.map(_.value).mkString(", ")}.")
    val unconvertible =
      if survey.unconvertibleValues.isEmpty then Seq.empty
      else
        Seq(
          s"The text of these values cannot be converted to richtext: ${survey.unconvertibleValues.map(_.value).mkString(", ")}.",
        )
    val withDescription = mode match {
      case LiftMode.Reparent if survey.resourcesWithDescription.nonEmpty =>
        Seq(
          s"These resources already have a description: ${survey.resourcesWithDescription.map(_.value).mkString(", ")}.",
        )
      case _ => Seq.empty
    }
    nonText ++ customMapping ++ unconvertible ++ withDescription
  }

  /** The report of a lift that has not run yet. */
  def describe(
    mode: LiftMode,
    property: SmartIri,
    classes: Seq[ReadClassInfoV2],
    survey: PropertyValuesSurvey,
    refusals: Seq[String],
    externalSupers: Seq[SmartIri],
  ): LiftReport = {
    val fold = mode == LiftMode.Fold
    LiftReport(
      mode = mode,
      valuesToMove = if fold then survey.currentValues else 0,
      plainTextToConvert = survey.plainTextValues,
      relaxedCardinalities =
        if fold then
          classes.flatMap { c =>
            c.entityInfoContent.directCardinalities.get(property).map { info =>
              RelaxedCardinality(c.resourceClassIri, info.cardinality.toString, info.guiOrder)
            }
          }
        else Seq.empty,
      warnings =
        if fold then
          Seq(
            s"The property ${external(property)} will no longer exist after the lift; saved queries and clients that use it stop working.",
          ) ++ externalSupers.map(s =>
            s"The mapping of ${external(property)} to $s is lost with it; knora-base:hasDescription keeps only its own mappings.",
          )
        else Seq.empty,
      refusals = refusals,
      converted = 0,
      moved = 0,
      ontologyChanged = false,
    )
  }
}
