---
title: Several project exports can exist at once, and large ones are faster
date: 2026-12-23
author: Balduin Landolt, with Claude
status: draft
repositories: [ops-deploy]
---

# Several project exports can exist at once, and large ones are faster

Issues: DEV-7648 (storage location), DEV-6591 (several exports under a disk budget), DEV-6736 (each asset is read and
written once). The PR stacks on #4590 (exports leave out personal data unless requested, DEV-8043).

## Why

- A server keeps one export at a time. To export project A, someone often has to delete the export of project B that a
  colleague still needs.
- Exports, imports and files waiting for ingest live in `/tmp`, so the deployment has to mount `/tmp`, and exports
  share a folder with every temporary file.
- An export with assets packs them twice, which costs time and twice the disk space.

## What is different afterwards

- Finished exports of different projects and kinds coexist. Old ones disappear by themselves once a disk budget is
  exceeded.
- `GET /v3/projects/exports` lists them.
- An export holds its assets as individual files under `data/assets/`. There is no inner `assets.zip`.
- An import whose assets are missing or cannot be stored fails. An export in the old format still imports.
- One setting names the storage location. `/tmp` is an ordinary temp folder that nothing has to mount.

Out of scope: client changes, resuming an export, parallel hashing, a dataset with its own quota.

## Decided by Balduin (2026-12-23)

1. The budget never blocks an export. It limits what is kept: finished exports beyond it are deleted, oldest first, never
   the one being made or the newest finished one. An export larger than the budget runs and stays until a later one needs
   the room. An export that does not fit on the disk deletes finished ones, oldest first, until it fits. It fails only if
   that is not enough, and then leaves no partial files.
2. Default budget 200 GB, one setting per server. Zero is allowed and keeps only what is protected.
3. Neither eviction nor replacement deletes an export while someone downloads it.
4. The previous export of the same kind is deleted only once the new one has succeeded, unless the disk needs its room.
5. A kind is: project, with or without assets, with or without admin data, and whose it is (people, or one named
   service). Eviction counts all against one budget.
6. One export is generated at a time.
7. The new list endpoint shows id, project, kind, size, creation time and status. A service sees only its own.
8. All servers are updated together. The import still reads the old format.
9. The storage location is on `/data/assets` on the servers, for example `/data/assets/api/storage`. The demo server uses
   its NFS share. No Terraform change.
10. Leftovers of an export or import that was cut off are removed at the next start, unpacked `admin.nq` included.
11. Every finished export, completed or failed, is deleted 30 days after it finished, the newest one too. A download in
    progress ends first. The 30 days are a constant.

## Approach

### Storage (DEV-7648)

`app.storage.dir` (`KNORA_WEBAPI_STORAGE_DIR`, default `/tmp/webapi_tmp`) replaces `app.tmp-datadir`. Layout:

```text
<storage>/migration/exports/<id>/{bagit.zip,task.json,temp/}    <storage>/migration/imports/<id>/…
<storage>/data-imports/<id>/…                                   <storage>/temp/      large short-lived files
<storage>/ingest/import/<shortcode>/                            <storage>/ingest/…   ingest's other folders
```

- `<storage>/temp` takes what is short-lived but can be large: the downloaded repository of `RepositoryUpdater`, the
  TriG export of `ProjectExportService`, the files of `OntologyTransformer`. It is emptied at every start, before
  the repository upgrade runs.
- Ingest's `StorageConfig.tempDir` is `<storage>/ingest`, handed in by webapi as `JwtConfig` is. `INGEST_STORAGE_TEMP_DIR`
  still overrides it when it is set and not blank; for that, `ingest.conf` loses its `/opt/temp` default.
- `docker-compose.yml` mounts a named volume at `/storage` and sets the storage location to it.
- The unused `FileUtil.createTempFile` goes.

### Several exports (DEV-6591)

Exports get a store of their own that holds many tasks, next to `DataTaskState`, which stays for the two imports with
its one slot. All changes to the store go through one lock. What to delete is a **pure function** of the exports, the
running downloads, the budget and the time, so each rule has a unit test:

1. A finished export is superseded by a newer completed one of the same kind. A failed one is superseded by any newer
   finished one of its kind, so failures do not pile up.
2. While the completed exports add up to more than the budget, the oldest goes (tie: by id). A superseded export that
   stays only for its download does not count, so it cannot evict another project's export. The same holds for rule 3.
3. A finished export goes 30 days after it finished.
4. Never deleted: an export in progress, one being downloaded, and by rule 2 the newest completed one of the server.

It runs after an export ends, after a download ends, after a delete, at start and every hour. A download protects its export from
the request until its stream closes. A request whose stream does not open within a minute stops protecting, and the
deletion runs again then, so a vanished client holds nothing forever. The lookup and the registration of a download are one
step under the lock.

A task gets `finishedAt`, stored in `task.json`; for an export from before this change it is the time of `bagit.zip`, or
of `task.json` if it failed.

- **Trigger:** `409 export_exists`, with id and project, only while an export is being generated. Otherwise `202`, also
  when a finished export of the same kind exists.
- **Delete:** never refuses because of a download, because DSP-TOOLS aborts on any `409` and clients delete right after
  their download. The export is gone at once for every endpoint; an open download still runs to its end. Removing the
  files deletes `task.json` first, so that a restart does not bring the export back, and is best effort (an open file on NFS keeps its folder) and is repeated after the download and at start.
- **Response:** `DataTaskStatusResponse` gains the optional fields `includesAssets` and `sizeInBytes` (completed exports).
  The three states stay as they are. All three clients ignore unknown fields.
- `includesAssets` is what was requested (`skipAssets=false`), set at the trigger, and so part of the kind.
- **List:** `GET /v3/projects/exports` answers an array of `DataTaskStatusResponse`, newest first, for the whole server.
  A service's call is audited like the others, as `export.list`, with `-` for
  project and export.
- **Disk check:** as the first step of the task, the size of the project's assets (nothing with
  `skipAssets`) must fit into the usable space; once the
  RDF is collected, assets plus RDF must fit. Both keep 1 GiB free. Where it does not fit, the store deletes completed
  exports, oldest first, except those being downloaded, or none if that would not be enough. A failure ends in status `failed` with a message
  that names both sizes. Running out of space while writing fails the same way.
- **Any** end of the generation that is not success, a defect or interruption included, fails the task and removes all its
  files but `task.json`. Otherwise one crash would block every export until a restart. An export whose completion cannot
  be written to `task.json` ends as failed too, and the previous export of its kind stays.
- **At start,** for exports and both imports: an unfinished task becomes `failed` and keeps only its `task.json`; a folder
  without a `task.json`, or with one that does not parse, is deleted, but one that cannot be read because of an I/O error
  is skipped and logged; a `temp` folder is deleted; an export recorded as
  completed whose `bagit.zip` is missing is dropped. An export from before this change has no size and no
  `includesAssets`: the size is read from the file, the assets count as included.
- `app.storage.export-budget` (`KNORA_WEBAPI_STORAGE_EXPORT_BUDGET`, default `200 GB`) takes a size with a unit, or `0`.
  A blank value means the default, anything else fails the start.

### Each asset once (DEV-6736)

`DspIngestClient` runs a given effect with the project's asset folder, on ingest's executor and with one of its permits,
as the inner zip does today. The export packs the folder in it as `PayloadEntry.Directory("assets", …, Store)`. Ingest's own `POST /projects/{shortcode}/export` keeps `zipProject`.

`bag-info.txt` gets the field `Assets`: `included`, `skipped` (`skipAssets=true`) or `none` (ingest has no
file for the project; an empty project folder counts as none).

| Bag | Import |
| --- | --- |
| `Assets: included`, files under `data/assets/` | imports them |
| `Assets: included`, no files | fails |
| `Assets: skipped` or `none` | imports without assets, says so in the log |
| no field, `data/assets/assets.zip` | old format: imports from the inner zip |
| no field, no `assets.zip` | old format: imports without assets, with a warning, because the bag cannot tell why |

The import fails when ingest cannot store the assets. It must be possible to repeat a failed or killed import, and no
step may delete assets on a guess about whether the RDF arrived:

- Assets are first copied into a hidden folder `.import-<shortcode>` next to the project folders. Then a marker file with
  the project IRI is written beside it, and the folder is renamed into place. Then the RDF is uploaded. Success deletes
  the marker. This holds for both formats.
- A failed import leaves placed assets and the marker. An import of a bag with assets finds asset files for the shortcode:
  with a marker for the same project IRI they are left over from an earlier try and are replaced; otherwise the import
  fails before it changes anything. (The project itself is absent: the import checks that first, as today.)
- `.import-<shortcode>` folders are removed on failure and at start. Nothing else in the asset folder is.
- Every erase of a project deletes the marker first, also when it keeps the assets, and fails if it cannot. A marker can
  outlive its import, and a later import would then replace the kept assets.
- "Has assets" means one thing everywhere: at least one file that the packing would take.

The migration import raises the limits of the bag reader, for the bag and for an inner `assets.zip`, because a manifest
now lists every asset: one million entries and 512 MiB for a payload manifest; other tag files keep the default. The
uncompressed size from the zip's directory must fit into the storage before unpacking. That size can be false, so
unpacking also stops at the free space less the reserve. Before the assets are placed, the largest one must fit into the
asset folder's disk if storage and asset folder are on the same device, because a move between two mounts of one disk is
a copy per file; on different devices all of them must fit. The defaults for other callers stay. `ManifestParser.parseAll`
appends to a `List`, which is quadratic, and has to become linear.

## Decisions Balduin has not seen

| Decision | Alternative | Reason |
| --- | --- | --- |
| A trigger answers `202` when a finished export of the same kind exists | `409`, so that dsp-cli adopts it | Decision 4 describes this replacement. dsp-cli then creates instead of adopting, and its `--delete` starts an export: follow-up before its release |
| Too little disk space shows as a `failed` export, not as a refused trigger | A new error code on the trigger | Measuring the assets takes time, and every client handles `failed` |
| The list is server-wide at `/v3/projects/exports` | One list per project | The budget and the one generation slot are server-wide |
| `INGEST_STORAGE_TEMP_DIR` stays as an override | Remove it | A new API on a server with the old deployment still finds the files waiting for ingest |
| A failed import leaves the assets it placed; the next import of that project replaces them | Remove them on failure or at start | After a timeout or a kill nobody knows whether the RDF arrived, and deleting the assets of a project that did arrive loses data |

## Switching over

1. Release the clients (dsp-tools#2598, dsp-repository#754), then merge #4590, then this PR.
2. The ops-deploy PR merges together with the release that brings this version to all servers. The deployment template
   is not versioned, so a server that still runs an older API must not be deployed from it: that API would keep its
   exports and the files waiting for ingest in the container.
3. Per server: finish running bulk ingests, stop the API, create `api/storage/ingest`, move `api/tmp/import` to
   `api/storage/ingest/import` (which must not exist yet; the files may belong to `root`), deploy, delete the old
   `api/tmp`. Exports from before this version hold personal data and are deleted with it; they can be created again.

If the API is updated first and the deployment later, nothing breaks: the default storage location and
`INGEST_STORAGE_TEMP_DIR` both still point into the mounted `/tmp`. To keep the exports made since and the history of the
data imports, move `migration` and `data-imports` from `api/tmp/webapi_tmp` to `api/storage` before the start.

A bag in the new format must not be imported by an older API: it would import the project without its assets, silently.

## Steps

1. **DEV-7648.** Done when no code reads `tmp-datadir`, `docker-compose.yml` mounts no `/tmp` into the API, a waiting ingest
   file and an export survive recreating the container, and a test shows that `<storage>/temp` is emptied at start.
2. **DEV-6591.** Done when the retention function has a test per rule, and store, start-up, endpoints and identity tests pass.
   The OpenAPI file list of the frontend is regenerated if it changed.
3. **DEV-6736.** Done when an export, erase, import, export round trip gives the same asset files, an old-format bag
   imports, a bag with `Assets: included` and no files fails, an import repeats after a failed upload, and a manifest of
   200,000 lines parses in seconds.
4. **ops-deploy** (independent of 2 and 3).
5. **Docs with each step:** `project-migration.md`, `configuration.md`, ingest docs, migration guide, ADR-0014 (the slot, what
   a leaked key can do), a new ADR-0017 for storage and retention, context files, `ARCH-MAP.md`.

One commit per step 1 to 3, plus this plan.

## Cases to try on a local stack

Two exports side by side; the same kind again while the first is downloaded; eviction with a small budget; a download
during eviction; an export larger than the budget; `kill -9` during an export and during an import; an old-format import;
a round trip with assets; time and peak disk use before and after with the same project.
