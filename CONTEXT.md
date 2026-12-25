# dsp-api Context Map

Index, not a glossary. Do not add vocabulary here; each term lives in its bounded context's `CONTEXT.md`.

Working index of the bounded contexts and technical modules in dsp-api. Domain meaning drives code
ownership and, downstream, Bazel target ownership. Current package names and RDF graph placement do
not determine the model.

Status: **draft, with the principal ownership decisions settled.** Search and Operations remain
deliberately provisional; how contexts reach each other is settled in
[ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md).

> Code paths are relative to `modules/webapi/src/main/scala/org/knora/webapi/` unless otherwise
> prefixed.

## Product framing

dsp-api is the backend of the **Virtual Research Environment (VRE)**: the environment in which
researchers and data stewards create, edit, organise, query, and manage research data. During the
transition to the VRE / Repository architecture, the VRE remains the source of truth and
operationally retains data that will ultimately be handed to the Repository. This does **not** make
dsp-api the Archive. The target Archive is a separate long-term preservation system within the
Repository architecture. The contexts below therefore describe VRE capabilities. **Project
Migration** owns export and handoff from the VRE; it does not own archival custody or long-term
preservation.

## Bounded contexts

Core VRE contexts:

- [Projects](docs/contexts/projects/CONTEXT.md): project identity, metadata, lifecycle, legal
  defaults, licences, and project-level settings.
- [Identity & Access](docs/contexts/identity-access/CONTEXT.md): Users, Groups, memberships,
  permission administration, and effective permission profiles.
- [Data Model](docs/contexts/data-model/CONTEXT.md): the user-authored model of Classes, Properties,
  Cardinalities, controlled vocabularies, and standoff definitions.
- [Resources & Values](docs/contexts/resources-values/CONTEXT.md): active VRE instance data, with
  Resource as the aggregate root.
- [Search](docs/contexts/search/CONTEXT.md): retrieval of Resources, including Gravsearch, full-text
  retrieval, and query construction.

Supporting VRE contexts:

- [Assets](docs/contexts/assets/CONTEXT.md): Sipi and ingest integration, asset metadata,
  byte-serving interfaces, and serving-policy enforcement.
- [FAIR](docs/contexts/fair/CONTEXT.md): FAIR metadata and Signposting for the resource landing
  route that ARKs resolve to.
- [Project Migration](docs/contexts/project-migration/CONTEXT.md): VRE import/export, migration
  bundles, bulk graph movement, and the Data Task lifecycle.
- [Operations](docs/contexts/operations/CONTEXT.md): genuine cross-context maintenance workflows,
  and nothing else.

## Technical modules

These are technical ownership, not additional VRE domains:

| Module | Responsibility |
| --- | --- |
| **Foundation primitives** | Universal validation and values with no domain dependencies |
| **Permission policy** | Pure permission levels, parsing, and comparison |
| **RDF platform** | Generic triplestore execution, transactions, and RDF library integration |
| **Authentication** | Credentials, JWTs, scopes, and request authentication |
| **HTTP delivery** | Versioned DTOs, codecs, endpoints, and translation to domain commands/results |
| **Application composition** | Configuration, concrete adapter selection, ZIO assembly, startup, and routes |

The table is not an instruction to create one target per row. A domain normally begins as one deep
production module. Additional targets are justified only by real adapters, a `contract` package, or
cross-domain test support.

## Context map

- **Identity & Access to Projects**: membership and permission administration are project-scoped.
- **Data Model to Projects**: a project owns one or more Data Models.
- **Assets to Projects**: asset settings and policies are project-scoped.
- **Resources & Values to Projects + Identity & Access + Data Model + Assets**: Resources are
  project-owned, conform to a Data Model, are protected by permission profiles/policy, and may
  reference Assets.
- **Search to Data Model + Resources & Values + Projects, through contracts**: Search's `ResourceSearch`
  gateway calls Resources & Values' contract, its Data Model projection gateway calls Data Model's
  contract, and Projects implements Search's `ProjectDataGraphs` port (the earlier port form, kept until
  migrated). Target: Search no longer depends on
  the RDF platform. Today only `ProjectDataGraphs` exists; Gravsearch translation still runs in Search
  against `TriplestoreService`.
- **Project Migration to Projects + Identity & Access + Data Model + Resources & Values + Assets +
  RDF platform**: migration coordinates the VRE contexts through their contracts; its RDF platform edge covers
  whole-graph movement only.
- **FAIR to Projects + Data Model + Resources & Values + Assets, through ports**: FAIR declares
  `FairResources`, `FairProjects`, `FairClasses` and `FairAssets` in `slice/fair/ports`; each
  provider implements its own `<Port>Live`. These earlier-form ports stay until migrated to gateways
  (ADR-0011 decision 9).
- **Operations to the contracts of the contexts it coordinates** (ADR-0011).
- **Authentication to Identity & Access**: authenticated requests carry an effective identity and
  permission profile.
- **HTTP delivery to domain interfaces**: delivery translates but does not define domain meaning.
- **Application composition to domain interfaces and concrete adapters**: only composition chooses
  implementations.

### Data Model asking about instance use

Protecting model evolution requires Data Model to ask whether a Class or Property is used by any
Resource. Today this is raw cross-context SPARQL.

The target is an `InstanceUsage` gateway that Data Model declares in `slice/ontology/gateways` and
implements there as `InstanceUsageLive` by calling Resources & Values' contract. The compile-time edge
is Data Model to Resources & Values' contract. This is worked example 1 of
[ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md).

**Ratchet:** existing cross-context SPARQL may stay until the owning context is extracted. New
cross-context reads and writes go through the provider's contract and a gateway declared by the
consuming context ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md) decision 9). Search is not
meant to be an intrinsic RDF-platform user: its query translation is to move behind a contract operation
by Resources & Values (not done yet). Project Migration's whole-graph movement is the single platform exception
(decision 10).

### Target dependency structure

Arrows point from consumer to dependency:

```mermaid
graph TD
    FP["Foundation primitives"]
    PP["Permission policy"]
    RDF["RDF platform"]

    PROJECTS["Projects"]
    IAM["Identity & Access"]
    DM["Data Model"]
    ASSETS["Assets"]
    RV["Resources & Values"]
    SEARCH["Search"]
    FAIR["FAIR"]
    MIGRATION["Project Migration"]
    OPS["Operations"]

    AUTHN["Authentication"]
    HTTP["HTTP delivery"]
    APP["Application composition"]

    PROJECTS --> FP
    IAM --> PROJECTS
    IAM --> FP
    IAM --> PP
    DM --> PROJECTS
    DM --> FP
    ASSETS --> PROJECTS
    ASSETS --> FP
    RV --> PROJECTS
    RV --> IAM
    RV --> DM
    RV --> ASSETS
    RV --> PP
    SEARCH --> PROJECTS
    SEARCH --> DM
    SEARCH --> RV
    FAIR --> FP
    FAIR --> PP
    MIGRATION --> PROJECTS
    MIGRATION --> IAM
    MIGRATION --> DM
    MIGRATION --> RV
    MIGRATION --> ASSETS
    MIGRATION --> RDF
    OPS --> PROJECTS
    OPS --> IAM
    OPS --> DM
    OPS --> RV
    AUTHN --> IAM
    HTTP --> PROJECTS
    HTTP --> IAM
    HTTP --> DM
    HTTP --> RV
    HTTP --> SEARCH
    HTTP --> FAIR
    HTTP --> MIGRATION
    APP --> AUTHN
    APP --> HTTP
    APP --> RDF
```

Context-owned RDF adapters depend on the owning domain interface and the RDF platform. Domain
implementations do not depend on concrete triplestore code.

## Identifier ownership

Two IRI families must be explicit:

- **Data IRI**: schema-invariant identifiers such as Resource, Value, Project, User, Group, List,
  and Permission IRIs. Schema conversion is unavailable.
- **Definition IRI**: identifiers of Data Model entities: Data Model, Class, Property, and Individual IRIs (GUI elements).
  The identifier itself has no schema; its written form varies with the schema, and Data Model owns that conversion
  ([ADR-0018](docs/adr/0018-definition-iris.md)).

Identifier value types such as `ProjectIri`, `UserIri`, and `ResourceIri` mean the same thing
everywhere, so they are shared concepts and live in the shared kernel, the Foundation primitives
module. That says nothing about the data behind the identifier. The context owning the referenced
entity stays the sole reader and writer of its data, and details about that entity reach another
context only through the contract the owning context publishes, called from the consuming context's
gateway
([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md) decisions 6 and 7).

`SmartIri` remains a temporary compatibility implementation while callers move to the explicit
families and the shared-kernel identifier types.

## Authorization

Authorization is deliberately distributed:

| Piece | Ownership |
| --- | --- |
| Permission levels and `hasPermissions` parsing/comparison | Permission policy |
| Administrative/default permissions and effective profile | Identity & Access |
| Restricted View configuration | Projects |
| Object-access enforcement | Context owning the protected object |
| Asset-serving enforcement | Assets |
| JWT authentication and endpoint scopes | Authentication |

This keeps the shared policy module deep and small while preserving locality for enforcement.

## The false foundation

The current blocker is not merely target declaration. Several high-fanout files look foundational
while importing domain or delivery meaning:

- `messages/StringFormatter.scala` combines validation, identifiers, and schema-aware
  `SmartIri` behaviour;
- `messages/OntologyConstants.scala` combines generic RDF vocabulary with context-specific
  Data Model, Resources, and administration vocabulary;
- `dsp.errors.Errors` gives context-specific errors global ownership;
- root and `slice/common` values import higher-level domain types.

A single large `common` target would hide these cycles rather than fix them. The target foundation
is intentionally small:

- universal validation and primitive values;
- the deliberately shared permission policy;
- generic RDF execution in the separate RDF platform module.

## Guardrails

1. Domain implementations do not import HTTP delivery, application composition, or concrete RDF
   implementations.
2. Identifier value types are shared-kernel concepts; entity details cross a context boundary only
   through the provider's contract, reached by a consumer gateway
   ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md)).
3. Context-specific RDF meaning stays in an adapter owned by that context.
4. `messages`, `responders`, `store`, and `common` are migration locations, not target modules.
5. New cross-context reads and writes go through a gateway in the consumer's `gateways` package that
   calls the provider's `contract`; only a context's `gateways` may depend on another context, and
   only on its `contract` package
   ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md)).
6. Visibility is private by default.
7. Tests cross the same public interface as production callers unless deliberate test support is
   published.
8. The aggregate `webapi` targets remain compatibility entrypoints, not dependencies of new
   internal targets.
9. Each context is the sole reader and writer of its named graphs; Project Migration's whole-graph
   movement is the only platform exception
   ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md)).

## Shared

Genuinely cross-context vocabulary, recorded once here and referenced from the contexts that use it.
Per-context vocabulary belongs in that context's own `CONTEXT.md`, never in this section.

### Product context

**VRE**:
The Virtual Research Environment in which researchers and data stewards create, edit, organise,
query, and manage research data.
_Avoid_: Archive

**dsp-api**:
The backend of the VRE and its transitional source of truth.
_Avoid_: Archive, Repository

**Repository**:
The downstream environment for preserving and presenting published data.
_Avoid_: VRE

**Archive**:
The separate long-term preservation system within the Repository architecture.
_Avoid_: dsp-api, Assets, Project Migration

The VRE's transitional retention of data does not give dsp-api archival custody. Project Migration
hands data between the VRE and other systems; the Archive remains an external context.

### Technical language

**Data IRI**:
A schema-invariant identifier such as a Resource, Value, Project, User, Group, List, or Permission
IRI.
_Avoid_: Definition IRI

**Definition IRI**:
An identifier for a Data Model entity, internal and without a schema. Its written form varies with the schema.
_Avoid_: Generic Data IRI

**Schema**:
A representation of a Definition IRI or entity: internal, v2 Complex, or v2 Simple.
_Avoid_: Data Model

**Foundation primitive**:
A universal validation or value with no domain dependency.
_Avoid_: Every cross-context identifier

**Permission policy**:
Pure permission levels plus `hasPermissions` parsing and comparison.
_Avoid_: Permission administration

**RDF platform**:
Generic triplestore execution, transactions, and RDF library integration.
_Avoid_: Shared domain model, shared kernel

**Context-owned RDF adapter**:
An adapter containing the triples and queries whose meaning belongs to one context.
_Avoid_: Global repository layer

**Authentication**:
Credential, JWT, Scope, and request-authentication concerns.
_Avoid_: Object-access authorization

**Scope**:
A coarse JWT grant used to gate an endpoint.
_Avoid_: Object-access permission

**Logged-out token**:
A JWT whose id (`jti`) a logout recorded; it is refused, by dsp-api and its `/ingest/` routes, until it expires.
_Avoid_: Invalid token, invalidated token, revoked token

**Contract**:
The operations a providing context publishes for other contexts: a Scala trait in its own `contract`
package, with its request and response types, a `<Contract>InMemory` test double and a contract
suite run against both.
_Avoid_: Port, published interface, API

**Gateway**:
A trait a consuming context declares in its own `gateways` package, in its own terms, and
implements there as `<Gateway>Live` by calling the provider's Contract.
_Avoid_: Port, adapter, shim, bridge

**Port**:
The earlier form of a Gateway: a trait in the consumer's `ports` package implemented by the provider
as `<Port>Live`. Existing Ports stay until migrated
([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md) decision 9); no new ones.
_Avoid_: for new code, use Contract and Gateway

**InstanceUsage**:
The Data Model Gateway for asking whether a Class or Property is used by Resources, implemented by
calling Resources & Values' Contract.
_Avoid_: Raw cross-context SPARQL

**Ratchet**:
The rule that existing cross-context SPARQL may stay until the owning context is extracted, while
new cross-context reads and writes go through a Port.
_Avoid_: Big-bang rewrite

**Whole-graph movement**:
Project Migration copying, uploading, or dropping a whole named graph through the RDF platform
without interpreting its triples; the single platform exception.
_Avoid_: Intrinsic RDF-platform user, any context that can reach the triplestore

Identifier value types are shared-kernel concepts, so a Project IRI, a User IRI, and a Resource IRI
all live in Foundation primitives. The Data IRI / Definition IRI distinction describes behaviour;
Port ownership describes dependency direction.

### Shared relationships

- A **Definition IRI** is written differently in each Schema; a **Data IRI** is not.
- Context-specific RDF meaning remains in a **context-owned RDF adapter** even when several adapters
  use the same **RDF platform**.

## Settled decisions and open questions

Settled:

- Projects is separate from Identity & Access.
- Lists belongs to Data Model.
- Resources & Values is one context with Resource as aggregate root.
- Standoff splits by definition and instance meaning.
- Assets is explicit; File Values remain in Resources & Values.
- Authorization is distributed.
- RDF access is a technical platform with context-owned adapters, not a shared domain kernel.
- Project Migration is VRE handoff, not archival custody.
- Cross-context access is by provider contracts and consumer gateways
  ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md)).
- Identifiers are shared-kernel value types; no provider-published identifier contracts.

Still open:

- Which Data Model projection, and which `ResourceSearch` port methods, does Search need as faceted
  retrieval develops?
- Which maintenance workflows justify a dedicated Operations module?
- Should Project Migration remain one deep module once interactive export and whole-project
  migration interfaces are visible?

## Related documents

The current implementation sequence is recorded in [`MODULARIZATION-PLAN.md`](./MODULARIZATION-PLAN.md).
Component topology and dependencies are recorded separately in [`ARCH-MAP.md`](./ARCH-MAP.md).
The app's vocabulary (UI labels, client code names, and terms dsp-api has not named yet) is in
[`frontend/CONTEXT.md`](frontend/CONTEXT.md).
How contexts may depend on each other is decided in
[ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md).
