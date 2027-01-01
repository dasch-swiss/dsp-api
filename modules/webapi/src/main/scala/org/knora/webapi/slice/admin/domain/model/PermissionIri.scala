/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.model

import sttp.tapir.Codec
import sttp.tapir.CodecFormat
import zio.json.JsonCodec

import dsp.valueobjects.Iri.isIri
import dsp.valueobjects.UuidUtil
import org.knora.sparqlbuilder.ValidIri
import org.knora.webapi.messages.OntologyConstants.KnoraAdmin.DefaultPermissionProperties
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.api.admin.Codecs.TapirCodec
import org.knora.webapi.slice.api.admin.Codecs.ZioJsonCodec
import org.knora.webapi.slice.common.StringValueCompanion
import org.knora.webapi.slice.common.Value.StringValue

final case class PermissionIri private (value: String) extends StringValue, ValidIri

object PermissionIri extends StringValueCompanion[PermissionIri] {

  given JsonCodec[PermissionIri]                            = ZioJsonCodec.stringCodec[PermissionIri](from)
  given Codec[String, PermissionIri, CodecFormat.TextPlain] = TapirCodec.stringCodec[PermissionIri](from)

  /**
   * Explanation of the permission IRI regex:
   * `^` asserts the start of the string.
   * `http://rdfh\.ch/permissions/` matches the specified prefix.
   * `p{XDigit}{4}/` matches project shortcode built with 4 hexadecimal digits.
   * `[a-zA-Z0-9_-]{2,30}` matches any alphanumeric character, hyphen, or underscore between 2 and 30 times.
   * TODO: 2 was min length found on production DB - projects 00FF and 0807 - 28 entries
   * `$` asserts the end of the string.
   */
  private val permissionIriRegEx = """^http://rdfh\.ch/permissions/\p{XDigit}{4}/[a-zA-Z0-9_-]{2,30}$""".r

  private def isPermissionIriValid(iri: String): Boolean =
    (permissionIriRegEx.matches(iri) && isIri(iri)) || DefaultPermissionProperties.contains(iri)

  def from(value: String): Either[String, PermissionIri] = value match {
    case _ if value.isEmpty               => Left("Permission IRI cannot be empty.")
    case _ if isPermissionIriValid(value) => Right(PermissionIri(value))
    case _                                => Left(s"Invalid permission IRI: $value.")
  }

  /**
   * Creates a new permission IRI based on a UUID.
   *
   * @param shortcode the required project shortcode.
   * @return the IRI of the permission object.
   */
  def makeNew(shortcode: Shortcode): PermissionIri = {
    val uuid = UuidUtil.makeRandomBase64EncodedUuid
    unsafeFrom(s"http://rdfh.ch/permissions/${shortcode.value}/$uuid")
  }
}
