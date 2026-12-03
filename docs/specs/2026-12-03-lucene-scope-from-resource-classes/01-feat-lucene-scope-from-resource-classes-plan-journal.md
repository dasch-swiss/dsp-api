---
plan: docs/specs/2026-12-03-lucene-scope-from-resource-classes/01-feat-lucene-scope-from-resource-classes-plan.md
target_repo: /Users/balduinlandolt/Documents/GitHub/dasch-swiss/dsp-api/.claude/worktrees/ekws-query
base_commit: 755cad102164987fc19a5f020b753b8057cd8c3e
branch: feature/dev-8172-lucene-scope-from-resource-classes
started: 2026-12-03
problem: >
  A full-text Gravsearch query whose main resource is typed with classes of two projects (ekws.ch: EKWS 0812 and
  SVA 082A) runs its Lucene lookup unscoped, because limitToProject takes one project: Jena returns every project's
  hits and the type join discards almost all of them (12.5 s on stage, 21-28 s on prod, against 0.5 s scoped to the
  two data graphs with an identical count). The lookup should be scoped to the data graphs of the projects the
  query's resource classes belong to, without changing results; the same PR fixes DEV-8169 (foreign class IRIs
  answer 200 with 0 results) and DEV-7913 (a Lucene UNION after attachedToProject times out).
status: complete
autonomy: decide
---

# Execution Journal: 01-feat-lucene-scope-from-resource-classes-plan

## Repos

| repo    | base_commit | branch                                                  | merge_strategy | status      | pr                                                   |
|---------|-------------|---------------------------------------------------------|----------------|-------------|------------------------------------------------------|
| dsp-api | 755cad1021  | feature/dev-8172-lucene-scope-from-resource-classes     | rebase         | shipped     | <https://github.com/dasch-swiss/dsp-api/pull/4501>   |

## Phases

| phase | status      | phase_base         | review_fix_rounds |
|-------|-------------|--------------------|-------------------|
| 1     | reviewed    | dsp-api@3a9487c900 | 1                 |
| 2     | reviewed    | dsp-api@43ef77d1d9 | 2                 |
| 3     | reviewed    | dsp-api@d79778953b | 2                 |
| 4     | reviewed    | dsp-api@ac6b6a69cf | 1                 |
| 5     | reviewed    | dsp-api@b17aa75168 | 2                 |
| 6     | reviewed    | dsp-api@bf5031c56c | 1                 |
| 7     | reviewed    | dsp-api@0840f02705 | 1                 |

## Archived phases

- Phase 1: 2 chunks, ids 1.1 to 1.2, highest number 1.2, in 01-feat-lucene-scope-from-resource-classes-plan-journal-archive.md
- Phase 2: 11 chunks, ids 2.1 to 2-review-2, highest number 2.9, in 01-feat-lucene-scope-from-resource-classes-plan-journal-archive.md
- Phase 3: 3 chunks, ids 3.1 to 3-review-2, highest number 3.1, in 01-feat-lucene-scope-from-resource-classes-plan-journal-archive.md
- Phase 4: 2 chunks, ids 4.1 to 4-review-1, highest number 4.1, in 01-feat-lucene-scope-from-resource-classes-plan-journal-archive.md
- Phase 5: 3 chunks, ids 5.1 to 5-review-2, highest number 5.1, in 01-feat-lucene-scope-from-resource-classes-plan-journal-archive.md
- Phase 6: 2 chunks, ids 6.1 to 6-review-1, highest number 6.1, in 01-feat-lucene-scope-from-resource-classes-plan-journal-archive.md
- Phase 7: 4 chunks, ids 7.1 to 7-review-1, highest number 7.3, in 01-feat-lucene-scope-from-resource-classes-plan-journal-archive.md

## Chunk queue

| id | repo | files | depends_on | checkboxes | acceptance | context | replaces |
| --- | --- | --- | --- | --- | --- | --- | --- |

## Chunks

| id | repo | status | commit(s) | summary | blocker |
| --- | --- | --- | --- | --- | --- |
| final-1.1 | dsp-api | done | 71e7bd49c | DEV-8169 rejection narrowed: a non-DSP `rdf:type` object is a 400 only when no cached class has it as a base class (foaf:Person passes again; foaf E2E tests green); query-language.md sentence updated; inspector spec gains a foaf case | — |
| final-1.2 | dsp-api | done | 0eb7910fd | Lucene UNION promoted only when every variable it shares with an OPTIONAL/MINUS of its group is bound by a statement of the group; spec cases for both sides; Scaladoc tier table + gravsearch.md; goldens unchanged | — |
| final-1.3 | dsp-api | done | b3c2f243b | MatchFulltextE2ESpec cross-project halves query 0803's graph via a `knora-api:Resource` query (no empty-scope short-circuit); runbook: empty-scope count query has three stages. Fixup of c9473e015, where the short-circuit lands | — |
| final-1.4 | dsp-api | done | 2571a68fa, 046f0c1f6, 342aad7a2 | Stale wording: `luceneScope` Scaladoc (fixup of fcd8d2279, the commit that makes classes a source), `dataGraphs` Scaladoc in SearchFulltextQuery/SearchQueries (fixup of 6f7d7bf06), ADR-0012 "Relates to" DEV-8172 + CONTEXT.md full-text retrieval (fixup of 549db4d10) | — |
| final-1.5 | dsp-api | done | d3dca8278, 5c82b368b | Re-review fix round (consistency Warning): tier table / `order()` Scaladoc say "promotable Lucene UNION"; shared-variable rule names what binds (top-level statement, bare or in GRAPH) in Scaladoc and gravsearch.md; `checkOtherClassIris` simplified; @param alignment | — |
| review-1.1 | dsp-api | done | a04f0e172, 8ead06772 | PR #4501 review: a promoted Lucene UNION binds only variables every branch binds outside OPTIONAL/MINUS/FILTER (statements, GRAPH, BIND, nested groups/UNIONs); new PrequeryPatternOrderingSpec case, fails without the fix; prequery goldens unchanged; over-long Scaladoc line reflowed | — |
| review-1.2 | dsp-api | done | a3e52553d | SearchResponderV2LiveSpec class-scope tests pin the sent SPARQL with GoldenTest (full-text: distinct queries sorted, the probe races); `contains(GRAPH …)` checks dropped | — |
| review-1.3 | dsp-api | done | bb94a2c16, c9939c030 | `attachedToProject` kept only with `limitToProject`: LuceneScope / AbstractPrequeryGenerator Scaladocs, gravsearch.md Project Scoping; ADR-0012 consequences bullet without "since DEV-8172"; two paragraphs reflowed | — |
| review-1.4 | dsp-api | done | 33529d776, 8fb4115d0, 7bba7d56a, 1b2a3d904 | Docs/comments: bound-set step names the Lucene UNION exception; DEV-7913 prefixes dropped (gravsearch.md, test comments); unknown class is a 400 from type inspection, foreign base class yields no scope; runbook client-rejection row (GravsearchException = ERROR type_inspection span) and `source = none` cases; E2E comment reworded | — |

## Deferrals

- Phase 1: ARCH-MAP.md webapi-search does not list `DataGraphs` (dune review DUNE-001, Warning). ARCH-MAP.md is owned by
  `/dune:dune-map`, which an executor does not run; refresh it (Key entities + "scope is DataGraphs, built from the
  port's result") with `/dune:dune-map update` before ship, ideally after Phase 2 builds multi-graph sets.
- Phase 5: scope (Warning): the full-text query builders (`SearchFulltextQuery.build` / `buildProbe`,
  `SearchQueries.*`) take a raw `Option[DataGraphs]`, so a new route that builds them directly can skip the class scope
  without a failing test (dune DUNE-001). Fix would be an opaque scope type only `withSearchScope` constructs: new
  structure beyond the plan; for the final review.
- Phase 6: ARCH-MAP.md webapi-search gains no rule for the new rejection (dune DUNE-001, Warning): an `rdf:type` object
  that is neither a Knora entity IRI nor in `GravsearchAnnotationTypeIris` is a 400 (`GravsearchTypeInspectionRunnerSpec`).
  Fold it into the Phase 1 `/dune:dune-map update` before ship.
- Phase 7: ARCH-MAP.md fingerprint/prose for the component holding `PrequeryPatternOrdering` is stale (dune DUNE-001,
  Warning): a Lucene `UNION` is now a T1 unit. Fold it into the same `/dune:dune-map update` before ship.

## Deviations

- Phase 1: provisional: the graph-set value is `org.knora.webapi.slice.search.DataGraphs` (NonEmptyChunk, built with
  `DataGraphs(first, rest*)`, validated as sparql-builder Iris on construction) with one shared `scope(lookup)` renderer
  for the two `sparql"..."` queries; alternatives set aside: a `SortedSet` wrapper, or keeping per-query rendering in
  SearchFulltextQuery and SearchQueries; why: one renderer keeps page, count, probe and label lookups in step, and the
  smallest constructor covers Phase 1's one-graph and test callers. Helpers renamed `resourceDataGraphs` /
  `valueDataGraphs`. Commit 998aab025.
- Phase 3: provisional: the 400 test uses a too-short `matchFulltext` term, not `matchText` as the plan's checkbox says:
  `matchText` has no minimum length, only `matchFulltext` checks it during generation; alternative set aside: adding a
  length check to `matchText` (a behaviour change beyond the plan). Commit c9473e015.

- Phase 5: provisional: the checkboxes for `SearchFulltextQuerySpec` (query and probe in one graph) and `SearchQueriesSpec`
  (label lookup scoped) are tested in `SearchResponderV2LiveSpec` instead, against the live responder with a recording
  store and probe: the two query builders take the graphs from their caller and already have scoped-query tests, so
  the behaviour to pin is that a class resolves to its project's graph and both query and probe receive it;
  alternative set aside: another scoped-builder test in each spec, which would not exercise the class resolution.
  Commit 6f7d7bf06.
- Phase 5: provisional: the helper is `SearchResponderV2Live.withSearchScope`, which replaces `withProjectDataGraph` and
  intersects through `LuceneScopeInference.combine` (as Gravsearch does), keeping the routes' own rule that an unknown
  `limitToProject` answers empty; alternative set aside: a separate hand-written intersection beside the old helper
  (the first commit; review found two entry points and two rules). Commits 6f7d7bf06, 5a52caae1.

- Phase 7: provisional: the plan's checkbox says every changed golden "only moves an eligible UNION ahead of other
  units"; `reorderWithUnion` also reorders statements inside the UNION's branches, because the plan's own seed rule
  orders a promoted UNION's branches with the group's outer bound set (empty here) instead of the bound set after the
  units. Alternative set aside: seed the branches with the units' variables, which contradicts "outer bound variables"
  and the UNION leading. Each branch now starts from its Lucene lookup. Commit 6d4b4620b.

- Final review: provisional: the Phase 6 rejection is narrowed to non-DSP `rdf:type` objects that no class in the
  ontology cache has as a (transitive) base class (`classToSubclassLookup`), checked once per query in
  `checkOtherClassIris`. Decided: every such object is a 400. Committed: foaf:Person and any other external base class
  of a project class is accepted again (as before Phase 6); a DSP-shaped IRI of another host and a made-up namespace
  stay 400, so no Phase 6 test changed. Reason: the foaf E2E tests failed (documented feature). Alternative set aside:
  rejecting only DSP-shaped ontology IRIs of another host, which would let a made-up class answer 0 hits silently again.
  Commit 71e7bd49c.

## Side findings

- Final review round 1: re-review (consistency, scala-zio, reference; sonnet) suggestions not taken: a spec case pinning
  that a variable bound only by a subquery keeps a Lucene UNION a block; typing `checkOtherClassIris` as
  `IO[GravsearchException, Unit]`; injecting `OntologyCache` instead of reaching through `OntologyCacheHelpers`. Scala
  Warning refuted: "negative test and E2E foaf check missing" (the other-host and made-up-namespace inspector tests
  cover rejection; both foaf E2E tests pass, 175/175 in the four affected specs). `classToSubclassLookup` also holds
  external bases such as owl:Thing if a project class names one; accepting those matches `OntologyInferencer`.
  The MatchFulltextE2ESpec cross-project halves now run a real 0803-scoped lookup, but if Gravsearch still
  emits `attachedToProject` with limitToProject (the spec's own comment says so; not re-checked), that join gives 0
  even unscoped; the GET /v2/search/count test remains the scoping check.
- Phase 7: review findings not fixed. Performance (Warning, unmeasured): a Lucene UNION with a broad term now leads a
  selective T2/T3 anchor too (like a bare `text:query` already does), N branches at a time; the decided rule makes every
  Lucene UNION T1, so a narrower tier is the owner's call, worth a stage measurement first. Scala (Warning, refuted as a
  defect): `bindsVars` uses `vars`, which also counts FILTER/FNE/OPTIONAL variables and a nested union's union of
  branches; every other unit's `varsOf` uses the same `vars`, and the result only steers the ordering heuristic.
  Scala: branches seeded with `bound0`, not the bound set at emission (the plan's seed; a second T1 unit emitted earlier
  is not seen). Consistency: gravsearch.md "The UNION stays one unit" refers to the multi-graph `GraphPattern`, which is
  still opaque (refuted). Suggestions not taken: drop `bindsVars` for a match in `loop`, `reduceOption`, more
  permutation/competing-T1 cases, dead `else 7` in `tierNum`, shorter spec header, dropping the Shape golden.
- Phase 7: stage replay (dsp-cli, read-only), the golden `matchTextUnionLimitedToProject` with EKWS IRIs: UNION of
  `matchText("*farb*")` branches on `ekws:hasDescription` / `ekws:hasKeywords`, each scoped to the EKWS graph, with
  `attachedToProject` EKWS. As emitted now (UNION first): count 0.81-1.00 s (3 runs), page 0.83-0.84 s, count 108.
  The order emitted before (attachedToProject first): timed out at 120 s. Target < 1.5 s met. The original DEV-7913
  query's properties were not at hand; the two text properties are an approximation of its shape.
- Phase 7: golden `reorderWithUnion` changes beyond the UNION's position: its branches are now ordered with the group's
  outer bound set (empty) instead of the bound set after the units, as the plan's seed rule says, so each branch starts
  from its Lucene lookup, then the link statement, then the integer checks. The UNION's position is the only top-level
  change (Shape golden). No other prequery or count golden changed.
- Phase 3: review suggestions not taken: a shared recording `TriplestoreService` fake in test support instead of the
  spec's 16-method `RefusingStore` (dune DUNE-003, simplicity; the in-memory store is a final case class, so a decorator
  would list every method too); `rawQuery` dies rather than fails in that stub (its error type is
  `SparqlPassthroughException`); ADR 0012's Decision 2 note does not mention the empty-scope short-circuit
  (consistency; an ADR edit is the owner's: proposed sentence "Restrictions that contradict each other answer without a
  triplestore query."); the 400 for a too-short term is from `GravsearchException`, not checked end to end over HTTP here.
- Phase 3: round-2 re-review findings left after the cap (no re-review ran on bcb32afb7): `Derived.matchesNothing` is public
  and `luceneScope` still maps Empty to `None` (dune DUNE-002 residual, Warning; judged refuted: every prequery runs
  through `executePrequery`, which now requires the `Derived` and the empty answer, and the seam lint enforces that);
  `zeroCount` hard-codes the count column name `count` that the count generator also defines (dune DUNE-003); the
  `five/six` topology count lives in the section anchor, so a new topology means another link sweep (simplicity); a
  `traceql-recipes.md` pointer that the prequery event is absent for an empty scope (consistency).
- Phase 1: review suggestions left for Phase 2, where multi-graph sets get real callers: a `docs/contexts/search/CONTEXT.md`
  term for the scope set (distinct from the one-graph `ProjectDataGraphs` port), one helper turning the port's result
  into `DataGraphs` (today wrapped at two sites in `SearchResponderV2Live`), an ADR 0012 note on the UNION rendering
  and per-graph hit limit, and two-graph cases for `LuceneScope.mainResourceAnchoredValues` / `GravsearchQueryChecker`
  (both match `GraphPattern(_, statement)` and ignore the graphs today).
- Phase 1: refuted/not fixed: switch `DataGraphs` to `from: Either` (scala-zio Warning) — graphs come only from the
  project port, construction threw before too (in `GraphPattern`), so the doc now states it throws; removing tests
  judged redundant (simplicity Suggestion) — kept, they pin distinct call sites.
- Phase 2: stage replay (read-only, 2026-12-03, EKWS/SVA classes and graphs substituted into the emitted count prequery):
  the multi-graph UNION costs a wildcard `matchText` with a two-project scope about 0.15 s (`*bahn*` on `hasTitle`:
  ~0.8 s scoped vs ~0.65 s unscoped, both 1,279), while `matchText` "Basel" drops from 2.5-4.9 s to 0.3 s (both 285)
  and `matchFulltext` "Basel" from 12.3 s to 0.6-0.8 s (both 1,576). `*bahn*` `matchFulltext` is unchanged (0.9 s,
  1,455). Within the targets; worth a look in the final review if wildcard `matchText` matters.
- Phase 2: the MatchFulltextE2ESpec cross-project fixture puts an `anything:Thing` in incunabula's data graph, which breaks
  the invariant the inferred scope relies on. It is only reached through a linked-resource lookup, which stays unscoped,
  so no test changes; a main-resource query on it would now miss it. The v2 create path rejects it
  (`CreateResourceV2Handler`: a class of another project's non-shared ontology); other write paths (bulk import,
  migrations) not checked.
- Phase 2: an OPTIONAL-only project class still narrows `knora-api:Resource` inference to that ontology's classes
  (`getOntologiesRelevantForInference`), so such a query finds only that project's resources; pre-existing, noted in
  LuceneScopeEquivalenceSpec.
- Phase 2: review suggestions not taken: `Source` has no reader yet (dune DUNE-003, scala-zio; its reader is the span
  attribute of the tracing phase, kept per plan); a failed class lookup fails the query rather than falling back to
  unscoped (scala-zio; fail-closed like the existing `limitToProject` lookup); the golden harness no longer fails when
  `limitToProject` resolves to no graph (scala-zio; the goldens pin the GRAPH wrap); `just test-gravsearch-prequery`
  does not run the equivalence and fixture specs (consistency); a type alias for `Option[Set[InternalIri]]` and two
  overlapping lattice tests (simplicity); a per-project-fixture invariant check across all test data (dune DUNE-002,
  beyond the anything/incunabula fixtures the plan names); ARCH-MAP.md lacks `LuceneScopeInference` (consistency;
  joins the Phase 1 ARCH-MAP deferral, owned by `/dune:dune-map`).
- Phase 2: round-2 re-review suggestions left after the cap: `classProjects.get(cls).flatten.flatMap(projectGraphs.get).flatten`
  reads awkwardly (simplicity); the E2E paging helper silently truncates after ten pages (consistency); the invariant
  is stated in the ADR, the CONTEXT term and two Scaladocs (simplicity would keep only the ADR).
- Phase 4: review suggestions not taken: drop the one-caller `setLuceneScopeOnRoot` trait wrapper (simplicity; kept to
  mirror `setProjectsOnRoot`); record the scope at the callers instead of in `executePrequery` (simplicity; the seam
  reaches both paths and every future prequery); an empty-scope span test on the count path (scala-zio; covered by
  `SearchResponderV2LiveSpec`); a span test for the >5-graph fallback (observability; covered by
  `LuceneScopeInferenceSpec`); a dashboard column for the new attributes (consistency). ARCH-MAP.md's `executePrequery`
  seam bullet could mention that it records the scope (dune DUNE-001): fold into the Phase 1 `/dune:dune-map update`
  deferral.
- Phase 4: re-review of 71e04d28d found no Critical or Warning. Suggestions not taken: the `limit_to_project` span test
  also asserts that no stage span carries the attribute without saying so in its title (simplicity); the runbook
  paragraph after the §4 table partly repeats the rows (simplicity); "no project class" understates the other unscoped
  causes, a UNION branch without one or a shared/unknown class (consistency).
- Phase 5: the search E2E fixture (`SearchEndpointE2ESpecHelper`) loaded books-data into `http://www.knora.org/data/0001/books`,
  not the anything project's data graph, breaking the invariant a class scope relies on; with the class limit
  `books:Book` the searchbylabel E2E cases would have found nothing. Moved to `.../0001/anything` (commit 6f7d7bf06).
  `SearchResponderV2Spec` (test-it) still loads it into `.../0001/books` but limits only by incunabula classes.
  E2E not run here (deferred to the final review), including the new class-limit comparison.
- Phase 5: review findings refuted: subclasses of a project class in another project (dune DUNE-004, scala-zio) cannot
  exist, `OntologyCache` refuses a reference to another project's non-shared ontology (now stated in the
  `withSearchScope` Scaladoc); the E2E comparison's pagination risk (scala-zio, consistency): "Ding" matches at most
  ~21 resources across the loaded fixtures, under one page, and the root user sees all of them, so page and count agree;
  the ADR line length (consistency re-review): `just check` passed, rewrapped anyway.
- Phase 5: review suggestions not taken: fold `withSearchScope` into an instance method (simplicity; the companion form
  keeps it testable without a responder); return the SPARQL ref from `refusingResponder` instead of the optional
  parameter, parameterise the near-duplicate scope tests, and a shared `reloadOntologies` val (simplicity); pin the
  exact query count in the class-scope test (it is `>= 3` because the page may re-probe); let `search` take `Scope`
  instead of `Option[DataGraphs]` (simplicity re-review); an "unknown limitToProject + project class" test and
  short-circuiting the class lookup before an unknown project (consistency re-review; the answer is empty either way,
  only a failing lookup differs); a parametrised every-entry-point test (dune DUNE-005).
- Phase 6: review findings refuted by measurement: the throw in `makeUsageIndex` is a typed `Task` failure
  (`ZIO.attempt`), mapped to 400 by `BaseEndpoints` (`oneOfVariant[GravsearchException]`); the wider rejection
  (`xsd:date`, `rdfs:`/`owl:` classes) is the decided behaviour and no Gravsearch test query uses such an object (grep of
  `modules/test-it`, `modules/test-e2e`, `modules/webapi/src/test`).
- Phase 6: review suggestions not taken: an HTTP-level 400 E2E test for an other-host class (E2E deferred to the final
  review; mapping verified by code); move the accept predicate next to `GravsearchAnnotationTypeIris` (dune DUNE-002);
  reuse StringFormatter's IRI grammar for the other-host regex (no host-agnostic parser exists; DUNE-003); point the 400
  message at the ontology metadata endpoint (DUNE-004); a `queryFor(classIri)` test helper (simplicity).

## Owner decisions

- Cap on inferred graphs (`maxInferredGraphs`): answered: 2026-12-03, 5 (was 20 provisionally); each graph
  repeats the Lucene lookup with its own hit limit.
- The other 12 provisional decisions listed in the PR body (searchbylabel scoping, DEV-8169 and DEV-7913 in this
  PR, the DEV-8169 base-class rule, empty scope for non-Lucene queries, unknown `limitToProject` per route,
  branch-internal reorder, the unmeasured broad Lucene UNION, `DataGraphs`, root-span attributes, the
  `matchFulltext` 400 test, the Phase 5 test location, books data in the anything graph): answered: 2026-12-03,
  accepted as proposed.
- Landing shape: answered: 2026-12-03, three commits (one `feat` for DEV-8172, the DEV-8169 `fix`, the DEV-7913
  `perf`) instead of one per plan phase.

## Closeout

- root_cause: a Gravsearch Lucene lookup was scoped to a project data graph only through `limitToProject`, which takes
  one project; a query typed with classes of several projects (EKWS + SVA) ran its `text:query` over every project's
  index entries and let the type join discard nearly all of them. Separately, the type inspector silently skipped
  `rdf:type` objects that were not DSP IRIs (DEV-8169), and the prequery ordering always emitted blocks after units, so
  a UNION of Lucene branches followed the `attachedToProject` statement (DEV-7913).
- investigation: stage replays showed the GRAPH-UNION form as fast as `VALUES ?g` (0.5 s vs 21 s unscoped); the 0-hit
  "regression" seen first was a host-specific ontology prefix (prod IRIs on stage), which became DEV-8169. The full E2E
  run caught that rejecting every non-DSP class broke documented `foaf` queries; the rule was narrowed to classes that
  are not a base class of a cached DSP class. The final review found that promoting a UNION ahead of OPTIONAL/MINUS is
  not a SPARQL identity when they share a variable no statement binds; a guard keeps such a UNION a block.
- solution: `DataGraphs` (a non-empty, sorted graph set) carries the scope; `LuceneScopeInference` derives it from the
  main resource's classes (intersect statements, union UNION branches, unscoped absorbs, cap 5) and combines it with
  `limitToProject`; `/v2/search` and `/v2/searchbylabel` use `withSearchScope` for `limitToResourceClass`; an empty
  scope answers 0 in the `executePrequery` seam after generation; the root span records `gravsearch.lucene_scope.*`;
  `InferringGravsearchTypeInspector` rejects foreign classes with a 400; `PrequeryPatternOrdering` promotes an eligible
  Lucene UNION to T1. Stage: "Basel" two projects 12.3 s → 0.6–0.8 s (same count); DEV-7913 shape > 120 s → 0.8–1.0 s.
- prevention: one-case-per-rule `LuceneScopeInferenceSpec`; scoped == unscoped `LuceneScopeEquivalenceSpec`; the
  fixture invariant spec (a project class's resources lie in its graph); goldens for one/two-graph and inferred scopes;
  failing-triplestore tests for the empty scope; span E2E for the attributes; ordering specs for promotion, the
  OPTIONAL/MINUS guard and the bound set. Anti-pattern: testing query placement with `contains`; use goldens.
