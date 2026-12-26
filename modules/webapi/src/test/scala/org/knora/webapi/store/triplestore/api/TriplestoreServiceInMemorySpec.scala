/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.api

import org.apache.jena.query.Dataset
import org.apache.jena.query.ReadWrite
import org.junit.runner.RunWith
import sttp.model.StatusCode
import zio.Ref
import zio.ZIO
import zio.test.*
import zio.test.Assertion.hasSameElements

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.UUID

import org.knora.sparqlbuilder.Iri
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.store.triplestoremessages.IriLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.IriSubjectV2
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.store.triplestoremessages.SubjectV2
import org.knora.webapi.messages.util.rdf.*
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.resourceinfo.domain.IriTestConstants.Biblio
import org.knora.webapi.store.triplestore.TestDatasetBuilder.datasetLayerFromTurtle
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Construct
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.RawSparqlRequest
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.RawSparqlResponse
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.defaults.DefaultRdfData

@RunWith(classOf[DspZTestJUnitRunner])
class TriplestoreServiceInMemorySpec extends ZIOSpecDefault {

  private val testDataSet =
    s"""
       |@prefix rdf:        <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
       |@prefix rdfs:       <http://www.w3.org/2000/01/rdf-schema#> .
       |@prefix owl:        <http://www.w3.org/2002/07/owl#> .
       |@prefix biblio:     <${Biblio.Ontology.value}> .
       |
       |<${Biblio.Class.Publication.value}>     rdf:type          owl:Class .
       |
       |<${Biblio.Class.Article.value}>         rdf:type          owl:Class ;
       |                                        rdfs:subClassOf   <${Biblio.Class.Publication.value}> .
       |
       |<${Biblio.Class.JournalArticle.value}>  rdf:type          owl:Class ;
       |                                        rdfs:subClassOf   <${Biblio.Class.Article.value}> .
       |
       |<http://anArticle>                      a                 <${Biblio.Class.Article.value}> .
       |<http://aJournalArticle>                a                 <${Biblio.Class.JournalArticle.value}> .
       |
       |""".stripMargin

  val spec: Spec[Any, Throwable] =
    suite("TriplestoreServiceFake")(
      suite("DROP")(
        test("dropDataGraphByGraph") {
          for {
            _    <- ZIO.serviceWithZIO[TriplestoreService](_.dropDataGraphByGraph())
            query = s"""
                       |PREFIX rdf:         <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                       |
                       |ASK WHERE {
                       |  <http://anArticle> a <${Biblio.Class.Article.value}> .
                       |}
                       |""".stripMargin
            result <- ZIO.serviceWithZIO[TriplestoreService](_.query(Ask(query)))
          } yield assertTrue(!result)
        },
      ),
      suite("CONSTRUCT")(
        test("sparqlHttpConstruct should return some values") {
          val query =
            s"""
               |CONSTRUCT {
               |  ?s ?p ?o
               |}
               |WHERE {
               |  ?s ?p ?o ;
               |     a  <${Biblio.Class.Article.value}> .
               |}
               |""".stripMargin
          for {
            response <- ZIO.serviceWithZIO[TriplestoreService](_.query(Construct(query)))
          } yield assertTrue(
            response.statements ==
              Map(
                "http://anArticle" -> Seq(
                  (
                    "http://www.w3.org/1999/02/22-rdf-syntax-ns#type",
                    "http://www.knora.org/ontology/0801/biblio#Article",
                  ),
                ),
              ),
          )
        },
        test("sparqlHttpExtendedConstruct should return some values") {
          val query =
            s"""
               |CONSTRUCT {
               |  ?s ?p ?o
               |}
               |WHERE {
               |  ?s ?p ?o ;
               |     a  <${Biblio.Class.Article.value}> .
               |}
               |""".stripMargin
          for {
            sf       <- ZIO.service[StringFormatter]
            response <-
              ZIO.serviceWithZIO[TriplestoreService](_.query(Construct(query))).flatMap(_.asExtended(using sf))
          } yield {
            val subject: SubjectV2 = IriSubjectV2(value = "http://anArticle")
            assertTrue(
              response.statements == Map(
                subject -> Map(
                  "http://www.w3.org/1999/02/22-rdf-syntax-ns#type".toSmartIri(using sf) -> Seq(
                    IriLiteralV2(value = "http://www.knora.org/ontology/0801/biblio#Article"),
                  ),
                ),
              ),
            )
          }
        },
      ),
      suite("UPDATE")(test("update") {
        val updateQuery = s"""
                             |PREFIX rdf:         <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                             |
                             |INSERT DATA {
                             |  GRAPH <http://rdfh.ch/1234> {
                             |    <http://aNewArticle> a <${Biblio.Class.Article.value}>
                             |  }
                             |}
                             |""".stripMargin
        val askQuery = s"""
                          |PREFIX rdf:         <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                          |
                          |ASK WHERE {
                          |  <http://aNewArticle> a <${Biblio.Class.Article.value}> .
                          |}
                          |""".stripMargin
        for {
          _      <- ZIO.serviceWithZIO[TriplestoreService](_.query(Update(updateQuery)))
          result <- ZIO.serviceWithZIO[TriplestoreService](_.query(Ask(askQuery)))
        } yield assertTrue(result)
      }),
      suite("ASK")(
        test("should return true if anArticle exists") {
          val query = s"""
                         |PREFIX rdf:         <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                         |
                         |ASK WHERE {
                         |  <http://anArticle> a <${Biblio.Class.Article.value}> .
                         |}
                         |""".stripMargin
          ZIO
            .serviceWithZIO[TriplestoreService](_.query(Ask(query)))
            .map(result => assertTrue(result))
        },
        test("should return false if thing does not exist") {
          val query = """
                        |PREFIX rdf:         <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                        |PREFIX anything:    <http://www.knora.org/ontology/0001/anything#>
                        |
                        |ASK WHERE {
                        | <http://rdfh.ch/0001/nonexisting> a anything:Thing .
                        |}
                        |""".stripMargin
          for {
            result <- ZIO.serviceWithZIO[TriplestoreService](_.query(Ask(query))).negate
          } yield assertTrue(result)
        },
      ),
      suite("isIriInObjectPosition")(
        test("should return true for an IRI that occurs in object position") {
          for {
            result <- ZIO.serviceWithZIO[TriplestoreService](
                        _.isIriInObjectPosition(Iri.unsafeFrom(Biblio.Class.Article.value)),
                      )
          } yield assertTrue(result)
        },
        test("should return false for an IRI that does not occur in object position") {
          for {
            result <- ZIO.serviceWithZIO[TriplestoreService](
                        _.isIriInObjectPosition(Iri.unsafeFrom("http://rdfh.ch/0001/nonexisting")),
                      )
          } yield assertTrue(!result)
        },
      ),
      suite("SELECT")(
        suite("subclass relation querying")(
          test("should find direct subclass (rdfs:subClassOf)") {
            val query = s"""
                           |PREFIX rdf:    <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                           |PREFIX rdfs:   <http://www.w3.org/2000/01/rdf-schema#>
                           |PREFIX owl:    <http://www.w3.org/2002/07/owl#>
                           |
                           |SELECT ?entity
                           |WHERE {
                           |  ?entity    rdf:type          ?type .
                           |  ?type      rdfs:subClassOf  <${Biblio.Class.Publication.value}> .
                           |}
                           |""".stripMargin
            for {
              result <- ZIO.serviceWithZIO[TriplestoreService](_.query(Select(query)))
            } yield assert(result.getCol("entity"))(
              hasSameElements(List("http://anArticle")),
            )
          },
          test("should find all subclasses (rdfs:subClassOf*)") {
            val query = s"""
                           |PREFIX rdf:    <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                           |PREFIX rdfs:   <http://www.w3.org/2000/01/rdf-schema#>
                           |PREFIX owl:    <http://www.w3.org/2002/07/owl#>
                           |
                           |SELECT ?entity
                           |WHERE {
                           |  ?entity    rdf:type          ?type .
                           |  ?type      rdfs:subClassOf*  <${Biblio.Class.Publication.value}> .
                           |}
                           |""".stripMargin
            for {
              result <- ZIO.serviceWithZIO[TriplestoreService](_.query(Select(query)))
            } yield assert(result.getCol("entity"))(
              hasSameElements(List("http://anArticle", "http://aJournalArticle")),
            )
          },
        ),
        test("not find non-existing thing") {
          val query = """
                        |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                        |
                        |SELECT ?p ?o
                        |WHERE {
                        |  <http://rdfh.ch/0001/nonexisting> ?p ?o.
                        |}
                        |""".stripMargin
          for {
            result <- ZIO.serviceWithZIO[TriplestoreService](_.query(Select(query)))
          } yield assertTrue(result.isEmpty)
        },
        test("find an existing thing") {
          val query = """
                        |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                        |
                        |SELECT ?p ?o
                        |WHERE {
                        |  <http://aJournalArticle> ?p ?o.
                        |}
                        |""".stripMargin
          for {
            result <- ZIO.serviceWithZIO[TriplestoreService](_.query(Select(query)))
          } yield assertTrue(
            result == SparqlSelectResult(
              SparqlSelectResultHeader(List("p", "o")),
              SparqlSelectResultBody(
                List(
                  VariableResultsRow(
                    Map(
                      "p" -> "http://www.w3.org/1999/02/22-rdf-syntax-ns#type",
                      "o" -> s"${Biblio.Class.JournalArticle.value}",
                    ),
                  ),
                ),
              ),
            ),
          )
        },
      ),
      suite("insertDataIntoTriplestore")(
        test("given an empty list insertDataIntoTriplestore will insert the defaults") {
          for {
            _       <- ZIO.serviceWithZIO[TriplestoreService](_.insertDataIntoTriplestore(List.empty, prependDefaults = true))
            ds      <- ZIO.serviceWithZIO[Ref[Dataset]](_.get)
            contains = DefaultRdfData.data.map(_.name).map(namedModelExists(ds, _)).forall(_ == true)
          } yield assertTrue(contains)
        },
        test("given an empty list insertDataIntoTriplestore will insert the defauls") {
          for {
            _ <- ZIO.serviceWithZIO[TriplestoreService](
                   _.insertDataIntoTriplestore(
                     List(
                       RdfDataObject(
                         path = "knora-ontologies/knora-base.ttl",
                         name = "http://www.knora.org/ontology/knora-admin",
                       ),
                     ),
                     prependDefaults = false,
                   ),
                 )
            ds                <- ZIO.serviceWithZIO[Ref[Dataset]](_.get)
            containsAdmin      = namedModelExists(ds, "http://www.knora.org/ontology/knora-admin")
            doesNotContainBase = !namedModelExists(ds, "http://www.knora.org/ontology/knora-base")
          } yield assertTrue(containsAdmin && doesNotContainBase)
        },
      ),
      suite("rawQuery")(
        test("SELECT without an Accept header returns SPARQL-Results JSON") {
          for {
            response <- rawQuery(s"SELECT ?s WHERE { ?s a <${Biblio.Class.Article.value}> }")
            body      = asString(response)
          } yield assertTrue(
            response.status == StatusCode.Ok,
            response.contentType.contains("application/sparql-results+json"),
            body.contains("\"s\""),
            body.contains("http://anArticle"),
          )
        },
        test("SELECT with Accept text/csv returns CSV") {
          for {
            response <- rawQuery(s"SELECT ?s WHERE { ?s a <${Biblio.Class.Article.value}> }", Some("text/csv"))
            body      = asString(response)
          } yield assertTrue(
            response.status == StatusCode.Ok,
            response.contentType.contains("text/csv"),
            body.linesIterator.next() == "s",
            body.contains("http://anArticle"),
          )
        },
        test("SELECT with Accept application/sparql-results+xml returns SPARQL-Results XML") {
          for {
            response <- rawQuery("SELECT ?s WHERE { ?s ?p ?o }", Some("application/sparql-results+xml"))
          } yield assertTrue(
            response.status == StatusCode.Ok,
            response.contentType.contains("application/sparql-results+xml"),
            asString(response).contains("<sparql"),
          )
        },
        test("ASK returns a boolean result") {
          for {
            response <- rawQuery(s"ASK { <http://anArticle> a <${Biblio.Class.Article.value}> }")
          } yield assertTrue(
            response.status == StatusCode.Ok,
            response.contentType.contains("application/sparql-results+json"),
            asString(response).contains("true"),
          )
        },
        test("CONSTRUCT returns Turtle by default") {
          for {
            response <- rawQuery("CONSTRUCT { ?s ?p ?o } WHERE { ?s ?p ?o }")
          } yield assertTrue(
            response.status == StatusCode.Ok,
            response.contentType.contains("text/turtle"),
            asString(response).contains("http://anArticle"),
          )
        },
        test("CONSTRUCT with Accept application/rdf+xml returns RDF/XML") {
          for {
            response <- rawQuery("CONSTRUCT { ?s ?p ?o } WHERE { ?s ?p ?o }", Some("application/rdf+xml"))
          } yield assertTrue(
            response.status == StatusCode.Ok,
            response.contentType.contains("application/rdf+xml"),
            asString(response).contains("rdf:RDF"),
          )
        },
        test("DESCRIBE is supported, unlike the typed query overloads") {
          for {
            response <- rawQuery("DESCRIBE <http://anArticle>")
          } yield assertTrue(
            response.status == StatusCode.Ok,
            response.contentType.contains("text/turtle"),
            asString(response).contains("http://anArticle"),
          )
        },
        test("a malformed query is reported as a 400 with the parse message, not as a failure") {
          for {
            response <- rawQuery("SELECT ?s WHERE { this is not sparql }")
          } yield assertTrue(
            response.status == StatusCode.BadRequest,
            asString(response).nonEmpty,
          )
        },
        test("an Accept header that does not apply to the result kind yields a 406") {
          for {
            response <- rawQuery("SELECT ?s WHERE { ?s ?p ?o }", Some("text/turtle"))
          } yield assertTrue(response.status == StatusCode.NotAcceptable)
        },
        test("Accept parameters and wildcards fall back to the default serialization") {
          for {
            withParams <- rawQuery("SELECT ?s WHERE { ?s ?p ?o }", Some("application/sparql-results+json;q=0.9"))
            wildcard   <- rawQuery("SELECT ?s WHERE { ?s ?p ?o }", Some("*/*"))
          } yield assertTrue(
            withParams.contentType.contains("application/sparql-results+json"),
            wildcard.contentType.contains("application/sparql-results+json"),
          )
        },
      ),
      suite("sparqlHttpGraphFile")(test("sparqlHttpGraphFile should create the file") {
        val tempDir = Files.createTempDirectory(UUID.randomUUID().toString)
        tempDir.toFile.deleteOnExit()
        val testFile = zio.nio.file.Path.fromJava(tempDir.toAbsolutePath.resolve("test.ttl"))
        ZIO.scoped {
          for {
            _ <- ZIO.serviceWithZIO[TriplestoreService](
                   _.insertDataIntoTriplestore(
                     List(
                       RdfDataObject(
                         path = "knora-ontologies/knora-base.ttl",
                         name = "http://www.knora.org/ontology/knora-base",
                       ),
                     ),
                     prependDefaults = false,
                   ),
                 )
            _ <- ZIO.serviceWithZIO[TriplestoreService](
                   _.downloadGraph(
                     InternalIri("http://www.knora.org/ontology/knora-base"),
                     testFile,
                     TriG,
                   ),
                 )
          } yield assertTrue { val fileExists = Files.exists(testFile.toFile.toPath); fileExists }
        }
      }),
    ).provide(TriplestoreServiceInMemory.layer, datasetLayerFromTurtle(testDataSet), TestStringFormatter.layer)

  private def rawQuery(sparql: String, accept: Option[String] = None) =
    ZIO.serviceWithZIO[TriplestoreService](_.rawQuery(RawSparqlRequest(sparql, accept, Map.empty)))

  private def asString(response: RawSparqlResponse) = new String(response.body, StandardCharsets.UTF_8)

  private def namedModelExists(ds: Dataset, name: String) = {
    ds.begin(ReadWrite.READ)
    try {
      ds.containsNamedModel(name)
    } finally {
      ds.end()
    }
  }
}
