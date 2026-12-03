---
title: "feat: Build the app's API client and E2E from the same dsp-api commit"
type: feat
date: 2026-12-03
author: "Marcin Procyk"
status: implemented
linear: DEV-8149
linear_project: move-dsp-app-into-the-dsp-api-repository-36d51c6894df
---

# feat: Build the app's API client and E2E from the same dsp-api commit

## Overview

The app lives in `frontend/` since 2026-12-02, but it still meets the API only through deployed artifacts: its client is generated from a vendored copy of the DEV API's OpenAPI spec, and its E2E suite runs against the published `daschswiss/knora-api:latest` image. This plan makes both come from the tree under test. A Bazel target emits the API's spec, the client is generated from that target, the E2E stack runs the images built from the checkout, and the spec-sync workflow with its bot auto-approval is removed.

## Problem Statement / Motivation

- **The client trails the API by a DEV deploy.** `frontend/libs/vre/3rd-party-services/open-api/dsp-api_spec.yaml` is refreshed by `app-openapi-sync.yml` from `https://api.dev.dasch.swiss/api/docs/docs.yaml`. An app change that needs a new endpoint waits for the API merge, the DEV deploy, the bot's spec-bump PR and its merge.
- **E2E does not test the PR's API.** `just e2e-stack-start` runs `docker compose up -d sipi api` on `:latest` images (`.github/workflows/app-ci.yml`, "Start the API in the background"). An API change that breaks the app is found after the merge.
- **An API-only PR runs no app job.** `app-ci.yml`'s `changes` job counts `frontend/` and shared build files only, so `modules/webapi/**` never reaches the app's build or E2E.
- **A bot merges to `main` unreviewed.** The sync needs a GitHub App token with `contents: write` and a `pull_request_target` workflow that approves its PRs.

ADR-0015 names this as the reason for the move: "a later change can generate the app's client from the API built in the same commit and run E2E against it."

## Proposed Solution

1. **`//modules/webapi:openapi_spec`** emits `openapi.yaml` at build time. A generator `main` in package `org.knora.webapi.slice.api` builds `ApiModule.layer` and renders `Endpoints.serverEndpoints` with `OpenAPIDocsInterpreter`. It gets the real configuration (the checked-in defaults with the fixed overrides listed under Technical Considerations), the real endpoint scaffolding the endpoint classes read while they are built, and stubs for services, which the endpoints' logic closures capture and never call. A `genrule` runs it on the target-configuration jars with `block-network`. The generator has its own source folder and target, so it is not in the API image.
2. **The built spec replaces the vendored one.** `//frontend/libs/vre/3rd-party-services/open-api:generated` and `:generated_tree` take `//modules/webapi:openapi_spec` as `--input-spec`. The vendored spec goes, and with it everything that kept it current: `app-openapi-sync.yml`, `app-auto-approve-bots.yml`, `check-openapi-sync.sh`, and the `openapi-check` and `openapi-update` recipes.
3. **The E2E stack runs the checkout's images.** The E2E job loads `//modules/webapi:load`, `//modules/sipi:load` and `//modules/fuseki:load` before `docker compose up`, so `:latest` in `docker-compose.yml` is the local build, and the stack recipe checks that the running API container uses the image just loaded.
4. **API changes run the app jobs that depend on the API.** The `changes` job in `app-ci.yml` gets an `api` output; `DSP-APP Unit tests` (which builds the app against the new client) and `DSP-APP E2E tests` run when either `app` or `api` is true.

## Alternative Approaches Considered

- **Dump the spec from a running API** (start the stack in an action, `curl /docs/docs.yaml`). Rejected: the API needs Fuseki to start, so the action cannot be sandboxed, cached or run remotely, and the client would be built from a non-reproducible input.
- **Expose pure endpoint descriptions and use `fromEndpoints`.** The `*ServerEndpoints` classes (about 30) would each need a second list next to `serverEndpoints`. Rejected: a wide refactor for the same output; the stub layer needs no change to production classes.
- **Keep the vendored spec and add a test that it equals the built one.** Cheaper to build, but every API PR that changes an endpoint would have to commit a regenerated 22,000-line file, and the file would stay a second source of truth. Rejected for that reason; the checked-in file list (below) is the one generated artifact that stays.
- **Run every app job on every API change.** Rejected: lint, Storybook and Pixeleye do not depend on the API; only the build and E2E do.

## Technical Considerations

### What the generator is built from

- **Real configuration, fixed.** Endpoint classes read configuration when they are constructed, and the values reach the spec: `ResourcesEndpoints` puts `maxBatchSize` and the graph depths into validators and descriptions, `SparqlPassthroughEndpoints` reads the triplestore settings. The generator therefore loads `AppConfig` from the checked-in `application.conf` defaults, never from the action's environment: not `AppConfig`'s own `ConfigFactory.load()` (`config/AppConfig.scala:392`), which resolves the `${?ENV}` substitutions, but `ConfigFactory.parseResources("application.conf")` resolved with `ConfigResolveOptions.defaults().setUseSystemEnvironment(false)`. The overrides are applied with `withValue` on that Typesafe config, so `AppConfig`'s validators still run, and before `AppConfig.projectAppConfigurations`, because `FairServerEndpoints` reads the projected `FairConfig`. It overrides exactly these values:
    - `allowSparqlPassthrough = true` and `allowReloadOverHttp = true`: `SparqlPassthroughServerEndpoints` and `StoreServerEndpoints` are empty otherwise. The client covers every endpoint the API can serve.
    - `fair.appExternalBaseUrl` set: `FairServerEndpoints` is empty otherwise.
    - The external host and port stay at their defaults, which fixes the cookie security scheme's name (`Authenticator.calculateCookieName()` encodes them; the vendored spec carries DEV's).
- **Real endpoint scaffolding, stubbed services.** The generator wires its layer with `ZLayer.make[ApiModule.Provided]`, which rejects a missing member of `ApiModule.Dependencies` at compile time and warns on a superfluous one (an error under `-Werror`), so the wiring stays in step with the type both ways. Members the endpoint classes read while they are built are real:
    - configuration: `AppConfig` and the projected configurations (`Resources`, `GraphRoute`, `FairConfig` and the rest), as above;
    - `BaseEndpoints`, from `BaseEndpoints.layer`: every endpoint class builds its values from it, and it uses its own services only inside lambdas;
    - `Authenticator`, as `AuthenticatorLive` over the real `AppConfig` with stubbed services: `AuthenticationEndpointsV2.scala:33` calls `calculateCookieName()` in the constructor, and a stub that returned a fixed name would change the cookie parameter silently;
    - `IngestServerEndpoints`, built from the real ingest handler and endpoint classes over stubbed ingest services. `IngestModule.endpointsLayer` cannot be reused (`Internals` has a `private[IngestModule]` constructor, `IngestModule.scala:60`), so the generator wires the handler layers itself, as that layer does.
  Every other member is a stub. ZIO cannot hold `null` in an environment (`ZEnvironment` stores services in a `ConcurrentHashMap`), so a stub is a non-null instance whose methods throw: a `java.lang.reflect.Proxy` for a trait, the constructor with `null` arguments for a class. A stub that is called fails the build; a wrong configuration value would change the client silently, which is why configuration is real.
- **No deploy values.** `info.version` is a constant (`BuildInfo.version` is stamped, and openapi-generator writes the spec's version into every generated file's header, so a stamped value would change the whole client on every commit), and no `servers` are emitted.
- **One render.** `DocsServer` renders through `SwaggerInterpreter`, which is `OpenAPIDocsInterpreter` with `OpenAPIDocsOptions.default` and `toYaml` (OpenAPI 3.1.0, as the vendored file). The generator and `DocsServer` share that render (options, `Info`, YAML encoding); `DocsServer` adds only the real version and its server.
- **Not in the image.** The generator's sources live in `modules/webapi/src/openapi/scala/`, outside `:webapi`'s `src/main` glob, in a `scala_library` of their own.
- **Run on the target-configuration jars.** A `run_binary`'s `tool` is built in the exec configuration (`cfg = "exec"` in bazel_lib's `run_binary.bzl`), which would compile `:webapi` and its Scala dependencies a second time; rules_scala's Scalac action does not support path mapping, so the two configurations share nothing. The spec is therefore a `genrule` whose `srcs` are the generator's runtime jars from `runtime_jars` (`tools/oci/defs.bzl:30`, as `:webapi_runtime_jars` uses it), run with `$(JAVA)` from `@rules_java//toolchains:current_host_java_runtime` (unverified — confirm during implementation; it must be in both `tools` and `toolchains`). The jars are platform-neutral, and the JVM is the executor's.
- **Dependencies.** `tapir-openapi-docs` and the YAML encoder are already in the Maven lock as transitive artifacts of `tapir-swagger-ui-bundle` and resolve as `@maven//:com_softwaremill_sttp_tapir_tapir_openapi_docs_3` and `@maven//:com_softwaremill_sttp_apispec_openapi_circe_yaml_3`; the generator library names them in its `deps`. `MODULE.bazel` and the lock do not change.

### The spec must be byte-stable

Four examples in the endpoint descriptions change between builds today and are fixed in Phase 1:

- `ListsEndpointsV2` builds its `listIri` example from `UuidUtil.makeRandomBase64EncodedUuid`.
- `UsersEndpoints` uses `UserIri.makeNew` (`slice/api/admin/UsersEndpoints.scala:40`), a random IRI.
- `ManagementEndpoints` uses `VersionResponse.current` as the `/version` example, and ingest's `MonitoringEndpoints` uses `InfoEndpointResponse.instance`; both carry stamped build values, which differ per commit in a `--stamp` build.

With a stable spec, an API change that leaves the endpoints alone rebuilds the spec action and stops there: the generated client and everything above it stay cached.

### Consequences for the app's build and CI

- **The app build depends on the API's Scala compile.** `bazel build //frontend/...` and every `frontend/justfile` recipe that depends on `openapi-generate` (`ng-serve`, `jest`, `lint`, `e2e` and others) build `:webapi` first, in the same configuration the API's own build uses. With the remote cache this is a download; without it, the first build pays the Scala compile.
- **The file list stays checked in.** `ng_project` needs sources by name, so `frontend/tools/openapi/openapi_files.bzl` lists the generated files and `just openapi-generate` rewrites it. A change that adds or removes a model must refresh it, and this now includes API changes by backend developers. Today a missing file fails the build but an extra one is dropped silently; Phase 2 adds a test that compares the list with `:generated_tree`. It runs in `DSP-APP Unit tests`, which Phase 3 runs for API changes.
- **`api` means what `build-and-test.yml` already means by it:** a changed file outside `frontend/`, here without documentation (`docs/`, `*.md`). A narrower filter (only `modules/webapi/src/main`) would miss a dependency bump in the Maven lock or a change in `tools/` that alters the spec or the image.
- **Pushes to `main`** run the app's unit tests and E2E for API-only changes too.
- **`app-deploy.yml` is not changed.** It publishes the app image when a push changed `frontend/`. An API-only change leaves the app's code as it was, and an app image whose client is older than the API is today's normal state; a change that needs both sides touches `frontend/` and publishes.
- **The stack's other images.** `alloy` (`grafana/otel-lgtm:latest`) is never built locally and is pulled as before, so the stack cannot run with `--pull never`. The recipe compares image ids instead.
- **E2E stays a `just` recipe and a CI job**, not a Bazel test (frontend ADR-0006: Cypress, its browser and the stack are not hermetic). The image loads run as their own step before the stack starts in the background: a second Bazel command in the same output base would wait for the app build's lock.
- **Runtime docs stay as they are.** `DocsServer` keeps serving Swagger with the real version, server and cookie name; it shares the `Info` with the generator.
- **Dependency direction.** A `//frontend/...` target now depends on a `//modules/webapi` build output. The root `ARCH-MAP.md` forbids only the reverse, but its text ("wire contract, not a code import", "single writer `app-openapi-sync.yml`") becomes wrong and is rewritten in Phase 4.
- **Accessibility:** no control or view changes.

## Implementation Phases

### One branch, one PR (dsp-api)

One commit per scope per phase; each phase builds and passes on its own, in this order.

#### Phase 1: The API emits its OpenAPI spec from a Bazel target

- [x] Replace the random UUID in `ListsEndpointsV2`'s `listIri` example with a constant IRI
- [x] Replace `UserIri.makeNew` in `UsersEndpoints`' example with a constant IRI
- [x] Replace `VersionResponse.current` in `ManagementEndpoints`' `/version` example with a constant sample
- [x] Replace `InfoEndpointResponse.instance` in ingest's `MonitoringEndpoints` example with a constant sample
- [x] Move the render out of `DocsServer` (the `Info` with title, summary and contact, `OpenAPIDocsOptions.default`, the YAML encoding) into a value that `DocsServer` and the generator share; `DocsServer` keeps setting the real version and its server
- [x] Add the generator `org.knora.webapi.slice.api.OpenApiSpecGenerator` under `modules/webapi/src/openapi/scala/`: a function that renders `Endpoints.serverEndpoints` with the shared render, a constant `info.version` and no `servers`, and a `main` that takes the output path and writes the result
- [x] Provide the generator's configuration: `AppConfig` and the projected configurations from the checked-in defaults, independent of the environment, with the three overrides under "What the generator is built from"
- [x] Provide `BaseEndpoints` from `BaseEndpoints.layer` and `Authenticator` as `AuthenticatorLive` over the real `AppConfig` with stubbed services
- [x] Provide the generator's ingest endpoints from the real ingest handler and endpoint classes over stubbed ingest services
- [x] Add a `stub[A]` helper (a throwing `java.lang.reflect.Proxy` for a trait, the constructor with `null` arguments for a class) and provide a stub for every remaining member of `ApiModule.Dependencies`, wired with `ZLayer.make[ApiModule.Provided]`
- [x] Add the targets to `modules/webapi/BUILD.bazel`: a `scala_library` `openapi_spec_lib` (`srcs` from `src/openapi/scala/`, `format = True`), a `runtime_jars` `openapi_spec_jars` over it, and a `genrule` `openapi_spec` (output `openapi.yaml`, tag `block-network`, `$(JAVA)` from the host Java runtime, visible to `//frontend/libs/vre/3rd-party-services/open-api:__pkg__`)
- [x] Run `bazel aquery 'mnemonic("Scalac", deps(//modules/webapi:openapi_spec))'`; `:webapi` appears in one configuration only
- [x] Add a unit test in `//modules/webapi:test` (it gains `:openapi_spec_lib` in its `deps`) that renders the spec with the generator's function: it contains a path from each endpoint group (`/admin/`, `/v2/`, `/v3/`, ingest, fair, management), `postAdminSparqlQuery` and the store reset operation. It catches a group or a gated endpoint that silently drops out, and runs in `just test-unit`, which lists its targets
- [x] Build `//modules/webapi:openapi_spec` with `--stamp` at `HEAD` and at an empty commit on top of it, and once more with `--action_env=KNORA_WEBAPI_ALLOW_SPARQL_PASSTHROUGH=false`; the three `openapi.yaml` files are byte-identical. It shows that neither stamped values nor the environment reach the spec
- [x] Add `docs/specs/2026-11-26-move-dsp-app-into-dsp-api/assets/spec-diff.sh`: it normalises two specs as `check-openapi-sync.sh`'s `clean_spec` does and prints the paths, operation ids, tags and `required` lists that differ
- [x] Run `spec-diff.sh` on the vendored spec (`info.version: v41.1.0`) and the built spec, and record the differences in the plan's journal. Each is one of: an endpoint whose definition `git diff v41.1.0..HEAD -- modules/webapi/src/main modules/ingest/src/main` changes, the store reset endpoint (off on DEV), the cookie parameter's name, a configuration limit. No other endpoint has a different operation id, tag or `required` list
- [x] Run `just test-unit`; it passes
- [x] Run `just check`; it passes
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 2: The built spec replaces the vendored one

- [x] Point `:generated` and `:generated_tree` in `frontend/libs/vre/3rd-party-services/open-api/BUILD.bazel` at `//modules/webapi:openapi_spec` as `--input-spec`
- [x] Delete `frontend/libs/vre/3rd-party-services/open-api/dsp-api_spec.yaml` and drop `inputSpec` from `openapitools.json`
- [x] Refresh `frontend/tools/openapi/openapi_files.bzl` from the built spec
- [x] Fix the app call sites that the built spec's client breaks (the endpoints Phase 1's journal lists as changed after `v41.1.0`)
- [x] Add a test target in `frontend/tools/openapi/BUILD.bazel`, so `bazel test //frontend/...` runs it, that fails when `openapi_files.bzl` differs from the file list of `:generated_tree`; its message names `just -f frontend/justfile openapi-generate`. It catches a change that adds or removes a model without the list
- [x] Delete `.github/workflows/app-openapi-sync.yml`
- [x] Delete `.github/workflows/app-auto-approve-bots.yml`
- [x] Delete `frontend/scripts/check-openapi-sync.sh`, and remove the `openapi-check` and `openapi-update` recipes from `frontend/justfile`; `openapi-generate` stays (it refreshes the list and the IDE's copy of `src/generated`)
- [x] Remove the spec-bump branch (`chore/update-dsp-api-openapi-spec-*`) from `app-ci.yml`'s `bot_push` detection and its comment
- [x] Run `nix develop .#frontend --command just -f frontend/justfile test`; it passes
- [x] Run `just -f frontend/justfile ci`'s recipes except `playwright-version-check`; they pass (this includes every app call site the newer client breaks)
- [ ] Run `playwright-version-check` (needs `nix eval`; runs in CI's `Gate (just ci)`)
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 3: App E2E runs against the API built from the same tree

- [x] Add a recipe `e2e-images-load` to `frontend/justfile` that builds and loads the API, Sipi and Fuseki images from the checkout (`//modules/webapi:load`, `//modules/sipi:load`, `//modules/fuseki:load`, with `$BAZEL_FLAGS`) and writes the loaded `daschswiss/knora-api:latest` image id to a gitignored file; `e2e-stack-up` runs it first. `e2e-stack-start` stays without it, because CI runs the load as its own step
- [x] Make `e2e-stack-wait` fail when the id file is missing (its message names `e2e-images-load`) or when the running `api` container's image id differs from the recorded one. It catches a stack started on a pulled or older image
- [x] In `app-ci.yml`'s E2E job, run `e2e-images-load` with the RBE flags as its own step before "Start the API in the background", and replace that step's comment about the published image
- [x] Add an `api` output to the `changes` job in `app-ci.yml`: declared in the job's `outputs`, true when a changed file is outside `frontend/` and is neither under `docs/` nor a `*.md` file; the fallback line that sets `app=true` when no diff can be computed sets `api=true` too
- [x] Run `DSP-APP Unit tests` and `DSP-APP E2E tests` when `(needs.changes.outputs.app != 'false' || needs.changes.outputs.api != 'false')`, the parentheses kept against the `&&` clauses, which stay as they are: `automation_skip`, `only_workflows` and release-please on both, `docs_only` on E2E only. `DSP-APP Linting`, Storybook, Pixeleye and `Docs Build Test` keep their `app` condition
- [x] Check the container runtime (`docker info`), then run `nix develop .#frontend-e2e --command just -f frontend/justfile e2e-stack-up` and `nix develop .#frontend-e2e --command just -f frontend/justfile e2e 'cypress/e2e/logged-out-user/**/*.cy.ts'`; the stack runs the loaded image and the specs pass
- [x] Keep the status jobs' names and their "skipped counts as pass" rule, then run `nix develop .#frontend --command just -f frontend/justfile check-required-checks`; it reports no drift
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 4: Readers and agents find the new flow

- [x] Rewrite `.claude/skills/update-openapi-client/SKILL.md` to the new flow: change the endpoint, run `just -f frontend/justfile openapi-generate`, commit the list
- [x] Add the list refresh to "Adding New Endpoints" in the root `CLAUDE.md`
- [x] Update `frontend/CLAUDE.md`, `frontend/README.md`, `frontend/REVIEW.md` and `frontend/libs/vre/3rd-party-services/open-api/README.md`: no vendored spec, no red-until-deployed check, one PR for an endpoint and its use, the client can be newer than DEV's API
- [x] Update the header of `frontend/tools/openapi/openapi_files.bzl` (through `write_manifest.sh`, which writes it) to name the API's spec, not the vendored file
- [x] Update `frontend/docs/contribution/index.md` and `frontend/k6/README.md`, which describe `just e2e-stack-up` as starting the stack only: it now builds and loads the three images first
- [x] Update the comment that names the vendored spec in `frontend/apps/dsp-app/cypress/support/pages/project-page.ts`
- [x] Update the open-api component, the CI section and the key entities in `frontend/ARCH-MAP.md`
- [x] Update the `frontend` component in the root `ARCH-MAP.md` (dependency on `//modules/webapi:openapi_spec`, no vendored spec, no single-writer workflow) and add `OpenApiSpecGenerator` to the component that owns `slice/api`
- [x] Add to `CONVENTIONS.md` (endpoint conventions) and `REVIEW.md`: an endpoint's `.example(...)` is a constant, never a random value (`makeNew`, a random UUID), the clock or a stamped build value (`BuildInfo`, `VersionResponse.current`); the generated spec and client must not change between builds. `OpenApiSpecGeneratorSpec` catches randomness in class-level examples only, not in `object` values or stamped values
- [x] Add a consequence line to `docs/adr/0015-move-dsp-app-into-frontend.md`: the client and E2E come from the same commit, and API changes run the app's build and E2E
- [x] Run `git grep -n -E "openapi-sync|check-openapi-sync|openapi-update|openapi-check|dsp-api_spec\.yaml|auto-approve-bots" -- . ':!docs/specs' ':!**/CHANGELOG.md'`; it returns nothing
- [x] Run `just check`; it passes
- [x] Run `just -f frontend/justfile ci`'s recipes except `node-version-check` and `playwright-version-check` (no Nix locally; Bazel's Node 24 on `PATH`); they pass
- [ ] Run `node-version-check` and `playwright-version-check` (need Nix; run in CI's `Gate (just ci)`)
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

## Human Actions

| Id | Action | Who | When | Why not the agent |
| --- | --- | --- | --- | --- |
| H1 | Close any open `chore/update-dsp-api-openapi-spec-*` PR unmerged and delete its branch | plan owner | after ship | Closing a PR is the owner's decision |
| H2 | Decide whether the DaSCH Bot App keeps `contents: write` and `pull-requests: write` on dsp-api; release-please still needs them, the spec sync no longer does | repository admin | after ship | Organization setting |
| H3 | Update the deploy-gate table and the sequencing list in dasch-specs `dasch-context/cross-repo-conventions.md`: the app's row and its "update the client after the DEV deploy" step go | plan owner | after ship | Another repository; true only once this PR has merged |
| H4 | Tell the team: an endpoint and its use in the app land in one PR; an API PR runs the app's build and E2E; a change that adds or removes a model needs `just openapi-generate`; open app PRs rebase | plan owner | after ship | Announcement |
| H5 | On the first API-only PR after the merge, confirm that only `DSP-APP Unit tests` and `DSP-APP E2E tests` ran of the app's jobs | plan owner | after ship | Needs a later PR |

## Acceptance Criteria

- [x] `bazel build //modules/webapi:openapi_spec` writes the spec with no network, server or database, compiles `:webapi` in one configuration only, and builds at two commits give identical bytes
- [x] The repository holds no copy of the API's spec; the client is built from `//modules/webapi:openapi_spec`
- [x] The implementing PR changes `modules/webapi/**` and `frontend/**` together and is green: its client is built from its own API, and its E2E job's log shows the API container running the image loaded in that job
- [x] A stale `openapi_files.bzl` fails a test whose message names `just openapi-generate`
- [x] `app-openapi-sync.yml` and `app-auto-approve-bots.yml` are gone, and the required checks report no drift

## Dependencies & Risks

- **Depends on** the Move (DEV-8148, done). Nothing else blocks the start.
- **CI time for API PRs grows** by the app's build and two E2E shards. Baseline and limit are under Success Metrics.
- **CI time for app PRs** grows by the three image builds in the E2E job when the remote cache misses.
- **NativeLink flakes** (`RemoteExecutionCapabilitiesException`, a TS2307 in `rules_angular`'s worker) have failed identical runs before; re-run once before debugging a red app job.
- **Stub wiring is unproven for the whole API.** Tests build single endpoint classes with `null` services by direct construction, which a ZIO layer cannot do; nothing builds all of `ApiModule.layer` over stubs yet. A class whose constructor rejects `null` arguments, or a layer that calls a service while it is built, gets a hand-written stub or is built real. Phase 1's first generator build settles this before anything depends on it.
- **Backend developers meet the app's file list.** An API change that adds or removes a model fails `DSP-APP Unit tests` until the list is refreshed.
- **Local app development** needs the API's build outputs. A developer without remote-cache access pays the Scala compile on the first build.

## Success Metrics

- Time from an API endpoint merge to the app being able to use it: from one DEV deploy plus one bot PR to zero (same PR).
- Bot-authored merges to `main` from the spec sync: zero.
- Baseline to compare against, measured on the PR before Phase 3's commit: the wall time of `CI-build-and-test` for an API-only change, and of `DSP-APP E2E tests` for an app-only change. After Phase 3, measure both again with a warm remote cache and state the difference in the PR description; the team decides from that number whether the cost needs a follow-up.

## References

- ADR: `docs/adr/0015-move-dsp-app-into-frontend.md` (context, decisions 2 and 7, consequences); frontend ADR-0006 and ADR-0007 in `frontend/docs/adr/`
- Spec today (config and build values that reach it: `slice/api/v2/resources/ResourcesEndpoints.scala`, `slice/api/admin/SparqlPassthroughServerEndpoints.scala`, `slice/api/admin/StoreServerEndpoints.scala`, `slice/api/v2/lists/ListsEndpointsV2.scala`, `slice/api/management/ManagementEndpoints.scala`, `slice/ingest/IngestServerEndpoints.scala`): `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/MetricsServer.scala` (`DocsServer`), `slice/api/Endpoints.scala`, `slice/api/ApiModule.scala` (`Dependencies`), `slice/api/v2/authentication/AuthenticationEndpointsV2.scala` (cookie name), `slice/fair/api/FairServerEndpoints.scala` (config gate)
- Stub precedent: `modules/webapi/src/test/scala/org/knora/webapi/slice/fair/api/FairServerEndpointsSpec.scala`, `slice/api/v2/search/SearchEndpointsSpec.scala`
- Client today: `frontend/libs/vre/3rd-party-services/open-api/BUILD.bazel`, `frontend/tools/openapi/` (`openapi_files.bzl`, `write_manifest.sh`), `frontend/justfile` (`openapi-*`, `e2e-*`)
- CI: `.github/workflows/app-ci.yml` (`changes`, `dsp-app-e2e-tests`), `.github/workflows/build-and-test.yml` (`docker-healthcheck` builds the three images from source), root `justfile` (`docker-build-dsp-api-image`, `build-and-load-test-images`)
- Learnings (dasch-specs): `learnings/build-errors/exact-image-tag-pin-with-build-fallback-misreports-missing-image.md` (load before compose, never pull), `learnings/integration-issues/openapi-required-field-with-backend-default.md` (`required` drift reaches the app's compile), `learnings/best-practices/prefer-openapi-client-over-httpclient.md` (call sites depend on tags and operation ids), `learnings/build-errors/non-deterministic-build-inputs-cause-recompilation.md` (stable generated inputs)
