/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.iri

import scala.language.strictEquality
import scala.util.matching.Regex

import dsp.valueobjects.Iri
import org.knora.sparqlbuilder.ValidIri
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.InternalSchema
import org.knora.webapi.messages.OntologyConstants.CorrespondingIris
import org.knora.webapi.messages.OntologyConstants.KnoraApi
import org.knora.webapi.messages.OntologyConstants.KnoraInternal
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.common.StringValueCompanion
import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.slice.common.WithFrom
import org.knora.webapi.slice.ontology.domain.model.OntologyName
import org.knora.webapi.slice.ontology.domain.model.OntologyNames

enum OntologyOwner derives CanEqual {
  case BuiltIn
  case Project(shortcode: Shortcode)
}

final case class EntityName private (override val value: String) extends StringValue {
  def toLinkValueName: EntityName = EntityName(s"$value${EntityName.LinkValueSuffix}")

  def toLinkName: Either[String, EntityName] =
    if value.endsWith(EntityName.LinkValueSuffix) then EntityName.from(value.stripSuffix(EntityName.LinkValueSuffix))
    else Left(s"'$value' does not end with '${EntityName.LinkValueSuffix}'")
}

object EntityName extends StringValueCompanion[EntityName] {
  private val LinkValueSuffix        = "Value"
  private val entityNameRegex: Regex = "^[A-Za-z_][A-Za-z0-9_.-]*$".r

  def from(value: String): Either[String, EntityName] =
    if entityNameRegex.matches(value) then Right(EntityName(value))
    else Left(s"'$value' is not a valid name of an ontology entity")
}

sealed trait DefinitionRef extends StringValue, ValidIri {
  def shortName: String
}

sealed trait DefinitionIri extends DefinitionRef {
  final override def hashCode: Int = value.hashCode
}

object DefinitionIri {
  given [A <: DefinitionIri]: Ordering[A] = Ordering.by(_.value)

  private[slice] def fromInternal(parts: IriParts): Either[String, (OntologyIri, Option[EntityName])] = {
    val result = for {
      _           <- Either.cond(parts.host == IriParts.InternalHost, (), "it is not an internal IRI")
      path        <- parts.ontologyPath
      ontologyIri <- OntologyIri.fromPath(path, identity)
      entityName  <- parts.entityName
    } yield (ontologyIri, entityName)
    result.left.map(parts.invalid)
  }
}

final case class OntologyIri private (owner: OntologyOwner, name: OntologyName) extends DefinitionIri derives CanEqual {
  private def ownerPath: String =
    owner match {
      case OntologyOwner.BuiltIn       => ""
      case OntologyOwner.Project(code) => s"$code/"
    }

  override val value: String = s"${KnoraInternal.InternalOntologyStart}/$ownerPath$name"

  override def shortName: String = s"$ownerPath${name.asExternal}"

  def isBuiltIn: Boolean = owner == OntologyOwner.BuiltIn

  def makeClass(entityName: String): Either[String, ClassIri] =
    EntityName.from(entityName).map(ClassIri(this, _))

  def makeProperty(entityName: String): Either[String, PropertyIri] =
    EntityName.from(entityName).map(PropertyIri(this, _))

  def makeIndividual(entityName: String): Either[String, IndividualIri] =
    EntityName.from(entityName).map(IndividualIri(this, _))
}

object OntologyIri extends WithFrom[String, OntologyIri] {
  private val builtInNames: Set[OntologyName] = OntologyNames.BuiltIn - OntologyNames.KnoraApi

  def from(owner: OntologyOwner, name: OntologyName): Either[String, OntologyIri] =
    owner match {
      case OntologyOwner.BuiltIn if !builtInNames.contains(name) => Left(s"'$name' is not a built-in ontology")
      case OntologyOwner.Project(_) if name.isBuiltIn            =>
        Left(s"A project ontology cannot have the built-in name '$name'")
      case _ => Right(OntologyIri(owner, name))
    }

  def from(internalIri: String): Either[String, OntologyIri] =
    DefinitionIri.fromInternal(IriParts.of(internalIri)).flatMap {
      case (ontologyIri, None) => Right(ontologyIri)
      case _                   => Left(s"<$internalIri> is not the IRI of an ontology")
    }

  private[slice] def fromPath(
    path: List[String],
    toInternalName: OntologyName => OntologyName,
  ): Either[String, OntologyIri] = {
    def ontologyIri(owner: OntologyOwner, name: String) =
      OntologyName.from(name).flatMap(it => from(owner, toInternalName(it)))

    path match {
      case name :: Nil         => ontologyIri(OntologyOwner.BuiltIn, name)
      case code :: name :: Nil => Shortcode.from(code).flatMap(c => ontologyIri(OntologyOwner.Project(c), name))
      case _                   => Left("it does not name an ontology")
    }
  }
}

sealed trait EntityRef extends DefinitionRef

object EntityRef {
  given CanEqual[EntityRef, ExternalIri] = CanEqual.derived
  given CanEqual[ExternalIri, EntityRef] = CanEqual.derived
}

sealed trait ClassRef extends EntityRef derives CanEqual

object ClassRef extends WithFrom[String, ClassRef] {
  def from(iri: String): Either[String, ClassRef] =
    if IriParts.isInternal(iri) then ClassIri.from(iri) else ExternalIri.from(iri)
}

sealed trait PropertyRef extends EntityRef derives CanEqual

object PropertyRef extends WithFrom[String, PropertyRef] {
  def from(iri: String): Either[String, PropertyRef] =
    if IriParts.isInternal(iri) then PropertyIri.from(iri) else ExternalIri.from(iri)
}

sealed trait ApiRef extends StringValue derives CanEqual

sealed trait EntityIri extends DefinitionIri, EntityRef {
  def ontologyIri: OntologyIri
  def name: EntityName
  final override lazy val value: String = s"$ontologyIri#$name"

  final override def shortName: String =
    s"${ontologyIri.shortName}:${EntityIri.renamedInApi.getOrElse(value, name.value)}"

  final def isBuiltIn: Boolean = ontologyIri.isBuiltIn
}

object EntityIri {
  private val renamedInApi: Map[String, String] =
    CorrespondingIris((InternalSchema, ApiV2Complex)).collect {
      case (internalIri, apiIri) if apiIri.startsWith(KnoraApi.ApiOntologyStart) =>
        internalIri -> apiIri.substring(apiIri.indexOf('#') + 1)
    }
}

sealed trait EntityIriCompanion[A <: EntityIri] extends WithFrom[String, A] {
  def apply(ontologyIri: OntologyIri, name: EntityName): A

  final def from(internalIri: String): Either[String, A] =
    DefinitionIri.fromInternal(IriParts.of(internalIri)).flatMap {
      case (ontologyIri, Some(name)) => Right(apply(ontologyIri, name))
      case _                         => Left(s"<$internalIri> is not the IRI of an ontology entity")
    }
}

final case class ClassIri(ontologyIri: OntologyIri, name: EntityName) extends EntityIri, ClassRef

object ClassIri extends EntityIriCompanion[ClassIri]

final case class PropertyIri(ontologyIri: OntologyIri, name: EntityName) extends EntityIri, PropertyRef {
  def toLinkValueProperty: PropertyIri = copy(name = name.toLinkValueName)

  def toLinkProperty: Either[String, PropertyIri] =
    name.toLinkName
      .map(linkName => copy(name = linkName))
      .left
      .map(msg => s"<$value> is not a link value property: $msg")
}

object PropertyIri extends EntityIriCompanion[PropertyIri]

final case class IndividualIri(ontologyIri: OntologyIri, name: EntityName) extends EntityIri derives CanEqual

object IndividualIri extends EntityIriCompanion[IndividualIri]

final case class ApiIri private[slice] (override val value: String, schema: ApiV2Schema) extends ApiRef {
  override def hashCode: Int = value.hashCode
}

final case class ExternalIri private (override val value: String) extends ClassRef, PropertyRef, ApiRef {
  override def shortName: String = value

  override def hashCode: Int = value.hashCode
}

object ExternalIri extends WithFrom[String, ExternalIri] {
  given Ordering[ExternalIri] = Ordering.by(_.value)

  private val DataIriStart = "http://rdfh.ch/"

  def from(iri: String): Either[String, ExternalIri] =
    for {
      value <- Iri.validateAndEscapeIri(iri).toEither.left.map(_.head.getMessage)
      parts  = IriParts.of(value)
      _     <- Either.cond(!value.startsWith(DataIriStart), (), parts.invalid("it is a data IRI"))
      _     <- Either.cond(
             !IriParts.ReservedHosts.contains(parts.host),
             (),
             parts.invalid("its host is reserved for the ontologies of dsp-api"),
           )
      _ <- parts.entityName.left.map(parts.invalid)
    } yield ExternalIri(value)
}
