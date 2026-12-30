/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3.ontology

import zio.*

import scala.language.strictEquality

import org.knora.webapi.ApiV2Complex
import org.knora.webapi.responders.IriLocker
import org.knora.webapi.slice.api.v2.IriDto
import org.knora.webapi.slice.api.v3.*
import org.knora.webapi.slice.common.api.ProjectAdminGrant
import org.knora.webapi.slice.common.api.ProjectCandidate
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.DefinitionRef
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.domain.model.OntologyMappingExternalIri
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.ontology.domain.service.ReadIri
import org.knora.webapi.slice.ontology.repo.AddMappingQuery
import org.knora.webapi.slice.ontology.repo.MappingPredicate
import org.knora.webapi.slice.ontology.repo.RemoveMappingQuery
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.ontology.repo.service.OntologyCache.ONTOLOGY_CACHE_LOCK_IRI
import org.knora.webapi.store.triplestore.api.TriplestoreService

final class OntologyMappingRestService(
  auth: V3Authorizer,
  iris: RequestIris,
  converter: DefinitionIriConverter,
  ontologyRepo: OntologyRepo,
  ontologyCache: OntologyCache,
  triplestore: TriplestoreService,
) {

  private val MaxMappingsPerRequest = 100

  private def show(iri: DefinitionRef): String = converter.write(iri, ApiV2Complex).value

  private val rdfsLabel   = KnownIris.Rdfs.Label
  private val rdfsComment = KnownIris.Rdfs.Comment

  /** PUT class mapping */
  def putClassMapping(
    candidate: ProjectCandidate,
  )(
    ontologyIriDto: IriDto,
    classIriDto: IriDto,
    request: AddClassMappingsRequest,
  ): IO[V3ErrorInfo, ClassMappingResponse] =
    for {
      // Validation precedes auth intentionally: malformed requests are rejected cheaply before a DB lookup.
      // Authenticated non-admins can observe the 100-IRI limit via HTTP 400; this is accepted low-severity behaviour.
      _ <- ZIO
             .fail(BadRequest("'mappings' must contain at least one IRI."))
             .unless(request.mappings.nonEmpty)
      _ <-
        ZIO
          .fail(
            BadRequest(s"'mappings' must contain at most $MaxMappingsPerRequest IRIs (got ${request.mappings.size})."),
          )
          .unless(request.mappings.size <= MaxMappingsPerRequest)
      ontologyIri <- ZIO.fromEither(iris.complexOntology(ontologyIriDto.value)).mapError(BadRequest(_))
      classIri    <- ZIO.fromEither(iris.complexClass(classIriDto.value)).mapError(BadRequest(_))
      ontology    <- lookupOntology(ontologyIri)
      _           <- authorizeByProject(candidate, ontology)
      _           <- ZIO.fail(classNotFound(classIri, ontologyIri)).unless(classIri.ontologyIri == ontologyIri)
      // lookupClass and IRI validation all run inside the lock so
      // the entity-existence check and validation snapshot are atomic with the write.
      response <- withOntologyLock(for
                    _        <- lookupClass(classIri, ontologyIri)
                    mappings <- ZIO
                                  .validate(request.mappings)(validateExternalIri)
                                  .mapError(errors =>
                                    BadRequest(
                                      s"${errors.size} mapping IRI(s) failed validation.",
                                      Chunk.fromIterable(errors),
                                    ),
                                  )
                    update <-
                      AddMappingQuery.build(ontologyIri, classIri, MappingPredicate.SubClassOf, mappings)
                    _ <-
                      ontologyCache
                        .refreshAfter(triplestore.query(update))
                        .tapError(e =>
                          ZIO.logError(
                            s"PUT class mapping failed for ${show(classIri)} in ${show(ontologyIri)}: ${e.getMessage}",
                          ),
                        )
                        .orDie
                    r <- buildClassResponse(ontologyIri, classIri)
                  yield r)
    } yield response

  /** DELETE class mapping */
  def deleteClassMapping(
    candidate: ProjectCandidate,
  )(ontologyIriDto: IriDto, classIriDto: IriDto, mappingIriDto: IriDto): IO[V3ErrorInfo, ClassMappingResponse] =
    for {
      ontologyIri <- ZIO.fromEither(iris.complexOntology(ontologyIriDto.value)).mapError(BadRequest(_))
      classIri    <- ZIO.fromEither(iris.complexClass(classIriDto.value)).mapError(BadRequest(_))
      ontology    <- lookupOntology(ontologyIri)
      _           <- authorizeByProject(candidate, ontology)
      _           <- ZIO.fail(classNotFound(classIri, ontologyIri)).unless(classIri.ontologyIri == ontologyIri)
      // lookupClass and IRI validation all run inside the lock so
      // the entity-existence check and validation snapshot are atomic with the write.
      response <-
        withOntologyLock(for
          _      <- lookupClass(classIri, ontologyIri)
          extIri <- validateExternalIri(mappingIriDto.value)
                      .mapError(detail => BadRequest(detail.code, detail.message, detail.details))
          update <-
            RemoveMappingQuery.build(ontologyIri, classIri, MappingPredicate.SubClassOf, extIri)
          _ <- ontologyCache
                 .refreshAfter(triplestore.query(update))
                 .tapError(e =>
                   ZIO.logError(
                     s"DELETE class mapping failed for ${show(classIri)} in ${show(ontologyIri)}: ${e.getMessage}",
                   ),
                 )
                 .orDie
          r <- buildClassResponse(ontologyIri, classIri)
        yield r)
    } yield response

  /** PUT property mapping */
  def putPropertyMapping(
    candidate: ProjectCandidate,
  )(
    ontologyIriDto: IriDto,
    propertyIriDto: IriDto,
    request: AddPropertyMappingsRequest,
  ): IO[V3ErrorInfo, PropertyMappingResponse] =
    for {
      // Validation precedes auth intentionally: malformed requests are rejected cheaply before a DB lookup.
      // Authenticated non-admins can observe the 100-IRI limit via HTTP 400; this is accepted low-severity behaviour.
      _ <- ZIO
             .fail(BadRequest("'mappings' must contain at least one IRI."))
             .unless(request.mappings.nonEmpty)
      _ <-
        ZIO
          .fail(
            BadRequest(s"'mappings' must contain at most $MaxMappingsPerRequest IRIs (got ${request.mappings.size})."),
          )
          .unless(request.mappings.size <= MaxMappingsPerRequest)
      ontologyIri <- ZIO.fromEither(iris.complexOntology(ontologyIriDto.value)).mapError(BadRequest(_))
      propertyIri <- ZIO.fromEither(iris.complexProperty(propertyIriDto.value)).mapError(BadRequest(_))
      ontology    <- lookupOntology(ontologyIri)
      _           <- authorizeByProject(candidate, ontology)
      _           <- ZIO.fail(propertyNotFound(propertyIri, ontologyIri)).unless(propertyIri.ontologyIri == ontologyIri)
      // lookupProperty and IRI validation all run inside the lock so
      // the entity-existence check and validation snapshot are atomic with the write.
      response <-
        withOntologyLock(for
          _        <- lookupProperty(propertyIri, ontologyIri)
          mappings <- ZIO
                        .validate(request.mappings)(validateExternalIri)
                        .mapError(errors =>
                          BadRequest(
                            s"${errors.size} mapping IRI(s) failed validation.",
                            Chunk.fromIterable(errors),
                          ),
                        )
          update <-
            AddMappingQuery.build(ontologyIri, propertyIri, MappingPredicate.SubPropertyOf, mappings)
          _ <- ontologyCache
                 .refreshAfter(triplestore.query(update))
                 .tapError(e =>
                   ZIO.logError(
                     s"PUT property mapping failed for ${show(propertyIri)} in ${show(ontologyIri)}: ${e.getMessage}",
                   ),
                 )
                 .orDie
          r <- buildPropertyResponse(ontologyIri, propertyIri)
        yield r)
    } yield response

  /** DELETE property mapping */
  def deletePropertyMapping(
    candidate: ProjectCandidate,
  )(
    ontologyIriDto: IriDto,
    propertyIriDto: IriDto,
    mappingIriDto: IriDto,
  ): IO[V3ErrorInfo, PropertyMappingResponse] =
    for {
      ontologyIri <- ZIO.fromEither(iris.complexOntology(ontologyIriDto.value)).mapError(BadRequest(_))
      propertyIri <- ZIO.fromEither(iris.complexProperty(propertyIriDto.value)).mapError(BadRequest(_))
      ontology    <- lookupOntology(ontologyIri)
      _           <- authorizeByProject(candidate, ontology)
      _           <- ZIO.fail(propertyNotFound(propertyIri, ontologyIri)).unless(propertyIri.ontologyIri == ontologyIri)
      // lookupProperty and IRI validation all run inside the lock so
      // the entity-existence check and validation snapshot are atomic with the write.
      response <-
        withOntologyLock(for
          _      <- lookupProperty(propertyIri, ontologyIri)
          extIri <- validateExternalIri(mappingIriDto.value)
                      .mapError(detail => BadRequest(detail.code, detail.message, detail.details))
          update <-
            RemoveMappingQuery
              .build(ontologyIri, propertyIri, MappingPredicate.SubPropertyOf, extIri)
          _ <- ontologyCache
                 .refreshAfter(triplestore.query(update))
                 .tapError(e =>
                   ZIO.logError(
                     s"DELETE property mapping failed for ${show(propertyIri)} in ${show(ontologyIri)}: ${e.getMessage}",
                   ),
                 )
                 .orDie
          r <- buildPropertyResponse(ontologyIri, propertyIri)
        yield r)
    } yield response

  /** Runs [[action]] inside the ontology-cache lock, escalating lock failures to defects. */
  private def withOntologyLock[A](action: IO[V3ErrorInfo, A]): IO[V3ErrorInfo, A] =
    Random.nextUUID.flatMap { requestId =>
      IriLocker
        .runWithIriLock(requestId, ONTOLOGY_CACHE_LOCK_IRI)(action.either)
        .orDie
        .flatMap(ZIO.fromEither(_))
    }

  private def validateExternalIri(iriStr: String): IO[ErrorDetail, OntologyMappingExternalIri] =
    ZIO
      .fromEither(OntologyMappingExternalIri.from(iriStr).flatMap(notOwnDefinition))
      .mapError(msg => ErrorDetail(V3ErrorCode.invalid_ontology_mapping_iri, msg, Map("iri" -> iriStr)))

  private def notOwnDefinition(iri: OntologyMappingExternalIri): Either[String, OntologyMappingExternalIri] =
    converter.read(iri.value) match {
      case Right(ReadIri.External(_)) => Right(iri)
      case Left(msg)                  => Left(msg)
      case _                          => Left(s"OntologyMappingExternalIri must not be an IRI of this server: ${iri.value}")
    }

  private def lookupOntology(ontologyIri: OntologyIri): IO[NotFound, Ontology] =
    // Repository failures are infrastructure errors; escalate to fiber defect (HTTP 500).
    ontologyRepo.findById(ontologyIri).orDie.someOrFail(NotFound.ontology(show(ontologyIri)))

  private def lookupClass(classIri: ClassIri, ontologyIri: OntologyIri): IO[NotFound, ClassInfo] =
    // Repository failures are infrastructure errors; escalate to fiber defect (HTTP 500).
    ontologyRepo.findClassBy(classIri).orDie.someOrFail(classNotFound(classIri, ontologyIri))

  private def lookupProperty(propertyIri: PropertyIri, ontologyIri: OntologyIri): IO[NotFound, PropertyInfo] =
    // Repository failures are infrastructure errors; escalate to fiber defect (HTTP 500).
    ontologyRepo.findProperty(propertyIri).orDie.someOrFail(propertyNotFound(propertyIri, ontologyIri))

  private def authorizeByProject(
    candidate: ProjectCandidate,
    ontology: Ontology,
  ): IO[V3ErrorInfo, ProjectAdminGrant] =
    ontology.projectIri match {
      case None             => ZIO.fail(Forbidden("Cannot modify a system ontology."))
      case Some(projectIri) =>
        auth.authorizeProjectAdminById(candidate, projectIri)
    }

  private def classNotFound(classIri: ClassIri, ontologyIri: OntologyIri): NotFound = {
    val code: V3ErrorCode.NotFounds = V3ErrorCode.class_not_found
    NotFound(
      code,
      code.template.replace("{id}", show(classIri)).replace("{ontologyIri}", show(ontologyIri)),
      Map("id" -> show(classIri), "ontologyIri" -> show(ontologyIri)),
    )
  }

  private def propertyNotFound(propertyIri: PropertyIri, ontologyIri: OntologyIri): NotFound = {
    val code: V3ErrorCode.NotFounds = V3ErrorCode.property_not_found
    NotFound(
      code,
      code.template.replace("{id}", show(propertyIri)).replace("{ontologyIri}", show(ontologyIri)),
      Map("id" -> show(propertyIri), "ontologyIri" -> show(ontologyIri)),
    )
  }

  /** Loads the ontology from the cache and resolves its [[lastModificationDate]], defaulting to EPOCH if absent. */
  private def resolveOntologyAndLmd(ontologyIri: OntologyIri): UIO[java.time.Instant] =
    ontologyRepo
      .findById(ontologyIri)
      .someOrFail(new RuntimeException(s"Ontology ${show(ontologyIri)} missing from cache after update"))
      .orDie
      .flatMap { ontology =>
        val lmdOpt = ontology.metadata.lastModificationDate
        ZIO
          .logWarning(s"Ontology ${show(ontologyIri)} has no lastModificationDate; returning Instant.EPOCH")
          .unless(lmdOpt.isDefined)
          .as(lmdOpt.getOrElse(java.time.Instant.EPOCH))
      }

  private def buildClassResponse(ontologyIri: OntologyIri, classIri: ClassIri): UIO[ClassMappingResponse] =
    for {
      lmd       <- resolveOntologyAndLmd(ontologyIri)
      classInfo <- ontologyRepo
                     .findClassBy(classIri)
                     .someOrFail(new RuntimeException(s"Class ${show(classIri)} missing from cache after update"))
                     .orDie
    } yield ClassMappingResponse(
      classIri = show(classIri),
      ontologyIri = show(ontologyIri),
      subClassOf = classInfo.definition.subClassOf.toList.map(show).sorted,
      label = classInfo.definition.predicates.get(rdfsLabel).flatMap(LanguageStringDto.from).toList,
      comment = classInfo.definition.predicates.get(rdfsComment).flatMap(LanguageStringDto.from).toList,
      lastModificationDate = lmd,
    )

  private def buildPropertyResponse(
    ontologyIri: OntologyIri,
    propertyIri: PropertyIri,
  ): UIO[PropertyMappingResponse] =
    for {
      lmd          <- resolveOntologyAndLmd(ontologyIri)
      propertyInfo <-
        ontologyRepo
          .findProperty(propertyIri)
          .someOrFail(new RuntimeException(s"Property ${show(propertyIri)} missing from cache after update"))
          .orDie
    } yield PropertyMappingResponse(
      propertyIri = show(propertyIri),
      ontologyIri = show(ontologyIri),
      subPropertyOf = propertyInfo.definition.subPropertyOf.toList.map(show).sorted,
      label = propertyInfo.definition.predicates.get(rdfsLabel).flatMap(LanguageStringDto.from).toList,
      comment = propertyInfo.definition.predicates.get(rdfsComment).flatMap(LanguageStringDto.from).toList,
      lastModificationDate = lmd,
    )
}

object OntologyMappingRestService {
  val layer = ZLayer.derive[OntologyMappingRestService]
}
