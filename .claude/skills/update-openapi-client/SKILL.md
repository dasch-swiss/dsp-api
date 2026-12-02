---
name: update-openapi-client
description: Regenerate the generated OpenAPI client from the dsp-api spec, and diagnose a failing check-openapi-sync. Use when the vendored dsp-api_spec.yaml needs updating, when consuming dsp-api changes in DSP-APP, or when check-openapi-sync / dev-server E2E goes red after an API change.
allowed-tools: Bash, Read, Edit, Glob, Grep
---

# Update the generated OpenAPI client

## Commands

Run from `frontend/` in the `frontend` dev shell (direnv loads it there):

- `just openapi-generate` - Generate the client with Bazel from the vendored spec, refresh the
  file manifest the Bazel action declares (`frontend/tools/openapi/openapi_files.bzl`), and copy the client
  to `frontend/libs/vre/3rd-party-services/open-api/src/generated/` for the IDE
- `just openapi-check` - Smart diff check ignoring metadata (same logic as CI); `--verbose` shows
  the differences
- `just openapi-update` - Download the dev API's spec and regenerate the client (one command)
- The vendored spec is `frontend/libs/vre/3rd-party-services/open-api/dsp-api_spec.yaml`
- Smart diff via `frontend/scripts/check-openapi-sync.sh` ignores metadata changes
- Only fails on meaningful changes (endpoints, schemas, parameters)
- Commit the spec and, when files were added or removed, `frontend/tools/openapi/openapi_files.bzl`;
  the generated client under `src/generated/` is gitignored and Bazel never reads it

**Deploy coupling — when a red check is expected:** the sync check compares the vendored spec
against the **live dev API** (`https://api.dev.dasch.swiss/api/docs/docs.yaml`), not against a
dsp-api branch. A spec that consumes dsp-api changes which are merged but **not yet deployed to dev**
will therefore fail `check-openapi-sync` (and dev-server E2E) **by design** until the API deploy
lands. The check runs on `main` and a weekday schedule
(`.github/workflows/app-openapi-sync.yml`), not on feature branches. Do not "fix" the spec to silence it. Sequence for an API change the client consumes:
merge the dsp-api PR → wait for the dev deploy → run `just openapi-update` → CI turns green.
