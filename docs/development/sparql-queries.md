---
name: sparqlbuilder
description: "Write SPARQL and Gravsearch queries in Scala with the in-house sparql\"...\" interpolator (modules/sparql-builder). Triggers on: sparqlbuilder, sparql interpolator, scala sparql, build sparql query, gravsearch."
---

# SPARQL and Gravsearch Queries in Scala

## The rule: every query uses the `sparql"..."` interpolator

All SPARQL generation uses the in-house interpolated-template library in
`modules/sparql-builder/` (package `org.knora.sparqlbuilder`): whole queries as
`sparql"""|..."""` templates with typed holes (typed IRIs, `Iri`, `Variable`, `Literal`), dynamic
structure composed as `Fragment` values.

```scala
import org.knora.sparqlbuilder.*

def build(project: ProjectIri, includeDeleted: Boolean): String =
  sparql"""|SELECT ?resource
           |WHERE {
           |  ?resource <http://www.knora.org/ontology/knora-base#attachedToProject> $project .
           |  ${sparql"?resource <http://www.knora.org/ontology/knora-base#isDeleted> false .".unless(includeDeleted)}
           |}""".render
```

- API guide and safety model:
  [modules/sparql-builder/README.md](https://github.com/dasch-swiss/dsp-api/blob/main/modules/sparql-builder/README.md)
- Why: [docs/development/sparql-builder.md](sparql-builder.md)
- Never build SPARQL with plain `s"..."` string interpolation. Untrusted values enter
  queries only through the typed holes; `Fragment.raw` is the audited escape hatch.
- Keep fixed variables, predicates, and syntax in the template. Interpolate only dynamic
  values and dynamic structure. Multiline templates require a `|` margin on every line;
  standalone nested fragments inherit their interpolation site's indentation, and empty
  standalone fragments remove their complete line.

RDF4J SparqlBuilder is not a dependency of `modules/webapi`. RDF4J is still used there for the Gravsearch
parser and for its model and vocabulary classes (`org.eclipse.rdf4j.model.*`).

## Keep the query readable: one explicit template per query

A reader should be able to read the whole query, top to bottom, inside a single
`sparql"""|..."""` literal. Every piece of SPARQL text of a query lives in that one template:

- **One template per query.** The only things prepared outside it are typed values: a typed IRI, `Iri`,
  `Variable`, `Literal`, an `Option[Iri]`, a `List[Literal]`. No local `val`/`def` that returns a
  `Fragment`, no shared `prefixes` fragment, no helper that renders a sub-segment of the query.
- **Write `PREFIX` declarations literally in every template.**
- **Dynamic structure is a closure inside the hole.** An optional block is
  `${maybeX.whenSome(x => sparql"...")}`, a repeated block is
  `${literals.map(l => sparql"$subject $pred $l .").joinLines}`, a flag-dependent line is
  `${sparql"...".when(flag)}`, and these nest:
  `${linkProp.whenSome(lp => literals.map(l => sparql"$lp $pred $l .").joinLines)}`. The closure
  may span several lines; scalafmt de-indents it out of the `|` margin block, and that is fine.
  Do not restructure a hole to fit on one line.
- **Do not duplicate a template to avoid a hole.** Two complete templates selected by `match` are
  only justified when the query backbone differs (a different query form, or a different grouping
  that a performance-pinned query depends on), not when a few optional lines differ.
- **Name a part instead of commenting it.** When a part of the query would need a comment to be understood, or when the
  triples depend on the runtime type of the input (about twenty value types), let a private function return that part
  as a `Fragment`, with a name that says what it adds (`standoffTriples`, `fileTriples`, `linkPreconditions`). The
  backbone stays in one template. See `InsertValueQueryBuilder` and `ResourcesRepoLive`.
- **One statement where one statement will do.** If the previous builder emitted several `;`-joined
  statements only because it could not express one `DELETE ... INSERT ... WHERE`, write one, and
  prove the equivalence with a data-level test (run the old and the new update on the same Jena
  dataset and compare). Keep several statements when they are genuinely different migrations.

Bad — the query is spread over a shared prefix val, a pulled-out helper and a duplicated template:

```scala
private val prefixes = sparql"""|PREFIX owl: <http://www.w3.org/2002/07/owl#>
                                |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>"""

def newValueTriples(subject: Iri): Fragment =
  newValues.map(v => sparql"$subject rdfs:comment ${Literal.langString(v.value, v.language.value)} .").joinLines

val query = maybeLinkProp match {
  case Some(lp) => sparql"""|$prefixes
                            |INSERT { GRAPH $ontology { ${newValueTriples(property)} ${newValueTriples(lp)} } }
                            |WHERE { ... }"""
  case None     => sparql"""|$prefixes
                            |INSERT { GRAPH $ontology { ${newValueTriples(property)} } }
                            |WHERE { ... }"""
}
```

Good — the same query as one template; only values are prepared outside, the optional part is a
closure in its hole:

```scala
val newLiterals = newValues.map(v => Literal.langString(v.value, v.language.value))

val query = sparql"""|PREFIX owl: <http://www.w3.org/2002/07/owl#>
                    |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
                    |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                    |
                    |INSERT {
                    |  GRAPH $ontology {
                    |    ${newLiterals.map(l => sparql"$property rdfs:comment $l .").joinLines}
                    |    ${maybeLinkProp.whenSome(lp => newLiterals.map(l => sparql"$lp rdfs:comment $l .").joinLines)}
                    |  }
                    |}
                    |WHERE {
                    |  $ontology a owl:Ontology ;
                    |    knora-base:lastModificationDate $previousDate .
                    |}"""
```

See `ChangePropertyGuiElementQuery` and `ChangePropertyLabelsOrCommentsQuery` for live examples.

## Put a typed IRI into a query as it is

`ResourceIri`, `ProjectIri`, `ClassIri`, `PropertyRef`, `ExternalIri`, `DataIri` and the other typed IRIs go into a hole
without a conversion:

```scala
// BAD
sparql"${Iri.unsafeFrom(resourceIri.value)} a ${Iri.unsafeFrom(classIri.value)} ."

// GOOD
sparql"$resourceIri a $classIri ."
```

They can because they extend `ValidIri` of `modules/sparql-builder`. That is a promise: **a type may extend `ValidIri` only if
nothing can make one whose value `Iri.from` refuses.** So its constructor is private, or takes only parts that were
validated themselves, and no value is empty or holds whitespace, a control character or one of ``< > " { } | ^ ` \``.
Add a new type to `TypedIriInSparqlSpec`, which tries each of these characters at every position. If a type breaks the promise, the template throws; it never renders the value.

These do not extend it, and do not compile in a hole:

- `String`, and parts of an IRI such as `EntityName`.
- `InternalIri`, which checks nothing. Where a query still gets one, or a constant from `OntologyConstants`, write
  `Iri.unsafeFrom(...)`. A value from a request goes through the typed IRI or `Iri.from`.
- `ApiIri`, the written form of a definition in an API schema: the triplestore does not know it
  ([ADR-0018](../adr/0018-definition-iris.md)). The one place for it is a [Gravsearch query](#gravsearch-queries).

A helper that takes any typed IRI has a parameter of type `ValidIri`, which `Iri` extends too.

## Update a named graph

`WITH <graph>` sets the default graph for DELETE, INSERT **and** WHERE. An explicit `GRAPH <graph> { … }` in DELETE and
INSERT only wraps those two clauses: the WHERE clause then has no default graph.

**Why this matters for updates:** an ungraphed WHERE matches the dataset default graph. On a
store **without** a union default graph — e.g. the in-memory triplestore used in tests — that
default graph is empty, so the WHERE matches nothing and the whole update **silently no-ops**.
Deployed Fuseki enables the union default graph, so it would work there, but at
the cost of scanning the union of all graphs. Prefer `WITH` for single-graph
updates: it is correct regardless of the union-default-graph setting.

**Invariant:** `WITH` is correct only while every WHERE pattern matches triples in that one data
graph (the resource's own `rdf:type`, `lastModificationDate`, values, …). A pattern that needs
another graph — e.g. an ontology class or cardinality check — will not match under `WITH` and
requires `USING <data> USING <ontology>` or explicit `GRAPH {}` blocks. State this invariant in
a comment when you rely on it (see `ChangeResourceAuthorshipQuery` / `ChangeResourceMetadataQuery`).

## Pattern Order and Query Performance

Deployed Fuseki runs TDB2 with the union default graph enabled and **no `stats.opt`** — the BGP
optimizer uses the fixed variable-counting heuristic, and `OPTIONAL` blocks are left-joins
evaluated in document order. Written pattern order is load-bearing: the store largely executes
the query in the shape you emit.

For Gravsearch prequeries, this is not the pattern order the transformer code writes: a single
connectivity-aware pass, `PrequeryPatternOrdering`, reorders every prequery WHERE block at one
seam, `QueryTraverser.transformSelectToSelect`. So a change to the pass or its tiers shows up as
a golden-file diff in `GravsearchToPrequeryTransformerE2ESpec` and
`GravsearchToCountPrequeryTransformerE2ESpec`; `just test-gravsearch-prequery` runs both halves.
See "Query Optimisation by Connectivity-Aware Pattern Ordering" in
`docs/05-internals/design/api-v2/gravsearch.md` for the ordering rules.

### Selective patterns first — always before OPTIONALs

Place the most selective pattern (a bound IRI, a literal lookup such as a shortcode) **first**
in a group, before required-property triples and especially before any `OPTIONAL` block. A
restriction placed *after* the OPTIONALs makes the store evaluate every left-join for **every
entity of the class** — with multi-valued properties multiplying rows per entity — before the
restriction throws all but one away.

This is not theoretical: the project-by-shortcode lookup on the SIPI tile-permission hot path
had its `projectShortcode` restriction after the OPTIONALs; adding three more OPTIONALs
(DEV-6661) took it from ~150ms to ~700ms on prod. With the restriction first, the same query
runs in single-digit milliseconds (DEV-6796).

### Flat groups, not nested ones

A nested `{ … }` group is its own scope: the OPTIONALs inside it are evaluated without the bindings of the patterns
around it. Write the leading pattern into the **same** group as the OPTIONALs that depend on it.

### Every OPTIONAL multiplies

Each `OPTIONAL` on a multi-valued property multiplies intermediate rows per subject
(descriptions × keywords × licenses × …), so cost grows superlinearly with OPTIONAL count.
When the consumer reads an `RdfModel` anyway (as `RdfEntityMapper.toEntity` does), prefer
fetching the whole subject — `?s ?p ?o` once the subject is bound — over enumerating
properties in OPTIONALs: over-fetching a few triples of one subject is far cheaper than
left-joins, and future property additions cannot regress the plan (DEV-6798).

### Anchor property paths

An unanchored `*` path is a cartesian join.
`*` / `+` paths are evaluated by a non-indexed traversal, and a path pattern
splits the BGP — the optimizer never reorders across it. If neither path variable is bound by
the patterns *before* it, the path cross-joins everything matched so far against the whole
closure. Both directions of this were measured in the DEV-6803 audit:

- `GetAllResourcesInProjectPrequery` placed `?resourceType rdfs:subClassOf* knora-base:Resource`
  (both ends unbound at that point) between its anchored patterns: **>60s** (Fuseki-cancelled)
  on a large project, ~2.8s with the path moved after the `rdf:type` binding, ~0.4s with the
  redundant closure dropped.
- `FileValuePermissionsQuery` anchors its `previousValue*` path with a seemingly redundant
  `{ ?fileValue ?objPred ?objObj . FILTER(?objPred != kb:previousValue) }` group: removing that
  "cleanup candidate" takes the per-tile query from ~19ms to **~15s**.

Corollary: an odd-looking pattern sitting next to a property path is probably load-bearing.
Don't remove it without checking the plan — and make sure the golden spec pins it.

Second corollary: *simplifying* an anchored path can also cost you. Because a path pins
evaluation to document order while a plain triple pattern is reorderable, replacing one with the
other hands the optimizer a choice it may get wrong. Measured (DEV-6833): swapping an anchored
`subClassOf*` walk to `knora-base:Resource` for a single-hop `subClassOf` pattern went from
**8.6s to 73.6s** — Fuseki enumerated the subclasses and scanned `?resource a ?rc` for each
instead of probing per row. (That particular rewrite was also wrong, since the closure is not
materialized — but it was 8.6× slower regardless.) Benchmark a simplification in place, using the
query as generated, before believing it. See
[`fuseki-query-execution.md` Fact 11](fuseki-query-execution.md).

### Incoming-reference keep-set is IRI shape, not `¬LinkValue`

`?s ?p <bound>` (“what points at me”) needs a subquery barrier so `isDeleted false` cannot
win the bound-term heuristic — see
[`fuseki-query-execution.md` Fact 1 corollary](fuseki-query-execution.md).
Do **not** then replace `rdfs:subClassOf* knora-base:Resource` with
`FILTER NOT EXISTS { ?s a knora-base:LinkValue }` and call it equivalent.

`Resource` and `Value` are sibling trees. A live `RegionPreviewValue` (`isRegionPreviewOf`)
is not a `LinkValue`, sits in object position on branch 1, and is a value IRI. Dropping the
class path without an IRI-shape filter leaks that value into `?other`; `ResourceIri.from`
fails and `GET /v2/resources/candelete` looks “protected” for the wrong reason.
`IsResourceInUseQuery` keeps `ResourceIri.SparqlRegexPattern`. Identity-check any rewrite
against a **live region preview**, not only `hasLinkTo` hubs. Stage preview instances are
not durable (they disappear on the next prod mirror); the anything-project IT is.

See the Fact 3 corollary in the engine-facts doc for the class table and the 2026-09-04
stage check.

### Negation: `FILTER NOT EXISTS`, not `MINUS`, for per-row guards

`MINUS` evaluates its right side *without* bindings from the left, so an un-scoped
`MINUS { ?x knora-base:isDeleted true }` materializes the deleted-set of the whole union graph
before subtracting. `FILTER NOT EXISTS` is checked per candidate row instead. Measured
(DEV-6803): `CountPropertyUsedWithClassQuery` went from **27s** (over its own 20s timeout) to
~200ms by swapping `MINUS` for `FILTER NOT EXISTS` and GRAPH-scoping — either change alone
rescues it.

### Keep a filter on an unbound variable out of the pattern

Without statistics, Fuseki orders the patterns of a group by fixed weights (see Fact 1 in
[the engine facts](fuseki-query-execution.md)).
A pattern with a constant object, such as `?value knora-base:isDeleted false` or `?resource a <Class>`, runs before
a pattern with one bound term, such as `?resource ?prop ?value`. If its variable is not yet bound, it reads every
subject with that object; in the union default graph that is the whole store. Use one of these fixes:

- Bind the value to a variable (`?value knora-base:isDeleted ?deleted`) and filter it after the pattern that binds
  it (`FILTER (?deleted = false)`; Jena does not substitute a boolean into the pattern).
- Put a sub-select barrier *after* the pattern that binds the variable, and the constant-object patterns after the
  barrier. A nested `{ … }` group is not a barrier: Jena merges it into the surrounding BGP.
- Make the constant-object pattern the one intended driver, inside the project's data graph (see
  § Scope a project-wide aggregation to the project's data graph).

Measured on stage (DEV-7390): a GRAPH-scoped value count that also had `?resource knora-base:isDeleted false` timed
out at 120 s; with `?resource knora-base:isDeleted ?resDeleted` and a filter after the grouping it took 27.9 s.

### Wrap a literal `IN` list in `STR()`

Jena expands `FILTER (?p IN ("a", "b"))` over plain string literals into a disjunction and then into a `UNION` with
each literal substituted into the triple pattern. `?value knora-base:hasPermissions "a"` then has two bound terms
and reads every object with that literal. `FILTER (STR(?p) IN ("a", "b"))` compares a function result, not a
variable, so the rewrite does not apply. Use it when the rows are already bound, for example by
`VALUES ?resource { … }`.

When the literals are meant to select the rows, put them in `VALUES ?p { "a" "b" }` inside the project's data graph
instead: there the substituted pattern reads only the project's objects with that literal. Measured on stage
(DEV-7390): a view-restrictions drill-down page of the largest project took 8.7 s with `STR()` over the class's
values and 0.55 s driven by the literal, with identical rows.

### Scope a project-wide aggregation to the project's data graph

`LIMIT`/`OFFSET` on a grouped or aggregated result does not bound the query time: every page must scan and
aggregate the whole input before it returns one row. To keep a growing aggregation under a timeout, first scope
the scan to the project's data graph (`GRAPH <projectDataGraph> { … }`, the graph
`ProjectService.projectDataNamedGraphV2` derives), and let one constant-object pattern drive the scan. Measured on stage (DEV-7390):
one such query counted the 1.67 M values of the largest project in 27.9 s; the same counts took 53.9 s in one
resource-driven query with `attachedToProject`, and 64.1 s summed over per-class batches of 2000 resource IRIs.

Batch only if the scoped query is still over the timeout. Then partition by a key that needs no listing query, such
as the permission literal (`VALUES ?permissions { … }`), or batch resources inside the graph. Keep each batch's
form-encoded request body under Jetty's 200,000-byte default form limit (about 60 bytes for each IRI).

### GRAPH-scope scans, not lookups

With the union default graph, *selective* bound-term lookups (a bound IRI, a literal such as a
shortcode) cost the same with or without a `GRAPH` clause — TDB2's quad indexes probe across
graphs. Don't add `GRAPH` to point lookups for performance, and don't expect it to fix a shape
problem. What does need scoping when the graph is known: *scans* — class extents
(`?s a <class>`), unbound-predicate patterns, `MINUS` right sides, aggregation inputs
(measured 55× on the count query above).

Corollary: `GRAPH <projectDataGraph>` **replaces** `?s knora-base:attachedToProject <p>` — the
project data graph *is* the project, so once a pattern is graph-scoped the membership triple is
a redundant join, not a belt-and-braces check. Measured (DEV-6827): dropping it from the
class-browsing prequery, together with its no-op `DISTINCT`, took the largest class in the
store from 1.66s to 310ms per page (5.4×) with byte-identical results. The one exception is a GRAPH-scoped
Gravsearch Lucene lookup: it keeps the main resource's `attachedToProject`, because the main resource need not be
the lookup's anchor (`docs/adr/0012-graph-scoped-lucene-text-lookups.md`).

For a project-wide read, scope to the project's data graph (see § Scope a project-wide aggregation to the project's
data graph).

### Don't inline large closures as `VALUES`

Replacing a `subClassOf*`-style path with an app-side-expanded `VALUES` list (e.g. from the
ontology cache) helps only when the closure is **small**. Measured (DEV-6803): inlining the
`hasValue` subproperty closure (3,107 IRIs — even the 591-class `Resource` closure) into the
fulltext search prequery took it from 2.1s to **>60s**: the engine joins the whole `VALUES`
table against a large intermediate instead of walking the path from bound terms. Rule of
thumb: `VALUES` for small closures that anchor a scan (the `FindResourcesService` pattern);
anchored property paths otherwise.

### Drop provably redundant `DISTINCT`

`DISTINCT` costs a hash-dedup over every row × every projected variable. It is a **no-op** when
the pattern structure cannot produce duplicates — one `rdf:type` triple per subject joined with
single-valued required properties — and it is *always* a no-op on top of `GROUP BY` over the
same variable. Verify cheaply before removing: run both forms and byte-compare the output
(`Accept: text/csv`, then diff/checksum) — that is how DEV-6821/DEV-6827 proved their
`DISTINCT`s dead (identical byte counts on a 221k-row result).

### Min/max per subject: `GROUP BY` + aggregate, not a `FILTER NOT EXISTS` anti-join

"The value for which no smaller value exists" written as a nested `FILTER NOT EXISTS` with a
`<` comparison is O(k²) probes per subject (k = values per property) and is evaluated for the
whole extent under `ORDER BY`. `GROUP BY ?s` + `ORDER BY ASC(MIN(?lit))` computes the same
minimum in one pass. Measured (DEV-6827): 315ms → 141ms on a single-valued property; the gap
widens with multi-valued ones. Semantics differ on duplicates (the anti-join form can emit a
row per tied minimum; `GROUP BY` emits one) — pin the intended behavior in the golden spec.

### Slow query ≠ slow plan: split compute from transfer before rewriting

Before rewriting a "slow" query, wrap its WHERE clause in `SELECT (COUNT(*) AS ?c)` and time
that: it forces full evaluation but returns one row, isolating plan cost from
serialization/transfer/parse cost. Measured (DEV-6821): the `/v2/metadata` query "took 26s" on
a 221k-resource project, but compute was 5–7s — the rest was shipping 118MB of SPARQL-JSON.
No WHERE-clause rewrite can fix a result-size problem; the levers there are projection width,
row count (paging), response format (CSV ≈ 3× smaller than SPARQL-JSON), and compression.

### Shape-changing inputs are query changes

Anything that feeds a query builder shapes its output — adding a property to
`AbstractEntityRepo.entityProperties` adds an `OPTIONAL` to every generated entity query.
Review such changes as query changes: look at the pinned/golden query diff and consider the
plan, not just the mapping code. A builder on a hot path without a pinned or golden spec is a
blind spot — add one (see [Testing Query Builders](#testing-query-builders)).

## Integrating with TriplestoreService

Render the template and wrap it in the appropriate `TriplestoreService.Queries` type:

```scala
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.*

val ask: Ask             = Ask(sparql"...".render)
val select: Select       = Select(sparql"...".render)
val construct: Construct = Construct(sparql"...".render)
val update: Update       = Update(sparql"...".render)

// Gravsearch variants with extended timeout
val gs: Select    = Select.gravsearch(queryString)
val gc: Construct = Construct.gravsearch(queryString)

triplestore.query(select)    // Task[SparqlSelectResult]
triplestore.query(construct) // Task[SparqlConstructResponse]
triplestore.query(update)    // Task[Unit]
triplestore.query(ask)       // Task[Boolean]
```

## ZIO Effect Wrapping and Validation

A query builder that can reject its input or needs a timestamp or UUID returns a ZIO effect. Use ZIO's `Clock` and
`Random`, so that tests can control the values:

```scala
def build(...): IO[SparqlGenerationException, (UUID, Update)] =
  for {
    _            <- ZIO.fail(SparqlGenerationException("directLinkExists must be false")).when(linkUpdate.directLinkExists)
    newValueUuid <- Random.nextUUID
    currentTime  <- Clock.instant
  } yield (newValueUuid, Update(sparql"...".render))
```

## Patterns to Follow

1. **One query builder object per file** — keep query construction in dedicated `*Query.scala` objects
2. **Anchor property paths** such as `rdfs:subClassOf*`: a path variable must be bound by the patterns before it (see
   [Anchor property paths](#anchor-property-paths))
3. **Order patterns by selectivity** — the most selective pattern first, always before `OPTIONAL`
   blocks and within the same flat group (see
   [Pattern Order and Query Performance](#pattern-order-and-query-performance))

## Gravsearch Queries

Gravsearch queries are CONSTRUCT queries parsed by the Gravsearch engine, not sent directly
to the triplestore. They differ from standard SPARQL in three ways:

1. **BIND for the main resource** — the main resource must be a `?variable` assigned with
   `BIND(<iri> AS ?resource)`, not an IRI used directly in triple patterns.
2. **`knora-api:isMainResource true`** — the CONSTRUCT clause must mark the main resource
   with this triple.
3. **API v2 complex schema IRIs** — use `knora-api:` namespace and complex-schema property
   IRIs (written by `DefinitionIriConverter`), not internal-schema IRIs.

IRIs like `ResourceIri`, `ProjectIri`, `UserIri`, and `ValueIri` have no schema
representation and can be used as they are. Ontology, class, and property
IRIs **must** be written in the complex schema. The result is not a `ValidIri`, so this is the place for `Iri.unsafeFrom`.

```scala
object MyGravsearchQuery {

  def build(resourceIri: ResourceIri, propertyIri: PropertyIri, converter: DefinitionIriConverter): String = {
    val property = Iri.unsafeFrom(converter.write(propertyIri, ApiV2Complex).value)

    sparql"""|PREFIX knora-api: <http://api.knora.org/ontology/knora-api/v2#>
             |
             |CONSTRUCT {
             |  ?resource knora-api:isMainResource true .
             |  ?resource $property ?value .
             |} WHERE {
             |  BIND($resourceIri AS ?resource)
             |  ?resource a knora-api:Resource .
             |  OPTIONAL { ?resource $property ?value . }
             |}""".render
  }
}
```

See the [Gravsearch API documentation](../03-endpoints/api-v2/query-language.md) and the
[Gravsearch design documentation](../05-internals/design/api-v2/gravsearch.md) for full
details on the query language and its internals.

## Repeated Properties Have No Order

Repeated datatype triples (`<s> <p> "a", "b", "c"`) are a **set** — SPARQL result order is not
guaranteed, and an independent read may return the values in any order, even if the store happens
to preserve insertion order most of the time.

Consequences:

- **If result order matters, order in the query.** Use `ORDER BY` in the SPARQL query — sorting
  an already-fetched result set in application code does not compose with paging (`LIMIT` /
  `OFFSET` operate on the query's order, not on what the client sorts afterwards).
- **Small repeated-literal lists on an entity are sorted at the read boundary** so round-trips
  are deterministic and the PUT response agrees with a later GET. Precedent: `keywords` and
  `defaultDataAuthorship` in `KnoraProjectRepoLive.toEntity` (both `.sortBy(_.value)`). This is
  for stable representation of small value sets — not a substitute for `ORDER BY` on result sets.
- **Don't assert insertion order in tests.** Fixtures and assertions use the sorted order (or
  sets). A test that asserts write order passes only by luck.
- **Unordered triples cannot carry meaning through order.** If order is semantically relevant
  (e.g. first author), repeated literals are the wrong representation — that needs an explicit
  design (an ordering value or an encoded list), not a convention.

## Testing Query Builders

**Prefer golden tests as the default for query builders.** Snapshotting the full
generated query keeps the entire SPARQL visible and reviewable in one file, verifies
*clause placement* (a triple is in DELETE vs INSERT vs WHERE) rather than mere substring
presence, and stays readable as queries grow.

**Avoid scattered `q.contains("...")` / `!q.contains("...")` substring assertions.** They
are simultaneously brittle (they depend on exact serialization — spacing, escaping) and
weak (they do not verify where a triple appears, so a query can be structurally wrong and
still pass). Asserting the *absence* of a keyword (e.g. `!q.contains("GRAPH")`) is
especially fragile. Use a golden snapshot instead — a regression shows up as an obvious
diff in the golden file.

### Golden tests (preferred)

Extend the spec with `GoldenTest` and snapshot the generated SPARQL. The golden file is
written to the resources mirror of the spec's package
(`src/test/scala/.../FooSpec.scala` → `src/test/resources/.../FooSpec__<suffix>.txt`).
To create or update goldens, set `rewrite = true` on a call or `override val rewriteAll =
true` on the spec, run once, then turn it off again; review the resulting diff. For the
`GOLDEN_REWRITE` environment variable, which modules honour it, and the placeholder rule
for new golden files, see `code-conventions.md` § Golden snapshot tests.

```scala
@RunWith(classOf[DspZTestJUnitRunner])
class CreateLinkQuerySpec extends ZIOSpecDefault with GoldenTest {
  test("should produce correct INSERT query") {
    for {
      query <- CreateLinkQuery.build(project, resourceIri, linkUpdate, uuid, instant, None)
      result = replaceUuidPatterns(query.sparql) // normalise nondeterministic output (e.g. UUIDs)
    } yield assertGolden(result, "createLink__basic")
  }
}
```

Golden comparison is exact-text, so the builder output must be deterministic; normalise
any nondeterministic parts (random UUIDs, timestamps) before snapshotting, as
`replaceUuidPatterns` does above. Triple *order* is captured verbatim — fine for a
deterministic builder.

### Direct string comparison

For a trivial one-off query where an inline expectation reads better than a separate file:

```scala
test("should produce correct DELETE query") {
  val actual = DeleteListNodeCommentsQuery.build(nodeIri, project).sparql
  assertTrue(actual == """PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
                         |DELETE { ... }
                         |WHERE { ... }""".stripMargin)
}
```

### Apache Jena parsing for structural validation

When you need a *semantic*, order-insensitive check rather than an exact snapshot — for
example asserting that two `INSERT DATA` updates insert the same quads in any order — parse the
generated SPARQL with Apache Jena and compare or inspect the parsed structure (see
`ResourcesRepoLiveSpec.assertUpdateQueriesEqual`, which compares the inserted quads as sets):

```scala
import org.apache.jena.update.UpdateFactory

test("should produce a valid SPARQL update") {
  for {
    query <- CreateLinkQuery.build(...)
  } yield {
    val parsed = UpdateFactory.create(query.sparql)
    assertTrue(parsed.getOperations.size() == 1)
  }
}
```
