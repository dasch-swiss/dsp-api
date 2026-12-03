---
plan: docs/specs/2026-11-26-move-dsp-app-into-dsp-api/03-chore-ci-run-only-the-checks-a-change-can-affect-plan.md
target_repo: dsp-api
base_commit: 8db4af24a
branch: feature/dev-8178-dsp-api-ci-run-only-the-checks-a-change-can
started: 2026-12-03
problem: >
  build-and-test.yml and app-ci.yml classified the same changed file differently, and both ran far more than a
  change could affect: a docs-only PR ran every API job, and a PR changing only maintenance files (`.claude/`,
  `eng.yaml`, lint configs, non-app workflows) ran every API job plus the app's unit tests and E2E.
status: in-progress
---

# Execution Journal: 03-chore-ci-run-only-the-checks-a-change-can-affect-plan

## Chunk queue

| id | files | goal |
| --- | --- | --- |
| 1 | `.github/scripts/classify-changes.sh`, `.github/scripts/classify-changes.test.sh`, `.github/workflows/build-and-test.yml`, `.github/workflows/app-ci.yml`, `ARCH-MAP.md`, `frontend/ARCH-MAP.md`, `docs/adr/0015-move-dsp-app-into-frontend.md` | the classifier, its tests, both wirings and the gating docs, one commit |
| 2 | — | PR CI green, docs probe and maintenance probe PRs, closed unmerged |

## Chunks

| id | status | commit(s) | summary | blocker |
| --- | --- | --- | --- | --- |
| 1 | complete | ad566b3b1 | classifier with tests (34, mutation-checked), both `changes` jobs wired, ARCH-MAP, frontend ARCH-MAP and ADR-0015 updated; review fixes amended in | none |

## Deferrals

- none

## Deviations

- Inert workflows are an explicit list of names instead of "every workflow except build-and-test.yml and app-*.yml", so a new workflow (possibly one build-and-test.yml calls) counts as an API change, matching the fail-safe rule (dune review).

## Side findings

- `frontend/ARCH-MAP.md` also stated app-ci's old `api` rule; the plan did not list it; updated.
- The `test-scripts` wording in `commit-hygiene.yml`, `justfile` and `docs/development/commit-conventions.md` described only commit gates; widened to every `.github/scripts` script.
- Out of scope, already there before: app-ci's `app` misses `tools/` and the root `justfile` (the app reads `tools/workspace_status.sh`), so those changes skip the app's lint, gate, Storybook and docs jobs.
- Nix is not installed on the machine this ran on; `just check` ran with Homebrew bazel and markdownlint (`DOCKER_CONFIG` set to an empty directory for the keychain credential error), `check-required-checks` with Homebrew `yq`.
