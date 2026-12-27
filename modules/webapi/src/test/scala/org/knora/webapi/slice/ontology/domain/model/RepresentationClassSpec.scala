/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.model

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex
import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris

@RunWith(classOf[DspZTestJUnitRunner])
class RepresentationClassSpec extends ZIOSpecDefault {

  val spec = suite("RepresentationClass")(
    test("RepresentationClass instances should have correct IRI") {
      assertTrue(
        RepresentationClass.ArchiveRepresentation.iri.contains(KnoraBase.ArchiveRepresentation),
        RepresentationClass.AudioRepresentation.iri.contains(KnoraBase.AudioRepresentation),
        RepresentationClass.DDDRepresentation.iri.contains(KnoraBase.DDDRepresentation),
        RepresentationClass.DocumentRepresentation.iri.contains(KnoraBase.DocumentRepresentation),
        RepresentationClass.MovingImageRepresentation.iri.contains(KnoraBase.MovingImageRepresentation),
        RepresentationClass.StillImageRepresentation.iri.contains(KnoraBase.StillImageRepresentation),
        RepresentationClass.TextRepresentation.iri.contains(KnoraBase.TextRepresentation),
        // WithoutRepresentation has no IRI, we could use knora-base:Resource as a placeholder,
        // but it's better to be explicit about the absence of an IRI.
        RepresentationClass.WithoutRepresentation.iri.isEmpty,
      )
    },
    test("from(ClassIri) should correctly map IRIs to RepresentationClass") {
      val tests = Seq(
        (KnoraBase.ArchiveRepresentation, RepresentationClass.ArchiveRepresentation),
        (KnoraBase.AudioRepresentation, RepresentationClass.AudioRepresentation),
        (KnoraBase.DDDRepresentation, RepresentationClass.DDDRepresentation),
        (KnoraBase.DocumentRepresentation, RepresentationClass.DocumentRepresentation),
        (KnoraBase.MovingImageRepresentation, RepresentationClass.MovingImageRepresentation),
        (KnoraBase.StillImageRepresentation, RepresentationClass.StillImageRepresentation),
        (KnoraBase.TextRepresentation, RepresentationClass.TextRepresentation),
      )
      check(Gen.fromIterable(tests))((iriStr, reprClass) =>
        val iri = ClassIri.unsafeFrom(iriStr)
        assertTrue(RepresentationClass.from(iri).contains(reprClass)),
      )
    },
    test("from(ClassIri) should map an IRI read from the complex schema") {
      val iri = TestDefinitionIris.requestIris.ofClass(KnoraApiV2Complex.StillImageRepresentation)
      assertTrue(iri.map(RepresentationClass.from) == Right(Some(RepresentationClass.StillImageRepresentation)))
    },
    test("from(ClassIri) should return None for unknown IRI") {
      val iri = ClassIri.unsafeFrom(KnoraBase.StandoffTag)
      // Given an resource class IRI that does not directly correspond to a representation class
      // the from method should return None and NOT WithoutRepresentation.
      // This is because WithoutRepresentation is a specific case indicating the absence of a representation class.
      // And by only looking at the IRI we cannot determine that, we would have to look at the resource class definition
      // in the ontology. For that we have the OntologyRepo.
      assertTrue(RepresentationClass.from(iri).isEmpty)
    },
  )
}
