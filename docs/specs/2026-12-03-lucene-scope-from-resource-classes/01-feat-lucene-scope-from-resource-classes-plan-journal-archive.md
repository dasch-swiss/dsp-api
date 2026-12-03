<!-- markdownlint-disable -->
# Execution Journal Archive: 01-feat-lucene-scope-from-resource-classes-plan

## Phase 1

### Chunk queue
| id  | repo    | files | depends_on | checkboxes | acceptance | context | replaces |
|-----|---------|-------|------------|------------|------------|---------|----------|
| 1.1 | dsp-api | slice/search/DataGraphs.scala (new), messages/util/search/SparqlQuery.scala (GraphPattern), gravsearch/prequery/{LuceneScope,MatchFulltextLookup,AbstractPrequeryGenerator}.scala, transformers/PrequeryPatternOrdering.scala, GravsearchQueryChecker.scala, slice/search/{FulltextBreadthGuard,repo/SearchFulltextQuery}.scala, responders/v2/{SearchQueries,SearchResponderV2}.scala, test-it GravsearchInferencePipelineTestSupport + specs, webapi specs (GraphPattern, PrequeryPatternOrdering, SearchFulltextQuery, SearchQueries, FulltextBreadthGuard, LuceneScope, SearchResponderV2Live) | — | all Phase 1 checkboxes except "Phase review" (inventory, graph-set value, LuceneScope, resourceDataGraph/valueDataGraph, GraphPattern, ordering/traverser passes, luceneLookupClause, labelLookupClause, FulltextBreadthGuard.guarded + withProjectDataGraph, the four specs, test-gravsearch-prequery, test-unit, check) | one graph renders byte-identically (no golden changes); two graphs render the UNION form; {g1,g2} == {g2,g1}; two-graph GraphPattern orders as T1; distinct cache keys per graph set; test-unit, test-gravsearch-prequery, check green | plan § Phase 1; owner decision 2026-12-03: one commit per phase | — |

### Chunks
| id | repo | status | commit(s) | summary | blocker |
|----|------|--------|-----------|---------|---------|
| 1.1 | dsp-api | complete | 998aab025 | DataGraphs value (non-empty, distinct, IRI-sorted, validated) carried by GraphPattern, LuceneScope, MatchFulltextLookup, generator, SearchFulltextQuery, SearchQueries, breadth guard; one graph byte-identical, several render as UNION; two-graph goldens + ordering/cache-key tests; inventory: QueryTraverser, TypeInspectionUtil, QueryChecker, PatternOrdering, golden harness unaffected | none |
| 1.2 | dsp-api | complete | 689d31546 | review round 1 (fixup!): DataGraphsSpec (dedupe, sort, invalid IRI, scope vs GraphPattern agree modulo whitespace), renderers cross-referenced, scope simplified without Fragment.raw, docs: throws on construction, hit limit per graph, plural wording | none |

## Phase 2

### Chunk queue
| 2.1 | dsp-api | modules/test-it/.../gravsearch/prequery/LuceneScopeFixtureInvariantSpec.scala | — | "fixture invariant" | no anything/incunabula-class resource outside its project graph | plan Phase 2 checkbox 1 | — |
| 2.2 | dsp-api | modules/webapi/.../gravsearch/prequery/LuceneScopeInference.scala, its Spec | — | "Pure rule function", "Rule unit spec" x2 | lattice per Proposed Solution 2; exhaustive match; cap 20 | plan Proposed Solution 2; LuceneScope.scala | — |
| 2.3 | dsp-api | SearchResponderV2.scala, GravsearchInferencePipelineTestSupport.scala, both prequery E2E specs, changed goldens | 2.2 | "Class-to-graph resolver", "Replace luceneScopeFor", "gravsearchV2 and gravsearchCountV2", "GravsearchInferencePipelineTestSupport", "Existing test-it goldens re-generated" | goldens differ only by GRAPH wrap lines | SearchResponderV2.scala § SearchResponderV2Live object | — |
| 2.4 | dsp-api | GravsearchToPrequeryTransformerE2ESpec.scala + 5 new goldens | 2.3 | "test-it prequery golden" x5 | goldens show single-graph / two-graph UNION / intersection | same spec, Lucene tests | — |
| 2.5 | dsp-api | modules/test-it/.../gravsearch/prequery/LuceneScopeEquivalenceSpec.scala | 2.3 | "test-it equivalence spec" | scoped == unscoped IRIs per rule case, with GRAPH canary | GravsearchInferencePipelineTestSupport | — |
| 2.6 | dsp-api | modules/test-e2e/.../v2/MatchFulltextE2ESpec.scala | 2.3 | "E2E (MatchFulltextE2ESpec)" | both projects returned, page == count; compiles | MatchFulltextE2ESpec | — |
| 2.7 | dsp-api | none (scratchpad only) | 2.3 | "Stage replay" x2 | Basel < 1.5 s count 1,576; *bahn* <= 1.0 s count 1,455 | brief environment notes | — |
| 2.8 | dsp-api | docs/05-internals/design/api-v2/gravsearch.md, docs/03-endpoints/api-v2/query-language.md, docs/adr/0012-graph-scoped-lucene-text-lookups.md, docs/contexts/search/CONTEXT.md | 2.3 | "Docs" x3 | just check passes | Project Scoping section; ADR Decision 2 | — |
| 2.9 | dsp-api | none | 2.1-2.8 | "Run just test-gravsearch-prequery", "docker", "Run the new test-it specs", "Run just test-unit", "Run just check" | all green | — | — |

### Chunks
| 2.2 | dsp-api | done | 29876df3c | LuceneScopeInference (infer/combine/mainResourceClasses, Scope/Source/Derived) + LuceneScopeInferenceSpec; mutation canary (join->intersect) fails 5 tests | — |
| 2.1 | dsp-api | done | 477f7f1bd | LuceneScopeFixtureInvariantSpec: anything/incunabula class instances only in own data graph (holds; canary with swapped graph fails) | — |
| 2.3 | dsp-api | done | fcd8d2279 | deriveLuceneScope + classDataGraph replace luceneScopeFor; responder page/count + golden harness use it; 9 goldens re-generated, every diff line a GRAPH wrap (checked by grep); prequery specs + breadth-guard spec green | — |
| 2.4 | dsp-api | done | 233f725d5 | 5 new prequery goldens (single class; two-project UNION with matchFulltext/matchLabel/matchText; UNION x limitToProject -> anything graph only); queries shared in InferredLuceneScopeQueries | — |
| 2.5 | dsp-api | done | ea6de672d | LuceneScopeEquivalenceSpec: 8 rule cases, page IRIs + count equal scoped vs unscoped, GRAPH presence asserted; canary (scope pinned to anything graph) fails the 4 inferred cases | — |
| 2.6 | dsp-api | done | 171b74ee9 | MatchFulltextE2ESpec: Thing UNION page + matchFulltext "sind" finds 0001 and 0803 resources, all pages (as root) == count; spec compiled and whole spec run green | — |
| 2.7 | dsp-api | done | — (no repo change) | Stage replay of the emitted count prequeries, EKWS/SVA substituted: Basel matchFulltext scoped 0.6-0.8 s vs unscoped 12.3 s, both 1,576; *bahn* matchFulltext 0.9 s both, 1,455; *bahn* matchText (hasTitle) scoped ~0.8 s vs unscoped ~0.65 s, both 1,279; Basel matchText scoped 0.3 s vs 2.5-4.9 s, both 285 | — |
| 2.8 | dsp-api | done | 549db4d10 | Docs: gravsearch.md Project Scoping (rule table, lattice, cap, UNION form, breadth guard plural); query-language.md subsection + hit-limit note; ADR-0012 Decision 2 dated note (UNION rendering, per-graph hit limit); CONTEXT.md term Lucene scope | — |
| 2-review-1 | dsp-api | done | e5d47f0da, 3150d3acb, fc1310632, 48bfa4426 | Review fix round 1: mainResourceClasses walks only what infer reads; deriveLuceneScope takes the CONSTRUCT clause and returns (Derived, Option[LuceneScope]), one call per site; classProject + one dataGraphOf per distinct project, conversion in ZIO.attempt; E2E paging bounded; docs: fuseki-query-execution, ADR consequences + invariant, query-language pointer, CONTEXT empty scope. Affected webapi/test-it/E2E specs green, goldens unchanged, just check green | — |
| 2-review-2 | dsp-api | done | e4a9c69f2, 7e785d386, 718738168 | Review fix round 2 (cap reached): one Restriction walk feeds infer and mainResourceClasses (mutation canary still fails the spec); deriveLuceneScope returns Option[LuceneScope]; guard back-reference in CreateResourceV2Handler; ADR re-wrap, design-doc sentence. Consistency 'Critical' (ADR line > 120) refuted: just check disables MD013, it passed; re-wrapped anyway | — |
| 2.9 | dsp-api | done | — | Gates after round 2: just check, just test-unit, just test-gravsearch-prequery green; docker info + just docker-load-test-images done; fixture invariant + equivalence specs green; MatchFulltextE2ESpec green after round 1, compiles after round 2 | — |

## Phase 3

### Chunk queue
| 3.1 | dsp-api | SearchResponderV2.scala, LuceneScopeInference.scala, GravsearchInferencePipelineTestSupport.scala, SearchResponderV2LiveSpec.scala, gravsearch.md, search/CONTEXT.md | — | Phase 3 items 1-4 | empty scope: count 0 / empty page with no store call or probe; short matchFulltext term still 400; docs updated | plan Phase 3; SearchResponderV2Live.deriveLuceneScope | — |

### Chunks
| 3.1 | dsp-api | done | c9473e015 | deriveLuceneScope returns Derived; empty scope skips executePrequery and the probe (count 0, empty SparqlSelectResult into the page flow); unit spec on the live responder with a refusing store and probe, plus a positive canary; docs | — |
| 3-review-1 | dsp-api | done | 99878d493 | review round 1: empty-scope skip moved into executePrequery (scope + ifMatchesNothing required; dune DUNE-001/002, simplicity); prequery event only when sent + runbook sixth topology (consistency, observability Warnings); spec builds responder via layer, probe awaited by promise (simplicity, scala-zio Warnings) | — |
| 3-review-2 | dsp-api | done | bcb32afb7 | review round 2: instrumentation recipe's prequery-event timing corrected; runbook empty-result bullet names the execute span; spec helper owns the probe promise (consistency, simplicity Warnings) | — |

## Phase 4

### Chunk queue
| 4.1 | dsp-api | SearchResponderV2.scala, SearchResponderV2GravsearchSpanE2ESpec.scala, gravsearch-trace-runbook.md, traceql-recipes.md | — | Phase 4: all but Phase review | both root attributes on page and count paths; span E2E, test-unit, check green | plan Phase 4; runbook §4/§7 | — |

### Chunks
| 4.1 | dsp-api | done | fe004cb1e | `setLuceneScopeOnRoot` sets `gravsearch.lucene_scope.source` and (scoped only) `graph_count` on the root span, called from `executePrequery` so page and count paths both record it; 4 span E2E tests (inferred two-graph page + count, empty scope via limitToProject anything on an incunabula book, unscoped built-in class), each confirmed failing without the call; runbook §4/§7, TraceQL recipes. span E2E, test-unit, check green | — |
| 4-review-1 | dsp-api | done | 71e04d28d | review round 1 (consistency, simplicity, dune, scala-zio, observability, reference): runbook timing claim fixed (attributes set when the prequery is sent or skipped), `none` also covers >20 inferred graphs, instrumentation-recipe row, TraceQL metrics query split and grouped by source, Scaladoc trimmed, span test for limit_to_project/1 graph and no attribute on stage spans | — |

## Phase 5

### Chunk queue
| 5.1 | dsp-api | SearchResponderV2.scala, SearchResponderV2LiveSpec.scala, SearchEndpointsGetSearchE2ESpec.scala, SearchEndpointE2ESpecHelper.scala, reading-and-searching-resources.md | — | Phase 5 all except Phase review | helper combines limitToProject and limitToResourceClass's project graph; 4 search paths use it; empty answers 0 without query/probe; unit + E2E (compile) tests; docs; test-unit + check green | plan Phase 5; SearchResponderV2Live.withProjectDataGraph | — |

### Chunks
| 5.1 | dsp-api | done | 6f7d7bf06 | `withSearchScope` (on `withProjectDataGraph` + `classProject`) used by the four /v2/search and /v2/searchbylabel paths; empty intersection answers 0 without query or probe; SearchResponderV2LiveSpec helper + refusing-store tests (mutation-checked); E2E class-limit comparison (compile only); books E2E fixture moved to the anything graph; docs | — |
| 5-review-1 | dsp-api | done | 5a52caae1 | withSearchScope via `LuceneScopeInference.combine`, `withProjectDataGraph` removed (tests moved); full-text page + unknown-class tests; ADR 0012 note, search CONTEXT, fuseki-query-execution, endpoint docs; stale E2E comment | — |
| 5-review-2 | dsp-api | done | 1a4016381 | Scaladocs of withSearchScope / deriveLuceneScope cross-linked with the unknown-project difference; gravsearch.md pointer; endpoint-doc wording; ADR rewrap; test blank line | — |

## Phase 6

### Chunk queue
| 6.1 | dsp-api | InferringGravsearchTypeInspector.scala, GravsearchTypeInspectionRunnerSpec.scala, docs/03-endpoints/api-v2/query-language.md | — | Phase 6 all (except Phase review) | foreign/other-host class in rdf:type is a GravsearchException naming the IRI; xsd:decimal, knora-api:Resource, 404 typo stay; no golden changes; test-unit + check green | plan Phase 6; InferringGravsearchTypeInspector.UsageIndexCollectingWhereVisitor | — |

### Chunks
| 6.1 | dsp-api | done | bbf60f139 | rdf:type object that is not a DSP entity IRI nor a type-annotation object (GravsearchAnnotationTypeIris) is a GravsearchException naming it; other-host DSP-shaped IRI says "another server"; 5 runner-spec tests (2 regressions failed first); docs sentence | — |
| 6-review-1 | dsp-api | done | 42f9aa8f9 | comments only: usage-index comment names the rejection; regex comment states this server's IRIs never reach it (consistency + scala-zio suggestions) | — |

### Settled side findings
- [settled] Phase 6: `GravsearchFulltextBreadthGuardSpec` "probes a /v2/search count once for the same term with and
  without a resource class" fails on the branch (2 probes, expected 1): since Phase 5 a project class scopes the
  /v2/search probe to its graph, so the probe SPARQL and cache key differ by design. Pre-existing (the count path
  does not reach the type inspector), test-it only, so `just test-unit` misses it. The test needs a class of a
  shared or built-in ontology, or to expect 2 probes.
  settled: c404ebbbf (Phase 7 round): the test uses a built-in class for the same-scope case and expects a second probe for a project class.

## Phase 7

### Chunk queue
| 7.1 | dsp-api | PrequeryPatternOrdering.scala, PrequeryPatternOrderingSpec.scala, docs/05-internals/design/api-v2/gravsearch.md, GravsearchToPrequeryTransformerE2ESpec.scala + goldens | — | Phase 7: all but stage replay / runs | eligible UNION is T1 unit; spec cases green; goldens only move eligible UNIONs | plan Phase 7 | — |
| 7.2 | dsp-api | modules/test-it/.../GravsearchFulltextBreadthGuardSpec.scala | — | (Phase 5 fix round, brief resume_state 1) | same-scope probe once with a shared/built-in class; project class probes separately | brief note 1 | — |
| 7.3 | dsp-api | none (verification) | 7.1 | Phase 7: stage replay, test-gravsearch-prequery, test-unit, check | all green; replay < 1.5 s | plan Phase 7 | — |

### Chunks
| 7.1 | dsp-api | done | 6d4b4620b | Lucene UNION (every branch holds a T1 unit) is a T1 unit in `PrequeryPatternOrdering`; branches ordered with bound0, binds the branch-var intersection; 5 spec cases (failing before the fix); scaladoc + gravsearch.md tier table; golden matchTextUnionLimitedToProject(+Shape); reorderWithUnion(+Shape) regenerated | — |
| 7.2 | dsp-api | done | c404ebbbf | Phase 5 fix round: breadth-guard count test uses knora-api:Region for the same-scope case (1 probe) and asserts a project class probes again (2); fixup of 6f7d7bf06; spec green in test-it | — |
| 7-review-1 | dsp-api | done | d29fda500 | fixup of 6d4b4620b: recurseBlock reuse + tie-break note, order() Scaladoc, measurement moved to gravsearch.md, T1 provenance row, UNION-before-OPTIONAL stated; spec cases nested Lucene UNION and text:query only in OPTIONAL | — |
| 7.3 | dsp-api | done | — | gates after review: `just test-gravsearch-prequery`, `just test-unit`, `just check` green; stage replay recorded under Side findings; re-review of d29fda500 (consistency, simplicity, dune) clean, suggestions only | — |
