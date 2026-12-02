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

import java.nio.charset.StandardCharsets

import org.knora.bagit.BagIt
import org.knora.bagit.domain.Compression
import org.knora.bagit.domain.PayloadEntry
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.e2ez.ProjectExportTestSupport.*
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.`export`.domain.DataTaskId
import org.knora.webapi.slice.`export`.domain.DataTaskStatus
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.resources.repo.PermissionSetConsistency
import org.knora.webapi.slice.resources.repo.PermissionSetTriples
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.testservices.TestAdminApiClient
import org.knora.webapi.testservices.TestApiClient

/**
 * Exports the incunabula project, erases it together with every permission set and imports the bag again: the links
 * and sets are derived from the literals, whatever the bag says about them.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class ProjectMigrationImportPermissionSetsE2ESpec extends E2EZSpec {

  override def rdfDataObjects: List[RdfDataObject] = incunabulaRdfOntologyAndData

  private val projectIri = incunabulaProjectIri.value
  private val shortcode  = Shortcode.unsafeFrom("0803")
  private val dataGraph  = "http://www.knora.org/data/0803/incunabula"
  private val setsGraph  = PermissionSetTriples.graph.value
  private val kb         = "http://www.knora.org/ontology/knora-base#"
  private val unknown    = "http://www.knora.org/ontology/knora-admin#UnknownUser"
  private val region     = "http://rdfh.ch/0803/29c5b0b65732"
  private val forgedSet  = "http://rdfh.ch/permissionsets/v1/forged"

  private val ts = ZIO.serviceWithZIO[TriplestoreService]

  private def rows(query: String, vars: String*) =
    ts(_.query(Select(query))).map(_.map(r => vars.map(v => r.rowMap.getOrElse(v, ""))).toSet)

  private val links =
    rows(s"SELECT ?s ?set WHERE { GRAPH <$dataGraph> { ?s <${kb}hasPermissionSet> ?set } }", "s", "set")

  /** The triples of the sets that the project's objects are linked to. */
  private val linkedSets = rows(
    s"""SELECT DISTINCT ?set ?p ?o WHERE {
       |  GRAPH <$dataGraph> { ?s <${kb}hasPermissionSet> ?set }
       |  GRAPH <$setsGraph> { ?set ?p ?o }
       |}""".stripMargin,
    "set",
    "p",
    "o",
  )

  private def exists(sparql: String) = ts(_.query(Ask(sparql)))

  // Four nodes of the incunabula fixture fail the import's SHACL check for reasons that have nothing to do with sets.
  private val dropShaclOffenders = ts(
    _.query(
      Update(
        s"""DELETE { GRAPH <$dataGraph> { ?v <${kb}valueHasMaxStandoffStartIndex> ?i } }
           |WHERE {
           |  GRAPH <$dataGraph> { ?v <${kb}valueHasMaxStandoffStartIndex> ?i }
           |  FILTER(?v IN (<http://rdfh.ch/0803/047db418ae06/values/7331b94196a104>,
           |                <http://rdfh.ch/0803/c9824353ae06/values/4202596097a104>,
           |                <http://rdfh.ch/0803/c5cf5a2bc6be/values/36f91bc0e04b03>))
           |} ;
           |DELETE { GRAPH <$dataGraph> { ?n ?p ?o } }
           |WHERE {
           |  GRAPH <$dataGraph> {
           |    ?n ?p ?o
           |    FILTER(?n = <$region> || STRSTARTS(STR(?n), "$region/values/")
           |      || EXISTS { ?n <http://www.w3.org/1999/02/22-rdf-syntax-ns#subject> <$region> })
           |  }
           |} ;
           |DELETE WHERE { GRAPH <$dataGraph> { ?s <${kb}hasLinkTo> <$region> } }""".stripMargin,
      ),
    ),
  )

  private val exportZip =
    ZIO.scoped(withCompletedExport(projectIri, skipAssets = true)(id => downloadExport(projectIri, id)))

  private val pollSchedule = Schedule.spaced(500.millis) && Schedule.recurs(120)

  private def importZip(zip: Array[Byte]) =
    for {
      started <- TestApiClient
                   .postBinary[DataTaskStatusResponse](
                     uri"/v3/projects/$projectIri/imports",
                     zip,
                     MediaType.ApplicationZip,
                     rootUser,
                   )
                   .flatMap(r => ZIO.fromEither(r.body).mapError(new RuntimeException(_)))
      done <- TestApiClient
                .getJson[DataTaskStatusResponse](uri"/v3/projects/$projectIri/imports/${started.id.value}", rootUser)
                .flatMap(r => ZIO.fromEither(r.body).mapError(new RuntimeException(_)))
                .filterOrFail(_.status != DataTaskStatus.InProgress)(new RuntimeException("Import in progress"))
                .retry(pollSchedule)
      _ <- deleteImport(started.id)
    } yield done

  private def deleteImport(id: DataTaskId) =
    TestApiClient.deleteJson[Json](uri"/v3/projects/$projectIri/imports/${id.value}", rootUser).ignore

  /** Erases the project and every set, so the import has to write them. */
  private val eraseProjectAndSets =
    TestAdminApiClient
      .eraseProject(shortcode, rootUser)
      .filterOrFail(_.code == StatusCode.Ok)(
        new RuntimeException("Erase failed"),
      ) *> ts(_.query(Update(s"DROP SILENT GRAPH <$setsGraph>")))

  /** Rewrites the data file of the bag with `edit`, keeping the bag valid. */
  private def withEditedData(zip: Array[Byte])(edit: String => String): RIO[Scope, Array[Byte]] =
    for {
      dir    <- Files.createTempDirectoryScoped(Some("permission-sets-bag"), Seq.empty)
      zipPath = dir / "in.zip"
      _      <- Files.writeBytes(zipPath, Chunk.fromArray(zip))
      result <-
        BagIt.readAndValidateZip(zipPath, Some(dir / "unpacked")).mapError(e => new RuntimeException(e.toString))
      (bag, root) = result
      rdf         = root / "data" / "rdf"
      dataFile    = rdf / "data.nq"
      content    <- Files.readAllBytes(dataFile).map(b => new String(b.toArray, StandardCharsets.UTF_8))
      _          <- Files.writeBytes(dataFile, Chunk.fromArray(edit(content).getBytes(StandardCharsets.UTF_8)))
      files      <- Files.list(rdf).runCollect
      entries     = files.map(p => PayloadEntry.File(s"rdf/${p.filename}", p, Compression.Deflate)).toList
      out         = dir / "out.zip"
      _          <- BagIt.create(entries, out, bagInfo = bag.bagInfo)
      bytes      <- Files.readAllBytes(out)
    } yield bytes.toArray

  override val e2eSpec: Spec[env, Any] = suite("Project migration import of permission sets")(
    test("an exported and imported project has the links and sets of the source") {
      for {
        _           <- dropShaclOffenders
        zip         <- exportZip
        linksBefore <- links
        setsBefore  <- linkedSets
        _           <- eraseProjectAndSets
        erased      <- links
        imported    <- importZip(zip)
        linksAfter  <- links
        setsAfter   <- linkedSets
        report      <- ZIO.serviceWithZIO[PermissionSetConsistency](_.check)
      } yield assertTrue(
        linksBefore.nonEmpty,
        setsBefore.nonEmpty,
        erased.isEmpty,
        imported.status == DataTaskStatus.Completed,
        linksAfter == linksBefore,
        setsAfter == setsBefore,
        report.isConsistent,
      )
    },
    test("links and sets forged in a bag are replaced by the ones of the literals") {
      for {
        zip         <- exportZip
        linksBefore <- links
        victim       = linksBefore.head.head
        victimSet    = linksBefore.head(1)
        setsBefore  <- linkedSets
        forged       = s"""<$victim> <${kb}hasPermissionSet> <$forgedSet> <$dataGraph> .
                          |<$forgedSet> <http://www.w3.org/1999/02/22-rdf-syntax-ns#type> <${kb}PermissionSet> <$dataGraph> .
                          |<$forgedSet> <${kb}grantsChangeRights> <$unknown> <$dataGraph> .
                          |<$victimSet> <${kb}grantsChangeRights> <$unknown> <$setsGraph> .
                          |<$forgedSet> <${kb}grantsChangeRights> <$unknown> <$setsGraph> .
                          |""".stripMargin
        tampered   <- ZIO.scoped(withEditedData(zip)(_ + "\n" + forged))
        _          <- eraseProjectAndSets
        imported   <- importZip(tampered)
        linksAfter <- links
        forgedNode <- exists(s"ASK { GRAPH ?g { <$forgedSet> ?p ?o } }")
        forgedLink <- exists(s"ASK { GRAPH ?g { ?s <${kb}hasPermissionSet> <$forgedSet> } }")
        setsAfter  <- linkedSets
        report     <- ZIO.serviceWithZIO[PermissionSetConsistency](_.check)
      } yield assertTrue(
        imported.status == DataTaskStatus.Completed,
        (linksAfter -- linksBefore).take(3) == Set.empty[Seq[String]],
        (linksBefore -- linksAfter).take(3) == Set.empty[Seq[String]],
        !forgedNode,
        !forgedLink,
        setsAfter == setsBefore,
        report.isConsistent,
      )
    },
  ) @@ TestAspect.sequential
}
