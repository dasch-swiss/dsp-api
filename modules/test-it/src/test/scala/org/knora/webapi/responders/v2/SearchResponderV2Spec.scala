/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import org.junit.runner.RunWith
import zio.*
import zio.test.*
import zio.test.Assertion.failsWithA

import dsp.errors.BadRequestException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.*
import org.knora.webapi.SchemaRendering.apiV2SchemaWithOption
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.util.KnoraSystemInstances.Users.SystemUser
import org.knora.webapi.messages.v2.responder.resourcemessages.*
import org.knora.webapi.messages.v2.responder.valuemessages.ReadValueV2
import org.knora.webapi.messages.v2.responder.valuemessages.StillImageFileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueContentV2
import org.knora.webapi.responders.v2.ResourcesResponseCheckerV2.compareReadResourcesSequenceV2Response
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select

@RunWith(classOf[DspZTestJUnitRunner])
class SearchResponderV2Spec extends E2EZSpec {

  override val rdfDataObjects: List[RdfDataObject] = List(
    RdfDataObject(
      path = "test_data/project_data/incunabula-data.ttl",
      name = "http://www.knora.org/data/0803/incunabula",
    ),
    RdfDataObject(
      path = "test_data/project_data/anything-data.ttl",
      name = "http://www.knora.org/data/0001/anything",
    ),
    RdfDataObject(
      path = "test_data/project_ontologies/books-onto.ttl",
      name = "http://www.knora.org/ontology/0001/books",
    ),
    RdfDataObject(path = "test_data/project_data/books-data.ttl", name = "http://www.knora.org/data/0001/books"),
  )

  private val searchResponderV2SpecFullData = new SearchResponderV2SpecFullData
  private val bookClassIri                  =
    ResourceClassIri.unsafeFrom("http://www.knora.org/ontology/0803/incunabula#book".toSmartIri.toComplexSchema)
  private val resourceBaseClassIri =
    ResourceClassIri.unsafeFrom("http://www.knora.org/ontology/knora-base#Resource".toSmartIri.toComplexSchema)
  private val searchResponder = ZIO.serviceWithZIO[SearchResponderV2]

  override val e2eSpec = suite("The search responder v2")(
    test("perform a fulltext search for 'Narr'") {
      for {
        result <- searchResponder(
                    _.fulltextSearchV2(
                      searchValue = "Narr",
                      offset = 0,
                      limitToProject = None,
                      limitToResourceClass = None,
                      limitToStandoffClass = None,
                      returnFiles = false,
                      apiV2SchemaWithOption(MarkupRendering.Xml),
                      requestingUser = anonymousUser,
                    ),
                  )
      } yield assertTrue(result.resources.size == 25)
    },
    test("perform a fulltext search for 'Dinge'") {
      for {
        result <- searchResponder(
                    _.fulltextSearchV2(
                      searchValue = "Dinge",
                      offset = 0,
                      limitToProject = None,
                      limitToResourceClass = None,
                      limitToStandoffClass = None,
                      returnFiles = false,
                      apiV2SchemaWithOption(MarkupRendering.Xml),
                      requestingUser = anythingUser1,
                    ),
                  )
      } yield assertTrue(result.resources.size == 1)
    },
    test("return a Bad Request error if fulltext search input is invalid") {
      for {
        result <- searchResponder(
                    _.fulltextSearchV2(
                      searchValue = "qin(",
                      offset = 0,
                      limitToProject = None,
                      limitToResourceClass = None,
                      limitToStandoffClass = None,
                      returnFiles = false,
                      apiV2SchemaWithOption(MarkupRendering.Xml),
                      requestingUser = anythingUser1,
                    ).exit,
                  )
      } yield assert(result)(failsWithA[BadRequestException])
    },
    test("return files attached to full-text search results") {
      for {
        result <- searchResponder(
                    _.fulltextSearchV2(
                      searchValue = "p7v",
                      offset = 0,
                      limitToProject = None,
                      limitToResourceClass = None,
                      limitToStandoffClass = None,
                      returnFiles = true,
                      apiV2SchemaWithOption(MarkupRendering.Xml),
                      requestingUser = anythingUser1,
                    ),
                  )
        hasImageFileValues: Boolean =
          result.resources.flatMap(_.values.values.flatten).exists { (readValueV2: ReadValueV2) =>
            readValueV2.valueContent match {
              case _: StillImageFileValueContentV2 => true
              case _                               => false
            }
          }
      } yield assertTrue(hasImageFileValues)
    },

    // DEV-6864 / DEV-6833. The fulltext class restriction must walk the whole subclass closure
    // (rdfs:subClassOf*), never one hop. anything:BlueThing sits two hops below knora-base:Resource
    // (BlueThing -> Thing -> Resource), so a `subClassOf?` would silently drop it. These tests are the
    // regression net for the query rewrite that makes the resource-type join conditional: they pass
    // against the current query and must keep passing after `?resource a ?resourceClass` moves behind
    // the class-restriction flag. "blue" occurs in exactly one anything label ("A blue thing").
    test("fulltext search restricted to a class two hops above the matched resource's class returns the match") {
      for {
        result <- searchResponder(
                    _.fulltextSearchV2(
                      searchValue = "blue",
                      offset = 0,
                      limitToProject = None,
                      limitToResourceClass = Some(resourceBaseClassIri),
                      limitToStandoffClass = None,
                      returnFiles = false,
                      apiV2SchemaWithOption(MarkupRendering.Xml),
                      requestingUser = anythingUser1,
                    ),
                  )
      } yield assertTrue(result.resources.map(_.resourceIri.value).contains("http://rdfh.ch/0001/a-blue-thing"))
    },
    test("fulltext count restricted to a class two hops above the matched resource's class counts the match") {
      for {
        result <- searchResponder(
                    _.fulltextSearchCountV2(
                      searchValue = "blue",
                      limitToProject = None,
                      limitToResourceClass = Some(resourceBaseClassIri),
                      limitToStandoffClass = None,
                      requestingUser = SystemUser,
                    ),
                  )
      } yield assertTrue(result.numberOfResources >= 1)
    },

    // DEV-6864. Project restriction must keep results inside the given project. "Narr" matches only
    // incunabula resources (413 occurrences there, none in anything), so restricting it to incunabula
    // returns those matches and restricting it to anything returns nothing — a discriminating filter,
    // not a no-op.
    test("fulltext search restricted to a project returns only that project's resources") {
      for {
        inIncunabula <- searchResponder(
                          _.fulltextSearchV2(
                            searchValue = "Narr",
                            offset = 0,
                            limitToProject = Some(incunabulaProjectIri),
                            limitToResourceClass = None,
                            limitToStandoffClass = None,
                            returnFiles = false,
                            apiV2SchemaWithOption(MarkupRendering.Xml),
                            requestingUser = anonymousUser,
                          ),
                        )
        inAnything <- searchResponder(
                        _.fulltextSearchV2(
                          searchValue = "Narr",
                          offset = 0,
                          limitToProject = Some(anythingProjectIri),
                          limitToResourceClass = None,
                          limitToStandoffClass = None,
                          returnFiles = false,
                          apiV2SchemaWithOption(MarkupRendering.Xml),
                          requestingUser = anonymousUser,
                        ),
                      )
      } yield assertTrue(
        inIncunabula.resources.nonEmpty,
        inIncunabula.resources.forall(_.resourceIri.value.startsWith("http://rdfh.ch/0803/")),
        inAnything.resources.isEmpty,
      )
    },

    // Detects a Fuseki image whose text index has no graph field: there GRAPH around text:query is a no-op, and the
    // project-scoped lookups silently stop scoping. "Narr" has hits in incunabula and none in anything (see above).
    test("the text index scopes a Lucene lookup to a named graph") {
      val scoped =
        """SELECT ?s WHERE {
          |  GRAPH <http://www.knora.org/data/0001/anything> {
          |    ?s <http://jena.apache.org/text#query> ("Narr" 1000000) .
          |  }
          |}""".stripMargin
      val unscoped =
        """SELECT ?s WHERE {
          |  ?s <http://jena.apache.org/text#query> ("Narr" 1000000) .
          |}""".stripMargin
      for {
        inAnything <- ZIO.serviceWithZIO[TriplestoreService](_.query(Select(scoped)))
        anywhere   <- ZIO.serviceWithZIO[TriplestoreService](_.query(Select(unscoped)))
      } yield assertTrue(inAnything.size == 0, anywhere.size > 0)
    },

    // Two terms, so the scoped path includes the breadth probe (whose scoping FulltextBreadthGuardSpec pins). "Narr" has
    // hits only in incunabula, "blue" only in anything, so the scoped lookup must keep the anything match and drop
    // every incunabula one.
    test("a scoped two-term fulltext search returns the in-project match") {
      for {
        result <- searchResponder(
                    _.fulltextSearchV2(
                      searchValue = "blue Narr",
                      offset = 0,
                      limitToProject = Some(anythingProjectIri),
                      limitToResourceClass = None,
                      limitToStandoffClass = None,
                      returnFiles = false,
                      apiV2SchemaWithOption(MarkupRendering.Xml),
                      requestingUser = anythingUser1,
                    ),
                  )
      } yield assertTrue(
        result.resources.map(_.resourceIri.value).contains("http://rdfh.ch/0001/a-blue-thing"),
        result.resources.forall(_.resourceIri.value.startsWith("http://rdfh.ch/0001/")),
      )
    },

    // The standoff restriction joins inside the scoped lookup's subselect. Both terms must sit under the same root tag,
    // which only "Es besteht eine Verbindung zu einer Region." (incunabula) satisfies, so the unscoped search has hits
    // and scoping it to anything must drop all of them.
    test("a scoped fulltext search with a standoff restriction equals the unscoped one filtered to the project") {
      val rootTag                             = "http://api.knora.org/ontology/standoff/v2#StandoffRootTag".toSmartIri
      def search(project: Option[ProjectIri]) =
        searchResponder(
          _.fulltextSearchV2(
            searchValue = "Verbindung Region",
            offset = 0,
            limitToProject = project,
            limitToResourceClass = None,
            limitToStandoffClass = Some(rootTag),
            returnFiles = false,
            apiV2SchemaWithOption(MarkupRendering.Xml),
            requestingUser = anythingUser1,
          ),
        ).map(_.resources.map(_.resourceIri.value).toSet)
      for {
        unscoped     <- search(None)
        inIncunabula <- search(Some(incunabulaProjectIri))
        inAnything   <- search(Some(anythingProjectIri))
      } yield assertTrue(
        unscoped.nonEmpty,
        inIncunabula == unscoped.filter(_.startsWith("http://rdfh.ch/0803/")),
        inAnything == unscoped.filter(_.startsWith("http://rdfh.ch/0001/")),
      )
    },

    // DEV-6864. Project and class restriction combined, again with a class two hops up, must still
    // return the match and nothing outside the project.
    test("fulltext search restricted to both a project and a class two hops up returns the match") {
      for {
        result <- searchResponder(
                    _.fulltextSearchV2(
                      searchValue = "blue",
                      offset = 0,
                      limitToProject = Some(anythingProjectIri),
                      limitToResourceClass = Some(resourceBaseClassIri),
                      limitToStandoffClass = None,
                      returnFiles = false,
                      apiV2SchemaWithOption(MarkupRendering.Xml),
                      requestingUser = anythingUser1,
                    ),
                  )
      } yield assertTrue(
        result.resources.map(_.resourceIri.value).contains("http://rdfh.ch/0001/a-blue-thing"),
        result.resources.forall(_.resourceIri.value.startsWith("http://rdfh.ch/0001/")),
      )
    },
    test("perform an extended search for books that have the title 'Zeitglöcklein des Lebens'") {
      for {
        searchResult <- searchResponder(
                          _.gravsearchV2(
                            searchResponderV2SpecFullData.constructQueryForBooksWithTitleZeitgloecklein,
                            apiV2SchemaWithOption(MarkupRendering.Xml),
                            anonymousUser,
                          ),
                        )
        // extended search sort by resource Iri by default if no order criterion is indicated
        _ = compareReadResourcesSequenceV2Response(
              expected = searchResponderV2SpecFullData.booksWithTitleZeitgloeckleinResponse,
              received = searchResult,
            )
      } yield assertCompletes
    },
    test("perform an extended search for books that do not have the title 'Zeitglöcklein des Lebens'") {
      for {
        searchResult <- searchResponder(
                          _.gravsearchV2(
                            searchResponderV2SpecFullData.constructQueryForBooksWithoutTitleZeitgloecklein,
                            apiV2SchemaWithOption(MarkupRendering.Xml),
                            anonymousUser,
                          ),
                        )
        // extended search sort by resource Iri by default if no order criterion is indicated
      } yield assertTrue(searchResult.resources.size == 18)
    },
    test("perform a search by label for incunabula:book that contain 'Narrenschiff'") {
      for {
        result <- searchResponder(
                    _.searchResourcesByLabelV2(
                      searchValue = "Narrenschiff",
                      offset = 0,
                      limitToProject = None,
                      limitToResourceClass = Some(bookClassIri),
                      targetSchema = ApiV2Complex,
                      requestingUser = anonymousUser,
                    ),
                  )
      } yield assertTrue(result.resources.size == 3)
    },
    test("perform a search by label for incunabula:book that contain 'Das Narrenschiff'") {
      for {
        result <- searchResponder(
                    _.searchResourcesByLabelV2(
                      searchValue = "Narrenschiff",
                      offset = 0,
                      limitToProject = None,
                      limitToResourceClass = Some(bookClassIri),
                      targetSchema = ApiV2Complex,
                      requestingUser = anonymousUser,
                    ),
                  )
      } yield assertTrue(result.resources.size == 3)
    },
    test("perform a count search query by label for incunabula:book that contain 'Narrenschiff'") {
      for {
        result <- searchResponder(
                    _.searchResourcesByLabelCountV2(
                      searchValue = "Narrenschiff",
                      limitToProject = None,
                      limitToResourceClass = Some(bookClassIri),
                      requestingUser = SystemUser,
                    ),
                  )
      } yield assertTrue(result.numberOfResources == 3)
    },
    test(
      "perform a a count search query by label for incunabula:book that contain 'Passio sancti Meynrhadi martyris et heremite'",
    ) {
      for {
        result <- searchResponder(
                    _.searchResourcesByLabelCountV2(
                      searchValue = "Passio sancti Meynrhadi martyris et heremite",
                      limitToProject = None,
                      limitToResourceClass = Some(bookClassIri),
                      requestingUser = SystemUser,
                    ),
                  )
      } yield assertTrue(result.numberOfResources == 1)
    },

    // DEV-6833. The class restriction must walk the whole subclass closure, not just one hop. The subclass closure is not
    // materialised and there is no query-time inference, so the previous `rdfs:subClassOf?` matched only the target class
    // and its direct subclasses. anything:BlueThing sits two hops below knora-base:Resource
    // (BlueThing -> Thing -> Resource), so these searches returned nothing at all. Every pre-existing label test above
    // restricts to incunabula:book, a *direct* subclass of knora-base:Resource, which is why none of them caught it.
    // "blue" occurs in exactly one label in anything-data, so the expectation is exact rather than a count.
    test("perform a search by label restricted to a class two hops above the matched resource's class") {
      for {
        result <- searchResponder(
                    _.searchResourcesByLabelV2(
                      searchValue = "blue",
                      offset = 0,
                      limitToProject = None,
                      limitToResourceClass = Some(resourceBaseClassIri),
                      targetSchema = ApiV2Complex,
                      requestingUser = anythingUser1,
                    ),
                  )
      } yield assertTrue(result.resources.map(_.resourceIri.value) == Seq("http://rdfh.ch/0001/a-blue-thing"))
    },
    test("perform a count search by label restricted to a class two hops above the matched resource's class") {
      for {
        result <- searchResponder(
                    _.searchResourcesByLabelCountV2(
                      searchValue = "blue",
                      limitToProject = None,
                      limitToResourceClass = Some(resourceBaseClassIri),
                      requestingUser = SystemUser,
                    ),
                  )
      } yield assertTrue(result.numberOfResources == 1)
    },

    // A project-restricted label search wraps its Lucene lookup in the project's data graph. "Narrenschiff" has label hits
    // only in incunabula-data, so restricting it to anything must return nothing: a discriminating filter, not a no-op.
    test("label search restricted to a project returns only that project's resources") {
      def search(project: ProjectIri) =
        searchResponder(
          _.searchResourcesByLabelV2(
            searchValue = "Narrenschiff",
            offset = 0,
            limitToProject = Some(project),
            limitToResourceClass = None,
            targetSchema = ApiV2Complex,
            requestingUser = anonymousUser,
          ),
        )
      for {
        inIncunabula <- search(incunabulaProjectIri)
        inAnything   <- search(anythingProjectIri)
      } yield assertTrue(
        inIncunabula.resources.nonEmpty,
        inIncunabula.resources.forall(_.resourceIri.value.startsWith("http://rdfh.ch/0803/")),
        inAnything.resources.isEmpty,
      )
    },
    test("scoped label count equals the unscoped count filtered to the project") {
      def count(project: Option[ProjectIri]) =
        searchResponder(
          _.searchResourcesByLabelCountV2(
            searchValue = "Narrenschiff",
            limitToProject = project,
            limitToResourceClass = None,
            requestingUser = SystemUser,
          ),
        ).map(_.numberOfResources)
      for {
        unscoped     <- count(None)
        inIncunabula <- count(Some(incunabulaProjectIri))
        inAnything   <- count(Some(anythingProjectIri))
      } yield assertTrue(unscoped > 0, inIncunabula == unscoped, inAnything == 0)
    },
    test("scoped label search with a class restriction two hops up returns the match") {
      for {
        page <- searchResponder(
                  _.searchResourcesByLabelV2(
                    searchValue = "blue",
                    offset = 0,
                    limitToProject = Some(anythingProjectIri),
                    limitToResourceClass = Some(resourceBaseClassIri),
                    targetSchema = ApiV2Complex,
                    requestingUser = anythingUser1,
                  ),
                )
        count <- searchResponder(
                   _.searchResourcesByLabelCountV2(
                     searchValue = "blue",
                     limitToProject = Some(anythingProjectIri),
                     limitToResourceClass = Some(resourceBaseClassIri),
                     requestingUser = SystemUser,
                   ),
                 )
      } yield assertTrue(
        page.resources.map(_.resourceIri.value) == Seq("http://rdfh.ch/0001/a-blue-thing"),
        count.numberOfResources == 1,
      )
    },
    test("label search restricted to an unknown project answers empty") {
      val unknownProject = ProjectIri.unsafeFrom("http://rdfh.ch/projects/9999")
      for {
        page <- searchResponder(
                  _.searchResourcesByLabelV2(
                    searchValue = "Narrenschiff",
                    offset = 0,
                    limitToProject = Some(unknownProject),
                    limitToResourceClass = None,
                    targetSchema = ApiV2Complex,
                    requestingUser = anonymousUser,
                  ),
                )
        count <- searchResponder(
                   _.searchResourcesByLabelCountV2(
                     searchValue = "Narrenschiff",
                     limitToProject = Some(unknownProject),
                     limitToResourceClass = None,
                     requestingUser = SystemUser,
                   ),
                 )
      } yield assertTrue(page.resources.isEmpty, count.numberOfResources == 0)
    },

    // DEV-6833. Standoff is excluded from the label-search payload by filtering the predicate
    // (?valueObjectProperty != knora-base:valueHasStandoff). The resource below carries two standoff-bearing text values,
    // so it exercises that filter. The assertion pins what the client actually receives: the text value is still returned
    // with its string intact, and — because search-by-label never queries standoff — without markup.
    test("perform a search by label for a resource whose text values carry standoff") {
      for {
        result <- searchResponder(
                    _.searchResourcesByLabelV2(
                      searchValue = "jemanden",
                      offset = 0,
                      limitToProject = None,
                      limitToResourceClass = None,
                      targetSchema = ApiV2Complex,
                      requestingUser = anythingUser1,
                    ),
                  )
        resource   = result.resources.head
        textValues = resource.values.values.flatten.collect { case v: ReadValueV2 =>
                       v.valueContent
                     }.collect { case tv: TextValueContentV2 => tv }.toSeq
      } yield assertTrue(
        result.resources.map(_.resourceIri.value) == Seq("http://rdfh.ch/0001/a-thing-with-text-values"),
        textValues.nonEmpty,
        textValues.forall(_.valueHasString.nonEmpty),
        textValues.forall(_.standoff.isEmpty),
      )
    },
    test("search by project and resource class") {
      for {
        result <- searchResponder(
                    _.searchResourcesByProjectAndClassV2(
                      projectIri = incunabulaProject.id,
                      resourceClass = "http://0.0.0.0:3333/ontology/0803/incunabula/v2#book".toSmartIri,
                      orderByProperty = Some("http://0.0.0.0:3333/ontology/0803/incunabula/v2#title".toSmartIri),
                      page = 0,
                      schemaAndOptions = SchemaRendering.apiV2SchemaWithOption(MarkupRendering.Xml),
                      requestingUser = incunabulaProjectAdminUser,
                    ),
                  )
      } yield assertTrue(result.resources.size == 19)
    },
    test("search by project and resource class") {
      for {
        result <- searchResponder(
                    _.fulltextSearchV2(
                      searchValue = "non fiction",
                      offset = 0,
                      limitToProject = None,
                      limitToResourceClass = None,
                      limitToStandoffClass = None,
                      returnFiles = false,
                      apiV2SchemaWithOption(MarkupRendering.Xml),
                      requestingUser = anythingUser1,
                    ),
                  )
        _ = compareReadResourcesSequenceV2Response(
              expected = searchResponderV2SpecFullData.expectedResultFulltextSearchForListNodeLabel,
              received = result,
            )
      } yield assertCompletes
    },
    test("search for list label and find sub-nodes") {
      for {
        result <- searchResponder(
                    _.fulltextSearchV2(
                      searchValue = "novel",
                      offset = 0,
                      limitToProject = None,
                      limitToResourceClass = None,
                      limitToStandoffClass = None,
                      returnFiles = false,
                      apiV2SchemaWithOption(MarkupRendering.Xml),
                      requestingUser = anythingUser1,
                    ),
                  )
        _ = compareReadResourcesSequenceV2Response(
              expected = searchResponderV2SpecFullData.expectedResultFulltextSearchForListNodeLabelWithSubnodes,
              received = result,
            )
      } yield assertCompletes
    },
    test("perform an extended search for a particular compound object (book)") {
      for {
        searchResult <- searchResponder(
                          _.gravsearchV2(
                            searchResponderV2SpecFullData.constructQueryForIncunabulaCompundObject,
                            apiV2SchemaWithOption(MarkupRendering.Xml),
                            anonymousUser,
                          ),
                        )
      } yield assertTrue(searchResult.resources.length == 25)
    },
    test("perform an extended search ordered asc by label") {
      val queryAsc = searchResponderV2SpecFullData.constructQuerySortByLabel
      for {
        ascResult <-
          searchResponder(_.gravsearchV2(queryAsc, apiV2SchemaWithOption(MarkupRendering.Xml), anonymousUser))
      } yield assertTrue(ascResult.resources.head.label == "A blue thing")
    },
    test("perform an extended search ordered desc by label") {
      val queryDesc = searchResponderV2SpecFullData.constructQuerySortByLabelDesc
      for {
        descResult <-
          searchResponder(_.gravsearchV2(queryDesc, apiV2SchemaWithOption(MarkupRendering.Xml), anonymousUser))
      } yield assertTrue(descResult.resources.head.label == "visible thing with hidden int values")
    },
  )
}
