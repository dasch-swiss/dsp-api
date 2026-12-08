---
plan: docs/specs/2026-11-23-permissions-rehaul/02-feat-permission-sets-plan.md
target_repo: /Users/raitisveinbahs/work/dsp-api
base_commit: 717bcb3bc
branch: feature/dev-8030-permissions-rehaul-assemble-proposal
started: 2026-12-01
problem: >
  Object permissions are a string literal (knora-base:hasPermissions) that SPARQL cannot evaluate, so dsp-api
  filters search results in Scala after the query: counts ignore permissions and pages are cut before
  filtering (DEV-7718). The plan links every resource and value to a content-named permission-set node the
  triplestore can check, backfills existing data, and moves the search and listing reads to a FILTER EXISTS
  check inside the query.
status: complete
---

# Execution Journal: 02-feat-permission-sets-plan

## Repos

| repo | base_commit | branch | merge_strategy | status | pr |
| --- | --- | --- | --- | --- | --- |
| dsp-api | 717bcb3bc | feature/dev-8030-permissions-rehaul-assemble-proposal | rebase | shipped | <https://github.com/dasch-swiss/dsp-api/pull/4482> |

## Phases

| phase | status | phase_base | review_fix_rounds |
| --- | --- | --- | --- |
| 1 | reviewed | dsp-api@b520cc4de | 1 |
| 2 | reviewed | dsp-api@0e5ad9fdb | 1 |
| 3 | reviewed | dsp-api@1eda35fc9 | 1 |
| 4 | reviewed | dsp-api@bc9a598f2 | 1 |
| 5 | reviewed | dsp-api@eb0b4f66d | 1 |
| 6 | reviewed | dsp-api@d77082c28 | 1 |
| 7 | reviewed | dsp-api@07426c307 | 1 |
| 8 | reviewed | dsp-api@4aa842d20 | 1 |
| 9 | reviewed | dsp-api@69367c911 | 1 |

## Chunk queue

| id | files | depends_on | checkboxes | acceptance | context | replaces |
| --- | --- | --- | --- | --- | --- | --- |
| 1.1 | slice/resources/domain/PermissionSet.scala (+ Principal, PermissionSetIri), webapi test PermissionSetSpec, test resource dev-permission-literals.tsv | — | PermissionSet; Principal + PermissionSetIri; canonical/iri; from; copy tsv; 76→61 test; order/row-54 test; pinned IRI test | `just test-unit` green; 76 literals → 61 IRIs | slice/admin/domain/model/Permission.scala § ObjectAccess; PermissionIri.scala § regex + from; slice/common/ValueTypes.scala § WithFrom | — |
| 1.2 | PermissionSet.scala (triples Fragment), golden test | 1.1 | render triples as one `sparql"..."` Fragment; golden test | golden matches; typed Iri holes only | slice/resources/repo/ChangeLinkMetadataQuery.scala § template; docs/development/sparql-queries.md § golden tests | — |

## Chunks

| id | repo | status | commit(s) | summary | blocker |
| --- | --- | --- | --- | --- | --- |
| 1.1 | dsp-api | complete | a766ac7b0 | PermissionSet, Principal, PermissionSetIri; 76 dev literals → 61 IRIs; merge mutation caught | none |
| 1.2 | dsp-api | complete | 509ea9a80 | PermissionSetTriples fragment in slice/resources/repo (not on the companion, to keep the domain free of SPARQL); golden written independently | none |
| 1.3 | dsp-api | complete | d4e631705, 5b8d95658 | review fixes: Principal expands knora-admin:, rejects , \| and non-SPARQL IRIs; Permission.ObjectAccess spelled qualified (clash with the resources access gate); constants from OntologyConstants | none |
| 2.1 | dsp-api | complete | a07543d06, 2e507f41d | knora-base v61 terms, MigrateOnlyBuiltInGraphs upgrade, v2 exclusions, SHACL link shape; ARCH-MAP and CONTEXT entries | none |
| 2.2 | dsp-api | complete | dcd7ad997, 0e5ad9fdb | review fixes: shared ValueObjectPredicates filter also applied to label search (hasPermissionSet leaked there); typed graph constant; comment trims | none |
| 3.1 | dsp-api | complete | bbf95fe60 | link_permission_sets generator (test scope, through PermissionSetTriples); 30,697 objects in 14 fixtures linked to 28 sets; sets TTL in DefaultRdfData; PermissionSetFixturesSpec | none |
| 3.2 | dsp-api | complete | 386d8f0f0 | e2e: v2 resource (complex, simple), label and full-text search identical with and without links | none |
| 3.3 | dsp-api | complete | 7a3ecb4ce, 8492053a9, d8f127a68 | review fixes: both specs guard against vacuous passes; failures name `just link-permission-sets`; generator replaces stale links; test stack loads the sets graph; CONVENTIONS and ARCH-MAP route fixture authors to the generator | none |
| 4.1 | dsp-api | complete | 42e222d47 | resource create, value create and new version write link + sets in one update request; superseded version loses its link | none |
| 4.2 | dsp-api | complete | 8b29b5455 | value permission update, resource metadata update, link create, link metadata change | none |
| 4.3 | dsp-api | complete | a9c5814cf | link change target, link delete, value delete carry the link with the literal | none |
| 4.4 | dsp-api | complete | bd036afb6 | bulk import strips client links/sets/grants, derives links, uploads the sets graph before the data | none |
| 4.5 | dsp-api | complete | bcc2e76b3 | lint //tools/lint:permission_set_rendering | none |
| 4.6 | dsp-api | complete | 26fb49995, db5dbee26, 1f548cecf, 5b0caad62, 0e8e67fe9 | review fixes: typed Fragment composition (`withSets`), ChangeLinkTarget marker link from the same literal, linkAll guards non-literals, write-allowlist ratchet in the lint, shared test support, legacy-data ITs, ARCH-MAP durable-state paragraph | none |
| 5.1 | dsp-api | complete | 2dadf8bdf | PermissionSetBackfill + PermissionSetBackfillQuery, run from Db.init behind an ASK guard; AppState BackfillingPermissionSets; SparqlTimeout tier; IT spec | none |
| 5.2 | dsp-api | complete | 6c7852f69 | bench tuning: DISTINCT literals and an unfiltered per-literal count instead of a grouped NOT EXISTS count; 1 M batches planned from the count | none |
| 5.3 | dsp-api | complete | b7765c094 | review fixes: failure logged, not fatal; per-literal ASK skips linked literals (no blind batches on resume, no rework for unparseable leftovers); capped drain; 10 min timeout; graph constants; HTTP store reset runs the backfill; ARCH-MAP and timeout docs | none |
| 6.1 | dsp-api | complete | 5a0bbf9b4 | migration import sanitizes the bag (Jena two-pass stream) and backfills the project data graph, failing if an object stays unlinked; e2e round trip and forged-bag specs | none |
| 6.2 | dsp-api | complete | f3bdb323b | PermissionSetConsistency: distinct (literal, set) pairs compared in Scala, plus one-sided counts; IT spec | none |
| 6.3 | dsp-api | complete | bee9d7aeb, b6aa57c4b | review fixes: admin.nq sanitized too (its admin graph is uploaded as-is); unparseable data literals rejected before upload; COUNT(DISTINCT); ARCH-MAP and migration docs | none |
| 7.1 | dsp-api | complete | 3fc2e498b | characterization e2e: Gravsearch, full-text and label search counts and short pages pinned on a self-contained 0877 fixture | none |
| 7.2 | dsp-api | complete | 155abaf08 | PermissionSetReadCheck FILTER EXISTS fragment (grants only in the sets graph); goldens per user kind; IT equivalence with getUserPermissionADM over the dev sets | none |
| 7.3 | dsp-api | complete | 1030e5e07, e1b164fe1 | review fixes: ProjectAdminAll branch independent of the link; fails closed on an unbound project (BOUND outside EXISTS); distinctive reserved variables; IT covers unlinked and forged objects with exact counts; ARCH-MAP rule | none |
| 8.1 | dsp-api | complete | a48949a9a | full-text (resource and matched value) and label search check read access before COUNT and LIMIT; user threaded into the count endpoints; link-not-exposed spec compares resource reads only | none |
| 8.2 | dsp-api | complete | e5e370bd9 | Gravsearch AST node PermissionReadCheckPattern; per-object project variables; checks in required patterns, inside OPTIONAL, none in negations; goldens per user kind; characterization numbers corrected | none |
| 8.3 | dsp-api | complete | 3093833c7 | Gravsearch characterization: required value, OPTIONAL, cross-project link target, FILTER NOT EXISTS, ORDER BY; post-filter removes nothing (count equals returned pages) | none |
| 8.4 | dsp-api | complete | 46f3d6cc1, c6818e670, 00ae661c1, cf76983d6 | benchmark of the generated queries (assets/bench_generated.py); grant level left open (was a five-value VALUES, 2.5x on whole-class counts); limits restated as added time | none |
| 8.5 | dsp-api | complete | 26435bf79, 88e4295a1 | review fixes: Gravsearch docs (no short pages), hashed constant-IRI project variables, reserved permissionSetReadCheck names rejected, stale comments, ARCH-MAP entries, positive control and UNION / cross-project e2e cases, scoped non-admin goldens, generator scope split, isUnchecked, QueryTraverser helper | none |
| 9.1 | dsp-api | complete | 5232a786f | characterization of resources by class, graph route, v3 export and resourcesPerOntology for non-admin users (today's values) | none |
| 9.2 | dsp-api | complete | 9a95d6c12, cf5080ad8 | read check inside the four listing queries; full pages by class; resourcesPerOntology counts only readable resources (anonymous 25 of 38); export never fetches unreadable resources | none |
| 9.3 | dsp-api | complete | 1479befdb, 7d4cca71f | review fixes: resourcesPerOntology documents that a token must be valid (401 otherwise) + e2e; graph test with a link value readable only in the source's project; export 400 for an unreadable IRI + e2e; stale comments; v2 docs | none |

## Deferrals

- Phase 1: ARCH-MAP and CONTEXT.md entries for the new types (dune review) moved to Phase 2 checklist
- Phase 1: lint that only PermissionSetTriples renders set triples (dune review) moved to Phase 4 checklist
- Phase 2: JSON-LD equality test (resource with and without links) moved to Phase 3, where linked fixtures exist
- Phase 4: project migration import still loads bags verbatim (no link regeneration) - Phase 6 as planned
- Phase 4: typed PermissionSet at the API gate instead of unsafeFrom in query builders - follow-up; all 76 stage literals parse, client input is validated first
- Phase 2: bulk import must strip a payload hasPermissionSet; added to Phase 4 checklist

## Deviations

- Phase 1: the triples fragment lives in slice/resources/repo/PermissionSetTriples, not on the PermissionSet
  companion, so the domain value stays free of SPARQL; plan wording updated
- Phase 5: backfill rate 45 k/s on the bench (2.13 M links in 47-49 s) against the 50 k/s target; bounded 1 M updates
  rescan already-linked objects, the prototype's 64 k/s used one unbounded update per literal; kept bounded for
  transaction size and resumability; dev's 11.8 M links take about 4.5 min instead of 3
- Phase 5: a backfill failure is logged and startup continues (the plan implied it ran like the other init steps)
- Phase 6: the project data import needs no backfill step: since Phase 4 it derives links and sets itself
- Phase 4: the lint scans Scala main sources only (the ontology and SHACL files are not on the allow-list); it also ratchets writers of hasPermissions
- Phase 4: the bulk import writes the sets to a separate N-Quads file, because the SHACL validator takes one graph per file
- Phase 3: links are inserted before the hasPermissions line (pure-addition diffs), not after it as the plan said
- Phase 2: no SHACL shape for PermissionSet nodes; only the hasPermissionSet link is shaped (maxCount 1, IRI)
- Phase 8: the search latency limits are restated as added time per query (user decision, 2026-12-07). The
  generated checks missed +10 % (text) and +70 % (whole-class counts): Verse count 0.94 s -> 1.89 s, full-text page
  0.08 s -> 0.15 s, label count 3.2 s -> 4.6 s after dropping the level VALUES (was 5.25 s on the Verse count). Moving
  the check last or after a subquery changes nothing (1.72-2.06 s); following the link alone costs 0.3 s
- Phase 8: the read check leaves the grant level open (the sets graph holds only grants and rdf:type)
- Phase 9: v3 resourcesPerOntology moved from the public policy to the optional-bearer object-access policy to know
  the user; an invalid token now gets 401 where the header used to be ignored (as v3 export already does)
- Phase 8: Gravsearch matchFulltext does not check the matched value, and a constant-IRI link target is not checked;
  the Scala post-filter still covers both

## Side findings

- Phase 1: dismissed review findings: drop withGrant/without (kept, design D6 names them); drop the 76-literal count
  assertion (kept, it pins the fixture the 61 claim rests on)
- Phase 2: local e2e had 44 failures, all Sipi uploads ("sipi exited with 12", local knora-sipi:latest); no
  permission-set failure; the first run's triplestore loss came from the bench container's memory use
- Phase 3: the same 44 Sipi upload failures; KnoraSipiIntegrationV2ITSpec also fails on origin/main locally, so they predate this branch
- Phase 3: mutation check: with the ValueObjectPredicates filter and the v2 ontology exclusions both removed, v2 output still
  carries no link, because the JSON-LD conversion drops it; the filter only trims the CONSTRUCT. The e2e spec guards the
  output contract; a link-corruption mutation of a fixture fails PermissionSetFixturesSpec and the generator restores it
- Phase 3: dismissed review findings: delete the generator after one run (kept, the spec's fix instruction needs it);
  regex insertion brittleness (fails loudly, never corrupts); fail on fixtures in unregistered directories (Bazel only
  exposes declared data, so the spec cannot see them; CONVENTIONS and ARCH-MAP route authors instead); webapi unit
  test reading the e2e bulk-import fixtures (small data-only dependency)
- Phase 4: e2e: the Sipi failures as before, plus one 404 in KnoraSipiIntegrationV2ITSpec after a failed upload
- Phase 4: history: the shared helpers are in the last writer commit, so earlier writer commits do not compile alone
  once squashed; the PR finalization must merge or reorder them
- Phase 5: no ops-deploy PR: the API container healthcheck passes in every startup state (severity "non fatal"),
  so Swarm does not restart it during the backfill, and the deploy job's wait has no timeout
- Phase 5: the bench store lacked the built-in ontology graphs and a version marker; they were loaded locally to run
  the API against it (local benchmark data only)
- Phase 5: dismissed: summary type kept removed per review; the guard ASK cost on a fully linked prod store is
  unmeasured (one full scan per boot; about 3 s per 1.3 M objects on the bench)
- Phase 5: correction: the closing test-it and e2e runs overlapped a local API holding port 3333, so they likely
  ran no tests; the "full e2e green" was not evidence. Phase 6 reran both on the Phase 5 code plus Phase 6:
  test-it 1033 tests green; e2e 1915 tests, 44 failures, all Sipi/ingest uploads (the ingest could not reach the
  Docker daemon), as in Phases 2-4
- Phase 6: after the review fixes: test-unit green; test-it 1033 tests green; e2e 1915 tests, the same 44 Sipi/ingest
  upload failures (ingest cannot reach the Docker daemon at /var/run/docker.sock), nothing else
- [settled] Phase 6: H2 (run the consistency check on stage and prod) has no runner: the check is a repo method with
  no endpoint or startup hook; decide at ship
  settled: 2026-12-07, owner chose an admin endpoint; GET /admin/maintenance/permission-sets/consistency, commit bd19fc6a4
- Phase 7: the read check must take grants only from the permission-sets graph (`GRAPH <.../permissionsets>`),
  so a link or grant written into another graph is never trusted (Phase 6 security review)
- Phase 7: after the review fixes: test-unit green; test-it PermissionSetReadCheckSemanticsSpec 4 tests and full test-it 1036
  tests green (before the fixes); characterization e2e 5 tests green; port 3333 free for each run
- Phase 8: gates after the level change: test-unit green; test-it green; e2e 1929 tests, the 44 Sipi/ingest failures
  (reported as 88: each failure also shows a "Test mechanism" entry); after the review fixes the targeted suites were
  rerun (test-it 157, e2e 293 tests green)
- Phase 8: review: a user-written complex-schema link value (`...Value ?lv`) cannot reach the check, the type
  inspector rejects LinkValue; an OPTIONAL inside a UNION is rejected by the parser ("Nested blocks"); both pinned
- Phase 8: the benchmark's captured queries (236 files, 1.3 MB) were committed by mistake and removed in a later
  fixup; they drop out when the fixups are squashed
- Phase 9: gates: test-unit green; test-it 1042 tests green; e2e 1941 tests, the 44 Sipi/ingest failures only; after
  the review fixes the targeted e2e (82 tests) and webapi unit (3356) reran green
- Phase 9: dsp-cli (dsp-repository) sends its stored token to resourcesPerOntology, so an expired token now fails
  there, and its ADR 0013 says the counts are unfiltered; follow-up outside this PR
- Phase 9: dismissed: drop the `owner` parameter of withOwnerProject (full-text search passes a different owner);
  the duplicate project join in the by-class prequery (no result change); unit stubs not asserting the user

## Closeout

- root_cause: object permissions are a string literal (`knora-base:hasPermissions`) that SPARQL cannot evaluate, so
  every reader fetched a page first and dropped what the user could not see in Scala afterwards: counts included
  hidden resources, pages came back short, and some public counts leaked the size of hidden data.
- investigation: content-named permission-set nodes (one per distinct grant set, IRI from a hash of the canonical
  literal) make grants joinable; a FILTER EXISTS over the set's grants in their own graph matched the Scala
  evaluator for every dev literal and user kind. Benchmarks drove the shape: FILTER EXISTS beats a join 2-13x; a
  five-level VALUES list made whole-class counts 2.5x slower and was dropped, since the sets graph holds only grants;
  the check's position in the query does not matter, because every candidate row must be checked. The backfill
  needed bounded, resumable updates (45 k links/s) rather than one update per literal. A stale local API on port
  3333 made two gate runs pass with 0 tests; gates now verify test counts.
- solution: knora-base v61 adds `hasPermissionSet` and `PermissionSet`; every writer writes the link and the set
  next to the literal; a startup backfill links existing data; migration and bulk imports derive links themselves;
  `PermissionSetReadCheck` puts the read check into Gravsearch, full-text and label search, resources by class, the
  graph route, the v3 export and resourcesPerOntology; the Scala post-filter stays as a second check; a SystemAdmin
  maintenance endpoint reports link and literal consistency.
- prevention: lint `//tools/lint:permission_set_rendering` with a write allowlist ratchet; golden tests per user kind
  for every checked query; `PermissionSetReadCheckSemanticsSpec` proves equivalence with `getUserPermissionADM`
  over the dev literals; `PermissionSetFixturesSpec` keeps fixture links in step with literals; characterization
  e2e specs pin counts and full pages per reader; the consistency endpoint for every deploy (H2).
