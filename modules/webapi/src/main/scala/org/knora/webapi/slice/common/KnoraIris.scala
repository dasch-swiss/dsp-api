/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common

import org.knora.webapi.OntologySchema
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.ontology.domain.model.OntologyName

object KnoraIris {

  trait KnoraIri { self =>
    def smartIri: SmartIri
    final def toInternalIri: InternalIri                    = InternalIri.from(self)
    final def toComplexSchema: SmartIri                     = self.smartIri.toComplexSchema
    final def toInternalSchema: SmartIri                    = self.smartIri.toInternalSchema
    final def toOntologySchema(s: OntologySchema): SmartIri = self.smartIri.toOntologySchema(s)

    final def ontologySchema: Option[OntologySchema] = smartIri.getOntologySchema

    override def toString: String = self.smartIri.toString
    def toShortString             = s"${self.smartIri.getOntologyName}:${self.smartIri.getEntityName}"

    override def equals(other: Any): Boolean =
      other match {
        case that: KnoraIri => self.toInternalSchema.toString == that.toInternalSchema.toString
        case that: SmartIri => self.toInternalSchema.toString == that.toInternalSchema.toString
        case _              => false
      }

    override def hashCode(): Int = toInternalSchema.hashCode
  }

  final case class OntologyIri private (smartIri: SmartIri) extends KnoraIri { self =>
    def ontologyName: OntologyName = smartIri.getOntologyName
    def isInternal: Boolean        = ontologyName.isInternal
    def isExternal: Boolean        = !isInternal
    def isBuiltIn: Boolean         = ontologyName.isBuiltIn
    def asComplex: OntologyIri     = OntologyIri.unsafeFrom(smartIri.toComplexSchema)

    override def equals(other: Any): Boolean = super.equals(other)
    override def hashCode(): Int             = super.hashCode()
  }
  object OntologyIri {
    def makeNew(
      ontologyName: OntologyName,
      shortcode: Option[Shortcode],
      sf: StringFormatter,
    ): OntologyIri = {
      val sb = new StringBuilder()
      sb.append(OntologyConstants.KnoraInternal.InternalOntologyStart + "/")
      shortcode.map(_.value).foreach(v => sb.append(s"$v/"))
      sb.append(ontologyName.value)
      unsafeFrom(sf.toSmartIri(sb.toString()))
    }

    def unsafeFrom(iri: SmartIri): OntologyIri = from(iri).fold(e => throw IllegalArgumentException(e), identity)

    def fromApiV2Complex(iri: SmartIri): Either[String, OntologyIri] =
      from(iri).filterOrElse(_.smartIri.isApiV2ComplexSchema, s"Not an API v2 complex IRI ${iri.toString}")

    def from(iri: SmartIri): Either[String, OntologyIri] =
      if iri.isKnoraOntologyIri then Right(OntologyIri(iri))
      else Left(s"<$iri> is not a Knora ontology IRI")
  }
}
