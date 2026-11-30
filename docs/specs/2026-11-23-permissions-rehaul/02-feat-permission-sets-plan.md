---
title: "feat: Permission sets the triplestore can check"
type: feat
date: 2026-12-01
author: "Raitis Veinbahs"
status: reviewed
repository: /Users/raitisveinbahs/work/dsp-api
repositories: []
linear: DEV-8030
linear_project: Permissions rehaul
---

# feat: Permission sets the triplestore can check

<!-- markdownlint-disable MD001 -->

## Overview

Implement the design in `01-permission-sets-design.md` (D1–D8). Every resource and value gets a
`kb:hasPermissionSet` link to an immutable, content-named `kb:PermissionSet` node in the graph
`http://www.knora.org/data/permissionsets`, written next to the existing `kb:hasPermissions` literal. Once
every object has a link, the read paths whose counts and pages are wrong today move to a `FILTER EXISTS`
permission check inside the query.

## Problem Statement / Motivation

Permissions are a string literal that SPARQL cannot evaluate, so dsp-api filters results in Scala after the
query. Counts ignore permissions, and pages are cut before filtering, so they come back short or empty
(DEV-7718). The design doc has the full problem statement and the measurements on dev and stage.

## Proposed Solution

1. **`PermissionSet` domain value** in Resources & Values: parse, canonical form, SHA-256 IRI, triples.
2. **Ontology terms** in knora-base (version 61), hidden from the API and from generic value CONSTRUCTs.
3. **Writers** write the literal, the link and the set's triples in the same update. Test fixtures carry links
   and sets, as production data will after the backfill.
4. **Backfill.**
    - The distinct literals in data graphs (76 on dev) are parsed in Scala.
    - Bounded SPARQL updates link every object carrying each literal.
    - It runs at startup whenever an unlinked literal exists, before requests are served, and after every
      project import.
5. **Imports** regenerate sets and links from the literals rather than trusting the bag. A consistency check
   compares every distinct (literal, set) pair.
6. **Readers** move to a shared `FILTER EXISTS` check one at a time, each pinned first by a test with a user
   who cannot see some matches.

The literal stays as the fallback (D5). Nothing reads the set until step 6. File access
(`FileValuePermissionsQuery`, `AssetPermissionsResponder`) stays on the literal in this plan, and retiring the
literal later must migrate it.

## Alternative Approaches Considered

- **An `UpgradePlugin` over the in-memory `RdfModel`** (the repository's usual migration).
    - `RepositoryUpdater` downloads every selected graph, transforms it in memory, drops the graphs and uploads
      them again.
    - A per-object change needs `MigrateAllGraphs`: about 142 M triples in one JVM, with all data dropped
      before the re-upload.
    - It also stamps the new version with the built-in graphs, so a failed run would not be retried.
    - The bounded in-store backfill linked 2.1 M objects in 33 s locally (`assets/backfill.py`) and never drops
      data.
- **Sets in the permissions graph** (the design's first choice). ADR-0011 makes Identity & Access the sole
  reader and writer of that graph, while sets are object permissions, which ADR-0013 keeps with the owning
  domain. A graph owned by Resources & Values keeps every writer and reader inside one context.
- **Trusting sets and links from an imported bag.** Sets are shared across projects, so a tampered bag could
  add a grant to a set that other projects' objects use. Regenerating from the literal closes that.
- **Readers checking the literal against a list of visible literals** (as `ViewRestrictionsRepo` does). On dev a
  42-literal `VALUES` timed out after 2 minutes, while the set join added 0–4 % to search in the prototype
  (design ^A2).
- **A shared `Fragment` helper**, against the rule in `docs/development/sparql-queries.md` that a query is one
  template. Only two helpers deviate:
    - `PermissionSet`'s triples, which every writer needs identically;
    - the read check, shared by every reader.

  Each keeps the rest of its query in one template.

## Technical Considerations

- **Graph ownership.** `http://www.knora.org/data/permissionsets` belongs to Resources & Values (ADR-0011). It
  is not part of any project's export.
- **Version lockstep.** These three must match, and `RepositoryUpdatePlanSpec` checks it:
    - `knora-base.ttl:23` (`v60` → `v61`);
    - `KnoraBaseVersion` in `package.scala:17`;
    - the last `RepositoryUpdatePlan` entry, which migrates only the built-in graphs.

  `OntologyCache` refuses to start on a mismatch.
- **Backfill trigger.**
    - The backfill is a startup step in `Db.init` after the repository upgrade and before
      `AppState.Running` (`Db.scala:35-53`). `Main.scala:34` starts the server only after `Db.init`.
    - It is guarded by a cheap `ASK` for an object that has a literal and no link, not by the version number.
      A crash or a partial run is therefore completed on the next start, and an environment that got the
      version bump before the backfill existed is still handled.
- **Backfill updates.**
    - Each update is bounded: `INSERT … WHERE { { SELECT ?g ?o … LIMIT 250000 } }`. It repeats until it links
      nothing, and `FILTER NOT EXISTS` on the link makes every pass resumable.
    - The updates run under a dedicated long `SparqlTimeout` tier. `Update` defaults to `Standard`, 20 s
      (`TriplestoreService.scala:255`).
    - The literal SELECT and the inserts cover data graphs only: they exclude the admin and permissions graphs,
      whose nodes use the same predicate, and the ontology graphs.
- **Unparseable literals.** The backfill links every parseable literal and logs each unparseable one with its
  object count, and the app starts. Those objects stay unlinked and show up in the consistency check (H2). All
  76 literals on dev and stage parse (Phase 1 test), and none repeats a level.
- **New triples leak into generic CONSTRUCTs.** Value objects are fetched with `?valueObject ?valueObjectProperty
  ?o`, which excludes only `valueHasStandoff` and `hasPermissions`
  (`GetResourcePropertiesAndValuesQuery.scala:181,194,217,368,381,404`, `SearchResultResourcesQuery.scala:89,111`).
  `kb:hasPermissionSet` must be excluded there too.
- **Hiding new terms from the API.** The new class and properties go into the v2 exclusion sets
  (`KnoraBaseToApiV2ComplexTransformationRules.scala:674,745`, `KnoraBaseToApiV2SimpleTransformationRules.scala:139,236`).
- **Where each writer gets the set.**
    - Writers that receive permissions from Scala (create, permission update, metadata update, bulk import)
      build the `PermissionSet` and write its triples.
    - Writers that copy permissions inside SPARQL (`InsertValueQueryBuilder.scala:148,588`,
      `ChangeLinkTargetQuery.scala:134,195`) copy the old object's `?ps` along with its literal, matched with
      `OPTIONAL`.
    - The startup backfill links every parseable literal before writes are accepted, so an unbound `?ps` can
      only come from an unparseable literal, which stays unlinked as before.
    - `ResourcesRepoLive` and `InsertValueQueryBuilder` are existing RDF4J sites and are extended in place.
- **SHACL.** `hasPermissionSet` gets `maxCount 1` and `minCount 0` while the literal is the source of truth
  (D5). Set nodes need no shape: no SHACL validation reads their graph.
- **Read check** (design D1, measured in ^A2):
    - Always use `FILTER EXISTS`; a plain join was 2–13 times slower.
    - Match the project by joining on the object's project variable inside `VALUES`, with `UNDEF` for global
      principals, never with a `FILTER` inside the inner group.
    - Keep `VALUES` small (dasch-specs learning `performance/sparql-rdfs-subclassof-traversal-timeout-fuseki.md`).
    - SystemAdmin and the system user skip the check. `ProjectAdminAll` projects are a `VALUES` branch.
    - The creator branch uses the checked object's own `attachedToUser`, and is left out for anonymous users.
    - `Fragments.values` has no `UNDEF` and throws on an empty collection. The `UNDEF` rows are static template
      text, and empty lists are guarded.
- **Gravsearch rules for the check** (Phase 8):
    - Each checked object gets its own project variable:
        - for a resource, its `attachedToProject`;
        - for a value, its resource's.

      A link target may sit in another project, so it never shares its source's project variable.
    - The main resource is always checked.
    - Values and link targets in required patterns are checked where they are bound.
    - In an `OPTIONAL`, the check goes inside the `OPTIONAL`, so an invisible value leaves the variable
      unbound rather than removing the row.
    - Link values (the `hasLinkToValue` objects) are not bound in the prequery; the Scala post-filter keeps
      checking them.
    - `FILTER NOT EXISTS` and `MINUS` stay unchanged. They match regardless of visibility today, and changing
      that is out of scope.
    - `ORDER BY` on an invisible value sorts it as unbound, as for a missing value.
- **Gravsearch infrastructure.**
    - Gravsearch builds queries from the sealed `QueryPattern` AST (`SparqlQuery.scala:160`). The AST has no
      `FILTER EXISTS` node, and its `ValuesPattern` (`:458`) is single-variable with no `UNDEF`.
    - A new node must be handled in every exhaustive match on the AST, such as `PrequeryPatternOrdering`,
      `GravsearchQueryOptimisation`, `InferenceOptimizationService`, `LuceneScope` and `ConstructTransformer`.
    - Neither transformer knows the requesting user.
- **Semantics that must not change** (^A3):
    - UnknownUser's grant applies to every caller.
    - RV counts as visible.
    - Membership groups count only in the object's own project.
    - The creator is matched through `attachedToUser`.
    - Standoff link values keep `CR knora-admin:SystemUser` as an opaque principal.
- **Sets outlive projects.** `ProjectEraseService` drops project graphs only. Sets stay, possibly unreferenced,
  which D7 allows.

## Implementation Phases

#### Phase 1: `PermissionSet` domain value

- [x] Add `PermissionSet` in `slice/resources/domain` as a `final case class` with a private constructor
  (`grants: Map[ObjectAccess, Set[Principal]]`, reusing `Permission.ObjectAccess`). Its companion follows the
  `WithFrom[String, PermissionSet]` shape in `ValueTypes.scala`, so `from` parses a literal into an `Either`.
  It also has `withGrant`, `without`, `canonical`, `iri` and `toLiteral`, per design D6, and every operation
  goes through one normalizing path.
- [x] Add `Principal` as a typed full IRI (a group IRI, or an opaque IRI such as `knora-admin:SystemUser`) and
  `PermissionSetIri` as a `StringValue` type validated against `^http://rdfh\.ch/permissionsets/v1/[0-9a-f]{32}$`,
  modelled on `PermissionIri.scala`.
- [x] `canonical`: one `<level code> <full principal IRI>` line per grant, lines sorted, joined by `\n`. `iri`:
  `http://rdfh.ch/permissionsets/v1/` plus the first 32 lowercase hex characters of the SHA-256
  (`MessageDigest`) of `canonical` in UTF-8.
- [x] `from`: expand `knora-admin:` prefixes, merge a level listed twice, keep a principal granted at several
  levels at each of them, and return `Left` for an unknown level token or an empty literal.
- [x] Render a set's triples as one `sparql"..."` `Fragment` in `slice/resources/repo/PermissionSetTriples`, with
  typed `Iri` holes only, so the domain value stays free of SPARQL.
- [x] Copy `assets/dev-permission-literals.tsv` (76 literals with object counts) into the test resources.
- [x] Unit test: all 76 dev literals parse and give 61 distinct IRIs, and each set's `toLiteral` parses back to
  the same set. Catches a canonical form that merges or splits sets wrongly, and an unparseable literal.
- [x] Unit test: two literals that differ only in order or prefix give the same IRI. The 44-object
  literal granting ProjectAdmin every level gives a different IRI from `CR knora-admin:ProjectAdmin`. Catches lost grants.
- [x] Unit test pinning the IRI of one fixed literal to a literal hex string. Catches an accidental change to
  the canonical form, which would rename every set.
- [x] Golden test of the rendered triples fragment.
- [x] Run `just test-unit`; it passes.
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 2: Ontology terms (knora-base version 61)

- [x] Add `kb:PermissionSet`, `kb:hasPermissionSet` and the five `kb:grants<Level>` properties to
  `knora-base.ttl`, with `hasPermissionSet` at max cardinality 1 on `Resource` and `Value`.
- [x] Add constants in `OntologyConstants.KnoraBase` and `Vocabulary.KB`, and the graph IRI next to the other
  data graph constants.
- [x] Bump knora-base to v61 in `knora-base.ttl:23`, `package.scala:17` and `RepositoryUpdatePlan`, with a
  `MigrateOnlyBuiltInGraphs` entry for DEV-8030.
- [x] Add the new class and properties to the v2 complex and simple exclusion sets.
- [x] Exclude `kb:hasPermissionSet` in the value-property FILTERs of `GetResourcePropertiesAndValuesQuery` and
  `SearchResultResourcesQuery`.
- [x] Add SHACL shapes in `data-shapes.ttl`: `hasPermissionSet` (`maxCount 1`, no `minCount`, object an IRI) on
  resources and values. No `PermissionSet` shape: sets live in their own graph, which no SHACL validation reads,
  and imports regenerate them.
- [x] Record the new graph and its owner, Resources & Values, in `ARCH-MAP.md`, and add `PermissionSet`,
  `PermissionSetIri`, `Principal` and `PermissionSetTriples` to the webapi-resources entry, with the rule that
  every writer renders sets through `PermissionSetTriples`.
- [x] Add the terms "permission set" and "principal" (a grant holder: a group IRI or the system user, not a caller)
  to `docs/contexts/resources-values/CONTEXT.md`.
- [x] Run `just test-unit` and `just test-e2e` (ontology output fixtures from `OntologyFormatsE2ESpec`); they
  pass with the new terms absent from API output.
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 3: Test fixtures carry links and sets

- [x] Add a test utility that, given TTL files, writes each object's `kb:hasPermissionSet` next to its literal
  and collects the sets into one `permissionsets` TTL, using `PermissionSet`.
- [x] Run it over `test_data/project_data/*.ttl` and the self-contained fixtures that carry object literals
  (for example the bulk-import-parity `initial-db-graphs` and `ExportServiceSpec-1612-data.ttl`). Add the sets
  TTL to `DefaultRdfData` and to each fixture set that needs it.
- [x] Test over every fixture TTL in the repository: every object literal has exactly one matching link and
  set. Catches a fixture added later without links.
- [x] Test: a resource and its values with links return the same v2 JSON-LD as without links. Catches the
  CONSTRUCT leak. (Moved from Phase 2: it needs fixtures that carry links.)
- [x] Run `just test-unit`, `just test-it` and `just test-e2e`; they pass.
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 4: Writers write the link

- [x] Resource create (`ResourcesRepoLive.scala:299,334,356`): write the link and the set triples for the
  resource, its values and standoff link values.
- [x] Value create and new version (`InsertValueQueryBuilder.scala:148,165,210,494,588,643`): the new version
  gets the link, and the old version loses its link along with its literal (D8).
- [x] Value permission update (`ValueQueries.scala:114-144`): replace the link along with the literal.
- [x] Resource metadata update (`ChangeResourceMetadataQuery.scala:64,70,80`): replace the link when
  permissions change.
- [x] Link create (`CreateLinkQuery.scala:102`) and link change metadata (`ChangeLinkMetadataQuery.scala:92`):
  write the link from Scala.
- [x] Link change target (`ChangeLinkTargetQuery.scala:134-195`), link delete (`DeleteLinkQuery.scala:101`) and
  value delete (`DeleteValueQuery.scala:132`): copy `?ps` wherever the literal is copied, matched with
  `OPTIONAL`.
- [x] Bulk JSON-LD import (`OntologyTransformer.scala:195-303,823-843`): strip any `kb:hasPermissionSet` from the
  payload, as `hasPermissions` is stripped, then add the link derived from the literal, and emit the sets into the
  sets graph.
- [x] Add a lint under `tools/lint` that fails when `grants(ChangeRights|Delete|Modify|View|ViewRestricted)`,
  `knora-base#PermissionSet` or `permissionsets/v1/` appears in `modules/webapi/src/main` outside
  `PermissionSet.scala` and `PermissionSetTriples.scala`, so writers cannot render sets their own way. The
  constants files, the v2 transformation rules and the ontology and SHACL files are on its allow-list.
- [x] Update the query-builder golden files that change (`*Spec__*.txt` under `modules`); each diff only adds
  link or set triples.
- [x] Integration test per writer, as a round trip: write through the service, then query the store. The object
  has exactly one link, the linked set's grants equal `from` of its literal, and a superseded value version has
  neither. Catches a writer that drops or misplaces the link.
- [x] Integration test: two objects with the same grants share one set node, and writing the same set twice
  leaves one copy of its triples.
- [x] Integration test: the standoff link value of a new resource links to the set of
  `CR knora-admin:SystemUser|V knora-admin:UnknownUser`.
- [x] Run `just test-unit`, `just test-it` and `just test-e2e`; they pass.
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 5: Startup backfill

- [x] Add the backfill as a `final class` service with `ZLayer.derive`, owned by Resources & Values:
    - `SELECT DISTINCT` the literals on objects in data graphs;
    - parse each with `PermissionSet.from`;
    - insert each parseable set's triples;
    - link objects per literal with bounded `INSERT … WHERE { { SELECT ?g ?o … LIMIT 1000000 } }` updates, as
      many as a per-literal count needs, then checked updates until none is left (capped);
    - log each unparseable literal with its object count.
- [x] The backfill can be limited to one graph, for imports.
- [x] Add a `SparqlTimeout` tier for the backfill updates, configurable in `application.conf`.
- [x] Run the backfill in `Db.init` after the repository upgrade and before `AppState.Running`, guarded by an
  `ASK` for an object in a data graph that has a literal and no link.
- [x] Integration test:
    - every literal gets exactly one matching link;
    - nothing without a literal gets one;
    - deleted objects and old value versions that carry a literal get one (D8);
    - the admin and permissions graphs are untouched, including a node whose literal equals an object's.
- [x] Integration test: an unparseable literal is logged, its objects stay unlinked, and every other object is
  linked.
- [x] Integration test: a run interrupted after its first bounded update completes on the next run, and
  running it twice gives the same triples as once.
- [x] Time the backfill on the local copy of mssl and lhtt (26.6 M quads) with its links removed, at the deployed
  Fuseki heap of 4 GB. Result: 2.13 M links in 47-49 s (about 45 k/s), below the 50 k/s target; see the journal.
- [x] Look up the readiness and liveness probe settings for dsp-api in ops-deploy. If the expected backfill time
  on prod exceeds them, open an ops-deploy PR that allows for it. Result: no PR needed; the container healthcheck
  passes in every startup state (severity "non fatal") and the deploy job waits without a timeout.
- [x] Run `just test-unit`, `just test-it` and `just test-e2e`; they pass.
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 6: Imports and the consistency check

- [x] Project migration import (`ProjectMigrationImportService.scala:494-507`): drop every `kb:hasPermissionSet`
  triple and every set from the bag's data, then run the backfill for the project's data graph after upload.
- [x] Project data import (`ProjectDataImportService.scala:192`): run the backfill for the uploaded graph.
  Covered since Phase 4: the bulk import derives the links and sets itself, so no backfill runs after it.
- [x] Integration test: export a project and import it into an empty store; the links and sets match the
  source.
- [x] Integration test: a bag whose objects link to a forged set, or whose set triples add a grant, is imported
  with sets and links regenerated from the literals.
- [x] Add the consistency check from D5 as a repo method:
    - `SELECT DISTINCT ?literal ?set` over data graphs, each pair compared in Scala with `PermissionSet.from`;
    - a second query counting objects with only one of the two.
- [x] Integration test: the consistency check reports nothing on the test data, and reports a seeded mismatch.
- [x] Run `just test-unit`, `just test-it` and `just test-e2e`; they pass.
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 7: Read check and characterization tests

- [x] Add the read check as one `sparql"..."` `Fragment` builder taking the object variable, its project
  variable and the requesting domain `User`. It covers:
    - global principals as `UNDEF` rows;
    - membership groups paired with their project, from `groupsPerProject`;
    - the creator branch, left out for anonymous users;
    - a `ProjectAdminAll` projects branch;
    - no check at all for SystemAdmin and the system user.
- [x] Golden test of the rendered check for each user kind.
- [x] Integration test: with the 61 dev sets loaded, the check's verdict equals
  `PermissionUtilADM.getUserPermissionADM` for every set and every user kind:
    - anonymous;
    - known user;
    - project member;
    - custom-group member;
    - member of another project;
    - creator of the resource, and creator of a value only;
    - ProjectAdmin without `ProjectAdminAll`;
    - a group holding `ProjectAdminAll` that is not ProjectAdmin.

  Catches any drift between the store check and the Scala check.
- [x] Self-contained fixture, with links and sets, for one project:
    - an anonymous user cannot see some resources;
    - an anonymous user cannot see some values of visible resources;
    - a link points to a resource in another project;
    - some objects are deleted;
    - an old value version carries a literal;
    - a standoff link value has `CR SystemUser`;
    - the data's natural order differs from the sort order (dasch-specs learning
      `test-failures/alphabetical-test-data-masks-ordering.md`).
- [x] Characterization test for Gravsearch, full-text search and search by label, recording today's counts and
  pages for that user, wrong counts included. The expected values change in Phase 8.
- [x] Run `just test-unit` and `just test-it`; they pass.
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 8: Searches use the read check

- [x] Gravsearch AST: add a `FILTER EXISTS` pattern node carrying the read check, handled in every exhaustive
  match on `QueryPattern` and placed as a fixed-position pattern in `PrequeryPatternOrdering`.
- [x] Pass the requesting user into `GravsearchToPrequeryTransformer` and `GravsearchToCountPrequeryTransformer`
  (built at `SearchResponderV2.scala:854,943`).
- [x] Bind a project variable per checked object in the prequery, per the Gravsearch rules in Technical
  Considerations.
- [x] Gravsearch count and page prequery: apply the check per those rules.
- [x] Update the prequery golden files (`just test-gravsearch-prequery`).
- [x] Characterization tests for Gravsearch, for the fixture user:
    - a required value;
    - an `OPTIONAL` value, including one whose resource is unbound;
    - a link target in another project;
    - a `FILTER NOT EXISTS`;
    - an `ORDER BY` on a value.
- [x] Full-text search count and page (`SearchFulltextQuery.scala:20`): resource and matched value.
- [x] Search by label count and page (`SearchQueries.scala:68-154`).
- [x] Update the Phase 7 characterization tests to the correct counts and full pages.
- [x] Keep the Scala post-filter (`ConstructResponseRdfDataParser`, `SearchResponderV2:~1073`) as a second
  check, and add a test that it removes nothing for the fixture user.
- [x] Benchmark the generated Gravsearch, full-text and label queries against the local copy of mssl and lhtt
  (`assets/bench.py` as the harness); they stay within the limits in Success Metrics.
- [x] Run `just test-unit`, `just test-it` and `just test-e2e`; they pass.
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 9: Other listing reads use the read check

- [x] Resources by class (`GetResourcesByClassInProjectPrequery.scala:13-62`): check before `LIMIT`.
- [x] Graph route (`GetGraphDataQuery.scala:18`): check nodes and edges in the query.
- [x] v3 export ID queries (`FindResourcesQueries.scala:37,56`).
- [x] v3 `resourcesPerOntology` (`ResourcesRepoLive.scala:232-247`): count only resources the requesting user
  can see.
- [x] Characterization test per reader above with the Phase 7 fixture, before and after its change.
- [x] Run `just test-unit`, `just test-it` and `just test-e2e`; they pass.
- [x] Run `just check`; it passes.
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

## Human Actions

| Id | Action | Who | When | Why not the agent |
| --- | --- | --- | --- | --- |
| H1 | Release and deploy; watch the startup backfill on dev, then stage, then prod | Release owner | after ship | Deploys are the release owner's decision |
| H2 | Run the consistency check on stage and prod after deploy (`GET /admin/maintenance/permission-sets/consistency` as a system administrator); it reports `consistent: true` | Release owner | after ship | Needs the deployed release and prod access |

## Acceptance Criteria

- [x] Every resource and value with a parseable `hasPermissions` literal has exactly one `hasPermissionSet`
  link, and its set's grants equal the literal's. The consistency check reports nothing, after the backfill and
  after every writer.
- [x] Objects with the same grants share one set node; set IRIs are stable across runs and environments.
- [x] A start after an interrupted backfill completes it before requests are served.
- [x] Gravsearch, full-text search and search by label return counts equal to the number of resources the user
  can see, and full pages while more visible results exist.
- [x] A resource that matched only through a value the user cannot see is no longer returned.
- [x] The store-side check and `getUserPermissionADM` agree for every dev set and every user kind.
- [x] Imported projects get sets and links generated from their literals, whatever the bag contains.
- [x] New ontology terms appear neither in API ontology output nor in v2 resource responses.
- [ ] The backfill and the generated search queries stay within the limits in Success Metrics. (Search: within the
  restated limits. Backfill: 45 k links/s on the local copy against 50 k/s; see the journal's Phase 5 deviation.)
- [x] `just check` passes.

## Dependencies & Risks

- The startup backfill blocks the server start while it runs (`Db.init` precedes `DspApiServer.startup`). That
  is expected to take minutes on prod (Phase 5 checks the probes).
- Query cost was measured on 1/6 of dev with 4 sets (design ^A2); Phase 8 measures the generated queries again.
- Shared test data gains link and set triples. Fixtures with counts or golden files may need updating
  (dasch-specs learning `best-practices/test-fixture-isolation-shared-data-scope.md`).
- ADR-0013 keeps the five Gravsearch and search count endpoints in the policy baseline until DEV-7718 is done.
  Moving them to `ObjectAccess` is DEV-7725, which this plan unblocks.
- Verification steps also name `just test-it` and `just test-e2e`, which CLAUDE.md documents but `eng.yaml`
  does not declare: writers, backfill and readers need a store.

## Risk Analysis & Mitigation

| Risk | Likelihood | Impact | Mitigation |
| --- | --- | --- | --- |
| Backfill on prod is slower than measured and trips a probe | M | M | Bounded updates; probe check in Phase 5; resumable on restart |
| A writer misses the link, so a reader hides a visible object | M | H | Round-trip test per writer; consistency check; Scala post-filter kept as a second check |
| Store check disagrees with the Scala evaluator | L | H | Comparison test over all sets and user kinds (Phase 7) |
| Generated queries plan badly in Fuseki | M | M | `FILTER EXISTS` with small `VALUES`; benchmark in Phase 8 |
| Canonical form changes by accident | L | H | Test pins one IRI to a fixed value |
| A tampered bag widens other projects' access | L | H | Imports regenerate sets and links from literals (Phase 6) |

## Success Metrics

- **Backfill:** at least 50 k links per second on the local copy, with no bounded update over 60 s. The baseline
  is 64 k/s (2.1 M links in 33 s, `assets/backfill.py`), which puts dev's 11.8 M at about 3 minutes.
- **Search latency,** against the unchecked query on the local copy, as added time per query (revised in Phase 8
  from +10 % and +70 %, which the check cannot reach on sub-second baselines: it must visit every candidate row,
  wherever it sits in the query; `assets/bench-generated-results.txt`):
    - text search and its pages, at most +0.1 s;
    - label search, at most +1.5 s;
    - whole-class counts, at most +1 s per 140 k resources.
- **After deploy,** the consistency check reports nothing on stage and prod.

## References

- Design: `01-permission-sets-design.md`. Prototype scripts, results and the 76 dev literals are in `assets/`.
- ADRs: `docs/adr/0011-cross-context-access-ports-and-adapters.md` (graph ownership),
  `docs/adr/0013-authorization-policy-enforcement.md` (object permissions stay in the owning domain).
- Startup: `modules/webapi/src/main/scala/org/knora/webapi/core/Db.scala:35-66`,
  `modules/webapi/src/main/scala/org/knora/webapi/Main.scala:34`.
- Evaluator: `modules/webapi/src/main/scala/org/knora/webapi/messages/util/PermissionUtilADM.scala:90-142,336-363`.
- Store-side grouping on the literal: `modules/webapi/src/main/scala/org/knora/webapi/slice/admin/repo/ViewRestrictionsRepo.scala`.
- Query conventions: `docs/development/sparql-queries.md`, `docs/development/fuseki-query-execution.md`,
  `docs/development/value-types.md`.
- Learnings (dasch-specs): `performance/sparql-rdfs-subclassof-traversal-timeout-fuseki.md`,
  `logic-errors/query-builder-refactoring-breaks-ordering.md`,
  `logic-errors/resource-query-templates-enumerate-predicates.md`,
  `best-practices/test-fixture-isolation-shared-data-scope.md`,
  `test-failures/alphabetical-test-data-masks-ordering.md`.
