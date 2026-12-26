# ADR-0017: Project exports on disk: kinds, a disk budget and one lock

Date: 2026-12-23

Relates to: DEV-6591, [ADR-0014](0014-service-identity-for-exports.md) (who may export, and whose exports a service sees),
[ADR-0016](0016-bulk-import-saga.md) (imports), `slice/export/domain/ExportStore.scala`, `ExportRetention.scala`,
`FilesystemDataTaskPersistence.scala`, `DiskSpace.scala`, the Project Migration context
(`docs/contexts/project-migration/CONTEXT.md`), the endpoints
([project-migration.md](../03-endpoints/api-v3/project-migration.md)).

## Status

Proposed

## Context

A project export is a zip file of up to hundreds of gigabytes, generated in the background and downloaded later.
SystemAdmins create exports by hand for migrations; trusted services create them every night, for many projects. Both
must be able to keep a finished export while others work, without anyone having to clean up, and without filling the
volume that also holds imports and files waiting for ingest.

## Decision

1. **Exports live in the storage location, one folder each.** `<storage>/migration/exports/<id>/` holds `task.json`, the
   state of the export, `bagit.zip`, its content, and `temp/` while it is generated. The folder is the only durable
   record; there is no database table. A folder without a readable `task.json` is not an export: files are removed by
   deleting `task.json` first, so an interrupted deletion never brings an export back.

2. **Exports have a kind.** The kind is the project, whether assets are included, whether admin data is included, and
   the owner. All users are one owner, because every user who may export is a SystemAdmin and sees every export; each
   service name is its own, because a service sees only its own exports and must not lose one to someone else's trigger.
   A completed export replaces the earlier ones of its kind; a failed one is replaced by any newer finished one. The
   previous export goes only after the new one has completed, so a failure leaves something to download, unless the disk
   had no room for both (point 6).

3. **Completed exports share a disk budget** (`app.storage.export-budget`, 200 GB by default). While they exceed it, the
   oldest is deleted. The budget governs what is kept, not what may be generated: it never refuses an export. A budget of
   zero keeps only what point 4 spares.

   Every finished export, completed or failed, is deleted 30 days after it finished, the newest one too. Exports can hold
   email addresses and password hashes, which must not stay on a server because nobody thought of deleting them. The 30
   days are a constant. They are checked every hour, so that they hold on a server where nobody exports anything. An
   export stored without the time it finished counts from the last change of its `bagit.zip`, or of its `task.json` if it
   failed.

4. **Protection.** An export being generated or downloaded is never deleted by any rule. The budget also spares the
   newest completed export of the server, so that an export larger than the budget can be fetched at all. Nothing else is
   protected, a service's export neither: losing one costs a new export, and few rules are easier to foresee. The sizes
   of spared exports count, and younger exports go in their place. An export that has been replaced or has expired and
   stays only until its download ends does not count: it goes anyway, and must not take another export with it.

5. **A person's or service's own deletion always wins.** `DELETE` does not wait for a download and is not refused because
   of one: a client may delete right after the last byte, before the server has closed the stream. The export is gone for
   every endpoint at once, the open download reads its file to the end, and the files are removed again when it ends, for
   file systems such as NFS that keep a file while it is open.

6. **An export that does not fit on the disk deletes the oldest.** Assets are packed straight from ingest's folder, so an
   export needs its own size once. Before generating, the size of the assets, and before packing, assets plus RDF, must
   fit into the usable space with 1 GiB to spare. Where they do not, completed exports go, oldest first,
   until they do. Only those being downloaded are spared, because an export is quickly made again and one simple rule is
   worth more than keeping it. If it would not fit without any of them, none is deleted and the export fails with a
   message that says what is missing. A file system can free the space late, so the server waits up to a minute for it.
   A disk that runs full while the export is written still fails it. Imports do not delete exports.

7. **Every end of a generation is recorded.** Success, failure, defect and interruption all end the export and let the
   next one start; all but success remove every file except `task.json`. An export whose completion cannot be written to
   `task.json` has failed: the next start would delete its zip, so it must not replace the previous export. What a
   stopped server left behind is cleaned up at the next start, for exports and imports alike: an unfinished task
   becomes `failed`, a folder without a valid
   `task.json`, a `temp/` folder and a completed export without its zip are deleted. A task that cannot be read because
   of an I/O error is left alone and logged.

8. **One lock, one instance.** `ExportStore` holds all exports and running downloads in memory. Under one lock it changes
   them, writes `task.json` and deletes files; finding an export and registering its download is one step. Two pure
   functions choose the finished exports that go: `ExportRetention.toDelete` those replaced, expired or over the budget,
   `ExportRetention.toMakeRoom` those that make room. The other deletions do not go through them: those a caller asks for, the files of a failed export, what a deletion during a download left behind, and
   the clean-up at the start, which runs before the store exists. Generation writes `temp/` and `bagit.zip` outside the
   lock, one export at a time, because packing a large project already saturates disk and CPU.

## Consequences

- Two dsp-api instances must not share a storage location: each would delete the other's work at its start, and neither
  sees the other's downloads.
- The total can exceed the budget: by the newest export and by exports being downloaded, replaced and expired ones
  included. The volume needs headroom beyond the budget, and room for a whole export while it is generated.
- A service with many projects can push everyone else's exports out, and people can push out a service's before it has
  fetched them; see the consequences of ADR-0014.
- An export that makes room and fails afterwards leaves neither itself nor what it deleted.
- The size of the RDF data is known only once it is collected. If it does not fit into the space left
  after the first check, the disk fills up and the export fails, although older ones could have made room.
- Deleting a large file happens under the lock, so a trigger, a download request or a deletion can wait for it. Reading a
  status or the list does not.
- A failure to write `task.json` when an export starts or fails is only logged. The next start then marks the export as
  failed, or does not know it.
- Imports keep one task per kind, in `DataTaskState`; ADR-0016 replaces that.

**What enforces the rules.** `ExportRetentionSpec` has a test per deletion and protection rule, `ExportStoreSpec` covers
the lock, downloads, deletion, the hourly check and the start, `ProjectMigrationExportServiceSpec` every way a generation can end, and
`FilesystemDataTaskPersistenceSpec` the clean-up for imports. That one instance uses a storage location is up to the
deployment.

## Alternatives rejected

- **A setting for the lifetime.** Nobody needs another value, and the time personal data may stay is not for each server
  to choose.
- **Protecting a service's exports until it has fetched them.** A service that never comes back would hold the budget.
- **A budget per project or per service.** More settings to choose, and the sum still has to fit the one volume.
- **Refusing an export that would exceed the budget.** Someone would have to clean up by hand before every large export.
- **Several exports generated at once.** They compete for the same disk and CPU, and the disk check would need
  reservations.
- **A database table for the state.** A second record beside the files, which would have to be kept in step with them.
