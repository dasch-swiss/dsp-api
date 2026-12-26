/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.admin

import org.junit.runner.RunWith
import zio.*
import zio.test.*
import zio.test.Assertion.*

import java.util.UUID

import dsp.errors.BadRequestException
import dsp.errors.DuplicateValueException
import dsp.errors.NotFoundException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.admin.responder.permissionsmessages.*
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.*
import org.knora.webapi.sharedtestdata.SharedPermissionsTestData.*
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.admin.domain.model.DefaultObjectAccessPermission
import org.knora.webapi.slice.admin.domain.model.DefaultObjectAccessPermission.DefaultObjectAccessPermissionPart
import org.knora.webapi.slice.admin.domain.model.DefaultObjectAccessPermission.ForWhat
import org.knora.webapi.slice.admin.domain.model.GroupIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.admin.domain.model.PermissionIri
import org.knora.webapi.slice.admin.domain.service.DefaultObjectAccessPermissionService
import org.knora.webapi.slice.admin.domain.service.KnoraGroupRepo
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.api.admin.PermissionEndpointsRequests.ChangeDoapRequest
import org.knora.webapi.slice.api.admin.service.PermissionRestService
import org.knora.webapi.slice.common.api.TestCandidates
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri

@RunWith(classOf[DspZTestJUnitRunner])
class PermissionsResponderSpec extends E2EZSpec {

  private val permissionResponder   = ZIO.serviceWithZIO[PermissionsResponder]
  private val permissionRestService = ZIO.serviceWithZIO[PermissionRestService]

  private def createAp(createRequest: CreateAdministrativePermissionAPIRequestADM, uuid: UUID) =
    projectOf(createRequest.forProject).flatMap(p =>
      permissionResponder(_.createAdministrativePermission(p, createRequest, uuid)),
    )

  private def createDoap(createRequest: CreateDefaultObjectAccessPermissionAPIRequestADM, uuid: UUID) =
    projectOf(createRequest.forProject).flatMap(p =>
      permissionResponder(_.createDefaultObjectAccessPermission(p, createRequest, uuid)),
    )

  private def projectOf(iri: ProjectIri) =
    ZIO.serviceWithZIO[KnoraProjectService](_.findById(iri).someOrFail(NotFoundException(s"Project $iri not found")))

  override val rdfDataObjects: List[RdfDataObject] =
    anythingRdfOntologyAndData ++ incunabulaRdfOntologyAndData :+
      RdfDataObject(
        path =
          "test_data/generated_test_data/responders.admin.PermissionsResponderADMSpec/additional_permissions-data.ttl",
        name = "http://www.knora.org/data/permissions",
      )

  val e2eSpec = suite("The PermissionsResponderADM")(
    suite("ask about administrative permissions")(
      test("return all Permission.Administrative for project") {
        for {
          result <- permissionResponder(_.getPermissionsApByProjectIri(imagesProjectIri))
        } yield assertTrue(
          result == AdministrativePermissionsForProjectGetResponseADM(
            Seq(perm002_a1, perm002_a3, perm002_a2),
          ),
        )
      },
      test("return Permission.Administrative for project and group") {
        for {
          result <- permissionRestService(
                      _.getPermissionsApByProjectAndGroupIri(TestCandidates.of(rootUser))(
                        imagesProjectIri,
                        KnoraGroupRepo.builtIn.ProjectMember.id,
                      ),
                    )
        } yield assertTrue(result == AdministrativePermissionGetResponseADM(perm002_a1))
      },
    ),
    suite("asked to create an administrative permission")(
      test(
        "fail and return a 'DuplicateValueException' when permission for project and group combination already exists",
      ) {
        assertZIO(
          createAp(
            CreateAdministrativePermissionAPIRequestADM(
              forProject = imagesProjectIri,
              forGroup = KnoraGroupRepo.builtIn.ProjectMember.id,
              hasPermissions = Set(PermissionADM.from(Permission.Administrative.ProjectResourceCreateAll)),
            ),
            UUID.randomUUID(),
          ).exit,
        )(
          fails(
            isSubtype[DuplicateValueException](
              hasMessage(
                equalTo(
                  s"An administrative permission for project: 'http://rdfh.ch/projects/00FF' and " +
                    s"group: 'http://www.knora.org/ontology/knora-admin#ProjectMember' combination already exists.",
                ),
              ),
            ),
          ),
        )
      },
      test("create and return an administrative permission with a custom IRI") {
        val customIri = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/0001/24RD7QcoTKqEJKrDBE885Q")
        for {
          actual <- createAp(
                      CreateAdministrativePermissionAPIRequestADM(
                        id = Some(customIri),
                        forProject = anythingProjectIri,
                        forGroup = thingSearcherGroup.groupIri,
                        hasPermissions = Set(PermissionADM.from(Permission.Administrative.ProjectResourceCreateAll)),
                      ),
                      UUID.randomUUID(),
                    )
        } yield assertTrue(
          actual.administrativePermission.iri == customIri,
          actual.administrativePermission.forProject == anythingProjectIri,
          actual.administrativePermission.forGroup == thingSearcherGroup.groupIri,
        )
      },
      test(
        "create and return an administrative permission even if a permission code given",
      ) {
        val customIri      = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/0001/0pd-VUDeShWNJ2Nq3fGGGQ")
        val hasPermissions = Set(
          PermissionADM(
            name = Permission.Administrative.ProjectResourceCreateRestricted.token,
            additionalInformation = Some("http://www.knora.org/ontology/0001/anything#Thing"),
            permissionCode = Some(8), // will be ignored
          ),
        )
        val expectedHasPermissions = Set(
          PermissionADM(
            name = "ProjectResourceCreateRestrictedPermission",
            additionalInformation = Some("http://www.knora.org/ontology/0001/anything#Thing"),
            None,
          ),
        )
        for {
          actual <- createAp(
                      CreateAdministrativePermissionAPIRequestADM(
                        id = Some(customIri),
                        forProject = anythingProjectIri,
                        forGroup = KnoraGroupRepo.builtIn.KnownUser.id,
                        hasPermissions = hasPermissions,
                      ),
                      UUID.randomUUID(),
                    )
        } yield assertTrue(
          actual.administrativePermission.iri == customIri,
          actual.administrativePermission.forGroup == KnoraGroupRepo.builtIn.KnownUser.id,
          actual.administrativePermission.forProject == anythingProjectIri,
          actual.administrativePermission.hasPermissions == expectedHasPermissions,
        )
      },
    ),
    suite("ask to query about default object access permissions")(
      test("return all DefaultObjectAccessPermissions for project") {
        for {
          actual <- permissionResponder(_.getPermissionsDaopByProjectIri(imagesProjectIri))
        } yield assert(actual.defaultObjectAccessPermissions)(
          hasSameElements(Seq(perm002_d2, perm0003_a4, perm002_d1)),
        )
      },
    ),
    suite("ask to create a default object access permission")(
      test("create a DefaultObjectAccessPermission for project and group") {
        for {
          actual <- createDoap(
                      CreateDefaultObjectAccessPermissionAPIRequestADM(
                        forProject = anythingProjectIri,
                        forGroup = Some(thingSearcherGroup.groupIri),
                        hasPermissions = Set(
                          PermissionADM
                            .from(Permission.ObjectAccess.RestrictedView, thingSearcherGroup.id),
                        ),
                      ),
                      UUID.randomUUID(),
                    )
        } yield assertTrue(
          actual.defaultObjectAccessPermission.forProject == anythingProjectIri,
          actual.defaultObjectAccessPermission.forGroup.contains(thingSearcherGroup.groupIri),
          actual.defaultObjectAccessPermission.hasPermissions.contains(
            PermissionADM.from(Permission.ObjectAccess.RestrictedView, thingSearcherGroup.id),
          ),
        )
      },
      test("create a DefaultObjectAccessPermission for project and group with custom IRI") {
        val customIri = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/0001/4PnSvolsTEa86KJ2EG76SQ")
        for {
          received <- createDoap(
                        createRequest = CreateDefaultObjectAccessPermissionAPIRequestADM(
                          id = Some(customIri),
                          forProject = anythingProjectIri,
                          forGroup = Some(KnoraGroupRepo.builtIn.UnknownUser.id),
                          hasPermissions = Set(
                            PermissionADM
                              .from(
                                Permission.ObjectAccess.RestrictedView,
                                KnoraGroupRepo.builtIn.UnknownUser.id.value,
                              ),
                          ),
                        ),
                        UUID.randomUUID(),
                      )
        } yield assertTrue(
          received.defaultObjectAccessPermission.iri == customIri,
          received.defaultObjectAccessPermission.forGroup.contains(KnoraGroupRepo.builtIn.UnknownUser.id),
          received.defaultObjectAccessPermission.forProject == anythingProjectIri,
          received.defaultObjectAccessPermission.hasPermissions
            .contains(
              PermissionADM.from(Permission.ObjectAccess.RestrictedView, KnoraGroupRepo.builtIn.UnknownUser.id.value),
            ),
        )
      },
      test("create a DefaultObjectAccessPermission for project and resource class") {
        for {
          actual <- createDoap(
                      CreateDefaultObjectAccessPermissionAPIRequestADM(
                        forProject = imagesProjectIri,
                        forResourceClass = Some(SharedOntologyTestDataADM.IMAGES_BILD_RESOURCE_CLASS),
                        hasPermissions = Set(
                          PermissionADM
                            .from(Permission.ObjectAccess.Modify, KnoraGroupRepo.builtIn.KnownUser.id.value),
                        ),
                      ),
                      UUID.randomUUID(),
                    )
        } yield assertTrue(
          actual.defaultObjectAccessPermission.forProject == imagesProjectIri,
          actual.defaultObjectAccessPermission.forResourceClass
            .contains(SharedOntologyTestDataADM.IMAGES_BILD_RESOURCE_CLASS),
          actual.defaultObjectAccessPermission.hasPermissions
            .contains(PermissionADM.from(Permission.ObjectAccess.Modify, KnoraGroupRepo.builtIn.KnownUser.id.value)),
        )
      },
      test("create a DefaultObjectAccessPermission for project and property") {
        for {
          actual <- createDoap(
                      CreateDefaultObjectAccessPermissionAPIRequestADM(
                        forProject = imagesProjectIri,
                        forProperty = Some(SharedOntologyTestDataADM.IMAGES_TITEL_PROPERTY),
                        hasPermissions = Set(
                          PermissionADM
                            .from(Permission.ObjectAccess.ChangeRights, KnoraGroupRepo.builtIn.Creator.id.value),
                        ),
                      ),
                      UUID.randomUUID(),
                    )
        } yield assertTrue(
          actual.defaultObjectAccessPermission.forProject == imagesProjectIri,
          actual.defaultObjectAccessPermission.forProperty.contains(SharedOntologyTestDataADM.IMAGES_TITEL_PROPERTY),
          actual.defaultObjectAccessPermission.hasPermissions.contains(
            PermissionADM.from(Permission.ObjectAccess.ChangeRights, KnoraGroupRepo.builtIn.Creator.id.value),
          ),
        )
      },
      test(
        "fail and return a 'DuplicateValueException' when a doap permission for project and group combination already exists",
      ) {
        assertZIO(
          createDoap(
            CreateDefaultObjectAccessPermissionAPIRequestADM(
              forProject = incunabulaProjectIri,
              forGroup = Some(KnoraGroupRepo.builtIn.ProjectMember.id),
              hasPermissions = Set(
                PermissionADM
                  .from(Permission.ObjectAccess.ChangeRights, KnoraGroupRepo.builtIn.ProjectMember.id.value),
              ),
            ),
            UUID.randomUUID(),
          ).exit,
        )(
          fails(
            isSubtype[DuplicateValueException](
              hasMessage(
                containsString(
                  s"A default object access permission for project: '$incunabulaProjectIri' and group: " +
                    s"'${KnoraGroupRepo.builtIn.ProjectMember.id.value}' combination already exists. " +
                    s"This permission currently has the scope " +
                    s"'CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser'. " +
                    s"Use its IRI http://rdfh.ch/permissions/00FF",
                ),
              ),
            ),
          ),
        )
      },
      test(
        "fail and return a 'DuplicateValueException' when a doap permission for project and resourceClass combination already exists",
      ) {
        assertZIO(
          createDoap(
            CreateDefaultObjectAccessPermissionAPIRequestADM(
              forProject = incunabulaProjectIri,
              forResourceClass = Some(SharedOntologyTestDataADM.INCUNABULA_BOOK_RESOURCE_CLASS),
              hasPermissions = Set(
                PermissionADM.from(Permission.ObjectAccess.ChangeRights, KnoraGroupRepo.builtIn.Creator.id.value),
                PermissionADM.from(Permission.ObjectAccess.Modify, KnoraGroupRepo.builtIn.ProjectMember.id.value),
              ),
            ),
            UUID.randomUUID(),
          ).exit,
        )(
          fails(
            isSubtype[DuplicateValueException](
              hasMessage(
                equalTo(
                  s"A default object access permission for project: '$incunabulaProjectIri' and resourceClass: " +
                    s"'${SharedOntologyTestDataADM.INCUNABULA_BOOK_RESOURCE_CLASS}' combination already exists. " +
                    s"This permission currently has the scope " +
                    s"'CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser'. " +
                    s"Use its IRI http://rdfh.ch/permissions/00FF/sdHG20U6RoiwSu8MeAT1vA to modify it, if necessary.",
                ),
              ),
            ),
          ),
        )
      },
      test(
        "fail and return a 'DuplicateValueException' when a doap permission for project and property combination already exists",
      ) {
        assertZIO(
          createDoap(
            CreateDefaultObjectAccessPermissionAPIRequestADM(
              forProject = incunabulaProjectIri,
              forProperty = Some(SharedOntologyTestDataADM.INCUNABULA_PartOf_Property),
              hasPermissions = Set(
                PermissionADM.from(Permission.ObjectAccess.Modify, KnoraGroupRepo.builtIn.KnownUser.id.value),
              ),
            ),
            UUID.randomUUID(),
          ).exit,
        )(
          fails(
            isSubtype[DuplicateValueException](
              hasMessage(
                equalTo(
                  s"A default object access permission for project: '$incunabulaProjectIri' and property: " +
                    s"'${SharedOntologyTestDataADM.INCUNABULA_PartOf_Property}' combination already exists. " +
                    s"This permission currently has the scope 'V knora-admin:KnownUser|RV knora-admin:UnknownUser'. " +
                    s"Use its IRI http://rdfh.ch/permissions/00FF/T12XnPXxQ42jBMIf6RK1pg to modify it, if necessary.",
                ),
              ),
            ),
          ),
        )
      },
      test(
        "fail and return a 'DuplicateValueException' when a doap permission for project, resource class, and property combination already exists",
      ) {
        assertZIO(
          createDoap(
            CreateDefaultObjectAccessPermissionAPIRequestADM(
              forProject = incunabulaProjectIri,
              forResourceClass = Some(SharedOntologyTestDataADM.INCUNABULA_PAGE_RESOURCE_CLASS),
              forProperty = Some(SharedOntologyTestDataADM.INCUNABULA_PartOf_Property),
              hasPermissions = Set(
                PermissionADM.from(Permission.ObjectAccess.ChangeRights, KnoraGroupRepo.builtIn.Creator.id.value),
                PermissionADM.from(Permission.ObjectAccess.Modify, KnoraGroupRepo.builtIn.ProjectMember.id.value),
              ),
            ),
            UUID.randomUUID(),
          ).exit,
        )(
          fails(
            isSubtype[DuplicateValueException](
              hasMessage(
                equalTo(
                  s"A default object access permission for project: '$incunabulaProjectIri' and resourceClass: " +
                    s"'${SharedOntologyTestDataADM.INCUNABULA_PAGE_RESOURCE_CLASS}' and property: " +
                    s"'${SharedOntologyTestDataADM.INCUNABULA_PartOf_Property}' combination already exists. " +
                    s"This permission currently has the scope 'M knora-admin:ProjectMember'. " +
                    s"Use its IRI http://rdfh.ch/permissions/00FF/5r5B_SJzTuCf8Hwj3MZmgw to modify it, if necessary.",
                ),
              ),
            ),
          ),
        )
      },
      test("create a DefaultObjectAccessPermission for project and property even if name of a permission was missing") {
        val hasPermissions = Set(
          PermissionADM(
            name = "",
            additionalInformation = Some(KnoraGroupRepo.builtIn.UnknownUser.id.value),
            permissionCode = Some(1),
          ),
        )
        for {
          actual <- createDoap(
                      CreateDefaultObjectAccessPermissionAPIRequestADM(
                        forProject = imagesProjectIri,
                        forGroup = Some(KnoraGroupRepo.builtIn.UnknownUser.id),
                        hasPermissions = hasPermissions,
                      ),
                      UUID.randomUUID(),
                    )
        } yield assertTrue(
          actual.defaultObjectAccessPermission.forProject == imagesProjectIri,
          actual.defaultObjectAccessPermission.forGroup.contains(KnoraGroupRepo.builtIn.UnknownUser.id),
          actual.defaultObjectAccessPermission.hasPermissions.contains(
            PermissionADM.from(Permission.ObjectAccess.RestrictedView, KnoraGroupRepo.builtIn.UnknownUser.id.value),
          ),
        )
      },
      test(
        "create a DefaultObjectAccessPermission for project and property even if permissionCode of a permission was missing",
      ) {
        val hasPermissions = Set(
          PermissionADM(
            name = Permission.ObjectAccess.Delete.token,
            additionalInformation = Some(KnoraGroupRepo.builtIn.ProjectAdmin.id.value),
            permissionCode = None,
          ),
        )
        val expectedPermissions = Set(
          PermissionADM(
            name = Permission.ObjectAccess.Delete.token,
            additionalInformation = Some(KnoraGroupRepo.builtIn.ProjectAdmin.id.value),
            permissionCode = Some(7),
          ),
        )
        for {
          actual <- createDoap(
                      CreateDefaultObjectAccessPermissionAPIRequestADM(
                        forProject = imagesProjectIri,
                        forGroup = Some(KnoraGroupRepo.builtIn.ProjectAdmin.id),
                        hasPermissions = hasPermissions,
                      ),
                      UUID.randomUUID(),
                    )
        } yield assertTrue(
          actual.defaultObjectAccessPermission.forProject == imagesProjectIri,
          actual.defaultObjectAccessPermission.forGroup.contains(KnoraGroupRepo.builtIn.ProjectAdmin.id),
          actual.defaultObjectAccessPermission.hasPermissions == expectedPermissions,
        )
      },
    ),
    suite("ask to get all permissions")(
      test("return all permissions for 'image' project") {
        for {
          actual <- permissionResponder(_.getPermissionsByProjectIri(imagesProjectIri))
        } yield assertTrue(actual.permissions.size == 10)
      },
      test("return all permissions for 'incunabula' project") {
        for {
          actual <- permissionResponder(
                      _.getPermissionsByProjectIri(incunabulaProjectIri),
                    )
        } yield assertTrue(
          actual ==
            PermissionsForProjectGetResponseADM(permissions =
              Set(
                PermissionInfoADM(
                  perm003_a1.iri,
                  OntologyConstants.KnoraAdmin.AdministrativePermission,
                ),
                PermissionInfoADM(
                  perm003_a2.iri,
                  OntologyConstants.KnoraAdmin.AdministrativePermission,
                ),
                PermissionInfoADM(
                  perm003_d1.iri,
                  OntologyConstants.KnoraAdmin.DefaultObjectAccessPermission,
                ),
                PermissionInfoADM(
                  perm003_d2.iri,
                  OntologyConstants.KnoraAdmin.DefaultObjectAccessPermission,
                ),
                PermissionInfoADM(
                  perm003_d3.iri,
                  OntologyConstants.KnoraAdmin.DefaultObjectAccessPermission,
                ),
                PermissionInfoADM(
                  perm003_d4.iri,
                  OntologyConstants.KnoraAdmin.DefaultObjectAccessPermission,
                ),
                PermissionInfoADM(
                  perm003_d5.iri,
                  OntologyConstants.KnoraAdmin.DefaultObjectAccessPermission,
                ),
              ),
            ),
        )
      },
    ),
    suite("ask for default object access permissions 'string'")(
      test(
        "return the default object access permissions 'string' for the 'incunabula:book' resource class (project resource class)",
      ) {
        for {
          actual <- permissionResponder(
                      _.newResourceDefaultObjectAccessPermissions(
                        incunabulaProjectIri,
                        ClassIri.unsafeFrom(SharedOntologyTestDataADM.INCUNABULA_BOOK_RESOURCE_CLASS),
                        incunabulaProjectAdminUser,
                      ),
                    )
        } yield assertTrue(
          actual == DefaultObjectAccessPermissionsStringResponseADM(
            "CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser",
          ),
        )
      },
      test(
        "return the default object access permissions 'string' for the 'incunabula:page' resource class (project resource class)",
      ) {
        for {
          actual <- permissionResponder(
                      _.newResourceDefaultObjectAccessPermissions(
                        incunabulaProjectIri,
                        ClassIri.unsafeFrom(SharedOntologyTestDataADM.INCUNABULA_PAGE_RESOURCE_CLASS),
                        incunabulaProjectAdminUser,
                      ),
                    )
        } yield assertTrue(
          actual == DefaultObjectAccessPermissionsStringResponseADM(
            "CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser",
          ),
        )
      },
      test("return the default object access permissions 'string' for the 'anything:hasInterval' property") {
        for {
          actual <- permissionResponder(
                      _.newValueDefaultObjectAccessPermissions(
                        anythingProjectIri,
                        ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing"),
                        PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasInterval"),
                        anythingUser2,
                      ),
                    )
        } yield assertTrue(
          actual == DefaultObjectAccessPermissionsStringResponseADM(
            "CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser",
          ),
        )
      },
      test("return the default object access permissions 'string' for the 'anything:Thing' class") {
        for {
          actual <- permissionResponder(
                      _.newResourceDefaultObjectAccessPermissions(
                        anythingProjectIri,
                        ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing"),
                        anythingUser2,
                      ),
                    )
        } yield assertTrue(
          actual == DefaultObjectAccessPermissionsStringResponseADM(
            "CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser",
          ),
        )
      },
      test(
        "return the default object access permissions 'string' for the 'anything:Thing' class and 'anything:hasText' property",
      ) {
        for {
          actual <- permissionResponder(
                      _.newValueDefaultObjectAccessPermissions(
                        projectIri = anythingProjectIri,
                        resourceClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing"),
                        propertyIri = PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasText"),
                        targetUser = anythingUser1,
                      ),
                    )
        } yield assertTrue(actual.permissionLiteral == "CR knora-admin:Creator")
      },
      test(
        "return the default object access permissions 'string' for the 'images:Bild' class and 'anything:hasText' property",
      ) {
        for {
          actual <- permissionResponder(
                      _.newValueDefaultObjectAccessPermissions(
                        anythingProjectIri,
                        ClassIri.unsafeFrom(s"${SharedOntologyTestDataADM.IMAGES_ONTOLOGY_IRI}#bild"),
                        PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasText"),
                        anythingUser2,
                      ),
                    )
        } yield assertTrue(
          actual == DefaultObjectAccessPermissionsStringResponseADM(
            "CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser",
          ),
        )
      },
      test(
        "return 'BadRequest' if the target user of DefaultObjectAccessPermissionsStringForPropertyGetADM is an Anonymous user",
      ) {
        assertZIO(
          permissionResponder(
            _.newValueDefaultObjectAccessPermissions(
              imagesProjectIri,
              ClassIri.unsafeFrom(SharedOntologyTestDataADM.IMAGES_BILD_RESOURCE_CLASS),
              PropertyIri.unsafeFrom(SharedOntologyTestDataADM.IMAGES_TITEL_PROPERTY),
              anonymousUser,
            ),
          ).exit,
        )(fails(isSubtype[BadRequestException](hasMessage(equalTo("Anonymous Users are not allowed.")))))
      },
      test(
        "return the default object access permissions 'string' for the 'anything:Thing' resource class for the root user (system admin and not member of project)",
      ) {
        for {
          actual <- permissionResponder(
                      _.newResourceDefaultObjectAccessPermissions(
                        anythingProjectIri,
                        ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing"),
                        rootUser,
                      ),
                    )
        } yield assertTrue(
          actual == DefaultObjectAccessPermissionsStringResponseADM(
            "CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser",
          ),
        )
      },
    ),
    suite("ask to update group of a permission")(
      test("update group of an administrative permission") {
        val permissionIri = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/buxHAlz8SHuu0FuiLN_tKQ")
        val newGroupIri   = GroupIri.unsafeFrom("http://rdfh.ch/groups/00FF/images-reviewer")
        for {
          actual <- permissionResponder(
                      _.updatePermissionsGroup(permissionIri, newGroupIri, UUID.randomUUID()),
                    )
          ap = actual.asInstanceOf[AdministrativePermissionGetResponseADM].administrativePermission
        } yield assertTrue(
          ap.iri == permissionIri,
          ap.forGroup == newGroupIri,
        )
      },
      test("update group of a default object access permission") {
        val permissionIri = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/Mck2xJDjQ_Oimi_9z4aFaA")
        val newGroupIri   = GroupIri.unsafeFrom("http://rdfh.ch/groups/00FF/images-reviewer")
        for {
          actual <- permissionResponder(
                      _.updatePermissionsGroup(permissionIri, newGroupIri, UUID.randomUUID()),
                    )
          doap = actual.asInstanceOf[DefaultObjectAccessPermissionGetResponseADM].defaultObjectAccessPermission
        } yield assertTrue(
          doap.iri == permissionIri,
          doap.forGroup.contains(newGroupIri),
        )
      },
      test("update group of a default object access permission, resource class must be deleted") {
        val permissionIri = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/sdHG20U6RoiwSu8MeAT1vA")
        val newGroupIri   = GroupIri.unsafeFrom(KnoraGroupRepo.builtIn.ProjectMember.id.value)
        for {
          actual <- permissionResponder(
                      _.updatePermissionsGroup(permissionIri, newGroupIri, UUID.randomUUID()),
                    )
          doap = actual.asInstanceOf[DefaultObjectAccessPermissionGetResponseADM].defaultObjectAccessPermission
        } yield assertTrue(
          doap.iri == permissionIri,
          doap.forGroup.contains(KnoraGroupRepo.builtIn.ProjectMember.id),
          doap.forResourceClass.isEmpty,
        )
      },
      test("update group of a default object access permission, property must be deleted") {
        val permissionIri = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/T12XnPXxQ42jBMIf6RK1pg")
        val newGroupIri   = GroupIri.unsafeFrom(KnoraGroupRepo.builtIn.ProjectMember.id.value)
        for {
          actual <- permissionResponder(
                      _.updatePermissionsGroup(permissionIri, newGroupIri, UUID.randomUUID()),
                    )
          doap = actual.asInstanceOf[DefaultObjectAccessPermissionGetResponseADM].defaultObjectAccessPermission
        } yield assertTrue(
          doap.iri == permissionIri,
          doap.forGroup.contains(KnoraGroupRepo.builtIn.ProjectMember.id),
          doap.forProperty.isEmpty,
        )
      },
    ),
    suite("ask to update hasPermissions of a permission")(
      test("update hasPermissions of an administrative permission") {
        val permissionIri  = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/buxHAlz8SHuu0FuiLN_tKQ")
        val hasPermissions = NonEmptyChunk(PermissionADM.from(Permission.Administrative.ProjectResourceCreateAll))
        for {
          actual <-
            permissionResponder(_.updatePermissionHasPermissions(permissionIri, hasPermissions, UUID.randomUUID()))
          ap = actual.asInstanceOf[AdministrativePermissionGetResponseADM].administrativePermission
        } yield assertTrue(
          ap.iri == permissionIri,
          ap.hasPermissions.size == 1,
          ap.hasPermissions == hasPermissions.toSet,
        )
      },
      test(
        "ignore irrelevant parameters given in ChangePermissionHasPermissionsApiRequestADM for an administrative permission",
      ) {
        val permissionIri  = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/buxHAlz8SHuu0FuiLN_tKQ")
        val hasPermissions = NonEmptyChunk(
          PermissionADM(
            name = Permission.Administrative.ProjectAdminAll.token,
            additionalInformation = None,
            permissionCode = Some(1), // will be ignored
          ),
        )
        for {
          actual <-
            permissionResponder(_.updatePermissionHasPermissions(permissionIri, hasPermissions, UUID.randomUUID()))
          ap                       = actual.asInstanceOf[AdministrativePermissionGetResponseADM].administrativePermission
          expectedSetOfPermissions = Set(PermissionADM.from(Permission.Administrative.ProjectAdminAll))
        } yield assertTrue(
          ap.iri == permissionIri,
          ap.hasPermissions.size == 1,
          ap.hasPermissions == expectedSetOfPermissions,
        )
      },
      test("update hasPermissions of a default object access permission") {
        val permissionIri  = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/Q3OMWyFqStGYK8EXmC7KhQ")
        val hasPermissions = NonEmptyChunk(
          PermissionADM.from(Permission.ObjectAccess.ChangeRights, KnoraGroupRepo.builtIn.Creator.id.value),
          PermissionADM.from(Permission.ObjectAccess.Modify, KnoraGroupRepo.builtIn.ProjectMember.id.value),
        )

        for {
          actual <-
            permissionResponder(_.updatePermissionHasPermissions(permissionIri, hasPermissions, UUID.randomUUID()))
          doap = actual.asInstanceOf[DefaultObjectAccessPermissionGetResponseADM].defaultObjectAccessPermission
        } yield assertTrue(
          doap.iri == permissionIri,
          doap.hasPermissions.size == 2,
          doap.hasPermissions == hasPermissions.toSet,
        )
      },
      test(
        "add missing name of the permission, if permissionCode of permission was given in hasPermissions of a default object access permission",
      ) {
        val permissionIri  = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/Q3OMWyFqStGYK8EXmC7KhQ")
        val hasPermissions = NonEmptyChunk(
          PermissionADM(
            name = "",
            additionalInformation = Some(KnoraGroupRepo.builtIn.Creator.id.value),
            permissionCode = Some(8),
          ),
        )

        val expectedHasPermissions = Set(
          PermissionADM(
            name = Permission.ObjectAccess.ChangeRights.token,
            additionalInformation = Some(KnoraGroupRepo.builtIn.Creator.id.value),
            permissionCode = Some(8),
          ),
        )

        for {
          actual <-
            permissionResponder(_.updatePermissionHasPermissions(permissionIri, hasPermissions, UUID.randomUUID()))
          doap = actual.asInstanceOf[DefaultObjectAccessPermissionGetResponseADM].defaultObjectAccessPermission
        } yield assertTrue(
          doap.iri == permissionIri,
          doap.hasPermissions == expectedHasPermissions,
        )
      },
      test(
        "add missing permissionCode of the permission, if name of permission was given in hasPermissions of a default object access permission",
      ) {
        val permissionIri  = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/Q3OMWyFqStGYK8EXmC7KhQ")
        val hasPermissions = NonEmptyChunk(
          PermissionADM(
            name = Permission.ObjectAccess.Delete.token,
            additionalInformation = Some(KnoraGroupRepo.builtIn.ProjectAdmin.id.value),
            permissionCode = None,
          ),
        )

        val expectedHasPermissions = Set(
          PermissionADM(
            name = Permission.ObjectAccess.Delete.token,
            additionalInformation = Some(KnoraGroupRepo.builtIn.ProjectAdmin.id.value),
            permissionCode = Some(7),
          ),
        )
        for {
          actual <-
            permissionResponder(_.updatePermissionHasPermissions(permissionIri, hasPermissions, UUID.randomUUID()))
          doap = actual.asInstanceOf[DefaultObjectAccessPermissionGetResponseADM].defaultObjectAccessPermission
        } yield assertTrue(
          doap.iri == permissionIri,
          doap.hasPermissions == expectedHasPermissions,
        )
      },
      test(
        "not update hasPermissions of a default object access permission, if both name and project code of a permission were missing",
      ) {
        val permissionIri  = "http://rdfh.ch/permissions/00FF/Q3OMWyFqStGYK8EXmC7KhQ"
        val code           = 1
        val name           = Permission.ObjectAccess.Delete.token
        val hasPermissions = NonEmptyChunk(
          PermissionADM(
            name = name,
            additionalInformation = Some(KnoraGroupRepo.builtIn.ProjectAdmin.id.value),
            permissionCode = Some(code),
          ),
        )
        assertZIO(
          permissionResponder(
            _.updatePermissionHasPermissions(
              PermissionIri.unsafeFrom(permissionIri),
              hasPermissions,
              UUID.randomUUID(),
            ),
          ).exit,
        )(
          fails(
            isSubtype[BadRequestException](
              hasMessage(
                equalTo(
                  s"Given permission code '$code' and permission name '$name' are not consistent.",
                ),
              ),
            ),
          ),
        )
      },
      test(
        "not update hasPermissions of a default object access permission, if an invalid name was given for a permission",
      ) {
        val permissionIri  = "http://rdfh.ch/permissions/00FF/Q3OMWyFqStGYK8EXmC7KhQ"
        val name           = "invalidName"
        val hasPermissions = NonEmptyChunk(
          PermissionADM(
            name = name,
            additionalInformation = Some(KnoraGroupRepo.builtIn.ProjectAdmin.id.value),
            permissionCode = None,
          ),
        )

        assertZIO(
          permissionResponder(
            _.updatePermissionHasPermissions(
              PermissionIri.unsafeFrom(permissionIri),
              hasPermissions,
              UUID.randomUUID(),
            ),
          ).exit,
        )(
          fails(
            isSubtype[BadRequestException](
              hasMessage(
                equalTo(
                  s"Invalid permission token '$name', it should be one of RV, M, V, CR, D",
                ),
              ),
            ),
          ),
        )
      },
      test(
        "not update hasPermissions of a default object access permission, if an invalid code was given for a permission",
      ) {
        val permissionIri  = "http://rdfh.ch/permissions/00FF/Q3OMWyFqStGYK8EXmC7KhQ"
        val code           = 10
        val hasPermissions = NonEmptyChunk(
          PermissionADM(
            name = Permission.ObjectAccess.Delete.token,
            additionalInformation = Some(KnoraGroupRepo.builtIn.ProjectAdmin.id.value),
            permissionCode = Some(code),
          ),
        )

        assertZIO(
          permissionResponder(
            _.updatePermissionHasPermissions(
              PermissionIri.unsafeFrom(permissionIri),
              hasPermissions,
              UUID.randomUUID(),
            ),
          ).exit,
        )(
          fails(
            isSubtype[BadRequestException](
              hasMessage(
                equalTo(
                  s"Invalid permission code '$code', it should be one of 1, 6, 2, 7, 8",
                ),
              ),
            ),
          ),
        )
      },
      test(
        "not update hasPermissions of a default object access permission, if given name and project code are not consistent",
      ) {
        val permissionIri  = "http://rdfh.ch/permissions/00FF/Q3OMWyFqStGYK8EXmC7KhQ"
        val hasPermissions = NonEmptyChunk(
          PermissionADM(
            name = "",
            additionalInformation = Some(KnoraGroupRepo.builtIn.ProjectAdmin.id.value),
            permissionCode = None,
          ),
        )

        assertZIO(
          permissionResponder(
            _.updatePermissionHasPermissions(
              PermissionIri.unsafeFrom(permissionIri),
              hasPermissions,
              UUID.randomUUID(),
            ),
          ).exit,
        )(
          fails(
            isSubtype[BadRequestException](
              hasMessage(
                equalTo(
                  "Invalid permission token '', it should be one of RV, M, V, CR, D",
                ),
              ),
            ),
          ),
        )
      },
    ),
    suite("ask to update resource class of a permission")(
      test("update resource class of a default object access permission") {
        val permissionIri    = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/sdHG20U6RoiwSu8MeAT1vA")
        val resourceClassIri = SharedOntologyTestDataADM.INCUNABULA_PAGE_RESOURCE_CLASS_LocalHost

        for {
          actual <- permissionResponder(
                      _.updateDoap(
                        permissionIri,
                        ChangeDoapRequest(forResourceClass = Some(resourceClassIri)),
                        UUID.randomUUID(),
                      ),
                    )
          doap = actual.defaultObjectAccessPermission
        } yield assertTrue(
          doap.iri == permissionIri,
          doap.forResourceClass.contains(resourceClassIri),
        )
      },
      test("return stored IRIs that no longer pass validation as they are when only hasPermissions is updated") {
        val permissionIri = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/0001/doap-with-old-iris")
        val oldClass      = "http://www.knora.org/ontology/images#bild"
        val oldProperty   = "http://www.knora.org/ontology/images#titel"
        val permission    = PermissionADM.from(Permission.ObjectAccess.View, KnoraGroupRepo.builtIn.KnownUser.id.value)
        for {
          parts <- ZIO.fromEither(DefaultObjectAccessPermissionPart.from(Seq(permission)))
          _     <- ZIO.serviceWithZIO[DefaultObjectAccessPermissionService](
                 _.save(
                   DefaultObjectAccessPermission(
                     permissionIri,
                     anythingProjectIri,
                     ForWhat.ResourceClassAndProperty(InternalIri(oldClass), InternalIri(oldProperty)),
                     Chunk.fromIterable(parts),
                   ),
                 ),
               )
          actual <- permissionResponder(
                      _.updateDoap(
                        permissionIri,
                        ChangeDoapRequest(hasPermissions = Some(Set(permission))),
                        UUID.randomUUID(),
                      ),
                    )
          doap = actual.defaultObjectAccessPermission
        } yield assertTrue(doap.forResourceClass.contains(oldClass), doap.forProperty.contains(oldProperty))
      },
      test("update resource class of a default object access permission, and delete group") {
        val permissionIri    = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/Q3OMWyFqStGYK8EXmC7KhQ")
        val resourceClassIri = SharedOntologyTestDataADM.INCUNABULA_BOOK_RESOURCE_CLASS_LocalHost
        for {
          actual <- permissionResponder(
                      _.updateDoap(
                        permissionIri,
                        ChangeDoapRequest(forResourceClass = Some(resourceClassIri)),
                        UUID.randomUUID(),
                      ),
                    )
          doap = actual.defaultObjectAccessPermission
        } yield assertTrue(
          doap.iri == permissionIri,
          doap.forResourceClass.contains(resourceClassIri),
          doap.forGroup.isEmpty,
        )
      },
      test("not update resource class of an administrative permission") {
        val permissionIri    = "http://rdfh.ch/permissions/00FF/OySsjGn8QSqIpXUiSYnSSQ"
        val resourceClassIri = SharedOntologyTestDataADM.INCUNABULA_BOOK_RESOURCE_CLASS_LocalHost
        assertZIO(
          permissionResponder(
            _.updateDoap(
              PermissionIri.unsafeFrom(permissionIri),
              ChangeDoapRequest(forResourceClass = Some(resourceClassIri)),
              UUID.randomUUID(),
            ),
          ).exit,
        )(
          fails(isSubtype[NotFoundException](hasMessage(equalTo(s"DOAP $permissionIri not found.")))),
        )
      },
    ),
    suite("ask to update property of a permission")(
      test("not update property of an administrative permission") {
        val permissionIri = "http://rdfh.ch/permissions/00FF/OySsjGn8QSqIpXUiSYnSSQ"
        val propertyIri   = SharedOntologyTestDataADM.IMAGES_TITEL_PROPERTY_LocalHost

        assertZIO(
          permissionResponder(
            _.updateDoap(
              PermissionIri.unsafeFrom(permissionIri),
              ChangeDoapRequest(forProperty = Some(propertyIri)),
              UUID.randomUUID(),
            ),
          ).exit,
        )(
          fails(isSubtype[NotFoundException](hasMessage(equalTo(s"DOAP $permissionIri not found.")))),
        )
      },
      test("update property of a default object access permission") {
        val permissionIri = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/T12XnPXxQ42jBMIf6RK1pg")
        val propertyIri   = OntologyConstants.KnoraApiV2Complex.TextFileValue

        for {
          actual <- permissionResponder(
                      _.updateDoap(
                        permissionIri,
                        ChangeDoapRequest(forProperty = Some(propertyIri)),
                        UUID.randomUUID(),
                      ),
                    )
          doap = actual.defaultObjectAccessPermission
        } yield assertTrue(
          doap.iri == permissionIri,
          doap.forProperty.contains(propertyIri),
        )
      },
      test("update property of a default object access permission, delete group") {
        val permissionIri = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/Mck2xJDjQ_Oimi_9z4aFaA")
        val propertyIri   = SharedOntologyTestDataADM.IMAGES_TITEL_PROPERTY_LocalHost

        for {
          actual <- permissionResponder(
                      _.updateDoap(
                        permissionIri,
                        ChangeDoapRequest(forProperty = Some(propertyIri)),
                        UUID.randomUUID(),
                      ),
                    )
          doap = actual.defaultObjectAccessPermission
        } yield assertTrue(
          doap.iri == permissionIri,
          doap.forProperty.contains(propertyIri),
          doap.forGroup.isEmpty,
        )
      },
    ),
    suite("ask to delete a permission")(
      test("return NotFoundException if given IRI is not a permission IRI") {
        val permissionIri = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/RkVssk8XRVO9hZ3VR5IpLA")
        assertZIO(permissionResponder(_.deletePermission(permissionIri, UUID.randomUUID())).exit)(
          fails(
            isSubtype[NotFoundException](hasMessage(equalTo(s"Permission $permissionIri was not found"))),
          ),
        )
      },
      test("erase a permission with given IRI") {
        val permissionIri = PermissionIri.unsafeFrom("http://rdfh.ch/permissions/00FF/Mck2xJDjQ_Oimi_9z4aFaA")
        for {
          actual <-
            permissionResponder(_.deletePermission(permissionIri, UUID.randomUUID()))
        } yield assertTrue(actual.deleted)
      },
    ),
  )
}
