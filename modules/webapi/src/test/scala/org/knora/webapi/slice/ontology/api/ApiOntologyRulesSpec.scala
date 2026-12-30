/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.api

import org.eclipse.rdf4j.model.vocabulary.XSD
import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Simple
import org.knora.webapi.slice.common.iri.ApiIri

@RunWith(classOf[DspZTestJUnitRunner])
class ApiOntologyRulesSpec extends ZIOSpecDefault {

  private def predicateObject(schema: ApiV2Schema, propertyIri: String, predicateIri: String): Option[String] =
    ApiOntologyRules
      .of(schema)
      .externalPropertiesToAdd
      .get(ApiIri(propertyIri, schema))
      .flatMap(_.iriObjects(ApiIri(predicateIri, schema)).headOption)
      .map(_.value)

  def spec: Spec[TestEnvironment, Any] = suite("ApiOntologyRules")(
    suite("knora-api:externalUrl keeps xsd:anyURI although knora-base stores xsd:string")(
      test("in the complex schema") {
        val iri = KnoraApiV2Complex.ExternalUrl
        assertTrue(
          predicateObject(ApiV2Complex, iri, KnoraApiV2Complex.ObjectType).contains(XSD.ANYURI.toString),
          predicateObject(ApiV2Complex, iri, KnoraApiV2Complex.SubjectType)
            .contains(KnoraApiV2Complex.StillImageExternalFileValue),
        )
      },
      test("in the simple schema") {
        val iri = KnoraApiV2Simple.ExternalUrl
        assertTrue(
          predicateObject(ApiV2Simple, iri, KnoraApiV2Simple.ObjectType).contains(XSD.ANYURI.toString),
          predicateObject(ApiV2Simple, iri, KnoraApiV2Simple.SubjectType).contains(KnoraApiV2Simple.File),
        )
      },
    ),
  )
}
