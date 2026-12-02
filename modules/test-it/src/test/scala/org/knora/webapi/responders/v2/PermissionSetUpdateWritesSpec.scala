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
import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.slice.resources.repo.service.ValueRepo
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

/**
 * Updates of permissions, and links written from Scala, keep exactly one `knora-base:hasPermissionSet` link
 * whose set grants what the `knora-base:hasPermissions` literal says.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetUpdateWritesSpec extends E2EZSpec {
  import PermissionSetTestSupport.*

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
    test("changing the permissions of a value that has no link leaves exactly one link, to the new set") {
      for {
        helper   <- ZIO.service[TestHelper]
        res      <- TestHelper.createResource
        v        <- TestHelper.createIntegerValue(res)
        _        <- unlink(v.iri.value)
        unlinked <- linksOf(v.iri.value)
        request   = UpdateValuePermissionsV2(
                    resourceIri = res.iri,
                    resourceClassIri = res.resourceClassIri.toComplexSchema,
                    propertyIri = res.ontologyIri.makeProperty("hasInteger").toComplexSchema,
                    valueIri = v.iri,
                    valueType = KA.IntValue.toSmartIri,
                    permissions = newPermissions,
                  )
        _        <- helper.valuesResponder.updateValueV2(request, rootUser, java.util.UUID.randomUUID())
        links    <- linksOf(v.iri.value)
        linked   <- checkLinked(v.iri.value)
        newSetIri = PermissionSet.unsafeFrom(newPermissions).iri.value
      } yield assertTrue(unlinked.isEmpty, links == Set(newSetIri), linked)
    },
    test("changing the target of a link value that has no link links the deleted version and the new value") {
      for {
        res      <- TestHelper.createResource
        target1  <- TestHelper.createResource
        target2  <- TestHelper.createResource
        v1       <- TestHelper.createLinkValue(res, target1)
        _        <- unlink(v1.iri.value)
        v2       <- TestHelper.updateLinkValue(v1, res, target2, "new target")
        deleted  <- deletedVersionsOf(res)
        newLinks <- linksOf(v2.iri.value)
        ok       <- chainConsistent(res)
      } yield assertTrue(deleted.nonEmpty, newLinks.size == 1, ok)
    },
  ).provideSomeAuto(TestHelper.layer, ValueRepo.layer)

  /** Removes the permission-set link, as on a value written before permission sets existed. */
  private def unlink(subject: String): RIO[TestHelper, Unit] =
    ZIO
      .serviceWithZIO[TestHelper](
        _.triplestoreService.query(Update(s"DELETE WHERE { GRAPH ?g { <$subject> <${kb}hasPermissionSet> ?s } }")),
      )
      .unit
}
