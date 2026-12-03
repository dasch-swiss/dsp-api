---
title: "feat: scope the Lucene lookup to the projects of the query's resource classes"
type: feat
date: 2026-12-03
author: "Balduin Landolt"
status: implemented
repositories: []
linear: DEV-8172
linear_project: "DSP-API query performance and search correctness"
---

# feat: scope the Lucene lookup to the projects of the query's resource classes

## Overview

A full-text search restricted to resource classes of one or more projects only reads those projects' full-text
hits. Gravsearch infers the projects from the classes the main resource is typed with, `/v2/search` and
`/v2/searchbylabel` from `limitToResourceClass`, and the Lucene lookup is wrapped in the data graphs of those
projects, as `limitToProject` does today for one project. Results do not change, only the cost of the lookup.

The same PR fixes two neighbouring bugs, each in its own commit:

- DEV-8169: a class IRI that is not a class of this server (another host's ontology, a made-up namespace) returns
  200 with 0 results when the query uses `matchFulltext` or `matchLabel`, instead of an error.
- DEV-7913: with `limitToProject`, a UNION whose branches each carry a Lucene lookup runs after the project
  restriction and times out.

Source of truth: Linear DEV-8172 (rule table, scope, acceptance). Keep this plan and the ticket in sync.

## Problem Statement / Motivation

ekws.ch searches two projects, EKWS (0812) and SVA (082A), with one Gravsearch query:

```sparql
{ ?mainRes a ekws:Object . } UNION { ?mainRes a sva:Object . }
FILTER knora-api:matchFulltext(?mainRes, "Basel")
```

`limitToProject` takes one project, so the lookup runs unscoped: Jena returns every project's hits for "Basel" and
the type join discards almost all of them. Measured 2026-12-03 on v41.1.0: 12.5 s on stage, 21–28 s on prod. The
same lookup scoped to the two data graphs (raw SPARQL on stage) takes 0.5 s with the identical count (1,576).

Why the inference is sound: a resource of a class from a non-shared project ontology can only be created in that
project (`CreateResourceV2Handler`), an ontology cannot refer to a non-shared ontology of another project
(`OntologyCache`), and a project's data lives in exactly one data graph (ADR 0012). So every resource of such a
class, or of a subclass of it, is in that project's data graph.

## Proposed Solution

1. **A graph scope that holds a set of graphs.** `LuceneScope` (one `InternalIri`) becomes a non-empty set of data
   graphs. `GraphPattern` renders one graph exactly as today (`GRAPH <g> { lookup }`, so existing goldens stay
   byte-identical) and several graphs as `{ GRAPH <g1> { lookup } } UNION { GRAPH <g2> { lookup } }`. It stays one
   opaque unit for `QueryTraverser`, `GravsearchTypeInspectionUtil` and `PrequeryPatternOrdering` (T1), so a
   multi-graph lookup is ordered like a single-graph one. `MatchFulltextLookup`, `FulltextBreadthGuard.guarded`,
   `SearchFulltextQuery.luceneLookupClause` / `buildProbe` and `SearchQueries.labelLookupClause` take the same set;
   the probe SPARQL, and so the breadth cache key, differs per set.
2. **The rule, as one pure function** over the WHERE clause without type annotations and the main resource
   variable, given a class-to-project resolver:

   | `?mainRes` typed by | Scope |
   | --- | --- |
   | `?mainRes a <C>` at top level | data graph of C's project |
   | UNION where every branch has `?mainRes a <C>` at its own top level | union of the branches' graphs |
   | several top-level type statements | intersection of their graphs |
   | a type statement only inside OPTIONAL, MINUS or FILTER NOT EXISTS | ignored, not a restriction |
   | any class from a built-in or shared ontology, or `?mainRes a ?t` | unscoped, as today |
   | together with `limitToProject` | intersection of both; empty means no graph |

   A branch-level rule applies recursively: a UNION branch's own top level may again hold a UNION that types
   `?mainRes` in every branch. Any shape the table does not name is unscoped. The result is one of: unscoped, a
   non-empty set of graphs, or empty.

   Precisely, the result is a lattice with *unscoped* as top. Statements at one level combine by intersection, with
   unscoped as identity: `?mainRes a A . ?mainRes a knora-api:Resource` scopes to A's graph, and two classes of
   different projects give empty. UNION branches combine by set union, with unscoped absorbing: one branch that
   does not type `?mainRes` with a project class makes the whole UNION unscoped. Only the CONSTRUCT-marked main
   resource variable counts (`isMainResource` statements are already stripped from the WHERE). A result of more than
   `maxInferredGraphs` graphs (a named constant, 5; owner decision 2026-12-03, was 20) falls back to unscoped, which
   bounds the UNION size and the span attribute.
3. **Empty scope answers 0 without touching the triplestore.** When the result is empty, no resource can match (a
   resource of a class of project A is not in project B). The prequery is still generated, so every input check of
   the generator still turns a malformed query into a 400, but neither `executePrequery` nor the breadth probe runs:
   the page path feeds an empty `SparqlSelectResult` into the existing flow (which already answers zero rows with the
   normal response shape and `mayHaveMoreResults`), the count path answers `ResourceCountV2(0)`.
   An unknown `limitToProject` keeps today's behaviour: it contributes no graph (unscoped), and the
   `attachedToProject` restriction empties the result as before.
4. **One derivation** replaces `SearchResponderV2Live.luceneScopeFor`: limitToProject and inferred classes in,
   scope plus its source out (`none`, `limit_to_project`, `inferred`, `both`). `gravsearchV2`,
   `gravsearchCountV2` and the golden harness all call it.
5. **`/v2/search`, `/v2/search/count`, `/v2/searchbylabel` and its count**: a `limitToResourceClass` from a non-shared
   project ontology scopes the lookup to that project's graph, intersected with `limitToProject`. An empty
   intersection answers 0 without a query. A class of a built-in or shared ontology stays unscoped.
6. **Observability**: two bounded attributes on the root `gravsearch` span, where every other `gravsearch.*`
   descriptor and every TraceQL recipe lives: `gravsearch.lucene_scope.source` (`none`, `limit_to_project`,
   `inferred`, `both`) and `gravsearch.lucene_scope.graph_count` (int, set only when scoped, so 0 means an empty
   scope). Not on the spanmetrics dimension list. `/v2/search` and `/v2/searchbylabel` have no tracing and get none.
7. **DEV-8169**: `InferringGravsearchTypeInspector` only collects `rdf:type` objects that pass `isKnoraEntityIri`
   into `knoraClassIris`, so a class IRI of another host or namespace is never looked up and never rejected. With
   `matchFulltext` / `matchLabel` typing the resource variable, the query passes and matches nothing. Fix, in
   `makeUsageIndex` where every `rdf:type` statement is seen: an `rdf:type` object IRI that is not
   `isKnoraEntityIri`, not in `GravsearchValueTypeIris` (the simple schema's `xsd:` value types) and not a
   type-annotation object is a `GravsearchException` (400) naming the IRI; when the IRI has the shape of a DSP
   ontology IRI with another host, the message says the ontology belongs to another server.
8. **DEV-7913**: `PrequeryPatternOrdering.partition` always emits blocks (OPTIONAL, UNION, MINUS) after the units,
   so a UNION whose every branch contains a T1 Lucene unit follows the T6 `attachedToProject` statement and
   Fuseki runs the UNION once per project resource. Fix: such a UNION becomes a unit of tier T1, so it leads its
   group. Its branches are ordered first (as `recurseBlock` does with the outer bound variables), the unit key is
   taken from the ordered form, and the variables it binds for later units are the intersection of its branches'
   (the union of them still decides connectivity). OPTIONAL and MINUS are never promoted: moving them is not a
   join-commutative reorder.

## Alternative Approaches Considered

- **`limitToProject` with several projects (API change).** Cheaper to build, but every client has to learn and send
  it, and dsp-app's generated client changes. Kept out of scope (DEV-8172); add it only if someone needs project
  scoping without naming classes.
- **`VALUES ?g { <g1> <g2> } GRAPH ?g { lookup }` for several graphs.** Measured as fast as the UNION form on stage,
  but it binds a new variable and puts a VALUES barrier next to the lookup, which the ordering pass treats as a
  separate unit. The UNION form keeps the lookup one opaque `GraphPattern`.
- **Fix DEV-7913 by emitting `attachedToProject` after the UNION.** Narrower, but leaves the same mis-ordering for
  any T6/T7 unit before a Lucene UNION. Promoting the UNION to a T1 unit fixes the cause.

## Technical Considerations

- **Main resource variable**: `GravsearchQueryChecker.mainResourceVariable(constructClause)`; the derivation needs
  the CONSTRUCT clause or the variable passed in.
- **Class resolution**: class IRIs in the WHERE are external (v2) SmartIris; convert with `toInternalSchema`, look up
  the defining ontology in `OntologyCacheData.classDefinedInOntology`, its `ReadOntologyV2.projectIri`, and skip
  built-in (`isKnoraBuiltInDefinitionIri`) and shared (`isKnoraSharedDefinitionIri`) ontologies. Project to graph via
  `ProjectDataGraphs.dataGraphOf`. A class the cache does not know never yields a scope (after phase 6 it is
  rejected before this point anyway).
- **Order of stages**: derive the scope from `whereClauseWithoutAnnotations` (plain `?r a <C>` survives
  `removeTypeAnnotations`; `knora-api:Resource` annotations do not), before `OntologyInferencer` turns a class into
  a `VALUES ?resTypes` of subclasses.
- **What scoping reaches** is unchanged: `matchFulltext` / `matchLabel` on the main resource and `matchText` /
  `matchTextInStandoff` on values in `LuceneScope.mainResourceAnchoredValues`. Lookups on linked resources and the
  list-node branch stay unscoped, because links may cross projects. `attachedToProject` stays for `limitToProject`.
- **Interaction with `limitToProject`**: it already limits class inference to the project's ontologies
  (`getProjectOntologies`); the intersection rule is consistent with that.
- **Golden churn**: with inference automatic, existing prequery goldens whose main resource is typed with a project
  class and that use a Lucene function gain a `GRAPH` wrap. Every changed golden must differ only by that wrap.
- **Conventions**: SPARQL only via `sparql"..."` or the existing AST; no fully qualified class names (imports);
  typed IRIs per `docs/development/iri-handling.md`; no "Knora" in prose.
- **Every Gravsearch prequery goes through `executePrequery`** (`//tools/lint:gravsearch_prequery_seam`); the
  empty-scope short-circuit returns before it, it does not bypass it with another triplestore call.

## Implementation Phases

Mid-run checks are targeted (`just test-unit`, `just test-gravsearch-prequery`, single test-it specs via
`bazel test //modules/test-it:test --test_filter='.*<Spec>.*'`, `just check`). The full `just test-it` and
`just test-e2e` suites (Docker: check the container runtime first) run once in the final review; E2E specs written in
a phase are compiled in that phase (`bazel build //modules/test-e2e:test`).

<!-- markdownlint-disable-next-line MD001 -->
#### Phase 1: Graph scope over a set of data graphs

Commit: `refactor(search): let the Lucene graph scope hold several data graphs (DEV-8172)`. No behaviour change.

- [x] Inventory every use of the graph scope before changing it:
  `grep -rn "GraphPattern(\|: GraphPattern\|LuceneScope(\|dataGraph" modules/` over main and test code
  (known sites include `LuceneScope.scala`, `GravsearchQueryChecker.containsMainResourceStatement`,
  `PrequeryPatternOrdering` `partition` / `vars` / `containsLucene`, `GravsearchInferencePipelineTestSupport`'s shape
  summary, `GraphPatternSpec`); every hit is either changed in this phase or confirmed unaffected
- [x] A small graph-set value (non-empty, held in a canonical order sorted by IRI) used by every site below, so
  rendering, golden text, probe SPARQL and the breadth cache key do not depend on construction order
- [x] `LuceneScope` holds the graph set instead of one `InternalIri`
- [x] `resourceDataGraph` / `valueDataGraph` in `AbstractPrequeryGenerator` and `MatchFulltextLookup` carry the set
- [x] `GraphPattern` holds the graph set (keeping the existing `text:query`-only `require`): one graph renders
  byte-identically to today, several render as a UNION of `GRAPH` blocks around the same statement;
  `GraphPattern.scoped` takes the optional set
- [x] `PrequeryPatternOrdering` (tier T1, `unitKey`, `vars`, `containsLucene`), `QueryTraverser`,
  `GravsearchTypeInspectionUtil`, `GravsearchQueryChecker` and `LuceneScope.mainResourceAnchoredValues` treat a
  multi-graph `GraphPattern` exactly like a single-graph one
- [x] `SearchFulltextQuery.luceneLookupClause` (shared by `build` and `buildProbe`) accepts the set and renders several
  graphs as the UNION form
- [x] `SearchQueries.labelLookupClause` accepts the set and renders several graphs as the UNION form
- [x] `FulltextBreadthGuard.guarded` takes the set; `SearchResponderV2Live.withProjectDataGraph` and all callers pass a
  one-element set where they passed one graph
- [x] `GraphPatternSpec`: a two-graph pattern renders the exact UNION SPARQL (pinned as text, since the golden harness's
  shape summary labels any `GraphPattern` "GRAPH"), and `{g1, g2}` renders identically to `{g2, g1}`
- [x] `PrequeryPatternOrderingSpec`: a two-graph `GraphPattern` orders as T1 (case fails if the pattern is classified as
  a block)
- [x] `SearchFulltextQuerySpec` golden for a two-graph scope, probe included
- [x] `SearchQueriesSpec` golden for a two-graph label lookup
- [x] `FulltextBreadthGuardSpec`: two different graph sets get different cache keys
- [x] Run `just test-gravsearch-prequery`; it passes and `git status` shows no golden file modified
- [x] Run `just test-unit`; it passes
- [x] Run `just check`; it passes
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 2: Gravsearch infers the scope from the main resource's classes

Commit: `feat(search): scope Gravsearch Lucene lookups to the projects of the main resource's classes (DEV-8172)`.

- [x] test-it spec asserting the fixture invariant the inference relies on: in the test triplestore, every resource
  whose class comes from the anything (0001) or incunabula (0803) ontology lies in that project's data graph; if it
  fails, fix the fixture
- [x] Pure rule function (e.g. `LuceneScopeInference`) over WHERE patterns, the main resource variable and a
  class-to-graph resolver, returning unscoped / graphs / empty with the lattice semantics of Proposed Solution 2, an
  exhaustive match over pattern types (no fail-open `case _`) and the `maxInferredGraphs` cap
- [x] Rule unit spec, one case per table row (top-level class, all-branch UNION, two top-level classes of different
  projects, type only inside OPTIONAL / MINUS / FILTER NOT EXISTS, built-in / shared class, `?mainRes a ?t`,
  intersection with `limitToProject`)
- [x] Rule unit spec, lattice cases: project class plus `knora-api:Resource` scopes to the class; UNION with one
  untyped branch is unscoped; nested UNION; `FILTER matchFulltext` inside a UNION branch with the type at top level;
  a variable other than the main resource typed with a project class gives no scope; more than `maxInferredGraphs`
  graphs is unscoped
- [x] Class-to-graph resolver from the ontology cache and `ProjectDataGraphs`: external to internal IRI
  (`toInternalSchema`, simple and complex schema), defining ontology (`classDefinedInOntology`), its project, skip
  built-in and shared ontologies; an unknown class yields no scope
- [x] Replace `SearchResponderV2Live.luceneScopeFor` with one derivation that combines `limitToProject` (unknown
  project contributes nothing, as today) and the inferred scope and returns the scope plus its source
- [x] `gravsearchV2` and `gravsearchCountV2` use the derivation (an empty result is handled in phase 3; until then it
  is treated as unscoped)
- [x] `GravsearchInferencePipelineTestSupport`: its private `luceneScopeFor` calls the production derivation, its
  environment type gets the resolver (ontology cache and `ProjectDataGraphs`), and `scopeLuceneToProject` is removed
  from it and from its callers in `GravsearchToPrequeryTransformerE2ESpec` and
  `GravsearchToCountPrequeryTransformerE2ESpec`
- [x] test-it prequery golden: single-class scope
- [x] test-it prequery golden: two-project type UNION (anything 0001, incunabula 0803) with `matchFulltext`
- [x] test-it prequery golden: the same with `matchLabel`
- [x] test-it prequery golden: the same with `matchText`
- [x] test-it prequery golden: `limitToProject` intersected with inferred classes
- [x] Existing test-it goldens re-generated; for every changed golden, `git diff` lines outside `GRAPH <...> {` /
  `}` wrap lines are 0
- [x] test-it equivalence spec: for every rule case, the prequery with the inferred scope and the same prequery with
  no scope return the same resource IRIs against the test triplestore (search terms that hit both projects); it
  fails if the inferred scope drops a resource
- [x] E2E (`MatchFulltextE2ESpec`): a two-project type UNION with `matchFulltext` returns resources of both projects,
  page and count agree; `bazel build //modules/test-e2e:test` compiles it
- [x] Stage replay (read-only, `dsp vre sparql query -s stage`): the emitted prequery for the two-project
  `matchFulltext` "Basel" shape, with EKWS/SVA classes and graphs substituted, answers within the Success Metrics
  target with the unscoped count
- [x] Stage replay (read-only): the same for a `matchText` "*bahn*" two-project shape (the lookup that is not wrapped
  in a subselect)
- [x] Docs: `docs/05-internals/design/api-v2/gravsearch.md` "Project Scoping": inferred scope, rule, multi-graph form
- [x] Docs: `docs/03-endpoints/api-v2/query-language.md`, near the `limitToProject` / breadth-guard text: typing the
  main resource with project classes scopes the search
- [x] Docs: dated note in `docs/adr/0012-graph-scoped-lucene-text-lookups.md` Decision 2 (a query restricted by
  project classes is project-restricted; unscoped searches stay unscoped)
- [x] Run `just test-gravsearch-prequery`; it passes
- [x] Check the container runtime (`docker info`), then run `just docker-load-test-images`
- [x] Run the new test-it specs (fixture invariant, equivalence) with `bazel test //modules/test-it:test
  --test_filter='.*<Spec>.*'`; they pass
- [x] Run `just test-unit`; it passes
- [x] Run `just check`; it passes
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 3: An empty Gravsearch scope answers without a triplestore query

Commit: `feat(search): answer a Gravsearch query with an empty Lucene scope without querying (DEV-8172)`.

- [x] Empty scope: the prequery is still generated; `gravsearchCountV2` answers count 0 and `gravsearchV2` feeds an
  empty `SparqlSelectResult` into the existing flow, without `executePrequery` or the breadth probe
- [x] Unit test in `SearchResponderV2LiveSpec` with a triplestore stub that fails the test on any call: empty-scope
  count and page answer 0 / no resources with the normal response shape (probe included in "any call")
- [x] Test: an empty-scope query with an invalid `matchFulltext` term (shorter than the minimum
  length; `matchText` has none) still answers 400
- [x] Docs: empty scope in the `docs/05-internals/design/api-v2/gravsearch.md` "Project Scoping" section
- [x] Run `just test-unit`; it passes
- [x] Run `just check`; it passes
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 4: Trace the Lucene scope of a Gravsearch query

Commit: `feat(search): record the Lucene scope of a Gravsearch query on its trace (DEV-8172)`.

- [x] `setLuceneScopeOnRoot` next to `setProjectsOnRoot` sets `gravsearch.lucene_scope.source` (`none` /
  `limit_to_project` / `inferred` / `both`) on the root `gravsearch` span, page and count paths
- [x] The same helper sets `gravsearch.lucene_scope.graph_count` (int) only when scoped, so 0 means an empty scope;
  bounded by `maxInferredGraphs`, kept off the spanmetrics dimension list
- [x] `SearchResponderV2GravsearchSpanE2ESpec`: both attributes for an inferred two-graph query
- [x] `SearchResponderV2GravsearchSpanE2ESpec`: an empty-scope query has `graph_count = 0`, no
  `gravsearch.prequery.execute` span, status OK and no `exit_reason`
- [x] Docs: `docs/observability/gravsearch-trace-runbook.md` §4 root-span attribute rows for both attributes
- [x] Docs: `docs/observability/gravsearch-trace-runbook.md` §7 "empty Lucene scope" topology row and its tell-tale
- [x] Docs: `docs/observability/traceql-recipes.md` recipe for slow inferred-scope queries
- [x] Check the container runtime (`docker info`), then run `just docker-load-test-images`
- [x] Run `bazel test //modules/test-it:test_gravsearch_span`; it passes
- [x] Run `just test-unit`; it passes
- [x] Run `just check`; it passes
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 5: `/v2/search` and `/v2/searchbylabel` infer the scope from `limitToResourceClass`

Commit: `feat(search): scope /v2/search and /v2/searchbylabel to the project of limitToResourceClass (DEV-8172)`.
These paths have no tracing today and get none here.

- [x] One helper next to `withProjectDataGraph` that combines `limitToProject` and the project of
  `limitToResourceClass` (converted to the internal schema, resolved with the phase 2 resolver) into unscoped /
  graphs / empty; an unknown or built-in / shared class stays unscoped (today's behaviour); `limitToStandoffClass`
  is unaffected
- [x] `fulltextSearchV2` and `fulltextSearchCountV2` use it; empty answers 0 / no resources without a query or probe;
  the probe uses the same scope
- [x] Both `searchbylabel` paths (page and count) use it; empty answers 0 / no resources without a query
- [x] `SearchFulltextQuerySpec`: a project class scopes the query and the probe to the same graph
- [x] `SearchQueriesSpec`: a project class scopes the label lookup to its graph
- [x] Unit test: a built-in class stays unscoped
- [x] Unit test with a failing triplestore stub: a class of project B with `limitToProject` A answers 0 for search,
  search count, label search and label count
- [x] E2E (`SearchEndpointsGetSearchE2ESpec`): `/v2/search` with `limitToResourceClass` of a project class returns the
  same resources and count as an unscoped comparison; `bazel build //modules/test-e2e:test` compiles it (the label
  path is covered by unit tests only)
- [x] Docs: `docs/03-endpoints/api-v2/reading-and-searching-resources.md`, `limitToResourceClass` section
- [x] Run `just test-unit`; it passes
- [x] Run `just check`; it passes
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 6: Reject class IRIs that are not classes of this server (DEV-8169)

Commit: `fix(search): reject a Gravsearch class that is not a class of this server (DEV-8169)`.

- [x] Regression test first, failing on the current code, in the type inspector's unit spec where it can express it
  (otherwise `SearchEndpointsPostGravsearchE2ESpec`): `?mainRes a <class of another host's ontology>` with
  `matchFulltext` is a `GravsearchException` naming the class
- [x] Regression test: a made-up namespace class with `matchLabel` is a `GravsearchException` naming the class
- [x] The silent drop of a non-DSP `rdf:type` object in `InferringGravsearchTypeInspector` becomes a
  `GravsearchException` (400) naming the IRI, for an object IRI that is not `isKnoraEntityIri` and not in
  `GravsearchValueTypeIris`
- [x] A DSP-shaped ontology IRI of another host gets a message saying the ontology belongs to another server
- [x] Tests that stay green: `?x a xsd:decimal` in the simple schema; `?x a knora-api:Resource`; a typo in a known
  ontology still gives the 404 "entities were not found"
- [x] Before rejecting, grep the Gravsearch test queries (`modules/test-it`, `modules/test-e2e`) for `rdf:type`
  objects in `rdf:`, `rdfs:` or `owl:`; if any legitimate one exists, exempt it explicitly and test it
- [x] No phase 2 golden changes (`git status` clean after `just test-gravsearch-prequery`)
- [x] Docs: a sentence in `docs/03-endpoints/api-v2/query-language.md` that class IRIs must use this server's ontology
  IRIs (they contain the host), with the error a client gets otherwise
- [x] Run `just test-unit`; it passes
- [x] Run `just check`; it passes
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 7: A UNION of Lucene-anchored branches leads its group (DEV-7913)

Commit: `perf(search): let a UNION of Lucene-anchored branches lead the prequery group (DEV-7913)`.

- [x] `PrequeryPatternOrderingSpec` case first, failing on the current ordering: a group with `?mainRes
  attachedToProject <p>` and a UNION whose every branch contains a (scoped) `text:query` unit; expected order puts
  the UNION first
- [x] `PrequeryPatternOrdering`: eligibility (every branch's units contain a T1 unit) decided before `partition`
  buckets the UNION; an eligible UNION is a T1 unit, any other UNION stays a block; OPTIONAL and MINUS never promoted
  (stated in the scaladoc)
- [x] A promoted UNION's branches are ordered first with the outer bound variables, and its `unitKey` tie-break uses the
  ordered form, so the permutation-invariance spec holds
- [x] A promoted UNION adds the intersection of its branches' variables to the bound set; the union of them decides
  connectivity
- [x] `PrequeryPatternOrderingSpec`: a VALUES on a variable used in a promoted UNION is placed before the UNION
- [x] `PrequeryPatternOrderingSpec`: a UNION with one branch without a Lucene unit stays a block after the units
- [x] Tier table in the `PrequeryPatternOrdering` scaladoc updated
- [x] Tier table in `docs/05-internals/design/api-v2/gravsearch.md` updated
- [x] test-it golden for the DEV-7913 shape (UNION of `matchText` branches with `limitToProject`)
- [x] Existing test-it goldens re-generated; every changed golden only moves an eligible UNION ahead of other units
  and starts each of its branches from its Lucene lookup (checked file by file against the eligibility rule)
- [x] Stage replay (read-only): the emitted prequery for the DEV-7913 query answers within the Success Metrics target
- [x] Run `just test-gravsearch-prequery`; it passes
- [x] Run `just test-unit`; it passes
- [x] Run `just check`; it passes
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

## Human Actions

| Id | Action | Who | When | Why not the agent |
| --- | --- | --- | --- | --- |
| H1 | After the release reaches stage: run the EKWS + SVA "Basel" type-UNION query and the DEV-7913 query against the stage API, compare with Success Metrics | Balduin | after ship | Needs the merged PR deployed; deploy is the owner's call |

## Acceptance Criteria

- [ ] Gravsearch: a main resource typed with project classes scopes the Lucene lookup to those projects' data graphs
  per the rule table; untyped, built-in- or shared-typed queries keep today's unscoped lookup
- [ ] `limitToProject` and the inferred scope intersect; an empty intersection answers 0 without a triplestore query
- [ ] `/v2/search`, `/v2/search/count` and `/v2/searchbylabel` (page and count) scope by `limitToResourceClass` the
  same way
- [ ] The breadth guard probes the same graph set as the query it guards
- [ ] Unit spec of the rule with one case per table row; test-it goldens for the scoped shapes; equivalence spec
  (scoped == unscoped results) for every rule case
- [ ] Span attributes `gravsearch.lucene_scope.source` and `gravsearch.lucene_scope.graph_count` on the root
  `gravsearch` span; runbook and TraceQL recipes updated
- [ ] DEV-8169: a class IRI that is not a class of this server gives a 400 naming it, with and without
  `matchFulltext` / `matchLabel`
- [ ] DEV-7913: the UNION-of-`matchText` query with `limitToProject` emits the UNION before `attachedToProject`
- [ ] Docs updated (Gravsearch design, query language, ADR 0012 note, reading-and-searching)
- [ ] Final review: `just test-unit`, `just test-gravsearch-prequery`, `just test-it`, `just test-e2e` and
  `just check` pass

## Dependencies & Risks

- Relies on the one-graph-per-project invariant (ADR 0012) and on no project-class resource living outside its
  project; the API enforces both and migrations must keep them. Already relied on by `limitToProject` scoping.
- The test Fuseki must index the graph field (`text:graphField "graph"` in `dsp-repo.ttl`); without it a scoped
  lookup returns 0 and the equivalence spec catches it.
- Golden churn in phases 2 and 7 hides a wrong change in a large diff: every changed golden must be explained by the
  phase's rule.
- DEV-8169's fix turns some 200/0 answers into 400s for clients that send a wrong host's ontology IRI. That is the
  intent; mention it in the PR body.

## Risk Analysis & Mitigation

| Risk | Likelihood | Impact | Mitigation |
| --- | --- | --- | --- |
| The rule scopes a shape where a matching resource lies outside the inferred graphs (lost results) | L | H | Exhaustive pattern match, unscoped default for unnamed shapes, equivalence spec per rule case |
| Multi-graph UNION form slower than expected for `matchText` (not wrapped in a subselect) | L | M | Stage replay in phase 2 before merge |
| T1 promotion of a UNION creates a cartesian product in some existing shape | M | M | Promotion only when every branch is T1-led; golden diffs reviewed; `PrequeryPatternOrderingSpec` permutations |
| DEV-8169 rejection breaks a legitimate query typing with a non-DSP class | L | M | `xsd:` value types and annotation objects exempt; existing Gravsearch suites must stay green |
| Empty-scope short-circuit hides a 400 the generator would raise | L | M | Prequery still generated; explicit test with an invalid `matchFulltext` term |

## Success Metrics

Baselines (2026-12-03, v41.1.0):

- "Basel", `matchFulltext` over EKWS + SVA type UNION: unscoped 12.5 s stage / 21–28 s prod; raw SPARQL scoped to
  both graphs 0.5 s on stage, count 1,576. Target after the change: under 1.5 s on stage, count 1,576.
- `*bahn*`, same shape: 1.0 s, count 1,455; must not get slower.
- DEV-7913 query (`*farb*`, UNION of `matchText` branches, `limitToProject` EKWS): over 90 s as emitted; with the
  restriction after the UNION 0.46 s. Target: under 1.5 s.

## References

- Lucene scope: `modules/webapi/src/main/scala/org/knora/webapi/messages/util/search/gravsearch/prequery/LuceneScope.scala`
- Lookup generation: `.../gravsearch/prequery/AbstractPrequeryGenerator.scala` (`lucenePattern`, `resourceDataGraph`,
  `matchFulltextExpansion`)
- `GraphPattern.scoped`: `modules/webapi/src/main/scala/org/knora/webapi/messages/util/search/SparqlQuery.scala`
- Scope derivation and fulltext paths: `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/SearchResponderV2.scala`
  (`SearchResponderV2Live.luceneScopeFor`, `withProjectDataGraph`, `executePrequery`, `stageSpan`)
- `/v2/search` SPARQL: `modules/webapi/src/main/scala/org/knora/webapi/slice/search/repo/SearchFulltextQuery.scala`;
  breadth guard: `.../slice/search/FulltextBreadthGuard.scala`
- Ordering: `.../gravsearch/transformers/PrequeryPatternOrdering.scala`; restriction: `SelectTransformer.limitToProjectPattern`
- DEV-8169: `.../gravsearch/types/InferringGravsearchTypeInspector.scala` (`knoraClassIris`, `isKnoraEntityIri`)
- Class inference: `.../gravsearch/transformers/OntologyInferencer.scala`; cache: `OntologyCacheData`
- Golden harness: `modules/test-it/src/test/.../GravsearchInferencePipelineTestSupport.scala`; prequery goldens:
  `just test-gravsearch-prequery`
- ADR: `docs/adr/0012-graph-scoped-lucene-text-lookups.md`; observability: `docs/observability/instrumentation-recipe.md`
- Learnings: `dasch-specs/learnings/configuration-errors/union-default-graph-differs-across-environments.md`,
  `dasch-specs/learnings/best-practices/test-fixture-isolation-shared-data-scope.md`
