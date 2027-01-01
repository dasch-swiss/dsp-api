# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Holiday branch (2026-12-24 until January 2027)

This checkout is based on `holiday-2026`, not on `main`. GitHub cannot reach DaSCH's servers over the holidays, so CI here
builds without the remote build server and runs only the most useful tests. **`holiday-2026` is never merged into `main`**;
every change reaches `main` through its own PR.

- **Start work:** from the tip of `origin/holiday-2026`, create and push a marker branch `holiday-2026-base/<branch>`, then
  create `<branch>` from the same commit. The marker never moves.
- **Open the PR** with the marker as its base, not `main` and not `holiday-2026`.
- **When the work is done**, fast-forward `holiday-2026` to the PR's last commit. If it has moved on, cherry-pick the PR's
  commits onto it instead. Never rewrite `holiday-2026` or force-push it.
- **Later fixes** go into the PR first, then onto `holiday-2026` as a cherry-pick.
- **Run formatting, linting and commit checks locally**; CI does not run them here.
- **Do not delete a marker** while a PR uses it as base.
- **In January**, PRs merge in the order of their commits on `holiday-2026`. For each one, once those before it are merged:
  `git rebase --onto origin/main origin/holiday-2026-base/<branch> <branch>`, force-push with lease, change the PR's base to
  `main`, then delete the marker.

## Project Overview

DSP-API is the Digital Humanities Service Platform API - a Scala-based REST API for managing semantic data and digital assets in the humanities. 
The project uses ZIO for functional programming, zio-http as HTTP server and tapir for defining endpoints of the API, and integrates with Apache Jena Fuseki triplestore and Sipi media server.

## Frontend

The browser client DSP-APP (Angular, with the `@dasch-swiss/dsp-js` client library) lives in `frontend/`; there `frontend/CLAUDE.md`, `frontend/CONVENTIONS.md`, `frontend/ARCH-MAP.md` and `frontend/CONTEXT.md` apply, and `frontend/REVIEW.md` in review. Run its `just` recipes from `frontend/` in the `frontend` dev shell (`direnv allow` once in `frontend/`, or `nix develop ..#frontend --command just <recipe>`). Its Bazel targets are `//frontend/...` in the root module.

## Naming Conventions

The legacy project name **"Knora"** still appears in the codebase (package `org.knora.webapi`, class names like `KnoraGroupService`). This is acceptable in code — do not rename packages or classes without an explicit refactoring task.

However, **do not use "Knora" in human-readable text**: PR titles, commit messages, documentation, comments, spec files, or learning documents. Use "dsp-api" instead.

## Commits and PRs

PRs are rebase-merged, so every branch commit lands on `main` verbatim: curate the branch before merge, into one
`type(scope): subject` commit per scope per slice. The rules (types, scopes, granularity, commit bodies, stacks, PR
description, the checks before a merge) are in `docs/commit-conventions.md`; check with
`just commit-lint`.

## Specs

dsp-api specs (project briefs, PRDs, implementation plans, design docs, execution journals) live in
`docs/specs/`, one folder per piece of work, using the same folder and file naming as
[`dasch-specs`](https://github.com/dasch-swiss/dasch-specs) so an artifact can move between the two unchanged.
Platform-wide specs that span several repos stay in `dasch-specs`; a spec whose primary subject is dsp-api
belongs here even when it touches another repo.

- **Folder:** `docs/specs/YYYY-MM-DD-{slug}/`, dated when the work starts; `{slug}` lowercase alphanumeric and
  hyphens (at most 60 chars). All artifacts of one piece of work go in its folder.
- **Files:** `NN` is a 2-digit sequence per folder (`01`, `02`, ...; the next free number):
    - project brief: `00-project-brief.md` (`00` is reserved for it; at most one per folder)
    - PRD: `NN-{topic}-PRD.md`
    - plan: `NN-{type}-{topic}-plan.md` (`{type}` a conventional-commit type, e.g. `feat`, `fix`, `perf`)
    - execution journal: `<plan file name without .md>-journal.md`, next to its plan
    - design doc: `NN-{topic}-design.md`
- **Assets:** supporting files (images, measurement scripts, raw results) go in an `assets/` subfolder of the
  work's folder, referenced relatively.
- **Frontmatter** (YAML): `title`, `date`, `author`, `status: draft | reviewed | approved | implemented`, and
  `repositories:` listing the *other* code repos the work modifies (never dsp-api itself).
- **Reference direction is one-way; specs are a sink.** A spec may link out to code, docs and ADRs, but nothing
  outside `docs/specs/` may link into a spec, and a new spec should reference durable artifacts rather than
  another spec. Flatten test: `grep -rn "docs/specs/"` over everything except `docs/specs/` returns nothing.
  Enforcement: review.
- `docs/specs/` is excluded from the mkdocs site (`exclude_docs` in `mkdocs.yml`); specs are repo context, not
  published documentation. They are still tracked markdown, so `just check` lints them.

## Learnings

Learnings (the documents `/eng:workflows:compound` writes) live in `docs/learnings/<category>/<slug>.md`, beside
`docs/specs/` and likewise excluded from the mkdocs site. They stay in this repo, never in `dasch-specs`, whatever
the compounding skill's routing says, and land in the PR whose work they describe, as a `docs` commit scoped to the
component they are about. Categories are the eng learnings categories (`configuration-errors`, `build-errors`,
`test-setup`, ...), created on demand.

## Build System & Commands

### Core Build Tool

- **Primary**: `just` (command runner) - the canonical entry point for build, test, image, CI, and
  local-dev tasks (stack lifecycle, DB init, cleanup); it wraps Bazel. Run `just --list`.
- **Build of record**: `bazel` (via the Nix dev shell). sbt has been removed; everything (compile,
  test, images, formatting, linting) runs through Bazel. For the fast edit → diagnostics loop, prefer
  the `metals` MCP tools (see below) over shelling out to `bazel build`.

### Essential Development Commands

**Testing:**

- Run a single test target: `bazel test //modules/webapi:test` (filter with `--test_filter=TestClassName`; the filter is a Java regex, so a
  leading `*` fails the run)
- Run one module's tests: `bazel test //modules/webapi:test`
- Integration tests use `latest` Sipi image by default. To use exact git version locally, set `SIPI_USE_EXACT_VERSION=true` or build with `just docker-build-sipi-image`.
- `just test-unit` - Run all pure-JVM unit tests (webapi, ingest, bagit, jwt, shacl-validator, sparql-builder, test-runner) and
  `openapi_files_test`, which fails when an API change needs `just -f frontend/justfile openapi-generate`
- `just test-it` - Run integration tests (requires Docker)
- `just test-e2e` - Run end-to-end HTTP API tests (requires Docker)

**Code Quality:**

- `just fmt` - Format Scala (scalafmt via Bazel) and apply Apache-2.0 SPDX headers
- `just check` - Check formatting + license headers + markdown (the CI gate; no writes)
- Import organization is handled by scalafmt (`.scalafmt.conf`); unused imports are caught by the
  compiler (`-Wunused:all -Werror`). scalafix was removed with sbt.

**Building:**

- `bazel build //modules/webapi:webapi` - Compile a module (or use the metals `compile-module` tool)
- `just docker-build` - Build the dsp-api/sipi/ingest Docker images (Fuseki excluded)
- `just docker-build-dsp-api-image` - Build only the API Docker image

**Local Development Stack:**

- `just stack-start` - Start the full stack (Fuseki, Sipi, API)
- `just stack-start-dev` - Start stack without API (for development)
- `just stack-stop` - Stop the stack
- `just stack-init-test` - Initialize with test data

### Bazel & the Nix dev shell

All three container images (`knora-sipi`, `knora-api`, `apache-jena-fuseki`) build with **Bazel** (`rules_oci`).
Ingest has no image of its own: dsp-api serves it under `/ingest/` (`modules/ingest` is a library).
Bazel is provided through a **Nix dev shell** (`flake.nix`) that puts `bazel` (a bazelisk wrapper;
the version is pinned in `.bazelversion`), a JDK 25, `just`, and `crane` on `PATH`.

- **Enter the shell:** with `direnv` it loads automatically on `cd` into the repo (`.envrc` runs `use flake`; run `direnv allow` once). Without direnv, prefix commands with `nix develop --command`, e.g. `nix develop --command just docker-build-sipi-image`.
- `just docker-build-sipi-image` / `just docker-build-dsp-api-image` build the image and load it
  into the local Docker daemon (`:latest` plus the git-describe version tag); each runs
  `bazel run //modules/<sipi|webapi>:load`. `just docker-publish-*` variants build + push the
  multi-arch image via `bazel run //modules/<m>:push`.
- `bazel build //modules/webapi:image_amd64` - build the knora-api image directly;
  `bazel run //modules/webapi:load` loads it into the local Docker daemon at the same `:latest` tag
  `docker-compose.yml` uses.
- Fuseki's recipes (`just docker-build-fuseki-image`/`just docker-publish-fuseki-image`) build and
  publish the fuseki image with Bazel (`//modules/fuseki:load`/`:push`), same as the other two.
- CI runs entirely through `just` and `bazel test`, pointed at the shared **NativeLink RBE backend**
  (`dasch-remotebuild-prod-01`) for a remote cache + executor. See `docs/development/rbe.md`.
  sbt has been fully removed: formatting/linting is the rules_scala scalafmt toolchain, license
  headers are `//tools/license`, and dependency updates are made by hand in `MODULE.bazel`, the sole
  version source (Renovate is disabled in `.github/renovate.json`).

## Architecture

Architecture map: see `ARCH-MAP.md` (components, globs, boundary rules); load on demand for blast-radius and
boundary questions, never import it here. Domain vocabulary: `CONTEXT.md` (index) and `docs/contexts/*/CONTEXT.md`.

### Module Structure

- `modules/bagit/` implements BagIt packages per RFC 8493 (<https://www.rfc-editor.org/rfc/rfc8493>).
- The slices under `modules/webapi/src/main/scala/org/knora/webapi/slice/` are not uniform. Most REST code lives
  centrally in `slice/api/{admin,v2,v3,management}`; only some slices (e.g. `export`, `fair`) have their own `api/`.
  Within a slice, `domain/` holds business logic and models and `repo/` data access; `ports/`, `service/` and
  `infrastructure/` also occur. `ARCH-MAP.md` has the component map.

### Key Design Patterns

- **Functional Programming**: Heavy use of ZIO effects
- **Repository Pattern**: Data access abstraction
- **Service Layer**: Business logic separation
- **Dependency Injection**: ZIO layers for service composition
- **Value Types**: Use `Value[A]` (e.g. `StringValue`, `BooleanValue`, `IntValue`) to make domain models type-safe with validated construction. See `docs/development/value-types.md` for details.

## Testing Guidelines

**If the implementation plan involves adding test data**, apply this check before choosing where to add it:

1. **Verify instances, not just schema.** Confirm whether existing test data instances already exercise the scenario — finding that the schema supports a case is not sufficient.
2. **Discover self-contained fixtures first.** Check if the component under test has its own fixture files before adding to a shared dataset. Shared datasets are loaded by many tests; a single new record can cause cascading failures across unrelated specs.

## Development Environment

### Prerequisites

- [Nix](https://determinate.systems) (with flakes) + `direnv` — the only toolchain install needed;
  the dev shell it loads provides `bazel`, JDK Temurin 25, `just`, and `crane` (see "Bazel & the Nix
  dev shell" above)
- A Docker-compatible container runtime: Docker Desktop, colima, OrbStack or another one; each developer picks
  their own. **Never assume Docker Desktop.** Before a run that needs containers (`just test-it`, `just test-e2e`,
  image loads, the local stack), check what is available, e.g. `docker context ls`, `docker info`,
  `colima status`. See "Container runtime" in `docs/05-internals/development/building-and-running.md`.
- If a Bazel command fails with "credentials not found in native keychain" while it pulls a base image, run it
  with `DOCKER_CONFIG="$(mktemp -d)"`. Cause and fix: `docs/05-internals/development/building-and-running.md`.

Bazel (via the Nix dev shell) is the only build tool — sbt has been removed. Scala 3.8.4 is pinned in
`MODULE.bazel` (`scala_config`).

### Local Development

1. Start the development stack: `just stack-start-dev`
2. This provides Fuseki (port 3030) and Sipi (port 1024)
3. Run the API locally via IDE or `bazel run //modules/webapi:app`
4. API will be available at <http://localhost:3333>

### Testing Against the Dev Database

When changes are hard to test with local test data (e.g. they need realistic data), run the API against the remote dev Fuseki:

1. Create a `.env` file in the repo root with `DEV_DB_PASSWORD=<password>` (this file is git-ignored). Passwords can be found in [ops-deploy/host_vars](https://github.com/dasch-swiss/ops-deploy/tree/main/host_vars).
2. Run `just run-with-dev-db`
3. The API will start connected to `db.dev.dasch.swiss` via HTTPS

### Scala language intelligence (Metals MCP)

This repo ships a checked-in `metals` MCP server intended to give agents Scala language intelligence
(compiler diagnostics, type-aware usage search, symbol docs and lookup). **When it is working, prefer
the `metals` MCP tools over shelling out to `bazel build`** — `compile-file` / `compile-module` and
`get-usages` are incremental and return structured results. For setup, the full tool list, and the
worktree/LOOM caveats see `docs/development/metals-mcp.md`.

**Bazel-9 note:** Metals connects to Bazel via **bazel-bsp**, whose bundled aspect (in bazel-bsp 4.0.x)
isn't Bazel-9-compatible out of the box. Two local fixes make it work: a macOS-scoped
`--incompatible_autoload_externally` flag in `.bazelrc` (restores the `JavaInfo`/`CcInfo` globals Bazel 9
removed) and a `bazel_binary` wrapper (`tools/metals/bazel-bsp-wrapper.sh`) that re-applies a struct→provider
patch to bazel-bsp's `core.bzl` on each invocation. So `compile-file`/`compile-module`/`get-usages` all work.
This is **not** a rules_scala 7.x issue. It's a vendored patch to bazel-bsp — track scalameta/metals#8268 and
remove it once upstream supports Bazel 9. Bootstrap in a fresh worktree: `just metals-bootstrap`, then the
metals `import-build` tool. Full details in `docs/development/metals-mcp.md`.

## Common Development Tasks

### Adding New Endpoints

1. Define endpoint in the appropriate `*Endpoints.scala`, starting with its HTTP method (`.get`, `.post`, …) —
   the endpoint bases expose nothing else until one is chosen
2. Connect endpoint definition with server logic in `*ServerEndpoints.scala`
3. Register in the API's aggregator (`AdminApiServerEndpoints.scala` for admin)
4. Add unit/integration tests mirroring the main structure
5. If the change adds or removes a model or an API tag, run `just -f frontend/justfile openapi-generate` and commit `frontend/tools/openapi/openapi_files.bzl` when it changed; the app's client is generated from this API's spec at build time, and `just test-unit` and `DSP-APP Unit tests` fail on a stale list. An endpoint's `.example(...)` stays a constant (`CONVENTIONS.md`). See the `update-openapi-client` skill

### Bumping the SIPI version

See "Docker Image Versions" in `docs/05-internals/development/third-party.md`.

## Development Guidelines

### Writing SPARQL queries

Never build SPARQL with String concatenation or `s"..."` interpolation.
Queries use the in-house `sparql"..."` interpolator from `modules/sparql-builder/`
(whole-query templates with typed `Iri`/`Variable`/`Literal` holes; dynamic structure via
`Fragment` composition). For details see
`docs/development/sparql-queries.md`.

### Development Conventions

When writing code, follow the conventions outlined in `docs/development/code-conventions.md` for consistency across
the codebase. This includes structuring test suites, naming conventions, and using ZIO Test features effectively.

See also `CONVENTIONS.md` (work-phase agent reference card — code/testing/commit conventions, with pointers into
`docs/development/`) and `REVIEW.md` (review-phase checklist). Update these alongside `docs/development/` whenever a
convention changes.

### Observability

When working on observability — OpenTelemetry tracing, spans, metrics, or anything that emits or
reads telemetry (e.g. instrumenting a responder, adding span attributes, debugging a slow request via
traces) — read `docs/observability/` first. Key entry points:

- `docs/observability/index.md` — what is instrumented and where the traces live.
- `docs/observability/instrumentation-recipe.md` — the mandatory pattern for adding per-stage tracing
  to a responder (root + stage spans, bounded query shape, sanitized errors, `exit_reason`). Follow
  it rather than re-deriving; the load-bearing `UNSET` status-mapper rule prevents leaking user data
  into span status.
- `docs/observability/gravsearch-trace-runbook.md` and `docs/observability/traceql-recipes.md` — how
  to read traces and query them in Grafana.
- `docs/observability/using-grafana.md` — how to run those queries in the Grafana UI and from Claude
  Code via the Grafana MCP server.

### Markdown Formatting

After editing any markdown files, run `just check`. Its markdownlint step is the CI gate and covers every markdown
file tracked by git except the generated CHANGELOGs and `frontend/docs/`, which `just docs-lint` in `frontend/`
lints with the app's config (the `markdownlint` binary comes from the Nix dev shell).

### IRI Handling

Universal rules for constructing typed IRI value objects (e.g. `ResourceIri`) from strings — see
`docs/development/iri-handling.md`. Key rules:

- Never call `unsafeFrom` in responders or RestServices — use `ZIO.fromEither(Xxx.from(...))`.
- Map conversion errors to the right failure type per layer: `BadRequestException` in RestServices,
  domain errors in services, `InconsistentRepositoryDataException` in repos.
- Never `.die` on an IRI conversion failure — a malformed client IRI is a 400, not a 500.
- Prefer converting at the API boundary so services/responders receive typed IRIs.

### V3 API — IRI Handling

When adding or modifying v3 endpoints that accept IRI parameters, follow the two-category model
described in `docs/development/v3-iri-handling.md`:

- **Simple IRIs** (e.g. `ProjectIri`, `UserIri`): use the typed value object directly in endpoints.
- **SmartIri-backed IRIs** (ontology, class, property IRIs): accept as `IriDto` in endpoints, convert via `IriConverter` in the RestService.
