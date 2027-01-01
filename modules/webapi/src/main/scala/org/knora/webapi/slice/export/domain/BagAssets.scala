/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.knora.bagit.domain.BagInfo

enum BagAssets(val value: String) {
  case Included extends BagAssets("included")
  case Skipped  extends BagAssets("skipped")
  case Absent   extends BagAssets("none")

  def field: (String, String) = (BagAssets.FieldName, value)
}

object BagAssets {

  private val FieldName = "Assets"

  def from(bagInfo: BagInfo): Either[String, Option[BagAssets]] =
    bagInfo.additionalFields.collect { case (FieldName, value) => value } match {
      case Nil          => Right(None)
      case value :: Nil =>
        BagAssets.values
          .find(_.value == value)
          .toRight(s"Unknown value '$value' of '$FieldName' in bag-info.txt")
          .map(Some(_))
      case _ => Left(s"Field '$FieldName' appears more than once in bag-info.txt")
    }
}
