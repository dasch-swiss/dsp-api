---
title: "feat: lift a project's description property into kb:hasDescription"
type: feat
date: 2026-12-14
author: "Raitis Veinbahs"
status: draft
prd: 01-lift-description-properties-PRD.md
linear_project: "P-DEV-430"
---

# feat: lift a project's description property into kb:hasDescription

## Overview

One system-admin route lifts one property of one project: **fold** moves its values to `kb:hasDescription` and deletes
the property; **re-parent** makes it a subproperty of `kb:hasDescription`. In both, plain-text values become
standard-mapping Richtext in place, with line breaks as `<br/>`. A dry run reports the same without writing.

Requirements: `01-lift-description-properties-PRD.md`. Linear: P-DEV-430, DEV-7437 (folded into ^REQ-3.1 to ^REQ-3.6).

## Goals

ID syntax: `@X` marks the one origin of an ID, `^X` a reference to it. Requirements (`@REQ-n.m`) originate in the PRD;
goals, tasks, assumptions and open questions originate here. Goals form a tree; tasks are subgoals, assumptions and
open questions hang off goals. Done is marked in place with `[x]`; the journal records the path.

Shape (ADR-0011): Data Model owns the lift, because its subject is a property. It changes the ontology graph itself
and reaches the project data graph only through a contract that Resources & Values publishes. ^A11

- [x] @G0 RDU can lift an existing description property of a project, on their own, through one route (P-DEV-430).
    - [x] @G1 Resources & Values publishes the value operations a lift needs, as its first ADR-0011 contract. ^A11
      ^A12
        - [x] @T17 `ContractFailure` in the shared kernel (`slice/common/contract/`): `Refused(reason)` and
          `Unavailable(reason)`, the two failures of ADR-0011 decision 4.
        - [x] @T18 `DescriptionValuesContract` in `slice/resources/contract/`, every operation taking the caller
          (`User`) and refusing a caller who is not a system admin: `survey(caller, property, classes)` (counts of
          values to move and to convert by current / earlier version / deleted; the IRIs of values that are not
          text or have a custom mapping; the resources of `classes` that have a direct `kb:hasDescription` value);
          `convertPlainText(caller, property, batchSize)` (converts in batches what is left, returns the count);
          `moveToDescription(caller, property)` (moves what is left, returns the count). Request and response types
          belong to the contract.
        - [x] @T8 `PlainTextToRichtext` (pure, `slice/resources/domain/`): escape `& < >`, turn `\r\n` and `\n` into
          `<br/>`, wrap in `<text>…</text>`, convert with `StandoffTagUtilV2.convertXMLtoStandoffTagV2` and the
          standard mapping into `TextWithStandoffTagsV2`. `valueHasXml` rendered as `TextValueContentV2` renders it.
        - [x] @T10 Survey queries in `slice/resources/repo/` (`sparql"..."`): values reachable as `<res> P ?v` and
          `?v kb:previousValue* ?old`, deleted ones included, classified by mapping (^A7); resources of given classes
          with a direct `kb:hasDescription` value.
        - [x] @T9 `ConvertTextValuesQuery`: for a batch of value IRIs still without a mapping, delete
          `kb:valueHasString`, `kb:hasTextValueType` and insert the new string, `kb:FormattedText`,
          `kb:valueHasMapping`, `kb:valueHasMaxStandoffStartIndex`, `kb:valueHasXml` and the standoff nodes
          (`InsertValueQueryBuilder.buildStandoffPatterns`). IRI, UUID, permissions, language, comment, order, creation
          date and `kb:previousValue` untouched. ^A9
        - [x] @T6 `MoveValuesToDescriptionQuery`: re-point `<res> P <v>` to `<res> kb:hasDescription <v>` for every
          value, deleted ones included, with `kb:valueHasOrder` shifted past the resource's existing
          `kb:hasDescription` values (^A5), and set each touched resource's `kb:lastModificationDate` (^A6).
          Idempotent: a re-run finds nothing left to move.
        - [x] @T19 `DescriptionValuesContractLive` (`slice/resources/service/`) wires the queries and the converter;
          `DescriptionValuesContractInMemory` (test scope) models values in memory; one contract suite runs against
          both (Live in `test-it`, InMemory in unit tests).
    - [x] @G2 Data Model reaches those operations only through its own gateway. ^A11
        - [x] @T20 `DescriptionValues` gateway trait in `slice/ontology/gateways/`, in Data Model's words, and
          `DescriptionValuesLive` there, calling the contract and mapping its types; wired in `LayersLive`.
    - [x] @G3 A lift that must not happen is refused before anything is written, with a reason naming the offending
      property, class or values. ^REQ-1.4 ^REQ-2.4 ^REQ-2.5 ^REQ-3.6 ^REQ-4.4 ^A3 ^A4 ^A10
        - [x] @T3 Ontology checks, both modes, from the ontology cache: the property belongs to an ontology of the
          project; its `objectClassConstraint` is `kb:TextValue`; no class outside the project's ontologies has a
          cardinality on it.
        - [x] @T4 Fold only: the property has no subproperties; no class with the property in its cardinalities has
          another subproperty of `kb:hasDescription` there (^A4).
        - [x] @T5 Re-parent only: the property is not already a subproperty of `kb:hasDescription` ^REQ-2.4.
        - [x] @T21 Data checks through the gateway's survey: no value of the property is non-text or has a custom
          mapping ^REQ-3.6; for a re-parent, no resource of a class with the property has a direct
          `kb:hasDescription` value ^REQ-2.5.
    - [x] @G4 Fold and re-parent change the ontology graph. ^REQ-1.2 ^REQ-1.3 ^REQ-1.5 ^REQ-2.1 ^REQ-2.2 ^REQ-2.3
        - [x] @T22 `FoldDescriptionPropertyQuery` (`slice/ontology/repo/`): delete every blank-node restriction on P
          (`ReplaceClassCardinalitiesQuery` pattern), then P's definition, then bump the ontology's
          `kb:lastModificationDate`, guarded by the previous date; `;`-joined, one `Update`. Runs after the move,
          because `DeletePropertyQuery`'s pattern refuses while any triple points at P.
        - [x] @T7 `ReparentDescriptionPropertyQuery`: add `rdfs:subPropertyOf kb:hasDescription`; replace
          `salsah-gui:guiElement` with `salsah-gui:Richtext` and drop P's `salsah-gui:guiAttribute`s; bump the
          ontology's `kb:lastModificationDate`. Labels, comments, other super-properties and cardinalities untouched.
    - [x] @G5 The lift runs as ordered, re-runnable steps. ^REQ-1.1 ^REQ-3.1 ^REQ-3.2 ^REQ-3.3 ^REQ-3.4 ^REQ-3.5 ^A9
      ^A12
        - [x] @T2 `LiftDescriptionPropertyService` (`slice/ontology/domain/service/`), under
          `IriLocker.runWithIriLock(ONTOLOGY_CACHE_LOCK_IRI)` for the whole run: check the ontology's
          `lastModificationDate`; run ^G3's checks; stop here on a dry run; convert plain text; for a fold, move the
          values; run the ontology `Update` of ^G4; `ontologyCache.refreshCache()`. A failure after the first write
          leaves the ontology unchanged, and the same request finishes the lift.
    - [x] @G6 Dry run reports what a lift would do and writes nothing. ^REQ-4.1 ^REQ-4.2 ^REQ-4.3 ^REQ-4.4
        - [x] @T12 Report: mode; values to move; values to convert (current / earlier versions / deleted); classes
          whose cardinality goes, each with the relaxed cardinality and GUI order; for a fold, the warning that P's
          IRI will no longer exist; on refusal, the reasons. Same shape for a real run, with what was done.
    - [x] @G7 The route exists, is system-admin-only and works regardless of the description switch. ^REQ-5.1
      ^REQ-5.2 ^A1 ^A2
        - [x] @T1 `POST /admin/maintenance/projects/{shortcode}/lift-description-property` in
          `MaintenanceEndpoints` on `systemAdminPolicyEndpoint`. Body: `propertyIri`, `mode` (`fold` | `reparent`),
          `lastModificationDate` (of the property's ontology), `dryRun` (default `false`). Response: the report
          (^T12). Wiring in `MaintenanceServerEndpoints` and `MaintenanceRestService` (shortcode, `IriDto` →
          `PropertyIri` via `IriConverter`, 400 on a bad IRI).
    - [x] @G8 Verified.
        - [x] @T13 Unit: `PlainTextToRichtextSpec` (escaping, `\n`, `\r\n`, empty string, leading and trailing
          breaks, non-BMP characters); query render specs for ^T6, ^T7, ^T9, ^T22; the contract suite on the
          InMemory double; `LiftDescriptionPropertyService` against the InMemory double (every check, dry run, step
          order, re-run after a failed step).
        - [x] @T14 Integration (`test-it`, own fixture `test_data/project_data/lift-description-data.ttl` with a
          small project ontology: one Richtext and one plain-text description property, a class with min 1 and one
          with max 1, a value with an earlier version, a deleted value, a resource that already has a
          `kb:hasDescription` value, a custom-mapping value): the contract suite on the Live contract; each mode ×
          each text type end to end; the dry run leaves the dataset unchanged; after a lift, v2 returns the values
          as `knora-api:hasDescription` (fold) or under P with P a subproperty of it (re-parent), and the version
          history converts too.
        - [x] @T15 E2E: a project admin gets 403; `AuthorizationMatrixE2ESpec` exemption entry pointing at that spec.
        - [x] @T16 `docs/03-endpoints/api-admin/maintenance.md` documents the route, both modes, the dry run and the
          report; `just -f frontend/justfile openapi-generate` if the new models change the OpenAPI file list.
        - [x] @T23 ADR-0011 records the deviation of ^A12; `ARCH-MAP.md` names the new `contract` and `gateways`
          packages and the edge webapi-ontology gateways → webapi-resources contract.
    - [x] @G9 Shipped: draft PR, `/eng:workflows:finalize`, description built from the diff's change groups.

Done-when (P-DEV-430): RDU lifts a real project's property on stage through this route on their own. Checked after
deploy, outside this plan.

## Assumptions

- @A1 The route lives in the admin maintenance API: system-admin-only one-off repairs already live there
  (`projects/{shortcode}/replace-user-iri`), and it keeps the v2 ontology API free of an RDU-only operation.
- @A2 The caller passes the ontology's `lastModificationDate`, like every other ontology write: the lift changes the
  ontology, and a concurrent edit must fail rather than be overwritten.
- @A3 A property used by classes of other projects' ontologies is refused: a lift is per project.
- @A4 A class in which another project subproperty of `kb:hasDescription` has a cardinality does not accept direct
  `kb:hasDescription` values (`OntologyHelpers.overrideCardinalities`). Folding into such a class is refused rather than
  producing values the cardinality check would reject.
- @A5 Moved values keep their order among themselves and come after the resource's existing `kb:hasDescription`
  values: `kb:valueHasOrder` is per property, and a move would otherwise collide.
- @A6 A fold sets the moved resources' `kb:lastModificationDate`, so harvesters such as OAI-PMH see that they changed.
  A conversion alone does not: the displayed text is the same.
- @A7 A plain-text value is a `kb:TextValue` with no `kb:valueHasMapping`, whatever its `kb:hasTextValueType`
  (`UnformattedText`, `UndefinedTextType` or absent in old data).
- @A8 Standoff tag IRIs follow `StandoffStringUtil`: `<value>/standoff/<startIndex>`.
- @A9 Values are converted in batches, each touching only values that still have no mapping, so a batch is idempotent;
  a converted value is valid and reads the same under the old property. Decided with the user.
- @A10 A cardinality on a re-parented P replaces the inherited `kb:hasDescription` in that class
  (`OntologyHelpers.overrideCardinalities`). Direct `kb:hasDescription` values there would stay readable but no longer
  editable, so a re-parent refuses while any exist in those classes. Classes without P are not affected. Decided with
  the user.
- @A11 ADR-0011 graph sovereignty: Data Model writes only the ontology graphs, Resources & Values only the project data
  graphs, and Data Model reaches the values through Resources & Values' contract and its own gateway. Decided with the
  user. There is no `contract` or `gateways` package yet; this work creates the first of each.
- @A12 ADR-0011 decision 8 asks for a saga with persisted step rows and a worker. No saga machinery exists, so the lift
  runs its steps in order within the request instead: every step is idempotent, the ontology changes last, and the
  same request finishes a lift that failed part-way. Recorded as a deviation in the ADR (^T23). Decided with the user.

## Open questions

None.

## Execution

One phase in dsp-api, in sequence in this session.

Order: ^T17 → ^T8 → ^T13 (converter) → ^T10 → ^T9 → ^T6 → ^T18 → ^T19 → ^T20 → ^T3 → ^T4 → ^T5 → ^T21 → ^T22 → ^T7 →
^T12 → ^T2 → ^T1 → ^T13 (rest) → ^T14 → ^T15 → ^T16 → ^T23 → ^G9.

Commits (rebase-merged; `docs/development/commit-conventions.md`): `feat(resources)` for the contract, its
implementation and the conversion with their tests; `feat(ontology)` for the gateway, the service, the ontology
queries and the route with their tests; `docs(adr)`-style updates to ADR-0011 and `ARCH-MAP.md` ride with the commit
whose code they describe. The PRD, this plan and the journal go in the first commit.

## Triple changes, case by case

Example project: ontology `ex:` (internally
`http://www.knora.org/ontology/0001/ex`), property `ex:hasBeschreibung`, class `ex:Book`, resource `<res>`, value
`<res/values/V1>`. `-` lines are deleted, `+` lines inserted; unprefixed lines stay. `kb:` is knora-base.

### Case 1: re-parent, Richtext property

Ontology only; no value changes.

```diff
 ex:hasBeschreibung a owl:ObjectProperty ;
     rdfs:subPropertyOf kb:hasValue ;
+    rdfs:subPropertyOf kb:hasDescription ;
     kb:objectClassConstraint kb:TextValue ;
     salsah-gui:guiElement salsah-gui:Richtext .
 <ex> kb:lastModificationDate
-    "2026-12-01T10:00:00Z"^^xsd:dateTime .
+    "2026-12-14T09:00:00Z"^^xsd:dateTime .
```

### Case 2: re-parent, plain-text property

The ontology change of case 1, with the GUI element replaced:

```diff
 ex:hasBeschreibung a owl:ObjectProperty ;
     rdfs:subPropertyOf kb:hasValue ;
+    rdfs:subPropertyOf kb:hasDescription ;
     kb:objectClassConstraint kb:TextValue ;
-    salsah-gui:guiElement salsah-gui:Textarea ;
-    salsah-gui:guiAttribute "rows=10" ;
+    salsah-gui:guiElement salsah-gui:Richtext .
```

and every value converted in place (shown for `"a\nb & c"`):

```diff
 <res> ex:hasBeschreibung <res/values/V1> .
 <res/values/V1> a kb:TextValue ;
     kb:valueHasUUID "…" ; kb:hasPermissions "…" ; kb:valueHasOrder 0 ; kb:valueCreationDate "…" ;
-    kb:valueHasString "a\nb & c" ;
-    kb:hasTextValueType kb:UnformattedText ;
+    kb:valueHasString "a\u001Eb & c" ;
+    kb:hasTextValueType kb:FormattedText ;
+    kb:valueHasMapping <http://rdfh.ch/standoff/mappings/StandardMapping> ;
+    kb:valueHasMaxStandoffStartIndex 1 ;
+    kb:valueHasXml "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<text>a<br/>b &amp; c</text>" ;
+    kb:valueHasStandoff <res/values/V1/standoff/0>, <res/values/V1/standoff/1> .
+<res/values/V1/standoff/0> a standoff:StandoffRootTag ;
+    kb:standoffTagHasStart 0 ; kb:standoffTagHasEnd 7 ;
+    kb:standoffTagHasStartIndex 0 ; kb:standoffTagHasUUID "…" .
+<res/values/V1/standoff/1> a standoff:StandoffBrTag ;
+    kb:standoffTagHasStart 1 ; kb:standoffTagHasEnd 1 ; kb:standoffTagHasStartIndex 1 ;
+    kb:standoffTagHasStartParent <res/values/V1/standoff/0> ; kb:standoffTagHasUUID "…" .
```

An earlier version (`<res/values/V0>`, reached by `<res/values/V1> kb:previousValue <res/values/V0>`) and a deleted
value get the same value-level change; neither has a resource triple of its own to change. The resource's
`kb:lastModificationDate` stays (^A6).

### Case 3: fold, Richtext property

Values move; cardinalities and the property go.

```diff
-<res> ex:hasBeschreibung <res/values/V1> .
+<res> kb:hasDescription <res/values/V1> .
 <res/values/V1>
-    kb:valueHasOrder 0 .
+    kb:valueHasOrder 1 .        # only if <res> already had one kb:hasDescription value (^A5)
 <res> kb:lastModificationDate
-    "2026-11-02T08:00:00Z"^^xsd:dateTime .
+    "2026-12-14T09:00:00Z"^^xsd:dateTime .

 ex:Book rdfs:subClassOf
-    _:r .
-_:r a owl:Restriction ;
-    owl:onProperty ex:hasBeschreibung ;
-    owl:maxCardinality "1"^^xsd:nonNegativeInteger ;
-    salsah-gui:guiOrder 3 .

-ex:hasBeschreibung a owl:ObjectProperty ;
-    rdfs:label "Beschreibung"@de ;
-    rdfs:subPropertyOf kb:hasValue ;
-    kb:subjectClassConstraint ex:Book ;
-    kb:objectClassConstraint kb:TextValue ;
-    salsah-gui:guiElement salsah-gui:Richtext .

 <ex> kb:lastModificationDate
-    "2026-12-01T10:00:00Z"^^xsd:dateTime .
+    "2026-12-14T09:00:00Z"^^xsd:dateTime .
```

The move (data graph, Resources & Values) and the ontology change (Data Model) are two updates; the move runs first.
Earlier versions and their history do not move: they hang off `<res/values/V1>` through `kb:previousValue`, which
stays. A deleted value moves like a current one (its `<res> P <v>` triple stays after deletion).

### Case 4: fold, plain-text property

Case 3, plus the value conversion of case 2 on every moved value, its earlier versions and deleted values.
`ex:hasBeschreibung`'s deleted definition carries its `salsah-gui:guiElement salsah-gui:Textarea` and
`salsah-gui:guiAttribute`s.
