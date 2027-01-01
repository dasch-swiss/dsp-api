/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.rdf

import org.junit.runner.RunWith
import zio.Runtime
import zio.Unsafe
import zio.test.Spec
import zio.test.ZIOSpecDefault
import zio.test.assertTrue

import java.nio.file.Paths

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.*
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.v2.responder.KnoraJsonLDResponseV2
import org.knora.webapi.util.FileUtil

@RunWith(classOf[DspZTestJUnitRunner])
class KnoraResponseV2Spec extends ZIOSpecDefault {

  private val appConfig =
    Unsafe.unsafe(implicit u => Runtime.default.unsafe.run(AppConfig.parseConfig).getOrThrowFiberFailure())

  private val hierarchicalJsonLD = JsonLDDocument(
    JsonLDObject(
      value = Map(
        "@id"                           -> JsonLDString(value = "http://rdfh.ch/foo1"),
        "@type"                         -> JsonLDString(value = "http://example.org/foo#Foo"),
        "http://example.org/foo#hasBar" -> JsonLDObject(
          value = Map(
            "@type"                                      -> JsonLDString(value = "http://example.org/foo#Bar"),
            "http://www.w3.org/2000/01/rdf-schema#label" -> JsonLDString(value = "bar 1"),
          ),
        ),
        "http://www.w3.org/2000/01/rdf-schema#label" -> JsonLDString(value = "foo 1"),
        "http://example.org/foo#hasOtherFoo"         -> JsonLDObject(value =
          Map(
            "@id"                                        -> JsonLDString(value = "http://rdfh.ch/foo2"),
            "@type"                                      -> JsonLDString(value = "http://example.org/foo#Foo"),
            "http://www.w3.org/2000/01/rdf-schema#label" -> JsonLDString(value = "foo 2"),
            "http://example.org/foo#hasIndex"            -> JsonLDInt(value = 3),
            "http://example.org/foo#hasBar"              -> JsonLDObject(value =
              Map(
                "@type"                                      -> JsonLDString(value = "http://example.org/foo#Bar"),
                "http://www.w3.org/2000/01/rdf-schema#label" -> JsonLDString(value = "bar 2"),
              ),
            ),
          ),
        ),
      ),
    ),
  )

  private val flatJsonLD = JsonLDDocument(
    JsonLDObject(
      value = Map(
        "@graph" -> JsonLDArray(value =
          Vector(
            JsonLDObject(value =
              Map(
                "@id"                                        -> JsonLDString(value = "http://rdfh.ch/foo1"),
                "@type"                                      -> JsonLDString(value = "http://example.org/foo#Foo"),
                "http://www.w3.org/2000/01/rdf-schema#label" -> JsonLDString(value = "foo 1"),
                "http://example.org/foo#hasBar"              -> JsonLDObject(value =
                  Map(
                    "@type"                                      -> JsonLDString(value = "http://example.org/foo#Bar"),
                    "http://www.w3.org/2000/01/rdf-schema#label" -> JsonLDString(value = "bar 1"),
                  ),
                ),
                "http://example.org/foo#hasOtherFoo" -> JsonLDObject(
                  value = Map("@id" -> JsonLDString(value = "http://rdfh.ch/foo2")),
                ),
              ),
            ),
            JsonLDObject(value =
              Map(
                "@id"                                        -> JsonLDString(value = "http://rdfh.ch/foo2"),
                "@type"                                      -> JsonLDString(value = "http://example.org/foo#Foo"),
                "http://www.w3.org/2000/01/rdf-schema#label" -> JsonLDString(value = "foo 2"),
                "http://example.org/foo#hasIndex"            -> JsonLDInt(value = 3),
                "http://example.org/foo#hasBar"              -> JsonLDObject(value =
                  Map(
                    "http://www.w3.org/2000/01/rdf-schema#label" -> JsonLDString(value = "bar 2"),
                    "@type"                                      -> JsonLDString(value = "http://example.org/foo#Bar"),
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    ),
    isFlat = true,
  )

  /**
   * A test implementation of [[KnoraJsonLDResponseV2]].
   */
  case class JsonLDTestResponse(jsonLDDocument: JsonLDDocument) extends KnoraJsonLDResponseV2 {

    override protected def toJsonLDDocument(
      targetSchema: ApiV2Schema,
      appConfig: AppConfig,
      schemaOptions: Set[Rendering],
    ): JsonLDDocument = jsonLDDocument
  }

  val spec: Spec[Any, Nothing] = suite("KnoraResponseV2")(
    test("convert JSON-LD to Turtle") {
      // Read a JSON-LD file representing a resource.
      val jsonLD: String =
        FileUtil.readTextFile(
          Paths.get("test_data/generated_test_data/resourcesR2RV2/BookReiseInsHeiligeLand.jsonld"),
        )

      // Wrap it in a KnoraJsonLDResponseV2.
      val jsonLDTestResponse = JsonLDTestResponse(JsonLDUtil.parseJsonLD(jsonLD))

      // Ask the KnoraJsonLDResponseV2 to convert the content to Turtle.
      val turtle: String = jsonLDTestResponse.format(
        rdfFormat = Turtle,
        targetSchema = ApiV2Complex,
        schemaOptions = Set.empty,
        appConfig = appConfig,
      )

      // Parse the Turtle to an RDF4J Model.
      val parsedTurtle: RdfModel = RdfModel.fromTurtle(turtle)

      // Read an isomorphic Turtle file and parse it to an RDF4J Model.
      val expectedTurtle: String =
        FileUtil.readTextFile(
          Paths.get("test_data/generated_test_data/resourcesR2RV2/BookReiseInsHeiligeLand.ttl"),
        )
      val parsedExpectedTurtle: RdfModel = RdfModel.fromTurtle(expectedTurtle)

      // Compare the two models.
      assertTrue(parsedTurtle == parsedExpectedTurtle)
    },
    test("convert a hierarchical JsonLDDocument to a flat one") {
      val actual = JsonLDTestResponse(hierarchicalJsonLD)
        .format(JsonLD, ApiV2Complex, Set(JsonLdRendering.Flat), appConfig)

      assertTrue(JsonLDUtil.parseJsonLD(actual).body == flatJsonLD.body)
    },
    test("keep a hierarchical JsonLDDocument hierarchical") {
      val actual = JsonLDTestResponse(hierarchicalJsonLD)
        .format(JsonLD, ApiV2Complex, Set(JsonLdRendering.Hierarchical), appConfig)

      assertTrue(JsonLDUtil.parseJsonLD(actual).body == hierarchicalJsonLD.body)
    },
  )
}
