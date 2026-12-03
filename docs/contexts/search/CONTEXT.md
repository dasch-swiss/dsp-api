# Search

Part of the dsp-api context map; see [the root index](../../../CONTEXT.md). This file lives under
`docs/contexts/` only until the context is extracted into its own module; the extraction PR moves it to
that module's root directory (see [`MODULARIZATION-PLAN.md`](../../../MODULARIZATION-PLAN.md)).

Search owns the Gravsearch query language and the delivery of retrieval: the parser, the checker,
the AST, type inspection through the Data Model projection gateway, paging and count semantics, guards,
timeouts, tracing, and the search endpoints. It exists because a Data-Model-aware query language is
a body of logic with its own shape, distinct from both the model and the instance data it retrieves.

## Ownership notes

- Search is one provisional context. Its relationship with Resources is changing as filtering and
  faceted retrieval evolve, so its internal seams should not be hardened prematurely.
- Target: query translation to SPARQL and result assembly belong to Resources & Values, behind a
  search operation in its contract that Search calls through its `ResourceSearch` gateway. That code encodes how a Resource and its Values are
  stored as triples, which is the provider's knowledge. See
  [ADR-0011](../../adr/0011-cross-context-access-ports-and-adapters.md), worked example 2.
- Today neither exists yet: the Gravsearch SPARQL transformers still live in Search
  (`messages/util/search`) and `SearchResponderV2` calls `TriplestoreService` directly. Until the
  operation lands, a Gravsearch translation change goes there; once it lands, Search holds no low-level RDF
  execution of its own.
- Search reaches Data Model for type inspection through its **Data Model projection** gateway, which
  calls Data Model's contract.
- Projects implements the **ProjectDataGraphs** port that Search declares for scoping full-text
  lookups. It is the earlier port form and stays under the ratchet until Search moves it to a gateway
  calling the Projects contract.

## Language

**Gravsearch**:
dsp-api's Data-Model-aware query language for retrieving Resources.
_Avoid_: SPARQL public interface

**Main resource**:
The variable a Gravsearch query returns as its top-level result, marked in the CONSTRUCT clause with
`knora-api:isMainResource true`; other matched Resources are nested under it as dependent resources.
_Avoid_: result resource

**Full-text retrieval**:
Text-oriented Resource retrieval that currently requires little Data Model knowledge. A lookup on the main
resource is scoped to the data graphs of its Lucene scope: of `limitToProject`, of the project classes that type the
main resource, or of `limitToResourceClass` ([ADR-0012](../../adr/0012-graph-scoped-lucene-text-lookups.md)).
_Avoid_: Gravsearch

**Lucene scope**:
The set of data graphs a full-text lookup on the main resource is restricted to: those of `limitToProject` and of
the projects whose classes type the main resource (in Gravsearch) or whose class is `limitToResourceClass` (in
`/v2/search` and `/v2/searchbylabel`), intersected. Restrictions that contradict each other give an empty scope,
which matches no Resource, so a query with it answers without a lookup. Distinct from the
one graph the **ProjectDataGraphs port** returns for one Project. It relies on a Resource of a Project's Class lying
in that Project's data graph.
_Avoid_: project filter, graph scope

**Type inspection**:
The inference of the Data Model type of each variable in a Gravsearch query.
_Avoid_: Validation only

**Data Model projection**:
A Search gateway, calling Data Model's contract, offering the view of Classes and Properties that
retrieval needs without importing Data Model implementation details.
_Avoid_: Raw ontology cache

**ResourceSearch gateway**:
The Search gateway through which Search calls the search operation of Resources & Values' contract for
Gravsearch, full-text, label, and incoming-link queries.
_Avoid_: ResourceSearch port, SPARQL access, triplestore service

**ProjectDataGraphs port**:
A Search-declared port, implemented by Projects (the earlier port form, kept until migrated), that resolves a Project to the IRI of its data graph
and returns nothing else; it returns nothing for an unknown Project. A full-text or label search limited to an
unknown Project then answers with no Resources without querying; a Gravsearch query runs unscoped and
finds no Resource of that Project.
_Avoid_: Project service

Search remains one provisional context while full-text, Gravsearch, filtering, and faceting converge.

## Relationships

- **Gravsearch** is expressed against a **Data Model** and returns **Resources**.
- **Type inspection** resolves each **Gravsearch** variable to a **Class** or **Property** defined by
  a **Data Model**.
- A **Prequery** yields paged **Resource** IRIs, which the **main query** expands into complete
  **Resources**.
- **Search** asks **Resources & Values** for matching Resources through the **ResourceSearch gateway**,
  which calls Resources & Values' contract.
- **Search** asks **Data Model** for Class and Property meaning through the **Data Model
  projection** gateway, which calls Data Model's contract.
- **Search** asks **Projects** for a Project's data graph through the **ProjectDataGraphs** port,
  which Projects implements.
- **Search** depends on other contexts only through their contracts, reached from its gateways (and,
  until migrated, the **ProjectDataGraphs** port), and on no low-level RDF execution.

## Example dialogue

> **Dev:** "**Type inspection** needs the **Cardinalities** of a **Class**. Should Search read the
> ontology cache directly?"
>
> **Domain expert:** "No. Search calls Data Model's contract through its **Data Model projection**
> gateway."
>
> **Dev:** "And the SPARQL for the **prequery**?"
>
> **Domain expert:** "That is not ours. Search calls **Resources & Values**' contract through its
> **ResourceSearch gateway**, because how a Resource is stored as triples is its
> knowledge, not ours."

## Flagged ambiguities

- Search is stable enough to name as a context, but its internal split remains provisional. Do not
  harden the seams between full-text, Gravsearch, filtering, and faceting yet.
- Search's internal split is now fixed at the contract: language and delivery stay in Search,
  representation-dependent translation moves to Resources & Values
  ([ADR-0011](../../adr/0011-cross-context-access-ports-and-adapters.md)).
- The stable **Data Model projection** that Search should consume is still an open question; see the
  root index.
- "Prequery" and "main query" have been read as two public searches. Resolved: they are one internal
  two-phase process.
