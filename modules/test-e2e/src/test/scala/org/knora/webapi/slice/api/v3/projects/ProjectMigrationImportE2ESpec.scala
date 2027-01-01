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
import org.knora.webapi.e2ez.ProjectExportTestSupport.*
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.`export`.domain.DataTaskId
import org.knora.webapi.slice.`export`.domain.DataTaskStatus
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.api.v3.Conflict
import org.knora.webapi.testservices.ResponseOps.*
import org.knora.webapi.testservices.TestAdminApiClient
import org.knora.webapi.testservices.TestApiClient
import org.knora.webapi.testservices.TestDspIngestClient

@RunWith(classOf[DspZTestJUnitRunner])
class ProjectMigrationImportE2ESpec extends E2EZSpec {

  override def rdfDataObjects: List[RdfDataObject] = incunabulaRdfOntologyAndData ++ List(
    imagesRdfData,
    RdfDataObject("test_data/project_ontologies/images-onto.ttl", "http://www.knora.org/ontology/00FF/images"),
  )

  private val projectIri = incunabulaProjectIri.value

  private val erasedProjectIri       = "http://rdfh.ch/projects/00FF"
  private val erasedProjectShortcode = Shortcode.unsafeFrom("00FF")

  override val e2eSpec: Spec[env, Any] = suite("Project Migration Import E2E")(
    test("return Forbidden for project admin user") {
      for {
        triggerResponse <- TestApiClient
                             .postBinary[Json](
                               uri"/v3/projects/$projectIri/imports",
                               Array.empty[Byte],
                               MediaType.ApplicationZip,
                               incunabulaProjectAdminUser,
                             )
        fakeId          = "AAAAAAAAAAAAAAAAAAAAAA"
        statusResponse <- TestApiClient
                            .getJson[Json](uri"/v3/projects/$projectIri/imports/$fakeId", incunabulaProjectAdminUser)
        deleteResponse <- TestApiClient
                            .deleteJson[Json](uri"/v3/projects/$projectIri/imports/$fakeId", incunabulaProjectAdminUser)
      } yield assertTrue(
        triggerResponse.code == StatusCode.Forbidden,
        statusResponse.code == StatusCode.Forbidden,
        deleteResponse.code == StatusCode.Forbidden,
      )
    },
    test("export then import round-trip — fails because project already exists") {
      for {
        exportIdRef <- Ref.make(Option.empty[DataTaskId])
        importIdRef <- Ref.make(Option.empty[DataTaskId])
        result      <- {
                    for {
                      // Step 1: Trigger export of Incunabula
                      exportStatus <- triggerExport(projectIri, includeAdmin = true)
                      exportId      = exportStatus.id
                      _            <- exportIdRef.set(Some(exportId))

                      // Step 2: Poll export until completed
                      _ <- pollUntilCompleted(projectIri, exportId)
                             .retry(Schedule.spaced(500.millis) && Schedule.recurs(60))

                      // Step 3: Download the export zip bytes
                      zipBytes <- downloadExport(projectIri, exportId)

                      // Step 4: POST the zip to import endpoint
                      importStatus <- triggerImportWithCleanup(zipBytes)
                      importId      = importStatus.id
                      _            <- importIdRef.set(Some(importId))

                      // Step 5: Poll import status until done — expect Failed (project already exists)
                      pollResult <- pollImportUntilDone(importId)
                                      .retry(Schedule.spaced(500.millis) && Schedule.recurs(60))

                      // Step 6: DELETE the import task
                      deleteResponse <- TestApiClient.deleteJson[Json](
                                          uri"/v3/projects/$projectIri/imports/${importId.value}",
                                          rootUser,
                                        )
                      _ <- importIdRef.set(None)
                      _ <- deleteExport(projectIri, exportId)
                      _ <- exportIdRef.set(None)
                    } yield assertTrue(
                      importStatus.status == DataTaskStatus.InProgress || importStatus.status == DataTaskStatus.Completed || importStatus.status == DataTaskStatus.Failed,
                      pollResult.status == DataTaskStatus.Failed,
                      pollResult.errorMessage.exists(_.nonEmpty),
                      deleteResponse.code == StatusCode.NoContent,
                    )
                  }.ensuring {
                    for {
                      importId <- importIdRef.get
                      _        <- ZIO.foreachDiscard(importId) { id =>
                             pollImportUntilDone(id)
                               .retry(Schedule.spaced(500.millis) && Schedule.recurs(60))
                               .ignore *> deleteImport(id)
                           }
                      exportId <- exportIdRef.get
                      _        <- ZIO.foreachDiscard(exportId)(deleteExport(projectIri, _))
                    } yield ()
                  }
      } yield result
    },
    test("returns 409 when import already exists") {
      for {
        exportIdRef <- Ref.make(Option.empty[DataTaskId])
        importIdRef <- Ref.make(Option.empty[DataTaskId])
        result      <- {
                    for {
                      // First, get a zip to import (use minimal approach — export then download)
                      exportStatus <- triggerExport(projectIri, includeAdmin = true)
                      exportId      = exportStatus.id
                      _            <- exportIdRef.set(Some(exportId))
                      _            <- pollUntilCompleted(projectIri, exportId)
                             .retry(Schedule.spaced(500.millis) && Schedule.recurs(60))
                      zipBytes <- downloadExport(projectIri, exportId)

                      // Trigger first import (with cleanup of stale imports)
                      firstImport <- triggerImportWithCleanup(zipBytes)
                      _           <- importIdRef.set(Some(firstImport.id))

                      // Trigger second import — should get 409 (empty body suffices, server rejects before reading)
                      r2 <- TestApiClient
                              .postBinary[Json](
                                uri"/v3/projects/$projectIri/imports",
                                Array.empty[Byte],
                                MediaType.ApplicationZip,
                                rootUser,
                              )

                      // Cleanup: wait for first import to finish, then delete
                      _ <- pollImportUntilDone(firstImport.id)
                             .retry(Schedule.spaced(500.millis) && Schedule.recurs(60))
                      _ <- deleteImport(firstImport.id)
                      _ <- importIdRef.set(None)
                      _ <- deleteExport(projectIri, exportId)
                      _ <- exportIdRef.set(None)
                    } yield assertTrue(
                      r2.code == StatusCode.Conflict,
                    )
                  }.ensuring {
                    for {
                      importId <- importIdRef.get
                      _        <- ZIO.foreachDiscard(importId) { id =>
                             pollImportUntilDone(id)
                               .retry(Schedule.spaced(500.millis) && Schedule.recurs(60))
                               .ignore *> deleteImport(id)
                           }
                      exportId <- exportIdRef.get
                      _        <- ZIO.foreachDiscard(exportId)(deleteExport(projectIri, _))
                    } yield ()
                  }
      } yield result
    },
    test("returns 409 when deleting in-progress import") {
      for {
        exportIdRef <- Ref.make(Option.empty[DataTaskId])
        importIdRef <- Ref.make(Option.empty[DataTaskId])
        result      <- {
                    for {
                      // Get a zip to import
                      exportStatus <- triggerExport(projectIri, includeAdmin = true)
                      exportId      = exportStatus.id
                      _            <- exportIdRef.set(Some(exportId))
                      _            <- pollUntilCompleted(projectIri, exportId)
                             .retry(Schedule.spaced(500.millis) && Schedule.recurs(60))
                      zipBytes <- downloadExport(projectIri, exportId)

                      // Trigger import (with cleanup of stale imports)
                      importStatus <- triggerImportWithCleanup(zipBytes)
                      importId      = importStatus.id
                      _            <- importIdRef.set(Some(importId))

                      // Immediately try to delete — may get 409 (in-progress) or 204 (already completed)
                      deleteResponse <- TestApiClient.deleteJson[Json](
                                          uri"/v3/projects/$projectIri/imports/${importId.value}",
                                          rootUser,
                                        )

                      // Cleanup: if delete failed with 409, wait for completion and delete
                      _ <- ZIO.when(deleteResponse.code == StatusCode.Conflict) {
                             pollImportUntilDone(importId)
                               .retry(Schedule.spaced(500.millis) && Schedule.recurs(60)) *>
                               deleteImport(importId)
                           }
                      _ <- importIdRef.set(None)
                      _ <- deleteExport(projectIri, exportId)
                      _ <- exportIdRef.set(None)
                    } yield assertTrue(
                      // Accept both 409 (in-progress) and 204 (already completed) — timing dependent
                      deleteResponse.code == StatusCode.Conflict || deleteResponse.code == StatusCode.NoContent,
                    )
                  }.ensuring {
                    for {
                      importId <- importIdRef.get
                      _        <- ZIO.foreachDiscard(importId) { id =>
                             pollImportUntilDone(id)
                               .retry(Schedule.spaced(500.millis) && Schedule.recurs(60))
                               .ignore *> deleteImport(id)
                           }
                      exportId <- exportIdRef.get
                      _        <- ZIO.foreachDiscard(exportId)(deleteExport(projectIri, _))
                    } yield ()
                  }
      } yield result
    },
    test("an export without admin data cannot be imported; the error says how to get a complete one") {
      for {
        zipBytes <- withCompletedExport(projectIri, skipAssets = true)(downloadExport(projectIri, _))
        result   <- importAndDelete(zipBytes)
      } yield assertTrue(
        result.status == DataTaskStatus.Failed,
        result.includesAdmin.isEmpty,
        result.errorMessage.exists(_.contains("made without admin data")),
        result.errorMessage.exists(_.contains("includeAdmin=true")),
      )
    },
    test("an erased project is restored by importing its export with admin data") {
      def exported =
        withCompletedExport(erasedProjectIri, skipAssets = true, includeAdmin = true)(
          downloadExport(erasedProjectIri, _),
        )
      for {
        zipBytes <- exported
        before   <- readPayload(zipBytes)
        erased   <- TestAdminApiClient.eraseProject(erasedProjectShortcode, rootUser)
        gone     <- TestAdminApiClient.getProject(erasedProjectShortcode, rootUser)
        imported <- importAndDelete(zipBytes, erasedProjectIri)
        _        <- ZIO.foreachDiscard(imported.errorMessage)(e => ZIO.fail(new RuntimeException(s"Import failed: $e")))
        after    <- exported.flatMap(readPayload)
      } yield assertTrue(
        erased.code == StatusCode.Ok,
        gone.code == StatusCode.NotFound,
        imported.status == DataTaskStatus.Completed,
        after.keySet == before.keySet,
        lines(after("rdf/data.nq")) == lines(before("rdf/data.nq")),
        lines(after("rdf/admin.nq")) == lines(before("rdf/admin.nq")),
        lines(after("rdf/permission.nq")) == lines(before("rdf/permission.nq")),
      )
    },
    test("export, erase, import and export again give the same asset files, byte by byte") {
      val exported =
        withCompletedExport(erasedProjectIri, includeAdmin = true)(downloadExport(erasedProjectIri, _))
      def assets(zipBytes: Array[Byte]) = readPayloadBytes(zipBytes).map(_.filter(_._1.startsWith("assets/")))
      for {
        uploaded <- ZIO.collectAll(List.fill(2)(TestDspIngestClient.createImageAsset(erasedProjectShortcode)))
        zipBytes <- exported
        before   <- assets(zipBytes)
        _        <- TestAdminApiClient.eraseProject(erasedProjectShortcode, rootUser).flatMap(_.assert200)
        imported <- importAndDelete(zipBytes, erasedProjectIri)
        after    <- exported.flatMap(assets)
      } yield assertTrue(
        uploaded.forall(asset => before.keys.exists(_.endsWith(asset.internalFilename))),
        imported.status == DataTaskStatus.Completed,
        imported.errorMessage.isEmpty,
        after == before,
      )
    },
  )

  private def lines(nquads: String): Set[String] = nquads.linesIterator.filter(_.nonEmpty).toSet

  private def importAndDelete(
    zipBytes: Array[Byte],
    iri: String = projectIri,
  ): ZIO[TestApiClient, Throwable, DataTaskStatusResponse] =
    ZIO.acquireReleaseWith(triggerImportWithCleanup(zipBytes, iri))(started => deleteImport(started.id))(started =>
      pollImportUntilDone(started.id).retry(Schedule.spaced(500.millis) && Schedule.recurs(120)),
    )

  private def triggerImportWithCleanup(
    zipBytes: Array[Byte],
    iri: String = projectIri,
  ): ZIO[TestApiClient, Throwable, DataTaskStatusResponse] =
    TestApiClient
      .postBinary[DataTaskStatusResponse](
        uri"/v3/projects/$iri/imports",
        zipBytes,
        MediaType.ApplicationZip,
        rootUser,
      )
      .flatMap { response =>
        if (response.code == StatusCode.Conflict) {
          val existingId = for {
            errorStr <- response.body.left.toOption
            json     <- errorStr.fromJson[Conflict].toOption
            first    <- json.errors.headOption
            id       <- first.details.get("id")
          } yield id
          for {
            _ <- ZIO.foreachDiscard(existingId) { id =>
                   pollImportUntilDone(DataTaskId.unsafeFrom(id))
                     .retry(Schedule.spaced(500.millis) && Schedule.recurs(60)) *>
                     deleteImport(DataTaskId.unsafeFrom(id))
                 }
            r <- TestApiClient.postBinary[DataTaskStatusResponse](
                   uri"/v3/projects/$iri/imports",
                   zipBytes,
                   MediaType.ApplicationZip,
                   rootUser,
                 )
            status <- ZIO.fromEither(r.body).mapError(new RuntimeException(_))
          } yield status
        } else ZIO.fromEither(response.body).mapError(new RuntimeException(_))
      }

  private def pollImportUntilDone(importId: DataTaskId) =
    TestApiClient
      .getJson[DataTaskStatusResponse](
        uri"/v3/projects/$projectIri/imports/${importId.value}",
        rootUser,
      )
      .flatMap(r => ZIO.fromEither(r.body).mapError(new RuntimeException(_)))
      .flatMap { status =>
        status.status match {
          case DataTaskStatus.Completed => ZIO.succeed(status)
          case DataTaskStatus.Failed    => ZIO.succeed(status)
          case _                        => ZIO.fail(new RuntimeException("Import still in progress"))
        }
      }

  private def deleteImport(importId: DataTaskId) =
    TestApiClient
      .deleteJson[Json](uri"/v3/projects/$projectIri/imports/${importId.value}", rootUser)
      .ignore
}
