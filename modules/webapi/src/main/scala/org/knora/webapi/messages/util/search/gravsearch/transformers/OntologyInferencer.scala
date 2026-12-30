/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.transformers

import zio.*

import scala.language.strictEquality

import dsp.errors.GravsearchException
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.messages.util.search.gravsearch.transformers.SparqlTransformer.createInferenceVariable
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.search.SparqlIri

final case class OntologyInferencer(
  private val ontologyCache: OntologyCache,
) {
  private def inferSubclasses(
    statementPattern: StatementPattern[SparqlIri],
    cache: OntologyCacheData,
    limitInferenceToOntologies: Option[Set[OntologyIri]],
  ): IO[GravsearchException, Seq[QueryPattern[SparqlIri]]] = for {
    baseClassIri <-
      statementPattern.obj match {
        case iriRef: IriRef[SparqlIri] => ZIO.succeed(iriRef)
        case other                     =>
          ZIO.fail(GravsearchException(s"The object of rdf:type must be an IRI, but $other was used"))
      }
  } yield {
    // look up subclasses from ontology cache
    val knownSubClasses: Seq[ClassRef] = baseClassIri.iri match {
      case classRef: ClassRef => cache.classToSubclassLookup.getOrElse(classRef, Set(classRef)).toSeq
      case _                  => Seq.empty
    }

    // if provided, limit the child classes to those that belong to relevant ontologies
    val subClasses = limitInferenceToOntologies match {
      case None                       => knownSubClasses
      case Some(relevantOntologyIris) =>
        // filter the known subclasses against the relevant ontologies
        knownSubClasses.collect {
          case classIri: ClassIri if cache.classDefinedInOntology.get(classIri).exists(relevantOntologyIris.contains) =>
            classIri
        }
    }

    // Searches for a `?v a <subClassIRI>`, or if multiple subclasses are present, then
    // a `VALUES ?resTypes { <subClassIRI> }` statement is created with a `?v a ?resTypes`.
    val types = createInferenceVariable(statementPattern, "resTypes")
    if (subClasses.length > 1)
      Seq(ValuesPattern(types, subClasses.map(IriRef[SparqlIri](_)).toSet), statementPattern.copy(obj = types))
    else
      Seq(statementPattern)
  }

  private def inferSubproperties(
    statementPattern: StatementPattern[SparqlIri],
    predIri: SparqlIri,
    cache: OntologyCacheData,
    limitInferenceToOntologies: Option[Set[OntologyIri]],
  ): Seq[QueryPattern[SparqlIri]] = {
    // look up subproperties from ontology cache
    val knownSubProps: Seq[PropertyRef] = predIri match {
      case propertyRef: PropertyRef => cache.superPropertyOfRelations.getOrElse(propertyRef, Set(propertyRef)).toSeq
      case _                        => Seq.empty
    }

    // if provided, limit the child properties to those that belong to relevant ontologies
    val subProps = limitInferenceToOntologies match {
      case Some(ontologyIris) =>
        knownSubProps.collect {
          case propertyIri: PropertyIri
              if cache.propertyDefinedInOntology.get(propertyIri).exists(ontologyIris.contains) =>
            propertyIri
        }
      case None => knownSubProps
    }
    // Searches for a `?v <propertyIRI> ?b`, or if multiple propertyIRIs are present, then
    // a `VALUES ?subProp { <propertyIRI>+ }` statement is created with a `?a ?subProp ?b`.
    val subProp = createInferenceVariable(statementPattern, "subProp")
    if (subProps.length > 1) {
      Seq(ValuesPattern(subProp, subProps.map(IriRef[SparqlIri](_)).toSet), statementPattern.copy(pred = subProp))
    } else {
      // if no subproperties are available, the initial statement can be used
      Seq(statementPattern)
    }
  }

  /**
   * Transforms a statement in a WHERE clause for a triplestore that does not provide inference.
   *
   * @param statementPattern           the statement pattern.
   * @param simulateInference          `true` if RDFS inference should be simulated on basis of the ontology cache.
   * @param limitInferenceToOntologies a set of ontology IRIs, to which the simulated inference will be limited. If `None`, all possible inference will be done.
   * @return the statement pattern as expanded to work without inference.
   */
  def transformStatementInWhere(
    statementPattern: StatementPattern[SparqlIri],
    simulateInference: Boolean,
    limitInferenceToOntologies: Option[Set[OntologyIri]] = None,
  ): Task[Seq[QueryPattern[SparqlIri]]] =
    statementPattern.pred match {
      case iriRef: IriRef[SparqlIri] if iriRef.iri.value == OntologyConstants.KnoraBase.StandoffTagHasStartAncestor =>
        // Simulate knora-api:standoffTagHasStartAncestor, using knora-api:standoffTagHasStartParent.
        val pred = IriRef(KnownIris.KnoraBase.StandoffTagHasStartParent, Some('*'))
        ZIO.succeed(Seq(statementPattern.copy(pred = pred)))
      case iriRef: IriRef[SparqlIri] if simulateInference =>
        for {
          ontoCache             <- ontologyCache.getCacheData
          patternsWithInference <-
            if (iriRef.iri.value == OntologyConstants.Rdf.Type)
              inferSubclasses(statementPattern, ontoCache, limitInferenceToOntologies)
            else
              ZIO.succeed(
                inferSubproperties(
                  statementPattern,
                  iriRef.iri,
                  ontoCache,
                  limitInferenceToOntologies,
                ),
              )
        } yield patternsWithInference
      case _ =>
        // The predicate isn't a property IRI or no inference should be done, so no expansion needed.
        ZIO.succeed(Seq(statementPattern))
    }
}

object OntologyInferencer {
  val layer = ZLayer.derive[OntologyInferencer]
}
