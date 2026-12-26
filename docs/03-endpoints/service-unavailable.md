# Service Unavailable (503) and Unknown Outcome (504)

DSP-API answers `503 Service Unavailable` when it cannot serve a request right now, for example while it is being
restarted during a deployment, while its triplestore is unreachable or while it is busy with other changes. Two headers
tell a client what it may do with such an answer. It answers `504 Gateway Timeout` when a change took too long and may
or may not have been saved; see [When the outcome of a write is unknown](#when-the-outcome-of-a-write-is-unknown).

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
- **Never** repeat a write after a `504` without checking first.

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

## While the triplestore is unreachable

DSP-API checks every second whether it can connect to its triplestore (Fuseki). Only a failed connection counts:
refused, reset, not opened within a second, or to a host name that does not resolve. Any answer from Fuseki, however
slow and whatever its status, does not. DSP-API considers the triplestore unreachable after two failed checks in a row,
or at once when a request's connection to the triplestore is refused or cannot be opened in time. When a request's
connection fails in another way, for example is reset, DSP-API checks again at once instead of waiting for the next
second. One check that reaches Fuseki ends this state.

While the triplestore is unreachable, DSP-API answers every new request with the same `503` as while it stops,
`DSP-Not-Processed: true` included, and the same requests as above keep answering normally. `/health` keeps reporting
the application's own state, so a container orchestrator does not restart DSP-API for an outage it cannot fix.

A request that was already running when the connection to the triplestore broke may have changed data before it did.
It is answered with `Retry-After` but **without** `DSP-Not-Processed`, and a JSON body whose `message` says so:

```http
HTTP/1.1 503 Service Unavailable
Retry-After: 5
Content-Type: application/json
```

A read may be repeated after the wait. A write should be checked by reading the current state back first.

## While other changes are being saved

The triplestore saves one change at a time, so DSP-API lines changes up and sends them one after the other. Reads are
not held up by this. An ordinary change waits up to 20 seconds for its turn (configurable); an import or a maintenance
operation waits up to an hour. A change also waits up to 15 seconds for a resource, an ontology, the lists or the
permissions that another request is changing. Creating or changing a user waits in the same way for any other request that
creates or changes a user; the same holds for groups, and for creating projects. If its turn does not come in time, the
change is not sent, and the request is answered with a `503`. A project migration import saves all its data as one
change: while it uploads, changes to users, groups and projects are refused with this `503`, for as long as that takes.

The headers and the body of the `503` say whether something may have been saved:

- If the request has saved nothing so far, the answer carries `Retry-After: 5` and `DSP-Not-Processed: true`. It can be
  repeated as it is.
- If an earlier step of the same request may already have been saved, the answer carries `Retry-After: 5` but **not**
  `DSP-Not-Processed`, and the code in the body is `write_outcome_unknown` instead of `service_unavailable`. Check the
  current state before repeating it.

```http
HTTP/1.1 503 Service Unavailable
Retry-After: 5
DSP-Not-Processed: true
Content-Type: application/json

{
  "message": "DSP-API is still busy with other changes and did not process this request. Retry after 5 seconds.",
  "errors": [
    {
      "code": "service_unavailable",
      "message": "DSP-API is still busy with other changes and did not process this request. Retry after 5 seconds.",
      "details": {}
    }
  ]
}
```

Expect this answer for longer than usual while a large import is being loaded or the triplestore is being compacted:
both can take many minutes, during which no other change is saved.

## When the outcome of a write is unknown

A change that has been sent to the triplestore cannot be taken back. If the triplestore has not answered after
40 seconds (configurable; longer for maintenance operations), DSP-API stops waiting and answers `504`, without
`Retry-After` and without `DSP-Not-Processed`:

```http
HTTP/1.1 504 Gateway Timeout
Content-Type: application/json

{
  "message": "Saving took too long to wait for the result. The change may or may not have been saved: check before repeating it.",
  "errors": [
    {
      "code": "write_outcome_unknown",
      "message": "Saving took too long to wait for the result. The change may or may not have been saved: check before repeating it.",
      "details": {}
    }
  ]
}
```

The code `write_outcome_unknown` means the same in every answer that has it, a `504` or a `503`: something may have been
saved, so check before repeating the request.

The change is usually saved a little later. Until the triplestore is done with it, the resource, the ontology, the lists
or the permissions the request was changing stay locked: another change to them is refused with the `503` above. A
changed ontology is read in its old state until then, and normally in its new state afterwards.

The same holds for creating or changing a user or a group and for creating a project: until the triplestore is done,
another request of this kind is refused with the `503` above, also when it is about a different user, group or project.
Afterwards, a repeated create is refused with a `400` if the first one was saved, because the name is taken, and it is
carried out if the first one was not saved. A project whose create ended this way may exist without its default
permissions, which are saved after the project itself, so check them as well.

A resource create whose outcome is unknown must be checked before it is repeated: DSP-API cannot tell the repetition from
a request for a second, equal resource, so it can create the resource a second time.

A bulk edit of the V3 API reports these cases per change instead. A change whose outcome is unknown says so in
its message; a change that was not sent is reported as not saved. The changes after it are not tried and are reported as
not saved.

An import runs in the background, so it reports this case in its task: the task has the status `failed` and the message
"The write was sent to the triplestore, which did not answer in time". The data may still arrive. Do not delete the
task and start again before you have checked whether the data is there.

## Reading the headers from a browser

Both headers are listed in `Access-Control-Expose-Headers` on every response to a cross-origin request, including the
`503` above, so browser code (and `withCredentials` requests) can read them.
