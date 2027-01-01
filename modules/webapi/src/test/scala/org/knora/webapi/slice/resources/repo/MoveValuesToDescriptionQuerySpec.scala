/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.apache.jena.query.DatasetFactory
import org.apache.jena.rdf.model.ModelFactory
import org.apache.jena.update.UpdateAction
import org.apache.jena.update.UpdateFactory
import org.junit.runner.RunWith
import zio.test.*

import java.time.Instant
import scala.jdk.CollectionConverters.*

import org.knora.sparqlbuilder.Iri
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.common.iri.PropertyIri

@RunWith(classOf[DspZTestJUnitRunner])
class MoveValuesToDescriptionQuerySpec extends ZIOSpecDefault {

  private val graphIri = "http://www.knora.org/data/0001/anything"
  private val graph    = Iri.unsafeFrom(graphIri)
  private val property = PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasDescriptionText")
  private val date     = Instant.parse("2026-12-10T12:00:00Z")

  override def spec: Spec[TestEnvironment, Any] = suite("MoveValuesToDescriptionQuerySpec")(
    test("renders two operations: the modification date, then the move with the order shift") {
      val sparql  = MoveValuesToDescriptionQuery.build(graph, property, date).sparql
      val request = UpdateFactory.create(sparql)
      assertTrue(
        request.getOperations.size == 2,
        sparql.contains(
          """?res knora-base:lastModificationDate "2026-12-10T12:00:00Z"^^<http://www.w3.org/2001/XMLSchema#dateTime> .""",
        ),
        sparql.contains("?res knora-base:hasDescription ?value ."),
        sparql.contains("SELECT ?res (MAX(?order) AS ?maxOrder)"),
        sparql.contains("BIND(COALESCE(?maxOrder, -1) + 1 + COALESCE(?oldOrder, 0) AS ?newOrder)"),
      )
    },
    test("moves the values behind the existing descriptions, in order, and is idempotent") {
      val ds = DatasetFactory.create()
      UpdateAction.parseExecute(
        s"""PREFIX kb: <http://www.knora.org/ontology/knora-base#>
           |PREFIX a: <http://www.knora.org/ontology/0001/anything#>
           |INSERT DATA { GRAPH <$graphIri> {
           |  <http://r/1> a:hasDescriptionText <http://r/1/v1>, <http://r/1/v2> ;
           |     kb:hasDescription <http://r/1/d1> ;
           |     kb:lastModificationDate "2020-01-01T00:00:00Z"^^<http://www.w3.org/2001/XMLSchema#dateTime> .
           |  <http://r/1/d1> kb:valueHasOrder 3 .
           |  <http://r/1/v1> kb:valueHasOrder 0 .
           |  <http://r/1/v2> kb:valueHasOrder 1 ; kb:isDeleted true .
           |  <http://r/2> a:hasDescriptionText <http://r/2/v1> .
           |  <http://r/2/v1> kb:valueHasOrder 0 .
           |} }""".stripMargin,
        ds,
      )
      val update = MoveValuesToDescriptionQuery.build(graph, property, date).sparql
      UpdateAction.parseExecute(update, ds)
      val afterFirst = ModelFactory.createDefaultModel().add(ds.getNamedModel(graphIri))
      UpdateAction.parseExecute(update, ds)
      val model            = ds.getNamedModel(graphIri)
      def order(v: String) =
        model
          .listObjectsOfProperty(
            model.createResource(v),
            model.createProperty("http://www.knora.org/ontology/knora-base#valueHasOrder"),
          )
          .asScala
          .map(_.asLiteral().getInt)
          .toList
      val descriptions = model
        .listObjectsOfProperty(
          model.createResource("http://r/1"),
          model.createProperty("http://www.knora.org/ontology/knora-base#hasDescription"),
        )
        .asScala
        .map(_.asResource().getURI)
        .toSet
      assertTrue(
        model.isIsomorphicWith(afterFirst),
        descriptions == Set("http://r/1/d1", "http://r/1/v1", "http://r/1/v2"),
        order("http://r/1/d1") == List(3),
        order("http://r/1/v1") == List(4),
        order("http://r/1/v2") == List(5),
        order("http://r/2/v1") == List(0),
        !model.contains(
          model.createResource("http://r/1"),
          model.createProperty("http://www.knora.org/ontology/0001/anything#hasDescriptionText"),
        ),
        model
          .listObjectsOfProperty(
            model.createResource("http://r/2"),
            model.createProperty("http://www.knora.org/ontology/knora-base#lastModificationDate"),
          )
          .asScala
          .size == 1,
      )
    },
  )
}
