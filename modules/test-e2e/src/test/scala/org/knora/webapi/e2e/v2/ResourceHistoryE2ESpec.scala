/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.e2e.v2

import org.junit.runner.RunWith
import sttp.client4.*
import zio.*
import zio.json.ast.Json
import zio.test.*

import java.time.Instant

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.e2ez.ValueHasXmlTestSupport.*
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex as KA
import org.knora.webapi.messages.util.rdf.JsonLDKeywords
import org.knora.webapi.messages.util.rdf.JsonLDObject
import org.knora.webapi.messages.v2.responder.resourcemessages.ResourceHistoryEntry
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.testservices.RequestsUpdates.addVersionQueryParam
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.TestApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class ResourceHistoryE2ESpec extends E2EZSpec {

  private val linkValueProperty = "anything:hasOtherThingValue"
  private val integerProperty   = "anything:hasInteger"

  private def valueRequest(resource: String, property: String, value: (String, Json)*): String =
    Json
      .Obj(
        "@id"      -> Json.Str(resource),
        "@type"    -> Json.Str("anything:Thing"),
        property   -> Json.Obj(value*),
        "@context" -> context,
      )
      .toString

  private def timestamp(instant: Instant): Json = Json.Obj(
    "@type"  -> Json.Str("http://www.w3.org/2001/XMLSchema#dateTimeStamp"),
    "@value" -> Json.Str(instant.toString),
  )

  private def linkContent(target: String): Seq[(String, Json)] = Seq(
    "@type"                           -> Json.Str("knora-api:LinkValue"),
    "knora-api:linkValueHasTargetIri" -> Json.Obj("@id" -> Json.Str(target)),
  )

  private def createLink(source: String, target: String, user: User) =
    TestApiClient
      .postJsonLdDocument(uri"/v2/values", valueRequest(source, linkValueProperty, linkContent(target)*), user)
      .flatMap(_.assert200)
      .flatMap(iriOf)

  private def commentOnLink(source: String, link: String, target: String, user: User) = {
    val edited = linkContent(target) ++ Seq(
      "@id"                       -> Json.Str(link),
      "knora-api:valueHasComment" -> Json.Str("edited"),
    )
    TestApiClient
      .putJsonLdDocument(uri"/v2/values", valueRequest(source, linkValueProperty, edited*), user)
      .flatMap(_.assert200)
      .flatMap(iriOf)
  }

  private def createInteger(resource: String, createdAt: Instant, user: User) = {
    val value = Seq(
      "@type"                       -> Json.Str("knora-api:IntValue"),
      "knora-api:intValueAsInt"     -> Json.Num(1),
      "knora-api:valueCreationDate" -> timestamp(createdAt),
    )
    TestApiClient
      .postJsonLdDocument(uri"/v2/values", valueRequest(resource, integerProperty, value*), user)
      .flatMap(_.assert200)
      .flatMap(iriOf)
  }

  private def delete(resource: String, property: String, valueType: String, value: String, at: Instant, user: User) = {
    val body = valueRequest(
      resource,
      property,
      "@id"                  -> Json.Str(value),
      "@type"                -> Json.Str(valueType),
      "knora-api:deleteDate" -> timestamp(at),
    )
    TestApiClient.postJsonLd(uri"/v2/values/delete", body, user).flatMap(_.assert200).unit
  }

  private def deleteLink(source: String, link: String, at: Instant, user: User) =
    delete(source, linkValueProperty, "knora-api:LinkValue", link, at, user)

  private def deleteInteger(resource: String, value: String, at: Instant, user: User) =
    delete(resource, integerProperty, "knora-api:IntValue", value, at, user)

  private def historyOf(resource: String): RIO[TestApiClient, List[ResourceHistoryEntry]] =
    for {
      doc     <- TestApiClient.getJsonLdDocument(uri"/v2/resources/history/$resource", rootUser).flatMap(_.assert200)
      entries <- parsed(doc.body.getRequiredArray(JsonLDKeywords.GRAPH))
      history <- ZIO.foreach(entries.value.toList) {
                   case entry: JsonLDObject =>
                     for {
                       date   <- parsed(entry.getRequiredObject(KA.VersionDate).flatMap(_.getRequiredString("@value")))
                       author <- parsed(entry.getRequiredObject(KA.Author).flatMap(_.getRequiredString("@id")))
                     } yield ResourceHistoryEntry(Instant.parse(date), author)
                   case other => ZIO.fail(new RuntimeException(s"not a history entry: $other"))
                 }
    } yield history

  private def parsed[A](result: Either[String, A]): Task[A] =
    ZIO.fromEither(result).mapError(new RuntimeException(_))

  private def linkIsDeletedAt(resource: String, version: Instant): RIO[TestApiClient, Boolean] =
    for {
      doc <- TestApiClient
               .getJsonLdDocument(uri"/v2/resources/$resource", rootUser, addVersionQueryParam(version.toString))
               .flatMap(_.assert200)
      link      <- parsed(doc.body.getRequiredObject(s"${anythingOnto}hasOtherThingValue"))
      isDeleted <- parsed(link.getBoolean(KA.IsDeleted))
    } yield isDeleted.contains(true)

  private def authorsAt(history: List[ResourceHistoryEntry], instant: Instant): List[String] =
    history.filter(_.versionDate == instant).map(_.author)

  override def e2eSpec = suite("GET /v2/resources/history/{resourceIri}")(
    test("lists the deletion of another person's link once, for the person who deleted it") {
      for {
        target    <- createThing()
        source    <- createThing()
        link      <- createLink(source, target, anythingUser1)
        deletedAt <- Clock.instant
        _         <- deleteLink(source, link, deletedAt, anythingAdminUser)
        history   <- historyOf(source)
        before    <- linkIsDeletedAt(source, history(1).versionDate)
        after     <- linkIsDeletedAt(source, history.head.versionDate)
      } yield assertTrue(
        history.head == ResourceHistoryEntry(deletedAt, anythingAdminUser.id),
        history.map(_.author) == List(anythingAdminUser.id, anythingUser1.id, anythingUser1.id),
        !before,
        after,
      )
    },
    test("lists the deletion of a link by its creator once") {
      for {
        target    <- createThing()
        source    <- createThing()
        link      <- createLink(source, target, anythingUser1)
        deletedAt <- Clock.instant
        _         <- deleteLink(source, link, deletedAt, anythingUser1)
        history   <- historyOf(source)
      } yield assertTrue(
        history.head == ResourceHistoryEntry(deletedAt, anythingUser1.id),
        history.map(_.author) == List.fill(3)(anythingUser1.id),
      )
    },
    test("keeps the creation and the edit of a link that a third person deleted") {
      for {
        target    <- createThing()
        source    <- createThing()
        link      <- createLink(source, target, anythingUser1)
        edited    <- commentOnLink(source, link, target, anythingAdminUser)
        deletedAt <- Clock.instant
        _         <- deleteLink(source, edited, deletedAt, rootUser)
        history   <- historyOf(source)
      } yield assertTrue(
        history.head == ResourceHistoryEntry(deletedAt, rootUser.id),
        history.map(_.author) == List(rootUser.id, anythingAdminUser.id, anythingUser1.id, anythingUser1.id),
      )
    },
    test("lists the creation and the deletion of an ordinary value that another person deleted") {
      for {
        resource  <- createThing()
        createdAt <- Clock.instant
        value     <- createInteger(resource, createdAt, anythingUser1)
        deletedAt  = createdAt.plusSeconds(1)
        _         <- deleteInteger(resource, value, deletedAt, anythingAdminUser)
        history   <- historyOf(resource)
      } yield assertTrue(
        history.take(2) == List(
          ResourceHistoryEntry(deletedAt, anythingAdminUser.id),
          ResourceHistoryEntry(createdAt, anythingUser1.id),
        ),
        history.size == 3,
      )
    },
    test("lists both people when an ordinary value was created and deleted at the same instant") {
      for {
        resource <- createThing()
        instant  <- Clock.instant
        value    <- createInteger(resource, instant, anythingUser1)
        _        <- deleteInteger(resource, value, instant, anythingAdminUser)
        history  <- historyOf(resource)
      } yield assertTrue(
        authorsAt(history, instant).toSet == Set(anythingUser1.id, anythingAdminUser.id),
        history.size == 3,
      )
    },
    test("lists an edit that removes a link from a text once, for the person who edited the text") {
      for {
        target  <- createThing()
        linked   = xmlDoc(s"""<p><a class="salsah-link" href="$target">link</a></p>""")
        source  <- createResourceWithText(linked, StandoffMappingIri.StandardMapping)
        text    <- currentValueOf(source)
        edited  <- updateText(source, text, xmlDoc("<p>no link</p>"), StandoffMappingIri.StandardMapping)
        instant <- creationDateOf(edited).map(Instant.parse(_))
        history <- historyOf(source)
      } yield assertTrue(authorsAt(history, instant) == List(anythingUser1.id))
    },
  ) @@ TestAspect.withLiveClock
}
