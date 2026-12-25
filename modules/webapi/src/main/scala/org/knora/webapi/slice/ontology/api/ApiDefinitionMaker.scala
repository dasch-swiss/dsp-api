/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.api

import zio.*

import scala.language.strictEquality

import org.knora.webapi.ApiV2Schema
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.InternalSchema
import org.knora.webapi.messages.OntologyConstants.CorrespondingIris
import org.knora.webapi.messages.store.triplestoremessages.BooleanLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.util.rdf.OntologyPrefix
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ApiRef
import org.knora.webapi.slice.common.iri.EntityIri
import org.knora.webapi.slice.common.iri.EntityRef
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyOwner
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.IndividualDefinition
import org.knora.webapi.slice.ontology.domain.model.IriObject
import org.knora.webapi.slice.ontology.domain.model.OntologyMetadata
import org.knora.webapi.slice.ontology.domain.model.Predicate
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter

final class ApiDefinitionMaker(converter: DefinitionIriConverter) {

  private val ontologiesWithoutPrefix = Set(KnownIris.KnoraBase.Ontology, KnownIris.SalsahGui.Ontology)

  def makeOntology(response: OntologyResponse, schema: ApiV2Schema): ApiOntology = {
    val rules            = ApiOntologyRules.of(schema)
    val ontology         = response.ontology
    val isWrittenByRules = ApiOntologyRules.appliesTo(ontology.ontologyIri)
    val addsApiEntities  = isWrittenByRules && response.isWholeOntology

    val classInfos = ontology.classes.values.filterNot { info =>
      isWrittenByRules &&
      (rules.internalClassesToRemove.contains(info.classIri) || (schema == ApiV2Simple && info.isStandoffClass))
    }
    val propertyInfos = ontology.properties.values.filterNot { info =>
      (schema == ApiV2Simple && info.isLinkValueProp) ||
      (isWrittenByRules && rules.internalPropertiesToRemove.contains(info.propertyIri))
    }

    val classes = byIri(classInfos.map(makeClass(_, schema))) ++
      response.apiOnlyClasses ++ (if addsApiEntities then rules.externalClassesToAdd else Map.empty)
    val properties = byIri(propertyInfos.map(makeProperty(_, schema))) ++
      response.apiOnlyProperties ++ (if addsApiEntities then rules.externalPropertiesToAdd else Map.empty)
    val individuals = byIri(ontology.individuals.values.map(makeIndividual(_, schema)))

    ApiOntology(
      schema = schema,
      metadata = if isWrittenByRules then rules.ontologyMetadata else makeMetadata(ontology.metadata, schema),
      entities = Seq(classes, properties, individuals).flatMap(_.values),
      prefixes = prefixesFor(classInfos.flatMap(refsOf(_, rules)) ++ propertyInfos.flatMap(refsOf(_, rules)), schema),
      userLang = response.userLang,
    )
  }

  def makeMetadata(metadata: OntologyMetadata, schema: ApiV2Schema): ApiOntologyMetadata =
    if metadata.ontologyIri == KnownIris.KnoraBase.Ontology then ApiOntologyRules.of(schema).ontologyMetadata
    else
      ApiOntologyMetadata(
        iri = converter.write(metadata.ontologyIri, schema),
        owner = metadata.ontologyIri.owner,
        projectIri = metadata.projectIri,
        label = metadata.label,
        comment = metadata.comment,
        lastModificationDate = metadata.lastModificationDate,
      )

  def makeClass(info: ClassInfo, schema: ApiV2Schema): ApiClass = {
    val rules      = ApiOntologyRules.of(schema)
    val definition = info.definition
    val iri        = converter.write(info.classIri, schema)

    def addedTo(classIri: ApiRef) = rules.externalCardinalitiesToAdd.getOrElse(classIri, Map.empty)

    ApiClass(
      iri = iri,
      predicates = writePredicates(definition.predicates, schema),
      directCardinalities = writeCardinalities(definition.directCardinalities, info, rules) ++ addedTo(iri),
      inheritedCardinalities = writeCardinalities(info.inheritedCardinalities, info, rules) ++
        info.allBaseClasses.flatMap(baseClass => addedTo(converter.write(baseClass, schema))),
      subClassOf = (definition.subClassOf -- rules.internalClassesToRemove).map(converter.write(_, schema)),
      allBaseClasses = info.allBaseClasses.diff(rules.internalClassesToRemove.toSeq).map(converter.write(_, schema)),
      isResourceClass = info.isResourceClass,
      isStandoffClass = info.isStandoffClass,
      isValueClass = info.isValueClass,
      canBeInstantiated = info.canBeInstantiated,
    )
  }

  def makeProperty(info: PropertyInfo, schema: ApiV2Schema): ApiProperty = {
    val rules      = ApiOntologyRules.of(schema)
    val definition = info.definition
    ApiProperty(
      iri = converter.write(info.propertyIri, schema),
      predicates = writePredicates(withApiRdfType(definition, schema), schema),
      subPropertyOf = (definition.subPropertyOf -- rules.internalPropertiesToRemove).map(converter.write(_, schema)),
      isResourceProp = info.isResourceProp,
      isEditable = info.isEditable,
      isLinkProp = info.isLinkProp,
      isLinkValueProp = info.isLinkValueProp,
      isFileValueProp = info.isFileValueProp,
    )
  }

  private def makeIndividual(definition: IndividualDefinition, schema: ApiV2Schema): ApiIndividual =
    ApiIndividual(converter.write(definition.individualIri, schema), writePredicates(definition.predicates, schema))

  private def byIri[A <: ApiEntity](entities: Iterable[A]): Map[ApiRef, A] = entities.map(it => it.iri -> it).toMap

  private def withApiRdfType(definition: PropertyDefinition, schema: ApiV2Schema): Map[PropertyRef, Predicate] = {
    val isDatatypeInSimple = definition.objectClassConstraint
      .exists(it => CorrespondingIris((InternalSchema, ApiV2Simple)).contains(it.value))
    val isObjectProperty =
      definition.iriObjects(KnownIris.Rdf.Type).headOption.exists(_ == KnownIris.Owl.ObjectProperty)
    if schema == ApiV2Simple && isObjectProperty && isDatatypeInSimple then
      definition.predicates.updated(
        KnownIris.Rdf.Type,
        Predicate(KnownIris.Rdf.Type, Seq(IriObject(KnownIris.Owl.DatatypeProperty))),
      )
    else definition.predicates
  }

  private def writePredicates(
    predicates: Map[PropertyRef, Predicate],
    schema: ApiV2Schema,
  ): Map[ApiRef, ApiPredicate] =
    predicates.values.map { predicate =>
      val iri     = converter.write(predicate.predicateIri, schema)
      val objects = predicate.objects.map {
        case IriObject(objectIri)                          => ApiIriObject(converter.write(objectIri, schema))
        case literal: (StringLiteralV2 | BooleanLiteralV2) => literal
      }
      iri -> ApiPredicate(iri, objects)
    }.toMap

  private def writeCardinalities(
    cardinalities: Map[PropertyRef, KnoraCardinalityInfo],
    info: ClassInfo,
    rules: ApiOntologyRules,
  ): Map[ApiRef, KnoraCardinalityInfo] =
    cardinalities.collect {
      case (property, cardinality) if isVisible(property, info, rules) =>
        converter.write(property, rules.schema) -> cardinality
    }

  private def isVisible(property: PropertyRef, info: ClassInfo, rules: ApiOntologyRules): Boolean =
    !rules.internalPropertiesToRemove.contains(property) &&
      !(rules.schema == ApiV2Simple && info.linkValueProperties.exists(_ == property))

  private def refsOf(info: ClassInfo, rules: ApiOntologyRules): Iterable[EntityRef] =
    info.allCardinalities.keys.filter(isVisible(_, info, rules)) ++
      (info.definition.subClassOf -- rules.internalClassesToRemove) ++ Seq(info.classIri)

  private def refsOf(info: PropertyInfo, rules: ApiOntologyRules): Iterable[EntityRef] =
    (info.definition.subPropertyOf -- rules.internalPropertiesToRemove) ++
      info.definition.iriObjects(KnownIris.KnoraBase.SubjectClassConstraint) ++
      info.definition.iriObjects(KnownIris.KnoraBase.ObjectClassConstraint) ++
      info.definition.iriObjects(KnownIris.KnoraBase.ObjectDatatypeConstraint) ++ Seq(info.propertyIri)

  private def prefixesFor(refs: Iterable[EntityRef], schema: ApiV2Schema): Set[OntologyPrefix] = {
    def isWrittenAsApiIri(iri: EntityIri) = converter.write(iri, schema) match {
      case _: ApiIri      => true
      case _: ExternalIri => false
    }
    val ontologies = refs.toSet.collect { case iri: EntityIri if isWrittenAsApiIri(iri) => iri.ontologyIri }
    (ontologies -- ontologiesWithoutPrefix).map { iri =>
      val label    = iri.name.asExternal.value
      val codePart = iri.owner match {
        case OntologyOwner.BuiltIn            => ""
        case OntologyOwner.Project(shortcode) => s"p$shortcode-"
      }
      OntologyPrefix(label, s"$codePart$label", s"${converter.write(iri, schema)}#")
    }
  }
}

object ApiDefinitionMaker {
  val layer: URLayer[DefinitionIriConverter, ApiDefinitionMaker] = ZLayer.fromFunction(ApiDefinitionMaker(_))
}
