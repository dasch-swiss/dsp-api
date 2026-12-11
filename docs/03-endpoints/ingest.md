# Ingest Endpoints

Ingest stores the files of assets (the original, its derivatives and the asset metadata) and runs the bulk ingest,
asset export and import, and the asset maintenance actions. It is part of DSP-API and is served by the API under the
`/ingest/` path prefix, on the same host and port as every other DSP-API route.

| Routes                                              | Purpose                                               |
|-----------------------------------------------------|-------------------------------------------------------|
| `/ingest/projects/{shortcode}/assets/...`           | upload an asset, read its metadata, download original |
| `/ingest/projects/{shortcode}/bulk-ingest`          | bulk ingest from the ingest temp directory            |
| `/ingest/projects/{shortcode}/export`, `/import`    | asset export and import of a project                  |
| `/ingest/maintenance/...`, `/ingest/report/...`     | maintenance actions and reports (system admin)        |
| `/ingest/health`, `/ingest/info`, `/ingest/metrics` | health, version and metrics (public)                  |

For example, an upload of `image.jpg` into project `0001` on a local stack is
`POST http://localhost:3333/ingest/projects/0001/assets/ingest/image.jpg`.

## Compatibility with `ingest.<domain>`

Ingest used to run as a separate service at `https://ingest.<domain>`, without the `/ingest/` prefix. On the DaSCH
servers that address forwards `https://ingest.<domain>/<path>` to `/ingest/<path>` of the API, so existing clients
keep working. New clients should call the API host with the prefix. The separate Swagger UI at
`https://ingest.<domain>/docs` is gone; see [Endpoint reference](#endpoint-reference).

## Authentication

Secured ingest routes take a `Bearer` token in the `Authorization` header, the token DSP-API issues at login. Cookies
and HTTP basic authentication are not accepted. A request without a valid token, or whose token lacks the scope the
route requires, answers `401`. The original download (`GET .../assets/{assetId}/original`) also accepts anonymous
requests and answers according to the asset's permissions. `/ingest/health`, `/ingest/info` and `/ingest/metrics`
are public; `/ingest/metrics` returns the metrics of the whole API process.

## Accepted file extensions

An upload's filename must end in one of these extensions, in any case. Any other extension, GIF included, is
answered with `400`, and the reason names the extension and lists the accepted ones. A filename with path
information, such as a `/`, is answered with `400` too.

| File type     | Extensions                                                        |
|---------------|-------------------------------------------------------------------|
| Still image   | `jp2`, `jpeg`, `jpg`, `jpx`, `png`, `tif`, `tiff`                 |
| SVG image     | `svg`                                                             |
| Moving image  | `mp4`                                                             |
| Audio         | `mp3`, `mpeg`, `wav`                                              |
| Archive       | `7z`, `gz`, `gzip`, `tar`, `tar.gz`, `tgz`, `z`, `zip`            |
| Office, table | `csv`, `doc`, `docx`, `epub`, `pdf`, `ppt`, `pptx`, `xls`, `xlsx` |
| Text          | `htm`, `html`, `json`, `odd`, `rng`, `txt`, `xml`, `xsd`, `xsl`   |

## Uploads larger than 1 MiB

An upload body larger than 1 MiB must declare its size in a `Content-Length` header; the API then streams it to
storage. A larger body sent with chunked transfer encoding (no `Content-Length`) is rejected with `413`.

## Interrupted uploads

An upload can be cut off before it finishes, for example when DSP-API stops while the upload is still running, or
when the client's connection drops. Such an upload fails: it never gets a `2xx` answer, and often no answer at all.
It leaves nothing behind. No asset is created, the asset files written so far are removed, and the partly received
file is deleted, at the latest when DSP-API starts again. Retry the upload; it gets a new asset ID. Only when
DSP-API is killed outright, without the chance to stop, can asset files of the cut-off upload remain on the server;
no resource refers to them.

Only a `2xx` answer means the asset was ingested. While DSP-API stops, new uploads are refused with a `503`, see
[Service Unavailable](service-unavailable.md).

A file being uploaded to the import folder of a bulk ingest is the exception: a partial file stays there. Upload it
again before starting the bulk ingest.

## Errors

The ingest routes, except `/ingest/health`, `/ingest/info` and `/ingest/metrics`, answer these failures with a JSON
body. `401`, `403`, `404` and `409` keep their own bodies.

| Status | Meaning                                                                 | Body                                        |
|--------|-------------------------------------------------------------------------|---------------------------------------------|
| `400`  | The request is malformed, for example an empty upload                   | `errors`: a list of `argument` and `reason` |
| `422`  | The request is well-formed, but the file content cannot be ingested     | `correlation_id`, `error_code`, `message`   |
| `500`  | An internal error; the message is fixed text and holds no server detail | `correlation_id`, `error_code`, `message`   |

The `422` and `500` bodies have the same fields:

```json
{
  "correlation_id": "0af7651916cd43dd8448eb211c80319c",
  "error_code": "unsupported_format",
  "message": "File image.tif is not a supported file."
}
```

- `correlation_id` identifies the request in the DSP-API logs and traces. Inside an API request it is the request's
  trace ID. Give it to DaSCH support when you report a failure.
- `error_code` is a stable, machine-readable code. Clients decide on it, not on `message`.
- `message` is for people. It names the uploaded file, never a path on the server.

DSP-API returns these `error_code` values:

| `error_code`              | Status | Meaning                                                                  |
|---------------------------|--------|--------------------------------------------------------------------------|
| `internal`                | `500`  | An unexpected failure; the cause is in the logs under the correlation ID |
| `unsupported_format`      | `422`  | The file type is not supported                                           |
| `image_too_large`         | `422`  | The image header declares more pixels than the server accepts            |
| `image_header_unreadable` | `422`  | The server limits image size and cannot read the size from the header    |
| `sipi_killed`             | `500`  | The image conversion was stopped, usually because it ran out of memory   |
| `sipi_crashed`            | `500`  | The image conversion crashed                                             |
| `sipi_no_report`          | `500`  | The image conversion failed without a report                             |

When the image conversion reports its own error, its `error_code` is passed through. It answers `422` when the
uploaded file cannot be read (`decode_failed`, `unsupported_format`, `malformed_input`, `metadata_parse_failed`),
and `500` otherwise.

A file that fails in a bulk ingest gets no HTTP answer: it is logged once with its path in the import folder, its own
`correlation_id` and its `error_code`, as a warning when its content is rejected and as an error otherwise.

### Results of a bulk ingest

A bulk ingest writes two CSV files, which the uploader reads once the bulk ingest has finished:

| Route                                                      | Columns                                      | Rows                      |
|------------------------------------------------------------|----------------------------------------------|---------------------------|
| `GET /ingest/projects/{shortcode}/bulk-ingest/mapping.csv` | `original,derivative`                        | one per ingested file     |
| `GET /ingest/projects/{shortcode}/bulk-ingest/failed.csv`  | `original,error_code,message,correlation_id` | one per failed file       |

- `original` is the file's path in the import folder.
- `error_code`, `message` and `correlation_id` are those an upload of the file alone gets in its `422` or `500`
  body (see above). `message` never holds a path on the server.
- `failed.csv` lists the failures of the last bulk ingest only; it has just its header row when no file failed.
  Files the bulk ingest skips because their type is not supported are in neither file.
- Both routes need the same authorization, answer `409` while a bulk ingest runs for the project and `404` when the
  project has no result file. `POST .../bulk-ingest/finalize` deletes both files.

## Endpoint reference

The ingest endpoints are part of the API's [OpenAPI documentation](openapi.md), under the paths starting with
`/ingest/` (tags `projects`, `assets`, `bulk-ingest`, `import/export`, `maintenance` and `monitoring`).
