---
title: Queue triplestore writes in dsp-api and answer honestly when the outcome is unknown
date: 2026-12-22
author: Balduin Landolt
status: implemented
repositories: []
---

# Queue triplestore writes in dsp-api

Issue: DEV-8530.

## Why

A write that takes longer than 20 s in Fuseki is answered with `500 Internal server error` although Fuseki saves it.
On the RDU test server, 9 Dec 2026, 18:10-21:25 UTC, the proxy log shows 156 such answers: 85 erases, 70 creates and one
value update. The client took them as failures and skipped the media of 28 resources.

Fuseki (TDB2) runs one write at a time; the others wait inside Fuseki, invisible to dsp-api. 20 s is only how long
dsp-api waits for the answer. When it hangs up, Fuseki carries on and commits. So most of the creates were probably not
slow; they waited behind erases (made fast since, DEV-8531), and dsp-api had no way to tell or to withdraw them.

## What is different afterwards

| Situation | Answer |
| --- | --- |
| The write's turn does not come in time; the request has sent no write yet | `503`, `Retry-After: 5`, `DSP-Not-Processed: true` |
| The same, but an earlier write of this request was sent | `503`, `Retry-After: 5`, no `DSP-Not-Processed` |
| The write was sent, and Fuseki does not answer in time | `504`, neither header; the message says it may or may not have been saved, and to check before repeating it |
| The write is only moderately slow | the normal success |

- All APIs (admin, v2, v3) answer this way. The JSON body has a `message`, and in `errors` the same problem with a
  code (the shape of `RequestGate.refusalBody`): `service_unavailable` for a `503` that did nothing,
  `write_outcome_unknown` for the `504` and for the `503` after an earlier write. The code tells a client to check
  first.
- A request that gives up waiting for a resource or ontology lock (`ApplicationLockException`, after 15 s) gets the
  same `503` instead of a `500`: writes now hold their locks while they queue, so this is part of the same answer.
- After a `504`, the locks of the request stay taken until the write is done. A repeated write to the same resource
  gets the `503` until then, and afterwards sees the new state: a repeated create with the same IRI is refused as a
  duplicate.
- A batch edit (v3) reports an edit with an unknown outcome as such in its message, and an edit that was not sent as
  not saved, a lock that was not obtained included. After any of these, the remaining edits are not tried and are
  reported as not saved. The response's fields and
  failure codes stay as they are.
- A project erase answers when the project is erased. The compaction it may trigger runs detached; its failure is
  logged.
- After a `504`, users, projects, groups and permissions are read fresh once the write is done, never from a cache
  entry that was loaded while it ran.
- After a `504` for a change to an ontology, the ontology cache is refreshed once the write is done, before the ontology
  lock is released. The next change is checked against the new state.
- DSP-APP shows its own text for `write_outcome_unknown` (de, en, fr, it), whatever the status: the change may or may
  not have been saved, reload and check before repeating it. Any other `504` or `503` keeps today's text.
- While a bulk import upload or a compaction runs, other writes get the `503` instead of today's `500`.
- `docs/03-endpoints/service-unavailable.md` describes both answers, and recommends that migration clients send their
  own resource IRI (`@id`), so that repeating a create is refused instead of making a duplicate.

**Out of scope:** read timeouts; a write that is saved while reading it back fails (still `500`); making writes faster;
more than one dsp-api per Fuseki; letting Fuseki abort updates.

## How to check that it is done

Against a stub Fuseki whose write answers can be held back:

1. Two writes at once: Fuseki never sees the second before it has answered the first. Reads are not held up.
2. The first write is held longer than the queue limit: the second fails as "not sent", and Fuseki never receives it.
3. A sent write is held longer than its limit: its caller gets "outcome unknown". Its slot stays taken: the next write
   is not sent until Fuseki answers the first, and then goes through.
4. The caller of a queued write is interrupted: the write is never sent and the queue moves on.
5. The caller of a sent write is interrupted: the slot stays taken until Fuseki answers.
6. A write that fails, by an error answer or a lost connection, frees the slot.
7. Through the HTTP layer, for a typed failure and for a defect: the statuses, headers and body of the table above.
   The body names neither the triplestore's address nor the query.
8. A request whose first write succeeded and whose second is refused: `503` without `DSP-Not-Processed`. Also when the
   first write ran on a forked fiber. Two requests do not influence each other.
9. Cases 2, 3 and 4 also hold when the caller runs in an uninterruptible region: the limits still end the wait.
10. A batch edit whose second of three edits is refused, or has an unknown outcome: the first is reported as applied,
    the second as described above, and the third is not tried.
11. A lock that is not obtained: `503` with `DSP-Not-Processed` when the request has sent no write.
12. A create with its own IRI gets a `504`; repeated at once it gets the `503` with `DSP-Not-Processed`; repeated after
    Fuseki has answered, it is refused as a duplicate. Fuseki receives one insert.
13. A user is saved with a `504` and read while the write runs: after the write is done, a read returns the new state.
14. The existing unit, integration and end-to-end suites pass.

## Approach

`TriplestoreServiceLive` gets a write queue: one FIFO permit, taken by every operation that writes to the dataset:
SPARQL updates, `uploadNQuads`, `uploadRepository`, inserting data files, and compaction from start to finished.
It is taken once, where the request is sent: `dropGraph` and the reset go through these and must not take it again.

A write waits for the permit up to its queue limit. It is then sent on a fiber of its own that holds the permit until
Fuseki answers or the connection fails. Every write request therefore gets a read timeout longer than any caller waits;
the write's time limit applies only to how long the caller waits for that fiber. The slot thus mirrors Fuseki's own
single writer, also after the caller has got its `504`, and a write that follows gets an honest
`503` instead of being sent into the same trap.

Whether a request has already sent a write is kept in a per-request flag, set up where every request passes
(`RequestGate`) and raised when a write is sent. Without a known request, the flag counts as raised. The error outputs
cannot read it, so the exception carries whether something was sent, the lock's exception included. The same
per-request record knows the write that is still running. When a request ends before its write, the release of its locks
and a second eviction from `EntityCache` are handed to that write; the request does not wait for them. No other write
can run in that time anyway.

Two new exceptions carry the two outcomes. They are mapped where the lost-connection `503` is mapped today:
`BaseEndpoints.errorOutputs` and the exception handler in `DspApiServer`. They must not be mistaken for a lost
connection or a slow query (`FusekiAvailability.isConnectionLevel`, `SlowQuery`).

## Decisions

Balduin's: queue in dsp-api instead of a longer timeout; `504` for a sent write without an answer; an own DSP-APP text.

Not yet seen by Balduin:

1. **The slot stays taken after a `504`** until Fuseki answers, for updates and uploads at most 65 minutes, slightly
   more than any caller waits. A compaction keeps it until it is finished, or until its status could not be checked for
   an hour.
   Rejected: freeing it at the `504`, which sends the next write to wait inside Fuseki.
2. **Limits:** 20 s in the queue, 40 s once sent, both configurable by environment variable. Together they stay within
   the 60 s many clients wait, for a request with one write that did not have to wait for a lock. Updates on the
   maintenance tier keep 120 s once sent.
   Those, uploads, data-file inserts and compaction wait up to 1 hour for their turn: nearly all run in the background
   or at startup and would otherwise fail for being second. The exceptions are the user-IRI replacements and
   compaction, which a system admin waits for. Uploads and inserts have 1 hour once sent; compaction has no limit,
   as today.
3. **A refusal after an earlier write of the same request** keeps `Retry-After`. That is the existing contract for "may
   have changed data; check first".
4. **No abort inside Fuseki.** Its update endpoint has no timeout parameter. The server-wide setting would also hit
   imports and migrations, and covers only the query part of an update.
5. **Metrics:** time in the queue, and refusals. `fuseki_request_duration` measures only the time after sending, and now
   records the real duration of writes whose caller has gone.
6. **DSP-APP's text for a `503` that did nothing** stays "DSP is being updated", after its automatic retries. It is not
   quite right for a busy queue.

## Steps

1. The write queue and its two outcomes in the triplestore component, with the settings and cases 1-6 and 9.
2. The per-request flag, the HTTP answers, the lock, the batch edit and the erase, with cases 7, 8 and 10 to 13. No
   endpoint was found that changes something outside Fuseki before its first write; if one turns up where repeating
   does harm, it must not send `DSP-Not-Processed`.
3. The DSP-APP text, with a test for each kind of `504`. Independent of 1 and 2.
4. Documentation: `service-unavailable.md`, `fuseki-query-execution.md` (one writer, and the queue in front of it),
   `configuration.md` if it lists such settings, `ARCH-MAP.md` (every write goes through the queue). After 1 and 2.

One PR.

## Open

- Creating a user, group or project takes no lock, so a repeat right after a `504` can make a duplicate. This is so
  today; see DEV-8730.
- One client with many parallel writes can push the writes of others over the queue limit. They are then refused, where
  they used to be saved late behind a `500`. A fair share per user is DEV-8729.
