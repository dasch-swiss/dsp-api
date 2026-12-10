# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working under `frontend/` of dsp-api. Commands run from `frontend/` in the `frontend` dev shell (`direnv allow` in `frontend/`, or `nix develop ..#frontend`).

## Claude Code Operating Rules

### 1. Planning & Execution

- Ask before bundling unrelated scopes in one change (e.g. a refactor riding along a feature); tests that belong to the change are part of its scope.

### 2. Proposing Solutions

- If user instructions conflict with conventions or principles, seek clarification.

### 3. Testing Guidelines

- Add tests only within the **scope of the task**.  
- Avoid over-testing or redundant tests; check existing coverage first.  
- Cover meaningful edge cases and ensure regression safety.  
- Follow repository test conventions unless directed otherwise.  
- Suggest tests for unrelated components only as follow-up items.

## Project Overview

`frontend/` holds the browser client of the DaSCH Service Platform (DSP) inside the dsp-api repository. DSP is a digital humanities platform for storing, sharing, and working with primary research resources and data. Built with Angular and Node.js (see [package.json](package.json) for current versions); Bazel builds and tests it, and `just` recipes are the entry points.

The main application is **DSP-APP** - a user interface for the Swiss National Data and Service Center for the Humanities (DaSCH) research data repository, connecting to DSP-API backend and implementing DSP-JS client library.

## Essential Development Commands

Standard commands are `just` recipes (`just --list`); `just test-files -- <paths>` runs only the Jest targets that depend on those paths; the OpenAPI client is generated at build time from `//modules/webapi:openapi_spec`, and a change that adds or removes a generated file runs `just openapi-generate` and commits `tools/openapi/openapi_files.bzl` (the `/update-openapi-client` skill).

## Coding Conventions

Read [`CONVENTIONS.md`](CONVENTIONS.md) before writing code: components, dependency injection, RxJS, library boundaries, styles, testing and commit conventions.
On demand: [`CONTEXT.md`](CONTEXT.md) for the domain vocabulary, [`ARCH-MAP.md`](ARCH-MAP.md) for libraries and their boundary rules, and [`REVIEW.md`](REVIEW.md) when reviewing.

## Architecture Overview

### Project Images

- Project cover images live in `apps/dsp-app/src/assets/images/project/width-500/` as `{shortcode}.webp` files
- Use the `/format-project-image` skill to add or update project images (handles resize, conversion, optimization)
- See [`apps/dsp-app/src/assets/images/project/CLAUDE.md`](apps/dsp-app/src/assets/images/project/CLAUDE.md) for detailed guidelines
- License captions are managed in `libs/vre/pages/project/project/src/lib/description/license-captions-mapping.ts`

## Development Notes

### Storybook Convention

Story placement, titles, `play()` assertions, `argTypes`, and which stories to stub when a container gains a dependency: [`CONVENTIONS.md`](CONVENTIONS.md) § Storybook Convention.

### Internationalization

Multi-language support with translation files in:

- `apps/dsp-app/src/assets/i18n/` (de.json, en.json, fr.json, it.json)
- Romansh (`rm`) has no file; it is bound to English at runtime by the fallback loader (`apps/dsp-app/src/app/i18n-fallback-translate-loader.ts`). See DEV-6629.

## DSP-JS Client Library (`libs/dsp-js`)

**@dasch-swiss/dsp-js** is the primary API client library for communicating with DSP-API backend. It's located at `libs/dsp-js/` and is deeply integrated throughout the application. The library is also published to NPM for external consumers.

### JSON-LD Gotchas (custom v2 endpoints)

- **Single values arrive as scalars, not arrays.** JSON-LD compaction emits
  `"prop": "value"` for one value and `"prop": ["a", "b"]` for several. A model field typed
  `string[]` must use a coercing converter — do not assume an array. Reuse the existing
  converters in `libs/dsp-js/src/models/v2/custom-converters/`
  (e.g. `UnionStringArrayOfStringsConverter`, `StringOrArrayToArrayConverter`) instead of writing
  ad-hoc checks.
- **Set the Content-Type explicitly.** Requests to custom v2 endpoints must send
  `Content-Type: application/ld+json` — Angular's `HttpClient` defaults to `application/json`,
  which dsp-api rejects for JSON-LD payloads (precedent: `ResourceLegalV2ApiService`).

## Working with APIs

**Dual-client rule — know which client carries your data.** The app talks to dsp-api through
*two* clients, and a new API field must be added to whichever one the consuming code path uses:

- Domains read through **dsp-js models** (`ReadProject`, `ReadResource`, `CreateResource`, …)
  require changes to the dsp-js models in `libs/dsp-js/` — regenerating the OpenAPI client does
  **not** surface the field there. Project data, resources, and values go through dsp-js.
- Endpoints consumed through the **generated OpenAPI client** are generated from the API in the same checkout; a new endpoint or model needs only `just openapi-generate` and the refreshed `tools/openapi/openapi_files.bzl`, in the same PR as the API change.

If a new backend field "doesn't arrive" in the UI, check which client the reading code uses
before debugging further.
