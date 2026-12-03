/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.e2e.v2

import org.junit.runner.RunWith
import sttp.client4.UriContext
import zio.ZIO
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.anythingUser1
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.TestApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class SearchEndpointPostGravsearchCountE2ESpec extends E2EZSpec {

  override val rdfDataObjects: List[RdfDataObject] = SearchEndpointE2ESpecHelper.rdfDataObjects

  private def verifySearchCountResult(query: String, expectedCount: Int, user: Option[User] = None) = for {
    response    <- TestApiClient.postJsonLdDocument(uri"/v2/searchextended/count", query, user)
    jsonLd      <- response.assert200
    actualCount <- ZIO.fromEither(jsonLd.body.getRequiredInt(OntologyConstants.SchemaOrg.NumberOfItems))
  } yield assertTrue(actualCount == expectedCount)

  override def e2eSpec = suite("SearchEndpoints POST /v2/searchextended/count")(
    suite("Without type inference")(
      test("perform a Gravsearch count query for an anything:Thing with an optional date used as a sort criterion") {
        val query =
          """PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
            |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
            |
            |CONSTRUCT {
            |  ?thing knora-api:isMainResource true .
            |  ?thing anything:hasDate ?date .
            |} WHERE {
            |  ?thing a knora-api:Resource .
            |  ?thing a anything:Thing .
            |
            |  OPTIONAL {
            |    ?thing anything:hasDate ?date .
            |    anything:hasDate knora-api:objectType knora-api:Date .
            |    ?date a knora-api:Date .
            |  }
            |
            |  MINUS {
            |    ?thing anything:hasInteger ?intVal .
            |    anything:hasInteger knora-api:objectType xsd:integer .
            |    ?intVal a xsd:integer .
            |    FILTER(?intVal = 123454321 || ?intVal = 999999999)
            |  }
            |}
            |ORDER BY DESC(?date)
            |""".stripMargin
        verifySearchCountResult(query, 37)
      },
      test(
        "perform a Gravsearch count query for books that have the title 'Zeitglöcklein des Lebens' returning the title in the answer",
      ) {
        val query =
          """PREFIX incunabula: <http://0.0.0.0:3333/ontology/0803/incunabula/simple/v2#>
            |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
            |
            |CONSTRUCT {
            |    ?book knora-api:isMainResource true .
            |
            |    ?book incunabula:title ?title .
            |
            |} WHERE {
            |
            |    ?book a incunabula:book .
            |    ?book a knora-api:Resource .
            |
            |    ?book incunabula:title ?title .
            |    incunabula:title knora-api:objectType xsd:string .
            |
            |    ?title a xsd:string .
            |
            |    FILTER(?title = "Zeitglöcklein des Lebens und Leidens Christi")
            |
            |}
            |""".stripMargin
        verifySearchCountResult(query, 2)
      },
      test("perform a Gravsearch count query for books that do not have the title 'Zeitglöcklein des Lebens'") {
        val query =
          """PREFIX incunabula: <http://0.0.0.0:3333/ontology/0803/incunabula/simple/v2#>
            |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
            |
            |CONSTRUCT {
            |    ?book knora-api:isMainResource true .
            |
            |    ?book incunabula:title ?title .
            |
            |} WHERE {
            |
            |    ?book a incunabula:book .
            |    ?book a knora-api:Resource .
            |
            |    ?book incunabula:title ?title .
            |    incunabula:title knora-api:objectType xsd:string .
            |
            |    ?title a xsd:string .
            |
            |    FILTER(?title != "Zeitglöcklein des Lebens und Leidens Christi")
            |
            |}
            |""".stripMargin
        // 19 - 2 = 18 :-)
        // there is a total of 19 incunabula books of which two have the title "Zeitglöcklein des Lebens und Leidens Christi" (see test above)
        // however, there are 18 books that have a title that is not "Zeitglöcklein des Lebens und Leidens Christi"
        // this is because there is a book that has two titles, one "Zeitglöcklein des Lebens und Leidens Christi" and the other in Latin "Horologium devotionis circa vitam Christi"
        verifySearchCountResult(query, 18)
      },
      test("do a Gravsearch count query for a letter that links to a specific person via two possible properties") {
        val query =
          """
            |PREFIX beol: <http://0.0.0.0:3333/ontology/0801/beol/simple/v2#>
            |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
            |
            |CONSTRUCT {
            |    ?letter knora-api:isMainResource true .
            |
            |    ?letter beol:creationDate ?date .
            |
            |    ?letter ?linkingProp1  <http://rdfh.ch/0801/VvYVIy-FSbOJBsh2d9ZFJw> .
            |
            |
            |} WHERE {
            |    ?letter a knora-api:Resource .
            |    ?letter a beol:letter .
            |
            |    ?letter beol:creationDate ?date .
            |
            |    beol:creationDate knora-api:objectType knora-api:Date .
            |    ?date a knora-api:Date .
            |
            |    # testperson2
            |    ?letter ?linkingProp1 <http://rdfh.ch/0801/VvYVIy-FSbOJBsh2d9ZFJw> .
            |
            |    <http://rdfh.ch/0801/VvYVIy-FSbOJBsh2d9ZFJw> a knora-api:Resource .
            |
            |    ?linkingProp1 knora-api:objectType knora-api:Resource .
            |    FILTER(?linkingProp1 = beol:hasAuthor || ?linkingProp1 = beol:hasRecipient)
            |
            |    beol:hasAuthor knora-api:objectType knora-api:Resource .
            |    beol:hasRecipient knora-api:objectType knora-api:Resource .
            |
            |}
            |ORDER BY ?date
            |""".stripMargin
        verifySearchCountResult(query, 1)
      },
      test("do a Gravsearch count query for a letter that links to a person with a specified name") {
        val query =
          """
            |PREFIX beol: <http://0.0.0.0:3333/ontology/0801/beol/simple/v2#>
            |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
            |PREFIX xsd: <http://www.w3.org/2001/XMLSchema#>
            |
            |CONSTRUCT {
            |    ?letter knora-api:isMainResource true .
            |
            |    ?letter beol:creationDate ?date .
            |
            |    ?letter ?linkingProp1  ?person1 .
            |
            |    ?person1 beol:hasFamilyName ?name .
            |
            |} WHERE {
            |    ?letter a knora-api:Resource .
            |    ?letter a beol:letter .
            |
            |    ?letter beol:creationDate ?date .
            |
            |    beol:creationDate knora-api:objectType knora-api:Date .
            |    ?date a knora-api:Date .
            |
            |    ?letter ?linkingProp1 ?person1 .
            |
            |    ?person1 a knora-api:Resource .
            |
            |    ?linkingProp1 knora-api:objectType knora-api:Resource .
            |    FILTER(?linkingProp1 = beol:hasAuthor || ?linkingProp1 = beol:hasRecipient)
            |
            |    beol:hasAuthor knora-api:objectType knora-api:Resource .
            |    beol:hasRecipient knora-api:objectType knora-api:Resource .
            |
            |    ?person1 beol:hasFamilyName ?name .
            |
            |    beol:hasFamilyName knora-api:objectType xsd:string .
            |    ?name a xsd:string .
            |
            |    FILTER(?name = "Meier")
            |
            |
            |}
            |ORDER BY ?date
            |""".stripMargin
        verifySearchCountResult(query, 1)
      },
    ),
    suite("With type inference")(
      test(
        "perform a Gravsearch count query for books that have the title 'Zeitglöcklein des Lebens' returning the title in the answer (with type inference)",
      ) {
        val query =
          """PREFIX incunabula: <http://0.0.0.0:3333/ontology/0803/incunabula/simple/v2#>
            |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
            |
            |CONSTRUCT {
            |    ?book knora-api:isMainResource true .
            |
            |    ?book incunabula:title ?title .
            |
            |} WHERE {
            |
            |    ?book a incunabula:book .
            |
            |    ?book incunabula:title ?title .
            |
            |    FILTER(?title = "Zeitglöcklein des Lebens und Leidens Christi")
            |
            |}
            |""".stripMargin
        verifySearchCountResult(query, 2)
      },
      test(
        "perform a Gravsearch count query for books that do not have the title 'Zeitglöcklein des Lebens' (with type inference)",
      ) {
        val query =
          """PREFIX incunabula: <http://0.0.0.0:3333/ontology/0803/incunabula/simple/v2#>
            |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
            |
            |    CONSTRUCT {
            |        ?book knora-api:isMainResource true .
            |
            |        ?book incunabula:title ?title .
            |
            |    } WHERE {
            |
            |        ?book a incunabula:book .
            |
            |        ?book incunabula:title ?title .
            |
            |        FILTER(?title != "Zeitglöcklein des Lebens und Leidens Christi")
            |
            |    }
                """.stripMargin
        // 19 - 2 = 18 :-)
        // there is a total of 19 incunabula books of which two have the title "Zeitglöcklein des Lebens und Leidens Christi" (see test above)
        // however, there are 18 books that have a title that is not "Zeitglöcklein des Lebens und Leidens Christi"
        // this is because there is a book that has two titles, one "Zeitglöcklein des Lebens und Leidens Christi" and the other in Latin "Horologium devotionis circa vitam Christi"
        verifySearchCountResult(query, 18)
      },
      test("do a Gravsearch count query that searches for a list node (with type inference)") {
        val query =
          """
            |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
            |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
            |
            |CONSTRUCT {
            |
            |?mainRes knora-api:isMainResource true .
            |
            |?mainRes anything:hasListItem ?propVal0 .
            |
            |} WHERE {
            |
            |?mainRes anything:hasListItem ?propVal0 .
            |
            |FILTER(?propVal0 = "Tree list node 02"^^knora-api:ListNode)
            |
            |}
            |
            |OFFSET 0
            |""".stripMargin
        verifySearchCountResult(query, 1)
      },
    ),
    suite("Queries that submit the complex schema")(
      test(
        "perform a Gravsearch count query for an anything:Thing with an optional date used as a sort criterion (submitting the complex schema)",
      ) {
        val query =
          """PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
            |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/v2#>
            |
            |CONSTRUCT {
            |  ?thing knora-api:isMainResource true .
            |  ?thing anything:hasDate ?date .
            |} WHERE {
            |
            |  ?thing a knora-api:Resource .
            |  ?thing a anything:Thing .
            |
            |  OPTIONAL {
            |    ?thing anything:hasDate ?date .
            |  }
            |
            |  MINUS {
            |    ?thing anything:hasInteger ?intVal .
            |    ?intVal knora-api:intValueAsInt 123454321 .
            |  }
            |
            |  MINUS {
            |    ?thing anything:hasInteger ?intVal .
            |    ?intVal knora-api:intValueAsInt 999999999 .
            |  }
            |}
            |ORDER BY DESC(?date)
            |""".stripMargin
        verifySearchCountResult(query, 37)
      },
      test(
        "perform a Gravsearch count query for books that have the title 'Zeitglöcklein des Lebens' returning the title in the answer (submitting the complex schema)",
      ) {
        val query =
          """PREFIX incunabula: <http://0.0.0.0:3333/ontology/0803/incunabula/v2#>
            |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
            |
            |CONSTRUCT {
            |    ?book knora-api:isMainResource true .
            |
            |    ?book incunabula:title ?title .
            |
            |} WHERE {
            |
            |    ?book a incunabula:book .
            |
            |    ?book incunabula:title ?title .
            |
            |    ?title knora-api:valueAsString "Zeitglöcklein des Lebens und Leidens Christi" .
            |
            |}
            |""".stripMargin
        verifySearchCountResult(query, 2)
      },
      test(
        "perform a Gravsearch count query for books that do not have the title 'Zeitglöcklein des Lebens' (submitting the complex schema)",
      ) {
        val query =
          """PREFIX incunabula: <http://0.0.0.0:3333/ontology/0803/incunabula/v2#>
            |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
            |
            |CONSTRUCT {
            |    ?book knora-api:isMainResource true .
            |
            |    ?book incunabula:title ?title .
            |
            |} WHERE {
            |
            |    ?book a incunabula:book .
            |
            |    ?book incunabula:title ?title .
            |
            |    ?title knora-api:valueAsString ?titleStr .
            |
            |    FILTER(?titleStr != "Zeitglöcklein des Lebens und Leidens Christi")
            |
            |}
            |""".stripMargin
        // 19 - 2 = 18 :-)
        // there is a total of 19 incunabula books of which two have the title "Zeitglöcklein des Lebens und Leidens Christi" (see test above)
        // however, there are 18 books that have a title that is not "Zeitglöcklein des Lebens und Leidens Christi"
        // this is because there is a book that has two titles, one "Zeitglöcklein des Lebens und Leidens Christi" and the other in Latin "Horologium devotionis circa vitam Christi"
        verifySearchCountResult(query, 18)
      },
      test(
        "search for a list value that does not refer to a particular list node, performing a count query (submitting the complex schema)",
      ) {
        val query =
          """
            |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
            |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/v2#>
            |
            |CONSTRUCT {
            |    ?thing knora-api:isMainResource true .
            |
            |    ?thing anything:hasListItem ?listItem .
            |
            |} WHERE {
            |    ?thing anything:hasListItem ?listItem .
            |
            |    FILTER NOT EXISTS {
            |
            |     ?listItem knora-api:listValueAsListNode <http://rdfh.ch/lists/0001/treeList02> .
            |
            |    }
            |
            |}
            |""".stripMargin
        verifySearchCountResult(query, 2)
      },
      test("not return duplicate results when there are UNION branches with different variables") {
        val query =
          s"""PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
             |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/v2#>
             |
             |CONSTRUCT {
             |    ?thing knora-api:isMainResource true .
             |    ?thing anything:hasInteger ?int .
             |    ?thing anything:hasRichtext ?richtext .
             |    ?thing anything:hasText ?text .
             |} WHERE {
             |    ?thing a knora-api:Resource .
             |    ?thing a anything:Thing .
             |    ?thing anything:hasInteger ?int .
             |    ?int knora-api:intValueAsInt 1 .
             |
             |    {
             |        ?thing anything:hasRichtext ?richtext .
             |        FILTER knora-api:matchText(?richtext, "test")
             |    }
             |    UNION
             |    {
             |        ?thing anything:hasText ?text .
             |        FILTER knora-api:matchText(?text, "test")
             |    }
             |}
             |ORDER BY (?int)""".stripMargin
        verifySearchCountResult(query, 1)
      },
      test("count anything:Thing that doesn't have a boolean property (MINUS)") {
        val query =
          """
            |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
            |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
            |
            |CONSTRUCT {
            |  ?thing knora-api:isMainResource true .
            |} WHERE {
            |  ?thing a anything:Thing .
            |  ?thing a knora-api:Resource .
            |  MINUS {
            |    ?thing anything:hasBoolean ?bool .
            |  }
            |}
            |""".stripMargin
        // The prequery emits the class statement before the MINUS block, so the MINUS excludes the two Things that
        // have anything:hasBoolean, matching the FILTER NOT EXISTS test below. One Thing is creator-only.
        verifySearchCountResult(query, 49, Some(anythingUser1))
      },
      test("count anything:Thing that doesn't have a boolean property (FILTER NOT EXISTS)") {
        val query =
          """
            |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
            |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
            |
            |CONSTRUCT {
            |  ?thing knora-api:isMainResource true .
            |} WHERE {
            |  ?thing a anything:Thing .
            |  ?thing a knora-api:Resource .
            |  FILTER NOT EXISTS {
            |    ?thing anything:hasBoolean ?bool .
            |  }
            |}
            |
            """.stripMargin
        verifySearchCountResult(query, 49, Some(anythingUser1))
      },
    ),
    suite("Escaping the term of matchText and matchLabel")(
      // The term is escaped before it is embedded in the generated SPARQL literal. A raw unbalanced
      // quote or backslash is still invalid Lucene syntax, so Jena rejects it with the same status as
      // /v2/search does for that term; it must never break the SPARQL itself (a 500).
      test("matchText with an unbalanced quote and a backslash gets the same status as /v2/search, never 500") {
        val rawTerm = "foo\"bar\\baz" // as understood after SPARQL unescaping: foo"bar\baz
        val query   = matchTextCountQuery("""foo\"bar\\baz""")
        for {
          oldResponse <- TestApiClient.getJsonLdDocument(uri"/v2/search/count/$rawTerm")
          newResponse <- TestApiClient.postJsonLdDocument(uri"/v2/searchextended/count", query)
        } yield assertTrue(oldResponse.code.code == newResponse.code.code, newResponse.code.code != 500)
      },
      test("matchLabel with an unbalanced quote and a backslash gets the same status as /v2/search, never 500") {
        val rawTerm = "foo\"bar\\baz"
        val query   =
          """PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
            |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
            |CONSTRUCT {
            |    ?thing knora-api:isMainResource true .
            |} WHERE {
            |    ?thing a anything:Thing .
            |    FILTER knora-api:matchLabel(?thing, "foo\"bar\\baz")
            |}""".stripMargin
        for {
          oldResponse <- TestApiClient.getJsonLdDocument(uri"/v2/search/count/$rawTerm")
          newResponse <- TestApiClient.postJsonLdDocument(uri"/v2/searchextended/count", query)
        } yield assertTrue(oldResponse.code.code == newResponse.code.code, newResponse.code.code != 500)
      },
      test("matchText with a balanced Lucene phrase returns 200") {
        TestApiClient
          .postJsonLdDocument(uri"/v2/searchextended/count", matchTextCountQuery("""\"foo bar\""""))
          .map(response => assertTrue(response.code.code == 200))
      },
      test("matchText with an embedded LF returns 200") {
        TestApiClient
          .postJsonLdDocument(uri"/v2/searchextended/count", matchTextCountQuery("""foo\nbar"""))
          .map(response => assertTrue(response.code.code == 200))
      },
    ),
    suite("Escaping user literals and regex patterns")(
      // The parser SPARQL-unescapes literal values and regex patterns, and rendering the prequery escapes them
      // again; without that, a quote or backslash broke the generated SPARQL (a 500) or changed its structure.
      test("a FILTER string literal with a quote and a backslash matches nothing instead of failing") {
        verifySearchCountResult(textFilterCountQuery("""FILTER(?text = "foo\"bar\\baz")"""), 0)
      },
      test("a FILTER string literal cannot inject SPARQL") {
        // Unescaped, this rendered as `(?text = "x") || true || (""^^xsd:string)` and matched every Thing with a text.
        verifySearchCountResult(textFilterCountQuery("""FILTER(?text = "x\") || true || (\"")"""), 0)
      },
      test("a list node label with a quote and a backslash matches nothing instead of failing") {
        val query =
          """PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
            |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
            |CONSTRUCT {
            |    ?mainRes knora-api:isMainResource true .
            |} WHERE {
            |    ?mainRes anything:hasListItem ?propVal0 .
            |    FILTER(?propVal0 = "Tree \"list\\ node 02"^^knora-api:ListNode)
            |}""".stripMargin
        verifySearchCountResult(query, 0)
      },
      test("a regex escape reaches the triplestore intact") {
        def count(filter: String) = for {
          response <- TestApiClient.postJsonLdDocument(
                        uri"/v2/searchextended/count",
                        textFilterCountQuery(filter),
                        Some(anythingUser1),
                      )
          jsonLd <- response.assert200
          count  <- ZIO.fromEither(jsonLd.body.getRequiredInt(OntologyConstants.SchemaOrg.NumberOfItems))
        } yield count
        for {
          escaped <- count("""FILTER regex(?text, "\\s")""")
          classed <- count("""FILTER regex(?text, "[ \t\n\r]")""")
        } yield assertTrue(classed > 0, escaped == classed)
      },
    ),
  )

  /** A count query over `anything:Thing`s whose `anything:hasText` value `?text` passes `filter`. */
  private def textFilterCountQuery(filter: String): String =
    s"""PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
       |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
       |CONSTRUCT {
       |    ?thing knora-api:isMainResource true .
       |} WHERE {
       |    ?thing a anything:Thing .
       |    ?thing anything:hasText ?text .
       |    $filter
       |}""".stripMargin

  /** A count query matching `anything:hasText` against `sparqlLiteralTerm`, written as escaped in a SPARQL literal. */
  private def matchTextCountQuery(sparqlLiteralTerm: String): String =
    s"""PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
       |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
       |CONSTRUCT {
       |    ?thing knora-api:isMainResource true .
       |} WHERE {
       |    ?thing a anything:Thing .
       |    ?thing anything:hasText ?text .
       |    FILTER knora-api:matchText(?text, "$sparqlLiteralTerm")
       |}""".stripMargin
}
