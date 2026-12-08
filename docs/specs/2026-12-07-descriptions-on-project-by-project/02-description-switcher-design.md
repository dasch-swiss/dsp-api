---
title: Description switcher in dsp-app
date: 2026-12-08
author: Raitis Veinbahs
status: draft
repositories: []
---

# Description switcher in dsp-app

The built-in resource description (`knora-api:hasDescription`, richtext, any number of values) gets a per-project switch.
dsp-api stores it as `resourceDescriptionsEnabled` on the project (DEV-8161). This design covers how dsp-app shows the
switch, and how the resource editor and the create-resource form follow it. Implementation: DEV-8164 (the switch) and
DEV-8163 (editor and create form).

Each requirement is a goal with an id: `@Gn` marks where it is defined, `^Gn` refers to it, and the `^Gn` after
an id names its parent goal.

@G1 Descriptions are switched on project by project, when the project is ready for them, and no existing
description is ever hidden.

## Rules

1. @G2 (^G1) An existing description is always shown, in every project, and can be edited and deleted by whoever may
   edit the resource.
2. @G3 (^G1) Adding a description is offered only in a switched-on project.
3. @G4 (^G3) In a switched-off project, a resource without a description shows no trace of the property, also with "Show
   all properties" on.
4. @G5 (^G1) Audio and video segments keep their current behaviour: a description is always shown and offered.
5. @G21 (^G3) A resource gets a single description: adding one is offered only while it has none, in the editor and
   in the create form. A resource that already has several (written through the API) still shows them all (^G2).
   Segments are excepted (^G5).

## D1: The switch

@G6 (^G1) A system admin switches descriptions on and off for a project in its settings.

- @G7 (^G6) A new tab in the project settings, **Resource descriptions**, listed after **View restrictions**.
- @G8 (^G6) Listed and routed for system admins only: the menu entry is hidden for everyone else, and the route gets a
  system-admin guard on top of the settings' `ProjectAdminGuard`, so a project admin who types the URL is turned away.
- @G9 (^G6) The tab copies the layout of **View restrictions**:
    - an `<h2>` header, **Resource descriptions**;
    - right below it, a `<p class="subtitle">` intro in that page's style (60% black, 20px bottom margin): "Whether
      resources of this project offer adding a description. Existing descriptions are always shown, whatever this
      setting.";
    - then a control row like "GROUP BY" and its toggle: a label in `.control-label` style (12px, weight 500,
      uppercase, 0.4px letter spacing, 50% black), 12px gap, then the control. The label is **Offer adding
      descriptions**; the control is a slide toggle.
- @G10 (^G6) The toggle is off (knob left, grey) or on (knob right, in the app's primary colour), and saves on change:

  ```text
  Resource descriptions
  Whether resources of this project offer adding a description. Existing descriptions
  are always shown, whatever this setting.

  OFFER ADDING DESCRIPTIONS   -O----------     (off)
  OFFER ADDING DESCRIPTIONS   ----------O-     (on)
  ```

- @G11 (^G9) The styles are shared, not copied: `.subtitle` and `.control-label` move to a shared stylesheet both pages
  use.

- @G12 (^G10) It reads `resourceDescriptionsEnabled` from the project (`getAdminProjectsIriProjectiri`) and writes it
  with `PUT /admin/projects/iri/{projectIri}/resource-descriptions` (`{ "enabled": true | false }`), through the
  generated `AdminAPIApiService`.
- The resource editor loads the project for every resource it opens (`ResourceFetcherService.project$`), so the next
  resource opened after a change follows it without a reload.

## D2: The resource editor

- @G13 (^G2) The built-in description is the **first row** of the property list, whatever the class's `guiOrder` (the
  knora-base cardinality has none, which today sorts it to the bottom).
- A resource **with** a description: the row shows its values like any other property (^G2).
- @G14 (^G3) A resource **without** a description in a **switched-on** project: an empty **Description** row with the
  usual **Add** button, shown and hidden by the "Show all properties" toggle exactly like every other empty property.
- @G15 (^G4) A resource **without** a description in a **switched-off** project: the row is removed from the list, not
  just hidden, so "Show all properties" does not bring it back (^G4).
- This replaces the guard in `GenerateProperty._commonFilter`. The guard needs the project's setting, which
  `commonProperty` does not have today; it gets it from `ResourceFetcherService.project$`.

## D3: The create-resource form

- @G16 (^G3) In a **switched-on** project, the form offers the built-in description at the top, above the class's own
  fields.
- @G17 (^G16) It starts **collapsed**: a **+ Add description** button. Clicking it opens one richtext field. The field
  is optional, no second value can be added (^G21), and removing it collapses it again.
- @G18 (^G4) In a **switched-off** project, the form has no description, as today.
- The form currently drops every knora-api property (`create-resource-form.component.ts`, the `indexOf` filter); the
  description is let through as the one exception, under the switch.

## D4: Subproperties of the description

A project may have its own property that is a subproperty of `hasDescription` (e.g. an "Abstract").

- @G19 (^G3) If the resource's class has such a property, the project's own property **replaces** the built-in one for
  adding: neither the editor nor the create form offers adding a built-in description, even in a switched-on project.
- @G20 (^G1) The subproperty itself shows and is added like any other project property, at its own `guiOrder`,
  independent of the switch.
- Existing built-in descriptions still show at the top (^G2, ^G13). In a half-prepared project a resource can therefore
  show both the built-in description and the project's subproperty; that is accepted.
- "Subproperty" means a direct `subPropertyOf hasDescription` in the class's property definitions.

## D5: The data model

- @G22 (^G3) In **Data models › Resource classes**, each class card of a **switched-on** project lists the built-in
  description first, as a read-only row: no edit, remove or drag control, like any built-in property.
- @G23 (^G4, ^G19) A switched-off project, and a class with its own subproperty of the description, list no built-in
  description row.

## Edge cases

| Case                                                    | Editor                                    | Create form          |
| ------------------------------------------------------- | ----------------------------------------- | -------------------- |
| Switched on, no description                             | Empty row at the top, Add button          | + Add description    |
| Switched on, has description                            | Values at the top, no Add button (^G21)   | n/a                  |
| Switched off, no description                            | Nothing, also with "Show all properties"  | Nothing              |
| Switched off, has description                           | Values at the top, editable and deletable | n/a                  |
| Class has a subproperty, built-in value exists          | Both shown; built-in at the top           | Only the subproperty |
| Class has a subproperty, no built-in value, switched on | Only the subproperty                      | Only the subproperty |
| Audio or video segment                                  | Unchanged                                 | Unchanged            |

## D6: The data table

- @G24 (^G3) The table view in the Data tab shows a description column only in a **switched-on** project. In a
  switched-off project the column is hidden, even where resources have descriptions.

## Out of scope

- The description in the resource header and the resource list (DEV-7436).
- The export dialog's property list (`GenerateProperty.classProperty`) keeps the built-in description out, as today.
