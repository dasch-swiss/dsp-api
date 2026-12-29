/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.values

import org.junit.runner.RunWith
import sttp.client4.*
import sttp.model.StatusCode
import zio.*
import zio.json.ast.Json
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.e2ez.ValueHasXmlTestSupport.*
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.ResponseOps.assert400
import org.knora.webapi.testservices.TestApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class LinksToDeletedResourcesE2ESpec extends E2EZSpec {

  override def rdfDataObjects: List[RdfDataObject] = anythingRdfOntologyAndData

  private final case class LinkKind(resourceClass: String, property: String)

  private val linkToThing  = LinkKind("anything:Thing", "anything:hasOtherThingValue")
  private val linkToAny    = LinkKind("knora-api:LinkObj", "knora-api:hasLinkToValue")
  private val textProperty = LinkKind("anything:Thing", "anything:hasText")
  private val secondText   = textProperty.copy(property = "anything:hasRichtext")

  private val onlyCreator = "CR knora-admin:Creator"

  private def ref(iri: String) = Json.Obj("@id" -> Json.Str(iri))

  private def link(target: String, fields: (String, Json)*) =
    Json.Obj(
      Chunk[(String, Json)](
        "@type"                           -> Json.Str("knora-api:LinkValue"),
        "knora-api:linkValueHasTargetIri" -> ref(target),
      ) ++ fields*,
    )

  private def text(targets: Seq[String], valueIri: Option[String] = None, words: String = "see") =
    textValueJson(
      xmlDoc(s"<p>$words ${targets.map(t => s"""<a class="salsah-link" href="$t">this</a>""").mkString(" ")}</p>"),
      StandoffMappingIri.StandardMapping,
      valueIri,
    )

  private def existing(valueIri: String, valueType: String, fields: (String, Json)*) =
    Json.Obj(
      Chunk[(String, Json)]("@id" -> Json.Str(valueIri), "@type" -> Json.Str(s"knora-api:$valueType")) ++ fields*,
    )

  private def id(valueIri: String): (String, Json) = "@id" -> Json.Str(valueIri)

  private def onResource(source: String, kind: LinkKind, value: Json) =
    Json
      .Obj(
        "@id"         -> Json.Str(source),
        "@type"       -> Json.Str(kind.resourceClass),
        kind.property -> value,
        "@context"    -> context,
      )
      .toString

  private def post(kind: LinkKind, value: Json) =
    TestApiClient.postJsonLdDocument(
      uri"/v2/resources",
      Json
        .Obj(
          "@type"                       -> Json.Str(kind.resourceClass),
          "knora-api:attachedToProject" -> ref(projectIri),
          "rdfs:label"                  -> Json.Str("a resource with a link"),
          kind.property                 -> value,
          "@context"                    -> context,
        )
        .toString,
      anythingUser1,
    )

  private def add(source: String, kind: LinkKind, value: Json) =
    TestApiClient.postJsonLdDocument(uri"/v2/values", onResource(source, kind, value), anythingUser1)

  private def change(source: String, kind: LinkKind, value: Json) =
    TestApiClient.putJsonLdDocument(uri"/v2/values", onResource(source, kind, value), anythingUser1)

  private def delete(source: String, kind: LinkKind, value: Json) =
    TestApiClient.postJsonLd(uri"/v2/values/delete", onResource(source, kind, value), anythingUser1)

  private def markDeleted(resource: String): RIO[TriplestoreService, Unit] =
    update(
      s"""PREFIX kb: <$kb>
         |DELETE { GRAPH <$dataGraph> { <$resource> kb:isDeleted false } }
         |INSERT { GRAPH <$dataGraph> { <$resource> kb:isDeleted true ; kb:deleteDate ?date ; kb:deletedBy <${rootUser.id}> } }
         |WHERE { BIND("2026-01-01T00:00:00Z"^^<http://www.w3.org/2001/XMLSchema#dateTime> AS ?date) }""".stripMargin,
    )

  private def linksOf(source: String): RIO[TriplestoreService, Map[String, Int]] =
    select(
      s"""PREFIX kb: <$kb>
         |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
         |SELECT ?target ?count WHERE { GRAPH <$dataGraph> {
         |  ?link rdf:subject <$source> ; rdf:predicate ?property ; rdf:object ?target ;
         |    kb:isDeleted false ; kb:valueHasRefCount ?count ; kb:valueHasUUID ?uuid .
         |  <$source> ?property ?target } }""".stripMargin,
    ).map(_.map(row => row.rowMap("target") -> row.rowMap("count").toInt).toMap)

  private def directlyLinked(source: String, target: String) =
    ask(s"ASK { GRAPH <$dataGraph> { <$source> ?property <$target> } }")

  private def addedTo(source: String, kind: LinkKind, value: Json) =
    add(source, kind, value).flatMap(_.assert200).flatMap(iriOf)

  private final case class Linked(source: String, value: String, deleted: String, kept: String)

  private def linkedToDeleted(kind: LinkKind, value: String => Json) =
    for {
      deleted <- createThing()
      kept    <- createThing()
      source  <- post(kind, value(kept)).flatMap(_.assert200).flatMap(iriOf)
      added   <- addedTo(source, kind, value(deleted))
      _       <- markDeleted(deleted)
    } yield Linked(source, added, deleted, kept)

  private def forBothLinkKinds[R](check: LinkKind => ZIO[R, Throwable, TestResult]) =
    ZIO.foreach(List(linkToThing, linkToAny))(check).map(_.reduce(_ && _))

  private val laterDeletedSuite = suite("a link whose target was deleted later")(
    test("stays when the text that has it is edited and keeps it") {
      for {
        l      <- linkedToDeleted(textProperty, t => text(Seq(t)))
        edited <- change(l.source, textProperty, text(Seq(l.deleted), Some(l.value), "changed"))
                    .flatMap(_.assert200)
                    .flatMap(iriOf)
        words      <- selectFirst(s"SELECT ?s WHERE { GRAPH <$dataGraph> { <$edited> <${kb}valueHasString> ?s } }", "s")
        links      <- linksOf(l.source)
        consistent <- refCountsConsistent(l.source)
      } yield assertTrue(words.exists(_.contains("changed")), links == Map(l.kept -> 1, l.deleted -> 1)) && consistent
    },
    test("is deleted") {
      forBothLinkKinds { kind =>
        for {
          l      <- linkedToDeleted(kind, link(_))
          _      <- delete(l.source, kind, existing(l.value, "LinkValue")).flatMap(_.assert200)
          links  <- linksOf(l.source)
          direct <- directlyLinked(l.source, l.deleted)
        } yield assertTrue(links == Map(l.kept -> 1), !direct)
      }
    },
    test("is deleted with the text that has it") {
      for {
        l      <- linkedToDeleted(textProperty, t => text(Seq(t)))
        _      <- delete(l.source, textProperty, existing(l.value, "TextValue")).flatMap(_.assert200)
        links  <- linksOf(l.source)
        direct <- directlyLinked(l.source, l.deleted)
      } yield assertTrue(links == Map(l.kept -> 1), !direct)
    },
  )

  private val newLinkSuite = suite("a new link to a deleted resource is refused, and nothing changes,")(
    test("when a link is created with a resource, added or changed") {
      forBothLinkKinds { kind =>
        for {
          deleted <- createThing()
          target  <- createThing()
          source  <- post(kind, link(target)).flatMap(_.assert200).flatMap(iriOf)
          value   <-
            addedTo(source, kind, link(deleted)).flatMap(v =>
              createThing().flatMap(t => change(source, kind, link(t, id(v))).flatMap(_.assert200).flatMap(iriOf)),
            )
          _        <- markDeleted(deleted)
          before   <- linksOf(source)
          messages <- ZIO.foreach(
                        List(
                          post(kind, link(deleted)),
                          add(source, kind, link(deleted)),
                          change(source, kind, link(deleted, id(value))),
                        ),
                      )(_.flatMap(_.assert400))
          after <- linksOf(source)
        } yield assertTrue(messages.forall(_.contains(s"<$deleted> has been deleted")), after == before)
      }
    },
    test("when a text with a link is created with a resource, added or changed") {
      for {
        deleted  <- createThing()
        target   <- createThing()
        source   <- post(textProperty, text(Seq(target))).flatMap(_.assert200).flatMap(iriOf)
        value    <- addedTo(source, secondText, text(Seq(target)))
        _        <- markDeleted(deleted)
        before   <- linksOf(source)
        messages <- ZIO.foreach(
                      List(
                        post(textProperty, text(Seq(target, deleted))),
                        add(source, textProperty, text(Seq(target, deleted))),
                        change(source, secondText, text(Seq(target, deleted), Some(value))),
                      ),
                    )(_.flatMap(_.assert400))
        after <- linksOf(source)
      } yield assertTrue(messages.forall(_.contains(s"<$deleted> has been deleted")), after == before)
    },
    test("also when another text of the resource already has the link") {
      for {
        target  <- createThing()
        source  <- createThing()
        _       <- addedTo(source, textProperty, text(Seq(target)))
        second  <- addedTo(source, secondText, text(Seq.empty))
        _       <- markDeleted(target)
        changed <- change(source, secondText, text(Seq(target), Some(second))).flatMap(_.assert400)
        added   <- add(source, textProperty, text(Seq(target))).flatMap(_.assert400)
        links   <- linksOf(source)
      } yield assertTrue(
        Seq(changed, added).forall(_.contains(s"<$target> has been deleted")),
        links == Map(target -> 1),
      )
    },
  )

  private def hide(resource: String) =
    TestApiClient
      .putJsonLd(
        uri"/v2/resources",
        Json
          .Obj(
            "@id"                      -> Json.Str(resource),
            "@type"                    -> Json.Str("anything:Thing"),
            "knora-api:hasPermissions" -> Json.Str(onlyCreator),
            "@context"                 -> context,
          )
          .toString,
        rootUser,
      )
      .flatMap(_.assert200)

  private def hiddenThing =
    TestApiClient
      .postJsonLdDocument(
        uri"/v2/resources",
        Json
          .Obj(
            "@type"                       -> Json.Str("anything:Thing"),
            "knora-api:attachedToProject" -> ref(projectIri),
            "rdfs:label"                  -> Json.Str("a resource that is hidden later"),
            "@context"                    -> context,
          )
          .toString,
        rootUser,
      )
      .flatMap(_.assert200)
      .flatMap(iriOf)

  private def answersForHidden(afterHiding: String => RIO[TestApiClient & TriplestoreService, Unit]) =
    for {
      hidden  <- hiddenThing
      source  <- createThing()
      empty   <- createThing()
      inText  <- addedTo(source, textProperty, text(Seq(hidden)))
      plain   <- addedTo(empty, textProperty, text(Seq.empty))
      _       <- hide(hidden)
      _       <- afterHiding(hidden)
      answers <- ZIO.foreach(
                   List(
                     "a new resource with the link" -> post(linkToThing, link(hidden)),
                     "a new resource with the text" -> post(textProperty, text(Seq(hidden))),
                     "a new link"                   -> add(empty, linkToThing, link(hidden)),
                     "a new text"                   -> add(empty, textProperty, text(Seq(hidden))),
                     "a new link in a text"         -> change(empty, textProperty, text(Seq(hidden), Some(plain))),
                     "a text that keeps the link"   -> change(source, textProperty, text(Seq(hidden), Some(inText))),
                   ),
                 ) { case (name, request) =>
                   request.map(r =>
                     (name, r.code, r.body.left.toOption.map(_.replace(hidden, "hidden").replace(source, "source"))),
                   )
                 }
    } yield answers

  private val hiddenSuite = suite("a deleted resource that the user may not see")(
    test("is treated like any other resource that the user may not see") {
      for {
        hidden  <- answersForHidden(_ => ZIO.unit)
        deleted <- answersForHidden(markDeleted)
      } yield assertTrue(deleted == hidden, hidden.forall(_._2 == StatusCode.Forbidden))
    },
  )

  override val e2eSpec: Spec[env, Any] =
    suite("links to deleted resources")(laterDeletedSuite, newLinkSuite, hiddenSuite)
}
