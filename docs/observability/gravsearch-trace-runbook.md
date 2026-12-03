# Gravsearch Trace Runbook

A one-page guide to diagnosing a slow Gravsearch query from its trace. The goal is that you can open
a trace cold and name the dominant stage and read the time decomposition without prior briefing.

## 1. Find a slow trace

To see whether Gravsearch is slow at all, and for which query shapes, start from the
**[Gravsearch Performance dashboard](https://dasch.grafana.net/d/dsp-gravsearch/gravsearch-performance)**:
volume, error/interrupt share and duration percentiles by query shape, from span metrics. It counts
only queries that got past parsing (see [§7](#7-absent-spans-six-normal-topologies)) and has no
per-stage breakdown; that lives in the trace.

Open **Grafana → Explore → `grafanacloud-dasch-traces`** (Tempo), TraceQL tab, and run the
slow-query recipe:

```traceql
{ span:name = "gravsearch" && span:duration > 2s }
```

See **[TraceQL Recipes](traceql-recipes.md)** for the full set (threshold relative to the baseline
p95, drill-down by stage, filter by query shape, find errors and interruptions). Click a result to
open the trace, then find the `gravsearch` span — it is an `INTERNAL` span nested under the HTTP
`SERVER` span for the request.

## 2. The span tree

A full-path query (the prequery returned at least one main resource) produces this tree:

```mermaid
graph TD
  H["HTTP SERVER span<br/>(endpoint path template)"] --> G["gravsearch (INTERNAL, root)"]
  G --> P["gravsearch.parse"]
  G --> TI["gravsearch.type_inspection"]
  G --> PG["gravsearch.prequery.generate"]
  G --> PE["gravsearch.prequery.execute"]
  PE --> TSP["triplestore query<br/>(CLIENT span)"]
  G --> MG["gravsearch.mainquery.generate"]
  G --> ME["gravsearch.mainquery.execute"]
  ME --> TSM["triplestore query<br/>(CLIENT span)"]
  G --> RT["gravsearch.result_transform"]
```

All stage spans are direct children of the `gravsearch` root. The triplestore round-trips appear as
`CLIENT` spans nested **under** the two `*.execute` stages — that nesting is how you separate time
spent *in the triplestore* from time spent generating SPARQL or transforming results.

## 3. What each stage means

| Stage span | Measures | Typical cost driver |
| --- | --- | --- |
| `gravsearch.parse` | Parsing the Gravsearch string into a `ConstructQuery` AST | Negligible; only notable on parse failure |
| `gravsearch.type_inspection` | Inferring entity/value types for the query | Large or deeply-typed queries |
| `gravsearch.prequery.generate` | Building the prequery SPARQL (resource IRIs + ordering) | Complex WHERE clauses, many patterns/joins |
| `gravsearch.prequery.execute` | Running the prequery against Fuseki (CLIENT span nested here) | **Most common hotspot** — triplestore time |
| `gravsearch.mainquery.generate` | Building the main query for the page of resource IRIs | Many properties / large page |
| `gravsearch.mainquery.execute` | Running the main query against Fuseki (CLIENT span nested here) | Triplestore time for the value graph |
| `gravsearch.result_transform` | Permission filtering + assembling the API response | Large result pages, heavy markup |

For a `matchFulltext` query, `gravsearch.prequery.execute` also covers the fulltext breadth probe, a fast
Lucene candidate `COUNT` run concurrently with the prequery (skipped when the term's breadth is cached or the term
is a single plain word). A term over the cap ends the stage early with a 400; like every `BadRequestException`,
that is a client rejection, so the stage and the root keep status `UNSET` and carry
`gravsearch.exit_reason = bad_request` (see the failure table in [§4](#4-root-span-attributes)). A term already
known to be over the cap is refused before the prequery starts, so its trace has no prequery CLIENT span (and no
probe span) under `gravsearch.prequery.execute`. When the prequery succeeds and the probe still has no verdict
after `verdict-wait` (5 s), the request returns the results and the probe finishes in the background, so its CLIENT
span can end after `gravsearch.prequery.execute` and the root span.

A **count** query (`/v2/searchextended/count`) runs only the prequery side: `gravsearch.parse`,
`gravsearch.type_inspection`, `gravsearch.prequery.generate`, `gravsearch.prequery.execute` under
the root — four prequery-side stages, no main-query or result-transform spans. This is expected
(see [§7](#7-absent-spans-six-normal-topologies)), not a truncated trace. A count query with an empty Lucene scope
has only three: it ends after `gravsearch.prequery.generate`, like a page query with an empty scope (§7).

## 4. Root-span attributes

The `gravsearch` root span carries a **query shape** — a bounded fingerprint of *what kind* of query
this was, with no user data in any attribute. Use it to group "queries like this one" without
aggregating over FILTER literals or instance IRIs. It also carries the **target project(s)**, so you
can tell whose data a slow query was reading without opening the query text. For the query *itself*,
see [§5](#5-read-the-submitted-query) — it is on the same span, as an event.

| Attribute | Example | Use |
| --- | --- | --- |
| `gravsearch.query.shape` | `resource-list\|has_filter\|has_order_by\|patterns:4-7\|joins:1` | Bounded label; safe to group/aggregate by. Format: result-type, then each true flag, then `patterns:<bucket>` and `joins:<bucket>` (buckets: `0`, `1`, `2-3`, `4-7`, `8+`) |
| `gravsearch.shape.has_filter` | `true` | Per-flag booleans for TraceQL filtering — also `has_optional`, `has_union`, `has_order_by`, `has_offset`, `has_link_traversal`, `is_fulltext` |
| `gravsearch.schema_predicates` | `hasTitle,isPartOf` | Sorted, de-duplicated **ontology** predicate names only (never instance IRIs). Drill-down detail, not a metric label |
| `gravsearch.project_shortcodes` | `0803` | Sorted, de-duplicated shortcodes of the projects the query **refers to**, inferred from its IRIs. Usually one; a cross-project query lists several. Always present — an empty value means no project was identifiable (a query over built-in ontologies only). Drill-down detail, not a metric label |
| `gravsearch.project_restriction` | `http://rdfh.ch/projects/0803` | The project the request was explicitly **scoped to** (`limitToProject` and the project-restricted entry points). Present only when the search was restricted |
| `gravsearch.lucene_scope.source` | `inferred` | What restricted the data graphs the Lucene lookups run in: `none`, `limit_to_project`, `inferred` (from the main resource's classes) or `both`. Set when the prequery is sent or skipped, so absent when the request failed or was interrupted before that. Meaningful on full-text queries (`gravsearch.shape.is_fulltext`) |
| `gravsearch.lucene_scope.graph_count` | `2` | The number of data graphs the Lucene lookups are scoped to, at most 5. Present only when scoped: absent next to a `source` means unscoped, `0` means an empty scope, answered without a triplestore query |

The two project attributes answer different questions, which is why they are separate. `project_shortcodes`
is inferred from the query — "which projects does this query touch". `project_restriction` is stated by the
caller — "which project was this search scoped to". A cross-project query has several of the first and none
of the second.

The Lucene scope is the set of project data graphs the `matchText`, `matchFulltext` and `matchLabel` lookups on the
main resource and its values run in; lookups on linked resources stay unscoped. A main resource typed with project
classes scopes them to those projects' graphs even without `limitToProject`. `source = none` on a slow full-text query
means it searched every project's text index: its main resource has no project class, only some branches of a type
`UNION` give it one, or its classes are of more than 5 projects; and `limitToProject`, if given, names a project
this server does not know. Neither attribute is a metric label.

!!! note "Why the restriction is an IRI, not a shortcode"
    `limitToProject` arrives from the request as a `ProjectIri`, and a project IRI created after the
    shortcode-shaped ones were retired is `http://rdfh.ch/projects/<base64-UUID>`. Turning it into a
    shortcode needs a project lookup on the pre-parse path of every Gravsearch. So for older projects the
    IRI ends in the shortcode and lines up with `project_shortcodes` by eye, and for newer ones it does
    not — a known limitation. To find every trace for one project, filter on `project_shortcodes`.

!!! note "Shortcodes come from data IRIs too, not only ontology IRIs"
    A project shortcode is carried by both `…/ontology/0803/incunabula/simple/v2#book` and
    `http://rdfh.ch/0803/c5058f3a`, and the derivation reads both. That is what makes the attribute useful
    on the internally generated searches ([§7](#not-every-captured-query-came-from-a-researcher)) — incoming
    links, still-image representations, incoming regions — whose queries reference built-in ontologies
    exclusively and interpolate the target resource IRI. Reading ontology IRIs alone would leave every one
    of those spans blank. Only the shortcode reaches the span, never the IRI it came from.

On a failed or interrupted stage span you may also see:

| Attribute / field | Meaning |
| --- | --- |
| span status `ERROR`, description `"<stage>: <ClassName>"` | A typed stage failure other than a `BadRequestException` (below), e.g. `gravsearch.prequery.execute: TriplestoreException`. The message is sanitized — never the raw SPARQL or FILTER literal |
| `error.type` | The exception class simple name, on an `ERROR` span only |
| `gravsearch.exit_reason = bad_request`, status `UNSET` | A client rejection: a `BadRequestException`, always a 400. No description and no `error.type`; set on the failed stage and on the root. On `gravsearch.prequery.execute` of a `matchFulltext` query it is usually the breadth guard refusing an over-broad term (on a first refusal the prequery is interrupted, a repeat refusal never starts it); otherwise invalid Lucene syntax or a generator input check. Not a triplestore failure |
| `gravsearch.exit_reason = interrupted` | The fiber was interrupted (client disconnect / timeout / cancellation) — see [§7](#7-absent-spans-six-normal-topologies) |

## 5. Read the submitted query

The root `gravsearch` span carries **two query texts, verbatim**, as span **events** — the Gravsearch
that came in, and the SPARQL that went out:

| Event name | Event attribute | What it holds |
| --- | --- | --- |
| `gravsearch.query` | `db.query.text` | The Gravsearch string exactly as submitted, unredacted and untruncated |
| `gravsearch.prequery` | `db.query.text` | The generated SELECT **prequery** — the statement actually sent to the triplestore |

`gravsearch.query` is on every Gravsearch execution, client-submitted or internally generated (see
[§7](#not-every-captured-query-came-from-a-researcher)).

`gravsearch.prequery` is recorded on both the page path and the count path, right before
`gravsearch.prequery.execute` opens — so it is present even when the execution that follows is slow
enough to be interrupted, which is the trace you most want it on. It is absent whenever generation
never ran (a parse failure, an interrupt before that point), and when the prequery was generated but
not sent because its Lucene scope is empty ([§7](#7-absent-spans-six-normal-topologies)); neither is a
broken capture.

The two are complementary: the Gravsearch says what was asked for, the prequery is the thing to paste
into Fuseki to reproduce the cost. When the prequery looks nothing like the Gravsearch's pattern order,
that is the transformation pipeline at work, not a mismatch.

In the Grafana trace view, select the `gravsearch` root span and open its **Events** section (next to
Attributes). Copy the text and re-run it against dev or prod to reproduce the slow query — this is
the step that turns "this trace was slow" into "this query is slow".

In TraceQL, events have their own scope — `event:name` for the event name, `event.<key>` for its
attributes:

```traceql
{ span:name = "gravsearch" && event:name = "gravsearch.query" }
{ span:name = "gravsearch" && event:name = "gravsearch.prequery" }
{ span:name = "gravsearch" && event.db.query.text =~ ".*incunabula:title.*" }
```

Both events use `db.query.text`, so a bare `event.db.query.text` match hits either one; add
`event:name` when you mean a specific one.

Regex matches are fully anchored, hence the leading and trailing `.*`.

`gravsearch.query` is recorded **before** the parse stage, so it is present even when the query is
malformed. That is deliberate: the parse-failure and shape-less-early-interrupt topologies in
[§7](#7-absent-spans-six-normal-topologies) have almost nothing else on them, and the query text is
what makes those traces diagnosable at all.

!!! note "Why an event and not a span attribute"
    Query text is unbounded user input. The Alloy `otelcol.connector.spanmetrics` dimension list reads
    **span attributes**, so an attribute is one config line away from becoming an unbounded Prometheus
    label. An event attribute is not reachable that way, and stays fully searchable in Tempo via the
    event scope — nothing is lost for diagnosis. Keep query text in the event.

## 6. Reading the time decomposition

1. Note the **root `gravsearch` duration** — that is the responder's total.
2. Walk the stage spans in order; the one with the largest duration is the dominant stage.
3. For an `*.execute` stage, compare the stage duration with its **nested triplestore `CLIENT`
   span**: if they are close, the time is in Fuseki; if the stage is much longer than the client
   span, the time is in DSP-API around the query.
4. Stage durations do not perfectly sum to the root (there is glue between stages), but one stage
   normally dominates. `gravsearch.prequery.execute` is the most common hotspot.

## 7. Absent spans: six normal topologies

The instrumentation deliberately **omits** spans for work that did not happen rather than emitting
zero-duration placeholders. So a trace with fewer than eight spans is usually *correct*. Six
distinct shapes look like "missing spans" but each means something specific — do not read any of
them as broken instrumentation, and do not mistake one for another.

| Topology | What you see | What it means | Tell-tale |
| --- | --- | --- | --- |
| **Empty result** | parse → type_inspection → prequery.generate → prequery.execute present; **no** `mainquery.*`, **no** `result_transform` | The prequery returned zero main resources, so there was nothing to fetch — "no rows", not an error | All present spans are `OK`; root has its shape attributes |
| **Empty Lucene scope** | parse → type_inspection → prequery.generate present; **no** `prequery.execute`, **no** `mainquery.*`, **no** `result_transform` | `limitToProject` and the main resource's classes, or classes of two projects, leave no data graph to search, so no resource can match: the prequery was generated (its input checks ran) but never sent | `gravsearch.lucene_scope.graph_count = 0` on the root; all present spans are `OK`, no `exit_reason`, and **no** `gravsearch.prequery` event |
| **Parse failure** | root + `gravsearch.parse` only, parse span is `ERROR` | The Gravsearch string was malformed; the pipeline never started | Only the parse span exists and it is `ERROR` (`gravsearch.parse: <Class>`) |
| **Interruption / timeout** | early stages present, later stages absent, **last open span + root are `ERROR`** | The request fiber was interrupted (client disconnect, timeout, cancellation) mid-query | `gravsearch.exit_reason = interrupted` on the open span and the root |
| **Client rejection** | early stages present, later stages absent, **no span is `ERROR`** | A stage refused the client's input with a 400 (`BadRequestException`): an over-broad `matchFulltext` term, invalid Lucene syntax, a generator input check. A class that is not a class of this server is a 400 too, but a `GravsearchException` from type inspection: it shows as a typed stage failure, `gravsearch.type_inspection: GravsearchException` with status `ERROR`, not as `exit_reason = bad_request` | `gravsearch.exit_reason = bad_request` on the failed stage and the root, both `UNSET` |
| **Shape-less early interrupt** | root present but **without `gravsearch.query.shape` / `gravsearch.shape.*` / `gravsearch.project_shortcodes`**, little or nothing below it | Interrupted (or failed) *before* parse completed, so neither the shape nor the target project was ever derived | Missing shape attributes **and** `exit_reason = interrupted` / `ERROR` on the root — not a broken shape derivation. Note the difference from an *empty* `project_shortcodes`, which means the derivation ran and found no project |

How to tell them apart quickly:

- **Later stages missing + `prequery.execute` present + everything `OK` + shape present** → empty result. Benign.
- **`prequery.generate` is the last stage + `gravsearch.lucene_scope.graph_count = 0` on the root** → empty Lucene
  scope. Benign: the answer is zero resources without a triplestore query.
- **Only the parse span + it is `ERROR`** → parse failure. Look at the client's query, not the
  instrumentation — read it off the root span's `gravsearch.query` event ([§5](#5-read-the-submitted-query)).
- **Later stages missing + no `ERROR` span + `exit_reason = bad_request` on the last stage and the root** →
  client rejection. The request got a 400; the stage that carries the attribute is the one that refused it. Without
  the attribute this would look like an empty result.
- **Later stages missing + an `ERROR` span carrying `exit_reason = interrupted`** → interruption.
  The query was probably slow and got cancelled — this is exactly the trace you are hunting; read
  the stages that *did* run to see where the time went before the cut.
- **Root has no shape attributes at all** → shape-less early interrupt. The interruption happened so
  early that parse/shape never ran; the absence of shape is expected, not a bug.

### Not every captured query came from a researcher

The `gravsearch.query` event is on **every** `gravsearch` root span, not only on client searches.
dsp-api runs Gravsearch internally for several features and deliberately routes those through the
same string entry point so they get the root span and the shape: incoming links, still-image
representations, incoming regions, resources-by-project-and-class, the XSLT-template resource fetch,
and the post-update resource read. Their query text is **generated by dsp-api**, with the target
resource IRI interpolated into it.

So when a captured query looks machine-written and hard-codes a resource IRI, that is an internal
search — read it as a dsp-api feature doing work on behalf of a request, not as a query some
researcher composed. It is still exactly the text that was executed, so it is still the thing to
re-run when the trace is slow.

!!! note "Why interruption is called out separately"
    OTel span status has no `cancelled` value (only `Unset`/`Ok`/`Error`). Without the
    `gravsearch.exit_reason = interrupted` attribute, an interrupted slow query — early stages
    present, later stages absent — would be indistinguishable from a benign empty result, and from a
    typed stage failure. The attribute is what disambiguates them.
