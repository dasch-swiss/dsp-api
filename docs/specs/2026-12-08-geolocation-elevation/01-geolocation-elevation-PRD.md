---
title: "Researchers can record the elevation of a geographic location"
date: 2026-12-08
author: "Marcin Procyk"
status: reviewed
repositories:
  - dsp-tools
linear_project: P-DEV-401
---

# Researchers can record the elevation of a geographic location

## 1. Context

`GeolocationValue` stores a point as a CRS-tagged GeoSPARQL `wktLiteral` in one of three coordinate reference systems
(CRS84, LV95, LV03). The normative description of the type is the `GeolocationValue` section of
[`knora-base.md`](../../02-dsp-ontologies/knora-base.md); this PRD changes only what it says about elevation. The type
was designed so that an elevation can be added later as `POINT Z (x y z)` in the same literal, with no ontology change
and no data migration. Today dsp-api rejects `POINT Z`, DSP-APP leaves such a value untouched and shows it raw, and
dsp-tools documents elevation as "not yet accepted".

**Desert Networks (0872)** needs elevation. It records places in desert mountains: longitude and latitude in WGS84
decimal degrees and a height in whole metres above sea level from the same source, all as separate fields in a
FileMaker export. Each subsite has one point; some places have no height. RDU wants the project online in spring
2027, to finish it and to promote DSP abroad with it.

Other projects carry heights as loose numbers beside their location (RDU's list in Linear project P-DEV-401):

- **btt (083A):** longitude, latitude and altitude, all decimals.
- **geoarch (0838):** coordinates already a `GeolocationValue`, altitude in a separate integer property; also an
  elevation-only decimal on samples without coordinates.
- **LHTT (0820):** a local excavation grid measured by total station against a reference point that was never tied
  to Earth coordinates.

## 2. Goals

1. **Elevation is part of the location.** A point's height is stored inside its geolocation value, not as a separate
   number on the resource.
2. **One meaning everywhere.** Elevation is metres above mean sea level for every value and every coordinate system,
   documented once as a platform convention.
3. **Usable end to end once dsp-tools ships:** imported with dsp-tools, entered and edited in DSP-APP, read from the
   API, found by full-text search, kept in CSV export.
4. **Desert Networks goes online in spring 2027 with its elevations in place.**
5. **Nothing existing changes.** 2D values, existing data XML files and current clients keep working as they are.

## 3. Core Features

Each decision carries its reason; the cheapest shape that meets the need is the default.

### 3.1 The value

A geolocation may carry an optional elevation as the third ordinate of its literal, in the tagged form
`<crs> POINT Z (x y z)`, with all three coordinate systems.

- **Meaning: metres above mean sea level, vertical CRS EPSG:5714 ("MSL height", datum unknown).** A platform
  convention, not a per-value choice, stated in the API ontology comments and in `knora-base.md`. *Why:* the data at
  hand (Desert Networks, Swiss official heights) is above sea level, and so is what researchers bring from Wikidata
  (P2044), OSM (`ele`), Getty TGN, GeoNames, KML and swisstopo, mostly without naming a datum; none of them uses
  ellipsoidal heights. Two standards-strict alternatives, which put the height system into the CRS IRI, were
  rejected:
    - a 3D CRS IRI: OGC's `CRS84h` means height above the ellipsoid, which would mislabel sea-level data by tens of
      metres;
    - a compound CRS IRI, CRS84 + EPSG:5714 (`http://www.opengis.net/def/crs-compound?1=…/OGC/1.3/CRS84&2=…/EPSG/0/5714`),
      states the convention exactly, but in Jena GeoSPARQL 6.2.0 spatial functions with such a literal as first
      argument silently return no result, and percent-encoded variants silently fall back to CRS84. The registered
      `OGC/0/LonLat84_5773` fixes the height system to EGM96. The simple schema carries a single literal either way, so
      the convention has to be stated on its `knora-api:Geolocation` datatype regardless. The chosen
      `<crs> POINT Z (x y z)` behaves exactly like a 2D point: spatial functions carry z along unchanged and ignore it.
- **The CRS allowlist is unchanged.** *Why:* the three IRIs describe the horizontal position, and the convention
  covers the height for all of them. Desert Networks is WGS84, so no new system is needed.
- **The elevation range is −12 000 to +9 000 m inclusive, and the written form is kept** (`412.50` stays `412.50`).
  dsp-tools, DSP-APP and dsp-api all check the same range. *Why:* one more bound in the per-axis range check that
  already exists in all three repositories; it catches a shifted spreadsheet column that puts an easting (`2600000`)
  into the elevation. Negative values are allowed for sites below sea level.
- **Only the tagged `POINT Z` spelling.** The untagged `POINT(x y z)` stays rejected, with an error naming `POINT Z`.
  *Why:* one spelling in storage, so no reader has to handle two.

### 3.2 Reading and search

- `geolocationValueHasCoordinates` and `valueHasString` carry `"x y z"` when an elevation is present, `"x y"` otherwise.
  *Why:* no client model change; a coordinate tuple with a height is how WKT and GeoJSON treat it; full-text search finds the height as its own token. The only known client, DSP-APP, treats
  three ordinates as "cannot represent" today and leaves the value untouched, so an older app degrades safely.
- `geolocationValueHasShape` is `PointZ` for a value with elevation. *Why:* dsp-api's read side already derives it,
  together with `"x y z"` as the coordinates, from any stored literal, so reading needs no change; a client that knows
  only `Point` falls back as for any unknown shape. CSV export keeps writing the stored literal, so `POINT Z` comes out
  as is.
- `geolocationValueHasVerticalCrs`, a read-only derived property of the complex schema next to
  `geolocationValueHasCrs`, is `http://www.opengis.net/def/crs/EPSG/0/5714` for a value with elevation and absent
  otherwise. *Why:* it makes the convention machine-readable without changing storage; if specific height systems
  are ever supported, this is where they appear. It is the one API ontology change, and no client has to read it.
- No elevation filter or sort in Gravsearch. *Why:* "sites above 1000 m" needs the spatial layer that is deferred.

### 3.3 DSP-APP

An optional "Elevation (m a.s.l.)" field next to the two coordinate fields, for every coordinate system. A 2D value
can gain an elevation; clearing the field saves a 2D point. Changing the coordinate system keeps the elevation with no
extra warning. *Why:* the height means the same under every system, and the existing "reinterpreted, not converted"
warning already covers the horizontal part. The viewer shows the elevation with its unit only when present.

### 3.4 dsp-tools

An optional `elevation` attribute on `<geolocation>` for every coordinate system, and an optional `elevation`
parameter on the xmllib geolocation method; an empty spreadsheet cell means no elevation. No unit attribute: always
metres. `validate-data` and `xmlupload` check the range locally, before upload. *Why:* Desert Networks is prepared from
a spreadsheet through xmllib, and some of its places have no height.

## 4. Repository Impact

Rollout: **dsp-api (with DSP-APP) first, then dsp-tools**, in normal release trains. *Why:* new dsp-tools against an
older server would get a 400 per elevated value; the reverse order is harmless, because older dsp-tools cannot write
an elevation and the app already reads one without breaking.

- **dsp-api:** accepts `POINT Z` on write and derives `geolocationValueHasVerticalCrs` on read; full-text search and
  CSV export need no change.
- **DSP-APP:** the elevation field in the editor and the elevation in the viewer, in every UI language.
- **dsp-tools:** the `elevation` attribute in the data XML and the xmllib parameter, the range check in
  `validate-data`, the documentation and the systematic test data.
- **Documentation:** the elevation convention in the `GeolocationValue` section of `knora-base.md`, in the
  knora-api ontology comments and in the comment of `knora-base:valueHasGeolocation`.

No change to `create`, `excel2json` or the project JSON schema: the property type is still `GeolocationValue`.

## 5. User Stories with EARS Acceptance Criteria

### US-1: Import elevation

> As an **RDU data engineer**, I want to import points with their elevation from a spreadsheet export, so that
> Desert Networks goes online with its heights in place.

- **REQ-1.1 (Event-driven):** When a `<geolocation>` element carries an `elevation` attribute, dsp-tools `xmlupload`
  shall create a geolocation value whose literal is `<crs> POINT Z (x y z)`, with the elevation as z.
- **REQ-1.2 (Ubiquitous):** dsp-tools shall accept the `elevation` attribute with every allowed `crs` value.
- **REQ-1.3 (Event-driven):** When a caller passes an elevation to the xmllib geolocation method, xmllib shall write
  it as the `elevation` attribute.
- **REQ-1.4 (Event-driven):** When a caller passes an absent elevation, or one that is empty by xmllib's usual rule
  for empty values, to the xmllib geolocation method, xmllib shall write the geolocation without an `elevation`
  attribute and without a warning. `0` is an elevation, not an empty value.
- **REQ-1.5 (Unwanted-behaviour):** If an `elevation` falls outside the elevation range, then `validate-data`, and
  `xmlupload` before it sends any resource to dsp-api, shall report the value as invalid, naming the attribute and the
  permitted range.
- **REQ-1.6 (Ubiquitous):** dsp-tools shall carry the elevation's written form into the literal unchanged.
- **REQ-1.7 (Event-driven):** When a `<geolocation>` element has no `elevation` attribute, dsp-tools shall compose the
  same literal as before this change.

A non-numeric elevation needs no requirement of its own: the existing `decimal_ordinate` pattern rejects it during
schema validation.

### US-2: Enter and edit elevation in DSP-APP

> As a **researcher**, I want to add, correct or remove a location's elevation in DSP-APP, so that I can maintain
> heights RDU loaded or record new ones.

- **REQ-2.1 (Event-driven):** When a researcher edits a geolocation value, DSP-APP shall show an optional
  "Elevation (m a.s.l.)" field next to the two coordinate fields, for every coordinate system.
- **REQ-2.2 (Event-driven):** When a researcher opens an existing value that has an elevation, DSP-APP shall fill the
  elevation field with the stored elevation as written.
- **REQ-2.3 (Event-driven):** When a researcher saves a value with the elevation field filled, DSP-APP shall submit
  `<crs> POINT Z (x y z)`, with z as entered.
- **REQ-2.4 (Event-driven):** When a researcher saves a value with the elevation field empty, DSP-APP shall submit a
  two-dimensional `<crs> POINT(x y)`.
- **REQ-2.5 (Unwanted-behaviour):** If the entered elevation is not a number or falls outside the elevation range,
  then DSP-APP shall report it inline, naming the permitted range.
- **REQ-2.6 (Unwanted-behaviour):** If the entered elevation is not a number or falls outside the elevation range,
  then DSP-APP shall not submit the value.
- **REQ-2.7 (Event-driven):** When a researcher changes the coordinate system, DSP-APP shall keep the entered
  elevation unchanged.
- **REQ-2.8 (Event-driven):** When a displayed geolocation value has an elevation, DSP-APP's viewer shall show it with
  its unit after the coordinates, as written (e.g. "Elevation 412.50 m").
- **REQ-2.9 (Ubiquitous):** DSP-APP shall present the elevation label in all supported UI languages.

### US-3: Read, search and export elevation

> As a **consumer of DSP data** (researcher, harvester, downstream tool), I want the elevation returned with the
> location and its meaning stated, so that I can use the height without guessing.

- **REQ-3.1 (Event-driven):** When a geolocation value has an elevation, dsp-api shall return it as the third
  space-separated number of `geolocationValueHasCoordinates`.
- **REQ-3.2 (Ubiquitous):** dsp-api shall return `geolocationValueHasShape` as `PointZ` for a value with elevation.
- **REQ-3.3 (Ubiquitous):** dsp-api shall set `valueHasString` of a value with elevation to its three coordinates,
  space-separated and as written.
- **REQ-3.4 (Event-driven):** When a full-text search term exactly matches a stored elevation, dsp-api shall return
  the resource carrying that value.
- **REQ-3.5 (Event-driven):** When a project is exported to CSV, dsp-api shall emit the stored `POINT Z` literal in
  the geolocation cell.
- **REQ-3.6 (Event-driven):** When a project is exported and re-imported, dsp-api shall preserve values with elevation
  byte-identically.
- **REQ-3.7 (Ubiquitous):** The dsp-api documentation of `GeolocationValue` and the comments of the simple schema's
  `knora-api:Geolocation` datatype and of the complex schema's `geolocationValueAsGeolocation` shall state that
  elevation is metres above mean sea level in the vertical CRS EPSG:5714, whatever the horizontal CRS.
- **REQ-3.8 (Ubiquitous):** The dsp-tools data-file and xmllib documentation shall state that elevation is metres
  above mean sea level.
- **REQ-3.9 (Event-driven):** When a geolocation value has an elevation, dsp-api shall return
  `geolocationValueHasVerticalCrs` as `http://www.opengis.net/def/crs/EPSG/0/5714`; for a value without one it shall
  omit the property.

### US-4: Validate elevation on write

> As a **DaSCH data steward**, I want malformed elevations rejected on write, so that every stored height is a number
> in metres that can mean what it claims.

- **REQ-4.1 (Event-driven):** When a submitted literal is `<crs> POINT Z (x y z)` with an allowed CRS, in-range x and
  y, and an in-range z, dsp-api shall store it as `<crs IRI> POINT Z (x y z)`.
- **REQ-4.2 (Unwanted-behaviour):** If z falls outside the elevation range, then dsp-api shall reject the request with
  400, naming the elevation and its permitted range.
- **REQ-4.3 (Unwanted-behaviour):** If z is not a number, by the rule that applies to x and y, then dsp-api shall
  reject the request with 400.
- **REQ-4.4 (Unwanted-behaviour):** If a geometry is the untagged `POINT(x y z)`, then dsp-api shall reject the
  request with 400 and name `POINT Z` as the accepted spelling.
- **REQ-4.5 (Unwanted-behaviour):** If a `POINT Z` geometry does not carry exactly three ordinates, then dsp-api shall
  reject the request with 400.
- **REQ-4.6 (Unwanted-behaviour):** If a geometry is anything other than `POINT` or `POINT Z` (including `POINT M` and
  `POINT ZM`), then dsp-api shall reject the request with 400.
- **REQ-4.7 (Ubiquitous):** dsp-api shall store z exactly as written, without rounding or re-serialising.
- **REQ-4.8 (Ubiquitous):** dsp-api's parser shall accept the `Z` keyword case-insensitively, as it does `POINT`.

### US-5: Nothing existing changes

> As a **DSP operator**, I want elevation added without touching existing data or clients, so that the release
> carries no migration and no breakage.

- **REQ-5.1 (Ubiquitous):** dsp-api shall store, return and index a value without elevation exactly as before this
  change.
- **REQ-5.2 (Event-driven):** When DSP-APP saves a 2D value whose elevation field was left empty, DSP-APP shall submit
  the same literal as before this change.
- **REQ-5.3 (Event-driven):** When dsp-api starts after this change, it shall require no repository update and no
  change to any stored value.

## 6. Constraints

- No structural `knora-base` change, no version bump, no repository update plugin. *Why:* the elevation lives in the
  existing literal. The one `knora-base` edit is the comment of `knora-base:valueHasGeolocation`, which states the
  convention for readers of the internal ontology. No code reads it, so it rides along with the next version's
  built-in-graph reload, as `updating-repositories.md` allows for such changes.
- The dsp-tools release that supports elevation must be out before Desert Networks is uploaded in spring 2027; the
  Linear project's target date is 2027-04-30.

## 7. Success Criteria

1. Desert Networks is uploaded with its elevations through xmllib and `xmlupload` by 2027-04-30, the Linear
   project's target date.

## 8. Out of Scope

- **Converting existing altitude data** (btt `hasAltitude`, geoarch `hasAltidute`). *Why:* btt's longitude and
  latitude are not on `GeolocationValue` yet, so its altitude goes with that deferred migration; geoarch is one
  project and a small merge into existing values, tracked as a follow-up issue for RDU after release.
- **Elevation without coordinates** (geoarch `hasElevation`). *Why:* a bare height is a number, and a decimal property
  already holds it; `POINT Z` needs x and y.
- **Heights relative to a site datum, local grids (LHTT).** *Why:* not Earth coordinates; the convention is metres
  above sea level.
- **Ellipsoidal heights and a per-value vertical datum.** *Why:* §3.1.
- **New coordinate systems.** *Why:* Desert Networks is WGS84.
- **Lines and areas, with or without heights.** Desert Networks' GIS areas (5 to 10 points each) are the first concrete
  demand for polygons and belong with [Archiving GIS data in
  DSP](https://linear.app/dasch/project/archiving-gis-data-in-dsp-79acaf37ec81).
- **Elevation filter or sort in Gravsearch, spatial querying, map display.** *Why:* they need the deferred spatial
  layer.
- **Units other than metres.** *Why:* all known data is in metres.

## 9. Open Questions

1. **Are btt's and geoarch's altitudes metres above sea level, and does geoarch's altitude belong to the same point
   as its coordinates?** *Recommendation:* ask the project owners before the follow-up conversion, not now; nothing in
   this PRD converts their data.

## Appendix: notes for the plan

Where each change lands, as found while writing this PRD; the plan verifies and owns it.

### dsp-api

| Concern | Where |
| --- | --- |
| Accept `POINT Z` with a ranged, verbatim z; reject untagged `POINT(x y z)` naming `POINT Z` | `messages/Geolocation.scala`: optional z on the case class; `parse`, `toStoredLiteral`, `coordinates`, `decompose`. Every write path (v2 JSON-LD, bulk import, project import in `OntologyTransformer.scala`) already goes through `Geolocation.parse` |
| Read and search (`"x y z"`, `PointZ`, vertical CRS) | `decompose` already derives the first two and gains the vertical CRS; `valueHasString` follows from `coordinates`. `ValueMessagesV2.scala` and `KnoraBaseToApiV2ComplexTransformationRules.scala` gain `geolocationValueHasVerticalCrs`; no change in dsp-js |
| DSP-APP editor and viewer | `frontend/libs/vre/resource-editor/.../template-switcher/`: `geolocation-crs.ts` (form value, parse three ordinates, compose `POINT Z`, z range), `geolocation-value.component.ts`, `geolocation-viewer.component.ts`; the four i18n files |
| Docs | `docs/02-dsp-ontologies/knora-base.md`, `GeolocationValue`: the elevation convention; the comments in both `KnoraBaseToApiV2*TransformationRules.scala` |
| Tests | `GeolocationSpec`, `GeolocationValueE2ESpec`, the app's geolocation specs |

### dsp-tools

| Concern | Where |
| --- | --- |
| Data XML | `resources/schema/data.xsd`: optional `elevation` (`decimal_ordinate`) on `geolocation_type` |
| xmllib | `xmllib/models/geolocation.py`, `models/internal/geolocation.py`, `value_checkers.py`, `internal/checkers.py`, `internal/serialise_values.py`, `models/res.py` |
| Range and literal | `utils/geolocation_constants.py` (z range), `utils/data_formats/geolocation_util.py` (compose `POINT Z`) |
| validate-data | `resources/validate_data/api-shapes.ttl`, its mappers and user message |
| xmlupload | `utils/xml_parsing/models/parsed_resource.py`, `prepare_xml_input/transform_input_values.py`, `make_rdf_graph/make_values.py` |
| Docs, test data | `docs/data-file/xml-data-file.md` (drop "elevations are not yet accepted"), xmllib docs, an elevation example in `testdata/xml-data/test-data-systematic-4123.xml` |
