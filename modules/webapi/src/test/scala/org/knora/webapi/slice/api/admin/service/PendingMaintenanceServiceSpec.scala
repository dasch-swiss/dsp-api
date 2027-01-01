/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.IRI
import org.knora.webapi.TestDataFactory
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.repo.KnoraProjectRepoInMemory
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoInMemory
import org.knora.webapi.slice.resources.repo.service.ValueHasXmlBackfillRepo
import org.knora.webapi.slice.resources.repo.service.ValueHasXmlBackfillRepoLive
import org.knora.webapi.slice.resources.service.LinksToErasedResourcesService
import org.knora.webapi.slice.resources.service.StoredTextValue
import org.knora.webapi.slice.resources.service.ValueHasXmlBackfillService
import org.knora.webapi.slice.resources.service.ValueHasXmlRenderer
import org.knora.webapi.store.triplestore.api.TestTripleStore
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class PendingMaintenanceServiceSpec extends ZIOSpecDefault {

  private val first: KnoraProject  = TestDataFactory.someProject
  private val second: KnoraProject =
    first.copy(id = ProjectIri.unsafeFrom("http://rdfh.ch/projects/0002"), shortcode = Shortcode.unsafeFrom("0002"))

  private val brokenLink =
    """<http://rdfh.ch/r> kb:isDeleted false ; kb:hasLinkToValue <http://rdfh.ch/v> .
      |<http://rdfh.ch/v> a kb:LinkValue ; kb:isDeleted true ; rdf:subject <http://rdfh.ch/r> ;
      |  rdf:object <http://rdfh.ch/gone> .""".stripMargin

  private val textWithoutXml =
    """<http://rdfh.ch/t> a kb:TextValue ; kb:valueHasMapping <http://rdfh.ch/m> ;
      |  kb:valueHasStandoff <http://rdfh.ch/t/0> .""".stripMargin

  private def data(inFirst: String, inSecond: String) =
    s"""@prefix kb: <http://www.knora.org/ontology/knora-base#> .
       |@prefix rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
       |<${ProjectService.projectDataNamedGraphV2(first).value}> { $inFirst }
       |<${ProjectService.projectDataNamedGraphV2(second).value}> { $inSecond }""".stripMargin

  private val service = ZIO.serviceWithZIO[PendingMaintenanceService]

  private val saveProjects =
    ZIO.serviceWithZIO[KnoraProjectRepoInMemory](repo => repo.save(second) *> repo.save(first))

  private val backfillRepoFailingForFirst = new ValueHasXmlBackfillRepo {
    override def hasCandidates(project: KnoraProject): Task[Boolean] =
      if (project.id == first.id) ZIO.fail(new IllegalStateException("secret triplestore detail"))
      else ZIO.succeed(true)
    override def selectCandidates(project: KnoraProject): Task[Seq[IRI]]                                      = ZIO.succeed(Seq.empty)
    override def loadStandoff(project: KnoraProject, valueIris: Seq[IRI]): Task[Map[IRI, Seq[(IRI, String)]]] =
      ZIO.succeed(Map.empty)
    override def insertXml(project: KnoraProject, values: Seq[(IRI, String)]): Task[Unit] = ZIO.unit
  }

  private val noRenderer = new ValueHasXmlRenderer {
    override def render(value: StoredTextValue): Task[Option[String]] = ZIO.none
  }

  private val withBackfillCheckFailingForFirst =
    for {
      projects <- ZIO.service[KnoraProjectService]
      links    <- ZIO.service[LinksToErasedResourcesService]
      backfill <- ZIO
                    .service[ValueHasXmlBackfillService]
                    .provide(
                      ValueHasXmlBackfillService.layer,
                      ZLayer.succeed[ValueHasXmlBackfillRepo](backfillRepoFailingForFirst),
                      ZLayer.succeed[ValueHasXmlRenderer](noRenderer),
                    )
    } yield PendingMaintenanceService(projects, links, backfill)

  private val logLines = ZTestLogger.logOutput.map(_.map(entry => entry.logLevel -> entry.message()))

  override def spec: Spec[TestEnvironment & Scope, Any] = suite("PendingMaintenanceService")(
    test("names the projects that need an action") {
      for {
        _      <- saveProjects
        _      <- TestTripleStore.setDatasetFromTriG(data(s"$brokenLink $textWithoutXml", brokenLink))
        checks <- service(_.checkAll)
      } yield assertTrue(
        checks == List(
          MaintenanceCheck("remove-links-to-erased-resources", List(first.shortcode, second.shortcode), List.empty),
          MaintenanceCheck("backfill-value-has-xml", List(first.shortcode), List.empty),
        ),
      )
    },
    test("names no project when the data needs no action") {
      for {
        _ <- saveProjects
        _ <- TestTripleStore.setDatasetFromTriG(
               data(s"""$textWithoutXml <http://rdfh.ch/t> kb:valueHasXml "<text/>" .""", ""),
             )
        checks <- service(_.checkAll)
      } yield assertTrue(checks.nonEmpty, checks.forall(check => check.needed.isEmpty && check.failed.isEmpty))
    },
    test("a failed check hides no other result, and is logged without details") {
      for {
        _      <- saveProjects
        _      <- TestTripleStore.setDatasetFromTriG(data(brokenLink, ""))
        s      <- withBackfillCheckFailingForFirst
        checks <- s.checkAll
        _      <- s.logAll
        lines  <- logLines
      } yield assertTrue(
        checks == List(
          MaintenanceCheck("remove-links-to-erased-resources", List(first.shortcode), List.empty),
          MaintenanceCheck("backfill-value-has-xml", List(second.shortcode), List(first.shortcode)),
        ),
        lines.contains(
          LogLevel.Warning -> "maintenance pending: action=remove-links-to-erased-resources projects=0001",
        ),
        lines.contains(LogLevel.Warning -> "maintenance pending: action=backfill-value-has-xml projects=0002"),
        lines.contains(
          LogLevel.Error -> ("maintenance check failed: action=backfill-value-has-xml project=0001 " +
            "error=java.lang.IllegalStateException"),
        ),
        !lines.exists((_, message) => message.contains("secret triplestore detail")),
      )
    },
    test("checks every action, except those that the data cannot show a need for") {
      val exempt = Set("fix-top-left", "check-standoff-link-ref-counts")
      service(s => ZIO.succeed(s.checkedActions)).map { checked =>
        assertTrue(checked.toSet == MaintenanceRestService.allActions.toSet -- exempt)
      }
    },
  ).provide(
    IriConverter.layer,
    KnoraProjectRepoInMemory.layer,
    KnoraProjectService.layer,
    LicenseRepo.layer,
    LinksToErasedResourcesService.layer,
    OntologyRepoInMemory.emptyLayer,
    PendingMaintenanceService.layer,
    TestStringFormatter.layer,
    TriplestoreServiceInMemory.emptyLayer,
    ValueHasXmlBackfillRepoLive.layer,
    ValueHasXmlBackfillService.layer,
    ZLayer.succeed[ValueHasXmlRenderer](noRenderer),
  )
}
