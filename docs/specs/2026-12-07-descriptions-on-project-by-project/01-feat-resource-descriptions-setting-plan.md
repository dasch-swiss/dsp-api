---
title: "feat: a per-project setting for whether resource descriptions are switched on"
type: feat
date: 2026-12-07
author: "Raitis Veinbahs"
status: implemented
repositories: []
linear: DEV-8161
linear_project: "Descriptions on, project by project"
---

# feat: a per-project setting for whether resource descriptions are switched on

## Overview

Every project gets a boolean setting that says whether resource descriptions (`kb:hasDescription`) are switched on
for it. Clients read it in the admin project JSON; system admins change it through a dedicated endpoint. Projects
that exist when this ships read as off, projects created afterwards as on. The setting gates nothing in the API: it
only tells dsp-app whether to offer adding a description.

Source of truth for the requirements: Linear DEV-8161. Project context: P-DEV-429 "Descriptions on, project by
project".

## Goals

ID syntax: `@X` marks the one origin of an ID, `^X` a reference to it. Goals form a tree; tasks are subgoals,
assumptions and open questions hang off goals. Done is marked in place with `[x]`; the journal records the path.

- [ ] @G0 RDU can switch resource descriptions on per project, and new projects start with them on
  (P-DEV-429, the API part).
    - [x] @G1 Every project carries the setting, and a client reads it wherever it reads a project (DEV-8161 req. 1).
    ^A1 ^A4 ^A5
        - [x] @T1 Admin ontology: `knora-admin:hasResourceDescriptionsEnabled`, `owl:DatatypeProperty`, `xsd:boolean`,
      max cardinality 1 on `:knoraProject`; constant in `OntologyConstants.KnoraAdmin`. ^A2
        - [x] @T2 `KnoraProject.resourceDescriptionsEnabled: Boolean = false`; `KnoraProjectRepoLive` reads it (absent =
      `false`) and writes the triple only when `true`; property added to `entityProperties` so a save that switches
      off removes the triple.
        - [x] @T3 `Project` (admin JSON) gains `resourceDescriptionsEnabled: Boolean = false`, filled in
      `ProjectService.toProject`; so every admin project GET and the list return it.
    - [x] @G2 Only system admins change it; a project admin cannot (DEV-8161 req. 2). ^A6
        - [x] @T4 `PUT /admin/projects/iri/{projectIri}/resource-descriptions` and
      `PUT /admin/projects/shortcode/{projectShortcode}/resource-descriptions`, body `{"enabled": <bool>}`,
      `systemAdminPolicyEndpoint`, returning the project (`ProjectOperationResponseADM`);
      `KnoraProjectService.setResourceDescriptionsEnabled`, `ProjectRestService` methods, server-endpoint wiring.
    - [x] @G3 Every project that exists when this ships has it off (DEV-8161 req. 3). ^A1 ^A3 ^A7
    - [x] @G4 Every project created afterwards has it on, without the creator doing anything (DEV-8161 req. 4).
        - [x] @T5 `KnoraProjectService.createProject` sets `resourceDescriptionsEnabled = true`; no request field.
    - [x] @G5 The setting gates nothing in the API (DEV-8161 req. 5): no read, write or migration path consults it.
    `ResourceDescriptionE2ESpec` stays unchanged and green.
    - [x] @G6 Cheap to remove once all projects are on (DEV-8161 agent notes). ^A1 ^A4 ^A5
    - [x] @G7 Verified.
        - [x] @T6 `KnoraProjectRepoLiveSpec`: absent reads `false`; `true` round-trips; saving `false` removes the
      triple.
        - [x] @T7 `AdminProjectsEndpointsE2ESpec`: an existing project reads off; a newly created one reads on; a system
      admin flips it (by IRI and by shortcode) and the project GET reflects it; a project admin gets 403.
        - [x] @T8 `AuthorizationMatrixE2ESpec`: rows for both new endpoints with `systemAdminOutcomes`, `prepare`
      setting the opposite state, `readBack` the project's flag.
        - [x] @T9 `ResourceDescriptionE2ESpec` passes unchanged (^G5); `just check` and the affected unit and e2e
      targets pass.
        - [x] @T10 `docs/03-endpoints/api-admin/projects.md` documents the endpoint and the field.
        - [x] @T11 A built-in project answers 400: the repo refuses to save built-in projects.
    - [ ] @G8 Shipped: draft PR, `/eng:workflows:finalize`, description built from the diff's change groups.

Done-when (DEV-8161): on dev, an existing project reports off and a fresh one on; a system admin can flip it through
the API and a project admin cannot. Checked after deploy, outside this plan.

## Assumptions

- @A1 No triple means off; no data migration. Existing projects have no triple, so they read as off (^G3). Removal:
  drop the property from the ontology and the code and delete its triples. Decided with the user.
- @A2 No `KnoraBaseVersion` bump. `docs/05-internals/development/updating-repositories.md` § Changing the Built-in
  Ontologies, case 3: a purely additive optional property rides along with the next version's built-in-graph reload
  when the code tolerates its absence, which ^A1 makes true. The repo reads and writes the triple without the
  ontology graph.
- @A3 Project migration export and import carry the flag unchanged: `AdminDataQuery` exports every predicate of the
  project, and `ProjectMigrationImportService` rewrites only user triples. Verified by reading; no change needed.
- @A4 A plain `Boolean`, not a `Value` type: the setting is temporary, and a plain field is the cheapest to remove.
- @A5 Off has one representation, the absent triple; the triple is written only as `true`.
- @A6 A dedicated endpoint rather than a field in `PUT /admin/projects/iri/{projectIri}`, whose policy is project
  admin. Decided with the user.
- @A7 Test data (`admin-data.ttl` and fixtures) stays unchanged: those projects model existing projects, so off.

## Open questions

- @Q1 Names: `resourceDescriptionsEnabled` (JSON), `hasResourceDescriptionsEnabled` (RDF), `resource-descriptions`
  (path). DEV-8161 leaves the technical name free; the user-facing name is settled in DEV-8162. ^G1 ^G2

## Execution

One phase in dsp-api. The tasks share files (`KnoraProject`, `KnoraProjectService`, `ProjectRestService`, the e2e
specs), so they run in sequence in this session, not as parallel worktree subagents.

Order: ^T1 → ^T2 → ^T5 → ^T3 → ^T4 → ^T6 → ^T7 → ^T8 → ^T9 → ^G8.

Commits (rebase-merged; `docs/development/commit-conventions.md`): one `feat(admin)` commit for the setting and its
endpoint with tests, plus a `docs(admin)` commit for this plan and its journal.
