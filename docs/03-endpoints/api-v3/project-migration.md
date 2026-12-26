# Project Migration Export/Import

The project migration API allows exporting a complete project from one DSP instance and importing it into another instance where the project does not yet exist. This is used for migrating projects between servers (e.g. from a testserver to production).

By default, an export holds the project's ontologies, all resources and values, and the binary assets (files stored by [ingest](../ingest.md)). It holds no user accounts, only the IRIs of the users who created the data, and cannot be imported.

A complete export, requested with `includeAdmin=true`, also includes the project record, permissions, group definitions, and referenced users with their email addresses and password hashes. An import needs a complete export. It is self-contained — cross-project references (memberships in other projects, groups from other projects) are stripped so the import does not depend on external state.

## Endpoints

For request/response schemas, error codes, and interactive testing, see the
[OpenAPI documentation](https://api.dasch.swiss/api/docs/#/API%20v3).

| Route | Method | Description |
| --- | --- | --- |
| [`/v3/projects/exports`](https://api.dasch.swiss/api/docs/#/API%20v3/getV3ProjectsExports) | `GET` | List the exports of all projects |
| [`/v3/projects/{projectIri}/exports`](https://api.dasch.swiss/api/docs/#/API%20v3/postV3ProjectsProjectiriExports) | `POST` | Trigger an async export |
| [`/v3/projects/{projectIri}/exports/{exportId}`](https://api.dasch.swiss/api/docs/#/API%20v3/getV3ProjectsProjectiriExportsExportid) | `GET` | Poll export status |
| [`/v3/projects/{projectIri}/exports/{exportId}`](https://api.dasch.swiss/api/docs/#/API%20v3/deleteV3ProjectsProjectiriExportsExportid) | `DELETE` | Delete a completed/failed export |
| [`/v3/projects/{projectIri}/exports/{exportId}/download`](https://api.dasch.swiss/api/docs/#/API%20v3/getV3ProjectsProjectiriExportsExportidDownload) | `GET` | Download the export zip |
| [`/v3/projects/{projectIri}/imports`](https://api.dasch.swiss/api/docs/#/API%20v3/postV3ProjectsProjectiriImports) | `POST` | Upload zip and trigger async import |
| [`/v3/projects/{projectIri}/imports/{importId}`](https://api.dasch.swiss/api/docs/#/API%20v3/getV3ProjectsProjectiriImportsImportid) | `GET` | Poll import status |
| [`/v3/projects/{projectIri}/imports/{importId}`](https://api.dasch.swiss/api/docs/#/API%20v3/deleteV3ProjectsProjectiriImportsImportid) | `DELETE` | Delete a completed/failed import |

## Authentication and Authorization

All endpoints require a valid **Bearer JWT token** and **SystemAdmin** permissions, with one exception: the five
export endpoints also accept a token of a trusted export service, which only sees the exports it created (see
[Service identity](#service-identity)).

Requests from non-SystemAdmin users (e.g. project admins) are rejected with `403 Forbidden`.

| Endpoint | SystemAdmin | Trusted export service |
| --- | --- | --- |
| Trigger an export | yes | yes |
| Trigger an export with `includeAdmin=true` | yes | no (`403`) |
| List the exports | every export | only exports it created |
| Export status, download, delete | every export | only exports it created; any other export answers `404 export_not_found` |
| Imports (trigger, status, delete) | yes | no (`401`) |

## Service identity

A service identity lets a machine client, such as dsp-repository's sync, export projects without a user account.
The service holds an Ed25519 private key and signs its own short-lived tokens; the server trusts only the public
keys configured in
[`KNORA_WEBAPI_SERVICE_IDENTITY_TRUSTED_KEYS`](../../04-publishing-deployment/configuration.md#service-identity),
and trusts none by default. A service identity is not a user: its token is accepted by the five export endpoints
only and gets `401` on every other endpoint, imports included. There is no per-project restriction: a trusted
service may export any project.

A service identity cannot request admin data: a trigger with `includeAdmin=true` gets `403` with a message that names
the reason, before an export is created and whether or not one exists. `includeAdmin=false` is accepted.

### Token contract

The token is a JWT signed with Ed25519 (RFC 8037), sent as `Authorization: Bearer <token>`. Every part is unpadded
base64url.

- **Header:** `alg` exactly `EdDSA` and `kid` naming one of the server's trusted keys. A `crit` parameter is
  rejected; `jku`, `jwk`, `x5u` and `x5c` are ignored.
- **`iss` and `sub`:** both the service name configured for that key.
- **`aud`:** this server's external base URL, a string or an array containing it. Both sides are compared after
  normalisation: scheme and host in lower case, the scheme's default port (443 for `https`, 80 for `http`) and a
  trailing slash dropped. `https://api.dasch.swiss` therefore matches a server configured with port 443, while a
  path, query or user part never matches.
- **`iat`, `exp`, `jti`:** all three required, `jti` non-blank. `exp - iat` must be at most 15 minutes. The server
  allows 30 seconds of clock skew: the token is rejected once `now >= exp + 30 s` or while `iat > now + 30 s`.
  Set `exp` five minutes after `iat` and mint a fresh token, with a fresh `jti`, per run. `nbf` is not checked.

A rejected token always gets the same `401` with the message `Invalid token.`; the reason is only logged on the
server (see [Auditing and logs](#auditing-and-logs)). `jti` is logged, not checked for reuse, so a token can be
replayed until it expires: keep it as secret as the key.

Minting a token with OpenSSL 3 (LibreSSL lacks Ed25519):

```bash
b64url() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
NOW=$(date +%s)
HEADER=$(printf '{"alg":"EdDSA","typ":"JWT","kid":"dsp-repository-2026-11"}' | b64url)
PAYLOAD=$(printf '{"iss":"dsp-repository","sub":"dsp-repository","aud":"https://api.dasch.swiss","iat":%d,"exp":%d,"jti":"%s"}' \
  "$NOW" "$((NOW + 300))" "$(uuidgen)" | b64url)
printf '%s.%s' "$HEADER" "$PAYLOAD" > signing-input
SIG=$(openssl pkeyutl -sign -rawin -inkey dsp-repository-2026-11.pem -in signing-input | b64url)
TOKEN="$HEADER.$PAYLOAD.$SIG"

curl -s --request POST \
  --url 'https://api.dasch.swiss/v3/projects/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/exports' \
  --header "Authorization: Bearer $TOKEN"
```

An export a service created reports `createdBy` as `urn:dsp:service:<name>` in its status; a SystemAdmin's
export reports the user's IRI.

### Conflicts and recovery

The server generates one export at a time, for SystemAdmins and all services together. Finished exports never block a
trigger.

- **`409 export_exists`** on trigger: an export is being generated, the service's own or anyone else's, and the error
  details carry its `id` and project. Check that export's status:
    - If the status answers, the export is the service's own. This is how a service recovers after a crash: poll
      that export until it is `completed` or `failed`, then use it or trigger again.
    - If the status answers `404 export_not_found`, the export is someone else's. Give up for this run and retry on
      the next one; do not loop.
- **A lost export id**: `GET /v3/projects/exports` lists the service's own exports in every state, newest first.
- **`409 export_in_progress`** on delete or download of an own export that is still running: poll the status until
  it is `completed` or `failed`, then delete. Downloading a failed export answers `409 export_failed`.
- **`404 export_not_found`** on status, download or delete: there is no such export, it was
  [deleted automatically](#how-long-an-export-is-kept), or it is not the service's. The cases are answered identically.

### Auditing and logs

Every export call by a service writes exactly one INFO line when the call ends, whether it succeeded or failed:

```text
Export service call: action=<action> outcome=<outcome> service=<name> kid=<kid> project_iri=<iri> requested_project_iri=<iri> export_id=<id> jti="<jti>"
```

- `action` is `export.list`, `export.create`, `export.status`, `export.download` or `export.delete`.
- `outcome` is `ok`, `not_owner`, `not_found`, `conflict`, `forbidden` or `error`. `forbidden` is a trigger with
  `includeAdmin=true`. `not_owner` and `not_found` give the client
  the same `404`; only the log tells them apart. A download is `ok` once its response stream has started, even if
  the transfer is cut off later.
- `project_iri` is the export's project when the export was found, otherwise the requested one;
  `requested_project_iri` is always the IRI from the path. `export_id` is the export's id, or the requested one;
  it is `-` on a trigger that created no export. The list has none of the three and shows `-` for each.
- `jti` comes last, quoted, cut to 256 characters, with control, line-separator and format characters replaced by
  spaces.

A request whose path does not decode (a malformed project IRI or export id) is rejected before this logging and
writes no line. SystemAdmin calls are logged as before.

The same calls set these attributes on the request's trace span: `dsp.service.name`, `dsp.service.kid`,
`dsp.service.action`, and `dsp.project.shortcode` when the project is known (the resolved project on trigger, the
project of the service's own export otherwise; never on a refused call). IRIs, export ids and `jti` are never span attributes.

Every rejected service token writes one WARN line, never the token itself:

```text
Service token rejected: reason=<category> kid=<kid or ->
```

The `kid` is shown only when it names a configured key. Only a token whose header parses and whose `alg` is exactly
`EdDSA` is treated as a service token; any other token is handled as a user's token and gets `401` without this
line. The categories:

| Reason | Cause |
| --- | --- |
| `disabled` | No key is configured on this server. |
| `unknown_kid` | The `kid` is missing or names no configured key. |
| `bad_signature` | The token is not a valid EdDSA JWS: a malformed part, a `crit` header, bad encoding, an unreadable payload or a signature that does not verify. |
| `bad_claims` | `iss` or `sub` is not the key's name; `iat`, `exp` or `jti` is missing; `exp` is before `iat`; or `iat` is more than 30 seconds ahead. |
| `bad_audience` | `aud` does not name this server. |
| `lifetime_too_long` | `exp - iat` exceeds 15 minutes. |
| `expired` | `exp` passed more than 30 seconds ago. |

## Feature Flag (Import Only)

The import endpoints are gated behind the
[`allow-import-migration-bagit` feature flag](../../04-publishing-deployment/configuration.md#allow-import-migration-bagit).
When disabled, import endpoints return `404 Not Found`.

Export endpoints are always available and not gated by a feature flag.

## Export Options

Both options are query parameters of the trigger, `POST /v3/projects/{projectIri}/exports`, and default to `false`.

| Option | When `true` |
| --- | --- |
| `skipAssets` | The binary assets are left out. |
| `includeAdmin` | The export also holds `admin.nq` and `permission.nq`. Only a system administrator may set it. |

The status of an export, in the response of the trigger and of the status endpoint, says in the boolean
`includesAdmin` whether the export holds the admin and permission data. The value survives a restart of the server.
An export whose stored task does not record it counts as holding them. In the same way `includesAssets` says whether
the export was requested with the binary assets. A completed export also reports the size of its zip file in bytes, as
`sizeInBytes`. The status of an import has none of these fields.

`data.nq` names the users who created resources and values by their IRI, in every export.

## Export Format

Exports are packaged as [BagIt](https://www.rfc-editor.org/rfc/rfc8493) zip archives containing:

```
bagit.txt
bag-info.txt
manifest-sha512.txt
tagmanifest-sha512.txt
data/
  rdf/
    ontology-1.nq      # Project ontologies (one file per ontology)
    ontology-2.nq
    data.nq             # Project data graph (resources, values, links)
    admin.nq            # Admin data (project record, groups, users); only with includeAdmin=true
    permission.nq       # Permission data; only with includeAdmin=true
  assets/               # Binary assets; not with skipAssets=true, nor if the project has none
    ab/cd/<asset id>.*  # The files of ingest's folder for the project, in the same subfolders
```

All RDF data is serialized as N-Quads and uses the internal knora-base schema.

Within the archive, the `data/rdf/` N-Quads are DEFLATE-compressed, while the files in `data/assets/` are stored
without effective compression: they are already-compressed media, so re-compressing them only wastes CPU.
The manifest lists every asset file with its checksum.

The `bag-info.txt` file includes metadata fields:

| Field                  | Description                                     |
| ---------------------- | ----------------------------------------------- |
| `Source-Organization`  | Always `DaSCH Service Platform`                 |
| `External-Identifier`  | The project IRI                                 |
| `Bagging-Date`         | Date the export was created                     |
| `KnoraBase-Version`    | The knora-base ontology version (integer)       |
| `Dsp-Api-Version`      | The dsp-api version that created the export     |
| `Source-Server`        | The hostname of the source server               |
| `Assets`               | `included`, `skipped` or `none`, see below      |

`Assets` says why an export has files in `data/assets/` or not:

- `included`: it holds all files that ingest has for the project.
- `skipped`: it was requested with `skipAssets=true`.
- `none`: ingest has no file for the project.

An export without the field `Assets` is in the old format, which has the assets in an inner zip,
`data/assets/assets.zip`. It can still be imported.

## Key Behaviors

All operations are **asynchronous**. Triggering an export or import returns `202 Accepted` with a task ID.
Poll the status endpoint until `status` is `completed` or `failed`.
The `status` field is one of: `in_progress`, `completed`, `failed`.

Only **one export is generated at a time** on this server. A trigger during that time returns `409 Conflict` with
error code `export_exists` and the running export's `id` and project IRI in the error details. Any number of finished
exports can exist beside it; see [How long an export is kept](#how-long-an-export-is-kept).

Only **one import task of each kind** can exist at a time, server-wide. Delete the previous task before triggering a
new one. Attempting to create a second returns `409 Conflict` with the existing task's `id` and the owning project's
IRI in the error details.

Only **one import runs at a time** on this server, whether it is a bulk import or a migration import. A second import
is rejected with `409 Conflict` and error code `import_running`. The slot check runs before the `import_exists` check,
and the request validation checks of the endpoint (`400`, `404`) still run before it. The error body and the
difference between the slot and the task's lifetime are described in
[Project Data Import](project-data-import.md#key-behaviors).

Export status, delete and download resolve the task by its `exportId` alone; the `{projectIri}` in the path is not
used for the lookup and does not have to resolve to an existing project. An export therefore stays inspectable and
deletable after its project has been erased.

The import endpoint requires the `{projectIri}` in the URL to match the `External-Identifier` in the BagIt `bag-info.txt`. The request body is the zip file with content type `application/zip`.

An import `POST` that gets a non-2xx response and declares a `Content-Length` above 1 MiB closes the connection (`Connection: close`), because the unread body is still on the wire. Open a new connection for the next request.

Downloads are only available for completed exports. Attempting to download an in-progress or failed export returns `409 Conflict`.

A completed or failed export can be deleted at any time, also while it is being downloaded: it is gone for every
endpoint at once, and the running download still gets the whole file.

An export that does not succeed ends as `failed`, with the reason in `errorMessage`, and keeps no files. An export or
import that was running when the server stopped is `failed` after the restart.

### How long an export is kept

An export is kept until someone deletes it or one of these rules does:

- **Replaced by a newer one.** Once an export has completed, the earlier ones of the same kind are deleted. Exports are of the same kind
  when they have the same project, the same choice of assets and of admin data, and the same owner. All SystemAdmins together are one
  owner; each trusted service is its own. Until the new export has completed, and if it fails, the previous completed one stays.
  A failed export is deleted once a newer one of its kind has completed or failed.
- **Over the disk budget.** While the completed exports together are larger than the server's
  [export budget](../../04-publishing-deployment/configuration.md#export-budget), the oldest are deleted.
- **After 30 days.** An export is deleted 30 days after it completed or failed, also if it is the only one.
- **Making room on the disk.** When a new export does not fit on the disk, the oldest completed ones are deleted until it
  does; see [When the disk is full](#when-the-disk-is-full).

Two things are protected:

- An export that is being generated or downloaded is not deleted by any of these rules. A download counts from the request; if the transfer does
  not start within one minute, it stops counting.
- The newest completed export of the server is never deleted for the budget, even if it alone is larger.

Protected exports count towards the budget, so younger unprotected ones can be deleted in their place. The exception is
an export that has been replaced or is older than 30 days and stays only until its download ends: it does not count.
Room is made when an export needs it. The other rules are applied whenever an export ends, a download ends or an export is
deleted, when the server starts, and every hour. So a trusted service should download its export right after it completed.

### When the disk is full

An export needs free disk space for the project's assets and its RDF data, and 1 GiB must stay free beyond that. The
server checks this before it copies anything and again before it packs the assets. If the space does not suffice, it
deletes completed exports, oldest first, until the new one fits. Only exports being downloaded are spared: the newest
completed export, the previous one of the same kind and those of trusted services can go too. If even that would not make
enough room, nothing is deleted.

The export then ends as `failed` with a message that says so, and also when the disk runs full while it is written. This
includes the case that the RDF data alone fills the disk: its size is not known before it is collected, so no room is made
for it. The exports deleted to make room are not restored if the new one fails later. To make room yourself:

1. List the exports with `GET /v3/projects/exports`; `sizeInBytes` shows what each one takes.
2. Delete those no longer needed with `DELETE /v3/projects/{projectIri}/exports/{exportId}`.
3. Trigger the export again.

If this happens repeatedly, lower the export budget or enlarge the volume. An import never deletes exports to make room.

An import needs space as well: the unpacked bag must fit into the storage location with 1 GiB to spare. Unpacking stops
at that size, even if the zip states smaller sizes for its files. The assets are then moved into the asset folder one by
one. If it is on the same disk, only the largest asset must fit there in addition, because a move between two mounts
of one disk copies the file before it deletes the source. If it is on another disk, all assets must fit there. Both
need 1 GiB to spare as well. Otherwise the import ends as `failed`.

### What an import writes, and repeating it

An import validates everything first, then stores the assets and uploads the RDF data last. The RDF data upload to Fuseki
is **atomic**: all NQ files are streamed as a single POST request. If the upload fails, no partial data is written to
the triplestore.

A failed or interrupted import can be repeated once its task is deleted. If assets were already stored, they stay, because
after a timeout or a crash the server cannot know whether the RDF data arrived. The next import of the same project
replaces them. If the project did arrive, the next import fails because the project exists, and changes nothing.

## Import Validation

The import performs several layers of validation before writing any data to the triplestore.

### BagIt Integrity

The BagIt package is validated against its manifest checksums. Corrupt or incomplete archives are rejected.

### Admin Data

The bag must contain `admin.nq`. An export made without `includeAdmin=true` lacks it, and its import **fails** with a
message that says how to get a complete one: a system administrator creates the export on the source server with
`includeAdmin=true`, as the `migration` command of dsp-tools does.

### Assets

| Bag | Import |
| --- | --- |
| `Assets: included`, with files in `data/assets/` | imports them |
| `Assets: included`, without files | fails |
| `Assets: skipped` or `Assets: none` | imports without assets and logs it |
| no field `Assets`, with `data/assets/assets.zip` | imports the files of the inner zip |
| no field `Assets`, without `assets.zip` | imports without assets and logs a warning, because the bag does not say why |

The import also fails, before it changes anything, if ingest already has files for the project's shortcode, unless a
failed import of the same project left them. Someone then has to erase or move them first. If the assets cannot be
stored, the import fails and uploads no RDF data.

A bag may have at most one million files. A payload manifest (`manifest-*.txt`) may have at most 512 MiB,
any other tag file at most 10 MiB.

### Version Compatibility

The `KnoraBase-Version` in the bag must exactly match the target instance. A mismatch **fails the import**.
A `Dsp-Api-Version` mismatch only produces a warning in the server logs and does not block the import.

### Project and Group Uniqueness

The import fails if:

- A project with the same IRI already exists on the target instance.
- A project with the same shortcode already exists on the target instance.
- Any group defined in the export already exists on the target instance.

### SHACL Validation

The import validates all files using SHACL shapes. It validates in two steps:

1. The ontology files are validated against the ontology shapes.
2. The data files (`admin.nq`, `data.nq`, `permission.nq`) are validated against `data-shapes.ttl` and the migration-mode shapes.

The ontology check verifies that:

- Each project ontology has 1-5 `rdfs:label` values with valid language tags (`en`, `de`, `fr`, `it`, `rm`), unique per language, and single-line.
- Each project ontology is attached to the correct project IRI and has a `lastModificationDate`.
- Each resource class and property has 1-5 labels with valid language tags.

The data check has these consequences:

- A bag is rejected if a resource or value is attached to the built-in SystemUser or AnonymousUser.
- A bag is rejected if a resource or value is attached to a user that is not in the bag's `admin.nq`.
- A previous value needs no `hasPermissions`.
- A list value is rejected if its `valueHasListNode` is not an existing `knora-base:ListNode` or is a root node.

Each NQuad file must also be valid N-Quads and contain exactly one named graph.

### User Handling

The import handles users referenced in the export with the following logic. User merging is always additive — existing group memberships or user profile data (e.g. name) on the target instance will never be overwritten.

**Built-in users** (SystemUser, AnonymousUser) are stripped from the admin data since they already exist on every instance.

**For each remaining user**, the import looks up by IRI, email, and username:

| Lookup Result | Behavior |
| --- | --- |
| **Found by IRI** | Verifies that email and username match the existing user. Logs warnings for profile differences (e.g. name). Strips the user's profile triples from the export data and keeps only memberships scoped to the imported project (e.g. `isInProject`, `isInGroup`). Because the triplestore upload is additive, the user's existing data and memberships in other projects on the target instance are not affected. |
| **Not found at all** | Creates the user as a new user. Strips `isInSystemAdminGroup` (set to `false`) — defense-in-depth, since the export already sets the flag to `false` (see *System administrators* below). Removes any cross-project memberships. |
| **No IRI match, but email or username collision** | Fails with an error message identifying the conflict. |

**Root user**: If the export contains the root user (either as an existing user match or as a new user), the import **fails**. Resources referencing the root user require pre-migration cleanup before import. See [Root User Cleanup](../../10-migration-guides/root-user-cleanup.md) for instructions.

**System administrators**: Project members or project admins who also belong to the SystemAdmin group on the source instance are included in the export, but the `isInSystemAdminGroup` flag is set to `false` in the exported admin data. System-admin membership is a property of the source instance and does not carry over to the target instance.

**Cross-project membership scoping**: Both export and import strip cross-project membership triples to ensure the package is self-contained:

- `isInProject` references to other projects are removed.
- `isInGroup` references to groups not belonging to the exported project are removed.
- `isInProjectAdminGroup` references to other projects are removed.

### Permissions

Permission data from `permission.nq` is preserved as-is during import. No transformation or rewriting is applied. The export already scopes permissions to the exported project, so the imported permissions match the source instance exactly.

## Typical Workflow

A typical migration workflow using `curl`:

### 1. Export from Source Server

```bash
# Trigger export; includeAdmin=true because the import needs the admin data
curl -s --request POST \
  --url 'https://source-server/v3/projects/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/exports?includeAdmin=true' \
  --header 'Authorization: Bearer <source-jwt>'
# Response: {"id": "<exportId>", "status": "in_progress", "includesAdmin": true, "includesAssets": true, ...}

# Poll status until completed
curl -s --request GET \
  --url 'https://source-server/v3/projects/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/exports/<exportId>' \
  --header 'Authorization: Bearer <source-jwt>'
# Response: {"status": "completed", "sizeInBytes": 123456789, ...}

# Download
curl --request GET \
  --url 'https://source-server/v3/projects/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/exports/<exportId>/download' \
  --header 'Authorization: Bearer <source-jwt>' \
  --output project-export.zip
```

### 2. Import to Target Server

```bash
# Upload and trigger import
curl -s --request POST \
  --url 'https://target-server/v3/projects/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/imports' \
  --header 'Authorization: Bearer <target-jwt>' \
  --header 'Content-Type: application/zip' \
  --data-binary @project-export.zip
# Response: {"id": "<importId>", "status": "in_progress", ...}

# Poll status until completed
curl -s --request GET \
  --url 'https://target-server/v3/projects/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/imports/<importId>' \
  --header 'Authorization: Bearer <target-jwt>'
# Response: {"status": "completed", ...}
```

### 3. Cleanup

```bash
# Delete export on source server
curl --request DELETE \
  --url 'https://source-server/v3/projects/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/exports/<exportId>' \
  --header 'Authorization: Bearer <source-jwt>'

# Delete import on target server
curl --request DELETE \
  --url 'https://target-server/v3/projects/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/imports/<importId>' \
  --header 'Authorization: Bearer <target-jwt>'
```

The downloaded zip holds email addresses and password hashes. Keep it private and delete it after the import, also on the server, which deletes it only after 30 days.

## Limitations

- **No cross-version compatibility**: Export and import require the same `KnoraBase-Version`.
- **Project must not exist on target**: The import fails if the project IRI or shortcode already exists.
- **One export at a time**: Only one export is generated at a time, server-wide.
- **One import task at a time**: Only one import task of each kind can exist server-wide. Delete the previous task before triggering a new one.
- **One import at a time**: An import is rejected with `import_running` while another import, of either kind, runs on this server. See [Project Data Import](project-data-import.md#key-behaviors).
- **No payload size limit**: The migration import accepts a bag of any size that fits on the disk, with up to one million files. A very large bag can exhaust the API heap during validation, because the data files load into the validation model.
- **Root user references**: Projects where resources or values reference the root user cannot be imported directly. The references must be reassigned before export.
- **Assets**: If ingest has no assets for the project, the export continues without them and says so in `bag-info.txt`.
- **No import into an older version**: A DSP-API version that does not know the field `Assets` imports an export that has the field
  without its assets, and reports success. See the [migration guide](../../10-migration-guides/export-format.md).
