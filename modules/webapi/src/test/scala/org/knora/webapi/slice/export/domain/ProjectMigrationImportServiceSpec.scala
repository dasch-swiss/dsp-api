/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.junit.runner.RunWith
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path
import zio.stream.ZStream
import zio.test.*

import java.nio.charset.StandardCharsets

import org.knora.bagit.BagIt
import org.knora.bagit.domain.BagInfo
import org.knora.bagit.domain.Compression
import org.knora.bagit.domain.PayloadEntry
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.KnoraBaseVersion
import org.knora.webapi.TestDataFactory
import org.knora.webapi.core.TestAppConfig
import org.knora.webapi.http.version.BuildInfo
import org.knora.webapi.slice.admin.domain.model.*
import org.knora.webapi.slice.admin.domain.model.KnoraProject.*
import org.knora.webapi.slice.admin.domain.service.*
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.AssetId
import org.knora.webapi.slice.common.domain.LanguageCode
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.resources.service.PermissionSetBackfill
import org.knora.webapi.store.triplestore.api.TriplestoreService

@RunWith(classOf[DspZTestJUnitRunner])
class ProjectMigrationImportServiceSpec extends ZIOSpecDefault {

  // === Test Constants ===
  private val testProjectIri = ProjectIri.unsafeFrom("http://rdfh.ch/projects/9999")
  private val testUser       = TestDataFactory.User.rootUser

  private val KnoraAdminPrefix = "http://www.knora.org/ontology/knora-admin#"
  private val RdfType          = "http://www.w3.org/1999/02/22-rdf-syntax-ns#type"
  private val AdminGraph       = "http://www.knora.org/data/admin"

  // Minimal NQuads test data
  private val adminNq =
    s"""<http://rdfh.ch/projects/9999> <$RdfType> <${KnoraAdminPrefix}knoraProject> <$AdminGraph> .
       |<http://rdfh.ch/projects/9999> <${KnoraAdminPrefix}projectShortcode> "9999" <$AdminGraph> .
       |<http://rdfh.ch/users/test001> <$RdfType> <${KnoraAdminPrefix}User> <$AdminGraph> .
       |<http://rdfh.ch/users/test001> <${KnoraAdminPrefix}email> "test@example.com" <$AdminGraph> .
       |<http://rdfh.ch/users/test001> <${KnoraAdminPrefix}username> "testImportUser" <$AdminGraph> .
       |<http://rdfh.ch/users/test001> <${KnoraAdminPrefix}isInProject> <http://rdfh.ch/projects/9999> <$AdminGraph> .
       |<http://rdfh.ch/groups/9999/testgroup> <$RdfType> <${KnoraAdminPrefix}UserGroup> <$AdminGraph> .
       |<http://rdfh.ch/groups/9999/testgroup> <${KnoraAdminPrefix}groupName> "TestImportGroup" <$AdminGraph> .
       |""".stripMargin

  private val dataNq =
    s"""<http://rdfh.ch/9999/resource001> <$RdfType> <http://www.knora.org/ontology/9999/test#TestResource> <http://www.knora.org/data/9999/test> .
       |""".stripMargin

  private val ontologyNq =
    s"""<http://www.knora.org/ontology/9999/test> <$RdfType> <http://www.w3.org/2002/07/owl#Ontology> <http://www.knora.org/ontology/9999/test> .
       |<http://www.knora.org/ontology/9999/test> <http://www.w3.org/2000/01/rdf-schema#label> "Test Ontology"@en <http://www.knora.org/ontology/9999/test> .
       |<http://www.knora.org/ontology/9999/test> <http://www.knora.org/ontology/knora-base#attachedToProject> <http://rdfh.ch/projects/9999> <http://www.knora.org/ontology/9999/test> .
       |<http://www.knora.org/ontology/9999/test> <http://www.knora.org/ontology/knora-base#lastModificationDate> "2024-01-01T00:00:00Z"^^<http://www.w3.org/2001/XMLSchema#dateTime> <http://www.knora.org/ontology/9999/test> .
       |""".stripMargin

  private val permissionNq =
    s"""<http://rdfh.ch/permissions/9999/perm001> <$RdfType> <${KnoraAdminPrefix}Permission> <http://www.knora.org/data/permissions> .
       |""".stripMargin

  // === BagIt Zip Builder ===
  private def buildBagItZip(
    bagInfoFields: List[(String, String)] = List(
      "KnoraBase-Version" -> KnoraBaseVersion.toString,
      "Dsp-Api-Version"   -> BuildInfo.version,
    ),
    externalIdentifier: Option[String] = Some(testProjectIri.value),
    payloadFiles: Map[String, String] = Map(
      "rdf/admin.nq"      -> adminNq,
      "rdf/data.nq"       -> dataNq,
      "rdf/ontology-0.nq" -> ontologyNq,
    ),
    binaryPayloadFiles: Map[String, Array[Byte]] = Map.empty,
  ): ZIO[Scope, Throwable, ZStream[Any, Throwable, Byte]] =
    for {
      tempDir <- Files.createTempDirectoryScoped(Some("bagit-builder"), Seq.empty)
      _       <- ZIO.foreachDiscard(payloadFiles) { case (name, content) =>
             val filePath = tempDir / name
             Files.createDirectories(filePath.parent.get) *>
               Files.writeBytes(filePath, Chunk.fromArray(content.getBytes(StandardCharsets.UTF_8)))
           }
      _ <- ZIO.foreachDiscard(binaryPayloadFiles) { case (name, content) =>
             val filePath = tempDir / name
             Files.createDirectories(filePath.parent.get) *>
               Files.writeBytes(filePath, Chunk.fromArray(content))
           }
      bagInfo = BagInfo(
                  externalIdentifier = externalIdentifier,
                  additionalFields = bagInfoFields,
                )
      allNames = payloadFiles.keys ++ binaryPayloadFiles.keys
      entries  = allNames.map(name => PayloadEntry.File(name, tempDir / name, Compression.Deflate)).toList
      zipPath  = tempDir / "output.zip"
      _       <- BagIt.create(entries, zipPath, bagInfo = Some(bagInfo))
    } yield ZStream.fromFile(zipPath.toFile)

  // === Stub Implementations ===

  // KnoraProjectRepo stub using Ref for configurable behavior
  private def stubProjectRepo(
    findByIdFn: Ref[ProjectIri => Task[Option[KnoraProject]]],
    findByShortcodeFn: Ref[Shortcode => Task[Option[KnoraProject]]],
  ): KnoraProjectRepo = new KnoraProjectRepo {
    override def findById(id: ProjectIri): Task[Option[KnoraProject]] =
      findByIdFn.get.flatMap(_(id))
    override def findByShortcode(shortcode: Shortcode): Task[Option[KnoraProject]] =
      findByShortcodeFn.get.flatMap(_(shortcode))
    override def findByShortname(shortname: Shortname): Task[Option[KnoraProject]] = ZIO.none
    override def findAll(): Task[Chunk[KnoraProject]]                              = ZIO.succeed(Chunk.empty)
    override def save(project: KnoraProject): Task[KnoraProject]                   = ZIO.succeed(project)
    override def delete(entity: KnoraProject): Task[Unit]                          = ZIO.unit
    override def deleteById(id: ProjectIri): Task[Unit]                            = ZIO.unit
  }

  // KnoraUserRepo stub using Ref for configurable behavior
  private def stubUserRepo(
    findByIdFn: Ref[UserIri => Task[Option[KnoraUser]]],
    findByEmailFn: Ref[Email => Task[Option[KnoraUser]]],
    findByUsernameFn: Ref[Username => Task[Option[KnoraUser]]],
  ): KnoraUserRepo = new KnoraUserRepo {
    override def findById(id: UserIri): Task[Option[KnoraUser]]     = findByIdFn.get.flatMap(_(id))
    override def findByEmail(email: Email): Task[Option[KnoraUser]] =
      findByEmailFn.get.flatMap(_(email))
    override def findByUsername(username: Username): Task[Option[KnoraUser]] =
      findByUsernameFn.get.flatMap(_(username))
    override def findByProjectMembership(projectIri: ProjectIri): Task[Chunk[KnoraUser]] =
      ZIO.succeed(Chunk.empty)
    override def findByProjectAdminMembership(projectIri: ProjectIri): Task[Chunk[KnoraUser]] =
      ZIO.succeed(Chunk.empty)
    override def findByGroupMembership(groupIri: GroupIri): Task[Chunk[KnoraUser]] =
      ZIO.succeed(Chunk.empty)
    override def findAll(): Task[Chunk[KnoraUser]]      = ZIO.succeed(Chunk.empty)
    override def save(user: KnoraUser): Task[KnoraUser] = ZIO.succeed(user)
  }

  // KnoraGroupRepo stub using Ref for configurable behavior
  private def stubGroupRepo(
    findByIdFn: Ref[GroupIri => Task[Option[KnoraGroup]]],
    findByNameFn: Ref[GroupName => Task[Option[KnoraGroup]]],
  ): KnoraGroupRepo = new KnoraGroupRepo {
    override def findById(id: GroupIri): Task[Option[KnoraGroup]]      = findByIdFn.get.flatMap(_(id))
    override def findByName(name: GroupName): Task[Option[KnoraGroup]] =
      findByNameFn.get.flatMap(_(name))
    override def findByProjectIri(projectIri: ProjectIri): Task[Chunk[KnoraGroup]] = ZIO.succeed(Chunk.empty)
    override def findAll(): Task[Chunk[KnoraGroup]]                                = ZIO.succeed(Chunk.empty)
    override def save(entity: KnoraGroup): Task[KnoraGroup]                        = ZIO.succeed(entity)
    override def delete(entity: KnoraGroup): Task[Unit]                            = ZIO.unit
    override def deleteById(id: GroupIri): Task[Unit]                              = ZIO.unit
  }

  private def stubOntologyCache(refreshCacheCalled: Ref[Boolean]): OntologyCache = new OntologyCache {
    def refreshCache(): Task[OntologyCacheData] = refreshCacheCalled.set(true).as(OntologyCacheData.Empty)
    def getCacheData: UIO[OntologyCacheData]    = ZIO.succeed(OntologyCacheData.Empty)
  }

  // TriplestoreService stub that captures uploaded bytes
  private def stubTriplestoreService(uploadedRef: Ref[Chunk[Byte]]): TriplestoreService =
    new TriplestoreService {
      import org.knora.webapi.messages.store.triplestoremessages.*
      import org.knora.webapi.messages.util.rdf.QuadFormat
      import org.knora.webapi.messages.util.rdf.SparqlSelectResult
      import org.knora.webapi.messages.util.rdf.SparqlSelectResultBody
      import org.knora.webapi.messages.util.rdf.SparqlSelectResultHeader
      import org.knora.webapi.slice.common.domain.InternalIri
      import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.*
      import org.knora.webapi.store.triplestore.domain.TriplestoreStatus
      import org.knora.webapi.store.triplestore.errors.SparqlPassthroughException
      import org.knora.webapi.store.triplestore.upgrade.GraphsForMigration

      override def rawQuery(request: RawSparqlRequest): IO[SparqlPassthroughException, RawSparqlResponse] =
        ZIO.die(new UnsupportedOperationException("not used in import tests"))

      override def uploadNQuads(stream: ZStream[Any, Throwable, Byte]): Task[Unit] =
        stream.runCollect.flatMap(bytes => uploadedRef.set(bytes))

      override def query(sparql: Ask): Task[Boolean]                       = ZIO.succeed(false)
      override def query(sparql: Construct): Task[SparqlConstructResponse] =
        ZIO.die(new UnsupportedOperationException("not used in import tests"))
      override def queryRdf(sparql: Construct): Task[String]       = ZIO.succeed("")
      override def query(sparql: Select): Task[SparqlSelectResult] =
        ZIO.succeed(SparqlSelectResult(SparqlSelectResultHeader(Seq.empty), SparqlSelectResultBody(Seq.empty)))
      override def query(sparql: Update): Task[Unit] = ZIO.unit
      override def queryToFile(
        sparql: Construct,
        graphIri: InternalIri,
        outputFile: Path,
        outputFormat: QuadFormat,
      ): Task[Unit] = ZIO.unit
      override def downloadGraph(
        graphIri: InternalIri,
        outputFile: Path,
        outputFormat: QuadFormat,
      ): Task[Unit]                                                                                                   = ZIO.unit
      override def resetTripleStoreContent(rdfDataObjects: List[RdfDataObject], prependDefaults: Boolean): Task[Unit] =
        ZIO.unit
      override def dropDataGraphByGraph(): Task[Unit] = ZIO.unit
      override def insertDataIntoTriplestore(
        rdfDataObjects: List[RdfDataObject],
        prependDefaults: Boolean,
      ): Task[Unit] =
        ZIO.unit
      override def checkTriplestore(): Task[TriplestoreStatus] =
        ZIO.succeed(TriplestoreStatus.Available)
      override def probeConnection(): Task[Unit] = ZIO.unit
      override def downloadRepository(
        outputFile: java.nio.file.Path,
        graphs: GraphsForMigration,
      ): Task[Unit]                                                            = ZIO.unit
      override def uploadRepository(inputFile: java.nio.file.Path): Task[Unit] = ZIO.unit
      override def dropGraph(graphName: String): Task[Unit]                    = ZIO.unit
      override def compact(): Task[Boolean]                                    = ZIO.succeed(false)
    }

  // Polling helper: retries getImportStatus until Completed or Failed
  private def pollUntilDone(
    service: ProjectMigrationImportService,
    taskId: DataTaskId,
  ): IO[Option[Nothing], CurrentDataTask] =
    service
      .getImportStatus(taskId)
      .flatMap { task =>
        task.status match {
          case DataTaskStatus.Completed  => ZIO.succeed(task)
          case DataTaskStatus.Failed     => ZIO.succeed(task)
          case DataTaskStatus.InProgress => ZIO.fail(None)
        }
      }
      .retry(Schedule.spaced(100.millis) && Schedule.recurs(100))

  // Cleanup helper: waits for the import to finish, then deletes its storage
  private def cleanupImport(env: TestEnv, taskId: DataTaskId): UIO[Unit] =
    pollUntilDone(env.service, taskId).ignore *> env.service.deleteImport(taskId).ignore

  private val failingSave: ZStream[Any, Throwable, Byte] =
    ZStream.fromChunk(Chunk[Byte](1, 2, 3)) ++ ZStream.die(new RuntimeException("boom"))

  // === Layer Setup ===
  // Creates a fresh test environment with all stubs, returns Refs for configuration
  private case class TestEnv(
    service: ProjectMigrationImportService,
    storage: ProjectMigrationStorageService,
    projectFindByIdRef: Ref[ProjectIri => Task[Option[KnoraProject]]],
    projectFindByShortcodeRef: Ref[Shortcode => Task[Option[KnoraProject]]],
    userFindByIdRef: Ref[UserIri => Task[Option[KnoraUser]]],
    userFindByEmailRef: Ref[Email => Task[Option[KnoraUser]]],
    userFindByUsernameRef: Ref[Username => Task[Option[KnoraUser]]],
    groupFindByIdRef: Ref[GroupIri => Task[Option[KnoraGroup]]],
    groupFindByNameRef: Ref[GroupName => Task[Option[KnoraGroup]]],
    uploadedBytesRef: Ref[Chunk[Byte]],
    refreshCacheCalled: Ref[Boolean],
    ingestImportCalls: Ref[Option[(Shortcode, Path)]],
    slot: ImportSlot,
    taskStateRef: Ref[Option[CurrentDataTask]],
  )

  private val configLayer: ULayer[Unit] = TestAppConfig.layer()

  private def stubDspIngestClient(
    ingestImportCalls: Ref[Option[(Shortcode, Path)]],
  ): DspIngestClient = new DspIngestClient {
    override def getAssetInfo(shortcode: Shortcode, assetId: AssetId): Task[AssetInfoResponse] =
      ZIO.die(new UnsupportedOperationException("not used in import tests"))
    override def listAssets(shortcode: Shortcode): Task[Chunk[IngestAsset]] =
      ZIO.die(new UnsupportedOperationException("not used in import tests"))
    override def exportProject(shortcode: Shortcode, outputFile: Path): Task[Option[Path]] =
      ZIO.die(new UnsupportedOperationException("not used in import tests"))
    override def eraseProject(shortcode: Shortcode): Task[Unit] =
      ZIO.die(new UnsupportedOperationException("not used in import tests"))
    override def importProject(shortcode: Shortcode, fileToImport: Path): Task[Path] =
      ingestImportCalls.set(Some((shortcode, fileToImport))).as(fileToImport)
  }

  private val noopPersistence = new DataTaskPersistence {
    def onChanged(task: CurrentDataTask): UIO[Unit] = ZIO.unit
    def onDeleted(taskId: DataTaskId): UIO[Unit]    = ZIO.unit
  }

  private val bulkProject = TestDataFactory.someProject

  private final case class BulkService(service: ProjectDataImportService, stateRef: Ref[Option[CurrentDataTask]])

  // The collaborators that only the bulk `doImport` reaches are null: a defect there fails the task.
  private def bulkServiceSharing(slot: ImportSlot): UIO[BulkService] =
    Ref.make[Option[CurrentDataTask]](None).map { ref =>
      val state = new DataTaskState(ref, noopPersistence)
      BulkService(
        new ProjectDataImportService(state, new ProjectDataImportStorageService(), null, null, null, null, null, slot),
        ref,
      )
    }

  private val makeTestEnv: ZIO[Any, Nothing, TestEnv] = makeTestEnvWith(noopPersistence)

  private def makeTestEnvWith(persistence: DataTaskPersistence): ZIO[Any, Nothing, TestEnv] = for {
    uploadedBytesRef <- Ref.make[Chunk[Byte]](Chunk.empty)
    // The project exists once the data is uploaded, which the permission-set linking looks up.
    projectFindByIdRef <- Ref.make[ProjectIri => Task[Option[KnoraProject]]](_ =>
                            uploadedBytesRef.get.map(b => Option.when(b.nonEmpty)(bulkProject)),
                          )
    projectFindByShortcodeRef <- Ref.make[Shortcode => Task[Option[KnoraProject]]](_ => ZIO.none)
    userFindByIdRef           <- Ref.make[UserIri => Task[Option[KnoraUser]]](_ => ZIO.none)
    userFindByEmailRef        <- Ref.make[Email => Task[Option[KnoraUser]]](_ => ZIO.none)
    userFindByUsernameRef     <- Ref.make[Username => Task[Option[KnoraUser]]](_ => ZIO.none)
    groupFindByIdRef          <- Ref.make[GroupIri => Task[Option[KnoraGroup]]](_ => ZIO.none)
    groupFindByNameRef        <- Ref.make[GroupName => Task[Option[KnoraGroup]]](_ => ZIO.none)
    refreshCacheCalled        <- Ref.make[Boolean](false)
    ingestImportCalls         <- Ref.make[Option[(Shortcode, Path)]](None)

    projectRepo     = stubProjectRepo(projectFindByIdRef, projectFindByShortcodeRef)
    userRepo        = stubUserRepo(userFindByIdRef, userFindByEmailRef, userFindByUsernameRef)
    groupRepo       = stubGroupRepo(groupFindByIdRef, groupFindByNameRef)
    triplestore     = stubTriplestoreService(uploadedBytesRef)
    ontologyCache   = stubOntologyCache(refreshCacheCalled)
    dspIngestClient = stubDspIngestClient(ingestImportCalls)

    // Construct services with mock repos; null for unused dependencies
    projectService = KnoraProjectService(projectRepo, null, null)
    userService    = KnoraUserService(userRepo, null, null)
    groupService   = KnoraGroupService(groupRepo, null, null)
    storage        = new ProjectMigrationStorageService()

    // Build the import service layer
    slot          <- Ref.make(false).map(new ImportSlot(_))
    taskStateRef  <- Ref.make[Option[CurrentDataTask]](None)
    taskState      = new DataTaskState(taskStateRef, persistence)
    shaclValidator = new ProjectMigrationImportValidator()
    service        =
      new ProjectMigrationImportService(
        taskState,
        dspIngestClient,
        groupService,
        projectService,
        shaclValidator,
        storage,
        triplestore,
        ontologyCache,
        userService,
        new PermissionSetBackfill(triplestore),
        slot,
      )
  } yield TestEnv(
    service,
    storage,
    projectFindByIdRef,
    projectFindByShortcodeRef,
    userFindByIdRef,
    userFindByEmailRef,
    userFindByUsernameRef,
    groupFindByIdRef,
    groupFindByNameRef,
    uploadedBytesRef,
    refreshCacheCalled,
    ingestImportCalls,
    slot,
    taskStateRef,
  )

  override def spec: Spec[Any, Any] = suite("ProjectMigrationImportService")(
    test("an import that fails frees the slot and, once deleted, a next import is accepted") {
      ZIO.scoped {
        for {
          env     <- makeTestEnv
          stream  <- buildBagItZip(bagInfoFields = List("Dsp-Api-Version" -> BuildInfo.version))
          task    <- env.service.importDataExport(testProjectIri, testUser, stream)
          result  <- pollUntilDone(env.service, task.id)
          _       <- ImportSlotTestSupport.awaitFree(env.slot)
          _       <- env.service.deleteImport(task.id).ignore
          stream2 <- buildBagItZip(bagInfoFields = List("Dsp-Api-Version" -> BuildInfo.version))
          next    <- env.service.importDataExport(testProjectIri, testUser, stream2)
          _       <- cleanupImport(env, next.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed, next.id != task.id)
      }
    },
    test("an interruption right after the task exists fails the task and frees the slot") {
      ZIO.scoped {
        for {
          entered <- Promise.make[Nothing, Unit]
          gate    <- Promise.make[Nothing, Unit]
          blocking = new DataTaskPersistence {
                       def onChanged(task: CurrentDataTask): UIO[Unit] = entered.succeed(()) *> gate.await
                       def onDeleted(taskId: DataTaskId): UIO[Unit]    = ZIO.unit
                     }
          env   <- makeTestEnvWith(blocking)
          fiber <- env.service.importDataExport(testProjectIri, testUser, ZStream.fromChunk(Chunk[Byte](1, 2, 3))).fork
          _     <- entered.await
          _     <- fiber.interruptFork
          _     <- gate.succeed(())
          _     <- fiber.await
          task  <- env.taskStateRef.get.map(_.get)
          _     <- ImportSlotTestSupport.awaitFree(env.slot)
          _     <- cleanupImport(env, task.id)
        } yield assertTrue(task.status == DataTaskStatus.Failed)
      }
    },
    test("an interrupted save fails the task, deletes the partial file and frees the slot") {
      ZIO.scoped {
        for {
          env   <- makeTestEnv
          fiber <-
            env.service
              .importDataExport(testProjectIri, testUser, ZStream.fromChunk(Chunk[Byte](1, 2, 3)) ++ ZStream.never)
              .fork
          task   <- ImportSlotTestSupport.awaitUntil(env.taskStateRef.get)(_.isDefined).map(_.get)
          path   <- env.storage.importBagItZipPath(task.id)
          _      <- ImportSlotTestSupport.awaitUntil(Files.exists(path))(identity)
          _      <- fiber.interrupt
          cur    <- env.service.getImportStatus(task.id).orElseFail(new IllegalStateException("Task not found.")).orDie
          exists <- Files.exists(path)
          _      <- ImportSlotTestSupport.awaitFree(env.slot)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(cur.status == DataTaskStatus.Failed, !exists)
      }
    },
    test("a save defect fails the task, deletes the partial file and frees the slot") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          exit   <- env.service.importDataExport(testProjectIri, testUser, failingSave).exit
          task   <- env.taskStateRef.get.map(_.get)
          path   <- env.storage.importBagItZipPath(task.id)
          exists <- Files.exists(path)
          _      <- ImportSlotTestSupport.awaitFree(env.slot)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(exit.isFailure, task.status == DataTaskStatus.Failed, !exists)
      }
    },
    test("a taken slot gives ImportSlotBusyError and creates no task") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          gate   <- Promise.make[Nothing, Unit]
          _      <- ZIO.addFinalizer(gate.succeed(()))
          _      <- env.slot.run(ZIO.unit)(_ => gate.await)
          exit   <- env.service.importDataExport(testProjectIri, testUser, ZStream.empty).exit
          stored <- env.taskStateRef.get
        } yield assertTrue(exit == Exit.fail(ImportSlotBusyError()), stored.isEmpty)
      }
    },
    test("a migration import holding the slot blocks a bulk import of the same slot, and frees it afterwards") {
      ZIO.scoped {
        for {
          env      <- makeTestEnv
          bulk     <- bulkServiceSharing(env.slot)
          gate     <- Promise.make[Nothing, Unit]
          _        <- ZIO.addFinalizer(gate.succeed(()))
          blocked   = ZStream.fromChunk(Chunk[Byte](1, 2, 3)) ++ ZStream.fromZIO(gate.await).drain
          fiber    <- env.service.importDataExport(testProjectIri, testUser, blocked).fork
          _        <- ImportSlotTestSupport.awaitUntil(env.taskStateRef.get)(_.isDefined)
          exit     <- bulk.service.importDataGraph(bulkProject, testUser, testUser, ZStream.empty).exit
          stored   <- bulk.stateRef.get
          _        <- gate.succeed(())
          task     <- fiber.join
          _        <- ImportSlotTestSupport.awaitFree(env.slot)
          accepted <- bulk.service.importDataGraph(bulkProject, testUser, testUser, ZStream.empty)
          _        <- ImportSlotTestSupport.awaitFree(env.slot)
          _        <- cleanupImport(env, task.id)
        } yield assertTrue(exit == Exit.fail(ImportSlotBusyError()), stored.isEmpty, accepted.id != task.id)
      }
    },
    test("a bulk import holding the slot blocks a migration import of the same slot") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          bulk   <- bulkServiceSharing(env.slot)
          gate   <- Promise.make[Nothing, Unit]
          _      <- ZIO.addFinalizer(gate.succeed(()))
          blocked = ZStream.fromChunk(Chunk[Byte](1, 2, 3)) ++ ZStream.fromZIO(gate.await).drain
          fiber  <- bulk.service.importDataGraph(bulkProject, testUser, testUser, blocked).fork
          _      <- ImportSlotTestSupport.awaitUntil(bulk.stateRef.get)(_.isDefined)
          exit   <- env.service.importDataExport(testProjectIri, testUser, ZStream.empty).exit
          stored <- env.taskStateRef.get
          _      <- gate.succeed(())
          _      <- fiber.join
          _      <- ImportSlotTestSupport.awaitFree(env.slot)
        } yield assertTrue(exit == Exit.fail(ImportSlotBusyError()), stored.isEmpty)
      }
    },
    test("rejects corrupt archive") {
      ZIO.scoped {
        for {
          env <- makeTestEnv
          // Create a corrupt zip (valid zip, not valid BagIt — no bagit.txt)
          tempDir <- Files.createTempDirectoryScoped(Some("corrupt-zip"), Seq.empty)
          zipPath  = tempDir / "corrupt.zip"
          _       <- ZIO.attempt {
                 val fos = new java.io.FileOutputStream(zipPath.toFile)
                 val zos = new java.util.zip.ZipOutputStream(fos)
                 zos.putNextEntry(new java.util.zip.ZipEntry("dummy.txt"))
                 zos.write("not a bagit bag".getBytes)
                 zos.closeEntry()
                 zos.close()
               }
          stream = ZStream.fromFile(zipPath.toFile)

          // Import the corrupt zip
          task <- env.service.importDataExport(testProjectIri, testUser, stream)

          // Poll until done
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(
          result.status == DataTaskStatus.Failed,
        )
      }
    },
    test("rejects KnoraBase-Version mismatch") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      bagInfoFields = List(
                        "KnoraBase-Version" -> "999",
                        "Dsp-Api-Version"   -> BuildInfo.version,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("rejects missing KnoraBase-Version") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      bagInfoFields = List(
                        "Dsp-Api-Version" -> BuildInfo.version,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("rejects non-integer KnoraBase-Version") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      bagInfoFields = List(
                        "KnoraBase-Version" -> "abc",
                        "Dsp-Api-Version"   -> BuildInfo.version,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("Dsp-Api-Version mismatch warns but does not fail") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      bagInfoFields = List(
                        "KnoraBase-Version" -> KnoraBaseVersion.toString,
                        "Dsp-Api-Version"   -> "0.0.0-test",
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Completed)
      }
    },
    test("rejects missing admin.nq") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/data.nq"       -> dataNq,
                        "rdf/ontology-0.nq" -> ontologyNq,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("rejects missing data.nq") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq"      -> adminNq,
                        "rdf/ontology-0.nq" -> ontologyNq,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("rejects missing ontology files") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq" -> adminNq,
                        "rdf/data.nq"  -> dataNq,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("rejects External-Identifier mismatch") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      externalIdentifier = Some("http://rdfh.ch/projects/8888"),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("rejects existing project by IRI") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          _      <- env.projectFindByIdRef.set(_ => ZIO.some(TestDataFactory.someProject))
          stream <- buildBagItZip()
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("rejects existing project by shortcode") {
      ZIO.scoped {
        for {
          env <- makeTestEnv
          // existsById returns false (no conflict by IRI)
          _ <- env.projectFindByIdRef.set(_ => ZIO.none)
          // findByShortcode returns Some for shortcode "9999" (from adminNq)
          _      <- env.projectFindByShortcodeRef.set(_ => ZIO.some(TestDataFactory.someProject))
          stream <- buildBagItZip()
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("fails when found-by-IRI user has mismatched email or username") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          _      <- env.userFindByIdRef.set(_ => ZIO.some(TestDataFactory.User.testUser))
          stream <- buildBagItZip()
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("fails when email collides with a different existing user") {
      ZIO.scoped {
        for {
          env <- makeTestEnv
          // findById returns None (no conflict by IRI), but findByEmail returns a user
          _      <- env.userFindByEmailRef.set(_ => ZIO.some(TestDataFactory.User.testUser))
          stream <- buildBagItZip()
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("fails when username collides with a different existing user") {
      ZIO.scoped {
        for {
          env <- makeTestEnv
          // findById and findByEmail return None, but findByUsername returns a user
          _      <- env.userFindByUsernameRef.set(_ => ZIO.some(TestDataFactory.User.testUser))
          stream <- buildBagItZip()
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("rejects existing group by IRI") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          _      <- env.groupFindByIdRef.set(_ => ZIO.some(TestDataFactory.UserGroup.testUserGroup))
          stream <- buildBagItZip()
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("strips SystemAdmin flag from non-root system admin users (succeeds instead of rejecting)") {
      val adminNqWithSystemAdmin =
        s"""<http://rdfh.ch/projects/9999> <$RdfType> <${KnoraAdminPrefix}knoraProject> <$AdminGraph> .
           |<http://rdfh.ch/projects/9999> <${KnoraAdminPrefix}projectShortcode> "9999" <$AdminGraph> .
           |<http://rdfh.ch/users/sysadmin001> <$RdfType> <${KnoraAdminPrefix}User> <$AdminGraph> .
           |<http://rdfh.ch/users/sysadmin001> <${KnoraAdminPrefix}email> "sysadmin@example.com" <$AdminGraph> .
           |<http://rdfh.ch/users/sysadmin001> <${KnoraAdminPrefix}username> "sysAdminUser" <$AdminGraph> .
           |<http://rdfh.ch/users/sysadmin001> <${KnoraAdminPrefix}isInProject> <http://rdfh.ch/projects/9999> <$AdminGraph> .
           |<http://rdfh.ch/users/sysadmin001> <${KnoraAdminPrefix}isInSystemAdminGroup> "true"^^<http://www.w3.org/2001/XMLSchema#boolean> <$AdminGraph> .
           |<http://rdfh.ch/groups/9999/testgroup> <$RdfType> <${KnoraAdminPrefix}UserGroup> <$AdminGraph> .
           |<http://rdfh.ch/groups/9999/testgroup> <${KnoraAdminPrefix}groupName> "TestImportGroup" <$AdminGraph> .
           |""".stripMargin
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq"      -> adminNqWithSystemAdmin,
                        "rdf/data.nq"       -> dataNq,
                        "rdf/ontology-0.nq" -> ontologyNq,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Completed)
      }
    },
    test("strips built-in SystemUser triples (succeeds instead of rejecting)") {
      val adminNqWithSystemUser =
        s"""<http://rdfh.ch/projects/9999> <$RdfType> <${KnoraAdminPrefix}knoraProject> <$AdminGraph> .
           |<http://rdfh.ch/projects/9999> <${KnoraAdminPrefix}projectShortcode> "9999" <$AdminGraph> .
           |<http://www.knora.org/ontology/knora-admin#SystemUser> <$RdfType> <${KnoraAdminPrefix}User> <$AdminGraph> .
           |<http://www.knora.org/ontology/knora-admin#SystemUser> <${KnoraAdminPrefix}email> "system@localhost" <$AdminGraph> .
           |<http://www.knora.org/ontology/knora-admin#SystemUser> <${KnoraAdminPrefix}username> "system" <$AdminGraph> .
           |<http://rdfh.ch/groups/9999/testgroup> <$RdfType> <${KnoraAdminPrefix}UserGroup> <$AdminGraph> .
           |<http://rdfh.ch/groups/9999/testgroup> <${KnoraAdminPrefix}groupName> "TestImportGroup" <$AdminGraph> .
           |""".stripMargin
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq"      -> adminNqWithSystemUser,
                        "rdf/data.nq"       -> dataNq,
                        "rdf/ontology-0.nq" -> ontologyNq,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Completed)
      }
    },
    test("accepts import containing users not in the project (no isInProject check)") {
      val adminNqWithUserNotInProject =
        s"""<http://rdfh.ch/projects/9999> <$RdfType> <${KnoraAdminPrefix}knoraProject> <$AdminGraph> .
           |<http://rdfh.ch/projects/9999> <${KnoraAdminPrefix}projectShortcode> "9999" <$AdminGraph> .
           |<http://rdfh.ch/users/outsider001> <$RdfType> <${KnoraAdminPrefix}User> <$AdminGraph> .
           |<http://rdfh.ch/users/outsider001> <${KnoraAdminPrefix}email> "outsider@example.com" <$AdminGraph> .
           |<http://rdfh.ch/users/outsider001> <${KnoraAdminPrefix}username> "outsiderUser" <$AdminGraph> .
           |<http://rdfh.ch/groups/9999/testgroup> <$RdfType> <${KnoraAdminPrefix}UserGroup> <$AdminGraph> .
           |<http://rdfh.ch/groups/9999/testgroup> <${KnoraAdminPrefix}groupName> "TestImportGroup" <$AdminGraph> .
           |""".stripMargin
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq"      -> adminNqWithUserNotInProject,
                        "rdf/data.nq"       -> dataNq,
                        "rdf/ontology-0.nq" -> ontologyNq,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Completed)
      }
    },
    test("rejects malformed admin.nq") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq"      -> "this is not valid nquads content <<<>>>",
                        "rdf/data.nq"       -> dataNq,
                        "rdf/ontology-0.nq" -> ontologyNq,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("rejects malformed data.nq") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq"      -> adminNq,
                        "rdf/data.nq"       -> "not valid { nquads } content",
                        "rdf/ontology-0.nq" -> ontologyNq,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("rejects malformed ontology nq") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq"      -> adminNq,
                        "rdf/data.nq"       -> dataNq,
                        "rdf/ontology-0.nq" -> "broken <<< ontology >>> data",
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("rejects malformed permission.nq") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq"      -> adminNq,
                        "rdf/data.nq"       -> dataNq,
                        "rdf/ontology-0.nq" -> ontologyNq,
                        "rdf/permission.nq" -> "invalid permission nquads !!!",
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed)
      }
    },
    test("successful import uploads all NQuads to triplestore") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq"      -> adminNq,
                        "rdf/data.nq"       -> dataNq,
                        "rdf/ontology-0.nq" -> ontologyNq,
                        "rdf/permission.nq" -> permissionNq,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          bytes  <- env.uploadedBytesRef.get
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(
          result.status == DataTaskStatus.Completed,
          bytes.nonEmpty,
        )
      }
    },
    test("uploaded stream contains data from all NQuads files") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq"      -> adminNq,
                        "rdf/data.nq"       -> dataNq,
                        "rdf/ontology-0.nq" -> ontologyNq,
                        "rdf/permission.nq" -> permissionNq,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          bytes  <- env.uploadedBytesRef.get
          content = new String(bytes.toArray, StandardCharsets.UTF_8)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(
          result.status == DataTaskStatus.Completed,
          content.contains("projectShortcode"),
          content.contains("resource001"),
          content.contains("owl#Ontology"),
          content.contains("Permission"),
        )
      }
    },
    test("uploaded stream carries no permission-set link, set node or grant from the bag") {
      val kb        = "http://www.knora.org/ontology/knora-base#"
      val dataGraph = "http://www.knora.org/data/9999/test"
      val setsGraph = "http://www.knora.org/data/permissionsets"
      val forged    = "http://rdfh.ch/permissionsets/v1/forged"
      val forgedNq  =
        s"""<http://rdfh.ch/9999/resource001> <${kb}hasPermissionSet> <$forged> <$dataGraph> .
           |<http://rdfh.ch/9999/resource001> <${kb}hasPermissionS\\u0065t> <$forged> <$dataGraph> .
           |<$forged> <$RdfType> <${kb}PermissionSet> <$dataGraph> .
           |<$forged> <${kb}grantsChangeRights> <http://www.knora.org/ontology/knora-admin#UnknownUser> <$dataGraph> .
           |<http://rdfh.ch/other> <${kb}grantsView> <http://www.knora.org/ontology/knora-admin#UnknownUser> <$dataGraph> .
           |<http://rdfh.ch/9999/resource001> <http://example.org/p> "kept" <$setsGraph> .
           |""".stripMargin
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <-
            buildBagItZip(payloadFiles =
              Map("rdf/admin.nq" -> adminNq, "rdf/data.nq" -> (dataNq + forgedNq), "rdf/ontology-0.nq" -> ontologyNq),
            )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          bytes  <- env.uploadedBytesRef.get
          content = new String(bytes.toArray, StandardCharsets.UTF_8)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(
          result.status == DataTaskStatus.Completed,
          content.contains("resource001"),
          !content.contains("hasPermissionSet"),
          !content.contains("forged"),
          !content.contains("grants"),
          !content.contains("example.org/p"),
        )
      }
    },
    test("uploaded stream carries no permission-set quad forged into the admin graph of admin.nq") {
      val kb       = "http://www.knora.org/ontology/knora-base#"
      val forged   = "http://rdfh.ch/permissionsets/v1/forged"
      val forgedNq =
        s"""<http://rdfh.ch/users/test001> <${kb}hasPermissionSet> <$forged> <$AdminGraph> .
           |<$forged> <$RdfType> <${kb}PermissionSet> <$AdminGraph> .
           |<$forged> <${kb}grantsChangeRights> <${KnoraAdminPrefix}UnknownUser> <$AdminGraph> .
           |""".stripMargin
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <-
            buildBagItZip(payloadFiles =
              Map("rdf/admin.nq" -> (adminNq + forgedNq), "rdf/data.nq" -> dataNq, "rdf/ontology-0.nq" -> ontologyNq),
            )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          bytes  <- env.uploadedBytesRef.get
          content = new String(bytes.toArray, StandardCharsets.UTF_8)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(
          result.status == DataTaskStatus.Completed,
          content.contains("knoraProject"),
          content.contains("isInProject"),
          !content.contains("hasPermissionSet"),
          !content.contains("forged"),
          !content.contains("grants"),
        )
      }
    },
    test("an unparseable hasPermissions literal fails the import before anything is uploaded") {
      val badNq =
        s"""<http://rdfh.ch/9999/resource001> <http://www.knora.org/ontology/knora-base#hasPermissions> "not a permission" <http://www.knora.org/data/9999/test> .
           |""".stripMargin
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <-
            buildBagItZip(payloadFiles =
              Map("rdf/admin.nq" -> adminNq, "rdf/data.nq" -> (dataNq + badNq), "rdf/ontology-0.nq" -> ontologyNq),
            )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          bytes  <- env.uploadedBytesRef.get
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(
          result.status == DataTaskStatus.Failed,
          bytes.isEmpty,
          result.toString.contains("not a permission"),
        )
      }
    },
    test("uploaded stream triggers ontology cache refresh") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq"      -> adminNq,
                        "rdf/data.nq"       -> dataNq,
                        "rdf/ontology-0.nq" -> ontologyNq,
                        "rdf/permission.nq" -> permissionNq,
                      ),
                    )
          task          <- env.service.importDataExport(testProjectIri, testUser, stream)
          _             <- pollUntilDone(env.service, task.id)
          refreshCalled <- env.refreshCacheCalled.get
          _             <- cleanupImport(env, task.id)
        } yield assertTrue(refreshCalled)
      }
    },
    test("rejects duplicate import while one exists") {
      ZIO.scoped {
        for {
          env     <- makeTestEnv
          stream1 <- buildBagItZip()
          stream2 <- buildBagItZip()
          task    <- env.service.importDataExport(testProjectIri, testUser, stream1)
          _       <- pollUntilDone(env.service, task.id)
          _       <- ImportSlotTestSupport.awaitFree(env.slot)
          exit    <- env.service.importDataExport(testProjectIri, testUser, stream2).exit
          _       <- cleanupImport(env, task.id)
        } yield assertTrue(
          exit.isFailure,
          exit.causeOption.flatMap(_.failureOption).exists {
            case ImportExistsError(t) => t.id == task.id
            case _                    => false
          },
        )
      }
    },
    test("temp directory is cleaned up on success") {
      ZIO.scoped {
        for {
          env     <- makeTestEnv
          stream  <- buildBagItZip()
          task    <- env.service.importDataExport(testProjectIri, testUser, stream)
          result  <- pollUntilDone(env.service, task.id)
          zipPath <- env.storage.importBagItZipPath(task.id)
          tempDir  = zipPath.parent.get / "temp"
          // Scope finalizer deletes temp dir after task is marked Completed, so poll for deletion
          _ <- Files
                 .exists(tempDir)
                 .flatMap(exists => ZIO.fail(()).when(exists))
                 .retry(
                   Schedule.spaced(100.millis) && Schedule.recurs(50),
                 )
                 .ignore
          zipExists  <- Files.exists(zipPath)
          tempExists <- Files.exists(tempDir)
          _          <- cleanupImport(env, task.id)
        } yield assertTrue(
          result.status == DataTaskStatus.Completed,
          zipExists,
          !tempExists,
        )
      }
    },
    test("temp directory is cleaned up on failure") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      bagInfoFields = List(
                        "KnoraBase-Version" -> "999",
                        "Dsp-Api-Version"   -> BuildInfo.version,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          // Cleanup runs before task is marked Failed, so no extra sleep needed
          zipPath    <- env.storage.importBagItZipPath(task.id)
          tempDir     = zipPath.parent.get / "temp"
          zipExists  <- Files.exists(zipPath)
          tempExists <- Files.exists(tempDir)
          _          <- cleanupImport(env, task.id)
        } yield assertTrue(
          result.status == DataTaskStatus.Failed,
          zipExists,
          !tempExists,
        )
      }
    },
    test("import without assets/assets.zip does not call ingest") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip()
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          calls  <- env.ingestImportCalls.get
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(
          result.status == DataTaskStatus.Completed,
          calls.isEmpty,
        )
      }
    },
    test("import with assets/assets.zip calls ingest importProject with correct shortcode") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      binaryPayloadFiles = Map(
                        "assets/assets.zip" -> "fake-asset-zip-content".getBytes(StandardCharsets.UTF_8),
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          calls  <- env.ingestImportCalls.get
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(
          result.status == DataTaskStatus.Completed,
          calls.isDefined,
          calls.get._1 == Shortcode.unsafeFrom("9999"),
        )
      }
    },
    suite("idempotent user handling")(
      test("import with built-in SystemUser in admin.nq strips their triples and succeeds") {
        val adminWithBuiltIn =
          adminNq + s"""<http://www.knora.org/ontology/knora-admin#SystemUser> <$RdfType> <${KnoraAdminPrefix}User> <$AdminGraph> .
                       |<http://www.knora.org/ontology/knora-admin#SystemUser> <${KnoraAdminPrefix}email> "system@localhost" <$AdminGraph> .
                       |<http://www.knora.org/ontology/knora-admin#SystemUser> <${KnoraAdminPrefix}username> "system" <$AdminGraph> .
                       |""".stripMargin
        ZIO.scoped {
          for {
            env    <- makeTestEnv
            stream <- buildBagItZip(payloadFiles =
                        Map(
                          "rdf/admin.nq"      -> adminWithBuiltIn,
                          "rdf/data.nq"       -> dataNq,
                          "rdf/ontology-0.nq" -> ontologyNq,
                        ),
                      )
            task   <- env.service.importDataExport(testProjectIri, testUser, stream)
            result <- pollUntilDone(env.service, task.id)
            _      <- cleanupImport(env, task.id)
          } yield assertTrue(result.status == DataTaskStatus.Completed)
        }
      },
      test("import with root user fails") {
        val adminWithRoot =
          s"""<http://rdfh.ch/projects/9999> <$RdfType> <${KnoraAdminPrefix}knoraProject> <$AdminGraph> .
             |<http://rdfh.ch/projects/9999> <${KnoraAdminPrefix}projectShortcode> "9999" <$AdminGraph> .
             |<http://rdfh.ch/users/rootuser> <$RdfType> <${KnoraAdminPrefix}User> <$AdminGraph> .
             |<http://rdfh.ch/users/rootuser> <${KnoraAdminPrefix}email> "root@example.com" <$AdminGraph> .
             |<http://rdfh.ch/users/rootuser> <${KnoraAdminPrefix}username> "root" <$AdminGraph> .
             |<http://rdfh.ch/users/rootuser> <${KnoraAdminPrefix}isInProject> <http://rdfh.ch/projects/9999> <$AdminGraph> .
             |<http://rdfh.ch/groups/9999/testgroup> <$RdfType> <${KnoraAdminPrefix}UserGroup> <$AdminGraph> .
             |<http://rdfh.ch/groups/9999/testgroup> <${KnoraAdminPrefix}groupName> "TestImportGroup" <$AdminGraph> .
             |""".stripMargin
        ZIO.scoped {
          for {
            env    <- makeTestEnv
            stream <- buildBagItZip(payloadFiles =
                        Map(
                          "rdf/admin.nq"      -> adminWithRoot,
                          "rdf/data.nq"       -> dataNq,
                          "rdf/ontology-0.nq" -> ontologyNq,
                        ),
                      )
            task   <- env.service.importDataExport(testProjectIri, testUser, stream)
            result <- pollUntilDone(env.service, task.id)
            _      <- cleanupImport(env, task.id)
          } yield assertTrue(result.status == DataTaskStatus.Failed)
        }
      },
      test("import fails when root user already exists on target (found by IRI)") {
        val existingRoot = KnoraUser(
          id = UserIri.unsafeFrom("http://rdfh.ch/users/rootuser"),
          username = Username.unsafeFrom("root"),
          email = Email.unsafeFrom("root@example.com"),
          familyName = FamilyName.unsafeFrom("Root"),
          givenName = GivenName.unsafeFrom("User"),
          password = PasswordHash.unsafeFrom("hashedpw"),
          preferredLanguage = LanguageCode.EN,
          status = UserStatus.Active,
          isInProject = Chunk.empty,
          isInGroup = Chunk.empty,
          isInSystemAdminGroup = SystemAdmin.IsSystemAdmin,
          isInProjectAdminGroup = Chunk.empty,
        )
        val adminWithRoot =
          s"""<http://rdfh.ch/projects/9999> <$RdfType> <${KnoraAdminPrefix}knoraProject> <$AdminGraph> .
             |<http://rdfh.ch/projects/9999> <${KnoraAdminPrefix}projectShortcode> "9999" <$AdminGraph> .
             |<http://rdfh.ch/users/rootuser> <$RdfType> <${KnoraAdminPrefix}User> <$AdminGraph> .
             |<http://rdfh.ch/users/rootuser> <${KnoraAdminPrefix}email> "root@example.com" <$AdminGraph> .
             |<http://rdfh.ch/users/rootuser> <${KnoraAdminPrefix}username> "root" <$AdminGraph> .
             |<http://rdfh.ch/users/rootuser> <${KnoraAdminPrefix}isInProject> <http://rdfh.ch/projects/9999> <$AdminGraph> .
             |<http://rdfh.ch/groups/9999/testgroup> <$RdfType> <${KnoraAdminPrefix}UserGroup> <$AdminGraph> .
             |<http://rdfh.ch/groups/9999/testgroup> <${KnoraAdminPrefix}groupName> "TestImportGroup" <$AdminGraph> .
             |""".stripMargin
        ZIO.scoped {
          for {
            env <- makeTestEnv
            // Root user already exists on target — found by IRI
            _ <- env.userFindByIdRef.set(iri =>
                   ZIO.succeed(if (iri.value == "http://rdfh.ch/users/rootuser") Some(existingRoot) else None),
                 )
            _ <- env.userFindByEmailRef.set(email =>
                   ZIO.succeed(if (email.value == "root@example.com") Some(existingRoot) else None),
                 )
            _ <- env.userFindByUsernameRef.set(username =>
                   ZIO.succeed(if (username.value == "root") Some(existingRoot) else None),
                 )
            stream <- buildBagItZip(payloadFiles =
                        Map(
                          "rdf/admin.nq"      -> adminWithRoot,
                          "rdf/data.nq"       -> dataNq,
                          "rdf/ontology-0.nq" -> ontologyNq,
                        ),
                      )
            task   <- env.service.importDataExport(testProjectIri, testUser, stream)
            result <- pollUntilDone(env.service, task.id)
            _      <- cleanupImport(env, task.id)
          } yield assertTrue(result.status == DataTaskStatus.Failed)
        }
      },
      test("import with non-root SystemAdmin user strips isInSystemAdminGroup and succeeds") {
        val adminWithSysAdmin =
          s"""<http://rdfh.ch/projects/9999> <$RdfType> <${KnoraAdminPrefix}knoraProject> <$AdminGraph> .
             |<http://rdfh.ch/projects/9999> <${KnoraAdminPrefix}projectShortcode> "9999" <$AdminGraph> .
             |<http://rdfh.ch/users/admin001> <$RdfType> <${KnoraAdminPrefix}User> <$AdminGraph> .
             |<http://rdfh.ch/users/admin001> <${KnoraAdminPrefix}email> "admin@example.com" <$AdminGraph> .
             |<http://rdfh.ch/users/admin001> <${KnoraAdminPrefix}username> "adminUser" <$AdminGraph> .
             |<http://rdfh.ch/users/admin001> <${KnoraAdminPrefix}isInProject> <http://rdfh.ch/projects/9999> <$AdminGraph> .
             |<http://rdfh.ch/users/admin001> <${KnoraAdminPrefix}isInSystemAdminGroup> "true"^^<http://www.w3.org/2001/XMLSchema#boolean> <$AdminGraph> .
             |<http://rdfh.ch/groups/9999/testgroup> <$RdfType> <${KnoraAdminPrefix}UserGroup> <$AdminGraph> .
             |<http://rdfh.ch/groups/9999/testgroup> <${KnoraAdminPrefix}groupName> "TestImportGroup" <$AdminGraph> .
             |""".stripMargin
        ZIO.scoped {
          for {
            env    <- makeTestEnv
            stream <- buildBagItZip(payloadFiles =
                        Map(
                          "rdf/admin.nq"      -> adminWithSysAdmin,
                          "rdf/data.nq"       -> dataNq,
                          "rdf/ontology-0.nq" -> ontologyNq,
                        ),
                      )
            task       <- env.service.importDataExport(testProjectIri, testUser, stream)
            result     <- pollUntilDone(env.service, task.id)
            uploaded   <- env.uploadedBytesRef.get
            _          <- cleanupImport(env, task.id)
            uploadedStr = new String(uploaded.toArray, StandardCharsets.UTF_8)
          } yield assertTrue(
            result.status == DataTaskStatus.Completed,
            !uploadedStr.contains("isInSystemAdminGroup> \"true\""),
          )
        }
      },
      test("import with existing user by IRI merges memberships") {
        val existingUser = KnoraUser(
          id = UserIri.unsafeFrom("http://rdfh.ch/users/test001"),
          username = Username.unsafeFrom("testImportUser"),
          email = Email.unsafeFrom("test@example.com"),
          familyName = FamilyName.unsafeFrom("Test"),
          givenName = GivenName.unsafeFrom("User"),
          password = PasswordHash.unsafeFrom("hashedpw"),
          preferredLanguage = LanguageCode.EN,
          status = UserStatus.Active,
          isInProject = Chunk.empty,
          isInGroup = Chunk.empty,
          isInSystemAdminGroup = SystemAdmin.IsNotSystemAdmin,
          isInProjectAdminGroup = Chunk.empty,
        )
        ZIO.scoped {
          for {
            env <- makeTestEnv
            _   <- env.userFindByIdRef.set(iri =>
                   ZIO.succeed(if (iri.value == "http://rdfh.ch/users/test001") Some(existingUser) else None),
                 )
            _ <- env.userFindByEmailRef.set(email =>
                   ZIO.succeed(if (email.value == "test@example.com") Some(existingUser) else None),
                 )
            _ <- env.userFindByUsernameRef.set(username =>
                   ZIO.succeed(if (username.value == "testImportUser") Some(existingUser) else None),
                 )
            stream     <- buildBagItZip()
            task       <- env.service.importDataExport(testProjectIri, testUser, stream)
            result     <- pollUntilDone(env.service, task.id)
            uploaded   <- env.uploadedBytesRef.get
            _          <- cleanupImport(env, task.id)
            uploadedStr = new String(uploaded.toArray, StandardCharsets.UTF_8)
          } yield assertTrue(
            result.status == DataTaskStatus.Completed,
            // Existing user's full triples are NOT in the upload (stripped)
            !uploadedStr.contains("test@example.com"),
            // But membership triple for the project IS added
            uploadedStr.contains("isInProject"),
          )
        }
      },
      test("import fails when existing user IRI has different email") {
        val existingUser = KnoraUser(
          id = UserIri.unsafeFrom("http://rdfh.ch/users/test001"),
          username = Username.unsafeFrom("testImportUser"),
          email = Email.unsafeFrom("different@example.com"), // different email
          familyName = FamilyName.unsafeFrom("Test"),
          givenName = GivenName.unsafeFrom("User"),
          password = PasswordHash.unsafeFrom("hashedpw"),
          preferredLanguage = LanguageCode.EN,
          status = UserStatus.Active,
          isInProject = Chunk.empty,
          isInGroup = Chunk.empty,
          isInSystemAdminGroup = SystemAdmin.IsNotSystemAdmin,
          isInProjectAdminGroup = Chunk.empty,
        )
        ZIO.scoped {
          for {
            env <- makeTestEnv
            _   <- env.userFindByIdRef.set(iri =>
                   ZIO.succeed(if (iri.value == "http://rdfh.ch/users/test001") Some(existingUser) else None),
                 )
            stream <- buildBagItZip()
            task   <- env.service.importDataExport(testProjectIri, testUser, stream)
            result <- pollUntilDone(env.service, task.id)
            _      <- cleanupImport(env, task.id)
          } yield assertTrue(result.status == DataTaskStatus.Failed)
        }
      },
      test("import fails when email collides with different user IRI") {
        val otherUser = KnoraUser(
          id = UserIri.unsafeFrom("http://rdfh.ch/users/other999"),
          username = Username.unsafeFrom("otherUser"),
          email = Email.unsafeFrom("test@example.com"), // same email as import user
          familyName = FamilyName.unsafeFrom("Other"),
          givenName = GivenName.unsafeFrom("User"),
          password = PasswordHash.unsafeFrom("hashedpw"),
          preferredLanguage = LanguageCode.EN,
          status = UserStatus.Active,
          isInProject = Chunk.empty,
          isInGroup = Chunk.empty,
          isInSystemAdminGroup = SystemAdmin.IsNotSystemAdmin,
          isInProjectAdminGroup = Chunk.empty,
        )
        ZIO.scoped {
          for {
            env <- makeTestEnv
            // IRI not found, but email matches a different user
            _ <- env.userFindByEmailRef.set(email =>
                   ZIO.succeed(if (email.value == "test@example.com") Some(otherUser) else None),
                 )
            stream <- buildBagItZip()
            task   <- env.service.importDataExport(testProjectIri, testUser, stream)
            result <- pollUntilDone(env.service, task.id)
            _      <- cleanupImport(env, task.id)
          } yield assertTrue(
            result.status == DataTaskStatus.Failed,
            result.errorMessage.exists(_.contains("test@example.com")),
            result.errorMessage.exists(_.contains("already used")),
          )
        }
      },
    ),
    test("applies data shapes: rejects data.nq with attachedToUser pointing at SystemUser") {
      val dataGraph            = "http://www.knora.org/data/9999/test"
      val resourceType         = "http://www.knora.org/ontology/9999/test#TestResource"
      val attachedToUser       = "http://www.knora.org/ontology/knora-base#attachedToUser"
      val dataNqWithSystemUser =
        s"""<http://rdfh.ch/9999/resource001> <$RdfType> <$resourceType> <$dataGraph> .
           |<http://rdfh.ch/9999/resource001> <$attachedToUser> <${KnoraAdminPrefix}SystemUser> <$dataGraph> .
           |""".stripMargin
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq"      -> adminNq,
                        "rdf/data.nq"       -> dataNqWithSystemUser,
                        "rdf/ontology-0.nq" -> ontologyNq,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(
          result.status == DataTaskStatus.Failed,
          result.errorMessage.exists(_.contains("AttachedToUserNotBuiltIn-Shape")),
        )
      }
    },
  ).provide(configLayer) @@ TestAspect.withLiveClock @@ TestAspect.withLiveRandom @@ TestAspect.timeout(30.seconds)
}
