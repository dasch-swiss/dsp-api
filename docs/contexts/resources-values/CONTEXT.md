# Resources & Values

Part of the dsp-api context map; see [the root index](../../../CONTEXT.md). This file lives under
`docs/contexts/` only until the context is extracted into its own module; the extraction PR moves it to
that module's root directory (see [`MODULARIZATION-PLAN.md`](../../../MODULARIZATION-PLAN.md)).

Resources & Values owns active VRE instance data: the Resource aggregate, Values, resource metadata,
file-value references, and standoff markup. It exists as one context because Resource is the
aggregate root and the consistency scope for everything a researcher edits.

> Code paths are relative to `modules/webapi/src/main/scala/org/knora/webapi/` unless otherwise
> prefixed.

## Ownership notes

- Current code is mostly in legacy resource, value, and standoff responders and messages, with newer
  work in `slice/resources`.
- Resource is the aggregate root. A Value is a versioned entity inside the Resource's consistency
  scope and has no independent lifecycle.
- The current responder split is a technical decomposition, not a domain seam.
- File Values remain here because they are Values. They reference Assets but do not transfer Resource
  ownership to the Assets context.
- `ResourceIri` is a shared-kernel value type; Resource details cross a context boundary only
  through a port that the consuming context declares.
- Resources & Values is the sole reader and writer of the project data graphs
  ([ADR-0011](../../adr/0011-cross-context-access-ports-and-adapters.md) decision 1).
- A project's Resources, Values and list nodes live in exactly one data graph, derived only by
  `ProjectService.projectDataNamedGraphV2`. Graph-scoped text lookups rely on it
  ([ADR-0012](../../adr/0012-graph-scoped-lucene-text-lookups.md)): a Resource, Value or list node stored
  in any other graph is invisible to a lookup scoped to its project.
- Resources & Values is the sole reader and writer of the permission-set graph
  (`http://www.knora.org/data/permissionsets`); the permissions graph of DOAPs and administrative
  permissions belongs to Identity & Access.
- It implements the `InstanceUsage` port that Data Model declares, as an adapter next to its own
  data.
- It implements the `ResourceSearch` port that Search declares. The SPARQL generation and result
  assembly for Gravsearch and full-text search live behind that adapter, because they encode how a
  Resource and its Values are stored as triples.

## Language

**Resource**:
An instance of a Data Model Class, and the aggregate root and consistency scope for its Values.
_Avoid_: Record, generic entity

**Value**:
A versioned entity holding one Property Value inside a Resource, with no independent lifecycle.
_Avoid_: Standalone field

**File Value**:
A Value representing an Asset through metadata and an internal filename.
_Avoid_: Asset bytes

**Standoff markup**:
The instance face of rich text: tags attached to a Text Value.
_Avoid_: Standoff definition

**Object-access permission**:
Fine-grained access carried by a Resource or Value and evaluated against a Permission profile.
_Avoid_: Scope, administrative permission

**Permission set**:
One combination of Object-access permission grants, stored once and linked from every Resource and Value
that has exactly those grants. It is immutable and named by the hash of its grants; changing an object's
permissions links it to another set.
_Avoid_: Permission profile, DOAP

**Principal**:
Who a Permission set grants a level to: a built-in or custom group, or the system user. Not the caller.
_Avoid_: User, caller, identity

**Access request**:
What a Resource or Value write asks the object-access gate (`slice/resources/access/ObjectAccess`) for: one
case per kind of write (create, update, change rights, delete, erase or reorder a Value; create, update or
delete a Resource), naming the Resource and, where it applies, the Property and Value. The case fixes the
Object-access permission level the gate requires.
_Avoid_: Permission check, command

**Grant**:
The gate's proof that it decided an Access request for one caller: the caller, the Project, and the target,
the caller's view of the Resource with Values hidden from the caller left out. A write takes what it writes
from the Grant, and the Grant is valid only inside the write it was handed to, under the Resource's write
lock.
_Avoid_: Token, permission, ProjectAdminGrant (the proof of the project-admin role, a separate thing)

**Prequery / main query**:
The two-phase internal query process behind the **ResourceSearch port** that first identifies paged
Resource IRIs and then retrieves complete Resources.
_Avoid_: Two public searches

## Relationships

- A **Resource** is an instance of a **Class** and contains **Values**; each **Value** belongs to
  exactly one **Resource**.
- A **Resource** is owned by exactly one **Project** and conforms to that Project's **Data Model**.
- A **File Value** references an **Asset** but does not contain its bytes.
- **Standoff markup** attaches to a Text **Value** and uses the **Standoff classes and mappings**
  defined by **Data Model**.
- An **Object-access permission** on a **Resource** or **Value** is evaluated against a
  **Permission profile** from **Identity & Access** using the shared **Permission policy**.
- Every **Resource** and **Value** write states an **Access request** and runs only with the
  **Grant** the gate answers it with; the gate decides visibility before the level, so a write
  never answers about an object the caller cannot see.
- **Resources & Values** implements the **InstanceUsage** port for **Data Model**, so the
  compile-time edge runs from Resources & Values to Data Model and the graph stays acyclic.
- **Resources & Values** implements the **ResourceSearch port** for **Search**, so the compile-time
  edge runs from Resources & Values to Search.
- **Search** returns **Resources**.

## Example dialogue

> **Dev:** "Can I update a **Value** without going through its **Resource**?"
>
> **Domain expert:** "No. The **Resource** is the aggregate root and the consistency scope. A Value
> has no independent lifecycle."
>
> **Dev:** "What about a **File Value**? The bytes live in **Sipi**."
>
> **Domain expert:** "The File Value is still a Value here. It references an **Asset**; it does not
> hand the Resource to the Assets context."

## Flagged ambiguities

- "Standoff" named both definitions and instance markup. Resolved: **Standoff markup** belongs here,
  **Standoff class / mapping** belongs to Data Model.
- A **File Value** and an **Asset** were used interchangeably. Resolved: the File Value is a Value in
  this context; the Asset and its bytes belong to Assets.
- The responder split suggested several contexts. Resolved: Resources & Values is one context with
  **Resource** as aggregate root.
