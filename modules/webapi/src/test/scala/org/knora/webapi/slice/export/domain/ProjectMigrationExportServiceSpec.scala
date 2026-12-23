/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.apache.jena.rdf.model.Model
import org.apache.jena.rdf.model.ModelFactory
import org.apache.jena.riot.Lang as JenaLang
import org.apache.jena.riot.RDFDataMgr
import org.junit.runner.RunWith
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path
import zio.test.*

import java.io.IOException
import java.util.zip.ZipFile
import scala.jdk.CollectionConverters.*

import org.knora.bagit.BagIt
import org.knora.bagit.BagItError
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.core.TestAppConfig
import org.knora.webapi.messages.util.rdf.QuadFormat
import org.knora.webapi.messages.util.rdf.SparqlSelectResult
import org.knora.webapi.messages.util.rdf.SparqlSelectResultBody
import org.knora.webapi.messages.util.rdf.SparqlSelectResultHeader
import org.knora.webapi.messages.util.rdf.VariableResultsRow
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.service.*
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.AssetId
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.store.triplestore.api.TriplestoreService

@RunWith(classOf[DspZTestJUnitRunner])
class ProjectMigrationExportServiceSpec extends ZIOSpecDefault {

  private val testProject = TestDataFactory.someProject
  private val testCreator = TaskCreator.ByUser(TestDataFactory.User.rootUser.userIri)

  private case class TestEnv(
    service: ProjectMigrationExportService,
    storage: ProjectMigrationStorageService,
    exportProjectCalled: Ref[Boolean],
    selectResultRef: Ref[SparqlSelectResult],
    constructRdfRef: Ref[String],
    capturedConstructQueryRef: Ref[Option[String]],
    beforeAssetExport: Ref[Path => Task[Unit]],
    usableBytes: Ref[List[Long]],
  )

  private val configLayer: ULayer[Unit] = TestAppConfig.layer()

  private val assetsSize = 1024L * 1024L

  private val rdf = Chunk.fromArray("<http://s> <http://p> <http://o> <http://g> .\n".getBytes)

  private def stubDspIngestClient(
    exportProjectCalled: Ref[Boolean],
    beforeAssetExport: Ref[Path => Task[Unit]],
  ): DspIngestClient = new DspIngestClient {
    override def getAssetInfo(shortcode: Shortcode, assetId: AssetId): Task[AssetInfoResponse] =
      ZIO.die(new UnsupportedOperationException("not used in export tests"))
    override def listAssets(shortcode: Shortcode): Task[Chunk[IngestAsset]] =
      ZIO.die(new UnsupportedOperationException("not used in export tests"))
    override def assetsSizeInBytes(shortcode: Shortcode): Task[Long]                       = ZIO.succeed(assetsSize)
    override def exportProject(shortcode: Shortcode, outputFile: Path): Task[Option[Path]] =
      // A sizeable, highly-compressible stand-in for the inner assets.zip (1 MB of zeros). This makes the
      // outer-bag compression-policy assertions non-vacuous: were it re-compressed, its size would collapse.
      exportProjectCalled.set(true) *> beforeAssetExport.get.flatMap(_(outputFile)) *> Files.createDirectories(
        outputFile.parent.get,
      ) *>
        Files.writeBytes(outputFile, Chunk.fromArray(new Array[Byte](1024 * 1024))).as(Some(outputFile))
    override def eraseProject(shortcode: Shortcode): Task[Unit] =
      ZIO.die(new UnsupportedOperationException("not used in export tests"))
    override def importProject(shortcode: Shortcode, fileToImport: Path): Task[Path] =
      ZIO.die(new UnsupportedOperationException("not used in export tests"))
  }

  private def stubTriplestoreService(
    selectResultRef: Ref[SparqlSelectResult],
    constructRdfRef: Ref[String],
    capturedConstructQueryRef: Ref[Option[String]],
  ): TriplestoreService = new TriplestoreService {
    import org.knora.webapi.messages.store.triplestoremessages.*
    import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.*
    import org.knora.webapi.store.triplestore.domain.TriplestoreStatus
    import org.knora.webapi.store.triplestore.errors.SparqlPassthroughException
    import org.knora.webapi.store.triplestore.upgrade.GraphsForMigration

    override def rawQuery(request: RawSparqlRequest): IO[SparqlPassthroughException, RawSparqlResponse] =
      ZIO.die(new UnsupportedOperationException("not used in export tests"))
    override def uploadNQuads(stream: zio.stream.ZStream[Any, Throwable, Byte]): Task[Unit] = ZIO.unit
    override def query(sparql: Ask): Task[Boolean]                                          = ZIO.succeed(false)
    override def query(sparql: Construct): Task[SparqlConstructResponse]                    =
      ZIO.die(new UnsupportedOperationException)
    override def queryRdf(sparql: Construct): Task[String] =
      capturedConstructQueryRef.set(Some(sparql.sparql)) *> constructRdfRef.get
    override def query(sparql: Select): Task[SparqlSelectResult] = selectResultRef.get
    override def query(sparql: Update): Task[Unit]               = ZIO.unit
    override def queryToFile(
      sparql: Construct,
      graphIri: InternalIri,
      outputFile: Path,
      outputFormat: QuadFormat,
    ): Task[Unit]                                                                                             = ZIO.unit
    override def downloadGraph(graphIri: InternalIri, outputFile: Path, outputFormat: QuadFormat): Task[Unit] =
      Files.writeBytes(outputFile, rdf)
    override def resetTripleStoreContent(rdfDataObjects: List[RdfDataObject], prependDefaults: Boolean): Task[Unit] =
      ZIO.unit
    override def dropDataGraphByGraph(): Task[Unit]                                                                   = ZIO.unit
    override def insertDataIntoTriplestore(rdfDataObjects: List[RdfDataObject], prependDefaults: Boolean): Task[Unit] =
      ZIO.unit
    override def checkTriplestore(): Task[TriplestoreStatus]                                                = ZIO.succeed(TriplestoreStatus.Available)
    override def probeConnection(): Task[Unit]                                                              = ZIO.unit
    override def downloadRepository(outputFile: java.nio.file.Path, graphs: GraphsForMigration): Task[Unit] = ZIO.unit
    override def uploadRepository(inputFile: java.nio.file.Path): Task[Unit]                                = ZIO.unit
    override def dropGraph(graphName: String): Task[Unit]                                                   = ZIO.unit
    override def compact(): Task[Boolean]                                                                   = ZIO.succeed(false)
  }

  private def stubOntologyRepo: OntologyRepo = new OntologyRepo {
    import org.knora.webapi.messages.v2.responder.ontologymessages.*
    import org.knora.webapi.slice.common.KnoraIris.*
    import org.knora.webapi.slice.ontology.domain.model.RepresentationClass

    override def findById(id: InternalIri): Task[Option[ReadOntologyV2]]                       = ZIO.none
    override def findByProject(projectId: KnoraProject.ProjectIri): Task[List[ReadOntologyV2]] =
      ZIO.succeed(List.empty)
    override def findAll(): Task[Chunk[ReadOntologyV2]]                                       = ZIO.succeed(Chunk.empty)
    override def findClassBy(classIri: InternalIri): Task[Option[ReadClassInfoV2]]            = ZIO.none
    override def findDirectSuperClassesBy(classIri: InternalIri): Task[List[ReadClassInfoV2]] =
      ZIO.succeed(List.empty)
    override def findAllSuperClassesBy(classIri: InternalIri): Task[List[ReadClassInfoV2]] =
      ZIO.succeed(List.empty)
    override def findAllSuperClassesBy(classIris: List[InternalIri]): Task[List[ReadClassInfoV2]] =
      ZIO.succeed(List.empty)
    override def findAllSuperClassesBy(
      classIris: List[InternalIri],
      upToClass: InternalIri,
    ): Task[List[ReadClassInfoV2]]                                                          = ZIO.succeed(List.empty)
    override def findDirectSubclassesBy(classIri: InternalIri): Task[List[ReadClassInfoV2]] =
      ZIO.succeed(List.empty)
    override def findAllSubclassesBy(classIri: InternalIri): Task[List[ReadClassInfoV2]] =
      ZIO.succeed(List.empty)
    override def findRepresentationClass(classIri: ResourceClassIri): Task[RepresentationClass] =
      ZIO.die(new UnsupportedOperationException)
    override def findProperty(propertyIri: PropertyIri): Task[Option[ReadPropertyInfoV2]] = ZIO.none
  }

  private val emptySelectResult =
    SparqlSelectResult(SparqlSelectResultHeader(Seq.empty), SparqlSelectResultBody(Seq.empty))

  private val makeTestEnv: ZIO[Any, Nothing, TestEnv] = for {
    exportProjectCalled       <- Ref.make[Boolean](false)
    selectResultRef           <- Ref.make[SparqlSelectResult](emptySelectResult)
    constructRdfRef           <- Ref.make[String]("")
    capturedConstructQueryRef <- Ref.make[Option[String]](None)
    beforeAssetExport         <- Ref.make[Path => Task[Unit]](_ => ZIO.unit)
    usableBytesRef            <- Ref.make(List(Long.MaxValue))
    diskSpace                  = new DiskSpace {
                  def usableBytes(path: Path): IO[IOException, Long] = usableBytesRef.modify {
                    case head :: Nil  => (head, List(head))
                    case head :: tail => (head, tail)
                    case Nil          => (0L, Nil)
                  }
                }
    dspIngestClient = stubDspIngestClient(exportProjectCalled, beforeAssetExport)
    triplestore     = stubTriplestoreService(selectResultRef, constructRdfRef, capturedConstructQueryRef)
    ontologyRepo    = stubOntologyRepo
    projectRepo    <- Ref.make[KnoraProject.ProjectIri => Task[Option[KnoraProject]]](_ => ZIO.none)
    projectRepoStub = new KnoraProjectRepo {
                        override def findById(id: KnoraProject.ProjectIri): Task[Option[KnoraProject]] =
                          projectRepo.get.flatMap(_(id))
                        override def findByShortcode(
                          shortcode: KnoraProject.Shortcode,
                        ): Task[Option[KnoraProject]]                                                               = ZIO.none
                        override def findByShortname(shortname: KnoraProject.Shortname): Task[Option[KnoraProject]] =
                          ZIO.none
                        override def findAll(): Task[Chunk[KnoraProject]]                = ZIO.succeed(Chunk.empty)
                        override def save(project: KnoraProject): Task[KnoraProject]     = ZIO.succeed(project)
                        override def delete(entity: KnoraProject): Task[Unit]            = ZIO.unit
                        override def deleteById(id: KnoraProject.ProjectIri): Task[Unit] = ZIO.unit
                      }
    projectService = KnoraProjectService(projectRepoStub, null, ontologyRepo)
    storage        = new ProjectMigrationStorageService()
    exports       <- ExportStore.make(Nil, storage, diskSpace, Long.MaxValue)
    service        = new ProjectMigrationExportService(
                dspIngestClient,
                exports,
                projectService,
                storage,
                triplestore,
              )
  } yield TestEnv(
    service,
    storage,
    exportProjectCalled,
    selectResultRef,
    constructRdfRef,
    capturedConstructQueryRef,
    beforeAssetExport,
    usableBytesRef,
  )

  private def pollUntilDone(
    service: ProjectMigrationExportService,
    taskId: DataTaskId,
  ): IO[Option[Nothing], CurrentDataTask] =
    service
      .getExportStatus(taskId)
      .flatMap { task =>
        task.status match {
          case DataTaskStatus.Completed  => ZIO.succeed(task)
          case DataTaskStatus.Failed     => ZIO.succeed(task)
          case DataTaskStatus.InProgress => ZIO.fail(None)
        }
      }
      .retry(Schedule.spaced(100.millis) && Schedule.recurs(100))

  private def exportThenAnother(env: TestEnv): Task[(CurrentDataTask, Set[String], CurrentDataTask)] =
    (for {
      task      <- env.service.createExport(testProject, testCreator).mapError(Some(_))
      result    <- pollUntilDone(env.service, task.id)
      zipFile   <- env.storage.exportBagItZipPath(task.id)
      files     <- Files.list(zipFile.parent.get).map(_.filename.toString).runCollect.asSomeError
      _         <- env.usableBytes.set(List(Long.MaxValue))
      next      <- env.service.createExport(testProject, testCreator, skipAssets = true).mapError(Some(_))
      nextEnded <- pollUntilDone(env.service, next.id)
      _         <- ZIO.foreachDiscard(List(task.id, next.id))(env.service.deleteExport(_).ignore)
    } yield (result, files.toSet, nextEnded)).mapError(e => new RuntimeException(s"Unexpected failure: $e"))

  private def failsWith(prepare: TestEnv => UIO[Unit])(message: String => Boolean): Task[TestResult] =
    for {
      env                  <- makeTestEnv
      _                    <- prepare(env)
      outcome              <- exportThenAnother(env)
      (result, files, next) = outcome
    } yield assertTrue(
      result.isFailed,
      result.errorMessage.exists(message),
      files == Set("task.json"),
      next.isCompleted,
    )

  private def duringAssetExport(effect: Path => Task[Unit])(env: TestEnv): UIO[Unit] =
    env.beforeAssetExport.set(target =>
      Files.createDirectories(target.parent.get) *> Files.writeBytes(target, Chunk(1, 2, 3)) *> effect(target),
    )

  private val gib = 1024L * 1024L * 1024L

  private val failureSuite =
    suite("an export that does not succeed ends as failed, without files, and lets the next one run")(
      test("on a typed failure") {
        failsWith(duringAssetExport(_ => ZIO.fail(new RuntimeException("boom"))))(_ == "boom")
      },
      test("on a defect") {
        failsWith(duringAssetExport(_ => ZIO.die(new IllegalStateException("a bug"))))(_ == "a bug")
      },
      test("on an interruption") {
        failsWith(duringAssetExport(_ => ZIO.interrupt))(_ == "The export was interrupted.")
      },
      test("when the disk runs full while writing, also as a defect") {
        val full = new RuntimeException("wrapped", new IOException("No space left on device"))
        ZIO
          .foreach(List[Task[Unit]](ZIO.fail(full), ZIO.die(full)))(end =>
            failsWith(duringAssetExport(_ => end))(_.startsWith("The disk ran full")),
          )
          .map(TestResult.allSuccesses(_))
      },
      test("when its completion cannot be recorded, and the previous export of its kind stays") {
        for {
          env        <- makeTestEnv
          previous   <- env.service.createExport(testProject, testCreator).orDieWith(e => new RuntimeException(s"$e"))
          _          <- pollUntilDone(env.service, previous.id)
          exportsDir <- env.storage.exportsDir
          started    <- Promise.make[Nothing, DataTaskId]
          blockWrite  = started.await.flatMap(id => Files.createDirectories(exportsDir / id.value / "task.json.tmp"))
          _          <- duringAssetExport(_ => blockWrite)(env)
          task       <- env.service.createExport(testProject, testCreator).orDieWith(e => new RuntimeException(s"$e"))
          _          <- started.succeed(task.id)
          result     <- pollUntilDone(env.service, task.id)
          files      <- Files.list(exportsDir / task.id.value).map(_.filename.toString).runCollect
          kept       <- env.service.getExportStatus(previous.id).option
          keptZip    <- env.storage.exportBagItZipPath(previous.id).flatMap(Files.exists(_))
          _          <- ZIO.foreachDiscard(List(task.id, previous.id))(env.service.deleteExport(_).ignore)
        } yield assertTrue(
          result.isFailed,
          result.errorMessage.isDefined,
          files == Chunk("task.json"),
          kept.exists(_.isCompleted),
          keptZip,
        )
      },
      test("when the assets do not fit, before anything is collected") {
        for {
          called <- Ref.make(false)
          result <- failsWith(env =>
                      env.usableBytes.set(List(gib + assetsSize - 1)) *> duringAssetExport(_ => called.set(true))(env),
                    )(m => m.contains("1.0 MiB") && m.contains("1.0 GiB are free"))
          reached <- called.get
        } yield result && assertTrue(!reached)
      },
      test("when the assets fit but not with the RDF, before the assets are exported") {
        for {
          called <- Ref.make(false)
          result <- failsWith(env =>
                      env.usableBytes.set(List(gib + assetsSize, gib + assetsSize + rdf.size - 1)) *>
                        duringAssetExport(_ => called.set(true))(env),
                    )(_.startsWith("Not enough disk space"))
          reached <- called.get
        } yield result && assertTrue(!reached)
      },
    )

  private val sizeSuite = suite("size and disk space")(
    test("an export that just fits runs, and records its size and whether it holds assets") {
      for {
        env    <- makeTestEnv
        _      <- env.usableBytes.set(List(gib + assetsSize, gib + assetsSize + rdf.size))
        task   <- env.service.createExport(testProject, testCreator)
        result <- pollUntilDone(env.service, task.id)
        size   <- env.storage.exportBagItZipPath(task.id).flatMap(Files.size)
        _      <- env.service.deleteExport(task.id).ignore
      } yield assertTrue(
        result.isCompleted,
        result.sizeInBytes.contains(size),
        task.includesAssets.contains(true),
        result.includesAssets.contains(true),
      )
    },
    test("when it does not fit, the oldest export makes room, before anything is collected and before packing") {
      val fitsAssets                            = gib + assetsSize
      def makesRoom(usable: Long => List[Long]) =
        for {
          env   <- makeTestEnv
          old   <- env.service.createExport(testProject, testCreator, skipAssets = true)
          _     <- pollUntilDone(env.service, old.id)
          bytes <- env.storage.exportBagItZipPath(old.id).flatMap(Files.size)
          _     <- env.usableBytes.set(usable(bytes) :+ Long.MaxValue)
          task  <- env.service.createExport(testProject, testCreator)
          ended <- pollUntilDone(env.service, task.id)
          gone  <- env.service.getExportStatus(old.id).isFailure
          _     <- env.service.deleteExport(task.id).ignore
        } yield assertTrue(ended.isCompleted, gone)
      for {
        first  <- makesRoom(bytes => List(fitsAssets - bytes))
        second <- makesRoom(bytes => List(fitsAssets, fitsAssets, fitsAssets + rdf.size - bytes))
      } yield first && second
    },
    test("with skipAssets=true the assets need no space") {
      for {
        env    <- makeTestEnv
        _      <- env.usableBytes.set(List(gib, gib + rdf.size))
        task   <- env.service.createExport(testProject, testCreator, skipAssets = true)
        result <- pollUntilDone(env.service, task.id)
        _      <- env.service.deleteExport(task.id).ignore
      } yield assertTrue(result.isCompleted, result.includesAssets.contains(false))
    },
    test("the usable space of a real folder is read") {
      ZIO
        .serviceWithZIO[DiskSpace](_.usableBytes(Path(java.lang.System.getProperty("java.io.tmpdir"))))
        .provide(DiskSpace.layer)
        .map(usable => assertTrue(usable > 0L))
    },
  )

  /** Reads a file from inside a BagIt zip and returns its contents as a UTF-8 string. */
  private def readBagFile(zipFile: Path, relPath: String): ZIO[Any, IOException | BagItError, String] =
    ZIO.scoped {
      for {
        tempDir     <- Files.createTempDirectoryScoped(Some("verify-bag"), Seq.empty)
        pair        <- BagIt.readAndValidateZip(zipFile, Some(tempDir))
        (_, bagRoot) = pair
        bytes       <- Files.readAllBytes(bagRoot / relPath)
      } yield new String(bytes.toArray)
    }

  private def readPayload(zipFile: Path): ZIO[Any, IOException | BagItError, Map[String, String]] =
    ZIO.scoped {
      for {
        tempDir       <- Files.createTempDirectoryScoped(Some("verify-bag"), Seq.empty)
        pair          <- BagIt.readAndValidateZip(zipFile, Some(tempDir))
        (bag, bagRoot) = pair
        contents      <- ZIO.foreach(bag.payloadFiles)(p =>
                      Files.readAllBytes(bagRoot / "data" / p.value).map(b => p.value -> new String(b.toArray, "UTF-8")),
                    )
      } yield contents.toMap
    }

  private val secretEmail = "secret.user@example.com"
  private val secretHash  = "$2a$04$aC808JxiMC6W2zAxLuPR7Og1tMvztSlomryfLqEO9HYIMAv00wN4K"

  private val adminDataWithSecrets =
    s"""@prefix knora-admin: <http://www.knora.org/ontology/knora-admin#> .
       |<${testProject.id.value}> a knora-admin:knoraProject ;
       |  knora-admin:projectShortcode "0001" .
       |<http://rdfh.ch/users/user001> a knora-admin:User ;
       |  knora-admin:email "$secretEmail" ;
       |  knora-admin:password "$secretHash" ;
       |  knora-admin:isInProject <${testProject.id.value}> .
       |""".stripMargin

  /** Reads each non-directory entry's (uncompressed size, compressed size) from a ZIP's central directory. */
  private def zipEntrySizes(zipPath: Path): Task[Map[String, (Long, Long)]] =
    ZIO.attemptBlocking {
      val zf = new ZipFile(zipPath.toFile)
      try {
        var sizes   = Map.empty[String, (Long, Long)]
        val entries = zf.entries()
        while (entries.hasMoreElements) {
          val e = entries.nextElement()
          if (!e.isDirectory) sizes = sizes + (e.getName -> (e.getSize, e.getCompressedSize))
        }
        sizes
      } finally zf.close()
    }

  /** Parses N-Quads content into a Jena `Model` (unions all named graphs). */
  private def parseNQuads(content: String): Model = {
    val dataset = org.apache.jena.query.DatasetFactory.create()
    RDFDataMgr.read(
      dataset,
      new java.io.ByteArrayInputStream(content.getBytes(java.nio.charset.StandardCharsets.UTF_8)),
      JenaLang.NQUADS,
    )
    val unioned = ModelFactory.createDefaultModel()
    unioned.add(dataset.getDefaultModel)
    dataset.listNames().asScala.foreach(name => unioned.add(dataset.getNamedModel(name)))
    dataset.close()
    unioned
  }

  override def spec: Spec[Any, Any] = suite("ProjectMigrationExportService")(
    failureSuite,
    sizeSuite,
    test("export with skipAssets=false calls ingest exportProject") {
      for {
        env    <- makeTestEnv
        task   <- env.service.createExport(testProject, testCreator, skipAssets = false)
        result <- pollUntilDone(env.service, task.id)
        called <- env.exportProjectCalled.get
        _      <- env.service.deleteExport(task.id).catchAllCause(_ => ZIO.unit)
      } yield assertTrue(
        result.status == DataTaskStatus.Completed,
        called,
      )
    },
    test("export with skipAssets=true does not call ingest exportProject") {
      for {
        env    <- makeTestEnv
        task   <- env.service.createExport(testProject, testCreator, skipAssets = true)
        result <- pollUntilDone(env.service, task.id)
        called <- env.exportProjectCalled.get
        _      <- env.service.deleteExport(task.id).catchAllCause(_ => ZIO.unit)
      } yield assertTrue(
        result.status == DataTaskStatus.Completed,
        !called,
      )
    },
    test("export with skipAssets=true produces BagIt without assets directory") {
      for {
        env     <- makeTestEnv
        task    <- env.service.createExport(testProject, testCreator, skipAssets = true)
        result  <- pollUntilDone(env.service, task.id)
        zipFile <- env.storage.exportBagItZipPath(task.id)
        // Read the BagIt zip and check its payload
        bagResult <- ZIO.scoped {
                       Files.createTempDirectoryScoped(Some("verify-export"), Seq.empty).flatMap { tempDir =>
                         BagIt.readAndValidateZip(zipFile, Some(tempDir)).map { case (_, bagRoot) =>
                           val assetsDir = (bagRoot / "data" / "assets").toFile.exists()
                           val rdfDir    = (bagRoot / "data" / "rdf").toFile.exists()
                           (assetsDir, rdfDir)
                         }
                       }
                     }
        _ <- env.service.deleteExport(task.id).catchAllCause(_ => ZIO.unit)
      } yield assertTrue(
        result.status == DataTaskStatus.Completed,
        !bagResult._1, // no assets directory
        bagResult._2,  // rdf directory exists
      )
    },
    test("export with skipAssets=false produces BagIt with assets directory") {
      for {
        env       <- makeTestEnv
        task      <- env.service.createExport(testProject, testCreator, skipAssets = false)
        result    <- pollUntilDone(env.service, task.id)
        zipFile   <- env.storage.exportBagItZipPath(task.id)
        bagResult <- ZIO.scoped {
                       Files.createTempDirectoryScoped(Some("verify-export"), Seq.empty).flatMap { tempDir =>
                         BagIt.readAndValidateZip(zipFile, Some(tempDir)).map { case (_, bagRoot) =>
                           val assetsZip = (bagRoot / "data" / "assets" / "assets.zip").toFile.exists()
                           val rdfDir    = (bagRoot / "data" / "rdf").toFile.exists()
                           (assetsZip, rdfDir)
                         }
                       }
                     }
        _ <- env.service.deleteExport(task.id).catchAllCause(_ => ZIO.unit)
      } yield assertTrue(
        result.status == DataTaskStatus.Completed,
        bagResult._1, // assets/assets.zip exists
        bagResult._2, // rdf directory exists
      )
    },
    test("an export holds no admin and permission files by default, in a valid bag, and queries no admin data") {
      for {
        env     <- makeTestEnv
        _       <- env.constructRdfRef.set(adminDataWithSecrets)
        task    <- env.service.createExport(testProject, testCreator, skipAssets = true)
        result  <- pollUntilDone(env.service, task.id)
        zipFile <- env.storage.exportBagItZipPath(task.id)
        payload <- readPayload(zipFile)
        query   <- env.capturedConstructQueryRef.get
        _       <- env.service.deleteExport(task.id).catchAllCause(_ => ZIO.unit)
      } yield assertTrue(
        result.status == DataTaskStatus.Completed,
        task.includesAdmin.contains(false),
        result.includesAdmin.contains(false),
        payload.keySet == Set("rdf/data.nq"),
        payload.values.forall(content => !content.contains(secretEmail) && !content.contains(secretHash)),
        query.isEmpty,
      )
    },
    test("an export with includeAdmin=true also holds the admin and permission data, in a valid bag") {
      for {
        env     <- makeTestEnv
        _       <- env.constructRdfRef.set(adminDataWithSecrets)
        task    <- env.service.createExport(testProject, testCreator, skipAssets = true, includeAdmin = true)
        result  <- pollUntilDone(env.service, task.id)
        zipFile <- env.storage.exportBagItZipPath(task.id)
        payload <- readPayload(zipFile)
        _       <- env.service.deleteExport(task.id).catchAllCause(_ => ZIO.unit)
      } yield assertTrue(
        result.status == DataTaskStatus.Completed,
        task.includesAdmin.contains(true),
        result.includesAdmin.contains(true),
        payload.keySet == Set("rdf/admin.nq", "rdf/data.nq", "rdf/permission.nq"),
        payload("rdf/admin.nq").contains(secretEmail),
        payload("rdf/admin.nq").contains(secretHash),
      )
    },
    test("export with skipAssets=false stores assets.zip and compresses rdf in the outer bag") {
      val ka         = "http://www.knora.org/ontology/knora-admin#"
      val projectIri = testProject.id.value
      // A sizeable, highly-compressible admin graph so the rdf compression assertion is non-vacuous.
      val users = (1 to 1500)
        .map(i => s"""<http://rdfh.ch/users/user$i> a knora-admin:User ;
                     |  knora-admin:username "user$i" ;
                     |  knora-admin:email "user$i@example.com" ;
                     |  knora-admin:isInProject <$projectIri> .""".stripMargin)
        .mkString("\n")
      val constructResult =
        s"""@prefix knora-admin: <$ka> .
           |<$projectIri> a knora-admin:knoraProject ;
           |  knora-admin:projectShortcode "0001" .
           |$users
           |""".stripMargin
      for {
        env                     <- makeTestEnv
        _                       <- env.constructRdfRef.set(constructResult)
        task                    <- env.service.createExport(testProject, testCreator, skipAssets = false, includeAdmin = true)
        result                  <- pollUntilDone(env.service, task.id)
        zipFile                 <- env.storage.exportBagItZipPath(task.id)
        sizes                   <- zipEntrySizes(zipFile)
        _                       <- env.service.deleteExport(task.id).catchAllCause(_ => ZIO.unit)
        (assetsSize, assetsComp) = sizes("data/assets/assets.zip")
        (rdfSize, rdfComp)       = sizes("data/rdf/admin.nq")
      } yield assertTrue(
        result.status == DataTaskStatus.Completed,
        // assets/assets.zip is stored (DEFLATE level 0): compressed size ~= uncompressed size
        assetsComp >= assetsSize,
        assetsComp < assetsSize * 101 / 100,
        // rdf/admin.nq stays compressed: N-Quads shrink well under DEFLATE
        rdfComp * 2 < rdfSize,
      )
    },
    suite("collectAdminGraphData with referenced users")(
      test("export with referenced users includes VALUES in CONSTRUCT query") {
        val referencedUserIri = "http://rdfh.ch/users/referenced001"
        val selectResult      = SparqlSelectResult(
          SparqlSelectResultHeader(Seq("user")),
          SparqlSelectResultBody(Seq(VariableResultsRow(Map("user" -> referencedUserIri)))),
        )
        // Minimal Turtle that the CONSTRUCT query returns — project + user + group
        val ka              = "http://www.knora.org/ontology/knora-admin#"
        val constructResult =
          s"""@prefix knora-admin: <$ka> .
             |<http://rdfh.ch/projects/0001> a knora-admin:knoraProject ;
             |  knora-admin:projectShortcode "0001" .
             |<$referencedUserIri> a knora-admin:User ;
             |  knora-admin:username "refUser" ;
             |  knora-admin:email "ref@example.com" ;
             |  knora-admin:isInProject <http://rdfh.ch/projects/0001> .
             |""".stripMargin
        for {
          env    <- makeTestEnv
          _      <- env.selectResultRef.set(selectResult)
          _      <- env.constructRdfRef.set(constructResult)
          task   <- env.service.createExport(testProject, testCreator, skipAssets = true, includeAdmin = true)
          result <- pollUntilDone(env.service, task.id)
          query  <- env.capturedConstructQueryRef.get
          _      <- env.service.deleteExport(task.id).catchAllCause(_ => ZIO.unit)
        } yield assertTrue(
          result.status == DataTaskStatus.Completed,
          query.isDefined,
          query.get.contains("VALUES"),
          query.get.contains(referencedUserIri),
          query.get.contains("knora-admin:knoraProject"),
        )
      },
      test("export without referenced users does not use VALUES") {
        for {
          env    <- makeTestEnv
          _      <- env.constructRdfRef.set("") // empty Turtle
          task   <- env.service.createExport(testProject, testCreator, skipAssets = true, includeAdmin = true)
          result <- pollUntilDone(env.service, task.id)
          query  <- env.capturedConstructQueryRef.get
          _      <- env.service.deleteExport(task.id).catchAllCause(_ => ZIO.unit)
        } yield assertTrue(
          result.status == DataTaskStatus.Completed,
          // When no referenced users, the base query is used (no VALUES)
          query.exists(!_.contains("VALUES")),
        )
      },
      test("export scopes cross-project memberships in admin.nq output") {
        val ka         = "http://www.knora.org/ontology/knora-admin#"
        val projectIri = testProject.id.value
        // User with memberships to both this project and another project
        val constructResult =
          s"""@prefix knora-admin: <$ka> .
             |<$projectIri> a knora-admin:knoraProject ;
             |  knora-admin:projectShortcode "0001" .
             |<http://rdfh.ch/users/user001> a knora-admin:User ;
             |  knora-admin:username "user1" ;
             |  knora-admin:email "user1@example.com" ;
             |  knora-admin:isInProject <$projectIri> ;
             |  knora-admin:isInProject <http://rdfh.ch/projects/OTHER> .
             |<http://rdfh.ch/groups/0001/grp1> a knora-admin:UserGroup ;
             |  knora-admin:belongsToProject <$projectIri> .
             |""".stripMargin
        for {
          env            <- makeTestEnv
          _              <- env.constructRdfRef.set(constructResult)
          task           <- env.service.createExport(testProject, testCreator, skipAssets = true, includeAdmin = true)
          result         <- pollUntilDone(env.service, task.id)
          zipFile        <- env.storage.exportBagItZipPath(task.id)
          adminNqContent <- readBagFile(zipFile, "data/rdf/admin.nq")
          _              <- env.service.deleteExport(task.id).catchAllCause(_ => ZIO.unit)
        } yield assertTrue(
          result.status == DataTaskStatus.Completed,
          adminNqContent.contains(projectIri),       // project membership retained
          !adminNqContent.contains("projects/OTHER"), // cross-project membership stripped
        )
      },
      test("export keeps system admin project members but strips isInSystemAdminGroup flag") {
        val ka              = "http://www.knora.org/ontology/knora-admin#"
        val projectIri      = testProject.id.value
        val constructResult =
          s"""@prefix knora-admin: <$ka> .
             |@prefix xsd: <http://www.w3.org/2001/XMLSchema#> .
             |<$projectIri> a knora-admin:knoraProject ;
             |  knora-admin:projectShortcode "0001" .
             |<http://rdfh.ch/users/sysadmin001> a knora-admin:User ;
             |  knora-admin:username "sysadminUser" ;
             |  knora-admin:email "sysadmin@example.com" ;
             |  knora-admin:isInProject <$projectIri> ;
             |  knora-admin:isInSystemAdminGroup "true"^^xsd:boolean .
             |""".stripMargin
        for {
          env            <- makeTestEnv
          _              <- env.constructRdfRef.set(constructResult)
          task           <- env.service.createExport(testProject, testCreator, skipAssets = true, includeAdmin = true)
          result         <- pollUntilDone(env.service, task.id)
          zipFile        <- env.storage.exportBagItZipPath(task.id)
          adminNqContent <- readBagFile(zipFile, "data/rdf/admin.nq")
          adminModel      = parseNQuads(adminNqContent)
          sysAdminUser    = adminModel.getResource("http://rdfh.ch/users/sysadmin001")
          sysAdminProp    =
            org.apache.jena.rdf.model.ResourceFactory.createProperty(
              "http://www.knora.org/ontology/knora-admin#isInSystemAdminGroup",
            )
          sysAdminStmts = sysAdminUser.listProperties(sysAdminProp).asScala.toList
          _            <- env.service.deleteExport(task.id).catchAllCause(_ => ZIO.unit)
        } yield assertTrue(
          result.status == DataTaskStatus.Completed,
          // system admin user is retained in the export
          sysAdminUser.listProperties().hasNext,
          // exactly one isInSystemAdminGroup triple remains, and it is literal false
          sysAdminStmts.size == 1,
          sysAdminStmts.forall(s => s.getObject.isLiteral && !s.getLiteral.getBoolean),
        )
      },
    ),
  ).provide(configLayer) @@ TestAspect.withLiveClock @@ TestAspect.withLiveRandom @@ TestAspect.timeout(30.seconds)
}
