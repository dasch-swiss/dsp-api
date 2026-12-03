---
title: "chore(ci): Run only the checks a change can affect"
type: chore
date: 2026-12-03
author: "Marcin Procyk"
status: draft
linear: DEV-8178
linear_project: move-dsp-app-into-the-dsp-api-repository-36d51c6894df
---

# chore(ci): Run only the checks a change can affect

## Overview

One shell script, `.github/scripts/classify-changes.sh`, turns a PR's changed-file list into three outputs: `app`, `api` and `docs`. Both `changes` jobs (`build-and-test.yml` and `app-ci.yml`) call it instead of their own `grep` lines. A docs-only PR then runs only `Docs Test`; a PR that changes only maintenance files runs only the always-on checks (`Check formatting`, `Commit hygiene`, readiness). PRs that touch the API or the app run the same jobs as today.

## Problem Statement / Motivation

The two workflows classify the same file differently:

- `build-and-test.yml` (`changes` job, `api` output): any file outside `frontend/` is an API change. A `docs/` or `eng.yaml` change runs unit, IT, E2E, the container healthcheck and `Docs Test`.
- `app-ci.yml` (`changes` job, `api` output, added by DEV-8149): excludes `docs/` and every `*.md`, but counts maintenance files as API, so they also run `DSP-APP Unit tests` and the E2E matrix.

Both rules are also wrong in a way that matters once `api` gets narrower:

- `docs/03-endpoints/ingest.md` is a Bazel input: root `BUILD.bazel` exports it and `//modules/ingest:test` lists it as `data` (`SupportedFileTypeSpec` checks that the documented extensions match the supported ones). A rule that treats all of `docs/` as docs-only skips a unit test whose input changed.
- `\.md$` anywhere (app-ci's rule) also matches `.md` files inside `src/test/resources/**`, which Bazel test targets glob as resources (e.g. `modules/webapi/src/test/resources/.../writers/README.md`).

## Proposed Solution

**One classifier, fail-safe by default.** `classify-changes.sh` reads changed paths, one per line, on stdin and prints `app=…`, `api=…` and `docs=…` lines for `$GITHUB_OUTPUT`. Every path that is not known to be docs-only or inert counts as an API change, so a new top-level file or directory runs everything until someone adds it to a list.

Path classes, checked in this order:

| Class | Paths | Sets |
| --- | --- | --- |
| Bazel-read docs | every path the root `BUILD.bazel`'s `exports_files` lists (today `docs/03-endpoints/ingest.md`) | `api`, `docs` |
| App | `frontend/`, and app-ci's existing shared-file list: `MODULE.bazel(.lock)`, `.bazelrc`, `.bazelversion`, `.bazelignore`, `platforms/`, `flake.(nix\|lock)`, `.github/workflows/app-*.yml`, `.github/actions/` | `app`; the shared files other than `app-*.yml` also set `api` and `docs` (`app-*.yml` holds no API job) |
| Docs | `docs/`, `mkdocs.yml`, except a `BUILD`, `BUILD.bazel` or `*.bzl` file under `docs/` (Everything else: it would make `docs/` a Bazel package) | `docs` |
| Inert | root `*.md`; `.claude/`; `eng.yaml`; `.commitlintrc.yml`; `.markdownlint.yml`; `.github/renovate.json`; `.github/workflows/*.yml` except `build-and-test.yml` and `app-*.yml` | nothing |
| Everything else | `modules/`, `tools/`, `bazel/`, `test_data/`, `justfile`, `build-and-test.yml`, `.github/scripts/`, any new path | `api`, `docs` |

Rules:

- `api=true` when any path falls in "Bazel-read docs" or "Everything else", or is an App shared file (not under `frontend/`, not `app-*.yml`).
- `docs=true` when `api=true` or any path is in "Docs". `Docs Test` keeps running for every API change, as today (it also builds `modules/ingest`'s own mkdocs site).
- `app` keeps app-ci's current pattern unchanged (app and API separation stays as it is).
- Blank lines are dropped (both jobs print the list with `printf '%s\n'`, so an empty diff arrives as one blank line). Zero paths after that (no diff computed): `app=true api=true docs=true`.

**Wiring:**

- `build-and-test.yml`: the `changes` job pipes its file list into the script and exposes `api` and `docs`. `Build and Unit Test`, `Build and IT Test`, `Build and E2E Test` and `Run the healthcheck from the container` keep their guard on `api`; `Docs Test` guards on `needs.changes.outputs.docs != 'false'`. `Check formatting` stays ungated. Push runs are unchanged (the job is skipped on push and every job runs).
- `app-ci.yml`: the `changes` job replaces its `app` and `api` `grep` blocks with the script. `automation_skip`, `bot_push`, `only_workflows` and `docs_only` stay in the workflow: they depend on the event, the author or the app's own subfolders, not on the shared classification.
- Every guard keeps `!cancelled()` and `!= 'false'`, so a failing script fails the `changes` job and the jobs run instead of skipping.

**Tests** live in `.github/scripts/classify-changes.test.sh`, in the style of `check-commit-count.test.sh`. `just test-scripts` already runs every `.github/scripts/*.test.sh` in the always-on `Commit hygiene` job, so no recipe or workflow change is needed to run them.

## Alternative Approaches Considered

- **Treat the API's own workflows as inert, as DEV-8178's problem statement lists them.** Rejected for `build-and-test.yml` only: a PR that edits a step of `test-it` would merge without that job ever running, and the break would surface first on `main`'s push run. app-ci already applies the same rule to itself (`app-*.yml` sets `app`). The other non-app workflows (`commit-hygiene.yml`, `readiness.yml`, `docker-publish.yml`, `publish-*.yml`, `create-release.yml`, `release-dsp-js.yml`, `claude.yml`) are inert: no PR job exercises them, so running the API suites proves nothing about them.
- **All of `docs/` as docs-only (the cheapest list).** Fails on a PR that changes `docs/03-endpoints/ingest.md`: `//modules/ingest:test` reads it and would not run. Deriving the exception from the root `BUILD.bazel` (instead of naming the file in the script) keeps a future `exports_files` entry from reintroducing the gap; the test asserts it.
- **An allow-list for `api` (only `modules/`, `MODULE.bazel`, `tools/` … set it).** Fails on any build input nobody listed, e.g. `maven_install.json` or a new top-level Bazel package: the API suites would skip and the break would land on `main`. The deny-list fails the other way, running too much.
- **`dorny/paths-filter` with a shared filters file.** Adds a third-party action whose glob dialect differs from the `grep` rules both workflows already use; the bash script is testable with the existing `just test-scripts` harness at no new cost.
- **A composite action under `.github/actions/`.** Would also work (it is resolved from the PR's checkout via `./`), but a script is enough for one function, and the test harness already covers `.github/scripts/`.

## Technical Considerations

- **Required checks keep reporting.** All gating stays as job-level `if:`; nothing moves to a workflow-level `paths:` filter (DEV-8062's rule, stated in both workflow headers). No job is renamed, so the ruleset's nine required checks (`Check formatting`, `Build and Unit Test`, `Build and IT Test`, `Build and E2E Test`, `Commit hygiene`, `DSP-APP Unit tests`, `DSP-APP Linting`, `DSP-APP E2E tests`, `Docs Build Test`) still resolve. `Docs Test` is not required.
- **app-ci's `api` widens for one file and narrows for maintenance.** `docs/03-endpoints/ingest.md` and `.md` files outside the root and `docs/` now count as API, so they run `DSP-APP Unit tests` and E2E too (a small over-run, the price of one definition). Maintenance files no longer run them.
- **Script contract.** Bash, sourceable (functions plus a `main` guard) like `check-commit-count.sh`, with `set -euo pipefail` inside the guard, so sourcing it from the test file does not abort the test run on the first non-zero return. It finds the root `BUILD.bazel` from its own location (`$(dirname "${BASH_SOURCE[0]}")/../..`), not from the current directory, and strips `#` comments before reading the quoted paths of `exports_files`. Paths arrive with `core.quotePath=false` and `--no-renames`, as both jobs already compute them.
- **Root `CHANGELOG.md` is not a docs input.** `docs/09-release-notes/index.md` contains an `include-markdown "../../CHANGELOG.md"` block, but the root `mkdocs.yml` does not enable the `include-markdown` plugin, so the block renders as text. Root `*.md` stays inert. (Release PRs, the only ones that change it, skip every job anyway.)
- **Comments** in both workflows follow `CONVENTIONS.md` § Comments: they cite the script, not this plan or the issue's phases.

## Implementation Approach

One commit, `chore(ci): run only the checks a change can affect (DEV-8178)`, on `feature/dev-8178-dsp-api-ci-run-only-the-checks-a-change-can`, stacked on `feature/dev-8149-payoff-plan` (PR #4496).

- [x] Add `.github/scripts/classify-changes.sh` implementing the path classes and rules under Proposed Solution
- [x] Add `.github/scripts/classify-changes.test.sh` with cases that fail if a class is dropped or misordered: `docs/` only → `docs` only; maintenance file only → all false; `docs/03-endpoints/ingest.md` → `api`; each of `modules/x`, `MODULE.bazel`, `.bazelrc`, `flake.nix`, `platforms/x`, `tools/x`, `justfile` → `api=true docs=true` (and `app=true` for the shared build files); `frontend/x` → `app` only; `.github/workflows/build-and-test.yml` → `api`; `.github/workflows/app-ci.yml` → `app` only; `.github/workflows/commit-hygiene.yml` → all false; `modules/webapi/src/test/resources/x/README.md` → `api` (a `.md` outside the root and `docs/` is a build input); root `README.md` → all false; `.claude/skills/x/SKILL.md` → all false; `docs/BUILD.bazel` → `api`; an unknown new root file → `api`; `docs/x` plus `eng.yaml` → `docs` only; `docs/x.md` plus `modules/y` → `api=true docs=true`; `frontend/x` plus `docs/y` → `app=true docs=true api=false`; zero bytes → all true; a single blank line → all true
- [x] In the same test file, assert that every path in the root `BUILD.bazel`'s `exports_files` classifies as `api=true` (catches a new Bazel-read file under `docs/` or a root `*.md`)
- [x] Wire `build-and-test.yml`'s `changes` job to the script and expose `docs`; switch `Docs Test`'s guard to `docs`; update the header comment and the `changes` job comment to describe the classes by pointing at the script
- [x] Wire `app-ci.yml`'s `changes` job to the script for `app` and `api`, keeping the empty-diff branch's `only_workflows=false docs_only=false`; update the comments above the `app` and `api` blocks
- [x] Update `ARCH-MAP.md`'s CI gating rules (around the `needs.changes.outputs.api` rule and the "app's CI jobs skip…" rule) to name the shared classifier and the `docs` output
- [x] Update ADR-0015's "Required checks" decision line: "Changes to shared root files … `.github/` run everything" becomes the classifier's rule (shared build files and `build-and-test.yml` run everything; inert files run only the always-on checks)
- [x] Run `just test-scripts`; it passes
- [x] Run `just check`; it passes
- [x] Run `nix develop .#frontend --command just -f frontend/justfile check-required-checks`; it reports `ok` for all nine required checks
- [ ] Run `just commit-lint`; it passes
- [ ] Push and open the PR with `gh pr create --base feature/dev-8149-payoff-plan`; its own CI runs every API and app job (it changes `build-and-test.yml`, `app-ci.yml` and `.github/scripts/`) and is green, except the unrequired `Pixeleye Snapshots`
- [ ] Probe a docs-only PR: a draft PR titled `DO NOT MERGE: DEV-8178 docs probe` based on this branch, one commit adding a sentence to a `docs/` page; `gh pr checks` shows `Docs Test` passed, every API test job, the healthcheck and every app test, lint, Storybook and docs job skipped, and the required checks all pass (the `changes` jobs and the always-run aggregators `DSP-APP E2E tests`, `Storybook Interaction Tests` and `Pixeleye Status Fallback` pass, as on every PR)
- [ ] Probe a maintenance-only PR: a draft PR titled `DO NOT MERGE: DEV-8178 maintenance probe` based on this branch, one commit changing a comment in `eng.yaml`; `gh pr checks` shows no test job ran: besides `Check formatting`, `Commit hygiene` and readiness, only the `changes` jobs and the always-run aggregators passed; `Docs Test` and every API and app test job skipped; the required checks all pass
- [ ] Close both probe PRs unmerged and delete their branches
- [ ] Record the probe results (check names, passed or skipped) in the PR body

## Human Actions

| Id | Action | Who | When | Why not the agent |
| --- | --- | --- | --- | --- |
| H1 | Review and merge the PR, after #4496 has merged and the branch has been rebased onto `main` (`git rebase --onto origin/main <old #4496 tip> <branch>`, then `git push --force-with-lease`) | dsp-api maintainer | after ship | Merging is the owner's decision |
| H2 | Do not merge between a Monday release cut and that week's Wednesday prod deploy | dsp-api maintainer | after ship | It changes which checks gate a PR during the release window; timing is the owner's call |

## Acceptance Criteria

- [ ] A PR changing only `docs/**` (other than a file the root `BUILD.bazel` exports) runs `Docs Test` and none of the API test jobs or app jobs (docs probe)
- [ ] A PR changing only a maintenance file runs no API test job and no app job (maintenance probe)
- [ ] A PR changing `modules/**`, `MODULE.bazel`, `.bazelrc`, `flake.*`, `platforms/`, `tools/` or the root `justfile` runs the same jobs as today (classifier tests, and this PR's own run)
- [ ] A PR changing `docs/03-endpoints/ingest.md` runs `Build and Unit Test` (classifier test)
- [ ] Every required check reports, passed or skipped, in each case above; `check-required-checks` reports no drift
- [ ] Both workflows take `app` and `api` from `classify-changes.sh`; neither keeps its own path pattern for them
- [ ] `classify-changes.test.sh` runs in `Commit hygiene` via `just test-scripts` and passes

## Dependencies & Risks

- **Stacked on #4496.** The branch builds on `app-ci.yml` as #4496 leaves it. If #4496 changes `app-ci.yml`'s `changes` job before it merges, rebase onto its new tip.
- **A misclassified build input skips its tests.** Mitigated by the fail-safe default (unknown paths are API), the `exports_files` drift test, and the inert list holding only files no Bazel target, image or PR job reads.
- **The API jobs on `main` are unaffected by a classifier bug.** `build-and-test.yml` skips its `changes` job on push, so every API job runs on `main` (`docs` is then empty, which passes `!= 'false'`).
- **`app-ci.yml` on `main` changes slightly, deliberately.** It classifies the pushed range (`BEFORE..HEAD`) through the same script, so a push touching only inert files no longer runs `DSP-APP Unit tests` and E2E on `main`, and a push touching only a `.md` under `modules/` now does. The empty-diff and failed-fetch branch still runs everything before the script is called.
- **Out of scope, already there before this change:** app-ci's `app` pattern misses `tools/workspace_status.sh` (it stamps `STABLE_APP_GIT_VERSION`), `bazel/` and `maven_install.json`, so those changes skip the app's lint, gate, Storybook and docs jobs (unit and E2E still run through `api`). `app` stays unchanged here.
- **Probe PRs are visible to the team** for the minutes they are open; their titles say they must not be merged.

## Success Metrics

- Docs probe: `Docs Test` the only test job that runs (today a docs-only PR runs the four API test jobs, the healthcheck and `Docs Test`).
- Maintenance probe: no test job runs (today it also runs `DSP-APP Unit tests` and the E2E matrix).
- This PR's own run: every API and app job runs and passes.

## References

- Change detection today: `.github/workflows/build-and-test.yml` (`changes` job), `.github/workflows/app-ci.yml` (`changes` job)
- Test harness pattern: `.github/scripts/check-commit-count.test.sh`, `just test-scripts` (root `justfile`), run in `.github/workflows/commit-hygiene.yml`
- Bazel-read docs file: root `BUILD.bazel` (`exports_files`), `modules/ingest/BUILD.bazel` (`//modules/ingest:test` `data`), `modules/ingest/src/test/scala/swiss/dasch/domain/SupportedFileTypeSpec.scala`
- Docs build inputs: `justfile` (`docs-build`, `docs-ingest-build`), `mkdocs.yml`, `modules/ingest/mkdocs.yml`
- Required checks: `frontend/scripts/check-required-checks.sh`; job-level `if:` rule from DEV-8062
- Gating rules to update: `ARCH-MAP.md` (CI gating), `docs/adr/0015-move-dsp-app-into-frontend.md` ("Required checks")
- Institutional learnings: none on CI change detection; `dasch-specs/learnings/configuration-errors/github-actions-composite-action-main-ref-pr-isolation.md` explains why a shared script (or a `./` composite action) is read from the PR's own checkout
