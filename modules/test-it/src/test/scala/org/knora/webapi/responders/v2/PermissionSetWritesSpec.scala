/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import org.junit.runner.RunWith
import zio.*
import zio.json.ast.Json
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.sharedtestdata.SharedTestDataADM.rootUser
import org.knora.webapi.slice.admin.domain.model.Permission.ObjectAccess
import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.slice.resources.repo.PermissionSetTriples
import org.knora.webapi.slice.resources.repo.service.ResourceModel.ActiveResource
import org.knora.webapi.slice.resources.repo.service.ValueRepo
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select

/**
 * Objects written through the resource and value responders link to the permission set of their
 * `knora-base:hasPermissions` literal, and the set is stored in the permission sets graph.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetWritesSpec extends E2EZSpec {
  import PermissionSetWritesSpec.*

  override val e2eSpec: Spec[env, Any] = suite("PermissionSetWritesSpec")(
    test("a new resource, its value and its standoff link value each link to the set of their literal") {
      for {
        target  <- TestHelper.createResource
        created <- createResourceWithStandoffLink(target)
        subjects = List(created.iri, created.value, created.standoffLinkValue)
        checks  <- ZIO.foreach(subjects)(checkLinked)
      } yield assertTrue(checks == List(true, true, true))
    },
    test("the standoff link value of a new resource links to the set of CR SystemUser|V UnknownUser") {
      for {
        target   <- TestHelper.createResource
        resource <- createResourceWithStandoffLink(target)
        links    <- linksOf(resource.standoffLinkValue)
        expected  = PermissionSet.unsafeFrom("CR knora-admin:SystemUser|V knora-admin:UnknownUser").iri.value
      } yield assertTrue(links == Set(expected))
    },
    test("a new value version links to its set and the superseded version has neither literal nor link") {
      for {
        res        <- TestHelper.createResource
        v1         <- TestHelper.createIntegerValue(res)
        v1Linked   <- checkLinked(v1.iri.value)
        v2         <- TestHelper.updateIntegerValue(v1, res, 2)
        v2Linked   <- checkLinked(v2.iri.value)
        oldLiteral <- literalsOf(v1.iri.value)
        oldLinks   <- linksOf(v1.iri.value)
      } yield assertTrue(v1Linked, v2Linked, v1.iri != v2.iri, oldLiteral.isEmpty, oldLinks.isEmpty)
    },
    test("a standoff link value that is replaced by a new version loses its literal and link") {
      for {
        res       <- TestHelper.createResource
        target    <- TestHelper.createResource
        v1        <- TestHelper.createTextValueWithStandoff(res, linkXml(Some(target.iri.value)))
        first     <- standoffLinkValuesOf(res)
        v2        <- TestHelper.updateTextValueWithStandoff(v1, res, linkXml(None))
        second    <- standoffLinkValuesOf(res)
        oldLits   <- ZIO.foreach(first.toList)(literalsOf)
        oldLinks  <- ZIO.foreach(first.toList)(linksOf)
        newLinked <- ZIO.foreach(second.toList)(checkLinked)
      } yield assertTrue(
        v1.iri != v2.iri,
        first.size == 1,
        second.size == 1,
        first != second,
        oldLits.forall(_.isEmpty),
        oldLinks.forall(_.isEmpty),
        newLinked.forall(identity),
      )
    },
    test("two objects with the same grants share one set whose triples are stored once") {
      for {
        a        <- TestHelper.createResource
        b        <- TestHelper.createResource
        linksA   <- linksOf(a.iri.value)
        linksB   <- linksOf(b.iri.value)
        literalA <- literalsOf(a.iri.value)
        literalB <- literalsOf(b.iri.value)
        set      <- ZIO.fromOption(linksA.headOption).orElseFail(IllegalStateException("no link"))
        count    <- countTriplesOf(set)
        lines     = PermissionSet.unsafeFrom(literalA.head).canonical.split("\n").length
      } yield assertTrue(
        literalA == literalB,
        linksA.size == 1,
        linksA == linksB,
        // One rdf:type triple plus one triple per grant.
        count == lines + 1,
      )
    },
  ).provideSomeAuto(TestHelper.layer, ValueRepo.layer)
}

object PermissionSetWritesSpec {
  private val kb       = "http://www.knora.org/ontology/knora-base#"
  private val tokenFor = Map(
    "grantsViewRestricted" -> ObjectAccess.RestrictedView.token,
    "grantsView"           -> ObjectAccess.View.token,
    "grantsModify"         -> ObjectAccess.Modify.token,
    "grantsDelete"         -> ObjectAccess.Delete.token,
    "grantsChangeRights"   -> ObjectAccess.ChangeRights.token,
  )

  private def select(query: String): RIO[TestHelper, Seq[Map[String, String]]] =
    ZIO.serviceWithZIO[TestHelper](_.triplestoreService.query(Select(query))).map(_.results.bindings.map(_.rowMap))

  private def objectsOf(subject: String, predicate: String): RIO[TestHelper, Set[String]] =
    select(s"SELECT ?o WHERE { GRAPH ?g { <$subject> <$predicate> ?o } }").map(_.map(_("o")).toSet)

  private def literalsOf(subject: String): RIO[TestHelper, Set[String]] = objectsOf(subject, kb + "hasPermissions")

  private def linksOf(subject: String): RIO[TestHelper, Set[String]] = objectsOf(subject, kb + "hasPermissionSet")

  private def countTriplesOf(set: String): RIO[TestHelper, Int] =
    select(s"SELECT (COUNT(*) AS ?n) WHERE { GRAPH <${PermissionSetTriples.graph.value}> { <$set> ?p ?o } }")
      .map(_.head("n").toInt)

  /** The canonical grants read back from the stored triples of a set. */
  private def storedCanonical(set: String): RIO[TestHelper, String] =
    select(s"SELECT ?p ?o WHERE { GRAPH <${PermissionSetTriples.graph.value}> { <$set> ?p ?o } }").map(
      _.flatMap(row => tokenFor.get(row("p").stripPrefix(kb)).map(token => s"$token ${row("o")}")).sorted.mkString("\n"),
    )

  /** The object has one literal and one link, and the linked set stores exactly the grants of the literal. */
  private def checkLinked(subject: String): RIO[TestHelper, Boolean] =
    for {
      literals <- literalsOf(subject)
      links    <- linksOf(subject)
      expected <-
        ZIO.foreach(literals.headOption)(l => ZIO.fromEither(PermissionSet.from(l)).mapError(IllegalStateException(_)))
      stored <- ZIO.foreach(links.headOption)(storedCanonical)
    } yield literals.size == 1 && links.size == 1 &&
      expected.map(_.iri.value) == links.headOption &&
      expected.map(_.canonical) == stored

  private def standoffLinkValuesOf(resource: ActiveResource): RIO[TestHelper, Set[String]] =
    objectsOf(resource.iri.value, kb + "hasStandoffLinkToValue")

  private def linkXml(target: Option[String]): String = {
    val link = target.map(t => s"""<a class="salsah-link" href="$t">resource</a>""").getOrElse("")
    s"""<?xml version="1.0" encoding="UTF-8"?><text documentType="html">Link: $link</text>"""
  }

  final case class CreatedResource(iri: String, value: String, standoffLinkValue: String)

  /** Creates a resource whose text value carries a standoff link to `target`. */
  private def createResourceWithStandoffLink(target: ActiveResource): RIO[TestHelper, CreatedResource] =
    for {
      helper <- ZIO.service[TestHelper]
      jsonLd  = Json.Obj(
                 "@type"                       -> Json.Str(helper.ontologyIri.makeClass("Thing").toComplexSchema.toIri),
                 "knora-api:attachedToProject" -> Json.Obj("@id" -> Json.Str("http://rdfh.ch/projects/0001")),
                 "rdfs:label"                  -> Json.Str("permission set writes"),
                 "anything:hasText"            -> Json.Obj(
                   "@type"                         -> Json.Str("knora-api:TextValue"),
                   "knora-api:textValueAsXml"      -> Json.Str(linkXml(Some(target.iri.value))),
                   "knora-api:textValueHasMapping" -> Json.Obj(
                     "@id" -> Json.Str("http://rdfh.ch/standoff/mappings/StandardMapping"),
                   ),
                 ),
                 "@context" -> Json.Obj(
                   "knora-api" -> Json.Str("http://api.knora.org/ontology/knora-api/v2#"),
                   "rdfs"      -> Json.Str("http://www.w3.org/2000/01/rdf-schema#"),
                   "anything"  -> Json.Str(s"${helper.ontologyIri.toComplexSchema.toIri}#"),
                 ),
               )
      uuid    <- Random.nextUUID
      request <- helper.requestParser.createResourceRequestV2(jsonLd.toString, rootUser, uuid).mapError(Throwable(_))
      created <- helper.resourcesResponderV2.createResource(request).map(_.resources.head)
      res     <- helper.findActiveResource(created.resourceIri)
      links   <- objectsOf(res.iri.value, kb + "hasStandoffLinkToValue")
      values  <- objectsOf(res.iri.value, helper.ontologyIri.toString + "#hasText")
    } yield CreatedResource(res.iri.value, values.head, links.head)
}
