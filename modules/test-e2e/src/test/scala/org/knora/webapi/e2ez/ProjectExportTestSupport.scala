/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.e2ez

import sttp.client4.*
import sttp.client4.httpclient.zio.HttpClientZioBackend
import sttp.model.*
import zio.*
import zio.json.*
import zio.json.ast.Json
import zio.nio.file.Files

import org.knora.bagit.BagIt
import org.knora.webapi.config.AppConfig
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.`export`.domain.DataTaskId
import org.knora.webapi.slice.`export`.domain.DataTaskStatus
import org.knora.webapi.slice.api.v3.Conflict
import org.knora.webapi.slice.api.v3.projects.DataTaskStatusResponse
import org.knora.webapi.slice.infrastructure.JwtService
import org.knora.webapi.slice.security.ScopeResolver
import org.knora.webapi.testservices.TestApiClient

/**
 * Helpers for E2E specs that drive the project export endpoints (`/v3/projects/{iri}/exports`) as root.
 */
object ProjectExportTestSupport {

  private def exportsUri(projectIri: String, skipAssets: Boolean, includeAdmin: Boolean) =
    uri"/v3/projects/$projectIri/exports".addParams(
      Map("skipAssets" -> skipAssets, "includeAdmin" -> includeAdmin).collect { case (name, true) => name -> "true" },
    )

  private def failure(message: String): Throwable = new RuntimeException(message)

  def deleteExportResponse(projectIri: String, id: DataTaskId): RIO[TestApiClient, Response[Either[String, Json]]] =
    TestApiClient.deleteJson[Json](uri"/v3/projects/$projectIri/exports/${id.value}", rootUser)

  def deleteExport(projectIri: String, id: DataTaskId): URIO[TestApiClient, Unit] =
    deleteExportResponse(projectIri, id).ignore

  def triggerExport(
    projectIri: String,
    skipAssets: Boolean = false,
    includeAdmin: Boolean = false,
  ): RIO[TestApiClient, DataTaskStatusResponse] = {
    val trigger =
      TestApiClient.postJson[DataTaskStatusResponse](exportsUri(projectIri, skipAssets, includeAdmin), rootUser)
    trigger.flatMap { response =>
      if (response.code == StatusCode.Conflict) {
        val existingId = for {
          errorStr <- response.body.left.toOption
          json     <- errorStr.fromJson[Conflict].toOption
          first    <- json.errors.headOption
          id       <- first.details.get("id")
        } yield id
        ZIO.foreachDiscard(existingId)(id => awaitAndDeleteExport(projectIri, DataTaskId.unsafeFrom(id))) *>
          trigger.flatMap { retried =>
            if (retried.code == StatusCode.Conflict)
              ZIO.fail(failure(s"Export of $projectIri still conflicts after the running export has ended"))
            else ZIO.fromEither(retried.body).mapError(failure)
          }
      } else ZIO.fromEither(response.body).mapError(failure)
    }
  }

  /** One status check: succeeds when completed, dies when failed, fails while still in progress. */
  def pollUntilCompleted(projectIri: String, id: DataTaskId): RIO[TestApiClient, DataTaskStatusResponse] =
    checkCompleted(TestApiClient.getJson[DataTaskStatusResponse](statusUri(projectIri, id), rootUser))

  /** As [[pollUntilCompleted]], with the request adjusted by `f`, e.g. to send a service token. */
  def pollUntilCompleted(
    projectIri: String,
    id: DataTaskId,
    f: Request[Either[String, DataTaskStatusResponse]] => Request[Either[String, DataTaskStatusResponse]],
  ): RIO[TestApiClient, DataTaskStatusResponse] =
    checkCompleted(TestApiClient.getJson[DataTaskStatusResponse](statusUri(projectIri, id), f))

  private def statusUri(projectIri: String, id: DataTaskId) = uri"/v3/projects/$projectIri/exports/${id.value}"

  private def checkCompleted(
    request: RIO[TestApiClient, Response[Either[String, DataTaskStatusResponse]]],
  ): RIO[TestApiClient, DataTaskStatusResponse] =
    request
      .flatMap(r => ZIO.fromEither(r.body).mapError(failure))
      .flatMap { status =>
        status.status match {
          case DataTaskStatus.Completed => ZIO.succeed(status)
          case DataTaskStatus.Failed    => ZIO.die(failure("Export failed"))
          case _                        => ZIO.fail(failure("Export still in progress"))
        }
      }

  private val pollSchedule = Schedule.spaced(500.millis) && Schedule.recurs(120)

  def awaitCompleted(projectIri: String, id: DataTaskId): RIO[TestApiClient, DataTaskStatusResponse] =
    pollUntilCompleted(projectIri, id).retry(pollSchedule)

  def awaitCompleted(
    projectIri: String,
    id: DataTaskId,
    f: Request[Either[String, DataTaskStatusResponse]] => Request[Either[String, DataTaskStatusResponse]],
  ): RIO[TestApiClient, DataTaskStatusResponse] =
    pollUntilCompleted(projectIri, id, f).retry(pollSchedule)

  /**
   * Waits while the export `id` is in progress, then deletes it as root; an export that is gone or ended is deleted
   * at once. Ignores every failure: it is a cleanup that must not mask the test's own result.
   */
  def awaitAndDeleteExport(projectIri: String, id: DataTaskId): URIO[TestApiClient, Unit] =
    TestApiClient
      .getJson[DataTaskStatusResponse](statusUri(projectIri, id), rootUser)
      .flatMap(r =>
        ZIO.fail(failure("Export still in progress")).when(r.body.exists(_.status == DataTaskStatus.InProgress)),
      )
      .retry(pollSchedule)
      .ignore *> deleteExport(projectIri, id)

  def listExports: RIO[TestApiClient, List[DataTaskStatusResponse]] =
    TestApiClient
      .getJson[List[DataTaskStatusResponse]](uri"/v3/projects/exports", rootUser)
      .flatMap(r => ZIO.fromEither(r.body).mapError(failure))

  /** Downloads the export zip of `id`, requested through the path of `projectIri`. */
  def downloadExport(projectIri: String, id: DataTaskId): RIO[AppConfig & ScopeResolver & JwtService, Array[Byte]] =
    ZIO.scoped {
      for {
        baseUrl  <- AppConfig.knoraApi(_.externalKnoraApiBaseUrl)
        scope    <- ZIO.serviceWithZIO[ScopeResolver](_.resolve(rootUser))
        jwt      <- ZIO.serviceWithZIO[JwtService](_.createJwt(rootUser.userIri, scope))
        be       <- HttpClientZioBackend.scoped()
        response <- basicRequest
                      .get(uri"$baseUrl/v3/projects/$projectIri/exports/${id.value}/download")
                      .auth
                      .bearer(jwt.jwtString)
                      .response(asByteArray)
                      .send(be)
        bytes <- ZIO.fromEither(response.body).mapError(failure)
      } yield bytes
    }

  /**
   * Triggers an export, waits until it is completed, runs `use` with its id and deletes the export afterwards, also
   * when `use` or the wait fails.
   */
  def withCompletedExport[R, A](projectIri: String, skipAssets: Boolean = false, includeAdmin: Boolean = false)(
    use: DataTaskId => RIO[R, A],
  ): RIO[R & TestApiClient, A] =
    ZIO.acquireReleaseWith(triggerExport(projectIri, skipAssets, includeAdmin))(status =>
      deleteExport(projectIri, status.id),
    )(status => awaitCompleted(projectIri, status.id) *> use(status.id))

  /** Validates the bag and returns the content of each payload file by its path below `data/`. */
  def readPayload(zipBytes: Array[Byte]): Task[Map[String, String]] =
    readPayloadBytes(zipBytes).map(_.map { case (path, content) => path -> new String(content.toArray, "UTF-8") })

  def readPayloadBytes(zipBytes: Array[Byte]): Task[Map[String, Chunk[Byte]]] =
    ZIO.scoped {
      for {
        tempDir       <- Files.createTempDirectoryScoped(Some("export-payload"), Seq.empty)
        zipPath        = tempDir / "export.zip"
        _             <- Files.writeBytes(zipPath, Chunk.fromArray(zipBytes))
        result        <- BagIt.readAndValidateZip(zipPath, Some(tempDir)).mapError(e => failure(s"Invalid export zip: $e"))
        (bag, bagRoot) = result
        contents      <- ZIO.foreach(bag.payloadFiles)(p => Files.readAllBytes(bagRoot / "data" / p.value).map(p.value -> _))
      } yield contents.toMap
    }
}
