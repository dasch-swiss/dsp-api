/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import scala.util.matching.Regex

import org.knora.webapi.slice.common.StringValueCompanion
import org.knora.webapi.slice.common.Value.StringValue

final case class PublicId private (override val value: String) extends StringValue

object PublicId extends StringValueCompanion[PublicId] {

  private val Pattern: Regex = "^[A-Za-z0-9]{1,64}$".r

  def from(value: String): Either[String, PublicId] =
    if (Pattern.matches(value)) Right(PublicId(value))
    else Left("A public_id must be 1 to 64 ASCII letters or digits.")
}
