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
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.util.KnoraSystemInstances.Users.SystemUser
import org.knora.webapi.sharedtestdata.SharedTestDataADM.anythingProjectIri
import org.knora.webapi.sharedtestdata.SharedTestDataADM.anythingRdfData
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select

/**
 * Scoping a Lucene lookup must never change a result, only its cost: for every case of the inference rule, the
 * prequery with the inferred scope and the same prequery without a scope return the same main resources and count
 * against the test triplestore.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class LuceneScopeEquivalenceSpec extends E2EZSpec {

  override val rdfDataObjects: List[RdfDataObject] = List(
    anythingRdfData,
    RdfDataObject(
      path = "test_data/project_data/incunabula-data.ttl",
      name = "http://www.knora.org/data/0803/incunabula",
    ),
  )

  private def pagePrequery(query: String, limitToProject: Option[ProjectIri], scoped: Boolean) =
    GravsearchInferencePipelineTestSupport
      .transformQueryWithInference(
        query,
        (constructClause, typeInspectionResult, querySchema, appConfig, luceneScope) =>
          new GravsearchToPrequeryTransformer(
            constructClause,
            typeInspectionResult,
            querySchema,
            appConfig,
            luceneScope.filter(_ => scoped),
            SystemUser,
          ),
        limitResultsToProject = limitToProject,
      )
      .map(_.toSparql)

  private def countPrequery(query: String, limitToProject: Option[ProjectIri], scoped: Boolean) =
    GravsearchInferencePipelineTestSupport
      .transformQueryWithInference(
        query,
        (constructClause, typeInspectionResult, querySchema, appConfig, luceneScope) =>
          new GravsearchToCountPrequeryTransformer(
            constructClause,
            typeInspectionResult,
            querySchema,
            appConfig.v2.fulltextSearch.searchValueMinLength,
            luceneScope.filter(_ => scoped),
            SystemUser,
          ),
        dropOrderBy = true,
        limitResultsToProject = limitToProject,
      )
      .map(_.toSparql)

  private def run(sparql: String) = ZIO.serviceWithZIO[TriplestoreService](_.query(Select.gravsearch(sparql)))

  private final case class Answer(sparql: String, resources: Seq[String], count: String)

  private def answer(query: String, limitToProject: Option[ProjectIri], scoped: Boolean) =
    for {
      page      <- pagePrequery(query, limitToProject, scoped)
      count     <- countPrequery(query, limitToProject, scoped)
      resources <- run(page).map(_.getCol("mainRes"))
      counted   <- run(count).map(_.getFirstOrThrow("count"))
    } yield Answer(page, resources, counted)

  /**
   * @param expectScope whether the rule scopes the query, so the comparison is not between two unscoped prequeries.
   * @param projects    the project shortcodes whose resources the query must find.
   */
  private def sameAnswer(
    query: String,
    limitToProject: Option[ProjectIri] = None,
    expectScope: Boolean,
    projects: Set[String],
  ) =
    for {
      scoped   <- answer(query, limitToProject, scoped = true)
      unscoped <- answer(query, limitToProject, scoped = false)
      found     = unscoped.resources.map(_.stripPrefix("http://rdfh.ch/").take(4)).toSet
    } yield assertTrue(
      scoped.sparql.contains("GRAPH <") == expectScope,
      !unscoped.sparql.contains("GRAPH <"),
      found == projects,
      scoped.resources == unscoped.resources,
      scoped.count == unscoped.count,
    )

  private val bothProjects = Set("0001", "0803")

  override val e2eSpec = suite("A Gravsearch prequery with the inferred Lucene scope")(
    test("finds what the unscoped prequery finds for a top-level project class") {
      sameAnswer(InferredLuceneScopeQueries.singleClassMatchFulltext, expectScope = true, projects = Set("0803"))
    },
    test("finds what the unscoped prequery finds for a two-project type UNION with matchFulltext") {
      sameAnswer(InferredLuceneScopeQueries.twoProjectUnionMatchFulltext, expectScope = true, projects = bothProjects)
    },
    test("finds what the unscoped prequery finds for a two-project type UNION with matchLabel") {
      sameAnswer(InferredLuceneScopeQueries.twoProjectUnionMatchLabel, expectScope = true, projects = bothProjects)
    },
    test("finds what the unscoped prequery finds for a two-project type UNION with matchText") {
      sameAnswer(InferredLuceneScopeQueries.twoProjectUnionMatchText, expectScope = true, projects = bothProjects)
    },
    test("finds what the unscoped prequery finds for a type UNION intersected with limitToProject") {
      sameAnswer(
        InferredLuceneScopeQueries.twoProjectUnionMatchFulltext,
        limitToProject = Some(anythingProjectIri),
        expectScope = true,
        projects = Set("0001"),
      )
    },
    test("finds nothing, like the unscoped prequery, for two top-level classes of different projects") {
      sameAnswer(InferredLuceneScopeQueries.twoProjectClassesMatchFulltext, expectScope = false, projects = Set.empty)
    },
    test("stays unscoped for a class only inside OPTIONAL") {
      // Inference expands knora-api:Resource only to the classes of the ontologies the query names, here incunabula's.
      sameAnswer(InferredLuceneScopeQueries.optionalClassMatchFulltext, expectScope = false, projects = Set("0803"))
    },
    test("stays unscoped for a built-in class") {
      sameAnswer(InferredLuceneScopeQueries.builtInClassMatchFulltext, expectScope = false, projects = bothProjects)
    },
  )
}
