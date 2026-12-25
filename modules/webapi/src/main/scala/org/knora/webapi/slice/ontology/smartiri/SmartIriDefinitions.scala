/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.ontology.smartiri

import scala.collection.mutable
import scala.language.strictEquality

import dsp.errors.InconsistentRepositoryDataException
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.InternalSchema
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.store.triplestoremessages.BooleanLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.OntologyLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.SmartIriLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.v2.responder.ontologymessages.ClassInfoContentV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OntologyMetadataV2
import org.knora.webapi.messages.v2.responder.ontologymessages.PredicateInfoV2
import org.knora.webapi.messages.v2.responder.ontologymessages.PropertyInfoContentV2
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadClassInfoV2
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadOntologyV2
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadPropertyInfoV2
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ApiRef
import org.knora.webapi.slice.common.iri.DefinitionIri
import org.knora.webapi.slice.common.iri.DefinitionRef
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.api.ApiClass
import org.knora.webapi.slice.ontology.api.ApiIriObject
import org.knora.webapi.slice.ontology.api.ApiPredicate
import org.knora.webapi.slice.ontology.api.ApiProperty
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.IriObject
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.domain.model.Predicate
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.domain.service.SmartIriBridge

final class SmartIriDefinitions(bridge: SmartIriBridge) {

  private val converted = mutable.HashMap.empty[String, SmartIri]

  def iri(iri: DefinitionRef | ApiRef): SmartIri = converted.getOrElseUpdate(
    iri.value,
    iri match {
      case it: (DefinitionIri | ApiIri) => bridge.toSmartIri(it)
      case it: ExternalIri              =>
        bridge.toSmartIri(it).fold(msg => throw InconsistentRepositoryDataException(msg), identity)
    },
  )

  def ontology(ontology: Ontology): ReadOntologyV2 = ReadOntologyV2(
    ontologyMetadata = OntologyMetadataV2(
      ontologyIri = iri(ontology.ontologyIri),
      projectIri = ontology.projectIri,
      label = ontology.metadata.label,
      comment = ontology.metadata.comment,
      lastModificationDate = ontology.metadata.lastModificationDate,
      ontologyVersion = ontology.metadata.ontologyVersion,
    ),
    classes = ontology.classes.map((classIri, info) => iri(classIri) -> classInfo(info)),
    properties = ontology.properties.map((propertyIri, info) => iri(propertyIri) -> propertyInfo(info)),
  )

  def classInfo(info: ClassInfo): ReadClassInfoV2 = ReadClassInfoV2(
    entityInfoContent = ClassInfoContentV2(
      classIri = iri(info.classIri),
      predicates = predicates(info.definition.predicates),
      directCardinalities = byIri(info.definition.directCardinalities),
      subClassOf = info.definition.subClassOf.map(iri),
      ontologySchema = InternalSchema,
    ),
    allBaseClasses = info.allBaseClasses.map(iri),
    isResourceClass = info.isResourceClass,
    isStandoffClass = info.isStandoffClass,
    isValueClass = info.isValueClass,
    canBeInstantiated = info.canBeInstantiated,
    inheritedCardinalities = byIri(info.inheritedCardinalities),
    standoffDataType = info.standoffDataType,
    knoraResourceProperties = info.knoraResourceProperties.map(iri),
    linkProperties = info.linkProperties.map(iri),
    linkValueProperties = info.linkValueProperties.map(iri),
    fileValueProperties = info.fileValueProperties.map(iri),
  )

  def propertyInfo(info: PropertyInfo): ReadPropertyInfoV2 = ReadPropertyInfoV2(
    entityInfoContent = PropertyInfoContentV2(
      propertyIri = iri(info.propertyIri),
      predicates = predicates(info.definition.predicates),
      subPropertyOf = info.definition.subPropertyOf.map(iri),
      ontologySchema = InternalSchema,
    ),
    isResourceProp = info.isResourceProp,
    isEditable = info.isEditable,
    isLinkProp = info.isLinkProp,
    isLinkValueProp = info.isLinkValueProp,
    isFileValueProp = info.isFileValueProp,
    isStandoffInternalReferenceProperty = info.isStandoffInternalReferenceProperty,
  )

  def apiClass(definition: ApiClass, schema: ApiV2Schema): ReadClassInfoV2 = ReadClassInfoV2(
    entityInfoContent = ClassInfoContentV2(
      classIri = iri(definition.iri),
      predicates = definition.predicates.map(apiPredicate),
      directCardinalities = byIri(definition.directCardinalities),
      subClassOf = definition.subClassOf.map(iri),
      ontologySchema = schema,
    ),
    allBaseClasses = definition.allBaseClasses.map(iri),
    isResourceClass = definition.isResourceClass,
    isStandoffClass = definition.isStandoffClass,
    isValueClass = definition.isValueClass,
    canBeInstantiated = definition.canBeInstantiated,
    inheritedCardinalities = byIri(definition.inheritedCardinalities),
  )

  def apiProperty(definition: ApiProperty, schema: ApiV2Schema): ReadPropertyInfoV2 = ReadPropertyInfoV2(
    entityInfoContent = PropertyInfoContentV2(
      propertyIri = iri(definition.iri),
      predicates = definition.predicates.map(apiPredicate),
      subPropertyOf = definition.subPropertyOf.map(iri),
      ontologySchema = schema,
    ),
    isResourceProp = definition.isResourceProp,
    isEditable = definition.isEditable,
    isLinkProp = definition.isLinkProp,
    isLinkValueProp = definition.isLinkValueProp,
    isFileValueProp = definition.isFileValueProp,
  )

  private def byIri[K <: DefinitionRef | ApiRef, V](map: Map[K, V]): Map[SmartIri, V] =
    map.map((key, value) => iri(key) -> value)

  private def predicates(predicates: Map[PropertyRef, Predicate]): Map[SmartIri, PredicateInfoV2] =
    predicates.map { (predicateIri, predicate) =>
      val objects = predicate.objects.map[OntologyLiteralV2] {
        case IriObject(objectIri)                          => SmartIriLiteralV2(iri(objectIri))
        case literal: (StringLiteralV2 | BooleanLiteralV2) => literal
      }
      iri(predicateIri) -> PredicateInfoV2(iri(predicateIri), objects)
    }

  private def apiPredicate(
    predicateIri: ApiRef,
    predicate: ApiPredicate,
  ): (SmartIri, PredicateInfoV2) = {
    val objects = predicate.objects.map[OntologyLiteralV2] {
      case ApiIriObject(objectIri)                       => SmartIriLiteralV2(iri(objectIri))
      case literal: (StringLiteralV2 | BooleanLiteralV2) => literal
    }
    iri(predicateIri) -> PredicateInfoV2(iri(predicateIri), objects)
  }
}
