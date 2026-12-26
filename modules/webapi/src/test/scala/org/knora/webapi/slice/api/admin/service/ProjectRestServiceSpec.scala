/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin.service

import org.junit.runner.RunWith
import zio.*
import zio.nio.file.Path
import zio.test.*
import zio.test.Assertion.failsWithA

import dsp.errors.BadRequestException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.config.AppConfig
import org.knora.webapi.core.TestAppConfig
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.responders.IriService
import org.knora.webapi.slice.admin.domain.model.AdministrativePermissionRepo
import org.knora.webapi.slice.admin.domain.model.DefaultObjectAccessPermissionRepo
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.service.AssetInfoResponse
import org.knora.webapi.slice.admin.domain.service.DspIngestClient
import org.knora.webapi.slice.admin.domain.service.IngestAsset
import org.knora.webapi.slice.admin.domain.service.KnoraGroupService
import org.knora.webapi.slice.admin.domain.service.KnoraProjectRepo
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.KnoraUserService
import org.knora.webapi.slice.admin.domain.service.PasswordService
import org.knora.webapi.slice.admin.domain.service.ProjectEraseService
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.service.AdministrativePermissionRepoLive
import org.knora.webapi.slice.admin.repo.service.DefaultObjectAccessPermissionRepoLive
import org.knora.webapi.slice.admin.repo.service.KnoraGroupRepoLive
import org.knora.webapi.slice.admin.repo.service.KnoraProjectRepoLive
import org.knora.webapi.slice.admin.repo.service.KnoraUserRepoLive
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.AssetId
import org.knora.webapi.slice.common.KnoraIris.OntologyIri
import org.knora.webapi.slice.common.api.KnoraResponseRenderer
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoLive
import org.knora.webapi.store.triplestore.api.HeldFuseki
import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class ProjectRestServiceSpec extends ZIOSpecDefault {

  private val emptyOntologyCache: ULayer[OntologyCache & Ref[Int]] = ZLayer.fromZIOEnvironment(
    Ref.make(0).map { refreshes =>
      val cache = new OntologyCache {
        override def refreshCache(): Task[OntologyCacheData]                                          = refreshes.update(_ + 1) *> getCacheData
        override def getCacheData: UIO[OntologyCacheData]                                             = ZIO.succeed(OntologyCacheData.Empty)
        override def loadFailureAfter(ontologyIri: OntologyIri, update: Update): Task[Option[String]] = ZIO.none
      }
      ZEnvironment[OntologyCache, Ref[Int]](cache, refreshes)
    },
  )

  private val unusedIngest: DspIngestClient = {
    val unused = ZIO.dieMessage("must not be called")
    new DspIngestClient {
      override def getAssetInfo(shortcode: Shortcode, assetId: AssetId): Task[AssetInfoResponse]       = unused
      override def listAssets(shortcode: Shortcode): Task[Chunk[IngestAsset]]                          = unused
      override def assetsSizeInBytes(shortcode: Shortcode): Task[Long]                                 = unused
      override def withAssetFolder[A](shortcode: Shortcode)(use: Option[Path] => Task[A]): Task[A]     = unused
      override def eraseProject(shortcode: Shortcode): Task[Unit]                                      = unused
      override def assetsBaseFolder: UIO[Path]                                                         = unused
      override def ensureAssetsPlaceable(shortcode: Shortcode, projectIri: ProjectIri): Task[Unit]     = unused
      override def placeAssets(shortcode: Shortcode, projectIri: ProjectIri, source: Path): Task[Unit] = unused
      override def confirmAssets(shortcode: Shortcode, projectIri: ProjectIri): Task[Unit]             = unused
      override def clearImportMarker(shortcode: Shortcode): Task[Unit]                                 = ZIO.unit
    }
  }

  private val compactingConfig = TestAppConfig.provider(
    "app.features.allow-erase-projects"                     -> true,
    "app.features.trigger-compaction-after-project-erasure" -> true,
  )

  private def erase = for {
    held <- ZIO.service[HeldFuseki]
    _    <- held.answer(HeldFuseki.Answer.Success)
    _    <- startErase
    _    <- held.awaitReceived(2)
  } yield held

  private def startErase = ZIO.serviceWithZIO[KnoraProjectRepo](_.save(TestDataFactory.someProject)) *>
    eraseByShortcode(TestDataFactory.someProject.shortcode)

  private def eraseByShortcode(shortcode: Shortcode) =
    for {
      triplestore <- ZIO.service[HeldTriplestore].map(_.triplestore)
      projects    <- ZIO.service[KnoraProjectService]
      project     <- ZIO.service[ProjectService]
      renderer    <- ZIO.service[KnoraResponseRenderer]
      apRepo      <- ZIO.service[AdministrativePermissionRepo]
      doapRepo    <- ZIO.service[DefaultObjectAccessPermissionRepo]
      groups      <- ZIO.service[KnoraGroupService]
      users       <- ZIO.service[KnoraUserService]
      cache       <- ZIO.service[OntologyCache]
      eraseService = ProjectEraseService(apRepo, doapRepo, groups, unusedIngest, cache, projects, triplestore, users)
      service      = new ProjectRestService(renderer, project, projects, null, eraseService, null, null, triplestore)
      _           <-
        ZIO.withConfigProvider(compactingConfig)(
          service.eraseProject(TestDataFactory.User.rootUser)(shortcode, keepAssets = true),
        )
    } yield ()

  val spec: Spec[Any, Any] = suite("ProjectRestService.eraseProject")(
    suite("refuses a built-in project before anything is deleted")(
      KnoraProjectRepo.builtIn.all.map(project =>
        test(project.shortname.value) {
          for {
            held     <- ZIO.service[HeldFuseki]
            _        <- held.answer(HeldFuseki.Answer.Success)
            exit     <- eraseByShortcode(project.shortcode).exit
            received <- held.receivedWrites
          } yield assertTrue(received.isEmpty) && assert(exit)(failsWithA[BadRequestException])
        },
      )*,
    ),
    test("answers while the compaction it has started still runs") {
      for {
        held     <- erase
        received <- held.receivedWrites
      } yield assertTrue(received.size == 2, received.last.contains("compact"))
    },
    test("refreshes the ontology cache once the removal of a graph with an unknown outcome is done") {
      for {
        held      <- ZIO.service[HeldFuseki]
        refreshes <- ZIO.service[Ref[Int]]
        running   <- RequestWrites.recorded(startErase).fork
        _         <- held.awaitReceived(1)
        _         <- TestClock.adjust(120.seconds)
        unknown   <- running.await
        before    <- refreshes.get
        _         <- held.answer(HeldFuseki.Answer.Success)
        _         <- refreshes.get.repeatUntil(_ == 1)
      } yield assertTrue(unknown.isFailure, before == 0)
    },
    test("logs a compaction that fails") {
      for {
        held <- erase
        _    <- held.answer(HeldFuseki.Answer.Error)
        logs <- ZTestLogger.logOutput.map(_.map(_.message())).repeatUntil(_.exists(_.contains("after a project erase")))
      } yield assertTrue(logs.contains("The compaction after a project erase failed"))
    },
  ).provide(
    AdministrativePermissionRepoLive.layer,
    AppConfig.layer,
    CacheManager.layer,
    DefaultObjectAccessPermissionRepoLive.layer,
    HeldTriplestore.layer,
    IriConverter.layer,
    IriService.layer,
    KnoraGroupRepoLive.layer,
    KnoraGroupService.layer,
    KnoraProjectRepoLive.layer,
    KnoraProjectService.layer,
    KnoraResponseRenderer.layer,
    KnoraUserRepoLive.layer,
    KnoraUserService.layer,
    LicenseRepo.layer,
    OntologyRepoLive.layer,
    PasswordService.layer,
    ProjectService.layer,
    TestStringFormatter.layer,
    TriplestoreServiceInMemory.emptyLayer,
    emptyOntologyCache,
  ) @@ TestAspect.sequential @@ TestAspect.timeout(60.seconds)
}

private final case class HeldTriplestore(triplestore: TriplestoreService)

private object HeldTriplestore {
  val layer: ULayer[HeldFuseki & HeldTriplestore] =
    HeldFuseki.layer.map(env => ZEnvironment(env.get[HeldFuseki], HeldTriplestore(env.get[TriplestoreService])))
}
