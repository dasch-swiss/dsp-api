# Project Exports with Individual Asset Files

A [project export](../03-endpoints/api-v3/project-migration.md#export-format) holds each asset as a file of its own in
`data/assets/`, and `bag-info.txt` says in the field `Assets` whether assets are included.
In the old format, the assets are in an inner zip, `data/assets/assets.zip`, and the field is missing.

## Moving a Project between Servers

| Export made by | Imported by     | Result                                                               |
|----------------|-----------------|----------------------------------------------------------------------|
| old version    | this version    | works                                                                |
| this version   | this version    | works                                                                |
| this version   | an old version  | **the project arrives without its assets, and the import succeeds**  |

Do not import an export of this version into an older one.
Compare the versions of both servers at `/version` first, and update the target server before the source server.

If it has happened, erase the project on the target server, update that server and import the export again.

## Programs that Read an Export

- Read the assets from `data/assets/`. There is no `assets.zip` to unpack.
- Take from the field `Assets` whether assets are missing on purpose (`skipped`), do not exist (`none`) or are included.
- Expect one manifest line per asset file.

## Failing Imports

An import fails if the assets cannot be stored, or if there are already asset files for the project's shortcode that no failed
import of the same project left. Erase the project's assets with `DELETE /ingest/projects/{shortcode}/erase`,
or move the folder away, before importing.

Erasing a project leaves its asset files in place with `keepAssets=true`, or if `INGEST_ALLOW_ERASE_PROJECTS` is not `true`.
An import of that project then fails for this reason.
