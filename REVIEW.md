# Code Review Checklist

Agent reference card for the **review phase**. Pair with `CONVENTIONS.md` (work phase). Authoritative detail lives in `docs/development/`.

A change under `frontend/` is also reviewed against the app's checklist, [`frontend/REVIEW.md`](frontend/REVIEW.md).

## Always Check

### Build & history

- [ ] `just check` passes (scalafmt formatting, license headers, the relative-import and authorization lints via Bazel, markdownlint via the Nix dev shell)
- [ ] `bazel test` (or `just test-unit` / `test-it` / `test-e2e`) passes; integration / E2E tests cover changed behaviour
- [ ] The PR meets the "Before a merge" checklist in `docs/commit-conventions.md` (curated history with one commit per scope per slice, comments cleaned, `just commit-lint`, the `eng.yaml` reviewers with no Critical or Warning finding left)
- [ ] Soft: each commit builds and passes its tests on its own, so `git bisect` can land on it (a recommendation, not a blocker)
- [ ] "Knora" not used in free-form human-readable text (commit messages, PR titles, docs prose, comments) — exempt: legacy packages, class names, and identifiers naming the `knora-base` / `knora-admin` ontologies
- [ ] Every new source file has the Apache-2.0 + SPDX header (`//tools/license:spdx_header_check`; insert via `just header-fix`)

### Services & API layering

- [ ] New services are `final class (…)` with `ZLayer.derive` in the companion — **no** new trait + `*Live` split for plain domain services
- [ ] Trait + `*Live` is acceptable only for repos and explicit test seams; any such new repo ships an in-memory companion at `modules/webapi/src/test/.../service/<Name>InMemory.scala`; the in-memory companion of a contract lives at `slice/<provider>/contract/<Contract>InMemory.scala` in webapi test scope
- [ ] Endpoints split across the three tiers: `*Endpoints` (definition) → `*ServerEndpoints` (wiring) → `*RestService` (logic) — and registered in the API's aggregator (`AdminApiServerEndpoints` for admin)
- [ ] **Endpoint policy (ADR-0013):** a new endpoint uses a policy-declaring factory and is not added to `endpoints-without-policy.txt`, and a commit that removes baseline lines lowers `baselineSize` in `EndpointPolicyE2ESpec` by as many; the declared `Policy` matches what the code enforces (a `ProjectAdmin` handler obtains its grant for the project the write targets); every `Public` and `Authenticated` reason justifies why no stronger rule applies; no slice re-sets `Policy.key` or calls `withInfo` (which replaces all attributes, the policy included; `//tools/lint:check_authz` enforces it); every role-based endpoint has an `AuthorizationMatrixE2ESpec` row or an `exempt` entry
- [ ] No new entry in `tools/lint/api_imports_allowlist.txt`: domain code takes no DTO, codec or other type from `slice/api`
- [ ] **SystemUser and `@unused` users (ADR-0013):** a new entry in `tools/lint/system_user_allowlist.txt` reads as `SystemUser` only to prefetch and checks the caller's permission on what it loaded before anything reaches the response; a new entry in `tools/lint/unused_user_allowlist.txt` names a tracked issue; neither entry silences a missing authorization check
- [ ] **v2 resource and value writes (ADR-0013 Addendum 1):** each of these is a finding: a resource or value write
  that loads the resource itself instead of going through `ObjectAccess`; a write that answers from loaded data
  (validates, or names an object in a message) outside a grant; a write that takes an IRI it writes from the request
  rather than from the grant's target; a grant kept beyond its closure (stored, returned, or passed to a fiber that
  outlives the write). No resource or value write is added to `tools/lint/elevated_read_allowlist.txt`
- [ ] Secured RestService methods use multiple parameter lists `def x(user: User)(args…): Task[Resp]` (a `ProjectCandidate` in place of the `User` for a `ProjectAdmin` endpoint) — this lets the `ServerEndpoint` wire the method concisely without enumerating every param, so adding a param touches only the endpoint definition and the method
- [ ] Secured RestService bodies follow **auth check → delegate to service → `format.toExternal(...)`** — RestServices hold only auth / presentation logic; business logic lives in plain `*Service`s; `toExternal` is not skipped
- [ ] `AuthorizationRestService.ensure*` results are re-used (don't reload the project / group after the auth call returned it)
- [ ] Request / response DTOs live next to the `*Endpoints` (sibling object or `*RequestsAndResponses.scala`), not in a separate `model/` package
- [ ] Every `.example(...)` an endpoint adds or changes is a constant: no random value (`makeNew`, a random UUID), no clock, no stamped build value (`BuildInfo`, `VersionResponse.current`), including through an `object` value; `OpenApiSpecGeneratorSpec` sees class-level randomness only
- [ ] No new cross-context read or write bypasses a contract: a slice does not import another slice's `repo/*Query` classes or run SPARQL against another context's named graph; a new need is an operation in the provider's `contract` (with its `<Contract>InMemory` double and contract suite) plus a gateway in the consumer's `gateways` package, implemented there as `<Gateway>Live`; no new `ports` traits (`docs/adr/0011-cross-context-access-ports-and-adapters.md`; whole-graph movement by Project Migration is the only exception)

### IRI handling

- [ ] IRI conversion happens at the API boundary: `ZIO.fromEither(X.from(iri)).mapError(BadRequestException.apply)` (admin / v2; v3 maps to the typed `V3ErrorInfo` variant)
- [ ] **No `unsafeFrom` in RestServices or responders** for client-provided values
- [ ] No `.die` on `X.from(iri)` failures — malformed client IRIs are a 400, not a 500
- [ ] Only ontology, class and property IRIs (which have schema-dependent representations) are taken as `IriDto` and read via `RequestIris` in the RestService; simple IRIs like `ProjectIri`, `ResourceIri`, `ValueIri` are used directly in the endpoint definition

### Error handling

- [ ] Recoverable errors travel in the ZIO error channel (`ZIO.fail`, `.someOrFail`, `.orElseFail`) — not `throw`
- [ ] `ZIO.die` / `.orDie` carries information: prefer `ZIO.dieMessage("invariant statement")` and `.orDieWith(e => …)` over the bare forms. The message documents the invariant — applies at config / boot time too
- [ ] **No new variant added to the shared `BaseEndpoints.errorOutputs`** — it is on every endpoint, and a typed variant serializes the exception `message` verbatim, so one line exposes it on unauthenticated public routes too. Variants belong on the producing endpoint via `errorOutVariantsPrepend` (precedent `V3BaseEndpoint.scala`), with **every** outcome enumerated (an unenumerated one is answered as a generic `500`). The one exception is the triplestore failures every route can produce: the lost-connection `503` (matched by `FusekiAvailability.isConnectionLevel`) and the `503` and `504` for a write that was not sent or has an unknown outcome (matched by `WriteFailure.of`), all with a fixed body that serializes no exception message
- [ ] New v3 endpoints use typed `IO[V3ErrorInfo, A]` with error variants declared on the endpoint
- [ ] Admin / v2 code uses the existing `RequestRejectedException` / `InternalServerException` hierarchy (`BadRequestException`, `NotFoundException`, …) — not bespoke error types
- [ ] New `throw` only appears inside non-effectful code wrapped by an upstream `ZIO.attempt`; new code does not introduce non-effectful chunks just to keep throwing

### SPARQL

- [ ] No string concatenation in SPARQL — queries use the `sparql"..."` interpolator from `modules/sparql-builder/` — see `docs/development/sparql-queries.md`; the admin SPARQL passthrough is the one deliberate exception, see `CONVENTIONS.md` § SPARQL
- [ ] A query builder takes typed IRIs and puts them into the template as they are, without `Iri.unsafeFrom(x.value)`; a new type that extends `ValidIri` is listed in `TypedIriInSparqlSpec` — see `docs/development/sparql-queries.md` § Put a typed IRI into a query as it is
- [ ] Query builders are tested with **golden snapshots** (`GoldenTest`), not scattered `q.contains(...)` / `!q.contains(...)` substring assertions (brittle on serialization, blind to clause placement) — see `docs/development/sparql-queries.md` § Testing Query Builders
- [ ] Selective patterns precede `OPTIONAL` blocks **within the same flat group** — no restriction appended after OPTIONALs, no accidental nesting — see `docs/development/sparql-queries.md` § Pattern Order and Query Performance (incident DEV-6796)
- [ ] Property paths (`zeroOrMore()`, `*`/`+`) are **anchored** — a path variable is bound by preceding patterns; seemingly redundant patterns adjacent to a path are treated as load-bearing anchors (DEV-6803: removing one took a 19ms tile query to ~15s); no large closures inlined as `VALUES`
- [ ] Per-row guards (e.g. `isDeleted`) use `FILTER NOT EXISTS`, not `MINUS`; scans (class extents, unbound predicates, aggregation inputs) are `GRAPH`-scoped where the graph is known — bound-term lookups need no `GRAPH` clause (DEV-6803)
- [ ] No redundant per-row work: `GRAPH`-scoped patterns don't also carry an `attachedToProject` join (exception: a `GRAPH`-scoped Gravsearch Lucene lookup keeps the main resource's `attachedToProject`, ADR-0012); no `DISTINCT` that provably can't dedup (always dead over `GROUP BY`); per-subject min/max via `GROUP BY` + aggregate, not nested `NOT EXISTS` anti-joins (DEV-6827)
- [ ] No pattern with a constant object (for example `?value knora-base:isDeleted false`, or `?x a <Class>`) runs on a not-yet-bound variable before the pattern that binds it, unless it is the one intended driver inside the project's data graph — bind the value to a variable and filter it later, or put a sub-select barrier after the binding pattern (a nested `{ … }` group is not a barrier); no `OPTIONAL` or `FILTER NOT EXISTS` in a BGP with millions of rows — see `docs/development/sparql-queries.md` § Keep a filter on an unbound variable out of the pattern (DEV-7390)
- [ ] A plain-literal `IN` list on a pattern object is written `FILTER (STR(?x) IN (…))` when the rows are already bound; when the literals select the rows, they are a `VALUES` list inside the project's data graph — see the guide § Wrap a literal `IN` list in `STR()`; only the view-restrictions queries have a test that catches the rewrite, so review every other site
- [ ] A project-wide aggregation is scoped to the project's data graph (`GRAPH <…>` with the graph `ProjectService.projectDataNamedGraphV2` derives, not looked up in the store) before it is batched; it is never bounded by `LIMIT`/`OFFSET` on its result — see the guide § Scope a project-wide aggregation to the project's data graph
- [ ] Changes that alter a builder's emitted SPARQL — including additions to `AbstractEntityRepo.entityProperties` — are reviewed as query changes and show up in a pinned/golden query spec diff; a hot-path builder without such a spec gets one in the same PR

### Ontology & RDF

- [ ] New overridable project-wide defaults are named `hasDefault*` (payload key `default*`) — see `docs/development/code-conventions.md` § Ontology Conventions
- [ ] A new write to an ontology graph outside `OntologyResponderV2` and `CardinalityHandler` (a maintenance route, a migration, a mapping write) is refused when the ontologies would no longer load after it: it calls `OntologyCache.loadFailureAfter` with the update before running it, and an e2e test reloads with `OntologyCache.refreshCache()` after the write. A failed refresh keeps the running API on its old cache, so it looks healthy, but startup loads with `.orDie` and would not come up; see the `OntologyCache` rule of webapi-ontology in `ARCH-MAP.md`
- [ ] Stored values that fail validation on read are skipped **with a logged warning** — not a 500, not a silent drop
- [ ] Built-in ontology changes follow the version-bump rules (`docs/05-internals/development/updating-repositories.md` § Changing the Built-in Ontologies); no duplicate bump for a change a stacked sibling PR already bumps for; generated ontology fixtures regenerated via `OntologyFormatsE2ESpec`, not hand-edited
- [ ] Changes to `knora-base:hasTextValueType` go through the shared `TextValueType.hasTextValueTypeIri`, and scalar decimals through `ValuesValidator.canonicalDecimal`, so the three write paths stay in agreement — v2 create, v2 add-value, v3 bulk import. See `docs/development/text-value-type-parity.md`
- [ ] SHACL: a new/changed value predicate has its constraint in the right shape file (`data-shapes.ttl` universal, or a mode layer), a self-verifying regression test, and no leak into the generated `knora-api` ontology; complex shapes carry `sh:description`. See `docs/development/shacl-shapes.md`

### Observability

- [ ] Tracing/telemetry changes follow `docs/observability/instrumentation-recipe.md`: bounded span names, a bounded query shape on the root, **no raw query text / instance IRIs / user IDs in attributes**, failure status-mapper maps to `UNSET` (keeps `cause.prettyPrint` out of span status), interruptions set `exit_reason`

### Tests

- [ ] **Every new feature/endpoint is actually tested — flag it when it is not.** Logic (parsers, query builders, services) has unit tests, and user-facing behaviour has an integration/E2E round-trip (e.g. write → read-back reflects the change). A feature whose only "test" is that it compiles is under-tested; say so in the review.
- [ ] New tests: `@RunWith(classOf[DspZTestJUnitRunner]) class XSpec extends ZIOSpecDefault` (an `object` or unannotated spec never runs under Bazel); layers via `.provide(...)`; `TestAspect.withLiveClock` for time-dependent tests
- [ ] Test data added in the right place — self-contained fixtures next to the component preferred over additions to shared `test_data/` sets
- [ ] When adding to a shared dataset, an actual *instance* of the scenario is added (not just relying on schema support)
- [ ] Tests do not assert insertion order of repeated RDF literals (sorted lists or sets); if result order matters in production, it is `ORDER BY` in the query, not post-hoc sorting

### Docs

- [ ] Documentation updated where behaviour changed (`docs/`, plus `CLAUDE.md` / `CONVENTIONS.md` / `REVIEW.md` if a convention changed)

## Style

- [ ] `Option` collapsed with `opt.fold(default)(f)`, not `opt.map(f).getOrElse(default)` — see `CONVENTIONS.md` § Scala idioms
- [ ] No fully-qualified class names in code bodies — import at the top of the file
- [ ] `final class` preferred over plain `class` / `case class` for new services (non-public members surface as unused); `final case class private` for value objects
- [ ] Naming follows `docs/development/code-conventions.md` § Naming Conventions: `*Service`, `*RestService`, `*Endpoints`, `*ServerEndpoints`, `*Spec`, `*Exception`

## Skip

- Scalafmt-only diffs (enforced by `just check`)
- `CHANGELOG.md` and version-bump commits (managed by `release-please`)
- Generated / vendored sources
- Legacy `responders/` and pre-slice code paths, unless the PR is explicitly migrating them
