/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.domain

import org.junit.runner.RunWith
import zio.test.Spec
import zio.test.ZIOSpecDefault
import zio.test.assertTrue

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.InternalSchema
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.v2.responder.ontologymessages.ClassInfoContentV2
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadClassInfoV2
import org.knora.webapi.messages.v2.responder.ontologymessages.StandoffEntityInfoGetResponseV2
import org.knora.webapi.messages.v2.responder.standoffmessages.*
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueType
import org.knora.webapi.slice.common.StandoffMappingIri

@RunWith(classOf[DspZTestJUnitRunner])
class PlainTextToRichtextSpec extends ZIOSpecDefault {

  private given sf: StringFormatter = TestStringFormatter.instance

  private val rootIri = OntologyConstants.Standoff.StandoffRootTag
  private val brIri   = OntologyConstants.Standoff.StandoffPrefixExpansion + "StandoffBrTag"

  // A hermetic stand-in for the standard mapping, covering the root and br elements.
  private val mapping: GetMappingResponseV2 = {
    def element(name: String, classIri: String, separatorRequired: Boolean) =
      name -> Map(
        "noClass" -> XMLTag(name, XMLTagToStandoffClass(classIri, Map.empty, dataType = None), separatorRequired),
      )
    def classInfo(iri: String) = {
      val smart = sf.toSmartIri(iri)
      smart -> ReadClassInfoV2(
        entityInfoContent = ClassInfoContentV2(classIri = smart, ontologySchema = InternalSchema),
        allBaseClasses = Seq.empty,
        isStandoffClass = true,
      )
    }
    GetMappingResponseV2(
      StandoffMappingIri.StandardMapping,
      MappingXMLtoStandoff(
        namespace = Map(
          "noNamespace" -> Map(element("text", rootIri, false), element("br", brIri, true)),
        ),
        defaultXSLTransformation = None,
      ),
      StandoffEntityInfoGetResponseV2(
        standoffClassInfoMap = Map(classInfo(rootIri), classInfo(brIri)),
        standoffPropertyInfoMap = Map.empty,
      ),
    )
  }

  private val separator = "\u001e"

  private def brCount(text: String): Int =
    PlainTextToRichtext
      .toTextWithStandoff(text, mapping)
      .toOption
      .get
      .standoffTagV2
      .count(_.standoffTagClassIri.toString == brIri)

  override def spec: Spec[Any, Nothing] =
    suite("PlainTextToRichtext")(
      suite("toStandardXml")(
        test("escapes & < >") {
          assertTrue(PlainTextToRichtext.toStandardXml("a & b < c > d") == "<text>a &amp; b &lt; c &gt; d</text>")
        },
        test("turns a line feed into <br/>") {
          assertTrue(PlainTextToRichtext.toStandardXml("a\nb & c") == "<text>a<br/>b &amp; c</text>")
        },
        test("turns a CRLF into a single <br/>") {
          assertTrue(PlainTextToRichtext.toStandardXml("a\r\nb") == "<text>a<br/>b</text>")
        },
        test("turns a lone CR into <br/>") {
          assertTrue(PlainTextToRichtext.toStandardXml("a\rb") == "<text>a<br/>b</text>")
        },
        test("wraps the empty string") {
          assertTrue(PlainTextToRichtext.toStandardXml("") == "<text></text>")
        },
        test("keeps leading and trailing line breaks") {
          assertTrue(PlainTextToRichtext.toStandardXml("\na\n") == "<text><br/>a<br/></text>")
        },
        test("keeps consecutive line breaks") {
          assertTrue(PlainTextToRichtext.toStandardXml("a\n\n\r\nb") == "<text>a<br/><br/><br/>b</text>")
        },
        test("keeps non-BMP characters") {
          assertTrue(PlainTextToRichtext.toStandardXml("a😀b") == "<text>a😀b</text>")
        },
      ),
      suite("toTextWithStandoff")(
        test("replaces each line break with U+001E and yields one br tag per break") {
          val text = "a\nb\r\nc\rd"
          val out  = PlainTextToRichtext.toTextWithStandoff(text, mapping).toOption.get
          assertTrue(out.text == s"a${separator}b${separator}c${separator}d", brCount(text) == 3)
        },
        test("handles leading, trailing and consecutive line breaks") {
          val text = "\n\na\n"
          val out  = PlainTextToRichtext.toTextWithStandoff(text, mapping).toOption.get
          assertTrue(out.text == s"$separator${separator}a$separator", brCount(text) == 3)
        },
        test("keeps non-BMP characters and escaped characters in the text") {
          val out = PlainTextToRichtext.toTextWithStandoff("😀 & <x>", mapping).toOption.get
          assertTrue(out.text == "😀 & <x>")
        },
        test("converts the empty string to the root tag only") {
          val out = PlainTextToRichtext.toTextWithStandoff("", mapping).toOption.get
          assertTrue(out.text == "", out.standoffTagV2.size == 1)
        },
        test("fails with a message for a character XML cannot carry") {
          assertTrue(PlainTextToRichtext.toTextWithStandoff("a\u0001b", mapping).isLeft)
        },
      ),
      suite("toFormattedTextValue")(
        test("builds a formatted-text value with language, comment and the standard mapping") {
          val v = PlainTextToRichtext.toFormattedTextValue("a\nb", Some("en"), Some("c"), mapping).toOption.get
          assertTrue(
            v.textValueType == TextValueType.FormattedText,
            v.maybeValueHasString.contains(s"a${separator}b"),
            v.valueHasLanguage.contains("en"),
            v.comment.contains("c"),
            v.mappingIri.contains(StandoffMappingIri.StandardMapping),
          )
        },
      ),
    )
}
