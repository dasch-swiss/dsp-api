/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.admin

import org.junit.runner.RunWith
import sttp.client4.*
import sttp.model.*
import zio.*
import zio.json.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.admin.responder.groupsmessages.*
import org.knora.webapi.messages.admin.responder.permissionsmessages.CreateAdministrativePermissionAPIRequestADM
import org.knora.webapi.messages.admin.responder.permissionsmessages.PermissionADM
import org.knora.webapi.messages.admin.responder.usersmessages.GroupMembersGetResponseADM
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.util.rdf.JsonLDKeywords
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.admin.domain.model.*
import org.knora.webapi.slice.api.admin.GroupsRequests.*
import org.knora.webapi.slice.common.domain.LanguageCode.EN
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.TestAdminApiClient
import org.knora.webapi.testservices.TestApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class AdminGroupsEndpointsSpec extends E2EZSpec {

  override val rdfDataObjects: List[RdfDataObject] = List(
    RdfDataObject(
      path = "test_data/project_ontologies/anything-onto.ttl",
      name = "http://www.knora.org/ontology/0001/anything",
    ),
  )

  private val customGroupIri = GroupIri.makeNew(imagesProject.shortcode)

  private final case class GroupAccess(read: StatusCode, create: StatusCode, isMember: Boolean)

  private def createThing(user: User, permissions: String) =
    TestApiClient.postJsonLdDocument(
      uri"/v2/resources",
      s"""{
         |  "@type" : "anything:Thing",
         |  "knora-api:attachedToProject" : { "@id" : "$anythingProjectIri" },
         |  "knora-api:hasPermissions" : "$permissions",
         |  "rdfs:label" : "a thing for the groups spec",
         |  "@context" : {
         |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
         |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
         |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
         |  }
         |}""".stripMargin,
      user,
    )

  private def accessOfNormalUser(resource: String, group: GroupIri) =
    for {
      read    <- TestApiClient.getJsonLd(uri"/v2/resources/$resource", normalUser)
      created <- createThing(normalUser, permissions = "CR knora-admin:Creator")
      groups  <- TestAdminApiClient.getUserGroupMemberships(normalUser.userIri, rootUser).flatMap(_.assert200)
    } yield GroupAccess(read.code, created.code, groups.groups.map(_.groupIri).contains(group))

  private def setStatus(group: GroupIri, status: GroupStatus) =
    TestApiClient
      .putJson[GroupGetResponseADM, GroupUpdateRequest](
        uri"/admin/groups/$group",
        GroupUpdateRequest(status = Some(status)),
        rootUser,
      )
      .flatMap(_.assert200)

  val e2eSpec = suite("The Groups Route ('admin/groups')")(
    suite("used to query for group information")(
      test("return all groups") {
        TestApiClient
          .getJson[GroupsGetResponseADM](uri"/admin/groups", imagesUser01)
          .map(response => assertTrue(response.code == StatusCode.Ok))
      },
      test("return the group's information") {
        TestApiClient
          .getJson[GroupGetResponseADM](uri"/admin/groups/${imagesReviewerGroup.id}", imagesUser01)
          .map(response => assertTrue(response.code == StatusCode.Ok))
      },
    ),
    suite("given a custom Iri")(
      test("create a group with the provided custom IRI ") {
        val createRequest = GroupCreateRequest(
          Some(customGroupIri),
          GroupName.unsafeFrom("NewGroupWithCustomIri"),
          GroupDescriptions.unsafeFrom(Seq(StringLiteralV2.from("A new group with a custom Iri", EN))),
          imagesProjectIri,
          GroupStatus.active,
          GroupSelfJoin.disabled,
        )
        TestApiClient
          .postJson[GroupGetResponseADM, GroupCreateRequest](
            uri"/admin/groups",
            createRequest,
            imagesUser01,
          )
          .flatMap(_.assert200)
          .map(response => assertTrue(response.group.groupIri == customGroupIri))
      },
      test("return 'BadRequest' if the supplied IRI for the group is not unique") {
        val createRequest = GroupCreateRequest(
          Some(customGroupIri),
          GroupName.unsafeFrom("NewGroupWithDuplicateCustomIri"),
          GroupDescriptions.unsafeFrom(Seq(StringLiteralV2.from("A new group with a duplicate custom Iri", EN))),
          imagesProjectIri,
          GroupStatus.active,
          GroupSelfJoin.disabled,
        )
        TestApiClient
          .postJson[GroupGetResponseADM, GroupCreateRequest](
            uri"/admin/groups",
            createRequest,
            imagesUser01,
          )
          .map(response =>
            assertTrue(
              response.code == StatusCode.BadRequest,
              response.body == Left(s"""{"message":"IRI: '$customGroupIri' already exists, try another one."}"""),
            ),
          )
      },
    ),
    suite("used to modify group information")(
      test("CREATE a new group") {
        val createRequest = GroupCreateRequest(
          None,
          GroupName.unsafeFrom("NewGroup"),
          GroupDescriptions.unsafeFrom(Seq(StringLiteralV2.from("NewGroupDescription", EN))),
          imagesProjectIri,
          GroupStatus.active,
          GroupSelfJoin.disabled,
        )
        TestApiClient
          .postJson[GroupGetResponseADM, GroupCreateRequest](
            uri"/admin/groups",
            createRequest,
            imagesUser01,
          )
          .flatMap(_.assert200)
          .map(response =>
            assertTrue(
              response.group.name == "NewGroup",
              response.group.descriptions == Seq(StringLiteralV2.from("NewGroupDescription", EN)),
              response.group.project.contains(imagesProjectExternal),
              response.group.status,
              !response.group.selfjoin,
            ),
          )
      },
      test("UPDATE a group") {
        val updateRequest = GroupUpdateRequest(
          name = Some(GroupName.unsafeFrom("UpdatedGroupName")),
          descriptions = Some(GroupDescriptions.unsafeFrom(Seq(StringLiteralV2.from("UpdatedGroupDescription", EN)))),
        )
        TestApiClient
          .putJson[GroupGetResponseADM, GroupUpdateRequest](
            uri"/admin/groups/${imagesReviewerGroup.id}",
            updateRequest,
            imagesUser01,
          )
          .flatMap(_.assert200)
          .map(response =>
            assertTrue(
              response.group.name == "UpdatedGroupName",
              response.group.descriptions == Seq(StringLiteralV2.from("UpdatedGroupDescription", EN)),
              response.group.project.contains(imagesProjectExternal),
              response.group.status,
              !response.group.selfjoin,
            ),
          )
      },
      test("DELETE a group") {
        TestApiClient
          .deleteJson[GroupGetResponseADM](uri"/admin/groups/${imagesReviewerGroup.id}", imagesUser01)
          .flatMap(_.assert200)
          .map(response =>
            assertTrue(
              response.group.name == "UpdatedGroupName",
              response.group.descriptions == Seq(StringLiteralV2.from("UpdatedGroupDescription", EN)),
              response.group.project.contains(imagesProjectExternal),
              !response.group.status,
              !response.group.selfjoin,
            ),
          )
      },
      test("CHANGE status of a group") {
        val updateRequest = GroupStatusUpdateRequest(GroupStatus.active)
        TestApiClient
          .putJson[GroupGetResponseADM, GroupStatusUpdateRequest](
            uri"/admin/groups/${imagesReviewerGroup.id}/status",
            updateRequest,
            imagesUser01,
          )
          .flatMap(_.assert200)
          .map(response =>
            assertTrue(
              response.group.name == "UpdatedGroupName",
              response.group.descriptions == Seq(StringLiteralV2.from("UpdatedGroupDescription", EN)),
              response.group.project.contains(imagesProjectExternal),
              response.group.status,
              !response.group.selfjoin,
            ),
          )
      },
    ),
    suite("used to deactivate and reactivate a group")(
      test("give its members rights only while it is active, and keep them as members") {
        for {
          group <- TestApiClient
                     .postJson[GroupGetResponseADM, GroupCreateRequest](
                       uri"/admin/groups",
                       GroupCreateRequest(
                         None,
                         GroupName.unsafeFrom("GroupToDeactivate"),
                         GroupDescriptions.unsafeFrom(Seq(StringLiteralV2.from("A group to deactivate", EN))),
                         anythingProjectIri,
                         GroupStatus.active,
                         GroupSelfJoin.disabled,
                       ),
                       rootUser,
                     )
                     .flatMap(_.assert200)
                     .map(_.group.groupIri)
          _ <- TestAdminApiClient
                 .createAdministrativePermission(
                   CreateAdministrativePermissionAPIRequestADM(
                     forProject = anythingProjectIri,
                     forGroup = group,
                     hasPermissions = Set(PermissionADM.from(Permission.Administrative.ProjectResourceCreateAll)),
                   ),
                   rootUser,
                 )
                 .flatMap(_.assert200)
          _        <- TestAdminApiClient.addUserToGroup(normalUser.userIri, group, rootUser).flatMap(_.assert200)
          resource <-
            createThing(rootUser, permissions = s"V ${group.value}")
              .flatMap(_.assert200)
              .flatMap(doc => ZIO.fromEither(doc.body.getRequiredString(JsonLDKeywords.ID)).mapError(Exception(_)))

          active      <- accessOfNormalUser(resource, group)
          _           <- setStatus(group, GroupStatus.inactive)
          deactivated <- accessOfNormalUser(resource, group)
          _           <- setStatus(group, GroupStatus.active)
          reactivated <- accessOfNormalUser(resource, group)
        } yield assertTrue(
          active == GroupAccess(read = StatusCode.Ok, create = StatusCode.Ok, isMember = true),
          deactivated == GroupAccess(read = StatusCode.Forbidden, create = StatusCode.Forbidden, isMember = true),
          reactivated == active,
        )
      },
    ),
    suite("used to query members")(
      test("return all members of a group") {
        TestApiClient
          .getJson[GroupMembersGetResponseADM](uri"/admin/groups/${imagesReviewerGroup.id}/members", imagesUser01)
          .map(response => assertTrue(response.code == StatusCode.Ok))
      },
    ),
  )
}
