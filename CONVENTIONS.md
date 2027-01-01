# Conventions

Agent reference card for the **work phase**. Pair with `REVIEW.md` (review phase). Authoritative detail lives in `docs/development/`.

## Stack

Scala 3, ZIO 2, Tapir, zio-json, Bazel. Package root: `org.knora.webapi` (new code under `org.knora.webapi.slice`). Triplestore: Apache Jena Fuseki. Media server: Sipi.

## Compile & feedback loop

- **Bazel is the only build tool (sbt was removed).** Compile via the `metals` MCP tools
  (`compile-file` / `compile-module`, incremental + structured diagnostics; `get-usages` beats grep), else
  `bazel build //modules/<m>:<target>`.
- **Metals works on Bazel 9 via a local bazel-bsp patch:** a macOS-scoped `--incompatible_autoload_externally`
  flag in `.bazelrc` plus a `bazel_binary` wrapper (`tools/metals/`) that patches bazel-bsp's struct-returning
  aspect. Fresh worktree: `just metals-bootstrap` then the metals `import-build` tool. It's a vendored patch to
  bazel-bsp (not a rules_scala issue); tracked at scalameta/metals#8268. Details:
  `docs/development/metals-mcp.md`.
- Formatting/linting and CI test runs all go through Bazel (`just fmt` / `just check`, `bazel test`).

## Code Conventions

### Services

- `final class ServiceName(dep: Dep, …)` (plain params, no `val`, not `case class`) with `val layer = ZLayer.derive[ServiceName]` in the companion. No trait + `*Live` split for new domain services.
- **Carve-out**: trait + `*Live` is allowed for repos and other seams that need in-memory test doubles (`KnoraGroupRepo` / `KnoraGroupRepoLive`, `OntologyRepo`, `JwtService`, `Authenticator`). New repo traits ship an in-memory companion at `modules/webapi/src/test/.../service/<Name>InMemory.scala`. It is also allowed for cross-context access (`docs/adr/0011-cross-context-access-ports-and-adapters.md`): the provider's **contract** is a trait in `slice/<b>/contract` with a `<Contract>InMemory` double and a contract suite run against both; the consumer's **gateway** is a trait in `slice/<a>/gateways`, implemented there as `<Gateway>Live` by calling that contract and tested against the double; `LayersLive` wires both. Existing `ports` with provider-side `<Port>Live` stay until migrated; add no new ones.

### API layer — three-tier split (mandatory)

- `*Endpoints.scala` — Tapir endpoint definitions only. Every endpoint declares an HTTP method (`.get`, `.post`, …);
  a method-less endpoint matches every method. The endpoint bases return `RequiresMethod`, so the method comes first;
  `EndpointsE2ESpec` catches an endpoint built from tapir's raw `endpoint`, which bypasses the bases.
- Every new endpoint is built with a policy-declaring factory in `BaseEndpoints` (`publicPolicyEndpoint`,
  `publicPolicyEndpointWithUser`, `authenticatedPolicyEndpoint`, `systemAdminPolicyEndpoint`,
  `projectAdminPolicyEndpoint`, `projectMemberPolicyEndpoint`, `selfOrSystemAdminPolicyEndpoint`,
  `projectAdminOfAnyProjectPolicyEndpoint`, `objectAccessPolicyEndpoint`, `authenticatedObjectAccessPolicyEndpoint`;
  in v3 the `V3BaseEndpoint` policies over the `bearer*PolicyEndpoint` factories; ADR-0013), never with
  `publicEndpoint`, `withUserEndpoint` or `bearerSystemAdminEndpoint`, and its description contains the policy's
  `requirement` sentence. The e2e test `EndpointPolicyE2ESpec` (CI, not `just test-unit`) fails for an endpoint without a policy unless it is listed in
  `modules/test-e2e/src/test/resources/endpoints-without-policy.txt`; that baseline only shrinks, and a new endpoint
  never extends it. The spec pins the baseline's size (`baselineSize`); the commit that removes lines lowers it. A
  slice never sets `Policy.key` and never calls `withInfo` (it replaces all attributes; `//tools/lint:check_authz`
  enforces it). Every role-based endpoint has an `AuthorizationMatrixE2ESpec` row or an `exempt` entry. See
  `docs/development/code-conventions.md#endpoint-authorization-policy`.
- `bearerSystemAdminOrServicePolicyEndpoint` (v3: `systemAdminOrExportServicePolicy`) admits a SystemAdmin or a
  trusted export service, which is not a user (ADR-0014); only the five project export endpoints use it. A handler on
  it runs inside `exportCall`, which writes the service's audit line, checks ownership with `mayAccess` (by-id
  handlers through `findExport`; the list filters with it; the trigger answers `export_exists` whoever owns the
  running export) and matches `ExportCaller` exhaustively, never with `case _`. Enforced by review only: the tests
  cover today's five handlers and do not detect a sixth.
- **v2 resource and value writes go through the object-access gate** (ADR-0013 Addendum 1): the endpoint uses
  `authenticatedObjectAccessPolicyEndpoint` with `enforcedIn` naming `ObjectAccess` and its levels in the
  description; the write runs inside `ObjectAccess.within(caller, apiRequestId, request)(write)` (resource erase:
  `withinAsProjectAdmin`; `candelete`: `decideOnly`) and takes the resource, values, IRIs and permissions it writes
  from the `Grant`'s target, never from the request. Object-data validation runs inside the closure; before it, only
  request parsing and public data (ontology, the named project, the permission literal's syntax and groups). Rules that need hidden values run through
  `grant.verify`. A grant never leaves its closure. See
  `docs/development/code-conventions.md#v2-resource-and-value-writes-the-object-access-gate`.
- `*ServerEndpoints.scala` — wiring of endpoint to RestService method. `.zServerLogic(_ => …)` for public, `.serverLogic(restService.x)` for secured.
- `*RestService.scala` — handler logic: auth and presentation only, with a minimal amount of business logic. The actual business logic lives in plain `*Service`s. Every secured method uses multiple parameter lists `def x(user: User)(args…): Task[Resp]` (a `ProjectCandidate` in place of the `User` for `projectAdminPolicyEndpoint`, which obtains a `ProjectAdminGrant` from `AuthorizationRestService.authorizeProjectAdminById` before it acts), which lets the `*ServerEndpoints` wire it concisely without enumerating every param. The body follows: **auth check → delegate to service → `format.toExternal(...)`**.
- Register new endpoints in the API's aggregator — `AdminApiServerEndpoints` for admin, and the matching `*ServerEndpoints` aggregator for the other APIs.
- Request / response DTOs live in a sibling object inside the `*Endpoints.scala` file (or a `*RequestsAndResponses.scala` next to it), not in a separate `model/` package.
- An endpoint's `.example(...)` is a constant: never a random value (`makeNew`, a random UUID), the clock or a stamped build value (`BuildInfo`, `VersionResponse.current`). The app's client is generated from the spec `//modules/webapi:openapi_spec` renders, and both must not change between builds. `OpenApiSpecGeneratorSpec` catches randomness in class-level examples only, not in `object` values or stamped values. A model or API tag added or removed needs `just -f frontend/justfile openapi-generate` and the refreshed `frontend/tools/openapi/openapi_files.bzl` in the same PR (the `update-openapi-client` skill).
- The dependency points one way: code outside `slice/api` never references `org.knora.webapi.slice.api`. Translate between DTOs and domain types in the RestService. `//tools/lint:api_imports` (in `just check`) enforces this; its baseline `tools/lint/api_imports_allowlist.txt` only shrinks, and a new file never extends it.

### Value objects

- `final case class X private (value: I)` extending the appropriate `*Value` base, with `object X extends  WithFrom[I, X]` or a specialized companion e.g. StringValueCompanion[X]` in case `I` is `String`.
- Smart constructor: `def from(value): Either[String, X]`. `unsafeFrom` is for known-good inputs only, checks invariants and throws if invalid. Codecs declared with `given`. A companion extending neither `StringValueCompanion` nor `IntValueCompanion` also declares a `given Schema[X]` matching the JSON codec, or the OpenAPI spec silently renders an object. Full pattern in `docs/development/value-types.md`.
- Factory functions should be named `makeNew`

### IRI handling

- At the API boundary (admin / v2): `ZIO.fromEither(X.from(iri)).mapError(BadRequestException.apply)`. In v3, map the failure to the endpoint's typed `V3ErrorInfo` variant instead of `BadRequestException`.
- **No `unsafeFrom` in RestServices or responders**, and **never `.die` on `X.from(...)` failures** — a malformed client IRI is a 400, not a 500.
- Layer-specific failure mapping (`BadRequestException` in RestServices, domain errors in services, `InconsistentRepositoryDataException` in repos): see `docs/development/iri-handling.md`.
- For a fixed IRI in main code, use the ready value in `KnownIris`; never make a typed IRI from a constant yourself: see `docs/development/iri-handling.md`.
- V3 endpoints: only definition IRIs (ontology, class, property, which have schema-dependent representations) are accepted as `IriDto` and read via `RequestIris` in the RestService. Simple IRIs (`ProjectIri`, `UserIri`, `ResourceIri`, `ValueIri`, …) use the typed value object directly in the endpoint definition: see `docs/development/v3-iri-handling.md`.

### Error handling

- Recoverable failures travel in the ZIO error channel (`ZIO.fail`, `.someOrFail`); invariant violations use the `die` family with a message (`ZIO.dieMessage`, `.orDieWith`); `throw` only inside non-effectful code wrapped by an upstream `ZIO.attempt`.
- **Never add a variant to the shared `BaseEndpoints.errorOutputs`.** It is attached to every endpoint in the API, and a typed variant serializes the exception's `message` verbatim — so one added line makes that message readable from every route, including unauthenticated public ones (the `oneOfDefaultVariant` catch-all discards it). Declare the variants on the endpoint that produces them with `errorOutVariantsPrepend` (precedent `V3BaseEndpoint.scala`), and enumerate **every** outcome: one without a variant falls through to the catch-all and is answered as a generic `500`. The one exception is the triplestore failures that every route can produce: the `503` for a lost connection (a value matcher on `FusekiAvailability.isConnectionLevel`) and the `503` and `504` for a write that was not sent or has an unknown outcome (a value matcher on `WriteFailure.of`). Their bodies are fixed and serialize no exception message.
- Full rules — fail vs die, typed `IO[E, A]` vs `Task[A]`, V3 typed errors, the legacy `throw` carve-out — in `docs/development/error-handling.md`.

### SPARQL

Never concatenate query strings. Queries use the `sparql"..."` interpolator from
`modules/sparql-builder/` (whole-query templates; typed holes: an `Iri`, a typed IRI such as `ResourceIri`, a
`Variable` or a `Literal`; `Fragment` composition for dynamic structure). See
`docs/development/sparql-queries.md`.

- **One explicit template per query.** Prefixes written out in every template, no pulled-out `prefixes` val, no
  fragment-returning local vals/defs; only typed values are prepared outside the template, and dynamic structure is a
  closure inside its hole (multi-line is fine). Exception: a part that would otherwise need a comment (e.g. one case of a large type dispatch) gets a named function. See `docs/development/sparql-queries.md`
  § Keep the query readable: one explicit template per query.

- **Carve-out — the admin SPARQL passthrough.** `POST /admin/sparql/query` forwards a client-supplied query string to the store on purpose: being transparent is its contract, so it must not parse, validate or rewrite the SPARQL it carries, and no builder applies. This is the only such surface; everything else builds queries. See `docs/03-endpoints/api-admin/sparql-passthrough.md`.

- **Selective patterns before OPTIONALs, in the same flat group.** OPTIONALs are left-joins evaluated in document order; a restriction placed after them is evaluated over the whole class (prod incident DEV-6796: ~150ms → ~700ms tile loads). Beware: `pattern.and(group)` nests (`{ pattern . { … } }`) instead of splicing. See `docs/development/sparql-queries.md` § Pattern Order and Query Performance.
- **Anchor property paths.** A `*`/`+` path whose variables are not bound by *preceding* patterns cross-joins everything matched so far against the whole closure (audit DEV-6803: >60s vs 0.4s). Odd-looking patterns next to a path are usually the anchor — load-bearing, don't "clean up" (measured: 19ms → ~15s). Don't inline large closures as `VALUES` either (measured: 2s → >60s).
- **`FILTER NOT EXISTS` for per-row guards; GRAPH-scope scans, not lookups.** Un-scoped `MINUS` materializes union-wide sets (DEV-6803: 27s → ~200ms). Bound-term lookups don't need a `GRAPH` clause; class extents, unbound-predicate scans, and aggregation inputs do. `GRAPH <projectDataGraph>` **replaces** `attachedToProject` — drop the join (DEV-6827: 5.4×), except that a GRAPH-scoped Gravsearch Lucene lookup keeps the main resource's `attachedToProject` (ADR-0012).
- **No redundant per-row work.** Drop `DISTINCT` that provably can't dedup (always a no-op over `GROUP BY`; verify by byte-comparing outputs). Per-subject min/max: `GROUP BY` + aggregate, not a nested `NOT EXISTS` anti-join (O(k) vs O(k²), DEV-6827). Before rewriting a slow query, isolate compute with a `COUNT(*)` wrapper — result size can't be fixed in the WHERE clause (DEV-6821: 5s compute inside a "26s" query).
- **Shape-changing inputs are query changes.** Adding a property to `AbstractEntityRepo.entityProperties` adds an OPTIONAL to every generated entity query — review the pinned/golden query diff, not just the mapping code. Hot-path builders without a pinned/golden spec get one.

### Ontology & RDF

- Overridable project-wide defaults: `hasDefault*` in the ontology, `default*` as payload key (precedent `default_permissions`, `hasDefaultDataAuthorship`). Details in `docs/development/code-conventions.md` § Ontology Conventions.
- Stored values that fail validation on read: skip + `ZIO.logWarning` — never 500 the whole read, never drop silently. See `docs/development/error-handling.md` § Reading persisted data leniently.
- Changing `knora-base.ttl` / `knora-admin.ttl`: version-bump rules (incl. when *not* to bump; changes to existing data are maintenance actions, never done at startup) in `docs/05-internals/development/updating-repositories.md` § Changing the Built-in Ontologies. Generated fixtures (e.g. `knoraApiOntologyWithValueObjects.jsonld`) are rewritten by `OntologyFormatsE2ESpec` — never hand-edited.
- Single-graph updates use `` .`with`(graph) `` so the WHERE is graph-scoped too — an ungraphed WHERE silently no-ops on stores without a union default graph. Invariant + `USING`/`GRAPH` caveat in `docs/development/sparql-queries.md`.
- Three write paths persist `knora-base:hasTextValueType` from the shared `TextValueType.hasTextValueTypeIri`, and format decimals through `ValuesValidator.canonicalDecimal`: v2 create (`ResourcesRepoLive`), v2 add-value (`InsertValueQueryBuilder`), v3 bulk import (`OntologyTransformer`). Change the shared helper, not one site. See `docs/development/text-value-type-parity.md`.
- The v2 create/add-value path and the v3 bulk-import path both validate and canonicalize `knora-base:valueHasGeolocation` through the shared `Geolocation.parse` / `Geolocation.toStoredLiteral`: `GeolocationValueContentV2` (`ValueMessagesV2`) and `OntologyTransformer.convertGeolocationValues`. Change the shared helper, not one site.
- SHACL shapes (`modules/webapi/src/main/resources/shacl/`): complex-constraint shapes (`sh:or`/`sh:not`/conditional) carry `sh:description`, never `#` comments; forbid a single case with `sh:not`, not an `sh:or` allowlist; `sh:message` on the failing property, not the node shape; place a new value predicate's constraint in `data-shapes.ttl` (universal) or a mode layer. See `docs/development/shacl-shapes.md`.

### Observability

When adding or changing tracing/telemetry (spans, span attributes, metrics), read `docs/observability/` first — don't re-derive the pattern. Follow `docs/observability/instrumentation-recipe.md`: one root `INTERNAL` span per vertical plus bounded-name stage spans, a **bounded** query shape on the root (never raw query text, instance IRIs, or user IDs as attributes), and the load-bearing `UNSET` failure status-mapper that keeps `cause.prettyPrint` (user data) out of the span status. `docs/observability/using-grafana.md` covers reading/querying traces in Grafana and from Claude Code via the Grafana MCP server.

### Scala idioms

- Collapse an `Option` with `opt.fold(default)(f)`, not `opt.map(f).getOrElse(default)`. Details + argument-order note in `docs/development/code-conventions.md` § Scala Idioms.

### Imports & formatting

- No fully-qualified class names in code bodies — import at the top of the file.
- scalafmt orders and groups imports (`just fmt`); don't hand-order them. Unused imports fail the compiler
  (`-Wunused:all -Werror`).
- Format with `just fmt`; CI runs `just check` (both scalafmt via the Bazel rules_scala toolchain).
- Every source file carries the Apache-2.0 + SPDX header (checked by `//tools/license:spdx_header_check`,
  inserted by `just header-fix`).
- `just check` also fails on `@unused` on a `User` parameter and on `SystemUser` in a main-source file outside
  the allow-lists in `tools/lint/` (`//tools/lint:check_authz`, ADR-0013). Use the user in an authorization
  check rather than silencing it; read as `SystemUser` only to prefetch, then check the caller's permission.

### Versions single-sourced (image tags, deps)

Surface version values through the build graph, not duplicated strings or compiled `BuildInfo`.
`BuildInfo` is for cosmetic reporting (the `/version` endpoint); a *functional* consumer (e.g.
`FusekiTestContainer`, which launches the image) gets its value via a normal Bazel dependency (the test
target's `env`), not by reading a version-report object.

- Prefer deriving a value from the artifact itself over a redundant copy: the **sipi** version is read
  from the pinned base image's `org.opencontainers.image.version` OCI label
  (`//tools/buildinfo:oci_config_label`); the MODULE.bazel digest is its sole source.
- The **fuseki** image is tagged with the **release-please** (git) version like knora-api — not by a
  hand-typed tag — but no git value is stamped into its labels, so an unchanged image keeps its digest.
  The one thing declared in-repo is the **Jena dist (jar) version** (`FUSEKI_DIST_VERSION` in
  `MODULE.bazel`), which drives the `@fuseki_dist` tarball URL, the `/version` report, and the image's
  OTLP `service.version` resource attribute (which surfaces the deployed engine version in Grafana). It
  reaches BUILD files via a module extension → generated `@dsp_image_versions//:defs.bzl` (BUILD files
  can't `load()` MODULE.bazel directly).
- Dependency versions: `MODULE.bazel`'s `maven.install` is the sole source, updated by hand (Renovate is
  disabled in `.github/renovate.json`); the lock is re-pinned by `bazel run @unpinned_maven//:pin`.
- GitHub Actions: every `uses:` of an action names a full commit SHA with its release in a trailing comment
  (`@<sha>  # vX.Y.Z`), never a tag or a branch, which upstream can move under us; this repository's own
  actions are called by local path (`./.github/actions/...`). The repository setting *Require actions to be
  pinned to a full-length commit SHA* fails any run that uses an unpinned action, our own included; the
  version comment, which Dependabot (`.github/dependabot.yml`) updates with the pin, is checked in review.

### Code style (formerly Codacy-enforced)

These conventions apply to new/changed **production** source (`src/main`); they are no longer
CI-enforced (Codacy static analysis was removed from this repo), but keep following them.

- **ASCII only** in source — no smart punctuation (`…`, `→`, `≥`, curly quotes); write `...`, `->`, `>=`. (The `©` in the licence header is exempt.)
- **Prefer immutable `val`s and recursion / collection combinators** over `var` and `while`. This isn't an absolute ban — a mutable loop is fine where it is genuinely the clearest option (e.g. a tight byte-copy loop) — but reach for `@tailrec` / folds first and only keep a `var`/`while` when it really reads better.
- **Methods ≤ 50 lines** in production source — split long ones. (This rule is intentionally **not** applied to tests: long ZIO `spec` methods are fine.)

### Comments

- A comment states what the reader must not break, never what the session discovered. Test: would it still be true and useful for someone who never saw the change that added it?
- Keep: an invariant a reader would otherwise break, a non-obvious third-party contract (lifetime, ownership, error/return semantics), the public API contract. One or two sentences each.
- Move out: what a change fixed or a test caught → commit body or PR; probe tables, benchmarks, corpus counts → `docs/` or a learning; a rejected alternative → a docs page or ADR, leaving one line and a link in the source.
- Delete: restatements of the code below, history ("previously", "now uses", "was changed to"), and any REQ id, user story, or plan-phase reference. A `TODO` without an issue id belongs in the tracker. A doc comment on an item a caller reaches is not a restatement: it is API surface, measured against what a caller needs rather than against the line below it.
- A PR description describes the code and the diff, never the commit history. "Commit 1 did X, commit 2 fixed Y" describes the journey.
- A "why" longer than about five lines belongs in a file; the comment becomes a pointer to it. A block past ~12 lines is a routing signal.
- Delete by default, when adding and when trimming: per sentence, name what a reader breaks without it, cut the ones with no answer, unclear included, and hold each survivor to one or two sentences.
- Doc comments use Scaladoc (`/** ... */`).
- Formats with no doc-comment tool (yaml, Bazel, shell, TOML, lua, sql) carry the same rule. Exception: a `justfile` recipe's preceding comment is its `just --list` help text, so it is user-facing and stays.

### Naming in human-readable text

The legacy name "Knora" lives on in packages (`org.knora.webapi`) and class names — leave them. The same applies to the `knora-base` / `knora-admin` ontologies, which were never renamed and are in active use: identifiers that refer to them (e.g. a `toKnoraBaseOntology` method) keep the name — renaming them would be misleading.

Do **not** use "Knora" in free-form human-readable text — commit messages, PR titles, docs prose, comments, spec files, or learning documents. Use "dsp-api". (Code identifiers that name a real Knora package, class, or ontology are exempt, per above.)

## Testing Conventions

- **Every feature is tested.** Logic (parsers, query builders, services) gets unit tests; user-facing behaviour gets an integration/E2E round-trip (write → read-back reflects the change). "It compiles" is not coverage — a feature merged without tests should be flagged in review (see `REVIEW.md`).
- `@RunWith(classOf[DspZTestJUnitRunner]) class XSpec extends ZIOSpecDefault` (or `extends E2EZSpec`); `suite("X should")(test("...") { … })`; layers via `.provide(...)`. Use `TestAspect.withLiveClock` for time-dependent tests.
- A spec must be a `class` annotated `@RunWith(classOf[DspZTestJUnitRunner])` (`org.junit.runner.RunWith`, `org.knora.testrunner.DspZTestJUnitRunner`). Bazel's test discovery runs only classes with `@RunWith` or JUnit `@Test` methods: an `object` spec, or one without the annotation, compiles and is silently never run.
- New repo traits ship an in-memory companion under `modules/webapi/src/test/.../service/<Name>InMemory.scala`.
- Test data: prefer self-contained fixtures next to the component. Only fall back to shared `test_data/` sets when unavoidable. When adding to a shared set, verify an actual *instance* of the scenario exists — not just that the schema supports it.
- Repeated datatype triples are **unordered** — never assert their insertion order in tests (use sorted lists or sets; entity reads sort small literal lists at the read boundary, see `keywords` / `defaultDataAuthorship` in `KnoraProjectRepoLive`). If result order matters in production, it is `ORDER BY` in the query, not post-hoc sorting. See `docs/development/sparql-queries.md` § Repeated Properties Have No Order.
- Test locations: unit → `modules/webapi/src/test/scala/`; integration → `modules/test-it/`; ingest unit → `modules/ingest/src/test/scala/`; E2E (including `/ingest/`) → `modules/test-e2e/`; shared utilities → `modules/testkit/`.
- For large or generated string output (SPARQL, serialized responses), mix in `GoldenTest` and assert with `assertGolden(actual, "suffix")`. The expected value is stored next to the spec under `src/test/resources/`; regenerate with `rewrite = true` (or `rewriteAll = true`) and inspect the `git diff`. `modules/webapi` and `modules/sparql-builder` each carry their own `GoldenTest` (e.g. `modules/webapi/src/test/scala/org/knora/webapi/GoldenTest.scala`) with no other regeneration route, while specs in `modules/test-it` and `modules/test-e2e` use the testkit copy (`modules/testkit/src/main/scala/org/knora/webapi/GoldenTest.scala`), which can also be regenerated without a source edit via `--test_env=GOLDEN_REWRITE=1`. See `docs/development/code-conventions.md` § "Golden snapshot tests" for the full recipe. This is the **preferred** way to test query builders — not scattered `q.contains(...)` substring assertions (see `docs/development/sparql-queries.md` § Testing Query Builders).

## Commit Conventions

PRs are rebase-merged: curate the branch into one `type(scope): subject` commit per scope per slice (a plan phase,
or a feature within it, inside one `ARCH-MAP.md` component); the `Commit hygiene` check and `just commit-lint`
enforce the types, the mandatory scope, the 100-commit limit and a linear branch. Types, scopes, granularity, commit
bodies, stacks, the PR description and the checks before a merge: `docs/commit-conventions.md`.
Before writing a commit or PR title, read `git log origin/main` to match the current style. To pick reviewers, take
the recent authors of the touched files: `git log origin/main --format='%an' -n 20 -- <paths> | sort | uniq -c`.

## PR Template

`.github/pull_request_template.md`; what goes in each section is in `docs/commit-conventions.md`
§ PR description.

## Where to go for depth

- `docs/development/code-conventions.md` — full code conventions (services, value objects, three-tier API, naming, imports, STM, ZIO Test)
- `docs/development/error-handling.md` — fail vs die, typed errors, the `throw` carve-out
- `docs/development/iri-handling.md` — universal IRI handling rules
- `docs/development/v3-iri-handling.md` — V3 IRI conventions
- `docs/development/value-types.md` — `StringValue` / `WithFrom` pattern
- `docs/development/text-value-type-parity.md` — three-write-path parity for text-value-type IRIs and scalar decimals
- `docs/development/sparql-queries.md` — SPARQL: the `sparql"..."` interpolator
- `docs/development/shacl-shapes.md` — SHACL shape files, layering, `sh:description`/`sh:not`/`sh:message` conventions, testing
- `docs/adr/0011-cross-context-access-ports-and-adapters.md` - how contexts may depend on each other (contracts, gateways, graph sovereignty, sagas)
- `docs/adr/0016-bulk-import-saga.md` - Bulk Import as a context run as a saga
- `docs/adr/` — architectural decisions
