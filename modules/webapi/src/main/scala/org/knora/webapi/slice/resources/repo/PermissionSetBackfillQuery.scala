/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.messages.OntologyConstants.NamedGraphs.DataNamedGraphStart
import org.knora.webapi.slice.admin.AdminConstants
import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.SparqlTimeout
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

/**
 * The queries of the startup backfill that links every object with a `knora-base:hasPermissions` literal to its
 * permission set. They run on [[SparqlTimeout.PermissionSetBackfill]]. The admin and permissions graphs carry
 * `hasPermissions` on DOAPs and administrative permissions, which are not objects and are never linked.
 */
object PermissionSetBackfillQuery {

  private[repo] val hasPermissions = Iri.unsafeFrom(KnoraBase.HasPermissions)
  private[repo] val hasLink        = Iri.unsafeFrom(KnoraBase.HasPermissionSet)

  private val nonObjectGraphs =
    Fragment.join(
      List(
        AdminConstants.adminDataNamedGraph.value,
        AdminConstants.permissionsDataNamedGraph.value,
        PermissionSetTriples.graph.value,
      )
        .map(g => Iri.unsafeFrom(g).toFragment),
      Fragment.raw(", "),
    )

  private val dataGraphPrefix = Literal.string(s"$DataNamedGraphStart/")

  /** Binds `?g` to the one `graph`, or leaves it free to range over the project data graphs. */
  private def scope(graph: Option[Iri]): Fragment =
    graph.fold(Fragment.empty)(g => sparql"VALUES ?g { $g }")

  private[repo] val dataGraphsOnly: Fragment =
    sparql"FILTER(STRSTARTS(STR(?g), $dataGraphPrefix) && ?g NOT IN ($nonObjectGraphs))"

  private def unlinked(literal: Option[Literal]): Fragment = {
    val value = literal.fold(Fragment.raw("?p"))(_.toFragment)
    sparql"""|GRAPH ?g { ?o $hasPermissions $value }
             |FILTER NOT EXISTS { GRAPH ?g { ?o $hasLink ?x } }"""
  }

  /** The distinct literals on objects (`?p`). */
  def selectLiterals(graph: Option[Iri]): Select =
    Select(
      sparql"""|SELECT DISTINCT ?p
               |WHERE {
               |  ${scope(graph)}
               |  GRAPH ?g { ?o $hasPermissions ?p }
               |  $dataGraphsOnly
               |}""".render,
      SparqlTimeout.PermissionSetBackfill,
    )

  /**
   * An upper bound of the objects that carry `literal`, linked or not (`?n`); it sizes the updates. It also counts
   * permission nodes with the same literal, because the graph filter makes the count 20x slower.
   */
  def countObjects(graph: Option[Iri], literal: Literal): Select =
    Select(
      sparql"""|SELECT (COUNT(?o) AS ?n)
               |WHERE {
               |  ${scope(graph)}
               |  GRAPH ?g { ?o $hasPermissions $literal }
               |}""".render,
      SparqlTimeout.PermissionSetBackfill,
    )

  /** Whether an object with a literal (the given one, if any) has no link. */
  def askUnlinked(graph: Option[Iri], literal: Option[Literal]): Ask =
    Ask(
      sparql"""|ASK {
               |  ${scope(graph)}
               |  ${unlinked(literal)}
               |  $dataGraphsOnly
               |}""".render,
      SparqlTimeout.PermissionSetBackfill,
    )

  /** Writes the triples of the given sets. */
  def insertSets(sets: Iterable[PermissionSet]): Update =
    Update(PermissionSetTriples.insertData(sets).render, SparqlTimeout.PermissionSetBackfill)

  /** Links at most `limit` unlinked objects that carry `literal` to `set`. */
  def link(graph: Option[Iri], literal: Literal, set: PermissionSet, limit: Int): Update = {
    val target = Iri.unsafeFrom(set.iri.value)
    Update(
      sparql"""|INSERT { GRAPH ?g { ?o $hasLink $target } }
               |WHERE {
               |  {
               |    SELECT ?g ?o
               |    WHERE {
               |      ${scope(graph)}
               |      ${unlinked(Some(literal))}
               |      $dataGraphsOnly
               |    }
               |    LIMIT ${Literal.int(limit)}
               |  }
               |}""".render,
      SparqlTimeout.PermissionSetBackfill,
    )
  }
}
