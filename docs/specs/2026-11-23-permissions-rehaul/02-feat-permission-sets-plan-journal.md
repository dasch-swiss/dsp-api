---
plan: docs/specs/2026-11-23-permissions-rehaul/02-feat-permission-sets-plan.md
target_repo: /Users/raitisveinbahs/work/dsp-api
base_commit: 717bcb3bc
branch: feature/dev-8030-permissions-rehaul-assemble-proposal
started: 2026-12-01
problem: >
  Object permissions are a string literal (knora-base:hasPermissions) that SPARQL cannot evaluate, so dsp-api
  filters search results in Scala after the query: counts ignore permissions and pages are cut before
  filtering (DEV-7718). The plan links every resource and value to a content-named permission-set node the
  triplestore can check, backfills existing data, and moves the search and listing reads to a FILTER EXISTS
  check inside the query.
status: in-progress
---

# Execution Journal: 02-feat-permission-sets-plan

## Repos

| repo | base_commit | branch | merge_strategy | status | pr |
| --- | --- | --- | --- | --- | --- |
| dsp-api | 717bcb3bc | feature/dev-8030-permissions-rehaul-assemble-proposal | rebase | in-progress | <https://github.com/dasch-swiss/dsp-api/pull/4482> |

## Phases

| phase | status | phase_base | review_fix_rounds |
| --- | --- | --- | --- |
| 1 | reviewed | dsp-api@b520cc4de | 1 |
| 2 | pending | — | 0 |

## Chunk queue

| id | files | depends_on | checkboxes | acceptance | context | replaces |
| --- | --- | --- | --- | --- | --- | --- |
| 1.1 | slice/resources/domain/PermissionSet.scala (+ Principal, PermissionSetIri), webapi test PermissionSetSpec, test resource dev-permission-literals.tsv | — | PermissionSet; Principal + PermissionSetIri; canonical/iri; from; copy tsv; 76→61 test; order/row-54 test; pinned IRI test | `just test-unit` green; 76 literals → 61 IRIs | slice/admin/domain/model/Permission.scala § ObjectAccess; PermissionIri.scala § regex + from; slice/common/ValueTypes.scala § WithFrom | — |
| 1.2 | PermissionSet.scala (triples Fragment), golden test | 1.1 | render triples as one `sparql"..."` Fragment; golden test | golden matches; typed Iri holes only | slice/resources/repo/ChangeLinkMetadataQuery.scala § template; docs/development/sparql-queries.md § golden tests | — |

## Chunks

| id | repo | status | commit(s) | summary | blocker |
| --- | --- | --- | --- | --- | --- |
| 1.1 | dsp-api | complete | a766ac7b0 | PermissionSet, Principal, PermissionSetIri; 76 dev literals → 61 IRIs; merge mutation caught | none |
| 1.2 | dsp-api | complete | 509ea9a80 | PermissionSetTriples fragment in slice/resources/repo (not on the companion, to keep the domain free of SPARQL); golden written independently | none |
| 1.3 | dsp-api | complete | d4e631705, 5b8d95658 | review fixes: Principal expands knora-admin:, rejects , \| and non-SPARQL IRIs; Permission.ObjectAccess spelled qualified (clash with the resources access gate); constants from OntologyConstants | none |

## Deferrals

- Phase 1: ARCH-MAP and CONTEXT.md entries for the new types (dune review) moved to Phase 2 checklist
- Phase 1: lint that only PermissionSetTriples renders set triples (dune review) moved to Phase 4 checklist

## Deviations

- Phase 1: the triples fragment lives in slice/resources/repo/PermissionSetTriples, not on the PermissionSet
  companion, so the domain value stays free of SPARQL; plan wording updated

## Side findings

- Phase 1: dismissed review findings: drop withGrant/without (kept, design D6 names them); drop the 76-literal count
  assertion (kept, it pins the fixture the 61 claim rests on)
