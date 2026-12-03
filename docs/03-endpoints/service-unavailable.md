# Service Unavailable (503)

DSP-API answers `503 Service Unavailable` when it cannot serve a request right now, for example while it is being
restarted during a deployment. Two headers tell a client what it may do with such an answer.

## The headers

| Header                    | Meaning                                                                                       |
|---------------------------|-----------------------------------------------------------------------------------------------|
| `Retry-After: <seconds>`  | The condition is expected to be temporary; wait at least this many seconds before retrying.   |
| `DSP-Not-Processed: true` | The API did no work for this request. Repeating it cannot apply a change twice.               |

A `503` without `Retry-After` makes no promise that waiting helps, for example a search that hit its time limit:
repeating it unchanged will usually fail the same way. Such answers are documented with the endpoint that gives them.

## How a client should retry

- **Reads** (`GET`, `HEAD`): retry on a `503` that carries `Retry-After`, after waiting at least that long.
- **Writes** (`POST`, `PUT`, `PATCH`, `DELETE`): retry only when the `503` also carries `DSP-Not-Processed: true`.
  Without that header the write may have been applied, and repeating it could, for example, create a resource twice.
  Read the current state back before deciding to repeat the write.

Add some random jitter to the wait (for example ±30 %), so that clients do not all retry at the same moment, and give up
after a bounded time.

## While DSP-API is stopping

When DSP-API is asked to stop, it lets requests that are already running finish within a time limit (by default
10 seconds, plus 5 seconds for a response that is still being sent, such as a large download), and answers every new
request with:

```http
HTTP/1.1 503 Service Unavailable
Retry-After: 5
DSP-Not-Processed: true
Connection: close
Content-Type: application/json

{
  "message": "DSP-API is not accepting requests right now and did not process this one. Retry after 5 seconds.",
  "errors": [
    {
      "code": "service_unavailable",
      "message": "DSP-API is not accepting requests right now and did not process this one. Retry after 5 seconds.",
      "details": {}
    }
  ]
}
```

The body has the error shape of the V3 API: a `message`, and in `errors` the same problem with a `code` an app can
translate.

The connection is closed after this answer, so the retry opens a new one, which reaches the instance that replaces
the stopping one.

`OPTIONS` requests (CORS preflights), [`/health`](instrumentation/health.md), [`/version`](api-util/version.md) and
`/ingest/health`, `/ingest/info` and `/ingest/metrics` (each also with a trailing slash) keep answering normally while
DSP-API stops.

## Reading the headers from a browser

Both headers are listed in `Access-Control-Expose-Headers` on every response to a cross-origin request, including the
`503` above, so browser code (and `withCredentials` requests) can read them.
