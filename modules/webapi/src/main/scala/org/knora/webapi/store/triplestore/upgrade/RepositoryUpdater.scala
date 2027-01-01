/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.upgrade

import zio.*

import dsp.errors.InconsistentRepositoryDataException
import org.knora.sparqlbuilder.*
import org.knora.webapi.KnoraBaseVersion
import org.knora.webapi.KnoraBaseVersionIssue
import org.knora.webapi.KnoraBaseVersionString
import org.knora.webapi.knoraBaseVersionFrom
import org.knora.webapi.messages.store.triplestoremessages.RepositoryUpdatedResponse
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.defaults.BuiltInGraphs
import org.knora.webapi.util.FileUtil

final class RepositoryUpdater(triplestore: TriplestoreService) {

  private val oldestSupportedVersion = 60

  val maybeUpgradeRepository: Task[RepositoryUpdatedResponse] = upgradeTo(KnoraBaseVersion)

  private[upgrade] def upgradeTo(requiredVersion: Int): Task[RepositoryUpdatedResponse] =
    getRepositoryVersion.flatMap {
      case Some(version) if version == requiredVersion =>
        refuseSharedOntologies.as(RepositoryUpdatedResponse(s"Repository is up to date at $KnoraBaseVersionString"))
      case Some(version) if version > requiredVersion =>
        refuse(s"Repository version is higher than the current version of dsp-api: $version > $requiredVersion")
      case Some(version) if version >= oldestSupportedVersion =>
        refuseSharedOntologies *> replaceBuiltInGraphs(
          s"Repository not up to date. Found: $version, Required: $requiredVersion",
        )
      case Some(version) =>
        refuse(s"The repository has version $version. $upgradeThroughOlderRelease")
      case None =>
        ZIO.ifZIO(triplestore.query(RepositoryUpdater.hasDataQuery))(
          refuse(s"The repository has data but no version. $upgradeThroughOlderRelease"),
          replaceBuiltInGraphs(s"Repository is empty. Required: $requiredVersion"),
        )
    }

  private def refuseSharedOntologies: Task[Unit] =
    triplestore
      .query(RepositoryUpdater.sharedOntologiesQuery)
      .map(_.map(row => s"<${row.getRequired("s")}> in graph <${row.getRequired("g")}>"))
      .flatMap { found =>
        ZIO.unless(found.isEmpty)(
          refuse(
            "This version of dsp-api does not support shared ontologies, but the repository still refers to them: " +
              s"${found.mkString(", ")}. Nothing was changed. This list can be incomplete. Start the previous release " +
              "of dsp-api again and clean up the data, see 'Removal of shared ontologies' in the migration guide.",
          ),
        )
      }
      .unit

  private val upgradeThroughOlderRelease =
    s"This version of dsp-api can only upgrade a repository from version $oldestSupportedVersion on. " +
      "Nothing was changed. Start the latest v41 release of dsp-api on this repository first, then this one."

  private def refuse(message: String): UIO[Nothing] = ZIO.die(InconsistentRepositoryDataException(message))

  private def getRepositoryVersion: Task[Option[Int]] =
    triplestore
      .query(RepositoryUpdater.versionQuery)
      .map(_.getFirst("knoraBaseVersion"))
      .flatMap {
        ZIO.foreach(_) { version =>
          ZIO
            .fromOption(knoraBaseVersionFrom(version))
            .orDieWith(_ => InconsistentRepositoryDataException(s"Invalid repository version: $version"))
        }
      }

  private def replaceBuiltInGraphs(reason: String): Task[RepositoryUpdatedResponse] =
    for {
      _      <- ZIO.logInfo(s"$reason. Replacing the built-in graphs.")
      graphs <- ZIO.foreach(BuiltInGraphs.versionGraphLast) { graph =>
                  ZIO.attemptBlocking(FileUtil.readTextResource(graph.path)).map(InternalIri(graph.name) -> _)
                }
      _ <- ZIO.foreachDiscard(graphs)(triplestore.replaceGraph(_, _))
    } yield RepositoryUpdatedResponse(s"Updated repository to $KnoraBaseVersionString ($KnoraBaseVersionIssue)")
}

object RepositoryUpdater {

  private val versionQuery: Select = Select(
    sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |
             |SELECT ?knoraBaseVersion
             |WHERE {
             |  <http://www.knora.org/ontology/knora-base> knora-base:ontologyVersion ?knoraBaseVersion .
             |}""".render,
  )

  private val sharedOntologiesQuery: Select = Select(
    sparql"""|PREFIX knora-admin: <http://www.knora.org/ontology/knora-admin#>
             |PREFIX owl: <http://www.w3.org/2002/07/owl#>
             |
             |SELECT DISTINCT ?g ?s
             |WHERE {
             |  {
             |    GRAPH ?g { ?s a owl:Ontology . }
             |    FILTER(STRSTARTS(STR(?s), "http://www.knora.org/ontology/shared/"))
             |  } UNION {
             |    GRAPH ?g { ?s ?p knora-admin:DefaultSharedOntologiesProject . }
             |  } UNION {
             |    { SELECT DISTINCT ?g WHERE { GRAPH ?g { ?ontology a owl:Ontology . } } }
             |    GRAPH ?g { ?s ?p ?o . }
             |    FILTER(
             |      STRSTARTS(STR(?p), "http://www.knora.org/ontology/shared/") ||
             |      (isIRI(?o) && STRSTARTS(STR(?o), "http://www.knora.org/ontology/shared/"))
             |    )
             |  }
             |}
             |LIMIT 10""".render,
  )

  private val hasDataQuery: Ask = {
    val builtInGraphs = BuiltInGraphs.versionGraphLast.map(graph => Iri.unsafeFrom(graph.name))
    Ask(
      sparql"""|ASK
               |WHERE {
               |  GRAPH ?g { ?s ?p ?o . }
               |  FILTER (?g NOT IN (${Fragment.join(builtInGraphs.map(_.toFragment), Fragment.raw(", "))}))
               |}""".render,
    )
  }

  val layer: URLayer[TriplestoreService, RepositoryUpdater] = ZLayer.derive[RepositoryUpdater]
}
