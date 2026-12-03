# TraceQL Recipes

Ready-to-run [TraceQL](https://grafana.com/docs/tempo/latest/traceql/) queries for hunting slow
Gravsearch queries. Run them in **Grafana → Explore**, datasource **`grafanacloud-dasch-traces`**
(Tempo), TraceQL tab.

The `gravsearch` span is an `INTERNAL` span nested under the request's HTTP `SERVER` span, so
selecting on `span:name = "gravsearch"` targets the responder regardless of which endpoint triggered
it. See the [Gravsearch Trace Runbook](gravsearch-trace-runbook.md) for how to read the results.

## Grafana Explore starter

Open this Explore link (datasource and query pre-filled) and adjust the time range:

[Slow Gravsearch traces — open in Grafana Explore](https://dasch.grafana.net/explore?left=%7B%22datasource%22%3A%22grafanacloud-traces%22%2C%22queries%22%3A%5B%7B%22query%22%3A%22%7B+span%3Aname+%3D+%5C%22gravsearch%5C%22+%5Cu0026%5Cu0026+span%3Aduration+%5Cu003e+2s+%7D%22%2C%22queryType%22%3A%22traceql%22%2C%22refId%22%3A%22A%22%7D%5D%2C%22range%22%3A%7B%22from%22%3A%22now-6h%22%2C%22to%22%3A%22now%22%7D%7D)

## 1. Slow Gravsearch traces (the main recipe)

```traceql
{ span:name = "gravsearch" && span:duration > 2s }
```

!!! warning "Set the threshold relative to the baseline, not a constant"
    `2s` is a placeholder. The threshold should be **baseline-relative** — e.g. the production p95
    of `gravsearch` duration. Compute the live baseline with the metrics query in
    [§2](#2-compute-the-baseline-p50p95p99) and substitute its p95. (The production baseline is
    being captured under the Gravsearch performance-baseline work; until it lands, pick a value from
    §2 for your time range.)

## 2. Compute the baseline (p50/p95/p99)

TraceQL metrics turn the same selection into a time series — use it to derive the threshold above:

```traceql
{ span:name = "gravsearch" } | quantile_over_time(span:duration, .50, .95, .99)
```

Break the percentiles down by query shape (bounded, safe to group by) to see which *kinds* of query
are slow:

```traceql
{ span:name = "gravsearch" } | quantile_over_time(span:duration, .95) by (span.gravsearch.query.shape)
```

## 3. Drill into the dominant stage

Find traces where the triplestore prequery — the most common hotspot — is slow:

```traceql
{ span:name = "gravsearch.prequery.execute" && span:duration > 1s }
```

Or select slow `gravsearch` traces and return the main-query execution span using the descendant
operator (`>>` returns the right-hand spans that are descendants of the left):

```traceql
{ span:name = "gravsearch" && span:duration > 2s } >> { span:name = "gravsearch.mainquery.execute" }
```

## 4. Filter by query shape or target project

The root span carries per-flag booleans, so you can isolate query *kinds* without any user data.
Slow queries that use a FILTER:

```traceql
{ span:name = "gravsearch" && span.gravsearch.shape.has_filter = true && span:duration > 2s }
```

Slow full-text or link-traversal queries:

```traceql
{ span:name = "gravsearch" && span.gravsearch.shape.is_fulltext = true && span:duration > 2s }
{ span:name = "gravsearch" && span.gravsearch.shape.has_link_traversal = true && span:duration > 2s }
```

Match on the composite shape label (regex is fully anchored — wrap with `.*`):

```traceql
{ span:name = "gravsearch" && span.gravsearch.query.shape =~ ".*has_union.*" }
```

Slow queries touching one project. `gravsearch.project_shortcodes` is a comma-separated set, so match
it as a regex rather than for equality — a cross-project query lists several:

```traceql
{ span:name = "gravsearch" && span.gravsearch.project_shortcodes =~ ".*0803.*" && span:duration > 2s }
```

Searches the client explicitly scoped to a project, as opposed to queries that merely reference it:

```traceql
{ span:name = "gravsearch" && span.gravsearch.project_restriction = "http://rdfh.ch/projects/0803" }
```

Slow full-text queries whose Lucene scope was inferred from the main resource's classes. These are the ones
scoping does not fix:

```traceql
{ span:name = "gravsearch" && span.gravsearch.lucene_scope.source = "inferred" && span.gravsearch.shape.is_fulltext = true && span:duration > 2s }
```

Full-text latency by what scoped the lookup, to compare scoped against unscoped queries:

```traceql
{ span:name = "gravsearch" && span.gravsearch.shape.is_fulltext = true } | quantile_over_time(span:duration, .95) by (span.gravsearch.lucene_scope.source)
```

Full-text queries that searched every project's text index (no project class, or classes of more than 5 projects):

```traceql
{ span:name = "gravsearch" && span.gravsearch.shape.is_fulltext = true && span.gravsearch.lucene_scope.source = "none" }
```

Queries answered without a triplestore query, because their Lucene scope was empty:

```traceql
{ span:name = "gravsearch" && span.gravsearch.lucene_scope.graph_count = 0 }
```

Cross-project queries — those referencing more than one project, a shape worth knowing about on its own:

```traceql
{ span:name = "gravsearch" && span.gravsearch.project_shortcodes =~ ".*,.*" }
```

## 5. Errors and interruptions

Any failed Gravsearch stage (the status description is sanitized — `"<stage>: <Class>"`, no SPARQL).
A client rejection (below) is not `ERROR`, so this no longer matches one:

```traceql
{ span:name =~ "gravsearch.*" && span:status = error }
```

`span.gravsearch.exit_reason` says why a stage ended without a result; select on its value.
`interrupted` marks queries that were interrupted (client disconnect / timeout / cancellation) —
these are slow queries that got cut off, and exactly what you are usually hunting:

```traceql
{ span:name =~ "gravsearch.*" && span.gravsearch.exit_reason = "interrupted" }
```

`bad_request` marks client rejections: a `BadRequestException` answered with a 400 (an over-broad
`matchFulltext` term refused by the breadth guard, invalid Lucene syntax, a generator input check).
Their spans keep status `UNSET`; the attribute is on the failed stage and on the root:

```traceql
{ span:name = "gravsearch" && span.gravsearch.exit_reason = "bad_request" }
```

!!! note "Attribute name syntax"
    Custom span attributes use dot notation after `span.`, including dotted keys —
    `span.gravsearch.query.shape`, `span.gravsearch.shape.has_filter`,
    `span.gravsearch.exit_reason`. Intrinsics use a colon — `span:name`, `span:duration`,
    `span:status`, `trace:rootName`.

## 6. Find the query text

Query text lives in **events** on the `gravsearch` root span, not in attributes, so it is selected
through the event scope: `event:name` for the event name, `event.<key>` for its attributes. Two
events carry text — the submitted Gravsearch and the generated SPARQL prequery that was actually sent
to the triplestore:

```traceql
{ span:name = "gravsearch" && event:name = "gravsearch.query" }
{ span:name = "gravsearch" && event:name = "gravsearch.prequery" }
```

Slow queries whose prequery was captured — the set you can reproduce against Fuseki directly:

```traceql
{ span:name = "gravsearch" && event:name = "gravsearch.prequery" && span:duration > 2s }
```

Match on the text itself (regex is fully anchored, so wrap with `.*`). Both events use the same
`db.query.text` key, so pin `event:name` when only one of them is meant:

```traceql
{ span:name = "gravsearch" && event:name = "gravsearch.query" && event.db.query.text =~ ".*incunabula:title.*" }
```

See the [Gravsearch Trace Runbook §5](gravsearch-trace-runbook.md#5-read-the-submitted-query) for how
to read the two texts against each other.
