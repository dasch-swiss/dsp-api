/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.config

import com.typesafe.config.ConfigFactory
import com.typesafe.config.ConfigValueFactory
import zio.Chunk
import zio.Config
import zio.config.magnolia.DeriveConfig

import scala.util.Try

final case class ExportBudget private (bytes: Long)

object ExportBudget {

  private val default = ExportBudget(200_000_000_000L)

  def from(value: String): Either[String, ExportBudget] =
    value.trim match {
      case ""   => Right(default)
      case "0"  => Right(ExportBudget(0))
      case size =>
        Option
          .when(size.last.isLetter)(ConfigValueFactory.fromAnyRef(size))
          .flatMap(v => Try(ConfigFactory.empty().withValue("size", v).getBytes("size").longValue).toOption)
          .filter(_ >= 0)
          .map(ExportBudget(_))
          .toRight(s"'$value' is not a size with a unit, such as '200 GB' or '500 GiB', nor 0")
    }

  given DeriveConfig[ExportBudget] =
    DeriveConfig(DeriveConfig[String].desc.mapOrFail(from(_).left.map(Config.Error.InvalidData(Chunk.empty, _))))
}
