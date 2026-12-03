---
name: update-openapi-client
description: Regenerate the app's OpenAPI client after a dsp-api endpoint change, and fix a failing `openapi_files_test` or a `:generated` build that misses a generated file. Use when an API change adds, removes or renames an endpoint or a model, when consuming a new endpoint in DSP-APP, or when `DSP-APP Unit tests` goes red on an API PR.
allowed-tools: Bash, Read, Edit, Glob, Grep
---

# Update the generated OpenAPI client

The client is generated at build time from the API in the same checkout: `//modules/webapi:openapi_spec` renders the API's OpenAPI spec, and `//frontend/libs/vre/3rd-party-services/open-api:generated` runs openapi-generator on it. No spec is committed: an endpoint and its use in the app land in one PR.

## After changing an endpoint

1. Change the endpoint in `modules/webapi` (or `modules/ingest`).
2. From `frontend/`, in the `frontend` dev shell: `just openapi-generate`. It builds the client, rewrites `frontend/tools/openapi/openapi_files.bzl` (the file list `ng_project` needs by name) and copies the client to `frontend/libs/vre/3rd-party-services/open-api/src/generated/` (gitignored) for the IDE.
3. Commit `openapi_files.bzl` when it changed, that is when a model or service file was added or removed. The generated client itself is never committed.
4. Adapt the app's call sites in the same PR. `DSP-APP Unit tests` and `DSP-APP E2E tests` run for API changes and build the app against this client.

## When a check fails

- **`//frontend/tools/openapi:openapi_files_test` fails**, or `:generated` reports a missing output: the spec gained or lost a generated file and `openapi_files.bzl` is stale. Run step 2 and commit the list; never edit the list by hand.
- **The spec or the client changes on every build:** an endpoint's `.example(...)` is not a constant; make it one (`CONVENTIONS.md`).
- **The app's E2E fails after an API change:** E2E runs against the images built from the same checkout (`just e2e-images-load`), so the failure belongs to this PR's API, not to DEV's.
