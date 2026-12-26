---
dune_map: true
schema_version: 2
date: 2026-12-18
---

# dsp-api architecture map

## Overview

dsp-api is the Scala 3 / ZIO / Tapir backend of the DaSCH Virtual Research Environment, serving semantic
research data over an Apache Jena Fuseki triplestore with Sipi and ingest handling media assets. The repo
is one Bazel monorepo: `modules/webapi` is still a single compilation target that holds every VRE domain, next
to the ingest library it serves under `/ingest/` (`modules/ingest`), separate deployables (`modules/sipi`,
`modules/fuseki`), leaf libraries
(`modules/bagit`, `modules/jwt`, `modules/shacl-validator`, `modules/sparql-builder`) and three test modules.
The browser client lives in `frontend/`, mapped as one component here and in detail in `frontend/ARCH-MAP.md`.
One component is planned and has no code yet: bulk-import, the Bulk Import context of
[ADR-0016](docs/adr/0016-bulk-import-saga.md).
Because webapi is one target with public visibility, nearly every boundary rule below is enforced at `review`
or `docs-only` rather than structurally. Bounded-context vocabulary lives in [`CONTEXT.md`](./CONTEXT.md) and
the per-context files under `docs/contexts/*/CONTEXT.md`; the target module structure and its sequencing live
in [`MODULARIZATION-PLAN.md`](./MODULARIZATION-PLAN.md).

Staleness: run `/dune:dune-map check`; each component's **Fingerprint** hashes its files. A component without a
Fingerprint has not been re-verified since the schema 2 migration (2026-10-28) and counts as stale.

## Components

### webapi-app

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/Main.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/config/**`
    - `modules/webapi/src/main/resources/application.conf`
    - `modules/webapi/src/test/scala/org/knora/webapi/core/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/config/**`
    - `modules/webapi/BUILD.bazel`
    - `modules/webapi/.gitignore`
    - `modules/webapi/scripts/**`
    - `docker-compose.yml`
    - `app-config.dev.json`
- **Purpose**: Application composition and process lifecycle. Assembles every slice's ZIO layers into one
    runnable program, loads and validates typed configuration, runs the triplestore-upgrade and
    ontology-cache bootstrap, serves HTTP plus metrics, and defines the Bazel targets that produce the
    `knora-api` image.
- **Key entities**: `Main`, `LayersLive`, `DspApiServer`, `RequestGate`, `RequestMetrics`, `Db`, `State`, `AppState`,
    `AppConfig`, `AppConfig.AppConfigurations`, `KnoraApi`, `ShutdownConfig`, `Sipi`, `Triplestore`, `JwtConfig`,
    `DspIngestConfig`, `GraphRoute`, `Resources`, `InstrumentationServerConfig`, `Features`, `FairConfig`,
    `ServiceIdentityConfig`, `OidcConfig`
- **Public interface**: `Main.run`; `LayersLive.bootstrap` / `LayersLive.remainingLayer` (its `otelLayer`,
    `sipiServiceLayer` and `ingestConfigLayer` parameters are the seam testkit's `E2EZSpec` substitutes);
    `DspApiServer.layer` / `DspApiServer.layerWith` / `DspApiServer.startup` (the server built with its
    `RequestGate`); `Db.init` / `Db.initWithTestData`; `State` (`getAppState` / `set`); `AppConfig.layer` /
    `AppConfig.projectAppConfigurations` and the individual config case classes that other slices import for their
    own `Dependencies` types.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/Main.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/DspApiServer.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/Db.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/config/AppConfig.scala`
    - `modules/webapi/src/main/resources/application.conf`
    - `modules/webapi/BUILD.bazel`
- **Depends on**: webapi-api, webapi-common, webapi-security, webapi-infrastructure, webapi-triplestore,
    webapi-sipi-client, webapi-admin, webapi-ontology, webapi-resources, webapi-standoff, webapi-search,
    webapi-export, webapi-fair (all in-process ZLayer composition; `RequestGate` reads webapi-triplestore's
    `FusekiAvailability` and runs its probe loop over `TriplestoreService.probeConnection`); ingest (in-process,
    `LayersLive` wires `IngestModule` and ingest's settings, `IngestModule.configLayer` (and webapi-security's
    `LoggedOutTokensLive.layer`, which `IngestModule` needs), and `Main.run` calls
    `IngestModule.deleteLeftovers` through `IngestModule.Internals`); sipi (build time, the image
    layers its `runtime_fs`; remote-owned in the `docker-compose.yml` dev stack), fuseki (remote-owned, dev
    stack); frontend (remote-owned, dev stack only: `docker-compose.yml`'s `app` service runs the published
    `daschswiss/dsp-app` image with `app-config.dev.json` as its config); testkit (test scope:
    `//modules/webapi:test`, declared in this component's BUILD, runs on `//modules/test-runner`); bulk-import
    (planned, ADR-0016); build-toolchain. True-external: Grafana `otel-lgtm` (the dev stack's `alloy` service).
- **Used by**: webapi-api, webapi-common, webapi-security, webapi-infrastructure, webapi-triplestore,
    webapi-admin, webapi-ontology, webapi-resources, webapi-standoff, webapi-search, webapi-export, webapi-fair,
    ingest, observability (remote-owned: `RequestMetrics` emits the `tapir_request_*` series the dashboards
    read), bulk-import (planned, ADR-0016), testkit, test-it, test-e2e, frontend (`frontend/justfile`'s E2E stack loads
    `//modules/webapi:load` and runs `docker-compose.yml`). 65 main-source files outside this component import
    `org.knora.webapi.config`, 49 of them under `slice/`; the store adapter for the media server is the one
    slice importing none of it.
- **Boundary rules**:
    - New service layers are registered in `LayersLive.Environment` / `LayersLive.remainingLayer`, not wired
        ad hoc elsewhere - enforcement: review.
    - Slices read runtime configuration through the typed case classes (`JwtConfig`, `Triplestore`, and the
        rest), never by re-parsing `application.conf` - enforcement: docs-only.
    - Config range and consistency checks (for example `search-timeout <= gravsearch-timeout`) belong in
        `AppConfig.config`'s `.validate(...)` chain, not in consuming slices - enforcement: review.
    - `docker-compose.yml` and `app-config.dev.json` are dev-stack wiring only; production deployment lives
        in ops-deploy - enforcement: docs-only.
    - `FairConfig` (`app.fair.*`, env `KNORA_WEBAPI_FAIR_APP_EXTERNAL_BASE_URL`, `_APP_SHELL_URL`,
        `_DPE_OAI_BASE_URL`, `_DPE_OAI_SHORTCODES`) is validated in `AppConfig.config`'s `.validate(...)`
        chain and projected in `AppConfigurations`; `LayersLive` wires `FairResourcesLive`,
        `FairProjectsLive`, `FairClassesLive`, `FairAssetsLive` and `IngestModule.layer` - enforcement:
        review.
    - Cross-context wiring follows ADR-0011 decision 5: `LayersLive` wires each provider's implementation to
        its `contract` and each consumer's `<Gateway>Live` to that contract, and holds no adapter logic. The
        provider-side port adapters it wires today (`FairResourcesLive`, `FairProjectsLive`, `FairClassesLive`,
        `FairAssetsLive` for webapi-fair's `ports`, `ProjectDataGraphsLive` for webapi-search's) stay under the
        ratchet (decision 9); no new `ports` trait or `<Port>Live` is added. The worked template is
        `DescriptionValuesContract` (provider `slice/resources/contract`, wired to `DescriptionValuesContractLive`)
        with the `DescriptionValues` gateway in `slice/ontology/gateways` - enforcement: review (`REVIEW.md`,
        cross-context checkbox).
    - `ServiceIdentityConfig` (`app.service-identity.trusted-keys`, env
        `KNORA_WEBAPI_SERVICE_IDENTITY_TRUSTED_KEYS`, default `"[]"`) is projected in `AppConfigurations` as one
        raw JSON string. It is parsed and validated by `TrustedServiceKeys` in webapi-security, not in the
        `.validate(...)` chain, which would make this component depend on security; a bad value fails startup
        there (ADR-0014) - enforcement: review.
    - `OidcConfig` (`app.oidc.*`, the edu-ID sign-in's identity provider, client and user mapping; secret env
        `KNORA_WEBAPI_OIDC_CLIENT_SECRET`, a `zio.Config.Secret`) holds plain, unvalidated fields; it is
        validated by `OidcSettings.from` in webapi-security, and only when `Features.allowEduIdLogin`
        (`app.features.allow-edu-id-login`, env `ALLOW_EDU_ID_LOGIN`, default off) is on. `LayersLive` wires
        `OidcModule.layer` - enforcement: review.
    - `DspApiServer` skips the server's `406` check for endpoints marked `NegotiatesOwnAccept`
        (`negotiatesItsOwnAccept`), the SPARQL passthrough and the fair routes - enforcement: review.
    - `DspApiServer` closes the connection on a rejection that leaves a streamed request body unread; the marker
        rule for routes is in webapi-api - enforcement: see webapi-api.
    - `RequestGate` is built after `Server` (its layer requires `Server`), so on shutdown its drain finalizer runs
        first and the listener stays open while it answers `503`; it is wired only through
        `DspApiServer.gatedServerLayer` - enforcement: structure (`RequestGate.layer` is `private[core]` and
        requires `Server`).
    - The gate answers outside tapir: a refusal is `503` with `Retry-After`, `DSP-Not-Processed: true` and its own
        CORS headers, which mirror `DspApiServer.serverOptions`' CORS policy; `OPTIONS` and the paths in
        `RequestGate.exemptPaths` (`/health`, `/version`, `/ingest/{health,info,metrics}`) always pass - enforcement:
        review (mutual "change both together" comments). Client contract: `docs/03-endpoints/service-unavailable.md`.
    - `StorageConfig` (`app.storage.dir`, env `KNORA_WEBAPI_STORAGE_DIR`; it also holds `export-budget`) is the one
        place that names the folders below the storage location (`migration/`, `data-imports/`, `ingest/`, `temp/`)
        - enforcement: review.
    - `Main.run` empties `<storage>/temp` (`StorageTemp.deleteAll`) before the server accepts requests, which write
        there - enforcement: docs-only (call order).
    - `Main.run` deletes ingest's leftover temp folders before `DspApiServer.startup` installs routes, because a
        request's own folder would match the cutoff too - enforcement: docs-only (call order and doc comments).
    - `shutdown.drain-budget` + `shutdown.graceful-shutdown-timeout` + the ~2 s event-loop stop
        (`DspApiServer.productionNettyConfig`) must stay below the container's stop grace period, set in ops-deploy
        - enforcement: docs-only (`application.conf`, `docs/04-publishing-deployment/configuration.md`).
    - Wiring: shared inventory. `LayersLive.scala` is the one file every slice's `*Module.layer` is added to,
        and `AppConfig.AppConfigurations` is the one place a new config section is projected. `Main.bootstrap`
        composes `LayersLive.bootstrap >+> ApiModule.layer`, so `ApiModule` (webapi-api) is a second adjacent
        inventory a new slice usually registers in too.
- **Durable state**: `State`, an in-memory `Ref[AppState]`, single writer `Db` via `setState` during boot
    (test-e2e's `ManagementEndpointsE2ESpec` also sets it; no main code sets `AppState.MaintenanceMode`).
    Process-local, not persisted. `RequestGate`'s draining flag and in-flight count, single writer `RequestGate`
    (`admit` and `drain`), process-local. Triplestore and ontology-cache writes belong to webapi-triplestore and
    webapi-ontology; `Db.init` only orchestrates the sequence.
    - `modules/webapi/BUILD.bazel` defines the `webapi` library, the `app` binary, the `test` junit target,
        the `buildinfo` library (`BuildInfo`, read by webapi-api's `ManagementEndpoints`; its stamped values are a
        runtime-only `buildinfo.properties` resource, so a new commit recompiles nothing) and the
        `image_amd64` / `image_arm64` / `index` / `image` / `load` / `push` targets for `daschswiss/knora-api`.
        It also defines webapi-api's OpenAPI targets `openapi_spec_lib`, `openapi_spec_jars` and the
        `openapi_spec` genrule, which compile against `:webapi`. Both images layer
        `//modules/sipi:runtime_fs_{amd64,arm64}` (Sipi CLI, `ffmpeg`, `ffprobe` for ingest).
- **Fingerprint**: `3ec0bcd02b64`

### webapi-api

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/api/**`
    - `modules/webapi/src/openapi/scala/**`
- **Purpose**: The HTTP delivery technical module. Tapir endpoint definitions, server-endpoint wiring and
    `*RestService` handlers for the admin, v2, v3 and management APIs, aggregated into one `Endpoints` list
    the zio-http server consumes. It hosts no domain of its own but delivers every bounded context.
- **Key entities**: `ApiModule`, `Endpoints`, `AdminApiModule`, `AdminApiServerEndpoints`, `ApiV2Module`,
    `ApiV2ServerEndpoints`, `ApiV3Module`, `ApiV3ServerEndpoints`, `ManagementServerEndpoints`,
    `OntologyApiModule`, `V3BaseEndpoint`, `V3ErrorInfo`, `V3ErrorCode`, `V3Authorizer`, `PageAndSize`,
    `PagedResponse`, `AdminPathVariables`, `SparqlPassthroughEndpoints`, `SparqlPassthroughAudit`,
    `ExportServiceAudit`, `Codecs`, `StoredXmlServing`, `BatchChangesRestService` (v3 bulk-edit batch route),
    `OntologyMappingRestService`, `FairApiModule` (webapi-fair), `OpenApiDocs`, `OpenApiSpecGenerator`
- **Public interface**: `ApiModule.layer`; `Endpoints.serverEndpoints`; the four `*RestService`s re-exported
    by `AdminApiModule.Provided` (`GroupRestService`, `PermissionRestService`, `ProjectRestService`,
    `UserRestService`, exposed for the integration tests); `SparqlPassthroughEndpoints.isPassthroughRoute` /
    `routeMarker`; `OpenApiDocs.openApi` / `OpenApiDocs.yaml`; `ApiV2.Headers`, `ApiV2.QueryParams`,
    `ApiV3.basePath`; `PageAndSize` / `PagedResponse`; and, de facto, the DTO and codec objects
    `Codecs.TapirCodec`, `Codecs.ZioJsonCodec`, `admin.model.Project`, `admin.model.MaintenanceRequests`,
    `v2.ontologies.LastModificationDate`; the build target `//modules/webapi:openapi_spec`, the OpenAPI spec of
    every endpoint rendered at build time, which the app's client is generated from (its Bazel visibility admits
    only `//frontend/libs/vre/3rd-party-services/open-api`).
- **Local-context kit**:
    - `CONVENTIONS.md`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/ApiModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/Endpoints.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/admin/AdminApiModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/admin/AdminApiServerEndpoints.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/common/api/BaseEndpoints.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/v3/V3BaseEndpoint.scala`
    - Sufficiency gap: `slice/common/api/ClosesOnUnreadBody.scala` (streamed bodies),
        `slice/api/v2/StoredXmlServing.scala` (v2 reads) and `src/openapi/.../OpenApiSpecGenerator.scala` (a new
        dependency of `ApiModule`) are needed for those changes, and the v2 and v3 aggregators
        (`ApiV2ServerEndpoints`, `ApiV3ServerEndpoints`, `ApiV2Module`, `ApiV3Module`) plus
        `docs/development/v3-iri-handling.md` when the change touches v2 or v3 rather than admin.
- **Depends on**: webapi-common (`BaseEndpoints`, `AuthorizationRestService`, `KnoraResponseRenderer`,
    `IriConverter`, `KnoraIris`, `dsp.errors.*`), webapi-admin, webapi-ontology, webapi-resources,
    webapi-search, webapi-standoff, webapi-export, webapi-fair (`FairApiModule`, `FairServerEndpoints`),
    webapi-security (`Authenticator`, `ServiceTokenVerifier`, `ExportCaller`; `OidcApiModule`,
    `OidcServerEndpoints`, `OidcService`, `OidcSettings`), jwt (`EdDsaJwt.peekHeader`),
    webapi-infrastructure (`CacheManager`, `CsvService`, `Jwt`, `SanitizedSpan`), webapi-triplestore
    (`TriplestoreService`, `Sparql*` errors), webapi-app (`AppConfig`; `State` and `AppState` in `management/*`;
    the stamped `BuildInfo` from its `//modules/webapi:buildinfo` target), ingest (`IngestServerEndpoints`),
    bulk-import (planned, ADR-0016) (its import endpoints), build-toolchain.
- **Used by**: webapi-app, webapi-infrastructure (`DocsServer` in `MetricsServer.scala` builds the OpenAPI and
    Swagger UI from `Endpoints.serverEndpoints` through `OpenApiDocs`), frontend (`//modules/webapi:openapi_spec`),
    webapi-admin (inverted), webapi-ontology (inverted), webapi-resources (inverted), webapi-export (inverted),
    webapi-common (inverted), webapi-sipi-client (inverted), ingest (test only: `IngestModuleSpec` uses
    `SparqlPassthroughTestEnv`), testkit, test-it, test-e2e.
- **Boundary rules**:
    - The five project export handlers on `systemAdminOrExportServicePolicy` receive an `ExportCaller` and run
        inside `exportCall` (one `ExportServiceAudit` line and the bounded `dsp.service.*` span attributes per
        service call). `mayAccess` is the one ownership predicate: status, download and delete look the export up
        through `findExport` (ownership before any state check; another caller's export is the shared `404
        export_not_found`); the list filters with it; the trigger does not use it and answers `export_exists` while
        any export is being generated, whoever created it. The trigger refuses a service that asks for admin data
        before anything else (`ensureMayIncludeAdmin`). `ExportCaller` is matched exhaustively. A sixth handler on
        the policy compiles without any of this (ADR-0014) - enforcement: review; `V3ProjectsRestServiceSpec` tests
        the five handlers' behaviour and does not detect a sixth.
    - The v2 resource and value write endpoints are built with `authenticatedObjectAccessPolicyEndpoint`, whose
        `enforcedIn` names `ObjectAccess` and whose description names the levels the gate can require
        (resource erase stays on `projectAdminPolicyEndpoint`, value erase on `systemAdminPolicyEndpoint`); their
        RestServices only parse the request and call the responder, which calls the gate - enforcement: review
        (`REVIEW.md`); `AuthorizationMatrixE2ESpec` skips `ObjectAccess` endpoints, so the per-endpoint
        hidden-object tests in `ValuesEndpointsE2ESpec` and `ResourcesRouteV2E2ESpec` cover them.
    - Every route is the three-tier triad `*Endpoints.scala` for the Tapir definition, `*ServerEndpoints.scala`
        for wiring, `*RestService.scala` for auth check then service then `format.toExternal`
        (`CONVENTIONS.md` "API layer — three-tier split") - enforcement: review. Currently violated
        by `admin/FilesServerEndpoints.scala`, which has no `FilesRestService` and wires
        `getAdminFilesShortcodeFileIri` straight onto `responders.admin.AssetPermissionsCache`.
    - A new endpoint is live only once registered in its aggregator (`AdminApiServerEndpoints`,
        `ApiV2ServerEndpoints`, `ApiV3ServerEndpoints`, `ManagementServerEndpoints`) and its layer added to
        the matching `*Module` - enforcement: structure for the layer (`Endpoints.layer` is `private[api]` and
        an unregistered `*ServerEndpoints` fails ZLayer construction), review for the aggregator list.
    - Only `StoredXmlServing` adds the `ServeStoredXml` rendering option, and only the client REST read services
        in `slice/api/v2` apply it, to the options they pass to a read; no internal reader (responder, service,
        export) adds it - enforcement: review, with a runtime guard that fails a write receiving a served text
        value.
    - Never add a variant to the shared `BaseEndpoints.errorOutputs`; declare route-specific variants with
        `errorOutVariantsPrepend`, precedent `V3BaseEndpoint` - enforcement: review (`CONVENTIONS.md`,
        `REVIEW.md`).
    - Domain slices must not import `org.knora.webapi.slice.api.*`; DTOs, Tapir and zio-json codecs and
        pagination types belong above the domain - enforcement: static-analysis, ratchet
        (`//tools/lint:api_imports` in `just check`: webapi main code outside `slice/api` may not reference the
        package). The 71 files that already do, mostly in `slice/admin`, `slice/ontology`, `slice/resources` and
        `responders`, are listed in `tools/lint/api_imports_allowlist.txt`, which only shrinks; the composition
        root (`Main`, `LayersLive`, `DspApiServer`) stays on it.
    - RestServices go through domain services, not repos; a context's `repo` is visible only to that context
        and the composition root, and no context's named graph is written from outside it (ADR-0011 decisions 1
        and 5) - enforcement: review (`REVIEW.md` cross-context checkbox for `repo/*Query` imports), docs-only
        otherwise. Currently violated by `v3/resources/ResourcesRestServiceV3.scala` and `ApiV3Module`
        (`slice.resources.repo.service.ResourcesRepo`, `slice.ontology.repo.service.OntologyCache`), by
        `v3/ontology/OntologyMappingRestService.scala` (`slice.ontology.repo.{AddMappingQuery,
        RemoveMappingQuery, MappingPredicate}`, `OntologyCache`), which also writes the ontology graphs itself,
        and by `admin/AdminApiModule.scala` plus `admin/service/StoreRestService.scala` (`OntologyCache`).
    - `FairApiModule.layer` is composed in `ApiModule` and `FairServerEndpoints` is listed in `Endpoints`. The
        fair endpoints are public, built on `BaseEndpoints.publicPolicyEndpoint` (`Policy.Public`) with the
        slice's own error output, not the shared `errorOutputs` - enforcement: review.
    - `OidcApiModule.layer` (webapi-security) is composed in `ApiModule` and `OidcServerEndpoints` is listed in
        `Endpoints`; its routes exist only with `allow-edu-id-login` on. `OpenApiSpecGenerator` turns the flag on,
        stubs `OidcService` and provides `Option.empty[OidcSettings]`, so the generated client has the `OIDC` tag
        - enforcement: static-analysis (`openapi_files_test`), review.
    - An endpoint whose server logic can reject a streamed body without reading it carries the marker
        `ClosesOnUnreadBody` (the SPARQL passthrough has `routeMarker`), so `DspApiServer` closes the connection on
        its rejections - enforcement: static-analysis (E2E: `StreamingBodyMarkerE2ESpec`).
    - `POST /admin/sparql/query` is the only surface forwarding a client-supplied SPARQL string unparsed; no
        other endpoint may accept raw SPARQL - enforcement: review (`CONVENTIONS.md`).
    - No `unsafeFrom` and no `.die` on IRI conversion in a RestService; a malformed client IRI is a 400 -
        enforcement: review (`CONVENTIONS.md`, "IRI handling").
    - An endpoint's `.example(...)` is a constant (`CONVENTIONS.md`), and an endpoint class calls no service
        while it is constructed: `OpenApiSpecGenerator` builds `ApiModule.layer` over stubs that throw when
        called - enforcement: static-analysis (`OpenApiSpecGeneratorSpec`, class-level examples only), review
        (`REVIEW.md`).
    - Wiring: shared inventory, three levels. Register the new `*ServerEndpoints` in its API aggregator, then
        add its layers to the matching module, which `slice/api/ApiModule.scala` composes into `Endpoints`.
        A new member of `ApiModule.Dependencies` or of ingest's endpoint wiring also gets a real or stub layer in
        `OpenApiSpecGenerator`, whose `ZLayer.make` fails to compile without it
        (`//modules/webapi:openapi_spec_lib`, built by `just test-unit`).
    - Package and directory disagree for `slice/export/api/service/{ExportService,FindResourcesService,
        FindResourcesQueries}.scala` and `slice/export/api/model/ExportedResource.scala`, which declare
        `package org.knora.webapi.slice.api.v3.export_` while living under the webapi-export glob, hiding a
        cross-component edge; `//tools/lint:api_imports` skips `package` clauses, so it does not see them -
        enforcement: docs-only.
- **Durable state**: none owned. In-memory only: `SparqlPassthroughRestService.inFlight: Ref[Int]`, the
    concurrency gate for the passthrough route, single writer.
    - `StoreRestService` writes other components' state: the test-only `/admin/store/ResetTriplestoreContent`
        route resets triplestore content (webapi-triplestore), refreshes `OntologyCache` (webapi-ontology) and
        flushes `CacheManager` (webapi-infrastructure), making it a second writer of all three.
    - `OntologyMappingRestService` (v3 class and property mappings) runs `AddMappingQuery` /
        `RemoveMappingQuery` updates against the ontology graphs under `IriLocker` key `ONTOLOGY_CACHE_LOCK_IRI`
        and refreshes `OntologyCache`, a second writer of webapi-ontology's graphs and cache from the HTTP layer.
    - `ProjectRestService` (after project erasure, behind a feature flag) and `ManagementRestService` call
        `TriplestoreService.compact()`.
- **Fingerprint**: `0b42a5ffb21c`

### webapi-common

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/common/**`
    - `modules/webapi/src/main/scala/dsp/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/package.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/StringFormatter.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/OntologyConstants.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/SmartIris.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/ValuesValidator.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/util/*.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/util/rdf/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/IriLocker.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/IriService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/util/Base64UrlCheckDigit.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/util/EitherUtil.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/util/FileUtil.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/util/JavaUtil.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/util/Logger.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/util/StorageTemp.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/util/WithAsIs.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/util/ZScopedJavaIoStreams.scala`
    - `modules/webapi/src/test/scala/dsp/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/*.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/common/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/resourceinfo/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/*.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/util/*.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/util/rdf/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/responders/IriLockerSpec.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/util/Base64UrlCheckDigitZSpec.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/util/JsonHelper.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/util/StorageTempSpec.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/util/StringLiteralSequenceV2Spec.scala`
- **Purpose**: The shared kernel every other webapi component imports: IRI parsing and schema conversion
    (`SmartIri`), the exception hierarchy, RDF vocabulary constants, JSON-LD and Jena plumbing, the Tapir
    endpoint base, and the JVM-wide IRI write lock. Nominally Foundation primitives plus RDF platform, in
    practice it also carries Permission policy, HTTP delivery, Identity and Access and parts of Data Model
    and Resources and Values. This is the "false foundation" that MODULARIZATION-PLAN.md Phase 1 dissolves.
- **Key entities**: `OntologyIri`, `ClassIri`, `PropertyIri`, `ExternalIri`, `KnownIris`, `SmartIri`, `SmartIris`, `StringFormatter`, `OntologyConstants`, `KnoraIris`, `ResourceIri`,
    `ValueIri`, `StandoffMappingIri`, `ArkUrls`, `IriConverter`, `InternalIri`, `Value`, `StringValue`, `WithFrom`,
    `LanguageCode`, `ServiceName`, `BaseEndpoints`, `AuthorizationRestService`, `KnoraResponseRenderer`,
    `PredicateObjectMapper`, `Repository`, `CrudRepository`, `IriLocker`, `IriService`,
    `KnoraSystemInstances`, `PermissionUtilADM`, `NegotiatesOwnAccept`, `ClosesOnUnreadBody`,
    `OwnAcceptNegotiation`, `RequiresMethod`, `JsonLDUtil`, `RdfFormatUtil`, `SparqlSelectResult`,
    `ModelOps`, `ResourceOps`, `StatementOps`, `ConstructResponseUtilV2`, `ApiComplexV2JsonLdRequestParser`,
    `UuidUtil`, `BadRequestException`, `NotFoundException`,
    `ForbiddenException`
- **Public interface**: `CommonModule.layer` (provides `ArkUrls & IriConverter & StringFormatter & FusekiAvailability &
    TriplestoreService`); `BaseEndpoints.retryAfterSeconds` and `triplestoreConnectionLostBody`, the shared
    `503` wire values;
    `StringFormatter.live`; `IriConverter`; the `BaseEndpoints` policy factories (`*PolicyEndpoint`, ADR-0013;
    `withUserEndpoint` only for the five count routes waiting on DEV-7718); the `AuthorizationRestService` PDP
    (`authorize*` minting `ProjectAdminGrant` / `ProjectMemberGrant` from a `ProjectCandidate`;
    webapi-resources' `ObjectAccess.withinAsProjectAdmin` takes the `ProjectAdminGrant` for resource erase);
    `KnoraResponseRenderer`; value-type companions via `WithFrom.from` and `unsafeFrom`; `Repository` /
    `CrudRepository`; `IriLocker.runWithIriLock`; `IriService`;
    the `dsp.errors.*` hierarchy; `JsonLDUtil` / `RdfFormatUtil`; the Jena `ModelOps` / `ResourceOps` /
    `StatementOps` / `DatasetOps` extension syntax.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/common/CommonModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/StringFormatter.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/common/KnoraIris.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/common/api/BaseEndpoints.scala`
    - `modules/webapi/src/main/scala/dsp/errors/Errors.scala`
    - `docs/development/iri-handling.md`
    - `CONVENTIONS.md`
    - Sufficiency gap: `docs/development/value-types.md` and
        `docs/development/error-handling.md` are also load-bearing, and
        `slice/common/ValueTypes.scala` defines the `Value[A]` / `WithFrom` shape every new value type follows.
- **Depends on**: webapi-admin (upward), webapi-ontology (upward), webapi-resources (upward),
    webapi-standoff (upward), webapi-security (upward), webapi-triplestore (upward), webapi-sipi-client
    (upward), webapi-api (inverted), webapi-app (`config.AppConfig`, `config.Ark`, `config.Sipi`, `config.Triplestore`),
    build-toolchain.
- **Used by**: webapi-app, webapi-api, webapi-admin, webapi-ontology, webapi-resources, webapi-standoff,
    webapi-search, webapi-export, webapi-fair, webapi-infrastructure, webapi-triplestore, webapi-security
    (`ServiceName`), webapi-sipi-client (`dsp.errors` in `SipiServiceLive` and `SipiException`), ingest
    (`IngestServerEndpoints` uses `ClosesOnUnreadBody`), testkit, test-it, test-e2e, bulk-import (planned, ADR-0016).
    Every slice's main sources import it. Files under `modules/webapi` (main and test) naming each, by word match:
    `StringFormatter` 202, `dsp.errors` 189, `OntologyConstants` 137, `KnoraIris` 125, `SmartIri` 120, `InternalIri` 95,
    `IriConverter` 68, `dsp.valueobjects` 61, `LanguageCode` 42.
- **Boundary rules**:
    - The foundation must not import Projects, Identity and Access, Data Model, Resources, HTTP delivery,
        responders or application composition (MODULARIZATION-PLAN.md Phase 1 gate) - enforcement: docs-only.
        Currently violated by `dsp/errors/Errors.scala`, which imports `GroupIri`, `PermissionIri`,
        `KnoraProject.ProjectIri` and `KnoraProject.Shortcode` from `slice.admin.domain.model`
        plus `KnoraUserService.Errors.UserServiceError`; also `messages/OntologyConstants.scala`
        (`KnoraProject.ProjectIri`), `messages/StringFormatter.scala` (`config.AppConfig`,
        `messages.v2.responder.KnoraContentV2`,
        `slice.ontology.domain.model.OntologyName`, `KnoraProject.Shortcode`), `slice/common/KnoraIris.scala`
        and `slice/common/Iris.scala`, `slice/common/iri/DefinitionIris.scala` (`KnoraProject.Shortcode`,
        `slice.ontology.domain.model.{OntologyName, OntologyNames}`), `slice/common/service/ArkUrls.scala` (`config.AppConfig`, `config.Ark`,
        `KnoraProject.Shortcode`), the four files under `slice/common/api` (`BaseEndpoints`,
        `AuthorizationRestService`, `KnoraResponseRenderer`, `ProjectAdminGrant`),
        `slice/common/CommonModule.scala` (`store.triplestore.impl.TriplestoreServiceLive`,
        `store.triplestore.api.FusekiAvailability`),
        `slice/common/ApiComplexV2JsonLdRequestParser.scala`
        (`config.*`, the v2 resource and value message models, `slice.admin` services, `slice.api.*`,
        `StandoffMappingService`, `SipiService`), `messages/util/ConstructResponseRdfData.scala` and
        `ConstructResponseRdfDataParser.scala` (`slice.admin.domain.model.{Permission, User}`, ontology and
        standoff messages) and `util/FileUtil.scala` (`config.AppConfig`).
    - This is the shared kernel of ADR-0011 (`CONTEXT.md`: the Foundation primitives module). Identifier value
        types (`ProjectIri`, `UserIri`, `GroupIri`, `ResourceIri`, ...) and concepts that mean the same thing
        everywhere (`LanguageCode`, permission levels) belong here (decisions 6 and 7), so the fix for the
        `slice.admin.domain.model` imports above is moving those identifiers here (MODULARIZATION-PLAN.md
        Phase 1). A provider's `contract` may depend on nothing but this kernel (decision 2); a type only one
        contract uses belongs to that contract, not here - enforcement: review.
    - `slice/common/contract/ContractFailure` (`Refused` | `Unavailable`) is the contract kernel failure type: every
        contract operation fails with it and nothing else. `Unavailable` carries its cause, so that a failed
        write is answered as what it was (`WriteFailure.of`) after the consumer's translation.
    - Named exception to decision 2: a contract takes the caller as a `User` (`slice.admin.domain.model.User`) on
        every operation, so contracts depend on the kernel plus `User`, until `User` moves into the kernel (the same
        debt as the `slice.admin.domain.model` imports above) - enforcement: review.
    - `messages/util/ConstructResponseUtilV2.scala` is a responder-level orchestrator sitting in the
        foundation; it imports `responders.admin.ListsResponder`, `slice.admin.domain.service.ProjectService`,
        `slice.standoff.service.StandoffMappingService`, `slice.resources.IiifImageRequestUrl`,
        `store.iiif.errors.SipiException` and the v2 resource, value and standoff message models. It belongs
        in webapi-resources - enforcement: docs-only.
    - `messages/util/PermissionUtilADM.scala` and `messages/util/KnoraSystemInstances.scala` encode Permission
        policy and Identity and Access (`KnoraUserRepo.builtIn`, `KnoraGroupRepo`, `GroupService`,
        `PermissionADM`) and belong to webapi-admin - enforcement: docs-only.
    - `responders/IriService.scala` reaches into webapi-ontology's repo layer (`CheckIriExistsQuery`,
        `IsClassUsedInDataQuery`, `IsEntityUsedQuery`), a foundation file bypassing another component's
        public surface; `IsClassUsedInDataQuery` reads resource data, which ADR-0011 worked example 1 moves
        behind a Resources & Values contract consumed through Data Model's `InstanceUsage` gateway, and no
        foundation file should call either - enforcement: docs-only.
    - Never add a variant to `BaseEndpoints.errorOutputs`; it is attached to every endpoint and a typed
        variant serializes the exception `message` verbatim on unauthenticated routes. Declare variants on the
        producing endpoint with `errorOutVariantsPrepend` - enforcement: review (`CONVENTIONS.md` and `REVIEW.md`,
        "Error handling"). One exception exists: the triplestore failures every route can produce, the
        lost-connection `503` (matched by `FusekiAvailability.isConnectionLevel`) and the `503` and `504` of a write
        not sent or with an unknown outcome (matched by `WriteFailure.of`), whose fixed bodies serialize no exception
        message; `DspApiServer`'s exception handler answers the same for a defect.
    - `NegotiatesOwnAccept` marks an endpoint that decides its own answer to any `Accept` header; the server
        then skips its `406` check for it. `RequiresMethod` (with `.head` alongside `.get`) pins an endpoint's
        HTTP method - enforcement: review.
    - `slice/common/service/ArkUrls` is the only place that builds ARK URLs, of projects, resources and values -
        enforcement: review.
    - Never call `unsafeFrom` in responders or RestServices, and never `.die` on an IRI conversion failure -
        enforcement: review (`docs/development/iri-handling.md`).
    - New value types extend `Value[A]` with a `WithFrom` or `StringValueCompanion` companion rather than a
        raw `String` - enforcement: review (`docs/development/value-types.md`).
    - A `SmartIri` keeps the `StringFormatter` that made it. The instance without a hostname
        (`getInstanceForConstantOntologies`) therefore converts constants only, those of `SmartIris`. `SmartIrisSpec` fails if `SmartIris` holds the IRI of a project
        ontology. Only `StringFormatter.live` and `TestStringFormatter` make an instance with a hostname
        (`StringFormatter.forHostAndPort`); all other code gets one injected or passed in - enforcement: review.
    - Definition IRIs are typed and have no schema (`slice/common/iri`, ADR-0018); only `DefinitionIriConverter`
        (webapi-ontology) knows the hostname. New code uses them instead of `SmartIri` and `KnoraIris` - enforcement:
        review.
    - Wiring: shared inventory. `CommonModule.layer` is registered in `core/LayersLive.scala` and its
        `Provided` type appears in the aggregate environment; new foundation services are added to
        `CommonModule.{Dependencies,Provided,layer}`.
- **Durable state**:
    - `IriLocker.lockMap`, a JVM-global `ConcurrentHashMap[IRI, IriLock]`, single writer
        `IriLocker.runWithIriLock` but seven call-site owners across webapi-admin (`PermissionsResponder`,
        `ListsResponder`), webapi-ontology (`OntologyResponderV2`), webapi-api (`OntologyMappingRestService`,
        on the same `ONTOLOGY_CACHE_LOCK_IRI` key), webapi-resources (`ObjectAccess` for every v2 write on an
        existing resource, `CreateResourceV2Handler` for a new resource's IRI) and
        webapi-standoff (`StandoffResponderV2`). Keys are ad hoc (`ONTOLOGY_CACHE_LOCK_IRI`,
        `LISTS_GLOBAL_LOCK_IRI`, `PERMISSIONS_GLOBAL_LOCK_IRI`, resource IRIs, `"<projectIri>/mappings"`)
        with no shared key registry. Single-JVM only. Per ADR-0011 decision 8 it stays a per-context
        concurrency guard, never a cross-context transaction.
    - `<storage>/temp`, short-lived files that can be large, created only through `StorageTemp`: the TriG
        project export (webapi-admin) and `OntologyTransformer` (webapi-ontology). Every start empties it, so nothing that must survive a restart belongs there.
    - No Fuseki named graph is owned here; `IriService` only reads, and `FileUtil` writes caller-supplied
        paths.
    - `OntologyConstants` (1095 lines) mixes generic vocabulary (`Rdf`, `Rdfs`, `Owl`, `Xsd`, `SchemaOrg`)
        with context-owned vocabulary (`KnoraBase`, `KnoraAdmin`, `KnoraApiV2Complex`, `KnoraApiV2Simple`,
        `Standoff`, `NamedGraphs`, `Fuseki`).
    - `IriConverterLiveSpec` and the shared fixture `IriTestConstants` (used by seven specs) live under
        `slice/resourceinfo` in test.
    - `modules/webapi/BUILD.bazel` builds one `scala_library` covering all of webapi, so no Bazel visibility
        can enforce any rule above until Phase 1 splits targets.
- **Fingerprint**: `a191301acdb3`

### webapi-security

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/security/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/security/**`
- **Purpose**: Authentication decisions and authorization-scope derivation. Verifies credentials, issues and
    invalidates sessions via JWT, and resolves a user's permissions into the `Scope` embedded in their token.
    Also verifies the Ed25519 service tokens of trusted export services, which are not users (ADR-0014).
    Hosts the Authentication bounded context; the JWT mechanics live in webapi-infrastructure and jwt. Keeps the
    ids of logged-out tokens in the triplestore until they expire, and publishes them to ingest as a contract.
    The `oidc` package is the edu-ID sign-in prototype behind the `allow-edu-id-login` flag: an OpenID Connect
    relying party (Nimbus `oauth2-oidc-sdk`) that validates the identity provider's ID token, maps its
    `public_id` to an existing user by configuration and issues a normal dsp-api token; `oidc/api` holds its
    HTTP layer (`/oidc/login`, `/oidc/callback`, `/oidc/token`, `/oidc/claims`).
- **Key entities**: `Authenticator`, `AuthenticatorLive`, `AuthenticatorError`, `ScopeResolver`,
    `CredentialsIdentifier`, `KnoraCredentialsV2`, `SecurityModule`, `ServiceTokenVerifier`,
    `ServiceTokenRejection`, `ServicePrincipal`, `TrustedServiceKeys`, `TrustedServiceKey`, `ExportCaller`,
    `LoggedOutTokensLive`, `LoggedOutTokens`, `LoggedOutTokensError`, `LoggedOutTokensInMemory`;
    in `oidc`: `OidcModule`, `OidcSettings`, `PublicId`, `OidcProvider`, `OidcProviderLive`, `OidcService`,
    `OidcError`, `OidcLoginError`, `SingleUseStore`, `OidcLoginAttempts`, `OidcHandoffCodes`, `OidcClaimsStore`,
    `OidcClaims`, `OidcApiModule`, `OidcEndpoints`, `OidcRestService`, `OidcServerEndpoints`
- **Public interface**: the `Authenticator` trait (`calculateCookieName`, `invalidateToken`, `parseToken`,
    `authenticate` overloads for `UserIri` / `Username` / `Email` plus password and for a bare JWT string, and
    `issueToken(userIri)`, which mints a token without a credential check);
    `ScopeResolver.resolve(user): UIO[Scope]`; `ServiceTokenVerifier.verify(token): IO[ServiceTokenRejection,
    ServicePrincipal]`; `TrustedServiceKeys.parse` / `.layer`; the `ExportCaller` enum (`Admin(user)`,
    `Service(principal)`); `SecurityModule.layer` / `.Provided` / `.Dependencies`; the `AuthenticatorError` enum.
    The ADR-0011 contract `security/contract/LoggedOutTokens` (`isLoggedOut(tokenId): IO[LoggedOutTokensError,
    Boolean]`, error `Unavailable` only) with its double `LoggedOutTokensInMemory`; `LoggedOutTokensLive.layer`
    provides it together with `LoggedOutTokensLive`, whose `add` only `Authenticator.invalidateToken` calls.
    `OidcModule.layer` / `.Provided` (`OidcService & Option[OidcSettings]`) and `OidcApiModule.layer` /
    `.Provided` (`OidcServerEndpoints`), registered with an empty route list while the flag is off.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/security/SecurityModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/security/Authenticator.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/security/ScopeResolver.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/security/ServiceTokenVerifier.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/common/api/BaseEndpoints.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/v2/authentication/AuthenticationRestService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - Sufficiency gap: `TrustedServiceKeys.scala` and `ExportCaller.scala` are also needed for a change to the
        service-token path, which takes the kit to 9 files.
    - For the edu-ID sign-in: `oidc/OidcService.scala`, `oidc/OidcSettings.scala`, `oidc/OidcProviderLive.scala`,
        `oidc/OidcClaimsStore.scala`, `oidc/api/OidcEndpoints.scala`, `oidc/api/OidcRestService.scala`,
        `config/AppConfig.scala` (`OidcConfig`), and the spec `oidc/api/OidcEndpointsSpec.scala`.
- **Depends on**: webapi-infrastructure (`JwtService` and its `TokenId`, `CacheManager.onClearAll`, `Scope` /
    `ScopeValue`), webapi-triplestore (`TriplestoreService`, for the logged-out-tokens graph), sparql-builder
    (`LoggedOutTokensLive`'s queries),
    webapi-admin (`KnoraProjectService`, `PasswordService`, `UserService`, `KnoraUserRepo.builtIn`, the
    domain models `User`, `UserIri`, `Username`, `Email`, `Permission`, and `PermissionADM` in `ScopeResolver`),
    webapi-app (`AppConfig`, for `knoraApi.externalKnoraApiHostPort` in the cookie name; `KnoraApi`, for the
    service-token audience; `ServiceIdentityConfig`, for the trusted keys), webapi-common (`ServiceName`), jwt
    (`EdDsaJwt`, `JwtClaim`), build-toolchain (the Nimbus `oauth2-oidc-sdk` and `nimbus-jose-jwt` pins).
    `oidc` also uses webapi-app (`OidcConfig`, `Features.allowEduIdLogin`), webapi-admin (`UserIri`, `User`) and,
    in `oidc/api`, webapi-common (`BaseEndpoints`, `Policy`). External: the identity provider's authorization,
    token, userinfo and JWKS endpoints (`idp-q`), reached only from `OidcProviderLive`.
- **Used by**: webapi-common (`BaseEndpoints` builds its policy factories from
    `Authenticator`), webapi-api (`AuthenticationRestService`, `AuthenticationEndpointsV2`, `ApiV2Module`,
    `V3BaseEndpoint`, `ApiV3Module`, `V3ProjectsRestService` and `ExportServiceAudit` for `ExportCaller` /
    `ServicePrincipal`, `OpenApiSpecGenerator`; `ApiModule` composes `OidcApiModule`, `Endpoints` lists
    `OidcServerEndpoints`, `OpenApiSpecGenerator` stubs `OidcService` and provides `Option.empty[OidcSettings]`),
    webapi-admin (`IngestFetchAssetPermissions` takes
    `Authenticator`), webapi-app (`LayersLive` wires `LoggedOutTokensLive.layer` and `OidcModule.layer`), ingest
    (`IngestModule.endpointsLayer` takes `Authenticator`; the gateway `LoggedOutTokenCheckLive` calls the
    `LoggedOutTokens` contract), frontend (dsp-app calls
    `/oidc/*` through the generated `OIDC` client), testkit, test-it,
    test-e2e, bulk-import (planned, ADR-0016) (its service identity, ADR-0014).
- **Boundary rules**:
    - Authenticated routes obtain the current user through a `BaseEndpoints` policy factory
        (ADR-0013), never by re-deriving credentials from headers or cookies in a rest service -
        enforcement: review.
    - A logged-out token is refused wherever a token is honored. `JwtService.parseToken` does not check it:
        `Authenticator.parseToken` and `authenticate(jwt)` do, through `ensureNotLoggedOut`, and ingest's
        `AuthServiceLive` asks its `LoggedOutTokenCheck` port. A new token entry point that skips the check
        accepts logged-out tokens - enforcement: static-analysis (`AuthenticatorLiveSpec`, `IngestModuleSpec`)
        for the existing entry points, review for new ones.
    - Other slices reach the logged-out tokens only through the `LoggedOutTokens` contract, never
        `LoggedOutTokensLive`; the contract suite `LoggedOutTokensContractSpec` runs against both
        implementations - enforcement: review.
    - `ScopeResolver` is the only place administrative permissions become a `Scope`; JWT-embedded
        authorization originates here - enforcement: docs-only.
    - Consumption goes through `SecurityModule.Provided`, with one documented reach-in:
        `OpenApiSpecGenerator` (webapi-api, `src/openapi`) imports `AuthenticatorLive` and wires
        `AuthenticatorLive.layer` directly, because the endpoint constructors call `calculateCookieName()` and a
        stub would silently change the cookie parameter name. Nothing reaches into `ScopeResolver` internals -
        enforcement: docs-only.
    - Only the routing function of `V3BaseEndpoint.systemAdminOrExportServicePolicy` calls
        `ServiceTokenVerifier`; it routes a token by its exact header `alg` (`EdDSA` to the verifier, anything
        else to `Authenticator`), so a service token never reaches the user path. `SecurityModule.Provided` makes
        the verifier injectable anywhere (ADR-0014) - enforcement: review.
    - webapi-security depends on webapi-common for `ServiceName`, and `oidc/api` for `BaseEndpoints` and
        `Policy`, while `BaseEndpoints` (webapi-common) builds on `Authenticator` and `ExportCaller`: a known two-way
        edge; moving `ServiceName` into webapi-security is an ADR-0014 open point - enforcement: review.
    - webapi-security depends on webapi-admin's `UserService` and `KnoraProjectService` while webapi-admin's
        `IngestFetchAssetPermissions` takes `Authenticator`: a second two-way edge - enforcement: review.
    - Only `OidcService` calls `Authenticator.issueToken`, the one entry point that mints a token without a
        credential check; it does so only for a user IRI that the configured mapping names for a validated ID
        token - enforcement: review.
    - `OidcSettings.from` is the only validator of `OidcConfig`; it runs only with the flag on, and its messages
        never contain the client secret. `OidcService` and `OidcProviderLive` take `Option[OidcSettings]`; on `None`
        `OidcProviderLive` fails with `ServerError` and `OidcService.callback` dies; `OidcServerEndpoints` decides by the flag and never reads the option -
        enforcement: static-analysis (`OidcSettingsSpec`, `OidcEndpointsSpec`).
    - `oidc/api` is HTTP-layer code (endpoints, rest service, cookies); the flow logic stays in `OidcService`,
        which also builds the app callback URI with its `#code=` or `#error=` fragment. The three public routes declare their own error outputs, and
        `/oidc/claims` uses the shared ones of `authenticatedPolicyEndpoint`; the callback folds every
        outcome, defects included, into a redirect with a closed set of error codes, and no endpoint accepts the
        `DspOidcState` cookie as a credential - enforcement: static-analysis (`OidcEndpointsSpec`).
    - Nimbus types stay inside `OidcProviderLive` (and the prompt check in `OidcSettings`); every Nimbus call
        runs in `ZIO.attemptBlocking` and its exceptions become `OidcError` - enforcement: review.
    - A rejected service token logs one WARN line with its reason; the token is never logged, and the `kid`
        only once it matched a configured key - enforcement: static-analysis (`ServiceTokenVerifierSpec`).
    - Wiring: shared inventory. `SecurityModule.layer` (`ScopeResolver.layer >+> AuthenticatorLive.layer >+>
        TrustedServiceKeys.layer >+> ServiceTokenVerifier.layer`) is registered once in `core/LayersLive.scala`;
        there is no reserved-path mechanism. `LoggedOutTokensLive.layer` is registered there on its own, outside
        `SecurityModule`: ingest's `IngestModule` needs it, and `SecurityModule` needs admin services that need
        `IngestModule`'s `DspIngestClient`.
- **Durable state**:
    - The edu-ID sign-in's in-memory stores, process-local and lost on restart (so the flow needs a single API
        instance): `OidcLoginAttempts` (state to nonce and PKCE verifier, 10 minutes, at most 1000) and
        `OidcHandoffCodes` (one-time code to dsp-api token, 60 seconds, at most 1000), both a `SingleUseStore`
        whose `take` removes an entry atomically; `OidcClaimsStore` (user IRI to the claims of the last sign-in,
        raw tokens never kept; uncapped: bounded by the size of the user mapping). Single writer of all three: `OidcService`.
    - Named graph `http://www.knora.org/data/logged-out-tokens` (`LoggedOutTokensLive.graph`): one
        `<http://rdfh.ch/logged-out-tokens/<jti>> …#expiresAt <xsd:dateTime>` triple per logged-out token. Single
        writer `LoggedOutTokensLive.add`, called only from `Authenticator.invalidateToken`; each write also deletes
        the expired triples. A triplestore reset or data import that drops the graph re-admits those tokens.
    - The in-memory copy of that graph in `LoggedOutTokensLive` (a `Ref.Synchronized`), loaded on first use,
        extended by `add`, dropped by `CacheManager.clearAll()` through the `onClearAll` hook it registers.
        Process-local: with several API instances, a logout on one reaches another only after that one reloads.
    - Reads user and project state owned by webapi-admin.
    - `Authenticator.authenticate(jwtToken)` re-derives the `User` via `getUserByIri` rather than trusting a
        cached principal, so every authenticated request re-reads the user from webapi-admin.
    - Specs in this slice: `AuthenticatorLiveSpec` (through the `Authenticator` trait, wiring
        `AuthenticatorLive.layer` and `JwtServiceLive.layer`), `LoggedOutTokensLiveSpec`,
        `LoggedOutTokensContractSpec`, `ServiceTokenVerifierSpec`, `TrustedServiceKeysSpec`;
        `ScopeResolver` has no dedicated spec. `AuthenticationEndpointsV2E2ESpec` lives in test-e2e. The `oidc`
        specs: `OidcSettingsSpec`, `OidcProviderLiveSpec`, `OidcStoresSpec` (the single-use stores),
        `OidcEndpointsSpec` (the routes over a fake `OidcProvider`; it also covers `OidcClaimsStore`).
- **Fingerprint**: `dc7a9ce94bff`

### webapi-infrastructure

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/infrastructure/**`
- **Purpose**: Cross-cutting technical services with no domain knowledge: JWT issuing and parsing, an
    in-memory cache manager and the size-limited LRU caches it creates, CSV writing, OpenTelemetry setup and
    span-sanitization helpers, a traced HTTP client backend, and the metrics and docs HTTP server.
- **Key entities**: `JwtService`, `JwtServiceLive`, `Jwt`, `TokenId`, `CacheManager`, `LruCache`,
    `CsvService`, `CsvRowBuilder`, `ColumnDef`, `Scope`, `ScopeValue`, `MetricsServer`, `DocsServer`,
    `PrometheusRoutes`, `OtelSetup`, `SanitizedSpan`, `TracingHttpClient`, `InfrastructureModule`
- **Public interface**: `JwtService` (`createJwt`, `createJwtForDspIngest`, `parseToken`, `tokenId`,
    `extractUserIriFromToken`), `Jwt` and `TokenId`; `CacheManager` (`createCache`, `onClearAll`, `clearAll`) and
    `LruCache[K,V]`; `Scope` / `ScopeValue`; `CsvService` with `CsvRowBuilder` /
    `ColumnDef`; the `SanitizedSpan` helpers; `TracingHttpClient.layer` / `.layer(timeout)` / `.http11Layer`;
    `OtelSetup.layer` / `.stdOut` / `.custom`; `MetricsServer.make` / `MetricsServerEnv`;
    `InfrastructureModule.layer` / `.Provided` / `.Dependencies`.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/InfrastructureModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/JwtService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/CacheManager.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/Scope.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - `docs/observability/instrumentation-recipe.md`
- **Depends on**: webapi-app (`DspIngestConfig`, `JwtConfig`, `InstrumentationServerConfig`, `KnoraApi` via
    `org.knora.webapi.config`; `core.State` in `MetricsServerEnv`), webapi-admin (`Scope.scala` imports
    `KnoraProject.Shortcode` to key project-scoped scopes; `JwtService.scala` imports `UserIri`), webapi-common
    (`dsp.errors.BadCredentialsException`, `dsp.valueobjects.Iri` / `UuidUtil`, `org.knora.webapi.IRI`),
    webapi-api (inverted: `MetricsServer` and `DocsServer` read `Endpoints.serverEndpoints` and render them with
    `OpenApiDocs.openApi` / `.yaml` for the Swagger UI), jwt, build-toolchain.
- **Used by**: webapi-security, webapi-admin (`CacheManager` in `AdminModule`, `AdminRepoModule`,
    `AdminDomainModule`, `EntityCache`, `ReplaceUserIriAction`), webapi-api (`CacheManager` in `AdminApiModule` and `StoreRestService`, `CsvService` in
    `MetadataServerEndpoints` / `MetadataRestService`, `CsvRowBuilder` / `ColumnDef` in `MetadataEndpoints`,
    `Jwt` in `AuthenticationEndpointsV2` / `AuthenticationRestService`, `SanitizedSpan` in
    `SparqlPassthroughRestService`, stubs in `OpenApiSpecGenerator`), webapi-standoff (`CacheManager` in
    `StandoffMappingService`), webapi-export (`CsvService`, `CsvRowBuilder`, `CacheManager`
    in `ProjectMigrationImportService`), webapi-search (`SanitizedSpan` in
    `SearchResponderV2`), webapi-triplestore and webapi-sipi-client and webapi-fair (`TracingHttpClient`),
    webapi-app (`OtelSetup`, `InfrastructureModule`, `MetricsServer`), webapi-resources (test only:
    `CacheManager` in `ReadResourcesServiceLiveSpec`), ingest (test only: `IngestModuleSpec` and
    `IngestServerEndpointsSpec` wire `JwtServiceLive`, `CacheManager`), observability
    (remote-owned: `SanitizedSpan`'s span status and `MetricsServer`'s `/metrics`), testkit, test-it, test-e2e.
- **Boundary rules**:
    - New per-slice caches are created via `CacheManager.createCache`, so a triplestore reset empties them; the
        `LruCache` constructor is `private[infrastructure]` - enforcement: structure. In-memory state that is no
        `LruCache` but must go with the caches registers with `CacheManager.onClearAll` - enforcement: docs-only.
    - `TracingHttpClient` and `OtelSetup` are consumed as bare `ZLayer` values by their callers
        (`TriplestoreServiceLive`, `SipiServiceLive`, `AppShellLive` in webapi-fair, `LayersLive`, testkit's
        `E2EZSpec`, and `OtelSetup.stdOut` in unit specs) rather than through `InfrastructureModule.Provided`.
        They are layer factories, not shared singletons, so `InfrastructureModule` is not the complete public
        surface of this slice - enforcement: docs-only.
    - Span status and description sanitization for user-supplied-text code paths goes through `SanitizedSpan`
        per `docs/observability/instrumentation-recipe.md` - enforcement: review.
    - Reach-ins (test only): `AuthenticatorLiveSpec` (webapi-security) and `IngestModuleSpec` /
        `IngestServerEndpointsSpec` (ingest) import `JwtServiceLive` and wire its layer directly instead of
        `InfrastructureModule`; no main code outside `slice/infrastructure/**` names an internal `*Live` -
        enforcement: docs-only.
    - Wiring: shared inventory. New services are added to `InfrastructureModule.Provided` / `.layer`, which is
        registered once in `core/LayersLive.scala`; `TracingHttpClient` and `OtelSetup` are the exception, and
        `MetricsServer.make` is started from `Main.scala`.
- **Durable state**: in-memory only, process-local, lost on restart. `CacheManager`'s registry of named caches
    has a single writer, `CacheManager.createCache`; each `LruCache` is a lock-guarded access-ordered
    `java.util.LinkedHashMap` of at most 1,000 entries by default. `CacheManager.clearAll()` is a second,
    wholesale writer of every cache created through it, and runs every hook registered with `onClearAll`
    (webapi-security's logged-out-token copy, webapi-standoff's two caches):
    `StoreRestService.resetTriplestoreContent`, the maintenance action `ReplaceUserIriAction`,
    `ProjectMigrationImportService` and testkit's `E2EZSpec` call it.
    - `MetricsServer` also serves the OpenAPI and Swagger docs UI on the same port as `/metrics`.
    - Specs in this slice: `CacheManagerSpec`, `LruCacheSpec`, `JwtServiceLiveSpec`, `ScopeSpec`;
        `SanitizedSpanSpec` lives in test-it. `CsvService` and `TracingHttpClient` have no dedicated spec.
    - ingest has its own, unrelated `swiss.dasch.domain.CsvService`; grep by package, not by class name.
- **Fingerprint**: `3ff0e3fc147d`

### webapi-triplestore

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/store/triplestore/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/store/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/store/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/store/**`
- **Purpose**: The RDF platform technical module and sole in-process client of the Fuseki triplestore: typed
    SPARQL query and update, raw passthrough, graph download, upload and replacement, compaction, health
    check, plus the startup check that compares the repository's `knora-base` version with the required one and
    replaces the built-in graphs when they are outdated. Startup never changes project data.
- **Key entities**: `TriplestoreService`, `TriplestoreServiceLive`, `FusekiTriplestore`, `FusekiPaths`,
    `TriplestoreStatus`, `DefaultRdfData`, `BuiltInGraphs`, `RepositoryUpdater`, `StringLiteralV2`, `RdfDataObject`,
    `SparqlPassthroughException`, `TriplestoreException`, `TriplestoreServiceInMemory`, `FusekiAvailability`,
    `FusekiAvailability.SlowQuery`, `TriplestoreWriteQueue`, `RequestWrites`, `WriteFailure`
- **Public interface**: the `TriplestoreService` trait (`query(Ask|Select|Construct|Update)`, `queryRdf`,
    `queryRdfModel`, `selectWithTimeout`, `isIriInObjectPosition`, `rawQuery`, `queryToFile`, `downloadGraph`,
    `replaceGraph`, `uploadNQuads`, `resetTripleStoreContent`,
    `insertDataIntoTriplestore`, `checkTriplestore`, `probeConnection`, `dropGraph`, `dropGraphByIri`,
    `dropDataGraphByGraph`, `compact`); `TriplestoreService.Queries.*` including the `SparqlTimeout` tiers;
    `RepositoryUpdater.maybeUpgradeRepository`; `BuiltInGraphs`;
    the `TriplestoreMessages` types; `FusekiAvailability` (`isAvailable`, `keepProbing`, and the classifiers
    `isConnectionLevel` and `SlowQuery`); `RequestWrites` (`recorded`, `forkDetached`, `anySent`, `onceWritten`); `WriteFailure.of`.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/store/triplestore/api/TriplestoreService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/store/triplestore/impl/TriplestoreServiceLive.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/store/triplestore/impl/TriplestoreWriteQueue.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/store/triplestore/api/RequestWrites.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/store/triplestore/upgrade/RepositoryUpdater.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/store/triplestore/defaults/BuiltInGraphs.scala`
    - `docs/05-internals/development/updating-repositories.md`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/common/CommonModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - `docs/development/fuseki-query-execution.md`
- **Depends on**: webapi-common (`InternalIri`, `RdfModel`, `messages/util/rdf/*`),
    webapi-infrastructure (`TracingHttpClient`),
    webapi-app (`config.Triplestore`, `config.Fuseki`, `config.SparqlPassthroughConfig`),
    sparql-builder (`TriplestoreService`, `TriplestoreServiceLive` and `RepositoryUpdater` import `org.knora.sparqlbuilder`),
    fuseki (remote-owned), build-toolchain.
- **Used by**: webapi-resources (47 main-source importers of `store.triplestore` or `messages.store`, the largest
    consumer), webapi-ontology (33), webapi-admin (33), webapi-api (19), webapi-export (14), webapi-common (10;
    `CommonModule`, `IriLocker` (`RequestWrites`), and `BaseEndpoints`' `503` and `504` read
    `FusekiAvailability.isConnectionLevel` and `WriteFailure.of`),
    webapi-search (6; `SlowQuery`), webapi-standoff (4), webapi-security (`LoggedOutTokensLive`, its own graph),
    webapi-app (`core/Db.scala`, `core/LayersLive.scala`,
    `core/RequestGate.scala`, `core/DspApiServer.scala`), observability (remote-owned:
    `fuseki_request_duration_*`), testkit, test-it, test-e2e. `RequestWrites` is used by `RequestGate`, `IriLocker`,
    `EntityCache`, `OntologyCache`, `ReplaceUserIriAction`, `LoggedOutTokensLive`, `ProjectRestService`,
    `MaintenanceRestService`, `ImportSlot`, `ValueHasXmlBackfillService` and
    `LinksToErasedResourcesService`; `WriteFailure` by
    `BaseEndpoints`, `DspApiServer`, `BatchEditService` and `StandoffResponderV2`. Today every webapi domain component is in effect an
    RDF-platform user; ADR-0011 narrows this so each context queries only its own graphs (Search, for one, is to
    reach Resources & Values through a contract instead).
- **Boundary rules**:
    - Callers go through `TriplestoreService`'s typed `query` / `rawQuery` API, never constructing SPARQL
        HTTP calls themselves - enforcement: review.
    - Graph sovereignty (ADR-0011): a context issues SPARQL through `TriplestoreService` only against the
        named graphs it owns. Existing cross-context SPARQL stays under the ratchet (decision 9) until its
        context is migrated; new cross-context reads and writes go through the provider's `contract` and the
        consumer's `gateways`, not through this service into another context's graph. Whole-graph movement
        (`downloadGraph`, `uploadNQuads`, `dropGraph`) by Project Migration is the one platform exception
        (decision 10) - enforcement: review.
    - `store.triplestore.impl.*` is private wiring detail; only `CommonModule` references
        `TriplestoreServiceLive` directly - enforcement: docs-only. Currently violated by
        `slice/api/admin/service/AuthorizationRestServiceSpec.scala` and
        `slice/api/v2/ontologies/RestCardinalityServiceSpec.scala`, which wire the `Live` layer instead of the
        mockable trait.
    - `RepositoryUpdater` replaces built-in graphs only, `knora-base` last, because it holds the version: an
        interrupted replacement runs again at the next start - enforcement: test (`RepositoryUpdaterSpec`). A change
        to existing data is a maintenance action, never part of the startup - enforcement: review
        (`docs/05-internals/development/updating-repositories.md`).
    - New SPARQL query sites use the `sparql"..."` interpolator, not string
        concatenation - enforcement: review (`docs/development/sparql-queries.md`).
    - Which triplestore failure means "Fuseki is gone" is decided only in `FusekiAvailability`:
        `connectionFailure` classifies a client failure (refused or connect timeout: unreachable, flips the flag at
        once; reset, EOF or unknown host: lost, starts a probe at once), `isConnectionLevel` reads it for a
        triplestore exception, and a probe fails only on a connection failure, never on a slow or odd answer. A
        timeout handler that must not swallow a lost connection matches
        `FusekiAvailability.SlowQuery`, not `TriplestoreTimeoutException` - enforcement: review.
    - Every sttp client failure (connection or timeout) of a triplestore call is recorded in `FusekiAvailability`:
        the typed query paths through `TriplestoreServiceLive.failed`, the SPARQL passthrough (`rawQuery`) in
        `mapRawQueryFailure` before it maps the failure to the storeless `SparqlStoreUnavailableException`.
        Failures built from a Fuseki answer cannot be connection failures and skip it. Only the probe
        (`probeConnection`) is not recorded: the probe loop judges its result itself - enforcement: review.
    - Every write to Fuseki goes through `TriplestoreWriteQueue.submit`, once, where the request is sent; reads never
        do - enforcement: review. A write not sent and a write with an unknown outcome are told apart only by
        `WriteFailure.of`, which also covers `ApplicationLockException`; code that turns other failures into its own
        lets these pass - enforcement: review.
    - What may only happen once a request's write has ended (lock release, cache eviction, late refresh of the
        ontology cache) is handed to
        `RequestWrites.onceWritten`; `RequestGate` alone opens the record of a request, and work that outlives its
        request starts with `RequestWrites.forkDetached`, which gives it a record of its own - enforcement: tests
        (`TriplestoreWriteQueueSpec`, `CachingEntityRepoSpec`, `LoggedOutTokensLiveSpec`, `RequestGateSpec`,
        `OntologyCacheRefreshAfterSpec`).
    - `store.triplestore.errors` is a leaf: it imports nothing from `store.triplestore.api` - enforcement: review.
    - Wiring: the service is
        one `TriplestoreServiceLive.layer` in `CommonModule.scala`, next to `FusekiAvailability.layer`, and
        `RepositoryUpdater.layer` is registered in `core/LayersLive.scala`.
- **Durable state**: the Fuseki-hosted RDF dataset and all its named graphs. `TriplestoreServiceLive` is the
    only code path issuing HTTP writes, but every domain slice calling `query(Update)`, `insert` or
    `dropGraph` is a logical writer of its own graphs, so multi-writer risk is per graph, not per component.
    No cache sits in front of Fuseki here.
    - Bulk writers: `RepositoryUpdater.maybeUpgradeRepository` and `resetTripleStoreContent` from
        `core/Db.scala` on startup; `resetTripleStoreContent` from `StoreRestService` when reload over HTTP is
        allowed; `uploadNQuads` from webapi-export's `ProjectDataImportService` and
        `ProjectMigrationImportService`; `compact` from `ProjectRestService` and `ManagementRestService`. The
        built-in graphs are written both by `RepositoryUpdater` and by a reset (`DefaultRdfData` includes them).
    - `FusekiAvailability`'s state (available, failed probes, calls that found Fuseki unreachable) and its
        probe-now queue, process-local; writers `recordFailure` (from `TriplestoreServiceLive`) and the probe loop
        `RequestGate.layer` forks.
    - `TriplestoreWriteQueue`'s single slot, process-local, one per `TriplestoreServiceLive.layer`; it orders the writes
        of one API instance only.
    - `docs/05-internals/design/principles/store-module.md` is stale: it describes a pre-ZIO `StoreManager`
        actor hierarchy that no longer exists.
    - The test-only `TriplestoreServiceInMemory` lets most unit specs avoid a live Fuseki;
        `TriplestoreServiceLive` behavior against Fuseki is exercised only by test-it
        (`TriplestoreServiceLiveSpec`, `TriplestoreServiceRawQueryIT`).
    - The `SparqlTimeout` tiers (Standard, Maintenance, Gravsearch, Search, SearchProbe, ViewRestrictions,
        ViewRestrictionsCounts, added in DEV-6864) are a load-bearing budget scheme; a new caller picks a tier
        deliberately.
- **Fingerprint**: `26c8b8874961`

### webapi-sipi-client

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/store/iiif/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/util/SipiUtil.scala`
- **Purpose**: The Assets-context adapter to the Sipi media server for the two things nothing else does:
    fetching Sipi-derived file metadata via ingest's asset info, and fetching plain-text files Sipi serves, used for
    standoff mapping and XSLT lookups. It does no asset ingest, export or erase; that is `DspIngestClient` in
    webapi-admin.
- **Key entities**: `SipiService`, `SipiServiceLive`, `SipiServiceMock`, `SipiMockMethodName`,
    `SipiException`, `FileMetadataSipiResponse`, `SipiUtil`, `getSipiErrorMessage`, `FairAssetsLive`
- **Public interface**: the `SipiService` trait (`getFileMetadataFromDspIngest(shortcode, assetId)`,
    `getTextFileRequest(fileUrl, senderName)`); `FileMetadataSipiResponse`; `SipiServiceMock` as the test
    double (`setReturnValue`, `assertNoInteraction`); `SipiUtil.getSipiErrorMessage`.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/store/iiif/api/SipiService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/store/iiif/impl/SipiServiceLive.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/store/iiif/impl/SipiServiceMock.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/store/iiif/errors/SipiException.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/util/SipiUtil.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/admin/domain/service/DspIngestClient.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - Sufficiency gap: the FAIR sidecar read also needs `store/iiif/impl/FairAssetsLive.scala` and
        `slice/fair/ports/FairAssets.scala`; swapping the Sipi binding in E2E tests needs testkit's `E2EZSpec.scala`.
- **Depends on**: webapi-admin (`DspIngestClient`, `KnoraProject.Shortcode`,
    `MaintenanceRequests.AssetId`), webapi-common (`dsp.errors`: `SipiException` extends `InternalServerException`,
    `SipiServiceLive` raises `BadRequestException` and `NotFoundException`), webapi-infrastructure
    (`TracingHttpClient`), webapi-api (inverted, the three `store/iiif` files import `slice.api.*`), webapi-fair (the
    `FairAssets` port), sipi (remote-owned), ingest (in-process, through `DspIngestClient` and, in `FairAssetsLive`,
    `swiss.dasch.domain.AssetInfoService`), build-toolchain.
- **Used by**: webapi-resources (`ResourcesResponderV2`, `ResourceUtilV2`, `ValueMessagesV2`), webapi-common
    (`ApiComplexV2JsonLdRequestParser`, `ConstructResponseUtilV2`), webapi-ontology (`OntologyTransformer`),
    webapi-standoff (`StandoffMappingService`), webapi-app, testkit (`E2EZSpec.sipiServiceLayer`), test-it,
    test-e2e (`BulkImportParityFakeSipiService`). No responder or slice calls Sipi's HTTP API outside this component.
- **Boundary rules**:
    - In main code only `SipiServiceLive` and `SipiServiceMock` implement `SipiService`; other callers depend on
        the trait - enforcement: review (no sealed or private constraint in code). Test code adds three more
        doubles: `BulkImportParityFakeSipiService` (test-e2e) and two anonymous `new SipiService` in
        `ValueContentV2Spec` (webapi-resources).
    - `store.iiif.impl.SipiServiceMock` is a test double living under `main`, so it is importable without a
        test-scope boundary. Three specs (`OntologyTransformerSpec`, `ApiComplexV2JsonLdRequestParserSpec`,
        `ValueOrderingSpec`) import it directly, which is intended usage, but the component has no
        structural test and main separation for its mock - enforcement: docs-only.
    - `getTextFileRequest` is documented as internal, not for arbitrary external URLs - enforcement:
        docs-only (a method comment, no runtime check).
    - `IngestModule.layer` (ingest) is the single construction of the ingest sidecar reader
        (`AssetInfoService`), shared by webapi-export, `DspIngestClientLive` (webapi-admin) and `FairAssetsLive`;
        no consumer builds its own in main code - enforcement: review.
    - `FairAssetsLive` is a provider-side adapter for webapi-fair's consumer-defined `FairAssets` port, an
        existing `ports` adapter kept under the ADR-0011 ratchet (decision 9). New cross-context access to Assets
        goes through a provider contract in `slice/<provider>/contract` (refused and unavailable as its only
        failures, the caller on every operation, a `<Contract>InMemory` double and a contract suite), which the
        consumer adapts to in its own `slice/<consumer>/gateways` as `<Gateway>Live`; no new `ports` traits -
        enforcement: review (`REVIEW.md`, cross-context checkbox); an ArchUnit rule and Bazel visibility are
        planned, not in code.
    - Wiring: shared inventory. `SipiService` is bound once in `core/LayersLive.scala`, through the
        `sipiServiceLayer` parameter of `remainingLayer`, which defaults to `SipiServiceLive.layer`; testkit's
        `E2EZSpec.sipiServiceLayer` passes it through, and `BulkImportParityE2ESpec` overrides it with
        `BulkImportParityFakeSipiService.layer`. `LayersLive` also registers `IngestModule.layer` and
        `FairAssetsLive.layer`.
- **Durable state**: none owned. This component is stateless; durable asset bytes and metadata live in Sipi's
    file store. Asset info is written only by ingest; it is read through `DspIngestClient` and, in-process, through
    ingest's `AssetInfoService` by `FairAssetsLive` and webapi-export. `SipiServiceLive` only reads.
    - No integration test targets `SipiServiceLive` itself. Live Sipi behavior is exercised indirectly by
        `test-it`'s `SipiIT.scala` and `test-e2e`'s `KnoraSipiIntegrationV2ITSpec`, a coverage gap if the
        error-mapping logic changes. `FairAssetsLive` has no test of its own either.
    - `SipiService` predates and is narrower than `DspIngestClient`; the two are layered, not duplicates.
- **Fingerprint**: `86180db12814`

### webapi-admin

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/admin/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/admin/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/admin/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/admin/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/admin/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/responders/admin/**`
    - `modules/webapi/src/test/resources/org/knora/webapi/slice/admin/**`
- **Purpose**: Domain and persistence for the Projects and Identity and Access bounded contexts: projects,
    users, groups, passwords, licences and legal info, restricted view, project settings (whether clients offer resource
    descriptions). It also straddles Permission policy,
    the Lists part of Data Model via the legacy `ListsResponder`, and Operations via maintenance actions and
    project erase. HTTP endpoints for all of it live in webapi-api.
- **Key entities**: `AdminModule`, `AdminDomainModule`, `AdminRepoModule`, `AdminConstants`, `KnoraProject`,
    `KnoraUser`, `KnoraGroup`, `KnoraProjectRepo`, `KnoraUserRepo`, `KnoraGroupRepo`, `KnoraProjectService`,
    `KnoraUserService`, `UserService`, `ProjectService`, `ProjectEraseService`,
    `AdministrativePermissionRepo`, `DefaultObjectAccessPermissionRepo`, `PermissionIri`, `RestrictedView`,
    `DspIngestClient`, `AbstractEntityRepo`, `CachingEntityRepo`, `EntityCache`, `ListsResponder`,
    `PermissionsResponder`, `AssetPermissionsResponder`, `AssetPermissionsCache`, `FairProjectsLive`,
    `ProjectDataGraphsLive`, `IngestFetchAssetPermissions`, `ViewRestrictionsRowCache`, `ViewRestrictionsAudience`,
    `ValueCountFold`, `ViewRestrictionsClassification`, `UnreferencedAssetsService`, `AssetReferencesRepo`
- **Public interface**: `AdminModule.layer`, providing `AdminDomainModule.Provided` (`KnoraProjectService`,
    `KnoraUserService`, `KnoraGroupService`, `UserService`, `GroupService`, `ProjectService`,
    `ProjectEraseService`, `LegalInfoService`, `PasswordService`, `MaintenanceService`,
    `AdministrativePermissionService`, `DefaultObjectAccessPermissionService`, `ViewRestrictionsService`,
    `ViewRestrictionsByPropertyService`, `KnoraUserToUserConverter`, `UnreferencedAssetsService`); the repo traits
    `KnoraProjectRepo`, `KnoraUserRepo`, `KnoraGroupRepo` with their `builtIn` sets; the domain value types
    `ProjectIri`, `Shortcode`, `Shortname`, `UserIri`, `GroupIri`, `Email`, `Username`, `Permission`, `PermissionIri`,
    `RestrictedView`, `InternalFilename`, `User`; `DspIngestClient`; the three responders as ZIO services.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/admin/AdminModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/admin/domain/AdminDomainModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/admin/repo/AdminRepoModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/admin/domain/service/KnoraProjectRepo.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/admin/repo/service/AbstractEntityRepo.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - `CONVENTIONS.md`
    - Sufficiency gap: the HTTP surface is registered in webapi-api
        (`slice/api/admin/AdminApiModule.scala`, `AdminApiServerEndpoints.scala`) and the domain rules live in
        `docs/05-internals/design/api-admin/administration.md`; neither fits in seven files. Cross-context changes
        also need `docs/adr/0011-cross-context-access-ports-and-adapters.md`, and the glossaries are
        `docs/contexts/projects/CONTEXT.md` and `docs/contexts/identity-access/CONTEXT.md`.
- **Depends on**: webapi-common, webapi-triplestore, webapi-infrastructure, webapi-ontology, webapi-app
    (`config.AppConfig`), webapi-security (`Authenticator`, used by `IngestFetchAssetPermissions`; cyclic with
    webapi-security's use of admin), webapi-api (inverted: the domain imports `slice.api.admin.model.Project`,
    `UserDto`, `Codecs`, `PagedResponse`), webapi-resources (reach-in: `ListsResponder` imports 11 query classes
    from `slice.resources.repo`, and `LegalInfoService` imports `valuemessages.FileValueV2`), webapi-fair
    (`FairProjectsLive` implements the `FairProjects` port), webapi-search (`ProjectDataGraphsLive` implements the
    `ProjectDataGraphs` port), ingest (in-process: `DspIngestClientLive` runs on ingest's services and
    `IngestFetchAssetPermissions` implements ingest's `FetchAssetPermissions` port), sparql-builder (17 files: the
    `slice/admin/repo` queries and `*RepoLive` repos, permission and legal-info services, the
    `ReplaceUserIri*` actions), build-toolchain.
- **Used by**: webapi-api, webapi-resources, webapi-export, webapi-ontology, webapi-search, webapi-security,
    webapi-standoff, webapi-common, webapi-sipi-client, webapi-infrastructure,
    webapi-fair (the `Shortcode` and `Permission` types), webapi-app, ingest (`IngestModule` builds
    `DspIngestClientLive` and takes `AssetPermissionsCache`), sipi (remote-owned, the Lua scripts
    call `GET /admin/files/*`), testkit, test-it, test-e2e, bulk-import (planned, ADR-0016).
- **Boundary rules**:
    - `FairProjectsLive` (`slice/admin/domain/service`) implements the `FairProjects` port declared by
        webapi-fair and is wired only in `core/LayersLive.scala` - enforcement: review.
    - `ProjectDataGraphsLive` (`slice/admin/domain/service`) implements the `ProjectDataGraphs` port declared
        by webapi-search, derives the graph through `KnoraProjectService.getDataGraphForProject` (which delegates
        to `ProjectService.projectDataNamedGraphV2`), and is wired only in `core/LayersLive.scala` - enforcement:
        review.
    - These two, and `IngestFetchAssetPermissions` (ingest's `FetchAssetPermissions` port, built in
        `IngestModule.endpointsLayer`), are provider-side adapters for consumer-defined ports, kept under the
        ADR-0011 ratchet (decision 9). New reads of Projects or Identity and Access data go through a contract this
        component publishes in `slice/admin/contract` (refused and unavailable as its only failures, the caller on
        every operation, a `<Contract>InMemory` double and a contract suite), which consumers call from their own
        `gateways` packages as `<Gateway>Live`; no new `ports` traits - enforcement: review (`REVIEW.md`,
        cross-context checkbox); an ArchUnit rule and Bazel visibility are planned, not in code. No `contract`
        package exists yet (`DescriptionValuesContract` is in `slice/resources/contract`, the worked template).
    - This component is the sole reader and writer of the admin and permissions named graphs (ADR-0011
        decision 1) - enforcement: review; a graph-owner lint is planned, not in code. Currently violated by
        webapi-export, which reads them in `AdminDataQuery`, `AdminUsersQuery`, `PermissionDataQuery` and
        `ReferencedUserIrisQuery` and writes them in `ProjectDataImportService` and `ProjectMigrationImportService`.
        In the other direction, `ViewRestrictionsRepo`,
        `AssetReferencesRepo`, `ListsResponder` and the maintenance actions read or write the project data
        graphs of Resources and Values. All of these stay under the ratchet.
    - Outside callers depend on `AdminModule.layer` and the repo traits, never on `slice.admin.repo.**` -
        enforcement: review. Currently violated in main code by `responders/admin/PermissionsResponder.scala`
        (`DefaultObjectAccessPermissionRepoLive`) and `responders/admin/AssetPermissionsResponder.scala`
        (`slice.admin.repo.FileValuePermissionsQuery`).
    - Test suites of other components must not wire admin `*RepoLive` classes directly - enforcement: review.
        Currently violated by 11 test files across webapi-api (6, among them `SparqlPassthroughTestEnv`),
        webapi-common (2), webapi-security, webapi-resources and webapi-export, importing `KnoraUserRepoLive`,
        `KnoraProjectRepoLive`, `KnoraGroupRepoLive`, `AdministrativePermissionRepoLive` or `LicenseRepo`;
        six of them also import `KnoraGroupRepoInMemory`, which is defined inside `KnoraGroupRepoLiveSpec.scala`.
    - The admin domain must not import API DTOs; request and response models belong in webapi-api -
        enforcement: review. Currently violated by 47 `slice.api.admin` import lines in the main code of
        `slice/admin` and `responders/admin` (`git grep -h 'slice\.api\.admin' -- <those paths> | wc -l`,
        2026-12-03), among them `ValueCountFold` and `ViewRestrictionsAudience` (the report's `Audience`,
        `Visibility` and count types).
    - The view-restrictions report reads its counts only through `ViewRestrictionsRowCache`; only
        `ViewRestrictionsService.classSummaries` refreshes it. Value counts are read in one query per project,
        scoped to the project's data graph, with `?value knora-base:isDeleted false` as its only
        constant-object pattern - enforcement: static-analysis for the existing queries (golden query files in
        `src/test/resources/.../slice/admin/repo/` and the algebra checks in `ViewRestrictionsQuerySpec`), review
        for new ones.
    - List persistence queries belong to whichever component owns lists; `ListsResponder` must not import
        `slice.resources.repo.*` query classes, and a list need is met through Resources and Values' contract and a
        gateway here (ADR-0011) - enforcement: review (`REVIEW.md`, cross-context checkbox). Currently violated
        by 11 imports in `ListsResponder.scala`.
    - New repo traits ship an in-memory companion at
        `modules/webapi/src/test/.../service/<Name>InMemory.scala` - enforcement: review (`CONVENTIONS.md`
        section Services, `REVIEW.md`). Currently violated by `KnoraGroupRepoInMemory`, defined inside
        `KnoraGroupRepoLiveSpec.scala`, `KnoraProjectRepoInMemory`, at `slice/admin/domain/repo/`, and
        `AdministrativePermissionRepoInMemory`, at `slice/admin/domain/model/`.
    - New SPARQL uses the `sparql"..."` interpolator - enforcement: review (`REVIEW.md` § SPARQL).
    - No compile-time or Bazel enforcement exists: all of webapi is one `//modules/webapi:webapi` target with
        `//visibility:public` - enforcement: docs-only.
    - Wiring: shared inventory. Domain services register in `AdminDomainModule.scala`, repos in
        `AdminRepoModule.scala`; the three `responders/admin` services bypass both and register individually
        in `core/LayersLive.scala`; `DspIngestClientLive` and `IngestFetchAssetPermissions` are built by ingest's
        `IngestModule`; HTTP registration happens in webapi-api.
- **Durable state**:
    - Named graph `http://www.knora.org/data/admin` (`AdminConstants.adminDataNamedGraph`), multi-writer:
        `KnoraUserRepoLive`, `KnoraGroupRepoLive`, `KnoraProjectRepoLive` via `AbstractEntityRepo`,
        `ReplaceUserIriAction`, plus webapi-export's `ProjectDataImportService` and `ProjectMigrationImportService`.
    - Named graph `http://www.knora.org/data/permissions` (`AdminConstants.permissionsDataNamedGraph`),
        multi-writer: `AdministrativePermissionRepoLive`, `DefaultObjectAccessPermissionRepoLive` and the
        webapi-export import services.
    - Project data graphs `.../data/<shortcode>/<shortname>` (`ProjectService.projectDataNamedGraphV2`),
        multi-writer: admin writes via `LegalInfoService`, `TopLeftCorrectionAction`, `ReplaceUserIriInProjectAction`,
        `ReplaceUserIriAction` (whose second update rewrites user references in every graph), `ProjectEraseService`
        and `ListsResponder`, while webapi-resources owns the same graphs.
    - `LruCache` instances `knoraProject`, `knoraUser`, `knoraGroup` via `EntityCache` / `CachingEntityRepo`,
        single writer each: `EntityCache`, whose writes evict before and after (and again when a write that outlived
        its caller ends), and whose reads cache only when
        no write ran meanwhile; plus the wholesale `CacheManager.clearAll()` that `ReplaceUserIriAction` and
        webapi-export's `ProjectMigrationImportService` call after their update or upload, however it ends, and
        again when a write that outlived them ends; both hold the lock on users until then.
        `AssetPermissionsCache`, single writer. `ViewRestrictionsRowCache` (in-memory
        zio-cache of the report's count rows, 60-minute TTL), loaded only through `ViewRestrictionsRepo` and
        invalidated only by `ViewRestrictionsService.classSummaries`.
    - `responders/admin` is the legacy migration parking lot: `ListsResponder`, `PermissionsResponder`,
        `AssetPermissionsResponder` and `AssetPermissionsCache` have no slice home and are excluded from
        review scope by `REVIEW.md`'s Skip section.
- **Fingerprint**: `38c3c0d3c374`

### webapi-ontology

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/ontology/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/v2/responder/ontologymessages/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/v2/responder/listsmessages/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/OntologyResponderV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/ontology/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/OntologySchema.scala`
    - `modules/webapi/src/main/resources/knora-ontologies/**`
    - `modules/webapi/src/main/resources/shacl/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/ontology/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/v2/responder/ontologymessages/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/v2/responder/listsmessages/**`
- **Purpose**: Hosts the Data Model bounded context: ontology, class, property and cardinality definitions,
    the built-in `knora-base`, `knora-admin`, `salsah-gui`, `standoff-onto` and `standoff-data` Turtle ontologies,
    SHACL shapes, the schema-transformation rules between internal and API v2 schemas, and the in-memory ontology
    cache every other context reads. It also straddles Resources and Values through the instance-usage
    queries, Lists through the v2 lists response messages, and Bulk Import through `OntologyTransformer`, the
    JSON-LD to `knora-base` converter that webapi-export's `ProjectDataImportService` runs.
- **Key entities**: `OntologyModule`, `OntologyCache`, `OntologyCacheLive`, `OntologyCacheData`,
    `OntologyRepo`, `OntologyRepoLive`, `OntologyCacheHelpers`, `OntologyTriplestoreHelpers`,
    `CardinalityService`, `CardinalityHandler`, `OntologyHelpers`, `OntologyResponderV2`,
    `OntologyTransformer`, `ConversionContext`, `DoapResolver`, `DoapResolverLive`, `StandoffEntityInfoService`,
    `PredicateRepository`, `IdSource`, `Cardinality`, `OntologyName`, `RepresentationClass`, `FairClassesLive`,
    `Ontology`, `ClassInfo`, `PropertyInfo`, `DefinitionIriConverter`, `RequestIris`, `ApiDefinitionMaker`,
    `ApiEntityService`, `ApiOntologyRules`, `ComplexOntologyRules`, `SimpleOntologyRules`, `ApiOntologyJsonLd`, `SmartIriBridge`,
    `SmartIriOntologyCache`, `SmartIriOntologyRepo`, `SmartIriEntityInfoService`, `OwlCardinality`,
    `ListGetResponseV2`, `NodeGetResponseV2`, `ServeStoredXml`, `StandoffSelection`
- **Public interface**: `OntologyModule.layer` / `.Provided` (`ApiDefinitionMaker & ApiEntityService &
    CardinalityService & DefinitionIriConverter & OntologyCache & OntologyCacheHelpers & OntologyRepo & OntologyTriplestoreHelpers &
    RequestIris & SmartIriBridge & SmartIriEntityInfoService & SmartIriOntologyCache & SmartIriOntologyRepo &
    StandoffEntityInfoService & ValueRepo`), plus `OntologyResponderV2`, `OntologyTransformer`, `CardinalityHandler`, `IdSource` and
    `DoapResolver` wired separately in `LayersLive`; `OntologyTransformer.toKnoraBase` with its
    `ConversionContext`, the bulk-import conversion webapi-export calls; the value types `Cardinality`,
    `OntologyName`, `RepresentationClass`, `OntologyMappingExternalIri`; the read models `Ontology`,
    `ClassInfo`, `PropertyInfo`, `OntologyMetadata`, and for callers that still work with `SmartIri` `ReadOntologyV2`,
    `ReadClassInfoV2`, `ReadPropertyInfoV2`, `EntityInfoGetResponseV2`, `StandoffEntityInfoGetResponseV2`; the internal `ServeStoredXml` rendering option (webapi-api
    states who may add it); `SchemaOptions.serveStoredXml`, read by `StandoffSelection.from`, which derives which
    standoff a resource query loads (webapi-resources' `StandoffLink` applies it).
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/ontology/OntologyModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/ontology/repo/service/OntologyCache.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/ontology/domain/service/OntologyRepo.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/OntologyResponderV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/v2/responder/ontologymessages/OntologyMessagesV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - `CONVENTIONS.md`
    - Sufficiency gap: cardinality changes additionally need `CardinalityService.scala` and
        `responders/v2/ontology/CardinalityHandler.scala`; built-in Turtle edits need
        `docs/05-internals/development/updating-repositories.md`; new SPARQL needs
        `docs/development/sparql-queries.md`; ontology-changing operations need
        `docs/adr/0016-bulk-import-saga.md` (the import freeze) and cross-context reads
        `docs/adr/0011-cross-context-access-ports-and-adapters.md`; the glossary is
        `docs/contexts/data-model/CONTEXT.md`.
- **Depends on**: webapi-common, webapi-triplestore, webapi-admin (domain types such as `KnoraProject` and
    `User`; `DoapResolverLive` calls `PermissionsResponder`, `OntologyResponderV2` asks `ListsResponder` whether a
    list exists), webapi-resources (`ValueRepo`, and `valuemessages` types in `OntologyTransformer`; `DescriptionValuesContract` from the `DescriptionValues` gateway in
    `slice/ontology/gateways` only, ADR-0011), webapi-standoff (`StandoffDataTypeClasses`, `StandoffTagUtilV2`,
    `StandoffMappingService`), webapi-sipi-client (`OntologyTransformer` only), webapi-app
    (`AppConfig`), webapi-api (inverted), webapi-fair (`FairClassesLive` implements the `FairClasses` port),
    sparql-builder (29 files under `slice/ontology/repo`), bulk-import (planned, ADR-0016) (planned: its
    ontology-changing operations ask Bulk Import whether a job is open), build-toolchain.
- **Used by**: webapi-app, webapi-api, webapi-admin, webapi-search, webapi-resources, webapi-export,
    webapi-standoff, webapi-common, testkit, test-it, test-e2e, bulk-import (planned, ADR-0016).
- **Boundary rules**:
    - `FairClassesLive` (`slice/ontology/domain/service`) implements the `FairClasses` port declared by
        webapi-fair and is wired only in `core/LayersLive.scala` - enforcement: review. It is an existing `ports`
        adapter kept under the ADR-0011 ratchet (decision 9), not the pattern for new access.
    - Data Model reaches other contexts only through their `contract`, from its own `slice/ontology/gateways`
        (`<Gateway>Live`); what others need from it, it publishes in `slice/ontology/contract`, with refused and
        unavailable as its only failures, the caller on every operation, a `<Contract>InMemory` double and a
        contract suite (ADR-0011 decisions 2-5); no new `ports` traits - enforcement: review (`REVIEW.md`,
        cross-context checkbox); an ArchUnit rule and Bazel visibility are planned, not in code. `slice/ontology/contract`
        does not exist yet; `slice/ontology/gateways/DescriptionValues` (calling Resources and Values'
        `DescriptionValuesContract`) is the worked template for a gateway; `DoapResolverLive`, which calls webapi-admin's
        `PermissionsResponder` directly, stays under the ratchet.
    - `LiftDescriptionPropertyService` runs a saga inside one request, without step rows (ADR-0011 deviation
        "Sagas without step rows"). The deviation is allowed only when every step is idempotent, the owner's own
        update (the ontology change) comes last, and sending the request again finishes a run that failed
        part-way. `LiftDescriptionPropertyService` is its only user - enforcement: review.
    - Data Model is the sole reader and writer of the ontology graphs and reads no other context's graph
        (ADR-0011 decision 1) - enforcement: review; a graph-owner lint is planned, not in code. Currently violated
        by `IsClassUsedInDataQuery`, `IsPropertyUsedInResourcesQuery`, `CountPropertyUsedWithClassQuery` and
        `IsEntityUsedQuery`, which read Resources and Values' data (target: an `InstanceUsage` gateway in
        `slice/ontology/gateways` implemented as `InstanceUsageLive` on Resources and Values' contract, ADR-0011
        worked example 1), and by `OntologyMappingRestService` (webapi-api) and `ProjectEraseService` (webapi-admin),
        which write or drop ontology graphs, and `ProjectDataImportService` (webapi-export), which downloads them
        for validation. Whole-graph movement by Project Migration is the decision-10 exception.
    - While a Bulk Import job is open for a project, Data Model's ontology-changing operations
        (`OntologyResponderV2` and `CardinalityHandler`, and the mapping writes of `OntologyMappingRestService` in
        webapi-api) refuse changes to that project's ontologies (ADR-0016 decision 4) - enforcement: structure,
        not yet in code. The ADR leaves open where the freeze lives; the proposal is a gateway asking Bulk Import.
    - A running server writes to ontology graphs only inside `OntologyCache.refreshAfter`, which also refreshes the
        cache when the outcome of the write is unknown; only the startup (`Db`) calls `refreshCache` directly -
        enforcement: review; the late refresh itself is covered by `OntologyCacheRefreshAfterSpec`.
    - `slice/ontology/smartiri` is a `SmartIri` view of the ontology cache for resources, values and standoff, and for
        the parts of search that hand over to them, until they use the typed IRIs. It is rebuilt with every cache refresh and holds no state of its own - enforcement:
        review; code inside webapi-ontology does not read it, except `StandoffEntityInfoServiceLive`.
    - Outside callers use `OntologyRepo`, `OntologyCache` or `OntologyCacheHelpers`, never
        `slice.ontology.repo.*Query` classes - enforcement: docs-only. Currently violated by
        `responders/IriService.scala` in webapi-common (`CheckIriExistsQuery`, `IsClassUsedInDataQuery`,
        `IsEntityUsedQuery`) and `slice/api/v3/ontology/OntologyMappingRestService.scala` in webapi-api
        (`AddMappingQuery`, `RemoveMappingQuery`, `MappingPredicate`); `OntologyInferencer` (webapi-search) also
        imports the internal `slice.ontology.repo.model.OntologyCacheData`.
    - No component outside this one, except the composition root `core/LayersLive.scala`, names a `*Live`
        implementation; wire through `OntologyModule.layer` - enforcement: docs-only. Currently violated by specs
        in webapi-admin, webapi-api, webapi-resources, webapi-export and webapi-security that build environments
        from `OntologyRepoLive`, `OntologyCacheLive` and `StandoffEntityInfoServiceLive`.
    - `OntologyCache` is the ontology validator as well as the cache: `refreshCache` rejects ontology graphs that
        break its consistency rules (cardinalities on a property and its subproperty, an override less restrictive
        than the inherited cardinality, undefined properties), and startup runs it with `.orDie`, so a write that
        breaks those rules keeps the API from starting. A write to an ontology graph is checked before it is
        written: `OntologyResponderV2` and `CardinalityHandler` validate each change against the cache with
        `OntologyHelpers`; any other writer runs its SPARQL update through `OntologyCache.loadFailureAfter`, which
        builds the ontologies from an in-memory copy with the update applied and refuses on a failure, as
        `LiftDescriptionPropertyService` does - enforcement: review (`REVIEW.md`, Ontology & RDF).
    - The Data Model context must not depend on HTTP delivery; ontology domain, repo and responder code must not
        import API request DTOs - enforcement: docs-only. Currently violated at 32 `slice.api.*` import lines in
        16 files (`git grep -h 'slice\.api\.' -- <main paths> | wc -l`, 2026-12-03): `OntologyResponderV2` (12
        `slice.api.v2.ontologies` request types), `CardinalityHandler`, `OntologyTriplestoreHelpers`, nine
        `repo/*Query` classes and `OntologyCacheData` (`LastModificationDate`, `LabelOrComment`),
        `OntologyTransformer` (`AssetId`), `OntologyMappingExternalIri` and `OntologySchema`
        (`slice.api.admin.Codecs`, `IriDto`).
    - Only this component reads `src/main/resources/knora-ontologies/**` and `shacl/**` - enforcement:
        docs-only. Currently violated by `store/triplestore/upgrade/RepositoryUpdater.scala`, for the paths
        in `store/triplestore/defaults/BuiltInGraphs.scala`
        (webapi-triplestore) and `slice/export/domain/ProjectMigrationImportValidator.scala` (webapi-export,
        the sole reader of the SHACL shapes); both read the classpath resources without a Scala import, so
        the coupling is invisible to import-based analysis.
    - Built-in ontology edits follow the version-bump rules and regenerate fixtures via
        `OntologyFormatsE2ESpec`; generated ontology fixtures are never hand-edited - enforcement: review
        (`REVIEW.md` section Ontology and RDF).
    - New SPARQL uses the `sparql"..."` interpolator - enforcement: review.
    - Wiring: shared inventory. New services register in `OntologyModule.scala` in both the `Provided` type
        and the `layer` composition; `OntologyResponderV2`, `OntologyTransformer`, `CardinalityHandler`,
        `IdSourceLive` and `DoapResolverLive` register in `core/LayersLive.scala` instead because they depend on
        standoff, Sipi and legacy permission layers. New repo traits ship an in-memory double under
        `src/test/.../repo/service/`.
- **Durable state**:
    - `OntologyCacheData`, held in a ZIO `Ref` inside `OntologyCacheLive`, single writer
        `OntologyCacheLive.refreshCache`, but eight external sites trigger the refresh (`Db` directly, the others
        through `refreshAfter`: `StoreRestService`, `ProjectEraseService`, `OntologyMappingRestService` four times,
        `ProjectMigrationImportService`, plus in-component `OntologyResponderV2.save`,
        `CardinalityHandler` and `LiftDescriptionPropertyService`). Guarded by
        `OntologyCache.ONTOLOGY_CACHE_LOCK_IRI` via `IriLocker`.
    - Ontology named graphs in Fuseki, multi-writer: `OntologyResponderV2`, `CardinalityHandler`,
        `OntologyMappingRestService` (webapi-api), `ProjectMigrationImportService` (webapi-export),
        `RepositoryUpdater` (webapi-triplestore, built-in graphs) and
        `ProjectEraseService` (webapi-admin, dropping project graphs).
    - The `knora-base` version string, single source `org.knora.webapi.package.KnoraBaseVersionString`, read
        by `OntologyCache` at startup and by `RepositoryUpdater`.
    - No open-import freeze state exists here; ADR-0016 keeps the open Bulk Import job in Bulk Import's own
        SQLite store.
    - `OntologyModule.Provided` re-exports `ValueRepo`, which belongs to webapi-resources, so the module is
        not a pure ontology surface. `IdSource` and `DoapResolver` live here but serve the bulk-import conversion
        in `OntologyTransformer`, which is conceptually Resources and Values.
    - Lists are split three ways: v2 response messages here, `ListsResponder` in webapi-admin, and the
        list-node SPARQL in `slice/resources/repo/*ListNode*Query.scala` in webapi-resources.
- **Fingerprint**: `78edddfc2dbe`

### webapi-resources

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/v2/responder/resourcemessages/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/v2/responder/valuemessages/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/v2/responder/KnoraResponseV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/Geolocation.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/StandoffLink.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/ResourcesResponderV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/ValuesResponderV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/ResourceUtilV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/StandoffLinkTargets.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/resources/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/resources/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/v2/responder/valuemessages/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/v2/responder/CanDoResponseV2Spec.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/responders/v2/StandoffLinkTargetsSpec.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/responders/v2/resources/**`
    - `modules/webapi/src/test/resources/org/knora/webapi/slice/resources/**`
- **Purpose**: Hosts the Resources and Values bounded context: the Resource aggregate, versioned Values, File
    Values, the resource and value read-write flows and their v2 JSON-LD message model. It also carries Data
    Model material that belongs elsewhere: list-node queries and standoff mapping queries.
- **Key entities**: `ResourcesRepo`, `ResourcesRepoLive`, `ValueRepo`, `ReadResourcesService`,
    `ReadResourcesServiceLive`, `MetadataService`, `ResourceInfoRepo`, `ResourceInfoRepoLive`,
    `ValueContentValidator`, `FileUseService`, `ResourcesResponderV2`, `ValuesResponderV2`, `CreateResourceV2Handler`,
    `ResourceUtilV2`, `ReadResourceV2`, `ValueContentV2`, `TextValueShape`, `ResourceReadyToCreate`,
    `SparqlTemplateLinkUpdate`, `IiifImageRequestUrl`, `ValueHasXmlBackfillService`, `ValueHasXmlBackfillRepo`,
    `ValueHasXmlRenderer`, `ValueHasXmlBackfillQuery`, `StandoffLinkRefCountQuery`,
    `StandoffLinkRefCountRepo`, `StandoffLinkRefCountRepoLive`, `StandoffLinkRefCountMismatch`,
    `StandoffLinkRefCountService`, `LinksToErasedResourcesService`, `RemoveLinksToResourceQuery`,
    `StandoffLink`, `StandoffLinkTargets`, `Geolocation`, `Crs`, `CanDoResponseV2`,
    `GetResourceInfoQuery`, `ResourceMetadataRules`, `FairResourcesLive`, `BatchEditService`, `BatchEdit`,
    `BatchEditOutcome`, the object-access gate in `slice/resources/access` (`ObjectAccess`, `AccessRequest`,
    `Grant`, `AccessDecision`, `ObjectLoader`, `IntegrityRules`, `LinkValueWrites`, `ReorderSlots`)
- **Public interface**: `ReadResourcesService` (12 importing files outside this component, 8 of them in
    `src/main`), `BatchEditService` (the v3 batch route's domain service; its layer is wired in `ApiV3Module`,
    since `ResourcesModule` provides no responders), `ResourcesRepo`, `ValueRepo`,
    `MetadataService`, `ResourceInfoRepo`, `ValueContentValidator`, `ResourcesResponderV2`,
    `ValuesResponderV2`, `ResourceUtilV2`, `CreateResourceV2Handler`, the `ReadResourceV2` /
    `ReadResourcesSequenceV2` / `ValueContentV2` / `CreateResourceRequestV2` message model,
    `IiifImageRequestUrl`, `Geolocation` / `Crs` (also used by `ValuesValidator`, `ConstructResponseUtilV2` and
    `OntologyTransformer`), `StandoffLink` (`fragment`, `patterns`, `valuesOptional`, also called by
    webapi-search's main-query generators), `ResourcesModule.layer`; for writes, `ObjectAccess.within` /
    `withinAsProjectAdmin` with an `AccessRequest`, answering with a `Grant[T]`, and `decideOnly`, which hands
    its check the caller's view, never a grant; the ADR-0011 contract `DescriptionValuesContract`
    (`slice/resources/contract`, implemented by `DescriptionValuesContractLive`), which surveys, converts and moves
    a property's values for lifting it to `knora-base:hasDescription`, with its in-memory double in webapi tests and
    its shared suite in testkit.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/ResourcesModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/access/ObjectAccess.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/access/Grant.scala`
    - `docs/adr/0013-authorization-policy-enforcement.md` (Addendum 1)
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/repo/service/ResourcesRepoLive.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/service/ReadResourcesServiceLive.scala`
    - Sufficiency gap: value work also needs `slice/resources/repo/service/ValueRepo.scala`,
        `messages/v2/responder/valuemessages/ValueMessagesV2.scala` and `docs/development/sparql-queries.md`;
        write paths need `responders/v2/ResourcesResponderV2.scala`, `responders/v2/ValuesResponderV2.scala`
        and `responders/v2/resources/CreateResourceV2Handler.scala`, and the endpoints that call them live in
        webapi-api. Cross-context changes also need `docs/adr/0011-cross-context-access-ports-and-adapters.md`
        and `docs/adr/0016-bulk-import-saga.md`.
- **Depends on**: webapi-common, webapi-admin, webapi-ontology, webapi-standoff, webapi-search,
    webapi-triplestore, webapi-sipi-client, webapi-app (`config.AppConfig` and `config.KnoraApi` only), webapi-api
    (inverted and cyclic), webapi-fair (`FairResourcesLive` implements the `FairResources` port), sparql-builder
    (45 files: 42 under `slice/resources/repo`, plus `ReorderSlots`, `MetadataService` and
    `DescriptionValuesContractLive`),
    ingest (no import: `ResourceMetadataRules.originalFileUrl` hardcodes the `/ingest/` original-file URL),
    webapi-infrastructure (test only: `CacheManager` in `ReadResourcesServiceLiveSpec`), build-toolchain.
- **Used by**: webapi-api, webapi-app, webapi-search, webapi-standoff, webapi-ontology, webapi-export,
    webapi-admin, webapi-common (`ConstructResponseUtilV2` imports `IiifImageRequestUrl`; `ValuesValidator` and
    `ConstructResponseUtilV2` use `Geolocation`), testkit, test-it,
    test-e2e, bulk-import (planned, ADR-0016) (the exempt write operation of its contract, ADR-0016 decision 6).
    webapi-fair reads resources at runtime through the `FairResources` port and imports nothing from here.
- **Boundary rules**:
    - Every v2 resource and value write runs inside `ObjectAccess.within` (resource erase:
        `withinAsProjectAdmin`; `candelete`: `decideOnly`, no lock, no grant) and takes what it writes from
        the `Grant`'s target; validation that reads object data runs inside the closure, and rules over values
        hidden from the caller run through `Grant.verify` - enforcement: structure for grant issuance
        (`private[access]` constructors), static-analysis for the package's location and for elevated reads
        (`//tools/lint:check_authz` rules 5 and 4, `tools/lint/elevated_read_allowlist.txt`), review for the
        rest (`REVIEW.md`, `docs/development/code-conventions.md`). The responders keep their public request
        signatures and call the gate themselves; their write bodies are private functions taking the grant.
        Exceptions recorded in ADR-0013 Addendum 1's "Not yet in code": `CreateResourceV2Handler` uses the grant
        only for its first checks and then reads the caller and project from the request, and the in-use answer of
        resource delete and `candelete` lists every referencing resource IRI.
    - `DescriptionValuesContractLive` reaches `KnoraProjectService` (webapi-admin) directly. It is a ratchet item
        until a Projects contract exists - enforcement: review.
    - Planned exception to the gate ([ADR-0016](docs/adr/0016-bulk-import-saga.md) decision 6): this context's
        contract gains one operation that writes already validated resources without the per-write cardinality
        and link-target checks. Only Bulk Import's service identity (ADR-0014) may call it, and only with the id
        of a job whose payload passed whole-payload validation. Its interface and job-id check are open -
        enforcement: structure (the operation's authorization), not yet in code.
    - Every v2 write that stores a file value runs inside `FileUseService.withSoleUse`, which locks the internal
        filename and refuses a file of another resource, or a new filename that is not the one ingest reports;
        Bulk Import checks the same for its whole payload (`ImportedFileUse`, `OntologyTransformer`), and project
        migration is exempt - enforcement: static-analysis (`FileUseServiceSpec`, `ImportedFileUseSpec`,
        `FileOfOneResourceE2ESpec`, `ProjectDataImportFilesE2ESpec`), review for a new write path.
    - Every write path that computes standoff link targets lifts the served-value failure of
        `TextValueContentV2.standoffLinkTagTargetResourceIris` through `StandoffLinkTargets` before any update -
        enforcement: review (banned-constructs row on `ServeStoredXml`) and static-analysis
        (`StandoffLinkTargetsSpec`).
    - The access package depends on `responders.IriLocker` and `responders.v2.SearchResponderV2` (Gravsearch
        for the property-scoped load) and reaches into webapi-search's repo
        (`GetResourceWithSpecifiedPropertiesGravsearchQuery` in `ObjectLoader`) - enforcement: docs-only. No
        layer cycle: `SearchResponderV2` depends on no write responder. ADR-0011 worked example 2 moves Gravsearch
        query generation behind this context's contract, which turns this edge around.
    - `FairResourcesLive` (`slice/resources/service`) implements the `FairResources` port declared by
        webapi-fair and is wired only in `core/LayersLive.scala`. It is an existing consumer-defined port with a
        provider-side adapter, kept under ADR-0011's ratchet (decision 9) until webapi-fair calls this context's
        contract through its own gateway; no new port of this kind is added. `ResourceMetadataRules`
        (`slice/resources/domain`) holds the pure file-value selection and type-of-data rules shared by
        `FairResourcesLive` and webapi-export's `ExportService` - enforcement: review.
    - A new cross-context read or write of this context's data is an operation in its provider contract,
        `slice/resources/contract`, with a `<Contract>InMemory` double and a contract suite, as
        `DescriptionValuesContract` is (the template for the four homes of a contract: the contract in
        `slice/<provider>/contract`, `<Contract>Live` in `slice/<provider>/service`, the suite and fixture in
        `//modules/testkit:contract_suites`, `<Contract>InMemory` and its spec in webapi test scope, the Live spec in test-it),
        called from the consumer's own `slice/<consumer>/gateways` as `<Gateway>Live`
        ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md) decisions 2, 3 and 9) -
        enforcement: review (`REVIEW.md`, cross-context checkbox). Until then outside callers use
        `ReadResourcesService`, `ResourcesRepo`, `ValueRepo`, `MetadataService` and `ResourceInfoRepo`, not the
        query classes under `slice/resources/repo` - enforcement: docs-only. Existing violations stay under the
        ratchet: `ListsResponder` (11 list-node queries), `StandoffResponderV2` and
        `StandoffMappingService` (`GetMappingQuery`, `CreateNewMappingQuery`, `MappingElement`),
        `SearchResponderV2` (`GetResourcesByClassInProjectPrequery`, `SearchResultResourcesQuery`) and
        `OntologyModule` (wires `ValueRepo.layer`).
    - `slice/resources/repo` holds only Resource and Value queries; list-node and standoff-mapping queries
        belong to the Data Model context - enforcement: docs-only. Currently violated by
        `CreateListNodeQuery`, `DeleteNodeQuery`, `UpdateListInfoQuery`, `UpdateNodePositionQuery`, `SiblingPositions`,
        `GetListNodeQuery` (also used in-component by `ResourceUtilV2`),
        `GetListNodeWithChildrenQuery`, `GetParentNodeQuery`,
        `IsListInUseQuery`, `ListNodeExistsQuery`, `AskListNameInProjectExistsQuery`,
        `DeleteListNodeCommentsQuery`, `GetMappingQuery` and `CreateNewMappingQuery`.
    - This context does not reach into another slice's `repo/` package - enforcement: docs-only. Currently
        violated by `ResourcesResponderV2` (`slice.search.repo.GetIncomingImageLinksGravsearchQuery`) and
        `ObjectLoader` (`slice.search.repo.GetResourceWithSpecifiedPropertiesGravsearchQuery`).
    - Domain services do not depend on HTTP-delivery DTOs - enforcement: docs-only. Currently violated by
        `MetadataService` importing `slice.api.v2.metadata.ResourceMetadataDto` and `ReadResourcesServiceLive`
        importing `slice.api.v2.VersionDate`; the message model, `CreateResourceV2Handler` and six repo
        queries import `slice.api.admin.model.Project`. webapi-api imports back
        into this component, so the edge is cyclic.
    - No `unsafeFrom` and no `.die` on IRI conversion in responders or RestServices - enforcement: review
        (`REVIEW.md` and `CONVENTIONS.md`, both under "IRI handling").
    - New SPARQL is written with the `sparql"..."` interpolator, never string concatenation - enforcement:
        review.
    - Wiring: shared inventory. `ResourcesModule.layer` registers only `MetadataService`,
        `ResourceInfoRepoLive` and `ValueContentValidator`; `ResourcesRepoLive.layer`,
        `ReadResourcesServiceLive.layer`, `ResourceUtilV2.layer`, `ResourcesResponderV2.layer`,
        `ValuesResponderV2.layer`, `CreateResourceV2Handler.layer`, `ValueHasXmlBackfillRepoLive.layer`,
        `ValueHasXmlBackfillService.layer`, `ValueHasXmlRendererLive.layer`,
        `StandoffLinkRefCountRepoLive.layer`, `StandoffLinkRefCountService.layer`,
        `LinksToErasedResourcesService.layer`, `ObjectAccess.layer`, `ObjectLoader.layer` and `FairResourcesLive.layer` are listed individually in `core/LayersLive.scala`.
- **Durable state**:
    - The project data named graph in Fuseki holding resource and value triples, multi-writer with no single
        owner. Inside: `ResourcesRepoLive.createNewResource`, `ValueRepo` (`createValue`, `updateValue`,
        `eraseValue`, `eraseValueDirectLink`, `reorderValues`, `updateValuePermissions`), `ResourcesResponderV2` via
        `ChangeResourceMetadataQuery`, `ChangeResourceAuthorshipQuery`, `DeleteResourceQuery` and
        `EraseResourceQuery`, `LinksToErasedResourcesService` via `RemoveLinksToResourceQuery`, and `ValuesResponderV2` via `CreateLinkQuery`, `DeleteLinkQuery`,
        `DeleteValueQuery`, `ChangeLinkTargetQuery` and `ChangeLinkMetadataQuery`. Outside:
        `ListsResponder`, `StandoffResponderV2`, `ProjectDataImportService.uploadNQuads` and
        `ProjectMigrationImportService` (whole-graph upload, ADR-0011 decision 10) (webapi-export),
        `TopLeftCorrectionAction` and `ReplaceUserIriInProjectAction` (webapi-admin). ADR-0011 decision 1 makes this
        context the graph's sole owner; the outside writers are ratchet items, and ADR-0016 moves the v3 import
        onto the planned exempt write path.
    - `knora-base:valueHasXml` has three writers: the value and resource write paths (`InsertValueQueryBuilder`,
        `CreateResourceV2Handler`) and the backfill INSERT (`ValueHasXmlBackfillQuery.insertXml`), which render
        through `TextValueContentV2.computedValueHasXml`, and the v3 bulk import
        (`OntologyTransformer.convertRichtextValue`, webapi-ontology), which calls the same
        `StandoffTagUtilV2.convertStandoffTagV2ToXML` directly. Guards: `ValueHasXmlOnValueWriteE2ESpec`,
        `ValueHasXmlOnResourceCreateE2ESpec`, `MaintenanceBackfillValueHasXmlE2ESpec`, `BulkImportParityE2ESpec`
        and `ValueHasXmlFiveAttributeTagE2ESpec` (test-e2e), over the helpers in `ValueHasXmlTestSupport`, and
        `StandoffRendererGoldenSpec` (webapi-standoff unit test), which pins the renderer output. Invariant: the
        output of `convertStandoffTagV2ToXML` is persisted as `valueHasXml`, so an output change needs a re-render
        of the stored literals. Its read-side consumers are `StandoffLink`, whose `FILTER NOT EXISTS` skips the
        standoff of values that have stored XML (`StandoffSelection.OnlyWithoutStoredXml`);
        `ConstructResponseUtilV2.makeTextValueContentV2`, which fills `TextValueContentV2.storedXml` in serve
        mode; and `TextValueContentV2.toJsonLDValue`, where the stored XML takes precedence over XML rebuilt from
        standoff.
    - `knora-base:valueHasRefCount` of standoff link values has three writers: the value write path
        (`InsertValueQueryBuilder`, `DeleteValueQuery`), the resource create path (`ResourcesRepoLive`) and the
        v3 bulk import (`OntologyTransformer`, webapi-ontology). The explicit-link queries (`CreateLinkQuery`,
        `DeleteLinkQuery`, `ChangeLinkTargetQuery`, `ChangeLinkMetadataQuery`) write the count of ordinary link
        values only. For text values, `TextValueContentV2.isServedFromStore` owns the link-target computation:
        the accessors `standoffLinkTagIriAttributes` and `standoffLinkTagTargetResourceIris` fail for a served
        value.
    - Invariant of links to an erased resource: erasing a resource removes the links to it that are left in other
        resources, with all their versions (`EraseResourceQuery`). The action `remove-links-to-erased-resources`
        (`LinksToErasedResourcesService`) does the same for resources erased earlier; both use
        `RemoveLinksToResourceQuery`. `DirectLinkPatterns` finds the direct link of a link value, by its
        `rdf:predicate` or by the property that holds it, here and in `ValueRepo.eraseValueDirectLink`. Links in texts and region previews stay. Guards: `EraseResourceLinksE2ESpec`,
        `MaintenanceRemoveLinksToErasedResourcesE2ESpec`, `LinksToErasedResourcesServiceSpec`.
    - Invariant of the standoff link reference count: the count equals the number of current, not deleted text
        values of the source with at least one standoff link tag to the target; the direct `hasStandoffLinkTo`
        exists exactly when that number is above zero; a link value deleted at zero is consistent.
    - Guards of the standoff link reference count: `StandoffLinkRefCountQuery` (the arbiter, a read-only check),
        `StandoffLinkTargets` (`responders/v2`, lifts the served-value failure of the link-target accessors for the
        write paths), `StandoffLinkRefCountService` (the action `check-standoff-link-ref-counts`
        (`startCheck`/`check`), one run per instance at a time), `StandoffLinkRefCountQuerySemanticsSpec`
        (test-it), `MaintenanceCheckStandoffLinkRefCountsE2ESpec`, `StandoffLinkRefCountScenariosE2ESpec` and
        `refCountsConsistent` in `ValueHasXmlTestSupport` (test-e2e).
    - The in-JVM per-IRI write lock `IriLocker.runWithIriLock`, owned by webapi-common, keyed on resource
        IRIs here and on list, permission, ontology and mapping IRIs elsewhere. Here it is taken by `ObjectAccess`
        for every write on an existing resource, and by `CreateResourceV2Handler` on the new resource's IRI.
        Single-JVM only, noted in the comment in `ValuesResponderV2` where the value write runs under it.
    - Golden SPARQL dumps under `modules/webapi/src/test/resources/org/knora/webapi/slice/resources/repo/**`
        (59 files), single writer: the query specs that regenerate them.
    - v2 resource and value writes have one chokepoint, `ObjectAccess`: it loads as `SystemUser` through
        `ObjectLoader`, decides visibility and the level in `AccessDecision`, and hands the write a `Grant`.
        Read enforcement is still split: read permissions are applied late, in `ConstructResponseUtilV2`
        (webapi-common) and the `PermissionUtilADM.getUserPermissionADM` calls of the read paths.
    - `GetStandoffTagByUUIDQuery` lives in test source under `modules/test-it` but sits in this component's
        production package namespace. `StandoffLinkAlgebraSpec` and `GeolocationSpec`, the unit tests of
        `StandoffLink` and `Geolocation`, sit under webapi-common's test globs.
- **Fingerprint**: `107a7aa43647`

### webapi-standoff

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/standoff/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/util/standoff/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/v2/responder/standoffmessages/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/StandoffResponderV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/XmlPatterns.scala`
    - `modules/webapi/src/main/resources/TEIMapping.xml`
    - `modules/webapi/src/main/resources/standoffToTEI.xsl`
    - `modules/webapi/src/main/resources/mappingXMLToStandoff.xsd`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/standoff/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/util/standoff/**`
    - `modules/webapi/src/test/resources/org/knora/webapi/messages/util/standoff/**`
- **Purpose**: Two faces under one component. Mapping definitions parse, persist and validate the XML to
    standoff mapping documents (Data Model, standoff definitions). Standoff tag machinery provides the
    `StandoffTagV2` and `StandoffTagAttributeV2` model and the XML to standoff conversion used when reading
    and writing rich-text values (Resources and Values, standoff markup). `StandoffTagUtilV2` is the seam: it
    depends on `StandoffEntityInfoService` in webapi-ontology but is consumed by resources, search and export.
- **Key entities**: `StandoffMappingService`, `StandoffMappingServiceLive`, `StandoffResponderV2`,
    `StandoffTagUtilV2`, `StandoffTagUtilV2Live`, `XMLToStandoffUtil`, `StandoffStringUtil`, `XMLUtil`,
    `StandoffLinkUri`, `GetXslTransformationMetadataQuery`, `MappingXMLtoStandoff`, `XMLTag`,
    `XMLTagToStandoffClass`, `StandoffTagV2`, `StandoffTagAttributeV2`, `StandoffDataTypeClasses`,
    `StandoffProperties`, `CreateMappingResponseV2`, `GetMappingResponseV2`
- **Public interface**: `StandoffMappingService` (`getMappingV2`, `getXSLTransformation`,
    `getStandoffEntitiesFromMappingV2`; companion `transformMappingElementsToMappingXMLtoStandoff`);
    `StandoffResponderV2.createMappingV2`; `StandoffTagUtilV2`
    (`createStandoffTagsV2FromConstructResults` for typed CONSTRUCT literals,
    `createStandoffTagsV2FromSelectResults` for lexical node maps) and its companion's
    `convertXMLtoStandoffTagV2`, `convertStandoffTagV2ToXML` (the renderer whose output is persisted as
    `knora-base:valueHasXml`) and `canonicalize` (the v2 canonicalize endpoint); `XMLToStandoffUtil`;
    `StandoffStringUtil` (`getResourceIrisFromStandoffLinkTags`, `makeRandomStandoffTagIri`,
    `validateStandoffLinkResourceReference`); `XMLUtil.applyXSLTransformation`; the message model in
    `StandoffMessagesV2.scala`; `XmlPatterns.nCNameRegex` and `XmlPatterns.nCNamePattern`.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/standoff/service/StandoffMappingService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/StandoffResponderV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/util/standoff/StandoffTagUtilV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/v2/responder/standoffmessages/StandoffMessagesV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/repo/CreateNewMappingQuery.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - `modules/webapi/src/main/resources/mappingXMLToStandoff.xsd`
- **Depends on**: webapi-ontology (`StandoffEntityInfoService`), webapi-resources (reach-in:
    `GetMappingQuery`, `CreateNewMappingQuery`, `MappingElement`, `MappingXMLAttribute`,
    `MappingStandoffDatatypeClass` live under `slice/resources/repo`), webapi-admin (`KnoraProjectService`,
    `ProjectService` for named-graph resolution), webapi-infrastructure (`CacheManager.onClearAll`),
    webapi-triplestore, webapi-sipi-client (`SipiService.getTextFileRequest`), webapi-common, webapi-app
    (`AppConfig`), sparql-builder (`GetXslTransformationMetadataQuery`), build-toolchain.
- **Used by**: webapi-resources (`ResourceMessagesV2`, `ValueMessagesV2`, `ReadResourcesServiceLive`,
    `CreateResourceV2Handler`, `InsertValueQueryBuilder`, `ValueHasXmlRenderer`),
    webapi-common (`ConstructResponseUtilV2` calls `StandoffTagUtilV2`; `ConstructResponseRdfData`,
    `ApiComplexV2JsonLdRequestParser`, `StringFormatter` via `XmlPatterns`), webapi-ontology
    (`OntologyTransformer`, `OntologyHelpers`, `OntologyMessagesV2`), webapi-search (`SearchResponderV2Module`),
    webapi-export (`ExportService`), webapi-api (`StandoffRestService`, `StandoffServerEndpoints`), webapi-app,
    testkit (target-level only: it wraps `//modules/webapi:webapi`; no source import), test-it, test-e2e.
- **Boundary rules**:
    - Mapping persistence goes through `StandoffMappingService` and `StandoffResponderV2`, not ad-hoc
        queries. The component itself reaches into `slice.resources.repo.{GetMappingQuery,CreateNewMappingQuery}`
        rather than resources owning a mapping-write API; no in-code comment justifies this reach-in. Under
        ADR-0011 it is a ratchet item (decision 9) that migrates to the owner's contract and a gateway in
        this component - enforcement: docs-only.
    - `GetXslTransformationMetadataQuery` reads an `XSLTransformation` resource's file value straight from
        the project data graph, which Resources & Values owns (ADR-0011 decision 1). Its in-code comment
        records why: a `ReadResourcesService` round-trip "would form a layer cycle through
        `ConstructResponseUtilV2`". It is a ratchet item until Resources & Values publishes a contract -
        enforcement: docs-only.
    - Callers of `StandoffTagUtilV2.createStandoffTagsV2FromConstructResults` or
        `createStandoffTagsV2FromSelectResults` pass all standoff nodes of one text value per call, never a
        page of nodes or a batch of values: an internal reference resolves its target within that map -
        enforcement: review.
    - The output of `StandoffTagUtilV2.convertStandoffTagV2ToXML` is persisted as `knora-base:valueHasXml`
        by webapi-resources and the v3 bulk import, so a change to it needs a re-render of the stored literals -
        enforcement: static-analysis (`StandoffRendererGoldenSpec` golden) and review.
    - Do not confuse this with `slice.ontology.repo.AddMappingQuery`, the v3 ontology external-IRI mapping:
        same word, unrelated durable state, owned by webapi-ontology - enforcement: docs-only.
    - HTTP entry points for standoff live in webapi-api; this component owns no routes - enforcement:
        docs-only.
    - Wiring: shared inventory. New standoff layers are registered by hand in `core/LayersLive.scala`
        (`StandoffMappingServiceLive.layer`, `StandoffResponderV2.layer`, `StandoffTagUtilV2Live.layer`); the
        HTTP surface is registered in `ApiV2ServerEndpoints.scala` and `ApiV2Module.scala`.
- **Durable state**:
    - `knora-base:XMLToStandoffMapping` resources plus `MappingElement` and `MappingXMLAttribute` triples in
        the project's data named graph, single writer `CreateNewMappingQuery.build`, called only from
        `StandoffResponderV2.createMappingV2`, under `IriLocker.runWithIriLock` keyed `<projectIri>/mappings`.
    - The in-memory `xsltCache` (XSL transformation text keyed by Sipi URL) and `mappingCache`
        (`MappingXMLtoStandoff` keyed by mapping IRI), zio-cache caches built by
        `StandoffMappingServiceLive.makeCache`. Single writer each: the cache's own lookup, which keeps a success
        and drops a failure; `CacheManager.clearAll()` empties both through `onClearAll`.
    - Standoff markup itself is written by webapi-resources' value-insert queries; this component only
        supplies the conversion and validation logic.
    - `StandoffProperties` and `StandoffDataTypeClasses` hardcode the system and data-type standoff property
        and class IRIs used to tell built-in from user-defined standoff entities during validation.
    - Golden renderer output `StandoffRendererGoldenSpec__renderedXml.txt`, single writer:
        `StandoffRendererGoldenSpec`.
- **Fingerprint**: `db3124cb92b9`

### webapi-search

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/search/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/util/search/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/SearchResponderV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/SearchResponderV2Module.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/SearchQueries.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/util/ApacheLuceneSupport.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/search/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/util/search/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/util/search/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/util/ApacheLuceneSupportSpec.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/responders/v2/SearchQueriesSpec.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/responders/v2/GravsearchTemplateValidationSpec.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/responders/v2/SearchResponderV2LiveSpec.scala`
    - `modules/webapi/src/test/resources/org/knora/webapi/slice/search/**`
    - `modules/webapi/src/test/resources/org/knora/webapi/responders/v2/**`
- **Purpose**: Hosts the Search bounded context: Gravsearch parsing, type inspection, prequery and main-query
    generation and SPARQL transformation, full-text and label search, and result assembly into
    `ReadResourcesSequenceV2`. It also straddles Resources and Values, owning three Gravsearch query builders
    the resource and value responders call, and talks to `TriplestoreService` directly rather than through a
    repo of its own.
- **Key entities**: `SearchResponderV2`, `SearchResponderV2Live`, `SearchResponderV2Module`,
    `GravsearchParser`, `QueryIri`, `SparqlIri`, `GravsearchQueryChecker`, `GravsearchTypeInspectionRunner`,
    `InferringGravsearchTypeInspector`, `GravsearchToPrequeryTransformer`,
    `GravsearchToCountPrequeryTransformer`, `GravsearchQueryOptimisation`, `GravsearchMainQueryGenerator`,
    `MainQueryResultProcessor`, `QueryTraverser`, `PrequeryPatternOrdering`, `ConstructTransformer`,
    `SelectTransformer`, `WhereTransformer`, `OntologyInferencer`, `InferenceOptimizationService`,
    `FulltextBreadthGuard`, `FulltextSearchTerms`, `SearchFulltextQuery`,
    `DataGraphs`, `LuceneScope`, `LuceneScopeInference`, `MatchFulltextLookup`, `GraphPattern`, `SearchQueries`,
    `ApacheLuceneSupport`, `LuceneQueryString`, `SearchTimeoutException`, `ResourceCountV2`, and the port
    `ProjectDataGraphs` (test double `ProjectDataGraphsInMemory`)
- **Public interface**: the `SearchResponderV2` trait (`gravsearchV2`, `gravsearchCountV2`,
    `fulltextSearchV2`, `fulltextSearchCountV2`, `searchResourcesByLabelV2`,
    `searchResourcesByLabelCountV2`, `searchIncomingLinksV2`, `searchIncomingRegionsV2`,
    `searchStillImageRepresentationsV2`, `searchStillImageRepresentationsCountV2`);
    `SearchResponderV2Module.layer` / `.Dependencies` / `.Provided`; `SearchResponderV2.QueryResultType`;
    `ResourceCountV2`; `SearchTimeoutException`; `GravsearchParser.parseQuery` and the `ConstructQuery` /
    `SelectQuery` AST in `messages.util.search`; the `ProjectDataGraphs` port trait (`slice/search/ports`),
    which webapi-admin implements.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/SearchResponderV2Module.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/SearchResponderV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/util/search/QueryTraverser.scala`
    - `GravsearchToPrequeryTransformer.scala`, under
        `modules/webapi/src/main/scala/org/knora/webapi/messages/util/search/gravsearch/prequery/`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/v2/search/SearchRestService.scala`
    - `docs/05-internals/design/api-v2/gravsearch.md`
    - `docs/observability/instrumentation-recipe.md`
    - Sufficiency gap: type inspection (`GravsearchTypeInspectionRunner`,
        `InferringGravsearchTypeInspector`), main-query assembly (`GravsearchMainQueryGenerator`,
        `MainQueryResultProcessor`), the SPARQL conventions in `CONVENTIONS.md` and
        `docs/development/sparql-queries.md`, and the target shape for cross-context access in
        `docs/adr/0011-cross-context-access-ports-and-adapters.md` are load-bearing but do not fit in seven files.
- **Depends on**: webapi-common (`StringFormatter`, `SmartIri`, `ConstructResponseUtilV2`,
    `ConstructResponseRdfData`, `KnoraIris`, `dsp.errors.*`), webapi-ontology
    (`OntologyRepo`, `OntologyCacheHelpers`, `OntologyCache`, `ApiEntityService`, `DefinitionIriConverter`,
    `ReadClassInfoV2`, `ReadPropertyInfoV2`),
    webapi-resources (`GetResourcesByClassInProjectPrequery`, `SearchResultResourcesQuery`,
    `resourcemessages`, `StandoffLink` in three query generators), webapi-admin (`ProjectService`, `User`, `ProjectIri`,
    `Shortcode`), webapi-standoff (`StandoffTagUtilV2`), webapi-triplestore, webapi-infrastructure (`SanitizedSpan`),
    webapi-app (`AppConfig`), sparql-builder (`sparql"..."` in `SearchQueries`, `SearchFulltextQuery`, `DataGraphs` and the two
    `Get*GravsearchQuery` objects),
    fuseki (remote-owned: its GRAPH-scoped `text:query` lookups rely on the Lucene `entMap` layout, ADR-0012),
    build-toolchain.
- **Used by**: webapi-api (`SearchRestService`, `SearchEndpoints`, `ResourcesRestService`,
    `ResourcesServerEndpoints`, `ApiV2Module`, `OpenApiSpecGenerator`), webapi-resources (`ResourcesResponderV2`,
    `ObjectLoader`, and `StandoffLink`, which builds its filter from the `messages.util.search` AST), webapi-admin
    (`ProjectDataGraphsLive` implements the `ProjectDataGraphs` port), webapi-app, observability (remote-owned:
    the Gravsearch dashboard reads the `gravsearch` span's spanmetrics), testkit, test-it, test-e2e.
- **Boundary rules**:
    - Outside callers reach search through the `SearchResponderV2` trait and `SearchResponderV2Module.layer`,
        never through `SearchResponderV2Live` or the transformer and type-inspector classes - enforcement:
        review.
    - `slice/search/repo/**` query builders are search internals - enforcement: docs-only. Currently violated
        by `responders/v2/ResourcesResponderV2.scala` (`GetIncomingImageLinksGravsearchQuery`),
        `slice/resources/access/ObjectLoader.scala`, `test-e2e`'s `ValuesEndpointsE2ESpec` and `test-it`'s
        `ValuesResponderV2Spec` (`GetResourceWithSpecifiedPropertiesGravsearchQuery`).
    - Search consumes webapi-ontology through its domain services, not its repo layer; the ADR-0011 target is
        Data Model's `contract`, reached from a Search gateway - enforcement: docs-only. Currently violated by
        `SearchResponderV2Module`, `InferenceOptimizationService`, `InferringGravsearchTypeInspector` and
        `OntologyInferencer` importing
        `slice.ontology.repo.service.OntologyCache`, and by `OntologyInferencer` importing
        `slice.ontology.repo.model.OntologyCacheData`.
    - Search consumes webapi-resources through its public surface, not its repo layer - enforcement:
        docs-only. Currently violated by `SearchResponderV2` importing
        `slice.resources.repo.GetResourcesByClassInProjectPrequery` and `SearchResultResourcesQuery`. Planned
        (ADR-0011 worked example 2, not yet in code): prequery and main-query generation, the SPARQL
        transformers, `OntologyInferencer`, `MainQueryResultProcessor` and the Lucene queries move behind a
        search operation in Resources & Values' `contract`, which Search reaches through its own `ResourceSearch`
        gateway; Search keeps the Gravsearch language, type inspection, paging, guards, timeouts, tracing and the
        HTTP endpoints.
    - `core/LayersLive.scala` should depend on `SearchResponderV2Module.Provided`, not on individual
        internals - enforcement: docs-only. Currently violated by its direct import of
        `messages.util.search.gravsearch.transformers.OntologyInferencer`.
    - Every Gravsearch stage opens an INTERNAL span via `stageSpan`; a client rejection (`BadRequestException`)
        leaves status `UNSET` with `gravsearch.exit_reason = bad_request`, any other failure gets the sanitized
        `ERROR` - enforcement: review (`docs/observability/instrumentation-recipe.md`) and static-analysis
        (`SearchResponderV2StageSpanSpec`).
    - Query-builder output is pinned by `GoldenTest` snapshots (`SearchQueriesSpec`,
        `SearchFulltextQuerySpec`, `GetResourceWithSpecifiedPropertiesGravsearchQuerySpec`,
        `GetIncomingImageLinksGravsearchQuerySpec`); a change to emitted SPARQL shows up as a golden diff -
        enforcement: review (`REVIEW.md` section SPARQL).
    - `PrequeryPatternOrdering`, applied at the single seam `QueryTraverser.transformSelectToSelect`, is the
        only pass that orders prequery WHERE-block patterns - enforcement: review.
    - A `GraphPattern` (the GRAPH-wrapped Lucene statement) is an opaque leaf ranked as the statement it wraps;
        the T1 check must also find it inside the `GroupPattern` → `SubSelectPattern` nesting of the scoped
        `matchFulltext` expansion - enforcement: static-analysis (`PrequeryPatternOrderingSpec`).
    - A `UNION` whose every branch holds a Lucene unit ranks as one T1 unit, unless it shares a variable with an
        `OPTIONAL` or `MINUS` of its group that no statement unit binds; it then binds only what every branch
        binds outside `OPTIONAL`, `MINUS`, `FILTER` and `VALUES`. `OPTIONAL` and `MINUS` are never promoted -
        enforcement: static-analysis (`PrequeryPatternOrderingSpec`, the `matchTextUnionLimitedToProject`
        prequery golden).
    - The Lucene scope is a `DataGraphs` (non-empty, distinct, sorted by IRI); several graphs render as a `UNION`
        of one `GRAPH` block per graph. `DataGraphs.scope` (sparql-builder queries) and `GraphPattern` (the
        Gravsearch AST) must render the same shape - enforcement: static-analysis (`DataGraphsSpec`).
    - The scope is decided in one rule, `LuceneScopeInference`: `infer` reads the main resource's classes from the
        WHERE clause and `combine` intersects the result with `limitToProject`; more than `maxInferredGraphs` (5)
        graphs fall back to unscoped. Gravsearch reaches it through `SearchResponderV2Live.deriveLuceneScope`,
        `/v2/search` and `/v2/searchbylabel` (`limitToResourceClass`) through `withSearchScope` - enforcement:
        static-analysis (`LuceneScopeInferenceSpec`, one case per rule) and test (`LuceneScopeEquivalenceSpec`:
        scoped and unscoped results agree).
    - The inferred scope relies on a resource of a project's class lying in that project's data graph; the v2
        create path enforces it (`CreateResourceV2Handler.ensureClassBelongsToProjectOntology`) and
        `LuceneScopeFixtureInvariantSpec` checks the test fixtures - enforcement: review for any other write path.
    - Type inspection rejects an `rdf:type` object that is not a class of this server, a Gravsearch type or a base
        class of a cached class (`InferringGravsearchTypeInspector.checkOtherClassIris`, a 400) - enforcement:
        static-analysis (`GravsearchTypeInspectionRunnerSpec`).
    - Search reaches a project's data graph only through the `ProjectDataGraphs` port; it never derives one
        through `ProjectService` or `KnoraProjectService` - enforcement: review. The port is a consumer-defined
        port with a provider-side adapter (`ProjectDataGraphsLive` in webapi-admin); it stays under the ADR-0011
        decision 9 ratchet until Search migrates to a gateway (`slice/search/gateways`, `<Gateway>Live` calling
        the Projects `contract`).
    - Only the `text:query` statement goes into `GRAPH`, and in Gravsearch only for lookups anchored on the main
        resource ([ADR-0012](docs/adr/0012-graph-scoped-lucene-text-lookups.md)) - enforcement: review (the
        scoped and inferred-scope prequery goldens, `SearchFulltextQuerySpec`, `SearchQueriesSpec`,
        `LuceneScopeSpec` and `LuceneScopeInferenceSpec` show a change). This GRAPH-naming SPARQL is a temporary
        ADR-0011 ratchet exception that moves into Resources & Values with the Lucene queries, behind the
        `ResourceSearch` gateway.
    - A Gravsearch prequery reaches the triplestore only through `SearchResponderV2Live.executePrequery`, which
        runs a `matchFulltext` prequery behind `FulltextBreadthGuard` - enforcement: static-analysis, textual
        (`//tools/lint:gravsearch_prequery_seam`, part of `just check`; a prequery path in a file that builds no
        transformer is review). The probe uses the lookup's own scope - enforcement: static-analysis
        (`GravsearchFulltextBreadthGuardSpec`). The same seam answers an empty scope with no rows and no
        triplestore query, after the prequery is generated (so input checks still answer 400), and records
        `gravsearch.lucene_scope.source` / `.graph_count` on the root span - enforcement: test
        (`SearchResponderV2LiveSpec`, `SearchResponderV2GravsearchSpanE2ESpec`).
    - Prequery output is pinned end to end by `GravsearchToPrequeryTransformerE2ESpec` and
        `GravsearchToCountPrequeryTransformerE2ESpec` (both in `modules/test-it`), which snapshot the rendered
        prequery SPARQL after the inference pass, so a change to prequery generation, pattern order or
        inference variable naming shows up as a golden diff - enforcement: review (`REVIEW.md` section
        SPARQL).
    - New queries use the `sparql"..."` interpolator - enforcement: review.
    - A search timeout handler (in `SearchResponderV2` and `SearchRestService`) matches
        `FusekiAvailability.SlowQuery`, never `TriplestoreTimeoutException` itself: a connect timeout is a lost
        triplestore and must reach the shared `503` with `Retry-After`, not the search-timeout `503` - enforcement:
        review (`ServiceUnavailableSpec`, `SearchRestServiceSpec`).
    - Wiring: shared inventory. A new search service is added to `SearchResponderV2Module.layer` and, if
        externally visible, to `.Provided`; that layer is listed in `core/LayersLive.scala` and the HTTP
        surface in `slice/api/v2/ApiV2Module.scala`. A new cross-context need is a gateway declared and
        implemented (`<Gateway>Live`) in `slice/search/gateways` against the provider's `contract`; its
        implementation goes into `SearchResponderV2Module.layer` and `core/LayersLive.scala` wires the provider's
        contract implementation, with no adapter logic (ADR-0011 decisions 3 and 5). The existing port is
        wired the old way: `ProjectDataGraphs` in `SearchResponderV2Module.Dependencies`, its adapter
        `ProjectDataGraphsLive` in `core/LayersLive.scala`.
- **Durable state**: none written. Search is read-only over Fuseki named graphs, issuing only `Select` and
    `Construct`. In memory, all owned by `FulltextBreadthGuard` and written only by its cache lookup (built in
    `FulltextBreadthGuard.make`): the `zio.cache.Cache` of breadth verdicts keyed by the probe SPARQL
    (`BreadthKey`; a count kept for `cache-ttl`, a failed probe for `failure-ttl`), and the `OverCapMemo` of
    over-cap keys that refuses a known-broad term before its query or probe starts. Probe fibers run in the
    guard's layer scope, not the request's: they outlive a request whose `verdict-wait` ran out and are
    interrupted only when that scope closes. `OntologyCache` is read-only here; its writer is webapi-ontology.
    - The component spans three package roots (`slice/search`, `messages/util/search`, `responders/v2`) with
        no package-level boundary between them.
    - `SearchResponderV2` is about 1800 lines and owns both the Gravsearch pipeline orchestration and its
        tracing; stage-span names are asserted by `SearchResponderV2StageSpanSpec` and
        `SearchResponderV2GravsearchSpanE2ESpec` in test-it.
- **Fingerprint**: `51926a718eb8`

### webapi-export

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/export/**`
    - `modules/webapi/src/test/resources/org/knora/webapi/slice/export/**`
- **Purpose**: Hosts the Project Migration bounded context: whole-project export to a BagIt zip, migration
    import of such a zip, and JSON-LD data-graph import, each an asynchronous task with filesystem-persisted
    state. It also straddles Resources and Values and Assets through the v3 resource CSV and OAI exporter,
    and reads Identity and Access plus Permission policy data straight out of the admin graphs.
- **Key entities**: `ProjectMigrationExportService`, `ProjectMigrationImportService`,
    `ProjectMigrationImportValidator`, `ProjectDataImportService`, `ProjectMigrationStorageService`,
    `ProjectDataImportStorageService`, `DataTaskStorage`, `DataTaskState`, `DataTaskPersistence`,
    `ExportStore`, `ExportRetention`, `ExportKind`, `DiskSpace`, `BagAssets`, `TaskFailure`,
    `FilesystemDataTaskPersistence`, `CurrentDataTask`, `DataTaskId`, `DataTaskStatus`, `TaskCreator`,
    `AdminDataQuery`, `AdminUsersQuery`, `PermissionDataQuery`, `ReferencedUserIrisQuery`, `AdminModelScoping`,
    `ProjectDataGraphExistsQuery`, `ProjectListNodesQuery`, `ExportService`, `FindResourcesService`,
    `FindResourcesQueries`, `ExportedResource`, `ImportSlot`, `ProjectOntologyShapes`, `ImportedFileUse`
- **Public interface**: `ExportModule.layer`, providing `ProjectMigrationExportService &
    ProjectMigrationImportService & ProjectDataImportService`; `ExportApiModule.layer`, providing
    `ExportService`; the value types `DataTaskId`, `DataTaskStatus`, `CurrentDataTask`; the task error types
    `ExportExistsError`, `ExportInProgressError`, `ExportFailedError`, `ImportExistsError`,
    `ImportInProgressError`, `ImportSlotBusyError`, and `ProjectDataImportService.PayloadTooLargeError` with
    `checkDeclaredLength` and `maxPayloadBytes`. `ExportModule.layer` builds one `ImportSlot`: in memory,
    for one API instance, not durable state.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/ExportModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/api/ExportApiModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/ProjectMigrationImportService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/DataTaskState.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/ExportStore.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/ExportRetention.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/ImportSlot.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/v3/projects/V3ProjectsRestService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - Sufficiency gap: `CONVENTIONS.md`, `ProjectMigrationExportService.scala`, `ProjectDataImportService.scala`,
        the two storage services, `docs/03-endpoints/api-v3/project-migration.md`,
        `docs/03-endpoints/api-v3/project-data-import.md` and, for import work,
        `docs/adr/0016-bulk-import-saga.md` do not fit but are needed for any change on the export or
        data-import paths.
- **Depends on**: webapi-admin (`KnoraProjectService`, `KnoraUserService`, `KnoraGroupService`, `ProjectService`,
    `DspIngestClient`, `ListsResponder`, `KnoraUserRepo.builtIn`), webapi-ontology (`OntologyRepo`, see the
    boundary rule on `ProjectOntologyShapes`; `OntologyCache`, `OntologyTransformer`, `ConversionContext`),
    webapi-triplestore, webapi-resources (`ReadResourcesService`, `ResourceMetadataRules`, `FileUseService`),
    webapi-standoff, webapi-common (`ServiceName` for `TaskCreator`), webapi-infrastructure (`CsvService`, `CacheManager`),
    webapi-app (`AppConfig`), webapi-api (inverted and cyclic), bagit,
    shacl-validator, sparql-builder (`sparql"..."` in every query builder), ingest (in-process for
    `swiss.dasch.domain.AssetInfoService` and, through `DspIngestClient`, reading and placing a project's asset folder),
    build-toolchain.
- **Used by**: webapi-api, webapi-app, testkit, test-it, test-e2e.
- **Boundary rules**:
    - Every change of an export's state, `task.json` included, and every deletion of its files while the server runs
        go through `ExportStore` and its one lock. Which finished exports are replaced, expired or over the budget is decided by
        the pure `ExportRetention.toDelete`, and which ones make room for an export that does not fit on the disk by
        `ExportRetention.toMakeRoom`; the files of a failed export, those left at the end of a download and the
        clean-up at the start (`FilesystemDataTaskPersistence.restoreAtStart`, `ExportStore.layer`) do not go through
        them. `ProjectMigrationExportService` writes `temp/` and `bagit.zip` of the one export in progress, and deletes
        `temp/`, outside the lock
        ([ADR-0017](docs/adr/0017-project-exports-on-disk.md)) - enforcement: static-analysis (`ExportRetentionSpec`,
        `ExportStoreSpec`); that nothing else writes there: review.
    - `ProjectMigrationExportService.getExportStatus`, `downloadExport` and `deleteExport` take a bare export id
        and `listExports` returns every export; they check no ownership. A trusted export service may act only on
        the exports it created; that check lives one component away, in webapi-api's `V3ProjectsRestService`
        (`findExport`, `mayAccess`) (ADR-0014). Any new caller of these methods on behalf of a service must go
        through it. `TaskCreator` is persisted as one string, a user IRI or `urn:dsp:service:<name>`, which older
        task files and the API's `createdBy` share - enforcement: review and `V3ProjectsRestServiceSpec`; a
        structural guard (an ownership proof the methods require) is not built.
    - Reads of admin and permission data go through the providers' `contract`s (Projects, Identity & Access),
        called under the caller's identity from gateways in `slice/export/gateways`
        ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md) worked example 3), not through raw
        SPARQL against `adminDataNamedGraph` or `permissionsDataNamedGraph` - enforcement: docs-only. Currently
        violated, under the decision 9 ratchet, by `AdminDataQuery`, `AdminUsersQuery`, `PermissionDataQuery` and
        `ReferencedUserIrisQuery`; `ProjectListNodesQuery`, `ProjectDataGraphExistsQuery` and
        `FindResourcesQueries` likewise read meaning out of the project data graph that Resources & Values owns.
    - New SPARQL uses the `sparql"..."` interpolator, never string interpolation -
        enforcement: review (`REVIEW.md` section SPARQL). No current violation: every query builder of the slice,
        `FindResourcesQueries` included, uses the interpolator (2026-12-17).
    - A slice's Scala package matches its directory - enforcement: docs-only. Currently violated by
        `slice/export/api/**`, whose four files `ExportedResource`, `ExportService`, `FindResourcesQueries` and
        `FindResourcesService` declare `package org.knora.webapi.slice.api.v3.export_`.
    - Every import kind runs its background work through `ImportSlot.run`; `ImportSlot` is built only in
        `ExportModule` - enforcement: structure (`private[domain]` constructor and layer).
    - The bulk data import accepts at most `ProjectDataImportService.maxPayloadBytes` (250 MiB). Both checkers
        enforce it: `checkDeclaredLength` (called in `V3ProjectsRestService`) on the declared length and
        `saveWithinLimit` (in the service) on the bytes read - enforcement: static-analysis
        (`ProjectDataImportServiceSpec`, `PayloadTooLargeSpec`, E2E: `ProjectDataImportE2ESpec`).
    - The bulk import validates against a plain Jena model, never an inference model: see shacl-validator
        (`memory_test`).
    - Named exception to ADR-0011 decision 9 (new cross-context reads go through a provider contract):
        `ProjectOntologyShapes` reads the project and built-in ontologies from webapi-ontology's `OntologyRepo` to
        generate the SHACL shapes of the bulk data import. The export slice already reads the ontology cache, so
        no contract or gateway exists (owner decision 2026-11-12) - enforcement: review. ADR-0016 plans to keep
        this validation but reach it through Data Model's contract.
    - Second exception to the same decision: `ImportedFileUse` asks webapi-resources' `FileUseService` which
        resources use the files of a bulk data import, so that the rule has one query - enforcement: review.
    - webapi-export must not import webapi-api - enforcement: docs-only. Currently violated by `ExportService`
        importing `slice.api.v3.export.{FileLink, LegalInfo, MetadataRecord}` and `Models.scala` importing
        `slice.api.admin.Codecs`, while webapi-api imports webapi-export back, forming a cycle.
    - A migration import places the assets before it uploads the RDF data, and every failure, defects and
        interruption included, ends the task as failed - enforcement: static-analysis
        (`ProjectMigrationImportServiceSpec`).
    - Outside callers use `ExportModule.Provided`, not the slice's task-state internals - enforcement:
        docs-only. Currently violated by `V3ProjectsEndpoints`, `V3ProjectsRestService` and `ExportServiceAudit`
        importing `CurrentDataTask`, `DataTaskId`, `DataTaskStatus`, `TaskCreator` and the raw error case classes;
        by `slice/api/v3/projects/domain/DataTaskStateSpec` and `V3ProjectsRestServiceSpec` driving
        `DataTaskState`, `ExportStore` and `ProjectMigrationStorageService` directly; and by test-e2e
        (`RawHeadOnlyPost` and the v3 project E2E specs) importing `slice.export.domain` types.
    - Bulk N-Quads upload into project, ontology, admin and permission graphs is confined to this component -
        enforcement: docs-only. This is the whole-graph movement ADR-0011 decision 10 permits through the RDF
        platform; reading admin, permission or resource meaning out of those graphs is not covered by it.
    - Named exception: `ExportService` imports `slice.resources.domain.ResourceMetadataRules` (shared pure
        metadata rules) from webapi-resources - enforcement: review.
    - `ExportApiModule` takes `AssetInfoService` from the environment; the single construction is
        `IngestModule.layer` in ingest, shared with webapi-fair - enforcement: review.
    - Planned change ([ADR-0016](docs/adr/0016-bulk-import-saga.md), accepted, not yet in code): imports move
        out of this component into a new Bulk Import context with its own SQLite store, run as a saga
        (validate everything before the pivot, then throttled, idempotent batches through a Resources & Values
        write operation reserved to Bulk Import, ending in a verify step). It replaces `ImportSlot` and
        `FilesystemDataTaskPersistence` for imports; until it lands, the rules above stand.
    - Wiring: shared inventory. A new service is registered in `ExportModule.scala` or
        `ExportApiModule.scala`, surfaced through `core/LayersLive.scala` and consumed via `ApiV3Module.scala`.
- **Durable state**:
    - `<storage>/migration/exports/<taskId>/{bagit.zip,task.json,temp/}`, written by
        `ExportStore` (`task.json`, deletions) and, for the one export in progress, `ProjectMigrationExportService`
        (`temp/`, `bagit.zip`).
    - `<storage>/migration/imports/<taskId>/{bagit.zip,task.json,temp/}`, single writer
        `ProjectMigrationImportService` with `FilesystemDataTaskPersistence.importLayer`.
    - `<storage>/data-imports/<taskId>/{data.jsonld,task.json,temp/}`, single writer
        `ProjectDataImportService` with `FilesystemDataTaskPersistence.dataImportLayer`.
    - The exports and running downloads in memory in `ExportStore`, and an in-memory `Ref[Option[CurrentDataTask]]`
        per `DataTaskState`, two instances (one per import kind), single writer each. They hold for one JVM only,
        and `FilesystemDataTaskPersistence.restoreAtStart` fails unfinished tasks and deletes leftovers at start,
        so two API replicas must not share a storage location. ADR-0016 plans to replace the import side of this
        (and `ImportSlot`) with Bulk Import's SQLite job and step table.
    - Fuseki named graphs (project data, ontology, admin, permissions), multi-writer:
        `triplestore.uploadNQuads` here plus the webapi-admin repos, webapi-ontology and webapi-resources.
        After a migration import, `ProjectMigrationImportService` triggers `OntologyCache.refreshCache()`, whose
        owner is webapi-ontology; the data-graph import does not refresh it.
    - The ingest asset store, reached only through `DspIngestClient`. Reads: `assetsSizeInBytes` and
        `withAssetFolder` for an export, `assetsBaseFolder` (for the disk check) and `ensureAssetsPlaceable` for an
        import. Writes: `placeAssets` and `confirmAssets`; ingest owns them. The effect passed to `withAssetFolder`
        holds one of ingest's permits, so it must not call ingest - enforcement: docs-only.
    - `ProjectMigrationImportValidator` loads `knora-ontologies/*.ttl` and
        `shacl/{ontology,data,migration}-shapes.ttl` from the classpath; those resources are owned by
        webapi-ontology, so the coupling is invisible to import-based dependency analysis.
- **Fingerprint**: `98906fb9003c`

### webapi-fair

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/fair/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/fair/**`
    - `modules/webapi/src/test/resources/org/knora/webapi/slice/fair/**`
- **Purpose**: FAIR metadata and Signposting for the resource landing route that ARKs resolve to:
    `GET` and `HEAD /internal/landing-pages/resources/{shortcode}/{resourceId}` (called by dsp-app's server),
    plus the public schema.org JSON-LD and DataCite representations at
    `/fair/resources/{shortcode}/{resourceId}/metadata.jsonld` and `.../metadata.datacite.json`. The landing
    route answers the dsp-app shell with a metadata block added, or a `303` to a representation the `Accept`
    header asks for. Every fact is built under the anonymous view.
- **Key entities**: `FairApiModule`, `FairEndpoints`, `FairServerEndpoints`, `FairRestService`,
    `ResourceFacts`, `ResourceFactsBuilder`, `FactsInputs`, `LicenceLookup`, `AccessLevel`, `Negotiation`,
    `Signposting`, `FairUrls`, `OaiShortcodes`, `SchemaOrgJsonLd`, `DublinCoreMeta`, `DataCiteJson`,
    `WriterFacts`, `ScriptSafeJson`, `Html`, `AppShell`, `AppShellLive`, and the ports `FairResources`,
    `FairProjects`, `FairClasses`, `FairAssets` (test doubles `<Port>InMemory` under `slice/fair/ports` in test)
- **Public interface**: `FairApiModule.layer`, requiring `FairApiModule.Dependencies` (the four ports,
    `ArkUrls`, `BaseEndpoints`, `FairConfig`, `KnoraApi`, `Tracing`) and providing `FairServerEndpoints`,
    whose `serverEndpoints` list `Endpoints` composes; the four port traits with their value types
    (`FairResource`, `FairFileValue`, `FairProject`, `FairLicence`, `FairClass`, `FairAsset`), which the
    providers implement.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/fair/api/FairRestService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/fair/api/FairEndpoints.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/fair/domain/ResourceFacts.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/fair/domain/service/ResourceFactsBuilder.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/fair/ports/FairResources.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/fair/infrastructure/AppShellLive.scala`
    - `docs/adr/0011-cross-context-access-ports-and-adapters.md`
    - Sufficiency gap: `domain/Negotiation.scala`, `domain/Signposting.scala` and `domain/writers/*` are
        needed for any change to a response header or a representation field.
- **Depends on**: webapi-common (`ResourceIri`, `ArkUrls`, `BaseEndpoints`, `Policy`,
    `NegotiatesOwnAccept`, `OwnAcceptNegotiation`), webapi-admin (the `Shortcode` and `Permission.ObjectAccess`
    types only, from `slice.admin.domain.model`), webapi-app (`FairConfig`, `KnoraApi`), webapi-infrastructure
    (`TracingHttpClient`), frontend (remote-owned, at runtime: `AppShellLive` fetches dsp-app's `index.html`
    from `FairConfig.appShellUrl` over HTTP), build-toolchain.
    The project, resource, class and asset data are reached at runtime only through the ports, with no
    compile-time import of the providers.
- **Used by**: webapi-app, webapi-api, and the four port providers (compile-time, each implements a port):
    webapi-resources (`FairResourcesLive`), webapi-admin (`FairProjectsLive`), webapi-ontology
    (`FairClassesLive`), webapi-sipi-client (`FairAssetsLive`); frontend (remote-owned: the app image's nginx
    proxies `/resource/{shortcode}/{id}` to the landing pages); testkit and test-it (target level only);
    test-e2e (`FairEndpointsE2ESpec`).
- **Boundary rules**:
    - `api` and `domain` import no other context, only shared-kernel types (`Shortcode`, `Permission`,
        `ResourceIri`) - enforcement: review. `Shortcode` and `Permission` are currently defined under
        `slice.admin.domain.model`.
    - Ports are consumer-defined in `slice/fair/ports`; each adapter `<Port>Live` lives in its provider
        (`FairProjectsLive` in `slice/admin/domain/service`, `FairClassesLive` in
        `slice/ontology/domain/service`, `FairResourcesLive` in `slice/resources/service`, `FairAssetsLive`
        in `store/iiif/impl`) and is wired only in `core/LayersLive.scala` - enforcement: review. This is the
        superseded shape: it stays under the ratchet of
        [ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md) decision 9. A new or migrated
        need is a gateway in `slice/fair/gateways` implemented there as `<Gateway>Live` against the provider's
        `contract` (two failure kinds, the caller on every call: here the anonymous user); no new provider-side
        `Fair*Live` adapter is added.
    - Every fact comes from the anonymous view: a missing, deleted or not-visible resource yields the
        unchanged shell, or an identical empty `404` on the representation routes, never a distinguishable
        error - enforcement: static-analysis (`FairRestServiceSpec`, `FairEndpointsHttpSpec` and
        `WritersAgreementSpec` pin it; nothing in the compiler does).
    - Fair endpoints carry no security input. They are built on `BaseEndpoints.publicPolicyEndpoint(errorOut,
        reason)`, which declares `Policy.Public` (ADR-0013) and returns a `RequiresMethod` with the slice's own
        error output, and are marked `NegotiatesOwnAccept` (`OwnAcceptNegotiation`) - enforcement: review.
    - Production code under `slice/fair` is ASCII-only, the `©` of the licence header excepted
        (`CONVENTIONS.md`) - enforcement: review.
    - Wiring: shared inventory. `FairApiModule.layer` is added to `ApiModule`'s composition and
        `FairApiModule.Dependencies` to its environment; the four port adapters and `IngestModule.layer` are
        listed in `core/LayersLive.scala`, and the `fair` config projection is `appConfigLayer.project(_.fair)` in
        `config/AppConfig.scala`.
- **Durable state**: none stored. `AppShellLive` holds one process-local cache entry for the dsp-app
    `index.html`, kept 10 s on success and 2 s when the shell is unavailable, single writer, so each API
    replica fetches the shell independently. Test fixtures under
    `modules/webapi/src/test/resources/org/knora/webapi/slice/fair/domain/writers/` hold the DataCite 4.3
    JSON schema.
- **Fingerprint**: `a22b6ed70f50`

### bulk-import

status: planned

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/bulkimport/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/bulkimport/**`
- **Purpose**: The Bulk Import context ([ADR-0016](docs/adr/0016-bulk-import-saga.md)): takes a whole import
    payload with its assets, proves it valid against the project's data model, and writes it as a saga in
    throttled, idempotent batches, so small and large imports take one path without overloading the server.
    It replaces the import side of webapi-export (`ProjectDataImportService`, and `ImportSlot` and
    `FilesystemDataTaskPersistence` for imports) and the cardinality workaround of dsp-tools.
- **Key entities**: none in code yet. Planned: the import job, the staged payload, the step table and the
    per-asset ingest state in an embedded SQLite file; the pivot; the worker; the verify step.
- **Public interface**: planned: start a job for a project (version one: a project without data), read a job's
    phase, per-step progress and retries, and, still open in ADR-0016, discard a job before the pivot. Its HTTP
    endpoints live in webapi-api.
- **Local-context kit**:
    - `docs/adr/0016-bulk-import-saga.md`
    - `docs/adr/0011-cross-context-access-ports-and-adapters.md`
    - `docs/adr/0014-service-identity-for-exports.md`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/ProjectDataImportService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/ProjectOntologyShapes.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/access/ObjectAccess.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
- **Depends on**: planned: webapi-ontology (Data Model's contract, for the whole-payload validation with
    `ProjectOntologyShapes`), webapi-resources (the exempt write operation of its contract, ADR-0016 decision 6),
    webapi-admin (the Projects contract), ingest (asset ingest with durable per-asset state), shacl-validator,
    webapi-security (Bulk Import's service identity, ADR-0014), webapi-common, webapi-app, build-toolchain.
    True-external: SQLite, embedded.
- **Used by**: planned: webapi-api (the import endpoints), webapi-app (wiring), webapi-ontology (its
    ontology-changing operations ask whether a job is open, through a gateway, as ADR-0016 proposes).
- **Boundary rules**: all planned, none in code yet.
    - Bulk Import is the only reader and writer of its SQLite file (ADR-0011 decision 1) - enforcement: review;
        structure once Bulk Import is its own Bazel target.
    - Every check that can say no (whole-payload validation, IRI assignment, asset ingest) runs before the
        pivot; the pivot is one SQLite transaction that accepts the job, marks the project "import in progress"
        and writes the step rows; after it the job finishes and is never rolled back - enforcement: review;
        target static-analysis (a model-checked saga specification).
    - A step is a batch bounded by triple count, throttled per project and globally, idempotent by its step id
        and retried until done; a verify step ends the job - enforcement: target static-analysis (a crash test
        that kills the worker at each step).
    - Only Bulk Import's service identity calls the exempt write operation of Resources & Values, and only with
        the id of a job that passed validation - enforcement: target structure (the operation's authorization).
    - The project's data model stays frozen from the pivot to the verify step - enforcement: target structure
        (a check in Data Model's ontology-changing operations).
    - Version one imports into a project without data only - enforcement: review.
- **Durable state**: planned: one embedded SQLite file holding the job, the staged payload, the step table, the
    retry bookkeeping and the per-asset ingest state, single writer Bulk Import. Backup and operation of the
    file are open with the Infrastructure team (ADR-0016, Open).
- **Fingerprint**: none

### ingest

- **Paths**:
    - `modules/ingest/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/ingest/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/ingest/**`
- **Purpose**: The ingest library (`//modules/ingest`, package `swiss.dasch`) hosting the Assets bounded
    context's byte-handling side: asset ingestion, Sipi-driven transcoding, storage layout, checksums, project
    bulk-ingest, export and import, reports and maintenance actions; plus webapi's `slice/ingest`, which builds
    it and serves its endpoints under `/ingest/`. It runs in the API process and image and has no server or
    image of its own.
- **Key entities**: `IngestService`, `BulkIngestService`, `ImportService`, `ProjectService`, `StorageService`,
    `AssetPlacementService`,
    `StorageServiceLive`, `AssetInfoService`, `AssetInfoServiceLive`, `AssetRef`, `AssetId`,
    `StillImageService`, `MovingImageService`, `SipiClient`, `SipiClientLive`, `CommandExecutorLive`,
    `IngestExecutor`, `ReportService`, `MaintenanceActionsLive`, `CsvService`, `FileChecksumServiceLive`,
    `AuthService`, `AuthorizationHandler`, `FetchAssetPermissions`, `Configuration`, `IngestModule`,
    `IngestServerEndpoints`, `MigrateSizes`, `MigrateMimeTypes`, `ApiProblem`, `IngestFailure`,
    `HandlerFunctions`, `CorrelationId`, `SipiReport`, `ImageHeaderReader`, `TempFolderPrefix`,
    `IngestModule.Internals`
- **Public interface**: HTTP on the API port under `/ingest/`: `/ingest/projects/{shortcode}/...` (assets,
    bulk-ingest, export, import, erase), `/ingest/maintenance/...`, `/ingest/report/...` and
    `/ingest/{info,health,metrics}`, with ingest's own token check and error bodies (a 500 or 422 body holds
    `correlation_id`, `error_code` and `message`, documented in `docs/03-endpoints/ingest.md`). Each route
    declares a webapi `Policy` (`IngestServerEndpoints.policyOf`) and carries `ClosesOnUnreadBody`. In
    process: `IngestModule.layer` provides `AssetInfoService`, webapi-admin's `DspIngestClient` and the opaque
    `IngestModule.Internals` token; `IngestModule.endpointsLayer` turns `Internals`, `AssetPermissionsCache`
    and `Authenticator` into `IngestServerEndpoints`; `IngestModule.deleteLeftovers` (through
    `IngestModule.Internals`, which is in `LayersLive.Environment`) is called once by `Main.run`; ingest's
    `FetchAssetPermissions` port is implemented in webapi-admin, and its `LoggedOutTokenCheck` port by the
    gateway `slice/ingest/gateways/LoggedOutTokenCheckLive` over webapi-security's `LoggedOutTokens` contract.
    `AuthServiceLive` refuses a token without `jti` (`TokenIdMissing`) and a logged-out one (`LoggedOut`), after
    the signature, issuer and audience checks. The backfills `swiss.dasch.MigrateSizes` and
    `MigrateMimeTypes` are main classes on the API image's classpath.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/ingest/IngestModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/ingest/IngestServerEndpoints.scala`
    - `modules/ingest/src/main/scala/swiss/dasch/config/Configuration.scala`
    - `modules/ingest/src/main/scala/swiss/dasch/domain/IngestService.scala`
    - `modules/ingest/src/main/scala/swiss/dasch/infrastructure/CommandExecutorLive.scala`
    - `modules/ingest/src/main/scala/swiss/dasch/infrastructure/IngestExecutor.scala`
    - `modules/ingest/CLAUDE.md`
    - Sufficiency gap: `modules/ingest/src/main/resources/ingest.conf`, `modules/ingest/BUILD.bazel`,
        `StorageService`, `AssetInfoService`, `BulkIngestService` and the hand-wired ingest layer in
        `OpenApiSpecGenerator` sit outside the seven-file cap but are load-bearing for most ingest changes.
- **Depends on**: bagit (`org.knora.bagit.{BagIt,BagItError}` in `ImportService` and `ProjectService`), jwt
    (`org.knora.jwt.{JwtClaim,JwtCodec}` in `AuthService`), sipi (true-external at runtime: the Sipi CLI from
    the image's `runtime_fs` layer via `CommandExecutorLive`; `docker run` of the knora-sipi image in local-dev
    mode), webapi-admin (`DspIngestClientLive`, `IngestFetchAssetPermissions`, `AssetPermissionsCache`),
    webapi-security (`IngestModule.endpointsLayer` takes `Authenticator`; `IngestModule.Dependencies` and the
    gateway `LoggedOutTokenCheckLive` take the `LoggedOutTokens` contract), webapi-common
    (`slice/ingest/IngestServerEndpoints` uses `ClosesOnUnreadBody`, `ClosesOnUnreadBodyRoute` and `Policy`;
    `KnoraSystemInstances` in the specs), webapi-infrastructure (test only: `IngestModuleSpec` and
    `IngestServerEndpointsSpec` wire `JwtServiceLive`, `CacheManager`), webapi-api (test
    only: `IngestModuleSpec` uses `SparqlPassthroughTestEnv`), webapi-app (`AppConfig` for the token secret,
    issuer and audience), testkit (test only: every `//modules/ingest:test` spec runs on
    `//modules/test-runner`'s `DspZTestJUnitRunner`), docs (test data: `//modules/ingest:test` reads
    `docs/03-endpoints/ingest.md` in `SupportedFileTypeSpec`), build-toolchain. All in-process except sipi.
- **Used by**: webapi-app (`LayersLive` wires `IngestModule` and `Configuration.layer`; `IngestEarlyRejectionSpec`
    reuses `IngestModuleSpec.layer`), webapi-api (`Endpoints` and `ApiModule` register `IngestServerEndpoints`;
    `OpenApiSpecGenerator` wires the `swiss.dasch.api` handlers by hand), webapi-admin (`DspIngestClientLive`,
    `IngestFetchAssetPermissions`), webapi-export (`AssetInfoService`), webapi-sipi-client (`FairAssetsLive`
    reads `AssetInfoService`), webapi-resources (`ResourceMetadataRules.originalFileUrl` hardcodes the
    `/ingest/projects/{shortcode}/assets/{assetId}/original` URL, no import), frontend (remote-owned: uploads
    and asset reads under `/ingest/`), testkit (`TestContainerLayers` ingest configuration for
    `remainingLayer`), test-it, test-e2e (`IngestEndpointsE2ESpec`), bulk-import (planned, ADR-0016) (asset ingest
    before its pivot).
- **Boundary rules**:
    - Only `slice/ingest`, the webapi-admin adapters (`DspIngestClient.scala`,
        `IngestFetchAssetPermissions.scala`), webapi-export, `FairAssetsLive`, `OpenApiSpecGenerator`, testkit's
        `TestContainerLayers` and the config wiring import `swiss.dasch`; `IngestModule` exposes three types, so
        ingest's other services never enter `LayersLive`'s environment - enforcement: review.
    - `FetchAssetPermissions` is an existing consumer-defined port with its provider-side adapter in
        webapi-admin and stays under the ratchet of ADR-0011 decision 9; new cross-context access from or to
        ingest goes through a provider `contract` (`slice/<b>/contract`) reached by a consumer gateway
        (`slice/<a>/gateways`), as `LoggedOutTokenCheckLive` does - enforcement: review.
    - Ingest reads only `ingest.conf` (`INGEST_*`); webapi's `ConfigFactory.load()` never reads it, so no key or
        variable is read by both - enforcement: static-analysis (`ConfigurationSpec` and `AppConfigSpec`).
    - Ingest routes keep ingest's token check, error bodies and value types and are not rebuilt on webapi's
        `securedEndpoint` (owner decision) - enforcement: docs-only.
    - Every ingest route declares the `Policy` its handler enforces in `IngestServerEndpoints.policyOf`, which
        mirrors `AuthorizationHandler` - enforcement: static-analysis (`EndpointPolicyE2ESpec`).
    - Every ingest route carries `ClosesOnUnreadBody`, because uploads can be rejected before their body is
        read - enforcement: static-analysis (`StreamingBodyMarkerE2ESpec`, `IngestEarlyRejectionSpec`).
    - The server logic of every non-monitoring route, and the fibers it forks, runs on `IngestExecutor.run`,
        applied once in `IngestServerEndpoints.onIngestPool` - enforcement: static-analysis
        (`IngestServerEndpointsSpec`).
    - Child processes and BagIt zip and unzip run inside `IngestExecutor.withPermit` - enforcement: review.
    - The knora-api image keeps no `USER` directive, because ingest writes NFS-owned assets as root -
        enforcement: docs-only.
    - The server logic of every route except `/info`, `/health` and `/metrics` runs inside
        `HandlerFunctions.guarded` - enforcement: review.
    - Every failure reaches the client only through `IngestFailure.toApiProblem`, so no error body holds a
        server path, a command line or process output - enforcement: static-analysis (`HandlerFunctionsSpec`,
        `IngestFailureSpec`).
    - Temp folders: `StorageService.createTempDirectoryScoped` puts a request's folder under the temp folder or a
        `TempFolderPrefix` (`upload/`, `import/`) as `<yyyyMMdd_HHmmss>/<uuid>`, deleted when its scope closes;
        `deleteLeftoverTempFolders` deletes the dated folders an earlier process left and nothing else
        (`import/<shortcode>/` bulk-ingest staging outlives a process). It is safe only before routes are installed
        and with one process per temp folder (the deploy stops the old container first) - enforcement: docs-only.
    - Assets of a migration import: `AssetPlacementService` copies into `.import-<shortcode>` in the asset folder,
        writes the marker `.imported-<shortcode>` with the project IRI and renames into place. It replaces existing
        files only if the marker names the same project; a successful import deletes the marker, and
        the start deletes only `.import-<shortcode>` - enforcement: static-analysis (`AssetPlacementServiceSpec`).
        A marker can outlive its import, so every erase of a project through the API deletes it before anything else,
        also when the assets stay, and fails if it cannot. Otherwise a later import would replace the kept assets -
        enforcement: static-analysis (`ProjectEraseServiceSpec`, `AssetPlacementServiceSpec`).
    - `IngestService` removes a half-ingested asset with `onError`, so an interrupted ingest (a drain) is cleaned
        up too, not only a failed one - enforcement: review (`IngestServiceSpec`).
    - Wiring: shared inventory. New services go in `IngestModule`'s layer list; HTTP-exposed ones also go in the
        handler list of `IngestServerEndpoints`, in `IngestServerEndpoints.policyOf`, and in
        `OpenApiSpecGenerator`'s hand-wired ingest layer.
- **Durable state**:
    - Asset bytes and derivatives on disk under `INGEST_STORAGE_ASSET_DIR`, multi-writer through
        `StorageServiceLive`: `IngestService`, `StillImageService` and `MovingImageService` per asset (plus
        `MaintenanceActionsLive.applyTopLeftCorrections` through `StillImageService`, which leaves `<image>.bak`);
        `ImportServiceLive.importZipFile` deletes and replaces a whole project folder (via `/ingest/.../import`);
        `AssetPlacementService` places one for webapi-admin's `DspIngestClientLive.placeAssets`, with the hidden
        `.import-<shortcode>` and `.imported-<shortcode>` beside it; `ProjectService.deleteProject` erases one.
    - The `<assetId>.info` JSON sidecar per asset, single writer `AssetInfoServiceLive` (`save`,
        `updateAssetInfoForDerivative`, `updateSizes`, `backfillOriginalMimeType`, all through
        `StorageService.saveJsonFile`), called by ingest and `MaintenanceActionsLive.updateAssetMetadata`, and in
        bulk by the one-off `AssetSizeMigrationService` and `AssetMimeTypeMigrationService`, which are
        in-component and not concurrent with normal ingest. `ImportServiceLive` also copies sidecars in with a
        project.
    - Request temp folders under the temp folder (`<storage>/ingest`, handed in by `IngestModule.configLayer`, or
        `INGEST_STORAGE_TEMP_DIR`), single writer `StorageServiceLive`
        (`createTempDirectoryScoped`); two deleters: scope release and the startup cleanup.
    - Bulk-ingest run state, single writer `BulkIngestService`: uploads under
        `<temp folder>/import/<shortcode>/`, `mapping-<shortcode>.csv` and `failed-<shortcode>.csv`
        beside it, and an in-memory per-project `TMap[ProjectShortcode, TSemaphore]` lock. A restart mid-run
        loses the run. Planned, not yet in code (ADR-0016): the bulk-import context ingests assets before its
        pivot with durable per-asset state and stops relying on this in-memory and CSV state for imports.
    - Other temp-dir outputs: `zipped/<shortcode>.zip` exports (`ProjectService`), `reports/<name>.json`
        (`MaintenanceActionsLive`).
    - Colocated docs: `modules/ingest/README.md`, `CLAUDE.md`, `CHANGELOG.md`, `mkdocs.yml` and
        `modules/ingest/docs/`.
- **Fingerprint**: `d848e78b568f`

### sipi

- **Paths**: `modules/sipi/**`
- **Purpose**: Builds the `daschswiss/knora-sipi` OCI image, a Bazel and rules_oci overlay of DaSCH's Lua
    scripts on top of a pinned upstream Sipi IIIF media server base image. Hosts the Assets bounded context's
    authorization and delivery edge: JWT authentication, per-request permission-check delegation to dsp-api,
    and upload plumbing for admin-managed images. The C++ IIIF engine lives upstream, outside this repo.
- **Key entities**: `pre_flight`, `file_pre_flight`, `auth_get_jwt_raw`, `auth_get_jwt_decoded`,
    `get_permission_on_file`, `_is_system_or_project_admin`, `find_file`, `get_api_hostname`,
    `get_api_port`, `env_dsp_api_hostname`, `sipi_base_amd64`, `sipi_base_arm64`, `image_rootfs_extract`,
    `SipiTestContainer`
- **Public interface**: the built container image (`daschswiss/knora-sipi:latest`, IIIF port 1024, `/health`)
    and the two callback entry points the upstream Sipi binary invokes at runtime,
    `pre_flight(prefix, identifier, cookie)` for IIIF image requests and `file_pre_flight(identifier, cookie)`
    for non-image downloads. Only `scripts/` is in the image (`scripts_layer`); the `config/*.lua` server
    configs are not shipped and are mounted at `/sipi/config` by `docker-compose.yml` or copied from a
    classpath resource by `SipiTestContainer`. It also exports `//modules/sipi:runtime_fs_{amd64,arm64}` to
    `//modules/webapi`.
- **Local-context kit**:
    - `modules/sipi/BUILD.bazel`
    - `modules/sipi/scripts/sipi.init.lua`
    - `modules/sipi/scripts/authentication.lua`
    - `modules/sipi/scripts/file_specific_folder_util.lua`
    - `modules/sipi/scripts/util.lua`
    - `MODULE.bazel`
    - `docs/06-sipi/sipi-and-dsp-api.md`
    - Sufficiency gap: `modules/sipi/config/sipi.docker-config.lua` (routes, `initscript`, directories) and its
        copies in test-it and test-e2e `src/test/resources` sit outside the seven-file cap.
- **Depends on**: webapi-admin (remote-owned, calls `GET /admin/files/{shortcode}/{identifier}` at runtime,
    served by `AssetPermissionsResponder` and `AssetPermissionsCache`), build-toolchain (rules_oci,
    `//tools/oci:defs.bzl` `image_rootfs_extract`, the base-image digest pins in `MODULE.bazel`).
- **Used by**: webapi-app (build time, the `runtime_fs_{amd64,arm64}` filegroups are layered into the
    knora-api image; `webapi:sipi_version` reads the base image's version label; `docker-compose.yml`),
    frontend (remote-owned IIIF at run time; `frontend/justfile`'s `e2e-images-load` loads `:load` for the
    app's E2E stack), ingest (runs the Sipi CLI from that layer), webapi-sipi-client (remote-owned over HTTP),
    observability (`grafana-dashboards/sipi` reads the OTLP set the image emits), testkit
    (`SipiTestContainer`), test-it, test-e2e (each holds a copy of `sipi.docker-config.lua` in
    `src/test/resources`).
- **Boundary rules**:
    - No `USER` directive may be reintroduced in the `oci_image`; Sipi must run as root to read NFS-mounted
        assets owned by orchestrator-controlled uids - enforcement: docs-only (no CI check).
    - The upstream Sipi version is single-sourced from the `MODULE.bazel` base-image digests: dsp-api's
        `/version` reads it from the pulled base image's `org.opencontainers.image.version` OCI label via
        `//tools/buildinfo:oci_config_label` (`//modules/webapi:sipi_version`), never a hardcoded string. The
        knora-sipi image itself is tagged `latest` plus the repo's git version (`just docker-image-tag`) -
        enforcement: docs-only (`CONVENTIONS.md` section "Versions single-sourced (image tags, deps)").
    - Permission decisions go through the live `/admin/files/*` call to dsp-api, never hardcoded or cached
        indefinitely in Lua - enforcement: docs-only.
    - The `runtime_fs_*` extraction targets are package-private (`visibility = ["//modules/webapi:__pkg__"]`),
        so the knora-api image is the only legal build-time consumer of Sipi's extracted binaries -
        enforcement: structure.
    - `config/sipi.docker-config.lua` and its copies in `modules/test-it` and `modules/test-e2e`
        `src/test/resources` must stay identical; nothing checks it - enforcement: docs-only.
    - Wiring: hybrid. Packaging is reserved-path: any `.lua` file dropped under `scripts/` is packaged into
        `/sipi/scripts` by the `scripts_layer` `pkg_tar` glob, and runtime dispatch is the fixed pair of
        well-known function names the Sipi binary calls by convention. Extra HTTP routes are a shared inventory:
        each `config/*.lua` registers them by hand in its `routes` table.
- **Durable state**: none owned. Sipi writes processed and cached derivatives under NFS-mounted asset volumes
    that are runtime data, not repo-tracked config; the single writer is the Sipi process per deployment.
    - In the local-dev stack, `modules/sipi/images/` is bind-mounted into both the sipi container
        (`/sipi/images`) and the API container (`/opt/images`), so ingest writes the assets
        Sipi serves into this component's directory; the tracked files there are fixtures.
    - Two auth configs exist in parallel: `sipi.init.lua` (JWT plus the dsp-api permission check) and
        `sipi.init-no-auth.lua` (an always-allow test stub). Selection is by which `config/*.lua` is passed
        with `--config` at container start, not by build-time branching.
    - `admin_upload.lua` is a separate upload path for project logos, avatars and icons, distinct from
        ingest's asset upload flow; it writes directly under `config.docroot/admin/`. It is routed only in
        `sipi.docker-test-config.lua`; the production `sipi.docker-config.lua` has an empty `routes` table.
    - Colocated docs: none in `modules/sipi/`; docs live in `docs/06-sipi/` and
        `docs/05-internals/design/api-v2/sipi.md`, which refers to a `modules/sipi` README that does not exist.
- **Fingerprint**: `21529872af61`

### fuseki

- **Paths**: `modules/fuseki/**`
- **Purpose**: Builds the `daschswiss/apache-jena-fuseki` OCI image, a rules_oci packaging of the upstream
    Apache Jena Fuseki distribution plus DaSCH's dataset config, auth, healthcheck and observability agents.
    Hosts the RDF platform technical module: the SPARQL 1.1 endpoint and the TDB2 and Lucene-backed
    triplestore all of dsp-api's data is persisted to.
- **Key entities**: `service_tdb_all`, `text_dataset`, `tdb_dataset_readwrite`, `indexLucene`, `entMap`,
    `arq:httpServiceAllowed`, `FUSEKI_DIST_VERSION`, `fuseki_home_layer`, `config_layer`,
    `docker-entrypoint.sh`, `healthcheck.sh`, `FusekiTestContainer`
- **Public interface**: the built container image (`daschswiss/apache-jena-fuseki:latest`, SPARQL port 3030,
    dataset `dsp-repo`) exposing the standard Fuseki HTTP endpoints
    (`/dsp-repo/{query,sparql,get,data,update,upload}`) and the admin endpoints gated by `shiro.ini`:
    `/$/ping`, `/$/status`, `/$/server` and `/$/metrics` are anonymous, `/$/datasets/**` and everything else
    need basic auth (`admin`; `healthcheck` may only read datasets). The Lucene index's field layout
    (`entMap`: `uri`, `text`, `uid`, `graph`) is part of the contract text queries rely on. There is no
    programmatic API; dsp-api talks to it only over HTTP.
- **Local-context kit**:
    - `modules/fuseki/BUILD.bazel`
    - `modules/fuseki/dsp-repo.ttl`
    - `modules/fuseki/shiro.ini`
    - `modules/fuseki/docker-entrypoint.sh`
    - `modules/fuseki/healthcheck.sh`
    - `modules/fuseki/README.md`
    - `MODULE.bazel`
- **Depends on**: build-toolchain (rules_oci, the generated `@dsp_image_versions//:defs.bzl`), plus the
    upstream Apache Jena Fuseki distribution fetched by exact version and sha256, the `@temurin_base_*` base
    images and `@temurin_jre_patch_amd64` layer, and the shared `@tini_*`, `@static_curl_*`, `@otel_javaagent`
    and `@pyroscope_otel` artifacts (all true-external, pinned in `MODULE.bazel`).
- **Used by**: webapi-triplestore (remote-owned over HTTP and SPARQL, the sole in-process client), webapi-search
    (its GRAPH-scoped `text:query` lookups rely on `entMap`'s `text:graphField` and `text` field mapping,
    ADR-0012; reached through webapi-triplestore), testkit (`FusekiTestContainer`, image ref injected as
    `FUSEKI_IMAGE`), webapi-app (`docker-compose.yml` `db` service, which runs `/healthcheck.sh`), frontend
    (`frontend/justfile`'s `e2e-images-load` loads `:load` for the app's E2E stack), observability
    (`grafana-dashboards/fuseki` reads the OTLP `service.version` attribute this image emits), test-it,
    test-e2e.
- **Boundary rules**:
    - `dsp-repo.ttl`'s text dataset sets `arq:httpServiceAllowed` to `"false"` so a forwarded SystemAdmin
        SPARQL query cannot make the server issue arbitrary outbound HTTP - enforcement: static-analysis
        (`TriplestoreServiceRawQueryIT` asserts a `SERVICE` query is refused with 422 against the built image;
        the entrypoint installs the image's `dsp-repo.ttl` on every start, so every host running the image has it).
    - `shiro.ini`'s `admin=pw,...` and `healthcheck=pw,...` placeholders must never reach a running container
        unreplaced - enforcement: structure (`docker-entrypoint.sh` exits 1 at startup if the literal `=pw` is
        still present after substitution, so the container cannot boot; no test exercises that path).
    - Any change to `dsp-repo.ttl` other than comments and whitespace makes every host rebuild its Lucene index
        on the next start; a change to `entMap` (such as `text:graphField`) must reach a host before any
        webapi-search query that relies on it, and never with `SKIP_AUTO_INDEX_REBUILD=true` (ADR-0012
        decision 5) - enforcement: docs-only.
    - The Jena engine version (`FUSEKI_DIST_VERSION`) and the image's own OCI tag are two deliberately
        separate version spaces and must not be conflated - enforcement: docs-only.
    - The image's labels carry no git value (no `STABLE_GIT_*`, no `oci_stamped_labels`), so an unchanged
        image keeps its digest across dsp-api releases and a digest-pinned deploy does not restart Fuseki -
        enforcement: structure for the labels (a plain `FUSEKI_LABELS` dict, which cannot stamp); docs-only
        against swapping in a stamped labels target as knora-api uses (the `FUSEKI_LABELS` comment; manual
        digest check in `docs/05-internals/development/third-party.md`).
    - Wiring: shared inventory. The dataset assembly is one hand-maintained Turtle file loaded from
        `/fuseki/configuration/`, installed from the image on every start; image layers are individually
        named `pkg_tar` and `pkg_files` targets registered by hand in the `oci_image.tars` list.
- **Durable state**: the TDB2 dataset (`tdb2:location "/fuseki/databases/dsp-repo"`) and the Lucene text
    index (`text:directory "/fuseki/lucene/dsp-repo"`), both under the single `/fuseki` volume mount. Single
    writer: the Fuseki JVM process for this deployment; webapi-triplestore is the only application-level
    writer of RDF content into it.
    - `docker-entrypoint.sh` is the single writer of `/fuseki/configuration/dsp-repo.ttl`: it installs the
        image's file on every start, overwriting any edit made on the host. When the two differ (ignoring
        comments and whitespace), the Lucene index is rebuilt from the staged file in
        `/fuseki/configuration.next/` before the file is moved into place, so config and index agree;
        `SKIP_AUTO_INDEX_REBUILD=true` opts out and leaves the index stale. An operator can also force a
        rebuild with `REBUILD_INDEX_OF_DATASET` or the `REBUILD_INDEX_MARKER_FILE`, which the entrypoint
        consumes and removes.
    - `docker-entrypoint.sh` is also the single writer of `/fuseki/shiro.ini`: it copies the image's file on
        every start, substitutes `ADMIN_PASSWORD` and a fresh random healthcheck password, which it writes to
        `/var/tmp/healthcheck_password` for `healthcheck.sh`.
    - The image keeps no `USER` directive because ops-deploy expects the root-uid contract, a different
        constraint from sipi's NFS rationale.
    - Colocated docs: `modules/fuseki/README.md`.
- **Fingerprint**: `6f5a5b276128`

### bagit

- **Paths**: `modules/bagit/**`
- **Purpose**: Pure library implementing BagIt packaging per RFC 8493: create, read and validate checksummed
    `.zip` bags. It hosts no bounded context; it is the packaging primitive webapi-export and ingest build
    the Project Migration and Assets export-import flow on.
- **Key entities**: `BagIt`, `BagItError`, `Bag`, `BagInfo`, `PayloadOxum`, `Manifest`, `ManifestEntry`,
    `PayloadPath`, `PayloadEntry`, `Compression`, `ChecksumAlgorithm`, `ExtractionLimits`, `BagCreator`,
    `BagReader`, `BagValidator`, `PathSecurity`
- **Public interface**: `BagIt.create`, `BagIt.readAndValidateZip` (`ExtractionLimits.default` unless the
    caller passes limits), `BagIt.uncompressedSize`; the domain types `Bag`, `BagInfo`, `PayloadOxum`,
    `Manifest`, `ManifestEntry`, `PayloadPath` (opaque, validated via `apply`), `PayloadEntry` and
    `Compression`; `ChecksumAlgorithm` with `computeDigest` and `fromBagitName`; `ExtractionLimits`; the `BagItError` ADT. Everything under
    `internal/*` is implementation-private.
- **Local-context kit**:
    - `modules/bagit/BUILD.bazel`
    - `modules/bagit/src/main/scala/org/knora/bagit/BagIt.scala`
    - `modules/bagit/src/main/scala/org/knora/bagit/BagItError.scala`
    - `modules/bagit/src/main/scala/org/knora/bagit/domain/PayloadPath.scala`
    - `modules/bagit/src/main/scala/org/knora/bagit/internal/BagCreator.scala`
    - `modules/bagit/src/main/scala/org/knora/bagit/internal/BagReader.scala`
    - `modules/bagit/src/main/scala/org/knora/bagit/internal/BagValidator.scala`
- **Depends on**: build-toolchain; testkit, test scope only (`//modules/test-runner` in `:test`). No other
    inventory component; the main target is a leaf over `zio`, `zio-nio` and `zio-streams` only.
- **Used by**: webapi-export (`ProjectMigrationExportService`, `ProjectMigrationImportService`), ingest
    (`ImportService`, `ProjectService`), test-e2e (`ProjectMigrationExportE2ESpec`,
    `ExportServiceIdentityE2ESpec`, `ValueHasXmlOnResourceCreateE2ESpec`).
- **Boundary rules**:
    - `internal/*` is reached only through the `BagIt` object; no cross-module
        reach-ins observed - enforcement: docs-only (there is no Bazel visibility restriction on `internal/`).
    - `PayloadPath` values can only be constructed via `PathSecurity.validateEntryName`, blocking zip-slip and
        path-traversal entries - enforcement: structure (opaque type with a restricted constructor path).
    - Extraction is bounded by `ExtractionLimits` (max total bytes, entry count, single-entry size, size of a
        payload manifest and of any other tag file) to prevent zip-bomb denial of service during
        `readAndValidateZip`. Only the migration import passes other limits. Its total is the free disk space less
        the reserve, because the sizes a zip states can be false - enforcement: static-analysis (`BagReaderSpec`
        pins each limit, `ProjectMigrationImportServiceSpec` the total); that no other caller raises them: review.
    - Wiring: no shared inventory. This is a leaf Bazel target added once as a `deps` entry in each consumer's
        own `BUILD.bazel`.
- **Durable state**: the output bag `.zip` written by `BagCreator`, single writer, path supplied by the
    caller; and the extracted bag directory written by `BagReader`, single writer, into `outputDir` when it is
    given, otherwise into a scoped temporary directory deleted when the scope closes.
    - Unit tests are colocated and exercise both the public `BagIt` object and the `internal/*` classes
        directly, which is same-module, not a reach-in. No dedicated README or ADR exists; the bag layout
        clients see is documented in `docs/03-endpoints/api-v3/project-migration.md`.
- **Fingerprint**: `3919d950f6b1`

### jwt

- **Paths**: `modules/jwt/**`
- **Purpose**: Minimal JWT mechanics: an HS256 codec for encode, decode and verify, and Ed25519 (`EdDSA`)
    verification for service tokens. A pure leaf library with no bounded context; it implements the token
    mechanics that webapi-infrastructure's `JwtService`, ingest's `AuthService` and webapi-security's
    `ServiceTokenVerifier` build on. It never signs with a private key in main code.
- **Key entities**: `JwtCodec`, `EdDsaJwt`, `JwtClaim`, `JwtHeader`, `Ed25519TestSigner` (test-only)
- **Public interface**: `JwtCodec.encode`, `JwtCodec.decode`, `JwtCodec.decodeAll` (returns
    `Try[(JwtHeader, JwtClaim, String)]` and validates signature, `alg=HS256`, expiration and optional issuer
    and audience); `EdDsaJwt.peekHeader` (unverified, for routing and key lookup), `EdDsaJwt.Algorithm` (the
    exact `alg` string the router compares against) and `EdDsaJwt.verify(token, key)` (exact `alg=EdDSA`, no
    `crit`, Ed25519 key, 64-byte signature; checks no claim); `JwtClaim` (`+`, `toJson`, `fromJsonString`);
    `JwtHeader.fromJsonString` (with `kid` and a `crit` presence flag). The `testonly` target
    `//modules/jwt:testkit` (`src/testkit`) holds `Ed25519TestSigner` for the jwt, webapi and e2e tests. There
    is no `internal/` package.
- **Local-context kit**:
    - `modules/jwt/BUILD.bazel`
    - `modules/jwt/src/main/scala/org/knora/jwt/JwtCodec.scala`
    - `modules/jwt/src/main/scala/org/knora/jwt/EdDsaJwt.scala`
    - `modules/jwt/src/main/scala/org/knora/jwt/JwtClaim.scala`
    - `modules/jwt/src/main/scala/org/knora/jwt/JwtHeader.scala`
    - `modules/jwt/src/testkit/scala/org/knora/jwt/Ed25519TestSigner.scala`
    - `docs/adr/0014-service-identity-for-exports.md`
    - Sufficiency gap: the consumer-side policy (secret, issuer, audience and claim checks) lives in
        `slice/infrastructure/JwtService.scala`, `modules/ingest/src/main/scala/swiss/dasch/api/AuthService.scala`
        and `slice/security/ServiceTokenVerifier.scala`, outside the seven-file budget.
- **Depends on**: build-toolchain; testkit, test scope only (`//modules/test-runner` in `:test`). No other
    inventory component; `zio`, `zio-json` and `zio-streams` only, the last pulled in solely because
    `zio-json`'s public API references `ZStream` and `ZPipeline`.
- **Used by**: webapi-infrastructure (`JwtService`: `JwtCodec`, `JwtClaim`, `JwtHeader`), webapi-security
    (`ServiceTokenVerifier`: `EdDsaJwt`, `JwtClaim`; `AuthenticatorLiveSpec` and `ServiceTokenVerifierSpec`
    sign through `:testkit`), webapi-api (`V3BaseEndpoint`, `EdDsaJwt.peekHeader` for routing;
    `V3BaseEndpointSpec` through `:testkit`), ingest (`AuthService`, test `SpecJwtTokens`), test-it (`SipiIT`,
    minting test tokens), test-e2e (`ExportServiceTestKey`, through `:testkit`, used by
    `ExportServiceIdentityE2ESpec`).
- **Boundary rules**:
    - The secret key is accepted as `Array[Byte]`, not `String`, so key material is not retained in
        immutable, non-clearable JVM strings - enforcement: docs-only (a doc comment, not statically checked).
    - `decodeAll` hard-requires the `exp` claim and an `HS256` `alg`; tokens missing either fail closed -
        enforcement: static-analysis (`JwtCodecSpec`: missing expiration, missing and unsupported algorithm).
    - `decodeAll` rejects an EdDSA-signed token, so a service token gets 401 on every HS256 path, ingest
        included - enforcement: static-analysis (`JwtCodecSpec`).
    - `EdDsaJwt.verify` checks the signature only; every claim check is the caller's, and only
        `ServiceTokenVerifier` calls it - enforcement: review.
    - Signing code is test-only (`src/testkit`, `testonly = True`) - enforcement: structure.
    - There is no `internal/` package, so there is nothing to reach into; all main files are the public
        surface - enforcement: structure.
    - Wiring: no shared inventory. A single Bazel leaf target added as a `deps` entry in each consumer's
        `BUILD.bazel`.
- **Durable state**: none. The library is stateless; tokens are produced and consumed in memory, and any
    persistence of issued tokens belongs to webapi or ingest.
    - Three consumers wrap it, each with its own policy. `JwtService` and ingest's `AuthService` wrap
        `JwtCodec` with their own secret, issuer and audience. `ServiceTokenVerifier` wraps `EdDsaJwt` with
        the trusted keys and claim checks of ADR-0014. The module itself carries no service identity or
        config.
    - Colocated docs: no README. `docs/adr/0014-service-identity-for-exports.md` is the decision record for
        `EdDsaJwt` and names `modules/jwt` as the leaf for JWT mechanics.
- **Fingerprint**: `b6dfefea8fc8`

### shacl-validator

- **Paths**: `modules/shacl-validator/**`
- **Purpose**: Pure library wrapping TopBraid SHACL and Apache Jena to validate loaded RDF, ontology shapes
    first then data shapes, returning a Turtle validation report on failure. No bounded context of its own;
    it is the RDF-platform primitive webapi-export's migration import and bulk data import paths use to gate
    incoming project data.
- **Key entities**: `ShaclValidator`, `RdfData`, `RdfGraphs`, `ShaclShapes`, `ShaclValidationError`
- **Public interface**: `ShaclValidator.validate(graphs, shapes)`, returning `IO[ShaclValidationError, Unit]`;
    the input ADT `RdfData` (`TurtleFile`, `NQuadFile`, `InMemoryTurtle`, `InMemoryNQuad`); and
    `ShaclValidationError` (`LoadingError`, `OntologyValidationError`, `DataValidationError`). One file, no
    `internal/` package.
- **Local-context kit**:
    - `modules/shacl-validator/BUILD.bazel`
    - `modules/shacl-validator/src/main/scala/org/knora/shacl/ShaclValidator.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/ProjectMigrationImportValidator.scala`
    - `modules/shacl-validator/src/test/resources/shacl/test-onto-shapes.ttl`
    - `modules/shacl-validator/src/test/scala/org/knora/shacl/ShaclValidatorMemorySpec.scala`
- **Depends on**: build-toolchain; testkit, test scope only (`//modules/test-runner` in `:test` and
    `:memory_test`). No other inventory component; `zio`, `jena-core`, `jena-arq` and `org.topbraid:shacl`
    only.
- **Used by**: webapi-export (`ProjectMigrationImportValidator`, used by the migration import with
    `ImportMode.Migration` and by `ProjectDataImportService`'s bulk data import with `ImportMode.BulkData` and
    the `ProjectOntologyShapes` Turtle; test `ValueHasXmlShaclRegressionSpec` calls `ShaclValidator`
    directly). Planned: bulk-import (ADR-0016 decision 2 keeps the whole-payload `ProjectOntologyShapes`
    validation before its pivot).
- **Boundary rules**:
    - Two-phase validation is fixed in order: ontology graphs against ontology shapes must conform before
        data graphs and data shapes are even loaded - enforcement: structure (a sequential `for`
        comprehension in `validate`, not parameterizable by callers).
    - Validation runs on a plain Jena model, never an inference model: an inference model's heap grows with the
        data and runs out of memory on large imports. Both import modes, migration and webapi-export's bulk
        data import, go through it. Class targets and `sh:class` still match subclass instances through the
        loaded `rdfs:subClassOf` triples - enforcement: static-analysis (`memory_test` runs
        `*MemorySpec.scala` under `-Xmx256m` with `-XX:+ExitOnOutOfMemoryError`; it is in `just test-unit`
        and in `scalafmt_targets`).
    - `NQuadFile` and `InMemoryNQuad` input must contain triples belonging to exactly one named graph and
        none in the default graph, or loading fails with `LoadingError` - enforcement: static-analysis
        (checked in `streamNQuads`, pinned by `ShaclValidatorSpec`'s "NQuad single-graph check" suite).
    - Validation reports are trimmed to the report node and its `sh:result` objects before serialization, so
        a failure does not leak the whole data model into the report - enforcement: docs-only (an inline
        comment, not directly tested).
    - Wiring: no shared inventory. A single Bazel leaf target added as a `deps` entry in
        `modules/webapi/BUILD.bazel`; one main-source caller, no registry.
- **Durable state**: none. Validation runs against in-memory Jena models built per call, with no writes to
    disk or Fuseki; it only reads the caller-supplied `RdfData` paths.
    - Unit tests are colocated and exercise the module purely through `ShaclValidator.validate`; no
        reach-past-interface observed. There is no dedicated README or ADR; ADR-0016 records only a
        consumer's plan. The shape files the caller loads (`shacl/*.ttl`) sit in webapi-ontology's Paths.
- **Fingerprint**: `6e5b1134eb6e`

### sparql-builder

- **Paths**: `modules/sparql-builder/**`
- **Purpose**: The in-house `sparql"..."` string interpolator, `Fragment` monoid and validated typed values
    (`Iri`, `Variable`, `BlankNode`, `Literal`) for injection-safe SPARQL construction. It is the RDF
    platform's query-building primitive: pure text rendering, no domain context.
- **Key entities**: `SparqlValue`, `Interpolatable`, `Iri`, `Variable`, `BlankNode`, `Literal`, `Fragment`,
    `Fragments`, `SparqlInterpolator`
- **Public interface**: the `sparql""` interpolator, a plain `StringContext` extension whose holes are typed
    `Interpolatable` (`SparqlValue | Fragment`) and which produces a `Fragment`; `Fragment.render` /
    `renderLn` / `++` / `when` / `unless` / `joinLines` / `raw` / `join` / `combine` / `combineAll` /
    `empty`, and `Option.whenSome`; the `Fragments` combinators `optional`, `union`, `graph`, `filter`,
    `filterIn`, `filterNotExists`, `minus`, `bind`, `values`, `combine` and `subquery`;
    `Iri.from` / `Iri.unsafeFrom`, `Variable(name)` / `Variable.from`, `BlankNode(label)` / `BlankNode.from`,
    `Literal.string` / `Literal.langString` / `Literal.typed` and the numeric, boolean, date-time and URI
    constructors. There is no `internal/` package; the `SparqlInterpolator` helper object and the
    `Fragment` part types are private to the package.
- **Local-context kit**:
    - `modules/sparql-builder/BUILD.bazel`
    - `modules/sparql-builder/src/main/scala/org/knora/sparqlbuilder/SparqlInterpolator.scala`
    - `modules/sparql-builder/src/main/scala/org/knora/sparqlbuilder/Fragment.scala`
    - `modules/sparql-builder/src/main/scala/org/knora/sparqlbuilder/Fragments.scala`
    - `modules/sparql-builder/src/main/scala/org/knora/sparqlbuilder/types.scala`
    - `modules/sparql-builder/README.md`
    - `docs/development/sparql-queries.md`
- **Depends on**: build-toolchain; testkit, test scope only (`//modules/test-runner` in `:test`). No other
    inventory component; zero main-source deps, with RDF4J's `sparqlbuilder` present only as a test-scope
    escaping oracle.
- **Used by**: 117 main-source importers of `org.knora.sparqlbuilder`: webapi-resources (53: 48 files under
    `slice/resources/repo`, plus `ReorderSlots`, `MetadataService`, `StandoffLink`, `LinksToErasedResourcesService` and `DescriptionValuesContractLive`), webapi-ontology (29
    files under `slice/ontology/repo`), webapi-admin (17: permission and legal-info services,
    the `ReplaceUserIri*` and `TopLeftCorrectionAction` maintenance actions, the `slice/admin/repo` queries and
    `*RepoLive` repos), webapi-triplestore (`TriplestoreService`, `TriplestoreServiceLive` and `RepositoryUpdater`), webapi-export
    (every query builder: `FindResourcesQueries`, `FindResourcesService`, `AdminDataQuery`, `AdminUsersQuery`,
    `PermissionDataQuery`, `ProjectDataGraphExistsQuery`, `ProjectListNodesQuery`, `ReferencedUserIrisQuery`),
    webapi-search (`SearchQueries`, `SearchFulltextQuery`, `DataGraphs` and the two
    `Get*GravsearchQuery` objects), webapi-standoff
    (`GetXslTransformationMetadataQuery`), webapi-security (`LoggedOutTokensLive`). Test scope: test-it (`StandoffLinkRefCountQuerySemanticsSpec`,
    `ValueHasXmlBackfillQuerySemanticsSpec`), test-e2e (`ValueHasXmlTestSupport`).
- **Boundary rules**:
    - New SPARQL query code uses the `sparql"..."` interpolator, not string concatenation - enforcement: review (`REVIEW.md`
        section SPARQL, `CONVENTIONS.md` section SPARQL). RDF4J `SparqlBuilder` is no dependency of webapi -
        enforcement: static-analysis (Bazel `deps`).
    - The interpolator accepts only `SparqlValue | Fragment` holes at compile time, so a bare `String` cannot
        be interpolated - enforcement: static-analysis (compile error on any other hole type).
    - The sole raw-text escape hatch is `Fragment.raw(...)`, and every use is meant to be auditable by
        grepping for it; outside the module there are three call sites, all in webapi-admin
        (`ViewRestrictionsRepo`, `AbstractEntityRepo`) - enforcement: review.
    - Escaping must match RDF4J's `Rdf.literalOf(...).getQueryString` byte for byte, pinned by
        `Rdf4jEscapingSpec`, and the injection-safety guarantees are pinned by `InjectionSafetySpec` -
        enforcement: static-analysis (CI test failure on drift).
    - Wiring: no shared inventory. A single Bazel leaf target; adoption per call site is
        `import org.knora.sparqlbuilder.*`, not a central registry.
- **Durable state**: none. The library only renders strings; execution and the triplestore belong to
    webapi-triplestore and fuseki.
    - Colocated docs: `modules/sparql-builder/README.md`, `docs/development/sparql-builder.md` (the
        decision record) and `docs/development/sparql-queries.md` (the query-writing guide).
    - Golden-file tests (the module's own `GoldenTest`, six snapshots under
        `src/test/resources`) snapshot rendered output for representative query shapes.
- **Fingerprint**: `ac70122b241e`

### testkit

- **Paths**:
    - `modules/testkit/**`
    - `modules/test-runner/**`
- **Purpose**: Shared test-support library, compile scope with no `src/test` of its own, that test-it and
    test-e2e depend on: base specs, testcontainer wiring, HTTP test clients, shared fixture data and
    in-memory OpenTelemetry assertions. `test-runner` is the standalone JUnit to ZIO Test bridge
    (`DspZTestJUnitRunner`) Bazel uses to execute every ZIO Test spec in this repo.
- **Key entities**: `E2EZSpec`, `GoldenTest`, `TestContainerLayers`, `FusekiTestContainer`,
    `SipiTestContainer`, `SharedVolumes`, `TestContainerOps`, `SharedTestDataADM`,
    `SharedOntologyTestDataADM`, `SharedListsTestDataADM`, `SharedPermissionsTestData`, `TestApiClient`,
    `TestAdminApiClient`, `TestDspIngestClient`, `TestClientsModule`, `TestDataFileUtil`, `InMemoryTracing`,
    `SpanAssertions`, `FileModels`, `OntologyModels`, `TestStringFormatter`, `DspZTestJUnitRunner`,
    `DspZTestRunnerBase`
- **Public interface**: `E2EZSpec` (the abstract base spec with a fixed `bootstrap`, `rdfDataObjects` and
    `e2eSpec`, and three override hooks: `otelLayer` for span capture, `sipiServiceLayer` for a Sipi double
    and `additionalLoggerLayer` for log capture; plus `E2EZSpec.Environment` and the
    `failsWithMessageEqualTo` / `failsWithMessageContaining` assertions); `GoldenTest` / `assertGolden` (an inline
    macro); `TestContainerLayers.all` / `.Environment` / `.ingestConfig`; `TestClientsModule.layer` /
    `.Provided`; the `testservices.Test*Client` family; the `sharedtestdata.*` objects; `InMemoryTracing.layer`
    / `.layerFor` / `.finishedSpans`; `SpanAssertions.*`; `models.filemodels.FileModels`; `TestStringFormatter.instance` / `.layer`; and
    `org.knora.testrunner.DspZTestJUnitRunner`, the `@RunWith` target every spec annotates with.
- **Local-context kit**:
    - `modules/testkit/BUILD.bazel`
    - `modules/testkit/src/main/scala/org/knora/webapi/E2EZSpec.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/core/TestContainerLayers.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/testservices/TestClientsModule.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/sharedtestdata/SharedTestDataADM.scala`
    - `modules/test-runner/src/main/scala/zio/test/junit/DspZTestRunnerBase.scala`
    - `CONVENTIONS.md`
    - Sufficiency gap: a change to `E2EZSpec.bootstrap` also needs
        `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala` (`remainingLayer`'s signature), and
        a container or tmpdir change needs `modules/test-it/BUILD.bazel`, whose tag and `_JVM_FLAGS` rationale
        test-e2e's BUILD delegates to.
- **Depends on**: webapi components, in-process. With source imports: webapi-app (`LayersLive.remainingLayer`,
    `Db.initWithTestData`, `DspApiServer.layerWith`, `AppConfig.projectAppConfigurations`), webapi-api
    (`ApiModule.layer` and the endpoint request and response types the test clients decode), webapi-common,
    webapi-security (`Authenticator`, `ScopeResolver`), webapi-infrastructure (`OtelSetup`,
    `CacheManager.clearAll()`, `JwtService`), webapi-triplestore (`RdfDataObject`), webapi-sipi-client
    (`SipiService`; `SipiServiceLive` is the default `E2EZSpec.sipiServiceLayer`), webapi-admin
    (`slice.admin.domain.model`, admin messages) and webapi-resources (`IiifImageRequestUrl`, resource and value
    messages in `FileModels`). At target level only, with no source import: webapi-ontology, webapi-standoff,
    webapi-search, webapi-export and webapi-fair. testkit wraps `//modules/webapi:webapi`, and `LayersLive`
    and `ApiModule.layer` compose them at runtime. Also ingest, in-process (`//modules/ingest` is a direct
    Bazel dep; `TestContainerLayers.ingestConfig` builds ingest's `Configuration` for `remainingLayer`); sipi
    and fuseki, local-substitutable (testcontainers; the Fuseki image is injected as `FUSEKI_IMAGE`); the
    shared test fixtures (`SharedTestDataADM`'s `RdfDataObject` paths and `TestDataFileUtil` read `test_data/**`
    by relative path); and build-toolchain. True-external: the local Docker daemon and testcontainers' Ryuk.
    `test-runner` is a separate leaf with zero webapi dependency (zio-test and junit only).
- **Used by**: test-it, test-e2e (both compile deps on `//modules/testkit`). The webapi unit-test target
    `//modules/webapi:test` (declared in webapi-app's BUILD) uses `//modules/test-runner` and the two narrow
    targets `//modules/testkit:contract_suites` and `//modules/testkit:string_formatter`, never all of testkit,
    and keeps its own `GoldenTest`. Through `//modules/test-runner` only: ingest, bagit, jwt, shacl-validator
    and sparql-builder.
- **Boundary rules**:
    - testkit must not import test-it or test-e2e; the direction is one-way - enforcement: structure (the
        Bazel `deps` graph has no back-edge).
    - testkit's own main-scope specs (`FileModelsSpec`, `TestContainerLayersSpec`) are not wired to any
        `scala_junit_test` target, so they are currently dead test code, flagged in its own BUILD.bazel
        comment; `InMemoryTracing` is instead tested from test-it (`InMemoryTracingSpec`) - enforcement:
        docs-only.
    - `scala_macro_library`, not `scala_library`, is required so `GoldenTest`'s inline macro carries real
        bytecode across the module boundary; a plain `scala_library` fails downstream macro expansion with
        `ClassFormatError` - enforcement: structure.
    - `test-runner` is intentionally a separate near-zero-dependency module and must not be folded into
        testkit, or the `testkit -> webapi -> {bagit,jwt,shacl-validator}` cycle returns - enforcement:
        structure.
    - A spec fails when anything in its run fails, also in its setup or teardown -
        enforcement: test (`DspZTestJUnitRunnerSpec`).
    - Every spec is a class annotated `@RunWith(classOf[DspZTestJUnitRunner])`. rules_scala's test discovery
        (`DiscoveredTestSuite.containsTests`) keeps only classes with `@RunWith` or JUnit `@Test` methods, so a
        spec without the annotation is skipped silently - enforcement: review (`CONVENTIONS.md` section Testing
        Conventions, `docs/development/code-conventions.md` § Testing, the `REVIEW.md` tests checkbox).
    - testkit relies on resources it does not own. `SharedVolumes.Images` copies the `/sipi/testfiles` classpath
        directory, and `SipiTestContainer` maps `/sipi.docker-config.lua`; each consumer supplies them from its
        own `src/test/resources` (test-it and test-e2e carry byte-identical copies). The `test_data/**` paths
        resolve only when the consumer declares `//test_data:integration_fixture_files` as `data` -
        enforcement: docs-only (nothing checks the copies agree; a missing file fails at test runtime).
    - Wiring: shared inventory. New shared fixtures and clients are added by extending the
        `SharedTestDataADM` family or `TestClientsModule.layer`'s composition chain, not by dropping a file
        at a reserved path; `E2EZSpec.bootstrap` is the single composition point every dependent spec
        inherits, varied only through its three hooks. `slice/common/api/TestCandidates.scala` is not shared:
        it is duplicated byte-for-byte in webapi's `src/test`, test-it and test-e2e.
- **Durable state**: none in a production store; on the developer's or runner's host:
    - `SharedVolumes.Images`: a fresh asset directory per test JVM under `$RUNNER_TEMP` or `java.io.tmpdir`.
        Writers: `Images.layer` (seeds it from `/sipi/testfiles`), the Sipi container (read-write bind mount)
        and in-process ingest (`TestContainerLayers.ingestConfig` points its `StorageConfig` here). The
        memoized copy is built in `Scope.global`, so `createTempDirectoryScoped` never deletes it. Ryuk reaps
        only the containers at JVM exit, not the directory.
    - `SharedVolumes.Storage` is the storage location, `webapi_tmp` in `java.io.tmpdir`, which
        `DspZTestJUnitRunner` creates and repoints to
        the stable `~/.cache/dsp-api-test-tmp` (from `-Ddsp.test.tmpdir.in-home`). It is shared by every
        container-backed target and every run. Writers: in-process dsp-api and ingest; testcontainers' classpath
        resource extraction writes to the tmpdir itself. That sharing is
        why test-it and test-e2e carry the `exclusive` tag.
    - Golden files are written only by `GoldenTest.assertGolden` in rewrite mode (`rewrite`, `rewriteAll` or
        `GOLDEN_REWRITE`), into the calling module's `src/test/resources`; test-it and test-e2e own them.
    - `SipiTestContainer` reads `imageVersion` (`SIPI_VERSION`, or `BuildInfo.version` on CI) but runs the
        hard-coded `daschswiss/knora-sipi:latest`, so the setting has no effect.
- **Fingerprint**: `a08ea7806ee7`

### test-it

- **Paths**: `modules/test-it/**`
- **Purpose**: Docker-backed integration test module. Most specs run against real Fuseki and Sipi
    testcontainers but call into responders and services in-process, past the HTTP interface; a minority are
    in-JVM specs that start no container. The layout mirrors the legacy `responders/`, `messages/` and `store/`
    package tree it exercises rather than an endpoint-shaped one, plus query-semantics specs under `slice/**`
    placed in their production packages.
- **Key entities**: `E2EZSpec` (inherited), `OntologyResponderV2Spec`, `ResourcesResponderV2Spec`,
    `ValuesResponderV2Spec`, `StandoffResponderV2Spec`, `SearchResponderV2Spec`,
    `SearchResponderV2GravsearchSpanE2ESpec`, `SearchResponderV2StageSpanSpec`,
    `GravsearchToPrequeryTransformerE2ESpec`, `GravsearchToCountPrequeryTransformerE2ESpec`,
    `AddCardinalitiesToClassSpec`, `CardinalityHandlerE2ESpec`, `ListsResponderSpec`,
    `PermissionsResponderSpec`, `AssetPermissionsResponderSpec`, `ProjectRestServiceSpec`,
    `TriplestoreServiceLiveSpec`, `SanitizedSpanSpec`, `StandoffLinkRefCountQuerySemanticsSpec`,
    `ProjectDataGraphExistsSemanticsSpec`, `GetStandoffTagByUUIDQuery`, `SipiIT`
- **Public interface**: none. This is a leaf test target with no downstream dependents. Each spec is a class
    annotated `@RunWith(classOf[DspZTestJUnitRunner])`, either `extends E2EZSpec` (42, container-backed) or
    `extends ZIOSpecDefault` (16: 15 in-JVM specs, and `SipiIT`, which starts its own Sipi container
    against a WireMock `MockDspApiServer`).
- **Local-context kit**:
    - `modules/test-it/BUILD.bazel`
    - `modules/testkit/src/main/scala/org/knora/webapi/E2EZSpec.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/core/TestContainerLayers.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/sharedtestdata/SharedTestDataADM.scala`
    - `modules/test-it/src/test/scala/org/knora/webapi/responders/v2/ontology/AddCardinalitiesToClassSpec.scala`
    - `CONVENTIONS.md`
    - `justfile`
- **Depends on**: testkit, including test-runner (in-process). All fourteen webapi components at target level
    through `//modules/webapi`, in-process: webapi-app, webapi-api, webapi-common, webapi-security,
    webapi-infrastructure, webapi-triplestore, webapi-sipi-client, webapi-admin, webapi-ontology,
    webapi-resources, webapi-standoff, webapi-search, webapi-export, webapi-fair. Source code reaches all but
    webapi-sipi-client and webapi-fair. For example, `ValuesResponderV2Spec` imports webapi-search's
    `GetResourceWithSpecifiedPropertiesGravsearchQuery`, `GravsearchInferencePipelineTestSupport` builds
    `SearchResponderV2Live`, and `ProjectDataGraphExistsSemanticsSpec` sits in webapi-export's package. Also
    sipi and fuseki, local-substitutable (testcontainers); ingest, in-process (only through `E2EZSpec`'s
    `remainingLayer`, no source import); jwt (`SipiIT` mints test tokens; no direct Bazel dep, it reaches the
    classpath transitively); sparql-builder (`Iri` in `StandoffLinkRefCountQuerySemanticsSpec` and
    `ValueHasXmlBackfillQuerySemanticsSpec`); the shared test fixtures via
    `//test_data:integration_fixture_files` (`data`, loose files at their repo-relative runfiles path); and
    build-toolchain. True-external: the local Docker daemon, WireMock and XMLUnit.
- **Used by**: none; this is a leaf.
- **Boundary rules**:
    - Calling past the public HTTP and RestService surface straight into responders is this module's purpose,
        not a violation to fix. `AddCardinalitiesToClassSpec` imports
        `org.knora.webapi.responders.v2.OntologyResponderV2` and invokes it via `ZIO.serviceWithZIO`,
        `CardinalityHandlerE2ESpec` does the same with `CardinalityHandler`, and the resource, value, standoff
        and search responder specs do the same. It does couple these specs to responder internals; REST-contract
        coverage of the same behavior lives in test-e2e - enforcement: docs-only.
    - Some specs and helpers sit in other components' production package namespaces: `GetStandoffTagByUUIDQuery`
        and the `*SemanticsSpec`s in `slice/resources/repo`, and `ProjectDataGraphExistsSemanticsSpec` in
        `slice/export/domain` - enforcement: docs-only.
    - The 15 in-JVM `ZIOSpecDefault` specs share the Docker target and its `exclusive` serialization. About 8
        of them reference no testkit code. Several read loose `test_data/**` files (among them
        `KnoraResponseV2Spec`, `XMLUtilSpec` and `RdfFormatUtilSpec`), which only the `integration_fixture_files` data dependency provides, and
        webapi's unit target's scoped `//test_data:fixtures` does not (`CONVENTIONS.md` section Testing
        Conventions, test locations) - enforcement: docs-only.
    - Every target here is Docker-required and carries `requires-network`, `no-sandbox`, `no-remote` and
        `exclusive` - enforcement: review (the BUILD.bazel comment mandates it for any future
        Docker-testcontainers target).
    - `SearchResponderV2GravsearchSpanE2ESpec` builds in its own `scala_junit_test` (`test_gravsearch_span`),
        isolated from `test`, so no other spec's spans land in the in-memory OpenTelemetry exporter it installs
        through `E2EZSpec.otelLayer` - enforcement: structure (a separate Bazel target and JVM).
    - test-it must not run concurrently with test-e2e or `test_gravsearch_span`, because of the fixed port
        and shared stable tmpdir - enforcement: structure (the `exclusive` tag serializes them).
    - Target (ADR-0011 decision 2): each provider contract ships a `<Contract>InMemory` double and a contract
        suite run against both the real implementation and the double. The first is
        `DescriptionValuesContract`: its suite and fixture live in testkit (`slice/resources/contract`) but in
        their own target `//modules/testkit:contract_suites`, which `//modules/webapi:test` depends on to run
        the suite against `DescriptionValuesContractInMemory` (webapi test scope, with its spec); the Live spec
        runs the same suite against Fuseki in test-it. webapi's tests must not depend on all of
        `//modules/testkit`: both define `org.knora.webapi.GoldenTest`, in different shapes, and the clash
        breaks every golden spec at runtime - enforcement: review. For the same reason the shared test instance
        of `StringFormatter`, `TestStringFormatter`, has its own target `//modules/testkit:string_formatter`.
    - Wiring: shared inventory. New specs are `*Spec`, `*IT` or `*Test`-suffixed files picked up by the
        `scala_junit_test` `srcs` glob; the only per-file registration is the exclude list for the isolated
        Gravsearch-span spec.
- **Durable state**: the Fuseki triplestore in the memoized `FusekiTestContainer`, one per test JVM. Writers:
    `Db.initWithTestData`, which resets it per spec class; the responders under test; and specs that issue
    `Update`s directly (`TriplestoreServiceLiveSpec`, `LoadOntologiesSpec`, `ServeStoredXmlParitySpec` and the
    `*SemanticsSpec`s). Also the Sipi and ingest asset volumes under `SharedVolumes.Images` / `Temp`, with
    writers as in testkit's entry. No production datastore is touched.
    - The 66 golden prequery snapshots under
        `src/test/resources/org/knora/webapi/messages/util/search/gravsearch/prequery` (57
        `GravsearchToPrequeryTransformerE2ESpec*`, 9 `GravsearchToCountPrequeryTransformerE2ESpec*`) have a
        single writer: `GoldenTest.assertGolden` in rewrite mode. Both specs extend `E2EZSpec`, so the
        `just test-gravsearch-prequery` recipe's "needs no Docker images" note is wrong.
    - `_DATA` in BUILD.bazel double-includes `src/test/resources`, once via the fixtures glob and once via
        the resources jar, because `GoldenTest.assertGolden`'s macro does a raw filesystem check keyed off
        the compiler's source-file path, which a jar-only resource does not satisfy.
- **Fingerprint**: `e9c679e0e465`

### test-e2e

- **Paths**: `modules/test-e2e/**`
- **Purpose**: Black-box HTTP integration test module. Specs run against real Fuseki and Sipi
    testcontainers plus an in-process API server, which also serves ingest under `/ingest/`, driving it
    through `TestApiClient` and `TestAdminApiClient` over HTTP; a few specs reach in-process for setup or
    verification (see Boundary rules). The layout is `e2e/` for legacy REST-route specs, `e2ez/` for newer
    `E2EZSpec`-based specs and their support helpers, `it/v2/` for v2 endpoint specs, `slice/**` for per-slice
    endpoint specs, and one root-package spec, `ProjectEraseIT`.
- **Key entities**: `E2EZSpec` (inherited), `CORSSupportE2ESpec`, `InstanceChecker`, `AdminFilesE2ESpec`,
    `OntologiesEndpointsE2ESpec`, `ResourcesRouteV2E2ESpec`, `SearchEndpointsGetSearchE2ESpec`,
    `SearchEndpointsPostGravsearchE2ESpec`, `SegmentE2EZSpec`, `SearchE2EZSpec`,
    `KnoraSipiIntegrationV2ITSpec`, `StandoffEndpointsE2ESpec`, `LegalInfoE2ESpec`, `ResourcesInfoE2ESpec`,
    `KnoraBaseJsonModels`, `ValueHasXmlTestSupport`, `LinkTestSupport`, `ProjectExportTestSupport`, `EndpointPolicyE2ESpec`,
    `AuthorizationMatrixE2ESpec`, `BulkImportParityE2ESpec`, `BulkImportParityFakeSipiService`,
    `ManagementEndpointsE2ESpec`, `RawHeadOnlyPost`, `ValuesEndpointsE2ESpec`,
    `StandoffLinkRefCountScenariosE2ESpec`, `FairEndpointsE2ESpec`, `IngestEndpointsE2ESpec`, `ProjectEraseIT`
- **Public interface**: none. A leaf test target with no downstream dependents; each spec is a
    `class extends E2EZSpec` annotated `@RunWith(classOf[DspZTestJUnitRunner])` (85 classes; no spec
    extends `ZIOSpecDefault`).
- **Local-context kit**:
    - `modules/test-e2e/BUILD.bazel`
    - `modules/testkit/src/main/scala/org/knora/webapi/E2EZSpec.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/testservices/TestApiClient.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/testservices/TestClientsModule.scala`
    - `modules/test-e2e/src/test/scala/org/knora/webapi/e2ez/SearchE2EZSpec.scala`
    - `CONVENTIONS.md`
    - `justfile`
- **Depends on**: testkit (`E2EZSpec` boots `DspApiServer` plus `ApiModule.layer` and
    `TestClientsModule.layer`), test-runner, and all fourteen webapi components at target level through
    `//modules/webapi`: webapi-app, webapi-api, webapi-common, webapi-security, webapi-infrastructure,
    webapi-triplestore, webapi-sipi-client, webapi-admin, webapi-ontology, webapi-resources, webapi-standoff,
    webapi-search, webapi-export and webapi-fair (`FairEndpointsE2ESpec`, over HTTP only). These are mostly
    reached through webapi-api's endpoint surface over HTTP. In-process source imports reach webapi-app
    (`core.State`), webapi-admin (domain services), webapi-triplestore (`TriplestoreService`), webapi-resources
    (`StandoffLinkRefCountQuery`), webapi-search (`GetResourceWithSpecifiedPropertiesGravsearchQuery`),
    webapi-export (`slice.export.domain` types), webapi-standoff (`StandoffMappingService`), webapi-ontology
    (`OntologyResponderV2`), webapi-sipi-client (`SipiService`, which `BulkImportParityFakeSipiService`
    implements), webapi-security, webapi-infrastructure and webapi-common. Also sipi and fuseki,
    local-substitutable (testcontainers); ingest (served in-process under `/ingest/`; `IngestEndpointsE2ESpec`
    imports `swiss.dasch.api.ProjectsEndpointsResponses`); bagit (`ProjectMigrationExportE2ESpec`,
    `ExportServiceIdentityE2ESpec`, `ValueHasXmlOnResourceCreateE2ESpec`); jwt (`//modules/jwt` and
    `//modules/jwt:testkit`; `ExportServiceTestKey` signs with `Ed25519TestSigner`); sparql-builder
    (`ValueHasXmlTestSupport`); the shared test fixtures via `//test_data:integration_fixture_files`; and
    build-toolchain. True-external: the local Docker daemon and XMLUnit.
- **Used by**: none; this is a leaf.
- **Boundary rules**:
    - Specs go through `TestApiClient` or `TestAdminApiClient` over HTTP, never importing a responder,
        `*Live` or repo class directly - enforcement: review (no compiler check). Currently violated by
        `ProjectEraseIT`, which calls `OntologyResponderV2.createOntology` and admin domain services for setup;
        `ValueHasXmlTestSupport`, which imports webapi-resources' `StandoffLinkRefCountQuery`; and
        `ValuesEndpointsE2ESpec`, which imports webapi-search's `GetResourceWithSpecifiedPropertiesGravsearchQuery`.
        Other in-process reaches, all for setup or verification: `TriplestoreService` `Update`s in
        `ValueHasXmlTestSupport`, `ValuesEndpointsE2ESpec`, `BulkImportParityE2ESpec` and the
        `MaintenanceReplaceUserIri*` specs; `ManagementEndpointsE2ESpec` writes `State`;
        `BulkImportParityE2ESpec` reads `UserService`; `RawHeadOnlyPost` reads
        `ProjectDataImportService.maxPayloadBytes`; the v3 project specs import `DataTaskId` / `DataTaskStatus`.
    - Endpoint authorization is pinned here. `EndpointPolicyE2ESpec` fails for an endpoint without a policy
        unless it is listed in `endpoints-without-policy.txt`. `AuthorizationMatrixE2ESpec` fails for a
        role-based endpoint without a row or an exemption - enforcement: static-analysis (tests that pin
        behaviour; they run in `just test-e2e` and CI, not `just test-unit`).
    - A spec without `@RunWith(classOf[DspZTestJUnitRunner])` never runs under Bazel (see testkit) -
        enforcement: review.
    - Targets carry `requires-network`, `no-sandbox`, `no-remote` and `exclusive`, for the same Docker,
        fixed-port and shared-tmpdir reasons as test-it - enforcement: review (the BUILD.bazel comment
        delegates the rationale to test-it's).
    - It cannot run concurrently with test-it or `test_gravsearch_span` - enforcement: structure (the
        `exclusive` tag).
    - Wiring: shared inventory. New specs are `*Spec`, `*IT` or `*Test`-suffixed files anywhere under
        `src/test/scala/**`, picked up by a single glob-based `scala_junit_test` target with no per-file
        registration and no target split.
- **Durable state**: the Fuseki triplestore in the memoized `FusekiTestContainer`, one per test JVM. Writers:
    `Db.initWithTestData` (reset per spec class), the application under test, and the direct `Update`s listed
    above. Also the Sipi and ingest asset volumes under `SharedVolumes.Images` / `Temp`, with writers as in
    testkit's entry. No production datastore is touched.
    - `src/test/resources/endpoints-without-policy.txt` is a shrink-only baseline whose size is pinned by
        `EndpointPolicyE2ESpec.baselineSize`. Its single writer is a hand edit that removes lines and lowers
        `baselineSize` in the same commit (`CONVENTIONS.md` section API layer).
    - The three `ExportEndpointsE2ESpec*.txt` golden snapshots under
        `src/test/resources/org/knora/webapi/slice/resources/api` have a single writer: `GoldenTest.assertGolden`
        in rewrite mode.
    - `bulk-import-parity/**` and `bulk-import-violations/**` fixtures live locally under
        `src/test/resources/test_data/`, not in the shared repo-root `test_data/`, consistent with the "prefer
        self-contained fixtures" guidance.
    - There is no span-isolation split here, because no test-e2e spec overrides `E2EZSpec.otelLayer`. Two
        other hooks are overridden. `BulkImportParityE2ESpec` replaces `sipiServiceLayer` with
        `BulkImportParityFakeSipiService`, so it never reaches a real dsp-ingest.
        `MaintenanceCheckStandoffLinkRefCountsE2ESpec` adds a capturing logger via `additionalLoggerLayer`.
- **Fingerprint**: `f4d83799bb0c`

### build-toolchain

- **Paths**:
    - `MODULE.bazel`
    - `MODULE.bazel.lock`
    - `BUILD.bazel`
    - `maven_install.json`
    - `.bazelrc`
    - `.bazelversion`
    - `.bazelignore`
    - `.bazelproject`
    - `flake.nix`
    - `flake.lock`
    - `.envrc`
    - `.env.example`
    - `justfile`
    - `tools/**`
    - `bazel/**`
    - `platforms/**`
    - `.github/**`
    - `.scalafmt.conf`
    - `.editorconfig`
    - `.dockerignore`
    - `.gitignore`
    - `.git-blame-ignore-revs`
    - `.markdownlint.yml`
    - `.commitlintrc.yml`
    - `.worktreeinclude`
    - `.mcp.json`
    - `.claude/**`
    - `eng.yaml`
    - `version.txt`
    - `CHANGELOG.md`
    - `LICENSE`
- **Purpose**: Not a bounded context. This is the cross-cutting build, CI and dev-environment substrate the
    whole monorepo, every Bazel module and all four OCI images, is built, formatted, linted, versioned and
    released through. It underpins Application composition operationally without hosting domain logic.
- **Key entities**: `bazel_dep`, `scala_config`, `scala_deps`, `image_versions`, `FUSEKI_DIST_VERSION`,
    `buildinfo`, `oci_config_label`, `ext_scalafmt`, the wrapped `scala_library` / `scala_binary` macros in
    `tools/scalafmt/defs.bzl`, `spdx_header_check`, `no_relative_imports`, `check_authz`, `api_imports`,
    `gravsearch_prequery_seam`, `require-bazel`, `scalafmt_targets`, `workspace_status.sh`, the `bazel-rbe`
    composite action, `.github/change-filters.yml` (`api`, `api_docs_input`, `app`, `docs`), the
    `commit-lint` composite action
- **Public interface**: `just <recipe>`, the sole entry point, enumerated by `just --list` (`fmt`, `check`,
    `header-fix`; `test`, `test-unit`, `test-it`, `test-e2e`, `test-ingest`, `test-gravsearch-prequery`,
    `test-scripts`; `commit-lint`; `docker-build*`, `docker-publish*`; the `stack-*` lifecycle; `init-db-*`
    and `db-dump`; `run-with-dev-db`; `metals-bootstrap`; `docs-*`; `structurizer`; `clean*`); the
    `scala_library` / `scala_binary` / `scala_macro_library` / `scala_junit_test` drop-in replacements in
    `tools/scalafmt/defs.bzl` that every module BUILD file loads; the `buildinfo` and `oci_config_label`
    rules in `//tools/buildinfo:defs.bzl`; and the exported labels `//:maven_install.json`,
    `//:.scalafmt.conf` and `//:docs/03-endpoints/ingest.md`.
- **Local-context kit**:
    - `MODULE.bazel`
    - `justfile`
    - `.bazelrc`
    - `tools/license/BUILD.bazel`
    - `tools/lint/BUILD.bazel`
    - `.github/workflows/build-and-test.yml`
    - `docs/development/rbe.md`
    - Sufficiency gap: `CONVENTIONS.md` carries the build, format and lint conventions agents must follow, and
        `.github/change-filters.yml` decides which CI suites a change runs; both are needed alongside the
        seven above.
- **Depends on**: none inside the inventory. It consumes the Bazel Central Registry, Maven Central (through Google's
    mirror first, `bazel/downloader.cfg`), the NativeLink RBE backend `dasch-remotebuild-prod-01` (remote-owned,
    provisioned in separate ops repositories), GitHub Actions, release-please, commitlint-rs, and Nix with nixpkgs.
    The license and lint targets read every Scala module's `license_srcs` filegroup, and `tools/lint` encodes webapi
    package paths (`slice/api`, the prequery seam in `SearchResponderV2Live`); these are build-time reach-ins, not
    recorded as edges. `just test-unit` also runs frontend's `//frontend/tools/openapi:openapi_files_test`, and
    `MODULE.bazel` loads frontend's Pixeleye browser extension (`//frontend/tools/pixeleye:browser.bzl`), two more
    such reach-ins.
- **Used by**: every other component, namely webapi-app, webapi-api, webapi-common, webapi-security,
    webapi-infrastructure, webapi-triplestore, webapi-sipi-client, webapi-admin, webapi-ontology,
    webapi-resources, webapi-standoff, webapi-search, webapi-export, webapi-fair, ingest, sipi, fuseki, bagit,
    jwt, shacl-validator, sparql-builder, testkit, test-it, test-e2e, docs, observability and frontend, and the planned
    bulk-import. All Bazel modules build via the `tools/scalafmt/defs.bzl` macros and are license- and lint-checked via
    `tools/license` and `tools/lint`; the image-building components consume `tools/oci`, `tools/buildinfo`
    and `tools/image_versions`.
- **Boundary rules**:
    - A new Bazel module is its own `BUILD.bazel` under `modules/<name>/`, discovered automatically by Bazel
        package scanning, with no central module registry - enforcement: structure.
    - Every Scala module must additionally be registered in three lists to be formatted, linted and
        license-checked: `scalafmt_targets` in the justfile, `_LICENSE_SRCS` in `tools/license/BUILD.bazel`
        and `_LINT_SRCS` in `tools/lint/BUILD.bazel`. A module missing from these silently skips `just fmt`
        and `just check` - enforcement: docs-only (no test fails if a module is omitted).
    - A `build-and-test.yml` job that only exercises the API declares `needs: changes` and guards with
        `!cancelled() && ... && needs.changes.outputs.api != 'false'` (`Docs Test` with `docs`); a required
        check is never scoped by a workflow-level `paths:` filter, because a workflow that never reports
        blocks the PR - enforcement: review.
    - `.github/change-filters.yml` sets the `changes` jobs' `app`, `api` and `docs` outputs for
        `build-and-test.yml` and `app-ci.yml`; a path the `api` filter does not exclude counts as an API
        change, a path is excluded only if no Bazel target, image or gated PR job reads it, and a `docs/`
        file the root `BUILD.bazel` exports is listed in `api_docs_input` - enforcement: review.
    - No top-level relative Scala imports; identifiers are fully qualified - enforcement: static-analysis
        (`//tools/lint:no_relative_imports`, part of `just check`).
    - Every Scala file carries an Apache-2.0 SPDX header - enforcement: static-analysis
        (`//tools/license:spdx_header_check`, part of `just check`).
    - Every GitHub Actions `uses:` of an action is a commit SHA with a `# <version>` comment, or a local
        `./` path; Dependabot moves the pins - enforcement: platform (the repository setting *Require actions
        to be pinned to a full-length commit SHA* fails the run); the version comment: review.
    - `-Wunused:all -Werror` turns unused imports and vals into build failures - enforcement:
        static-analysis (a compiler flag).
    - Every commit of a PR has a type from the `.commitlintrc.yml` allowlist and a scope; a new type needs a
        changelog section in `.github/release-please/config.json` too - enforcement: static-analysis (the
        `Commit hygiene` job and `just commit-lint`, which also check the commit count and a linear branch).
    - Dependency versions come only from `MODULE.bazel`'s `maven.install`, updated by hand, and the lock is
        re-pinned with `bazel run @unpinned_maven//:pin` - enforcement: docs-only.
    - RBE connection secrets never live in `.bazelrc`, where env vars are not expanded; flags are threaded
        per invocation by the `bazel-rbe` composite action into `just` recipes - enforcement: structure
        (`.bazelrc` has nowhere to put them, and `try-import user.bazelrc` is git-ignored).
    - Outside macOS, actions get Bazel's fixed strict `PATH` (`.bazelrc` sets `--action_env=PATH` for
        `build:macos` only), so the shared cache keys do not depend on the dev shell or the runner image; a
        Linux action that needs a tool gets it from its rule, never from an inherited `PATH` - enforcement:
        review.
    - The Docker and testcontainer suites are tagged `no-remote` and run with local Docker - enforcement:
        static-analysis (the Bazel tag excludes them from RBE and the remote cache).
    - Wiring: hybrid. Bazel module discovery is reserved-path, but tooling and CI coverage requires
        registering the new module in the three shared inventories named above.
- **Durable state**:
    - `MODULE.bazel.lock`, single writer: Bazel resolution, regenerated on `bazel_dep` or registry changes
        and committed.
    - `maven_install.json`, single writer: `bazel run @unpinned_maven//:pin`, run by hand after a
        `maven.install` change.
    - `version.txt`, `CHANGELOG.md`, `frontend/CHANGELOG.md`, `frontend/libs/dsp-js/CHANGELOG.md`,
        `frontend/package.json`, `frontend/libs/dsp-js/package.json`,
        `frontend/libs/vre/core/config/src/lib/app-version.ts` (`extra-files`) and
        `.github/release-please/manifest.json` (versions of the API, `frontend` and `frontend/libs/dsp-js`),
        single writer: release-please via the `create-release` workflow on push to `main` (configured in
        `.github/release-please/config.json`). Hand edits are a violation.
    - The CI repository cache, keyed on the `MODULE.bazel.lock` hash, not source-controlled.
    - Release flow: the `Commit hygiene` job (`commit-hygiene.yml`, `just commit-lint` locally, rules in
        `.commitlintrc.yml`; it also runs `just test-scripts`) checks every commit of a PR. Rebase merge
        puts each curated commit on `main` as its own `CHANGELOG.md` line; release-please opens or updates
        one release PR per component (API `v*`, `dsp-app-v*`, `dsp-js-v*`); the API's bumps `version.txt`,
        the manifest and `CHANGELOG.md`, and its `v*` GitHub Release triggers `publish-release.yml`, which
        builds and pushes the API's images; `dsp-app-v*` tags publish the app image (`app-deploy.yml`),
        `dsp-js-v*` tags the npm package (`release-dsp-js.yml`). The API package's `exclude-paths`
        lists `frontend` and `.github/release-please`, so a `dsp-app` or `dsp-js` release commit stays out of
        the API's `CHANGELOG.md`, and so does a commit that changes only the release-please config;
        release-please matches them as directory prefixes only, never single files. Rules:
        `docs/commit-conventions.md`.
    - `.claude/settings.json`, `.mcp.json` and `eng.yaml` configure the agent harness itself: the Metals MCP
        server, the permission lists and hooks, and the conventions, commands and reviewers eng skills
        bind per path. They affect agent behavior, not the build.
    - `.env.example` is the template for the git-ignored `.env` that only `just run-with-dev-db` reads.
- **Fingerprint**: `9a1af1bd8718`

### docs

- **Paths**:
    - `docs/**`
    - `mkdocs.yml`
    - `README.md`
    - `SECURITY.md`
    - `MODULARIZATION-PLAN.md`
    - exclude:
        - `docs/contexts/**`
- **Purpose**: Not a bounded context. The documentation surface for every bounded context and technical
    module: the public mkdocs site, the developer-facing convention docs `CLAUDE.md` and `CONVENTIONS.md`
    cite by path, the C4 architecture model in Structurizr DSL, the ADR log, the repo-only specs and
    learnings, and the security policy.
- **Key entities**: `mkdocs.yml` (`nav`, `exclude_docs`), `docs/adr/`, `workspace.dsl`, `users.dsl`,
    ADR-0001 through ADR-0016 (ADR-0011 cross-context access through provider contracts and consumer
    gateways, ADR-0016 Bulk Import as its own context run as a saga), `rbe.md`, `code-conventions.md`,
    `iri-handling.md`, `v3-iri-handling.md`, `value-types.md`, `metals-mcp.md`, `sparql-queries.md`,
    `sparql-builder.md`, `error-handling.md`, `shacl-shapes.md`, `text-value-type-parity.md`,
    `commit-conventions.md`, `fuseki-query-execution.md`, `observability/index.md`,
    `observability/instrumentation-recipe.md`, `docs/specs/`, `docs/learnings/`, `SECURITY.md`
- **Public interface**: the built mkdocs static site published to GitHub Pages by `publish-docs.yml`, and the
    individual `docs/development/*.md` pages that `CLAUDE.md` and `CONVENTIONS.md` cite as load-bearing
    references agents open before touching the areas they govern. `docs/03-endpoints/ingest.md` is also a
    build input, exported as `//:docs/03-endpoints/ingest.md` and read by `//modules/ingest:test`.
- **Local-context kit**:
    - `mkdocs.yml`
    - `docs/adr/0001-record-architecture-decisions.md`
    - `CLAUDE.md`
    - `CONVENTIONS.md`
    - `REVIEW.md`
    - `docs/architecture/workspace.dsl`
    - `docs/commit-conventions.md`
    - Sufficiency gap: `.markdownlint.yml` governs the CI lint every page must pass,
        `docs/observability/index.md` anchors the observability doc set, and adding an ADR also touches the
        `Decisions (ADR)` section of `mkdocs.yml`'s nav.
- **Depends on**: build-toolchain (the `docs-*` and `structurizer` recipes, the markdownlint step of
    `just check` with `.markdownlint.yml`, the `Docs Test` job of `build-and-test.yml` and
    `.github/workflows/publish-docs.yml`); mkdocs, mkdocs-material, Graphviz and Structurizr Lite as external
    tools. It describes content owned by every other component, which is a documentation relationship, not a
    code import.
- **Used by**: observability (the observability doc set explains what the dashboards visualize), ingest
    (`SupportedFileTypeSpec` reads `docs/03-endpoints/ingest.md` as Bazel `data` and checks its extension
    list against the supported types). The agent-context layer (`CLAUDE.md`, `CONVENTIONS.md`, `REVIEW.md`)
    points into `docs/development/**` and `docs/commit-conventions.md` by path; that is a cross-cutting concern, not a code edge.
- **Boundary rules**:
    - ADRs live in `docs/adr/` as `NNNN-slug.md`, numbered sequentially (ADR-0001 through ADR-0016) -
        enforcement: docs-only (no automated check; `/dune:dune-grill` continues from the highest number).
    - A changed decision is rewritten in place under the same number and filename, and the commit body states
        what the document said before and why (`docs/commit-conventions.md` § History lives in
        git, documents hold the current state); ADR-0011 was rewritten this way - enforcement: docs-only.
        Currently violated by ADR-0007, kept whole with status Superseded instead of being retired.
    - Every tracked markdown file passes the markdownlint step of `just check` - enforcement: static-analysis
        (`markdownlint-cli` from the Nix dev shell against `.markdownlint.yml`; the `CHANGELOG.md` files and
        `frontend/docs/`, which `just docs-lint` in `frontend/` lints, are excluded).
    - The legacy product name must not appear in human-readable doc prose; package and class names are
        exempt - enforcement: docs-only (stated in `CLAUDE.md`, no lint rule).
    - `docs/contexts/**` is out of scope for this component and belongs to the agent-context layer -
        enforcement: structure (the `exclude:` glob above).
    - `docs/specs/**` and `docs/learnings/**` are repo context, excluded from the site by `exclude_docs`.
        Specs are a sink: nothing outside `docs/specs/` links into one, and they are point-in-time records not
        rewritten to follow the code (`CLAUDE.md` § Specs, `commit-conventions.md`) - enforcement: review.
    - A `docs/` file a Bazel target reads is exported by the root `BUILD.bazel` and listed in
        `api_docs_input` in `.github/change-filters.yml`, or a change to it skips the API tests -
        enforcement: docs-only (comment in `BUILD.bazel`).
    - `mkdocs build --strict` fails on broken internal links and nav references - enforcement:
        static-analysis via `just docs-build` in the `Docs Test` job of `build-and-test.yml`, which runs on
        every PR the `docs` filter matches; `publish-docs.yml` runs only `docs-build-dependent` before deploy,
        which skips the ingest sub-book and does not pass `--strict`.
    - Wiring: shared inventory. A new page must be added to `mkdocs.yml`'s `nav` tree to appear in the built
        site, and a new ADR follows the `NNNN-slug.md` naming convention, is added to the `Decisions (ADR)`
        nav section and is cross-linked by hand.
- **Durable state**: the published GitHub Pages site, single writer `publish-docs.yml` on every push to
    `main`. No other writer path exists.
    - `MODULARIZATION-PLAN.md` sits at the repo root, not under `docs/`, outside the mkdocs site.
    - `docs/architecture/README.md` documents running Structurizr Lite locally against `workspace.dsl` and
        `users.dsl`; the C4 model has no CI validation.
- **Fingerprint**: `0398daf74a0c`

### observability

- **Paths**:
    - `grafana-dashboards/**`
    - `k6/**`
- **Purpose**: Not a bounded context. Cross-cutting operational tooling: version-controlled Grafana dashboard
    definitions on the v2 schema, synced read-only into Grafana Cloud via Git Sync, plus a k6 load-test
    script against the API health endpoint. It supports Operations and the `docs/observability/*` runbooks
    but hosts no domain code.
- **Key entities**: `_folder.json`, `spec.elements`, `spec.layout`, `spec.variables`, `metadata.name` as the
    dashboard UID, `dsp-api-response-duration.json`, `dsp-backend.json`, `dsp-gravsearch.json`,
    `dsp-route-usage.json`, `fuseki-triplestore.json`, `sipi-iiif-media-server.json`, the `grafanacloud-prom`,
    `grafanacloud-logs` and `grafanacloud-dasch-traces` datasource UIDs, `http_server_request_duration_seconds_*`,
    `tapir_request_duration_seconds_*`, `tapir_request_total`, `fuseki_request_duration_*`,
    `dsp_gravsearch_calls_total`, `dsp_gravsearch_duration_milliseconds_bucket`, `target_info`
- **Public interface**: none in-repo. The artifact is the JSON dashboard definitions themselves, consumed by
    Grafana Cloud's Git Sync provisioning, plus `k6/health.js` as a standalone `k6 run` script with no
    justfile wiring.
- **Local-context kit**:
    - `grafana-dashboards/README.md`
    - `grafana-dashboards/CLAUDE.md`
    - `grafana-dashboards/dsp-api/README.md`
    - `grafana-dashboards/sipi/sipi-iiif-media-server.json`
    - `grafana-dashboards/sipi/_folder.json`
    - `docs/observability/using-grafana.md`
    - `docs/observability/instrumentation-recipe.md`
    - Sufficiency gap: editing a different service's dashboard swaps in that service's JSON and `_folder.json`
        in place of the two sipi files listed here; a Gravsearch panel also needs
        `docs/observability/gravsearch-trace-runbook.md`.
- **Depends on**: docs (the observability doc set explains what these dashboards visualize), build-toolchain
    (the markdownlint step of `just check` is the only check touching these markdown files;
    `.github/change-filters.yml` and `eng.yaml` route changes here), and, as telemetry contracts read at run
    time through Grafana Cloud with no code import (remote-owned): webapi-app (`RequestMetrics` emits the
    `tapir_request_*` series of the Response Duration, Backend and Route Usage dashboards; `k6/health.js`
    loads the API's `/health` on port 3333), webapi-search (the `gravsearch` root span opened by `stageSpan`
    and its `gravsearch.query.shape` attribute, from which Alloy spanmetrics derives `dsp_gravsearch_*`, plus
    panel 7's Tempo query), webapi-infrastructure (`SanitizedSpan` sets the span status that the error and
    interrupt panels split on as `status_code`; `MetricsServer` serves the scraped `/metrics`),
    webapi-triplestore (`TriplestoreServiceLive` emits `fuseki_request_duration_*` for `dsp-backend.json`),
    fuseki (the dashboards read the OTLP `service.version` resource attribute the image emits), sipi (the OTLP
    set the deployed image emits; its metric inventory is the upstream Sipi server's `metrics.rs`, outside this
    repo), frontend (`dsp-route-usage.json`'s page-route allow-list is copied by hand from `RouteConstants` in
    `app-constants.ts`), and Grafana Cloud itself (remote-owned: Git Sync provisioning and the
    `grafanacloud-prom` / `grafanacloud-dasch-traces` / `grafanacloud-logs` datasources, the last carrying
    the Traefik access logs of ops-deploy's routers, provisioned outside this repo).
- **Used by**: nothing in-repo. Grafana Cloud pulls these files by Git Sync on every merge to `main`, which
    is an external consumer, not a code dependency.
- **Boundary rules**:
    - Dashboards synced from this folder are read-only in the Grafana UI; the only way to change them is
        editing the JSON here and merging to `main` - enforcement: structure (the Git Sync `Repository`
        resource has no `workflows:` entry, so no write-back path is configured; the resource lives
        Grafana-side, and the copy in `README.md` is for reference only).
    - Git Sync only pulls `main`, so a feature-branch edit reaches no Grafana instance until merged -
        enforcement: structure.
    - Each subdirectory becomes a top-level Grafana folder in folderless mode, and `metadata.name` is the
        dashboard UID and must stay stable across edits - enforcement: docs-only (a README convention, no
        schema validation in CI).
    - Sipi and Fuseki OTLP queries must be scoped by `service_name` and `deployment_environment_name` to
        avoid double-counting against a legacy Prometheus scrape pipeline that shares metric names -
        enforcement: docs-only (a documented gotcha, no query linter).
    - The `tapir_request_*` names and the `gravsearch` root span with its `gravsearch.query.shape` attribute,
        which the dashboards query, keep their names - enforcement: static-analysis on the emitter side only
        (`RequestMetricsSpec` in webapi-app, `SearchResponderV2GravsearchSpanE2ESpec` and
        `SearchResponderV2StageSpanSpec` in test-it pin the names; nothing checks the dashboards' queries).
    - `fuseki_request_duration_*` and the dsp-app page-route allow-list copied from `RouteConstants` have no
        pin, so a rename on the emitter side silently empties a panel - enforcement: docs-only.
    - Before committing, validate with `jq .` and cross-check every `layout` `ElementReference` against an
        `elements` key - enforcement: docs-only (a manual step, not automated).
    - No legacy product name in dashboard titles or descriptions - enforcement: docs-only.
    - Wiring: shared inventory by directory convention, not a registry file. A new dashboard category means
        creating `grafana-dashboards/<name>/`, adding a `_folder.json`, dropping dashboard JSON in and
        pushing to `main`; Grafana creates the folder on the next 60-second sync with no further registration.
- **Durable state**: the dashboard JSON files here are the single source of truth, single writer being
    whoever merges to `main`; the Grafana-side synced copies are a read-only projection, not a second writer.
    `k6/health.js` writes no state.
    - `k6/health.js` is not referenced by any justfile recipe, CI workflow or doc; confirm before assuming CI
        exercises it. `frontend/k6/**` and `frontend/docker-compose.observability.yml` are the app's own
        load-test and local telemetry tooling, owned by frontend, not this component.
    - `grafana-dashboards/CLAUDE.md` records extensive metric-naming tribal knowledge about the dual OTLP and
        legacy-scrape pipelines for sipi and fuseki, with no enforcement beyond a human reading it first.
        `eng.yaml`'s `grafana-dashboards/**` override loads it, the `eng:grafana-dashboards` pattern and the
        observability reviewer for agent work here.
    - No test or CI step reads the dashboard JSON. `.github/change-filters.yml`'s `api` filter excludes neither
        `grafana-dashboards/**` nor `k6/**`, so editing a dashboard runs the full API suites, none of which
        exercises it; `check-formatting` (ungated) lints the markdown.
    - `README.md` describes the Git Sync repository as `dsp-api-dashboards`, `target: folderless`, while
        `CLAUDE.md` names it `repository-48835de`, "VRE Dashboards", `target: folder`; one of them is stale.
- **Fingerprint**: `8fd4e6efbdeb`

### frontend

- **Paths**:
    - `frontend/**`
- **Purpose**: DSP-APP, the Angular browser client of the platform, and `@dasch-swiss/dsp-js`, its v2 API client
    library, also published to npm. Its internal components are mapped in `frontend/ARCH-MAP.md`, the map to
    load for any change under `frontend/`.
- **Key entities**: `vre_library`, `LIBRARIES` (`frontend/tools/angular/visibility.bzl`), `package_visibility`,
    `//frontend/apps/dsp-app:dist`, `//frontend/libs/dsp-js:npm_package`, `frontend/tools/openapi/openapi_files.bzl`,
    `devShells.frontend`, `frontend-e2e`, `e2e-images-load`, `DSP_API_UPSTREAM`
- **Public interface**: the built app image `daschswiss/dsp-app` (its nginx serves the `index.html` shell and
    proxies `/resource/{shortcode}/{id}` to the API's landing pages), the npm package `@dasch-swiss/dsp-js`, and
    the `just` recipes of `frontend/justfile`. Nothing outside `frontend/` imports its code; the root
    `MODULE.bazel` and `.bazelrc` name `//frontend` labels for the npm and Angular toolchains, the
    Pixeleye headless browser and the lint aspect.
- **Local-context kit**:
    - `frontend/ARCH-MAP.md`
    - `frontend/CLAUDE.md`
    - `frontend/CONVENTIONS.md`
    - `frontend/justfile`
    - `frontend/tools/angular/visibility.bzl`
    - `eng.yaml` (the `frontend/**` overrides)
    - Sufficiency gap: the app's two skills, `.claude/skills/update-openapi-client/` and
        `.claude/skills/format-project-image/`, sit under build-toolchain's `.claude/**`; a CI change also needs
        `.github/change-filters.yml` and `.github/workflows/app-ci.yml`.
- **Depends on**: build-toolchain (its section of the root `MODULE.bazel`, the `frontend` and `frontend-e2e`
    shells of the root `flake.nix`, `tools/workspace_status.sh` for the build tag, and the `app-*.yml`,
    `release-dsp-js.yml` and `create-release.yml` workflows with the release-please components `dsp-app` and
    `dsp-js`); webapi-api (build time: the admin OpenAPI client is generated from `//modules/webapi:openapi_spec`,
    whose visibility admits only `//frontend/libs/vre/3rd-party-services/open-api`, so the client and the API
    come from the same commit; run time, remote-owned: v2 over HTTP through `dsp-js`, admin through the
    generated client); webapi-fair (remote-owned: the image's nginx proxies `/resource/{shortcode}/{id}` to
    `/internal/landing-pages/resources/...` at `DSP_API_UPSTREAM`, falling back to the plain shell); ingest
    (remote-owned: uploads and asset reads at `ingestUrl`, the API's `/ingest/` routes); sipi (remote-owned:
    IIIF at `iiifHost`; E2E loads `//modules/sipi:load`); webapi-app and fuseki (the E2E stack:
    `frontend/justfile`'s `e2e-images-load` loads `//modules/webapi:load` and `//modules/fuseki:load`, and
    `e2e-stack-start` runs the root `just init-db-test` and `docker-compose.yml`'s `sipi` and `api` services).
    True-external: the npm registry, Docker Hub, Pixeleye and the Grafana Faro collector.
- **Used by**: webapi-fair (remote-owned at run time: `AppShellLive` fetches dsp-app's `index.html` from
    `FairConfig.appShellUrl`), webapi-app (dev stack: `docker-compose.yml`'s `app` service runs the published
    `daschswiss/dsp-app` image with `app-config.dev.json`), observability (`dsp-route-usage.json` copies the
    page routes of `RouteConstants`).
- **Boundary rules**:
    - No target outside `//frontend/...` depends on a `//frontend/...` target, and no app code imports API code;
        the root `MODULE.bazel` and `.bazelrc` refer to `//frontend` files only to configure toolchains and
        the lint aspect, and the root `just test-unit` runs
        `//frontend/tools/openapi:openapi_files_test` - enforcement: review.
    - The only edge from the app into an API target is `//frontend/libs/vre/3rd-party-services/open-api` on
        `//modules/webapi:openapi_spec` - enforcement: structure (the spec target's `visibility`).
    - The app's internal dependency rules (library types and scopes, frontend ADR-0001) are Bazel `visibility`
        derived from `LIBRARIES` - enforcement: structure.
    - The landing-page proxy keeps the `/internal/landing-pages/resources/{shortcode}/{id}` path webapi-fair
        serves - enforcement: static-analysis (`just nginx-smoke-test` in the `Gate (just ci)` job).
    - `.github/change-filters.yml` sets the `changes` jobs' outputs for `build-and-test.yml` and `app-ci.yml`
        (`app`, `app_e2e`, `app_docs`, `api`, `docs`) and for `docker-publish.yml` (`publish`, which adds the `docker_publish` filter),
        on pull requests and main pushes alike (dorny/paths-filter); a path the `api` filter does not exclude
        counts as an API change, a path is excluded only if no Bazel target, image or gated PR job reads it,
        and a `docs/` file the root `BUILD.bazel` exports is listed in `api_docs_input` - enforcement: review.
    - The app's CI jobs skip a change that touches neither `frontend/` (outside its docs site, `frontend/docs/`
        and `frontend/mkdocs.yml`, and the `*.md` directly in `frontend/`), `app-ci.yml` nor a shared build file,
        except `DSP-APP Unit tests` and the E2E matrix, which also run for an API change (`app-ci.yml`'s `api`
        output); the E2E matrix also skips a change confined to `frontend/k6/` (`app_e2e`), and `Docs Build
        Test` also runs for a change to the docs site or that markdown (`app_docs`); the API's test jobs skip a change that touches only
        `frontend/`, docs or files no build reads, and a main push of such a change publishes no API image and
        deploys nothing to DEV - enforcement: structure (job-level `if:` in `app-ci.yml`, `build-and-test.yml`
        and `docker-publish.yml`). The path filters themselves are build-toolchain's
        (`.github/change-filters.yml`).
    - The app's markdown is linted by its own `just docs-lint` (`Docs Build Test`), not by the root
        `just check`, which excludes `frontend/` - enforcement: structure.
    - Commits under `frontend/` take a `frontend/ARCH-MAP.md` component as scope, or `frontend`
        (`docs/commit-conventions.md`) - enforcement: review (the commit check verifies only that a
        scope is present).
    - Wiring: shared inventory. A new library is added to `LIBRARIES` with its type and scope;
        `package_visibility()` fails the build for a package missing there.
- **Durable state**: the `frontend` and `frontend/libs/dsp-js` versions in `.github/release-please/manifest.json`,
    plus `frontend/CHANGELOG.md`, `frontend/libs/dsp-js/CHANGELOG.md`, both `package.json` versions and
    `libs/vre/core/config/src/lib/app-version.ts` (an `extra-files` entry), single writer release-please;
    `frontend/tools/openapi/openapi_files.bzl`, the generated client's file list, single writer
    `just openapi-generate` (`tools/openapi/write_manifest.sh`).
- **Fingerprint**: `15ea107cde40`

## Cross-cutting concerns

Concerns that touch many components. The first two own files and so carry `Paths`, keeping the
every-tracked-file-maps-to-one-entry check intact. The rest are high-fan-in concepts whose files already
belong to a component.

### Agent-context layer

- **Paths**:
    - `CLAUDE.md`
    - `CONVENTIONS.md`
    - `REVIEW.md`
    - `CONTEXT.md`
    - `ARCH-MAP.md`
    - `docs/contexts/**`
- The instruction layer agents read before working: `CLAUDE.md` for repo-wide orientation, `CONVENTIONS.md`
    for the work phase, `REVIEW.md` for the review phase, `CONTEXT.md` and the per-bounded-context
    `docs/contexts/*/CONTEXT.md` files for vocabulary, `docs/adr/` for decisions including ADR-0011 for
    cross-context access, and this file for topology.
- Single-writer discipline: `ARCH-MAP.md` is written only by `/dune:dune-map`, and the `CONTEXT.md` files only by
    `/dune:dune-terminology` and `/dune:dune-grill`. Hand edits to either are preserved by those skills but are not
    the supported path - enforcement: docs-only.
- `CLAUDE.md` may carry at most a one-line pointer to `ARCH-MAP.md`; the map is never auto-loaded or
    `@`-imported - enforcement: docs-only.

### Shared test fixtures

- **Paths**:
    - `test_data/**`
- RDF and asset fixtures loaded by the webapi unit tests, test-it (via `//test_data:integration_fixture_files`)
    and test-e2e. A single record added here can cascade into unrelated specs, because many suites load the
    same sets.
- Single-writer discipline: prefer a self-contained fixture next to the component under test; fall back to a
    shared set only when unavoidable, and when adding to one, verify an actual instance of the scenario
    exists rather than relying on schema support (`CONVENTIONS.md` section Testing) - enforcement: review
    (`REVIEW.md` Tests checklist).

### High-fan-in concepts

These have no `Paths` of their own; their files belong to the component named in each entry.

- **`AppConfig`** (webapi-app): about 60 main-source files import `org.knora.webapi.config`, 40 of them under
    `slice/`. It is the one edge from nearly every slice back into application composition that the target
    rule tolerates.
- **`StringFormatter` and `SmartIri`** (webapi-common): 184 and 195 importing files. `StringFormatter` mixes
    validation, identifiers and schema-aware `SmartIri` behavior. `SmartIri` is explicitly a temporary
    compatibility implementation per `CONTEXT.md`.
- **`OntologyConstants`** (webapi-common): 144 importing files, mixing generic RDF vocabulary with
    Data Model, Resources and administration vocabulary.
- **`dsp.errors`** (webapi-common): 190 importing files. It gives context-specific errors global ownership
    and imports admin domain types, which is the core of the false foundation.
- **`TriplestoreService`** (webapi-triplestore): the single in-process seam to Fuseki and the
    intrinsic-dependency hub every domain component reaches through.
- **`LayersLive`** (webapi-app): the composition root every module registers its layer in, and the one file
    a new slice always edits.

## Conventions

### Module granularity budget

Local-context kit: at most 7 files per component. Where a component cannot be changed correctly with seven
files open, the entry records a `Sufficiency gap:` line rather than silently exceeding the budget.
Enforcement: docs-only.

### One-way top-level dependency arrow

Target direction, consumer to dependency: libraries (bagit, jwt, shacl-validator, sparql-builder) sit at the
bottom; webapi-common depends on them; the platform slices (webapi-infrastructure, webapi-triplestore,
webapi-sipi-client, webapi-security) depend on webapi-common; the domain slices (webapi-admin,
webapi-ontology, webapi-resources, webapi-standoff, webapi-search, webapi-export, webapi-fair) depend on the
platform;
webapi-api depends on the domain; webapi-app depends on webapi-api. The three test modules depend on
everything. ingest is a library the API links and serves under `/ingest/`; its webapi-side consumers are
named in its entry. sipi and fuseki are separate deployables reached over HTTP, not compile-time dependencies.

```mermaid
graph LR
    LIB["libraries: bagit, jwt, shacl-validator, sparql-builder"]
    COMMON["webapi-common"]
    PLATFORM["platform: infrastructure, triplestore, sipi-client, security"]
    DOMAIN["domain: admin, ontology, resources, standoff, search, export, fair"]
    API["webapi-api"]
    APP["webapi-app"]
    TESTS["tests: testkit, test-it, test-e2e"]
    INGEST["ingest library"]
    DEPLOY["deployables: sipi, fuseki"]

    COMMON --> LIB
    PLATFORM --> COMMON
    DOMAIN --> PLATFORM
    API --> DOMAIN
    APP --> API
    TESTS --> APP
    DOMAIN --> INGEST
    INGEST --> LIB
    APP -.->|HTTP| DEPLOY
```

The target rule is `CONTEXT.md` guardrail 1: domain implementations do not import HTTP delivery, application
composition, or concrete RDF implementations. Enforcement today: docs-only, because all of webapi is one
`//modules/webapi:webapi` target with `//visibility:public`.

The one permitted context-to-context dependency is a consumer's `gateways` depending on a provider's
`contract`, per [ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md) decision 5. A `contract` depends on
nothing but webapi-common's shared kernel, and a context's `domain`, `repo`, `gateways` and `api` are visible only to
that context and to the composition root, so the arrow above stays one-way - enforcement: review (`REVIEW.md`,
cross-context checkbox). The earlier consumer-defined `ports` (webapi-fair's four, webapi-search's `ProjectDataGraphs`,
ingest's `FetchAssetPermissions`) point the other way, from the provider to the consumer's `ports`; they stay under the
ratchet (decision 9) and get no new members. Bulk Import (planned, [ADR-0016](docs/adr/0016-bulk-import-saga.md)) is a
domain context and follows the same rule.

Observed violations, the wrong-direction edges marked `(inverted)` in the entries above:

- webapi-admin, webapi-ontology, webapi-resources, webapi-export, webapi-common and webapi-sipi-client all
    import `org.knora.webapi.slice.api.*`, so six components depend on webapi-api. webapi-api imports
    webapi-resources and webapi-export back, so both of those edges are cycles.
- webapi-common additionally depends upward on webapi-admin, webapi-ontology, webapi-resources,
    webapi-standoff, webapi-security, webapi-triplestore and webapi-sipi-client; these are the false
    foundation, not api or app edges, and are marked `(upward)`.
- ingest's webapi side (`slice/ingest`) depends on webapi-admin, webapi-security and webapi-app, which depend
    on ingest in turn: a cycle through the component. The library `//modules/ingest` imports no `org.knora.webapi`
    code and must not - enforcement: structure (its Bazel target has no webapi dependency). The cycle stays within
    `slice/ingest` and the webapi-admin adapters `DspIngestClient.scala` and `IngestFetchAssetPermissions.scala` -
    enforcement: review (all of them sit in the one `//modules/webapi` target).

Intended promotion path: per-domain Bazel targets with private-by-default `visibility` and allowlisted
published interfaces, plus Bazel-query checks for forbidden dependency paths, per MODULARIZATION-PLAN.md
Phase 7. That moves this rule from docs-only to `structure`.

### Wiring convention

New work is registered in a shared inventory, not discovered from a reserved path. The inventories are:

- `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala` for layer assembly.
- Each slice's `*Module.scala` (`CommonModule`, `AdminModule`, `AdminDomainModule`, `AdminRepoModule`,
    `OntologyModule`, `ResourcesModule`, `SearchResponderV2Module`, `ExportModule`, `ExportApiModule`,
    `FairApiModule`, `SecurityModule`, `InfrastructureModule`, `OidcModule`, `OidcApiModule`).
- The endpoint aggregators `AdminApiServerEndpoints`, `ApiV2ServerEndpoints`, `ApiV3ServerEndpoints` and
    `ManagementServerEndpoints`, composed by `ApiModule` into `Endpoints`, together with `FairServerEndpoints`
    from `FairApiModule` and `OidcServerEndpoints` from `OidcApiModule`.
- `OpenApiSpecGenerator`'s layer, which mirrors `ApiModule.Dependencies` and ingest's endpoint wiring with real or stub
    layers for the build-time spec.
- `mkdocs.yml`'s `nav` for documentation pages.
- `scalafmt_targets` in the justfile plus `_LICENSE_SRCS` and `_LINT_SRCS` for a new Bazel module's tooling
    coverage.
- Cross-context access ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md)): a provider publishes its
    operations in `slice/<provider>/contract` (a trait, its request and response types, a `<Contract>InMemory` double
    and a contract suite run against both); a consumer declares a gateway in `slice/<consumer>/gateways` and implements
    it there as `<Gateway>Live` by calling the contract; `core/LayersLive.scala` wires the provider's implementation to
    the contract and the gateway to it, with no adapter logic - enforcement: review (`REVIEW.md`, cross-context
    checkbox), target: structure via Bazel visibility. The first is `DescriptionValuesContract`
    (`slice/resources/contract`, `DescriptionValuesContractLive` in `slice/resources/service`, gateway
    `slice/ontology/gateways/DescriptionValues`); it is the template. A contract has four homes: the contract in
    `slice/<provider>/contract`, `<Contract>Live` in `slice/<provider>/service`, the suite and fixture in
    `//modules/testkit:contract_suites`, `<Contract>InMemory` and its spec in webapi test scope, with the Live spec in test-it. The
    earlier form,
    a consumer's `ports` trait with a provider-side `<Port>Live`, stays under the ratchet (decision 9) and gets no
    new members: webapi-fair's `FairResources`, `FairProjects`, `FairClasses` and `FairAssets` (adapters
    `FairResourcesLive`, `FairProjectsLive`, `FairClassesLive`, `FairAssetsLive` in their providers),
    webapi-search's `ProjectDataGraphs` (`ProjectDataGraphsLive` in `slice/admin/domain/service`) and ingest's
    `FetchAssetPermissions` (`IngestFetchAssetPermissions`, built in `IngestModule`).
- A workflow that changes the state of several contexts is a saga owned by the context that owns its subject
    ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md) decision 8): every check before the pivot, the
    pivot one transaction in the owner's store writing one step row per step, then idempotent steps retried until done
    and a verify step. Bulk Import is the first ([ADR-0016](docs/adr/0016-bulk-import-saga.md)); none exists in code yet.
    The in-request deviation without step rows (ADR-0011 "Sagas without step rows") is allowed only when every step is
    idempotent, the owner's own update comes last and sending the request again finishes a run that failed
    part-way; `LiftDescriptionPropertyService` is its only user
    - enforcement: review, target: static-analysis (a model-checked saga specification and a crash test per saga).

Enforcement: `structure` where the compiler forces registration, since a ZLayer that is not provided fails at
compile time in `LayersLive`; otherwise `review`. The two exceptions to the inventory rule are sipi, where any
`.lua` file under `scripts/` is packaged by a glob, and the Bazel package scan that discovers any
`modules/<name>/BUILD.bazel`.

### Colocated-doc expectation

Documentation lives under `docs/`, not beside the code it describes. The four exceptions that carry their own
README or CLAUDE.md are `modules/ingest`, `modules/sparql-builder`, `modules/fuseki` and `grafana-dashboards`.
This records what is, not a rule to extend. Enforcement: docs-only.

### Local-context sufficiency checklist

A component is locally sufficient when a correct change can be made with only its local-context kit open.
The kit must contain:

1. the files the change edits;
2. the interface definitions of every seam the change crosses;
3. the invariants and boundary rules constraining the change, from this entry or from Conventions;
4. the domain terms the change names, resolvable from `CONTEXT.md`.

Enforcement: docs-only. A gap is recorded as a `Sufficiency gap:` line on the entry, which is a finding, not a
failure.

### Banned constructs

| Locally attractive pattern | Why it couples globally | Supported alternative | Enforcement |
| --- | --- | --- | --- |
| String-built SPARQL | Escaping and injection safety are re-derived per call site, and rendered output drifts with no pinned diff | The `sparql"..."` interpolator from `modules/sparql-builder/`, one explicit template per query | review |
| Adding a variant to `BaseEndpoints.errorOutputs` | It is attached to every endpoint, so one line serializes an exception `message` verbatim on every route including unauthenticated ones | `errorOutVariantsPrepend` on the producing endpoint, enumerating every outcome, precedent `V3BaseEndpoint` | review |
| `unsafeFrom` or `.die` on a client IRI in a RestService or responder | A malformed client IRI becomes a 500 and a defect rather than a 400, and the pattern is copied by the next handler | `ZIO.fromEither(X.from(...))` mapped to `BadRequestException`, or to the typed `V3ErrorInfo` variant in v3 | review |
| A domain slice importing `slice.api.*` DTOs or codecs | The domain becomes unbuildable without HTTP delivery, and the dependency arrow inverts; already true for six components | DTOs stay in webapi-api, domain types in the slice, translated at the RestService boundary | static-analysis, ratchet (`//tools/lint:api_imports`) |
| Importing another slice's `repo/*Query` class | Query internals become a de facto public surface, so the owning slice cannot change its persistence without breaking callers | An operation in the owning context's `contract` (with its `<Contract>InMemory` double and contract suite), called from a `<Gateway>Live` in your slice's `gateways`; `LayersLive` wires both ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md)). No new `ports` trait | review (`REVIEW.md`, cross-context checkbox) |
| Raw SPARQL against the admin or permission graphs from another context | Two contexts encode the same graph shape, and an admin schema change silently breaks the other | An operation in the `contract` of Projects or Identity & Access, called under the caller's identity from a `<Gateway>Live` in your slice's `gateways` ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md), worked example 3) | review, ratchet |
| Reading or writing another context's named graph | Two owners for one graph means no single answer to who changed it, and extraction becomes impossible | An operation in the graph owner's `contract`, reached through your gateway; whole-graph movement by Project Migration is the only exception (decision 10) | review ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md)) |
| One transaction across contexts, or one context writing another's state to finish a workflow | Couples the contexts' state and release, cannot run for hours, and a crash leaves another context half-written | A saga owned by the subject's owner: checks before the pivot, one pivot transaction writing step rows, idempotent retried steps, a verify step ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md) decision 8, [ADR-0016](docs/adr/0016-bulk-import-saga.md)). In-request deviation without step rows: only with idempotent steps, the owner's update last and a resend that finishes a failed run; `LiftDescriptionPropertyService` is its only user | review |
| A contract operation with its own failure cases, or one that reads as anonymous on behalf of a user | Each consumer handles each provider's errors its own way, and authorization is skipped without a trace | Two failures only, refused (never retried) and unavailable (retried); the caller, a user or a service identity, is a parameter of every operation and the provider authorizes it ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md) decision 4) | review |
| A new trait plus `*Live` for a plain domain service | Doubles the surface with no test seam to justify it, and the split gets copied as the house style | `final class` with `ZLayer.derive` in the companion; trait plus `*Live` only for repos and explicit test seams | review |
| Hand-editing a generated fixture such as `knoraApiOntologyWithValueObjects.jsonld` | The generator and the fixture diverge silently, and the next regeneration reverts the edit | Regenerate via `OntologyFormatsE2ESpec` and commit the result | review |
| Asserting insertion order of repeated RDF literals in a test | Repeated datatype triples are unordered, so the test pins an accident of the store and fails on an unrelated change | Compare sorted lists or sets; if order matters in production it is `ORDER BY` in the query | review |
| Adding `ServeStoredXml` to the schema options of an internal read (a responder, `ReadResourcesService`, `SearchResponderV2`, an export) | A served text value carries no standoff, so a write path that reads it computes empty link targets and corrupts the standoff link reference counts | Pass the options of an internal read unchanged; the client REST read services in `slice/api/v2` get the option from `StoredXmlServing` (webapi-api boundary rules). The link-target accessors of a served value (`TextValueContentV2.isServedFromStore`) fail with an `AssertionException`, and every write path that computes link targets lifts that failure before any update | review |
| Instantiating `LruCache` directly in a slice | A second cache lifecycle escapes `CacheManager.clearAll`, so a store reset leaves stale entries behind | `CacheManager.createCache` from webapi-infrastructure (the constructor is `private[infrastructure]`) | structure |
