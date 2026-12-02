/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import java.util.UUID

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.v2.responder.valuemessages.DeleteValueV2
import org.knora.webapi.sharedtestdata.SharedTestDataADM.rootUser
import org.knora.webapi.slice.admin.domain.model.Permission.ObjectAccess
import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.slice.resources.repo.PermissionSetTriples
import org.knora.webapi.slice.resources.repo.service.ResourceModel.ActiveResource
import org.knora.webapi.slice.resources.repo.service.ValueRepo
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select

/**
 * Writers that copy the permissions of a link value to its next version also copy the permission-set link, and
 * the link goes where the `knora-base:hasPermissions` literal goes.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetCopyWritesSpec extends E2EZSpec {
  import PermissionSetCopyWritesSpec.*

  override val e2eSpec: Spec[env, Any] = suite("PermissionSetCopyWritesSpec")(
    test("changing the target of a link keeps every literal linked and the superseded version has neither") {
      for {
        res      <- TestHelper.createResource
        target1  <- TestHelper.createResource
        target2  <- TestHelper.createResource
        v1       <- TestHelper.createLinkValue(res, target1)
        v2       <- TestHelper.updateLinkValue(v1, res, target2, "new target")
        oldLits  <- literalsOf(v1.iri.value)
        oldLinks <- linksOf(v1.iri.value)
        newLinks <- linksOf(v2.iri.value)
        ok       <- chainConsistent(res)
      } yield assertTrue(v1.iri != v2.iri, oldLits.isEmpty, oldLinks.isEmpty, newLinks.size == 1, ok)
    },
    test("deleting a link keeps every literal linked, including the deleted version") {
      for {
        res     <- TestHelper.createResource
        target  <- TestHelper.createResource
        v       <- TestHelper.createLinkValue(res, target)
        _       <- TestHelper.deleteLinkValue(v, res)
        ok      <- chainConsistent(res)
        objects <- chainOf(res)
      } yield assertTrue(ok, objects.size >= 2)
    },
    test("deleting a value keeps its literal and link") {
      for {
        res     <- TestHelper.createResource
        v       <- TestHelper.createIntegerValue(res)
        _       <- TestHelper.deleteIntegerValue(v, res)
        literal <- literalsOf(v.iri.value)
        links   <- linksOf(v.iri.value)
        ok      <- chainConsistent(res)
      } yield assertTrue(literal.size == 1, links.size == 1, ok)
    },
    test("deleting a text value with a standoff link keeps the new link value linked") {
      for {
        helper <- ZIO.service[TestHelper]
        res    <- TestHelper.createResource
        target <- TestHelper.createResource
        v      <- TestHelper.createTextValueWithStandoff(res, linkXml(target))
        delete  = DeleteValueV2(
                   res.iri,
                   res.resourceClassIri,
                   res.ontologyIri.makeProperty("hasText"),
                   v.iri,
                   v.valueClass.value.toSmartIri,
                   None,
                   None,
                   UUID.randomUUID(),
                 )
        _       <- helper.valuesResponder.deleteValueV2(delete, rootUser)
        ok      <- chainConsistent(res)
        objects <- chainOf(res)
      } yield assertTrue(ok, objects.size >= 2)
    },
  ).provideSomeAuto(TestHelper.layer, ValueRepo.layer)
}

object PermissionSetCopyWritesSpec {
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

  private def storedCanonical(set: String): RIO[TestHelper, String] =
    select(s"SELECT ?p ?o WHERE { GRAPH <${PermissionSetTriples.graph.value}> { <$set> ?p ?o } }").map(
      _.flatMap(row => tokenFor.get(row("p").stripPrefix(kb)).map(token => s"$token ${row("o")}")).sorted.mkString("\n"),
    )

  /** Every value of the resource, with all its previous versions. */
  private def chainOf(resource: ActiveResource): RIO[TestHelper, Set[String]] =
    select(
      s"""SELECT DISTINCT ?s WHERE {
         |  GRAPH ?g { <${resource.iri.value}> ?p ?v . ?v <${kb}previousValue>* ?s . ?s <${kb}isDeleted> ?d }
         |}""".stripMargin,
    ).map(_.map(_("s")).toSet)

  /** An object with a literal has exactly one link to a set granting the literal's grants; one without has no link. */
  private def consistent(subject: String): RIO[TestHelper, Boolean] =
    for {
      literals <- literalsOf(subject)
      links    <- linksOf(subject)
      expected <-
        ZIO.foreach(literals.headOption)(l => ZIO.fromEither(PermissionSet.from(l)).mapError(IllegalStateException(_)))
      stored <- ZIO.foreach(links.headOption)(storedCanonical)
    } yield
      if literals.isEmpty then links.isEmpty
      else
        literals.size == 1 && links.size == 1 &&
        expected.map(_.iri.value) == links.headOption &&
        expected.map(_.canonical) == stored

  private def chainConsistent(resource: ActiveResource): RIO[TestHelper, Boolean] =
    chainOf(resource).flatMap(ZIO.foreach(_)(consistent)).map(_.forall(identity))

  private def linkXml(target: ActiveResource): String =
    s"""<?xml version="1.0" encoding="UTF-8"?><text documentType="html">Link: <a class="salsah-link" href="${target.iri.value}">resource</a></text>"""
}
