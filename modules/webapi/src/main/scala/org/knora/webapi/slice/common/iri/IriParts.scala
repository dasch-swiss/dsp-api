/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.iri

import scala.language.strictEquality

private[slice] final case class IriParts private (
  value: String,
  host: String,
  path: List[String],
  fragment: Option[String],
) {
  def ontologyPath: Either[String, List[String]] = path match {
    case "ontology" :: rest if value.startsWith("http://") => Right(rest)
    case _                                                 => Left(s"an ontology IRI on this host starts with http://$host/ontology/")
  }

  def entityName: Either[String, Option[EntityName]] =
    fragment.fold(Right(None))(EntityName.from(_).map(Some(_)))

  def invalid(reason: String): String = s"Invalid IRI <$value>: $reason"
}

private[slice] object IriParts {
  val InternalHost: String       = "www.knora.org"
  val CentralApiHost: String     = "api.knora.org"
  val ReservedHosts: Set[String] = Set(InternalHost, CentralApiHost)

  def isInternal(iri: String): Boolean = iri.startsWith(s"http://$InternalHost/")

  def of(iri: String): IriParts = {
    val (namespace, fragment) = iri.lastIndexOf('#') match {
      case -1  => (iri, None)
      case pos => (iri.take(pos), Some(iri.drop(pos + 1)))
    }
    val segments = namespace.drop(namespace.indexOf("//") + 2).stripSuffix("/").split("/", -1).toList
    IriParts(iri, segments.headOption.getOrElse(""), segments.drop(1), fragment)
  }
}
