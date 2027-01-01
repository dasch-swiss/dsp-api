/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.iri

import scala.language.strictEquality
import scala.util.matching.Regex

import dsp.valueobjects.Iri
import org.knora.sparqlbuilder.ValidIri
import org.knora.webapi.messages.OntologyConstants.NamedGraphs
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.slice.common.WithFrom

final case class DataIri private (override val value: String) extends StringValue, ValidIri derives CanEqual {
  override def hashCode: Int = value.hashCode

  def shortcode: Option[Shortcode] = value match {
    case DataIri.InProject(code) => Shortcode.from(code).toOption
    case _                       => None
  }
}

object DataIri extends WithFrom[String, DataIri] {
  given CanEqual[DataIri | DefinitionRef, DataIri | DefinitionRef] = CanEqual.derived

  private val Start            = "http://rdfh.ch/"
  private val InProject: Regex =
    """^http://rdfh\.ch/(\p{XDigit}{4})/[A-Za-z0-9_-]+(?:/values/[A-Za-z0-9_-]+(?:/standoff/\d+)?)?$""".r

  private[slice] def isDataIri(iri: String): Boolean =
    iri.startsWith(Start) || iri.startsWith(NamedGraphs.DataNamedGraphStart)

  def from(iri: String): Either[String, DataIri] =
    if isDataIri(iri) then Iri.validateAndEscapeIri(iri).toEither.left.map(_.head.getMessage).map(DataIri(_))
    else Left(s"<$iri> is not a data IRI")

  def fromProject(projectIri: ProjectIri): DataIri = DataIri(projectIri.value)
}
