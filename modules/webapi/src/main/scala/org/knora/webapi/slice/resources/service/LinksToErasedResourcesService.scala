/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.service

import zio.*

import dsp.errors.ConflictException
import dsp.errors.InconsistentRepositoryDataException
import org.knora.sparqlbuilder.Iri
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.resources.repo.RemoveLinksToResourceQuery
import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.api.TriplestoreService

final case class LinksToErasedResourcesSummary(
  projects: Int = 0,
  projectsFailed: Int = 0,
  targets: Int = 0,
  targetsFailed: Int = 0,
  links: Int = 0,
  targetsKept: Int = 0,
) {
  def +(other: LinksToErasedResourcesSummary): LinksToErasedResourcesSummary =
    LinksToErasedResourcesSummary(
      projects + other.projects,
      projectsFailed + other.projectsFailed,
      targets + other.targets,
      targetsFailed + other.targetsFailed,
      links + other.links,
      targetsKept + other.targetsKept,
    )

  def describe: String =
    s"projects=$projects projectsFailed=$projectsFailed $describeTargets"

  def describeTargets: String =
    s"targets=$targets targetsFailed=$targetsFailed links=$links targetsKept=$targetsKept"
}

final class LinksToErasedResourcesService private[service] (
  triplestore: TriplestoreService,
  private[service] val running: Ref[Boolean],
) {

  def start(projects: Seq[KnoraProject]): IO[ConflictException, Unit] =
    ZIO.uninterruptibleMask { restore =>
      running.getAndSet(true).flatMap { busy =>
        if (busy)
          ZIO.fail(ConflictException("A removal of links to erased resources is already running on this instance"))
        else RequestWrites.forkDetached(restore(runAll(projects)).ensuring(running.set(false)))
      }
    }

  def isNeeded(project: KnoraProject): Task[Boolean] =
    toIri(ProjectService.projectDataNamedGraphV2(project).value)
      .flatMap(graph => triplestore.query(RemoveLinksToResourceQuery.hasRemovableLinks(graph)))

  def runAll(projects: Seq[KnoraProject]): UIO[LinksToErasedResourcesSummary] =
    for {
      summary <- ZIO.foldLeft(projects)(LinksToErasedResourcesSummary())((total, p) => run(p).map(total + _))
      line     = s"removal of links to erased resources of all projects finished: ${summary.describe}"
      _       <- if (summary.projectsFailed > 0) ZIO.logError(line)
           else if (summary.targetsKept > 0) ZIO.logWarning(line)
           else ZIO.logInfo(line)
    } yield summary

  def run(project: KnoraProject): UIO[LinksToErasedResourcesSummary] =
    ZIO.logAnnotate("shortcode", project.shortcode.value) {
      Ref.make(LinksToErasedResourcesSummary(projects = 1)).flatMap { summary =>
        removeAll(project, summary).catchAllCause { cause =>
          logFailure("removal of links to erased resources", cause) *> summary.update(_.copy(projectsFailed = 1))
        } *> summary.get
      }
    }

  private def removeAll(project: KnoraProject, summary: Ref[LinksToErasedResourcesSummary]): Task[Unit] =
    for {
      graph   <- toIri(ProjectService.projectDataNamedGraphV2(project).value)
      targets <- missingTargets(graph)
      _       <- summary.update(_.copy(targets = targets.size))
      _       <- ZIO.logInfo(s"removal of links to erased resources started: targets=${targets.size}")
      failed  <- ZIO.filter(targets)(removeLinks(graph, _, summary))
      kept    <- missingTargets(graph).map(_.diff(failed)).unless(targets.isEmpty).map(_.getOrElse(Seq.empty))
      _       <- summary.update(_.copy(targetsKept = kept.size))
      _       <- ZIO.foreachDiscard(kept)(t => ZIO.logWarning(s"links to a missing resource kept: target=$t"))
      result  <- summary.get
      line     = s"removal of links to erased resources finished: ${result.describeTargets}"
      _       <- if (failed.isEmpty) ZIO.logInfo(line) else ZIO.logError(line)
    } yield ()

  private def missingTargets(graph: Iri): Task[Seq[String]] =
    triplestore.query(RemoveLinksToResourceQuery.selectMissingTargets(graph)).map(_.getCol("target"))

  private def removeLinks(graph: Iri, target: String, summary: Ref[LinksToErasedResourcesSummary]): UIO[Boolean] =
    toIri(target)
      .flatMap(removeLinks(graph, _))
      .foldCauseZIO(
        cause =>
          logFailure(s"removal of links to erased resource $target", cause) *>
            summary.update(s => s.copy(projectsFailed = 1, targetsFailed = s.targetsFailed + 1)).as(true),
        links => summary.update(s => s.copy(links = s.links + links)).as(false),
      )

  private def removeLinks(graph: Iri, target: Iri): Task[Int] =
    for {
      rows <-
        triplestore.query(RemoveLinksToResourceQuery.selectRemovableLinkValues(graph, target)).map(_.map(_.rowMap))
      _ <- ZIO.foreachDiscard(rows) { row =>
             ZIO.logInfo(
               s"removing link to erased resource: source=${row("linkSource")} property=${row("linkValueProp")} " +
                 s"linkValue=${row("linkValue")} target=${target.value} versions=${row("versions")}",
             )
           }
      _ <- triplestore.query(RemoveLinksToResourceQuery.removeLinksToMissing(graph, target)).unless(rows.isEmpty)
    } yield rows.size

  private def logFailure(what: String, cause: Cause[Throwable]): UIO[Unit] =
    ZIO.logError(s"$what failed with ${cause.squash.getClass.getName}")

  private def toIri(value: String): IO[InconsistentRepositoryDataException, Iri] =
    ZIO.fromEither(Iri.from(value)).mapError(InconsistentRepositoryDataException(_))
}

object LinksToErasedResourcesService {
  val layer: URLayer[TriplestoreService, LinksToErasedResourcesService] =
    ZLayer.fromZIO(
      for {
        triplestore <- ZIO.service[TriplestoreService]
        running     <- Ref.make(false)
      } yield new LinksToErasedResourcesService(triplestore, running),
    )
}
