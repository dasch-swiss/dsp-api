/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.upgrade

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import dsp.errors.InconsistentRepositoryDataException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.KnoraBaseVersion
import org.knora.webapi.KnoraBaseVersionString
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.store.triplestore.api.TestTripleStore
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory
import org.knora.webapi.store.triplestore.defaults.BuiltInGraphs

@RunWith(classOf[DspZTestJUnitRunner])
class RepositoryUpdaterSpec extends ZIOSpecDefault {

  private val projectData =
    """<http://www.knora.org/data/0001/anything> { <http://rdfh.ch/0001/a> <http://www.w3.org/2000/01/rdf-schema#label> "a" . }"""

  private def knoraBase(version: String) =
    s"""<http://www.knora.org/ontology/knora-base> {
       |  <http://www.knora.org/ontology/knora-base>
       |    <http://www.knora.org/ontology/knora-base#ontologyVersion> "$version" ;
       |    <http://www.w3.org/2000/01/rdf-schema#label> "outdated" .
       |}""".stripMargin

  private val outdatedSalsahGui =
    """<http://www.knora.org/ontology/salsah-gui> {
      |  <http://www.knora.org/ontology/salsah-gui> <http://www.w3.org/2000/01/rdf-schema#label> "outdated" .
      |}""".stripMargin

  private val builtInGraphNames = BuiltInGraphs.versionGraphLast.map(_.name).toSet

  private def rows(where: String): RIO[TestTripleStore, Set[Map[String, String]]] =
    ZIO
      .serviceWithZIO[TestTripleStore](_.query(Select(s"SELECT * WHERE { $where }")))
      .map(_.results.bindings.map(_.rowMap).toSet)

  private val allStatements = rows("GRAPH ?g { ?s ?p ?o }")
  private val graphNames    = rows("SELECT DISTINCT ?g WHERE { GRAPH ?g { ?s ?p ?o } }").map(_.map(_("g")))
  private val projectRows   = rows("GRAPH <http://www.knora.org/data/0001/anything> { ?s ?p ?o }")
  private val outdated      = rows("""GRAPH ?g { ?s ?p "outdated" }""")
  private val version       =
    rows("?s <http://www.knora.org/ontology/knora-base#ontologyVersion> ?version").map(_.map(_("version")))

  private def upgradeTo(requiredVersion: Int) =
    ZIO.serviceWithZIO[RepositoryUpdater](_.upgradeTo(requiredVersion))

  private def refuses(content: String, message: String) =
    for {
      _      <- TestTripleStore.setDatasetFromTriG(content)
      before <- allStatements
      exit   <- upgradeTo(KnoraBaseVersion).exit
      after  <- allStatements
      defect  = exit.causeOption.flatMap(_.dieOption)
    } yield assertTrue(
      defect.exists(_.isInstanceOf[InconsistentRepositoryDataException]),
      defect.exists(_.getMessage.contains(message)),
      after == before,
    )

  private def accepts(content: String) =
    for {
      _    <- TestTripleStore.setDatasetFromTriG(knoraBase(KnoraBaseVersionString) + content)
      exit <- upgradeTo(KnoraBaseVersion).exit
    } yield assertTrue(exit.isSuccess)

  private def failingFrom(call: Int, store: TestTripleStore, calls: Ref[Int]): TriplestoreService =
    new TriplestoreService {
      export store.{
        datasetStatements as _,
        dropGraphByIri as _,
        getDataset as _,
        isIriInObjectPosition as _,
        printDataset as _,
        queryRdfModel as _,
        replaceGraph as _,
        setDataset as _,
        *,
      }
      override def replaceGraph(graphIri: InternalIri, turtle: String): Task[Unit] =
        calls.updateAndGet(_ + 1).flatMap { n =>
          if (n >= call) ZIO.fail(new Exception("interrupted")) else store.replaceGraph(graphIri, turtle)
        }
    }

  private def interruptedReload(content: String, requiredVersion: Int) =
    ZIO
      .foreach((1 to BuiltInGraphs.versionGraphLast.size).toList) { call =>
        for {
          _            <- TestTripleStore.setDatasetFromTriG(content)
          versionGraph  = rows("GRAPH <http://www.knora.org/ontology/knora-base> { ?s ?p ?o }")
          before       <- versionGraph
          store        <- ZIO.service[TestTripleStore]
          calls        <- Ref.make(0)
          interrupted  <- RepositoryUpdater(failingFrom(call, store, calls)).upgradeTo(requiredVersion).exit
          after        <- versionGraph
          _            <- upgradeTo(requiredVersion)
          graphs       <- graphNames
          leftovers    <- outdated
          finalVersion <- version
        } yield assertTrue(
          interrupted.isFailure,
          after == before,
          builtInGraphNames.subsetOf(graphs),
          leftovers.isEmpty,
          finalVersion == Set(KnoraBaseVersionString),
        )
      }
      .map(_.reduce(_ && _))

  val spec = suite("RepositoryUpdater")(
    test("changes nothing when the repository has the required version") {
      for {
        _      <- TestTripleStore.setDatasetFromTriG(knoraBase(KnoraBaseVersionString) + projectData)
        before <- allStatements
        _      <- ZIO.serviceWithZIO[RepositoryUpdater](_.maybeUpgradeRepository)
        after  <- allStatements
      } yield assertTrue(after == before)
    },
    test("loads the built-in graphs, with the version dsp-api requires, into an empty repository") {
      for {
        _       <- TestTripleStore.setEmptyDataset()
        _       <- ZIO.serviceWithZIO[RepositoryUpdater](_.maybeUpgradeRepository)
        graphs  <- graphNames
        version <- version
      } yield assertTrue(graphs == builtInGraphNames, version == Set(KnoraBaseVersionString))
    },
    test("replaces the built-in graphs, and nothing else, when the version is 60 or later but outdated") {
      for {
        _         <- TestTripleStore.setDatasetFromTriG(knoraBase("knora-base v60") + outdatedSalsahGui + projectData)
        before    <- projectRows
        _         <- upgradeTo(61)
        graphs    <- graphNames
        leftovers <- outdated
        after     <- projectRows
      } yield assertTrue(
        graphs == builtInGraphNames + "http://www.knora.org/data/0001/anything",
        leftovers.isEmpty,
        before.nonEmpty,
        after == before,
      )
    },
    test("refuses a repository older than version 60") {
      refuses(knoraBase("knora-base v59") + projectData, "Start the latest v41 release of dsp-api")
    },
    test("refuses a repository with data but without a version") {
      refuses(outdatedSalsahGui + projectData, "Start the latest v41 release of dsp-api")
    },
    test("refuses a repository newer than the required version") {
      refuses(knoraBase(s"knora-base v${KnoraBaseVersion + 1}") + projectData, "higher than the current version")
    },
    test("refuses a repository with an invalid version") {
      refuses(knoraBase("PR 1307") + projectData, "Invalid repository version: PR 1307")
    },
    test("refuses a repository with a shared ontology") {
      refuses(
        knoraBase(KnoraBaseVersionString) + projectData +
          """<http://www.knora.org/ontology/shared/example> {
            |  <http://www.knora.org/ontology/shared/example> a <http://www.w3.org/2002/07/owl#Ontology> .
            |}""".stripMargin,
        "<http://www.knora.org/ontology/shared/example> in graph <http://www.knora.org/ontology/shared/example>",
      )
    },
    test("refuses a repository with an ontology that uses a shared ontology") {
      refuses(
        knoraBase(KnoraBaseVersionString) +
          """<http://www.knora.org/ontology/0001/anything> {
            |  <http://www.knora.org/ontology/0001/anything> a <http://www.w3.org/2002/07/owl#Ontology> .
            |  <http://www.knora.org/ontology/0001/anything#Thing> <http://www.w3.org/2000/01/rdf-schema#subClassOf>
            |    <http://www.knora.org/ontology/shared/example#Box> .
            |}""".stripMargin,
        "<http://www.knora.org/ontology/0001/anything#Thing> in graph <http://www.knora.org/ontology/0001/anything>",
      )
    },
    test("refuses a repository with data of the project for shared ontologies") {
      refuses(
        knoraBase("knora-base v60") +
          """<http://www.knora.org/data/admin> {
            |  <http://rdfh.ch/users/a> <http://www.knora.org/ontology/knora-admin#isInProject>
            |    <http://www.knora.org/ontology/knora-admin#DefaultSharedOntologiesProject> .
            |}""".stripMargin,
        "<http://rdfh.ch/users/a> in graph <http://www.knora.org/data/admin>",
      )
    },
    test("refuses a repository with an ontology that uses a property of a shared ontology") {
      refuses(
        knoraBase(KnoraBaseVersionString) +
          """<http://www.knora.org/ontology/0001/anything> {
            |  <http://www.knora.org/ontology/0001/anything> a <http://www.w3.org/2002/07/owl#Ontology> .
            |  <http://www.knora.org/ontology/0001/anything#Thing>
            |    <http://www.knora.org/ontology/shared/example#note> "note" .
            |}""".stripMargin,
        "<http://www.knora.org/ontology/0001/anything#Thing> in graph <http://www.knora.org/ontology/0001/anything>",
      )
    },
    test("names the version first when a repository is older than version 60 and has a shared ontology") {
      refuses(
        knoraBase("knora-base v59") +
          """<http://www.knora.org/ontology/shared/example> {
            |  <http://www.knora.org/ontology/shared/example> a <http://www.w3.org/2002/07/owl#Ontology> .
            |}""".stripMargin,
        "Start the latest v41 release of dsp-api",
      )
    },
    test("accepts the entry of the project for shared ontologies that older versions left in knora-admin") {
      accepts(
        """<http://www.knora.org/ontology/knora-admin> {
          |  <http://www.knora.org/ontology/knora-admin> a <http://www.w3.org/2002/07/owl#Ontology> .
          |  <http://www.knora.org/ontology/knora-admin#DefaultSharedOntologiesProject>
          |    a <http://www.knora.org/ontology/knora-admin#knoraProject> .
          |}""".stripMargin,
      )
    },
    test("accepts an ontology with a text that looks like the IRI of a shared ontology") {
      accepts(
        """<http://www.knora.org/ontology/0001/anything> {
          |  <http://www.knora.org/ontology/0001/anything> a <http://www.w3.org/2002/07/owl#Ontology> ;
          |    <http://www.w3.org/2000/01/rdf-schema#comment> "http://www.knora.org/ontology/shared/example" .
          |}""".stripMargin,
      )
    },
    test("completes an interrupted load into an empty repository at the next start") {
      interruptedReload("", KnoraBaseVersion)
    },
    test("completes an interrupted replacement at the next start") {
      interruptedReload(knoraBase("knora-base v60") + outdatedSalsahGui + projectData, 61)
    },
  ).provide(RepositoryUpdater.layer, TriplestoreServiceInMemory.emptyLayer, TestStringFormatter.layer)
}
