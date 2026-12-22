/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin

import org.junit.runner.RunWith
import sttp.client4.UriContext
import sttp.model.StatusCode
import zio.*
import zio.json.*
import zio.json.ast.Json
import zio.test.*

import java.time.Instant

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex as KA
import org.knora.webapi.messages.OntologyConstants.Xsd
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.util.rdf.JsonLDDocument
import org.knora.webapi.sharedtestdata.SharedTestDataADM.anythingAdminUser
import org.knora.webapi.sharedtestdata.SharedTestDataADM.rootUser
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.LiftDescriptionPropertyRequest
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.LiftDescriptionPropertyResponse
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.LiftModeDto
import org.knora.webapi.slice.api.admin.MaintenanceEndpoints.PlainTextValuesDto
import org.knora.webapi.slice.api.v2.IriDto
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.testservices.RequestsUpdates.addVersionQueryParam
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.TestApiClient

/** The lift route against the self-contained `liftdesc` ontology and its data, in both modes and both text types. */
@RunWith(classOf[DspZTestJUnitRunner])
class MaintenanceLiftDescriptionPropertyE2ESpec extends E2EZSpec {

  private val ontologyData = RdfDataObject(
    path = "test_data/project_ontologies/lift-description-onto.ttl",
    name = "http://www.knora.org/ontology/0001/liftdesc",
  )
  private val projectData = RdfDataObject(
    path = "test_data/project_data/lift-description-data.ttl",
    name = "http://www.knora.org/data/0001/anything",
  )
  override def rdfDataObjects: List[RdfDataObject] = List(ontologyData, projectData)

  private val ontologyIri = "http://0.0.0.0:3333/ontology/0001/liftdesc/v2"
  private val richNote    = s"$ontologyIri#hasRichNote"
  private val plainNote   = s"$ontologyIri#hasPlainNote"
  private val customNote  = s"$ontologyIri#hasCustomNote"
  private val countProp   = s"$ontologyIri#hasCount"
  private val otherOnto   = "http://0.0.0.0:3333/ontology/0803/incunabula/v2#title"
  private val liftUri     = uri"/admin/maintenance/projects/0001/lift-description-property"

  private val richPage1  = "http://rdfh.ch/0001/lift-rich-1"
  private val plainPage1 = "http://rdfh.ch/0001/lift-plain-1"
  private val plainPage2 = "http://rdfh.ch/0001/lift-plain-2"
  private val ownDesc    = s"$plainPage2/values/d1"

  private val reset: ZIO[TriplestoreService & OntologyCache & CacheManager, Throwable, Unit] =
    ZIO.serviceWithZIO[TriplestoreService](_.resetTripleStoreContent(rdfDataObjects)) *>
      ZIO.serviceWithZIO[OntologyCache](_.refreshCache()).unit *>
      ZIO.serviceWithZIO[CacheManager](_.clearAll())

  /** Loads the ontologies the way startup does; a failure here means the API would not come up after a restart. */
  private val ontologiesLoad: URIO[OntologyCache, Either[Throwable, Unit]] =
    ZIO.serviceWithZIO[OntologyCache](_.refreshCache()).unit.either

  private def removeOwnDescription: ZIO[TriplestoreService, Throwable, Unit] =
    ZIO.serviceWithZIO[TriplestoreService](
      _.query(
        Update(
          s"""DELETE WHERE { GRAPH <${projectData.name}> { <$plainPage2> <http://www.knora.org/ontology/knora-base#hasDescription> <$ownDesc> } } ;
             |DELETE WHERE { GRAPH <${projectData.name}> { <$ownDesc> ?p ?o } }""".stripMargin,
        ),
      ),
    )

  private def lastModificationDate: ZIO[TestApiClient, Throwable, Instant] =
    TestApiClient
      .getJsonLdDocument(uri"/v2/ontologies/allentities/$ontologyIri", rootUser)
      .flatMap(_.assert200)
      .map(doc => Instant.parse(lastModificationOf(doc)))

  private def lastModificationOf(doc: JsonLDDocument): String =
    doc.body.requireDatatypeValueInObject(KA.LastModificationDate, Xsd.DateTimeStamp.toSmartIri, (value, _) => value)

  private def lift(property: String, mode: LiftModeDto, date: Instant, dryRun: Boolean) =
    TestApiClient.postJson[LiftDescriptionPropertyResponse, LiftDescriptionPropertyRequest](
      liftUri,
      LiftDescriptionPropertyRequest(IriDto(property), mode, date, Some(dryRun)),
      rootUser,
    )

  /** Every triple of the ontology and the data graph that is not a blank node, plus the number of those that are. */
  private def datasetState: ZIO[TriplestoreService, Throwable, (Set[(String, String, String, String)], Seq[String])] = {
    val inScope =
      s"""FILTER(STRSTARTS(STR(?g), "http://www.knora.org/ontology/0001/liftdesc") || ?g = <${projectData.name}>)"""
    for {
      triplestore <- ZIO.service[TriplestoreService]
      rows        <-
        triplestore
          .query(
            Select(
              s"""SELECT ?g ?s ?p ?o WHERE { GRAPH ?g { ?s ?p ?o } $inScope FILTER(!isBlank(?s) && !isBlank(?o)) }""",
            ),
          )
          .map(_.results.bindings)
      blanks <-
        triplestore
          .query(
            Select(
              s"""SELECT (COUNT(*) AS ?n) WHERE { GRAPH ?g { ?s ?p ?o } $inScope FILTER(isBlank(?s) || isBlank(?o)) }""",
            ),
          )
          .map(_.getCol("n"))
    } yield (
      rows.map(r => (r.getRequired("g"), r.getRequired("s"), r.getRequired("p"), r.getRequired("o"))).toSet,
      blanks,
    )
  }

  private def resourceJson(iri: String) =
    TestApiClient.getJsonLd(uri"/v2/resources/$iri", rootUser).flatMap(_.assert200)

  private def ontologyEntity(property: String): ZIO[TestApiClient, Throwable, Option[String]] =
    TestApiClient.getJson[Json](uri"/v2/ontologies/allentities/$ontologyIri", rootUser).flatMap(_.assert200).map {
      json =>
        val name = property.split('#').last
        json.asObject
          .flatMap(_.get("@graph"))
          .flatMap(_.asArray)
          .flatMap(_.collectFirst {
            case o: Json.Obj if o.get("@id").exists(_.asString.exists(_.endsWith(s":$name"))) => o.toJson
          })
    }

  private def ontologyText: ZIO[TestApiClient, Throwable, String] =
    TestApiClient.getJsonLd(uri"/v2/ontologies/allentities/$ontologyIri", rootUser).flatMap(_.assert200)

  private def earlierVersion(resource: String, uuid: String) =
    TestApiClient
      .getJsonLd(uri"/v2/values/$resource/$uuid", rootUser, addVersionQueryParam("20261105T000000Z"))
      .flatMap(_.assert200)

  private val plainUuid = "YH0mF_paVY-ygo7a-LmraA"

  private def refusalOf(report: LiftDescriptionPropertyResponse) = report.refusals.mkString(" ")

  override val e2eSpec: Spec[env, Any] =
    suite("POST /admin/maintenance/projects/{shortcode}/lift-description-property")(
      suite("authorization")(
        test("returns 401 without authentication") {
          TestApiClient
            .postJson[Json, LiftDescriptionPropertyRequest](
              liftUri,
              LiftDescriptionPropertyRequest(IriDto(plainNote), LiftModeDto.Fold, Instant.EPOCH, Some(true)),
            )
            .map(response => assertTrue(response.code == StatusCode.Unauthorized))
        },
        test("returns 403 for an admin of the project who is not a system admin") {
          TestApiClient
            .postJson[Json, LiftDescriptionPropertyRequest](
              liftUri,
              LiftDescriptionPropertyRequest(IriDto(plainNote), LiftModeDto.Fold, Instant.EPOCH, Some(true)),
              anythingAdminUser,
            )
            .map(response => assertTrue(response.code == StatusCode.Forbidden))
        },
      ),
      suite("rejected requests")(
        test("an unknown shortcode answers 403, as the project cannot be authorized") {
          TestApiClient
            .postJson[Json, LiftDescriptionPropertyRequest](
              uri"/admin/maintenance/projects/FFFE/lift-description-property",
              LiftDescriptionPropertyRequest(IriDto(plainNote), LiftModeDto.Fold, Instant.EPOCH, Some(true)),
              rootUser,
            )
            .map(response => assertTrue(response.code == StatusCode.Forbidden))
        },
        test("a property of another project's ontology answers 403") {
          TestApiClient
            .postJson[Json, LiftDescriptionPropertyRequest](
              liftUri,
              LiftDescriptionPropertyRequest(IriDto(otherOnto), LiftModeDto.Fold, Instant.EPOCH, Some(true)),
              rootUser,
            )
            .map(response => assertTrue(response.code == StatusCode.Forbidden))
        },
      ),
      suite("fold")(
        test("plain text: a dry run reports and changes nothing, then the lift folds into hasDescription") {
          for {
            _      <- reset
            date   <- lastModificationDate
            before <- datasetState
            dry    <- lift(plainNote, LiftModeDto.Fold, date, dryRun = true).flatMap(_.assert200)
            after  <- datasetState
            real   <- lift(plainNote, LiftModeDto.Fold, date, dryRun = false).flatMap(_.assert200)
            page1  <- resourceJson(plainPage1)
            page2  <- resourceJson(plainPage2)
            onto   <- ontologyText
            past   <- earlierVersion(plainPage1, plainUuid)
            loads  <- ontologiesLoad
          } yield assertTrue(
            loads.isRight,
            dry.valuesToMove == 3,
            dry.plainTextToConvert == PlainTextValuesDto(current = 2, earlierVersions = 1, deleted = 1),
            dry.relaxedCardinalities.map(c => (c.classIri, c.guiOrder)) ==
              List((s"$ontologyIri#PlainPage", Some(2))),
            dry.warnings.nonEmpty,
            dry.refusals.isEmpty,
            !dry.ontologyChanged,
            dry.converted == 0 && dry.moved == 0,
            before == after,
            real.converted == 4,
            real.moved == 3,
            real.ontologyChanged,
            page1.contains("knora-api:hasDescription"),
            page1.contains("First line<br/>Second line"),
            !page1.contains("hasPlainNote"),
            page2.contains("Existing description"),
            page2.contains("Second page"),
            page2.indexOf("Existing description") < page2.indexOf("Second page"),
            !page2.contains("Removed text"),
            !onto.contains("hasPlainNote"),
            past.contains("knora-api:textValueAsXml"),
            past.contains("Earlier text"),
            !past.contains("knora-api:valueAsString"),
          )
        },
        test("richtext: a dry run reports and changes nothing, then the lift folds into hasDescription") {
          for {
            _      <- reset
            date   <- lastModificationDate
            before <- datasetState
            dry    <- lift(richNote, LiftModeDto.Fold, date, dryRun = true).flatMap(_.assert200)
            after  <- datasetState
            real   <- lift(richNote, LiftModeDto.Fold, date, dryRun = false).flatMap(_.assert200)
            page   <- resourceJson(richPage1)
            onto   <- ontologyText
            loads  <- ontologiesLoad
          } yield assertTrue(
            loads.isRight,
            dry.valuesToMove == 2,
            dry.plainTextToConvert == PlainTextValuesDto(0, 0, 0),
            dry.relaxedCardinalities.map(c => (c.classIri, c.guiOrder)) == List((s"$ontologyIri#RichPage", Some(3))),
            dry.warnings.nonEmpty,
            dry.refusals.isEmpty,
            before == after,
            real.converted == 0,
            real.moved == 2,
            real.ontologyChanged,
            page.contains("knora-api:hasDescription"),
            page.contains("Rich one"),
            !page.contains("hasRichNote"),
            !onto.contains("hasRichNote"),
          )
        },
        test("sending the request again after success answers 404: the property is gone") {
          for {
            _      <- reset
            date   <- lastModificationDate
            _      <- lift(richNote, LiftModeDto.Fold, date, dryRun = false).flatMap(_.assert200)
            second <- lift(richNote, LiftModeDto.Fold, date, dryRun = false)
            loads  <- ontologiesLoad
          } yield assertTrue(second.code == StatusCode.NotFound, loads.isRight)
        },
      ),
      suite("reparent")(
        test("richtext: a dry run reports and changes nothing, then the property becomes a subproperty") {
          for {
            _      <- reset
            date   <- lastModificationDate
            before <- datasetState
            dry    <- lift(richNote, LiftModeDto.Reparent, date, dryRun = true).flatMap(_.assert200)
            after  <- datasetState
            real   <- lift(richNote, LiftModeDto.Reparent, date, dryRun = false).flatMap(_.assert200)
            entity <- ontologyEntity(richNote)
            page   <- resourceJson(richPage1)
            loads  <- ontologiesLoad
          } yield assertTrue(
            loads.isRight,
            dry.valuesToMove == 0,
            dry.relaxedCardinalities.isEmpty,
            dry.warnings.isEmpty,
            dry.refusals.isEmpty,
            !dry.ontologyChanged,
            before == after,
            real.converted == 0,
            real.moved == 0,
            real.ontologyChanged,
            entity.exists(_.contains("knora-api:hasDescription")),
            entity.exists(!_.contains("\"knora-api:hasValue\"")),
            entity.exists(_.contains("salsah-gui:Richtext")),
            page.contains("hasRichNote"),
            page.contains("Rich one"),
          )
        },
        test("plain text: values become richtext under the same property, earlier versions too") {
          for {
            _      <- reset
            _      <- removeOwnDescription
            date   <- lastModificationDate
            before <- datasetState
            dry    <- lift(plainNote, LiftModeDto.Reparent, date, dryRun = true).flatMap(_.assert200)
            after  <- datasetState
            real   <- lift(plainNote, LiftModeDto.Reparent, date, dryRun = false).flatMap(_.assert200)
            entity <- ontologyEntity(plainNote)
            page1  <- resourceJson(plainPage1)
            past   <- earlierVersion(plainPage1, plainUuid)
            loads  <- ontologiesLoad
          } yield assertTrue(
            loads.isRight,
            dry.plainTextToConvert == PlainTextValuesDto(current = 2, earlierVersions = 1, deleted = 1),
            dry.valuesToMove == 0,
            dry.relaxedCardinalities.isEmpty,
            dry.refusals.isEmpty,
            before == after,
            real.converted == 4,
            real.moved == 0,
            real.ontologyChanged,
            entity.exists(_.contains("knora-api:hasDescription")),
            entity.exists(_.contains("salsah-gui:Richtext")),
            entity.exists(!_.contains("salsah-gui:Textarea")),
            entity.exists(!_.contains("rows=10")),
            page1.contains("hasPlainNote"),
            page1.contains("textValueAsXml"),
            page1.contains("First line<br/>Second line"),
            past.contains("knora-api:textValueAsXml"),
            past.contains("Earlier text"),
          )
        },
        test("sending the request again after success answers 400: already a subproperty") {
          for {
            _      <- reset
            date   <- lastModificationDate
            _      <- lift(richNote, LiftModeDto.Reparent, date, dryRun = false).flatMap(_.assert200)
            fresh  <- lastModificationDate
            second <- lift(richNote, LiftModeDto.Reparent, fresh, dryRun = false)
            loads  <- ontologiesLoad
          } yield assertTrue(second.code == StatusCode.BadRequest, loads.isRight)
        },
      ),
      suite("a re-parent is refused when the ontologies would no longer load")(
        List(
          "hasBothNote"      -> "BothPage",  // direct cardinalities on the note and on hasDescription
          "hasMixinNote"     -> "MixinPage", // the note from one superclass, hasDescription from another
          "hasInheritedNote" -> "NoteChild", // the note inherited, hasDescription direct
          "hasLooseNote"     -> "LooseChild", // the note would override a required inherited hasDescription
        ).map { (note, page) =>
          test(s"$note of $page") {
            val property = s"$ontologyIri#$note"
            for {
              _      <- reset
              date   <- lastModificationDate
              before <- datasetState
              dry    <- lift(property, LiftModeDto.Reparent, date, dryRun = true).flatMap(_.assert200)
              real   <- lift(property, LiftModeDto.Reparent, date, dryRun = false)
              after  <- datasetState
              loads  <- ontologiesLoad
            } yield assertTrue(
              refusalOf(dry).contains(page),
              real.code == StatusCode.BadRequest,
              before == after,
              loads.isRight,
            )
          }
        },
      ),
      suite("refusals change nothing")(
        test("a custom mapping refuses both modes") {
          for {
            _        <- reset
            date     <- lastModificationDate
            before   <- datasetState
            foldDry  <- lift(customNote, LiftModeDto.Fold, date, dryRun = true).flatMap(_.assert200)
            repDry   <- lift(customNote, LiftModeDto.Reparent, date, dryRun = true).flatMap(_.assert200)
            foldReal <- lift(customNote, LiftModeDto.Fold, date, dryRun = false)
            repReal  <- lift(customNote, LiftModeDto.Reparent, date, dryRun = false)
            after    <- datasetState
            loads    <- ontologiesLoad
          } yield assertTrue(
            loads.isRight,
            refusalOf(foldDry).contains("custom standoff mapping"),
            refusalOf(repDry).contains("custom standoff mapping"),
            foldReal.code == StatusCode.BadRequest,
            repReal.code == StatusCode.BadRequest,
            before == after,
          )
        },
        test("a property that does not take text refuses both modes") {
          for {
            _        <- reset
            date     <- lastModificationDate
            before   <- datasetState
            foldDry  <- lift(countProp, LiftModeDto.Fold, date, dryRun = true).flatMap(_.assert200)
            foldReal <- lift(countProp, LiftModeDto.Fold, date, dryRun = false)
            repReal  <- lift(countProp, LiftModeDto.Reparent, date, dryRun = false)
            after    <- datasetState
            loads    <- ontologiesLoad
          } yield assertTrue(
            loads.isRight,
            refusalOf(foldDry).contains("does not take text values"),
            foldReal.code == StatusCode.BadRequest,
            repReal.code == StatusCode.BadRequest,
            before == after,
          )
        },
        test("a re-parent is refused while a resource already has a direct description") {
          for {
            _      <- reset
            date   <- lastModificationDate
            before <- datasetState
            dry    <- lift(plainNote, LiftModeDto.Reparent, date, dryRun = true).flatMap(_.assert200)
            real   <- lift(plainNote, LiftModeDto.Reparent, date, dryRun = false)
            after  <- datasetState
            loads  <- ontologiesLoad
          } yield assertTrue(
            loads.isRight,
            refusalOf(dry).contains(plainPage2),
            real.code == StatusCode.BadRequest,
            before == after,
          )
        },
      ),
    )
}
