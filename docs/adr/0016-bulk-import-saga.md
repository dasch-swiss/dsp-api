# ADR-0016: Bulk Import as its own context, run as a saga

Date: 2026-12-03

Relates to: [ADR-0011](0011-cross-context-access-ports-and-adapters.md) (contracts, gateways and sagas; this ADR
applies its decision 8), [ADR-0013](0013-authorization-policy-enforcement.md) (authorization),
[ADR-0014](0014-service-identity-for-exports.md) (service identities), Stellwerk ADR-0025 (the saga pattern this
follows). Opportunity: OPP-305.

## Status

Accepted

## Context

Large imports into a project trickle in one resource at a time through dsp-tools. To create resources that link
to each other, dsp-tools removes the cardinalities from the project ontology, imports, and resets the ontology
afterwards. While it runs, the data model is weakened for every client; a crash leaves it weakened.

Two server-side answers so far work only up to a size:

- The v1 bulk import (added in #430, removed with the v1 routes in #2758) wrote everything at once.
- Today's import (`ProjectDataImportService`, `ImportMode.BulkData`) validates the whole payload before any
  write, with SHACL shapes built from the project ontology's complete cardinalities (`ProjectOntologyShapes`),
  but then uploads the whole transformed file in one request. Its state is one server-wide `ImportSlot`
  (`409 import_running`) and task files on disk (`FilesystemDataTaskPersistence`); ingest's
  `BulkIngestService` keeps its own state in memory and in CSV files. A restart in the middle loses the run.

The owner wants "a place that holds the whole payload that would otherwise trickle in one resource at a time,
and then, without DDOSing or crashing our server slowly create one by one what needs to be done and this
includes assets", and "one solution that works for small and large imports".

Because the whole payload is validated before any write, cardinality no longer has to hold on each write. It
has been proven once, for the complete set.

## Decision

1. **Bulk Import is its own context.** It owns the import job, the staged payload, the step table and the
   retry bookkeeping, in an embedded SQLite file that only Bulk Import reads and writes
   ([ADR-0011](0011-cross-context-access-ports-and-adapters.md) decision 1). It replaces the `ImportSlot`
   and `FilesystemDataTaskPersistence` for imports.
   Enforced by: review today; Bazel visibility of the SQLite store once Bulk Import is its own target
   (structure).

2. **Before the pivot, everything that can say no.** Bulk Import stages and transforms the payload, validates
   it as a whole against the project's data model (the existing `ProjectOntologyShapes` validation, through
   Data Model's contract), assigns every resource its final IRI, and ingests every asset. A link to a
   resource that does not exist yet already points at its final IRI. Asset ingest has durable per-asset
   state (pending, ingested, failed with a reason) and resumes after a restart. Any failure here rejects the
   job; no resource has been written.
   Enforced by: review.

3. **The pivot.** One SQLite transaction in Bulk Import accepts the job, marks the project "import in
   progress" and writes one step row per resource batch. From then on the job finishes; it is never
   rolled back.
   Enforced by: review today; a model-checked specification of the saga (static-analysis), not yet in code.

4. **The data model is frozen while the job is open.** No change to the project's ontology is accepted
   between the pivot and the verify step, so the validation of decision 2 stays true.
   Enforced by: a check in Data Model's ontology-changing operations (structure), not yet in code.

5. **After the pivot, throttled and idempotent batches.** A worker drains the step table with bounded
   concurrency per project and globally. Each step is a batch bounded by triple count, so 100 resources
   and 10 million run the same way, only for longer. A step is idempotent by its step id: the resource
   IRIs are fixed, so a retried batch finds what already exists. A step is retried until it succeeds; a
   failure here can only be infrastructure, because the payload was proven valid.
   Enforced by: a crash test that kills the worker at each step and expects the uninterrupted outcome
   (static-analysis), not yet in code.

6. **A narrow write path without per-write checks.** Resources & Values offers in its contract one
   operation that writes already-validated resources without the per-write cardinality and link-target
   checks. Only Bulk Import's service identity ([ADR-0014](0014-service-identity-for-exports.md)) may
   call it, and only with the id of a job whose payload passed decision 2.
   Enforced by: the operation's authorization (structure), not yet in code.

7. **A verify step ends the job.** It checks that every batch is written, every link target exists and every
   asset is ingested; anything missing becomes a new step. When it passes, the job closes, the project is
   no longer "import in progress" and the data model is open again.
   Enforced by: review.

8. **The in-between state is visible.** While a job is open, its phase, its progress per step and its
   retries are readable, and the project shows "import in progress".
   Enforced by: review.

9. **Create-only first.** Version one imports into a project without data. Import into a populated project
   follows as a second step; until then nothing may assume an empty graph beyond the validator: IRI
   assignment works on any project, and the validation model can be extended with the classes of
   existing link targets.
   Enforced by: review.

## Open

- **Where the freeze lives.** Proposed: the open job in Bulk Import's SQLite *is* the lock, and Data Model
  asks Bulk Import through a gateway, so nothing has to be undone after a crash. This needs each contract in
  its own Bazel target to avoid a build cycle between the two contexts.
- **Discarding a job** before the pivot (explicit cancel or timeout), and the cleanup of its orphan assets.
- **The exempt write path's interface** and how it checks the job id.
- **Backup and operation of the SQLite file**, with the Infrastructure team.

## Consequences

**Positive.**

- One import path for small and large payloads, including assets.
- The server sees a steady, bounded load whatever the payload size.
- The data model is never weakened.
- A restart resumes the job instead of losing it.

**Costs.**

- A new context with its own store, worker and saga machinery.
- During an import, the project is partly written and its data model cannot change.
- The exempt write path is a deliberate hole in Resources & Values' checks and must stay reserved to Bulk Import.
- dsp-tools has to move to the new path before its cardinality workaround can go.

## Alternatives rejected

- **Relax cardinalities, import, restore** (dsp-tools today, possibly as saga steps). Weakens the data model for
  every client during the import, and makes Bulk Import write Data Model's state.
- **One step per strongly connected component of the link graph, written in one update each.** Keeps every
  cardinality true at every commit, but a large component is one large write: the v1 bulk import failed on
  exactly that size.
- **One upload of the whole payload** (today's `uploadToTriplestore`). Works only up to a certain size.
- **One transaction across contexts.** Couples the contexts and cannot run for hours
  ([ADR-0011](0011-cross-context-access-ports-and-adapters.md) decision 8).
