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
|------|-------------|--------|----------------|--------|----|
| dsp-api | 717bcb3bc | feature/dev-7930-move-dsp-app-into-frontend | rebase | in-progress | [#4480](https://github.com/dasch-swiss/dsp-api/pull/4480) |

## Phases

| phase | status | phase_base | review_fix_rounds |
|-------|--------|------------|-------------------|
| 1 | reviewed | dsp-api@6db51448d | 1 |
| 2 | in-progress | the Phase 1 commit | 0 |

## Chunk queue

- 1.1 Write `assets/import-dsp-app.sh`, `shellcheck` clean, filter-repo pinned (inline)
- 1.2 Run it; check tree, tags, `#NNN` rewrite (inline)
- 1.3 Second run, reproducibility (inline)
- 1.4 Draft PR (inline)
- 1.5 Phase review
- 2.0 Rebuild on `main` after the Prepare merges (inline)

## Chunks

| id | repo | status | commit(s) | summary | blocker |
|----|------|--------|-----------|---------|---------|
| 1.1 | dsp-api | complete | bbd52d522 | import script; filter-repo `a40bce548d2c` pinned; shellcheck clean | none |
| 1.2 | dsp-api | complete | 9d27f6e45 (merge) | `frontend/` tree identical to dsp-app `origin/main` (`a29ce19d2`, v14.3.0); API tree unchanged; 315 tags (313 `dsp-app-v*`, 2 `dsp-js-v*`), all release-shaped; 0 bare `#NNN`; newest release commit tagged `dsp-app-v14.3.0`; lockfile unchanged, so no lockfile commit | none |
| 1.3 | dsp-api | complete | — | second run from the pushed copy replayed bbd52d522; `git rev-list refs/import/dsp-app \| shasum -a 256` = `639da6a6…` on both runs (3,438 commits); kept the pushed tip | none |
| 1.4 | dsp-api | complete | — | draft PR #4480, body says landed by push, never merged with the button | none |
| 1.5 | dsp-api | complete | 58a6a878f (amend of bbd52d522) | phase review (consistency, simplicity, reference, dune; reduced form, no skeptics): rerere auto-continue on replay, refusal to run in-tree, tag filter = acceptance regex, label check simplified, manifest pairs explicit; declined: historical banner, rev-list merge, xargs, widen label grep, Nix-shell note; plan sketch update deferred | none |
| 2.0 | dsp-api | complete | 7343e22a3 (merge), Phase 1 commit replayed | rebuilt on `main` `717bcb3bc` (Prepare PRs #4456, #4457, #4481 merged 2026-12-01; H3 resolved); dsp-app `main` `7039850d1` (3,439 commits, one openapi-sync bump since Phase 1); API tree unchanged, `frontend/` identical to the import, 315 tags, lockfile unchanged; Phase 1 boxes ticked and this journal folded into the Phase 1 commit (#4454 merged) | none |

## Deferrals

- Phase 1: the plan's import-script sketch is stale against the script (tag fetch and pruning, lockfile skip, label-check skip before Phase 2, rerere auto-continue, in-tree refusal), and its H8 row lacks the PR-mapping rule (runbook S15 notes); update both in a later integration commit, not on #4454.

## Deviations

- Phase 1: the plan's tag criterion ("count equals dsp-app's `v[0-9]*` plus `dsp-js-v*` tags") holds only with an extra `fetch --tags` in the filtered clone: nine release tags (`v1.3.1`, `v1.5.0-snapshot`, `v1.7.0`, `v1.7.1`, `v2.1.0-snapshot`, `v2.2.0-snapshot`, `v3.0.0-SNAPSHOT`, `v6.0.1`, `v10.1.1`) point at commits outside dsp-app `main`, which `--single-branch` never fetches. Added, per ADR-0015 decision 3 (all `v*` tags imported). The non-release tags `1.2.0` and `v.1.0.0-beta.1` are dropped before the fetch (the rename would turn the second into `dsp-app-v.1.0.0-beta.1`).
- Phase 1: the closing stale-label check is skipped while `frontend/MODULE.bazel` exists, since the labels are rewritten only in Phase 2 (538 matching lines on the raw import, as the spike counted); the lockfile commit is skipped when the lock is unchanged.

## Side findings

- Phase 1: `git push` of the branch (all of dsp-app's history) reported `curl 28 Operation too slow` and a hang-up, yet the server had accepted the ref; check `git ls-remote` before retrying. A retry with `-c http.lowSpeedLimit=0` is harmless.

- Phase 1: first CI run on #4480: `Check formatting` fails on markdownlint over the imported `frontend/**` Markdown (1,446 error lines; scalafmt and SPDX headers pass). Expected until Phase 3 adds `--ignore 'frontend/**'` to the root `just check`.

- Phase 1: `//modules/ingest:test` fails on CI on both #4480 runs at `IngestServiceSpec` "… complete under one permit" (30 s timeout, target ~190 s on the remote executor). Not caused by the import: it passes locally on the integration branch (27.7 s), and DEV-7931's branch, which has no `frontend/`, fails the same test the same way (run 46448677266). `main` last ran it green at 14:14 (30.9 s).

## Closeout

<!-- written once when status flips to complete -->
