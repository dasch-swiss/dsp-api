/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class StandoffTagIriSpec extends ZIOSpecDefault {

  private val valueIri = "http://rdfh.ch/0001/thing-with-history/values/xZisRC3jPkcplt1hQQdb-A"

  override val spec = suite("StandoffTagIri")(
    test("reads the start index of a standoff tag") {
      check(Gen.fromIterable(Seq(0, 7, 5599))) { startIndex =>
        val iri = s"$valueIri/standoff/$startIndex"
        assertTrue(StandoffTagIri.from(iri).map(tag => (tag.value, tag.startIndex)) == Right((iri, startIndex)))
      }
    },
    test("rejects an IRI that is not the IRI of a standoff tag") {
      val invalid = Seq(
        valueIri,
        s"$valueIri/standoff/",
        s"$valueIri/standoff/x",
        s"$valueIri/standoff/-1",
        s"$valueIri/standoff/99999999999",
        "http://rdfh.ch/0001/thing-with-history/standoff/1",
        "http://www.knora.org/ontology/standoff#StandoffBoldTag",
        "",
      )
      check(Gen.fromIterable(invalid)) { iri =>
        assertTrue(StandoffTagIri.from(iri) == Left(s"Invalid standoff tag IRI: $iri"))
      }
    },
  )
}
