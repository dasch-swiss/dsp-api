/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.service

import org.junit.runner.RunWith
import zio.*
import zio.nio.file.Files
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.admin.domain.model.*
import org.knora.webapi.slice.admin.domain.model.DefaultObjectAccessPermission.ForWhat
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.repo.KnoraProjectRepoInMemory
import org.knora.webapi.slice.admin.domain.service.DspIngestClientLiveSpec.ingestLayer
import org.knora.webapi.slice.admin.repo.service.KnoraGroupRepoInMemory
import org.knora.webapi.slice.admin.repo.service.KnoraUserRepoInMemory
import org.knora.webapi.slice.common.repo.service.AbstractInMemoryCrudRepository
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheFake
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoInMemory
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class ProjectEraseServiceSpec extends ZIOSpecDefault {

  private val project = TestDataFactory.someProject

  private val client = ZIO.serviceWithZIO[DspIngestClient]

  private val assetFile = client(_.assetsBaseFolder).map(_ / project.shortcode.value / "asset.txt")

  private val marker = client(_.assetsBaseFolder).map(_ / s".imported-${project.shortcode.value}")

  private val projectWithAssetsOfUnconfirmedImport =
    for {
      source <- Files.createTempDirectoryScoped(None, List.empty)
      _      <- Files.writeBytes(source / "asset.txt", Chunk(1.toByte))
      _      <- client(_.placeAssets(project.shortcode, project.id, source))
      _      <- ZIO.serviceWithZIO[KnoraProjectRepoInMemory](_.save(project))
    } yield ()

  private val projectExists = ZIO.serviceWithZIO[KnoraProjectRepoInMemory](_.existsById(project.id))

  private def erase(keepAssets: Boolean) =
    ZIO.serviceWithZIO[ProjectEraseService](_.eraseProject(project, keepAssets))

  private def keptAssetsAreSafe(keepAssets: Boolean) =
    for {
      _          <- projectWithAssetsOfUnconfirmedImport
      _          <- erase(keepAssets)
      exists     <- projectExists
      kept       <- assetFile.flatMap(Files.exists(_))
      nextImport <- client(_.ensureAssetsPlaceable(project.shortcode, project.id)).either
    } yield assertTrue(!exists, kept, nextImport.isLeft)

  private def failsIfMarkerStays(keepAssets: Boolean) =
    for {
      _      <- projectWithAssetsOfUnconfirmedImport
      path   <- marker
      _      <- Files.delete(path) *> Files.createDirectories(path / "not-empty")
      result <- erase(keepAssets).either
      exists <- projectExists
      kept   <- assetFile.flatMap(Files.exists(_))
    } yield assertTrue(result.isLeft, exists, kept)

  val spec = suite("ProjectEraseService")(
    suite("with ingest's allow-erase-projects on")(
      test("with keepAssets=true an import of the same project cannot replace the kept assets") {
        keptAssetsAreSafe(keepAssets = true)
      },
      test("with keepAssets=false the assets go, and an import of the same project can place its own") {
        for {
          _          <- projectWithAssetsOfUnconfirmedImport
          _          <- erase(keepAssets = false)
          kept       <- assetFile.flatMap(Files.exists(_))
          nextImport <- client(_.ensureAssetsPlaceable(project.shortcode, project.id)).either
        } yield assertTrue(!kept, nextImport.isRight)
      },
      test("with keepAssets=true an erase that cannot clear the marker fails, and project and assets stay") {
        failsIfMarkerStays(keepAssets = true)
      },
      test("with keepAssets=false an erase that cannot clear the marker fails, and project and assets stay") {
        failsIfMarkerStays(keepAssets = false)
      },
    ).provide(testLayer(allowEraseProjects = true), Scope.default),
    suite("with ingest's allow-erase-projects off")(
      test("an import of the same project cannot replace the assets, which stay") {
        keptAssetsAreSafe(keepAssets = false)
      },
    ).provide(testLayer(allowEraseProjects = false), Scope.default),
  ) @@ TestAspect.sequential

  private final class NoDefaultObjectAccessPermissions(entities: Ref[Chunk[DefaultObjectAccessPermission]])
      extends AbstractInMemoryCrudRepository[DefaultObjectAccessPermission, PermissionIri](entities, _.id)
      with DefaultObjectAccessPermissionRepo {
    override def findByProject(projectIri: ProjectIri): Task[Chunk[DefaultObjectAccessPermission]] =
      ZIO.succeed(Chunk.empty)
    override def findByProjectAndForWhat(
      projectIri: ProjectIri,
      forWhat: ForWhat,
    ): Task[Option[DefaultObjectAccessPermission]] = ZIO.none
  }

  private def serviceLayer = ZLayer.fromZIO(
    for {
      aps          <- ZIO.service[AdministrativePermissionRepoInMemory]
      doaps        <- Ref.make(Chunk.empty[DefaultObjectAccessPermission]).map(NoDefaultObjectAccessPermissions(_))
      groups       <- ZIO.service[KnoraGroupRepoInMemory]
      users        <- ZIO.service[KnoraUserRepoInMemory]
      projects     <- ZIO.service[KnoraProjectRepoInMemory]
      ingest       <- ZIO.service[DspIngestClient]
      ontologyRepo <- ZIO.service[OntologyRepo]
      triplestore  <- ZIO.service[TriplestoreService]
      cacheRef     <- Ref.make(OntologyCacheData.Empty)
      cache         = new OntologyCacheFake(cacheRef) {
                override def refreshCache(): Task[OntologyCacheData] = getCacheData
              }
      userService = KnoraUserService(users, groups, null, null)
    } yield ProjectEraseService(
      aps,
      doaps,
      KnoraGroupService(groups, userService, null),
      ingest,
      cache,
      KnoraProjectService(projects, null, ontologyRepo),
      triplestore,
      userService,
    ),
  )

  private def testLayer(allowEraseProjects: Boolean) =
    ZLayer.make[ProjectEraseService & DspIngestClient & KnoraProjectRepoInMemory](
      AdministrativePermissionRepoInMemory.layer,
      IriConverter.layer,
      KnoraGroupRepoInMemory.layer,
      KnoraProjectRepoInMemory.layer,
      KnoraUserRepoInMemory.layer,
      OntologyRepoInMemory.emptyLayer,
      TestStringFormatter.layer,
      TriplestoreServiceInMemory.emptyLayer,
      ingestLayer(allowEraseProjects),
      serviceLayer,
    )
}
