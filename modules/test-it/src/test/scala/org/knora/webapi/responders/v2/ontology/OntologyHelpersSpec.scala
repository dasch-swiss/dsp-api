/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2.ontology

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.EntityName
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.model.Cardinality
import org.knora.webapi.slice.ontology.domain.model.Cardinality.*
import org.knora.webapi.slice.ontology.repo.service.OntologyCache

@RunWith(classOf[DspZTestJUnitRunner])
class OntologyHelpersSpec extends E2EZSpec {

  override val rdfDataObjects: List[RdfDataObject] = List(
    RdfDataObject(
      path = "test_data/project_ontologies/freetest-onto.ttl",
      name = "http://www.knora.org/ontology/0001/freetest",
    ),
  )

  private val getStrictestCardinalitiesFromClassesSuite = {
    val freetestOntologyIri = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/freetest")
    // define the classes
    val unbounded  = ClassIri(freetestOntologyIri, EntityName.unsafeFrom("PubMayHaveMany"))  // 0-n
    val atLeastOne = ClassIri(freetestOntologyIri, EntityName.unsafeFrom("PubMustHaveSome")) // 1-n
    val zeroOrOne  = ClassIri(freetestOntologyIri, EntityName.unsafeFrom("PubMayHaveOne"))   // 0-1
    val exactlyOne = ClassIri(freetestOntologyIri, EntityName.unsafeFrom("PubMustHaveOne"))  // 1

    // define all test cases and the expected results
    val testCases: List[(Set[ClassIri], Cardinality)] = List(
      (Set(unbounded), Unbounded),
      (Set(atLeastOne), AtLeastOne),
      (Set(zeroOrOne), ZeroOrOne),
      (Set(exactlyOne), ExactlyOne),
      (Set(unbounded, atLeastOne), AtLeastOne),
      (Set(unbounded, zeroOrOne), ZeroOrOne),
      (Set(unbounded, exactlyOne), ExactlyOne),
      (Set(atLeastOne, zeroOrOne), ExactlyOne),
      (Set(atLeastOne, exactlyOne), ExactlyOne),
      (Set(zeroOrOne, exactlyOne), ExactlyOne),
      (Set(unbounded, atLeastOne, zeroOrOne), ExactlyOne),
      (Set(unbounded, atLeastOne, exactlyOne), ExactlyOne),
      (Set(unbounded, zeroOrOne, exactlyOne), ExactlyOne),
      (Set(atLeastOne, zeroOrOne, exactlyOne), ExactlyOne),
      (Set(unbounded, atLeastOne, zeroOrOne, exactlyOne), ExactlyOne),
    )
    // define the property we are interested in
    val hasPublicationDate = PropertyIri(freetestOntologyIri, EntityName.unsafeFrom("hasPublicationDate"))

    def getStrictestCardinalitiesFromClasses(classes: Set[ClassIri]): RIO[OntologyCache, Option[Cardinality]] =
      ZIO.serviceWithZIO[OntologyCache](_.getCacheData).map { cacheData =>
        OntologyHelpers
          .getStrictestCardinalitiesFromClasses(classes.toSet[ClassRef], cacheData)
          .get(hasPublicationDate)
          .map(_.cardinality)
      }

    suite("getStrictestCardinalitiesFromClasses")(testCases.map {
      case (classes: Set[ClassIri], expected: Cardinality) =>
        test(
          s"given property '${hasPublicationDate.name}' and classes" +
            s"classes '${classes.map(_.name).mkString(", ")}' expect cardinality $expected",
        )(getStrictestCardinalitiesFromClasses(classes).map(actual => assertTrue(actual.contains(expected))))
    })
  }

  override val e2eSpec = suite("OntologyHelpers")(getStrictestCardinalitiesFromClassesSuite)
}
