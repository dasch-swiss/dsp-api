/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.ontologies

import org.junit.runner.RunWith
import zio.*
import zio.test.*
import zio.test.Assertion.failsWithA

import dsp.errors.BadRequestException
import dsp.errors.ForbiddenException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.IRI
import org.knora.webapi.TestDataFactory
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.admin.responder.permissionsmessages.PermissionsDataADM
import org.knora.webapi.responders.IriService
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.repo.KnoraProjectRepoInMemory
import org.knora.webapi.slice.admin.domain.service.KnoraGroupRepo
import org.knora.webapi.slice.admin.domain.service.KnoraGroupService
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.KnoraUserService
import org.knora.webapi.slice.admin.domain.service.PasswordService
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.service.KnoraGroupRepoInMemory
import org.knora.webapi.slice.admin.repo.service.KnoraUserRepoLive
import org.knora.webapi.slice.api.v2.ontologies.RestCardinalityService
import org.knora.webapi.slice.api.v2.ontologies.RestCardinalityServiceSpec.StubCardinalitiesService
import org.knora.webapi.slice.api.v2.ontologies.RestCardinalityServiceSpec.StubCardinalitiesService.setSuccess
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.TestCandidates
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.infrastructure.OtelSetup
import org.knora.webapi.slice.ontology.domain.OntologyBuilder
import org.knora.webapi.slice.ontology.domain.OntologyCacheDataBuilder
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris
import org.knora.webapi.slice.ontology.domain.model.Cardinality
import org.knora.webapi.slice.ontology.domain.service.CardinalityService
import org.knora.webapi.slice.ontology.domain.service.ChangeCardinalityCheckResult.*
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheFake
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoLive
import org.knora.webapi.slice.resourceinfo.domain.IriTestConstants
import org.knora.webapi.store.triplestore.api.FusekiAvailability
import org.knora.webapi.store.triplestore.impl.TriplestoreServiceLive
import org.knora.webapi.util.JsonHelper.StringToJson
import org.knora.webapi.util.JsonHelper.renderResponseJson

@RunWith(classOf[DspZTestJUnitRunner])
class RestCardinalityServiceSpec extends ZIOSpecDefault {
  private val ontology = OntologyCacheDataBuilder.builder
    .addOntology(
      OntologyBuilder
        .builder(IriTestConstants.Biblio.Ontology)
        .assignToProject(IriTestConstants.Project.TestProject),
    )
    .build
  private val projectIri       = IriTestConstants.Project.TestProject
  private val classIri: IRI    = IriTestConstants.Biblio.Class.Article.value
  private val propertyIri: IRI = IriTestConstants.Biblio.Property.hasTitle.value
  private val normalUser: User =
    User("http://iri", "username", "email@example.com", "given name", "family name", status = true, "lang")
  private val userWithAccess: User =
    normalUser.copy(permissions =
      PermissionsDataADM(Map(projectIri.value -> List(KnoraGroupRepo.builtIn.ProjectAdmin.id.value))),
    )
  private val project     = TestDataFactory.someProject.copy(id = projectIri)
  private val saveProject = ZIO.serviceWithZIO[KnoraProjectRepoInMemory](_.save(project)).orDie

  override def spec: Spec[TestEnvironment & Scope, Any] =
    (suite("RestCardinalityServiceLive")(
      suite("canSetCardinality")(
        test("should render a success Response") {
          for {
            _        <- StubCardinalitiesService.setSetResponseSuccess()
            response <- ZIO.serviceWithZIO[RestCardinalityService](
                          _.canSetCardinality(classIri, propertyIri, "1", TestCandidates.of(userWithAccess)),
                        )
          } yield assertTrue(response.canDo.value)
        },
        test("should render a fail Response correctly with multiple Reasons and Context") {
          for {
            _ <- StubCardinalitiesService.setSetResponseFailure(
                   List(
                     CanSetCardinalityCheckResult.SuperClassCheckFailure(
                       List(
                         ClassIri.unsafeFrom(IriTestConstants.Biblio.Instance.SomePublicationInstance.value),
                         ClassIri.unsafeFrom(IriTestConstants.Biblio.Instance.SomeArticleInstance.value),
                       ),
                     ),
                     CanSetCardinalityCheckResult.SubclassCheckFailure(
                       List(ClassIri.unsafeFrom(IriTestConstants.Biblio.Instance.SomeJournalArticleInstance.value)),
                     ),
                   ),
                 )
            response <- ZIO.serviceWithZIO[RestCardinalityService](
                          _.canSetCardinality(classIri, propertyIri, "1", TestCandidates.of(userWithAccess)),
                        )
            responseJson <- renderResponseJson(response)
          } yield assertTrue(
            responseJson ==
              """
                |{
                |  "knora-api:canDo": false,
                |  "knora-api:cannotDoReason": "The new cardinality is not included in the cardinality of a super-class. Please fix super-classes first: http://0.0.0.0:3333/ontology/0801/biblio/v2#somePublicationInstance,http://0.0.0.0:3333/ontology/0801/biblio/v2#someArticleInstance. The new cardinality does not include the cardinality of a subclass. Please fix subclasses first: http://0.0.0.0:3333/ontology/0801/biblio/v2#someJournalArticleInstance.",
                |  "knora-api:cannotDoContext": {
                |    "knora-api:canSetCardinalityCheckFailure": [
                |      {
                |        "knora-api:canSetCardinalityOntologySuperClassCheckFailed": [
                |          {
                |            "@id": "http://0.0.0.0:3333/ontology/0801/biblio/v2#somePublicationInstance"
                |          },
                |          {
                |            "@id": "http://0.0.0.0:3333/ontology/0801/biblio/v2#someArticleInstance"
                |          }
                |        ]
                |      },
                |      {
                |        "knora-api:canSetCardinalityOntologySubclassCheckFailed": {
                |          "@id": "http://0.0.0.0:3333/ontology/0801/biblio/v2#someJournalArticleInstance"
                |        }
                |      }
                |    ]
                |  },
                |  "@context": {
                |    "knora-api": "http://api.knora.org/ontology/knora-api/v2#"
                |  }
                |}
                |""".asJson,
          )
        },
        test("should render a fail Response correctly with single Reason and Context") {
          for {
            _ <- StubCardinalitiesService.setSetResponseFailure(
                   List(
                     CanSetCardinalityCheckResult.SubclassCheckFailure(
                       List(ClassIri.unsafeFrom(IriTestConstants.Biblio.Instance.SomePublicationInstance.value)),
                     ),
                   ),
                 )
            response <- ZIO.serviceWithZIO[RestCardinalityService](
                          _.canSetCardinality(classIri, propertyIri, "1", TestCandidates.of(userWithAccess)),
                        )
            responseJson <- renderResponseJson(response)
          } yield assertTrue(
            responseJson ==
              """
                |{
                |  "knora-api:canDo": false,
                |  "knora-api:cannotDoReason": "The new cardinality does not include the cardinality of a subclass. Please fix subclasses first: http://0.0.0.0:3333/ontology/0801/biblio/v2#somePublicationInstance.",
                |  "knora-api:cannotDoContext":
                |  {
                |    "knora-api:canSetCardinalityCheckFailure":
                |    {
                |      "knora-api:canSetCardinalityOntologySubclassCheckFailed":
                |        { "@id": "http://0.0.0.0:3333/ontology/0801/biblio/v2#somePublicationInstance" }
                |    }
                |  },
                |  "@context":{"knora-api":"http://api.knora.org/ontology/knora-api/v2#"}
                |}
                |""".asJson,
          )
        },
      ),
      suite("canSetCardinality for a class that is in use")(
        test("should render the class as an API IRI and the resources as they are") {
          for {
            _ <- StubCardinalitiesService.setSetResponseFailure(
                   List(
                     CanSetCardinalityCheckResult.CurrentClassFailure(
                       ClassIri.unsafeFrom(classIri),
                       List(InternalIri("http://rdfh.ch/0801/an-article"), InternalIri("http://rdfh.ch/0801/another")),
                     ),
                   ),
                 )
            response <- ZIO.serviceWithZIO[RestCardinalityService](
                          _.canSetCardinality(classIri, propertyIri, "1", TestCandidates.of(userWithAccess)),
                        )
            responseJson <- renderResponseJson(response)
          } yield assertTrue(
            responseJson ==
              """
                |{
                |  "knora-api:canDo": false,
                |  "knora-api:cannotDoReason": "The cardinality of the current class is not included in the new cardinality. Please fix cardinalities for class http://0.0.0.0:3333/ontology/0801/biblio/v2#Article,http://rdfh.ch/0801/an-article,http://rdfh.ch/0801/another first.",
                |  "knora-api:cannotDoContext": {
                |    "knora-api:canSetCardinalityCheckFailure": {
                |      "knora-api:canSetCardinalityPersistenceCheckFailed": [
                |        { "@id": "http://0.0.0.0:3333/ontology/0801/biblio/v2#Article" },
                |        { "@id": "http://rdfh.ch/0801/an-article" },
                |        { "@id": "http://rdfh.ch/0801/another" }
                |      ]
                |    }
                |  },
                |  "@context": { "knora-api": "http://api.knora.org/ontology/knora-api/v2#" }
                |}
                |""".asJson,
          )
        },
      ),
      suite("authorization")(
        test("refuses a user who is not an admin of the ontology's project") {
          for {
            exit <- ZIO
                      .serviceWithZIO[RestCardinalityService](
                        _.canSetCardinality(classIri, propertyIri, "1", TestCandidates.of(normalUser)),
                      )
                      .exit
          } yield assert(exit)(failsWithA[ForbiddenException])
        },
        test("refuses a class of a built-in ontology") {
          for {
            exit <- ZIO
                      .serviceWithZIO[RestCardinalityService](
                        _.canSetCardinality(
                          "http://www.knora.org/ontology/knora-base#Resource",
                          propertyIri,
                          "1",
                          TestCandidates.of(userWithAccess),
                        ),
                      )
                      .exit
          } yield assert(exit)(failsWithA[BadRequestException])
        },
      ),
    ) @@ TestAspect.before(saveProject)).provide(
      RestCardinalityService.layer,
      AuthorizationRestService.layer,
      CacheManager.layer,
      IriService.layer,
      KnoraGroupRepoInMemory.layer,
      KnoraGroupService.layer,
      KnoraProjectRepoInMemory.layer,
      KnoraProjectService.layer,
      KnoraUserRepoLive.layer,
      KnoraUserService.layer,
      LicenseRepo.layer,
      PasswordService.layer,
      FusekiAvailability.layer,
      TriplestoreServiceLive.layer,
      OtelSetup.stdOut,
      OntologyRepoLive.layer,
      TestDefinitionIris.converterLayer,
      OntologyCacheFake.withCache(ontology),
      StubCardinalitiesService.layer,
      AppConfig.layer,
    )
}

object RestCardinalityServiceSpec {
  final class StubCardinalitiesService(
    setResponse: Ref[Either[List[CanSetCardinalityCheckResult.Failure], CanSetCardinalityCheckResult.Success.type]],
  ) extends CardinalityService {

    def setSetResponseFailure(response: List[CanSetCardinalityCheckResult.Failure]): UIO[Unit] =
      setResponse.set(Left(response))

    def setSetResponseSuccess(): UIO[Unit] = setResponse.set(setSuccess)
    override def canSetCardinality(
      classIri: ClassIri,
      propertyIri: PropertyIri,
      newCardinality: Cardinality,
    ): Task[Either[List[CanSetCardinalityCheckResult.Failure], CanSetCardinalityCheckResult.Success.type]] =
      setResponse.get
  }
  object StubCardinalitiesService {
    def setSetResponseSuccess(): ZIO[StubCardinalitiesService, Nothing, Unit] =
      ZIO.serviceWithZIO[StubCardinalitiesService](_.setSetResponseSuccess())
    def setSetResponseFailure(
      failure: List[CanSetCardinalityCheckResult.Failure],
    ): ZIO[StubCardinalitiesService, Nothing, Unit] =
      ZIO.serviceWithZIO[StubCardinalitiesService](_.setSetResponseFailure(failure))
    private val setSuccess                      = Right(CanSetCardinalityCheckResult.Success)
    val layer: ULayer[StubCardinalitiesService] = ZLayer.fromZIO {
      for {
        refSet <-
          Ref.make[Either[List[CanSetCardinalityCheckResult.Failure], CanSetCardinalityCheckResult.Success.type]](
            setSuccess,
          )
      } yield StubCardinalitiesService(refSet)
    }
  }
}
