/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.transformers

import scala.annotation.tailrec
import scala.language.strictEquality

import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.search.SparqlIri

/**
 * Orders the patterns of one Gravsearch prequery WHERE block so that Fuseki (TDB2, no `stats.opt`)
 * evaluates them in a sane order.
 *
 * Relies on the engine facts documented in `docs/development/fuseki-query-execution.md`: Fact 1
 * (Fuseki reorders heuristically but only within one BGP, essentially preserving document order across
 * barriers), Fact 3 (`*`/`+` property paths are anchored by whichever end is bound), Fact 4 (`MINUS`
 * evaluates its right side without the outer bindings; `OPTIONAL`/`UNION`/`FILTER NOT EXISTS` see it), and
 * Fact 7 (a large `VALUES` table poisons join order unless it drives the scan).
 *
 * Tier table (lower is better):
 *   - T1 Lucene: a `text:query` statement, a [[GraphPattern]] wrapping one, or a [[GroupPattern]] or
 *     [[SubSelectPattern]] containing either directly or in a nested group or subquery; a `text:query` inside an
 *     `OPTIONAL`/`UNION`/`MINUS` within it is not found. Also a promotable Lucene `UNION`: a [[UnionPattern]] each
 *     of whose branches holds a T1 unit (a nested Lucene `UNION` included) is a unit, not a block, unless the rule
 *     on shared variables below keeps it a block. Its branches are ordered first, with the block's outer bound set
 *     as seed, and its rendered-text tie-break is taken from that ordered form. It binds for later units only the
 *     variables every branch binds outside an `OPTIONAL`, `MINUS` or `FILTER`; all variables of all branches decide its
 *     connectivity. A `UNION` with a branch without a T1 unit stays a block, and `OPTIONAL` and `MINUS` are never
 *     promoted. A Lucene `UNION` also stays a block when it shares a variable with an `OPTIONAL` or `MINUS` of its
 *     group that no top-level statement (bare or in a `GRAPH`) of the group binds: emitting it before that block
 *     would change the result (`promotableLuceneUnions`). Rationale: `docs/05-internals/design/api-v2/gravsearch.md`,
 *     "A Lucene `UNION` is a unit".
 *     T1 pre-empts the connectivity rule: a T1 unit leads its block whether or not it is connected to the
 *     already-bound variables.
 *   - T2 Bound IRI: a non-type statement (property paths included) with an `IriRef` subject or object,
 *     whose predicate is a bound IRI other than `knora-base:attachedToProject`; also an `rdf:type`
 *     statement with an `IriRef` subject.
 *   - T3 Bound literal: a non-type statement with an `XsdLiteral` object.
 *   - T4 Project-class type unit: `rdf:type` naming a class in a project data ontology (an internal
 *     ontology IRI carrying a project shortcode), either directly or as the sole content of an
 *     enumerating `VALUES`.
 *   - T5 Enumerating technical type unit: `rdf:type` on a variable bound by a non-empty `VALUES`
 *     enumeration where not every entry is a class in a project data ontology - for example an
 *     enumeration mixing project and built-in classes, or naming an external IRI, or naming only classes
 *     from a built-in ontology (`knora-base`, `standoff`, `salsah-gui` or `knora-admin`).
 *   - T6 `?x knora-base:attachedToProject <iri>`.
 *   - T7 Plain: everything else; within T7, non-path statements before property-path statements.
 * A non-type statement with a variable predicate, or with predicate `rdfs:subClassOf` /
 * `rdfs:subPropertyOf`, is excluded from T2 and ranks T7 regardless of a bound object. A type unit whose
 * object is a single `IriRef` naming `knora-base:LinkValue` or `knora-base:Resource` is
 * unselective-technical: it ranks T7 and may never lead a component. These two classes are listed by name
 * rather than by namespace, deliberately - do not widen this to a namespace test: any other `rdf:type` unit
 * whose object is a bare `IriRef` in a built-in ontology (for example `?v a knora-base:TextValue` or
 * `?n a knora-base:ListNode`) also ranks T7, but is not unselective-technical and may still lead a
 * component. Together with T1 pre-emption, the `rdf:object` deferral, and the type-before-path rule, the
 * last two described below, this is one of the pass's four eligibility rules: each removes some units from
 * `pickNext` candidacy (or forces one in) rather than merely ranking them. A term is treated as bound for the
 * bound-terms-count tie-break not only when it is an `IriRef`/`XsdLiteral` or a variable already in the
 * greedy loop's growing `bound` set, but also when it is a variable with a non-empty attached `VALUES`:
 * `attachValues` emits that `VALUES` immediately before the first pattern referencing the variable, so at
 * evaluation time the term is restricted exactly like a bound IRI, and a statement such as `?a ?p ?b` with a
 * `VALUES` on `?p` must not be out-ranked by a store-wide statement such as `?lv <rdf:object> ?o` on term
 * count alone. When two candidates otherwise
 * tie, a statement whose predicate is a bound IRI in a project data ontology - or a variable predicate
 * whose attached `VALUES` enumerates only project data ontology IRIs - ranks ahead of one that is not,
 * before falling back to the rendered-text key; this keeps a project-scoped predicate (typically far more
 * selective on stage) as the join driver ahead of a store-wide built-in predicate such as
 * `knora-base:valueHasStartJDN` that would otherwise win on lexical order alone. A statement whose predicate
 * is the bound IRI `rdf:object` and whose subject is a variable not yet in `bound` is deferred: it is not a
 * `pickNext` candidate, connected or otherwise, as long as some other unit is. `rdf:object` occurs in
 * prequeries only on the generated link-value node (`?s <linkValueProp> ?lv . ?lv rdf:object ?o`); the link
 * value is reached from its resource, so the check belongs right after the statement that binds `?lv`.
 * Emitting it while `?lv` is unbound starts the join from every link value pointing at the object instead.
 * Measured on stage with the `reorder` golden shape: 6.98 s with the statement emitted early against 0.66 s
 * with it deferred; an earlier variant of this shape (`reorderWithCycle`) hit the 120 s timeout. Once `?lv`
 * is bound the statement has three bound terms and the existing bound-terms tie-break puts it next, so the
 * rule only ever delays it. If no other unit is a candidate the statement is eligible as before, so the pass
 * stays total and permutation-invariant.
 *
 * Within the connected non-type step (`ruleA`), a property-path statement is not a candidate while a
 * candidate `rdf:type` unit whose subject is already in `bound` exists, unless that type unit is
 * unselective-technical; the selective type unit is emitted first (`typeCheckPending` in `pickNext`).
 * Rationale: per Fact 3, a `*`/`+` path fans out from every binding of its anchored end, while a type check
 * on an already-bound subject costs one index lookup per binding and shrinks the binding set before the
 * path runs - so the cheap, selective check belongs first; an unselective-technical type unit restricts
 * essentially nothing, so deferring the path for it buys none of that benefit, and it is excluded from
 * `typeCheckPending` for that one reason. Measured on stage (dsp-cli, 5 interleaved runs, 1344 rows both)
 * for a standoff-italic-inside-paragraph query: 3.71 s with the paragraph-anchor path emitted ahead of the
 * type check on its target, 1.20 s with the type check moved directly before the path. This is deliberately
 * not generalised to "type units before all connected non-type units" - that broader rule is unmeasured and
 * would reorder many other golden files; it fires only against property-path statements, and only inside
 * `ruleA`. A property-path statement that leads its component (its variable end not yet bound, so a bound
 * `IriRef` on the other end anchors it - the list-node anchor shape) is unaffected: T2 already ranks it
 * ahead of the type unit as a component anchor, before `ruleA` is ever reached; the same path statement can
 * still reach `ruleA` later in the same run, once its `IriRef` end is no longer what starts the component.
 *
 * The recursion seeds used when descending into a block (`MINUS` recursed with an empty bound set; `OPTIONAL`/`UNION`
 * branches/`FILTER NOT EXISTS` recursed with the outer bound set) are an execution-plan heuristic mirroring Fuseki's
 * evaluation (Fact 4), not a SPARQL-semantics claim. Likewise, placing every statement before every block stays
 * consistent with the `StatementsFirst` partition earlier in the pipeline, not a SPARQL identity: it can change results
 * when a block binds a variable a later statement also uses. A T1 Lucene unit leads its block regardless of
 * connectivity, matching the legacy hoisting pass this replaces, which recorded the class `VALUES` enumeration as ~300x
 * slower than the index-anchored Lucene lookup in the DEV-6715 performance spike.
 *
 * This pass's output is pinned by the golden files driven by `GravsearchToPrequeryTransformerE2ESpec` and
 * `GravsearchToCountPrequeryTransformerE2ESpec`, which live in `modules/test-it`, not in `modules/webapi`
 * alongside this file: a tier change verified only with `bazel test //modules/webapi:test` looks green while
 * silently changing emitted query order. Regenerate them through the `GOLDEN_REWRITE` switch documented in
 * `docs/development/code-conventions.md` and review the diff. `just test-gravsearch-prequery` runs both
 * halves together.
 */
object PrequeryPatternOrdering {

  /**
   * Reorders `patterns` for connectivity-aware evaluation. `outerBound` is the set of variables already
   * bound by an enclosing scope; it exists for the internal per-block recursion
   * (`OPTIONAL`/`UNION`/`MINUS`/`FILTER NOT EXISTS`) and for tests - production has a single call site, which
   * passes one argument. A [[GroupPattern]], [[SubSelectPattern]] or [[GraphPattern]] is an opaque leaf and is never
   * recursed into; a `GraphPattern` ranks exactly like the statement it wraps. A promotable Lucene `UNION` is a unit
   * whose branches are ordered before it is ranked (see the tier table). Preserves the size of the input.
   */
  def order(
    patterns: Seq[QueryPattern[SparqlIri]],
    outerBound: Set[QueryVariable] = Set.empty,
  ): Seq[QueryPattern[SparqlIri]] =
    orderGroup(patterns, outerBound)

  private val unselectiveTechnicalClasses: Set[String] =
    Set(OntologyConstants.KnoraBase.LinkValue, OntologyConstants.KnoraBase.Resource)

  /**
   * True iff `iri` is an internal ontology IRI carrying a project shortcode, i.e. it is shaped
   * `http://www.knora.org/ontology/<shortcode>/<name>#...`. The built-in technical ontologies
   * (`knora-base`, `standoff`, `salsah-gui`, `knora-admin`) have a single path segment after the
   * internal-ontology prefix and fail this test.
   */
  private def isProjectDataOntologyIri(iri: String): Boolean = {
    val prefix = OntologyConstants.KnoraInternal.InternalOntologyStart + "/"
    if (!iri.startsWith(prefix)) false
    else {
      val afterPrefix = iri.substring(prefix.length)
      val path        = afterPrefix.takeWhile(_ != '#')
      path.split('/').toList match {
        case shortcode :: _ :: Nil => Shortcode.from(shortcode).isRight
        case _                     => false
      }
    }
  }

  private case class Buckets(
    binds: Vector[BindPattern[SparqlIri]],
    values: Vector[ValuesPattern],
    units: Vector[QueryPattern[SparqlIri]],
    blocks: Vector[OptionalPattern[SparqlIri] | UnionPattern[SparqlIri] | MinusPattern[SparqlIri]],
    filters: Vector[FilterPattern[SparqlIri]],
    notExists: Vector[FilterNotExistsPattern[SparqlIri]],
  )

  private def partition(patterns: Seq[QueryPattern[SparqlIri]]): Buckets = {
    val promotable = promotableLuceneUnions(patterns)
    patterns.foldLeft(Buckets(Vector.empty, Vector.empty, Vector.empty, Vector.empty, Vector.empty, Vector.empty)) {
      (acc, p) =>
        p match {
          case b: BindPattern[SparqlIri]                              => acc.copy(binds = acc.binds :+ b)
          case v: ValuesPattern                                       => acc.copy(values = acc.values :+ v)
          case s: StatementPattern[SparqlIri]                         => acc.copy(units = acc.units :+ s)
          case g: GroupPattern                                        => acc.copy(units = acc.units :+ g)
          case sub: SubSelectPattern                                  => acc.copy(units = acc.units :+ sub)
          case g: GraphPattern                                        => acc.copy(units = acc.units :+ g)
          case un: UnionPattern[SparqlIri] if promotable.contains(un) => acc.copy(units = acc.units :+ un)
          case blk: OptionalPattern[SparqlIri]                        => acc.copy(blocks = acc.blocks :+ blk)
          case blk: UnionPattern[SparqlIri]                           => acc.copy(blocks = acc.blocks :+ blk)
          case blk: MinusPattern[SparqlIri]                           => acc.copy(blocks = acc.blocks :+ blk)
          case f: FilterPattern[SparqlIri]                            => acc.copy(filters = acc.filters :+ f)
          case fne: FilterNotExistsPattern[SparqlIri]                 => acc.copy(notExists = acc.notExists :+ fne)
        }
    }
  }

  /**
   * The Lucene `UNION`s of one group that may be promoted to units. Promotion emits the `UNION` before every
   * `OPTIONAL`/`MINUS` of the group, which is a SPARQL identity only when every variable the `UNION` shares with
   * such a block is also bound by a top-level statement of the group, bare or in a `GRAPH`; a variable bound only
   * by a `VALUES`, `BIND`, group or subquery counts as unbound, which keeps the `UNION` a block: otherwise the
   * block meets that variable bound by the `UNION` instead of unbound, which changes the rows it keeps (example in
   * `docs/05-internals/design/api-v2/gravsearch.md`, "A Lucene `UNION` is a unit"). Over-approximates with every
   * variable mentioned anywhere in the `UNION` or the block.
   */
  private def promotableLuceneUnions(patterns: Seq[QueryPattern[SparqlIri]]): Set[UnionPattern[SparqlIri]] = {
    val statementBound = patterns.collect {
      case s: StatementPattern[SparqlIri] => vars(s)
      case g: GraphPattern                => vars(g)
    }.flatten.toSet
    val optionalOrMinusVars = patterns.collect {
      case o: OptionalPattern[SparqlIri] => vars(o)
      case m: MinusPattern[SparqlIri]    => vars(m)
    }.flatten.toSet
    patterns.collect {
      case un: UnionPattern[SparqlIri]
          if isLuceneUnion(un) && vars(un).intersect(optionalOrMinusVars).subsetOf(statementBound) =>
        un
    }.toSet
  }

  /** The variables a pattern binds or references; block patterns recurse into their contents. */
  private def vars(p: QueryPattern[SparqlIri]): Set[QueryVariable] = p match {
    case StatementPattern(subj, pred, obj)      => Seq(subj, pred, obj).collect { case v: QueryVariable => v }.toSet
    case v: ValuesPattern                       => Set(v.variable)
    case b: BindPattern[SparqlIri]              => Set(b.variable)
    case f: FilterPattern[SparqlIri]            => f.expression.getVariables
    case o: OptionalPattern[SparqlIri]          => o.patterns.flatMap(vars).toSet
    case u: UnionPattern[SparqlIri]             => u.blocks.flatMap(_.flatMap(vars)).toSet
    case m: MinusPattern[SparqlIri]             => m.patterns.flatMap(vars).toSet
    case fne: FilterNotExistsPattern[SparqlIri] => fne.patterns.flatMap(vars).toSet
    case g: GroupPattern                        => g.patterns.flatMap(vars).toSet
    case sub: SubSelectPattern                  => Set(sub.variable) // only the projection is visible outside
    case g: GraphPattern                        => vars(g.statement)
  }

  /** `Some(subj)` iff `u` is an `rdf:type` statement with variable subject `subj`; see the object's Scaladoc. */
  private def typeUnitSubject(u: QueryPattern[SparqlIri]): Option[QueryVariable] = u match {
    case StatementPattern(subj: QueryVariable, IriRef(pred, _), _) if pred.value == OntologyConstants.Rdf.Type =>
      Some(subj)
    case _ => None
  }

  /**
   * Deliberately asymmetric: only a bare `IriRef` object naming `LinkValue`/`Resource` is unselective. A
   * type statement whose object variable is bound by a `VALUES` enumeration is exempt (T5) even if that
   * enumeration happens to contain only these two classes, because the enumeration can drive the scan.
   */
  private def isUnselectiveTechnicalType(u: QueryPattern[SparqlIri]): Boolean = u match {
    case StatementPattern(_: QueryVariable, IriRef(pred, _), IriRef(obj, _)) =>
      pred.value == OntologyConstants.Rdf.Type && unselectiveTechnicalClasses.contains(obj.value)
    case _ => false
  }

  private def isPropertyPath(u: QueryPattern[SparqlIri]): Boolean = u match {
    case StatementPattern(_, IriRef(_, Some(_)), _) => true
    case _                                          => false
  }

  /** True iff `pred` is the Fuseki full-text-search predicate (`text:query`). */
  private def isLuceneQueryPredicate(pred: Entity[SparqlIri]): Boolean = pred match {
    case IriRef(iri, _) => iri.value == OntologyConstants.Fuseki.luceneQueryPredicate
    case _              => false
  }

  private def containsLucene(patterns: Seq[QueryPattern[SparqlIri]]): Boolean = patterns.exists {
    case StatementPattern(_, pred, _) => isLuceneQueryPredicate(pred)
    case inner: GroupPattern          => containsLucene(inner.patterns)
    case sub: SubSelectPattern        => containsLucene(sub.patterns)
    case g: GraphPattern              => isLuceneQueryPredicate(g.statement.pred)
    case _                            => false
  }

  /**
   * True iff every branch of `u` holds a unit that ranks T1, so that `u` itself is a T1 unit; see the object's
   * Scaladoc. A nested Lucene `UNION` counts, since the branch's own ordering promotes it.
   */
  private def isLuceneUnion(u: UnionPattern[SparqlIri]): Boolean =
    u.blocks.nonEmpty && u.blocks.forall(_.exists {
      case inner: UnionPattern[SparqlIri] => isLuceneUnion(inner)
      case p                              => containsLucene(Seq(p))
    })

  /** Tier of an `rdf:type` unit whose subject is a variable; see the object's Scaladoc for the rules. */
  private def typeTier(s: StatementPattern[SparqlIri], valuesByVar: Map[QueryVariable, Seq[ValuesPattern]]): Int =
    if (isUnselectiveTechnicalType(s)) 7
    else
      s.obj match {
        case IriRef(iri, _) =>
          if (isProjectDataOntologyIri(iri.value)) 4 else 7
        case v: QueryVariable =>
          val iris = valuesByVar.getOrElse(v, Seq.empty).flatMap(_.values).map(_.iri.value)
          if (iris.nonEmpty && iris.forall(isProjectDataOntologyIri)) 4
          else if (iris.nonEmpty) 5
          else 7
        case _ => 7
      }

  private def statementTier(s: StatementPattern[SparqlIri], valuesByVar: Map[QueryVariable, Seq[ValuesPattern]]): Int =
    s.pred match {
      case pred if isLuceneQueryPredicate(pred)                        => 1
      case IriRef(pred, _) if pred.value == OntologyConstants.Rdf.Type =>
        s.subj match {
          case _: IriRef[SparqlIri] => 2
          case _: QueryVariable     => typeTier(s, valuesByVar)
          case _                    => 7
        }
      case IriRef(pred, _)
          if pred.value == OntologyConstants.Rdfs.SubClassOf || pred.value == OntologyConstants.Rdfs.SubPropertyOf =>
        7
      case IriRef(pred, _) if pred.value == OntologyConstants.KnoraBase.AttachedToProject => 6
      case IriRef(_, _)                                                                   =>
        if (s.subj.isInstanceOf[IriRef[SparqlIri]] || s.obj.isInstanceOf[IriRef[SparqlIri]]) 2
        else if (s.obj.isInstanceOf[XsdLiteral[SparqlIri]]) 3
        else 7
      case _ => 7 // a variable predicate is never promoted to T2 (Fact 1's bound-object corollary)
    }

  private def tierNum(u: QueryPattern[SparqlIri], valuesByVar: Map[QueryVariable, Seq[ValuesPattern]]): Int = u match {
    case g: GroupPattern                => if (containsLucene(g.patterns)) 1 else 7
    case sub: SubSelectPattern          => if (containsLucene(sub.patterns)) 1 else 7
    case un: UnionPattern[SparqlIri]    => if (isLuceneUnion(un)) 1 else 7
    case s: StatementPattern[SparqlIri] => statementTier(s, valuesByVar)
    case _                              => 7
  }

  /** True iff `v` has a non-empty attached `VALUES`, restricting it independently of the greedy loop's `bound` set. */
  private def isValuesRestricted(v: QueryVariable, valuesByVar: Map[QueryVariable, Seq[ValuesPattern]]): Boolean =
    valuesByVar.get(v).exists(_.exists(_.values.nonEmpty))

  /**
   * Counts bound terms for `k` against the loop's growing `bound` set: `k.restrictedTermsCount` (an
   * `IriRef`/`XsdLiteral` term, or a variable term with a non-empty attached `VALUES` - see the object's
   * Scaladoc) plus however many of `k.loopVars` `bound` already contains. Both fields are precomputed once
   * per unit in `unitKey`, since they do not depend on `bound`; recomputing them from `k.unit` on every
   * greedy-loop step would redo bound-independent work the cache exists to avoid.
   */
  private def boundTermsCount(k: UnitKey, bound: Set[QueryVariable]): Int =
    k.restrictedTermsCount + k.loopVars.count(bound.contains)

  /**
   * True iff `u` is a statement whose predicate is a bound IRI in a project data ontology, or whose
   * predicate is a variable with a non-empty attached `VALUES` in which every entry is a project data
   * ontology IRI (mirroring `typeTier`'s all-entries-must-be-project rule). This matches against any
   * predicate, including `rdf:type`; a type statement fails it in practice because `rdf` is not a project
   * data ontology, not because type statements are special-cased out. A mixed `VALUES` (any non-project
   * entry, e.g. a `knora-base` IRI) or an empty one stays false.
   */
  private def hasProjectDataPredicate(
    u: QueryPattern[SparqlIri],
    valuesByVar: Map[QueryVariable, Seq[ValuesPattern]],
  ): Boolean =
    u match {
      case StatementPattern(_, IriRef(pred, _), _)  => isProjectDataOntologyIri(pred.value)
      case StatementPattern(_, v: QueryVariable, _) =>
        val iris = valuesByVar.getOrElse(v, Seq.empty).flatMap(_.values).map(_.iri.value)
        iris.nonEmpty && iris.forall(isProjectDataOntologyIri)
      case _ => false
    }

  /**
   * A unit's rank fields that do not depend on the greedy loop's growing `bound` set: the tier, the
   * property-path tie-break, the project-data-predicate tie-break, the rendered SPARQL used as the final
   * tie-break, the unit's own variables, the two membership flags `pickNext` branches on, and the
   * bound-terms-count split (see `boundTermsCount`). Computed once per unit before the loop so the
   * per-step work is only checking `loopVars` against `bound`.
   *
   * `restrictedTermsCount` counts the terms already restricted independently of the loop: an
   * `IriRef`/`XsdLiteral` term, or a `QueryVariable` term with a non-empty attached `VALUES`.
   * `loopVars` lists the remaining variable terms the loop must check against `bound` - for a
   * `StatementPattern` with multiplicity (one entry per occurrence among subject/predicate/object, as
   * `boundTermsCount` did before this split), for any other unit kind as `varsOf` minus the
   * `VALUES`-restricted variables. A variable that is both `VALUES`-restricted and later added to `bound`
   * counts once, via `restrictedTermsCount`, never twice. `isPath` is `isPropertyPath(unit)` (`pathRank` is
   * only meaningful within T7, so it cannot be reused for the type-before-path rule). `typeSubject` is
   * `Some(v)` iff the unit is an `rdf:type` statement with variable subject `v` - see `typeUnitSubject`; a
   * unit is a type unit iff `typeSubject.isDefined`, so there is no separate `isType` field. `bindsVars` is what
   * emitting the unit adds to `bound`: `varsOf`, except for a Lucene `UNION` (see `unitKey`).
   */
  private case class UnitKey(
    unit: QueryPattern[SparqlIri],
    tier: Int,
    pathRank: Int,
    predicateRank: Int,
    sparql: String,
    varsOf: Set[QueryVariable],
    bindsVars: Set[QueryVariable],
    isUnselectiveTechnical: Boolean,
    restrictedTermsCount: Int,
    loopVars: Seq[QueryVariable],
    deferSubject: Option[QueryVariable],
    isPath: Boolean,
    typeSubject: Option[QueryVariable],
  )

  /**
   * `Some(subj)` iff `u` is a statement whose predicate is the bound IRI `rdf:object` and whose subject is
   * the variable `subj`; see the object's Scaladoc for why such a statement is deferred until `subj` is
   * bound.
   */
  private def rdfObjectDeferSubject(u: QueryPattern[SparqlIri]): Option[QueryVariable] = u match {
    case StatementPattern(subj: QueryVariable, IriRef(pred, _), _) if pred.value == OntologyConstants.Rdf.Object =>
      Some(subj)
    case _ => None
  }

  /**
   * A [[GraphPattern]] takes every field from the statement it wraps, the rendered-SPARQL tie-break included, so
   * wrapping a Lucene statement never changes its rank against another unit. A Lucene `UNION` binds only the
   * variables every branch binds (`unionBound`): a variable of one branch is unbound in the rows of the others.
   */
  private def unitKey(u: QueryPattern[SparqlIri], valuesByVar: Map[QueryVariable, Seq[ValuesPattern]]): UnitKey =
    u match {
      case g: GraphPattern             => unitKey(g.statement, valuesByVar).copy(unit = g)
      case un: UnionPattern[SparqlIri] => plainUnitKey(un, valuesByVar).copy(bindsVars = unionBound(un))
      case _                           => plainUnitKey(u, valuesByVar)
    }

  /** The variables every row of `un` binds: those every branch binds outside an `OPTIONAL`, `MINUS` or `FILTER`. */
  private def unionBound(un: UnionPattern[SparqlIri]): Set[QueryVariable] =
    un.blocks.map(branchBound).reduce(_ intersect _)

  /**
   * The variables a branch binds in every row: its statements, bare or in a `GRAPH`, its `BIND`s, its nested groups
   * and the variables every branch of a nested `UNION` binds. A `VALUES` counts as unbound, as at group level.
   */
  private def branchBound(patterns: Seq[QueryPattern[SparqlIri]]): Set[QueryVariable] = patterns.flatMap {
    case s: StatementPattern[SparqlIri] => vars(s)
    case g: GraphPattern                => vars(g)
    case b: BindPattern[SparqlIri]      => vars(b)
    case g: GroupPattern                => branchBound(g.patterns)
    case un: UnionPattern[SparqlIri]    => unionBound(un)
    case _                              => Set.empty
  }.toSet

  /**
   * Never sees a top-level [[GraphPattern]]: `unitKey` unwraps it first, so `tierNum` and `hasProjectDataPredicate`
   * need no case for one. `containsLucene` keeps its case, for a `GraphPattern` nested in a group or subquery.
   */
  private def plainUnitKey(u: QueryPattern[SparqlIri], valuesByVar: Map[QueryVariable, Seq[ValuesPattern]]): UnitKey = {
    val t                                                      = tierNum(u, valuesByVar)
    val (restrictedCount, loopVars): (Int, Seq[QueryVariable]) = u match {
      case StatementPattern(subj, pred, obj) =>
        val terms      = Seq(subj, pred, obj)
        val restricted = terms.count {
          case _: IriRef[SparqlIri]                                   => true
          case _: XsdLiteral[SparqlIri]                               => true
          case _: LuceneQueryArgs                                     => true
          case v: QueryVariable if isValuesRestricted(v, valuesByVar) => true
          case _                                                      => false
        }
        val remaining = terms.collect {
          case v: QueryVariable if !isValuesRestricted(v, valuesByVar) => v
        }
        (restricted, remaining)
      case _ =>
        val allVars    = vars(u)
        val restricted = allVars.count(v => isValuesRestricted(v, valuesByVar))
        val remaining  = allVars.filterNot(v => isValuesRestricted(v, valuesByVar)).toSeq
        (restricted, remaining)
    }
    UnitKey(
      unit = u,
      tier = t,
      pathRank = if (t == 7 && isPropertyPath(u)) 1 else 0,
      predicateRank = if (hasProjectDataPredicate(u, valuesByVar)) 0 else 1,
      sparql = u.toSparql,
      varsOf = vars(u),
      bindsVars = vars(u),
      isUnselectiveTechnical = isUnselectiveTechnicalType(u),
      restrictedTermsCount = restrictedCount,
      loopVars = loopVars,
      deferSubject = rdfObjectDeferSubject(u),
      isPath = isPropertyPath(u),
      typeSubject = typeUnitSubject(u),
    )
  }

  /**
   * Tie-break precedence, in order: tier, then T7 non-path-before-path, then bound-terms count, then
   * project-data predicate before any other predicate, then text. The final key must stay the rendered
   * SPARQL: it makes the result independent of input order and of `Set`/`Map` iteration order, which is
   * what the permutation-invariance spec case pins. Do not replace it with a positional index.
   *
   * For a `VALUES`-bearing unit, the rendered text includes the inference variable name that
   * `SparqlTransformer.createInferenceVariable` derives from a truncated hash of the statement; this final
   * key therefore inherits whatever injectivity that naming has, and two statements colliding on that hash
   * would tie here too (see that method's Scaladoc for the collision caveat).
   */
  private def rank(k: UnitKey, bound: Set[QueryVariable]): (Int, Int, Int, Int, String) =
    (k.tier, k.pathRank, -boundTermsCount(k, bound), k.predicateRank, k.sparql)

  private def bestOf(indices: Seq[Int], remaining: Vector[UnitKey], bound: Set[QueryVariable]): Int =
    indices.minBy(i => rank(remaining(i), bound))

  /** True iff `k`'s `rdf:object` statement must wait until its subject is in `bound`; see `rdfObjectDeferSubject`. */
  private def isDeferred(k: UnitKey, bound: Set[QueryVariable]): Boolean =
    k.deferSubject.exists(subj => !bound.contains(subj))

  /**
   * Rule T1, then connectivity and unselective-technical filters, in order: picks the index (into
   * `remaining`) of the next unit to emit. The `rdf:object` deferral is applied first, narrowing the
   * candidate pool the other rules choose from; it falls back to every index when deferral would empty
   * the pool, so a degenerate all-deferred input stays total. Within the connected non-type step (`ruleA`),
   * a property-path statement is excluded while a candidate *selective* type unit with an already-bound
   * subject exists (`typeCheckPending`); an unselective-technical type unit does not count, since it
   * restricts essentially nothing and deferring the path for it would buy none of the rule's benefit. That
   * type unit is itself connected, so it falls into `ruleB` and the pool never empties.
   */
  private def pickNext(remaining: Vector[UnitKey], bound: Set[QueryVariable]): Int = {
    def connected(k: UnitKey) = k.varsOf.intersect(bound).nonEmpty
    val indices               = remaining.indices
    val eligible              = indices.filterNot(i => isDeferred(remaining(i), bound))
    val candidates            = if (eligible.nonEmpty) eligible else indices

    val ruleT1                = candidates.filter(i => remaining(i).tier == 1)
    val (typeIdx, nonTypeIdx) = candidates.partition(i => remaining(i).typeSubject.isDefined)
    val typeCheckPending      = candidates.exists { i =>
      val k = remaining(i)
      k.typeSubject.exists(bound.contains) && !k.isUnselectiveTechnical
    }
    val ruleA = nonTypeIdx
      .filter(i => connected(remaining(i)))
      .filterNot(i => typeCheckPending && remaining(i).isPath)
    val ruleB = typeIdx.filter(i => connected(remaining(i)))
    val ruleC = candidates.filterNot(i => remaining(i).isUnselectiveTechnical)

    if (ruleT1.nonEmpty) bestOf(ruleT1, remaining, bound)
    else if (ruleA.nonEmpty) bestOf(ruleA, remaining, bound)
    else if (ruleB.nonEmpty) bestOf(ruleB, remaining, bound)
    else if (ruleC.nonEmpty) bestOf(ruleC, remaining, bound)
    else bestOf(candidates, remaining, bound)
  }

  /** Emits `units` (step 3) in greedy tier/connectivity order, without attaching any `VALUES`. */
  private def emitUnits(
    units: Seq[QueryPattern[SparqlIri]],
    valuesByVar: Map[QueryVariable, Seq[ValuesPattern]],
    bound0: Set[QueryVariable],
  ): (Seq[QueryPattern[SparqlIri]], Set[QueryVariable]) = {

    @tailrec
    def loop(
      remaining: Vector[UnitKey],
      bound: Set[QueryVariable],
      acc: Vector[QueryPattern[SparqlIri]],
    ): (Vector[QueryPattern[SparqlIri]], Set[QueryVariable]) =
      if (remaining.isEmpty) (acc, bound)
      else {
        val idx    = pickNext(remaining, bound)
        val chosen = remaining(idx)
        loop(remaining.patch(idx, Nil, 1), bound ++ chosen.bindsVars, acc :+ chosen.unit)
      }

    loop(units.map(unitKey(_, valuesByVar)).toVector, bound0, Vector.empty)
  }

  /** Inserts each block-attached `VALUES` immediately before the first element that references it. */
  private def attachValues(
    elems: Seq[QueryPattern[SparqlIri]],
    blockAttached: Seq[ValuesPattern],
  ): Seq[QueryPattern[SparqlIri]] = {
    val byVar    = blockAttached.groupBy(_.variable)
    val (_, out) = elems.foldLeft((Set.empty[QueryVariable], Vector.empty[QueryPattern[SparqlIri]])) {
      case ((attached, acc), elem) =>
        val toAttach = byVar.keySet.diff(attached).filter(vars(elem).contains).toSeq.sortBy(_.variableName)
        (attached ++ toAttach, (acc ++ toAttach.flatMap(byVar)) :+ elem)
    }
    out
  }

  private def recurseBlock(
    block: OptionalPattern[SparqlIri] | UnionPattern[SparqlIri] | MinusPattern[SparqlIri],
    bound: Set[QueryVariable],
  ): QueryPattern[SparqlIri] = block match {
    case OptionalPattern(ps) => OptionalPattern(orderGroup(ps, bound))
    case UnionPattern(bs)    => UnionPattern(bs.map(orderGroup(_, bound)))
    case MinusPattern(ps)    => MinusPattern(orderGroup(ps, Set.empty))
  }

  private def orderGroup(
    patterns: Seq[QueryPattern[SparqlIri]],
    outerBound: Set[QueryVariable],
  ): Seq[QueryPattern[SparqlIri]] = {
    val b           = partition(patterns)
    val valuesByVar = b.values.groupBy(_.variable)

    val unitVars    = b.units.flatMap(vars).toSet
    val nonUnitVars = (b.blocks ++ b.filters ++ b.notExists).flatMap(vars).toSet

    val (unitAttached, rest)     = b.values.partition(v => unitVars.contains(v.variable))
    val (blockAttached, orphans) = rest.partition(v => nonUnitVars.contains(v.variable))

    /**
     * `b.binds` is hoisted unconditionally to the front (see the final line of this method) and seeds
     * `bound0` with only each bind's target variable (`vars` on a `BindPattern` never looks at the bind
     * expression). That is safe only because the Gravsearch parser never accepts a bind expression that
     * reads a variable -- today a bind's expression is always a constant, so nothing it reads needs to be
     * bound first. If that ever changed, both the seed and the hoist would need to account for the
     * variables the expression reads, not just the target.
     */
    val bound0 = outerBound ++ b.binds.flatMap(vars).toSet
    val units  = b.units.map {
      // Ordered before `emitUnits` ranks it: the rendered-text tie-break must see the ordered form.
      case un: UnionPattern[SparqlIri] => recurseBlock(un, bound0)
      case other                       => other
    }
    val (orderedUnits, boundAfterUnits) = emitUnits(units, valuesByVar, bound0)
    val unitsWithValues                 = attachValues(orderedUnits, unitAttached)

    val recursedBlocks    = b.blocks.map(recurseBlock(_, boundAfterUnits))
    val recursedNotExists = b.notExists.map(fne => FilterNotExistsPattern(orderGroup(fne.patterns, boundAfterUnits)))
    val tail              = attachValues(recursedBlocks ++ b.filters ++ recursedNotExists, blockAttached)

    b.binds ++ unitsWithValues ++ orphans ++ tail
  }
}
