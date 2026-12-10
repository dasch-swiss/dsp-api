---
plan: docs/specs/2026-12-10-ci-main-push-scoping/01-chore-skip-api-ci-on-main-pushes-that-cannot-affect-it-plan.md
target_repo: /Users/<user>/repos/dasch_swiss/dsp-api-dev8493
base_commit: f7b23268c
branch: feature/dev-8493-dsp-api-ci-skip-the-api-suites-and-the-api
started: 2026-12-10
problem: >
  Path scoping of the API CI jobs applied to pull requests only: on every push to main the API Unit, IT and E2E
  suites ran and an API image was published and deployed to DEV, even for frontend-only, docs-only or
  maintenance-only pushes. Separately, `build --action_env=PATH` put the caller's PATH into the keys of actions that
  use the default shell environment, splitting the shared remote cache between the root and `frontend-e2e` dev
  shells and across runner images.
status: complete
---

# Execution Journal: 01-chore-skip-api-ci-on-main-pushes-that-cannot-affect-it-plan

## Chunk queue

| id | phase | files | goal |
| --- | --- | --- | --- |
| 1.1 | 1 | `.github/workflows/build-and-test.yml`, `.github/actions/bazel-setup/action.yml`, `.github/change-filters.yml`, `.github/workflows/docker-publish.yml`, `.github/workflows/create-release.yml` | Classify main pushes with the shared filters; `save-repo-cache` job; `docker_publish` filter; gate publish; comments |
| 2.1 | 2 | `.bazelrc` (+ any doc describing the inherited PATH) | Move `--action_env=PATH` to `build:macos`, rewrite its comment |

## Repos

| repo | base_commit | branch | merge_strategy | status | pr |
| --- | --- | --- | --- | --- | --- |
| dsp-api | f7b23268c | feature/dev-8493-dsp-api-ci-skip-the-api-suites-and-the-api | rebase | shipped | <https://github.com/dasch-swiss/dsp-api/pull/4534> |

## Phases

| phase | status | phase_base | review_fix_rounds |
| --- | --- | --- | --- |
| 1 | reviewed | dsp-api@`docs(ci)` plan commit | 1 |
| 2 | reviewed | dsp-api@`chore(ci)` commit | 1 |

## Chunks

| id | repo | status | commit(s) | summary | blocker |
| --- | --- | --- | --- | --- | --- |
| 1.1 | dsp-api | complete | `chore(ci)` commit | `changes` job on main pushes in build-and-test.yml and docker-publish.yml; `save-repo-cache`; `docker_publish` filter; comments and ARCH-MAP boundary rules | none |
| 2.1 | dsp-api | complete | `build(build-toolchain)` commit | `--action_env=PATH` moved to `build:macos`; comment with the re-check command; ARCH-MAP boundary rule | none |

## Deferrals

- Phase 1: the filter history check for a docs-only or maintenance-only main push; `app-ci.yml`'s main history holds none, so H2 covers it after the merge
- [settled] Phase 1: the push and CI checkbox, folded into one push with Phase 2's (both phases' commits run in the same PR CI)
  settled: 2026-12-10, every job of the PR's CI passed; `Save Bazel repository cache` skipped on the PR

## Side findings

- Phase 1: this machine has no Nix; `just check` and `bazel` ran from Homebrew on PATH. A `nix develop --command just check | tail` exited 0 while nix was missing: the pipe hid the failure.
- Phase 1: the repository-cache key expression is copied in about 12 places, held together only by comments (dune review); left as is, a composite-action refactor is a separate change.
- Phase 2: a CI step asserting the non-macOS `aquery` shows a fixed PATH would turn the `.bazelrc` rule into a check (dune review); not in the plan's scope.

## Closeout

- root_cause: the `changes` job that classifies changed paths ran only on `pull_request`, so on a main push every guard saw an empty output and ran; `docker-publish.yml` filtered only `frontend/**`. Separately, `build --action_env=PATH` made the caller's PATH part of the key of every target-configuration action that uses the default shell environment, and the root and `frontend-e2e` shells (different nixpkgs pins) and runner images differ in PATH.
- investigation: paths-filter on push diffs `before..HEAD` with git and fetches `before` itself, as `app-ci.yml`'s main runs already showed (run 48079901005: `api = false` on a frontend-only push). aquery prints only fixed env values, so PATH inheritance had to be read off the actions carrying the other `--action_env` values (84 of 4579 in the three images' graphs). The flag's original reason (`git` for workspace_status.sh) does not hold: Bazel runs the status command with the client environment.
- solution: the `changes` job now runs on push in build-and-test.yml and is added to docker-publish.yml (with a `docker_publish` filter so an edit to the publish workflow still publishes); `save-repo-cache` keeps the repository cache saved on main pushes that skip test-e2e; `--action_env=PATH` applies on macOS only, so Linux actions get Bazel's fixed strict PATH.
- prevention: fail-open guards (`!cancelled()`, `!= 'false'`, filter outcome tested); ARCH-MAP boundary rules for the shared filters and the strict PATH; the `.bazelrc` comment names the aquery re-check and says a Linux action missing a tool gets it from its rule.
