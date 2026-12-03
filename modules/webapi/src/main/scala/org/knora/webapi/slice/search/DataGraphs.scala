/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.search

import zio.NonEmptyChunk

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.domain.InternalIri

/**
 * The project data graphs a Lucene lookup is scoped to (`docs/adr/0012-graph-scoped-lucene-text-lookups.md`): never
 * empty, distinct and sorted by IRI, so two sets with the same graphs are equal and render the same SPARQL, whatever
 * order they were built in. The breadth guard keys its cache on that SPARQL.
 *
 * Construction throws for a graph that is not a valid sparql-builder [[Iri]], so no graph can break out of `<...>`;
 * the graphs come from [[org.knora.webapi.slice.search.ports.ProjectDataGraphs]], never from a request.
 */
final case class DataGraphs private (graphs: NonEmptyChunk[InternalIri]) {

  val iris: NonEmptyChunk[Iri] = graphs.map(graph => Iri.unsafeFrom(graph.value))

  /**
   * The Lucene `lookup` evaluated against these graphs only: `GRAPH <g> { lookup }` for one graph, and for several a
   * UNION of such blocks, one per graph, each around the same lookup. The lookup's hit limit applies per graph.
   * [[org.knora.webapi.messages.util.search.GraphPattern]] renders the same shape for the Gravsearch AST; change both.
   */
  def scope(lookup: Fragment): Fragment = {
    def graph(iri: Iri): Fragment = sparql"""|GRAPH $iri {
                                             |    $lookup
                                             |}"""
    if (iris.size == 1) graph(iris.head)
    else
      Fragment.join(
        iris.map(iri => sparql"""|{
                                                 |    ${graph(iri)}
                                                 |}"""),
        sparql" UNION ",
      )
  }
}

object DataGraphs {
  def apply(first: InternalIri, rest: InternalIri*): DataGraphs = {
    val sorted = (first +: rest).distinct.sortBy(_.value)
    new DataGraphs(NonEmptyChunk(sorted.head, sorted.tail*))
  }
}
