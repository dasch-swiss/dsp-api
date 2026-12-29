/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.messages.util.rdf.OntologyPrefix
import org.knora.webapi.slice.common.iri.OntologyIri

@RunWith(classOf[DspZTestJUnitRunner])
class OntologyPrefixesSpec extends ZIOSpecDefault {
  private val converter = DefinitionIriConverter("0.0.0.0:3333")

  override val spec = suite("OntologyPrefixes")(
    test("tell the prefixes of ontologies with the same name apart by project") {
      val prefixes = Set(
        "http://www.knora.org/ontology/0001/anything",
        "http://www.knora.org/ontology/0803/anything",
      ).map(iri => OntologyPrefixes.of(OntologyIri.unsafeFrom(iri), ApiV2Complex, converter))
      assertTrue(
        prefixes == Set(
          OntologyPrefix("anything", "p0001-anything", "http://0.0.0.0:3333/ontology/0001/anything/v2#"),
          OntologyPrefix("anything", "p0803-anything", "http://0.0.0.0:3333/ontology/0803/anything/v2#"),
        ),
      )
    },
    test("leave out built-in ontologies") {
      val builtIn =
        Set("knora-base", "standoff").map(it => OntologyIri.unsafeFrom(s"http://www.knora.org/ontology/$it"))
      assertTrue(OntologyPrefixes.ofProjectOntologies(builtIn, ApiV2Complex, converter).isEmpty)
    },
  )
}
