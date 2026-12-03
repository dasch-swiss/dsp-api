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
import org.knora.webapi.slice.resources.repo.service.ResourceModel.ActiveResource
import org.knora.webapi.slice.resources.repo.service.ValueRepo

/**
 * Writers that copy the permissions of a link value to its next version also copy the permission-set link, and
 * the link goes where the `knora-base:hasPermissions` literal goes.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetCopyWritesSpec extends E2EZSpec {
  import PermissionSetCopyWritesSpec.*
  import PermissionSetTestSupport.*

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
        deleted <- deletedVersionsOf(res)
      } yield assertTrue(ok, deleted.nonEmpty)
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
        deleted <- deletedVersionsOf(res)
      } yield assertTrue(ok, deleted.nonEmpty)
    },
  ).provideSomeAuto(TestHelper.layer, ValueRepo.layer)
}

object PermissionSetCopyWritesSpec {
  private def linkXml(target: ActiveResource): String =
    s"""<?xml version="1.0" encoding="UTF-8"?><text documentType="html">Link: <a class="salsah-link" href="${target.iri.value}">resource</a></text>"""
}
