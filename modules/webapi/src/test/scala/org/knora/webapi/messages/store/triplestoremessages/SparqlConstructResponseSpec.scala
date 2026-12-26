/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.store.triplestoremessages

import org.junit.runner.RunWith
import zio.test.*

import dsp.errors.DataConversionException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.util.rdf.RdfModel
import org.knora.webapi.slice.common.iri.KnownIris

@RunWith(classOf[DspZTestJUnitRunner])
class SparqlConstructResponseSpec extends ZIOSpecDefault {

  private val node = "http://rdfh.ch/lists/0001/a-list"

  private def literalsOf(statements: String) =
    SparqlConstructResponse
      .make(
        RdfModel.fromTurtle(
          s"""PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
             |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |<$node> $statements .""".stripMargin,
        ),
      )
      .literalsBySubject

  override def spec = suite("SparqlConstructResponse.literalsBySubject")(
    test("groups the literals of each subject by typed property") {
      for {
        literals <- literalsOf("""rdfs:label "a", "b" ; knora-base:isRootNode true ; knora-base:listNodePosition 3""")
      } yield assertTrue(
        literals.keySet == Set(IriSubjectV2(node)),
        literals(IriSubjectV2(node))(KnownIris.Rdfs.Label).map(_.toString).toSet == Set("a", "b"),
        literals(IriSubjectV2(node))(KnownIris.KnoraBase.IsRootNode) == Seq(BooleanLiteralV2(true)),
        literals(IriSubjectV2(node))(KnownIris.KnoraBase.ListNodePosition) == Seq(IntLiteralV2(3)),
      )
    },
    test("refuses a property that is not valid") {
      for {
        exit <- literalsOf("""<http://rdfh.ch/0001/a-thing> "a"""").exit
      } yield assertTrue(exit.causeOption.flatMap(_.failureOption).exists(_.isInstanceOf[DataConversionException]))
    },
  )
}
