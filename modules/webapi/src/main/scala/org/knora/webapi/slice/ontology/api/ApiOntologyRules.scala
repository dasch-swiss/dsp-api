/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.api

import org.eclipse.rdf4j.model.IRI as Rdf4jIRI

import scala.language.strictEquality

import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.messages.OntologyConstants.KnoraApi
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.slice.common.domain.LanguageCode
import org.knora.webapi.slice.common.domain.LanguageCode.EN
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ApiRef
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.model.Cardinality

trait ApiOntologyRules(val schema: ApiV2Schema) {

  val ontologyMetadata: ApiOntologyMetadata

  val internalPropertiesToRemove: Set[PropertyRef]

  val internalClassesToRemove: Set[ClassIri]

  val externalCardinalitiesToAdd: Map[ApiRef, Map[ApiRef, KnoraCardinalityInfo]]

  val externalClassesToAdd: Map[ApiRef, ApiClass]

  val externalPropertiesToAdd: Map[ApiRef, ApiProperty]

  final protected def cardinalities(classes: (String, Map[String, Cardinality])*) =
    classes.map { (classIri, properties) =>
      apiRef(classIri) -> properties.map((propertyIri, it) => apiRef(propertyIri) -> KnoraCardinalityInfo(it))
    }.toMap

  final protected def makeOwlAnnotationProperty(iri: String, objectType: Rdf4jIRI): ApiProperty =
    makeProperty(iri, KnownIris.Owl.AnnotationProperty).withIri(vocabulary.objectType, objectType.toString)

  final protected def makeOwlDatatypeProperty(iri: String): ApiProperty =
    makeProperty(iri, KnownIris.Owl.DatatypeProperty)

  final protected def makeOwlDatatypeProperty(iri: String, objectType: Rdf4jIRI): ApiProperty =
    makeOwlDatatypeProperty(iri).withIri(vocabulary.objectType, objectType.toString)

  final protected def makeOwlObjectProperty(iri: String, objectType: String): ApiProperty =
    makeProperty(iri, KnownIris.Owl.ObjectProperty).withIri(vocabulary.objectType, objectType)

  final protected def makeRdfProperty(iri: String): ApiProperty = makeProperty(iri, KnownIris.Rdf.Property)

  final protected def makeDatatypeClass(iri: String, datatype: ApiDatatype): ApiClass = {
    val classIri = apiRef(iri)
    ApiClass(classIri, Map(rdfType(KnownIris.Rdfs.Datatype)), allBaseClasses = Seq(classIri), datatype = Some(datatype))
  }

  extension (property: ApiProperty) {
    final protected def withSubjectType(iri: String | Rdf4jIRI): ApiProperty =
      property.withIri(vocabulary.subjectType, iri.toString)

    final protected def withSubPropertyOf(iri: String): ApiProperty =
      property.copy(subPropertyOf = property.subPropertyOf + apiRef(iri))

    final protected def withRdfLabel(label: Map[LanguageCode, String]): ApiProperty =
      property.copy(predicates = property.predicates + strings(KnownIris.Rdfs.Label, label))

    final protected def withRdfLabelEn(label: String): ApiProperty = property.withRdfLabel(Map(EN -> label))

    final protected def withRdfCommentEn(comment: String): ApiProperty =
      property.copy(predicates = property.predicates + strings(KnownIris.Rdfs.Comment, Map(EN -> comment)))

    private def withIri(predicateIri: ApiRef, iri: String): ApiProperty =
      property.copy(predicates =
        property.predicates + (predicateIri -> ApiPredicate(predicateIri, Seq(ApiIriObject(apiRef(iri))))),
      )
  }

  extension (apiClass: ApiClass) {
    final protected def withRdfsLabelEn(label: String): ApiClass =
      apiClass.copy(predicates = apiClass.predicates + strings(KnownIris.Rdfs.Label, Map(EN -> label)))

    final protected def withRdfsCommentEn(comment: String): ApiClass =
      apiClass.copy(predicates = apiClass.predicates + strings(KnownIris.Rdfs.Comment, Map(EN -> comment)))
  }

  private def vocabulary: ApiVocabulary = ApiVocabulary.of(schema)

  private def makeProperty(iri: String, propertyType: ExternalIri): ApiProperty =
    ApiProperty(apiRef(iri), Map(rdfType(propertyType)))

  private def rdfType(iri: ExternalIri): (ApiRef, ApiPredicate) =
    KnownIris.Rdf.Type -> ApiPredicate(KnownIris.Rdf.Type, Seq(ApiIriObject(iri)))

  private def strings(predicateIri: ApiRef, values: Map[LanguageCode, String]): (ApiRef, ApiPredicate) =
    predicateIri -> ApiPredicate(predicateIri, values.map((lang, value) => StringLiteralV2.from(value, lang)).toSeq)

  private def apiRef(iri: String): ApiRef =
    if iri.startsWith(KnoraApi.ApiOntologyStart) then ApiIri(iri, schema) else ExternalIri.unsafeFrom(iri)
}

object ApiOntologyRules {

  def of(schema: ApiV2Schema): ApiOntologyRules = schema match {
    case ApiV2Simple  => SimpleOntologyRules
    case ApiV2Complex => ComplexOntologyRules
  }

  def appliesTo(ontologyIri: OntologyIri): Boolean =
    ontologyIri == KnownIris.KnoraBase.Ontology || ontologyIri == KnownIris.KnoraAdmin.Ontology
}
