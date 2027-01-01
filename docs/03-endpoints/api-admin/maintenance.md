# Maintenance Endpoint

Every maintenance endpoint requires a `SystemAdmin`. This page describes how to find out which actions a server needs,
the endpoints that start background maintenance jobs, and the rollout order of the `serve-stored-xml` flag.

## Pending maintenance actions

`GET /admin/maintenance` lists the actions that the data of the server still needs, with the shortcodes of the projects
concerned. `failedChecks` names the projects for which a check failed, so an action may be needed there too. Nothing is
pending if both lists are empty.

```json
{
  "pending": [
    { "action": "remove-links-to-erased-resources", "projects": ["0801", "0826"] }
  ],
  "failedChecks": []
}
```

DSP-API checks the data on each request and keeps no record of past runs. On a large server, this can take a minute.

The same check runs in the background after each start of DSP-API. It does not delay the start, and never starts an action.
The result goes to the log:

| Level | Line |
| --- | --- |
| `WARN` | `maintenance pending: action=remove-links-to-erased-resources projects=0801,0826` |
| `INFO` | `maintenance not needed: action=backfill-value-has-xml` |
| `ERROR` | `maintenance check failed: action=backfill-value-has-xml project=0801 error=<error class>`, one per failed project |
| `ERROR` | `maintenance checks failed: error=<error class>`, when the projects cannot be read |

Before you run an action on production, run it on a test server and check the result there.

These actions are checked:

- [`backfill-value-has-xml`](#backfill-valuehasxml). It stays pending as long as it cannot render a value: see the `WARN`
  lines of its last run.
- [`remove-links-to-erased-resources`](#remove-links-to-erased-resources). Links that the action keeps on purpose do not
  count.

## Backfill `valueHasXml`

`POST /admin/maintenance/backfill-value-has-xml` writes `knora-base:valueHasXml` on every formatted text value that
has standoff but no stored XML, in every project on the server. The scope includes the current version, all previous
versions and deleted values in each project data graph. The XML is the same canonical XML that the API writes
when a client creates or updates a formatted text value. The backfill runs in the background on the API instance that
receives the request.

Run it once after an upgrade, and again after a project is copied in as raw RDF. The request has no body.

```bash
curl -X POST -H "Authorization: Bearer $TOKEN" \
  https://api.example.org/admin/maintenance/backfill-value-has-xml
```

| Situation | Status |
| --- | --- |
| The backfill started | `202` |
| Not a `SystemAdmin` | `403` |
| A backfill already runs on this API instance | `409` |

The response does not wait for the run. There is no status endpoint: the progress and the result go to the log.

### Safety

- The backfill only adds `valueHasXml`. It never changes or removes an existing value, and it does not change
  `lastModificationDate`.
- The INSERT skips a value that gained `valueHasXml` after the run selected it, and a value that was erased.
- A run that stops for any reason can start again. The next run selects only the values that still lack the XML.
- An API instance runs one backfill at a time. Two instances can run at the same time without risk, because each
  INSERT is conditional.

### How a run works

The run processes the projects one at a time. For each project, it selects all candidate values one time and keeps
their IRIs in memory, about 100 bytes for each IRI. A project without candidates costs only this query. Then it processes them in batches of 50: for each batch, it loads the standoff, renders the XML and writes it. The
run pauses for one second between batches. If the candidate query fails with a timeout, increase
`app.triplestore.maintenance-timeout` (default `120 seconds`).

### Log lines

Every line of a project carries the annotation `shortcode`. The counts of a project are cumulative: `found` is the number of values processed,
`rendered` the number of values sent to the INSERT, and `failed` the number of values that could not be rendered.

| Level | Line |
| --- | --- |
| `INFO` | `valueHasXml backfill started (candidates=1234)`, after the candidate query |
| `INFO` | `valueHasXml backfill progress: found=50 rendered=49 failed=1`, one per batch |
| `WARN` | `valueHasXml backfill: <value IRI> failed: <error class or reason>`, one per failed value |
| `INFO` | `valueHasXml backfill finished: found=… rendered=… failed=0` |
| `ERROR` | The same `finished` line when `failed > 0` |
| `ERROR` | `valueHasXml backfill failed with <error class>`, when a triplestore call fails or the run is interrupted |
| `INFO` | `valueHasXml backfill of all projects finished: projects=70 projectsFailed=0 found=… rendered=… failed=0` |
| `ERROR` | The same summary line when `projectsFailed > 0` or `failed > 0` |

The log lines never contain text, XML or error messages, because standoff and mapping errors can repeat user text.

### When a run ends

The summary line sums the counts of all projects. `projectsFailed` is the number of projects that logged
`failed with …`. The lines below describe the end of one project.

- `finished` with `failed=0`: the project is complete. A second run reports `found=0`.
- `finished` with `failed > 0`: every other value has its XML. Look at the `WARN` lines for the failed values. A second
  run reports `found` equal to this `failed`.
- `failed with …`: a triplestore call failed, for example a timeout. The last `progress` line shows the partial
  counts. The run continues with the next project. Run again when the triplestore is healthy.
- `409`, or the API restarted during a run: wait until the running backfill ends, or start it again after the
  restart. A restart stops the run without a log line, and the run does not continue with the next project.

### Re-run after a renderer change

The stored XML is the output of `StandoffTagUtilV2.convertStandoffTagV2ToXML`. A change to that output does not
update stored values. After such a change, remove the stored `valueHasXml` of the affected values and run the
backfill again.

## Check standoff link reference counts

`POST /admin/maintenance/check-standoff-link-ref-counts` compares the stored `knora-base:valueHasRefCount` of every
standoff link value with the number of current text values that link to the target. Targets that do not exist in
any graph are skipped. The check runs on every project of the server, in the background, on the API instance that
receives the request. It only logs. It never writes. The request has no body.

```bash
curl -X POST -H "Authorization: Bearer $TOKEN" \
  https://api.example.org/admin/maintenance/check-standoff-link-ref-counts
```

| Situation | Status |
| --- | --- |
| The check started | `202` |
| Not a `SystemAdmin` | `403` |
| A check already runs on this API instance | `409` |

The response does not wait for the run. There is no status endpoint: the result goes to the log.

### Log lines of the check

Every line of a project carries the annotation `shortcode`.

| Level | Line |
| --- | --- |
| `INFO` | `standoff link reference count check requested: user=<user IRI>`, written by the request, without annotation |
| `INFO` | `standoff link reference count check finished: mismatches=0` |
| `WARN` | `standoff link reference count check finished: mismatches=3`, followed by one mismatch line per row |
| `WARN` | `standoff link reference count mismatch: source=<resource IRI> target=<resource IRI> stored=<count or none> expected=<count> directLink=<true or false>` |
| `ERROR` | `standoff link reference count check failed with <error class>`, when a triplestore call fails |
| `INFO` | `standoff link reference count check of all projects finished: projects=70 projectsFailed=0 mismatches=0` |
| `WARN` | The same summary line when `mismatches > 0` |
| `ERROR` | The same summary line when `projectsFailed > 0` |

A project whose check fails does not stop the next project.

### Logs hold no text content

The check logs resource IRIs, counts and error classes. It never logs text, XML or error messages,
because these can repeat user text.

## Remove links to erased resources

Erasing a resource also erases the links to it that are left in other resources. Older versions of DSP-API left them in
the triplestore. `POST /admin/maintenance/remove-links-to-erased-resources` removes them from every project of the
server, in the background, on the API instance that receives the request. The request has no body.

```bash
curl -X POST -H "Authorization: Bearer $TOKEN" \
  https://api.example.org/admin/maintenance/remove-links-to-erased-resources
```

| Situation | Status |
| --- | --- |
| The removal started | `202` |
| Not a `SystemAdmin` | `403` |
| A removal already runs on this API instance | `409` |

The response does not wait for the run. There is no status endpoint: the result goes to the log.

### What the removal changes

A link is removed with all its versions when its target does not exist in any graph, and one of these holds:

- The link is marked as deleted.
- The resource that has the link is marked as deleted. The direct link is removed too.

A link that is not deleted, of a resource that is not deleted, stays and is logged as a warning. It needs a decision by
someone who knows the data. Links inside texts and region previews stay as well.

The removal cannot be undone, except by restoring a backup. It is safe to run again: a second run finds nothing to
remove. An interrupted run leaves no half-removed link, because all links to one target are removed in one update.

### When the removal fails

When the removal fails for one target, the links to that target may still be there. The run goes on with the next target
and the next project. The failed target is logged and counted in `targetsFailed`, and its project in `projectsFailed`.
When the search in a project fails, the project is counted in `projectsFailed`, and the counts of what was removed
before stay in the summary.

A failure does no harm to the data. Run the action again: it only does what is left. If the same target fails again,
look for the error of the triplestore in the log.

### Log lines of the removal

Every line of a project carries the annotation `shortcode`.

| Level | Line |
| --- | --- |
| `INFO` | `removal of links to erased resources requested: user=<user IRI>`, written by the request, without annotation |
| `INFO` | `removal of links to erased resources started: targets=<count>` |
| `INFO` | `removing link to erased resource: source=<resource IRI> property=<property IRI> linkValue=<value IRI> target=<resource IRI> versions=<count>`, written before the link is removed |
| `WARN` | `links to a missing resource kept: target=<resource IRI>` |
| `ERROR` | `removal of links to erased resource <resource IRI> failed with <error class>`, when one target fails |
| `INFO` | `removal of links to erased resources finished: targets=<count> targetsFailed=0 links=<count> targetsKept=<count>` |
| `ERROR` | The same line when `targetsFailed > 0` |
| `ERROR` | `removal of links to erased resources failed with <error class>`, when the search in the project fails |
| `INFO` | `removal of links to erased resources of all projects finished: projects=70 projectsFailed=0 targets=0 targetsFailed=0 links=0 targetsKept=0` |
| `WARN` | The same summary line when `targetsKept > 0` |
| `ERROR` | The same summary line when `projectsFailed > 0` |

## Lift a description property

`POST /admin/maintenance/projects/{shortcode}/lift-description-property` lifts one description property of one project
to `knora-base:hasDescription`. Only a `SystemAdmin` may call it.

The project must have a property that holds a description. The lift makes that property a description in the sense of
`knora-base:hasDescription`. There are two modes.

| Mode | What it changes |
| --- | --- |
| `fold` | Moves the values of the property to `knora-base:hasDescription` on the same resources. Removes the property and its cardinalities from the ontology. |
| `reparent` | Keeps the property and its values. Makes the property a sub-property of `knora-base:hasDescription` in place of `knora-base:hasValue`. Sub-property relations to external vocabularies and cardinalities stay. |

Both modes convert plain text values to Richtext. The text stays the same. Each line break becomes `<br/>`.

### Request

| Field | Meaning |
| --- | --- |
| `propertyIri` | The property to lift, as an IRI in the external complex schema |
| `mode` | `fold` or `reparent` |
| `lastModificationDate` | The last modification date of the ontology of the property, as an ISO instant |
| `dryRun` | Optional, default `false`. If `true`, nothing changes and the response only reports what would happen |

```bash
curl -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  https://api.example.org/admin/maintenance/projects/0001/lift-description-property \
  -d '{
    "propertyIri": "http://api.example.org/ontology/0001/anything/v2#hasNote",
    "mode": "fold",
    "lastModificationDate": "2026-12-10T10:00:00Z",
    "dryRun": true
  }'
```

### Refusals

The lift refuses when one of these holds. A real run answers `400` with the reasons and changes nothing. A dry run
answers `200` and lists every reason in `refusals`.

Both modes refuse when:

- The object class constraint of the property is not `knora-base:TextValue`.
- A class of another project has a cardinality on the property, its own or an inherited one.
- A value is not a text value.
- A value uses a custom standoff mapping.
- A plain text value cannot be converted to XML, for example because it holds control characters.
- The ontologies would no longer load after the change. For a `reparent` this happens when a class would have a
  cardinality on both the property and `knora-base:hasDescription`, directly or inherited, or when the property's
  cardinality would override a stricter inherited one on `knora-base:hasDescription`. The reason names the class.
- The property has sub-properties.
- The property is a direct sub-property of a dsp-api property other than `knora-base:hasValue`, such as a property
  of a project ontology or `knora-base:hasComment`. A `fold` also accepts `knora-base:hasDescription` here.
  Sub-properties of vocabularies outside dsp-api, such as `dcterms:description`, are allowed; a `fold` warns that
  they are lost.

Only `fold` refuses when:

- A class has a cardinality on this property and on another description property.
- A class in another ontology than the one of the property has a cardinality on it.

Only `reparent` refuses when:

- The property already is a sub-property of `knora-base:hasDescription`, directly or indirectly.
- A resource of a class with the property already has a direct `knora-base:hasDescription` value.

### Dry run

A dry run reads and reports. It writes nothing. Use it first. The report shows what a real run would move and
convert, and which classes lose a cardinality.

### Response

The response has status `200` and this body.

| Field | Meaning |
| --- | --- |
| `mode` | The requested mode |
| `valuesToMove` | The number of values that move to `knora-base:hasDescription`. `0` for `reparent` |
| `plainTextToConvert` | The plain text values that become Richtext, counted as `current`, `earlierVersions` and `deleted` |
| `relaxedCardinalities` | The classes whose cardinality on the property goes: `class`, `cardinality` and, if set, `guiOrder` |
| `warnings` | Consequences you should know about |
| `refusals` | Every reason the lift cannot run |
| `converted` | The number of values converted. `0` on a dry run |
| `moved` | The number of values moved. `0` on a dry run |
| `ontologyChanged` | Whether the ontology changed. `false` on a dry run |

```json
{
  "mode": "fold",
  "valuesToMove": 12,
  "plainTextToConvert": { "current": 10, "earlierVersions": 1, "deleted": 1 },
  "relaxedCardinalities": [
    { "class": "http://api.example.org/ontology/0001/anything/v2#Thing", "cardinality": "0-1", "guiOrder": 2 }
  ],
  "warnings": [
    "The property will no longer exist. Saved queries and clients that use it stop working."
  ],
  "refusals": [],
  "converted": 0,
  "moved": 0,
  "ontologyChanged": false
}
```

### Status codes

| Situation | Status |
| --- | --- |
| The lift ran, or the dry run reported (a dry run also answers `200` with refusals) | `200` |
| The request is malformed, a real run was refused, or values were written meanwhile | `400` |
| No token, or an invalid one | `401` |
| Not a `SystemAdmin`, unknown project, or the ontology of the property belongs to another project | `403` |
| Unknown ontology or property. A `fold` sent again after success answers `404` | `404` |
| `lastModificationDate` is stale, or the ontology changed during the lift | `409` |
| The data store could not answer | `500` |

A `reparent` sent again after success answers `400`, because the property is already a description.

Values are converted and moved outside the ontology lock. Other ontology writes wait only for the ontology change, not
for the conversion. The ontology change takes the lock, checks the date again and surveys again. If values were
written meanwhile, it answers `400`. Send the same request again. Value writes do not wait for the ontology lock, so
a value can still be written between that survey and the change; after the change, the lift converts and moves such
values too.

### Re-run after a partial failure

Every step of the lift can be repeated. If a request fails part-way, send the same request again. It finishes the
lift. Send the current `lastModificationDate` of the ontology: if the ontology changed in the first attempt, read the
new date first.

## Rollout order

The [`serve-stored-xml`](../../04-publishing-deployment/configuration.md#serve-stored-xml) flag needs the backfill and the
check above. Do the steps in this order:

1. Finish the `valueHasXml` backfill on all projects. No project may log `failed > 0`.
2. Run the check on stage and on prod. Expect `mismatches=0`. A mismatch blocks the rollout: analyse it before you
   continue.
3. Turn on the flag on stage.
   Compare a sample of 20 resources with formatted text, with the flag off and on, after canonicalization.
4. Turn the flag on for prod.
