/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.api

import scala.language.strictEquality

import dsp.constants.SalsahGui
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.IRI
import org.knora.webapi.Rendering
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex
import org.knora.webapi.messages.store.triplestoremessages.PlainStringLiteralV2
import org.knora.webapi.messages.util.rdf.JsonLDArray
import org.knora.webapi.messages.util.rdf.JsonLDBoolean
import org.knora.webapi.messages.util.rdf.JsonLDDocument
import org.knora.webapi.messages.util.rdf.JsonLDInt
import org.knora.webapi.messages.util.rdf.JsonLDKeywords
import org.knora.webapi.messages.util.rdf.JsonLDObject
import org.knora.webapi.messages.util.rdf.JsonLDString
import org.knora.webapi.messages.util.rdf.JsonLDUtil
import org.knora.webapi.messages.util.rdf.JsonLDValue
import org.knora.webapi.messages.v2.responder.KnoraJsonLDResponseV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.slice.common.iri.ApiRef
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyOwner
import org.knora.webapi.slice.ontology.domain.model.Cardinality

final case class ApiOntologyDocument(ontology: ApiOntology) extends KnoraJsonLDResponseV2 {
  override protected def toJsonLDDocument(
    targetSchema: ApiV2Schema,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDDocument = ApiOntologyJsonLd(ontology.schema).ontology(ontology, appConfig.fallbackLanguage)
}

final case class ApiOntologyMetadataDocument(schema: ApiV2Schema, ontologies: Seq[ApiOntologyMetadata])
    extends KnoraJsonLDResponseV2 {
  override protected def toJsonLDDocument(
    targetSchema: ApiV2Schema,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDDocument = ApiOntologyJsonLd(schema).ontologyMetadata(ontologies)
}

private final class ApiOntologyJsonLd(schema: ApiV2Schema) {

  private val vocabulary = ApiVocabulary.of(schema)
  private val isComplex  = schema == ApiV2Complex

  def ontology(ontology: ApiOntology, fallbackLang: String): JsonLDDocument = {
    val context = JsonLDUtil.makeContextWithPrefixes(
      fixedPrefixes = Map(
        OntologyConstants.KnoraApi.KnoraApiOntologyLabel -> vocabulary.prefixExpansion,
        "rdf"                                            -> OntologyConstants.Rdf.RdfPrefixExpansion,
        "rdfs"                                           -> OntologyConstants.Rdfs.RdfsPrefixExpansion,
        "owl"                                            -> OntologyConstants.Owl.OwlPrefixExpansion,
        "xsd"                                            -> OntologyConstants.Xsd.XsdPrefixExpansion,
      ) ++ Option.when(isComplex)(
        SalsahGui.SalsahGuiOntologyLabel -> SalsahGui.External.SalsahGuiPrefixExpansion,
      ),
      ontologyPrefixes = ontology.prefixes,
    )
    val entities = ontology.entities
      .map(it => JsonLDObject(statements(it) ++ texts(it, ontology.userLang, fallbackLang)))
      .sortBy(_.value(JsonLDKeywords.ID))
    JsonLDDocument(
      body = JsonLDObject(metadata(ontology.metadata) + (JsonLDKeywords.GRAPH -> JsonLDArray(entities))),
      context = context,
      isFlat = true,
    )
  }

  def ontologyMetadata(ontologies: Seq[ApiOntologyMetadata]): JsonLDDocument = {
    val context = JsonLDObject(
      Map(
        OntologyConstants.KnoraApi.KnoraApiOntologyLabel -> JsonLDString(vocabulary.prefixExpansion),
        "xsd"                                            -> JsonLDString(OntologyConstants.Xsd.XsdPrefixExpansion),
        "rdfs"                                           -> JsonLDString(OntologyConstants.Rdfs.RdfsPrefixExpansion),
        "owl"                                            -> JsonLDString(OntologyConstants.Owl.OwlPrefixExpansion),
      ),
    )
    val graph = ontologies.sortBy(_.iri.value).map(it => JsonLDObject(metadata(it)))
    JsonLDDocument(JsonLDObject(Map(JsonLDKeywords.GRAPH -> JsonLDArray(graph))), context, isFlat = true)
  }

  private def metadata(metadata: ApiOntologyMetadata): Map[IRI, JsonLDValue] =
    Map(
      JsonLDKeywords.ID   -> JsonLDString(metadata.iri.value),
      JsonLDKeywords.TYPE -> JsonLDString(OntologyConstants.Owl.Ontology),
    ) ++
      metadata.label.map(it => OntologyConstants.Rdfs.Label -> JsonLDString(it)) ++
      metadata.comment.map(it => OntologyConstants.Rdfs.Comment -> JsonLDString(it.value)) ++
      metadata.projectIri
        .filter(_ => isComplex)
        .map(it => KnoraApiV2Complex.AttachedToProject -> JsonLDUtil.iriToJsonLDObject(it)) ++
      metadata.lastModificationDate
        .filter(_ => isComplex)
        .map(it =>
          KnoraApiV2Complex.LastModificationDate ->
            JsonLDUtil.datatypeValueToJsonLDObject(it.toString, OntologyConstants.Xsd.DateTimeStamp),
        ) ++
      flag(KnoraApiV2Complex.IsBuiltIn, metadata.owner == OntologyOwner.BuiltIn)

  private def texts(entity: ApiEntity, userLang: Option[String], fallbackLang: String): Map[IRI, JsonLDValue] =
    Seq(KnownIris.Rdfs.Label, KnownIris.Rdfs.Comment).flatMap { predicateIri =>
      val text = userLang match {
        case Some(lang) => entity.stringInPreferredLanguage(predicateIri, lang, fallbackLang).map(JsonLDString(_))
        case None       =>
          Some(entity.stringsByLanguage(predicateIri)).filter(_.nonEmpty).map(JsonLDUtil.objectsWithLangsToJsonLDArray)
      }
      text.map(predicateIri.value -> _)
    }.toMap

  private def statements(entity: ApiEntity): Map[IRI, JsonLDValue] = entity match {
    case it: ApiClass      => idAndTypes(it) ++ classStatements(it)
    case it: ApiProperty   => idAndTypes(it) ++ propertyStatements(it)
    case it: ApiIndividual => individualStatements(it)
  }

  private def idAndTypes(entity: ApiEntity): Map[IRI, JsonLDValue] = Map(
    JsonLDKeywords.ID   -> JsonLDString(entity.iri.value),
    JsonLDKeywords.TYPE -> JsonLDArray(entity.rdfTypes.map(it => JsonLDString(it.value))),
  )

  private def classStatements(apiClass: ApiClass): Map[IRI, JsonLDValue] = {
    val cardinalities = apiClass.allCardinalities.toSeq
      .sortBy((property, _) => property.value)
      .sortBy((_, cardinality) => cardinality.guiOrder)
      .map((property, it) => restriction(property, it, !apiClass.directCardinalities.contains(property)))
    val superClasses = apiClass.subClassOf.toSeq.sortBy(_.value).map(JsonLDUtil.iriToJsonLDObject(_)) ++ cardinalities
    Map.empty ++
      Option.when(superClasses.nonEmpty)(OntologyConstants.Rdfs.SubClassOf -> JsonLDArray(superClasses)) ++
      apiClass
        .plainStrings(vocabulary.resourceIcon)
        .headOption
        .map(it => vocabulary.resourceIcon.value -> JsonLDString(it)) ++
      apiClass.datatype.toSeq.flatMap(datatypeStatements) ++
      flag(KnoraApiV2Complex.IsResourceClass, apiClass.isResourceClass) ++
      flag(KnoraApiV2Complex.IsStandoffClass, apiClass.isStandoffClass) ++
      flag(KnoraApiV2Complex.CanBeInstantiated, apiClass.canBeInstantiated) ++
      flag(KnoraApiV2Complex.IsValueClass, apiClass.isValueClass)
  }

  private def restriction(property: ApiRef, cardinality: KnoraCardinalityInfo, isInherited: Boolean): JsonLDObject = {
    val owl = Cardinality.toOwl(cardinality.cardinality)
    JsonLDObject(
      Map(
        JsonLDKeywords.TYPE              -> JsonLDString(OntologyConstants.Owl.Restriction),
        OntologyConstants.Owl.OnProperty -> JsonLDUtil.iriToJsonLDObject(property),
        owl.owlCardinalityIri            -> JsonLDInt(owl.owlCardinalityValue),
      ) ++ flag(KnoraApiV2Complex.IsInherited, isInherited) ++
        cardinality.guiOrder.filter(_ => isComplex).map(it => SalsahGui.External.GuiOrder -> JsonLDInt(it)),
    )
  }

  private def datatypeStatements(datatype: ApiDatatype): Map[IRI, JsonLDValue] =
    Map(OntologyConstants.Owl.OnDatatype -> JsonLDUtil.iriToJsonLDObject(datatype.onDatatype)) ++
      datatype.pattern.map { it =>
        val pattern = JsonLDObject(Map(OntologyConstants.Xsd.Pattern -> JsonLDString(it)))
        OntologyConstants.Owl.WithRestrictions -> JsonLDArray(Seq(pattern))
      }

  private def propertyStatements(property: ApiProperty): Map[IRI, JsonLDValue] = {
    val superProperties = property.subPropertyOf.toSeq.sortBy(_.value).map(JsonLDUtil.iriToJsonLDObject(_))
    val guiAttributes   = property.plainStrings(vocabulary.guiAttribute).sorted.map(JsonLDString(_))
    val iriPredicates   =
      Seq(vocabulary.subjectType, vocabulary.objectType) ++ Option.when(isComplex)(vocabulary.guiElement)
    Map.empty ++
      Option.when(superProperties.nonEmpty)(OntologyConstants.Rdfs.SubPropertyOf -> JsonLDArray(superProperties)) ++
      iriPredicates.flatMap { predicateIri =>
        property.iriObjects(predicateIri).headOption.map(predicateIri.value -> JsonLDUtil.iriToJsonLDObject(_))
      } ++
      Option.when(isComplex && guiAttributes.nonEmpty)(
        vocabulary.guiAttribute.value -> JsonLDArray(guiAttributes),
      ) ++
      flag(KnoraApiV2Complex.IsResourceProperty, property.isResourceProp) ++
      flag(KnoraApiV2Complex.IsEditable, property.isEditable) ++
      flag(KnoraApiV2Complex.IsLinkValueProperty, property.isLinkValueProp) ++
      flag(KnoraApiV2Complex.IsLinkProperty, property.isLinkProp)
  }

  private def individualStatements(individual: ApiIndividual): Map[IRI, JsonLDValue] =
    Map(JsonLDKeywords.ID -> JsonLDString(individual.iri.value)) ++ individual.predicates.values
      .filter(_.objects.nonEmpty)
      .map { predicate =>
        val objects = predicate.objects.collect {
          case PlainStringLiteralV2(str) => str       -> JsonLDString(str)
          case ApiIriObject(iri)         => iri.value -> JsonLDUtil.iriToJsonLDObject(iri)
        }
        predicate.predicateIri.value -> JsonLDArray(objects.sortBy((str, _) => str).map((_, json) => json))
      }

  private def flag(predicateIri: IRI, isSet: Boolean): Option[(IRI, JsonLDBoolean)] =
    Option.when(isSet && isComplex)(predicateIri -> JsonLDBoolean(true))
}
