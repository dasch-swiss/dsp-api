/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2.ontology

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import java.util.UUID

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.*
import org.knora.webapi.responders.v2.OntologyResponderV2
import org.knora.webapi.sharedtestdata.SharedTestDataADM
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.api.v2.ontologies.AddCardinalitiesToClassRequestV2
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.TestCandidates
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.model.Cardinality.ZeroOrOne
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.IriObject
import org.knora.webapi.slice.ontology.domain.model.Predicate
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.util.OntologyTestHelper

@RunWith(classOf[DspZTestJUnitRunner])
class AddCardinalitiesToClassSpec extends E2EZSpec {

  private val freetestOntologyIri = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/freetest")

  override val rdfDataObjects: List[RdfDataObject] = List(freetestRdfOntology)

  private def getCardinalityCountFromTriplestore(
    classIri: ClassIri,
    propertyIri: PropertyIri,
  ): ZIO[TriplestoreService, Throwable, String] = {
    val sparqlCountQuery =
      s"""|PREFIX owl: <http://www.w3.org/2002/07/owl#>
          |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
          |
          |SELECT (count(?blanknode) as ?count)
          |WHERE {
          |  <${classIri}> rdfs:subClassOf ?blanknode
          |  FILTER isBlank(?blanknode)
          |  ?blanknode owl:onProperty <${propertyIri}>
          |}
          |""".stripMargin
    ZIO
      .serviceWithZIO[TriplestoreService](_.query(Select(sparqlCountQuery)))
      .map(_.results.bindings.head.rowMap.values.head)
  }

  val e2eSpec: Spec[env, Any] = suite("The ontology responder")(
    test("add a cardinality to a class without duplicating all existing cardinalities in the triplestore") {
      val classIri       = ClassIri.unsafeFrom(s"$freetestOntologyIri#Book")
      val propertyIri    = PropertyIri.unsafeFrom(s"$freetestOntologyIri#hasAuthor")
      val newPropertyIri = PropertyIri.unsafeFrom(s"$freetestOntologyIri#hasName")

      for {
        // assert that the cardinality for `:hasAuthor` is only once in the triplestore
        countInitial <- getCardinalityCountFromTriplestore(classIri, propertyIri)

        // add additional cardinality to the class
        ontologyLastModificationDate <- OntologyTestHelper.lastModificationDate(freetestOntologyIri)
        grant                        <-
          ZIO.serviceWithZIO[AuthorizationRestService](
            _.authorizeProjectAdminById(TestCandidates.of(SharedTestDataADM.anythingAdminUser), anythingProjectIri),
          )
        _ <- ZIO.serviceWithZIO[OntologyResponderV2](
               _.addCardinalitiesToClass(
                 AddCardinalitiesToClassRequestV2(
                   classDefinition = ClassDefinition(
                     classIri = classIri,
                     predicates = Map(
                       KnownIris.Rdf.Type -> Predicate(
                         predicateIri = KnownIris.Rdf.Type,
                         objects = Vector(IriObject(KnownIris.Owl.Class)),
                       ),
                     ),
                     directCardinalities = Map(newPropertyIri -> KnoraCardinalityInfo(cardinality = ZeroOrOne)),
                   ),
                   lastModificationDate = ontologyLastModificationDate,
                   apiRequestID = UUID.randomUUID,
                 ),
                 grant,
               ),
             )

        // assert that the cardinalities for `:hasAuthor` and `:hasName` is still only once in the triplestore
        countAfterwards  <- getCardinalityCountFromTriplestore(classIri, propertyIri)
        countNewProperty <- getCardinalityCountFromTriplestore(classIri, newPropertyIri)
      } yield assertTrue(
        countInitial == "1",
        countAfterwards == "1",
        countNewProperty == "1",
      )
    },
  )
}
