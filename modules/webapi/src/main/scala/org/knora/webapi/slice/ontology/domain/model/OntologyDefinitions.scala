/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.model

import eu.timepit.refined.types.string.NonEmptyString
import zio.prelude.Validation

import java.time.Instant
import scala.language.strictEquality
import scala.util.matching.Regex

import dsp.errors.InconsistentRepositoryDataException
import dsp.valueobjects.Iri
import org.knora.webapi.IRI
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.store.triplestoremessages.BooleanLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.LanguageTaggedStringLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.PlainStringLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.messages.v2.responder.standoffmessages.StandoffDataTypeClasses
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.EntityIri
import org.knora.webapi.slice.common.iri.EntityRef
import org.knora.webapi.slice.common.iri.IndividualIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef

final case class IriObject(iri: EntityRef) {
  override def toString: String = iri.value
}

type PredicateObject = IriObject | StringLiteralV2 | BooleanLiteralV2

given CanEqual[PredicateObject, PredicateObject] = CanEqual.derived

final case class Predicate(predicateIri: PropertyRef, objects: Seq[PredicateObject] = Seq.empty) {

  def iriObjects: Seq[EntityRef] = objects.collect { case IriObject(iri) => iri }

  def singleIriObject: Option[EntityRef] = objects match {
    case Seq(IriObject(iri)) => Some(iri)
    case _                   => None
  }

  def singleClass: Option[ClassRef] = singleIriObject.collect { case ref: ClassRef => ref }

  def objectsWithLangs: Map[String, String] =
    objects.collect { case LanguageTaggedStringLiteralV2(str, lang) => lang.value -> str }.toMap

  def unescape: Predicate = copy(objects = objects.map {
    case LanguageTaggedStringLiteralV2(str, lang) => StringLiteralV2.from(Iri.fromSparqlEncodedString(str), lang)
    case PlainStringLiteralV2(str)                => PlainStringLiteralV2(Iri.fromSparqlEncodedString(str))
    case other                                    => other
  })

  override def hashCode: Int = (predicateIri, objects.toSet).hashCode

  override def equals(that: Any): Boolean = that match {
    case other: Predicate => predicateIri == other.predicateIri && objects.toSet == other.objects.toSet
    case _                => false
  }
}

object Predicate {

  private val predicatesOfClasses: Set[PropertyRef] = Set(
    KnownIris.Rdf.Type,
    KnownIris.KnoraBase.SubjectClassConstraint,
    KnownIris.KnoraBase.ObjectClassConstraint,
    KnownIris.KnoraBase.StandoffParentClassConstraint,
  )

  def iriObject(predicateIri: PropertyRef, iri: String): Either[String, IriObject] =
    ClassRef.from(iri).map {
      case classIri: ClassIri if !predicatesOfClasses.contains(predicateIri) =>
        IriObject(IndividualIri(classIri.ontologyIri, classIri.name))
      case ref => IriObject(ref)
    }

  def requiredStringsWithLang(
    predicateIri: PropertyRef,
    predicates: Iterable[Predicate],
  ): Validation[String, Seq[StringLiteralV2]] =
    atMostOne(predicateIri, predicates).flatMap {
      case Some(predicate) => stringsWithLang(predicate)
      case None            => Validation.fail(s"Missing $predicateIri")
    }

  def optionalStringsWithLang(
    predicateIri: PropertyRef,
    predicates: Iterable[Predicate],
  ): Validation[String, Seq[StringLiteralV2]] =
    atMostOne(predicateIri, predicates).flatMap {
      case Some(predicate) => stringsWithLang(predicate)
      case None            => Validation.succeed(Seq.empty)
    }

  private def atMostOne(
    predicateIri: PropertyRef,
    predicates: Iterable[Predicate],
  ): Validation[String, Option[Predicate]] =
    predicates.filter(_.predicateIri == predicateIri) match {
      case found if found.size <= 1 => Validation.succeed(found.headOption)
      case _                        => Validation.fail(s"$predicateIri may only be provided once")
    }

  private def stringsWithLang(predicate: Predicate): Validation[String, Seq[StringLiteralV2]] = {
    val literals = predicate.objects.collect { case literal: LanguageTaggedStringLiteralV2 => literal }
    if predicate.objects.isEmpty then
      Validation.fail(s"At least one value must be provided for ${predicate.predicateIri}")
    else if literals.size != predicate.objects.size then
      Validation.fail(s"All values of ${predicate.predicateIri} must be string literals with a language code")
    else Validation.succeed(literals)
  }
}

sealed trait EntityDefinition {
  def iri: EntityIri
  def predicates: Map[PropertyRef, Predicate]

  final def iriObject(predicateIri: PropertyRef): Option[EntityRef] =
    predicates.get(predicateIri).flatMap(_.singleIriObject)

  final def iriObjects(predicateIri: PropertyRef): Seq[EntityRef] =
    predicates.get(predicateIri).toSeq.flatMap(_.iriObjects)

  final def objectsWithLangs(predicateIri: PropertyRef): Map[String, String] =
    predicates.get(predicateIri).map(_.objectsWithLangs).getOrElse(Map.empty)

  final def rdfTypes: Seq[ClassRef] = {
    def invalid = throw InconsistentRepositoryDataException(s"The rdf:type of $iri is missing or invalid")
    predicates
      .get(KnownIris.Rdf.Type)
      .map(_.objects)
      .filter(_.nonEmpty)
      .getOrElse(invalid)
      .map {
        case IriObject(classRef: ClassRef) => classRef
        case _                             => invalid
      }
      .distinct
      .sortBy(_.value)
  }

  def rdfType: ClassRef

  final protected def singleRdfTypeOf(allowed: Set[String]): ClassRef =
    rdfTypes.filter(it => allowed.contains(it.value)) match {
      case Seq(rdfType) => rdfType
      case _            => throw InconsistentRepositoryDataException(s"The rdf:type of $iri is invalid")
    }

  final protected def unescapedPredicates: Map[PropertyRef, Predicate] =
    predicates.map((predicateIri, predicate) => predicateIri -> predicate.unescape)
}

final case class ClassDefinition(
  classIri: ClassIri,
  predicates: Map[PropertyRef, Predicate] = Map.empty,
  directCardinalities: Map[PropertyRef, KnoraCardinalityInfo] = Map.empty,
  subClassOf: Set[ClassRef] = Set.empty,
) extends EntityDefinition {
  override def iri: ClassIri     = classIri
  override def rdfType: ClassRef = singleRdfTypeOf(OntologyConstants.ClassTypes)
  def unescape: ClassDefinition  = copy(predicates = unescapedPredicates)
}

final case class PropertyDefinition(
  propertyIri: PropertyIri,
  predicates: Map[PropertyRef, Predicate] = Map.empty,
  subPropertyOf: Set[PropertyRef] = Set.empty,
) extends EntityDefinition {
  override def iri: PropertyIri    = propertyIri
  override def rdfType: ClassRef   = singleRdfTypeOf(OntologyConstants.PropertyTypes)
  def unescape: PropertyDefinition = copy(predicates = unescapedPredicates)

  def subjectClassConstraint: Option[ClassRef] = firstClass(KnownIris.KnoraBase.SubjectClassConstraint)
  def objectClassConstraint: Option[ClassRef]  = firstClass(KnownIris.KnoraBase.ObjectClassConstraint)

  def firstClass(predicateIri: PropertyRef): Option[ClassRef] =
    iriObjects(predicateIri).collectFirst { case ref: ClassRef => ref }

  def listRootNode: Option[IRI] =
    predicates
      .get(KnownIris.SalsahGui.GuiAttribute)
      .filter(_ => objectClassConstraint.contains(KnownIris.KnoraBase.ListValue))
      .flatMap(_.objects.collectFirst { case PlainStringLiteralV2(PropertyDefinition.HListAttribute(root)) => root })
}

object PropertyDefinition {
  val HListAttribute: Regex = "^hlist=<(.+)>$".r
}

final case class IndividualDefinition(individualIri: IndividualIri, predicates: Map[PropertyRef, Predicate])
    extends EntityDefinition {
  override def iri: IndividualIri = individualIri
  override def rdfType: ClassRef  =
    rdfTypes.filter(_ != KnownIris.Owl.NamedIndividual) match {
      case Seq(rdfType) => rdfType
      case _            =>
        throw InconsistentRepositoryDataException(
          s"OWL named individual $individualIri has too many objects for rdf:type: ${rdfTypes.mkString(", ")}",
        )
    }
}

final case class ClassInfo(
  definition: ClassDefinition,
  allBaseClasses: Seq[ClassRef],
  isResourceClass: Boolean = false,
  isStandoffClass: Boolean = false,
  isValueClass: Boolean = false,
  canBeInstantiated: Boolean = false,
  inheritedCardinalities: Map[PropertyRef, KnoraCardinalityInfo] = Map.empty,
  standoffDataType: Option[StandoffDataTypeClasses.Value] = None,
  knoraResourceProperties: Set[PropertyIri] = Set.empty,
  linkProperties: Set[PropertyIri] = Set.empty,
  linkValueProperties: Set[PropertyIri] = Set.empty,
  fileValueProperties: Set[PropertyIri] = Set.empty,
) {
  def classIri: ClassIri = definition.classIri

  lazy val allCardinalities: Map[PropertyRef, KnoraCardinalityInfo] =
    inheritedCardinalities ++ definition.directCardinalities
}

final case class PropertyInfo(
  definition: PropertyDefinition,
  isResourceProp: Boolean = false,
  isEditable: Boolean = false,
  isLinkProp: Boolean = false,
  isLinkValueProp: Boolean = false,
  isFileValueProp: Boolean = false,
  isStandoffInternalReferenceProperty: Boolean = false,
) {
  def propertyIri: PropertyIri = definition.propertyIri

  def linkValueProperty: Option[PropertyIri] = Option.when(isLinkProp)(propertyIri.toLinkValueProperty)
}

final case class OntologyMetadata(
  ontologyIri: OntologyIri,
  projectIri: Option[ProjectIri] = None,
  label: Option[String] = None,
  comment: Option[NonEmptyString] = None,
  lastModificationDate: Option[Instant] = None,
  ontologyVersion: Option[String] = None,
) {
  def unescape: OntologyMetadata = copy(
    label = label.map(Iri.fromSparqlEncodedString),
    comment = comment.map(s => NonEmptyString.unsafeFrom(Iri.fromSparqlEncodedString(s.value))),
  )
}

final case class Ontology(
  metadata: OntologyMetadata,
  classes: Map[ClassIri, ClassInfo] = Map.empty,
  properties: Map[PropertyIri, PropertyInfo] = Map.empty,
  individuals: Map[IndividualIri, IndividualDefinition] = Map.empty,
) {
  def ontologyIri: OntologyIri          = metadata.ontologyIri
  def projectIri: Option[ProjectIri]    = metadata.projectIri
  def resourceClassIris: List[ClassIri] = classes.filter((_, it) => it.isResourceClass).keys.toList

  def isNameUsed(iri: EntityIri): Boolean =
    classes.contains(ClassIri(iri.ontologyIri, iri.name)) ||
      properties.contains(PropertyIri(iri.ontologyIri, iri.name)) ||
      individuals.contains(IndividualIri(iri.ontologyIri, iri.name))
}
