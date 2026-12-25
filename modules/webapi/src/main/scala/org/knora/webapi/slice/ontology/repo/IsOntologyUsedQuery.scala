/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import scala.language.strictEquality

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.DefinitionIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select

object IsOntologyUsedQuery {

  def build(
    ontologyIri: OntologyIri,
    classIris: Set[ClassIri],
    propertyIris: Set[PropertyIri],
  ): Select = {
    val ontologyGraph = internalIri(ontologyIri)
    val usages        =
      propertyIris.toList.map(internalIri).flatMap { property =>
        List(sparql"?s $property ?o .", referencedInOtherOntology(property, ontologyGraph))
      } ++ classIris.toList.map(internalIri).flatMap { cls =>
        List(sparql"?s a $cls .", referencedInOtherOntology(cls, ontologyGraph))
      }

    Select(
      sparql"""|PREFIX owl: <http://www.w3.org/2002/07/owl#>
               |
               |SELECT DISTINCT ?s
               |WHERE {
               |  ${if (usages.isEmpty) Fragment.empty else Fragments.union(usages*)}
               |}
               |LIMIT 100""".render,
    )
  }

  private def referencedInOtherOntology(entity: Iri, ontologyGraph: Iri): Fragment =
    sparql"""|GRAPH ?g {
             |  ?ontology a owl:Ontology .
             |  ?s ?pred $entity .
             |}
             |FILTER(?g != $ontologyGraph)"""

  private def internalIri(iri: DefinitionIri): Iri = Iri.unsafeFrom(iri.value)
}
