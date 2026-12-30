/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.prequery

import zio.*

import scala.language.strictEquality

import dsp.errors.InconsistentRepositoryDataException
import org.knora.webapi.messages.util.search.BindPattern
import org.knora.webapi.messages.util.search.Entity
import org.knora.webapi.messages.util.search.FilterNotExistsPattern
import org.knora.webapi.messages.util.search.IriRef
import org.knora.webapi.messages.util.search.MinusPattern
import org.knora.webapi.messages.util.search.OptionalPattern
import org.knora.webapi.messages.util.search.QueryPattern
import org.knora.webapi.messages.util.search.SelectQueryColumn
import org.knora.webapi.messages.util.search.StatementPattern
import org.knora.webapi.messages.util.search.UnionPattern
import org.knora.webapi.messages.util.search.WhereClause
import org.knora.webapi.messages.util.search.XsdLiteral
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.common.iri.DataIri
import org.knora.webapi.slice.common.iri.EntityIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.OntologyOwner
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.search.QueriedEntity
import org.knora.webapi.slice.search.QueryIri

final case class InferenceOptimizationService(
  private val projectService: ProjectService,
  private val ontologyCache: OntologyCache,
) {

  /**
   * Helper method that analyzed an RDF Entity and returns a sequence of Ontology IRIs that are being referenced by the entity.
   * If an IRI appears that can not be resolved by the ontology cache, it will check if the IRI points to project data;
   * if so, all ontologies defined by the project to which the data belongs, will be included in the results.
   *
   * @param entity       an RDF entity.
   * @param map          a map of entity IRIs to the IRIs of the ontology where they are defined.
   * @return a sequence of ontology IRIs which relate to the input RDF entity.
   */
  private def resolveEntity(
    entity: Entity[QueryIri],
    map: Map[EntityIri, OntologyIri],
  ): Task[Seq[OntologyIri]] =
    entity match {
      case IriRef(iri: QueriedEntity, _) =>
        Seq(iri.asClass, iri.asProperty).flatMap(map.get).headOption match {
          case Some(ontologyIri) => ZIO.succeed(Seq(ontologyIri))
          case None              =>
            iri.ontologyIri.owner match {
              case OntologyOwner.BuiltIn            => ZIO.succeed(Seq.empty)
              case OntologyOwner.Project(shortcode) => findProjectOntologies(shortcode)
            }
        }
      case IriRef(iri: DataIri, _) => ZIO.foreach(iri.shortcode.toSeq)(findProjectOntologies).map(_.flatten)
      case _                       => ZIO.succeed(Seq.empty)
    }

  private def findProjectOntologies(shortcode: Shortcode): Task[Seq[OntologyIri]] =
    projectService.findByShortcode(shortcode).flatMap { project =>
      ZIO.foreach(project.toSeq.flatMap(_.ontologies))(iri =>
        ZIO.fromEither(OntologyIri.from(iri)).mapError(InconsistentRepositoryDataException(_)),
      )
    }

  /**
   * Extracts all ontologies that are relevant to a gravsearch query, in order to allow optimized cache-based inference simulation.
   *
   * @param whereClause  the WHERE-clause of a gravsearch query.
   * @return a set of ontology IRIs relevant to the query, or `None`, if no meaningful result could be produced.
   *         In the latter case, inference should be done on the basis of all available ontologies.
   */
  def getOntologiesRelevantForInference(whereClause: WhereClause[QueryIri]): Task[Option[Set[OntologyIri]]] = {
    // gets a sequence of [[QueryPattern]] and returns the set of entities that the patterns consist of
    def getEntities(patterns: Seq[QueryPattern[QueryIri]]): Seq[Entity[QueryIri]] =
      patterns.flatMap { pattern =>
        pattern match {
          case BindPattern(_, entity: (IriRef[QueryIri] | XsdLiteral[QueryIri] | SelectQueryColumn)) => List(entity)
          case UnionPattern(blocks)                                                                  => blocks.flatMap(block => getEntities(block))
          case StatementPattern(subj, pred, obj)                                                     => List(subj, pred, obj)
          case FilterNotExistsPattern(patterns)                                                      => getEntities(patterns)
          case MinusPattern(patterns)                                                                => getEntities(patterns)
          case OptionalPattern(patterns)                                                             => getEntities(patterns)
          case _                                                                                     => List.empty
        }
      }

    // get the entities for all patterns in the WHERE clause
    val entities = getEntities(whereClause.patterns)

    for {
      ontoCache <- ontologyCache.getCacheData
      // from the cache, get the map from entity to the ontology where the entity is defined
      entityMap = ontoCache.entityDefinedInOntology
      // resolve all entities from the WHERE clause to the ontology where they are defined
      relevantOntologies     <- ZIO.foreach(entities)(resolveEntity(_, entityMap))
      relevantOntologiesSet   = relevantOntologies.flatten.toSet
      relevantOntologiesMaybe =
        relevantOntologiesSet match {
          case ontologies =>
            // if only knora-base was found, then None should be returned too
            if (ontologies == Set(KnownIris.KnoraBase.Ontology)) None
            // in all other cases, it should be made sure that knora-base is contained in the result
            else Some(ontologies + KnownIris.KnoraBase.Ontology)
        }
    } yield relevantOntologiesMaybe
  }
}

object InferenceOptimizationService {
  val layer = ZLayer.derive[InferenceOptimizationService]
}
