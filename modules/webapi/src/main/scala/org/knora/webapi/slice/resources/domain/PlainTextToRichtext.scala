/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.domain

import scala.util.Try

import org.knora.webapi.ApiV2Complex
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.util.standoff.StandoffTagUtilV2
import org.knora.webapi.messages.util.standoff.StandoffTagUtilV2.TextWithStandoffTagsV2
import org.knora.webapi.messages.v2.responder.standoffmessages.GetMappingResponseV2
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueType

/**
 * Converts a plain-text value into standard-mapping richtext, the way a value written through the API with
 * the standard mapping looks.
 */
object PlainTextToRichtext {

  /**
   * The standard-mapping XML of a plain string: `&`, `<` and `>` escaped, every line break (`\r\n`, `\n` or `\r`)
   * a `<br/>`, wrapped in `<text>`.
   */
  def toStandardXml(text: String): String = {
    val body = text
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\r\n", "<br/>")
      .replace("\n", "<br/>")
      .replace("\r", "<br/>")
    s"<text>$body</text>"
  }

  /** The result of `a`, or the message of what it threw. */
  def attempt[A](a: => A): Either[String, A] =
    Try(a).toEither.left.map(e => Option(e.getMessage).getOrElse(e.getClass.getSimpleName))

  /**
   * Converts a plain string to text with standoff, using the given standard mapping.
   * Fails when the string cannot be represented as XML 1.0 (e.g. control characters) or contains U+2029.
   */
  def toTextWithStandoff(
    text: String,
    mapping: GetMappingResponseV2,
  )(implicit stringFormatter: StringFormatter): Either[String, TextWithStandoffTagsV2] =
    attempt(
      StandoffTagUtilV2.convertXMLtoStandoffTagV2(toStandardXml(text), mapping, acceptStandoffLinksToClientIDs = false),
    )

  /**
   * Converts a plain string to a formatted-text value content with the given standard mapping.
   */
  def toFormattedTextValue(
    text: String,
    language: Option[String],
    comment: Option[String],
    mapping: GetMappingResponseV2,
  )(implicit stringFormatter: StringFormatter): Either[String, TextValueContentV2] =
    toTextWithStandoff(text, mapping).map { converted =>
      TextValueContentV2(
        ontologySchema = ApiV2Complex,
        maybeValueHasString = Some(converted.text),
        textValueType = TextValueType.FormattedText,
        valueHasLanguage = language,
        standoff = converted.standoffTagV2,
        mappingIri = Some(mapping.mappingIri),
        mapping = Some(mapping.mapping),
        comment = comment,
      )
    }
}
