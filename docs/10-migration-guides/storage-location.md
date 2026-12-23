# Moving to the Storage Location

DSP-API keeps project exports, uploaded imports and files waiting for ingest in one folder,
the [storage location](../04-publishing-deployment/configuration.md#storage-location).

| Content                  | Before                         | In the storage location                         |
|--------------------------|--------------------------------|-------------------------------------------------|
| Exports and imports      | `/tmp/webapi_tmp`              | `<storage>/migration`, `<storage>/data-imports` |
| Files waiting for ingest | `/opt/temp/import/<shortcode>` | `<storage>/ingest/import/<shortcode>`           |

## New Settings

- Set `KNORA_WEBAPI_STORAGE_DIR` to an absolute path on a volume that is mounted read-write into the API container.
- Remove `INGEST_STORAGE_TEMP_DIR`. While it is set, ingest keeps using the folder it names.
- Remove the mounts of `/tmp` and `/opt/temp`.

`INGEST_STORAGE_TEMP_DIR` has no built-in default of `/opt/temp`.
A deployment that relies on that default and changes nothing finds no files waiting for ingest.

## Switching a Server

1. Change the deployment only together with the release that brings this version.
   An older version ignores `KNORA_WEBAPI_STORAGE_DIR` and, without the old mounts,
   keeps its exports and the files waiting for ingest inside the container.
2. Let running bulk ingests, exports and imports finish.
3. Stop the API.
4. Create `<storage>/ingest` and move the folder with the files waiting for ingest, `import`, from the old temp folder
   of ingest into it.
   `<storage>/ingest/import` must not exist yet; otherwise the files end up in `<storage>/ingest/import/import`.
   The `mapping-<shortcode>.csv` and `failed-<shortcode>.csv` files in it move along.
   Files that the container wrote may belong to `root`, so moving them can need `sudo`.
5. Start the new version with the new settings.
6. Check that `/ingest/health` answers `200`.
7. Delete the old folders. Exports from before this version are not taken over; create them again where they are still
   needed. They hold personal data, so do not leave them behind.

If the new version starts before the deployment is changed, nothing is lost as long as `/tmp` is still mounted and
`INGEST_STORAGE_TEMP_DIR` is set: the default storage location is `/tmp/webapi_tmp`.
The folder mounted at `/tmp` then holds the exports made since in `webapi_tmp/migration` and the history of the data
imports in `webapi_tmp/data-imports`.
To keep them, move both folders to `<storage>/` between steps 3 and 5; neither may exist there yet.
`webapi_tmp/migration/exports` can also hold exports from before this version, with personal data: delete those first.
The server deletes every export 30 days after it finished, moved ones included.

## Local Development Stack

`docker-compose.yml` mounts the named volume `storage` at `/storage`.
Copy files for a bulk ingest into it:

```bash
docker compose exec api mkdir -p /storage/ingest/import
docker compose cp <folder> api:/storage/ingest/import/<shortcode>
```

The folder `modules/sipi/tmp-dsp-ingest` is not used and can be deleted.
