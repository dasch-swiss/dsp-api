/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

/** Runs [[PermissionSetConsistency]] against the project fixtures, which carry links, and against seeded drift. */
@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetConsistencySpec extends E2EZSpec {

  override def rdfDataObjects: List[RdfDataObject] = incunabulaRdfOntologyAndData ++ anythingRdfOntologyAndData

  private val kb    = "http://www.knora.org/ontology/knora-base#"
  private val graph = "http://www.knora.org/data/0001/permconsistency"

  private val literal    = "CR knora-admin:Creator|V knora-admin:KnownUser"
  private val rightSet   = PermissionSet.unsafeFrom(literal)
  private val otherSet   = PermissionSet.unsafeFrom("V knora-admin:UnknownUser")
  private val unparsable = "not a permission literal"

  private def named(name: String) = s"http://rdfh.ch/permconsistency/$name"

  private val check = ZIO.serviceWithZIO[PermissionSetConsistency](_.check)

  private def update(sparql: String) = ZIO.serviceWithZIO[TriplestoreService](_.query(Update(sparql)))

  private val dropSeed = update(s"DROP SILENT GRAPH <$graph>")

  private def seed(triples: String) = dropSeed *> update(s"INSERT DATA { GRAPH <$graph> { $triples } }")

  override val e2eSpec: Spec[env, Any] = suite("PermissionSetConsistency")(
    test("reports nothing on the project fixtures") {
      check.map(report => assertTrue(report == PermissionSetConsistencyReport(Nil, 0, 0)))
    },
    test("reports a wrong link, an unparsable literal, a literal without link and a link without literal") {
      val link = s"<${kb}hasPermissionSet>"
      val lit  = s"<${kb}hasPermissions>"
      for {
        _ <- seed(s"""<${named("good")}> $lit "$literal" ; $link <${rightSet.iri.value}> .
                     |<${named("wrong")}> $lit "$literal" ; $link <${otherSet.iri.value}> .
                     |<${named("garbled")}> $lit "$unparsable" ; $link <${rightSet.iri.value}> .
                     |<${named("unlinked")}> $lit "$literal" .
                     |<${named("literal-less")}> $link <${rightSet.iri.value}> .""".stripMargin)
        seeded <- check
        _      <- dropSeed
        clean  <- check
      } yield assertTrue(
        seeded.mismatched.toSet == Set(
          PermissionSetConsistency.Mismatch(literal, otherSet.iri.value, Some(rightSet.iri.value)),
          PermissionSetConsistency.Mismatch(unparsable, rightSet.iri.value, None),
        ),
        seeded.literalsWithoutLink == 1,
        seeded.linksWithoutLiteral == 1,
        !seeded.isConsistent,
        clean.isConsistent,
      )
    },
  )
}
