/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import sttp.tapir.Schema
import sttp.tapir.Validator
import zio.*
import zio.json.JsonCodec

import java.time.Instant
import java.util.UUID

import dsp.valueobjects.UuidUtil
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.api.admin.Codecs.TapirCodec
import org.knora.webapi.slice.api.admin.Codecs.TapirCodec.StringCodec
import org.knora.webapi.slice.api.admin.Codecs.ZioJsonCodec
import org.knora.webapi.slice.common.StringValueCompanion
import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.slice.common.WithFrom

final case class DataTaskId private (value: String) extends StringValue
object DataTaskId                                   extends StringValueCompanion[DataTaskId] {
  given JsonCodec[DataTaskId]   = ZioJsonCodec.stringCodec(from)
  given StringCodec[DataTaskId] = TapirCodec.stringCodec(from)
  given Schema[DataTaskId]      = Schema.string.description("A unique identifier.")

  def from(str: String): Either[String, DataTaskId] =
    UuidUtil
      .base64Decode(str)
      .toEither
      .fold(_ => Left(s"Invalid id: '$str' is not a DataTaskId."), _ => Right(DataTaskId(str)))

  def makeNew: UIO[DataTaskId] = Random.nextUUID.map(UuidUtil.base64Encode).map(DataTaskId(_))
}

enum DataTaskStatus(val responseStr: String) {
  case InProgress extends DataTaskStatus("in_progress")
  case Completed  extends DataTaskStatus("completed")
  case Failed     extends DataTaskStatus("failed")
}

object DataTaskStatus extends WithFrom[String, DataTaskStatus] {

  private val expectedValues = s"'${values.map(_.responseStr).mkString(",")}'"

  given JsonCodec[DataTaskStatus]   = JsonCodec.string.transformOrFail(from, _.responseStr)
  given StringCodec[DataTaskStatus] = TapirCodec.stringCodec(from, _.responseStr)
  given Schema[DataTaskStatus]      = Schema.string
    .description(s"The status of a task. One of $expectedValues expected.")
    .validate(Validator.enumeration(values.toList))

  def from(str: String): Either[String, DataTaskStatus] =
    DataTaskStatus.values
      .find(_.responseStr == str.toLowerCase)
      .toRight(s"Unknown status $str, expected one of $expectedValues.")
}

final case class CurrentDataTask private (
  id: DataTaskId,
  projectIri: ProjectIri,
  status: DataTaskStatus,
  createdBy: TaskCreator,
  createdAt: Instant,
  errorMessage: Option[String] = None,
  // The project user imported data is attributed to. Distinct from `createdBy` (who triggered the task, for audit).
  // Only set for data-graph imports; `None` for exports and migration imports.
  onBehalfOf: Option[UserIri],
  includesAdmin: Option[Boolean],
  includesAssets: Option[Boolean],
  sizeInBytes: Option[Long],
  finishedAt: Option[Instant],
) { self =>
  def countingUnrecordedContentAsIncluded: CurrentDataTask =
    self.copy(
      includesAdmin = self.includesAdmin.orElse(Some(true)),
      includesAssets = self.includesAssets.orElse(Some(true)),
    )

  def withUnrecorded(finishedAt: Instant, sizeInBytes: Option[Long] = None): CurrentDataTask =
    self.copy(
      sizeInBytes = self.sizeInBytes.orElse(sizeInBytes),
      finishedAt = self.finishedAt.orElse(Some(finishedAt)),
    )

  def complete(at: Instant, sizeInBytes: Option[Long] = None): Either[StateFailedError, CurrentDataTask] =
    self.status match
      case DataTaskStatus.Completed  => Right(self)
      case DataTaskStatus.Failed     => Left(StateFailedError(self))
      case DataTaskStatus.InProgress =>
        Right(self.copy(status = DataTaskStatus.Completed, finishedAt = Some(at), sizeInBytes = sizeInBytes))

  def fail(at: Instant, message: String): Either[StateCompletedError, CurrentDataTask] = self.status match
    case DataTaskStatus.Completed  => Left(StateCompletedError(self))
    case DataTaskStatus.Failed     => Right(self)
    case DataTaskStatus.InProgress =>
      Right(self.copy(status = DataTaskStatus.Failed, finishedAt = Some(at), errorMessage = Some(message)))

  def isInProgress: Boolean = status == DataTaskStatus.InProgress
  def isFailed: Boolean     = status == DataTaskStatus.Failed
  def isCompleted: Boolean  = status == DataTaskStatus.Completed
}

object CurrentDataTask {
  def makeNew(
    projectIri: ProjectIri,
    createdBy: TaskCreator,
    onBehalfOf: Option[UserIri] = None,
    includesAdmin: Option[Boolean] = None,
    includesAssets: Option[Boolean] = None,
  ): UIO[CurrentDataTask] =
    for {
      id  <- DataTaskId.makeNew
      now <- Clock.instant
    } yield CurrentDataTask(
      id,
      projectIri,
      DataTaskStatus.InProgress,
      createdBy,
      now,
      onBehalfOf = onBehalfOf,
      includesAdmin = includesAdmin,
      includesAssets = includesAssets,
      sizeInBytes = None,
      finishedAt = None,
    )

  def restore(
    id: DataTaskId,
    projectIri: ProjectIri,
    status: DataTaskStatus,
    createdBy: TaskCreator,
    createdAt: Instant,
    errorMessage: Option[String] = None,
    onBehalfOf: Option[UserIri] = None,
    includesAdmin: Option[Boolean] = None,
    includesAssets: Option[Boolean] = None,
    sizeInBytes: Option[Long] = None,
    finishedAt: Option[Instant] = None,
  ): CurrentDataTask =
    CurrentDataTask(
      id,
      projectIri,
      status,
      createdBy,
      createdAt,
      errorMessage,
      onBehalfOf,
      includesAdmin,
      includesAssets,
      sizeInBytes,
      finishedAt,
    )
}
