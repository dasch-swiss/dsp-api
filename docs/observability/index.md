# Observability

DSP-API is instrumented with [OpenTelemetry](https://opentelemetry.io/) traces, exported to
[Grafana Tempo](https://grafana.com/oss/tempo/) and explored in Grafana. This section is the
engineer-facing layer on top of that instrumentation: how to read the traces, how to query them,
and how to add new instrumentation.

## What is instrumented

- **HTTP server spans** — every request served by the API produces a root `SERVER` span, named
  from the endpoint path template (low cardinality, not the concrete URL).
- **Trace-context propagation** — the `traceparent` header is propagated from DSP-APP through the
  API and on to the Fuseki triplestore, so a single trace spans the whole request path.
- **Trace ↔ log correlation** — log lines carry the trace ID, so a trace can be pivoted to its logs
  and back.
- **Per-stage Gravsearch spans** — the `SearchResponderV2` is instrumented at responder granularity:
  a `gravsearch` root span with one child span per pipeline stage. This is the first vertical
  instrumented this deeply and the worked example for the rest of this section.
- **Admin SPARQL passthrough** — `POST /admin/sparql/query` emits one `admin.sparql.query` span per
  call, carrying `sparql_passthrough.operation`, `.outcome`, `.duration_ms`, `.request_bytes` and —
  when the store answered — `.response_bytes` and `.store_status`, plus `.exit_reason` when the call
  was interrupted. The attribute set is deliberately bounded: the SPARQL text goes to the (truncated)
  log entry, never onto the span. See
  [SPARQL passthrough](../03-endpoints/api-admin/sparql-passthrough.md).

## What is deliberately not traced

- **Requests the API refuses** with `503` while it stops or while Fuseki is unreachable
  ([Service Unavailable](../03-endpoints/service-unavailable.md)) are answered before the endpoint is matched, so
  they appear neither as endpoint spans nor in `tapir_request_total`. They are counted instead, see below.
- **The Fuseki availability probe**, a request to Fuseki's `$/ping` every second, emits no client span, and it
  sends a not-sampled `traceparent`, so Fuseki's own agent records no server span for it either.

## Metrics outside the endpoint metrics

| Metric                              | Type      | Labels                         | Meaning                                                                   |
|-------------------------------------|-----------|--------------------------------|---------------------------------------------------------------------------|
| `dsp_gate_refusals_total`           | counter   | `reason`: `draining`, `fuseki` | Requests refused with `503` and `DSP-Not-Processed: true`, by reason      |
| `fuseki_write_queue_duration`       | histogram |                                | Milliseconds a write waited for its turn, refused writes included         |
| `fuseki_write_queue_refusals_total` | counter   |                                | Writes not sent to Fuseki because their turn did not come in time (`503`) |

`reason="draining"` counts refusals while the API stops, `reason="fuseki"` while Fuseki is unreachable. The counter is
exposed on the [metrics endpoint](../03-endpoints/instrumentation/metrics.md) with the other metrics; a rate above zero
outside a deployment means the API could not reach Fuseki, for example
`sum by (reason) (rate(dsp_gate_refusals_total[5m]))`.

Fuseki takes one write at a time, so the API queues them (see
[How Fuseki Executes Our Queries](../development/fuseki-query-execution.md)). `fuseki_request_duration` starts when a
write is sent; the time before that is in `fuseki_write_queue_duration`. A write whose outcome stayed unknown logs a
warning, and another line when it has ended.

## Where to look

Traces live in the **`grafanacloud-dasch-traces`** Tempo datasource. Open **Grafana → Explore**,
select that datasource, and use the **TraceQL** query tab. See [Using Grafana](using-grafana.md) for
the UI walkthrough, the local-stack equivalent, and how to run all of this from Claude Code via the
Grafana MCP server. The metrics endpoint
([Metrics Endpoint](../03-endpoints/instrumentation/metrics.md)) and health endpoint remain the
place for Prometheus-format metrics and liveness — tracing complements them, it does not replace
them.

## Guides

- **[Using Grafana](using-grafana.md)** — where Grafana lives (cloud and local stack), the Explore /
  TraceQL UI flow, and how to run every recipe from Claude Code via the Grafana MCP server.
- **[Gravsearch Trace Runbook](gravsearch-trace-runbook.md)** — find a slow Gravsearch trace, read
  the per-stage time decomposition, read the submitted query off the root span, and interpret each
  span and attribute (including the cases where *absent* spans are normal, not broken
  instrumentation).
- **[TraceQL Recipes](traceql-recipes.md)** — ready-to-run TraceQL queries and a Grafana Explore
  starter for hunting slow Gravsearch queries.
- **[Instrumentation Recipe](instrumentation-recipe.md)** — the pattern used to instrument
  `SearchResponderV2`, written so a second vertical can be instrumented without re-deriving it.
