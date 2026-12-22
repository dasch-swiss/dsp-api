---
title: "RDU can lift existing description properties"
date: 2026-12-10
author: "Raitis Veinbahs"
status: draft
linear_project: "P-DEV-430"
---

# RDU can lift existing description properties

## Context

Every resource can carry descriptions through the built-in `kb:hasDescription` (0-n, `TextValue`, shown as Richtext),
and projects may define subproperties of it. Many projects modelled a description long before that property existed,
as a property of their own. To a consumer such as OAI-PMH, such a property is just another text field. Today three
projects are mapped by hand in `ResourceMetadataRules.descriptionPropertyIri`; that does not scale.

This PRD covers the second project of the initiative "Resource descriptions reach the Repository": a way for RDU to
turn an existing project property into a recognised description. RDU decides per project which property that is; this
work gives them the operation.

Relevant facts about today's data model:

- Plain text and Richtext are both stored as `kb:TextValue`. They differ only per value: `kb:hasTextValueType`
  (`UnformattedText`, `FormattedText`, `CustomFormattedText`), plus a mapping, XML and standoff for formatted text.
  Writing a value does not check it against the property's GUI element.
- A value hangs off its resource as `resource --property--> value`; its version history hangs off the value via
  `kb:previousValue`. Moving a value to another property therefore does not touch its history.
- No existing route can change a property's super-property or move values between properties.

Decisions that hold across the initiative and apply here: the API is never gated by the per-project description
switch; descriptions are 0-n; RDU are system admins, so RDU-only operations are system-admin-only.

## Goals

- RDU can lift one property of one project, on their own, by calling a route from Claude Code.
- After a lift, the property's values are served as `kb:hasDescription` or as a subproperty of it.
- A lift loses no text.

## Core Features

**Two ways to lift, chosen per property by the caller.**

| | Fold | Re-parent |
| --- | --- | --- |
| When | The property adds nothing beyond "description" | The property is more specific than a description |
| Values | Move to `kb:hasDescription` | Stay on the property |
| Ontology | The property's cardinalities are removed and the property is deleted | `kb:hasDescription` replaces `kb:hasValue` as the property's super-property, and it gets the Richtext GUI element |

**Plain text becomes Richtext in both ways.** Each `UnformattedText` value becomes a `FormattedText` value with the
standard mapping and the same text. `FormattedText` values with the standard mapping are taken over unchanged.

**Custom standoff mappings are refused.** A property with any `CustomFormattedText` value cannot be lifted, in either
way. This may be relaxed for re-parenting later, where the values would not need to change.

**Dry run.** The same request can be sent as a dry run, which reports what a lift would change and what it would lose,
and changes nothing.

## User Stories

`@REQ-n.m` marks the origin of a requirement; the implementation plan refers to it as `^REQ-n.m`.

### US-1: Fold a property into the built-in description

As RDU, I want to fold a project property that is just "a description" into `kb:hasDescription`, so that the project
has one description and consumers recognise it.

- @REQ-1.1 (Event-driven): When a system admin folds a property, the API shall move every value of that property,
  deleted values included, to `kb:hasDescription` on the same resource, keeping the value's IRI and history.
- @REQ-1.2 (Event-driven): When a system admin folds a property, the API shall remove the property's cardinalities from
  every class of the project that has one.
- @REQ-1.3 (Event-driven): When a system admin folds a property, the API shall delete the property's definition from its
  ontology, once its values and cardinalities are gone.
- @REQ-1.4 (Unwanted-behaviour): If the property has subproperties, then the API shall refuse the fold.
- @REQ-1.6 (Unwanted-behaviour): If the property has a direct super-property in dsp-api other than `kb:hasValue` and
  `kb:hasDescription`, from a project ontology or from `kb`, then the API shall refuse the fold and name that
  super-property.
- @REQ-1.5 (Ubiquitous): Folding shall proceed even where it relaxes the property's constraints: its minimum or maximum
  cardinality and its GUI order give way to those of `kb:hasDescription`.

### US-2: Re-parent a property under the built-in description

As RDU, I want to keep a more specific project property and make it a subproperty of `kb:hasDescription`, so that
consumers recognise it as a description without the project losing its own meaning.

- @REQ-2.1 (Event-driven): When a system admin re-parents a property, the API shall replace the property's direct
  super-property `kb:hasValue` with `kb:hasDescription`.
- @REQ-2.2 (Event-driven): When a system admin re-parents a property, the API shall set the property's GUI element to
  Richtext.
- @REQ-2.3 (Ubiquitous): Re-parenting shall leave the property's IRI, labels, comments, super-properties outside
  dsp-api (external vocabulary mappings) and cardinalities unchanged.
- @REQ-2.4 (Unwanted-behaviour): If the property is already a subproperty of `kb:hasDescription`, then the API shall
  refuse the re-parenting and say so.
- @REQ-2.5 (Unwanted-behaviour): If any resource of a class that has a cardinality on the property already has a
  `kb:hasDescription` value of its own, then the API shall refuse the re-parenting and list those resources.
- @REQ-2.6 (Unwanted-behaviour): If the property has a direct super-property in dsp-api other than `kb:hasValue`, from a
  project ontology or from `kb`, then the API shall refuse the re-parenting and name that super-property.
- @REQ-2.7 (Unwanted-behaviour): If the property has subproperties, then the API shall refuse the re-parenting.

### US-3: Plain-text values become Richtext

As RDU, I want plain-text description properties to be liftable, so that I do not have to copy values over by hand.

- @REQ-3.1 (Event-driven): When a property is lifted in either way, the API shall turn each of its `UnformattedText`
  values into a `FormattedText` value with the standard mapping.
- @REQ-3.2 (Ubiquitous): The text of a converted value shall be the same as before, including special characters.
- @REQ-3.3 (Ubiquitous): Conversion shall turn each line break (`\n` or `\r\n`) into a `<br/>` element in the value's
  markup.
- @REQ-3.4 (Ubiquitous): Conversion shall rewrite each value in place, keeping its IRI, UUID and permissions.
- @REQ-3.5 (Ubiquitous): Conversion shall cover every version of a value and deleted values, so that no plain-text value
  remains under a lifted property.
- @REQ-3.6 (Unwanted-behaviour): If any value of the property is not a text value, or has a custom standoff mapping, then
  the API shall refuse the lift and name the offending values.

### US-4: See what a lift would do

As RDU, I want to see what a lift would change before it changes anything, so that I can check it with the project.

- @REQ-4.1 (Event-driven): When a system admin sends a lift as a dry run, the API shall report the number of values that
  would move or convert, the classes whose cardinalities would change, and each constraint a fold would relax.
- @REQ-4.2 (Event-driven): When a system admin sends a lift as a dry run, the API shall change nothing.
- @REQ-4.3 (Event-driven): When a system admin sends a fold as a dry run, the API shall warn that the property's IRI
  will no longer exist, so saved queries and clients that use it stop working.
- @REQ-4.4 (Unwanted-behaviour): If a lift would be refused, then a dry run of it shall report the same reason.
- @REQ-4.5 (Event-driven): When a system admin sends a fold as a dry run of a property that is a sub-property of a
  vocabulary outside dsp-api, such as `dcterms:description`, the API shall warn that each such mapping is lost.

### US-5: Only RDU can lift

- @REQ-5.1 (Unwanted-behaviour): If the caller is not a system admin, then the API shall refuse the lift.
- @REQ-5.2 (Ubiquitous): A lift shall not depend on whether the project has descriptions switched on.

## Decisions

- **Values are rewritten in place, not versioned.** A new version would put a plain-text version into the history of a
  value whose property now holds only Richtext: an inconsistency in the data, with no gain, since the text is the same.
  For the same reason the conversion covers earlier versions too.
- **Line breaks become real `<br/>` markup.** A bare `\n` survives storage but collapses to a space in dsp-app's
  Richtext viewer (`innerHTML`, no `white-space` rule), so a multi-line description would show as one line. `<br/>`
  maps to `StandoffBrTag` in the standard mapping, which is how the Richtext editor stores a line break, so a converted
  value cannot be told from a native one. In `valueHasString` the break appears as the separator U+001E, as for all
  Richtext with line breaks.
- **A fold may relax cardinalities.** A required or single-valued property becomes `kb:hasDescription`, which is 0-n;
  its GUI order goes too. The fold is not refused for that: choosing fold over re-parent is RDU's call, and the dry run
  shows what is relaxed. RDU re-parents where a constraint matters.
- **A fold deletes the property definition**, as the project requires ("the property goes away"), rather than leaving
  it unused in the ontology. dsp-api cannot find saved queries that use its IRI, so the dry run warns instead.
- **No direct descriptions before a re-parent.** Once the property is a subproperty of `kb:hasDescription`, its
  cardinality replaces the inherited `kb:hasDescription` in every class that has it, so direct `kb:hasDescription`
  values there could be read but no longer edited. A re-parent therefore requires that none exist in those classes.

## Constraints

- One property of one project per call.
- Exposed as an API route only; RDU calls it through Claude Code.
- The ontology change is one update and comes last. Values are converted and moved before it, in steps that can run
  again safely (ADR-0011: each context writes only its own graphs). If a lift fails part-way, some values may already
  be converted or moved while the ontology is unchanged; sending the same request again finishes it.

## Success Criteria

- RDU has lifted the description property of a real project on stage, on their own, and dsp-api then serves that
  project's descriptions as `kb:hasDescription` or as a subproperty of it.
- The three projects hand-mapped in `ResourceMetadataRules` can be lifted.

## Out of Scope

- Deciding which property is a project's description (RDU's judgement).
- Checking the two ways of lifting with RDU against real examples (handled by the project lead).
- Resources with no description-like value (the bulk project).
- OAI-PMH reading the lifted descriptions (a separate issue).
- Lifting properties with a custom standoff mapping.
- Lifting several properties, or several projects, in one call.
- Any dsp-app UI.

## Open Questions

None.
