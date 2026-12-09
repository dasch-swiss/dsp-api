---
title: "feat: Researchers can record the elevation of a geographic location"
type: feat
date: 2026-12-08
author: "Marcin Procyk"
status: implemented
# Lists dsp-api too, unlike the PRD: eng execution needs a repositories: entry for every repo heading below.
# Paths are relative to the dsp-api checkout of the loom workspace.
repositories:
  - name: dsp-api
    path: .
  - name: dsp-tools
    path: ../dsp-tools
prd: 01-geolocation-elevation-PRD.md
linear_project: P-DEV-401
# One issue per repository; eng execution reads one id, so the dsp-tools issue (DEV-8500) is named under Dependencies & Risks.
linear: DEV-8499
---

<!-- markdownlint-disable MD001 MD024 -->

# feat: Researchers can record the elevation of a geographic location

## Overview

A `GeolocationValue` gains an optional elevation as the third ordinate of its literal, `<crs> POINT Z (x y z)`, in metres above mean sea level for all three coordinate systems. dsp-api accepts it on write, DSP-APP edits and shows it, dsp-tools imports it from the data XML and writes it through xmllib. Reading, full-text search and CSV export already handle it and need tests or nothing. Two PRs: dsp-api (backend and DSP-APP) first, dsp-tools after the dsp-api release that carries it.

## Problem Statement / Motivation

See the PRD §1 and §2. Desert Networks (0872) must go online in spring 2027 with its heights as part of each location; today dsp-api rejects `POINT Z`, DSP-APP cannot edit such a value and dsp-tools cannot write one.

## Proposed Solution

**dsp-api, write path.** `Geolocation.parse` lets the keyword decide the ordinate count: `POINT` takes exactly two, `POINT Z` (case-insensitive) exactly three. `z` is checked by the same number rule as x and y (`BigDecimal`, as REQ-4.3 asks) and against a CRS-independent range, -12000 to 9000 inclusive, and kept verbatim as `Option[String]`. `toStoredLiteral` writes `<iri> POINT Z (x y z)`; `coordinates` writes `x y z`. Every write path (v2 JSON-LD, bulk import, project import in `OntologyTransformer`) already goes through `parse`. The read path (`decompose` → `PointZ`, `x y z`, `valueHasString`) and CSV export need no change.

**DSP-APP.** `GeolocationFormValue` gains `z: string` (`''` = none). `parseGeolocation` reads two ordinates for a `Point` and three for a `PointZ`; `composeGeolocation` writes `POINT Z (x y z)` only for a non-blank z, otherwise the unchanged 2D literal. The editor gets a third input, "Elevation (m a.s.l.)", with a CRS-independent range check that blocks submission; the viewer appends "Elevation 412.50 m" after the coordinates.

**dsp-tools.** The elevation is a separate optional field end to end, never a key of the horizontal `ordinates` dict: the CRS pair logic (`_get_pair_problem`, xmllib's two-item unpacking, the per-CRS SHACL shapes) stays untouched. `get_geolocation_problem` and `compose_geolocation_literal` take an optional `elevation`. The data XML gets an optional `elevation` attribute; validate-data gets one CRS-independent elevation shape; xmlupload's existing pre-upload check covers the range through the shared util. In xmllib, `elevation` is an optional field of each coordinate class (`GeographicCRS84.create_new(longitude=..., latitude=..., elevation=...)`), so `add_geolocation_multiple` carries a height per point.

## Alternative Approaches Considered

- **xmllib: an `elevation` parameter on `add_geolocation`.** The PRD's wording. Rejected: `add_geolocation_multiple` takes a collection of coordinate objects and would have no place for a per-point height; the height belongs to the point, as in the stored literal. `create_new(..., elevation=...)` is the method parameter the PRD means.
- **dsp-tools: elevation as a third key of `ordinates`.** Zero change in xmllib's serialiser, but every pair check treats a third key as a foreign ordinate (`geolocation_util.py` `_get_pair_problem`, `checkers.py` `check_and_get_if_coordinates_are_nonempty`, `mappers.py` `ORDINATE_NAME_TO_TRIPLE_PROP_TYPE`), so each would need an exception. A separate field costs one serialiser line instead.
- **DSP-APP: a "coordinates required" error when only the elevation is filled.** Not built: a lone x or y already yields no value without an error, and the PRD puts elevation without coordinates out of scope.

## Technical Considerations

- **Lexical rule for z.** Same as x and y in each repository: dsp-api `BigDecimal` (accepts `4E2`), DSP-APP `Number()`, dsp-tools the `decimal_ordinate` pattern. dsp-tools never sends a form dsp-api rejects (its pattern is stricter: `.5`, `5.` and `1e3` must be written `0.5`, `5`, `1000`). DSP-APP can, as it does for x and y today: `0x10`, `0b1` and `0o7` pass `Number()` and fail `BigDecimal`, and a value within double precision of a bound (`9000.0000000000000001`) passes the app's check and fails the backend's exact one. Each is a 400, never stored data.
- **Canonical spacing.** `POINT z(1 2 3)` is stored as `POINT Z (1 2 3)`; the ordinates stay verbatim. A stored literal round-trips byte-identically through project import (REQ-3.6).
- **Full-text search.** `valueHasString` is whitespace-tokenised, so `412.50` is its own token. A search term with a leading `-` is Lucene's NOT operator; searching for a negative elevation needs it quoted. Existing search syntax, not changed here.
- **First failure only.** `checkBounds` reports the first out-of-range ordinate; a value with x and z out of range names only x. Unchanged behaviour.
- **Float columns.** A pandas column with missing heights is `float64`, so `412` arrives as `412.0` and is written as `412.0` (`ordinate_to_str`). NaN is empty and writes no attribute. The xmllib docstring says to pass strings, as it does for the coordinates.
- **dsp-tools e2e and the pinned dsp-api.** dsp-tools' testcontainers start `daschswiss/knora-api:${API}` from `src/dsp_tools/resources/start-stack/versions.env` (`API=v41.1.0` today), bumped by the dispatched "Bump start-stack versions" workflow. Until a dsp-api release with `POINT Z` is pinned, every e2e upload of an elevation fails with dsp-api's "Unsupported geometry 'POINT Z'" 400. The dsp-tools PR merges only after that bump (H2, H3), as the PRD's rollout order requires anyway.
- **Comments cite no spec.** New code comments state the rule, not a PRD or REQ id (dsp-api `CONVENTIONS.md` § Comments; `eng:review:reference-reviewer` runs on every dsp-api file).
- **Design context.** The existing geolocation editor is the design context: the elevation field reuses its `mat-form-field` + `matInput type="text"` pattern. No Claude Design handoff.

### Accessibility

| Control or view | Design-system component | Keyboard path | Name / role / state | State choice | Announcements |
| --- | --- | --- | --- | --- | --- |
| Elevation input (`z-input`) | `mat-form-field` + `matInput type="text"`, as the x and y inputs | Tab order CRS select → x → y → elevation; no focus move on CRS change | Name from `mat-label` "Elevation (m a.s.l.)"; native textbox; `aria-invalid` from the form control | Always enabled, optional | `mat-error` (`z-error`) is linked by `aria-describedby` and shown while typing (`ShowErrorWhileTypingMatcher`) |
| Viewer elevation (`geolocation-elevation`) | Text span in the existing coordinates line | Not focusable | Plain text, unit in the text | n/a | None |

Contrast: the error text and the viewer text use the existing tokens (`--mat-sys-error`, body text); measure the `z-error` text on the editor background. Reflow: the field is full width in the existing flex column; at 320px width and at 400% zoom the elevation field adds no horizontal scroll that the x and y fields do not already have (below 768px the app's support is best effort).

## Implementation Phases

#### Phase 1: dsp-api accepts an elevation on write

### dsp-api

- [x] `Geolocation.scala`: add `z: Option[String]` to `Geolocation`, with no default, so that the compiler flags every construction site (production: the `yield` in `parse`; tests pass `None`); constants for the elevation range built from strings, `BigDecimal("-12000")` and `BigDecimal("9000")`, inclusive
- [x] `Geolocation.scala` `parsePoint`/`ordinatesOf`: the keyword decides the count, checked keyword first, then the existing comma check, then the count. A second word is accepted only when the keyword is exactly two words and the second is `Z` case-insensitively (`POINT Z Z` is rejected). `POINT` + 3 ordinates is rejected naming `POINT Z (x y z)` as the accepted spelling; `POINT Z` with other than 3 ordinates, `POINT Z ()` and `POINT Z EMPTY` are rejected with a message about the three ordinates, not "no coordinate pair"; `POINT M`, `POINT ZM`, any other second word, and a single-word keyword other than `POINT` (`POINTZ(…)`, `LINESTRING`) are rejected naming `POINT` and `POINT Z` as the accepted geometries
- [x] `Geolocation.scala`: z checked by `asNumber` (as "third" ordinate), then by its own range check after x and y in `checkBounds`, so the first failure is still x before z. `inRange` names the CRS, so the elevation needs a CRS-independent message naming the elevation, the value as submitted and its range in metres
- [x] `Geolocation.scala`: `toStoredLiteral` writes `<iri> POINT Z (x y z)` when z is present, as a `z.fold(…)(…)` (`CONVENTIONS.md`); `coordinates` writes `x y z`; 2D output unchanged
- [x] Remove the wording that an elevation is not accepted from `Geolocation.scala`: the `GeolocationParts` doc comment, the `parse` doc comment ("Only a 2D `POINT`"), the multi-word message in `parsePoint` and the ordinate-count message in `ordinatesOf`; and from the `GeolocationValueContentV2` doc comment in `ValueMessagesV2.scala` (search `elevation`)
- [x] `GeolocationSpec`: replace the `POINT Z` rejection test ("a third ordinate, whether tagged POINT Z or merely present": its tagged assertion becomes an acceptance, its untagged assertion stays a rejection whose message now names `POINT Z`); accept `POINT Z` with each CRS, `point z`, `POINT  Z` (two spaces), and `POINT Z(…)` stored as `POINT Z (…)`; z kept as written (`412.50`, `0`, `-0`); z bounds -12000, 9000 and `9000.000` accepted, -12000.01 and 9000.01 rejected with a message naming the elevation and its range; non-number z rejected; `POINT Z` with 2 and with 4 ordinates, `POINT Z ()`, `POINT Z EMPTY`, `POINT Z Z (…)`, `POINTZ(…)`, `POINT M` and `POINT ZM` rejected; `decompose(accepted(lit).toStoredLiteral).coordinates` is `x y z` (that, not `Geolocation.coordinates`, is what `valueHasString` comes from); a stored `POINT Z` literal parses and re-serialises byte-identically. Add to the existing `accepts`/`rejects`/`decompose` suites with the `accepted`/`rejection` helpers
- [x] `GeolocationValueE2ESpec`: flip the `POINT Z` rejection into a create-and-read test (crs, `PointZ`, `x y z`, the stored literal); full-text search finds a resource by a unique elevation token, with a negative control, next to the existing coordinate search test; untagged `POINT(x y z)` and an out-of-range z each return 400
- [x] `ValuesResponderV2Spec`: drop the `POINT Z` literal and its comment from "store and read back geometries the write path rejects, unchanged", which it no longer is
- [x] `docs/02-dsp-ontologies/knora-base.md` `GeolocationValue`: state the elevation convention (metres above mean sea level, vertical datum not recorded, range, `POINT Z` only), replace "Only a two-dimensional `POINT` is accepted on write" and add `PointZ` and `x y z` to the derived fields
- [x] Run `just test-unit`; it passes
- [x] Run `bazel test //modules/test-e2e:test --test_filter='.*GeolocationValueE2ESpec.*'`; it passes
- [x] Run `bazel test //modules/test-it:test --test_filter='.*ValuesResponderV2Spec.*'`; it passes
- [x] Run `just check`; it passes

- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 2: DSP-APP edits and shows the elevation

### dsp-api

All paths under `frontend/libs/vre/resource-editor/resource-editor/src/lib/properties/properties-display/`.

- [x] `template-switcher/value-components/geolocation-crs.ts`: `GeolocationFormValue.z: string`; `LITERAL` accepts the two-word keyword `POINT Z`; `parseGeolocation` decides by the shape, not by the ordinate count: 2 ordinates for `Point`, 3 for `PointZ` (z `''` for 2), the keyword read from the literal when `shape` is missing, `null` for anything else (so a stored `POINT M` is never re-saved as `POINT Z`); `composeGeolocation` writes `<crs> POINT Z (x y z)` for a non-blank z and the unchanged `<crs> POINT(x y)` otherwise; elevation bounds (not exported: `just knip` fails on an unused export) and an `elevationOutOfRange(raw)` that returns null for blank and `{min, max}` for a non-number or out-of-range value. Blank tests use `trim() === ''`, never truthiness, so `0` is an elevation. Rewrite the `parseGeolocation` doc comment, which lists an elevation among what the editor cannot represent
- [x] New `geolocation-crs.spec.ts`: parse of a 3-ordinate `PointZ` value (z as written, including `0`); parse falls back to the literal for `POINT Z` when `crs`/`shape`/`coordinates` are missing; a `PointM` value parses to `null`; compose with z, with blank z (byte-equal to today's 2D literal), with z `0`; `elevationOutOfRange` at -12000, 9000, -12000.01, 9000.01, `abc`, blank
- [x] `geolocation-value.component.ts`, copying the x/y control pattern: `zControl` (`FormControl<string>('', { nonNullable: true })`), an "Elevation (m a.s.l.)" input (`data-cy="z-input"`) after the y input, `mat-error` (`data-cy="z-error"`) with the elevation range message; the parent control's non-null branch sets `zControl` from `change.z` (without it the next edit of x writes `z: ''` and drops the stored elevation) and its null branch resets z; `push()` includes z, and the new `zControl` subscription ends with `takeUntilDestroyed(this._destroyRef)`; `_applyRangeErrors` includes z so an invalid z blocks submission; the reinterpretation warning still compares x and y only. Keep Default change detection: the component relies on getters and `setErrors(…, { emitEvent: false })`, so no OnPush or signal migration in this change
- [x] `geolocation-value.component.spec.ts`: existing fixtures gain `z: ''`; z syncs from and to the parent control; a value with z, then an edit of x, keeps z; a CRS change keeps z; a change of z alone neither triggers nor suppresses the reinterpretation warning; an out-of-range or non-number z makes the parent control invalid; clearing z yields `z: ''`
- [x] `template-switcher/viewer-components/geolocation-viewer.component.ts`: when z is present, show it inside `geolocation-coordinates`, after the coordinates, preceded by a comma as the two coordinates are, and outside the `.crs` span (which is dimmed), as written with its unit (`data-cy="geolocation-elevation"`); rewrite the fallback comment that lists an elevation as unrepresentable
- [x] Stories: update the existing editor story whose `play()` expects `{ crs, x, y }` and the argTypes summary for `z`; an elevation story for the editor and the viewer, each with a `play()` assertion (input filled; text "Elevation 412.50 m"); the editor story also enters an out-of-range elevation and asserts that `z-input` has `aria-invalid="true"` and an `aria-describedby` containing the `z-error` id
- [x] i18n `frontend/apps/dsp-app/src/assets/i18n/{en,de,fr,it}.json`, under `resourceEditor.templateSwitcher.geolocationValue`: `elevation` ("Elevation (m a.s.l.)", "Höhe (m ü. M.)", "Altitude (m s. m.)", "Altitudine (m s.l.m.)"), `elevationOutOfRange` ("Elevation must be a number between {{min}} and {{max}} metres." and translations), and `elevationDisplay` ("Elevation {{elevation}} m" and translations); the key-parity check in `frontend/apps/dsp-app/src/assets/i18n/CLAUDE.md` passes
- [x] Run `nix develop .#frontend --command just -f frontend/justfile test`; it passes
- [x] Run `nix develop .#frontend --command just -f frontend/justfile lint`; it passes
- [x] Run `nix develop .#frontend --command just -f frontend/justfile ci`; it passes
- [x] Run `nix develop .#frontend --command just -f frontend/justfile storybook-test`; it passes (the `play()` tests run only here, not in `ci`)
- [x] Run `eng:test-browser` on the geolocation editor and viewer: create a resource with an elevation, add an elevation to a 2D value, edit it, clear it, change the CRS with an elevation set, enter an out-of-range elevation; no defect reported

- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 3: dsp-tools imports the elevation from the data XML

### dsp-tools

All paths under `packages/dsp-tools/`.

- [x] `src/dsp_tools/utils/geolocation_constants.py`: `ELEVATION_NAME = "elevation"`, `ELEVATION_MIN`, `ELEVATION_MAX` (`Decimal`); `ORDINATE_NAMES` stays horizontal
- [x] `src/dsp_tools/utils/data_formats/geolocation_util.py`: `get_geolocation_problem(crs_code, ordinates, elevation=None)` checks the elevation after the pair and x/y, by `DECIMAL_ORDINATE_PATTERN` and range, with messages naming the attribute `elevation` and the range in metres; `compose_geolocation_literal(crs_code, ordinates, elevation=None)` writes `<iri> POINT Z (x y z)`, unchanged without elevation
- [x] `src/dsp_tools/utils/CLAUDE.md`: the two entries mention the elevation
- [x] `test/unittests/utils/data_formats/test_geolocation_util.py`: elevation accepted with each CRS; bounds inclusive, just outside rejected naming `elevation` and the range; non-decimal rejected; literal is `POINT Z` with z as written; no elevation gives the literal unchanged; an elevation with an empty pair reports the pair problem only; `TestXsdMatchesCrsTable.test_ordinate_attributes` expects `set(ORDINATE_NAMES) | {ELEVATION_NAME}`
- [x] `src/dsp_tools/resources/schema/data.xsd` `geolocation_type`: optional `elevation` attribute of type `decimal_ordinate`; run `just sync-schema-copy`. `test/integration/utils/xml_parsing/test_parse_clean_validate_xml.py` `TestGeolocationSchema`: `elevation` `-412.5` and `0` accepted, `1e5`, `8,5` and `""` rejected (in the XML an absent elevation is an omitted attribute, never an empty one)
- [x] `src/dsp_tools/utils/xml_parsing/models/parsed_resource.py` `ParsedGeolocation`: `elevation: str | None = None`
- [x] `src/dsp_tools/utils/xml_parsing/get_parsed_resources.py` `_parse_geolocation_value`: read the `elevation` attribute into it; unit test in `test/unittests/utils/xml_parsing/test_get_parsed_resources.py`
- [x] validate-data, following `.claude/skills/add-shacl-shape/SKILL.md` (severity: Violation): test data first (a correct resource with an elevation per CRS, including both bounds, in `testdata/validate-data/core_validation/content_correct.xml`; one resource `geolocation_elevation_out_of_range` in `content_violation.xml` with its tuple in `test/e2e/commands/validate_data/test_core_violations.py`)
- [x] validate-data: `TriplePropertyType.GEOLOCATION_ELEVATION`, its mapping to `api-shapes:geolocationHasElevation` in `mappers.py`, and an elevation `PropertyObject` (decimal) in `get_rdf_like_data.py`; `_format_geolocation` appends `elevation="…"`; unit test in `test_get_rdf_like_data.py`
- [x] `src/dsp_tools/resources/validate_data/api-shapes.ttl`: an inline property shape added to `GeolocationValue_ClassShape`'s `sh:property` list, beside its `valueAsString` shape: path `geolocationHasElevation`, `xsd:decimal`, `maxCount 1`, -12000.0 to 9000.0, with `sh:severity sh:Violation` and a `sh:message` naming `elevation` and the range in metres on the property shape itself. It fires `sh:MinInclusive`/`sh:MaxInclusive`, which the generic result path already handles: confirm the component with `--save-graphs` (skill steps 3 and 4); no change to result querying, reformatting or the user-message mapper
- [x] `test/unittests/commands/validate_data/test_api_shapes_geolocation.py`: the elevation shape's bounds equal `ELEVATION_MIN`/`ELEVATION_MAX` (`_get_bounds(g, GeolocationValue_ClassShape, "elevation")`, which searches the nodes reachable from the shape it is given)
- [x] `src/dsp_tools/commands/xmlupload/prepare_xml_input/transform_input_values.py` `transform_geolocation`: pass the elevation to the check and the literal; unit tests in `test/unittests/commands/xmlupload/get_processed_resources/test_get_processed_resources.py`: `POINT Z` literal with z as written; out-of-range elevation raises `XmlInputConversionError` naming `elevation` and the range. `make_rdf_graph/make_values.py` needs no change: it writes the composed literal as it is
- [x] `testdata/xml-data/test-data-systematic-4123.xml`: an `elevation` on the CRS84 and the LV95 example
- [x] `testdata/validate-data/core_validation/minimal_correct.xml`: one geolocation with an elevation on its own `:ClassWithEverything` resource; `test/e2e/commands/xmlupload/test_resources.py` `expected_number_of_resources` goes from 19 to 20 (until H2 it fails because that resource is rejected, which Phase 3's e2e step expects); `test/e2e/commands/xmlupload/test_values.py`: assert its literal, `PointZ` and `x y z`
- [x] `docs/data-file/xml-data-file.md` `<geolocation>`: the `elevation` attribute, the convention (metres above mean sea level, datum not recorded, -12000 to 9000, kept as written, omit the attribute for no elevation), an example; the closing sentence becomes "Lines and areas are not yet accepted." `docs/data-model/json-project/ontologies.md` `Geolocation` GUI element: the fields are the two coordinates and an optional elevation
- [x] Run `just unittests`; it passes
- [x] Run `just integration-tests`; it passes
- [x] Run `just e2e-test-validate-data`; it passes
- [x] Run `just e2e-test-xmlupload`, `just e2e-test-ingest-xmlupload` and `just e2e-tests`; every failure is an elevation upload rejected by the pinned dsp-api with "Unsupported geometry 'POINT Z'", and nothing else fails
- [x] Run `just lint`; it passes
- [x] Run the `change-blast-radius` skill against the diff, following `.claude/skills/change-blast-radius/SKILL.md` when the session runs from the workspace root, where dsp-tools' project skills do not load; no missed subsystem
- [x] Run the `update-docs` skill against the diff, following `.claude/skills/update-docs/SKILL.md` likewise; no missing documentation

- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 4: xmllib writes the elevation

### dsp-tools

All paths under `packages/dsp-tools/src/dsp_tools/xmllib/` unless stated.

- [x] `models/geolocation.py`: declare `elevation: Any` as an annotation on the abstract `GeolocationCoordinates` (callers typed against it read `value.elevation`, and mypy runs strict); optional `elevation: Any = None` on `GeographicCRS84`, `ProjectedLV95` and `ProjectedLV03`, and in their `create_new`; the class `Attributes:` sections and the `create_new` Args (both rendered on the generated `docs/xmllib-docs/geolocation.md`) state the convention, the range, "pass strings", that an empty value means no elevation, with an example; `to_tuple` unchanged
- [x] One elevation normaliser in `internal/` (`None` when not `is_nonempty_value_internal`, else `ordinate_to_str`), used by every call site below except `internal/checkers.py`, which applies the same emptiness test `is_nonempty_value_internal` directly because `input_converters.py` imports it, so a NaN or `pd.NA` elevation never reaches the check as `"nan"`
- [x] `models/internal/values.py` `GeolocationValue`: `elevation: str | None`; `new()` normalises it, passes it to `get_geolocation_problem` (an out-of-range elevation warns, as an out-of-range coordinate does) and adds it to the sort key
- [x] `internal/serialise_values.py`: write the `elevation` attribute when set
- [x] `value_checkers.py` `is_geolocation`: normalise the elevation and pass it to the check
- [x] `internal/checkers.py` `check_and_get_if_coordinates_are_nonempty`: when both coordinates are empty and the normalised elevation is not, raise the input error naming the elevation (it unpacks exactly the two items of `to_tuple()`, so it reads `value.elevation` itself); `models/res.py` `add_geolocation_optional` docstring says so. `models/internal/geolocation.py` (the `CoordinateSystem` enum) needs no change
- [x] `value_converters.py` `crs84_to_lv95`, `lv95_to_crs84`: carry the elevation through unchanged and unchecked; docstrings say so
- [x] `models/res.py` `add_geolocation` docstring: an example with an elevation
- [x] Tests under `packages/dsp-tools/test/unittests/xmllib/`: `add_geolocation` with an elevation writes the attribute for each CRS; elevation `None`, `""`, `pd.NA` and `float("nan")` write none and warn nothing; `0` writes `elevation="0"`; an out-of-range elevation warns; `is_geolocation` is `True` for each of those empty elevations and `False` for an out-of-range one; `add_geolocation_optional` with only an elevation raises; both converters keep the elevation
- [x] Run `just unittests`; it passes
- [x] Run `just lint`; it passes
- [x] Run the `update-docs` skill against the diff, following `.claude/skills/update-docs/SKILL.md` when the session runs from the workspace root; no missing documentation

- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

## Human Actions

| Id | Action | Who | When | Why not the agent |
| --- | --- | --- | --- | --- |
| H1 | Merge the dsp-api PR; it ships in the next dsp-api release with DSP-APP | Owner | after ship | Merging and releasing are the owner's decision |
| H2 | Once that release is out, dispatch dsp-tools' "Bump start-stack versions" workflow with it and merge the bump PR | Release owner | after ship | Needs the release, which follows H1 |
| H3 | Rebase the dsp-tools PR on main after H2, confirm its e2e jobs are green, merge it | Owner | after ship | Merge order: dsp-tools only after the dsp-api release (PRD §4) |

## Acceptance Criteria

- [ ] dsp-api stores `<crs> POINT Z (x y z)` for every allowed CRS with z verbatim, and rejects an out-of-range or non-number z, an untagged `POINT(x y z)` (naming `POINT Z`), a wrong ordinate count and `POINT M`/`POINT ZM`, each with 400 (REQ-4.1 to 4.8)
- [ ] A value with elevation reads back with `PointZ`, `x y z` as coordinates and `valueHasString`, is found by full-text search on its elevation, and is exported to CSV as the stored literal (REQ-3.1 to 3.6)
- [ ] `knora-base.md`, `xml-data-file.md` and the xmllib docstrings state the convention (REQ-3.7, 3.8)
- [ ] DSP-APP shows, fills, saves, clears and keeps the elevation across a CRS change, and blocks an invalid one inline, in all four UI languages (REQ-2.1 to 2.9)
- [ ] dsp-tools writes, validates and uploads the `elevation` attribute for every CRS, through the data XML and xmllib, with empty meaning none and `0` an elevation (REQ-1.1 to 1.7)
- [ ] Values and files without elevation behave as before: existing tests pass unchanged (REQ-5.1 to 5.3)
- [ ] Keyboard only: Tab reaches the elevation input right after the y input; an out-of-range elevation sets `aria-invalid` and its error is referenced by `aria-describedby`
- [ ] Every new test named in the phases passes

## Dependencies & Risks

- **dsp-tools CI is red on elevation uploads until H2.** Expected and confined to the e2e jobs that upload an elevation; Phase 3's verification states it. If the release slips, the dsp-tools PR waits; nothing else blocks.
- **Ticket ids.** One Linear issue per repository: DEV-8499 for the dsp-api PR (Phases 1 and 2), DEV-8500 for the dsp-tools PR (Phases 3 and 4). dsp-api commit subjects carry `(P-DEV-401)`, as the PRD commit does. The dsp-tools PR is titled and linked with `(DEV-8500)`, not the frontmatter's `linear:` id: its "Check PR Title" accepts a `feat` title only with `(DEV-nnnn)` or `(RDU-nnnn)`.
- **Translations.** de, fr and it strings are proposed above, not PM-provided; the PR reviewer confirms them.
- **External importer.** `0854-daschland-scripts` uses xmllib; the new parameter is optional, so it needs no companion PR.

## Success Metrics

Desert Networks is uploaded with its elevations through xmllib and `xmlupload` by 2027-04-30 (PRD §7).

## References

- dsp-api: `modules/webapi/src/main/scala/org/knora/webapi/messages/Geolocation.scala` (`parsePoint`, `ordinatesOf`, `checkBounds`, `decompose`); `ValueMessagesV2.scala` (`GeolocationValueContentV2`); `OntologyTransformer.scala` (`convertGeolocationValues`); `slice/export/api/service/ExportService.scala` (geolocation cell)
- DSP-APP: `template-switcher/value-components/geolocation-crs.ts`, `geolocation-value.component.ts`, `viewer-components/geolocation-viewer.component.ts`, `property-value/resource-payloads-mapping.ts`
- dsp-tools: `utils/geolocation_constants.py`, `utils/data_formats/geolocation_util.py`, `commands/xmlupload/prepare_xml_input/transform_input_values.py`, `resources/validate_data/api-shapes.ttl`, `test/e2e/setup_testcontainers/setup.py` (`_get_image_versions`), `.claude/skills/add-shacl-shape/SKILL.md`
- Learnings: `dasch-specs/learnings/logic-errors/boolean-false-fails-truthiness-validation.md` (`0` is a value), `dasch-specs/learnings/best-practices/test-fixture-isolation-shared-data-scope.md` (spec-local fixtures)
