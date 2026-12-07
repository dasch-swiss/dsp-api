---
plan: docs/specs/2026-12-07-descriptions-on-project-by-project/01-feat-resource-descriptions-setting-plan.md
base_commit: 290dd7fee1
branch: feature/dev-8161-dsp-api-stores-a-per-project-setting-for
started: 2026-12-07
status: in-progress
---

# Execution Journal: 01-feat-resource-descriptions-setting-plan

## Repos

| repo    | base_commit | branch                                                    | merge_strategy | status      | pr    |
|---------|-------------|-----------------------------------------------------------|----------------|-------------|-------|
| dsp-api | 290dd7fee1  | feature/dev-8161-dsp-api-stores-a-per-project-setting-for | rebase         | in-progress | #4515 |

## Log

### 2026-12-07

- Branch made in a worktree (`.claude/worktrees/dev-8161`), not in the main checkout: that one holds uncommitted
  DEV-8030 work of another session.
- ^A2: the proposal agreed in conversation had a `MigrateOnlyBuiltInGraphs` bump to v61; the repo rule for purely
  additive optional properties (case 3) makes it unnecessary, so the plan drops it.
- ^A3 checked by reading `AdminDataQuery` and `ProjectMigrationImportService`.
- `AuthorizationMatrixE2ESpec` fails when an endpoint has no row, so ^T8 is required, not optional.
- ^T1: the `Vocabulary` constant was left out; nothing reads it, and one constant less is one less to remove (^G6).
- ^T11 added during ^T4: the repo dies on saving a built-in project, so the endpoint answers 400 for one instead of
  a 500.
- ^T10 added: the admin projects endpoint page lists every route.
- Unit: `KnoraProjectRepoLiveSpec`, `EntityRepoQueriesSpec` (goldens gain `?n14`), `ProjectServiceSpec`,
  `KnoraProjectServiceSpec`: 71 tests green.
- E2E (`AdminProjectsEndpointsE2ESpec`, `AuthorizationMatrixE2ESpec`, `ResourceDescriptionE2ESpec`): every new test
  and the matrix coverage check green. 48 failures, all `/ingest/...` matrix rows: the local Sipi container answers
  `sipi_no_report` to the test JPEG upload that prepares those rows. Not touched by this change; left to CI.
