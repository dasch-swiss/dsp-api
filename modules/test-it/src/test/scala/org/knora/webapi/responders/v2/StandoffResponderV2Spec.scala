/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import org.junit.runner.RunWith
import zio.ZIO
import zio.test.assertTrue

import java.util.UUID

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.*
import org.knora.webapi.messages.store.triplestoremessages.*
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.common.NewStandoffMapping
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.TestCandidates
import org.knora.webapi.slice.resources.repo.GetMappingQuery
import org.knora.webapi.store.triplestore.api.TriplestoreService

@RunWith(classOf[DspZTestJUnitRunner])
class StandoffResponderV2Spec extends E2EZSpec {

  private val mappingXml =
    s"""<?xml version="1.0" encoding="UTF-8"?>
       |<mapping xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
       |         xsi:noNamespaceSchemaLocation="../../../webapi/src/main/resources/mappingXMLToStandoff.xsd">
       |
       |    <mappingElement>
       |        <tag>
       |            <name>text</name>
       |            <class>noClass</class>
       |            <namespace>noNamespace</namespace>
       |            <separatesWords>false</separatesWords>
       |        </tag>
       |        <standoffClass>
       |            <classIri>http://www.knora.org/ontology/standoff#StandoffRootTag</classIri>
       |            <attributes>
       |                <attribute>
       |                    <attributeName>documentType</attributeName>
       |                    <namespace>noNamespace</namespace>
       |                    <propertyIri>http://www.knora.org/ontology/standoff#standoffRootTagHasDocumentType</propertyIri>
       |                </attribute>
       |            </attributes>
       |        </standoffClass>
       |    </mappingElement>
       |
       |    <mappingElement>
       |        <tag>
       |            <name>section</name>
       |            <class>noClass</class>
       |            <namespace>noNamespace</namespace>
       |            <separatesWords>false</separatesWords>
       |        </tag>
       |        <standoffClass>
       |            <classIri>http://www.knora.org/ontology/standoff#StandoffParagraphTag</classIri>
       |        </standoffClass>
       |    </mappingElement>
       |
       |    <mappingElement>
       |        <tag>
       |            <name>italic</name>
       |            <class>noClass</class>
       |            <namespace>noNamespace</namespace>
       |            <separatesWords>false</separatesWords>
       |        </tag>
       |        <standoffClass>
       |            <classIri>http://www.knora.org/ontology/standoff#StandoffItalicTag</classIri>
       |        </standoffClass>
       |    </mappingElement>
       |
       |</mapping>
       |""".stripMargin

  override val e2eSpec = suite("The standoff responder")(
    test("create a standoff mapping in the grant's project") {
      val mappingName = "customMapping"
      for {
        grant <- ZIO.serviceWithZIO[AuthorizationRestService](
                   _.authorizeProjectAdminById(TestCandidates.of(anythingAdminUser), anythingProjectIri),
                 )
        response <-
          ZIO.serviceWithZIO[StandoffResponderV2](
            _.createMappingV2(grant, NewStandoffMapping("custom mapping", mappingName, mappingXml), UUID.randomUUID()),
          )
        expectedMappingIRI = f"${anythingProjectIri.value}/mappings/$mappingName"
        mappingFromDB     <- ZIO.serviceWithZIO[TriplestoreService](
                           _.query(GetMappingQuery.build(StandoffMappingIri.unsafeFrom(response.mappingIri))),
                         )
      } yield assertTrue(
        mappingFromDB.statements.nonEmpty,
        mappingFromDB.statements.get(expectedMappingIRI).nonEmpty,
        response.mappingIri == expectedMappingIRI,
        response.projectIri == anythingProjectIri,
      )
    },
  )
}
