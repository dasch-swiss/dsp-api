/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.rdf

import org.junit.runner.RunWith
import zio.*
import zio.json.*
import zio.json.ast.*
import zio.test.*

import java.nio.file.Paths

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.util.FileUtil

@RunWith(classOf[DspZTestJUnitRunner])
class JsonLDUtilSpec extends ZIOSpecDefault {

  // Read a test_data fixture from the classpath (packaged for Bazel via //test_data:fixtures),
  // falling back to the repo-relative filesystem path.
  private def readFixture(relPath: String): String =
    try FileUtil.readTextResource(relPath)
    catch { case _: Throwable => FileUtil.readTextFile(Paths.get("../..", relPath)) }

  def spec = suite("The JSON-LD tool")(
    test(
      "parse JSON-LD text, compact it with an empty context, convert the result to a JsonLDDocument, and convert that back to text",
    ) {
      val ontologyJsonLDInputStr =
        """
          |{
          |  "knora-api:hasOntologies" : {
          |    "@id" : "http://0.0.0.0:3333/ontology/0001/anything/v2",
          |    "@type" : "owl:Ontology",
          |    "knora-api:hasProperties" : {
          |      "anything:hasName" : {
          |        "@id" : "anything:hasName",
          |        "@type" : "owl:ObjectProperty",
          |        "knora-api:objectType" : "http://api.knora.org/ontology/knora-api/v2#TextValue",
          |        "knora-api:subjectType" : "http://0.0.0.0:3333/ontology/0001/anything/v2#Thing",
          |        "rdfs:comment" : [ {
          |          "@language" : "en",
          |          "@value" : "The name of a Thing"
          |        }, {
          |          "@language" : "de",
          |          "@value" : "Der Name eines Dinges"
          |        } ],
          |        "rdfs:label" : [ {
          |          "@language" : "en",
          |          "@value" : "has name"
          |        }, {
          |          "@language" : "de",
          |          "@value" : "hat Namen"
          |        } ],
          |        "rdfs:subPropertyOf" : [ "http://api.knora.org/ontology/knora-api/v2#hasValue", "http://schema.org/name" ]
          |      }
          |    },
          |    "knora-api:lastModificationDate" : "2017-12-19T15:23:42.166Z"
          |  },
          |  "@context" : {
          |    "rdf" : "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
          |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
          |    "owl" : "http://www.w3.org/2002/07/owl#",
          |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
          |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
          |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
          |  }
          |}
                """.stripMargin

      val ontologyCompactedJsonLDOutputStr =
        """
          |{
          |  "http://api.knora.org/ontology/knora-api/v2#hasOntologies" : {
          |    "@id" : "http://0.0.0.0:3333/ontology/0001/anything/v2",
          |    "@type" : "http://www.w3.org/2002/07/owl#Ontology",
          |    "http://api.knora.org/ontology/knora-api/v2#hasProperties" : {
          |      "http://0.0.0.0:3333/ontology/0001/anything/v2#hasName" : {
          |        "@id" : "http://0.0.0.0:3333/ontology/0001/anything/v2#hasName",
          |        "@type" : "http://www.w3.org/2002/07/owl#ObjectProperty",
          |        "http://api.knora.org/ontology/knora-api/v2#objectType" : "http://api.knora.org/ontology/knora-api/v2#TextValue",
          |        "http://api.knora.org/ontology/knora-api/v2#subjectType" : "http://0.0.0.0:3333/ontology/0001/anything/v2#Thing",
          |        "http://www.w3.org/2000/01/rdf-schema#comment" : [ {
          |          "@language" : "en",
          |          "@value" : "The name of a Thing"
          |        }, {
          |          "@language" : "de",
          |          "@value" : "Der Name eines Dinges"
          |        } ],
          |        "http://www.w3.org/2000/01/rdf-schema#label" : [ {
          |          "@language" : "en",
          |          "@value" : "has name"
          |        }, {
          |          "@language" : "de",
          |          "@value" : "hat Namen"
          |        } ],
          |        "http://www.w3.org/2000/01/rdf-schema#subPropertyOf" : [ "http://api.knora.org/ontology/knora-api/v2#hasValue", "http://schema.org/name" ]
          |      }
          |    },
          |    "http://api.knora.org/ontology/knora-api/v2#lastModificationDate" : "2017-12-19T15:23:42.166Z"
          |  }
          |}
                """.stripMargin

      val actual                  = JsonLDUtil.parseJsonLD(ontologyJsonLDInputStr)
      val receivedOutputAsJsValue = actual.toPrettyString().fromJson[Json]
      val expectedOutputAsJsValue = ontologyCompactedJsonLDOutputStr.fromJson[Json]
      assertTrue(receivedOutputAsJsValue == expectedOutputAsJsValue)
    },
    test("convert JSON-LD representing an ontology to an RDF4J Model") {
      // Read a JSON-LD file.
      val inputJsonLD: String =
        readFixture("test_data/generated_test_data/ontologyR2RV2/anythingOntologyWithValueObjects.jsonld")

      // Parse it to a JsonLDDocument.
      val jsonLDDocument: JsonLDDocument = JsonLDUtil.parseJsonLD(inputJsonLD)

      // Convert that document to an RDF4J Model.
      val outputModel: RdfModel = jsonLDDocument.toRdfModel

      // Read an isomorphic Turtle file.
      val expectedTurtle: String =
        readFixture("test_data/generated_test_data/ontologyR2RV2/anythingOntologyWithValueObjects.ttl")

      // Parse the Turtle to an RDF4J Model.
      val expectedModel: RdfModel = RdfModel.fromTurtle(expectedTurtle)

      // Compare the parsed Turtle with the model generated by the JsonLDDocument.
      assertTrue(outputModel == expectedModel)
    },
    test("convert JSON-LD representing a resource to an RDF4J Model") {
      // Read a JSON-LD file.
      val inputJsonLD: String =
        readFixture("test_data/generated_test_data/resourcesR2RV2/BookReiseInsHeiligeLand.jsonld")

      // Parse it to a JsonLDDocument.
      val jsonLDDocument: JsonLDDocument = JsonLDUtil.parseJsonLD(inputJsonLD)

      // Convert the document to an RDF4J Model.
      val outputModel: RdfModel = jsonLDDocument.toRdfModel

      // Read an isomorphic Turtle file.
      val expectedTurtle =
        readFixture("test_data/generated_test_data/resourcesR2RV2/BookReiseInsHeiligeLand.ttl")

      // Parse it to an RDF4J Model.
      val expectedModel = RdfModel.fromTurtle(expectedTurtle)

      // Compare that with the model generated by the JsonLDDocument.
      assertTrue(outputModel == expectedModel)
    },
    test("correctly process input that results in an empty blank node") {
      // The JSON-LD parser ignores statements with invalid IRIs, and this can produce an empty
      // blank node.

      val jsonLDWithInvalidProperties =
        """{
          |   "http://ns.dasch.swiss/repository#hasLicense":{
          |      "type": "https://schema.org/URL",
          |      "value": "https://creativecommons.org/licenses/by/3.0"
          |   }
          |}""".stripMargin

      // Parse the JSON-LD and check the parsed data structure.

      val jsonLDDocument = JsonLDUtil.parseJsonLD(jsonLDWithInvalidProperties)

      val expectedJsonLDDocument = JsonLDDocument(
        body = JsonLDObject(Map("http://ns.dasch.swiss/repository#hasLicense" -> JsonLDObject(Map.empty))),
        context = JsonLDObject(Map.empty),
      )

      // Convert it to an RdfModel and check the result.
      val rdfModel         = jsonLDDocument.toRdfModel
      val expectedRdfModel = RdfModel.fromTurtle("[] <http://ns.dasch.swiss/repository#hasLicense> [] .")

      assertTrue(
        jsonLDDocument == expectedJsonLDDocument,
        rdfModel == expectedRdfModel,
      )
    },
  )
}
