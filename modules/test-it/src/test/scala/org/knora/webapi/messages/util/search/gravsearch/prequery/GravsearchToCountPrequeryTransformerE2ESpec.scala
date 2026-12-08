/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.prequery

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.GoldenTest
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.util.KnoraSystemInstances.Users.SystemUser
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.messages.util.search.gravsearch.transformers.OntologyInferencer
import org.knora.webapi.messages.util.search.gravsearch.types.GravsearchTypeInspectionRunner
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo

@RunWith(classOf[DspZTestJUnitRunner])
class GravsearchToCountPrequeryTransformerE2ESpec extends E2EZSpec with GoldenTest {

  private implicit val sf: StringFormatter = StringFormatter.getInitializedTestInstance

  /** See [[GravsearchInferencePipelineTestSupport]] for why the golden snapshot needs the full pipeline. */
  private def transformQueryWithInference(
    query: String,
    limitResultsToProject: Option[ProjectIri] = None,
    user: User = SystemUser,
  ): ZIO[
    AppConfig & QueryTraverser & GravsearchTypeInspectionRunner & OntologyInferencer & InferenceOptimizationService &
      OntologyRepo & KnoraProjectService,
    Throwable,
    SelectQuery,
  ] =
    GravsearchInferencePipelineTestSupport.transformQueryWithInference(
      query,
      (constructClause, typeInspectionResult, querySchema, appConfig, luceneScope) =>
        new GravsearchToCountPrequeryTransformer(
          constructClause,
          typeInspectionResult,
          querySchema,
          appConfig.v2.fulltextSearch.searchValueMinLength,
          luceneScope,
          user,
        ),
      dropOrderBy = true,
      limitResultsToProject = limitResultsToProject,
    )

  val queryClasslessMatchFulltext: String =
    """PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
      |CONSTRUCT {
      |    ?mainRes knora-api:isMainResource true .
      |} WHERE {
      |    ?mainRes a knora-api:Resource .
      |    FILTER knora-api:matchFulltext(?mainRes, "Zeitglöcklein")
      |}""".stripMargin

  val queryMatchLabel: String =
    """PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
      |PREFIX incunabula: <http://0.0.0.0:3333/ontology/0803/incunabula/simple/v2#>
      |CONSTRUCT {
      |    ?book knora-api:isMainResource true .
      |} WHERE {
      |    ?book rdf:type incunabula:book .
      |    FILTER knora-api:matchLabel(?book, "Zeitglöck*")
      |}""".stripMargin

  val inputQueryWithDecimalOptionalSortCriterionAndFilter: String =
    """
      |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
      |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
      |
      |CONSTRUCT {
      |     ?thing knora-api:isMainResource true .
      |
      |     ?thing anything:hasDecimal ?decimal .
      |} WHERE {
      |
      |     ?thing a anything:Thing .
      |     ?thing a knora-api:Resource .
      |
      |     OPTIONAL {
      |        ?thing anything:hasDecimal ?decimal .
      |        anything:hasDecimal knora-api:objectType xsd:decimal .
      |
      |        ?decimal a xsd:decimal .
      |
      |        FILTER(?decimal > "2"^^xsd:decimal)
      |     }
      |} ORDER BY ASC(?decimal)
        """.stripMargin

  val inputQueryWithDecimalOptionalSortCriterionAndFilterComplex: String =
    """
      |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/v2#>
      |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
      |
      |CONSTRUCT {
      |     ?thing knora-api:isMainResource true .
      |
      |     ?thing anything:hasDecimal ?decimal .
      |} WHERE {
      |
      |     ?thing a anything:Thing .
      |     ?thing a knora-api:Resource .
      |
      |     OPTIONAL {
      |        ?thing anything:hasDecimal ?decimal .
      |
      |        ?decimal knora-api:decimalValueAsDecimal ?decimalVal .
      |
      |        FILTER(?decimalVal > "2"^^xsd:decimal)
      |     }
      |} ORDER BY ASC(?decimal)
        """.stripMargin

  override val e2eSpec = suite("The NonTriplestoreSpecificGravsearchToCountPrequeryGenerator object")(
    test("generate the fulltext-index-anchored matchFulltext expansion for a classless count query") {
      transformQueryWithInference(queryClasslessMatchFulltext)
        .map(actual => assertGolden(actual.toSparql, "classlessMatchFulltext"))
    },
    test("scope only the Lucene statement of a classless matchFulltext count query to the project's data graph") {
      transformQueryWithInference(
        queryClasslessMatchFulltext,
        limitResultsToProject = Some(ProjectIri.unsafeFrom("http://rdfh.ch/projects/0001")),
      ).map(actual => assertGolden(actual.toSparql, "classlessMatchFulltextScoped"))
    },
    test("pass the Lucene hit limit for a matchLabel count query") {
      transformQueryWithInference(queryMatchLabel)
        .map(actual => assertGolden(actual.toSparql, "matchLabel"))
    },
    test("scope only the Lucene statement of a matchLabel count query to the project's data graph") {
      transformQueryWithInference(
        queryMatchLabel,
        limitResultsToProject = Some(ProjectIri.unsafeFrom("http://rdfh.ch/projects/0803")),
      ).map(actual =>
        assertGolden(actual.toSparql, "matchLabelScoped") &&
          assertGolden(GravsearchInferencePipelineTestSupport.shapeSummary(actual), "matchLabelScopedShape"),
      )
    },
    test("transform an input query with a decimal as an optional sort criterion and a filter") {
      transformQueryWithInference(inputQueryWithDecimalOptionalSortCriterionAndFilter)
        .map(actual => assertGolden(actual.toSparql, "decimalOptionalSortCriterionAndFilter"))
    },
    test(
      "transform an input query with a decimal as an optional sort criterion and a filter (submitted in complex schema)",
    ) {
      transformQueryWithInference(inputQueryWithDecimalOptionalSortCriterionAndFilterComplex)
        .map(actual => assertGolden(actual.toSparql, "decimalOptionalSortCriterionAndFilterComplex"))
    },
    test("count only the resources the user can read") {
      transformQueryWithInference(
        GravsearchInferencePipelineTestSupport.queryListNodeAnchor,
        user = GravsearchInferencePipelineTestSupport.knownUser,
      ).map(actual => assertGolden(actual.toSparql, "readChecksKnownUser"))
    },
    test("count only the matchFulltext hits of a type UNION that the user can read") {
      transformQueryWithInference(
        GravsearchInferencePipelineTestSupport.queryTypeUnionMatchFulltext,
        user = GravsearchInferencePipelineTestSupport.anonymousUser,
      ).map(actual => assertGolden(actual.toSparql, "readChecksUnionMatchFulltext"))
    },
    test("transform a count query anchored on a list-node value") {
      transformQueryWithInference(GravsearchInferencePipelineTestSupport.queryListNodeAnchor)
        .map(actual =>
          assertGolden(actual.toSparql, "listNodeAnchor") &&
            assertGolden(GravsearchInferencePipelineTestSupport.shapeSummary(actual), "listNodeAnchorShape"),
        )
    },
  )
}
