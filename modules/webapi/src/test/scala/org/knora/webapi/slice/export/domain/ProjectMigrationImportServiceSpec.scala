/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.apache.jena.riot.Lang
import org.apache.jena.riot.RDFDataMgr
import org.apache.jena.system.Txn
import org.junit.runner.RunWith
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path
import zio.stream.ZStream
import zio.test.*

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

import org.knora.bagit.BagIt
import org.knora.bagit.ExtractionLimits
import org.knora.bagit.domain.BagInfo
import org.knora.bagit.domain.Compression
import org.knora.bagit.domain.PayloadEntry
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.KnoraBaseVersion
import org.knora.webapi.TestDataFactory
import org.knora.webapi.core.TestAppConfig
import org.knora.webapi.http.version.BuildInfo
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.admin.domain.model.*
import org.knora.webapi.slice.admin.domain.model.KnoraProject.*
import org.knora.webapi.slice.admin.domain.service.*
import org.knora.webapi.slice.admin.repo.service.KnoraUserRepoLive
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.AssetId
import org.knora.webapi.slice.common.domain.LanguageCode
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.store.triplestore.api.LateWrite
import org.knora.webapi.store.triplestore.api.TestTripleStore
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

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
    def loadFailureAfter(
      ontologyIri: OntologyIri,
      update: TriplestoreService.Queries.Update,
    ): Task[Option[String]] = ZIO.none
  }

  // TriplestoreService stub that captures uploaded bytes
  private def stubTriplestoreService(
    uploadedRef: Ref[Chunk[Byte]],
    beforeUpload: Ref[Task[Unit]],
    save: Chunk[Byte] => Task[Unit],
  ): TriplestoreService =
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

      override def rawQuery(request: RawSparqlRequest): IO[SparqlPassthroughException, RawSparqlResponse] =
        ZIO.die(new UnsupportedOperationException("not used in import tests"))

      override def uploadNQuads(stream: ZStream[Any, Throwable, Byte]): Task[Unit] =
        beforeUpload.get.flatten *> stream.runCollect.flatMap(bytes => uploadedRef.set(bytes) *> save(bytes))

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
      override def probeConnection(): Task[Unit]                                   = ZIO.unit
      override def replaceGraph(graphIri: InternalIri, turtle: String): Task[Unit] = ZIO.unit
      override def dropGraph(graphName: String): Task[Unit]                        = ZIO.unit
      override def compact(): Task[Boolean]                                        = ZIO.succeed(false)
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
    beforeUpload: Ref[Task[Unit]],
    usableBytes: Ref[Map[Path, Long]],
    isOneDevice: Ref[Boolean],
    slot: ImportSlot,
    taskStateRef: Ref[Option[CurrentDataTask]],
  )

  private val configLayer: ULayer[Unit] = TestAppConfig.layer()

  private val ingestWithoutAssets: DspIngestClient = new DspIngestClient {
    private def unused = ZIO.die(new UnsupportedOperationException("not used without assets"))

    override def getAssetInfo(shortcode: Shortcode, assetId: AssetId): Task[AssetInfoResponse]       = unused
    override def listAssets(shortcode: Shortcode): Task[Chunk[IngestAsset]]                          = unused
    override def assetsSizeInBytes(shortcode: Shortcode): Task[Long]                                 = unused
    override def withAssetFolder[A](shortcode: Shortcode)(use: Option[Path] => Task[A]): Task[A]     = unused
    override def eraseProject(shortcode: Shortcode): Task[Unit]                                      = unused
    override def assetsBaseFolder: UIO[Path]                                                         = unused
    override def ensureAssetsPlaceable(shortcode: Shortcode, projectIri: ProjectIri): Task[Unit]     = unused
    override def placeAssets(shortcode: Shortcode, projectIri: ProjectIri, source: Path): Task[Unit] = unused
    override def confirmAssets(shortcode: Shortcode, projectIri: ProjectIri): Task[Unit]             = ZIO.unit
    override def clearImportMarker(shortcode: Shortcode): Task[Unit]                                 = unused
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
        new ProjectDataImportService(
          state,
          new ProjectDataImportStorageService(),
          null,
          null,
          null,
          null,
          null,
          null,
          slot,
        ),
        ref,
      )
    }

  private val makeTestEnv: ZIO[Any, Nothing, TestEnv] = makeTestEnvWith(noopPersistence)

  private def makeTestEnvWith(
    persistence: DataTaskPersistence,
    dspIngestClient: DspIngestClient = ingestWithoutAssets,
    users: Option[KnoraUserRepo] = None,
    caches: Option[CacheManager] = None,
    save: Chunk[Byte] => Task[Unit] = _ => ZIO.unit,
  ): ZIO[Any, Nothing, TestEnv] = for {
    projectFindByIdRef        <- Ref.make[ProjectIri => Task[Option[KnoraProject]]](_ => ZIO.none)
    projectFindByShortcodeRef <- Ref.make[Shortcode => Task[Option[KnoraProject]]](_ => ZIO.none)
    userFindByIdRef           <- Ref.make[UserIri => Task[Option[KnoraUser]]](_ => ZIO.none)
    userFindByEmailRef        <- Ref.make[Email => Task[Option[KnoraUser]]](_ => ZIO.none)
    userFindByUsernameRef     <- Ref.make[Username => Task[Option[KnoraUser]]](_ => ZIO.none)
    groupFindByIdRef          <- Ref.make[GroupIri => Task[Option[KnoraGroup]]](_ => ZIO.none)
    groupFindByNameRef        <- Ref.make[GroupName => Task[Option[KnoraGroup]]](_ => ZIO.none)
    uploadedBytesRef          <- Ref.make[Chunk[Byte]](Chunk.empty)
    refreshCacheCalled        <- Ref.make[Boolean](false)
    beforeUpload              <- Ref.make[Task[Unit]](ZIO.unit)
    usableBytesRef            <- Ref.make(Map.empty[Path, Long])
    isOneDevice               <- Ref.make(false)

    projectRepo   = stubProjectRepo(projectFindByIdRef, projectFindByShortcodeRef)
    userRepo      = users.getOrElse(stubUserRepo(userFindByIdRef, userFindByEmailRef, userFindByUsernameRef))
    groupRepo     = stubGroupRepo(groupFindByIdRef, groupFindByNameRef)
    triplestore   = stubTriplestoreService(uploadedBytesRef, beforeUpload, save)
    ontologyCache = stubOntologyCache(refreshCacheCalled)
    diskSpace     = new DiskSpace {
                  def usableBytes(path: Path): IO[IOException, Long] =
                    usableBytesRef.get.map(_.collectFirst {
                      case (p, free) if path.startsWith(p) => free
                    }.getOrElse(Long.MaxValue))
                  override def onSameDevice(a: Path, b: Path): IO[IOException, Boolean] = isOneDevice.get
                }

    // Construct services with mock repos; null for unused dependencies
    projectService = KnoraProjectService(projectRepo, null, null)
    userService    = KnoraUserService(userRepo, groupRepo, null, null)
    groupService   = KnoraGroupService(groupRepo, null, null)
    storage        = new ProjectMigrationStorageService()

    // Build the import service layer
    cacheManager  <- ZIO.fromOption(caches).orElse(ZIO.service[CacheManager].provide(CacheManager.layer))
    slot          <- Ref.make(false).map(new ImportSlot(_))
    taskStateRef  <- Ref.make[Option[CurrentDataTask]](None)
    taskState      = new DataTaskState(taskStateRef, persistence)
    shaclValidator = new ProjectMigrationImportValidator()
    service        =
      new ProjectMigrationImportService(
        taskState,
        diskSpace,
        dspIngestClient,
        groupService,
        projectService,
        shaclValidator,
        storage,
        triplestore,
        ontologyCache,
        userService,
        slot,
        cacheManager,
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
    beforeUpload,
    usableBytesRef,
    isOneDevice,
    slot,
    taskStateRef,
  )

  private val existingUser = KnoraUser(
    id = UserIri.unsafeFrom("http://rdfh.ch/users/test001"),
    username = Username.unsafeFrom("testImportUser"),
    email = Email.unsafeFrom("test@example.com"),
    familyName = FamilyName.unsafeFrom("Test"),
    givenName = GivenName.unsafeFrom("User"),
    password = PasswordHash.unsafeFrom("hashedpw"),
    preferredLanguage = LanguageCode.EN,
    status = UserStatus.Active,
    isInProject = Chunk(TestDataFactory.someProject.id),
    isInGroup = Chunk.empty,
    isInSystemAdminGroup = SystemAdmin.IsNotSystemAdmin,
    isInProjectAdminGroup = Chunk.empty,
  )

  private val userRepo = ZIO.serviceWithZIO[KnoraUserRepo]

  private def saveQuads(nquads: Chunk[Byte]): RIO[TestTripleStore, Unit] =
    TriplestoreServiceInMemory.getDataset.flatMap(dataset =>
      ZIO.attempt(
        Txn.executeWrite(
          dataset,
          () => RDFDataMgr.read(dataset, new ByteArrayInputStream(nquads.toArray), Lang.NQUADS),
        ),
      ),
    )

  private def importForCachedUser(save: Chunk[Byte] => RIO[TestTripleStore, Unit]) =
    for {
      caches <- ZIO.service[CacheManager]
      users  <- ZIO.service[KnoraUserRepo]
      store  <- ZIO.environment[TestTripleStore]
      _      <- users.save(existingUser)
      env    <- makeTestEnvWith(
               noopPersistence,
               users = Some(users),
               caches = Some(caches),
               save = bytes => users.findById(existingUser.id) *> save(bytes).provideEnvironment(store),
             )
      stream <- buildBagItZip()
      task   <- env.service
                .importDataExport(testProjectIri, testUser, stream)
                .mapError(e => new IllegalStateException(e.toString))
      result <- pollUntilDone(env.service, task.id).orElseFail(new IllegalStateException("The import did not end"))
      _      <- cleanupImport(env, task.id)
    } yield result

  private val hasImportedMembership =
    for {
      looked  <- userRepo(_.findById(existingUser.id)).someOrFailException
      users   <- ZIO.service[KnoraUserRepo]
      _       <- KnoraUserService(users, null, null, null).updateUserStatus(looked, UserStatus.Inactive)
      saved   <- userRepo(_.findByUsername(existingUser.username)).someOrFailException
      expected = Set(TestDataFactory.someProject.id, testProjectIri)
    } yield assertTrue(looked.isInProject.toSet == expected, saved.isInProject.toSet == expected, !saved.status.value)

  private val cachedUserSuite = suite("an existing user who was cached before the import has the new memberships")(
    test("after the import, and after a further update of the user") {
      for {
        result <- importForCachedUser(saveQuads)
        user   <- hasImportedMembership
      } yield assertTrue(result.isCompleted) && user
    },
    test("after an upload that was saved but failed") {
      for {
        result <- importForCachedUser(saveQuads(_) *> ZIO.fail(new RuntimeException("failed")))
        user   <- hasImportedMembership
      } yield assertTrue(result.isFailed) && user
    },
    test("after an upload that is saved only after the import has failed") {
      for {
        gate   <- Promise.make[Nothing, Unit]
        result <- importForCachedUser(bytes => LateWrite.outlivingItsRequest(gate.await *> saveQuads(bytes)))
        before <- userRepo(_.findById(existingUser.id)).someOrFailException
        _      <- gate.succeed(())
        user   <- AdminEntityLock.Users.run(ZIO.unit) *> hasImportedMembership
      } yield assertTrue(result.isFailed, before.isInProject == existingUser.isInProject) && user
    },
  ).provide(
    CacheManager.layer,
    KnoraUserRepoLive.layer,
    Scope.default,
    TestStringFormatter.layer,
    TriplestoreServiceInMemory.emptyLayer,
  )

  private val includedField = "Assets" -> "included"

  private def bagWith(
    field: Option[(String, String)],
    assets: Map[String, Array[Byte]] = Map.empty,
  ): ZIO[Scope, Throwable, ZStream[Any, Throwable, Byte]] =
    buildBagItZip(
      bagInfoFields =
        List("KnoraBase-Version" -> KnoraBaseVersion.toString, "Dsp-Api-Version" -> BuildInfo.version) ++ field,
      binaryPayloadFiles = assets.map { case (name, content) => s"assets/$name" -> content },
    )

  private def understatingSize(zip: Array[Byte], entry: String): Array[Byte] = {
    val buffer        = ByteBuffer.wrap(zip.clone()).order(ByteOrder.LITTLE_ENDIAN)
    val name          = entry.getBytes(StandardCharsets.UTF_8)
    val centralHeader = (0 to zip.length - 46 - name.length)
      .find(i => buffer.getInt(i) == 0x02014b50 && zip.slice(i + 46, i + 46 + name.length).sameElements(name))
      .get
    buffer.putInt(centralHeader + 24, 0).array()
  }

  private def withManifestAboveDefaultLimit(zip: Array[Byte]): Task[Array[Byte]] = ZIO.attemptBlocking {
    val in     = new ZipInputStream(new ByteArrayInputStream(zip))
    val result = new ByteArrayOutputStream()
    val out    = new ZipOutputStream(result)
    Iterator.continually(in.getNextEntry).takeWhile(_ != null).filterNot(_.getName.startsWith("tagmanifest-")).foreach {
      entry =>
        out.putNextEntry(new ZipEntry(entry.getName))
        out.write(in.readAllBytes())
        if (entry.getName.startsWith("manifest-"))
          out.write(Array.fill(ExtractionLimits.default.maxTagFileBytes.toInt)('\n'.toByte))
        out.closeEntry()
    }
    out.close()
    result.toByteArray
  }

  private def bytesOf(stream: ZStream[Any, Throwable, Byte]): Task[Array[Byte]] = stream.runCollect.map(_.toArray)

  private def oldAssetsZip(
    files: Map[String, String],
    filler: Int = 0,
    compression: Compression = Compression.Store,
  ): ZIO[Scope, Throwable, Array[Byte]] =
    for {
      dir <- Files.createTempDirectoryScoped(Some("old-assets"), Seq.empty)
      _   <- Files.createDirectories(dir / "0001")
      _   <- ZIO.foreachDiscard(files) { case (name, content) =>
             val file = dir / "0001" / name
             Files.createDirectories(file.parent.get) *> Files.writeBytes(file, Chunk.fromArray(content.getBytes))
           }
      info = BagInfo(
               sourceOrganization = Some("DaSCH Service Platform"),
               externalIdentifier = Some("9999"),
               additionalFields = List("Ingest-Export-Version" -> "1", "Filler" -> "x" * filler),
             )
      _ <- BagIt.create(
             List(PayloadEntry.Directory("", dir / "0001", compression)),
             dir / "0001.zip",
             bagInfo = Some(info),
           )
      bytes <- Files.readAllBytes(dir / "0001.zip")
    } yield bytes.toArray

  private val makeAssetsEnv = ZIO.serviceWithZIO[DspIngestClient](makeTestEnvWith(noopPersistence, _))

  private val assetsBase = ZIO.serviceWithZIO[DspIngestClient](_.assetsBaseFolder)

  private val storedAssets =
    assetsBase.flatMap(base =>
      Files
        .walk(base)
        .filterZIO(Files.isRegularFile(_))
        .mapZIO(f => Files.readAllBytes(f).map(b => base.relativize(f).toString -> new String(b.toArray)))
        .runCollect
        .map(_.toMap),
    )

  private def store(name: String, content: String) =
    assetsBase.flatMap { base =>
      Files.createDirectories((base / name).parent.get) *>
        Files.writeBytes(base / name, Chunk.fromArray(content.getBytes))
    }

  private def runImport(env: TestEnv, stream: ZStream[Any, Throwable, Byte]) =
    (for {
      _      <- env.uploadedBytesRef.set(Chunk.empty)
      task   <- env.service.importDataExport(testProjectIri, testUser, stream).mapError(Some(_))
      result <- pollUntilDone(env.service, task.id)
      _      <- ImportSlotTestSupport.awaitFree(env.slot)
      _      <- cleanupImport(env, task.id)
      bytes  <- env.uploadedBytesRef.get
    } yield (result, bytes.nonEmpty)).mapError(e => new RuntimeException(s"Unexpected failure: $e"))

  private val marker = ".imported-9999"

  private val twoAssets = Map("aa/bb/a.jpx" -> "a".getBytes, "aa/.hidden" -> "h".getBytes)

  private val twoAssetsStored = Map("9999/aa/bb/a.jpx" -> "a", "9999/aa/.hidden" -> "h")

  private def logged(text: String, level: LogLevel) =
    ZTestLogger.logOutput.map(_.exists(entry => entry.logLevel == level && entry.message().contains(text)))

  private val assetsSuite = suite("assets")(
    test("'included' with files: they are imported, and no marker is left") {
      for {
        env               <- makeAssetsEnv
        result            <- bagWith(Some(includedField), twoAssets).flatMap(runImport(env, _))
        (task, isUploaded) = result
        stored            <- storedAssets
      } yield assertTrue(task.isCompleted, isUploaded, stored == twoAssetsStored)
    },
    test("'included' without files: the import fails") {
      for {
        env               <- makeAssetsEnv
        result            <- bagWith(Some(includedField)).flatMap(runImport(env, _))
        (task, isUploaded) = result
      } yield assertTrue(task.isFailed, task.errorMessage.exists(_.contains("no files in 'data/assets/'")), !isUploaded)
    },
    test("'skipped' and 'none': the import runs without assets and logs it") {
      ZIO
        .foreach(List("skipped", "none"))(value =>
          for {
            env               <- makeAssetsEnv
            result            <- bagWith(Some("Assets" -> value)).flatMap(runImport(env, _))
            (task, isUploaded) = result
            stored            <- storedAssets
            isLogged          <- logged(s"no assets ($value)", LogLevel.Info)
          } yield assertTrue(task.isCompleted, isUploaded, stored.isEmpty, isLogged),
        )
        .map(TestResult.allSuccesses(_))
    },
    test("an unknown value fails the import") {
      for {
        env    <- makeAssetsEnv
        result <- bagWith(Some("Assets" -> "some"), twoAssets).flatMap(runImport(env, _))
      } yield assertTrue(result._1.isFailed, result._1.errorMessage.exists(_.contains("Unknown value 'some'")))
    },
    test("no field, with assets.zip: the files of the inner zip are imported") {
      for {
        env               <- makeAssetsEnv
        zip               <- oldAssetsZip(Map("aa/bb/a.jpx" -> "a", "aa/.hidden" -> "h"))
        result            <- bagWith(None, Map("assets.zip" -> zip)).flatMap(runImport(env, _))
        (task, isUploaded) = result
        stored            <- storedAssets
      } yield assertTrue(task.isCompleted, isUploaded, stored == twoAssetsStored)
    },
    test("no field, with an assets.zip that is no valid bag: the import fails") {
      for {
        env               <- makeAssetsEnv
        result            <- bagWith(None, Map("assets.zip" -> "not a zip".getBytes)).flatMap(runImport(env, _))
        (task, isUploaded) = result
        stored            <- storedAssets
      } yield assertTrue(task.isFailed, !isUploaded, stored.isEmpty)
    },
    test("no field, with an assets.zip made from an empty project folder: the import runs without assets") {
      for {
        env      <- makeAssetsEnv
        zip      <- oldAssetsZip(Map.empty)
        result   <- bagWith(None, Map("assets.zip" -> zip)).flatMap(runImport(env, _))
        stored   <- storedAssets
        isLogged <- logged("'assets.zip' has no files", LogLevel.Warning)
      } yield assertTrue(result._1.isCompleted, stored.isEmpty, isLogged)
    },
    test("no field, without assets.zip: the import runs without assets and warns") {
      for {
        env      <- makeAssetsEnv
        result   <- bagWith(None).flatMap(runImport(env, _))
        stored   <- storedAssets
        isLogged <- logged("does not say why", LogLevel.Warning)
      } yield assertTrue(result._1.isCompleted, stored.isEmpty, isLogged)
    },
    test("a manifest above the default limit of the bag reader is accepted, in the bag and in an assets.zip") {
      for {
        env   <- makeAssetsEnv
        bag   <- bagWith(Some("Assets" -> "none")).flatMap(bytesOf).flatMap(withManifestAboveDefaultLimit)
        outer <- runImport(env, ZStream.fromIterable(bag))
        zip   <- oldAssetsZip(Map("a.jpx" -> "a")).flatMap(withManifestAboveDefaultLimit)
        inner <- bagWith(None, Map("assets.zip" -> zip)).flatMap(runImport(env, _))
      } yield assertTrue(outer._1.isCompleted, inner._1.isCompleted)
    },
    test("a bag-info.txt above the default limit of the bag reader fails, in the bag and in an assets.zip") {
      val filler = ExtractionLimits.default.maxTagFileBytes.toInt
      for {
        env   <- makeAssetsEnv
        outer <- bagWith(Some("Filler" -> "x" * filler)).flatMap(runImport(env, _))
        zip   <- oldAssetsZip(Map("a.jpx" -> "a"), filler)
        inner <- bagWith(None, Map("assets.zip" -> zip)).flatMap(runImport(env, _))
      } yield assertTrue(
        List(outer, inner).forall(_._1.errorMessage.exists(_.startsWith("File too large: bag-info.txt"))),
      )
    },
    test("a zip that states too small a size is unpacked only as far as the disk has room, also an assets.zip") {
      val size = 1024 * 1024
      for {
        env       <- makeAssetsEnv
        importDir <- env.storage.importsDir
        _         <- env.usableBytes.set(Map(importDir -> (DiskSpace.ReserveInBytes + size / 2)))
        honest    <- bagWith(Some(includedField), Map("big.jpx" -> new Array[Byte](size))).flatMap(bytesOf)
        outer     <- runImport(env, ZStream.fromIterable(understatingSize(honest, "data/assets/big.jpx")))
        zip       <- oldAssetsZip(Map("big.jpx" -> "x" * size), compression = Compression.Deflate)
        inner     <- bagWith(None, Map("assets.zip" -> understatingSize(zip, "data/big.jpx"))).flatMap(runImport(env, _))
        stored    <- storedAssets
      } yield assertTrue(
        List(outer, inner).forall { case (task, isUploaded) =>
          !isUploaded && task.errorMessage.exists(_.contains("Total extracted size exceeds"))
        },
        stored.isEmpty,
      )
    },
    test("placing assets needs space for the largest one on the same device, and for all of them on another") {
      val largest = 5
      val assets  = Map("large.jpx" -> new Array[Byte](largest), "small.jpx" -> new Array[Byte](3))

      def completes(isOneDevice: Boolean, spareBytes: Int) =
        for {
          env    <- makeAssetsEnv
          base   <- assetsBase
          _      <- env.isOneDevice.set(isOneDevice)
          _      <- env.usableBytes.set(Map(base -> (DiskSpace.ReserveInBytes + spareBytes)))
          result <- bagWith(Some(includedField), assets).flatMap(runImport(env, _))
          _      <- assetsBase.flatMap(base => Files.deleteRecursive(base / "9999")).when(result._1.isCompleted)
        } yield result._1.isCompleted
      for {
        sameDevice    <- ZIO.foreach(List(largest, largest - 1))(completes(isOneDevice = true, _))
        anotherDevice <- ZIO.foreach(List(largest + 3, largest + 2))(completes(isOneDevice = false, _))
      } yield assertTrue(sameDevice == List(true, false), anotherDevice == List(true, false))
    },
    test("assets that cannot be stored fail the import before the RDF data is uploaded") {
      for {
        env               <- makeAssetsEnv
        base              <- assetsBase
        _                 <- Files.deleteRecursive(base) *> Files.createFile(base)
        result            <- bagWith(Some(includedField), twoAssets).flatMap(runImport(env, _))
        (task, isUploaded) = result
      } yield assertTrue(task.isFailed, !isUploaded)
    },
    test("after a failed upload the assets and the marker stay, and the next import replaces them") {
      for {
        env          <- makeAssetsEnv
        _            <- env.beforeUpload.set(ZIO.fail(new RuntimeException("the store is down")))
        first        <- bagWith(Some(includedField), twoAssets).flatMap(runImport(env, _))
        afterFailure <- storedAssets
        _            <- env.beforeUpload.set(ZIO.unit)
        second       <- bagWith(Some(includedField), Map("b.jpx" -> "b".getBytes)).flatMap(runImport(env, _))
        afterSuccess <- storedAssets
      } yield assertTrue(
        first._1.errorMessage.contains("the store is down"),
        afterFailure == twoAssetsStored + (marker -> testProjectIri.value),
        second._1.isCompleted,
        afterSuccess == Map("9999/b.jpx" -> "b"),
      )
    },
    test("assets without a marker, or with the marker of another project, fail the import and stay as they are") {
      for {
        env      <- makeAssetsEnv
        _        <- store("9999/aa/theirs.jpx", "theirs")
        unmarked <- bagWith(Some(includedField), twoAssets).flatMap(runImport(env, _))
        _        <- store(marker, "http://rdfh.ch/projects/0001")
        marked   <- bagWith(Some(includedField), twoAssets).flatMap(runImport(env, _))
        stored   <- storedAssets
      } yield assertTrue(
        List(unmarked, marked).forall { case (task, isUploaded) =>
          !isUploaded && task.isFailed && task.errorMessage.exists(_.contains("already assets for the shortcode 9999"))
        },
        stored == Map("9999/aa/theirs.jpx" -> "theirs", marker -> "http://rdfh.ch/projects/0001"),
      )
    },
    test("a bag that does not fit into the storage location, or whose assets do not fit into the asset folder, fails") {
      for {
        env       <- makeAssetsEnv
        base      <- assetsBase
        importDir <- env.storage.importsDir
        attempts  <- ZIO.foreach(List(importDir, base))(full =>
                      env.usableBytes.set(Map(full -> DiskSpace.ReserveInBytes)) *>
                        bagWith(Some(includedField), twoAssets).flatMap(runImport(env, _)),
                    )
        stored <- storedAssets
      } yield assertTrue(
        attempts.forall { case (task, isUploaded) =>
          !isUploaded && task.errorMessage.exists(_.startsWith("Not enough disk space: the import needs"))
        },
        stored.isEmpty,
      )
    },
    test("a defect and a full disk end the import as failed, and the next one runs") {
      for {
        env      <- makeAssetsEnv
        attempts <-
          ZIO.foreach(List(new IllegalStateException("a bug"), new IOException("No space left on device")))(e =>
            env.beforeUpload.set(ZIO.die(e)) *> bagWith(Some("Assets" -> "none")).flatMap(runImport(env, _)),
          )
        _    <- env.beforeUpload.set(ZIO.unit)
        next <- bagWith(Some("Assets" -> "none")).flatMap(runImport(env, _))
      } yield assertTrue(
        attempts.map(_._1.isFailed) == List(true, true),
        attempts.head._1.errorMessage.contains("a bug"),
        attempts.last._1.errorMessage.exists(_.startsWith("The disk ran full during the import")),
        next._1.isCompleted,
      )
    },
  ).provide(DspIngestClientLiveSpec.ingestLayer(allowEraseProjects = false), Scope.default)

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
    test("rejects an export made without admin data and says how to get a complete one") {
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
        } yield assertTrue(
          result.status == DataTaskStatus.Failed,
          result.includesAdmin.isEmpty,
          result.errorMessage.exists(_.contains("'data/rdf/admin.nq' is missing")),
          result.errorMessage.exists(_.contains("made without admin data")),
          result.errorMessage.exists(_.contains("system administrator")),
          result.errorMessage.exists(_.contains("includeAdmin=true")),
        )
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
    test("rejects a project with the blocked shortcode 0000") {
      ZIO.scoped {
        for {
          env    <- makeTestEnv
          stream <- buildBagItZip(
                      payloadFiles = Map(
                        "rdf/admin.nq" ->
                          adminNq.replace("projectShortcode> \"9999\"", "projectShortcode> \"0000\""),
                        "rdf/data.nq"       -> dataNq,
                        "rdf/ontology-0.nq" -> ontologyNq,
                      ),
                    )
          task   <- env.service.importDataExport(testProjectIri, testUser, stream)
          result <- pollUntilDone(env.service, task.id)
          _      <- cleanupImport(env, task.id)
        } yield assertTrue(
          result.status == DataTaskStatus.Failed,
          result.errorMessage.exists(_.contains("shortcode '0000' is blocked")),
        )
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
    test("fails before the upload when a username was taken while the import was being prepared") {
      ZIO.scoped {
        for {
          env     <- makeTestEnv
          lookups <- Ref.make(0)
          _       <- env.userFindByUsernameRef.set(_ =>
                 lookups.getAndUpdate(_ + 1).map(n => Option.when(n > 0)(TestDataFactory.User.testUser)),
               )
          stream   <- buildBagItZip()
          task     <- env.service.importDataExport(testProjectIri, testUser, stream)
          result   <- pollUntilDone(env.service, task.id)
          uploaded <- env.uploadedBytesRef.get
          _        <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Failed, uploaded.isEmpty)
      }
    },
    test("users, groups and projects cannot be created while the data is uploaded") {
      ZIO.scoped {
        for {
          env       <- makeTestEnv
          uploading <- Promise.make[Nothing, Unit]
          release   <- Promise.make[Nothing, Unit]
          _         <- env.beforeUpload.set(uploading.succeed(()) *> release.await)
          stream    <- buildBagItZip()
          task      <- env.service.importDataExport(testProjectIri, testUser, stream)
          _         <- uploading.await
          created   <- Ref.make(Set.empty[AdminEntityLock])
          creates   <- ZIO.foreach(AdminEntityLock.values.toList)(it => it.run(created.update(_ + it)).fork)
          _         <- ZIO.sleep(300.millis)
          during    <- created.get
          _         <- release.succeed(())
          _         <- ZIO.foreachDiscard(creates)(_.join)
          result    <- pollUntilDone(env.service, task.id)
          _         <- cleanupImport(env, task.id)
        } yield assertTrue(during.isEmpty, result.status == DataTaskStatus.Completed)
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
    test(
      "temp directory is deleted before the task counts as completed, so a DELETE right after it finds no moving files",
    ) {
      ZIO.scoped {
        for {
          tempAtCompletion <- Ref.make(Option.empty[Boolean])
          storage           = new ProjectMigrationStorageService()
          observing         = new DataTaskPersistence {
                        def onChanged(task: CurrentDataTask): UIO[Unit] =
                          storage
                            .importBagItZipPath(task.id)
                            .flatMap(zip => Files.exists(zip.parent.get / "temp"))
                            .flatMap(exists => tempAtCompletion.set(Some(exists)))
                            .when(task.isCompleted)
                            .unit
                        def onDeleted(taskId: DataTaskId): UIO[Unit] = ZIO.unit
                      }
          env       <- makeTestEnvWith(observing)
          stream    <- buildBagItZip()
          task      <- env.service.importDataExport(testProjectIri, testUser, stream)
          result    <- pollUntilDone(env.service, task.id)
          _         <- ImportSlotTestSupport.awaitFree(env.slot)
          zipExists <- env.storage.importBagItZipPath(task.id).flatMap(Files.exists(_))
          temp      <- tempAtCompletion.get
          _         <- cleanupImport(env, task.id)
        } yield assertTrue(result.status == DataTaskStatus.Completed, zipExists, temp.contains(false))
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
    assetsSuite,
    cachedUserSuite,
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
