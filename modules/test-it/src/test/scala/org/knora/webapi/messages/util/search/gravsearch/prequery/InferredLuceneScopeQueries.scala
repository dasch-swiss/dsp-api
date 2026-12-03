/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.prequery

/**
 * Gravsearch queries whose main resource is typed with classes of the anything (0001) and incunabula (0803) projects,
 * shared by the prequery goldens and the equivalence spec. Their terms match resources of both projects in the test
 * data: "sind" a text value of an anything:Thing and descriptions of incunabula:page resources, "dem" the label of an
 * anything:Thing and of an incunabula:book.
 */
object InferredLuceneScopeQueries {

  private def query(where: String): String =
    s"""PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
       |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
       |PREFIX incunabula: <http://0.0.0.0:3333/ontology/0803/incunabula/simple/v2#>
       |CONSTRUCT {
       |    ?mainRes knora-api:isMainResource true .
       |} WHERE {
       |$where
       |}""".stripMargin

  val singleClassMatchFulltext: String =
    query("""    ?mainRes a incunabula:page .
            |    FILTER knora-api:matchFulltext(?mainRes, "sind")""".stripMargin)

  val twoProjectUnionMatchFulltext: String =
    query("""    { ?mainRes a anything:Thing . } UNION { ?mainRes a incunabula:page . }
            |    FILTER knora-api:matchFulltext(?mainRes, "sind")""".stripMargin)

  val twoProjectUnionMatchLabel: String =
    query("""    { ?mainRes a anything:Thing . } UNION { ?mainRes a incunabula:book . }
            |    FILTER knora-api:matchLabel(?mainRes, "dem")""".stripMargin)

  val twoProjectUnionMatchText: String =
    query("""    {
            |        ?mainRes a anything:Thing .
            |        ?mainRes anything:hasText ?text .
            |    } UNION {
            |        ?mainRes a incunabula:page .
            |        ?mainRes incunabula:description ?text .
            |    }
            |    FILTER knora-api:matchText(?text, "sind")""".stripMargin)

  val twoProjectClassesMatchFulltext: String =
    query("""    ?mainRes a anything:Thing .
            |    ?mainRes a incunabula:page .
            |    FILTER knora-api:matchFulltext(?mainRes, "sind")""".stripMargin)

  val optionalClassMatchFulltext: String =
    query("""    ?mainRes a knora-api:Resource .
            |    OPTIONAL { ?mainRes a incunabula:page . }
            |    FILTER knora-api:matchFulltext(?mainRes, "sind")""".stripMargin)

  val builtInClassMatchFulltext: String =
    query("""    ?mainRes a knora-api:Resource .
            |    FILTER knora-api:matchFulltext(?mainRes, "sind")""".stripMargin)
}
