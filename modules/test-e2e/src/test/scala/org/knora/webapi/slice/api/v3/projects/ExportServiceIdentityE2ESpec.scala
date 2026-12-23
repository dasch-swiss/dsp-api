/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3.projects

import org.junit.runner.RunWith
import sttp.client4.*
import sttp.model.*
import zio.*
import zio.json.*
import zio.json.ast.Json
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.config.KnoraApi
import org.knora.webapi.e2ez.ProjectExportTestSupport.*
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.`export`.domain.DataTaskId
import org.knora.webapi.testservices.TestApiClient

/** The export endpoints called with a service token, against the key that this module's configuration trusts. */
@RunWith(classOf[DspZTestJUnitRunner])
class ExportServiceIdentityE2ESpec extends E2EZSpec {

  override def rdfDataObjects: List[RdfDataObject] = incunabulaRdfOntologyAndData

  private val projectIri = incunabulaProjectIri.value

  private def bearer[A](token: String): Request[A] => Request[A] = _.auth.bearer(token)

  private def failure(message: String): Throwable = new RuntimeException(message)

  private val serviceToken: URIO[KnoraApi, String] =
    ZIO.serviceWith[KnoraApi](_.externalKnoraApiBaseUrl).flatMap(ExportServiceTestKey.token)

  private val exportsUri = uri"/v3/projects/exports"

  private def exportUri(id: DataTaskId) = uri"/v3/projects/$projectIri/exports/${id.value}"

  private val noExportRunning: RIO[TestApiClient, Unit] =
    withCompletedExport(projectIri, skipAssets = true)(_ => ZIO.unit)

  /**
   * Triggers an export as the service and runs `use` with the response. An export the trigger started is deleted as
   * root afterwards, whatever the test's outcome.
   */
  private def withServiceTrigger[R, A](token: String, includeAdmin: Boolean = false)(
    use: Response[Either[String, Json]] => RIO[R, A],
  ): RIO[R & TestApiClient, A] =
    ZIO.acquireReleaseWith(
      TestApiClient.postJson[Json](
        uri"/v3/projects/$projectIri/exports?skipAssets=true&includeAdmin=${Option.when(includeAdmin)(true)}",
        bearer(token),
      ),
    )(response => ZIO.foreachDiscard(startedExport(response))(id => awaitAndDeleteExport(projectIri, id)))(use)

  private def startedExport(response: Response[Either[String, Json]]): Option[DataTaskId] =
    if (response.code != StatusCode.Accepted) None
    else response.body.toOption.flatMap(_.as[DataTaskStatusResponse].toOption).map(_.id)

  override val e2eSpec: Spec[env, Any] = suite("Export service identity E2E")(
    test("a service token triggers an export, polls it, downloads a valid zip and deletes it") {
      for {
        _      <- noExportRunning
        token  <- serviceToken
        result <- withServiceTrigger(token) { triggered =>
                    for {
                      exportId <-
                        ZIO.fromOption(startedExport(triggered)).orElseFail(failure(s"Trigger failed: $triggered"))
                      completed <- awaitCompleted(projectIri, exportId, bearer(token))
                      download  <- TestApiClient.getBytes(
                                    uri"/v3/projects/$projectIri/exports/${exportId.value}/download",
                                    bearer(token),
                                  )
                      payload     <- ZIO.fromEither(download.body).mapError(failure).flatMap(readPayload)
                      deleted     <- TestApiClient.deleteJson[Json](exportUri(exportId), bearer(token))
                      afterDelete <- TestApiClient.getJson[Json](exportUri(exportId), bearer(token))
                    } yield assertTrue(
                      completed.createdBy.value == s"urn:dsp:service:${ExportServiceTestKey.Name}",
                      completed.includesAdmin.contains(false),
                      payload.keySet == Set("rdf/data.nq", "rdf/ontology-1.nq"),
                      deleted.code == StatusCode.NoContent,
                      afterDelete.code == StatusCode.NotFound,
                    )
                  }
      } yield result
    },
    test("a service token that asks for admin data gets 403 with the reason, with and without an existing export") {
      for {
        token    <- serviceToken
        _        <- noExportRunning
        without  <- withServiceTrigger(token, includeAdmin = true)(ZIO.succeed(_))
        existing <- withCompletedExport(projectIri, skipAssets = true)(_ =>
                      withServiceTrigger(token, includeAdmin = true)(ZIO.succeed(_)),
                    )
      } yield assertTrue(
        without.code == StatusCode.Forbidden,
        without.body.fold(identity, _.toJson).contains("only a system administrator may request it"),
        existing.code == StatusCode.Forbidden,
      )
    },
    test("the same token gets 401 on an import, an admin and a v2 endpoint") {
      for {
        token      <- serviceToken
        importCall <- TestApiClient.getJson[Json](
                        uri"/v3/projects/$projectIri/imports/AAAAAAAAAAAAAAAAAAAAAA",
                        bearer(token),
                      )
        adminCall <- TestApiClient.getJson[Json](uri"/admin/users", bearer(token))
        v2Call    <- TestApiClient.getJson[Json](uri"/v2/authentication", bearer(token))
      } yield assertTrue(
        importCall.code == StatusCode.Unauthorized,
        adminCall.code == StatusCode.Unauthorized,
        v2Call.code == StatusCode.Unauthorized,
      )
    },
    test("a service's export exists beside a SystemAdmin's of the same project, and the service sees only its own") {
      withCompletedExport(projectIri, skipAssets = true) { adminExportId =>
        for {
          token  <- serviceToken
          result <- withServiceTrigger(token) { triggered =>
                      for {
                        ownId <-
                          ZIO.fromOption(startedExport(triggered)).orElseFail(failure(s"Trigger failed: $triggered"))
                        _          <- awaitCompleted(projectIri, ownId, bearer(token))
                        ownList    <- TestApiClient.getJson[List[DataTaskStatusResponse]](exportsUri, bearer(token))
                        adminsList <- listExports
                        foreign    <- TestApiClient.getJson[Json](exportUri(adminExportId), bearer(token))
                      } yield assertTrue(
                        ownList.body.map(_.map(_.id)) == Right(List(ownId)),
                        adminsList.map(_.id).filter(Set(ownId, adminExportId)) == List(ownId, adminExportId),
                        foreign.code == StatusCode.NotFound,
                      )
                    }
        } yield result
      }
    },
    test("a service token for another server's audience gets 401") {
      for {
        token     <- ExportServiceTestKey.token("https://api.example.org")
        triggered <- withServiceTrigger(token)(ZIO.succeed(_))
      } yield assertTrue(triggered.code == StatusCode.Unauthorized)
    },
  )
}
