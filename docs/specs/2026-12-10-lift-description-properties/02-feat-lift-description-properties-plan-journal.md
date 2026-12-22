---
plan: docs/specs/2026-12-10-lift-description-properties/02-feat-lift-description-properties-plan.md
target_repo: /Users/raitisveinbahs/work/dsp-api/.claude/worktrees/lift-description-properties
base_commit: fdf21b1a90
branch: feature/lift-description-properties
started: 2026-12-14
problem: >
  Many projects modelled a resource description as a property of their own, long before the built-in
  kb:hasDescription existed; to consumers such as OAI-PMH it is just another text field. RDU needs one
  system-admin route that lifts such a property, folding it into kb:hasDescription or re-parenting it under it, and
  converts plain-text values to standard-mapping Richtext in place, without losing text.
status: shipped
---

# Execution Journal: 02-feat-lift-description-properties-plan

## Chunk queue

| id | files | depends_on | checkboxes | acceptance | context | replaces |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | slice/common/contract/ContractFailure.scala, slice/resources/domain/PlainTextToRichtext.scala, its spec | — | T17, T8, T13 (converter) | converter spec green: escaping, `\n`, `\r\n`, empty, edge breaks, non-BMP | StandoffTagUtilV2.convertXMLtoStandoffTagV2 (:519), TextValueContentV2.getTextValue (ValueMessagesV2.scala:1282) | — |
| 2 | slice/resources/repo/ (survey, convert, move queries) + render specs | 1 | T10, T9, T6 | render specs green; sparql"..." only | InsertValueQueryBuilder (buildStandoffPatterns :352, valueHasOrder :687), ValueHasXmlBackfillQuery | — |
| 3 | slice/resources/contract/, slice/resources/service/DescriptionValuesContractLive, test double + suite | 2 | T18, T19 | contract suite green on InMemory | ADR-0011 decisions 2-5 | — |
| 4 | slice/ontology/gateways/, slice/ontology/repo/ (fold, reparent queries) + specs | 3 | T20, T22, T7 | render specs green | DeletePropertyQuery, ReplaceClassCardinalitiesQuery, ChangePropertyGuiElementQuery | — |
| 5 | slice/ontology/domain/service/LiftDescriptionPropertyService + spec | 4 | T3, T4, T5, T21, T12, T2, T13 (rest) | service spec green against InMemory double | OntologyResponderV2 deleteProperty (:1098), OntologyHelpers.overrideCardinalities (:1169) | — |
| 6 | slice/api/admin/ (endpoint, server endpoint, rest service), LayersLive, docs | 5 | T1, T16 | compiles; openapi list current | MaintenanceEndpoints, MaintenanceRestService | — |
| 7 | test_data/project_data/lift-description-data.ttl, test-it specs | 6 | T14 | test-it green | ValueHasXmlBackfillQuerySemanticsSpec | — |
| 8 | test-e2e specs | 6 | T15 | e2e green | AuthorizationMatrixE2ESpec | — |
| 9 | docs/adr/0011-…, ARCH-MAP.md | 6 | T23 | just check green | ADR-0011 § Deviations | — |

## Chunks

| id | status | commit(s) | summary | blocker |
| --- | --- | --- | --- | --- |
| 1 | complete | 65ef0bd28b, bf14c1a8f8 | ContractFailure (Refused/Unavailable); PlainTextToRichtext with spec on a hermetic mapping (T13 converter part) | none |
| 2 | complete | a41b2e92e0 | survey, direct-description, plain-text batch, convert and move queries (sparql interpolator); convert proven isomorphic to value creation on Jena; move and convert re-runnable | none |
| 3 | complete | acfd7be816 | DescriptionValuesContract + Live + InMemory double; shared suite and fixture in testkit (test-it cannot see webapi test sources); Live suite run lands with T14 | none |
| 4 | complete | af3020886a | DescriptionValues gateway (+Live, spec on InMemory double); fold and re-parent ontology updates proven on Jena; session kept the plain-text split in the gateway survey for the report | none |
| 9 | complete | a24809c411 | ADR-0011 deviation (in-request sagas) and ARCH-MAP entries for the contract and gateway; inline | none |
| 5 | complete | f81db928cd | LiftDescriptionPropertyService: checks, report, ordered steps under the ontology lock; pure decision functions unit-tested. Session fixed the fold clash check counting the inherited kb:hasDescription itself (would refuse every fold) + regression test | none |
| 6 | complete | 8ae591c9a1 | route + DTOs, AuthorizationRestService.authorizeSystemAdminForProjectByShortcode (systemAdminPolicyEndpoint yields a User), layers in LayersLive, maintenance docs, openapi file list (+4) | none |
| 7 | complete | 21f1ac2d8f | self-contained liftdesc fixture; Live contract suite (test-it, 9 tests); HTTP spec in test-e2e (where HTTP specs live, 8 tests) | none |
| 8 | complete | 3694f24262 | 401/403 tests in the lift E2E spec; matrix exemption (a valid dry run needs a fresh ontology date, so no matrix row); inline | none |
| R | complete | (squashed into the chunk commits) | review by 6 reviewers; fixed: fold refused for cardinalities in other ontologies and inherited ones in other projects; lock split; post-change verification (409); dry run reports unconvertible text; gateway owns failure translation; query builders take Instant (api_imports lint); docs status codes and refusals; ARCH-MAP template and counts; testkit contract_suites target | none |

## Deferrals

- A mechanical check that every `*Contract` ships its InMemory double, suite and Live spec (dune review): review
  enforces it for now.
- A kernel `Caller` type instead of the admin `User` in contracts (dune review): recorded as an ARCH-MAP exception.
- Merging the contract, gateway and DTO twin types (simplicity review): ADR-0011 asks for separate types.

## Deviations

- @T18: every contract operation also takes the project `shortcode`; the plan's signatures had only caller and
  property. The data graph comes from the shortcode, never from client input.
- Review: the ontology lock is held only for the checks and the ontology change; values are converted and moved
  outside it, and the ontology change re-surveys and refuses when values were written meanwhile. The plan had one
  lock around everything, which would block every ontology write for a large lift.
- PR review: a re-parent replaces the direct `kb:hasValue` with `kb:hasDescription` instead of adding it beside,
  and refuses any other direct super-property in dsp-api (PRD REQ-2.1, REQ-2.3, REQ-2.6). @T7 had specified adding
  and keeping every other super-property.
- PR review: both modes refuse subproperties and direct super-properties in dsp-api other than `kb:hasValue` (a
  fold also accepts `kb:hasDescription`); a fold dry run warns that external mappings are lost (PRD REQ-1.6,
  REQ-2.7, REQ-4.5). The plan had the subproperty refusal for fold only.
- PR review: the load check ran the update on an in-memory copy whose `lastModificationDate` Fuseki returns in
  canonical form (`00.12Z` for `00.120Z`); the in-memory graph matches lexically, so the date guard missed, the
  simulation changed nothing and an unloadable re-parent went through. The copy's dates are now rewritten as
  `Instant.toString`, and a simulation that changes nothing fails. The e2e fixture's date is `….120Z`; with it the
  four load-refusal cases failed (500, dataset changed) before the fix.
- Review: value writes do not take the ontology lock, so a value written between the last survey and a fold would be
  left on the deleted property. The lift now converts and moves values once more after the ontology change.

## Side findings

- `OntologyConstants.Standoff` has no `StandoffBrTag` constant; specs build the IRI from `StandoffPrefixExpansion`.
- A local ibazel watcher can contend for the bazel server; a run hung ~50 min once. Use `timeout` on bazel runs.
- `InsertValueQueryBuilder.buildTextValuePatterns` widened to `private[webapi]` for the equivalence spec.
- `ConvertTextValuesQuery.build` can throw when the mapping lacks a standoff class; callers wrap it in an effect.
- webapi:test must not depend on all of //modules/testkit: both define `org.knora.webapi.GoldenTest` in different
  shapes, and the clash broke every golden spec at runtime (ClassCastException Tuple2/Tuple3). Contract suites
  live in their own target `//modules/testkit:contract_suites`; suites take the caller users as parameters.
- `OntologyConstants.KnoraBase.HasDescription` added (review).
- `ProjectAdminGrant` is `private[api]`, so `lift` orchestration is only tested end to end in test-it.
- Fixture value UUIDs must be canonical 22-char base64url and standoff tag UUIDs real UUIDs, or v2 answers 500/404.
- A `--test_filter` with `|` once ran the whole test-it suite; use one spec per filter there.
- Locally, AuthorizationMatrixE2ESpec fails 48 `/ingest/...` rows because the loaded Sipi image exits 125;
  unrelated to this change (main just re-pinned Sipi to v11.0.0).
- Two markdownlint line-length errors (ADR-0011 line 9, ARCH-MAP ~2728) exist on main already.
- The Live suite's `prepare` must seed a fresh real project per case.

## Closeout

- PR: <https://github.com/dasch-swiss/dsp-api/pull/4551> (draft), 12 commits rebased on main.
- Verified: just check, just test-unit, commit-lint, DescriptionValuesContractLiveSpec (test-it),
  MaintenanceLiftDescriptionPropertyE2ESpec (test-e2e). AuthorizationMatrixE2ESpec left to CI (local Sipi image).
