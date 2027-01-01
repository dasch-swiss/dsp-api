---
dune_map: true
schema_version: 2
date: 2026-11-06
---

# ARCH-MAP

## Overview

DSP-APP is the Angular browser client for the DaSCH Service Platform, built with Bazel (frontend ADR-0007): one application (`apps/dsp-app`) composed from 28 libraries, one of which (`libs/dsp-js`) is also published to NPM, plus the shared Sass library `libs/vre/ui/styles`. Each is one Bazel package. The application shell holds only bootstrap, routing and configuration; every page lives in a `libs/vre/pages/*` library, and the resource viewer/editor is its own large library. The client talks to DSP-API through two separate clients, `libs/dsp-js` (hand-written, JSON-LD, the v2 surface) and `libs/vre/3rd-party-services/open-api` (generated at build time from the API's spec in the same checkout, the admin surface); knowing which one carries a given field is the single most load-bearing fact about this codebase. Vocabulary is defined in [CONTEXT.md](CONTEXT.md), which also records where UI wording deliberately differs from code wording. Component names below are the TypeScript path aliases from `tsconfig.base.json`, because that is what import statements match on; each entry also gives its Bazel package label, which is what `just test`, `just build` and `visibility` name. Paths in this map are relative to `frontend/`, and files outside it carry a `../` prefix (for example `../.github/workflows/app-ci.yml`, `../MODULE.bazel`).

**Depends on** and **Used by** list each package's declared Bazel dependencies on other workspace packages (`deps`, not `test_deps`), which equal its alias imports in runtime code plus `vre/ui/styles` for Sass. `*.spec.ts`, `*.stories.ts` and `stories.helpers.ts` are outside a library's compile, so a story-only edge appears nowhere in the build graph. Six exist today: `ui/string-literal`, `pages/ontology/ontology`, `pages/search/search-filters` and `pages/search/search` reach `core/session` from a story or a `stories.helpers.ts`, and `ui/nested-menu` reaches `core/config` and `shared/app-helper-services` the same way. frontend ADR-0001 decision 5 names the `ui/nested-menu` and `ui/string-literal` edges as examples of why stories are outside the boundary graph.

Load this file on demand for blast-radius and boundary questions. It is not meant to be read end to end.

## Components

### dsp-js

- **Bazel package**: `//frontend/libs/dsp-js`
- **Paths**: `libs/dsp-js/**`
- **Purpose**: The hand-written DSP-API client covering the v2 (JSON-LD) and admin surfaces, with the domain model as decorated classes. Also published to NPM, so its public surface is a external contract, not just an internal one.
- **Key entities**: `KnoraApiConnection`, `KnoraApiConfig`, `ReadResource`, `ReadValue`, `ReadOntology`, `ResourceClassDefinition`, `ResourcePropertyDefinition`, `IHasProperty`, `Cardinality`, `Constants`, `ListNodeV2`, `ReadProject`, `ReadUser`, `PermissionUtil`, `ResourcesConversionUtil`, `OntologyConversionUtil`, `ApiResponseError`, `KnoraApiConfigOptions`, `decideRetry`
- **Public interface**: `src/index.ts`, 240 named exports across 195 statements, no `export *`. Endpoints are reached only through `KnoraApiConnection` (`connection.v2.res`, `connection.admin.projectsEndpoint`); the endpoint classes, the caches and every converter are internal.
- **Local-context kit**: `src/models/v2/Constants.ts`, the target model file (for example `src/models/v2/resources/read/read-resource.ts`), a sibling converter in `src/models/v2/custom-converters/`, `test/data/api/v2/resources/testding.json`, `src/api/v2/resource/resources-endpoint.spec.ts`, `src/index.ts`, `src/models/v2/resources/ResourcesConversionUtil.ts`
- **Depends on**: none
- **Used by**: `dsp-app`, `vre/3rd-party-services/api`, `vre/core/config`, `vre/core/error-handler`, `vre/core/session`, `vre/pages/data-browser`, `vre/pages/ontology/list`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/search/advanced-search`, `vre/pages/search/search`, `vre/pages/search/search-filters`, `vre/pages/system/system`, `vre/pages/user-settings/user`, `vre/resource-editor/resource-editor`, `vre/shared/app-common`, `vre/shared/app-common-to-move`, `vre/shared/app-helper-services`, `vre/ui/date-picker`, `vre/ui/nested-menu`, `vre/ui/string-literal`, `vre/ui/ui`
- **Boundary rules**:
    - `import 'reflect-metadata'` must stay the first line of `src/index.ts`; json2typescript decorator registration depends on it. `structure`
    - `CHANGELOG.md` and the version in `package.json` are owned by release-please. Never hand-edit. `review`
    - A `@JsonProperty` without the third `true` (optional) argument throws whenever the key is absent, because `JsonConvert` runs `DISALLOW_NULL` with `CASE_STRICT`. New fields are optional unless the server always sends them. `docs-only`
    - Adding a field here is the only way a new v2 field reaches the UI. Regenerating the OpenAPI client does not surface it. `docs-only`
    - `decideRetry` (`src/api/operators/retryPolicy.ts`) is the one retry policy for requests DSP-API refused during a deploy: only a 503 with `Retry-After` (a write also needs `DSP-Not-Processed: true`), waiting `Retry-After` plus 0 to 30 % jitter; `isUpdateRefusal` in `vre/core/error-handler` reads the same contract, so the two change together; `Endpoint` applies it only when `KnoraApiConfigOptions.retryPolicy` is on (default off, so npm consumers see no change), and `dsp-app`'s HTTP interceptor applies the same function to `HttpClient`. The policy stays plain TypeScript, free of Angular. `review`
- **Durable state**:
    - `KnoraApiConfig.jsonWebToken`, a public mutable field on the config object shared by every endpoint. Writers: `AuthenticationEndpointV2` login and logout, plus three writers outside this library (see `vre/core/session`). Not single-writer, and the aliasing that makes it work is undocumented.
    - `GenericCache.cache`, `shareReplay` keyed observables, evicted only by `reloadItem`. `V2Endpoint.ontologyCache` and `.listNodeCache` are deprecated; production code constructs per-request `OntologyCache` instances instead, so there is effectively no cross-request ontology cache.
- **Fingerprint**: `f5d4679f1bc9`

### dsp-app

- **Bazel package**: `//frontend/apps/dsp-app`
- **Paths**: `apps/dsp-app/**`
    - exclude: `apps/dsp-app/cypress/**`
- **Purpose**: The application shell and composition root: runtime config loading, bootstrap, the single routing table, interceptors, global providers, and all i18n and image assets. It holds no page components.
- **Key entities**: `AppComponent`, `appConfig`, `routes`, `AuthGuard`, `SysAdminGuard`, `allowEduIdGuard`, `updateRetryInterceptorFn`, `authInterceptorFn`, `iiifWithCredentialsInterceptorFn`, `I18nFallbackTranslateLoader`, `CookieBannerComponent`, `buildTagFactory`
- **Public interface**: None. Nothing imports `@dsp-app/*`; this is a leaf consumer.
- **Local-context kit**: `src/main.ts`, `src/app/app.config.ts`, `src/app/main/http-interceptors/http-interceptors.ts`, `src/app/app.routes.ts`, `libs/vre/core/config/src/lib/app-config/app-constants.ts`, `src/assets/i18n/en.json`, `src/assets/i18n/CLAUDE.md`, `BUILD.bazel`
- **Depends on**: `dsp-js`, `vre/3rd-party-services/analytics`, `vre/3rd-party-services/open-api`, `vre/core/config`, `vre/core/error-handler`, `vre/core/session`, `vre/pages/ontology/list`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/search/advanced-search`, `vre/pages/search/search`, `vre/pages/system/system`, `vre/pages/user-settings/user`, `vre/resource-editor/resource-editor`, `vre/shared/app-help-page`, `vre/shared/app-helper-services`, `vre/ui/notification`, `vre/ui/styles`, `vre/ui/ui`
- **Used by**: none
- **Boundary rules**:
    - `src/app/app.routes.ts` is the only URL surface. `RouteConstants` in `vre/core/config` supplies the strings, and #3433 and #3437 took it from 74 members to 51 by deleting the dead ones. All 51 are now reachable, but three are referenced only from inside the class: `ontologyRelative` is composed into `ontologyEditorRelative`, and `projectParameter` and `resourceParameter` into `projectResourceRelative`. `app-constants.ts:59` warns about exactly this, so a repo-wide search for `RouteConstants.<member>` returning nothing is not evidence that the member is dead. `docs-only`
    - The edu-ID routes, `auth/callback` (`EduIdCallbackComponent`) and `my-profile/edu-id` (`EduIdClaimsComponent`), carry `allowEduIdGuard`, which sends the browser to the not-found page unless `featureFlags.allowEduIdLogin` is on; `auth/callback` is the app callback URL dsp-api redirects to, so its path is the value of dsp-api's `app.oidc.app-callback-url` (`../docs/04-publishing-deployment/configuration.md`). `static-analysis` (`allow-edu-id.guard.spec.ts`)
    - `updateRetryInterceptorFn` is the first entry of `httpInterceptors` (`src/app/main/http-interceptors/http-interceptors.ts`, guarded by its spec): each resend calls `next` again, so `authInterceptorFn` runs per attempt and the resent request carries the current token. `static-analysis`
    - Config is fetched at runtime by `src/main.ts` before `bootstrapApplication`, not compiled in. `src/environments/*` only selects which `src/config/config.<name>.json` to fetch. `structure`
    - i18n keys must exist in all four of `en/de/fr/it`. Romansh is bound to English at runtime by `src/app/i18n-fallback-translate-loader.ts` and has no file (DEV-6629). See `src/assets/i18n/CLAUDE.md`. `docs-only`
    - Project cover images are keyed by project shortcode at `src/assets/images/project/width-500/{shortcode}.webp`. See that directory's `CLAUDE.md`. `docs-only`
    - The bundle is `//frontend/apps/dsp-app:dist`, built per configuration (`just build <config>`, the `ENVIRONMENTS` dict in `BUILD.bazel`); the image is `//frontend/apps/dsp-app/image`. Its `i18n` target is visible to `vre/shared/app-help-page` as test data only, so no library compiles against the application. `structure`
- **Durable state**:
    - `localStorage['cookieBanner']`, written by `src/app/cookie-banner.component.ts`. The only localStorage key this component owns; the others are owned by libraries.
    - `window.Sentry`, set in `src/main.ts`.
- **Fingerprint**: `355cf5fac34d`

### dsp-app-e2e

- **Bazel package**: none; `just typecheck-e2e` and `just e2e <specs>` are its interface
- **Paths**: `apps/dsp-app/cypress/**`
- **Purpose**: The Cypress end-to-end suite: 20 specs across `logged-out-user`, `project-member`, `system-admin` and `performance`. It is recorded as its own component rather than folded into `dsp-app` because it is built and checked by a different toolchain from everything else in the frontend.
- **Key entities**: `projectPage`, `ontology-command`, `file-uploader`
- **Public interface**: None.
- **Local-context kit**: `apps/dsp-app/cypress.config.ts`, `apps/dsp-app/cypress/tsconfig.json`, `cypress/support/commands.ts`, `cypress/support/pages/project-page.ts`, `../.github/workflows/app-ci.yml` (the `dsp-app-e2e-tests` job)
- **Depends on**: none in the build graph. The specs import `dsp-js` and `vre/3rd-party-services/open-api` type-only, through their `@dasch-swiss/*` aliases; those edges are not Bazel deps, so the two entries do not list this one under Used by.
- **Used by**: none
- **Boundary rules**:
    - The suite is no Bazel target: Cypress, its browser and the dsp-api stack are not hermetic. `just e2e <specs>` builds `//frontend/apps/dsp-app:dist` with Bazel, serves it on port 4200, runs `pnpm exec cypress run` over the specs and stops the server; `just e2e-stack-up` brings up the stack from the repository root (`repo_root := ".."` in the `justfile`). `just e2e-stack-up` is `just e2e-images-load` (builds the API, Sipi and Fuseki images from the checkout, loads them at the `:latest` tags `docker-compose.yml` runs, and records the API image's id), then `just e2e-stack-start`, then `just e2e-stack-wait`, which fails when the api container runs another image than the recorded one; CI's `dsp-app-e2e-tests` job loads the images in their own step, runs the start in the background, type-checks and builds meanwhile, and waits for the API before `just e2e`, as a two-runner matrix (`heavy` and `rest`). See frontend ADR-0006. `structure`
    - The matrix mixes two styles: `project-member`, `logged-out-user` and `performance` are globbed, while the `system-admin` specs are enumerated one by one. A new `system-admin` spec will not run until the matrix is edited, and nothing reports that omission. `docs-only`
    - `dsp-app-e2e-tests-status` is the required gate that aggregates the matrix. `static-analysis`
    - `just typecheck-e2e` (`tsc --noEmit -p apps/dsp-app/cypress/tsconfig.json`) type-checks the suite and is part of `just ci`. Before a type-check existed, Cypress bundled the specs transpile-only, five files imported from two deleted libraries, and the suite stayed green (#3434, DEV-7251). `static-analysis`
    - `eslint.config.mjs` still lists `apps/dsp-app/cypress/` under `ignores`, so no lint rule, the import boundary included, sees this subtree. Keep its imports to `dsp-js` and the generated client, through their aliases (frontend ADR-0006 decision 3). `review`
- **Durable state**: `cypress.config.ts` carries a hardcoded JWT literal in `env.authToken`, alongside localhost URLs for api, ingest and IIIF. It is a local-stack fixture, not a credential for a deployed environment.
- **Fingerprint**: `f7f6306edc93`

### vre/3rd-party-services/api

- **Bazel package**: `//frontend/libs/vre/3rd-party-services/api`
- **Paths**: `libs/vre/3rd-party-services/api/**`
- **Purpose**: Hand-written Angular services over DSP-API REST endpoints.
- **Key entities**: `BaseApi`, `ProjectApiService`, `UserApiService`, `ListApiService`, `LegalInfoApiService`, `ResourceLegalV2ApiService`, `EduIdApiService`, `ProjectIdentifier`
- **Public interface**: Seven `export *` from `src/index.ts`, one per service. `BaseApi` is internal. `EduIdApiService` wraps the generated `OIDCApiService`: `loginUrl()` for `/oidc/login`, `exchangeCode()` for `POST /oidc/token`, `claims()` for `GET /oidc/claims` (a 404 becomes `null`).
- **Local-context kit**: `src/index.ts`, `src/lib/services/base-api.ts`, `src/lib/services/admin/project-api.service.ts`, `src/lib/services/admin/legal-info-api.service.ts`, `src/lib/services/v2/resource-legal-v2-api.service.ts`, the root `CLAUDE.md` (the dual-client rule)
- **Depends on**: `dsp-js`, `vre/3rd-party-services/open-api`, `vre/core/config`
- **Used by**: `vre/core/session`, `vre/pages/ontology/list`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/system/system`, `vre/pages/user-settings/user`, `vre/resource-editor/resource-editor`, `vre/shared/app-common-to-move`, `vre/shared/app-help-page`, `vre/shared/app-helper-services`
- **Boundary rules**:
    - Every service that calls DSP-API over HTTP belongs here, never inline in a component and never in `shared/`. `docs-only`
    - Requests to custom v2 endpoints must set `Content-Type: application/ld+json` explicitly. Angular's `HttpClient` defaults to `application/json`, which dsp-api rejects. Precedent: `ResourceLegalV2ApiService`. `docs-only`
    - A new service extends `BaseApi` or wraps the generated client, and is added to `src/index.ts` by hand. `docs-only`
    - The library has no spec files, so its Jest target is empty; `EduIdApiService`'s 404 mapping is untested. `docs-only`
    - `ProjectApiService`, `UserApiService` and `ListApiService` call `HttpClient` directly against admin endpoints the generated client already covers, and return dsp-js models. `LegalInfoApiService`, in the same directory, wraps the generated client instead. Both conventions live here with nothing distinguishing them. `docs-only`
- **Durable state**: none. `BaseApi.baseUri` is computed once per service at construction.
- **Fingerprint**: `3880efd718c4`

### vre/3rd-party-services/open-api

- **Bazel package**: `//frontend/libs/vre/3rd-party-services/open-api`
- **Paths**: `libs/vre/3rd-party-services/open-api/**`
- **Purpose**: The generator config that produces a typed Angular client in a Bazel action from a hermetic JDK, from the spec the API in the same checkout renders (`//modules/webapi:openapi_spec`): the library compiles the declared outs of `:generated`, while `:generated_tree` only feeds the manifest refresh and the copy `just openapi-generate` makes to the gitignored `src/generated` for the IDE. The only hand-written source is one string-literal type guard.
- **Key entities**: `AdminAPIApiService`, `APIV2ApiService`, `APIV3ApiService`, `SegmentApiService`, `StringLiteralV2`, `ProjectLicenseDto`, `ensureWithDefaultLanguage`, `StringLiteralWithLanguage`
- **Public interface**: `export * from './generated/index'` and `export * from './lib/type-guards'`.
- **Local-context kit**: `README.md`, `BUILD.bazel`, `openapitools.json`, `src/index.ts`, `src/lib/type-guards.ts`, `../.claude/skills/update-openapi-client/SKILL.md`, `tools/openapi/write_manifest.sh`
- **Depends on**: `//modules/webapi:openapi_spec`, the API's spec target (root `ARCH-MAP.md`)
- **Used by**: `dsp-app`, `vre/3rd-party-services/api`, `vre/pages/data-browser`, `vre/pages/ontology/list`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/system/system`, `vre/resource-editor/resource-editor`, `vre/shared/app-helper-services`, `vre/ui/string-literal`
- **Boundary rules**:
    - `src/generated/**` is gitignored and deleted by `rm -rf` on every `just openapi-generate`; the build never reads it, only Bazel's own output. Edits there cannot be committed and cannot survive. `structure`
    - An API change that adds or removes a generated file needs `just openapi-generate` and the refreshed `tools/openapi/openapi_files.bzl`; `//frontend/tools/openapi:openapi_files_test` fails on a stale list and names the recipe. `static-analysis`
    - You do not add code here. Change the endpoint in dsp-api and regenerate. `docs-only`
- **Durable state**: `tools/openapi/openapi_files.bzl`, the generated file list, single writer `just openapi-generate`.
- **Fingerprint**: `2c7c7cdc5ae0`

### vre/3rd-party-services/analytics

- **Bazel package**: `//frontend/libs/vre/3rd-party-services/analytics`
- **Paths**: `libs/vre/3rd-party-services/analytics/**`
- **Purpose**: Lazy-loads and wraps the Grafana Faro Web SDK for real-user monitoring, tracing, custom events and pseudonymised user identification.
- **Key entities**: `GrafanaFaroService`, `setup`, `trackEvent`, `trackError`, `setUser`, `removeUser`
- **Public interface**: `GrafanaFaroService` only.
- **Local-context kit**: `src/lib/grafana-faro.service.ts`, `src/lib/grafana-faro.service.spec.ts`, `apps/dsp-app/src/app/app.config.ts`, `libs/vre/core/config/src/lib/app-config/dsp-instrumentation-config.ts`, `libs/vre/core/error-handler/src/lib/error-reporting.service.ts`
- **Depends on**: `vre/core/config`
- **Used by**: `dsp-app`, `vre/core/session`
- **Boundary rules**:
    - Every Faro import must stay inside the dynamic `Promise.all` in `setup()`. The SDK is roughly 300 KB and must not enter the main bundle. `docs-only`
    - Every public method is try/catch wrapped so telemetry can never break the app. Keep that. `docs-only`
    - User identifiers are hashed with UUID v5 before being sent. Never send a raw user IRI. `review`
- **Durable state**: `window.__FARO__`, a mutable global written here in `setup()` and read by `ErrorReportingService` in `vre/core/error-handler`. One writer, one cross-library reader, no DI token.
- **Fingerprint**: `f543b706516e`

### vre/core/config

- **Bazel package**: `//frontend/libs/vre/core/config`
- **Paths**: `libs/vre/core/config/**`
- **Purpose**: Parses and validates the runtime config file into typed objects, and holds the application's DI tokens. In practice it also holds the routing vocabulary and a set of unrelated global constants; see the note below.
- **Key entities**: `AppConfigService`, `AppConfigToken`, `DspApiConfigToken`, `DspApiConnectionToken`, `RouteConstants`, `ApiConstants`, `Auth`, `AvailableLanguages`, `LocalStorageLanguageKey`, `DspDialogConfig`, `buildTagFactory`
- **Public interface**: 11 re-exports from `src/index.ts`. `dsp-feature-config` and `dsp-ingest-config` are not exported but their types leak through `AppConfigService` getters.
- **Local-context kit**: `src/index.ts`, `src/lib/app-config/app-config.ts`, `src/lib/app-config/app-config.service.ts`, `src/lib/app-config/dsp-api-tokens.ts`, `src/lib/app-config/app-constants.ts`, `apps/dsp-app/src/app/app.config.ts`, `apps/dsp-app/src/main.ts`
- **Depends on**: `dsp-js`, `vre/ui/notification`
- **Used by**: `dsp-app`, `vre/3rd-party-services/analytics`, `vre/3rd-party-services/api`, `vre/core/error-handler`, `vre/core/session`, `vre/pages/data-browser`, `vre/pages/ontology/list`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/search/advanced-search`, `vre/pages/search/search`, `vre/pages/search/search-filters`, `vre/pages/system/system`, `vre/pages/user-settings/user`, `vre/resource-editor/resource-editor`, `vre/shared/app-common`, `vre/shared/app-common-to-move`, `vre/shared/app-help-page`, `vre/shared/app-helper-services`, `vre/ui/string-literal`
- **Boundary rules**:
    - This library holds five unrelated concerns: config parsing, dsp-js DI tokens, `RouteConstants`, an assorted-constants drawer, and build-tag fetching. Its fan-in of 20 is driven mainly by `RouteConstants`, not by config. Splitting the routing vocabulary into its own zero-dependency library is what would actually reduce coupling. `docs-only`
    - `DspApiConnectionToken` is declared here but provided from `vre/pages/user-settings/user`, so the application's root injector cannot boot without loading a page library. `docs-only`
    - `AppConfigService` getters hand out mutable objects. `dspApiConfig` in particular is the live JWT holder. `docs-only`
    - `featureFlags` (`DspFeatureFlagsConfig`: `allowEraseProjects`, `allowEduIdLogin`) are optional in the zod schema and default to `false`, so a flag that is off needs no key in `config.*.json`. `static-analysis` (`app-config.service.spec.ts`)
    - `dspApiConfig` turns on dsp-js's opt-in retry policy and reports its retries to `UpdateRetryStatusService`; the app's `HttpClient` requests get the same policy from `dsp-app`'s interceptor. `docs-only`
    - The advanced-search URL contract had two sources, five unread `RouteConstants` members and the live literals inside `SearchUrlSyncService`. #3433 deleted the constants (DEV-7252), so `SearchUrlSyncService` is now the single source. `docs-only`
- **Durable state**: `AppConfigService._dspApiConfig`, the shared dsp-js `KnoraApiConfig`. Five writers across four libraries. See `vre/core/session`.
- **Fingerprint**: `3b6af3141896`

### vre/core/session

- **Bazel package**: `//frontend/libs/vre/core/session`
- **Paths**: `libs/vre/core/session/**`
- **Purpose**: Owns the JWT lifecycle: storage, expiry checking, login and logout orchestration, auto-login at boot, and the current-user stream.
- **Key entities**: `AccessTokenService`, `AuthService`, `AutoLoginService`, `LocalStorageWatcherService`, `UserService`, `hasCheckedCredentials$`, `afterSuccessfulLogin$`, `isSysAdmin$`
- **Public interface**: Six named exports from `src/index.ts`, no `export *`. `apiConnectionTokenProvider` is one of them and is registered in the `providers` of `appConfig` (`apps/dsp-app/src/app/app.config.ts`).
- **Local-context kit**: `src/lib/access-token.service.ts`, `src/lib/auth.service.ts`, `src/lib/auto-login.service.ts`, `src/lib/user.service.ts`, `apps/dsp-app/src/app/main/http-interceptors/auth.interceptor.fn.ts`, `src/lib/api-connection-token.provider.ts`, `apps/dsp-app/src/app/app.component.ts`
- **Depends on**: `dsp-js`, `vre/3rd-party-services/analytics`, `vre/3rd-party-services/api`, `vre/core/config`, `vre/core/error-handler`, `vre/shared/app-common`, `vre/shared/app-helper-services`
- **Used by**: `dsp-app`, `vre/pages/data-browser`, `vre/pages/project/project`, `vre/pages/system/system`, `vre/pages/user-settings/user`, `vre/resource-editor/resource-editor`, `vre/shared/app-common-to-move`
- **Boundary rules**:
    - Anything touching the token goes through `AccessTokenService`; anything touching the current user goes through `UserService`. One place currently bypasses this: `LocalStorageWatcherService` hardcodes the string `'ACCESS_TOKEN'` instead of `Auth.AccessToken`. `docs-only`
    - Token expiry is checked only at boot. There is no 401 handling anywhere in the application. `docs-only`
    - The edu-ID sign-in runs through `AuthService`: `startEduIdSignIn()` stores the current path and navigates to dsp-api's `/oidc/login`, `completeEduIdSignIn$(code)` trades the one-time code for a token and logs in as the password login does, `returnFromEduIdSignIn()` goes back to the stored path. Only these methods touch the return-path key. `static-analysis` (`auth.service.spec.ts`)
- **Durable state**:
    - `sessionStorage['eduIdReturnPath']`, the page an edu-ID sign-in started from. Single writer `AuthService` (`startEduIdSignIn` sets it, `completeEduIdSignIn$` and `returnFromEduIdSignIn` read and remove it); same-origin paths only. The only sessionStorage key in the application.
    - `localStorage['ACCESS_TOKEN']`. Intended single writer is `AccessTokenService`, called by `AuthService` on login and logout and by `AutoLoginService` when a stored token is expired.
    - The same JWT is mirrored in three places kept in sync by hand: localStorage, `KnoraApiConfig.jsonWebToken`, and `UserService._user$`. Correctness depends on an undocumented shared-object-identity invariant with no test covering it.
    - `AutoLoginService.hasCheckedCredentials$`, a root BehaviorSubject gating all three route guards.
- **Fingerprint**: `b331bf8f3f02`

### vre/core/error-handler

- **Bazel package**: `//frontend/libs/vre/core/error-handler`
- **Paths**: `libs/vre/core/error-handler/**`
- **Purpose**: The global Angular `ErrorHandler`. Turns dsp-api, dsp-js and HTTP failures into user-facing snackbars and, separately, into Sentry and Faro telemetry.
- **Key entities**: `AppErrorHandler`, `provideAppErrorHandler`, `ErrorReportingService`, `reasonFromErrorBody`, `declaredMessageOf`, `AppError`, `UserFeedbackError`, `isWriteOutcomeUnknown`, `DEDUP_WINDOW_MS`
- **Public interface**: The nine symbols above, from `src/index.ts`.
- **Local-context kit**: `src/lib/app-error-handler.ts`, `src/lib/api-error-reason.ts`, `src/lib/error-reporting.service.ts`, `src/lib/update-refusal.ts`, `src/lib/write-outcome.ts`, `src/lib/app-error-handler.providers.ts`, `src/lib/app-error-handler.spec.ts`, `apps/dsp-app/src/assets/i18n/en.json`, `libs/vre/3rd-party-services/analytics/src/lib/grafana-faro.service.ts`
- **Depends on**: `dsp-js`, `vre/core/config`, `vre/ui/notification`
- **Used by**: `dsp-app`, `vre/core/session`, `vre/pages/project/project`, `vre/pages/search/advanced-search`, `vre/pages/search/search`, `vre/pages/system/system`, `vre/resource-editor/resource-editor`
- **Boundary rules**:
    - `provideAppErrorHandler` uses `useExisting` with no `deps` array deliberately. A hand-written `deps` list once passed `undefined` and silently disabled every snackbar in the application (DEV-6872). The docblock is the record; do not "fix" it. `docs-only`
    - Branch ordering in `handleGenericError` is load-bearing: specific cases must precede generic ones, and the `status === 0` comment explains why. `docs-only`
    - The dense inline docblocks citing DEV ticket numbers are the documentation of record for this library. `docs-only`
    - `isUpdateRefusal` (a 503 with `Retry-After`, unless `isWriteOutcomeUnknown` holds) is the app's test for a deploy refusal; `decideRetry` in `dsp-js` resends on that contract and on nothing else (never on status 0, no response), so the "being updated" banner and this text follow the same responses, and a change to the contract changes both: `AppErrorHandler` shows the "being updated" text for it instead of "contact support", and `ErrorReportingService.report` drops it, so a deploy sends nothing to Sentry or Faro. `docs-only`
    - A 504 or 503 whose body has the code `write_outcome_unknown` in `errors` (`isWriteOutcomeUnknown`; dsp-api defines the code in `BaseEndpoints.WriteFailureAnswer`) means that a write of the request may have been saved, a 503 that a later one was not sent. `ErrorReportingService` reports it, and no write is resent on it: `AppErrorHandler` asks the user to reload and check, never to try again. Any other 504 keeps the timeout text. `static-analysis` (`app-error-handler.spec.ts`)
    - A component that catches the error of a write and shows its own text tests `isWriteOutcomeUnknown` first and leaves such an error to the `ErrorHandler`; no text of its own may say that the write failed. `review`
- **Durable state**: `ErrorReportingService._reportedAt`, a per-tab fingerprint-to-timestamp map implementing a 60 second dedup window. Single writer, never evicted, so it grows unbounded over a long session.
- **Fingerprint**: `fbe42fb9d18c`

### vre/ui/ui

- **Bazel package**: `//frontend/libs/vre/ui/ui`
- **Paths**: `libs/vre/ui/ui/**`
- **Purpose**: The shared component kit: dialogs, form controls, layout primitives, pipes and directives. It also carries a tail of page-shaped and domain-specific components that do not belong in a kit.
- **Key entities**: `DialogService`, `ConfirmDialogComponent`, `DialogHeaderComponent`, `CkEditorComponent`, `CommonInputComponent`, `ChipListInputComponent`, `TimeInputComponent`, `PagerComponent`, `KnoraDatePipe`, `HumanReadableErrorPipe`, `AdminImageDirective`, `NotAllowedPageComponent`, `NoResultsFoundPageComponent`, `ResourceRightsStatementComponent`, `CalendarMarkerComponent`, `CalendarDateService`, `FeatureTourComponent`, `FeatureTourTeaserComponent`, `FEATURE_TOURS`, `UpdateBannerComponent`
- **Public interface**: 45 `export *` lines from `src/index.ts`, plus curated named exports (`CalendarMarkerComponent`, the feature tour's component, teaser, step type and channel token).
- **Local-context kit**: `src/index.ts`, `src/lib/dialog/dialog.service.ts`, `src/lib/dialog/confirm-dialog.component.ts`, `src/lib/common-input.component.ts`, `src/lib/pipes/formatting/knoradate.pipe.ts`, `src/lib/search-failed.component.ts`
- **Depends on**: `dsp-js`, `vre/shared/app-common`, `vre/shared/calendar`, `vre/ui/notification`, `vre/ui/styles`
- **Used by**: `dsp-app`, `vre/pages/data-browser`, `vre/pages/ontology/list`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/search/advanced-search`, `vre/pages/search/search`, `vre/pages/search/search-filters`, `vre/pages/system/system`, `vre/pages/user-settings/user`, `vre/resource-editor/resource-editor`, `vre/shared/app-common-to-move`, `vre/ui/date-picker`, `vre/ui/string-literal`
- **Boundary rules**:
    - `NotAllowedPageComponent` and `NoResultsFoundPageComponent` are mounted as routes at `/403` and `/404`. Routed pages in a component kit are an exception, not a pattern to copy. `docs-only`
    - `ResourceRightsStatementComponent`, `AuthorshipChipEditorComponent`, `AdminImageDirective` and `KnoraDatePipe` carry DSP domain knowledge and are kit members only by location. `docs-only`
    - `CalendarDateService` is the one home of the calendar rules applied to a `KnoraDate`: the viewer's reading (`convertKnoraDateTo`, spans), the editor's restating (`restateKnoraDateIn`, `restatableCalendarsFor`), an added end's preset (`nextKnoraDate`), period order (`isPeriodOutOfOrder`), the day range a value covers (`julianDayRangeOf`, via the library's `jdnRange`), the Gregorian reform's skipped days (`isSkippedByGregorianReform`, `reformGapOf`) and the advanced-search literal both ways (`format(…, 'gravsearch')`, `parseGravsearchDate`). It adapts `vre/shared/calendar` — astronomical years, eras, precision — and keeps the arithmetic there. Outside it and the calendar lib, only `CALENDAR_SYSTEMS` and `CalendarSystem` may be imported from `@dasch-swiss/vre/shared/calendar` (`no-restricted-imports` in the root `eslint.config.mjs`). `static-analysis`
    - `FEATURE_TOURS` (`src/lib/feature-tour/feature-tours.ts`) lists every feature tour with the day it goes live, and `app-feature-tour` takes only a name from it, so a tour outside the registry does not compile; `app-feature-tour-teaser` takes a name from it too. `FeatureTourService` is the one writer of a tour's seen and visited flags and of which tour is on screen (`claim`/`release`); a tour that continues another names it in `follows`, so that the teaser's "No thanks" turns it off too. `isFeatureTourActive` alone decides a tour's date window, from that day, the deployment's channel and `RELEASE_TRAIN`. `structure`
    - `UpdateBannerComponent` (mounted once, in `dsp-app`'s `AppComponent`) keeps its `role="status"` container always rendered and only toggles its text, so screen readers announce it; it reads `UpdateRetryStatusService` and holds nothing focusable. It sits `--app-bottom-inset` above the bottom of the page, which `dsp-app`'s `trackBottomInset` keeps at the height of the `rn-banner` maintenance notice from `index.html`. `docs-only`
    - The kit reads the channel through `FEATURE_TOUR_CHANNEL`, which `dsp-app` provides from `instrumentation.environment` (`featureTourChannel`), so the kit neither depends on `core/config` nor knows environment names. `docs-only`
- **Durable state**: a feature tour's seen and page-visited flags in `localStorage`, per browser. `DialogService` is a stateless wrapper over `MatDialog`.
- **Fingerprint**: `d2ab75d57565`

### vre/ui/date-picker

- **Bazel package**: `//frontend/libs/vre/ui/date-picker`
- **Paths**: `libs/vre/ui/date-picker/**`
- **Purpose**: The date editor: a calendar choice, a picker that picks a date in the calendar it is told, and a form control for a DSP date value — one date or a period, edited against what is stored. It orchestrates; the calendar rules it applies live in `CalendarDateService` (`vre/ui/ui`).
- **Key entities**: `CalendarSelectorComponent`, `DatePickerComponent`, `DateValueComponent`
- **Public interface**: `DatePickerComponent` and `DateValueComponent`, from `src/index.ts`.
- **Local-context kit**: `src/index.ts`, `src/lib/date-value/date-value.component.ts`, `src/lib/date-picker/date-picker.component.ts`, `src/lib/calendar-selector/calendar-selector.component.ts`, `src/lib/date-value/date-value.host.spec.ts`, `../ui/src/lib/calendar-date/calendar-date.service.ts`
- **Depends on**: `dsp-js`, `vre/shared/calendar`, `vre/ui/ui`
- **Used by**: `vre/pages/search/search-filters`, `vre/resource-editor/resource-editor`
- **Boundary rules**:
    - One writer per piece: `app-calendar-selector` reports a choice and converts nothing; `app-date-picker` cannot write a calendar, so it cannot relabel a date; `app-date-value` owns periods, the stored value and every emission, with one writable state signal and no `valueChanges` feeding back into it. `review`
    - The editor *restates* a year or month when the calendar changes — the same numbers between Julian and Gregorian, the Islamic year or month containing its first day — and converts only a day. The viewer *reads* spans. The two differ on purpose; both rules live in `CalendarDateService` (`restateKnoraDateIn` versus `convertKnoraDateTo`), not here. `docs-only`
    - Conversions measure from the stored value until the user edits a date that came from it, so switching away and back restores it exactly. An end added beside a stored single date — entered or preset — is not such an edit. `review`
    - Nothing converts silently: a converted day is named in a hint; a day the Gregorian reform skipped (5–14 October 1582, valid in the proleptic calendar and stored as given) is marked in the grid and noted. `docs-only`
- **Durable state**: none. The rewrite in DEV-7372 deleted the Material `DateAdapter` stack and `provideCalendarDateAdapter()`; `time-value.component.ts` supplies its own `CustomDateAdapter` at component level.
- **Fingerprint**: `1c65eacf79de`

### vre/ui/string-literal

- **Bazel package**: `//frontend/libs/vre/ui/string-literal`
- **Paths**: `libs/vre/ui/string-literal/**`
- **Purpose**: Multi-language form inputs for `StringLiteral` values, and the pipe that renders one in the current UI language.
- **Key entities**: `MultiLanguageInputComponent`, `MultiLanguageTextareaComponent`, `StringifyStringLiteralPipe`, `MultiLanguageFormService`, `MultiLanguageFormArray`, `DEFAULT_MULTILANGUAGE_FORM`
- **Public interface**: Seven `export *` lines from `src/index.ts`.
- **Local-context kit**: `src/index.ts`, `src/lib/stringify-string-literal.pipe.ts`, `src/lib/multi-language-form.service.ts`, `src/lib/multi-language-input.component.ts`, `src/lib/multilanguage-form.type.ts`, `src/lib/default-multi-language-form.ts`, `libs/vre/shared/app-helper-services/src/lib/localization.service.ts`
- **Depends on**: `dsp-js`, `vre/3rd-party-services/open-api`, `vre/core/config`, `vre/shared/app-helper-services`, `vre/ui/ui`
- **Used by**: `vre/pages/data-browser`, `vre/pages/ontology/list`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/search/search-filters`, `vre/resource-editor/resource-editor`, `vre/ui/nested-menu`
- **Boundary rules**:
    - This is the one genuine and hard to remove exception to the UI tier being presentational. `StringifyStringLiteralPipe` is declared `pure: false` specifically so it re-renders when `LocalizationService.currentLanguage` changes, and its docblock names that service as the single gate-keeper of the current language. Removing the dependency means threading language through every call site as an input. `docs-only`
    - Never call `TranslateService.use()` here. Go through `LocalizationService`. `docs-only`
    - `StringLiteral` (dsp-js), `StringLiteralV2` (dsp-js v2), `LanguageStringDto` and `StringLiteralWithLanguage` (open-api) are four shapes of one concept, all accepted by this pipe's input union. `docs-only`
- **Durable state**: none of its own. `MultiLanguageFormService` is component-scoped. The pipe holds per-instance memo fields.
- **Fingerprint**: `07ea5e196e7a`

### vre/ui/progress-indicator

- **Bazel package**: `//frontend/libs/vre/ui/progress-indicator`
- **Paths**: `libs/vre/ui/progress-indicator/**`
- **Purpose**: Spinner and loading-overlay widgets, plus a directive that places a spinner inside a button.
- **Key entities**: `AppProgressIndicatorComponent`, `ProgressIndicatorOverlayComponent`, `ProgressSpinnerComponent`, `LoadingButtonDirective`
- **Public interface**: Four `export *` lines from `src/index.ts`.
- **Local-context kit**: `src/index.ts`, `src/lib/app-progress-indicator/app-progress-indicator.component.ts`, `src/lib/app-progress-indicator/progress-indicator-overlay.component.ts`, `src/lib/loading-button/loading-button.directive.ts`
- **Depends on**: none
- **Used by**: `vre/pages/data-browser`, `vre/pages/ontology/list`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/search/advanced-search`, `vre/pages/search/search`, `vre/pages/system/system`, `vre/pages/user-settings/user`, `vre/resource-editor/resource-editor`, `vre/shared/app-common-to-move`
- **Boundary rules**: One of two libraries in the repository with zero internal dependencies at runtime. Keep it that way. `docs-only`
- **Durable state**: none.
- **Fingerprint**: `503b57230ffa`

### vre/ui/nested-menu

- **Bazel package**: `//frontend/libs/vre/ui/nested-menu`
- **Paths**: `libs/vre/ui/nested-menu/**`
- **Purpose**: A recursive Material menu for picking a node out of a controlled vocabulary.
- **Key entities**: `NestedMenuComponent`, `selectMenuWithChildren`, `openSubMenu`
- **Public interface**: `NestedMenuComponent` only.
- **Local-context kit**: `src/index.ts`, `src/lib/nested-menu.component.ts`, `src/lib/nested-menu.component.stories.ts`, `libs/vre/ui/string-literal/src/lib/stringify-string-literal.pipe.ts`
- **Depends on**: `dsp-js`, `vre/ui/string-literal`
- **Used by**: `vre/pages/search/search-filters`, `vre/resource-editor/resource-editor`
- **Boundary rules**: Fully input and output driven, no injected services. Its apparent dependencies on `core/config` and `shared/app-helper-services` exist only in its Storybook file. `docs-only`
- **Durable state**: none.
- **Fingerprint**: `afe5f625c5cb`

### vre/ui/notification

- **Bazel package**: `//frontend/libs/vre/ui/notification`
- **Paths**: `libs/vre/ui/notification/**`
- **Purpose**: A one-method wrapper over `MatSnackBar` for success and error toasts, and the count of requests being resent while DSP-API is updated. It contains services, not UI components, and sits under the `ui/` tier by name only.
- **Key entities**: `NotificationService`, `openSnackBar`, `UpdateRetryStatusService`
- **Public interface**: `NotificationService` and `UpdateRetryStatusService`.
- **Local-context kit**: `src/index.ts`, `src/lib/app-notification/app-notification.service.ts`, `src/lib/update-retry-status/update-retry-status.service.ts`, `BUILD.bazel`
- **Depends on**: none
- **Used by**: `dsp-app`, `vre/core/config`, `vre/core/error-handler`, `vre/pages/ontology/list`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/system/system`, `vre/pages/user-settings/user`, `vre/resource-editor/resource-editor`, `vre/shared/app-common-to-move`, `vre/ui/ui`
- **Boundary rules**: `vre/core/error-handler` and `vre/core/config` depend on this library, so the dependency runs from `core` into `ui`. That inversion is why "core never imports ui" cannot be stated as a rule today. `docs-only`
- **Durable state**: `UpdateRetryStatusService._activeRetries`, the number of requests being resent. Two writers, each pairing every `retryStarted` with one `retryEnded`: `dsp-app`'s `updateRetryInterceptorFn` and the dsp-js retry callbacks wired in `vre/core/config`. A third writer is a design change, not a local one. The snackbar's state lives in Material's overlay.
- **Fingerprint**: `944d11bd4efb`

### vre/ui/styles

- **Bazel package**: `//frontend/libs/vre/ui/styles`
- **Paths**: `libs/vre/ui/styles/**`
- **Purpose**: The shared Sass partials every library stylesheet may `@use`: `config`, `mixins`, `responsive` and the Material icon face. Moved out of `apps/dsp-app/src/styles/` so no library reaches into the application for Sass.
- **Key entities**: `_config.scss`, `_mixins.scss`, `_responsive.scss`, `_material-icons.scss`, `styles` (`sass_library`), `material` (`npm_sass_library`), `storybook_sources`
- **Public interface**: The `:styles` target, listed in a library's `sass_deps`; `:material` for a stylesheet that does `@use '@angular/material'`.
- **Local-context kit**: `BUILD.bazel`, `_config.scss`, `_mixins.scss`, `_responsive.scss`, `tools/angular/defs.bzl`
- **Depends on**: none
- **Used by**: `dsp-app`, `vre/pages/data-browser`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/search/advanced-search`, `vre/pages/search/search`, `vre/pages/search/search-filters`, `vre/pages/system/system`, `vre/pages/user-settings/user`, `vre/resource-editor/resource-editor`, `vre/shared/app-common-to-move`, `vre/shared/app-help-page`, `vre/ui/ui`
- **Boundary rules**:
    - A stylesheet's `@use 'config'`, `'mixins'` or `'responsive'` resolves only when its library lists `//frontend/libs/vre/ui/styles` in `sass_deps`; otherwise `sass_binary` fails in the sandbox. `structure`
    - The targets are `//visibility:public` and not in `LIBRARIES`: the partials carry no code, so a tier would add nothing. `structure`
    - The Storybook build reads the partials as plain files through `storybook_sources` (its webpack Sass, `angular.json`'s `stylePreprocessorOptions`). A new partial is added to both. `docs-only`
- **Durable state**: none.
- **Fingerprint**: `89f569939de3`

### vre/shared/app-common

- **Bazel package**: `//frontend/libs/vre/shared/app-common`
- **Paths**: `libs/vre/shared/app-common/**`
- **Purpose**: Framework-level utilities shared by everything: regex, validators, RxJS operators, IRI helpers. Roughly half of it is actually resource-editor domain model.
- **Key entities**: `ResourceService`, `DspResource`, `DspCompoundPosition`, `CustomRegex`, `GenerateProperty`, `generateDspResource`, `UserPermissions`, `PropertyInfoValues`, `PLACEHOLDER_SENTINEL`, `fulltextSearchTermValidator`, `filterNull`, `listRootIriFromGuiAttributes`, `triggerBlobDownload`
- **Public interface**: 17 `export *` lines from `src/index.ts`.
- **Local-context kit**: `src/index.ts`, `src/lib/dsp-resource.ts`, `src/lib/resource.service.ts`, `src/lib/legal/placeholder-sentinel.ts`, `src/lib/form-validators/search-term.validator.ts`, `BUILD.bazel`, `README.md`
- **Depends on**: `dsp-js`, `vre/core/config`
- **Used by**: `vre/core/session`, `vre/pages/data-browser`, `vre/pages/ontology/list`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/search/advanced-search`, `vre/pages/search/search-filters`, `vre/pages/system/system`, `vre/resource-editor/resource-editor`, `vre/shared/app-common-to-move`, `vre/shared/app-helper-services`, `vre/ui/ui`
- **Boundary rules**: `dsp-resource.ts`, `generateProperty.ts`, `generate-dsp-resource.ts`, `property-info-values.interface.ts`, `user-permissions.ts` and `list-gui-attributes.ts` are resource-editor and ontology domain models, not generic utilities. This is an early stage of the same drift that produced `app-helper-services`. `docs-only`
- **Durable state**: none. `ResourceService.iriBase` is computed once at construction.
- **Fingerprint**: `f43056673091`

### vre/shared/app-common-to-move

- **Bazel package**: `//frontend/libs/vre/shared/app-common-to-move`
- **Paths**: `libs/vre/shared/app-common-to-move/**`
- **Purpose**: The application shell chrome (the header bar and its sub-components) plus the auth and user form widgets. Despite the name it is not a staging area; it is a feature and shell library mis-filed under `shared/`.
- **Key entities**: `HeaderComponent`, `HeaderLogoComponent`, `HeaderUserActionsComponent`, `GlobalSearchComponent`, `LanguageSwitcherComponent`, `UserMenuComponent`, `LoginFormComponent`, `PasswordFormFieldComponent`, `PasswordConfirmFormComponent`, `SearchTipsComponent`, `UserFormComponent`, `SplitPipe`
- **Public interface**: 14 exports from `src/index.ts`.
- **Local-context kit**: `src/index.ts`, `src/lib/header/header.component.ts`, `src/lib/header/header-user-actions.component.ts`, `src/lib/header/language-switcher.component.ts`, `src/lib/header/login-form/login-form.component.ts`, `src/lib/user-form/user-form.component.ts`, `src/lib/user-form/user-form.type.ts`
- **Depends on**: `dsp-js`, `vre/3rd-party-services/api`, `vre/core/config`, `vre/core/session`, `vre/shared/app-common`, `vre/shared/app-helper-services`, `vre/ui/notification`, `vre/ui/progress-indicator`, `vre/ui/styles`, `vre/ui/ui`
- **Used by**: `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/search/advanced-search`, `vre/pages/search/search`, `vre/pages/system/system`, `vre/pages/user-settings/user`
- **Boundary rules**:
    - It depends on more libraries than depend on it (frontend ADR-0005 counts them), which is backwards for a shared library and is the diagnostic that it is not one. Shared libraries are leaves.
    - No record exists anywhere of an intended destination. The name has been unexplained since the library was created in May 2024 as the residue of an unrelated refactor. Items have left it over time, so the mechanism works; what remains is the app shell, which is hard to move because it requires deciding where the shell lives. `docs-only`
    - Do not add to it. `docs-only`
    - `UserMenuComponent` reads `AppConfigService.dspFeatureFlagsConfig` to show "Sign in with edu-ID" in the login menu, so every story that renders the header stubs that field. `docs-only`
- **Durable state**: none of its own, but `src/lib/header/language-switcher.component.ts` writes `LocalizationService.currentLanguage`, which is owned by `vre/shared/app-helper-services`. That value has three writers across three libraries.
- **Fingerprint**: `8f8abe327094`

### vre/shared/app-helper-services

- **Bazel package**: `//frontend/libs/vre/shared/app-helper-services`
- **Paths**: `libs/vre/shared/app-helper-services/**`
- **Purpose**: Nominally a set of root-scoped helper services. In practice it holds four different kinds of thing: the ontology-editor property-type registry, application-wide i18n infrastructure, a stateful cache with a security contract, and page-scoped view state.
- **Key entities**: `DefaultProperties`, `DefaultProperty`, `PropertyCategory`, `DefaultResourceClasses`, `OntologyService`, `getDefaultProperty`, `ProjectService`, `IriToUuid`, `uuidToIri`, `LocalizationService`, `ProjectDataRightsService`, `ResourceResultService`, `SortingHelper`, `pickPreferredLanguageString`
- **Public interface**: 9 exports from `src/index.ts`, plus a declared secondary entry point `@dasch-swiss/vre/shared/app-helper-services/testing` mapping to `src/testing.ts`.
- **Local-context kit**: `src/index.ts`, `src/testing.ts`, `src/lib/default-data/default-properties.ts`, `src/lib/ontology.service.ts`, `src/lib/localization.service.ts`, `src/lib/project-data-rights.service.ts`, `src/lib/resource-result.service.ts`
- **Depends on**: `dsp-js`, `vre/3rd-party-services/api`, `vre/3rd-party-services/open-api`, `vre/core/config`, `vre/shared/app-common`
- **Used by**: `dsp-app`, `vre/core/session`, `vre/pages/data-browser`, `vre/pages/ontology/list`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/search/advanced-search`, `vre/pages/search/search`, `vre/pages/search/search-filters`, `vre/pages/system/system`, `vre/pages/user-settings/user`, `vre/resource-editor/resource-editor`, `vre/shared/app-common-to-move`, `vre/ui/string-literal`
- **Boundary rules**:
    - `default-properties.ts`, `default-resource-classes.ts` and `ontology.service.ts` are ontology-editor domain data. Every consumer is `vre/pages/ontology/ontology`. Adding a property type means editing this library, not the ontology library. `docs-only`
    - `getDefaultProperty` is a triple-nested linear scan whose match key varies across five branches. The mapping is not injective: `IntValue` appears twice in the table, so resolution depends on both the declaration order of the categories and the order of `subPropertyOf` as the API returns it. Neither is pinned. `docs-only`
    - `LocalizationService` is the only permitted writer of the UI language. Never call `TranslateService.use()` directly. `docs-only`
    - `ProjectDataRightsService` documents a security invariant: cross-user isolation depends on `AuthService.logout()` performing a full page reload. `review`
- **Durable state**:
    - `LocalizationService._currentLanguage$` plus `localStorage['dsp_language']` plus `document.documentElement.lang`. Three writers: `LocalizationService.init()`, `LanguageSwitcherComponent` in `app-common-to-move`, and `AuthService` in `core/session`.
    - `ProjectDataRightsService`, a root-scoped cache with a reverse shortcode index. Written by its own mutation methods and externally by `ProjectPageGuard` calling `clearAll()`.
    - `ResourceResultService`, component-scoped paging state. `numberOfResults` is a plain public field written from six sites across three libraries with no change notification; `pageIndex` is a BehaviorSubject behind a method. See Cross-cutting concerns.
- **Fingerprint**: `0d09ebf0fdab`

### vre/shared/app-help-page

- **Bazel package**: `//frontend/libs/vre/shared/app-help-page`
- **Paths**: `libs/vre/shared/app-help-page/**`
- **Purpose**: The static `/help` route: a grid of documentation and support links, an application and API version panel, and the application footer.
- **Key entities**: `HelpPageComponent`, `FooterComponent`, `GridComponent`, `GridItem`, `releaseNotesUrl`
- **Public interface**: Three components from `src/index.ts`.
- **Local-context kit**: `src/index.ts`, `src/lib/help-page/help-page.component.ts`, `src/lib/help-page/help-page.component.html`, `src/lib/grid/grid.component.ts`, `src/lib/footer/footer.component.ts`, `src/lib/i18n.spec-helper.ts`, `BUILD.bazel`
- **Depends on**: `vre/3rd-party-services/api`, `vre/core/config`, `vre/ui/styles`
- **Used by**: `dsp-app`, `vre/pages/user-settings/user`
- **Boundary rules**: The version panel reads the application version from `APP_VERSION` (`vre/core/config`) and the API version through `VersionApiService` (`vre/3rd-party-services/api`). Its specs read the application's translation files from disk through `//frontend/apps/dsp-app:i18n`, a test-data target; importing them would make the library depend on the application. `structure`
- **Durable state**: none.
- **Fingerprint**: `e728cc3e106c`

### vre/shared/calendar

- **Bazel package**: `//frontend/libs/vre/shared/calendar`
- **Paths**: `libs/vre/shared/calendar/**`
- **Purpose**: A framework-free multi-calendar date library (Gregorian, Julian, Islamic) using the Julian Day Number as the conversion pivot, with comparison and period validation.
- **Key entities**: `CalendarSystem`, `CALENDAR_SYSTEMS`, `Era`, `DatePrecision`, `CalendarDate`, `CalendarPeriod`, `CalendarOperations`, `CalendarError`, `createDate`, `convertCalendar`, `compareDates`, `isPeriodOutOfOrder`, `validatePeriod`, `GregorianCalendar`, `JulianCalendar`, `IslamicCalendar`, `getCalendar`, `convertCalendarResult`, `ConversionResult`, `ConversionRefusalReason`, `ISLAMIC_EPOCH_JDN`
- **Public interface**: The only hand-curated barrel in the repository: named `export` and `export type` blocks with a `@packageDocumentation` usage example, no `export *`.
- **Local-context kit**: `src/index.ts`, `src/lib/types/calendar.types.ts`, `src/lib/factories/calendar.factory.ts`, `src/lib/factories/date.factory.ts`, `src/lib/converters/calendar.converter.ts`, `src/lib/calendars/gregorian.calendar.ts`, `README.md`
- **Depends on**: none
- **Used by**: `vre/pages/search/search-filters`, `vre/resource-editor/resource-editor`, `vre/ui/date-picker`, `vre/ui/ui`
- **Boundary rules**:
    - Zero `@dasch-swiss` imports, no Angular DI, pure functions and immutable value objects. This is the reference example in the repository for how a library should be shaped. `structure`
    - It is the only library with one spec per implementation file, and one of three packages with their own `package.json`, with `dsp-js` and `vre/resource-editor/resource-editor`. `docs-only`
    - It knows nothing of `KnoraDate`, and must not. The layer above — `CalendarDateService` in `vre/ui/ui` — maps astronomical years to historical ones and `NONE` to `noEra` before and after calling here, so a BCE or era defect can live in either layer. `docs-only`
    - `convertCalendarResult` reports three outcomes: an exact date, a span, or a refusal. A year or month rarely maps onto a single unit of another calendar, and the Islamic calendar has no date before `ISLAMIC_EPOCH_JDN`. Returning a single date would fabricate precision or a date that does not exist. `docs-only`
    - `toJDN`/`fromJDN` must be mutual inverses, and the round-trip suite asserts it over every JDN in range rather than sampling. Two calendars have already drifted apart here — Gregorian in DEV-7264, Islamic in DEV-7372 — both because the pair was derived from two sources instead of one. `docs-only`
    - `isPeriodOutOfOrder` is the one place a period's order is decided: the first day the start covers against the last day the end covers, as dsp-api checks, so an imprecise end may contain the start (15.03.1850 – 03.1850) — how projects record uncertain dates. `validatePeriod` and the editor both use it. `docs-only`
    - The Gregorian calendar is proleptic, as in dsp-api: 5–14 October 1582 are valid dates. `docs-only`
- **Durable state**: none.
- **Fingerprint**: `f942ae316fa1`

### vre/pages/project/project

- **Bazel package**: `//frontend/libs/vre/pages/project/project`
- **Paths**: `libs/vre/pages/project/project/**`
- **Purpose**: The project area: the project shell and its navigation, the data browser page, the Data models pages (classes as cards, properties, controlled vocabularies and the diagram, in `src/lib/data-models-rail/` and `src/lib/ontology-map/`), collaboration and all project settings (image, legal, resource metadata, view restrictions), and the project create and edit forms.
- **Key entities**: `ProjectPageService`, `DataBrowserPageService`, `ProjectPageGuard`, `ProjectAdminGuard`, `CollaborationPageService`, `ViewRestrictionsPageService`, `ResourceClassSidenavComponent`, `ResourcesListFetcherComponent`, `DataTableFetcherComponent`, `DataClassViewComponent`, `DataClassHeaderComponent`, `DataClassQueryService`, `DataClassUrlStateService`, `provideDataClassSearch`, `ReusableProjectFormComponent`, `LicenseCaptionsMapping`, `shortcode-exists.validator`, `DataModelsTreePageComponent`, `DataModelsRailState`, `DATA_MODEL_EDITOR`, `injectDataModelEditing`, `OntologyGraphComponent`
- **Public interface**: 19 `export *` from `src/index.ts`, but only the routed components, two services and two guards are consumed elsewhere. In practice the outside world imports one symbol: `ProjectPageService`.
- **Local-context kit**: `src/index.ts`, `src/lib/project-page.service.ts`, `src/lib/project-page.guard.ts`, `src/lib/data-browser-page.component.ts`, `src/lib/project-settings/view-restrictions/view-restrictions-page.service.ts`, `src/lib/stories.helpers.ts`, `apps/dsp-app/src/app/app.routes.ts`
- **Depends on**: `dsp-js`, `vre/3rd-party-services/api`, `vre/3rd-party-services/open-api`, `vre/core/config`, `vre/core/error-handler`, `vre/core/session`, `vre/pages/data-browser`, `vre/pages/search/search-filters`, `vre/pages/system/system`, `vre/pages/user-settings/user`, `vre/resource-editor/resource-editor`, `vre/shared/app-common`, `vre/shared/app-common-to-move`, `vre/shared/app-helper-services`, `vre/ui/notification`, `vre/ui/progress-indicator`, `vre/ui/string-literal`, `vre/ui/styles`, `vre/ui/ui`
- **Used by**: `dsp-app`, `vre/pages/ontology/list`, `vre/pages/ontology/ontology`, `vre/pages/search/advanced-search`
- **Boundary rules**:
    - Page-level state is a component-provided service listed in `providers:`, not a root singleton. `docs-only`
    - A project identifier is a UUID in routes and an IRI in services. `ProjectService.IriToUuid` and `uuidToIri` are the only permitted conversion. `docs-only`
    - License captions are managed in `src/lib/description/license-captions-mapping.ts`. `docs-only`
    - The Data models pages edit only through `injectDataModelEditing()`, which calls the `DATA_MODEL_EDITOR` the app provides (`DataModelEditorService` in `vre/pages/ontology/ontology`); without it they only read. This library does not import the editor library. `structure`
    - The class side panel (`ResourceClassPanelComponent`) is read-only, and only the Diagram (`OntologyMapPageComponent`) opens it, from the `panel` URL parameter. The Resource classes and Properties pages edit on their cards and table and show no panel. `review`
    - Export from `src/index.ts` only when a symbol is routed or consumed across a library boundary. `docs-only`
- **Durable state**:
    - `ProjectPageService`, root-provided, holding `_currentProjectIdSubject`, `_reloadProjectSubject` and a mutable `_currentProject` written by a `tap` inside `currentProject$`. The synchronous getter throws if nothing has subscribed yet. Seeded by `ProjectPageGuard.canActivate`, so navigation order matters.
    - `CollaborationPageService.reloadProjectMembers$` is a public BehaviorSubject that any consumer can push to.
    - `ViewRestrictionsPageService` and `ViewRestrictionsByPropertyPageService` each hold a private `Map` cache scoped to the page lifetime.
    - The Data tab's class view has two fetchers, `ResourcesListFetcherComponent` (list) and `DataTableFetcherComponent` (table), only one mounted at a time. Their query, count and paging pipeline is a deliberate copy kept in step by comments; both write `ResourceResultService.numberOfResults` and reset its page index on a query change. A fix to one belongs in the other.
    - `DataClassUrlStateService` (via `provideDataClassSearch()`) owns the class view's sort, fulltext and filter URL state; the table's sort and filter header controls write through it.
- **Fingerprint**: `185b75ff6b43`

### vre/pages/data-browser

- **Bazel package**: `//frontend/libs/vre/pages/data-browser`
- **Paths**: `libs/vre/pages/data-browser/**`
- **Purpose**: The resource list, the resource table and the viewer split pane used to browse a project's data. It is a component library, not a routed page; the route and the fetchers that feed it live in `vre/pages/project/project`.
- **Key entities**: `ResourceBrowserComponent`, `MultipleViewerService`, `MultipleViewerComponent`, `ComparisonComponent`, `ResourcesListComponent`, `ResourceListItemComponent`, `ResourceLinkDialogComponent`, `ResourceClassCountApi`, `ProjectShortnameService`, `DataTableComponent`, `TableColumn`, `buildColumnModel`, `buildRow`, `TablePropertyCellComponent`, `TableViewStateService`, `TableLayoutService`, `TableViewOptionsComponent`
- **Public interface**: Named exports from `src/index.ts`, plus `export *` of `table-view/table-column.model.ts` (column keys and widths).
- **Local-context kit**: `src/index.ts`, `src/lib/comparison/multiple-viewer.service.ts`, `src/lib/list-view/resources-list.component.ts`, `src/lib/table-view/data-table.component.ts`, `src/lib/table-view/table-row.model.ts`, `src/lib/table-view/table-view-state.service.ts`, `libs/vre/shared/app-helper-services/src/lib/resource-result.service.ts`
- **Depends on**: `dsp-js`, `vre/3rd-party-services/open-api`, `vre/core/config`, `vre/core/session`, `vre/resource-editor/resource-editor`, `vre/shared/app-common`, `vre/shared/app-helper-services`, `vre/ui/progress-indicator`, `vre/ui/string-literal`, `vre/ui/styles`, `vre/ui/ui`
- **Used by**: `vre/pages/project/project`, `vre/pages/search/advanced-search`, `vre/pages/search/search`
- **Boundary rules**:
    - `ResourcesListComponent`, `ResourceListComponent` and `ResourceListItemComponent` are three near-identical names; only the first is public. `docs-only`
    - `DataTableComponent` is presentational: resources, columns and layout come in as inputs, gestures go out as outputs; it knows nothing of Gravsearch or the URL. Its cells mount the resource viewer's own property-value components, so a new service dependency of those components must be provided by `TablePropertyCellComponent` too. `review`
    - Rows are memoised per `ReadResource` object: only a resource whose object changed is rebuilt, so an editor open in one row survives a save in another. Do not rebuild every row from a computed. `review`
- **Durable state**:
    - `MultipleViewerService`, provided in two different places, so which instance a component sees depends on its ancestor. It holds `_selectedResourcesSubject` plus two plain mutable public fields, `selectMode` and `searchKeyword`, written from outside this library. See Cross-cutting concerns.
    - `ProjectShortnameService`, a root-provided `Map` keyed by project IRI, `shareReplay`d and never invalidated, so a renamed project keeps its old shortname for the session. It is not exported from the barrel, so the cache is undiscoverable from outside.
    - `TableViewStateService`, root-provided, holds the current class's table columns and layout; `init()` replaces them per class and is called by `DataTableFetcherComponent`, while `TableViewOptionsComponent` (in the class header) writes visibility and row height. Not reset when the table is left. Root scope is contrary to frontend ADR-0003 and is a known follow-up.
    - `TableLayoutService`, reached only through `TableViewStateService` and not exported from the barrel, is the single writer of `localStorage['dsp.dataBrowser.tableLayout.v<N>.<classIri>']` (one key per resource class; bump `SCHEMA_VERSION` on a breaking layout change).
- **Fingerprint**: `36913325fbae`

### vre/pages/ontology/ontology

- **Bazel package**: `//frontend/libs/vre/pages/ontology/ontology`
- **Paths**: `libs/vre/pages/ontology/ontology/**`
- **Purpose**: Editing a data model for the Data models pages: the dialogs that create and edit data models, resource classes and properties, and the service that saves classes' properties, cardinalities and form order. It has no page of its own.
- **Key entities**: `DataModelEditorService`, `OntologyEditService`, `MakeOntologyFor`, `PropertyForm`, `CreatePropertyData`, `EditPropertyFormDialogComponent`, `CreateResourceClassDialogComponent`, `GuiAttrListComponent`
- **Public interface**: One export, `DataModelEditorService`, which the app provides as `DATA_MODEL_EDITOR` (declared in `vre/pages/project/project`). `OntologyEditService` is not exported: the editor service creates one per dialog or save, on the data model of what it edits.
- **Local-context kit**: `src/index.ts`, `src/lib/forms/data-model-editor.service.ts`, `src/lib/services/ontology-edit.service.ts`, `src/lib/services/make-ontology-for.ts`, `src/lib/ontology.types.ts`, `src/lib/forms/property-form/property-form.type.ts`, `libs/vre/pages/project/project/src/lib/ontology-map/data-model-editor.ts`, `libs/vre/shared/app-helper-services/src/lib/default-data/default-properties.ts`
- **Depends on**: `dsp-js`, `vre/3rd-party-services/api`, `vre/3rd-party-services/open-api`, `vre/core/config`, `vre/pages/ontology/list`, `vre/pages/project/project`, `vre/pages/user-settings/user`, `vre/shared/app-common`, `vre/shared/app-common-to-move`, `vre/shared/app-helper-services`, `vre/ui/notification`, `vre/ui/progress-indicator`, `vre/ui/string-literal`, `vre/ui/styles`, `vre/ui/ui`
- **Used by**: `dsp-app`
- **Boundary rules**:
    - The property-type registry is not in this library. Adding a property type touches `default-properties.ts` and `ontology.service.ts` in `vre/shared/app-helper-services`, then possibly `make-ontology-for.ts` here and a branch in `property-form.component.ts`. Four files, two libraries, no single registry. `docs-only`
    - Writes to a class's properties (add, remove, cardinality, form order) go through `DataModelEditorService`, which runs them one after another: each reads the data model afresh, since the API refuses a change made from an older reading. `structure`
    - A "cardinality" is the class-to-property binding with its count, which is dsp-api's meaning of the term; the dsp-js `Cardinality` enum is only the count. Two code comments in this library complain about the overlap. See CONTEXT.md. `docs-only`
- **Durable state**: `OntologyEditService`, created per dialog or save and dropped after it, holding `_currentOntology`, `_currentOntologyInfo`, `_projectOntologiesSubject`, `_listsInProjectSubject`, `_isTransacting` and `_canDeletePropertyMap`. `DataModelEditorService` keeps only its queue of saves; after a save, the Data models pages read the whole project again through `ProjectPageService.reloadProject()`.
- **Fingerprint**: `e5f069191c09`

### vre/pages/ontology/list

- **Bazel package**: `//frontend/libs/vre/pages/ontology/list`
- **Paths**: `libs/vre/pages/ontology/list/**`
- **Purpose**: The controlled-vocabulary editor: the list page and its recursive node tree, plus the create and edit dialogs.
- **Key entities**: `ListPageComponent`, `ListInfoFormComponent`, `ListItemComponent`, `ListItemService`, `ListItemFormComponent`, `ReusableListItemFormComponent`, `ActionBubbleComponent`
- **Public interface**: `ListInfoFormComponent` and the create and edit item dialogs, exported so `vre/pages/ontology/ontology` can open them; `isListNodeInUseRefusal`, which tells a delete the API refused because the node is in use.
- **Local-context kit**: `src/index.ts`, `src/lib/list-page.component.ts`, `src/lib/list-page.component.html`, `src/lib/list-item/list-item.service.ts`, `src/lib/list-item/list-item.component.ts`, `src/lib/list-item-form/list-item-form.component.ts`, `src/lib/list-info-form/list-info-form.component.ts`
- **Depends on**: `dsp-js`, `vre/3rd-party-services/api`, `vre/3rd-party-services/open-api`, `vre/core/config`, `vre/pages/project/project`, `vre/shared/app-common`, `vre/shared/app-helper-services`, `vre/ui/notification`, `vre/ui/progress-indicator`, `vre/ui/string-literal`, `vre/ui/ui`
- **Used by**: `dsp-app`, `vre/pages/ontology/ontology`
- **Boundary rules**:
    - No cache. Every mutation calls `ListApiService` directly from a component and re-fetches. Writers are spread across six files. `docs-only`
    - `src/lib/list-page.component.ts` constructs a list IRI by string interpolation rather than through a helper. `docs-only`
    - This library has no unit tests and no stories. Its only coverage is the Cypress suite (`lists.cy.ts`, `list-management.cy.ts`), which runs in CI but is not type-checked. `docs-only`
- **Durable state**: `ListItemService`, component-scoped, holding `_projectInfos` and a bare public `onUpdate$` Subject that any of its three injectors can push to. An event bus with no ownership.
- **Fingerprint**: `e41289f0b72f`

### vre/pages/search/advanced-search

- **Bazel package**: `//frontend/libs/vre/pages/search/advanced-search`
- **Paths**: `libs/vre/pages/search/advanced-search/**`
- **Purpose**: The Search tab page. It hosts the chip bar from `vre/pages/search/search-filters`, keeps the search state in the URL and runs the compiled Gravsearch query. The filter UI, statement builder and query generation live in `search-filters`; this library adds the page, the data-model and resource-class chips, ordering and the URL binding.
- **Key entities**: `AdvancedSearchPageComponent`, `AdvancedSearchResultsComponent`, `SearchUrlSyncService`, `DerivedSearchStateService`, `DataModelChipComponent`, `ResourceClassChipComponent`, `OrderByComponent`
- **Public interface**: `src/index.ts`: the page and results components and `provideAdvancedSearch()`. All services are internal.
- **Local-context kit**: `src/lib/providers.ts`, `src/lib/service/search-url-sync.service.ts`, `src/lib/service/derived-search-state.service.ts`, `src/lib/advanced-search-page.component.ts`, `README.md`
- **Depends on**: `dsp-js`, `vre/core/config`, `vre/core/error-handler`, `vre/pages/data-browser`, `vre/pages/project/project`, `vre/pages/search/search-filters`, `vre/shared/app-common`, `vre/shared/app-common-to-move`, `vre/shared/app-helper-services`, `vre/ui/progress-indicator`, `vre/ui/styles`, `vre/ui/ui`
- **Used by**: `dsp-app`
- **Boundary rules**:
    - `provideAdvancedSearch()` page-scopes `SearchUrlSyncService` and `DerivedSearchStateService` on top of `provideSearchFilters()`, and binds the `SearchFilterState` port to `SearchUrlSyncService` with `useExisting`. None is root-provided. `structure`
    - Several inline comments record DSP-API behaviour verified empirically (DEV-6889 negation over multivalued properties, the `?mainRes` type-anchor rule). Those are backend constraints, not style. `docs-only`
    - The README names two classes that no longer exist (`SearchDerivationService` is now `DerivedSearchStateService`, `PropertyFormManager` is now `StatementDraftStore`) and still describes the layout from before the `search-filters` split. `docs-only`
- **Durable state**:
    - The URL query parameters `q`, `ontology`, `class`, `filters`, `orderBy`, `orderDir`. `SearchUrlSyncService.writeState` is the single write API. The data-model chip, the resource-class chip and the order-by component call it directly; the chip bar reaches it through the `SearchFilterState` port.
- **Fingerprint**: `none`

### vre/pages/search/search-filters

- **Bazel package**: `//frontend/libs/vre/pages/search/search-filters`
- **Paths**: `libs/vre/pages/search/search-filters/**`
- **Purpose**: The filter chip bar, statement builder and Gravsearch generation, extracted from `vre/pages/search/advanced-search` so the Data tab's class view can filter with the same UI. State reaches it through the `SearchFilterState` port, which each host provides.
- **Key entities**: `SearchFilterState`, `ConfirmedSearchStateService`, `StatementDraftStore`, `GravsearchService`, `GravsearchWriter`, `OntologyDataService`, `FilterEditorRequestService`, `AdvancedSearchBarComponent`, `FilterEditorPopoverComponent`, `StatementFieldsComponent`, `FilterParam`
- **Public interface**: `src/index.ts`.
- **Local-context kit**: not yet explored. This entry was added without exploration and carries no fingerprint, so `/dune:dune-map check` reports it stale until a full `update`.
- **Depends on**: `dsp-js`, `vre/core/config`, `vre/shared/app-common`, `vre/shared/app-helper-services`, `vre/shared/calendar`, `vre/ui/date-picker`, `vre/ui/nested-menu`, `vre/ui/string-literal`, `vre/ui/styles`, `vre/ui/ui`
- **Used by**: `vre/pages/project/project`, `vre/pages/search/advanced-search`
- **Boundary rules**:
    - Gravsearch is assembled by string concatenation of template-literal fragments in `src/lib/service/gravsearch-writer.ts` and `src/lib/service/gravsearch.service.ts`. The injection defences live in `src/lib/model.ts`, not in the writer: `escapeForGravsearchStringLiteral`, `escapeSparqlStringLiteral` and `sanitizeSparqlIri`. Values reach them from the untrusted `filters` URL parameter, so any new value path must route through an escaper. `review`
    - `provideSearchFilters()` returns the library's services for the host page to scope; none is root-provided. The host must also provide `SearchFilterState`. `structure`
- **Durable state**:
    - None of its own in the URL: confirmed filters are read and written through the `SearchFilterState` port.
    - `StatementDraftStore`, ephemeral: the unconfirmed filter drafts.
    - `OntologyDataService._selectedOntology`, ephemeral: the ontology the editor offers properties from.
- **Fingerprint**: `none`

### vre/pages/search/search

- **Bazel package**: `//frontend/libs/vre/pages/search/search`
- **Paths**: `libs/vre/pages/search/search/**`
- **Purpose**: Full-text search results pages, plus the shared result component. It also hosts `GlobalPageComponent`, the application shell for the home, help and profile routes, which does not belong here.
- **Key entities**: `SearchResultComponent`, `FulltextSearchResultsPageComponent`, `GlobalPageComponent`
- **Public interface**: Three `export *` lines, of which only `FulltextSearchResultsPageComponent` and `GlobalPageComponent` are used outside the library.
- **Local-context kit**: `src/index.ts`, `src/lib/search-result.component.ts`, `src/lib/fulltext-search-results-page.component.ts`, `src/lib/global-page.component.ts`
- **Depends on**: `dsp-js`, `vre/core/config`, `vre/core/error-handler`, `vre/pages/data-browser`, `vre/shared/app-common-to-move`, `vre/shared/app-helper-services`, `vre/ui/progress-indicator`, `vre/ui/styles`, `vre/ui/ui`
- **Used by**: `dsp-app`
- **Boundary rules**:
    - Full-text search here is a different mechanism from the full-text field inside advanced search. This library calls `doFulltextSearch` with no Gravsearch involved. See CONTEXT.md. `docs-only`
    - The project `search` route redirects to advanced search, which orphaned this library's project-search components. #3437 deleted them along with `SearchParamsService` and `GravsearchSearchParams`. `docs-only`
- **Durable state**: none.
- **Fingerprint**: `6a3d3a1e100b`

### vre/pages/system/system

- **Bazel package**: `//frontend/libs/vre/pages/system/system`
- **Paths**: `libs/vre/pages/system/system/**`
- **Purpose**: The system administration area: the `/system` shell and the all-projects and all-users lists with their dialogs. It also holds the cookie policy page and a generic sort button, neither of which is system administration.
- **Key entities**: `SystemPageComponent`, `ProjectsComponent`, `ProjectsListComponent`, `UsersTabComponent`, `UsersTabService`, `UsersListComponent`, `CreateUserDialogComponent`, `EraseProjectDialogComponent`, `MembershipComponent`, `SortButtonComponent`, `CookiePolicyComponent`
- **Public interface**: 14 `export *` lines from `src/index.ts`.
- **Local-context kit**: `src/lib/system-page.component.ts`, `src/lib/projects/projects.component.ts`, `src/lib/projects/projects-list/projects-list.component.ts`, `src/lib/users/users-tab.component.ts`, `src/lib/users/users-list/users-list.component.ts`, `src/lib/users/users-list/users-list-row-menu.component.ts`, `src/index.ts`
- **Depends on**: `dsp-js`, `vre/3rd-party-services/api`, `vre/3rd-party-services/open-api`, `vre/core/config`, `vre/core/error-handler`, `vre/core/session`, `vre/pages/user-settings/user`, `vre/shared/app-common`, `vre/shared/app-common-to-move`, `vre/shared/app-helper-services`, `vre/ui/notification`, `vre/ui/progress-indicator`, `vre/ui/styles`, `vre/ui/ui`
- **Used by**: `dsp-app`, `vre/pages/project/project`
- **Boundary rules**:
    - This library imports `AllProjectsService` from `vre/pages/user-settings/user`, a page depending on a page. The shared service lives in the library that reads like the leaf. `docs-only`
    - `ProjectsComponent` is routed from both this library's routes and `/my-profile/projects`, forking on an `@Input()`. A component spanning two libraries' routes is why neither has a clean boundary. `docs-only`
    - Every `Title.setTitle()` call here is hardcoded English that never passed through `en.json`, so it is invisible to translation. `docs-only`
- **Durable state**: `localStorage['sortProjectsBy']` written by `projects-list.component.ts`, and `localStorage['sortUsersBy']` written by `users-list.component.ts`. Both are raw string keys rather than constants, and `sortUsersBy` is cast unchecked to `UserSortKey`.
- **Fingerprint**: `1eb887003780`

### vre/pages/user-settings/user

- **Bazel package**: `//frontend/libs/vre/pages/user-settings/user`
- **Paths**: `libs/vre/pages/user-settings/user/**`
- **Purpose**: Nominally the account area. It also owns the public landing page and the application-wide `AllProjectsService`, neither of which is user settings.
- **Key entities**: `UserComponent`, `ProfileComponent`, `AccountComponent`, `EditUserDialogComponent`, `EditPasswordDialogComponent`, `ProjectOverviewComponent`, `ProjectCardComponent`, `AllProjectsService`, `existingNamesAsyncValidator`, `EduIdCallbackComponent`, `EduIdClaimsComponent`
- **Public interface**: 13 `export *` lines from `src/index.ts`.
- **Local-context kit**: `src/lib/user.component.ts`, `src/lib/account/account.component.ts`, `src/lib/profile/profile.component.ts`, `src/lib/project-overview/project-overview.component.ts`, `src/lib/project-overview/all-projects.service.ts`, `src/index.ts`
- **Depends on**: `dsp-js`, `vre/3rd-party-services/api`, `vre/core/config`, `vre/core/session`, `vre/shared/app-common-to-move`, `vre/shared/app-help-page`, `vre/shared/app-helper-services`, `vre/ui/notification`, `vre/ui/progress-indicator`, `vre/ui/styles`, `vre/ui/ui`
- **Used by**: `dsp-app`, `vre/pages/ontology/ontology`, `vre/pages/project/project`, `vre/pages/system/system`
- **Boundary rules**:
    - This library used to hold the sole provider of `DspApiConnectionToken`, so the root injector could not boot without a page library. #3436 moved it to `vre/core/session`, where the `providers` of `appConfig` (`apps/dsp-app/src/app/app.config.ts`) now register it. `docs-only`
    - The library's Jest target (`test_srcs` in `BUILD.bazel`) runs `edu-id-callback.component.spec.ts` and `user.component.spec.ts`; the other components have no unit tests. `structure`
    - `src/lib/edu-id/` holds the edu-ID prototype: `EduIdCallbackComponent` is a sign-in page, not a user setting, and sits here only next to the claims tab; `EduIdClaimsComponent` is the user page's flag-gated `edu-id` tab. `docs-only`
- **Durable state**: none of its own; `AllProjectsService` caches the project list for the session.
- **Fingerprint**: `94fe69fd3e13`

### vre/resource-editor/resource-editor

- **Bazel package**: `//frontend/libs/vre/resource-editor/resource-editor`
- **Paths**: `libs/vre/resource-editor/resource-editor/**`
- **Purpose**: The resource viewer and editor: media representations, property and value display and editing, regions, segments, compound navigation and the resource creation flow. The largest library in the repository at 413 files, with only four exports.
- **Key entities**: `ResourceFetcherService`, `ResourceDispatcherComponent`, `getResourceType`, `ResourceType`, `RegionService`, `SegmentsService`, `CompoundService`, `PropertiesDisplayService`, `PropertyValueService`, `FootnoteService`, `OsdDrawerService`, `RepresentationService`, `propertiesTypeMapping`, `fileValueMapping`, `TemplateViewerSwitcherComponent`, `TemplateEditorSwitcherComponent`
- **Public interface**: Exactly four components: `SingleResourcePageComponent`, `ResourceFetcherComponent`, `ResourceFetcherDialogComponent`, `CreateResourceDialogComponent`. No services, tokens or providers are exported.
- **Local-context kit**: this library has two independent registration axes and no single kit covers both. Pick the axis first.
    - Resource-type axis: `src/lib/resource-type.ts`, `src/lib/get-resource-type.ts`, `src/lib/resource-dispatcher.component.ts`, a sibling wrapper such as `src/lib/resource/plain/resource-plain.component.ts`, `src/lib/representation/resource-fetcher.service.ts`, `src/lib/representation/region.service.ts`
    - Value-type axis: `src/lib/properties/properties-display/template-switcher/template-viewer-switcher.component.ts`, `.../template-editor-switcher.component.ts`, `.../property-value/resource-payloads-mapping.ts`, `.../property-value/property-values.component.ts`, `.../property-value/property-value.service.ts`, `src/lib/representation/resource-fetcher.service.ts`
    - Sufficiency note: for a cross-cutting change, such as a new state flow or a permission rule, no bounded set exists. `RegionService` has eight writers on selection and `ResourceFetcherService.reload()` has eleven callers, so such a change needs roughly fifteen files open. This is the strongest case in the repository for a colocated CLAUDE.md.
- **Depends on**: `dsp-js`, `vre/3rd-party-services/api`, `vre/3rd-party-services/open-api`, `vre/core/config`, `vre/core/error-handler`, `vre/core/session`, `vre/shared/app-common`, `vre/shared/app-helper-services`, `vre/shared/calendar`, `vre/ui/date-picker`, `vre/ui/nested-menu`, `vre/ui/notification`, `vre/ui/progress-indicator`, `vre/ui/string-literal`, `vre/ui/styles`, `vre/ui/ui`
- **Used by**: `dsp-app`, `vre/pages/data-browser`, `vre/pages/project/project`
- **Boundary rules**:
    - `template-viewer-switcher.component.ts` and `template-editor-switcher.component.ts` carry thirteen mirrored cases each and must be kept in sync by hand. Nothing enforces the mirror. `docs-only`
    - A new resource-type wrapper must declare `providers: [PropertiesDisplayService, ...]`. Omitting it is a silent runtime DI failure, not a compile error. `docs-only`
    - Adding a resource type means editing `resource-dispatcher.component.ts` in two places: the `@case` and the `imports:` array. Missing the `imports:` entry fails the build with NG8001. `static-analysis`
    - The value-viewer layer reaches into the representation layer by relative path (`properties/.../viewer-components/` importing from `representation/`). This is the one internal layering violation. `docs-only`
    - Four doc comments are the de facto architecture record: in `get-resource-type.ts`, `region.service.ts`, `property-value.service.ts` and `representation.service.ts`. `docs-only`
- **Durable state**: no application-wide domain state. Almost everything is component-scoped. The hotspots:
    - `RegionService._selectedRegion`, eight writers across five files. The OpenSeadragon canvas, the annotation tab and the toolbar all race to set selection. Highest-risk state in the library.
    - `RegionService._regionsSubject`, three write paths, where `filterToRegion` destructively narrows the same subject that pagination is still filling.
    - `ResourceFetcherService._resourceSubject`, whose `reload()` is called from eleven sites. Every mutation in the library funnels through a full refetch. This is the library's implicit change-propagation mechanism and it is undocumented.
    - `PropertiesDisplayService`, the only persistent state here, backed by `localStorage['SHOW_ALL_PROPERTIES']` and `['SHOW_ALL_COMMENTS']`. Twelve instances share the persisted value but not the live BehaviorSubject, so toggling in one does not propagate to another. The class has no `@Injectable()` decorator and works only because it has no constructor dependencies.
- **Fingerprint**: `716862742a45`

### build-tooling

- **Bazel package**: none
- **Paths**: `tools/**`, `scripts/**`, `.storybook/**`, `types/**`, `mocks/**`, `nix/**`, `../platforms/**`, `../MODULE.bazel`, `../MODULE.bazel.lock`, `BUILD.bazel`, `../.bazelrc`, `../.bazelversion`, `../.bazelignore`, `justfile`, `../flake.nix`, `../flake.lock`, `.envrc`, `angular.json`, `tsconfig.base.json`, `package.json`, `pnpm-lock.yaml`, `pnpm-workspace.yaml`, `.npmrc`, `vendor/**`, `eslint.config.mjs`, `eslint.config.angular.mjs`, `jest.preset.js`, `jest.resolver.js`, `.editorconfig`, `.prettierrc`, `.prettierignore`, `.markdownlint.json`, `.remarkrc.json`, `knip.jsonc`, `.gitignore`, `pixeleye/**`, `libs/.gitkeep`
- **Purpose**: The app's part of the root Bazel module (`../MODULE.bazel`), the `vre_library` and `vre_application` macros, the `just` recipes, the Nix dev shells (`devShells.frontend` and `devShells.frontend-e2e` in `../flake.nix`), and the lint, test, Storybook and Pixeleye configuration for the whole workspace, plus ambient type declarations and test mocks.
- **Key entities**: `vre_library`, `vre_application`, `vre_jest_test`, `LIBRARIES`, `APPLICATIONS`, `TYPE_MAY_DEPEND_ON`, `package_visibility`, `extra_visibility`, `LOOSE_LIBRARIES`, `visibility-check.sh`, `write_manifest.sh`, `openapi_files_test`
- **Public interface**: The `just` recipes (`just help`); `vre_library` in `tools/angular/defs.bzl` for a library's `BUILD.bazel`; `LIBRARIES` in `tools/angular/visibility.bzl` for its type and scope. `tsconfig.base.json` `paths` stays the list of aliases the IDE and the ESLint rules read; the build generates each library's own tsconfig.
- **Local-context kit**: `tools/angular/defs.bzl`, `tools/angular/visibility.bzl`, `justfile`, `../MODULE.bazel`, `../.bazelrc`, `tsconfig.base.json`, `eslint.config.mjs`
- **Depends on**: none
- **Used by**: every component, implicitly
- **Boundary rules**:
    - Adding a library means a `BUILD.bazel` calling `vre_library`, a `LIBRARIES` entry with its frontend ADR-0001 type and scope, and its alias in `tsconfig.base.json`. Nothing generates them. A package missing from `LIBRARIES` fails to load (`structure`); an alias whose directory has no `BUILD.bazel` fails `just tsconfig-paths-check` in `just ci` (`static-analysis`); a package without an alias is caught by nothing until its first importer fails with TS2307 (`docs-only`).
    - A library's `visibility` is derived from its type and scope, so a dependency the tiers forbid fails `bazel build` (`structure`). The exceptions are `extra_visibility` entries (frontend ADR-0001 decision 6); nothing but review stops a new one, so never add one to make a build pass (`review`).
    - The ESLint `no-restricted-imports` rule rejects an `@dasch-swiss/*/src/*` import and a relative import across a library root (frontend ADR-0002). It does not see a dynamic `import()`, and `apps/dsp-app/cypress/` is in its `ignores`. `static-analysis`
    - `tools/angular/loose.bzl` lists four libraries that compile without the strict TypeScript flags, each with its issue (DEV-7796 to DEV-7799). Do not add to it. `review`
    - `rules_angular` and `rules_sass` are `git_override` commit pins in `../MODULE.bazel`, moved only to a commit Angular CLI or `angular/components` pins (frontend ADR-0007). `review`
    - Every command CI runs is a `just` recipe run in `nix develop ..#frontend`; a tool Bazel cannot provide comes from `../flake.nix`. `just node-version-check` and `just playwright-version-check` hold the Nix shell and the npm pins together. `static-analysis`
- **Durable state**: `LIBRARIES` in `tools/angular/visibility.bzl`, the single writer of every library's type and scope. `tsconfig.base.json` `paths`: one alias per library, a `testing` secondary entry for `app-helper-services`, and `@dsp-app/*` for the application; `just tsconfig-paths-check` keeps them in step with the packages.
- **Fingerprint**: `6eba7c17f8e5`

### ci-release

- **Bazel package**: none
- **Paths**: `../.github/workflows/app-*.yml`, `../.github/workflows/release-dsp-js.yml`, `../.github/actions/bazel-setup/**`, `../.github/release-please/**`, `CHANGELOG.md`
- **Purpose**: The application's continuous integration workflows and release automation for both the application and the published `dsp-js` package, all in the root `.github/`. The release-please configuration is shared with the dsp-api component.
- **Key entities**: `release-dsp-js.yml`, `app-ci.yml`, `e2e-images-load`, `release-please`
- **Public interface**: None.
- **Local-context kit**: `../.github/workflows/app-ci.yml`, `../.github/release-please/config.json`, `../.github/release-please/manifest.json`
- **Depends on**: none
- **Used by**: none
- **Boundary rules**:
    - release-please owns `CHANGELOG.md` and every version field. Never hand-edit either. It runs from the root `create-release.yml` with `../.github/release-please/config.json`, where `dsp-app` is the component at path `frontend` and `dsp-js` the one at `frontend/libs/dsp-js`. `review`
    - Every job runs with `working-directory: frontend` as `nix develop ..#frontend --command just <recipe>`, the E2E jobs in `..#frontend-e2e`; `../.github/actions/bazel-setup` sets up Nix, the Bazel caches and the NativeLink remote flags in `BAZEL_FLAGS`. `structure`
    - Dependency updates are made by hand, and Dependabot opens npm security PRs plus a monthly PR moving the SHA-pinned GitHub Actions; Renovate is disabled for the repository (`../.github/renovate.json`); `docs/contribution/dependency-coupling.md` records why packages are coupled. `docs-only`
    - `dsp-js` publishes to NPM on `dsp-js-v*` tags via `../.github/workflows/release-dsp-js.yml`. `docs-only`
    - The `changes` job's `app`, `app_e2e`, `app_docs` and `api` outputs come from the filters in `../.github/change-filters.yml`, shared with `build-and-test.yml`: `api` is true for a change the API's build or images can read, and for any path the filters do not exclude; `app` leaves out the docs site (`docs/`, `mkdocs.yml`) and the `*.md` directly in `frontend/`, which only `app_docs` covers, and of the app workflows lists only `app-ci.yml`. `DSP-APP Unit tests` runs on `app` or `api`, the E2E matrix on `app_e2e` (`app` without `k6/`) or `api`, `Docs Build Test` on `app` or `app_docs`, the other app jobs on `app` only. `structure`
    - The E2E job runs `just e2e-images-load` as its own step before the stack starts, so the stack runs the API, Sipi and Fuseki images built from the same commit; `e2e-stack-wait` fails when the api container runs another image. `static-analysis`
    - `../.github/workflows/app-ci.yml` runs the Cypress suite as the `dsp-app-e2e-tests` matrix, gated by the required `dsp-app-e2e-tests-status` job. The matrix skips when the `changes` job's `app_e2e` and `api` are both false; exclude a path from `app_e2e` only if nothing the built app or the E2E run reads lives there. `static-analysis`
    - The E2E jobs run in `..#frontend-e2e`, which is the `frontendBase` package list of `../flake.nix` plus Chromium on Linux; a tool they call goes in `frontendBase`. `review`
- **Durable state**: `../.github/release-please/manifest.json`, the released version of record.
- **Fingerprint**: `f7c7c0204b21`

### deployment

- **Bazel package**: none
- **Paths**: `nginx/**`, `docker-compose.observability.yml`
- **Purpose**: The nginx configuration the image serves the built application with, including security headers and runtime config templating, and the local observability stack. The image itself is `//frontend/apps/dsp-app/image` (`rules_oci`), in `dsp-app`.
- **Key entities**: `default.conf.template`, `nginx-security-headers.conf`
- **Public interface**: The files the image layers copy.
- **Local-context kit**: `apps/dsp-app/image/BUILD.bazel`, `scripts/nginx-smoke-test.sh`, `nginx/default.conf.template`, `nginx/nginx-security-headers.conf`, `apps/dsp-app/src/config/`
- **Depends on**: none
- **Used by**: none
- **Boundary rules**: The runtime config file that `apps/dsp-app/src/main.ts` fetches is supplied at deploy time. Changing the config schema means changing both `vre/core/config` and whatever provides `config.<env>.json`. `docs-only`
- **Durable state**: none in the repository.
- **Fingerprint**: `c6fab6de09ef`

### load-tests

- **Bazel package**: none
- **Paths**: `k6/**`
- **Purpose**: A self-contained k6 load-testing setup with its own justfile, Docker Compose stack and Grafana dashboard. Independent of the Bazel workspace.
- **Key entities**: `grafana_dashboard.json`, `justfile`
- **Public interface**: None.
- **Local-context kit**: `k6/README.md`, `k6/justfile`, `k6/docker-compose.yml`
- **Depends on**: none
- **Used by**: none
- **Boundary rules**: Not wired into Bazel or CI. Run manually via its justfile. `docs-only`
- **Durable state**: none.
- **Fingerprint**: `ea237ba0fa3b`

### project-docs

- **Bazel package**: none
- **Paths**: `docs/**`, `mkdocs.yml`, `README.md`, `LICENSE`
- **Purpose**: The MkDocs documentation site, the architecture decision records in `docs/adr/`, and the repository-level readme.
- **Key entities**: `mkdocs.yml` nav, `docs/adr/index.md`
- **Public interface**: The published documentation site. `docs/adr/` is the authoritative record of architectural decisions; `ARCH-MAP.md` describes what is, the ADRs decide what should be. The repository root has its own `../docs/adr/` with separate numbering, so a bare `ADR-NNNN` is ambiguous: cite these as frontend ADRs.
- **Local-context kit**: `mkdocs.yml`, `docs/index.md`, `docs/contribution/index.md`, `docs/adr/index.md`
- **Depends on**: none
- **Used by**: none
- **Boundary rules**:
    - Per-library `README.md` files are not part of this component. See Cross-cutting concerns. `docs-only`
    - Every ADR carries an enforcement level from the same enum this map uses (`structure | static-analysis | review | docs-only`). frontend ADRs 0001 to 0007 are Accepted; none is superseded. Frontend ADRs 0001, 0002, 0004, 0005 and 0006 were revised in place for the Bazel build, each saying so in its status line. `docs-only`
    - A new ADR must be added to the `nav` in `mkdocs.yml` and to the table in `docs/adr/index.md`. `mkdocs build --strict` does not catch an omission from either, because an un-navigated page is an INFO, not a warning. `review`
- **Durable state**: none.
- **Fingerprint**: `ffaa4a837784`

### agent-context

- **Bazel package**: none
- **Paths**: `CLAUDE.md`, `CONVENTIONS.md`, `REVIEW.md`, `CONTEXT.md`
- **Purpose**: The instructions, skills and architecture records that agents read.
- **Key entities**: `update-openapi-client`, `format-project-image` (skills in `../.claude/skills/`), the `frontend/**` overrides in `../eng.yaml`
- **Public interface**: `CLAUDE.md` is loaded automatically. `CONVENTIONS.md`, `REVIEW.md`, `ARCH-MAP.md` and `CONTEXT.md` are pull-on-demand and must not be `@`-imported; `CLAUDE.md` links `CONVENTIONS.md`, and the review job in `../.github/workflows/claude.yml` reads `REVIEW.md`. `eng.yaml` binds the `just` recipes for the eng plugin's agents.
- **Local-context kit**: `CLAUDE.md`, `CONVENTIONS.md`, `REVIEW.md`, `ARCH-MAP.md`, `CONTEXT.md`, `../.claude/skills/`
- **Depends on**: none
- **Used by**: none
- **Boundary rules**:
    - Two further `CLAUDE.md` files exist outside this component and are authoritative in their directories: `apps/dsp-app/src/assets/i18n/CLAUDE.md` and `apps/dsp-app/src/assets/images/project/CLAUDE.md`. `docs-only`
    - No library has its own `CLAUDE.md`. Architectural decisions live in `docs/adr/` (frontend ADRs 0001 to 0007) and are owned by the `project-docs` component, not this one. `docs-only`
- **Durable state**: none.
- **Fingerprint**: `3ed18d0fbcae`

## Cross-cutting concerns

These are values or mechanisms that span components and would multiply-map if treated as components.

- **The dual client.** Two clients reach dsp-api. Domains read through dsp-js models (`ReadProject`, `ReadResource`, `CreateResource`) require changes in `libs/dsp-js/`; regenerating the OpenAPI client does not surface a field there. Endpoints consumed through the generated client are generated from the API in the same checkout and need only `just openapi-generate`, in the same PR as the API change. If a new backend field does not arrive in the UI, determine which client the reading code uses before debugging further. The generator's `serviceSuffix` is `ApiService`, which is also the hand-written convention, so a call site does not reveal which client it is on without reading the import path.

- **The JWT.** One logical value with four physical homes: `localStorage['ACCESS_TOKEN']`, `KnoraApiConfig.jsonWebToken` on the shared config object, `UserService._user$`, and the `Authorization` header built per request by `authInterceptorFn`. Writers span `vre/core/session`, `vre/core/config`, `vre/pages/user-settings/user` and `libs/dsp-js`. dsp-js requests read the in-memory config; `HttpClient` requests read localStorage per request. The two paths can disagree.

- **The current UI language.** `LocalizationService` in `vre/shared/app-helper-services` owns `_currentLanguage$`, `localStorage['dsp_language']`, `document.documentElement.lang` and `TranslateService.use()`. Three writers: its own `init()`, `LanguageSwitcherComponent` in `vre/shared/app-common-to-move`, and `AuthService` in `vre/core/session`. Never call `TranslateService.use()` directly.

- **Result paging.** `ResourceResultService` lives in `vre/shared/app-helper-services` but is a shared blackboard between libraries. `vre/pages/data-browser` owns the pager widget and writes `pageIndex` while reading `numberOfResults`; `vre/pages/search/*` and `vre/pages/project/project` own the fetchers and write `numberOfResults` while reading `pageIndex$`. It works only because the writer and reader share an injector subtree. `vre/pages/project/project`'s data-browser page provides the service and so does its descendant fetcher, so the pager resolves to the fetcher's instance and the page-level provider is silently unused.

- **Resource selection in the browser.** `MultipleViewerService` in `vre/pages/data-browser` carries plain mutable public fields written from `vre/pages/project/project`, across a library boundary, with no setter and no change notification.

- **`window.__FARO__`.** Written by `GrafanaFaroService` in `vre/3rd-party-services/analytics`, read by `ErrorReportingService` in `vre/core/error-handler`. A cross-library global with no DI token.

- **localStorage keys.** Seven fixed keys plus one per-class family, owned by six different components: `ACCESS_TOKEN` (`vre/core/session`), `dsp_language` (`vre/shared/app-helper-services`), `SHOW_ALL_PROPERTIES` and `SHOW_ALL_COMMENTS` (`vre/resource-editor/resource-editor`), `sortProjectsBy` and `sortUsersBy` (`vre/pages/system/system`), `cookieBanner` (`dsp-app`), and `dsp.dataBrowser.tableLayout.v<N>.<classIri>` (`vre/pages/data-browser`, one key per resource class). There is no shared registry of key names. The one sessionStorage key, `eduIdReturnPath`, belongs to `vre/core/session`.

- **Per-library READMEs.** Every library except `vre/pages/search/search-filters` and `vre/ui/styles` has a `README.md` titled with its path alias. All but `dsp-js` and `vre/shared/app-helper-services` name the test command as `just test //<package>/...`.

## Conventions

### Module granularity

- **Local-context kit budget: 7 files.** One library exceeds it honestly: `vre/resource-editor/resource-editor` needs two axis-specific kits of six, and no bounded kit at all for cross-cutting state changes. That is recorded as a sufficiency problem rather than hidden by raising the budget.
- **One component per Bazel package.** The package is the unit `visibility` and the build graph see, and its barrel `src/index.ts` is the seam the import rules check, so components are drawn at that boundary.
- **Component names in this map are `tsconfig.base.json` path aliases.** Each entry records its Bazel package label, which is the alias's path under `//frontend/libs` or `//frontend/apps`.

### Dependency direction

The type and scope rules of frontend ADR-0001 are Bazel `visibility`, derived from `LIBRARIES` in `tools/angular/visibility.bzl`.

| Rule | Enforcement |
| --- | --- |
| No dependency cycles between libraries. Bazel rejects a cycle in the target graph. | `structure` |
| No library depends on the application. `//frontend/apps/dsp-app` makes only its translation files visible to a library, as `vre/shared/app-help-page`'s test data. | `structure` |
| Imports cross a library boundary through the `@dasch-swiss/*` alias, never a deep path. ESLint `no-restricted-imports`, blind to dynamic `import()`; `apps/dsp-app/cypress/**` is ignored. | `static-analysis` |
| No library imports application SCSS. The shared partials are `vre/ui/styles`, declared in `sass_deps`; an undeclared `@use` fails the compile. | `structure` |
| Type tiers: `ui` depends on `ui` and `util`, `data-access` on `data-access` and `util`, `util` on `util`. **Four exceptions**, all into `ui/string-literal` or `ui/ui`: from `core/config`, `shared/app-common`, `shared/app-helper-services` and `3rd-party-services/open-api` (frontend ADR-0001 decision 7, DEV-7552). `dsp-js` is visible to every library (frontend ADR-0001 decision 8). | `structure` |
| `pages/*` libraries of different scopes do not depend on each other. **Seven exceptions**: `project/project` is visible to `ontology/list`, `ontology/ontology` and `search/advanced-search`; `user-settings/user` to `ontology/ontology`, `project/project` and `system/system`; `system/system` to `project/project` (frontend ADR-0004, DEV-7555). | `structure` |

Each exception is an `extra_visibility` entry on the target library with a comment naming the ADR and the issue; removing it is part of the change that moves the code. `just visibility-check` seeds one forbidden edge per tier rule and asserts the build rejects it; it also fails on a library target made public by hand and on an `extra_visibility` entry the tree analyses without.

### Wiring

- **New page**: build it in a `pages/*` library, export it from that barrel, add the segment to `RouteConstants` in `vre/core/config`, register it in `apps/dsp-app/src/app/app.routes.ts`, add a navigation entry, add i18n keys to all four language files. Five independent edits with nothing enforcing consistency. There is no route registry and no codegen.
- **No lazy loading.** All 33 routes use eager `component:` references. Every page library is in the initial bundle.
- **Standalone components throughout.** No hand-written `NgModule`. The one that exists is generated: `ApiModule` in `vre/3rd-party-services/open-api/src/generated/api.module.ts`, re-exported through that library's barrel and imported by nothing. Five libraries used to export a bulk-import array as a pre-standalone relic, none of them with a consumer; #3437 deleted all five.
- **State scope**: page and feature state is a component-provided service listed in `providers:`. Root provision is reserved for genuinely application-wide services. `ResourceResultService` and `MultipleViewerService` show what happens when a component-provided service is provided at two levels of one tree.
- **Discovery by convention does not exist here.** Every extension point is an explicit registration: a `switch` arm, a table entry, a barrel line, or an `imports:` array. The registries are listed under Banned constructs below because several must be edited in pairs.

### Colocated documentation

- Tests and stories are colocated with their subject. Storybook is the de facto coverage mechanism in the UI-heavy libraries; several libraries have stories and no unit tests at all (`vre/pages/ontology/ontology`, `vre/pages/user-settings/user`), and `vre/pages/ontology/list` has neither.
- Story titles follow `Feature Area / Component / Scenario`, export names encode acceptance criteria, and every story needs a `play()` asserting a user-visible outcome. See `CLAUDE.md`.
- Stories that mount a real container break when that container's DI changes. When adding a dependency to a component that appears in stories, check which stories render it for real and stub the new providers there.
- No library has a `CLAUDE.md`. Cross-library decisions are ADRs under `docs/adr/`; library-local reasoning is in docblocks citing DEV ticket numbers, notably in `vre/core/error-handler` and `vre/resource-editor/resource-editor`.

### Banned constructs

| Locally attractive pattern | Why it couples globally | Supported alternative | Enforcement |
| --- | --- | --- | --- |
| Editing one of the two template switchers in `resource-editor` | `template-viewer-switcher` and `template-editor-switcher` mirror thirteen cases each; editing one leaves the other silently wrong for that value type | Edit both, plus `resource-payloads-mapping.ts`, and `file-value-mapping.ts` for file values | `docs-only` |
| Adding a property type in `pages/ontology/ontology` | The registry is in another library; the local edit compiles and does nothing | Add to `DefaultProperties.data` and branch `getDefaultProperty` in `vre/shared/app-helper-services`, then `_guiAttrFor` and the form branch here | `docs-only` |
| A new resource-type wrapper without `providers: [PropertiesDisplayService]` | The dispatcher's `@case` and `imports:` entry are compiler-checked (NG8001), but the wrapper's missing provider fails only at runtime, as a DI error | Declare `providers: [PropertiesDisplayService]` on the new wrapper, as every existing one does | `docs-only` |
| Calling `TranslateService.use()` to change language | Bypasses `LocalizationService`, leaving localStorage and `document.lang` unsynchronised | Set `LocalizationService.currentLanguage` | `docs-only` |
| Reading or writing `localStorage['ACCESS_TOKEN']` directly | Two places already do, which is how an expired token can stay in the in-memory config after being removed from storage | Use `AccessTokenService` | `docs-only` |
| A new HTTP call inline in a component | Splits the API surface across the tree and hides which client is in use | Add an `*ApiService` to `vre/3rd-party-services/api` extending `BaseApi` | `docs-only` |
| Editing `src/generated/**` or `tools/openapi/openapi_files.bzl` by hand | Generated edits cannot be committed, and a hand-edited list drifts from the generator's | Change the endpoint in dsp-api and use the `update-openapi-client` skill | `structure` for generated, `static-analysis` for the list |
| Building a Gravsearch fragment without an escaper | Values originate in the untrusted `filters` URL parameter | Route through `escapeForGravsearchStringLiteral`, `escapeSparqlStringLiteral` or `sanitizeSparqlIri` in `search-filters/src/lib/model.ts` | `review` |
| Adding to `vre/shared/app-common-to-move` | It is the app shell mis-filed as shared, with fan-out already exceeding fan-in | Put shell code in the app or a shell library; put feature code in its feature library | `docs-only` |
| A `@JsonProperty` in dsp-js without the optional flag | `DISALLOW_NULL` with `CASE_STRICT` throws whenever the key is absent from any fixture or response | Pass `true` as the third argument unless the server always sends the field | `docs-only` |
