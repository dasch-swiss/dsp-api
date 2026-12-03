---
title: "Permission sets: object permissions the triplestore can check"
date: 2026-11-23
author: "Raitis Veinbahs"
status: draft
repositories: []
linear: DEV-8030
linear_project: Permissions rehaul
---

# Permission sets: object permissions the triplestore can check

## Problem

Every resource and value stores its permissions as one string literal in `knora-base:hasPermissions`, for
example `CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser`.
SPARQL cannot evaluate that string, so dsp-api checks permissions in Scala after the query has returned
(`PermissionUtilADM.getUserPermissionADM`). Everything computed inside the query ignores permissions:

- Counts are unfiltered: Gravsearch, full-text search, search by label, v3 `resourcesPerOntology`,
  `/v2/resources/info`.
- Pages are cut before filtering, so a page can come back short or empty while more results exist: Gravsearch,
  full-text search, search by label, resources by class, the graph route, the v3 export.
- A visible resource can be returned when it matched only through a value the user cannot see (inferred from
  `MainQueryResultProcessor`, not yet tested).

The fix for the counts is tracked as DEV-7718; the authorization-policy migration deferred it to this work.

## Decisions

### D1 — Object permissions become permission sets

A permission set is a node that holds one combination of grants. Every resource and value links to exactly
one set; a set is shared by every object with the same grants (objects : sets is n:1).

```turtle
<http://rdfh.ch/permissionsets/v1/7f3a…>         # IRI = SHA-256 of the canonical grants
    a kb:PermissionSet ;
    kb:grantsChangeRights      ka:Creator ;
    kb:grantsModify            ka:ProjectMember ;
    kb:grantsView              ka:KnownUser ;
    kb:grantsViewRestricted    ka:UnknownUser .

<resource> kb:hasPermissionSet <http://rdfh.ch/permissionsets/v1/7f3a…> .
```

- Sets live in their own graph, `http://www.knora.org/data/permissionsets`, owned by Resources & Values. They
  are shared across projects, so no project's data graph can hold them. They are object permissions, which
  ADR-0013 keeps with the owning domain, and ADR-0011 makes each context the sole reader and writer of its
  graphs; the permissions graph (DOAPs, administrative permissions) belongs to Identity & Access.
- Sets are immutable and named by the SHA-256 of their canonical grants. Writing an object inserts its set
  (idempotent if the set exists) and the link. The app keeps no registry or cache of sets.
- Changing an object's permissions points it at another set; other objects are unaffected.
- Sets no object links to are harmless and can be swept up later.
- Rejected: one grant triple per object, principal and level. It reads more directly but adds about 39 M
  triples net on dev (+28 %); sets stay size-neutral (one link replaces one literal).

The read filter checks one hop inside the triplestore, per object, as a `FILTER EXISTS` next to the object's
project (`?proj`, bound by the query):

```sparql
FILTER EXISTS {
  ?obj kb:hasPermissionSet ?ps .
  VALUES ?lvl { kb:grantsViewRestricted kb:grantsView kb:grantsModify kb:grantsDelete kb:grantsChangeRights }
  { ?ps ?lvl ?p .
    VALUES (?proj ?p) {
      (UNDEF ka:UnknownUser) (UNDEF ka:KnownUser)          # UNDEF matches every project
      (<proj A> ka:ProjectMember) (<proj A> <group of A>)  # one row per group, with its project
    } }
  UNION { ?ps ?lvl ka:Creator . ?obj kb:attachedToUser <user> }
  UNION { <admin override, see D4> }
}
```

Membership groups count only in the object's own project, as in today's evaluator
(`groupsPerProject.get(entityProject)`): a member of project A must not match `ProjectMember` or a group of A on
an object of project B. The project is matched by joining on `?proj` inside `VALUES`; a `FILTER` comparing
it inside the inner group would see `?proj` unbound and never match. Values have no `attachedToProject`, so
`?proj` is their resource's; queries over values usually join the resource already. The filter must be a
`FILTER EXISTS`: as a plain join it ran 2–13 times slower in the prototype (see ^A2).

### D2 — Values keep their own permissions

5.4 % of values on dev (556 k) have a different read level from their resource, in both directions. Each value
links to its own set. Queries check the matching values as well as the resource, which also closes the
hidden-value match leak.

### D3 — Custom groups are principals inside sets

A custom group IRI takes the same position as a built-in group (`kb:grantsView <group>`). The user's custom
groups are added to the query's `VALUES`. Sets naming a custom group are in practice project-specific.
The user's groups come from the same `groupsPerProject` the evaluator uses today, so a group from another
project and inactive groups behave as they do now.

Removing custom groups is out of scope: 64 k objects are readable only through a custom group (mainly lhtt's
44 k resources, hidden from ordinary members) and 3.3 M objects grant write rights through one. Cleanup (12
unused groups, LIMC, lhtt, drawings-gods) is a later goal. Sets make the audit easy: `?ps ?lvl <group>` finds
every set using a group.

### D4 — Administrative permissions are a separate effort

Administrative permissions are per project and group, not per object. The read filter needs one thing from
them: the projects where the user has `ProjectAdminAllPermission` (CR on every object in the project), resolved
in Scala as today and passed in as a `VALUES` list on the object's project. Behaviour does not change.

Their refactor (dead tokens, the meaning of `ProjectAdminAll`, possibly project-level sets and DOAPs as default
sets) follows separately, backed by characterization tests that pin today's behaviour first. Attaching
sets to projects was considered and deferred: restricted create needs a class qualifier, administrative
permissions use "first level wins" rather than "highest wins", and their vocabulary is not the object levels.

### D5 — Sets are written alongside the literal at first

Every object keeps its `knora-base:hasPermissions` literal; the set link is added next to it. Both are produced
from one domain value in one write, so they cannot drift apart. This allows:

- moving readers to sets one at a time, with the literal as fallback and rollback path;
- checking consistency with a query: an object whose literal does not hash to its linked set is a bug;
- retiring the literal later as its own step, once nothing reads it.

### D6 — `PermissionSet` is a domain value; the code never edits sets in the store

`PermissionSet` is an immutable value: a map from level to the principals granted that level, as the literal
writes it. Code changes a permission by building a new value from an old one, never by editing a set node:

```scala
final case class PermissionSet private (grants: Map[ObjectAccess, Set[Principal]]):  // at least one grant
  def withGrant(p: Principal, l: ObjectAccess): PermissionSet  // returns a new, normalized set
  def without(p: Principal): Either[String, PermissionSet]     // fails if no grant would remain
  def canonical: String                                         // stable sort order, full IRIs
  def iri: PermissionSetIri                                     // SHA-256 of `canonical`
  def toLiteral: String                                         // the old string, during D5

object PermissionSet:
  def from(literal: String): Either[String, PermissionSet]
```

- A principal is a group IRI: built-in (including the `Creator` placeholder), or custom. The store and the
  canonical form treat it as an opaque IRI, so an existing non-group principal (`CR knora-admin:SystemUser` on
  standoff link values) is kept and simply never matches, as today: the evaluator only compares group IRIs, and
  the system user bypasses the check. Granting to individual users is not supported.
- A principal granted several levels keeps all of them (44 objects on dev grant ProjectAdmin every level).
  Under ^A5 only the highest one matters at check time, but storing level → principals loses nothing.
- Normalizing changes only the form (order, prefixes), never the grants. The migration keeps grants that have
  no effect at check time, such as `CR ProjectAdmin` and `CR SystemUser`, so no information is lost; dropping
  them, if ever, belongs to the administrative-permissions work (D4).
- DOAP resolution, explicit permissions on create, and permission updates all produce a `PermissionSet`.
- The repository writes the set's triples together with the object's link in one update (idempotent for the
  set). No lookup of existing sets is needed, because the IRI follows from the content.
- The canonical form is one line `<level code> <principal IRI>` per grant (e.g.
  `CR http://www.knora.org/ontology/knora-admin#Creator`), full IRIs, lines sorted, joined by `\n`. It mirrors
  the stored triples `<set> kb:grants<Level> <principal>`.
- The canonical form is a stable contract: changing it changes every set IRI. The IRI carries a version
  segment (e.g. `http://rdfh.ch/permissionsets/v1/<hash>`) so a future change can coexist with old sets.

### D7 — No garbage collection at first

A set becomes unreferenced only when its last object is re-pointed or removed. With about 60 sets on dev,
orphans cost nothing and do no harm, so the first version does not collect them. If needed later, a sweep is
one SPARQL update (delete every `kb:PermissionSet` that no `kb:hasPermissionSet` points to). It is safe while
writes run, because Fuseki serializes write transactions and a set is inserted in the same update as its first
link.

### D8 — The set link goes exactly where the literal goes

An object has a `kb:hasPermissionSet` link if and only if it has a `knora-base:hasPermissions` literal, and the
two always match. Writers move both together:

- A new value version takes the permissions and the old version loses them, as it loses the literal today
  (`InsertValueQueryBuilder` deletes the current version's `hasPermissions` together with its `valueHasUUID`).
  Past versions were stripped of the literal by `UpgradePluginPR1372`.
- Deleted resources and values keep both, as they keep the literal today.
- The migration creates a link for every existing literal, including the 8,667 old versions on dev that still
  carry one, and none where there is no literal.

## Findings

### Code

- One evaluator: `PermissionUtilADM.getUserPermissionADM`. Inputs per object: the literal, `attachedToUser`
  (Creator) and the project (values take their resource's project; they have no `attachedToProject`).
- Whatever UnknownUser is granted applies to every caller; RV counts as visible.
- `ProjectAdminAll` is resolved per user with precedence ProjectAdmin > custom groups > ProjectMember > KnownUser;
  a project can grant it to any group, so it is not the same as `ProjectAdmin` membership.
- Writers of `hasPermissions` (about 12): resource create, value create and new versions, value permission
  update (in place, no new version), resource metadata update, link create/change/delete, value delete, bulk
  JSON-LD import, project migration import (N-Quads verbatim, not normalized).
- Administrative permissions and DOAPs use the same predicate in the permissions graph with another syntax;
  changing the object predicate must keep them apart.
- Default permissions (DOAPs) are copied onto objects at creation; later DOAP changes do not reach existing
  objects.
- Only the current value version holds permissions; reading at a past version date uses the current version's
  permissions. Deleted objects keep theirs.
- Standoff link values always get `CR <SystemUser>|V UnknownUser`; SystemUser is a user, not a group.
- File access uses the file value's permissions, cached per (user, file) with a TTL and no invalidation.
- No test checks a count or a page for a user who cannot see some of the matches.
- ADR-0013 keeps object-level checks in the domain owning the object. The restrictions-count spec already
  filters in the store by grouping on the literal and selecting with `VALUES`.

### Data on dev (2026-11-24)

- 142.5 M triples; 11.78 M objects carry a permission literal: 1.43 M resources, 10.34 M values (2.92 M of
  them LinkValues).
- 76 distinct strings, 61 sets after normalizing order and prefixes (2026-12-01); the top 10 cover 88 % of objects.
- Read access: 85.7 % public, 13.7 % members only, 0.54 % only through a custom group, 0.02 % logged-in users,
  143 strictly private. 15.6 % of resources (in 19 of 67 projects) are hidden from anonymous users.
- No object gives a group a lower level than UnknownUser, or ProjectMember less than KnownUser.
- 24 custom groups, 12 unused; 75 of 258 DOAPs reference custom groups.
- All 40,869 deleted objects carry permissions; 8,667 of 494,504 old value versions do.
- Anomalies: roud-oeuvres gives KnownUser delete rights on 18.9 k objects; `CR ProjectAdmin` appears in 94 %
  of strings and changes nothing at check time.

## Assumptions

- ^A1 The ~60 distinct grant combinations on dev are representative of prod; the number of sets stays small.
  Checked on stage (a copy of prod, 2026-12-01): the same 61 sets as dev on 11.78 M objects.
- ^A2 The extra join hop to the set, plus the project lookup through the resource for values, does not make
  search queries noticeably slower. Prototype (2026-12-01): mssl and lhtt from dev (24.5 M triples, 2.1 M
  objects linked to sets) in a local Fuseki, filter as in D1. Text search and its pages, checking resource and
  value: +0–4 %. Counting a whole class: +10–65 % (139 k Verses 3.5 s → 4.8–5.8 s; 23 k lhtt finds 3.0 s →
  3.3–3.9 s). Results were correct for anonymous users, members, and members of another project. Still to
  confirm at full size (dev is 6 times larger, with 60 sets instead of 4).
- ^A3 Current read semantics are kept exactly, including UnknownUser's grant applying to every caller and RV
  counting as visible.
- ^A4 The user's custom groups and `ProjectAdminAll` projects are few enough to pass as `VALUES` lists.
- ^A5 Object permission levels form a chain, RV < V < M < D < CR, and each level includes every lower one: a
  principal's effective level is the highest it is granted. The read filter relies on this by accepting any
  level from RV upward.

## Open questions

- None. The roud-oeuvres grants are fixed separately with the project (DEV-8159); the migration keeps them.
