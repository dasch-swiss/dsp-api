---
plan: docs/specs/2026-11-26-move-dsp-app-into-dsp-api/01-build-move-dsp-app-into-dsp-api-plan.md
target_repo: /Users/<user>/repos/dasch_swiss/dsp-api-dev7930-move
base_commit: 717bcb3bc
branch: feature/dev-7930-move-dsp-app-into-frontend
started: 2026-11-30
problem: >
  An API change and its client change cannot land as one change while dsp-app is a separate
  repository: the app's vendored OpenAPI spec trails the API by a dev deploy, and the app's E2E
  tests run against dsp-api main, not against the API a PR needs. The Move imports dsp-app with
  its history into frontend/ of dsp-api, built as a re-runnable integration branch that is pushed
  to main on cutover day.
status: in-progress
---

# Execution Journal: 01-build-move-dsp-app-into-dsp-api-plan

Lives in the integration branch's Phase 1 commit (`docs/development/commit-conventions.md`: a journal goes in the first commit of the slice it records); each phase's updates land in that phase's commit. `base_commit` is the dsp-api `main` the branch was last rebuilt on; the script rebuilds every commit on top of it, so the SHAs below change with each run.

## Repos

| repo | base_commit | branch | merge_strategy | status | pr |
| --- | --- | --- | --- | --- | --- |
| dsp-api | 717bcb3bc | feature/dev-7930-move-dsp-app-into-frontend | rebase | in-progress | [#4480](https://github.com/dasch-swiss/dsp-api/pull/4480) |

## Phases

| phase | status | phase_base | review_fix_rounds |
| --- | --- | --- | --- |
| 1 | reviewed | dsp-api@6db51448d | 1 |
| 2 | reviewed | the Phase 1 commit | 1 |
| 3 | reviewed | the Phase 2 commit | 1 |
| 4 | reviewed | the Phase 3 commit | 1 |

## Chunk queue

- 1.1 Write `assets/import-dsp-app.sh`, `shellcheck` clean, filter-repo pinned (inline)
- 1.2 Run it; check tree, tags, `#NNN` rewrite (inline)
- 1.3 Second run, reproducibility (inline)
- 1.4 Draft PR (inline)
- 1.5 Phase review
- 2.0 Rebuild on `main` after the Prepare merges (inline)
- 2.1 Root `MODULE.bazel`, `.bazelrc`, `.bazelignore`, `.bazelproject` (inline)
- 2.2 Label rewrite, `@npm//frontend:` loads, `defs.bzl` paths, Storybook `chdir`, deletions under `frontend/` (inline, from the spike's fix commit)
- 2.3 Builds and tests (inline)
- 2.4 Phase review
- 3.1 Root `flake.nix` and `flake.lock`: `nixpkgs-frontend`, `devShells.frontend` and `frontend-e2e`; `frontend/.envrc` (inline)
- 3.2 `frontend/justfile`, `scripts/visibility-check.sh`, `scripts/test-counts-bazel.sh` (inline)
- 3.3 Root `just check` excludes `frontend/` Markdown (inline)
- 3.4 Checks (inline)
- 3.5 Phase review
- 4.1 `.github/actions/bazel-setup` and the shared repository-cache key (inline)
- 4.2 `app-ci.yml` with the `app` change detection and the E2E stack from the same checkout (inline)
- 4.3 `app-openapi-sync.yml`, `app-auto-approve-bots.yml`, `app-cloud-run-pr-preview.yml`, `app-codeql-analysis.yml`, `.github/dependabot.yml` (inline)
- 4.4 `check-required-checks.sh` against the ruleset; delete `frontend/.github/`; secrets; actionlint (inline)
- 4.5 CI on the integration PR
- 4.6 Phase review

## Chunks

| id | repo | status | commit(s) | summary | blocker |
| --- | --- | --- | --- | --- | --- |
| 1.1 | dsp-api | complete | bbd52d522 | import script; filter-repo `a40bce548d2c` pinned; shellcheck clean | none |
| 1.2 | dsp-api | complete | 9d27f6e45 (merge) | `frontend/` tree identical to dsp-app `origin/main` (`a29ce19d2`, v14.3.0); API tree unchanged; 315 tags (313 `dsp-app-v*`, 2 `dsp-js-v*`), all release-shaped; 0 bare `#NNN`; newest release commit tagged `dsp-app-v14.3.0`; lockfile unchanged, so no lockfile commit | none |
| 1.3 | dsp-api | complete | — | second run from the pushed copy replayed bbd52d522; `git rev-list refs/import/dsp-app \| shasum -a 256` = `639da6a6…` on both runs (3,438 commits); kept the pushed tip | none |
| 1.4 | dsp-api | complete | — | draft PR #4480, body says landed by push, never merged with the button | none |
| 1.5 | dsp-api | complete | 58a6a878f (amend of bbd52d522) | phase review (consistency, simplicity, reference, dune; reduced form, no skeptics): rerere auto-continue on replay, refusal to run in-tree, tag filter = acceptance regex, label check simplified, manifest pairs explicit; declined: historical banner, rev-list merge, xargs, widen label grep, Nix-shell note; plan sketch update deferred | none |
| 2.0 | dsp-api | complete | 7343e22a3 (merge), Phase 1 commit replayed | rebuilt on `main` `717bcb3bc` (Prepare PRs #4456, #4457, #4481 merged 2026-12-01; H3 resolved); dsp-app `main` `7039850d1` (3,439 commits, one openapi-sync bump since Phase 1); API tree unchanged, `frontend/` identical to the import, 315 tags, lockfile unchanged; Phase 1 boxes ticked and this journal folded into the Phase 1 commit (#4454 merged) | none |
| 2.1 | dsp-api | complete | Phase 2 commit | app section appended to the root `MODULE.bazel`: no shared dep raised (`platforms` 1.1.0, `bazel_skylib` 1.9.0, `rules_shell`, `rules_java`, `rules_oci`, `tar.bzl` already equal after DEV-7931); reuses the root `oci` proxy and `http_file` rule; `.bazelrc` adds only `build:lint` (the app's other lines are identical, Bazel's default, or the shared disk cache); lockfile +618 lines | none |
| 2.2 | dsp-api | complete | Phase 2 commit | spike fix commit `e3b6a2128` applied three-way to `frontend/` without conflicts; its `justfile` edit reverted (Phase 3); three labels in comments the spike missed rewritten; label grep clean, `$(execpath …)` included | none |
| 2.3 | dsp-api | complete | — | `bazel build //...` green (macOS, local); `//frontend:storybook`, `:storybook_breakpoints`, `//frontend/libs/dsp-js:npm_package` and `--config=lint //frontend/...` green; `bazel test //frontend/...` 26 of 26 (the 27th target, `//frontend/apps/dsp-app:app_transitive_typecheck_test`, is `manual`); 27 test targets, equal to `tests(//...)` in dsp-app at `d45bf520d`, dsp-app's own SHA of the imported tip `7039850d1`; `just test-unit` 7 of 7; `just metals-bootstrap` and its `bazel query //modules/...` pass, the Metals `import-build` itself not run (metals MCP not connected) | none |
| 2.4 | dsp-api | complete | Phase 2 commit (amended) | phase review (consistency, simplicity, dune, reference, devops; reduced form: no skeptics, two claims settled by measurement): fixed the history-shaped `TZ` comment and `MODULE.bazel` banner, the `just lint` citation and the dropped lint-flag constraint, the nginx/`http_file` reuse markers at both ends, one comment naming the six `bazel_dep`s shared with the API; refuted the cache-invalidation claim (API toolchain modules resolve unchanged, see Side findings); declined per-line shared-dep markers, comments on global `.bazelrc` flags, renaming `build:lint`, a `frontend/` prefix helper in `defs.bzl`; deferred prose paths and bare ADR numbers to Phase 6 | none |
| 2.5 | dsp-api | complete | Phase 2 commit (amended) | first Linux and RBE run of the merged graph (run 46639418748): build, unit (ingest included), IT, E2E, healthcheck and docs green; the macOS-generated lockfile passes CI's `--lockfile_mode=error`; `Build and Unit Test` 5m52s against 5m59s on `main` for #4454, so the `git_override` clones cost nothing measurable; `Check formatting` red on the imported `frontend/**` Markdown (Phase 3) and on this journal's table separators (MD060, which CI's markdownlint enforces and 0.45.0 does not; fixed, checked with markdownlint-cli 0.47.0) | none |
| 3.1 | dsp-api | complete | Phase 3 commit | `nixpkgs-frontend` input, its lock node a copy of dsp-app's `nixpkgs` node (`c7def046…`), nodes kept in Nix's sorted order; `git diff origin/main -- flake.lock` adds only that node; the two shells carry dsp-app's package lists from `nixpkgs-frontend`, both wrappers with `TMPDIR=/tmp`; default shell untouched (no line of `flake.nix` removed); `frontend/flake.nix` and `flake.lock` deleted. Not evaluated here (no Nix, Docker Desktop not running): every API CI job parses this flake, and Phase 4's app CI is the first to build the `frontend` shells | none |
| 3.2 | dsp-api | complete | Phase 3 commit | labels and `//...` defaults to `//frontend/...`; `bazel-bin` paths of `serve`, `storybook`, `pixeleye`, `e2e`, `openapi-generate` and `publish-dsp-js-check` gain `frontend/`; `lint` maps `//frontend` labels to app paths; `test-files` resolves against `invocation_directory()` and treats `../MODULE.bazel*`, `../.bazelrc`, `../.bazelversion` as run-everything; `repo_root := ".."` (was `dsp_api_dir`); `node-version-check` reads `../MODULE.bazel`; `playwright-version-check` evaluates `nixpkgs-frontend`; `visibility-check.sh` copies the whole repository and works from `frontend/`; `test-counts-bazel.sh` reads only `bazel-testlogs/frontend` | none |
| 3.3 | dsp-api | complete | Phase 3 commit | root markdownlint takes `$(git ls-files '*.md' ':!frontend/')`, not `--ignore 'frontend/**'` (that glob misses `frontend/.claude/`) | none |
| 3.4 | dsp-api | complete | — | `just check` passes (markdownlint through a `markdownlint-cli@0.47.0` shim, no Nix); `visibility-check.sh` passes on the merged tree (9 seeds rejected, both planted cases reported); `test-files` selects the same 12 Jest targets from the root (`frontend/libs/vre/ui/ui/src/index.ts`) and from `frontend/` (`libs/...`), runs everything for `../MODULE.bazel` and for an app `.bzl`, refuses an API path (an API `.bzl` included) (GNU `realpath` and `bazel test` shimmed: macOS has no `realpath -m`); `node-version-check` reads the root pin (fails here only because the host Node is 26); `playwright-version-check` and the shells unverified until Phase 4's CI | none |
| 3.5 | dsp-api | complete | Phase 3 commit (amended) | phase review (consistency, simplicity, dune, reference, devops, nix; reduced form: no skeptics, the copy-size claim measured): fixed `test-files` matching an API `.bzl` as run-everything (case order), its doubled label composition, the unquoted `invocation_directory()`; `visibility-check.sh` copies untracked files only from `frontend/` and skips nested checkouts (the main checkout's untracked `sipi/` is 155 MB); history and vague comments in `flake.nix`; shell `name`s dropped; stale `devShells.e2e` and `lock-update` comments; `dsp_api_dir` renamed `repo_root`; a clear error in `test-counts-bazel.sh`; the plan's markdownlint checkbox text. Declined: a `//frontend` variable plus label lint in the justfile, moving the shells into `nix/frontend.nix`, a lock-bump guard (`playwright-version-check` in the app's `just ci` already fails a drifted `nixpkgs-frontend`), copying `user.bazelrc` | none |
| 3.6 | dsp-api | complete | — | CI on the amended Phase 3 commit `3c69e7941` (run 46658510638) green on all 7 jobs at normal times (unit 6 min, IT 10, E2E 15, `Check formatting` 4); the run before it (46652255138) had stalled on the RBE backend (TLS handshake timeouts) and was cancelled, not caused by the change | none |
| 4.1 | dsp-api | complete | Phase 4 commit | `.github/actions/bazel-setup`: Nix, pnpm store (`frontend/pnpm-lock.yaml`), restore-only repository cache, the root `bazel-rbe`; no disk-cache steps (user decision: the converged `bazel-rbe` writes `build --disk_cache=` in CI); `frontend/pnpm-lock.yaml` added to the repository-cache key in `build-and-test.yml` (5 jobs), `docker-publish.yml`, `publish-release.yml`, `publish-from-branch.yml` (user decision: one key, the API E2E job on `main` its only writer; `MODULE.bazel.lock` does not record the pnpm lock) | none |
| 4.2 | dsp-api | complete | Phase 4 commit | `app-ci.yml`: `pull_request` and `push` to `main`, `working-directory: frontend`, `..#frontend`/`..#frontend-e2e`, job names unchanged; `changes` computes `app` from the PR diff (`HEAD^1..HEAD`) or the pushed range (`before..HEAD`, shallow fetch of `before`), fails open on no diff; guards `!cancelled()` plus `!= 'false'`/`!= 'true'`, release-please heads skipped; `bot_push` from the PR author and head ref; `automation_skip` case-insensitive on `chore(main): release`; `docs_only` regex `frontend/`-prefixed, never on `main`; Pixeleye fallback and abort post on the PR head SHA (the CLI reads it from the event payload, `@pixeleye/cli-env` 0.6.2); aggregators `!cancelled()` instead of the `changes` integrity check; E2E stack from the same checkout, still `knora-api:latest`; classifier exercised on 12 sample paths | none |
| 4.3 | dsp-api | complete | Phase 4 commit | `app-openapi-sync.yml`: app token scoped to `dsp-api`, an open spec-bump PR is rebased (`gh pr update-branch --rebase`) and the run stops, `gh pr merge --auto --rebase`, no label `dsp-api` (absent in dsp-api, `gh pr create` would fail), the spec-bump-branch push trigger dropped; `app-auto-approve-bots.yml` approves only `dasch-bot-app[bot]` PRs from `chore/update-dsp-api-openapi-spec-*` in this repository (`can_approve_pull_request_reviews` is true on dsp-api); `app-cloud-run-pr-preview.yml` with `frontend/` paths, job-level working directory (its cleanup jobs never check out); `app-codeql-analysis.yml`, `build-mode: none`, `paths: [frontend]`; `.github/dependabot.yml` npm at `/frontend`, `fix(deps)` | none |
| 4.4 | dsp-api | complete | Phase 4 commit | `check-required-checks.sh` reads `rules/branches/<branch>` and every workflow's job names (the API's required checks live in `build-and-test.yml`); ran: 5 of 5 required checks found, and the four H7 names exist; `frontend/.github/` deleted (Phase 5 reads `deploy.yml`, `release-dsp-js.yml`, `publish-from-branch.yml` from the Phase 3 commit); secrets and variables: all present as repository or organization ones except `PIXELEYE_TOKEN`, `PIXELEYE_BREAKPOINTS_TOKEN`, `PIXELEYE_ENDPOINT` (DEV-8064); `actionlint` clean after `.github/actionlint.yaml` declares `ubuntu-latest-large-runner` (pre-existing finding on `build-and-test.yml`); `just check` passes | none |
| 4.5 | dsp-api | complete | Phase 4 commit; fix folded into the Phase 2 commit | first app CI run on the integration PR (run 46664437247, on the unreviewed Phase 4 commit): the `frontend` and `frontend-e2e` shells evaluate on Linux; `DSP-APP Linting`, `DSP-APP Unit tests`, both E2E runners against the stack from the same checkout, both Storybook shards and `Docs Build Test` green, and `just ci` (`knip`, `visibility-check`, `tsconfig-paths-check`, `storybook-build`, `playwright-version-check`) and `lint-selftest` pass; `Pixeleye Snapshots` fails on the missing `PIXELEYE_TOKEN` (DEV-8064), the fallback posts its status; `nginx-smoke-test` failed: the app image's `mtree_mutate` still stripped `apps/dsp-app/dist`, a path string Phase 2's label rewrite cannot see, so the dist layer was empty (403 on `index.html`); fixed to `frontend/apps/dsp-app/dist` (182 entries, `public/index.html`) in the Phase 2 commit; no other root-relative path string in the app's Bazel files | none |
| 4.6 | dsp-api | complete | Phase 4 commit (amended) | phase review (consistency, simplicity, dune, reference, devops, security; reduced form: no skeptics, the claims settled by reading the files or `gh api`): fixed the OpenAPI sync rebase step matching any PR on the bump-branch prefix (a fork could stop the sync; now `--author app/dasch-bot-app`, same-repo, `--limit 200`), the `renovate*`/`dependabot*` login globs, `platforms/` and `.bazelignore` missing from the `app` paths, a pending `main` run replaced by a newer one leaving its range unchecked (one concurrency group per `main` commit), `permissions: {}` on the aggregators, the repository-cache restore on `@v5` like every other copy of the key, a wrong SHA in the token action's pin comment, dsp-app incident citations, the Pixeleye context stated as fact, `docs/development/rbe.md`'s cache key and RBE workflow list, the ticked `bazel-setup` box's text; refuted: the E2E job never saving a key rotated by a frontend-only push (`changes` is skipped on push, so `api` is empty and the job runs); declined: one composite action for the repository cache (9 copies, pre-existing pattern), an inverted `app` rule (the plan's allow-list), the required-checks script in CI, the App token present while `openapi-generate` runs (pre-existing, needs a compromised dev API or `main`), the duplicated preview jobs; checked: auto-merge is on, CodeQL default setup is off; unverified: the dasch-bot app's installation on dsp-api (DEV-8064) | none |
| 4.7 | dsp-api | complete | Phase 4 commit (amended) | Pixeleye on dsp-api (DEV-8064): `PIXELEYE_ENDPOINT` set; with the dsp-app projects' tokens the server answered 500 at build start (those projects are bound to the dsp-app repo, and the DaSCH Pixeleye GitHub App was installed on dsp-app only); the user requested the app on dsp-api (pending org-owner approval) and created the `dsp-api` and `dsp-api-responsiveness` projects, whose tokens replace both secrets; the next run gets past the token and stops at `No build found for main`: no baseline exists until the first `main` run after cutover, so the job fails softly and the fallback posts the green status until then; fallback context set to `Pixeleye – dasch-swiss/dsp-api` from the project name; PR preview blocked on the GCP workload-identity binding (infra, DEV-8064); CodeQL reports dsp-app's open alert #37 (`js/polynomial-redos`, `footnote.service.ts`) as new, to be fixed in dsp-app; the gate's one red was a Maven Central 429, green on re-run; the Jenkins webhook reaches the same job from both repos (ops) | none |

## Deferrals

- Phase 4: docs and skills under `frontend/` naming the app's old workflow files (`frontend/ARCH-MAP.md`, `frontend/REVIEW.md`, the `update-openapi-client` skill); added as a Phase 6 checkbox. The Pixeleye status context's first real post on dsp-api is checked at H7 (first `main` run after cutover).

- Phase 1: the plan's import-script sketch is stale against the script (tag fetch and pruning, lockfile skip, label-check skip before Phase 2, rerere auto-continue, in-tree refusal), and its H8 row lacks the PR-mapping rule (runbook S15 notes); update both in a later integration commit, not on #4454.

- Phase 2: prose paths in `frontend/` comments and messages that read as repository-root paths (`fail()` in `frontend/tools/angular/visibility.bzl`, comments citing `tools/lint/linters.bzl`), and bare `ADR-NNNN` citations, which now also match the root's `docs/adr/`; added as a Phase 6 checkbox.

## Deviations

- Phase 4: `bazel-setup` keeps no disk cache and restores the API's repository-cache key instead of its own (both user decisions, row 4.1); the OpenAPI sync no longer runs on spec-bump branches, rebases an open bump PR instead of checking, and drops the `dsp-api` label; the app jobs' guards fail open like the API's, so the aggregators no longer refuse on a failed `changes` job; `.github/actionlint.yaml` added so the actionlint criterion holds; the OpenAPI README's CI paragraph follows the new triggers.

- Phase 3: `git grep -nE '\.\./dsp-api|DSP_API_DIR|show-toplevel' -- frontend` still lists lines later phases own: `frontend/.github/workflows/ci.yml` (`DSP_API_DIR`) and `frontend/scripts/check-required-checks.sh` (reads `.github/workflows/ci.yml` at the repository root, now the API's) in Phase 4; `frontend/README.md`, `frontend/docs/contribution/index.md` and `frontend/ARCH-MAP.md` in Phase 6; ADR-0006 stays as recorded.

- Phase 3: beyond the plan's list, the `bazel-bin` output paths in six recipes, `lint`'s label-to-path mapping and `scripts/test-counts-bazel.sh` (its packages and the API's Scala reports under `bazel-testlogs`) change too; all compose app paths at run time. The markdownlint exclusion is a pathspec, not `--ignore 'frontend/**'`.

- Phase 1: the plan's tag criterion ("count equals dsp-app's `v[0-9]*` plus `dsp-js-v*` tags") holds only with an extra `fetch --tags` in the filtered clone: nine release tags (`v1.3.1`, `v1.5.0-snapshot`, `v1.7.0`, `v1.7.1`, `v2.1.0-snapshot`, `v2.2.0-snapshot`, `v3.0.0-SNAPSHOT`, `v6.0.1`, `v10.1.1`) point at commits outside dsp-app `main`, which `--single-branch` never fetches. Added, per ADR-0015 decision 3 (all `v*` tags imported). The non-release tags `1.2.0` and `v.1.0.0-beta.1` are dropped before the fetch (the rename would turn the second into `dsp-app-v.1.0.0-beta.1`).
- Phase 1: the closing stale-label check is skipped while `frontend/MODULE.bazel` exists, since the labels are rewritten only in Phase 2 (538 matching lines on the raw import, as the spike counted); the lockfile commit is skipped when the lock is unchanged.

## Side findings

- Phase 2: resolved module versions before and after the merge (`bazel mod graph` on both commits): `rules_cc`, `protobuf`, `abseil-cpp`, `rules_python`, `rules_java`, `rules_scala`, `llvm`, `bazel_features`, `platforms` are unchanged; only `bazel_lib` 3.2.2→3.7.2, `aspect_bazel_lib` 2.21.1→2.22.5, `gazelle` 0.47.0→0.51.3, `jq.bzl` 0.1.0→0.6.1, `rules_go` 0.59.0→0.62.0 and `yq.bzl` 0.1.1→0.3.6 move. The API's Scala and C/C++ actions keep their cache keys.

- Phase 2: the two `git_override`s (`rules_angular`, `rules_sass`) are now on the root module's resolution path, so every cold Bazel invocation clones them, API-only CI jobs included; the repository cache does not serve git clones. Measured on the first CI run: no visible cost (row 2.5), so they stay `git_override`s.

- Phase 2: a local `bazel build //...` fails at `oci.pull` with "credentials not found in native keychain" on this Mac; `DOCKER_CONFIG="$(mktemp -d)"` fixes it, as dsp-api's `CLAUDE.md` says. Not caused by the merge.

- Phase 2: with the app's rulesets in the root graph, `aspect_tools_telemetry` announces that it collects ruleset usage data (Bazel and module versions, no identifiers) from the next run, opt-out `common --repo_env=DO_NOT_TRACK=1`. dsp-app already ran these rulesets without the opt-out; whether dsp-api opts out is the owner's call.

- Phase 1: `git push` of the branch (all of dsp-app's history) reported `curl 28 Operation too slow` and a hang-up, yet the server had accepted the ref; check `git ls-remote` before retrying. A retry with `-c http.lowSpeedLimit=0` is harmless.

- Phase 1: first CI run on #4480: `Check formatting` fails on markdownlint over the imported `frontend/**` Markdown (1,446 error lines; scalafmt and SPDX headers pass). Expected until Phase 3 adds `--ignore 'frontend/**'` to the root `just check`.

- Phase 1: `//modules/ingest:test` fails on CI on both #4480 runs at `IngestServiceSpec` "… complete under one permit" (30 s timeout, target ~190 s on the remote executor). Not caused by the import: it passes locally on the integration branch (27.7 s), and DEV-7931's branch, which has no `frontend/`, fails the same test the same way (run 46448677266). `main` last ran it green at 14:14 (30.9 s).

## Closeout

<!-- written once when status flips to complete -->
