/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.ontology.domain

import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.model.Cardinality
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.domain.model.OntologyMetadata
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData

object OntologyCacheDataBuilder {

  case class Builder(ocd: OntologyCacheData = empty) {
    def addOntology(ontology: Ontology): Builder =
      copy(ocd.copy(ontologies = ocd.ontologies + (ontology.ontologyIri -> ontology)))

    def addOntology(ontology: OntologyBuilder.Builder): Builder = addOntology(ontology.build)

    def build: OntologyCacheData = ocd
  }

  val empty: OntologyCacheData = OntologyCacheData.Empty

  val builder: Builder = Builder(empty)

  def builder(ontologyIri: OntologyIri): Builder = Builder(empty).addOntology(OntologyBuilder.builder(ontologyIri))

  def cardinalitiesMap(propertyIri: PropertyIri, cardinality: Cardinality): Map[PropertyRef, KnoraCardinalityInfo] =
    Map(propertyIri -> KnoraCardinalityInfo(cardinality))
}

object OntologyBuilder {
  case class Builder(ontology: Ontology) {

    def addClassInfo(info: ClassInfo): Builder =
      copy(ontology.copy(classes = ontology.classes + (info.classIri -> info)))

    def addClassInfo(infoBuilder: ClassInfoBuilder.Builder): Builder = addClassInfo(infoBuilder.build)

    def addPropertyInfo(info: PropertyInfo): Builder =
      copy(ontology.copy(properties = ontology.properties + (info.propertyIri -> info)))

    def assignToProject(projectIri: ProjectIri): Builder =
      copy(ontology.copy(metadata = ontology.metadata.copy(projectIri = Some(projectIri))))

    def build: Ontology = ontology
  }

  def builder(ontologyIri: InternalIri): Builder = builder(OntologyIri.unsafeFrom(ontologyIri.value))

  def builder(ontologyIri: OntologyIri): Builder = Builder(Ontology(OntologyMetadata(ontologyIri)))
}

object ClassInfoBuilder {

  case class Builder(info: ClassInfo) {
    def build: ClassInfo = info

    def setSuperClassIri(iri: ClassIri): Builder = copy(info.copy(allBaseClasses = List(iri)))

    def setInheritedCardinalities(cardinalities: Map[PropertyRef, KnoraCardinalityInfo]): Builder =
      copy(info.copy(inheritedCardinalities = cardinalities))

    def addSuperClass(classIri: InternalIri): Builder = addSuperClass(ClassIri.unsafeFrom(classIri.value))

    def addSuperClass(classIri: ClassIri): Builder =
      copy(info.copy(allBaseClasses = info.allBaseClasses.prepended[ClassRef](classIri)))

    def addProperty(propertyIri: InternalIri, cardinality: Cardinality): Builder =
      addProperty(PropertyIri.unsafeFrom(propertyIri.value), cardinality)

    def addProperty(propertyIri: PropertyRef, cardinality: Cardinality): Builder = copy(
      info.copy(definition =
        info.definition.copy(directCardinalities =
          info.definition.directCardinalities + (propertyIri -> KnoraCardinalityInfo(cardinality)),
        ),
      ),
    )
  }

  def builder(classIri: InternalIri): Builder = builder(ClassIri.unsafeFrom(classIri.value))

  def builder(classIri: ClassIri): Builder =
    Builder(ClassInfo(ClassDefinition(classIri), allBaseClasses = List(classIri)))
}

object PropertyInfoBuilder {

  case class Builder(info: PropertyInfo) {
    def build: PropertyInfo = info
  }

  def builder(propertyIri: PropertyIri): Builder = Builder(PropertyInfo(PropertyDefinition(propertyIri)))
}
