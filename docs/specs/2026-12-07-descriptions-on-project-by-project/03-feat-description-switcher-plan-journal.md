---
plan: docs/specs/2026-12-07-descriptions-on-project-by-project/03-feat-description-switcher-plan.md
target_repo: /Users/raitisveinbahs/work/dsp-api/.claude/worktrees/dev-8162
base_commit: bfbb0d45680c79c080307c577d1b024c2669042c
branch: feature/dev-8162-description-switcher-design-and-implement
started: 2026-12-08
problem: >
  dsp-app hides the built-in resource description everywhere except audio and video segments, so descriptions written
  through the API are invisible, and the per-project resourceDescriptionsEnabled setting in dsp-api has no UI. dsp-app
  should always show existing descriptions, offer adding one only in switched-on projects, and let system admins
  switch a project in its settings.
status: in-progress
---

# Execution Journal: 03-feat-description-switcher-plan

## Repos

| repo    | base_commit | branch                                                     | merge_strategy | status      | pr                                                 |
| ------- | ----------- | ---------------------------------------------------------- | -------------- | ----------- | -------------------------------------------------- |
| dsp-api | bfbb0d456   | feature/dev-8162-description-switcher-design-and-implement | rebase         | in-progress | <https://github.com/dasch-swiss/dsp-api/pull/4525> |

## Phases

| phase | status   | phase_base        | review_fix_rounds |
| ----- | -------- | ----------------- | ----------------- |
| 1     | reviewed | dsp-api@bfbb0d456 | 1                 |
| 2     | reviewed | dsp-api@3e71af1b4 | 2                 |
| 3     | reviewed | dsp-api@b03a906d0 | 0                 |

## Chunk queue

| id  | repo    | files                                                                                                                                            | depends_on | checkboxes | acceptance                                                  | context             | replaces |
| --- | ------- | ------------------------------------------------------------------------------------------------------------------------------------------------ | ---------- | ---------- | ----------------------------------------------------------- | ------------------- | -------- |
| 1.1 | dsp-api | ui/styles partial, view-restrictions scss, app-constants, app.routes, settings-page, new resource-descriptions component + spec + story, i18n x4 | —          | T1–T10     | sysadmin-only tab with working toggle; specs and story pass | worktree dev-8162-a | —        |
| 1.2 | dsp-api | generateProperty.ts + spec, properties-display + spec, build-column-model comment, stories.helpers + stories                                     | —          | T11–T18    | rule per design edge-case table; specs pass                 | worktree dev-8162-b | —        |
| 1.3 | dsp-api | merge of 1.1 and 1.2                                                                                                                             | 1.1, 1.2   | T19–T21    | test and lint pass on merged branch                         | —                   | —        |
| 2.1 | dsp-api | create-resource-form + spec + story, property-values-creator, i18n x4                                                                            | 1.3        | T22–T28    | collapsed description field per design                      | —                   | —        |
| 2.2 | dsp-api | —                                                                                                                                                | 2.1        | T29–T30    | ci gate and browser check pass                              | —                   | —        |

## Chunks

| id  | repo    | status   | commit(s)                                                         | summary                                                                                                                                                                              | blocker |
| --- | ------- | -------- | ----------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------- |
| 1.4 | dsp-api | complete | fixups into e905a4546, 3e71af1b4                                  | review fixes: withDescriptionRule single owner, signals in properties display, shared typed project stub, settings state signal and disabledInteractive, sysAdminOnly nav flag, lint | none    |
| 2.1 | dsp-api | complete | 688bbf5df                                                         | create form offers one collapsed description first in switched-on projects; CkEditor autofocus input                                                                                 | none    |
| 2.2 | dsp-api | complete | d1ce09306                                                         | editor Add button only while the resource has no description (segments excepted)                                                                                                     | none    |
| 2.3 | dsp-api | complete | a86adf5bd                                                         | data model class cards list the description first, read-only, in switched-on projects                                                                                                | none    |
| 2.4 | dsp-api | complete | fixups into 3e71af1b4, 688bbf5df                                  | review round 1: rule logic consolidated in GenerateProperty and one settings service; focus without polling                                                                          | none    |
| 2.5 | dsp-api | complete | 12fb97c14, fixups into e905a4546, 3e71af1b4, a86adf5bd, 688bbf5df | review round 2: reactive settings service; description moved from the shared graph to the card layer; data table column follows the switch (T15); setting stubbed in 16 stories      | none    |
| 2.6 | dsp-api | complete | fixup into 341c0e357                                              | browser check: table loads the knora-api hasDescription definition through the ontology cache and puts the column first after the label                                              | none    |

## Deferrals

- eng:test-browser deferred to the final review (intake, 2026-12-08)
- Final review: the settings control label (shared with View restrictions) is rgba(11,11,11,0.5) on white at 12px,
  about 3.7:1, below WCAG AA 4.5:1; left as the copied View restrictions style, for the owner to decide.
- Final review: the settings page scrolls sideways below ~670px wide; View restrictions does the same, so it predates
  this work.

- Phase 1: @T15 (data table follows the switch, owner's change 2026-12-08) moved to Phase 2.

## Deviations

- Phase 2: @T36 placed the data-model description row in the class-card layer instead of `buildDataModelGraph`; in the
  shared graph it leaked into the Properties table with edit and delete controls on a built-in property.

## Side findings

- Final review: the data table had no description column even when switched on: its property definitions came from
  the class's own ontology, which lacks knora-api:hasDescription.
- Phase 1: the project GET returns ProjectGetResponse; the setting is response.project.resourceDescriptionsEnabled.
- Phase 1: the generated PUT is putAdminProjectsIriProjectiriResourceDescriptions(iri, SetResourceDescriptionsRequest);
  openapi_files.bzl is unchanged.
- Phase 2: the settings service's `enabled$` no longer completes; one-shot consumers use `take(1)`.
- Phase 2: the data-model row label uses `instant`, so it does not follow a language switch until reload.
- Phase 2: the data table builds its column model twice on first load (setting arrives after the class).
- Phase 1: //frontend/libs/vre/shared/app-common-to-move:test timed out (60s) under full-suite load; passes alone.

## Closeout

- PR <https://github.com/dasch-swiss/dsp-api/pull/4525> (draft), six commits, finalize made no changes.
- Gates: frontend `ci` and `just check` pass on the branch rebased onto main.
- Browser check on a local stack: settings tab, toggle (mouse, keyboard), editor, create form, data model and table,
  switched on and off; system admin only. It found the missing table column, fixed in 2.6.
- Open: H2 after ship; the settings label contrast (3.7:1) is left for the owner.
