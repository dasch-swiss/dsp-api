/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3.projects

import org.junit.runner.RunWith
import sttp.client4.*
import sttp.model.*
import zio.*
import zio.json.ast.Json
import zio.nio.file.Files
import zio.test.*

import java.time.LocalDate

import org.knora.bagit.BagIt
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.KnoraBaseVersion
import org.knora.webapi.config.KnoraApi
import org.knora.webapi.e2ez.ProjectExportTestSupport.*
import org.knora.webapi.http.version.BuildInfo
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.`export`.domain.DataTaskStatus
import org.knora.webapi.testservices.TestApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class ProjectMigrationExportE2ESpec extends E2EZSpec {

  override def rdfDataObjects: List[RdfDataObject] = incunabulaRdfOntologyAndData

  private val projectIri = incunabulaProjectIri.value

  private val emailDomain        = "@example.com"
  private val passwordHashPrefix = "$2a$"

  override val e2eSpec: Spec[env, Any] = suite("Project Migration Export E2E")(
    test("return Forbidden for project admin user") {
      for {
        triggerResponse <-
          TestApiClient
            .postJson[Json](uri"/v3/projects/$projectIri/exports", incunabulaProjectAdminUser)
        fakeId          = "AAAAAAAAAAAAAAAAAAAAAA"
        statusResponse <- TestApiClient
                            .getJson[Json](uri"/v3/projects/$projectIri/exports/$fakeId", incunabulaProjectAdminUser)
        deleteResponse <- TestApiClient
                            .deleteJson[Json](uri"/v3/projects/$projectIri/exports/$fakeId", incunabulaProjectAdminUser)
      } yield assertTrue(
        triggerResponse.code == StatusCode.Forbidden,
        statusResponse.code == StatusCode.Forbidden,
        deleteResponse.code == StatusCode.Forbidden,
      )
    },
    test("an export holds no admin and permission data, no email address and no password hash by default") {
      for {
        triggered <- triggerExport(projectIri)
        exportId   = triggered.id
        completed <- awaitCompleted(projectIri, exportId)
        payload   <- downloadExport(projectIri, exportId).flatMap(readPayload)
        _         <- deleteExport(projectIri, exportId)
      } yield assertTrue(
        triggered.includesAdmin.contains(false),
        completed.includesAdmin.contains(false),
        payload.keySet.filter(_.startsWith("rdf/")) == Set("rdf/data.nq", "rdf/ontology-1.nq"),
        payload.values.forall(content => !content.contains(emailDomain) && !content.contains(passwordHashPrefix)),
      )
    },
    test("an export with includeAdmin=true holds the users' email addresses and password hashes") {
      for {
        triggered <- triggerExport(projectIri, skipAssets = true, includeAdmin = true)
        exportId   = triggered.id
        completed <- awaitCompleted(projectIri, exportId)
        payload   <- downloadExport(projectIri, exportId).flatMap(readPayload)
        _         <- deleteExport(projectIri, exportId)
      } yield assertTrue(
        triggered.includesAdmin.contains(true),
        completed.includesAdmin.contains(true),
        payload.keySet == Set("rdf/admin.nq", "rdf/data.nq", "rdf/ontology-1.nq", "rdf/permission.nq"),
        payload("rdf/admin.nq").contains(emailDomain),
        payload("rdf/admin.nq").contains(passwordHashPrefix),
      )
    },
    test("trigger export, poll until completed, download and validate BagIt zip") {
      for {
        taskStatus <- triggerExport(projectIri, includeAdmin = true)
        exportId    = taskStatus.id

        // Poll status until completed (max 30 seconds)
        completed <- pollUntilCompleted(projectIri, exportId)
                       .retry(Schedule.spaced(500.millis) && Schedule.recurs(60))

        // Download the zip
        zipBytes <- downloadExport(projectIri, exportId)

        // Validate BagIt and check payload files
        bag <- ZIO.scoped {
                 for {
                   tempDir <- Files.createTempDirectoryScoped(Some("bagit-e2e-test"), Seq.empty)
                   zipPath  = tempDir / "export.zip"
                   _       <- Files.writeBytes(zipPath, Chunk.fromArray(zipBytes))
                   result  <- BagIt.readAndValidateZip(zipPath)
                 } yield result._1
               }

        payloadPaths = bag.payloadFiles.map(_.value)
        bagInfo      = bag.bagInfo
        additional   = bagInfo.map(_.additionalFields.toMap).getOrElse(Map.empty)

        apiConfig <- ZIO.service[KnoraApi]

        // Cleanup
        _ <- deleteExport(projectIri, exportId)
      } yield assertTrue(
        // status
        completed.status == DataTaskStatus.Completed,
        completed.includesAssets.contains(true),
        completed.sizeInBytes.contains(zipBytes.length.toLong),
        // payload files
        payloadPaths.exists(p => p.startsWith("rdf/ontology") && p.endsWith(".nq")),
        payloadPaths.contains("rdf/data.nq"),
        payloadPaths.contains("rdf/admin.nq"),
        payloadPaths.contains("rdf/permission.nq"),
        // bag-info metadata
        bagInfo.flatMap(_.sourceOrganization).contains("DaSCH Service Platform"),
        bagInfo.flatMap(_.externalIdentifier).contains(projectIri),
        bagInfo.flatMap(_.baggingDate).contains(LocalDate.now()),
        additional("KnoraBase-Version") == s"$KnoraBaseVersion",
        additional("Dsp-Api-Version") == BuildInfo.version,
        additional("Source-Server") == apiConfig.externalHost,
      )
    },
    test("a finished export stays beside one with other options and goes once one with the same options has completed") {
      withCompletedExport(projectIri, skipAssets = true) { first =>
        withCompletedExport(projectIri, skipAssets = true, includeAdmin = true) { other =>
          for {
            before <- listExports
            after  <- withCompletedExport(projectIri, skipAssets = true)(second => listExports.map((second, _)))
          } yield assertTrue(
            before.map(_.id).filter(Set(first, other)) == List(other, first),
            after._2.map(_.id).filter(Set(first, other, after._1)) == List(after._1, other),
          )
        }
      }
    },
    test("serve and delete an export through a project IRI that does not resolve (DEV-6766)") {
      val ghostProjectIri = "http://rdfh.ch/projects/0000000000000000000000"
      for {
        taskStatus <- triggerExport(projectIri)
        exportId    = taskStatus.id
        _          <- pollUntilCompleted(projectIri, exportId).retry(Schedule.spaced(500.millis) && Schedule.recurs(60))

        statusResponse <- TestApiClient.getJson[DataTaskStatusResponse](
                            uri"/v3/projects/$ghostProjectIri/exports/${exportId.value}",
                            rootUser,
                          )
        downloadedBytes <- downloadExport(ghostProjectIri, exportId)
        deleteResponse  <- deleteExportResponse(ghostProjectIri, exportId)

        statusAfterDelete <- TestApiClient.getJson[Json](
                               uri"/v3/projects/$ghostProjectIri/exports/${exportId.value}",
                               rootUser,
                             )
        reTriggered <- TestApiClient.postJson[DataTaskStatusResponse](
                         uri"/v3/projects/$projectIri/exports?skipAssets=true",
                         rootUser,
                       )
        _ <- ZIO.foreachDiscard(reTriggered.body.toOption) { s =>
               pollUntilCompleted(projectIri, s.id).retry(Schedule.spaced(500.millis) && Schedule.recurs(60)) *>
                 deleteExport(projectIri, s.id)
             }
      } yield assertTrue(
        statusResponse.code == StatusCode.Ok,
        statusResponse.body.map(_.id) == Right(exportId),
        downloadedBytes.nonEmpty,
        deleteResponse.code == StatusCode.NoContent,
        statusAfterDelete.code == StatusCode.NotFound,
        reTriggered.code == StatusCode.Accepted,
      )
    },
  )
}
