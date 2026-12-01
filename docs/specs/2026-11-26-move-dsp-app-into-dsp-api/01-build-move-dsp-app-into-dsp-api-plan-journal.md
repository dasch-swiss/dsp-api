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
| 3 | in-progress | the Phase 2 commit | 0 |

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

## Deferrals

- Phase 1: the plan's import-script sketch is stale against the script (tag fetch and pruning, lockfile skip, label-check skip before Phase 2, rerere auto-continue, in-tree refusal), and its H8 row lacks the PR-mapping rule (runbook S15 notes); update both in a later integration commit, not on #4454.

- Phase 2: prose paths in `frontend/` comments and messages that read as repository-root paths (`fail()` in `frontend/tools/angular/visibility.bzl`, comments citing `tools/lint/linters.bzl`), and bare `ADR-NNNN` citations, which now also match the root's `docs/adr/`; added as a Phase 6 checkbox.

## Deviations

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
