/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import zio.*

import java.time.Instant

import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.domain.ServiceName

enum ExportOwner {
  case People
  case Service(name: ServiceName)
}

final case class ExportKind(
  projectIri: ProjectIri,
  includesAssets: Boolean,
  includesAdmin: Boolean,
  owner: ExportOwner,
)

object ExportKind {
  def of(task: CurrentDataTask): ExportKind =
    ExportKind(
      task.projectIri,
      task.includesAssets.contains(true),
      task.includesAdmin.contains(true),
      task.createdBy match {
        case TaskCreator.ByUser(_)       => ExportOwner.People
        case TaskCreator.ByService(name) => ExportOwner.Service(name)
      },
    )
}

object ExportRetention {

  val Lifetime: Duration = 30.days

  val byAge: Ordering[CurrentDataTask] = Ordering.by(task => (task.createdAt, task.id.value))

  def toDelete(
    exports: Iterable[CurrentDataTask],
    downloading: Set[DataTaskId],
    budgetInBytes: Long,
    now: Instant,
  ): Set[DataTaskId] = {
    val oldestFirst = exports.toList.sorted(using byAge)
    val due         = oldestFirst.filter(e => isExpired(e, now) || isSuperseded(e, oldestFirst)).map(_.id).toSet
    val completed   = oldestFirst.filter(e => e.isCompleted && !due(e.id))
    (due -- downloading) ++ overBudget(completed, downloading, budgetInBytes)
  }

  def toMakeRoom(
    exports: Iterable[CurrentDataTask],
    downloading: Set[DataTaskId],
    missingBytes: Long,
  ): Set[DataTaskId] = {
    val deletable = exports.toList.sorted(using byAge).filter(e => e.isCompleted && !downloading(e.id))
    if (deletable.map(size).sum < missingBytes) Set.empty else oldestUntil(missingBytes, deletable)
  }

  private def oldestUntil(bytes: Long, oldestFirst: List[CurrentDataTask]): Set[DataTaskId] =
    oldestFirst
      .foldLeft((bytes, Set.empty[DataTaskId])) { case ((remaining, ids), e) =>
        if (remaining > 0) (remaining - size(e), ids + e.id) else (remaining, ids)
      }
      ._2

  private def isSuperseded(task: CurrentDataTask, all: List[CurrentDataTask]): Boolean =
    !task.isInProgress && all.exists(other =>
      byAge.gt(other, task) &&
        (other.isCompleted || (task.isFailed && other.isFailed)) &&
        ExportKind.of(other) == ExportKind.of(task),
    )

  private def overBudget(
    completedOldestFirst: List[CurrentDataTask],
    downloading: Set[DataTaskId],
    budgetInBytes: Long,
  ): Set[DataTaskId] = {
    val excess = completedOldestFirst.map(size).sum - budgetInBytes
    oldestUntil(excess, completedOldestFirst.dropRight(1).filterNot(e => downloading(e.id)))
  }

  private def size(task: CurrentDataTask): Long = task.sizeInBytes.getOrElse(0L)

  private def isExpired(task: CurrentDataTask, now: Instant): Boolean =
    !task.isInProgress && !task.finishedAt.getOrElse(task.createdAt).plus(Lifetime).isAfter(now)
}
