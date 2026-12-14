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

- [ ] @G0 RDU can lift an existing description property of a project, on their own, through one route (P-DEV-430).
    - [ ] @G1 The route exists, is system-admin-only and works regardless of the description switch. ^REQ-5.1
      ^REQ-5.2 ^A1 ^A2
        - [ ] @T1 `POST /admin/maintenance/projects/{shortcode}/lift-description-property` in
          `MaintenanceEndpoints` on `systemAdminPolicyEndpoint`. Body: `propertyIri`, `mode` (`fold` | `reparent`),
          `lastModificationDate` (of the property's ontology), `dryRun` (default `false`). Response: the lift report
          (^T12), also on a real run. Wiring in `MaintenanceServerEndpoints` and `MaintenanceRestService`
          (request validation: shortcode, `IriDto` → `PropertyIri` via `IriConverter`, 400 on a bad IRI).
        - [ ] @T2 `LiftDescriptionPropertyService` in `slice/ontology/domain/service/`: checks (^G2), plan of changes
          (^G5), dry run or execute (^G6), all under `IriLocker.runWithIriLock(ONTOLOGY_CACHE_LOCK_IRI)`, with
          `OntologyTriplestoreHelpers.checkOntologyLastModificationDate` first and `ontologyCache.refreshCache()`
          after the write.
    - [ ] @G2 A lift that must not happen is refused before anything is written, with a reason naming the offending
      property, class or values. ^REQ-1.4 ^REQ-2.4 ^REQ-2.5 ^REQ-3.6 ^REQ-4.4 ^A3 ^A4 ^A10
        - [ ] @T3 Checks for both modes: the property belongs to an ontology of the project; its
          `objectClassConstraint` is `kb:TextValue`; no class outside the project's ontologies has a cardinality on
          it; none of its values (current, earlier versions, deleted) is `CustomFormattedText` or has a mapping other
          than `StandardMapping`.
        - [ ] @T4 Fold only: the property has no subproperties; every class that will receive the values allows
          `kb:hasDescription` once the property's own cardinality is gone (no other project subproperty of
          `kb:hasDescription` overrides it there, ^A4).
        - [ ] @T5 Re-parent only: the property is not already a subproperty of `kb:hasDescription` (directly or
          indirectly) ^REQ-2.4; no resource of a class with a cardinality on P has a direct `kb:hasDescription` value,
          the report listing any that do ^REQ-2.5 ^A10.
    - [ ] @G3 Fold. ^REQ-1.1 ^REQ-1.2 ^REQ-1.3 ^REQ-1.5 ^A5 ^A6
        - [ ] @T6 `FoldDescriptionPropertyQuery` (`sparql"..."`, `slice/ontology/repo/`): one `Update` of
          `;`-joined operations, in this order, because `DeletePropertyQuery` refuses while anything still points at
          the property: (1) re-point `<res> P <v>` to `<res> kb:hasDescription <v>` for every value, deleted ones
          included, shifting `kb:valueHasOrder` past the resource's existing `kb:hasDescription` values (^A5);
          (2) set each touched resource's `kb:lastModificationDate`; (3) delete every blank-node restriction on P
          (`ReplaceClassCardinalitiesQuery` pattern); (4) delete P's definition; (5) bump the ontology's
          `kb:lastModificationDate`, guarded by the previous date in `WHERE`.
    - [ ] @G4 Re-parent. ^REQ-2.1 ^REQ-2.2 ^REQ-2.3 ^A10
        - [ ] @T7 `ReparentDescriptionPropertyQuery`: add `rdfs:subPropertyOf kb:hasDescription`; replace
          `salsah-gui:guiElement` with `salsah-gui:Richtext` and drop P's `salsah-gui:guiAttribute`s (Richtext takes
          none); bump the ontology's `kb:lastModificationDate`. Labels, comments, other super-properties and
          cardinalities untouched.
    - [ ] @G5 Plain text becomes standard-mapping Richtext in place, across all versions and deleted values.
      ^REQ-3.1 ^REQ-3.2 ^REQ-3.3 ^REQ-3.4 ^REQ-3.5 ^A7 ^A8 ^A9
        - [ ] @T8 `PlainTextToRichtext` (pure, `slice/resources/domain/`): escape `& < >`, turn `\r\n` and `\n` into
          `<br/>`, wrap in `<text>…</text>`, convert with `StandoffTagUtilV2.convertXMLtoStandoffTagV2` and the
          standard mapping into `TextWithStandoffTagsV2`. `valueHasXml` rendered as `TextValueContentV2` renders it.
        - [ ] @T9 `ConvertTextValuesQuery`: for a batch of value IRIs, delete `kb:valueHasString`,
          `kb:hasTextValueType` and insert the new string, `kb:FormattedText`, `kb:valueHasMapping`,
          `kb:valueHasMaxStandoffStartIndex`, `kb:valueHasXml` and the standoff nodes. Standoff patterns reuse
          `InsertValueQueryBuilder.buildStandoffPatterns`. IRI, UUID, permissions, language, comment, order,
          creation date and `kb:previousValue` untouched.
        - [ ] @T10 `LiftDescriptionPropertyRepo.findPlainTextValues(P)`: every value reachable as `<res> P ?v` and
          `?v kb:previousValue* ?old`, deleted ones included, with no mapping (^A7).
    - [ ] @G6 Dry run reports what a lift would do and writes nothing. ^REQ-4.1 ^REQ-4.2 ^REQ-4.3 ^REQ-4.4
        - [ ] @T11 Dry run runs every check of ^G2 and the counting queries, and stops before any `Update`.
        - [ ] @T12 Report: mode; values to move; values to convert (current / earlier versions / deleted); classes
          whose cardinality goes, each with the relaxed cardinality and GUI order; for a fold, the warning that P's
          IRI will no longer exist; on refusal, the reasons. Same shape for a real run, with what was done.
    - [ ] @G7 Verified.
        - [ ] @T13 Unit: `PlainTextToRichtextSpec` (escaping, `\n`, `\r\n`, empty string, leading and trailing
          breaks, non-BMP characters); query render specs for ^T6, ^T7, ^T9 against expected SPARQL.
        - [ ] @T14 Integration (`test-it`, own fixture `test_data/project_data/lift-description-data.ttl` with a
          small project ontology: one Richtext and one plain-text description property, a class with min 1 and one
          with max 1, a value with an earlier version, a deleted value, a resource that already has a
          `kb:hasDescription` value, a custom-mapping value): each mode × each text type; every refusal of ^G2;
          the dry run leaves the dataset byte-identical; after a lift, v2 returns the values as
          `knora-api:hasDescription` (fold) or under P with P a subproperty of it (re-parent), and the version
          history converts too.
        - [ ] @T15 E2E: a project admin gets 403; `AuthorizationMatrixE2ESpec` row for the route.
        - [ ] @T16 `docs/03-endpoints/api-admin/maintenance.md` documents the route, both modes, the dry run and the
          report; `just -f frontend/justfile openapi-generate` if the new models change the OpenAPI file list.
    - [ ] @G8 Shipped: draft PR, `/eng:workflows:finalize`, description built from the diff's change groups.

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
- @A9 Values are converted in batches before the ontology change, not in the same `Update`: a large property would
  make one `Update` too big. A batch only touches values that still have no mapping, so it is idempotent; a converted
  value is valid and reads the same under the old property. The move and the ontology change then run as one
  `Update`. A failure can leave some values converted; running the lift again finishes it. Decided with the user.
- @A10 A cardinality on a re-parented P replaces the inherited `kb:hasDescription` in that class
  (`OntologyHelpers.overrideCardinalities`). Direct `kb:hasDescription` values there would stay readable but no longer
  editable, so a re-parent refuses while any exist in those classes. Classes without P are not affected. Decided with
  the user.

## Open questions

None.

## Execution

One phase in dsp-api. The tasks share the service, the repo and the fixture, so they run in sequence in this session.

Order: ^T8 → ^T13 (converter part) → ^T10 → ^T9 → ^T3 → ^T4 → ^T5 → ^T6 → ^T7 → ^T11 → ^T12 → ^T2 → ^T1 → ^T14
→ ^T15 → ^T16 → ^G8.

Commits (rebase-merged; `docs/development/commit-conventions.md`): `feat(ontology)` for the route, the service and
the ontology queries with tests; `feat(resources)` for the plain-text conversion with its tests, landing first; this
plan, the PRD and the journal go in the first commit of the slice.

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

Earlier versions and their history do not move: they hang off `<res/values/V1>` through `kb:previousValue`, which
stays. A deleted value moves like a current one (its `<res> P <v>` triple stays after deletion).

### Case 4: fold, plain-text property

Case 3, plus the value conversion of case 2 on every moved value, its earlier versions and deleted values.
`ex:hasBeschreibung`'s deleted definition carries its `salsah-gui:guiElement salsah-gui:Textarea` and
`salsah-gui:guiAttribute`s.
