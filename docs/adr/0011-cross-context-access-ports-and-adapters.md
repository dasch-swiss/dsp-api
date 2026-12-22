# ADR-0011: Cross-context access through provider contracts and consumer gateways

Date: 2026-12-03

Relates to: [`CONTEXT.md`](https://github.com/dasch-swiss/dsp-api/blob/main/CONTEXT.md) (context map and
guardrails), [`MODULARIZATION-PLAN.md`](https://github.com/dasch-swiss/dsp-api/blob/main/MODULARIZATION-PLAN.md)
(module sequence), [`ARCH-MAP.md`](https://github.com/dasch-swiss/dsp-api/blob/main/ARCH-MAP.md)
(component topology). These live at the repository root, outside the documentation site. Adopts the target shape
shared by the DaSCH products, with the deviations listed below. [ADR-0016](0016-bulk-import-saga.md) applies decision 8 to Bulk Import.

## Status

Accepted

## Context

dsp-api is one deployable holding several bounded contexts: Projects, Identity & Access, Data Model,
Resources & Values, Search, Assets, Project Migration and Operations. They refer to each other
constantly. A Resource belongs to a Project and conforms to a Data Model; Search returns Resources;
Project Migration moves a whole Project; Data Model must know whether a Class is still used by any
Resource before it may be changed.

Today many of those references read the other context's RDF directly: `ListsResponder` imports query
classes from `slice/resources/repo`, the export services run raw SPARQL against the admin and permissions
graphs, `OntologyResponderV2` reaches into resource data through `Is*Used*` queries, and some named graphs
have writers from several contexts. `webapi` is a single Bazel target with public visibility, so nothing
stops the next change from copying the nearest pattern.

Two things shape the answer:

- **The goal.** The owner: "the modulith is mainly about legibility and build locality." No context
  is meant to be extracted into its own service. A context boundary exists so that a person or an agent who
  knows one context finds the same thing in the same place in every other, and so that a change rebuilds and
  retests only what depends on it.
- **One shape across the DaSCH products.** The DaSCH products were audited against one target shape
  (2026-12-03). In it, the provider publishes a contract and the consumer adapts to it on its own side. With
  adapters implemented by the provider, every change of the provider's storage reaches into adapters written
  for its consumers, and the provider depends on each consumer's `ports` package.

Transactions shape it too. The owner: "owning the graph means transaction per owner. We need Sagas
or something like this", because Bulk Import must create resources and assets of a whole payload without
overloading the server.

## Decision

1. **Graph sovereignty.** Each context owns its named graphs and is their sole reader and writer. No
   other context issues SPARQL against them, even though all graphs live in one Fuseki dataset. The
   admin graph belongs to Projects and Identity & Access, the permissions graph to Identity & Access,
   the ontology graphs to Data Model, the project data graphs to Resources & Values. A context that
   keeps state outside the triplestore (Bulk Import's SQLite file, ADR-0016) owns it the same way.
   Enforced by: review today; a graph-owner lint with a shrinking allowlist (static-analysis), not yet in code.

2. **The provider publishes a contract.** A context that others read or call offers a contract: a Scala
   trait whose methods are its operations, with their request and response types, in `slice/<b>/contract`.
   The contract depends on nothing but the shared kernel. It ships a test double
   (`<Contract>InMemory`) and a contract suite that runs against both the real implementation and the
   double, so the double cannot drift. The provider implements the contract with its own services and
   repositories; how its data is stored stays inside it.
   Enforced by: review today; a Bazel target per contract once per-context targets exist (structure).

3. **The consumer adapts in its own gateway.** When context A needs something from context B, A declares a
   gateway trait in its own terms in `slice/<a>/gateways`, and implements it there as `<Gateway>Live` by
   calling B's contract. Two consumers needing similar data from one provider each declare their own
   gateway. A consumer tests its gateway against the provider's `<Contract>InMemory`, never against a mock
   of its own.
   Enforced by: review today; an ArchUnit rule that only `gateways` imports another context's `contract`
   (static-analysis), not yet in code.

4. **Two failures, and the caller on every call.** A contract operation fails in exactly two ways:
   *refused* (an answer such as "no such project" or "not allowed", never retried) or *unavailable*
   (the provider cannot answer now, retried). Every contract operation takes the caller, a user or a
   service identity (ADR-0014), and the provider authorizes it under its own rules (ADR-0013). No
   contract reads as anonymous on behalf of a user.
   Enforced by: the contract's error type has these two cases only, and the caller is a parameter of every
   operation (structure).

5. **A context may depend on another context's `contract`, and on nothing else of it.** This is the one
   permitted context-to-context dependency, and only from the consumer's `gateways`. `domain`, `repo`,
   `gateways` and `api` of a context are visible only to that context and to the composition root.
   `LayersLive` wires each provider's implementation to its contract and each consumer's gateway to it; it
   holds no adapter logic. The top-level arrow stays `app -> api -> domain contexts -> platform -> libraries`.
   Enforced by: review today; Bazel visibility once per-context targets exist (structure).

6. **References are opaque identifiers; details come through the contract.** A context stores only the
   foreign IRI (a `ProjectIri`, `UserIri`, list-node IRI). Labels, settings and other details are fetched
   through the provider's contract, never by reading the owner's graph. Identifier value types are shared
   concepts and live in the shared kernel. A contract's request and response types belong to the contract;
   a consumer maps them to its own types inside its gateway.
   Enforced by: review.

7. **Share concepts, never shapes.** A value object that means the same thing everywhere (`ProjectIri`,
   `LanguageCode`, permission levels) belongs to the shared kernel. A type that only one contract uses
   belongs to that contract, even when two contracts have something similar.
   Enforced by: review.

8. **One transaction per owner; sagas across owners.** Each context commits its own updates. A workflow
   that changes the state of several contexts is a saga owned by the context that owns its subject:
   - every check runs before the pivot;
   - the pivot is one transaction in the owner's store, which accepts the workflow, locks its subject and
     writes one step row per step to be done;
   - after the pivot a worker runs the steps, each idempotent by its step id, retried until done, never
     compensated, and ends with a verify step;
   - the open saga and its steps are visible while it runs.

   `IriLocker` remains a per-context concurrency guard, not a cross-context transaction.
   Enforced by: review today; a model-checked saga specification and a crash test per saga (static-analysis),
   not yet in code.

9. **Ratchet.** Existing cross-context SPARQL, and the existing consumer-defined ports with provider-side
   `<Port>Live` adapters, may stay until their contexts are migrated. New cross-context reads and writes
   go through a provider contract and a consumer gateway from the day this decision is accepted.
   Enforced by: review today; the lint of decision 3 with an allowlist that only shrinks.

10. **One platform exception: whole-graph movement.** Project Migration may copy, upload or drop whole
    named graphs through the RDF platform because it operates on graphs as opaque units without
    interpreting their triples. Reading admin, permission or resource *meaning* out of those graphs is
    not covered and goes through contracts.
    Enforced by: review.

## Worked examples

**1. Data Model asking Resources & Values about instance use.** Resources & Values publishes in its
contract the read operations "is this class used by any resource" and "is this property used with this
class". Data Model declares an `InstanceUsage` gateway in `slice/ontology/gateways` in its own words and
implements `InstanceUsageLive` there by calling that contract. This replaces the `IsClassUsedInDataQuery`,
`IsPropertyUsedInResourcesQuery` and `CountPropertyUsedWithClassQuery` reads that Data Model runs today.
The compile-time edge is Data Model gateways -> Resources & Values contract.

**2. Search asking Resources & Values for matching resources.** Resources & Values publishes a search
operation in its contract: run a parsed Gravsearch query for a caller with paging, count it, full-text and
label search, incoming links. Behind it sit the prequery and main-query generators, the SPARQL
transformers, `OntologyInferencer`, `MainQueryResultProcessor` and the Lucene full-text queries, because
they encode how a Resource and its Values are stored as triples. Search keeps the Gravsearch language
(parser, checker, AST), type inspection through Data Model's contract, paging and count semantics,
guards, timeouts, tracing and the HTTP endpoints, and reaches Resources & Values through its own
`ResourceSearch` gateway. Search therefore stops being an "intrinsic RDF-platform user". The contract is
small and the implementation behind it is large, which is the intended shape of a deep module.

**3. Project Migration reading administration data.** Projects and Identity & Access publish the reads
Project Migration needs in their contracts (a project snapshot, the users referenced by a project, the
permissions of a project). Project Migration declares its gateways in `slice/export/gateways` and calls
them under the caller's identity, replacing `AdminDataQuery`, `AdminUsersQuery`, `PermissionDataQuery`
and `ReferencedUserIrisQuery`. Moving the project data graph itself stays a whole-graph platform
operation under decision 10.

## Deviations from the shared target shape

- **Naming.** dsp-api keeps its suffix convention: `<Gateway>Live` for the gateway implementation and
  `<Contract>InMemory` for the test double, instead of `Live<X>` and `Fake<X>`. Consistency with dozens of
  existing classes in this repository wins over cross-repo uniformity.
- **Rings.** Contexts keep their current packages (`domain`, `repo`, `api`) and gain `contract` and
  `gateways`. Renaming `domain/service` to `operations` follows when a context becomes its own Bazel target.
- **Storage unit.** Sovereignty is over named graphs in one Fuseki dataset instead of tables. The
  consequence is the same: no cross-owner queries.
- **Whole-graph exception.** Decision 10 has no equivalent in the other products. It exists because
  Project Migration's job is moving graphs.
- **Sagas without step rows, until the saga machinery exists.** A workflow across two contexts may run its steps
  in order within one request instead of persisting step rows for a worker, when every step is idempotent, the
  owner's own update comes last, and sending the same request again finishes a run that failed part-way. Lifting a
  project's description property (Data Model over Resources & Values' `DescriptionValuesContract`) is the first.
  `LiftDescriptionPropertyService` is its only user.
- **Enforcement today is mostly `review`.** Bazel visibility needs the per-context targets of the
  modularization plan's Phase 7; until then the rules live in `REVIEW.md` and the architecture map's
  banned-constructs table, and an ArchUnit check inside `//modules/webapi` is the next step.

## Consequences

**Positive.**

- A provider can change its storage without touching any consumer's code: only its contract
  implementation changes.
- A provider no longer depends on its consumers. The dependency points consumer -> provider contract,
  the direction of use.
- Each consumer still states its needs in its own words, in its gateway, and keeps the provider's types
  out of its domain.
- The provider's test double and contract suite encode what the provider really does, so every consumer
  tests against the truth instead of its own guess.
- The two failure kinds and the explicit caller make retries and authorization uniform across contexts.
- Sagas give cross-context workflows, Bulk Import first, a visible state that survives a restart.

**Costs.**

- One contract per provider, one gateway per consumer need, and a mapping in each gateway.
- Reads that were one SPARQL join become a contract call plus in-memory composition.
- The existing ports (`InstanceUsage` and others) and their provider-side adapters migrate under the ratchet;
  until they do, two patterns coexist.
- The saga machinery (step table, worker, verify) is new and needs its own tests.

## Alternatives rejected

- **Keep reading other contexts' graphs.** Simplest today; couples every context to every other
  context's RDF representation and defeats legibility and build locality.
- **Consumer-defined ports implemented by the provider.** Lets each
  consumer state its needs, but makes the provider depend on every consumer and write an adapter per
  consumer, so a change of the provider's storage touches code written for others. The gateway keeps the
  consumer's wording without that cost.
- **One shared `ports` or `contracts` module for all contexts.** Becomes a god module that every context
  depends on.
- **Adapters in the composition root.** Keeps `core/` free of context dependencies but makes it accrete
  storage knowledge from every provider.
- **A shared transaction across contexts.** Couples the contexts' state and release, and does not scale to
  workflows such as Bulk Import that run for hours.
