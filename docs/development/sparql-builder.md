# SPARQL Builder: Decision

The design record for `modules/sparql-builder/` — dsp-api's SPARQL generation library. For the day-to-day API guide see the
[module README](https://github.com/dasch-swiss/dsp-api/blob/main/modules/sparql-builder/README.md);
for the general query-writing rules see
[sparql-queries.md](sparql-queries.md).

## Decision

All SPARQL generation uses **one style**: whole queries as `sparql"""|..."""` interpolated
templates with typed holes (typed IRIs, `Iri`, `Variable`, `Literal`), dynamic structure composed as
`Fragment` values. `modules/webapi` does not depend on RDF4J SparqlBuilder.

## Why

This started as a design spike ([#4137](https://github.com/dasch-swiss/dsp-api/pull/4137))
against a codebase with three generation patterns: Twirl templates, RDF4J SparqlBuilder,
and raw string concatenation. While the spike sat, the Twirl migration (DEV-6231) completed
onto RDF4J SparqlBuilder — and reading the migrated files sharpened the case:

- **The comments are the real query.** Migrated files annotated nearly every builder line
  with the SPARQL it should produce (`// ?property rdfs:subPropertyOf* knora-base:hasValue .`).
  When the notation needs a parallel translation to be legible, the notation has failed — and
  comments silently drift from code.
- **Optionality is a staircase.** The RDF4J version of `InsertValueQueryBuilder` threaded
  five `match`/`foldLeft` steps to emit five optional patterns; the interpolator writes
  each as one fragment with a postfix `.when(...)`, `.unless(...)`, or `Option.whenSome`.

The Twirl→RDF4J migration traded readable-but-unsafe templates for safe-but-unreadable
builder code. The interpolated template (the Doobie/Skunk pattern) is the only point in
the design space that is both readable **and** safe:

| Criterion                | Interpolated template (chosen)    | RDF4J SparqlBuilder (replaced)         |
|--------------------------|-----------------------------------|----------------------------------------|
| Readability              | Reads like SPARQL                 | Needs comment crutches                 |
| Composability            | `Fragment` monoid                 | Patterns compose, clauses don't        |
| Conditionals / iteration | postfix conditions / `combineAll` | `match`/`foldLeft` staircases          |
| Type safety              | Compile-time                      | Runtime (loosely typed Java API)       |
| Injection safety         | By construction (validated types) | By construction                        |
| New dependency           | None                              | Test-only (escaping oracle)            |

### Alternatives rejected in the spike

- **AST case classes** — every triple a constructor call, and the AST had gaps (GRAPH,
  PREFIX, computed SELECT expressions) that fell back to raw escapes.
- **Fluent builders** (own or wrapping Jena `QueryBuilder`) — programmatic clause assembly
  expresses nothing a template can't; Jena's is also mutable, loosely typed, and a new
  dependency without GRAPH-scoped DELETE/INSERT.
- **Template + bind** (Jena `ParameterizedSparqlString` or a Scala equivalent) — no
  fragment composability, so dynamic structure collapses back into string concatenation;
  Jena's own docs call its protection "not foolproof".
- **The spike's own secondary builder surface** (`SparqlQuery.select(...).where(...)`) —
  dropped: two ways to write the same query is a built-in stumbling block, and dropping it
  removed the spike's only rendering bugs. **One style only.**

### Escaping parity

The module's literal escaping is byte-for-byte identical to RDF4J's
(`Rdf.literalOf(v).getQueryString`), pinned by `Rdf4jEscapingSpec` with RDF4J as a
test-only oracle.

## The rule

- All SPARQL is written with `org.knora.sparqlbuilder`. `modules/webapi` does not depend on
  `rdf4j-sparqlbuilder`, so a new usage there does not compile.
- `rdf4j-sparqlbuilder` stays a test dependency of `modules/sparql-builder` for `Rdf4jEscapingSpec`.
- RDF4J model classes (`org.eclipse.rdf4j.model.*`) and the RDF4J SPARQL parser behind
  `GravsearchParser` are separate from this decision.

## Later

- A `LuceneQuery` type gating Jena `text:query` strings (today: `Literal.string`)
- Optional parse-validation of rendered queries through Jena at the `TriplestoreService`
  boundary
- A shared vocabulary of `Iri` constants (knora-base etc.) in webapi
