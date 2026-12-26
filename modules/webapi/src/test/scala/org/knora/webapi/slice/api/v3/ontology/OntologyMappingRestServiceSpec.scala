/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3.ontology

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.util.KnoraSystemInstances.Users.SystemUser
import org.knora.webapi.responders.IriService
import org.knora.webapi.slice.admin.domain.repo.KnoraProjectRepoInMemory
import org.knora.webapi.slice.admin.domain.service.*
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.service.KnoraGroupRepoInMemory
import org.knora.webapi.slice.admin.repo.service.KnoraUserRepoLive
import org.knora.webapi.slice.api.v2.IriDto
import org.knora.webapi.slice.api.v3.*
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.TestCandidates
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.ontology.domain.ClassInfoBuilder
import org.knora.webapi.slice.ontology.domain.OntologyBuilder
import org.knora.webapi.slice.ontology.domain.OntologyCacheDataBuilder
import org.knora.webapi.slice.ontology.domain.PropertyInfoBuilder
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheFake
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoLive
import org.knora.webapi.slice.resourceinfo.domain.IriTestConstants
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class OntologyMappingRestServiceSpec extends ZIOSpecDefault {

  // Internal-schema IRIs for cache setup
  private val anythingOntologyIriInternal = IriTestConstants.Anything.Ontology.value
  private val anythingClassIriInternal    = IriTestConstants.Anything.Class.Thing.value
  private val anythingPropertyIriInternal = IriTestConstants.Anything.Property.hasOtherThing.value
  private val testProjectIri              = IriTestConstants.Project.TestProject

  // Complex-schema (ApiV2Complex) IRIs for REST service input
  private val anythingOntologyIri = "http://0.0.0.0:3333/ontology/0001/anything/v2"
  private val anythingClassIri    = "http://0.0.0.0:3333/ontology/0001/anything/v2#Thing"
  private val anythingPropertyIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasOtherThing"

  // A user that is system admin -- passes any project auth check
  private val adminUser = SystemUser

  // Cache data: ontology without a project (system/built-in ontology)
  private val systemOntologyCacheData = OntologyCacheDataBuilder.builder
    .addOntology(OntologyBuilder.builder(OntologyIri.unsafeFrom(anythingOntologyIriInternal)))
    .build

  // Cache data: ontology assigned to testProjectIri + a class and a property in that ontology
  private val projectOntologyCacheData = OntologyCacheDataBuilder.builder
    .addOntology(
      OntologyBuilder
        .builder(OntologyIri.unsafeFrom(anythingOntologyIriInternal))
        .addClassInfo(ClassInfoBuilder.builder(ClassIri.unsafeFrom(anythingClassIriInternal)))
        .addPropertyInfo(PropertyInfoBuilder.builder(PropertyIri.unsafeFrom(anythingPropertyIriInternal)).build)
        .assignToProject(testProjectIri),
    )
    .build

  // Helper: run putClassMapping and return the Exit
  private def putClass(
    ontologyIri: String,
    classIri: String,
    mappings: List[String],
  ) = ZIO
    .serviceWithZIO[OntologyMappingRestService](
      _.putClassMapping(TestCandidates.of(adminUser))(
        IriDto(ontologyIri),
        IriDto(classIri),
        AddClassMappingsRequest(mappings),
      ),
    )
    .exit

  // Helper: run deleteClassMapping and return the Exit
  private def deleteClass(
    ontologyIri: String,
    classIri: String,
    mapping: String,
  ) = ZIO
    .serviceWithZIO[OntologyMappingRestService](
      _.deleteClassMapping(TestCandidates.of(adminUser))(IriDto(ontologyIri), IriDto(classIri), IriDto(mapping)),
    )
    .exit

  // Helper: run putPropertyMapping and return the Exit
  private def putProperty(
    ontologyIri: String,
    propertyIri: String,
    mappings: List[String],
  ) = ZIO
    .serviceWithZIO[OntologyMappingRestService](
      _.putPropertyMapping(TestCandidates.of(adminUser))(
        IriDto(ontologyIri),
        IriDto(propertyIri),
        AddPropertyMappingsRequest(mappings),
      ),
    )
    .exit

  // Helper: run deletePropertyMapping and return the Exit
  private def deleteProperty(
    ontologyIri: String,
    propertyIri: String,
    mapping: String,
  ) = ZIO
    .serviceWithZIO[OntologyMappingRestService](
      _.deletePropertyMapping(TestCandidates.of(adminUser))(IriDto(ontologyIri), IriDto(propertyIri), IriDto(mapping)),
    )
    .exit

  override def spec: Spec[TestEnvironment, Any] =
    suite("OntologyMappingRestService")(
      suite("input validation -- empty mappings list")(
        test("putClassMapping rejects empty list") {
          for {
            result <- putClass(anythingOntologyIri, anythingClassIri, Nil)
          } yield assertTrue(result == Exit.fail(BadRequest("'mappings' must contain at least one IRI.")))
        },
        test("putPropertyMapping rejects empty list") {
          for {
            result <- putProperty(anythingOntologyIri, anythingPropertyIri, Nil)
          } yield assertTrue(result == Exit.fail(BadRequest("'mappings' must contain at least one IRI.")))
        },
      ),
      suite("input validation -- mappings list exceeds limit")(
        test("putClassMapping rejects more than 100 IRIs") {
          val tooMany = (1 to 101).map(i => s"https://schema.org/Thing$i").toList
          for {
            result <- putClass(anythingOntologyIri, anythingClassIri, tooMany)
          } yield assertTrue(result == Exit.fail(BadRequest("'mappings' must contain at most 100 IRIs (got 101).")))
        },
        test("putPropertyMapping rejects more than 100 IRIs") {
          val tooMany = (1 to 101).map(i => s"https://schema.org/Thing$i").toList
          for {
            result <- putProperty(anythingOntologyIri, anythingPropertyIri, tooMany)
          } yield assertTrue(result == Exit.fail(BadRequest("'mappings' must contain at most 100 IRIs (got 101).")))
        },
      ),
      suite("authorization -- system ontology cannot be modified")(
        test("putClassMapping returns Forbidden for an ontology with no projectIri") {
          for {
            _ <-
              OntologyCacheFake.set(systemOntologyCacheData)
            result <- putClass(anythingOntologyIri, anythingClassIri, List("https://schema.org/Thing"))
          } yield assertTrue(result == Exit.fail(Forbidden("Cannot modify a system ontology.")))
        },
        test("putPropertyMapping returns Forbidden for an ontology with no projectIri") {
          for {
            _ <-
              OntologyCacheFake.set(systemOntologyCacheData)
            result <- putProperty(anythingOntologyIri, anythingPropertyIri, List("https://schema.org/Thing"))
          } yield assertTrue(result == Exit.fail(Forbidden("Cannot modify a system ontology.")))
        },
      ),
      suite("authorization -- project not found")(
        test("putClassMapping returns Forbidden when the ontology's project cannot be found") {
          for {
            _ <- OntologyCacheFake.set(projectOntologyCacheData)
            // Project repo is empty -- findById returns None
            result <- putClass(anythingOntologyIri, anythingClassIri, List("https://schema.org/Thing"))
          } yield assertTrue(result.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[Forbidden]))
        },
        test("putPropertyMapping returns Forbidden when the ontology's project cannot be found") {
          for {
            _ <- OntologyCacheFake.set(projectOntologyCacheData)
            // Project repo is empty -- findById returns None
            result <- putProperty(anythingOntologyIri, anythingPropertyIri, List("https://schema.org/Thing"))
          } yield assertTrue(result.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[Forbidden]))
        },
      ),
      suite("authorization -- system ontology cannot be modified (DELETE)")(
        test("deleteClassMapping returns Forbidden for an ontology with no projectIri") {
          for {
            _      <- OntologyCacheFake.set(systemOntologyCacheData)
            result <- deleteClass(anythingOntologyIri, anythingClassIri, "https://schema.org/Thing")
          } yield assertTrue(result == Exit.fail(Forbidden("Cannot modify a system ontology.")))
        },
        test("deletePropertyMapping returns Forbidden for an ontology with no projectIri") {
          for {
            _      <- OntologyCacheFake.set(systemOntologyCacheData)
            result <- deleteProperty(anythingOntologyIri, anythingPropertyIri, "https://schema.org/Thing")
          } yield assertTrue(result == Exit.fail(Forbidden("Cannot modify a system ontology.")))
        },
      ),
      suite("authorization -- project not found (DELETE)")(
        test("deleteClassMapping returns Forbidden when the ontology's project cannot be found") {
          for {
            _      <- OntologyCacheFake.set(projectOntologyCacheData)
            result <- deleteClass(anythingOntologyIri, anythingClassIri, "https://schema.org/Thing")
          } yield assertTrue(result.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[Forbidden]))
        },
        test("deletePropertyMapping returns Forbidden when the ontology's project cannot be found") {
          for {
            _      <- OntologyCacheFake.set(projectOntologyCacheData)
            result <- deleteProperty(anythingOntologyIri, anythingPropertyIri, "https://schema.org/Thing")
          } yield assertTrue(result.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[Forbidden]))
        },
      ),
      suite("IRI validation -- forbidden IRI rejected by DELETE")(
        test("deleteClassMapping rejects a Knora entity IRI as mapping") {
          val knoraIri = "http://www.knora.org/ontology/knora-base#TextValue"
          for {
            _ <- OntologyCacheFake.set(projectOntologyCacheData)
            _ <- ZIO.serviceWithZIO[KnoraProjectRepoInMemory](
                   _.save(org.knora.webapi.TestDataFactory.someProject.copy(id = testProjectIri)),
                 )
            result <- deleteClass(anythingOntologyIri, anythingClassIri, knoraIri)
          } yield assertTrue(
            result match {
              case Exit.Failure(cause) =>
                cause.failureOption match {
                  case Some(BadRequest(_, errors)) =>
                    errors.size == 1 &&
                    errors.head.code == V3ErrorCode.invalid_ontology_mapping_iri &&
                    errors.head.details.get("iri").contains(knoraIri)
                  case _ => false
                }
              case _ => false
            },
          )
        },
        test("deletePropertyMapping rejects a Knora entity IRI as mapping") {
          val knoraIri = "http://www.knora.org/ontology/knora-base#TextValue"
          for {
            _ <- OntologyCacheFake.set(projectOntologyCacheData)
            _ <- ZIO.serviceWithZIO[KnoraProjectRepoInMemory](
                   _.save(org.knora.webapi.TestDataFactory.someProject.copy(id = testProjectIri)),
                 )
            result <- deleteProperty(anythingOntologyIri, anythingPropertyIri, knoraIri)
          } yield assertTrue(
            result match {
              case Exit.Failure(cause) =>
                cause.failureOption match {
                  case Some(BadRequest(_, errors)) =>
                    errors.size == 1 &&
                    errors.head.code == V3ErrorCode.invalid_ontology_mapping_iri &&
                    errors.head.details.get("iri").contains(knoraIri)
                  case _ => false
                }
              case _ => false
            },
          )
        },
        test("deleteClassMapping rejects an OWL namespace IRI as mapping") {
          val owlIri = "http://www.w3.org/2002/07/owl#Class"
          for {
            _ <- OntologyCacheFake.set(projectOntologyCacheData)
            _ <- ZIO.serviceWithZIO[KnoraProjectRepoInMemory](
                   _.save(org.knora.webapi.TestDataFactory.someProject.copy(id = testProjectIri)),
                 )
            result <- deleteClass(anythingOntologyIri, anythingClassIri, owlIri)
          } yield assertTrue(
            result match {
              case Exit.Failure(cause) =>
                cause.failureOption match {
                  case Some(BadRequest(_, errors)) =>
                    errors.size == 1 &&
                    errors.head.code == V3ErrorCode.invalid_ontology_mapping_iri &&
                    errors.head.details.get("iri").contains(owlIri)
                  case _ => false
                }
              case _ => false
            },
          )
        },
      ),
      suite("IRI validation -- forbidden IRI must not be used as a mapping target")(
        test("putClassMapping rejects a Knora entity IRI as mapping") {
          val knoraIri = "http://www.knora.org/ontology/knora-base#TextValue"
          for {
            _ <- OntologyCacheFake.set(projectOntologyCacheData)
            _ <- ZIO.serviceWithZIO[KnoraProjectRepoInMemory](
                   _.save(
                     org.knora.webapi.TestDataFactory.someProject.copy(id = testProjectIri),
                   ),
                 )
            result <- putClass(anythingOntologyIri, anythingClassIri, List(knoraIri))
          } yield assertTrue(
            result match {
              case Exit.Failure(cause) =>
                cause.failureOption match {
                  case Some(BadRequest(msg, errors)) =>
                    msg == "1 mapping IRI(s) failed validation." &&
                    errors.size == 1 &&
                    errors.head.code == V3ErrorCode.invalid_ontology_mapping_iri &&
                    errors.head.details.get("iri").contains(knoraIri)
                  case _ => false
                }
              case _ => false
            },
          )
        },
        test("putClassMapping rejects IRIs on the host of the project ontologies") {
          val ownIris = List(anythingClassIri, "http://0.0.0.0:3333/ontology/0001/anything/v3#Thing")
          for {
            _ <- OntologyCacheFake.set(projectOntologyCacheData)
            _ <- ZIO.serviceWithZIO[KnoraProjectRepoInMemory](
                   _.save(TestDataFactory.someProject.copy(id = testProjectIri)),
                 )
            result <- putClass(anythingOntologyIri, anythingClassIri, ownIris)
          } yield assertTrue(
            result.causeOption.flatMap(_.failureOption).collect { case it: BadRequest =>
              it.errors.map(error => (error.code, error.details("iri")))
            } == Some(Chunk.fromIterable(ownIris).map((V3ErrorCode.invalid_ontology_mapping_iri, _))),
          )
        },
        test("putPropertyMapping rejects a Knora entity IRI as mapping") {
          val knoraIri = "http://www.knora.org/ontology/knora-base#TextValue"
          for {
            _ <- OntologyCacheFake.set(projectOntologyCacheData)
            _ <- ZIO.serviceWithZIO[KnoraProjectRepoInMemory](
                   _.save(
                     org.knora.webapi.TestDataFactory.someProject.copy(id = testProjectIri),
                   ),
                 )
            result <- putProperty(anythingOntologyIri, anythingPropertyIri, List(knoraIri))
          } yield assertTrue(
            result match {
              case Exit.Failure(cause) =>
                cause.failureOption match {
                  case Some(BadRequest(msg, errors)) =>
                    msg == "1 mapping IRI(s) failed validation." &&
                    errors.size == 1 &&
                    errors.head.code == V3ErrorCode.invalid_ontology_mapping_iri &&
                    errors.head.details.get("iri").contains(knoraIri)
                  case _ => false
                }
              case _ => false
            },
          )
        },
        test("putClassMapping rejects a forbidden namespace IRI as mapping") {
          val owlIri = "http://www.w3.org/2002/07/owl#Class"
          for {
            _ <- OntologyCacheFake.set(projectOntologyCacheData)
            _ <- ZIO.serviceWithZIO[KnoraProjectRepoInMemory](
                   _.save(
                     org.knora.webapi.TestDataFactory.someProject.copy(id = testProjectIri),
                   ),
                 )
            result <- putClass(anythingOntologyIri, anythingClassIri, List(owlIri))
          } yield assertTrue(
            result match {
              case Exit.Failure(cause) =>
                cause.failureOption match {
                  case Some(BadRequest(msg, errors)) =>
                    msg == "1 mapping IRI(s) failed validation." &&
                    errors.size == 1 &&
                    errors.head.code == V3ErrorCode.invalid_ontology_mapping_iri &&
                    errors.head.details.get("iri").contains(owlIri)
                  case _ => false
                }
              case _ => false
            },
          )
        },
      ),
      suite("IRI validation -- mixed failures in a single PUT request")(
        test("putClassMapping returns one ErrorDetail per failing IRI") {
          // malformed + knora-managed, one valid → 2 errors
          val malformedIri = "notAnIri"
          val knoraIri     = "http://www.knora.org/ontology/knora-base#TextValue"
          val validIri     = "https://example.com/valid"
          for {
            _ <- OntologyCacheFake.set(projectOntologyCacheData)
            _ <- ZIO.serviceWithZIO[KnoraProjectRepoInMemory](
                   _.save(org.knora.webapi.TestDataFactory.someProject.copy(id = testProjectIri)),
                 )
            result <- putClass(
                        anythingOntologyIri,
                        anythingClassIri,
                        List(malformedIri, knoraIri, validIri),
                      )
          } yield assertTrue(
            result match {
              case Exit.Failure(cause) =>
                cause.failureOption match {
                  case Some(BadRequest(msg, errors)) =>
                    msg == "2 mapping IRI(s) failed validation." &&
                    errors.size == 2 &&
                    errors.forall(_.code == V3ErrorCode.invalid_ontology_mapping_iri)
                  case _ => false
                }
              case _ => false
            },
          )
        },
        test("putPropertyMapping returns one ErrorDetail per failing IRI") {
          // malformed + knora-managed, one valid → 2 errors
          val malformedIri = "notAnIri"
          val knoraIri     = "http://www.knora.org/ontology/knora-base#TextValue"
          val validIri     = "https://example.com/valid"
          for {
            _ <- OntologyCacheFake.set(projectOntologyCacheData)
            _ <- ZIO.serviceWithZIO[KnoraProjectRepoInMemory](
                   _.save(org.knora.webapi.TestDataFactory.someProject.copy(id = testProjectIri)),
                 )
            result <- putProperty(
                        anythingOntologyIri,
                        anythingPropertyIri,
                        List(malformedIri, knoraIri, validIri),
                      )
          } yield assertTrue(
            result match {
              case Exit.Failure(cause) =>
                cause.failureOption match {
                  case Some(BadRequest(msg, errors)) =>
                    msg == "2 mapping IRI(s) failed validation." &&
                    errors.size == 2 &&
                    errors.forall(_.code == V3ErrorCode.invalid_ontology_mapping_iri)
                  case _ => false
                }
              case _ => false
            },
          )
        },
      ),
    ).provide(
      AppConfig.layer,
      AuthorizationRestService.layer,
      CacheManager.layer,
      IriConverter.layer,
      IriService.layer,
      KnoraGroupRepoInMemory.layer,
      KnoraGroupService.layer,
      KnoraProjectRepoInMemory.layer,
      KnoraProjectService.layer,
      KnoraUserRepoLive.layer,
      KnoraUserService.layer,
      LicenseRepo.layer,
      OntologyCacheFake.emptyCache,
      OntologyRepoLive.layer,
      TestDefinitionIris.converterLayer,
      PasswordService.layer,
      TestStringFormatter.layer,
      TriplestoreServiceInMemory.emptyLayer,
      V3Authorizer.layer,
      OntologyMappingRestService.layer,
    )
}
