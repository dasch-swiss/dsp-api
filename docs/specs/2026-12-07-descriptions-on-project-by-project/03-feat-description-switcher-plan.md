---
title: "feat: Description switcher in dsp-app"
type: feat
date: 2026-12-08
author: Raitis Veinbahs
status: draft
repository: dasch-swiss/dsp-api
repositories: []
prd: 02-description-switcher-design.md
linear: DEV-8162
---

# feat: Description switcher in dsp-app

## Overview

dsp-app follows the per-project `resourceDescriptionsEnabled` setting (DEV-8161, already in dsp-api): system admins
switch it in a new project settings tab (DEV-8164); the resource editor always shows existing built-in descriptions and
offers adding one, in the editor and in the create-resource form, only where the project is switched on (DEV-8163).
The requirements are the goals `@G1`–`@G20` of [the design](02-description-switcher-design.md); this plan defines
tasks `@Tn`, assumptions `@An` and open questions `@Qn`, and refers to goals with `^Gn`.

## Problem Statement / Motivation

dsp-app hides the built-in description on every resource except audio and video segments (the guard in
`GenerateProperty._commonFilter`). Descriptions written through the API or dsp-tools are invisible, and RDU cannot
prepare a project for descriptions. The per-project setting exists in dsp-api but nothing in dsp-app reads or writes it.

## Proposed Solution

Three groups of work on disjoint files:

- **Group A, the switch (^G6):** a system-admin-only settings tab with one slide toggle that reads the project
  through the generated `AdminAPIApiService` and writes the PUT endpoint.
- **Group B, the editor (^G2, ^G3, ^G4, ^G13):** a pure rule in `generateProperty.ts` decides whether the built-in
  description row stays; `PropertiesDisplayComponent`, which renders every property list of the resource editor,
  applies it with the project from `ResourceFetcherService.project$`.
- **Group C, the create form (^G16):** `CreateResourceFormComponent` fetches the project with the class definition and,
  where the rule allows, lets `hasDescription` through as a collapsed first field.

C reuses B's rule, so B lands first. A runs in parallel with B.

## Technical Considerations

- **Where the rule lives.** `shared/app-common` may depend only on `dsp-js` and `core/config` (`frontend/ARCH-MAP.md`),
  so `generateProperty.ts` gets the setting as a plain boolean, never a service. `commonProperty` runs inside
  `generateDspResource` before any project is known, so it only reorders; the drop happens later, in
  `PropertiesDisplayComponent`.
- **Every editor surface.** `<app-properties-display>` is the only renderer of property rows: default, image, media,
  segment, annotation and compound tabs all use it, inside a `ResourceFetcherService` context. Region, incoming and
  compound resources therefore follow the rule without their own change. `project$` derives from `resource$`, so a
  `prime()`d resource gets it too.
- **Segments (^G5)** are recognised by resource type in the rule, so they need no project.
- **Export dialog.** Removing the guard from `_commonFilter` would add the description to `classProperty`, which only
  the export dialog uses; `classProperty` keeps excluding it explicitly (design, out of scope).
- **Data table.** `build-column-model.ts` makes a column for every property that passes `isEditableInResourceEditor`,
  the description included. It follows the switch (@A5): the description column is left out when the project is
  switched off, read from the same source as the resource editor, so the predicate stays in step with `commonProperty`.
- **Ordering.** `_sortByGuiOrder`'s second sort pushes properties without `guiOrder` (the description) to the bottom;
  the move to first position runs after it.
- **Create form.** `hasDescription` is already in every class's property list (inherited cardinality 0-n,
  `salsah-gui:Richtext`), and the `indexOf` filter at `create-resource-form.component.ts:332` drops it. Letting it
  through gives it a real `guiDef`, and `template-editor-switcher` renders the richtext editor; `_getPropertiesObj`
  already skips a property whose array holds no value.
- **Generated client.** The PUT method is generated at build time from the API spec; its exact name
  (likely `putAdminProjectsIriProjectiriResourceDescriptions`) is checked in the generated `AdminAPIApiService` (@A1).
  `openapi_files.bzl` already lists the request model, so no regeneration commit is expected.
- **Falsy `false`.** The setting is a boolean whose `false` is meaningful; compare with `=== true`, never truthiness.

### Accessibility

| Control or view                  | Design-system component                            | Keyboard path                                                                                                                                         | Name / role / state                                                            | State choice                                                                                    | Announcements                                 |
| -------------------------------- | -------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------- | --------------------------------------------- |
| Offer adding descriptions toggle | `mat-slide-toggle`, `color="primary"`              | One Tab stop after the intro; Space toggles; focus stays on the toggle after save or revert                                                           | Name from the visible label via `aria-labelledby`; role switch; `aria-checked` | Disabled while loading and while a save is in flight; hidden only for non-sysadmins (whole tab) | Save failure through the app's error snackbar |
| Settings nav entry               | Existing `mat-nav-list` item                       | Unchanged tab order, last entry                                                                                                                       | Existing link semantics                                                        | Absent for non-sysadmins                                                                        | None                                          |
| + Add description (create form)  | `mat-button` with `add` icon, as other add buttons | Tab reaches it before the class's fields; activating it moves focus into the new richtext editor; removing the last value returns focus to the button | Accessible name "Add description"                                              | Shown only where the rule offers the description                                                | None                                          |
| Empty description row (editor)   | Existing property row with Add button              | Unchanged                                                                                                                                             | Unchanged                                                                      | Removed, not disabled, where the rule does not offer it                                         | None                                          |

Contrast: the toggle's on colour against white is Material's primary, already used across the app. Reflow: the
control row wraps label above toggle at 320px, as the View restrictions grid does.

## Implementation Phases

Phase 1 runs its two groups in parallel subagents, each in its own worktree; their branches are merged back into
`feature/dev-8162-description-switcher-design-and-implement` before Phase 2. Group A's and Group C's i18n keys sit
in different sections of the same four files; the merge resolves by keeping both.

### Phases

#### Phase 1: The switch and the editor rule

##### Group A: system-admin switch (^G6) — DEV-8164

- [x] @T1 (^G11) Move `.subtitle` and `.control-label` from `view-restrictions.component.scss` into a shared partial in
  `frontend/libs/vre/ui/styles`, used by View restrictions; its page looks the same as before.
- [x] @T2 (^G7) Add `RouteConstants.resourceDescriptions` in `frontend/libs/vre/core/config/src/lib/app-config/app-constants.ts`.
- [x] @T3 (^G8) Add the settings child route in `frontend/apps/dsp-app/src/app/app.routes.ts` with
  `canActivate: [SysAdminGuard]`, after `viewRestrictions`.
- [x] @T4 (^G8) Show the nav entry in `SettingsPageComponent` only when `UserService.isSysAdmin$` is true, after
  View restrictions (add the `core/session` dep to the library's `BUILD.bazel` if missing).
- [x] @T5 (^G9, ^G10, ^G12) New standalone OnPush `ResourceDescriptionsSettingsComponent` in
  `project-settings/resource-descriptions/`: `<h2>`, `.subtitle` intro, `.control-label` row with `mat-slide-toggle`;
  reads `resourceDescriptionsEnabled` with `getAdminProjectsIriProjectiri`, writes with the generated PUT on change.
- [x] @T6 (^G10) Toggle states: disabled until the GET returns; a GET failure shows the error and no toggle; disabled
  while the PUT is in flight; a failed PUT reverts the toggle and shows the error snackbar.
- [x] @T7 (^G9) i18n keys (tab, title, intro, label) under `pages.project.resourceDescriptions` in de, en, fr, it.
- [x] @T8 (^G10) Jest spec for the component: initial state from the GET, PUT body `{enabled}` on toggle, revert on PUT
  failure. Catches: a toggle that shows "off" for an on project, or keeps "on" after a failed save.
- [x] @T9 (^G8) Jest spec for `SettingsPageComponent` nav: entry present for a sysadmin, absent otherwise.
- [x] @T10 (^G9) Storybook story for the component (off, on, load error) with `play()`, stubbing `AdminAPIApiService`
  as `image-settings.component.stories.ts` does.

##### Group B: editor rule (^G2, ^G3, ^G4) — DEV-8163

- [x] @T11 (^G2) Remove the global `hasDescription` guard from `GenerateProperty._commonFilter`; keep the description
  out of `classProperty` explicitly.
- [x] @T12 (^G13) `commonProperty` moves the built-in `hasDescription` (`Constants.HasDescription`) to the first
  position, after `_sortByGuiOrder`.
- [x] @T13 (^G3, ^G4, ^G5, ^G19) New pure `GenerateProperty.offersDescription(props, resourceType, enabled: boolean)`:
  true for Audio/VideoSegment; otherwise `enabled === true` and no property in `props` is a direct subproperty of
  `hasDescription`.
- [x] @T14 (^G14, ^G15) `PropertiesDisplayComponent` injects `ResourceFetcherService`, combines `project$` with the
  resource input and drops the built-in description row when it has no values and `offersDescription` is false; an
  unloaded or failed project counts as switched off (@A2).
- [x] @T16 (^G2, ^G3, ^G4, ^G5, ^G19) Jest spec for `generateProperty.ts` covering the design's edge-case table:
  switched on/off × with/without value × subproperty present × segment, and first position. Catches: a description
  hidden in a switched-off project, or offered beside a subproperty.
- [x] @T17 (^G14, ^G15) Jest spec for `PropertiesDisplayComponent`: empty description row present when switched on,
  absent when switched off or while the project loads, present with values in both.
- [x] @T18 (^G14) Stub `project$` in `makeResourceFetcherServiceStub` (`stories.helpers.ts`) and in every story that
  mounts `PropertiesDisplayComponent` for real; add stories for a switched-on and a switched-off resource.
- [x] @T19 Run `nix develop .#frontend --command just -f frontend/justfile test`; it passes.
- [x] @T20 Run `nix develop .#frontend --command just -f frontend/justfile lint`; it passes.
- [x] @T21 Merge the Group A and Group B worktree branches into the feature branch; resolve i18n by keeping both sides.
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 2: The create form, single description and data model (^G16, ^G21, ^G22) — DEV-8163

- [x] @T22 (^G16, ^G18) `CreateResourceFormComponent` fetches the project with `getAdminProjectsIriProjectiri(projectIri)`
  alongside the class definition; a failed fetch counts as switched off (@A2).
- [x] @T23 (^G16, ^G19) Where `GenerateProperty.offersDescription` is true for the class's properties, let
  `Constants.HasDescription` through the `indexOf` filter and place it before the class's own fields.
- [x] @T24 (^G17, ^G21) The description's `FormArray` starts empty; its row shows "+ Add description" while empty,
  adds one richtext value on click, offers no second value, and lets that value be removed, which collapses it again.
- [x] @T25 (^G17) Focus moves into the new editor on add and back to the button on collapse.
- [x] @T26 (^G17) i18n key for "Add description" in de, en, fr, it.
- [x] @T27 (^G16, ^G17, ^G18) Extend `create-resource-form.component.spec.ts`: description offered first and collapsed
  when switched on; absent when switched off, on a failed project fetch, and beside a subproperty; the payload carries
  `hasDescription` only when a value was entered. Catches: an empty richtext value posted, or a description offered
  in a switched-off project.
- [x] @T34 (^G21) In the editor, the Add button of the built-in description shows only while the resource has no
  description value (segments excepted, ^G5); the change sits with the rule in `generateProperty.ts` and the add-button
  condition in `property-values.component.ts`.
- [x] @T35 (^G21) Jest specs: no Add button on a resource with one description, Add button on one without (switched on),
  segments unchanged; create form offers no second description value. Catches: a second description added.
- [x] @T36 (^G22, ^G23) The data model's class cards (`data-models-rail/class-card-description.ts`) take the
  project's setting and, where `offersDescription` holds for the class, put a read-only description row first, not
  draggable, with no edit or remove controls. The shared `buildDataModelGraph` stays unchanged, so the Properties
  table never lists the built-in description (deviation, see the journal).
- [x] @T37 (^G22, ^G23) Jest spec for `class-card-description`: the description row first when switched on, absent when
  switched off and beside a subproperty. Catches: the description listed in a switched-off project.
- [x] @T15 (^G24) `build-column-model.ts` leaves the description column out when the project's switch is off, read from
  the same source as the resource editor; its "stays in step with `commonProperty`" comment says so. Spec: column
  present when switched on, absent when switched off. Catches: a description column in a switched-off project.
- [x] @T28 (^G17) Storybook story for the create form with the description collapsed and expanded, with `play()`.
- [x] @T29 Run `nix develop .#frontend --command just -f frontend/justfile ci`; it passes.
- [x] @T30 Run `eng:test-browser` on the settings tab, the resource editor and the create form; no defect reported.
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 3: Ship

- [x] @T31 Curate commits per `docs/development/commit-conventions.md`, one per scope per slice, Linear id in each
  subject (DEV-8164 for Group A, DEV-8163 for B and C); run `just commit-lint`; it passes.
- [x] @T32 Open a draft PR assigned to the author; the description lists one line per change group of the diff.
- [x] @T33 Run `/eng:workflows:finalize` on the PR.
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

## Assumptions and Open Questions

- @A1 (^T5) The generated PUT method is `putAdminProjectsIriProjectiriResourceDescriptions(projectIri, { enabled })`;
  checked against the generated `AdminAPIApiService` before use.
- @A2 (^T14, ^T22) A project that has not loaded, or failed to load, counts as switched off: nothing is offered, and
  existing descriptions still show (^G2).
- @A3 (^T14) In a switched-off project, deleting the last description removes the row, since it is then empty (^G15).
- @A4 (^T22) The create form reads the setting of its own `projectIri` input, also when opened nested from a link
  value of another resource.
- @A5 (^T15) The data table hides the description column when the switch is off.
- @Q1 (^G4) Closed 2026-12-08: the column is hidden whenever the switch is off, even if it has values (^G24).

## Human Actions

| Id  | Action                                                   | Who    | When         | Why not the agent                   |
| --- | -------------------------------------------------------- | ------ | ------------ | ----------------------------------- |
| H1  | [x] Agree the design with Balduin (DEV-8162 "done when") | Raitis | before start | A conversation between people       |
| H2  | On dev, check the "done when" of DEV-8163 and DEV-8164   | Raitis | after ship   | Needs the merged PR deployed to dev |

## Acceptance Criteria

- [x] ^G2 A resource with a built-in description shows it, at the top, in switched-on and switched-off projects.
- [x] ^G14 In a switched-on project, a resource without one shows an empty Description row with Add under "Show all
  properties".
- [x] ^G15 In a switched-off project, a resource without one shows no Description row, also under "Show all properties".
- [x] ^G16 ^G17 The create form offers "+ Add description" first, collapsed, only in switched-on projects.
- [x] ^G21 A resource gets at most one description through the app: Add shows only while it has none, in editor and
  create form.
- [x] ^G24 The Data tab's table shows a description column only in switched-on projects.
- [x] ^G22 ^G23 Data models › Resource classes lists the description first and read-only in switched-on projects only.
- [x] ^G19 A class with its own subproperty of the description offers neither in the editor nor in the create form.
- [x] ^G5 Audio and video segments behave as before.
- [x] ^G7 ^G8 The Resource descriptions tab is listed and reachable for system admins only; a project admin typing
  its URL is sent to the not-allowed page.
- [x] ^G10 Toggling saves at once; a failed save reverts the toggle and shows an error.
- [x] Keyboard only: the toggle is reachable and switchable with Tab and Space, and "+ Add description" moves focus into
  the new editor.
- [x] `nix develop .#frontend --command just -f frontend/justfile ci` passes.

## Dependencies & Risks

- Depends on DEV-8161 (merged): `resourceDescriptionsEnabled` on the project and the PUT endpoint.
- Injecting `ResourceFetcherService` into `PropertiesDisplayComponent` breaks stories that mount it without a stub
  (^T18).
- Moving the shared styles can change View restrictions' look (^T1, checked by ^T30).

## Success Metrics

The acceptance criteria hold in `eng:test-browser` locally, and the "done when" of DEV-8163 and DEV-8164 holds on dev
(H2).

## References

- Rule today: `frontend/libs/vre/shared/app-common/src/lib/generateProperty.ts:33-43`
- Property rows: `frontend/libs/vre/resource-editor/resource-editor/src/lib/properties/properties-display/properties-display.component.ts:56`
- Project in the editor: `frontend/libs/vre/resource-editor/resource-editor/src/lib/representation/resource-fetcher.service.ts:31-36`
- Create form filter: `frontend/libs/vre/resource-editor/resource-editor/src/lib/resource-creator/create-resource-form.component.ts:332`
- Add-value button pattern: `frontend/libs/vre/resource-editor/resource-editor/src/lib/resource-creator/property-values-creator.component.ts:36-47`
- Settings routes: `frontend/apps/dsp-app/src/app/app.routes.ts:101-134`; guard: `frontend/apps/dsp-app/src/app/main/guard/sys-admin.guard.ts`
- Layout to copy: `frontend/libs/vre/pages/project/project/src/lib/project-settings/view-restrictions/`
- Learnings: `dasch-specs/learnings/test-failures/storybook-real-container-di-breakage.md`,
  `dasch-specs/learnings/logic-errors/boolean-false-fails-truthiness-validation.md`
