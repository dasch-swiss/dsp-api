/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.resources

import org.junit.runner.RunWith
import sttp.client4.*
import sttp.model.StatusCode
import zio.*
import zio.json.ast.Json
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.e2ez.LinkTestSupport.*
import org.knora.webapi.e2ez.ValueHasXmlTestSupport.*
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.testservices.RequestsUpdates.addVersionQueryParam
import org.knora.webapi.testservices.TestApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class EraseResourceLinksE2ESpec extends E2EZSpec {

  override def rdfDataObjects: List[RdfDataObject] = anythingRdfOntologyAndData

  private def readVersion(resource: String, version: String) =
    TestApiClient.getJsonLd(uri"/v2/resources/$resource", Some(rootUser), addVersionQueryParam(version))

  private def read(resource: String) = TestApiClient.getJsonLd(uri"/v2/resources/$resource", rootUser)

  private def textWithLink(target: String) = xmlDoc(s"""<p>see <a class="salsah-link" href="$target">this</a></p>""")

  override val e2eSpec: Spec[env, Any] = suite("POST /v2/resources/erase and the links to the erased resource")(
    test("erases a deleted link with all its versions, and no other link") {
      for {
        source      <- createThing()
        erased      <- createThing()
        kept        <- createThing()
        link        <- createLink(source, erased)
        edited      <- editLink(source, link, erased, "edited")
        linkedSince <- creationDateOf(edited)
        _           <- deleteLink(source, edited)
        otherLink   <- createLink(source, kept)
        otherEdited <- editLink(source, otherLink, kept, "edited")
        before      <- linkValuesTo(erased)
        _           <- eraseThing(erased)
        after       <- linkValuesTo(erased)
        otherAfter  <- linkValuesTo(kept)
        oldVersion  <- readVersion(source, linkedSince)
        current     <- read(source)
      } yield assertTrue(
        before.size == 3,
        after.isEmpty,
        otherAfter == Set(otherLink, otherEdited),
        oldVersion.code == StatusCode.Ok,
        !oldVersion.body.merge.contains(erased),
        current.code == StatusCode.Ok,
        current.body.merge.contains(kept),
      )
    },
    test("leaves no triple that mentions a link value that was erased") {
      for {
        source   <- createThing()
        erased   <- createThing()
        link     <- createLink(source, erased)
        _        <- deleteLink(source, link)
        links    <- linkValuesTo(erased)
        _        <- eraseThing(erased)
        mentions <- ZIO.foreach(erased +: links.toList)(mentionedAnywhere)
      } yield assertTrue(links.size == 2, mentions.forall(_ == false))
    },
    test("erases a link of a deleted resource together with its direct link") {
      for {
        source   <- createThing()
        erased   <- createThing()
        _        <- createLink(source, erased)
        _        <- deleteThing(source)
        _        <- eraseThing(erased)
        links    <- linkValuesTo(erased)
        mentions <- mentionedAnywhere(erased)
        response <- read(source)
      } yield assertTrue(links.isEmpty, !mentions, response.code == StatusCode.Ok)
    },
    test("erases the direct link of a deleted resource when the link value names another property") {
      for {
        source   <- createThing()
        erased   <- createThing()
        link     <- createLink(source, erased)
        _        <- describeWithOtherProperty(link)
        _        <- deleteThing(source)
        _        <- eraseThing(erased)
        links    <- linkValuesTo(erased)
        mentions <- mentionedAnywhere(erased)
      } yield assertTrue(links.isEmpty, !mentions)
    },
    test("refuses to erase while a resource still links to it, and keeps the deleted links") {
      for {
        source     <- createThing()
        other      <- createThing()
        target     <- createThing()
        link       <- createLink(source, target)
        _          <- deleteLink(source, link)
        _          <- createLink(other, target)
        before     <- linkValuesTo(target)
        response   <- requestErasure(target)
        after      <- linkValuesTo(target)
        stillThere <- read(target)
      } yield assertTrue(
        response.code == StatusCode.BadRequest,
        before.size == 3,
        after == before,
        stillThere.code == StatusCode.Ok,
      )
    },
    test("erases the link that a text made, and keeps the older version of the text readable") {
      for {
        erased     <- createThing()
        source     <- createResourceWithText(textWithLink(erased), StandoffMappingIri.StandardMapping)
        withLink   <- currentValueOf(source)
        linkedAt   <- creationDateOf(withLink)
        _          <- updateText(source, withLink, xmlDoc("<p>no link</p>"), StandoffMappingIri.StandardMapping)
        _          <- eraseThing(erased)
        links      <- linkValuesTo(erased)
        oldText    <- servedXml(source, Some(linkedAt))
        consistent <- refCountsConsistent(source)
      } yield assertTrue(links.isEmpty, oldText.contains(erased)) && consistent
    },
    test("erases the link that the text of a deleted resource made, and the reference count check stays silent") {
      for {
        erased     <- createThing()
        source     <- createResourceWithText(textWithLink(erased), StandoffMappingIri.StandardMapping)
        _          <- deleteThing(source)
        _          <- eraseThing(erased)
        links      <- linkValuesTo(erased)
        consistent <- refCountsConsistent(source)
      } yield assertTrue(links.isEmpty) && consistent
    },
    test("keeps a resource readable whose deleted region preview shows an erased region") {
      val host    = "http://rdfh.ch/0001/55UrkgTKR2SEQgnsLWI9mg"
      val preview = s"$host/values/Hn3kAqXyTbiB1RkF0r5Q7w"
      val region  = "http://rdfh.ch/0001/A5NfXW4QRxOnBPULCTvH5w"
      for {
        shownAt <- creationDateOf(preview)
        _       <- deleteValue(
               host,
               "anything:hasRegionPreview",
               Json.Obj("@id" -> Json.Str(preview), "@type" -> Json.Str("knora-api:RegionPreviewValue")),
             )
        _       <- eraseResource(region, "knora-api:Region")
        current <- read(host)
        old     <- readVersion(host, shownAt)
      } yield assertTrue(current.code == StatusCode.Ok, old.code == StatusCode.Ok)
    },
  )
}
