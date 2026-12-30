/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.standoff

import org.junit.runner.RunWith
import zio.test.Spec
import zio.test.ZIOSpecDefault
import zio.test.assertTrue

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.v2.responder.standoffmessages.*
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.service.EntityInfos

@RunWith(classOf[DspZTestJUnitRunner])
class StandoffTagUtilV2RootTagSpec extends ZIOSpecDefault {

  private val rootTagIri = OntologyConstants.Standoff.StandoffRootTag

  // A hermetic mapping that maps only the root element, as the standard mapping does for "text".
  private val mappingResponse: GetMappingResponseV2 = {
    val rootClassIri = ClassIri.unsafeFrom(rootTagIri)
    GetMappingResponseV2(
      StandoffMappingIri.StandardMapping,
      MappingXMLtoStandoff(
        namespace = Map(
          "noNamespace" -> Map(
            "text" -> Map(
              "noClass" -> XMLTag(
                "text",
                XMLTagToStandoffClass(rootClassIri, Map.empty, dataType = None),
                separatorRequired = false,
              ),
            ),
          ),
        ),
        defaultXSLTransformation = None,
      ),
      EntityInfos(
        classes = Map(
          rootClassIri -> ClassInfo(
            ClassDefinition(rootClassIri),
            allBaseClasses = Seq.empty,
            isStandoffClass = true,
          ),
        ),
        properties = Map.empty,
      ),
    )
  }

  private def tagCount(xml: String): Int =
    StandoffTagUtilV2
      .convertXMLtoStandoffTagV2(xml, mappingResponse, acceptStandoffLinksToClientIDs = false)
      .standoffTagV2
      .size

  override def spec: Spec[Any, Nothing] =
    suite("StandoffTagUtilV2.convertXMLtoStandoffTagV2")(
      test("the root element always yields a standoff tag, even for an empty root") {
        assertTrue(tagCount("""<?xml version="1.0" encoding="UTF-8"?><text></text>""") == 1)
      },
      test("the root element always yields a standoff tag, even for text without markup") {
        assertTrue(tagCount("<text>plain words only</text>") == 1)
      },
    )
}
