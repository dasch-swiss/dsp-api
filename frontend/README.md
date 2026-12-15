# DSP-APP and DSP-JS

[![Github](https://img.shields.io/github/v/tag/dasch-swiss/dsp-api?include_prereleases&label=Github%20tag)](https://github.com/dasch-swiss/dsp-api)
[![Docker](https://img.shields.io/docker/v/daschswiss/dsp-app?label=Docker%20image)](https://hub.docker.com/r/daschswiss/dsp-app)
[![CI](https://github.com/dasch-swiss/dsp-api/workflows/App%20CI/badge.svg)](https://github.com/dasch-swiss/dsp-api/actions?query=workflow%3A%22App+CI%22)

DSP-APP is the user interface for the [DaSCH Service Platform](https://dasch.swiss) — a software framework for storing, sharing, and working with primary resources and data in the humanities. It connects to [DSP-API](https://github.com/dasch-swiss/dsp-api) via [DSP-JS](libs/dsp-js/) and is released under the [GNU Affero General Public License](http://www.gnu.org/licenses/agpl-3.0.en.html).

`frontend/` is built on:

- **Bazel** — Version pinned in `.bazelversion`; every command is a `just` recipe
- **Angular** — See [package.json](https://github.com/dasch-swiss/dsp-api/blob/main/frontend/package.json) for current version
- **Node.js** — Version pinned in `MODULE.bazel`

## Quick Start

Clone [dsp-api](https://github.com/dasch-swiss/dsp-api) and run `direnv allow` at the repository root and once in `frontend/`. `frontend/` loads the `frontend` dev shell (`use flake ..#frontend`); it provides Bazel, just, pnpm and Node. Both shells share the one Bazel output base and set different environments, so switching between them discards Bazel's analysis cache once. Then, in `frontend/`:

```shell
just install   # npm dependencies from pnpm-lock.yaml
just test      # every Bazel test target
```

Requires a running [DSP-API](https://github.com/dasch-swiss/dsp-api) backend. `just e2e-stack-up` builds the API, Sipi and Fuseki images from the checkout and starts
it from the repository root with a fresh test database and `just e2e-stack-down` stops it.

Every PR that touches `apps/dsp-app/src/` or `libs/` gets an automatic live preview deployed to Google Cloud Run once it is ready for review — the URL is posted as a PR comment. It links the preview through the [preview router](https://github.com/dasch-swiss/dsp-api/blob/main/tools/preview-router/README.md), one host for every preview, so the browser offers the DEV login saved on any of them. A draft PR gets no preview on its own; trigger one for its branch manually via the [PR Preview](https://github.com/dasch-swiss/dsp-api/actions/workflows/app-cloud-run-pr-preview.yml) workflow. To publish a Docker image directly from any branch (e.g. for a hotfix), trigger the [Publish from branch](https://github.com/dasch-swiss/dsp-api/actions/workflows/app-publish-from-branch.yml) workflow manually.

## Quick Commands

Most common operations for daily development:

| Task                            | Command                                  |
|---------------------------------|------------------------------------------|
| List every recipe               | `just help`                              |
| Run the Bazel tests             | `just test`                              |
| Run the tests a change affects  | `just test-files -- <paths>`             |
| Lint all projects               | `just lint`                              |
| Run the CI gate                 | `just ci`                                |
| Run E2E specs (stack up first)  | `just e2e <specs>`                       |
| Browse all component stories    | `just storybook`                         |
| Build static Storybook          | `just storybook-build`                   |
| Run Storybook interaction tests | `just storybook-test`                    |

For all available commands, see the [justfile](https://github.com/dasch-swiss/dsp-api/blob/main/frontend/justfile).

## Developer Guide

### Working with Individual Libraries

A library built by Bazel is tested with `just test //<package>/...`, for example
`just test //frontend/libs/dsp-js/...`.

Library path aliases are defined in [tsconfig.base.json](https://github.com/dasch-swiss/dsp-api/blob/main/frontend/tsconfig.base.json) under `paths`. Main VRE libraries use the `@dasch-swiss/vre/*` namespace.

### OpenAPI Client Generation

The TypeScript client for DSP-API is generated in a Bazel action from the OpenAPI spec of the API in the same checkout (`//modules/webapi:openapi_spec`).

```shell
just openapi-generate  # Refresh the generated file list and copy the client to the gitignored src/generated for the IDE
```

See [OpenAPI Client README](https://github.com/dasch-swiss/dsp-api/blob/main/frontend/libs/vre/3rd-party-services/open-api/README.md) for full details.

### Local Observability

Run a Grafana stack alongside the app to view Faro telemetry (logs, traces, Web Vitals):

```shell
docker compose -f docker-compose.observability.yml up -d
```

Grafana is available at [http://localhost:3001](http://localhost:3001) (credentials: `admin`/`admin`). Includes Loki (logs), Tempo (traces), and Mimir (metrics).

To stop: `docker compose -f docker-compose.observability.yml down`

## Storybook

A single global [Storybook](https://storybook.js.org/) instance aggregates stories from all libraries and apps:

```shell
just storybook               # Serve the Bazel-built Storybook (http://localhost:4400)
just storybook-build         # Build it to bazel-bin/storybook/
just storybook-test          # Build, serve and run the story interaction tests
```

Stories are auto-discovered from any `*.stories.ts` file under `libs/` or `apps/` — no registration needed when adding new stories.

## Issues & Contributions

- [Developer docs](https://docs.dasch.swiss/DSP-APP/contribution)

To report an issue or contribute, contact us at [support@dasch.swiss](mailto:support@dasch.swiss).
