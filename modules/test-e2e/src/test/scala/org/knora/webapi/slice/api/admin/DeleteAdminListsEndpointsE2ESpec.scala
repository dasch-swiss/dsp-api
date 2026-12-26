/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin

import org.junit.runner.RunWith
import sttp.client4.*
import sttp.model.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.admin.responder.listsmessages.*
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedListsTestDataADM
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListIri
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.TestApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class DeleteAdminListsEndpointsE2ESpec extends E2EZSpec {

  override val rdfDataObjects = List(
    RdfDataObject(
      path = "test_data/project_data/anything-data.ttl",
      name = "http://www.knora.org/data/0001/anything",
    ),
  )

  private val nodeWithTwoComments = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/testList02")

  private def deleteComments(nodeIri: ListIri, user: User) =
    TestApiClient.deleteJson[ListNodeCommentsDeleteResponseADM](uri"/admin/lists/comments/$nodeIri", user)

  private def hasComments(nodeIri: ListIri) =
    TestApiClient
      .getJson[ChildNodeInfoGetResponseADM](uri"/admin/lists/$nodeIri/info")
      .flatMap(_.assert200)
      .map(_.nodeinfo.hasComments)

  override val e2eSpec = suite("The admin lists route (/admin/lists)")(
    suite("deleting list items")(
      test("return forbidden exception when requesting user is not system or project admin") {
        val listIri = ListIri.unsafeFrom(SharedListsTestDataADM.otherTreeListInfo.id)
        TestApiClient
          .deleteJson[ListItemDeleteResponseADM](uri"/admin/lists/$listIri", anythingUser1)
          .map(response => assertTrue(response.code == StatusCode.Forbidden))
      },
      test("delete first of two child node and remaining child") {
        val deleteIri = "http://rdfh.ch/lists/0001/notUsedList0141"
        TestApiClient
          .deleteJson[ChildNodeDeleteResponseADM](uri"/admin/lists/$deleteIri", anythingAdminUser)
          .flatMap(_.assert200)
          .map(_.node)
          .map(node =>
            assertTrue(
              node.id == "http://rdfh.ch/lists/0001/notUsedList014",
              node.children.size == 1,
              node.children.head.id == "http://rdfh.ch/lists/0001/notUsedList0142",
              node.children.head.position == 0,
            ),
          )
      },
      test("delete a middle node and shift its siblings") {
        val listIri = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/notUsedList02")
        TestApiClient
          .deleteJson[ChildNodeDeleteResponseADM](uri"/admin/lists/$listIri", anythingAdminUser)
          .flatMap(_.assert200)
          .map(_.node)
          .map(node =>
            assertTrue(
              node.children.size == 2,
              node.children.last.id == "http://rdfh.ch/lists/0001/notUsedList03",
              node.children.last.position == 1,
              node.children.last.children.size == 1,
              node.children.head.children.size == 5,
            ),
          )
      },
      test("delete the single child of a node") {
        val listIri = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/notUsedList031")
        TestApiClient
          .deleteJson[ChildNodeDeleteResponseADM](uri"/admin/lists/$listIri", anythingAdminUser)
          .flatMap(_.assert200)
          .map(_.node)
          .map(node => assertTrue(node.id == "http://rdfh.ch/lists/0001/notUsedList03", node.children.isEmpty))
      },
      test("delete a list entirely with all its children") {
        val listIri         = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/notUsedList")
        val threeLevelsDown = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/notUsedList0142")
        def info            = TestApiClient.getJson[ChildNodeInfoGetResponseADM](uri"/admin/lists/$threeLevelsDown/info")
        for {
          before   <- info
          response <- TestApiClient
                        .deleteJson[ListDeleteResponseADM](uri"/admin/lists/$listIri", anythingAdminUser)
                        .flatMap(_.assert200)
          after <- info
        } yield assertTrue(before.code == StatusCode.Ok, response.deleted, after.code == StatusCode.NotFound)
      },
    ),
    suite("The admin lists candelete route (/admin/lists/candelete)")(
      suite("used to query if list can be deleted")(
        test("return positive response for unused list") {
          val unusedList = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/notUsedList")
          TestApiClient
            .getJson[CanDeleteListResponseADM](uri"/admin/lists/candelete/$unusedList", rootUser)
            .flatMap(_.assert200)
            .map(response => assertTrue(response.canDeleteList, response.listIri == unusedList))
        },
        test("return negative response for used list") {
          val usedList = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/treeList01")
          TestApiClient
            .getJson[CanDeleteListResponseADM](uri"/admin/lists/candelete/$usedList", rootUser)
            .flatMap(_.assert200)
            .map(response => assertTrue(!response.canDeleteList, response.listIri == usedList))
        },
        test("return negative response for a child node whose own child is used") {
          // treeList03 is used by no value, but its child treeList10 is.
          val nodeWithUsedChild = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/treeList03")
          TestApiClient
            .getJson[CanDeleteListResponseADM](uri"/admin/lists/candelete/$nodeWithUsedChild", rootUser)
            .flatMap(_.assert200)
            .map(response => assertTrue(!response.canDeleteList, response.listIri == nodeWithUsedChild))
        },
        test("return positive response for an unused child node of a used list") {
          val unusedChild = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/treeList11")
          TestApiClient
            .getJson[CanDeleteListResponseADM](uri"/admin/lists/candelete/$unusedChild", rootUser)
            .flatMap(_.assert200)
            .map(response => assertTrue(response.canDeleteList, response.listIri == unusedChild))
        },
      ),
      suite("The admin lists comments route (/admin/lists/comments)")(
        suite("deleting comments")(
          // The rejection tests need testList02's comments, so they must run before the project admin deletes them.
          test("return unauthorized for an anonymous user and keep the comments") {
            for {
              response <- TestApiClient.deleteJson[ListNodeCommentsDeleteResponseADM](
                            uri"/admin/lists/comments/$nodeWithTwoComments",
                          )
              commentsLeft <- hasComments(nodeWithTwoComments)
            } yield assertTrue(response.code == StatusCode.Unauthorized, commentsLeft)
          },
          test("return forbidden for a project member who is not project admin and keep the comments") {
            for {
              response     <- deleteComments(nodeWithTwoComments, anythingUser1)
              commentsLeft <- hasComments(nodeWithTwoComments)
            } yield assertTrue(response.code == StatusCode.Forbidden, commentsLeft)
          },
          test("return forbidden for the project admin of another project and keep the comments") {
            for {
              response     <- deleteComments(nodeWithTwoComments, incunabulaProjectAdminUser)
              commentsLeft <- hasComments(nodeWithTwoComments)
            } yield assertTrue(response.code == StatusCode.Forbidden, commentsLeft)
          },
          test("return bad request for a non-existent node before checking the role") {
            val missingNodeIri = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/doesNotExist")
            deleteComments(missingNodeIri, anythingUser1).map(response =>
              assertTrue(response.code == StatusCode.BadRequest),
            )
          },
          test("delete child node comments as project admin") {
            for {
              response     <- deleteComments(nodeWithTwoComments, anythingAdminUser).flatMap(_.assert200)
              commentsLeft <- hasComments(nodeWithTwoComments)
            } yield assertTrue(response.commentsDeleted, response.nodeIri == nodeWithTwoComments.value, !commentsLeft)
          },
          test("delete child node comments as system admin") {
            val childNodeIri = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/testList01")
            for {
              response     <- deleteComments(childNodeIri, rootUser).flatMap(_.assert200)
              commentsLeft <- hasComments(childNodeIri)
            } yield assertTrue(response.commentsDeleted, response.nodeIri == childNodeIri.value, !commentsLeft)
          },
          test("return exception for root node comments") {
            val childNodeIri = ListIri.unsafeFrom("http://rdfh.ch/lists/0001/testList")
            TestApiClient
              .deleteJson[ListNodeCommentsDeleteResponseADM](uri"/admin/lists/comments/$childNodeIri", rootUser)
              .map(response => assertTrue(response.code == StatusCode.BadRequest))
          },
        ),
      ),
    ),
  )
}
