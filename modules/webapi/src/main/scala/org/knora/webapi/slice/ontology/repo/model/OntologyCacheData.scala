/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo.model

import scala.language.strictEquality

import org.knora.webapi.slice.api.v2.ontologies.LastModificationDate
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.EntityIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition

/**
 * The in-memory cache of ontologies.
 *
 * @param ontologies                a map of ontology IRIs to ontologies.
 * @param classToSuperClassLookup   a lookup table of class IRIs to their potential super-classes.
 * @param classToSubclassLookup     a lookup table of class IRIs to their potential subclasses.
 * @param subPropertyOfRelations    a map of subproperties to their base properties.
 * @param superPropertyOfRelations  a map of base classes to their subproperties.
 * @param classDefinedInOntology    a map of class IRIs to the ontology where the class is defined
 * @param propertyDefinedInOntology a map of property IRIs to the ontology where the property is defined
 * @param entityDefinedInOntology   a map of entity IRIs (property or class) to the ontology where the entity is defined
 * @param standoffProperties        a set of standoff properties.
 */
case class OntologyCacheData(
  ontologies: Map[OntologyIri, Ontology],
  classToSuperClassLookup: Map[ClassRef, Seq[ClassRef]],
  classToSubclassLookup: Map[ClassRef, Set[ClassRef]],
  subPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]],
  superPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]],
  classDefinedInOntology: Map[ClassIri, OntologyIri],
  propertyDefinedInOntology: Map[PropertyIri, OntologyIri],
  entityDefinedInOntology: Map[EntityIri, OntologyIri],
  standoffProperties: Set[PropertyRef],
) {
  lazy val allPropertyDefs: Map[PropertyRef, PropertyDefinition] = ontologies.values
    .flatMap(_.properties.map { case (propertyIri, readPropertyInfo) =>
      propertyIri -> readPropertyInfo.definition
    })
    .toMap
  def ontologyLastModificationDate(ontologyIri: OntologyIri): Option[LastModificationDate] =
    ontologies
      .get(ontologyIri)
      .flatMap(_.metadata.lastModificationDate)
      .map(LastModificationDate.from)
}
object OntologyCacheData {
  val Empty = OntologyCacheData(
    ontologies = Map.empty,
    classToSuperClassLookup = Map.empty,
    classToSubclassLookup = Map.empty,
    subPropertyOfRelations = Map.empty,
    superPropertyOfRelations = Map.empty,
    classDefinedInOntology = Map.empty,
    propertyDefinedInOntology = Map.empty,
    entityDefinedInOntology = Map.empty,
    standoffProperties = Set.empty,
  )
}
