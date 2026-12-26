/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.prequery

import scala.language.strictEquality

import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.DataIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.search.DataGraphs
import org.knora.webapi.slice.search.QueriedEntity
import org.knora.webapi.slice.search.QueryIri

/**
 * Infers the data graphs a Gravsearch Lucene lookup may be scoped to from the classes the main resource is typed with
 * (`docs/adr/0012-graph-scoped-lucene-text-lookups.md`). A resource of a project class lies in that project's data
 * graph, so a query whose main resource must have such a class cannot match a resource outside those graphs.
 */
object LuceneScopeInference {

  /**
   * More inferred graphs than this fall back to [[Scope.Unscoped]]: each graph repeats the Lucene lookup, with its own
   * hit limit, so a wide UNION can cost more than the one unscoped lookup it replaces.
   */
  val maxInferredGraphs = 5

  enum Scope derives CanEqual {
    case Unscoped
    case Graphs(graphs: DataGraphs)

    /** The restrictions contradict each other, so no resource can match. */
    case Empty
  }

  /** What restricted a [[Scope]]. */
  enum Source(val value: String) {
    case NoRestriction  extends Source("none")
    case LimitToProject extends Source("limit_to_project")
    case Inferred       extends Source("inferred")
    case Both           extends Source("both")
  }

  final case class Derived(scope: Scope, source: Source) {

    /** No resource can match, so a query with this scope answers without running its prequery. */
    def matchesNothing: Boolean = scope == Scope.Empty

    /** The scope the prequery generator wraps lookups in; an empty scope has none (see [[matchesNothing]]). */
    def luceneScope(inputWhere: Seq[QueryPattern[QueryIri]]): Option[LuceneScope] = scope match {
      case Scope.Graphs(graphs)         => Some(LuceneScope(graphs, inputWhere))
      case Scope.Unscoped | Scope.Empty => None
    }
  }

  /**
   * The scope implied by the `rdf:type` statements on `mainResource`, a lattice with unscoped as top. Statements of
   * one group intersect, with unscoped as identity; the branches of a UNION unite, with unscoped absorbing, so one
   * branch that does not type the main resource with a project class leaves the UNION unscoped. A type inside
   * OPTIONAL, MINUS or FILTER NOT EXISTS restricts nothing and is ignored.
   *
   * @param mainResource the CONSTRUCT clause's main resource variable; any other variable's types are ignored.
   * @param classGraph   the data graph of a class's project; `None` for a built-in or unknown class.
   */
  def infer(
    inputWhere: Seq[QueryPattern[QueryIri]],
    mainResource: QueryVariable,
    classGraph: ClassRef => Option[InternalIri],
  ): Scope = {
    // None is unscoped; Some(empty) is the empty scope.
    def meet(a: Option[Set[InternalIri]], b: Option[Set[InternalIri]]): Option[Set[InternalIri]] =
      (a, b) match {
        case (Some(x), Some(y)) => Some(x.intersect(y))
        case _                  => a.orElse(b)
      }

    def join(a: Option[Set[InternalIri]], b: Option[Set[InternalIri]]): Option[Set[InternalIri]] =
      a.zip(b).map((x, y) => x.union(y))

    def graphs(r: Restriction): Option[Set[InternalIri]] = r match {
      case Restriction.Unrestricted    => None
      case Restriction.OfClass(cls)    => classGraph(cls).map(Set(_))
      case Restriction.AllOf(parts)    => parts.map(graphs).foldLeft(Option.empty[Set[InternalIri]])(meet)
      case Restriction.AnyOf(branches) => branches.map(graphs).reduceOption(join).flatten
    }

    graphs(restriction(inputWhere, mainResource)) match {
      case None                                            => Scope.Unscoped
      case Some(graphs) if graphs.isEmpty                  => Scope.Empty
      case Some(graphs) if graphs.size > maxInferredGraphs => Scope.Unscoped
      case Some(graphs)                                    => Scope.Graphs(DataGraphs(graphs.head, graphs.tail.toSeq*))
    }
  }

  /**
   * Intersects the scope inferred from the classes with the data graph of `limitToProject`. `limitToProjectGraph` is
   * `None` without a project restriction or for an unknown project, which restricts nothing here: the query's
   * `attachedToProject` already matches nothing.
   */
  def combine(limitToProjectGraph: Option[InternalIri], inferred: Scope): Derived =
    (limitToProjectGraph, inferred) match {
      case (None, Scope.Unscoped)                                               => Derived(Scope.Unscoped, Source.NoRestriction)
      case (None, scope)                                                        => Derived(scope, Source.Inferred)
      case (Some(graph), Scope.Unscoped)                                        => Derived(Scope.Graphs(DataGraphs(graph)), Source.LimitToProject)
      case (Some(graph), Scope.Graphs(graphs)) if graphs.graphs.contains(graph) =>
        Derived(Scope.Graphs(DataGraphs(graph)), Source.Both)
      case (Some(_), Scope.Graphs(_) | Scope.Empty) => Derived(Scope.Empty, Source.Both)
    }

  /** Every class IRI whose project [[infer]] asks `classGraph` for. */
  def mainResourceClasses(inputWhere: Seq[QueryPattern[QueryIri]], mainResource: QueryVariable): Set[ClassRef] = {
    def classes(r: Restriction): Set[ClassRef] = r match {
      case Restriction.Unrestricted    => Set.empty
      case Restriction.OfClass(cls)    => Set(cls)
      case Restriction.AllOf(parts)    => parts.flatMap(classes).toSet
      case Restriction.AnyOf(branches) => branches.flatMap(classes).toSet
    }
    classes(restriction(inputWhere, mainResource))
  }

  /** What the type statements on the main resource require of it, before its classes are resolved to graphs. */
  private enum Restriction derives CanEqual {
    case Unrestricted
    case OfClass(cls: ClassRef)

    /** A group: every part holds. */
    case AllOf(parts: Seq[Restriction])

    /** A UNION: one branch holds. */
    case AnyOf(branches: Seq[Restriction])
  }

  /** The one walk over the WHERE patterns both [[infer]] and [[mainResourceClasses]] read. */
  private def restriction(inputWhere: Seq[QueryPattern[QueryIri]], mainResource: QueryVariable): Restriction = {
    def group(patterns: Seq[QueryPattern[QueryIri]]): Restriction = Restriction.AllOf(patterns.map(pattern))

    def pattern(p: QueryPattern[QueryIri]): Restriction = p match {
      case statement: StatementPattern[QueryIri] =>
        typedClass(statement, mainResource).fold(Restriction.Unrestricted)(Restriction.OfClass(_))
      case UnionPattern(blocks) => Restriction.AnyOf(blocks.map(group))
      // Exhaustive on purpose: a pattern that does not restrict the main resource's type must stay unscoped.
      case _: OptionalPattern[QueryIri] | _: MinusPattern[QueryIri] | _: FilterNotExistsPattern[QueryIri] |
          _: FilterPattern[QueryIri] | _: BindPattern[QueryIri] =>
        Restriction.Unrestricted
    }

    group(inputWhere)
  }

  private def typedClass(statement: StatementPattern[QueryIri], mainResource: QueryVariable): Option[ClassRef] =
    statement match {
      case StatementPattern(subj, IriRef(pred, None), IriRef(cls, None))
          if subj == mainResource && pred.value == OntologyConstants.Rdf.Type =>
        cls match {
          case entity: QueriedEntity    => Some(entity.asClass)
          case externalIri: ExternalIri => Some(externalIri)
          case _: DataIri               => None
        }
      case _ => None
    }
}
