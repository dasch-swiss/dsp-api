---
title: "chore: Skip the API suites and the API image on main pushes that cannot affect them"
type: chore
date: 2026-12-10
author: "Marcin Procyk"
status: implemented
linear: DEV-8493
linear_project: move-dsp-app-into-the-dsp-api-repository-36d51c6894df
---

# chore: Skip the API suites and the API image on main pushes that cannot affect them

## Overview

DEV-8178 and DEV-8062 scoped the API jobs by changed path on pull requests only. On a push to `main` every API suite runs and the API image is published and deployed to DEV, whatever the push changed. This plan classifies main pushes with the same filters PRs use, in both API workflows. It also stops the dev shell's `PATH` from entering CI's action keys, which measurably splits the remote cache between the root dev shell and the app's `frontend-e2e` shell.

## Problem Statement / Motivation

- **Frontend-only push.** `build-and-test.yml` runs Unit, IT and E2E (the E2E job on the large runner). Example: `fb44357e4`, run 48079901100: Unit 274 s, IT 576 s, E2E 831 s, on a tree its PR had already tested.
- **Docs-only or maintenance-only push.** `docker-publish.yml` ignores only `frontend/**` and the release manifest, so it publishes an API image with identical content under a new tag and redeploys DEV.
- **Cache split.** `.bazelrc` sets `--action_env=PATH`, so every target-configuration action that uses the default shell environment inherits the caller's `PATH` into its key. The `frontend-e2e` shell is built from a different nixpkgs pin than the root shell (`flake.nix`, `frontendBase` vs `devShells.default`), so its `PATH` differs; the GitHub runner's own `PATH` (it changes with the runner image, and `test-e2e` adds a toolcache JDK) is inherited too. The App E2E job builds `//modules/*:load` in that shell.

## Proposed Solution

**Main pushes.** `build-and-test.yml` already has a `changes` job and job guards that read `needs.changes.outputs.api`; the job runs only on `pull_request`, so on a push every guard sees an empty output and runs. Run it on push too, with the checkout `app-ci.yml`'s `changes` job uses (`fetch-depth: 2`): on a push to `main`, `dorny/paths-filter` diffs `github.event.before..HEAD` with git, fetching `before` itself when the shallow clone lacks it. `app-ci.yml` already does exactly this on main pushes with the same filters file; on `fb44357e4` its log shows `Changes will be detected between 6d2d539ce… and main` and `Filter api = false`.

`docker-publish.yml` gets the same `changes` job; `publish-from-branch` runs only when the push can change an image, and `trigger-dev-deployment` already depends on it.

**PATH.** Measured during planning, on macOS, over `deps(//modules/webapi:load) + deps(//modules/sipi:load) + deps(//modules/fuseki:load)`:

- `bazel aquery` prints only fixed environment values and omits inherited ones: with `--action_env=PROBE` the probe variable is absent from a test action, with `--action_env=PROBE=x` it is present. So `PATH` never shows up for the actions that inherit it, and a direct `aquery` comparison of two shells cannot find the split.
- An action inherits `PATH` exactly when it carries the other `--action_env` values, such as `BAZEL_DO_NOT_DETECT_CPP_TOOLCHAIN=1`. 84 of the 4579 actions do: the `JavaIjar` and `JavaSourceJar` actions of every Scala module (`webapi` included), the image-layer tars (`webapi_lib_layer`, `scripts_layer`, `otel_layer`, `curl_jq_layer_*`, sipi's `scripts_layer`), and some `Javac` and proto actions. Their keys differ between shells, so each shell runs them again for every API change and whenever the runner image changes the host `PATH`.
- Exec-configuration tool actions (LLVM, protobuf, abseil, rules_scala's tools) carry Bazel's fixed strict `PATH` (`/bin:/usr/bin:/usr/local/bin`): the exec transition replaces `--action_env` with `--host_action_env`, which the repository does not set. Scalac does not use the shell environment.
- The flag's stated reason does not hold: it was added (`045d7392e`) so that `git` stays reachable for `tools/workspace_status.sh`, but Bazel runs the workspace status command with the client's full environment (`BazelWorkspaceStatusModule`), not the action environment.

So on Linux, where CI shares the remote cache, the flag only splits keys. Phase 2 moves it to the `macos` block: Linux actions then get Bazel's fixed strict `PATH`, the same in every shell and on every runner image, and macOS, which has no shared cache, behaves as before.

## Alternative Approaches Considered

- **Workflow-level `paths-ignore: frontend/**` on push** (the issue's suggestion). Rejected: it duplicates part of `.github/change-filters.yml` in a second syntax, covers only one of the non-API classes (docs-only and maintenance-only pushes would still run every suite), and `paths-ignore` cannot express the `docs/03-endpoints/ingest.md` exception (`api_docs_input`) without switching to `paths:` with negations. The `changes` job reuses the one classification PRs and `app-ci.yml` already use.
- **Gate `docker-publish.yml` on `api` alone** (the cheapest shape). Rejected: `api` excludes `.github/workflows/docker-publish.yml`, since no PR suite needs to run for it. A PR that edits only the publish workflow (say, the DEV deploy webhook call) would then not run it on merge, and the edit would first run, and possibly fail, on the next unrelated API push. One extra filter key keeps today's behaviour for that file.
- **No `save-repo-cache` job; let the next API push save the key** (the cheapest shape). Rejected: `48c53b52d` changed the lockfile on 2026-12-08 and has had no API commit after it, so its key would still be unsaved, and every app and API job would download the difference on each run until then, the failure DEV-8138 removed.
- **Keep `docker-publish.yml` unconditional.** The Fuseki-image plan (dasch-specs, 2026-04-20, implemented) decided that `docker-publish.yml` "triggers the Jenkins DEV deployment webhook on every push to main and must remain unconditional", to keep a new Fuseki publish workflow from changing DEV's deploys. DEV-8148 already departed from it (`paths-ignore: frontend/**`). What changed: a push that cannot change an API image publishes one with identical content and redeploys DEV for nothing. After this plan, DEV keeps running the image of the last push that could change it; its tag names that commit, not the newest one on `main`.
- **A fixed `build:linux --action_env=PATH=…`** instead of moving the flag. Rejected: it invents a value where Bazel's strict default already is one.
- **Drop `--action_env=PATH` on macOS too.** Not done: macOS shares no remote cache, so the split costs nothing there, and local macOS builds cannot be checked without the Nix shell in this plan.
- **Measure the split on Linux with execution logs from both shells** (the first draft of this plan). Replaced: the static measurement above already shows which actions inherit `PATH`, and the fix removes the inheritance on Linux, which the PR's own CI exercises.

## Technical Considerations

- **Fail open, as today.** A failed filter step leaves its outputs empty; the `changes` outputs test `steps.filter.outcome != 'success'`, so a failure runs everything. A push whose `before` is all zeros: paths-filter lists every file as added, so `api` is true.
- **A push is a range.** A rebase-merged PR pushes several commits at once. In `app-ci.yml`'s main runs, paths-filter diffed against the previous push's head for pushes of 8, 6, 17 and 11 commits (runs 48346720630, 48053645287, 47361271995, 47143029567), so a PR that changes the API in any one of its commits runs the suites.
- **The repository cache.** The `test-e2e` job on main is the only writer of the Bazel repository cache, keyed on `MODULE.bazel`, `MODULE.bazel.lock`, `maven_install.json` and `frontend/pnpm-lock.yaml`; DEV-8138 made it so because a stale cache made every job re-download what was added since, stalling runs and hitting Maven Central's rate limit. The first three key files count as `api`, so only a `frontend/pnpm-lock.yaml` change can skip `test-e2e` and leave a new key unsaved. A `save-repo-cache` job takes over on those pushes: a `lookup-only` restore (no download) finds out whether the key exists (`cache-hit` is `'true'` only on an exact match and empty on a miss); only on a miss does it restore the newest prefix match, install Nix, run `bazel fetch //...` and save, as `test-e2e` does. A failed fetch fails the job, so an unsaved key is visible. Two pushes that save the same key are harmless (the second save is refused), and a later push's key covers an earlier cancelled one's lockfile.
- **Release merges of the API** (`CHANGELOG.md`, `version.txt`, the manifest) keep today's behaviour: `build-and-test.yml` skips the whole run by its workflow-level `paths-ignore`, which stays; `docker-publish.yml` publishes, since `version.txt` counts as `api`. The comment in `create-release.yml` that tells a new component to extend `docker-publish.yml`'s `paths-ignore` now also names the `api` excludes.
- **Other publishers are untouched:** `publish-from-branch.yml` (manual) and `publish-release.yml` (on a published release) are not gated by the filter.
- **Required checks are untouched.** On `pull_request` nothing changes; the jobs report as they do today.
- **Linux actions on the fixed `PATH`.** Remotely executed actions never had the Nix store on the NativeLink workers, so only local Linux actions (the `no-remote` Docker tests, the image loads, app jobs' local actions) can notice. The strict `PATH` holds `/usr/bin`, where the Ubuntu runners have `git`, `docker`, `tar` and `python3`. `.bazelrc` is in the `shared` filter, so the PR runs every API and app job on Linux with the new `PATH`. After the merge each Linux shell re-runs those actions once.

## Implementation Phases

### One branch, one PR (dsp-api)

Commits: Phase 1 as `chore(ci)`, Phase 2 as `build(build-toolchain)`.

#### Phase 1: Classify main pushes in the API workflows

- [x] `build-and-test.yml`: drop `if: github.event_name == 'pull_request'` from the `changes` job
- [x] `build-and-test.yml`: in the `changes` job, replace the `sparse-checkout: .github` checkout with `fetch-depth: 2` and `persist-credentials: false`, as `app-ci.yml`'s `changes` job does, with a one-line comment that on a push paths-filter diffs with git against the commit before the push
- [x] `build-and-test.yml`: rewrite the comments that say the `changes` job is PR-only and that a push runs every job (the block above `jobs:` and the comment above `changes:`), so they state that a PR and a main push are classified alike and why the PR side still uses job-level `if:` and never `paths:`
- [x] `build-and-test.yml`: add a `save-repo-cache` job on `ubuntu-latest` (x64, as the large runner, since the key holds `runner.arch`) with `needs: changes` and `if: github.event_name == 'push' && needs.changes.outputs.api == 'false'` (a failed `changes` job skips it, and `test-e2e` runs and saves instead): `actions/checkout@v5` with `persist-credentials: false` (the key hashes files), then `actions/cache/restore@v5` with the key expression copied from `test-e2e` and `lookup-only: true`; when its `cache-hit` is not `'true'`: restore with the same key and `restore-keys` (the newest prefix match), install Nix (`DeterminateSystems/determinate-nix-action@v3`), run `nix develop --command bazel fetch //...`, and save with `actions/cache/save@v5` under the restore step's `cache-primary-key`
- [x] `build-and-test.yml` and `.github/actions/bazel-setup/action.yml`: update every comment that calls `test-e2e` the cache's only writer (`grep -rn "only writer\|only this job saves" .github docs`) to name `save-repo-cache` for pushes that skip it
- [x] `.github/change-filters.yml`: add a `docker_publish` filter holding `.github/workflows/docker-publish.yml`, with a comment that the publish workflow ORs it into `api` because `api` excludes that file
- [x] `.github/change-filters.yml`: update the header comment so it names `docker-publish.yml` among the workflows that read the file
- [x] `docker-publish.yml`: add a `changes` job with `permissions: contents: read` (same checkout and paths-filter step as `build-and-test.yml`'s) whose output `publish` is true when the filter step failed, or `api`, `api_docs_input` or `docker_publish` matched
- [x] `docker-publish.yml`: give `publish-from-branch` `needs: changes` and `if: ${{ !cancelled() && github.event_name != 'release' && needs.changes.outputs.publish != 'false' }}`; `!cancelled()` makes a failed `changes` job publish instead of skipping it, as the guards in `build-and-test.yml` do
- [x] `docker-publish.yml`: update the comment above `paths-ignore` so it says the `changes` job skips publish and deploy for every other push that cannot change an image
- [x] `create-release.yml`: in the comment above the release-please step, say that a component whose release merge changes files outside `frontend/` needs them in `docker-publish.yml`'s `paths-ignore` or in the `api` excludes of `.github/change-filters.yml`
- [x] Run `actionlint .github/workflows/build-and-test.yml .github/workflows/docker-publish.yml .github/workflows/create-release.yml`; it reports nothing
- [x] Run `just check`; it passes
- [x] Check the shared filter against real main pushes: in the `Detect changed paths` log of `app-ci.yml` runs on main, a frontend-only push (`fb44357e4`, run 48079901005) and a frontend-plus-docs push (run 48346720630) show `Filter api = false` with `api_docs_input = false`, and an API push (run 47303859305) shows `Filter api = true`
- [ ] The same check for a docs-only or maintenance-only push: `app-ci.yml`'s main history holds none (a `CLAUDE.md` + `justfile` push, run 47856011562, is `api = true` by the `justfile`); covered after the merge by H2
- [x] Push the branch; the PR's `CI-build-and-test` runs every job it ran before (the PR changes an `api` path) and passes, and `save-repo-cache` is skipped on the PR
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 2: Keep the dev shell's PATH out of CI's action keys

- [x] `.bazelrc`: replace `build --action_env=PATH` with `build:macos --action_env=PATH` in the macOS block
- [x] `.bazelrc`: rewrite the comment above it: on Linux, actions that use the default shell environment get Bazel's fixed strict `PATH`, so their keys do not depend on the dev shell or the runner image that runs the build; `tools/workspace_status.sh` keeps the shell's `git`, because Bazel runs it with the client environment; macOS keeps inheriting the dev shell's `PATH`. Name the re-check command of the next step, and that `aquery` omits inherited variables, so `PATH` shows only when fixed. No figures, plan or run references
- [x] Run `bazel aquery --noenable_platform_specific_config --output=jsonproto 'deps(//modules/webapi:load) + deps(//modules/sipi:load) + deps(//modules/fuseki:load)'` (the configuration Linux gets): every action that carries `BAZEL_DO_NOT_DETECT_CPP_TOOLCHAIN` also carries `PATH=/bin:/usr/bin:/usr/local/bin`
- [x] Run the same `aquery` without `--noenable_platform_specific_config` (macOS): none of those actions shows `PATH`, as before the change
- [x] Grep `action_env` and `workspace_status` across Markdown and READMEs outside `docs/specs/` (`frontend/README.md` included); update any that describe the inherited `PATH` on Linux or CI
- [x] Run `just check`; it passes
- [x] Push the branch; every job of the PR's `CI-build-and-test` and `App CI` runs (`.bazelrc` is a `shared` path) and passes
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

## Human Actions

| Id | Action | Who | When | Why not the agent |
| --- | --- | --- | --- | --- |
| H1 | Merge the PR | Owner | after ship | Merging is the owner's decision |
| H2 | On the first frontend-only and the first docs-only push to `main` after the merge, confirm that `CI-build-and-test` shows Unit, IT and E2E as skipped and that `Docker publish images` published nothing and triggered no DEV deploy; on the first API push, that all of them ran | Owner | after ship | Main pushes happen only after the merge, past the end of execution |

## Acceptance Criteria

- [ ] A push to `main` that changes only `frontend/**` runs no API suite in `build-and-test.yml` (only `changes`, and `save-repo-cache`)
- [ ] A push to `main` that changes only files the `api` filter excludes (docs, `*.md`, maintenance files) runs no API suite, publishes no API image and triggers no DEV deploy
- [ ] A push to `main` that changes any API input, `docs/03-endpoints/ingest.md` included, runs every API suite and publishes and deploys as today
- [ ] A push to `main` that changes only `.github/workflows/docker-publish.yml` publishes and deploys
- [ ] A failed `changes` job on a push runs every API suite and the publish
- [ ] A push that skips the API suites and changes `frontend/pnpm-lock.yaml` saves the new repository-cache key; a push whose key already exists downloads no cache
- [ ] An API release merge behaves as today: no API suite runs, an image is published and DEV deployed
- [x] Pull-request behaviour is unchanged: the same jobs run, skip and report as before
- [x] On Linux no action inherits the dev shell's `PATH`: under the Linux configuration every action that uses the default shell environment carries `PATH=/bin:/usr/bin:/usr/local/bin`, and every API and app CI job passes with it
- [x] macOS behaviour is unchanged

## Dependencies & Risks

- **False skip** (the costly failure): a push that can affect the API classified as `api = false`. Mitigated by reusing the filter PRs already rely on, which `app-ci.yml` already evaluates on main pushes, by the history check in Phase 1, and by H2.
- **A local Linux action needed a Nix-only tool from the inherited `PATH`.** Phase 2's PR run exercises every API and app job; a failure there names the action, and the fix is to give that rule its tool, not to restore the inherited `PATH`.
- Over-running on rare maintenance paths (`.github/scripts/**`, `dependabot.yml`, app-only workflow files) stays out of scope: a false skip costs more.

## Success Metrics

Baseline, on a commit basis (133 first-parent commits on `main` from 2026-11-10 to 2026-12-10, of which 4 are release-only): 56 of the other 129 commits cannot affect the API (32 frontend-only, 18 docs or maintenance only, 6 both), and 24 of those 129 (the last two groups) publish an API image and redeploy DEV today. A rebase-merged PR pushes several commits at once, so the share of pushes that skip is a projection until measured after the merge.

- Per skipped push: no Unit, IT or E2E run (274 s, 576 s and 831 s on the large runner in run 48079901100).
- Per skipped publish: no image push to Docker Hub and no DEV redeploy.
- `PATH`: 84 of the 4579 actions in the three images' graphs inherit the shell's `PATH` today (macOS analysis); 0 do under the Linux configuration after Phase 2.

## References

- `.github/workflows/build-and-test.yml`: the `changes` job and the guards of `unit-tests`, `test-it`, `test-e2e`
- `.github/workflows/app-ci.yml`: the `changes` job, the same classification on main pushes
- `.github/workflows/docker-publish.yml`, `.github/workflows/create-release.yml`
- `.github/change-filters.yml`
- `.bazelrc`: `--incompatible_strict_action_env`, `--action_env=PATH`
- `flake.nix`: `devShells.default`, `frontendBase`, `devShells.frontend-e2e`
- `frontend/justfile`: `e2e-images-load`
- dorny/paths-filter `src/main.ts`, `src/git.ts`: push events diff `payload.before..HEAD`, fetching refs on demand
- actions/cache `restore/action.yml`: `lookup-only`, `cache-hit` on exact matches only
- Bazel 9 source: `CoreOptions.java` (`--action_env` applies to the target configuration, `--host_action_env` to exec), `builtin_exec_platforms.bzl` (the exec transition), `BazelWorkspaceStatusModule.java` (client environment for the status command)
- `dasch-specs/learnings/best-practices/sipi-nix-to-bazel-migration-lessons.md`: strict action env and Nix tools
- Linear: DEV-8493; found in DEV-8181; builds on DEV-8178, DEV-8062 and DEV-8138
