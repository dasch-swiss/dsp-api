/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.apache.jena.query.DatasetFactory
import org.apache.jena.riot.Lang as JenaLang
import org.apache.jena.riot.RDFDataMgr
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path
import zio.stream.ZStream

import org.knora.bagit.BagIt
import org.knora.bagit.domain.BagInfo
import org.knora.bagit.domain.Compression
import org.knora.bagit.domain.PayloadEntry
import org.knora.webapi.KnoraBaseVersion
import org.knora.webapi.config.AppConfig
import org.knora.webapi.http.version.BuildInfo
import org.knora.webapi.messages.util.rdf.NQuads
import org.knora.webapi.slice.admin.AdminConstants.adminDataNamedGraph
import org.knora.webapi.slice.admin.AdminConstants.permissionsDataNamedGraph
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.admin.domain.service.DspIngestClient
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.store.triplestore.api.TriplestoreService

final case class ExportExistsError(t: CurrentDataTask)

// This error is used to indicate that an export is still in progress
final case class ExportInProgressError(t: CurrentDataTask)

// This error is used to indicate that an export has failed
final case class ExportFailedError(t: CurrentDataTask)

final class ProjectMigrationExportService(
  dspIngestClient: DspIngestClient,
  exports: ExportStore,
  projectService: KnoraProjectService,
  storage: ProjectMigrationStorageService,
  triplestore: TriplestoreService,
) { self =>

  def createExport(
    project: KnoraProject,
    createdBy: TaskCreator,
    skipAssets: Boolean = false,
    includeAdmin: Boolean = false,
  ): IO[ExportExistsError, CurrentDataTask] =
    ZIO.uninterruptibleMask { restore =>
      exports
        .start(project.id, createdBy, includesAssets = !skipAssets, includesAdmin = includeAdmin)
        .tap(task => ZIO.logInfo(s"$task: Created export task for project '${project.id}' by '${createdBy.value}'"))
        .tap(task =>
          restore(doExport(project, task.id, skipAssets, includeAdmin)).exit.flatMap(end(task, _)).forkDaemon,
        )
    }

  private def end(task: CurrentDataTask, exit: Exit[Throwable, Long]): UIO[Unit] =
    exit
      .flatMap(exports.complete(task.id, _))
      .foldCauseZIO(
        cause =>
          ZIO.logErrorCause(s"${task.id}: Export failed for project ${task.projectIri}", cause) *>
            exports.fail(task.id, failureMessage(cause)),
        _ => ZIO.logInfo(s"${task.id}: Export completed for project ${task.projectIri}"),
      )

  private def failureMessage(cause: Cause[Throwable]): String =
    (cause.failures ++ cause.defects).headOption match {
      case Some(e) if DiskSpace.isDiskFull(e) => DiskSpace.DiskFullMessage
      case Some(e)                            => Option(e.getMessage).getOrElse(e.getClass.getSimpleName)
      case None                               => "The export was interrupted."
    }

  private def doExport(
    project: KnoraProject,
    taskId: DataTaskId,
    skipAssets: Boolean,
    includeAdmin: Boolean,
  ): Task[Long] =
    ZIO.scoped {
      for {
        tempExport            <- storage.tempExportScoped(taskId)
        (tempPath, exportPath) = tempExport
        _                     <- ZIO.logInfo(s"$taskId: Exporting data for project '${project.id}' to '$exportPath'")
        assetsSize            <- if (skipAssets) ZIO.succeed(0L) else dspIngestClient.assetsSizeInBytes(project.shortcode)
        _                     <- exports.makeRoom(assetsSize)
        rdfPath                = tempPath / "rdf"
        _                     <- Files.createDirectories(rdfPath)
        collectAdmin           = collectAdminGraphData(taskId, project, rdfPath) <&>
                         collectPermissionsGraphData(taskId, project, rdfPath)
        _ <- collectOntologyGraphs(taskId, project, rdfPath) <&>
               collectProjectDataGraph(taskId, project, rdfPath) <&>
               collectAdmin.when(includeAdmin)
        rdfSize     <- Files.list(rdfPath).mapZIO(Files.size).runSum
        _           <- exports.makeRoom(assetsSize + rdfSize)
        assetResult <- exportAssets(taskId, project.shortcode, tempPath / "assets" / "assets.zip", skipAssets)
        zipFile     <- createBagItZip(taskId, rdfPath, assetResult, project.id)
        size        <- Files.size(zipFile)
      } yield size
    }

  private def exportAssets(
    taskId: DataTaskId,
    shortcode: KnoraProject.Shortcode,
    targetPath: Path,
    skipAssets: Boolean,
  ): Task[Option[Path]] =
    if (skipAssets) ZIO.none
    else
      for {
        _      <- ZIO.logInfo(s"$taskId: Exporting assets for project '$shortcode' from ingest")
        _      <- Files.createDirectories(targetPath.parent.get)
        result <- dspIngestClient.exportProject(shortcode, targetPath)
        _      <- result match {
               case Some(_) => ZIO.logInfo(s"$taskId: Assets exported to '$targetPath'")
               case None    =>
                 ZIO.logWarning(
                   s"$taskId: No assets found for project '$shortcode' on ingest, continuing without assets",
                 )
             }
      } yield result

  private def collectOntologyGraphs(taskId: DataTaskId, project: KnoraProject, rdfPath: Path) = for {
    graphs <- projectService.getOntologyGraphsForProject(project)
    _      <- ZIO.logInfo(s"$taskId: Collecting ontologies '${graphs.map(_.value).mkString(",")}'")
    _      <- ZIO.foreachParDiscard(graphs.zipWithIndex)((g, i) => downloadGraph(g, rdfPath / s"ontology-${i + 1}.nq"))
  } yield ()

  private def downloadGraph(graph: InternalIri, file: Path) =
    Files.createFile(file) *> triplestore.downloadGraph(graph, file, NQuads)

  private def collectProjectDataGraph(taskId: DataTaskId, project: KnoraProject, rdfPath: Path) =
    val dataGraph = projectService.getDataGraphForProject(project)
    for {
      _ <- ZIO.logInfo(s"$taskId: Collecting project data from graph '${dataGraph.value}'")
      _ <- downloadGraph(dataGraph, rdfPath / "data.nq")
    } yield ()

  private def collectAdminGraphData(taskId: DataTaskId, project: KnoraProject, rdfPath: Path) =
    for {
      _        <- ZIO.logInfo(s"$taskId: Collecting project admin data from graph '${adminDataNamedGraph.value}'")
      adminFile = rdfPath / "admin.nq"

      // Step 1: Find all user IRIs referenced by attachedToUser in the project's data graph
      dataGraph         = projectService.getDataGraphForProject(project)
      referencedResult <- triplestore.query(ReferencedUserIrisQuery.build(dataGraph))
      referencedIris    = referencedResult.getCol("user").flatMap(UserIri.from(_).toOption).toSet
      _                <- ZIO.when(referencedIris.nonEmpty)(
             ZIO.logInfo(s"$taskId: Found ${referencedIris.size} users referenced by attachedToUser in data graph"),
           )

      // Step 2: Build and execute the CONSTRUCT query (with referenced users if any)
      query   = AdminDataQuery.buildWithReferencedUsers(project.id, referencedIris)
      rdfStr <- triplestore.queryRdf(query)

      // Step 3: Parse result into Jena model, scope memberships, write as NQuads
      parsed <- ZIO.attempt {
                  val m = org.apache.jena.rdf.model.ModelFactory.createDefaultModel()
                  RDFDataMgr.read(
                    m,
                    java.io.ByteArrayInputStream(rdfStr.getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                    JenaLang.TURTLE,
                  )
                  AdminModelScoping.removeNonProjectMemberships(m, project.id.value)
                  val demoted = AdminModelScoping.clearSystemAdminFlag(m)
                  (m, demoted)
                }
      (model, demotedSysAdmins) = parsed

      // Audit-log any users whose source-instance system-admin membership was rewritten to false.
      _ <-
        ZIO.when(demotedSysAdmins.nonEmpty)(
          ZIO.logWarning(
            s"$taskId: Export rewrote isInSystemAdminGroup from true to false for ${demotedSysAdmins.size} user(s): " +
              demotedSysAdmins.mkString(", "),
          ),
        )

      // Warn if root user is in the export
      _ <- ZIO.foreachDiscard(AdminModelScoping.findRootUserIri(model))(iri =>
             ZIO.logWarning(
               s"$taskId: Export includes root user '$iri'. " +
                 "Resources referencing root require pre-migration cleanup before import.",
             ),
           )

      _ <- ZIO.attempt {
             val dataset = DatasetFactory.create()
             try {
               dataset.addNamedModel(adminDataNamedGraph.value, model)
               val out = java.io.FileOutputStream(adminFile.toFile)
               try RDFDataMgr.write(out, dataset, JenaLang.NQUADS)
               finally out.close()
             } finally dataset.close()
           }
    } yield ()

  private def collectPermissionsGraphData(taskId: DataTaskId, project: KnoraProject, rdfPath: Path) =
    for {
      _             <- ZIO.logInfo(s"$taskId: Collecting project permission data from graph '${permissionsDataNamedGraph.value}'")
      permissionFile = rdfPath / "permission.nq"
      query          = PermissionDataQuery.build(project.id)
      _             <- ZIO.logDebug(s"$taskId: Permission data query: \n\n${query.sparql}")
      _             <- Files.createFile(permissionFile) *>
             triplestore.queryToFile(query, permissionsDataNamedGraph, permissionFile, NQuads)
    } yield ()

  private def createBagItZip(
    taskId: DataTaskId,
    rdfPath: Path,
    assetZipPath: Option[Path],
    projectIri: ProjectIri,
  ) =
    for {
      zipFile      <- storage.exportBagItZipPath(taskId)
      externalHost <- AppConfig.knoraApi(_.externalHost)
      _            <- ZIO.logInfo(s"$taskId: Writing export $zipFile")
      // The inner assets.zip is already compressed, so store it (kills the double-deflate); rdf/ N-Quads
      // are verbose and compress well, so keep them on Deflate.
      assetEntries = assetZipPath.map(p => PayloadEntry.File("assets/assets.zip", p, Compression.Store)).toList
      _           <- BagIt.create(
             PayloadEntry.Directory("rdf", rdfPath, Compression.Deflate) :: assetEntries,
             zipFile,
             bagInfo = Some(
               BagInfo(
                 baggingDate = Some(java.time.LocalDate.now()),
                 sourceOrganization = Some("DaSCH Service Platform"),
                 externalIdentifier = Some(projectIri.value),
                 additionalFields = List(
                   ("KnoraBase-Version", s"$KnoraBaseVersion"),
                   ("Dsp-Api-Version", BuildInfo.version),
                   ("Source-Server", externalHost),
                 ),
               ),
             ),
           )
    } yield zipFile

  /**
   * Delete the export task with the given id if it exists and is not in progress.
   * An export can only be deleted if it is in a completed or failed state. If the export is in progress, an error is returned.
   * Checks no ownership: a caller acting for an export service must go through `V3ProjectsRestService.findExport`.
   *
   * @param exportId the id of the export task to delete
   * @return An IO that fails with None if the export task is not found.
   *         An IO that fails with ExportInProgressError if the export task is found but is still in progress.
   *         An IO that succeeds with Unit if the export task was successfully deleted.
   */
  def deleteExport(exportId: DataTaskId): IO[Option[ExportInProgressError], Unit] =
    exports.delete(exportId) *> ZIO.logInfo(s"$exportId: Deleted the export")

  /** Checks no ownership: a caller acting for an export service must go through `V3ProjectsRestService.findExport`. */
  def getExportStatus(exportId: DataTaskId): IO[Option[Nothing], CurrentDataTask] = exports.find(exportId)

  def listExports: UIO[List[CurrentDataTask]] = exports.listNewestFirst

  /**
   * Download the export file for the given export task id if it exists and is completed.
   * An export can only be downloaded if it is in a completed state.
   * Checks no ownership: a caller acting for an export service must go through `V3ProjectsRestService.findExport`.
   * @param exportId the id of the export task to download
   * @return An IO that fails with None if the export task is not found.
   *         An IO that fails with ExportInProgressError if the export task is found but is still in progress.
   *         An IO that fails with ExportFailedError if the export task is found but has failed.
   *         An IO that succeeds with a tuple of the file name and a stream of bytes representing the export.
   */
  def downloadExport(
    exportId: DataTaskId,
  ): IO[Option[ExportInProgressError | ExportFailedError], (String, ZStream[Any, Throwable, Byte])] =
    exports.download(exportId).map((s"migration-export-$exportId.zip", _))
}

object ProjectMigrationExportService {
  val layer: URLayer[
    DspIngestClient & KnoraProjectService & ProjectMigrationStorageService & TriplestoreService,
    ProjectMigrationExportService,
  ] = DiskSpace.layer >>> ExportStore.layer >>> ZLayer.derive[ProjectMigrationExportService]
}
