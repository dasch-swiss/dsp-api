/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.service

import zio.URLayer
import zio.ZLayer

import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import scala.util.Try

import dsp.errors.DataConversionException
import dsp.valueobjects.UuidUtil
import org.knora.webapi.config.AppConfig
import org.knora.webapi.config.Ark
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.common.ResourceId
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.util.Base64UrlCheckDigit

final class ArkUrls(ark: Ark) {
  import ArkUrls.*

  def forProject(shortcode: Shortcode): String =
    s"${ark.resolver}/ark:/${ark.assignedNumber}/$ArkVersion/${shortcode.value}"

  def forResource(resourceIri: ResourceIri, timestamp: Option[Instant] = None): String =
    unversionedResourceUrl(resourceIri.shortcode, resourceIri.resourceId) + timestampSuffix(timestamp)

  def forValue(valueIri: ValueIri, valueUuid: UUID, timestamp: Option[Instant] = None): String =
    unversionedResourceUrl(valueIri.shortcode, valueIri.resourceId) + "/" +
      addCheckDigitAndEscape(UuidUtil.base64Encode(valueUuid)) + timestampSuffix(timestamp)

  private def unversionedResourceUrl(shortcode: Shortcode, resourceId: ResourceId): String =
    s"${forProject(shortcode)}/${addCheckDigitAndEscape(resourceId.value)}"
}

object ArkUrls {
  private val ArkVersion = "1"

  private val base64UrlCheckDigit = new Base64UrlCheckDigit

  val layer: URLayer[AppConfig, ArkUrls] = ZLayer.fromFunction((config: AppConfig) => ArkUrls(config.ark))

  def formatTimestamp(timestamp: Instant): String = {
    val t        = timestamp.atOffset(ZoneOffset.UTC)
    val fraction = f"${t.getNano}%09d".replaceAll("0+$", "")
    f"${t.getYear}%04d${t.getMonthValue}%02d${t.getDayOfMonth}%02dT${t.getHour}%02d${t.getMinute}%02d${t.getSecond}%02d${fraction}Z"
  }

  private def timestampSuffix(timestamp: Option[Instant]): String =
    timestamp.fold("")(t => s".${formatTimestamp(t)}")

  private def addCheckDigitAndEscape(id: String): String =
    Try(base64UrlCheckDigit.calculate(id)).fold(
      e => throw DataConversionException(e.getMessage),
      checkDigit => (id + checkDigit).replace('-', '='),
    )
}
