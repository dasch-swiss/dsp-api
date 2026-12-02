/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex as KA
import org.knora.webapi.messages.v2.responder.resourcemessages.UpdateResourceMetadataRequestV2
import org.knora.webapi.messages.v2.responder.valuemessages.UpdateValuePermissionsV2
import org.knora.webapi.sharedtestdata.SharedTestDataADM.rootUser
import org.knora.webapi.slice.admin.domain.model.Permission.ObjectAccess
import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.slice.resources.repo.PermissionSetTriples
import org.knora.webapi.slice.resources.repo.service.ValueRepo
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select

/**
 * Updates of permissions, and links written from Scala, keep exactly one `knora-base:hasPermissionSet` link
 * whose set grants what the `knora-base:hasPermissions` literal says.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetUpdateWritesSpec extends E2EZSpec {
  import PermissionSetUpdateWritesSpec.*

  private val newPermissions = "CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser"

  override val e2eSpec: Spec[env, Any] = suite("PermissionSetUpdateWritesSpec")(
    test("changing the permissions of a value replaces its literal and its link in place") {
      for {
        helper   <- ZIO.service[TestHelper]
        res      <- TestHelper.createResource
        v        <- TestHelper.createIntegerValue(res)
        oldLinks <- linksOf(v.iri.value)
        request   = UpdateValuePermissionsV2(
                    resourceIri = res.iri,
                    resourceClassIri = res.resourceClassIri.toComplexSchema,
                    propertyIri = res.ontologyIri.makeProperty("hasInteger").toComplexSchema,
                    valueIri = v.iri,
                    valueType = KA.IntValue.toSmartIri,
                    permissions = newPermissions,
                  )
        response <- helper.valuesResponder.updateValueV2(request, rootUser, java.util.UUID.randomUUID())
        literals <- literalsOf(v.iri.value)
        links    <- linksOf(v.iri.value)
        linked   <- checkLinked(v.iri.value)
        newSetIri = PermissionSet.unsafeFrom(newPermissions).iri.value
      } yield assertTrue(
        response.valueIri == v.iri,
        literals == Set(newPermissions),
        links == Set(newSetIri),
        !oldLinks.contains(newSetIri),
        linked,
      )
    },
    test("changing the permissions of a resource replaces its literal and its link") {
      for {
        helper   <- ZIO.service[TestHelper]
        res      <- TestHelper.createResource
        oldLinks <- linksOf(res.iri.value)
        request   = UpdateResourceMetadataRequestV2(
                    resourceIri = res.iri,
                    resourceClassIri = res.resourceClassIri.toComplexSchema,
                    maybePermissions = Some(newPermissions),
                    requestingUser = rootUser,
                    apiRequestID = java.util.UUID.randomUUID(),
                  )
        _        <- helper.resourcesResponderV2.updateResourceMetadataV2(request)
        literals <- literalsOf(res.iri.value)
        links    <- linksOf(res.iri.value)
        linked   <- checkLinked(res.iri.value)
        newSetIri = PermissionSet.unsafeFrom(newPermissions).iri.value
      } yield assertTrue(
        literals == Set(newPermissions),
        links == Set(newSetIri),
        !oldLinks.contains(newSetIri),
        linked,
      )
    },
    test("changing only the label of a resource leaves its link untouched") {
      for {
        helper   <- ZIO.service[TestHelper]
        res      <- TestHelper.createResource
        oldLinks <- linksOf(res.iri.value)
        request   = UpdateResourceMetadataRequestV2(
                    resourceIri = res.iri,
                    resourceClassIri = res.resourceClassIri.toComplexSchema,
                    maybeLabel = Some("relabelled"),
                    requestingUser = rootUser,
                    apiRequestID = java.util.UUID.randomUUID(),
                  )
        _      <- helper.resourcesResponderV2.updateResourceMetadataV2(request)
        links  <- linksOf(res.iri.value)
        linked <- checkLinked(res.iri.value)
      } yield assertTrue(links == oldLinks, linked)
    },
    test("a link value created for a new link is linked to the set of its literal") {
      for {
        a      <- TestHelper.createResource
        b      <- TestHelper.createResource
        link   <- TestHelper.createLinkValue(a, b)
        linked <- checkLinked(link.iri.value)
      } yield assertTrue(linked)
    },
    test("a new version of a link value that changes its metadata is linked to the set of its literal") {
      for {
        a      <- TestHelper.createResource
        b      <- TestHelper.createResource
        v1     <- TestHelper.createLinkValue(a, b)
        v2     <- TestHelper.updateLinkValue(v1, a, b, "a comment")
        linked <- checkLinked(v2.iri.value)
      } yield assertTrue(v1.iri != v2.iri, linked)
    },
  ).provideSomeAuto(TestHelper.layer, ValueRepo.layer)
}

object PermissionSetUpdateWritesSpec {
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
}
