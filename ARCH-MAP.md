---
dune_map: true
schema_version: 2
date: 2026-12-03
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
- **Key entities**: `Main`, `LayersLive`, `DspApiServer`, `RequestGate`, `Db`, `State`, `AppState`, `AppConfig`,
    `AppConfig.AppConfigurations`, `KnoraApi`, `ShutdownConfig`, `Sipi`, `Triplestore`, `JwtConfig`, `DspIngestConfig`,
    `GraphRoute`, `Resources`, `InstrumentationServerConfig`, `Features`, `MetricsServer`, `FairConfig`,
    `ServiceIdentityConfig`
- **Public interface**: `Main.run`; `LayersLive.bootstrap` / `LayersLive.remainingLayer`;
    `DspApiServer.layer` / `DspApiServer.startup` (the server built with its `RequestGate`); `Db.init` /
    `Db.initWithTestData`; `State` (`getAppState` / `set`); `AppConfig.layer` and the individual config case
    classes that other slices import for their own `Dependencies` types.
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
    `LayersLive` wires `IngestModule` and ingest's `Configuration.layer`, and `Main.run` calls
    `IngestModule.deleteLeftoverTempFolders` through `IngestModule.Internals`); sipi (build time, the image
    layers its `runtime_fs`; remote-owned in the `docker-compose.yml` dev stack), fuseki (remote-owned, dev
    stack); build-toolchain.
- **Used by**: webapi-api, webapi-common, webapi-security, webapi-infrastructure, webapi-triplestore,
    webapi-admin, webapi-ontology, webapi-resources, webapi-standoff, webapi-search, webapi-export, webapi-fair,
    ingest, testkit, test-it, test-e2e, frontend (`frontend/justfile`'s E2E stack loads `//modules/webapi:load` and runs `docker-compose.yml`). About 60 main-source files import `org.knora.webapi.config`, 40 of them under
    `slice/`; the store adapter for the media server is the one slice importing none of it.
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
    - `ServiceIdentityConfig` (`app.service-identity.trusted-keys`, env
        `KNORA_WEBAPI_SERVICE_IDENTITY_TRUSTED_KEYS`, default `"[]"`) is projected in `AppConfigurations` as one raw
        JSON string. It is parsed and validated by `TrustedServiceKeys` in webapi-security, not in the
        `.validate(...)` chain, which would make this component depend on security; a bad value fails startup
        there (ADR-0014) - enforcement: review.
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
    - `Main.run` deletes ingest's leftover temp folders before `DspApiServer.startup` installs routes, because a
        request's own folder would match the cutoff too - enforcement: docs-only (call order and doc comments).
    - `shutdown.drain-budget` + `shutdown.graceful-shutdown-timeout` + the ~2 s event-loop stop
        (`DspApiServer.productionNettyConfig`) must stay below the container's stop grace period, set in ops-deploy
        - enforcement: docs-only (`application.conf`, `docs/04-publishing-deployment/configuration.md`).
    - Wiring: shared inventory. `LayersLive.scala` is the one file every slice's `*Module.layer` is added to,
        and `AppConfig.AppConfigurations` is the one place a new config section is projected. `Main.bootstrap`
        composes `LayersLive.bootstrap >+> ApiModule.layer`, so `ApiModule` (webapi-api) is a second adjacent
        inventory a new slice usually registers in too.
- **Durable state**: `State`, an in-memory `Ref[AppState]`, single writer `Db` via `setState` during boot.
    Process-local, not persisted. `RequestGate`'s draining flag and in-flight count, single writer `RequestGate`
    (`admit` and `drain`), process-local. Triplestore and ontology-cache writes belong to webapi-triplestore and
    webapi-ontology; `Db.init` only orchestrates the sequence. It calls the webapi-resources
    `PermissionSetBackfill` in state `BackfillingPermissionSets`, between `RepositoryUpToDate` and
    `LoadingOntologies`; a failure there is logged, not fatal.
    - `modules/webapi/BUILD.bazel` defines the `webapi` library, the `app` binary, the `test` junit target
        and the `image_amd64` / `image_arm64` / `index` / `load` / `push` targets for `daschswiss/knora-api`.
        It also defines webapi-api's OpenAPI targets `openapi_spec_lib`, `openapi_spec_jars` and the `openapi_spec` genrule, which compile against `:webapi`.
        Both images layer `//modules/sipi:runtime_fs_{amd64,arm64}` (Sipi CLI, `ffmpeg`, `ffprobe` for ingest).
- **Fingerprint**: `0cb59ba9960f`

### webapi-api

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/api/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/resourceinfo/**`
    - `modules/webapi/src/openapi/scala/**`
- **Purpose**: The HTTP delivery technical module. Tapir endpoint definitions, server-endpoint wiring and
    `*RestService` handlers for the admin, v2, v3 and management APIs, aggregated into one `Endpoints` list
    the zio-http server consumes. It hosts no domain of its own but delivers every bounded context.
- **Key entities**: `ApiModule`, `Endpoints`, `AdminApiModule`, `AdminApiServerEndpoints`, `ApiV2Module`,
    `ApiV2ServerEndpoints`, `ApiV3Module`, `ApiV3ServerEndpoints`, `ManagementServerEndpoints`,
    `OntologyApiModule`, `V3BaseEndpoint`, `V3ErrorInfo`, `V3ErrorCode`, `V3Authorizer`, `PageAndSize`,
    `PagedResponse`, `AdminPathVariables`, `SparqlPassthroughEndpoints`, `SparqlPassthroughAudit`, `ExportServiceAudit`, `Codecs`,
    `StoredXmlServing`, `BatchChangesRestService` (v3 bulk-edit batch route), `FairApiModule` (webapi-fair),
    `OpenApiDocs`, `OpenApiSpecGenerator`
- **Public interface**: `ApiModule.layer`; `Endpoints.serverEndpoints`; the four `*RestService`s re-exported
    by `AdminApiModule.Provided` (`GroupRestService`, `PermissionRestService`, `ProjectRestService`,
    `UserRestService`, exposed for the integration tests); `SparqlPassthroughEndpoints.isPassthroughRoute` /
    `routeMarker`; `ApiV2.Headers`, `ApiV2.QueryParams`, `ApiV3.basePath`; `PageAndSize` / `PagedResponse`;
    and, de facto, the DTO and codec objects `Codecs.TapirCodec`, `Codecs.ZioJsonCodec`, `admin.model.Project`,
    `admin.model.MaintenanceRequests`, `v2.ontologies.LastModificationDate`; the build target `//modules/webapi:openapi_spec`, the OpenAPI spec of every endpoint rendered at build time, which the app's client is generated from.
- **Local-context kit**:
    - `CONVENTIONS.md`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/ApiModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/Endpoints.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/admin/AdminApiModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/admin/AdminApiServerEndpoints.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/common/api/BaseEndpoints.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/v3/V3BaseEndpoint.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/common/api/ClosesOnUnreadBody.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/v2/StoredXmlServing.scala`
    - `modules/webapi/src/openapi/scala/org/knora/webapi/slice/api/OpenApiSpecGenerator.scala`
    - Sufficiency gap: the v2 and v3 aggregators (`ApiV2ServerEndpoints`, `ApiV3ServerEndpoints`,
        `ApiV2Module`, `ApiV3Module`) plus `docs/development/v3-iri-handling.md` are also required
        when the change touches v2 or v3 rather than admin.
- **Depends on**: webapi-common (`BaseEndpoints`, `AuthorizationRestService`, `KnoraResponseRenderer`,
    `IriConverter`, `KnoraIris`, `dsp.errors.*`), webapi-admin, webapi-ontology, webapi-resources,
    webapi-search, webapi-standoff, webapi-export, webapi-fair (`FairApiModule`, `FairServerEndpoints`),
    webapi-security (`Authenticator`, `ServiceTokenVerifier`, `ExportCaller`), jwt (`EdDsaJwt.peekHeader`),
    webapi-infrastructure (`CacheManager`, `CsvService`), webapi-triplestore (`TriplestoreService`, `Sparql*` errors), webapi-app
    (`AppConfig`), ingest (`IngestServerEndpoints`), build-toolchain.
- **Used by**: webapi-app, webapi-infrastructure (`DocsServer` builds the OpenAPI and Swagger UI from
    `Endpoints.serverEndpoints`), frontend (`//modules/webapi:openapi_spec`), webapi-admin (inverted), webapi-ontology (inverted), webapi-resources
    (inverted), webapi-export (inverted), webapi-common (inverted), webapi-sipi-client (inverted), testkit,
    test-it, test-e2e.
- **Boundary rules**:
    - The four project export handlers on `systemAdminOrExportServicePolicy` receive an `ExportCaller` and run
        inside `exportCall` (one `ExportServiceAudit` line and the bounded `dsp.service.*` span attributes per
        service call). `mayAccess` is the one ownership predicate: status, download and delete look the export up
        through `findExport` (ownership before any state check; another caller's export is the shared
        `404 export_not_found`); the trigger does not use it and answers `export_exists` for any export in the
        slot, whoever created it. `ExportCaller` is matched exhaustively. A fifth handler on
        the policy compiles without any of this (ADR-0014) - enforcement: review; `V3ProjectsRestServiceSpec`
        tests the four handlers' behaviour and does not detect a fifth.
    - The v2 resource and value write endpoints are built with `authenticatedObjectAccessPolicyEndpoint`, whose
        `enforcedIn` names `ObjectAccess` and whose description names the levels the gate can require
        (resource erase stays on `projectAdminPolicyEndpoint`, value erase on `systemAdminPolicyEndpoint`); their
        RestServices only parse the request and call the responder, which calls the gate - enforcement: review
        (`REVIEW.md`); `AuthorizationMatrixE2ESpec` skips `ObjectAccess` endpoints, so the per-endpoint
        hidden-object tests in `ValuesEndpointsE2ESpec` and `ResourcesRouteV2E2ESpec` cover them.
    - Every route is the three-tier triad `*Endpoints.scala` for the Tapir definition, `*ServerEndpoints.scala`
        for wiring, `*RestService.scala` for auth check then service then `format.toExternal`
        (`CONVENTIONS.md` lines 28-33) - enforcement: review. Currently violated by
        `admin/FilesServerEndpoints.scala`, which has no `FilesRestService` and wires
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
        `errorOutVariantsPrepend`, precedent `V3BaseEndpoint` - enforcement: review (`CONVENTIONS.md` line 52).
    - Domain slices must not import `org.knora.webapi.slice.api.*`; DTOs, Tapir and zio-json codecs and
        pagination types belong above the domain - enforcement: lint, ratchet (`//tools/lint:api_imports`
        in `just check`: webapi main code outside `slice/api` may not reference the package). The 71 files
        that already do, mostly in `slice/admin`, `slice/ontology`, `slice/resources` and `responders`, are
        listed in `tools/lint/api_imports_allowlist.txt`, which only shrinks; the composition root (`Main`,
        `LayersLive`, `DspApiServer`) stays on it.
    - RestServices go through domain services, not repos - enforcement: docs-only. Currently violated by
        `v3/resources/ResourcesRestServiceV3.scala` and `ApiV3Module`, which import
        `slice.resources.repo.service.ResourcesRepo` and `ValueRepo`,
        and by `v2/ontologies/*` plus `v3/ontology/*` (`slice.ontology.repo.service.OntologyCache`,
        `slice.ontology.repo.{AddMappingQuery, RemoveMappingQuery, MappingPredicate}`).
    - `FairApiModule.layer` is composed in `ApiModule` and `FairServerEndpoints` is listed in `Endpoints`. The
        fair endpoints are public and built on raw `endpoint` plus `RequiresMethod`, not `BaseEndpoints`,
        so none carries a security input or the shared `errorOutputs` - enforcement: review.
    - An endpoint whose server logic can reject a streamed body without reading it carries the marker
        `ClosesOnUnreadBody` (the SPARQL passthrough has `routeMarker`), so `DspApiServer` closes the connection on
        its rejections - enforcement: test (E2E: `StreamingBodyMarkerE2ESpec`).
    - `POST /admin/sparql/query` is the only surface forwarding a client-supplied SPARQL string unparsed; no
        other endpoint may accept raw SPARQL - enforcement: review (`CONVENTIONS.md` line 69).
    - No `unsafeFrom` and no `.die` on IRI conversion in a RestService; a malformed client IRI is a 400 -
        enforcement: review (`CONVENTIONS.md` lines 45-47).
    - An endpoint's `.example(...)` is a constant (`CONVENTIONS.md`), and an endpoint class calls no service while it is constructed: `OpenApiSpecGenerator` builds `ApiModule.layer` over stubs that throw when called - enforcement: test (`OpenApiSpecGeneratorSpec`, class-level examples only), review (`REVIEW.md`).
    - Wiring: shared inventory, three levels. Register the new `*ServerEndpoints` in its API aggregator, then
        add its layers to the matching module, which `slice/api/ApiModule.scala` composes into `Endpoints`.
        A new member of `ApiModule.Dependencies` or of ingest's endpoint wiring also gets a real or stub layer in `OpenApiSpecGenerator`, whose `ZLayer.make` fails to compile without it (`//modules/webapi:openapi_spec_lib`, built by `just test-unit`).
    - Package and directory disagree for `slice/export/api/{ExportService,FindResourcesService,ExportedResource}.scala`,
        which declare `package org.knora.webapi.slice.api.v3.export_` while living under the webapi-export
        glob, hiding a cross-component edge - enforcement: docs-only.
- **Durable state**: none owned. In-memory only: `SparqlPassthroughRestService.inFlight: Ref[Int]`, the
    concurrency gate for the passthrough route, single writer.
    - `StoreRestService` writes other components' state: the test-only `/admin/store/ResetTriplestoreContent`
        route resets triplestore content (webapi-triplestore) and flushes `CacheManager`
        (webapi-infrastructure), making it a second writer of both.
- **Fingerprint**: `b760b0503543`

### webapi-common

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/common/**`
    - `modules/webapi/src/main/scala/dsp/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/package.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/StringFormatter.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/OntologyConstants.scala`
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
    - `modules/webapi/src/main/scala/org/knora/webapi/util/WithAsIs.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/util/ZScopedJavaIoStreams.scala`
    - `modules/webapi/src/test/scala/dsp/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/*.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/common/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/*.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/util/*.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/util/rdf/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/responders/IriLockerSpec.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/util/Base64UrlCheckDigitZSpec.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/util/JsonHelper.scala`
    - `modules/webapi/src/test/scala/org/knora/webapi/util/StringLiteralSequenceV2Spec.scala`
- **Purpose**: The shared kernel every other webapi component imports: IRI parsing and schema conversion
    (`SmartIri`), the exception hierarchy, RDF vocabulary constants, JSON-LD and Jena plumbing, the Tapir
    endpoint base, and the JVM-wide IRI write lock. Nominally Foundation primitives plus RDF platform, in
    practice it also carries Permission policy, HTTP delivery, Identity and Access and parts of Data Model
    and Resources and Values. This is the "false foundation" that MODULARIZATION-PLAN.md Phase 1 dissolves.
- **Key entities**: `SmartIri`, `StringFormatter`, `OntologyConstants`, `KnoraIris`, `ResourceIri`,
    `ValueIri`, `StandoffMappingIri`, `IriConverter`, `InternalIri`, `Value`, `StringValue`, `WithFrom`,
    `LanguageCode`, `ServiceName`, `BaseEndpoints`, `AuthorizationRestService`, `KnoraResponseRenderer`, `Vocabulary`,
    `PredicateObjectMapper`, `Repository`, `CrudRepository`, `IriLocker`, `IriService`,
    `KnoraSystemInstances`, `PermissionUtilADM`, `NegotiatesOwnAccept`, `ClosesOnUnreadBody`, `OwnAcceptNegotiation`,
    `RequiresMethod`, `JsonLDUtil`, `RdfFormatUtil`, `SparqlSelectResult`,
    `ModelOps`, `ResourceOps`, `StatementOps`, `ConstructResponseUtilV2`, `ApiComplexV2JsonLdRequestParser`,
    `QueryBuilderHelper`, `SalsahGui`, `UuidUtil`, `BadRequestException`, `NotFoundException`,
    `ForbiddenException`
- **Public interface**: `CommonModule.layer` (provides `IriConverter & StringFormatter & FusekiAvailability &
    TriplestoreService`); `BaseEndpoints.retryAfterSeconds` and `triplestoreConnectionLostBody`, the shared
    `503` wire values;
    `StringFormatter.live`; `IriConverter`; the `BaseEndpoints` policy factories (`*PolicyEndpoint`, ADR-0013;
    `withUserEndpoint` only for the five count routes not yet migrated to `ObjectAccess`); the `AuthorizationRestService` PDP
    (`authorize*` minting `ProjectAdminGrant` / `ProjectMemberGrant` from a `ProjectCandidate`; webapi-resources'
    `ObjectAccess.withinAsProjectAdmin` takes the `ProjectAdminGrant` for resource erase); `KnoraResponseRenderer`; value-type companions via `WithFrom.from` and
    `unsafeFrom`; `Repository` / `CrudRepository`; `IriLocker.runWithIriLock`; `IriService`;
    `Vocabulary.{KnoraBase,KnoraAdmin,SalsahGui}`; the `dsp.errors.*` hierarchy; `JsonLDUtil` /
    `RdfFormatUtil`; the Jena `ModelOps` / `ResourceOps` / `StatementOps` / `DatasetOps` extension syntax.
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
    (upward), webapi-api (inverted), webapi-app (`config.AppConfig`, `config.Sipi`), build-toolchain.
- **Used by**: webapi-app, webapi-api, webapi-admin, webapi-ontology, webapi-resources, webapi-standoff,
    webapi-search, webapi-export, webapi-fair, webapi-infrastructure, webapi-triplestore, testkit, test-it,
    test-e2e. The authentication slice and the store adapter for the media server are the two whose main sources
    import none of it. Import counts: `SmartIri` 195 files, `dsp.errors` 190,
    `StringFormatter` 184, `OntologyConstants` 144, `KnoraIris` 121, `dsp.valueobjects` 81, `Vocabulary` 67,
    `InternalIri` 66, `IriConverter` 63, `LanguageCode` 61.
- **Boundary rules**:
    - The foundation must not import Projects, Identity and Access, Data Model, Resources, HTTP delivery,
        responders or application composition (MODULARIZATION-PLAN.md Phase 1 gate) - enforcement: docs-only.
        Currently violated by `dsp/errors/Errors.scala`, which imports `GroupIri`, `PermissionIri`,
        `KnoraProject.ProjectIri` and `KnoraProject.Shortcode` from `slice.admin.domain.model`
        plus `KnoraUserService.Errors.UserServiceError`; also `messages/OntologyConstants.scala`
        (`KnoraProject.ProjectIri`), `messages/StringFormatter.scala` (`config.AppConfig`,
        `messages.store.triplestoremessages.*`, `messages.v2.responder.KnoraContentV2`,
        `slice.ontology.domain.model.OntologyName`, `KnoraProject.Shortcode`), `slice/common/KnoraIris.scala`
        and `slice/common/Iris.scala`, the three files under `slice/common/api` (`BaseEndpoints`,
        `AuthorizationRestService`, `KnoraResponseRenderer`),
        `slice/common/repo/rdf/Vocabulary.scala` (`slice.admin.AdminConstants`),
        `slice/common/CommonModule.scala` (`store.triplestore.impl.TriplestoreServiceLive`,
        `store.triplestore.api.FusekiAvailability`) and
        `slice/common/QueryBuilderHelper.scala`.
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
        public surface - enforcement: docs-only.
    - Never add a variant to `BaseEndpoints.errorOutputs`; it is attached to every endpoint and a typed
        variant serializes the exception `message` verbatim on unauthenticated routes. Declare variants on the
        producing endpoint with `errorOutVariantsPrepend` - enforcement: review (`CONVENTIONS.md` and `REVIEW.md`,
        "Error handling"). One exception exists: the lost-triplestore-connection `503` (matched by
        `FusekiAvailability.isConnectionLevel`, fixed body, `Retry-After`), which serializes no exception message;
        `DspApiServer`'s exception handler answers the same for a defect.
    - `NegotiatesOwnAccept` marks an endpoint that decides its own answer to any `Accept` header; the server
        then skips its `406` check for it. `RequiresMethod` (with `.head` alongside `.get`) pins an endpoint's
        HTTP method. `StringFormatter.projectArkUrl` builds a project's ARK URL - enforcement: review.
    - Never call `unsafeFrom` in responders or RestServices, and never `.die` on an IRI conversion failure -
        enforcement: review (`docs/development/iri-handling.md`).
    - New value types extend `Value[A]` with a `WithFrom` or `StringValueCompanion` companion rather than a
        raw `String` - enforcement: review (`docs/development/value-types.md`).
    - Wiring: shared inventory. `CommonModule.layer` is registered in `core/LayersLive.scala` and its
        `Provided` type appears in the aggregate environment; new foundation services are added to
        `CommonModule.{Dependencies,Provided,layer}`.
- **Durable state**:
    - `IriLocker.lockMap`, a JVM-global `ConcurrentHashMap[IRI, IriLock]`, single writer
        `IriLocker.runWithIriLock` but seven call-site owners across webapi-admin (`PermissionsResponder`,
        `ListsResponder`), webapi-ontology (`OntologyResponderV2`, `OntologyMappingRestService`),
        webapi-resources (`ObjectAccess` for every v2 write on an existing resource, `CreateResourceV2Handler`
        for a new resource's IRI) and
        webapi-standoff (`StandoffResponderV2`). Keys are ad hoc (`ONTOLOGY_CACHE_LOCK_IRI`,
        `LISTS_GLOBAL_LOCK_IRI`, `PERMISSIONS_GLOBAL_LOCK_IRI`, resource IRIs, `"<projectIri>/mappings"`)
        with no shared key registry. Single-JVM only.
    - `StringFormatter.generalInstance`, a global `private var`, has two writers: `StringFormatter.live` and
        `initForTest`, which can race in the same JVM.
    - `StringFormatter.smartIriCache`, single writer `getOrCacheSmartIri`.
    - No Fuseki named graph is owned here; `IriService` only reads, and `FileUtil` writes caller-supplied
        paths.
    - `OntologyConstants` (1092 lines) mixes generic vocabulary (`Rdf`, `Rdfs`, `Owl`, `Xsd`, `SchemaOrg`)
        with context-owned vocabulary (`KnoraBase`, `KnoraAdmin`, `KnoraApiV2Complex`, `KnoraApiV2Simple`,
        `Standoff`, `NamedGraphs`, `Fuseki`) and duplicates much of `slice/common/repo/rdf/Vocabulary.scala`.
    - `modules/webapi/BUILD.bazel` builds one `scala_library` covering all of webapi, so no Bazel visibility
        can enforce any rule above until Phase 1 splits targets.
- **Fingerprint**: `b9dc27e0e4ab`

### webapi-security

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/security/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/security/**`
- **Purpose**: Authentication decisions and authorization-scope derivation. Verifies credentials, issues and
    invalidates sessions via JWT, and resolves a user's permissions into the `Scope` embedded in their token.
    Also verifies the Ed25519 service tokens of trusted export services, which are not users (ADR-0014).
    Hosts the Authentication bounded context; the JWT mechanics live in webapi-infrastructure and jwt.
- **Key entities**: `Authenticator`, `AuthenticatorLive`, `AuthenticatorError`, `ScopeResolver`,
    `CredentialsIdentifier`, `KnoraCredentialsV2`, `SecurityModule`, `ServiceTokenVerifier`,
    `ServiceTokenRejection`, `ServicePrincipal`, `TrustedServiceKeys`, `TrustedServiceKey`, `ExportCaller`
- **Public interface**: the `Authenticator` trait (`calculateCookieName`, `invalidateToken`, `parseToken`,
    `authenticate` overloads for `UserIri` / `Username` / `Email` plus password and for a bare JWT string);
    `ScopeResolver.resolve(user): UIO[Scope]`; `ServiceTokenVerifier.verify(token): IO[ServiceTokenRejection,
    ServicePrincipal]`; `TrustedServiceKeys.parse` / `.layer`; the `ExportCaller` enum (`Admin(user)`,
    `Service(principal)`); `SecurityModule.layer` / `.Provided` / `.Dependencies`; the `AuthenticatorError` enum.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/security/SecurityModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/security/Authenticator.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/security/ScopeResolver.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/security/ServiceTokenVerifier.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/security/TrustedServiceKeys.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/security/ExportCaller.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/common/api/BaseEndpoints.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/v2/authentication/AuthenticationRestService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
- **Depends on**: webapi-infrastructure (`JwtService`, `InvalidTokenCache`, `Scope` / `ScopeValue`),
    webapi-admin (`KnoraProjectService`, `PasswordService`, `UserService`, `KnoraUserRepo.builtIn`, and the
    domain models `User`, `UserIri`, `Username`, `Email`, `Permission`), webapi-app (`AppConfig`, for
    `knoraApi.externalKnoraApiHostPort` in the cookie name; `KnoraApi`, for the service-token audience;
    `ServiceIdentityConfig`, for the trusted keys), webapi-common (`ServiceName`), jwt (`EdDsaJwt`,
    `JwtClaim`), build-toolchain.
- **Used by**: webapi-common (`BaseEndpoints` builds its policy factories from
    `Authenticator`), webapi-api (`AuthenticationRestService`, `AuthenticationEndpointsV2`, `ApiV2Module`,
    `V3BaseEndpoint`, `ApiV3Module`), webapi-app, ingest (`IngestModule.endpointsLayer` takes `Authenticator`),
    testkit, test-it, test-e2e.
- **Boundary rules**:
    - Authenticated routes obtain the current user through a `BaseEndpoints` policy factory
        (ADR-0013), never by re-deriving credentials from headers or cookies in a rest service -
        enforcement: review.
    - A logged-out token is checked against `InvalidTokenCache` before being honored;
        `Authenticator.parseToken` and `authenticate` do this on every call, and a new authentication path
        skipping the `invalidTokens.contains` check would silently accept revoked tokens - enforcement:
        docs-only.
    - `ScopeResolver` is the only place administrative permissions become a `Scope`; JWT-embedded
        authorization originates here - enforcement: docs-only.
    - No reach-ins observed: nothing imports `AuthenticatorLive` or `ScopeResolver` internals; consumption is
        through `SecurityModule.Provided`.
    - Only the routing function of `V3BaseEndpoint.systemAdminOrExportServicePolicy` calls
        `ServiceTokenVerifier`; it routes a token by its exact header `alg` (`EdDSA` to the verifier, anything
        else to `Authenticator`), so a service token never reaches the user path. `SecurityModule.Provided` makes
        the verifier injectable anywhere (ADR-0014) - enforcement: review.
    - webapi-security depends on webapi-common for `ServiceName` while `BaseEndpoints` (webapi-common) builds on
        `Authenticator` and `ExportCaller`: a known two-way edge; moving `ServiceName` into webapi-security (an
        ADR-0014 open point) would remove one direction - enforcement: review.
    - A rejected service token logs one WARN line with its reason; the token is never logged, and the `kid`
        only once it matched a configured key - enforcement: test (`ServiceTokenVerifierSpec`).
    - Wiring: shared inventory. `SecurityModule.layer` (`ScopeResolver.layer >+> AuthenticatorLive.layer >+>
        TrustedServiceKeys.layer >+> ServiceTokenVerifier.layer`) is registered once in `core/LayersLive.scala`;
        there is no reserved-path mechanism.
- **Durable state**: none owned. It writes through webapi-infrastructure's `InvalidTokenCache` (single writer
    `Authenticator.invalidateToken`) and only reads user and project state owned by webapi-admin.
    - `Authenticator.authenticate(jwtToken)` re-derives the `User` via `getUserByIri` rather than trusting a
        cached principal, so every authenticated request re-reads the user from webapi-admin.
    - Only `AuthenticatorLiveSpec` exists for this slice; `ScopeResolver` has no dedicated spec.
- **Fingerprint**: `b472a2ada8f8`

### webapi-infrastructure

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/infrastructure/**`
- **Purpose**: Cross-cutting technical services with no domain knowledge: JWT issuing and parsing, an
    in-memory Ehcache cache manager and the caches built on it, CSV writing, OpenTelemetry setup and
    span-sanitization helpers, a traced HTTP client backend, and the metrics and docs HTTP server.
- **Key entities**: `JwtService`, `JwtServiceLive`, `Jwt`, `InvalidTokenCache`, `CacheManager`, `EhCache`,
    `CsvService`, `Scope`, `ScopeValue`, `MetricsServer`, `PrometheusRoutes`, `OtelSetup`, `SanitizedSpan`,
    `TracingHttpClient`, `InfrastructureModule`
- **Public interface**: `JwtService` (`createJwt`, `createJwtForDspIngest`, `parseToken`,
    `extractUserIriFromToken`); `InvalidTokenCache` (`put` / `contains`); `CacheManager` (`createCache`,
    `clearAll`) and `EhCache[K,V]`; `Scope` / `ScopeValue`; `CsvService`; the `SanitizedSpan` helpers;
    `TracingHttpClient.layer`; `MetricsServer.make` / `MetricsServerEnv`; `InfrastructureModule.layer` /
    `.Provided` / `.Dependencies`.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/InfrastructureModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/JwtService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/CacheManager.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/InvalidTokenCache.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/Scope.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - `docs/observability/instrumentation-recipe.md`
- **Depends on**: webapi-app (`DspIngestConfig`, `JwtConfig` via `org.knora.webapi.config`), webapi-admin
    (`Scope.scala` imports `KnoraProject.Shortcode` to key project-scoped scopes), webapi-common
    (`dsp.errors.BadCredentialsException`, `dsp.valueobjects.Iri` / `UuidUtil`), webapi-api (inverted:
    `MetricsServer` and `DocsServer` read `Endpoints.serverEndpoints` to build the OpenAPI and Swagger UI),
    jwt, build-toolchain.
- **Used by**: webapi-security, webapi-admin (`CacheManager` in `AdminModule`, `AdminRepoModule`,
    `AdminDomainModule`, `EntityCache`, `ViewRestrictionsRepo`), webapi-api (`CacheManager` in
    `AdminApiModule` and `StoreRestService`, `CsvService` in `MetadataServerEndpoints` /
    `MetadataRestService`), webapi-standoff (`CacheManager` in `StandoffMappingService`), webapi-export
    (`CsvService`), webapi-search (`SanitizedSpan` in `SearchResponderV2`), webapi-api (`SanitizedSpan` in
    `SparqlPassthroughRestService`), webapi-triplestore and
    webapi-sipi-client and webapi-fair (`TracingHttpClient`), webapi-app (`SanitizedSpan`, `OtelSetup`, `MetricsServer`),
    testkit, test-it, test-e2e.
- **Boundary rules**:
    - New per-slice caches are created via `CacheManager.createCache`, not by instantiating Ehcache directly -
        enforcement: docs-only.
    - `TracingHttpClient` and `OtelSetup` are consumed as bare `ZLayer` values by their callers
        (`DspIngestClient`, `TriplestoreServiceLive`, `SipiServiceLive`, `LayersLive`) rather than through
        `InfrastructureModule.Provided`. They are layer factories, not shared singletons, so
        `InfrastructureModule` is not the complete public surface of this slice - enforcement: docs-only.
    - Span status and description sanitization for user-supplied-text code paths goes through `SanitizedSpan`
        per `docs/observability/instrumentation-recipe.md` - enforcement: review.
    - No reach-ins observed: nothing outside `slice/infrastructure/**` imports an internal `*Live` or private
        constructor.
    - Wiring: shared inventory. New services are added to `InfrastructureModule.Provided` / `.layer`, which is
        registered once in `core/LayersLive.scala`; `TracingHttpClient` and `OtelSetup` are the exception.
- **Durable state**: in-memory only, process-local, lost on restart. The underlying `org.ehcache.CacheManager`
    has a single writer, created and closed by `CacheManager.layer` as a `ZLayer.scoped` acquire and release.
    `InvalidTokenCache`'s backing `EhCache` has one writer path, `Authenticator.invalidateToken` on logout;
    `contains` is read-only.
    - `MetricsServer` also serves the OpenAPI and Swagger docs UI on the same port as `/metrics`.

### webapi-triplestore

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/store/triplestore/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/store/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/store/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/store/**`
- **Purpose**: The RDF platform technical module and sole in-process gateway to the Fuseki triplestore: typed
    SPARQL query and update, raw passthrough, graph and repository dump and restore, compaction, health
    check, plus the repository schema-upgrade machinery that migrates data across `knora-base` versions on
    startup.
- **Key entities**: `TriplestoreService`, `TriplestoreServiceLive`, `FusekiTriplestore`, `FusekiPaths`,
    `TriplestoreStatus`, `DefaultRdfData`, `RepositoryUpdater`, `RepositoryUpdatePlan`, `UpgradePlugin`,
    `GraphsForMigration`, `MigrateOnlyBuiltInGraphs`, `SparqlSelectRequest`, `StringLiteralV2`,
    `RdfDataObject`, `SparqlPassthroughException`, `TriplestoreException`, `FusekiAvailability`,
    `FusekiAvailability.SlowQuery`
- **Public interface**: the `TriplestoreService` trait (`query(Ask|Select|Construct|Update)`, `queryRdf`,
    `queryRdfModel`, `rawQuery`, `queryToFile`, `downloadGraph`, `downloadRepository`, `uploadRepository`,
    `uploadNQuads`, `resetTripleStoreContent`, `insertDataIntoTriplestore`, `checkTriplestore`, `probeConnection`,
    `dropGraph`,
    `dropGraphByIri`, `dropDataGraphByGraph`, `compact`); `TriplestoreService.Queries.*` including the
    `SparqlTimeout` tiers; `RepositoryUpdater.maybeUpgradeRepository`; the `TriplestoreMessages` types;
    `FusekiAvailability` (`isAvailable`, `keepProbing`, and the classifiers `isConnectionLevel` and `SlowQuery`).
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/store/triplestore/api/TriplestoreService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/store/triplestore/impl/TriplestoreServiceLive.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/store/triplestore/upgrade/RepositoryUpdatePlan.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/store/triplestore/upgrade/RepositoryUpdater.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/common/CommonModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - `docs/development/fuseki-query-execution.md`
- **Depends on**: webapi-common (`QueryBuilderHelper`, `InternalIri`, `RdfModel`, `messages/util/rdf/*`),
    webapi-infrastructure (`TracingHttpClient`), webapi-admin (seven upgrade plugins import
    `slice.admin.*`), webapi-app (`config.Triplestore`, `config.Fuseki`), fuseki (remote-owned),
    build-toolchain.
- **Used by**: webapi-ontology (30 importers, the largest consumer), webapi-resources (18), webapi-admin,
    webapi-export, webapi-common (`CommonModule`, and `BaseEndpoints`' lost-connection `503` reads
    `FusekiAvailability.isConnectionLevel`), webapi-api, webapi-standoff, webapi-search (`SlowQuery`), webapi-app
    (`core/Db.scala`, `core/LayersLive.scala`, `core/RequestGate.scala`, `core/DspApiServer.scala`), testkit,
    test-it, test-e2e. Every webapi component is in effect an RDF-platform user; this is the
    intrinsic-dependency hub of the module.
- **Boundary rules**:
    - Callers go through `TriplestoreService`'s typed `query` / `rawQuery` API, never constructing SPARQL
        HTTP calls themselves - enforcement: review.
    - `store.triplestore.impl.*` is private wiring detail; only `CommonModule` references
        `TriplestoreServiceLive` directly - enforcement: docs-only. Currently violated by
        `slice/api/admin/service/AuthorizationRestServiceSpec.scala`, which imports the `Live` class instead
        of the mockable trait.
    - `upgrade/RepositoryUpdatePlan.builtInNamedGraphs` and `upgrade.GraphsForMigration` are reached into by
        export and migration tests (`ExportServiceSpec`, `ProjectMigrationImportServiceSpec`,
        `ProjectMigrationExportServiceSpec`, `SparqlPassthroughTestEnv`, `ReadResourcesServiceLiveSpec`); no
        export-facing accessor for the built-in graph set exists yet - enforcement: docs-only.
    - New SPARQL query sites use the `sparql"..."` interpolator, not RDF4J SparqlBuilder or string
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
    - `store.triplestore.errors` is a leaf: it imports nothing from `store.triplestore.api` - enforcement: review.
    - Wiring: shared inventory. New upgrade plugins are registered in
        `RepositoryUpdatePlan.makePluginsForVersions`; the service itself is one
        `TriplestoreServiceLive.layer` in `CommonModule.scala`, next to `FusekiAvailability.layer`.
- **Durable state**: the Fuseki-hosted RDF dataset and all its named graphs. `TriplestoreServiceLive` is the
    only code path issuing HTTP writes, but every domain slice calling `query(Update)`, `insert` or
    `dropGraph` is a logical writer of its own graphs, so multi-writer risk is per graph, not per component.
    No cache sits in front of Fuseki here.
    - `FusekiAvailability`'s state (available, failed probes, calls that found Fuseki unreachable) and its
        probe-now queue, process-local; writers `recordFailure` (from `TriplestoreServiceLive`) and the probe loop
        `RequestGate.layer` forks.
    - `docs/05-internals/design/principles/store-module.md` is stale: it describes a pre-ZIO `StoreManager`
        actor hierarchy that no longer exists.
    - The test-only `TriplestoreServiceInMemory` lets most unit specs avoid a live Fuseki;
        `TriplestoreServiceLive` behavior is exercised only by test-it.
    - The `SparqlTimeout` tiers (Standard, Maintenance, Gravsearch, Search, SearchProbe, ViewRestrictions,
        ViewRestrictionsCounts, added in DEV-6864; PermissionSetBackfill for the startup link backfill) are a load-bearing budget scheme; a new caller picks a tier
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
- **Depends on**: webapi-admin (`DspIngestClient`, `KnoraProject.Shortcode`,
    `MaintenanceRequests.AssetId`), webapi-infrastructure (`TracingHttpClient`), webapi-api (inverted, the
    three `store/iiif` files import `slice.api.*`), webapi-fair (the `FairAssets` port), sipi (remote-owned),
    ingest (in-process, through `DspIngestClient` and, in `FairAssetsLive`, `swiss.dasch.domain.AssetInfoService`),
    build-toolchain.
- **Used by**: webapi-resources (`ResourcesResponderV2`, `ResourceUtilV2`), webapi-common
    (`ApiComplexV2JsonLdRequestParser`, `ConstructResponseUtilV2`), webapi-ontology (`OntologyTransformer`),
    webapi-standoff (`StandoffMappingService`), webapi-app, testkit, test-it, test-e2e. No responder or
    slice calls Sipi's HTTP API outside this component.
- **Boundary rules**:
    - Only `SipiServiceLive` and `SipiServiceMock` implement `SipiService`; other callers depend on the
        trait - enforcement: review (no sealed or private constraint in code).
    - `store.iiif.impl.SipiServiceMock` is a test double living under `main`, so it is importable without a
        test-scope boundary. Three specs (`OntologyTransformerSpec`, `ApiComplexV2JsonLdRequestParserSpec`,
        `ValueOrderingSpec`) import it directly, which is intended usage, but the component has no
        structural test and main separation for its mock - enforcement: docs-only.
    - `getTextFileRequest` is documented as internal, not for arbitrary external URLs - enforcement:
        docs-only (a method comment, no runtime check).
    - `IngestModule.layer` (ingest) is the single construction of the ingest sidecar reader
        (`AssetInfoService`), shared by webapi-export and `FairAssetsLive`; no consumer builds its own -
        enforcement: review. `FairAssetsLive` implements the `FairAssets` port of webapi-fair.
    - Wiring: shared inventory. `SipiServiceLive.layer` is the sole `SipiService` binding, registered once in
        `core/LayersLive.scala`, which also registers `IngestModule.layer` and `FairAssetsLive.layer`.
- **Durable state**: none owned. This component is stateless; durable asset bytes and metadata live in Sipi's
    file store. Asset info is written only by ingest; it is read through `DspIngestClient` and, in-process, through
    ingest's `AssetInfoService` by `FairAssetsLive` and webapi-export. `SipiServiceLive` only reads.
    - No integration test targets `SipiServiceLive` itself. Live Sipi behavior is exercised indirectly by
        `test-it`'s `SipiIT.scala` and `test-e2e`'s `KnoraSipiIntegrationV2ITSpec`, a coverage gap if the
        error-mapping logic changes.
    - `SipiService` predates and is narrower than `DspIngestClient`; the two are layered, not duplicates.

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
    users, groups, passwords, licences and legal info, restricted view. It also straddles Permission policy,
    the Lists part of Data Model via the legacy `ListsResponder`, and Operations via maintenance actions and
    project erase and export. HTTP endpoints for all of it live in webapi-api.
- **Key entities**: `AdminModule`, `AdminDomainModule`, `AdminRepoModule`, `AdminConstants`, `KnoraProject`,
    `KnoraUser`, `KnoraGroup`, `KnoraProjectRepo`, `KnoraUserRepo`, `KnoraGroupRepo`, `KnoraProjectService`,
    `KnoraUserService`, `UserService`, `ProjectService`, `ProjectEraseService`, `ProjectExportService`,
    `AdministrativePermissionRepo`, `DefaultObjectAccessPermissionRepo`, `PermissionIri`, `RestrictedView`,
    `DspIngestClient`, `AbstractEntityRepo`, `CachingEntityRepo`, `EntityCache`, `ListsResponder`,
    `PermissionsResponder`, `AssetPermissionsResponder`, `AssetPermissionsCache`, `FairProjectsLive`,
    `ProjectDataGraphsLive`, `ViewRestrictionsRowCache`, `ViewRestrictionsAudience`, `ValueCountFold`,
    `ViewRestrictionsClassification`, `UnreferencedAssetsService`, `AssetReferencesRepo`
- **Public interface**: `AdminModule.layer`, providing `AdminDomainModule.Provided` (`KnoraProjectService`,
    `KnoraUserService`, `KnoraGroupService`, `UserService`, `GroupService`, `ProjectService`,
    `ProjectEraseService`, `LegalInfoService`, `PasswordService`, `MaintenanceService`,
    `AdministrativePermissionService`, `DefaultObjectAccessPermissionService`, `ViewRestrictionsService`,
    `ViewRestrictionsByPropertyService`, `KnoraUserToUserConverter`, `UnreferencedAssetsService`); the repo traits `KnoraProjectRepo`,
    `KnoraUserRepo`, `KnoraGroupRepo` with their `builtIn` sets; the domain value types `ProjectIri`,
    `Shortcode`, `Shortname`, `UserIri`, `GroupIri`, `Email`, `Username`, `Permission`, `PermissionIri`,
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
        `docs/05-internals/design/api-admin/administration.md`; neither fits in seven files.
- **Depends on**: webapi-common, webapi-triplestore, webapi-infrastructure, webapi-ontology, webapi-app
    (`config.AppConfig`, `DspIngestConfig`), webapi-api (inverted: the domain imports
    `slice.api.admin.model.Project`, `UserDto`, `Codecs`, `PagedResponse`), webapi-resources (reach-in:
    `ListsResponder` imports 13 query classes from `slice.resources.repo`), webapi-fair (`FairProjectsLive`
    implements the `FairProjects` port), webapi-search (`ProjectDataGraphsLive` implements the
    `ProjectDataGraphs` port), ingest (in-process: `DspIngestClientLive` runs on ingest's services and
    `IngestFetchAssetPermissions` implements ingest's `FetchAssetPermissions` port), build-toolchain.
- **Used by**: webapi-api, webapi-resources, webapi-export, webapi-ontology, webapi-search, webapi-security,
    webapi-standoff, webapi-common, webapi-triplestore, webapi-sipi-client, webapi-infrastructure,
    webapi-fair (the `Shortcode` and `Permission` types), webapi-app, ingest (`IngestModule` builds
    `DspIngestClientLive` and takes `AssetPermissionsCache`), sipi (remote-owned, the Lua scripts
    call `GET /admin/files/*`), testkit, test-it, test-e2e.
- **Boundary rules**:
    - `FairProjectsLive` (`slice/admin/domain/service`) implements the `FairProjects` port declared by
        webapi-fair and is wired only in `core/LayersLive.scala` - enforcement: review.
    - `ProjectDataGraphsLive` (`slice/admin/domain/service`) implements the `ProjectDataGraphs` port declared
        by webapi-search, derives the graph through `KnoraProjectService.getDataGraphForProject` (which delegates
        to `ProjectService.projectDataNamedGraphV2`), and is wired only in `core/LayersLive.scala` - enforcement:
        review.
    - Outside callers depend on `AdminModule.layer` and the repo traits, never on `slice.admin.repo.**` -
        enforcement: review. Currently violated in main code by `responders/admin/PermissionsResponder.scala`
        line 46 (`DefaultObjectAccessPermissionRepoLive`) and
        `responders/admin/AssetPermissionsResponder.scala` line 16 (`slice.admin.repo.FileValuePermissionsQuery`).
    - Test suites of other components must not wire admin `*RepoLive` classes directly - enforcement: review.
        Currently violated by 10 specs across webapi-security, webapi-resources, webapi-export,
        webapi-ontology, webapi-common and webapi-api, all importing `KnoraUserRepoLive`,
        `KnoraProjectRepoLive`, `KnoraGroupRepoLive`, `AdministrativePermissionRepoLive` or `LicenseRepo`.
    - The admin domain must not import API DTOs; request and response models belong in webapi-api -
        enforcement: review. Currently violated by 50 `slice.api.admin` import lines in the main code of
        `slice/admin` and `responders/admin` (`git grep -h 'slice\.api\.admin' -- <those paths> | wc -l`,
        2026-10-16), among them `ValueCountFold` and `ViewRestrictionsAudience` (the report's `Audience`,
        `Visibility` and count types).
    - The view-restrictions report reads its counts only through `ViewRestrictionsRowCache`; only
        `ViewRestrictionsService.classSummaries` refreshes it. Value counts are read in one query per project,
        scoped to the project's data graph, with `?value knora-base:isDeleted false` as its only
        constant-object pattern - enforcement: static-analysis for the existing queries (golden query files in
        `src/test/resources/.../slice/admin/repo/` and the algebra checks in `ViewRestrictionsQuerySpec`), review
        for new ones.
    - List persistence queries belong to whichever component owns lists; `ListsResponder` must not import
        `slice.resources.repo.*` query classes - enforcement: review. Currently violated by 13 imports in
        `ListsResponder.scala`.
    - New repo traits ship an in-memory companion at
        `modules/webapi/src/test/.../service/<Name>InMemory.scala` - enforcement: review (`CONVENTIONS.md`
        section Services, `REVIEW.md` line 18). Currently violated by `KnoraGroupRepoInMemory`, defined inside
        `KnoraGroupRepoLiveSpec.scala`, and `KnoraProjectRepoInMemory`, at `slice/admin/domain/repo/`.
    - New SPARQL uses the `sparql"..."` interpolator; no file in `slice/admin` or `responders/admin` imports the
        RDF4J `SparqlBuilder` (`git grep -l 'org.eclipse.rdf4j.sparqlbuilder' -- <those paths>`, 2026-10-16) -
        enforcement: review (`REVIEW.md` § SPARQL).
    - No compile-time or Bazel enforcement exists: all of webapi is one `//modules/webapi:webapi` target with
        `//visibility:public` - enforcement: docs-only.
    - Wiring: shared inventory. Domain services register in `AdminDomainModule.scala`, repos in
        `AdminRepoModule.scala`; the three `responders/admin` services bypass both and register individually
        in `core/LayersLive.scala`; HTTP registration happens in webapi-api.
- **Durable state**:
    - Named graph `http://www.knora.org/data/admin` (`AdminConstants.adminDataNamedGraph`), multi-writer:
        `KnoraUserRepoLive`, `KnoraGroupRepoLive`, `KnoraProjectRepoLive` via `AbstractEntityRepo`,
        `ReplaceUserIriAction`, `ReplaceUserIriInProjectAction`, plus webapi-export's
        `ProjectDataImportService` and `ProjectMigrationImportService` and the webapi-triplestore upgrade
        plugins (PR3110, PR3111, PR3112, PR3383, PR3612, `MigrateRemoveProjectStatus`).
    - Named graph `http://www.knora.org/data/permissions` (`AdminConstants.permissionsDataNamedGraph`),
        multi-writer: `AdministrativePermissionRepoLive`, `DefaultObjectAccessPermissionRepoLive` and the
        webapi-export import services.
    - Project data graphs `.../data/<shortcode>/<shortname>` (`ProjectService.projectDataNamedGraphV2`),
        multi-writer: admin writes via `LegalInfoService`, `TopLeftCorrectionAction`, `ProjectEraseService`
        and `ListsResponder`, while webapi-resources owns the same graphs.
    - EhCache instances `knoraProject`, `knoraUser`, `knoraGroup` via `EntityCache` / `CachingEntityRepo`,
        single writer each. `AssetPermissionsCache`, single writer. `ViewRestrictionsRowCache` (in-memory
        zio-cache of the report's count rows, 10-minute TTL), loaded only through `ViewRestrictionsRepo` and
        invalidated only by `ViewRestrictionsService.classSummaries`. Project export TriG and zip files on disk
        (`ProjectExportService`), single writer.
    - `responders/admin` is the legacy migration parking lot: `ListsResponder`, `PermissionsResponder`,
        `AssetPermissionsResponder` and `AssetPermissionsCache` have no slice home and are excluded from
        review scope by `REVIEW.md` line 86.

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
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/v2/responder/listsmessages/**`
- **Purpose**: Hosts the Data Model bounded context: ontology, class, property and cardinality definitions,
    the built-in `knora-base`, `knora-admin`, `salsah-gui` and `standoff-onto` Turtle ontologies, SHACL
    shapes, the schema-transformation rules between internal and API v2 schemas, and the in-memory ontology
    cache every other context reads. It also straddles Resources and Values through the instance-usage
    queries and Lists through the v2 lists response messages. `OntologyTransformer`, the v3 bulk import's
    transformer, derives each object's permission-set link and the sets themselves.
- **Key entities**: `OntologyModule`, `OntologyCache`, `OntologyCacheLive`, `OntologyCacheData`,
    `OntologyRepo`, `OntologyRepoLive`, `OntologyCacheHelpers`, `OntologyTriplestoreHelpers`,
    `CardinalityService`, `CardinalityHandler`, `OntologyHelpers`, `OntologyResponderV2`,
    `OntologyTransformer`, `StandoffEntityInfoService`, `PredicateRepository`, `IdSource`, `Cardinality`,
    `OntologyName`, `RepresentationClass`, `FairClassesLive`, `ReadOntologyV2`, `ReadClassInfoV2`, `ReadPropertyInfoV2`,
    `ClassInfoContentV2`, `PropertyInfoContentV2`, `OwlCardinality`,
    `KnoraBaseToApiV2ComplexTransformationRules`, `KnoraBaseToApiV2SimpleTransformationRules`,
    `ListGetResponseV2`, `NodeGetResponseV2`, `ServeStoredXml`, `StandoffSelection`, `StandoffLink`
- **Public interface**: `OntologyModule.layer` / `.Provided` (`CardinalityService & OntologyCache &
    OntologyCacheHelpers & OntologyRepo & OntologyTriplestoreHelpers & StandoffEntityInfoService &
    ValueRepo`), plus `OntologyResponderV2`, `OntologyTransformer`, `CardinalityHandler` and `IdSource` wired
    separately in `LayersLive`; the value types `Cardinality`, `OntologyName`, `RepresentationClass`,
    `OntologyMappingExternalIri`; the read models `ReadOntologyV2`, `ReadClassInfoV2`, `ReadPropertyInfoV2`,
    `EntityInfoGetResponseV2`, `StandoffEntityInfoGetResponseV2`, `CheckSubClassResponseV2`,
    `ReadOntologyMetadataV2`; the internal `ServeStoredXml` rendering option (webapi-api states who may add
    it); `SchemaOptions.serveStoredXml`, read by `StandoffSelection.from`, which derives which standoff a
    resource query loads; `StandoffLink`, the one owner of the `valueHasXml` read-side filter that the resource, search and
    Gravsearch query builders place around their standoff link triple.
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
        `docs/development/sparql-queries.md`.
- **Depends on**: webapi-common, webapi-triplestore, webapi-admin, webapi-resources, webapi-standoff,
    webapi-sipi-client (`OntologyTransformer` only), webapi-app (`AppConfig`), webapi-api (inverted),
    webapi-fair (`FairClassesLive` implements the `FairClasses` port), sparql-builder (23 files under
    `slice/ontology/repo`), build-toolchain.
- **Used by**: webapi-app, webapi-api, webapi-admin, webapi-search, webapi-resources, webapi-export,
    webapi-standoff, webapi-common, testkit, test-it, test-e2e.
- **Boundary rules**:
    - `FairClassesLive` (`slice/ontology/domain/service`) implements the `FairClasses` port declared by
        webapi-fair and is wired only in `core/LayersLive.scala` - enforcement: review.
    - Outside callers use `OntologyRepo`, `OntologyCache` or `OntologyCacheHelpers`, never
        `slice.ontology.repo.*Query` classes - enforcement: docs-only. Currently violated by
        `responders/IriService.scala` in webapi-common (`CheckIriExistsQuery`, `IsClassUsedInDataQuery`,
        `IsEntityUsedQuery`) and `slice/api/v3/ontology/OntologyMappingRestService.scala` in webapi-api
        (`AddMappingQuery`, `RemoveMappingQuery`, `MappingPredicate`).
    - No component outside this one names a `*Live` implementation; wire through `OntologyModule.layer` -
        enforcement: docs-only. Currently violated by specs in webapi-admin, webapi-api, webapi-resources,
        webapi-export and webapi-security that build environments from `OntologyRepoLive`, `OntologyCacheLive`
        and `StandoffEntityInfoServiceLive`.
    - The Data Model context must not depend on HTTP delivery; ontology domain and responder code must not
        import API request DTOs - enforcement: docs-only. Currently violated by `OntologyResponderV2` and
        `OntologyMessagesV2`, which import `slice.api.v2.ontologies.*` at 25 sites.
    - Only this component reads `src/main/resources/knora-ontologies/**` and `shacl/**` - enforcement:
        docs-only. Currently violated by `store/triplestore/upgrade/RepositoryUpdatePlan.scala`
        (webapi-triplestore) and `slice/export/domain/ProjectMigrationImportValidator.scala` (webapi-export,
        the sole reader of the SHACL shapes); both read the classpath resources without a Scala import, so
        the coupling is invisible to import-based analysis.
    - Built-in ontology edits follow the version-bump rules and regenerate fixtures via
        `OntologyFormatsE2ESpec`; generated ontology fixtures are never hand-edited - enforcement: review
        (`REVIEW.md` section Ontology and RDF).
    - New SPARQL uses the `sparql"..."` interpolator; the existing `repo/*Query` classes using
        `QueryBuilderHelper` are grandfathered - enforcement: review.
    - Wiring: shared inventory. New services register in `OntologyModule.scala` in both the `Provided` type
        and the `layer` composition; `OntologyResponderV2`, `OntologyTransformer`, `CardinalityHandler` and
        `IdSourceLive` register in `core/LayersLive.scala` instead because they depend on standoff and Sipi
        layers. New repo traits ship an in-memory double under `src/test/.../repo/service/`.
- **Durable state**:
    - `OntologyCacheData`, held in a ZIO `Ref` inside `OntologyCacheLive`, single writer
        `OntologyCacheLive.refreshCache`, but eight external sites trigger the refresh (`Db`,
        `StoreRestService`, `ProjectEraseService`, `OntologyMappingRestService` four times,
        `ProjectMigrationImportService`, plus in-component `OntologyResponderV2.save` and
        `CardinalityHandler`). Guarded by `OntologyCache.ONTOLOGY_CACHE_LOCK_IRI` via `IriLocker`.
    - Ontology named graphs in Fuseki, multi-writer: `OntologyResponderV2`, `CardinalityHandler`,
        `OntologyMappingRestService` (webapi-api), `ProjectMigrationImportService` (webapi-export),
        `RepositoryUpdater` and `RepositoryUpdatePlan` (webapi-triplestore, built-in graphs) and
        `ProjectEraseService` (webapi-admin, dropping project graphs).
    - The `knora-base` version string, single source `org.knora.webapi.package.KnoraBaseVersionString`, read
        by `OntologyCache` at startup and by `RepositoryUpdater`.
    - `OntologyModule.Provided` re-exports `ValueRepo`, which belongs to webapi-resources, so the module is
        not a pure ontology surface. `IdSource` lives here but serves standoff import and is conceptually
        Resources and Values.
    - Lists are split three ways: v2 response messages here, `ListsResponder` in webapi-admin, and the
        list-node SPARQL in `slice/resources/repo/*ListNode*Query.scala` in webapi-resources.

### webapi-resources

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/v2/responder/resourcemessages/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/v2/responder/valuemessages/**`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/v2/responder/KnoraResponseV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/ResourcesResponderV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/ValuesResponderV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/ResourceUtilV2.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/responders/v2/resources/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/resources/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/messages/v2/responder/valuemessages/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/responders/v2/resources/**`
    - `modules/webapi/src/test/resources/org/knora/webapi/slice/resources/**`
- **Purpose**: Hosts the Resources and Values bounded context: the Resource aggregate, versioned Values, File
    Values, the resource and value read-write flows and their v2 JSON-LD message model. It also carries Data
    Model material that belongs elsewhere: list-node queries and standoff mapping queries.
- **Key entities**: `ResourcesRepo`, `ResourcesRepoLive`, `ValueRepo`, `ReadResourcesService`,
    `ReadResourcesServiceLive`, `MetadataService`, `ResourceInfoRepo`, `ResourceInfoRepoLive`,
    `ValueContentValidator`, `ResourcesResponderV2`, `ValuesResponderV2`, `CreateResourceV2Handler`,
    `ResourceUtilV2`, `ReadResourceV2`, `ValueContentV2`, `TextValueShape`, `ResourceReadyToCreate`,
    `SparqlTemplateLinkUpdate`, `IiifImageRequestUrl`, `ValueHasXmlBackfillService`, `ValueHasXmlBackfillRepo`,
    `ValueHasXmlRenderer`, `ValueHasXmlBackfillQuery`, `PermissionSetBackfill`, `PermissionSetBackfillQuery`, `PermissionSetConsistency`,
    `PermissionSetConsistencyQuery`, `StandoffLinkRefCountQuery`,
    `StandoffLinkRefCountRepo`, `StandoffLinkRefCountRepoLive`, `StandoffLinkRefCountMismatch`, `StandoffLinkRefCountService`,
    `GetResourceInfoQuery`, `ResourceMetadataRules`, `FairResourcesLive`, `BatchEditService`, `BatchEdit`,
    `BatchEditOutcome`, the object-access gate in `slice/resources/access` (`ObjectAccess`, `AccessRequest`,
    `Grant`, `AccessDecision`, `ObjectLoader`, `IntegrityRules`, `LinkValueWrites`, `ReorderSlots`),
    `PermissionSet`, `PermissionSetIri`, `Principal`, `PermissionSetTriples`, `PermissionSetReadCheck`
- **Public interface**: `ReadResourcesService` (10 external importers), `BatchEditService` (the v3 batch
    route's domain service; its layer is wired in `ApiV3Module`, since `ResourcesModule` provides no responders), `ResourcesRepo`, `ValueRepo`,
    `MetadataService`, `ResourceInfoRepo`, `ValueContentValidator`, `ResourcesResponderV2`,
    `ValuesResponderV2`, `ResourceUtilV2`, `CreateResourceV2Handler`, the `ReadResourceV2` /
    `ReadResourcesSequenceV2` / `ValueContentV2` / `CreateResourceRequestV2` message model,
    `IiifImageRequestUrl`, `ResourcesModule.layer`; for writes, `ObjectAccess.within` /
    `withinAsProjectAdmin` with an `AccessRequest`, answering with a `Grant[T]`, and `decideOnly`, which hands
    its check the caller's view, never a grant.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/ResourcesModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/access/ObjectAccess.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/access/Grant.scala`
    - `docs/adr/0013-authorization-policy-enforcement.md` (Addendum 1)
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/repo/service/ResourcesRepoLive.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/repo/service/ValueRepo.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/resources/service/ReadResourcesServiceLive.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/messages/v2/responder/valuemessages/ValueMessagesV2.scala`
    - `docs/development/sparql-queries.md`
    - Sufficiency gap: write paths also need `responders/v2/ResourcesResponderV2.scala`,
        `responders/v2/ValuesResponderV2.scala` and `responders/v2/resources/CreateResourceV2Handler.scala`,
        and the endpoints that call them live in webapi-api.
- **Depends on**: webapi-common, webapi-admin, webapi-ontology, webapi-standoff, webapi-search,
    webapi-triplestore, webapi-sipi-client, webapi-app (`config.AppConfig` only), webapi-api (inverted and
    cyclic), webapi-fair (`FairResourcesLive` implements the `FairResources` port), sparql-builder (35 files
    under `slice/resources/repo`), build-toolchain.
- **Used by**: webapi-api, webapi-app, webapi-search, webapi-standoff, webapi-ontology, webapi-export,
    webapi-admin, webapi-common (`ConstructResponseUtilV2` imports `IiifImageRequestUrl`), testkit, test-it,
    test-e2e. webapi-fair reads resources at runtime through the `FairResources` port and imports nothing
    from here.
- **Boundary rules**:
    - Permission sets live in `http://www.knora.org/data/permissionsets`, which this context owns (ADR-0011).
        Every writer renders a set through `PermissionSetTriples`, so a set shared by many objects is stored one
        way; a set's IRI follows from its grants (`PermissionSet.iri`) - enforcement: lint
        (`//tools/lint:permission_set_rendering`, `tools/lint/permission_set_rendering_allowlist.txt`). The same
        lint keeps every `hasPermissions` write paired with its link: a main file naming `hasPermissions` must be in
        the ratchet `tools/lint/permission_set_write_allowlist.txt`, and joins it only once it writes the link.
        Test fixtures' links and sets TTLs are written only by `just link-permission-sets`
        (`PermissionSetFixtures`, rendering through `PermissionSetTriples`) - enforcement: `PermissionSetFixturesSpec`.
    - Object reads check access only through `PermissionSetReadCheck`, which matches grants in the sets graph
        only - enforcement: `PermissionSetReadCheckSemanticsSpec` (equivalence with
        `PermissionUtilADM.getUserPermissionADM`).
    - Every v2 resource and value write runs inside `ObjectAccess.within` (resource erase:
        `withinAsProjectAdmin`; `candelete`: `decideOnly`, no lock, no grant) and takes what it writes from
        the `Grant`'s target; validation that reads object data runs inside the closure, and rules over values
        hidden from the caller run through `Grant.verify` - enforcement: structure for grant issuance
        (`private[access]` constructors), lint for the package's location and for elevated reads
        (`//tools/lint:check_authz` rules 5 and 4, `tools/lint/elevated_read_allowlist.txt`), review for the
        rest (`REVIEW.md`, `docs/development/code-conventions.md`). The responders keep their public request
        signatures and call the gate themselves; their write bodies are private functions taking the grant.
        Exceptions recorded in ADR-0013 Addendum 1's "Not yet in code": `CreateResourceV2Handler` uses the grant
        only for its first checks and then reads the caller and project from the request, and the in-use answer of
        resource delete and `candelete` lists every referencing resource IRI.
    - The access package depends on `responders.IriLocker` and `responders.v2.SearchResponderV2` (Gravsearch
        for the property-scoped load) and reaches into webapi-search's repo
        (`GetResourceWithSpecifiedPropertiesGravsearchQuery` in `ObjectLoader`) - enforcement: docs-only. No
        layer cycle: `SearchResponderV2` depends on no write responder.
    - `FairResourcesLive` (`slice/resources/service`) implements the `FairResources` port declared by
        webapi-fair and is wired only in `core/LayersLive.scala`. `ResourceMetadataRules`
        (`slice/resources/domain`) holds the pure file-value selection and type-of-data rules shared by
        `FairResourcesLive` and webapi-export's `ExportService` - enforcement: review.
    - Outside callers use `ReadResourcesService`, `ResourcesRepo`, `ValueRepo`, `MetadataService` and
        `ResourceInfoRepo`, not the query classes under `slice/resources/repo` - enforcement: docs-only.
        `PermissionSetTriples` is a named exception: `OntologyTransformer` (webapi-ontology) uses it for the
        bulk import. `PermissionSetReadCheck` is another: `FindResourcesQueries` (webapi-export) uses it to check
        read access inside the export ID queries. Currently violated by `ListsResponder` (12 list-node queries), `StandoffResponderV2` and
        `StandoffMappingService` (`GetMappingQuery`, `CreateNewMappingQuery`, `MappingElement`),
        `SearchResponderV2` (`GetResourcePropertiesAndValuesQuery`, `GetResourcesByClassInProjectPrequery`),
        `ResourceUtilV2` (`GetListNodeQuery`), `OntologyModule` and `ValuesServerEndpoints` (`ValueRepo`).
    - `slice/resources/repo` holds only Resource and Value queries; list-node and standoff-mapping queries
        belong to the Data Model context - enforcement: docs-only. Currently violated by
        `CreateListNodeQuery`, `DeleteNodeQuery`, `UpdateListInfoQuery`, `UpdateNodePositionQuery`,
        `ChangeParentNodeQuery`, `GetListNodeQuery`, `GetListNodeWithChildrenQuery`, `GetParentNodeQuery`,
        `IsListInUseQuery`, `IsNodeUsedQuery`, `ListNodeExistsQuery`, `AskListNameInProjectExistsQuery`,
        `DeleteListNodeCommentsQuery`, `GetMappingQuery` and `CreateNewMappingQuery`.
    - This context does not reach into another slice's `repo/` package - enforcement: docs-only. Currently
        violated by `ResourcesResponderV2` (`slice.search.repo.GetIncomingImageLinksGravsearchQuery`) and
        `ValuesResponderV2` (`slice.search.repo.GetResourceWithSpecifiedPropertiesGravsearchQuery`).
    - Domain services do not depend on HTTP-delivery DTOs - enforcement: docs-only. Currently violated by
        `MetadataService` importing `slice.api.v2.metadata.ResourceMetadataDto`, and webapi-api imports back
        into this component, so the edge is cyclic.
    - No `unsafeFrom` and no `.die` on IRI conversion in responders or RestServices - enforcement: review
        (`REVIEW.md` lines 27-28, `CONVENTIONS.md` lines 44-45).
    - New SPARQL is written with the `sparql"..."` interpolator, never string concatenation - enforcement:
        review.
    - Wiring: shared inventory. `ResourcesModule.layer` registers only `MetadataService`,
        `ResourceInfoRepoLive` and `ValueContentValidator`; `ResourcesRepoLive.layer`,
        `ReadResourcesServiceLive.layer`, `ResourceUtilV2.layer`, `ResourcesResponderV2.layer`,
        `ValuesResponderV2.layer`, `CreateResourceV2Handler.layer`, `ValueHasXmlBackfillRepoLive.layer`,
        `ValueHasXmlBackfillService.layer`, `ValueHasXmlRendererLive.layer`,
        `StandoffLinkRefCountRepoLive.layer`, `StandoffLinkRefCountService.layer`, `ObjectAccess.layer` and
        `ObjectLoader.layer` are listed individually in `core/LayersLive.scala`.
- **Durable state**:
    - The project data named graph in Fuseki holding resource and value triples, multi-writer with no single
        owner. Inside: `ResourcesRepoLive.createNewResource`, `ValueRepo` (`createValue`, `updateValue`,
        `eraseValue`, `reorderValues`, `updateValuePermissions`), `ResourcesResponderV2` via
        `ChangeResourceMetadataQuery`, `ChangeResourceAuthorshipQuery`, `DeleteResourceQuery` and
        `EraseResourceQuery`, and `ValuesResponderV2` via `CreateLinkQuery`, `DeleteLinkQuery`,
        `DeleteValueQuery`, `ChangeLinkTargetQuery` and `ChangeLinkMetadataQuery`. Outside:
        `ListsResponder`, `StandoffResponderV2`, `ProjectDataImportService.uploadNQuads` (webapi-export),
        `TopLeftCorrectionAction` and `ReplaceUserIriInProjectAction` (webapi-admin) and the upgrade plugins
        under `store/triplestore/upgrade/plugins/**` (webapi-triplestore).
    - Invariant: every object's `knora-base:hasPermissions` literal has exactly one matching
        `knora-base:hasPermissionSet` link, written in the same update request as the literal. Ten classes write
        it: `ResourcesRepoLive`, `InsertValueQueryBuilder`, `ValueQueries`, `ChangeResourceMetadataQuery`,
        `CreateLinkQuery`, `DeleteLinkQuery`, `DeleteValueQuery`, `ChangeLinkTargetQuery`,
        `ChangeLinkMetadataQuery` and `OntologyTransformer` (the v3 bulk import). Guards: the lint ratchet above;
        `PermissionSetConsistency` (`PermissionSetConsistencyQuery`) checks the data; nothing runs it at startup,
        a SystemAdmin runs it on demand through `GET /admin/maintenance/permission-sets/consistency`
        (`MaintenanceRestService`), tested by `PermissionSetConsistencySpec`,
        `MaintenancePermissionSetConsistencyE2ESpec` and `ProjectMigrationImportPermissionSetsE2ESpec`.
    - `PermissionSetBackfill` (`PermissionSetBackfillQuery`) is the writer that links objects whose
        literal exists: `Db.init` runs it after the upgrade and before the ontologies load, `StoreRestService`
        after an HTTP reset, and `ProjectMigrationImportService` after the upload of a migration bag. The guard
        `runIfNeeded` skips it when every object is linked. Test: `PermissionSetBackfillSpec`.
    - `knora-base:valueHasXml` has three writers: the value and resource write paths (`InsertValueQueryBuilder`,
        `CreateResourceV2Handler`) and the backfill INSERT (`ValueHasXmlBackfillQuery.insertXml`), which render
        through `TextValueContentV2.computedValueHasXml`, and the v3 bulk import
        (`OntologyTransformer.convertRichtextValue`, webapi-ontology), which calls the same
        `StandoffTagUtilV2.convertStandoffTagV2ToXML` directly. Guards: `ValueHasXmlOnValueWriteE2ESpec`,
        `ValueHasXmlOnResourceCreateE2ESpec`, `MaintenanceBackfillValueHasXmlE2ESpec` and `BulkImportParityE2ESpec`
        and `ValueHasXmlFiveAttributeTagE2ESpec` (test-e2e), over the helpers in `ValueHasXmlTestSupport`, and
        `StandoffRendererGoldenSpec` (webapi unit), which pins the renderer output. Invariant: the output of
        `convertStandoffTagV2ToXML` is persisted as `valueHasXml`, so an output change needs a re-render of the
        stored literals.
        Its read-side consumers are `StandoffLink`, whose `FILTER NOT EXISTS` skips the standoff of values that have
        stored XML (`StandoffSelection.OnlyWithoutStoredXml`); `ConstructResponseUtilV2.makeTextValueContentV2`,
        which fills `TextValueContentV2.storedXml` in serve mode; and `TextValueContentV2.toJsonLDValue`, where the
        stored XML takes precedence over XML rebuilt from standoff.
    - `knora-base:valueHasRefCount` of standoff link values has three writers: the value write path
        (`InsertValueQueryBuilder`, `DeleteValueQuery`), the resource create path (`ResourcesRepoLive`) and the
        v3 bulk import (`OntologyTransformer`, webapi-ontology). The explicit-link queries (`CreateLinkQuery`, `DeleteLinkQuery`,
        `ChangeLinkTargetQuery`, `ChangeLinkMetadataQuery`) write the count of ordinary link values only.
        For text values, `TextValueContentV2.isServedFromStore` owns the link-target computation: the accessors
        `standoffLinkTagIriAttributes` and `standoffLinkTagTargetResourceIris` fail for a served value.
    - Invariant of the standoff link reference count: the count equals the number of current, not deleted text
        values of the source with at least one standoff link tag to the target; the direct `hasStandoffLinkTo`
        exists exactly when that number is above zero; a link value deleted at zero is consistent.
    - Guards of the standoff link reference count: `StandoffLinkRefCountQuery` (the arbiter, a read-only check),
        `StandoffLinkTargets` (`responders/v2`, lifts the served-value failure of the link-target accessors for the
        write paths), `StandoffLinkRefCountService` (the action `check-standoff-link-ref-counts` (`startCheck`/`check`), one run
        per instance at a time), `StandoffLinkRefCountQuerySemanticsSpec` (test-it),
        `MaintenanceCheckStandoffLinkRefCountsE2ESpec`,
        `StandoffLinkRefCountScenariosE2ESpec` and `refCountsConsistent` in `ValueHasXmlTestSupport` (test-e2e).
    - The in-JVM per-IRI write lock `IriLocker.runWithIriLock`, owned by webapi-common, keyed on resource
        IRIs here and on list, permission, ontology and mapping IRIs elsewhere. Here it is taken by `ObjectAccess`
        for every write on an existing resource, and by `CreateResourceV2Handler` on the new resource's IRI.
        Single-JVM only, noted in the comment in `ValuesResponderV2` where the value write runs under it.
    - Golden SPARQL dumps under `modules/webapi/src/test/resources/org/knora/webapi/slice/resources/repo/**`
        (65 files), single writer: the query specs that regenerate them.
    - v2 resource and value writes have one chokepoint, `ObjectAccess`: it loads as `SystemUser` through
        `ObjectLoader`, decides visibility and the level in `AccessDecision`, and hands the write a `Grant`.
        Read enforcement is still split: read permissions are applied late, in `ConstructResponseUtilV2`
        (webapi-common) and the `PermissionUtilADM.getUserPermissionADM` calls of the read paths.
    - `GetStandoffTagByUUIDQuery` lives in test source under `modules/test-it` but sits in this component's
        production package namespace.
- **Fingerprint**: `4ffd8bbc904d`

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
- **Purpose**: Two faces under one component. Mapping definitions parse, persist and validate the XML to
    standoff mapping documents (Data Model, standoff definitions). Standoff tag machinery provides the
    `StandoffTagV2` and `StandoffTagAttributeV2` model and the XML to standoff conversion used when reading
    and writing rich-text values (Resources and Values, standoff markup). `StandoffTagUtilV2` is the seam: it
    depends on `StandoffEntityInfoService` in webapi-ontology but is consumed by resources, search and export.
- **Key entities**: `StandoffMappingService`, `StandoffMappingServiceLive`, `StandoffResponderV2`,
    `StandoffTagUtilV2`, `StandoffTagUtilV2Live`, `XMLToStandoffUtil`, `StandoffStringUtil`, `XMLUtil`,
    `GetXslTransformationMetadataQuery`, `MappingXMLtoStandoff`, `XMLTag`, `XMLTagToStandoffClass`,
    `StandoffTagV2`, `StandoffTagAttributeV2`, `StandoffDataTypeClasses`, `StandoffProperties`,
    `CreateMappingResponseV2`, `GetMappingResponseV2`
- **Public interface**: `StandoffMappingService` (`getMappingV2`, `getXSLTransformation`,
    `getStandoffEntitiesFromMappingV2`); `StandoffResponderV2.createMappingV2`; `StandoffTagUtilV2`
    (`createStandoffTagsV2FromConstructResults` for typed CONSTRUCT literals,
    `createStandoffTagsV2FromSelectResults` for lexical node maps); `XMLToStandoffUtil`; `StandoffStringUtil`
    (`getResourceIrisFromStandoffLinkTags`, `makeRandomStandoffTagIri`, `validateStandoffLinkResourceReference`);
    `XMLUtil.applyXSLTransformation`; the message model in `StandoffMessagesV2.scala`; `XmlPatterns.nCNameRegex`.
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
    `ProjectService` for named-graph resolution), webapi-infrastructure (`CacheManager`, `EhCache`),
    webapi-triplestore, webapi-sipi-client (`SipiService.getTextFileRequest`), webapi-common, webapi-app
    (`AppConfig`), build-toolchain.
- **Used by**: webapi-resources (`ResourceMessagesV2`, `ValueMessagesV2`, `ReadResourcesServiceLive`),
    webapi-common (`ConstructResponseUtilV2` calls `StandoffTagUtilV2`), webapi-ontology
    (`OntologyTransformer`), webapi-search (`SearchResponderV2Module`), webapi-export, webapi-api
    (`StandoffRestService`, `StandoffEndpoints`, `StandoffServerEndpoints`), webapi-app, testkit, test-it,
    test-e2e.
- **Boundary rules**:
    - Mapping persistence goes through `StandoffMappingService` and `StandoffResponderV2`, not ad-hoc
        queries. The component itself reaches into `slice.resources.repo.{GetMappingQuery,CreateNewMappingQuery}`
        rather than resources owning a mapping-write API; the in-code comment records this as deliberate,
        because the alternative "would form a layer cycle through `ConstructResponseUtilV2`" - enforcement:
        docs-only.
    - Callers of `StandoffTagUtilV2.createStandoffTagsV2FromConstructResults` or
        `createStandoffTagsV2FromSelectResults` pass all standoff nodes of one text value per call, never a
        page of nodes or a batch of values: an internal reference resolves its target within that map -
        enforcement: review.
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
        `StandoffResponderV2.createMappingV2`.
    - The in-memory `xsltCache` (XSL transformation text keyed by Sipi URL) and `mappingCache`
        (`MappingXMLtoStandoff` keyed by mapping IRI), both created via `CacheManager` in
        `StandoffMappingServiceLive`, single writer each.
    - Standoff markup itself is written by webapi-resources' value-insert queries; this component only
        supplies the conversion and validation logic.
    - `StandoffProperties` and `StandoffDataTypeClasses` hardcode the system and data-type standoff property
        and class IRIs used to tell built-in from user-defined standoff entities during validation.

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
    - `modules/webapi/src/test/resources/org/knora/webapi/slice/search/**`
    - `modules/webapi/src/test/resources/org/knora/webapi/responders/v2/**`
- **Purpose**: Hosts the Search bounded context: Gravsearch parsing, type inspection, prequery and main-query
    generation and SPARQL transformation, full-text and label search, and result assembly into
    `ReadResourcesSequenceV2`. It also straddles Resources and Values, owning three Gravsearch query builders
    the resource and value responders call, and talks to `TriplestoreService` directly rather than through a
    repo of its own.
- **Key entities**: `SearchResponderV2`, `SearchResponderV2Live`, `SearchResponderV2Module`,
    `GravsearchParser`, `GravsearchQueryChecker`, `GravsearchTypeInspectionRunner`,
    `InferringGravsearchTypeInspector`, `GravsearchToPrequeryTransformer`,
    `GravsearchToCountPrequeryTransformer`, `GravsearchQueryOptimisation`, `GravsearchMainQueryGenerator`,
    `MainQueryResultProcessor`, `QueryTraverser`, `PrequeryPatternOrdering`, `ConstructTransformer`,
    `SelectTransformer`, `WhereTransformer`, `OntologyInferencer`, `InferenceOptimizationService`,
    `FulltextBreadthGuard`, `FulltextSearchTerms`, `SearchFulltextQuery`,
    `DataGraphs`, `LuceneScope`, `LuceneScopeInference`, `MatchFulltextLookup`, `GraphPattern`, `SearchQueries`,
    `ApacheLuceneSupport`, `LuceneQueryString`,
    `SearchTimeoutException`, `ResourceCountV2`, `PermissionReadCheckPattern`, and the port `ProjectDataGraphs`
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
        `MainQueryResultProcessor`) and the SPARQL conventions in `CONVENTIONS.md` and
        `docs/development/sparql-queries.md` are load-bearing but do not fit in seven files.
- **Depends on**: webapi-common (`StringFormatter`, `SmartIri`, `IriConverter`, `ConstructResponseUtilV2`,
    `ConstructResponseRdfData`, `QueryBuilderHelper`, `KnoraIris`, `dsp.errors.*`), webapi-ontology
    (`OntologyRepo`, `OntologyCacheHelpers`, `OntologyCache`, `ReadClassInfoV2`, `ReadPropertyInfoV2`),
    webapi-resources, webapi-admin (`ProjectService`, `User`, `ProjectIri`, `Shortcode`), webapi-standoff
    (`StandoffTagUtilV2`), webapi-triplestore, webapi-infrastructure (`SanitizedSpan`), webapi-app
    (`AppConfig`), build-toolchain.
- **Used by**: webapi-api (`SearchRestService`, `SearchEndpoints`, `ResourcesRestService`,
    `ResourcesServerEndpoints`, `ApiV2Module`), webapi-resources (`ResourcesResponderV2`,
    `ValuesResponderV2`), webapi-admin (`ProjectDataGraphsLive` implements the `ProjectDataGraphs` port),
    webapi-app, testkit, test-it, test-e2e.
- **Boundary rules**:
    - Outside callers reach search through the `SearchResponderV2` trait and `SearchResponderV2Module.layer`,
        never through `SearchResponderV2Live` or the transformer and type-inspector classes - enforcement:
        review.
    - `slice/search/repo/**` query builders are search internals - enforcement: docs-only. Currently violated
        by `responders/v2/ResourcesResponderV2.scala` (`GetIncomingImageLinksGravsearchQuery`),
        `responders/v2/ValuesResponderV2.scala`, `test-e2e`'s `ValuesEndpointsE2ESpec` and `test-it`'s
        `ValuesResponderV2Spec` (`GetResourceWithSpecifiedPropertiesGravsearchQuery`).
    - Search consumes webapi-ontology through its domain services, not its repo layer - enforcement:
        docs-only. Currently violated by `SearchResponderV2`, `InferenceOptimizationService` and
        `OntologyInferencer` importing `slice.ontology.repo.service.OntologyCache` and
        `slice.ontology.repo.model.OntologyCacheData`.
    - Search consumes webapi-resources through its public surface, not its repo layer - enforcement:
        docs-only. `PermissionSetReadCheck` is the intended shared piece, which the read checks in the prequery and
        the full-text and label queries use. Currently violated by `SearchResponderV2` importing
        `slice.resources.repo.GetResourcePropertiesAndValuesQuery` and `GetResourcesByClassInProjectPrequery`, and
        by `AbstractPrequeryGenerator`, `SearchQueries` and `SearchFulltextQuery` importing
        `slice.resources.repo.PermissionSetReadCheck`.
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
        through `ProjectService` or `KnoraProjectService` - enforcement: review.
    - Only the `text:query` statement goes into `GRAPH`, and in Gravsearch only for lookups anchored on the main
        resource ([ADR-0012](docs/adr/0012-graph-scoped-lucene-text-lookups.md)) - enforcement: review (the
        scoped and inferred-scope prequery goldens, `SearchFulltextQuerySpec`, `SearchQueriesSpec`,
        `LuceneScopeSpec` and `LuceneScopeInferenceSpec` show a change). This GRAPH-naming SPARQL is a temporary
        ADR-0011 ratchet exception that moves behind `ResourceSearch` with the Lucene queries.
    - A Gravsearch prequery reaches the triplestore only through `SearchResponderV2Live.executePrequery`, which
        runs a `matchFulltext` prequery behind `FulltextBreadthGuard` - enforcement: static-analysis, textual
        (`//tools/lint:gravsearch_prequery_seam`, part of `just check`; a prequery path in a file that builds no
        transformer is review). The probe uses the lookup's own scope - enforcement: test
        (`GravsearchFulltextBreadthGuardSpec`). The same seam answers an empty scope with no rows and no
        triplestore query, after the prequery is generated (so input checks still answer 400), and records
        `gravsearch.lucene_scope.source` / `.graph_count` on the root span - enforcement: test
        (`SearchResponderV2LiveSpec`, `SearchResponderV2GravsearchSpanE2ESpec`).
    - Prequery output is pinned end to end by `GravsearchToPrequeryTransformerE2ESpec` and
        `GravsearchToCountPrequeryTransformerE2ESpec` (both in `modules/test-it`), which snapshot the rendered
        prequery SPARQL after the inference pass, so a change to prequery generation, pattern order or
        inference variable naming shows up as a golden diff - enforcement: review (`REVIEW.md` section
        SPARQL).
    - New queries use the `sparql"..."` interpolator; no file of this component imports the RDF4J
        `SparqlBuilder` (`git grep -l 'org.eclipse.rdf4j.sparqlbuilder' -- <its paths>`, 2026-10-21) -
        enforcement: review.
    - A search timeout handler (in `SearchResponderV2` and `SearchRestService`) matches
        `FusekiAvailability.SlowQuery`, never `TriplestoreTimeoutException` itself: a connect timeout is a lost
        triplestore and must reach the shared `503` with `Retry-After`, not the search-timeout `503` - enforcement:
        review (`ServiceUnavailableSpec`, `SearchRestServiceSpec`).
    - Wiring: shared inventory. A new search service is added to `SearchResponderV2Module.layer` and, if
        externally visible, to `.Provided`; that layer is listed in `core/LayersLive.scala` and the HTTP
        surface in `slice/api/v2/ApiV2Module.scala`. A port it declares goes into
        `SearchResponderV2Module.Dependencies`, and its adapter into `core/LayersLive.scala`
        (`ProjectDataGraphsLive`).
- **Durable state**: none written. Search is read-only over Fuseki named graphs, issuing only `Select` and
    `Construct`. In memory, all owned by `FulltextBreadthGuard` and written only by its cache lookup (built in
    `FulltextBreadthGuard.make`): the `zio.cache.Cache` of breadth verdicts keyed by the probe SPARQL
    (`BreadthKey`; a count kept for `cache-ttl`, a failed probe for `failure-ttl`), and the `OverCapMemo` of
    over-cap keys that refuses a known-broad term before its query or probe starts. Probe fibers run in the
    guard's layer scope, not the request's: they outlive a request whose `verdict-wait` ran out and are
    interrupted only when that scope closes. `OntologyCache` is read-only here; its writer is webapi-ontology.
    - The component spans three package roots (`slice/search`, `messages/util/search`, `responders/v2`) with
        no package-level boundary between them.
    - `SearchResponderV2` is about 1300 lines and owns both the Gravsearch pipeline orchestration and its
        tracing; stage-span names are asserted by `SearchResponderV2StageSpanSpec` and
        `SearchResponderV2GravsearchSpanE2ESpec` in test-it.
- **Fingerprint**: `95b8231cc21c`

### webapi-export

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/export/**`
    - `modules/webapi/src/test/resources/org/knora/webapi/slice/export/**`
- **Purpose**: Hosts the Project Migration bounded context: whole-project export to a BagIt zip, migration
    import of such a zip, and JSON-LD data-graph import, each an asynchronous task with filesystem-persisted
    state. It also straddles Resources and Values and Assets through the v3 resource CSV and OAI exporter,
    and reads Identity and Access plus Permission policy data straight out of the admin graphs. The data import
    writes the `permissionsets` graph alongside the project data graph. The migration import drops set links,
    set nodes and grants from every payload file (`PermissionSetBagSanitizer`) and re-derives them via the
    backfill.
- **Key entities**: `ProjectMigrationExportService`, `ProjectMigrationImportService`,
    `ProjectMigrationImportValidator`, `PermissionSetBagSanitizer`, `ProjectDataImportService`, `ProjectMigrationStorageService`,
    `ProjectDataImportStorageService`, `DataTaskState`, `DataTaskPersistence`,
    `FilesystemDataTaskPersistence`, `CurrentDataTask`, `DataTaskId`, `DataTaskStatus`, `TaskCreator`,
    `AdminDataQuery`, `AdminModelScoping`, `ProjectDataGraphExistsQuery`, `ExportService`, `FindResourcesService`,
    `ImportSlot`, `ProjectOntologyShapes`
- **Public interface**: `ExportModule.layer`, providing `ProjectMigrationExportService &
    ProjectMigrationImportService & ProjectDataImportService`; `ExportApiModule.layer`, providing
    `ExportService`; the value types `DataTaskId`, `DataTaskStatus`, `CurrentDataTask`; the task error types
    `ExportExistsError`, `ExportInProgressError`, `ExportFailedError`, `ImportExistsError`,
    `ImportInProgressError`, `ImportSlotBusyError`. `ExportModule.layer` builds one `ImportSlot`: in memory,
    for one API instance, not durable state.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/ExportModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/api/ExportApiModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/ProjectMigrationImportService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/DataTaskState.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/ImportSlot.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/api/v3/projects/V3ProjectsRestService.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/core/LayersLive.scala`
    - `CONVENTIONS.md`
    - Sufficiency gap: `ProjectMigrationExportService.scala`, `ProjectDataImportService.scala`, the two
        storage services and `docs/03-endpoints/api-v3/project-migration.md` do not fit but are needed for
        any change on the export or data-import paths.
- **Depends on**: webapi-admin, webapi-ontology (`OntologyRepo`, see the boundary rule on
    `ProjectOntologyShapes`), webapi-triplestore, webapi-resources, webapi-standoff,
    webapi-common (`ServiceName` for `TaskCreator`), webapi-infrastructure, webapi-app (`AppConfig`), webapi-api
    (inverted and cyclic), bagit,
    shacl-validator, ingest (in-process for `swiss.dasch.domain.AssetInfoService` and, through
    `DspIngestClient`, asset export and import), build-toolchain.
- **Used by**: webapi-api, webapi-app, testkit, test-it, test-e2e.
- **Boundary rules**:
    - `ProjectMigrationExportService.getExportStatus`, `downloadExport` and `deleteExport` take a bare export id
        and check no ownership. A trusted export service may act only on the exports it created; that check lives
        one component away, in webapi-api's `V3ProjectsRestService.findExport` / `mayAccess` (ADR-0014). Any new
        caller of these methods on behalf of a service must go through it. `TaskCreator` is persisted as one
        string, a user IRI or `urn:dsp:service:<name>`, which older task files and the API's `createdBy` share -
        enforcement: review and `V3ProjectsRestServiceSpec`; a structural guard (an ownership proof the methods
        require) is not built.
    - Reads of admin and permission data go through webapi-admin services, not raw SPARQL against
        `adminDataNamedGraph` or `permissionsDataNamedGraph` - enforcement: docs-only. Currently violated by
        `AdminDataQuery`, `AdminUsersQuery`, `PermissionDataQuery` and `ReferencedUserIrisQuery`.
    - New SPARQL uses the `sparql"..."` interpolator, never string interpolation or new RDF4J SparqlBuilder -
        enforcement: review (`REVIEW.md` section SPARQL). Currently violated by
        `AdminDataQuery.buildWithReferencedUsers` (a raw `s"""..."""` CONSTRUCT),
        `ProjectDataGraphExistsQuery.build` and the three `FindResourcesService` query builders.
    - A slice's Scala package matches its directory - enforcement: docs-only. Currently violated by
        `slice/export/api/**`, whose three files declare `package org.knora.webapi.slice.api.v3.export_`.
    - Every import kind runs its background work through `ImportSlot.run`; `ImportSlot` is built only in
        `ExportModule` - enforcement: structure (`private[domain]` constructor and layer).
    - The bulk data import accepts at most `ProjectDataImportService.maxPayloadBytes` (250 MiB). Both checkers
        enforce it: `checkDeclaredLength` (called in `V3ProjectsRestService`) on the declared length and
        `saveWithinLimit` (in the service) on the bytes read - enforcement: test (`ProjectDataImportServiceSpec`,
        `PayloadTooLargeSpec`, E2E: `ProjectDataImportE2ESpec`).
    - The bulk import validates against a plain Jena model, never an inference model: see shacl-validator
        (`memory_test`).
    - Named exception to ADR-0011 decision 9: `ProjectOntologyShapes` reads the project and built-in ontologies
        from webapi-ontology's `OntologyRepo` to generate the SHACL shapes of the bulk data import. The export
        slice already reads the ontology cache, so no port exists (owner decision 2026-11-12) - enforcement:
        review.
    - webapi-export must not import webapi-api - enforcement: docs-only. Currently violated by `ExportService`
        importing `slice.api.v3.export.{FileLink, LegalInfo, MetadataRecord}` and `Models.scala` importing
        `slice.api.admin.Codecs`, while webapi-api imports webapi-export back, forming a cycle.
    - Outside callers use `ExportModule.Provided`, not the slice's task-state internals - enforcement:
        docs-only. Currently violated by `V3ProjectsEndpoints` and `V3ProjectsRestService` importing
        `CurrentDataTask`, `DataTaskId`, `DataTaskStatus` and the raw error case classes, and by
        `slice/api/v3/projects/domain/DataTaskStateSpec` driving `DataTaskState` and `DataTaskPersistence`
        directly.
    - Bulk N-Quads upload into project, ontology, admin and permission graphs is confined to this component -
        enforcement: docs-only.
    - Named exception: `ExportService` imports `slice.resources.domain.ResourceMetadataRules` (shared pure
        metadata rules) from webapi-resources - enforcement:
        review.
    - `ExportApiModule` takes `AssetInfoService` from the environment; the single construction is
        `IngestModule.layer` in ingest, shared with webapi-fair - enforcement: review.
    - Wiring: shared inventory. A new service is registered in `ExportModule.scala` or
        `ExportApiModule.scala`, surfaced through `core/LayersLive.scala` and consumed via `ApiV3Module.scala`.
- **Durable state**:
    - `<tmpDatadir>/migration/exports/<taskId>/{bagit.zip,task.json,temp/}`, single writer
        `ProjectMigrationExportService` with `FilesystemDataTaskPersistence.exportLayer`.
    - `<tmpDatadir>/migration/imports/<taskId>/{bagit.zip,task.json,temp/}`, single writer
        `ProjectMigrationImportService`.
    - `<tmpDatadir>/data-imports/<taskId>/{data.jsonld,task.json,temp/}`, single writer
        `ProjectDataImportService`.
    - An in-memory `Ref[Option[CurrentDataTask]]` per `DataTaskState`, three instances, single writer each.
        It caps concurrency at one task per kind per JVM only, so two API replicas sharing `tmpDatadir` would
        each run a task and `FilesystemDataTaskPersistence.restore` logs "Multiple task.json files found"
        rather than failing.
    - Fuseki named graphs (project data, ontology, admin, permissions), multi-writer:
        `triplestore.uploadNQuads` here plus the webapi-admin repos, webapi-ontology and webapi-resources.
    - The ingest asset store, multi-writer: `DspIngestClient.importProject` here plus ingest's own upload
        path.
    - `ProjectExportService` in webapi-admin overlaps functionally, exporting the same four graph families as
        TriG for `/admin/projects/.../export`, but shares no code with `ProjectMigrationExportService`.
    - `ProjectMigrationImportValidator` loads `knora-ontologies/*.ttl` and `shacl/{ontology,data}-shapes.ttl`
        from the classpath; those resources are owned by webapi-ontology, so the coupling is invisible to
        import-based dependency analysis.

### webapi-fair

- **Paths**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/fair/**`
    - `modules/webapi/src/test/scala/org/knora/webapi/slice/fair/**`
    - `modules/webapi/src/test/resources/org/knora/webapi/slice/fair/**`
- **Purpose**: FAIR metadata and Signposting for the resource landing route that ARKs resolve to:
    `GET` and `HEAD /internal/landing-pages/resources/{shortcode}/{resourceId}` (called by dsp-app's server),
    plus the public schema.org JSON-LD and DataCite representations at
    `/fair/resources/{shortcode}/{resourceId}/metadata.jsonld` and `.../metadata.datacite.json`. The landing route answers
    the dsp-app shell with a metadata block added, or a `303` to a representation the `Accept` header asks
    for. Every fact is built under the anonymous view.
- **Key entities**: `FairApiModule`, `FairEndpoints`, `FairServerEndpoints`, `FairRestService`,
    `ResourceFacts`, `ResourceFactsBuilder`, `FactsInputs`, `LicenceLookup`, `AccessLevel`, `Negotiation`,
    `Signposting`, `FairUrls`, `OaiShortcodes`, `SchemaOrgJsonLd`, `DublinCoreMeta`, `DataCiteJson`,
    `ScriptSafeJson`, `Html`, `AppShell`, `AppShellLive`, and the ports `FairResources`, `FairProjects`,
    `FairClasses`, `FairAssets`
- **Public interface**: `FairApiModule.layer`, requiring `FairApiModule.Dependencies` (the four ports,
    `FairConfig`, `KnoraApi`, `StringFormatter`, `Tracing`) and providing `FairServerEndpoints`, whose
    `serverEndpoints` list `Endpoints` composes; the four port traits with their value types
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
- **Depends on**: webapi-common (`ResourceIri`, `StringFormatter`, `RequiresMethod`, `NegotiatesOwnAccept`),
    webapi-admin (the `Shortcode` and `Permission.ObjectAccess` types only, from `slice.admin.domain.model`),
    webapi-app (`FairConfig`, `KnoraApi`), webapi-infrastructure (`TracingHttpClient`), build-toolchain.
    The project, resource, class and asset data are reached at runtime only through the ports, with no
    compile-time import of the providers.
- **Used by**: webapi-app, webapi-api, and the four port providers (compile-time, each implements a port):
    webapi-resources (`FairResourcesLive`), webapi-admin (`FairProjectsLive`), webapi-ontology
    (`FairClassesLive`), webapi-sipi-client (`FairAssetsLive`); test-e2e (`FairEndpointsE2ESpec`).
- **Boundary rules**:
    - `api` and `domain` import no other context, only shared-kernel types (`Shortcode`, `Permission`,
        `ResourceIri`) - enforcement: review. `Shortcode` and `Permission` are currently defined under
        `slice.admin.domain.model`.
    - Ports are consumer-defined in `slice/fair/ports`; each adapter `<Port>Live` lives in its provider
        (`FairProjectsLive` in `slice/admin/domain/service`, `FairClassesLive` in
        `slice/ontology/domain/service`, `FairResourcesLive` in `slice/resources/service`, `FairAssetsLive`
        in `store/iiif/impl`) and is wired only in `core/LayersLive.scala`
        ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md)) - enforcement: review.
    - Every fact comes from the anonymous view: a missing, deleted or not-visible resource yields the
        unchanged shell, or an identical empty `404` on the representation routes, never a distinguishable
        error - enforcement: static-analysis (`FairRestServiceSpec`, `FairEndpointsHttpSpec` and
        `WritersAgreementSpec` pin it; nothing in the compiler does).
    - Fair endpoints carry no security input. They are built on raw `endpoint` plus `RequiresMethod`, not
        `BaseEndpoints`, and are marked `NegotiatesOwnAccept` - enforcement: review.
    - Production code under `slice/fair` is ASCII-only - enforcement: review.
    - Wiring: shared inventory. `FairApiModule.layer` is added to `ApiModule`'s composition and
        `FairApiModule.Dependencies` to its environment; the four port adapters, `IngestModule.layer` and
        the `fair` config projection are listed in `core/LayersLive.scala`.
- **Durable state**: none stored. `AppShellLive` holds one process-local cache entry for the dsp-app
    `index.html`, kept 10 s on success and 2 s when the shell is unavailable, single writer, so each API
    replica fetches the shell independently. Test fixtures under
    `modules/webapi/src/test/resources/org/knora/webapi/slice/fair/domain/writers/` hold the DataCite 4.3
    JSON schema.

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
    `correlation_id`, `error_code` and `message`, documented in `docs/03-endpoints/ingest.md`). In process:
    `IngestModule.layer` provides `AssetInfoService` and webapi-admin's `DspIngestClient`;
    `IngestModule.endpointsLayer` provides `IngestServerEndpoints`; `IngestModule.deleteLeftoverTempFolders`
    (through `IngestModule.Internals`, which is in `LayersLive.Environment`) is called once by `Main.run`;
    ingest's `FetchAssetPermissions` port is implemented in webapi-admin. The backfills
    `swiss.dasch.MigrateSizes` and `MigrateMimeTypes` are main classes on the API image's classpath.
- **Local-context kit**:
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/ingest/IngestModule.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/ingest/IngestServerEndpoints.scala`
    - `modules/ingest/src/main/scala/swiss/dasch/config/Configuration.scala`
    - `modules/ingest/src/main/scala/swiss/dasch/domain/IngestService.scala`
    - `modules/ingest/src/main/scala/swiss/dasch/infrastructure/CommandExecutorLive.scala`
    - `modules/ingest/src/main/scala/swiss/dasch/infrastructure/IngestExecutor.scala`
    - `modules/ingest/CLAUDE.md`
    - Sufficiency gap: `src/main/resources/ingest.conf`, `modules/ingest/BUILD.bazel`, `StorageService` and
        `AssetInfoService` sit outside the seven-file cap but are load-bearing for most ingest changes.
- **Depends on**: bagit (`org.knora.bagit.{BagIt,BagItError}` in `ImportService` and `ProjectService`), jwt
    (`org.knora.jwt.{JwtClaim,JwtCodec}` in `AuthService`), sipi (the Sipi CLI from the image's `runtime_fs`
    layer via `CommandExecutorLive`; `docker run` of the knora-sipi image in local-dev mode), webapi-admin
    (`DspIngestClientLive`, `IngestFetchAssetPermissions`, `AssetPermissionsCache`), webapi-security
    (`Authenticator`), webapi-app (`AppConfig` for the token secret, issuer and audience), build-toolchain.
- **Used by**: webapi-app (`LayersLive` wires `IngestModule`), webapi-api (`Endpoints` and `ApiModule`
    register `IngestServerEndpoints`), webapi-admin (`DspIngestClientLive`, `IngestFetchAssetPermissions`),
    webapi-export (`AssetInfoService`), webapi-sipi-client (`FairAssetsLive` reads `AssetInfoService`),
    testkit (ingest configuration for `remainingLayer`), test-it, test-e2e (`IngestEndpointsE2ESpec`).
- **Boundary rules**:
    - Only `slice/ingest`, the webapi-admin adapters (`DspIngestClient.scala`,
        `IngestFetchAssetPermissions.scala`), webapi-export, `FairAssetsLive` and the config wiring import
        `swiss.dasch`; `IngestModule` exposes three types, so ingest's other services never enter
        `LayersLive`'s environment - enforcement: review.
    - Ingest reads only `ingest.conf` (`INGEST_*`); webapi's `ConfigFactory.load()` never reads it, so no key or
        variable is read by both - enforcement: static-analysis (`ConfigurationSpec` and `AppConfigSpec`).
    - Ingest routes keep ingest's token check, error bodies and value types and are not rebuilt on webapi's
        `securedEndpoint` (owner decision) - enforcement: docs-only.
    - Child processes and BagIt zip and unzip run inside `IngestExecutor.withPermit`, and the server logic of
        every non-monitoring route runs on `IngestExecutor.run` - enforcement: review.
    - The knora-api image keeps no `USER` directive, because ingest writes NFS-owned assets as root -
        enforcement: docs-only.
    - The server logic of every route except `/info`, `/health` and `/metrics` runs inside
        `HandlerFunctions.guarded`, and every failure reaches the client only through
        `IngestFailure.toApiProblem`, so no error body holds a server path, a command line or process
        output - enforcement: review (`HandlerFunctionsSpec`, `IngestFailureSpec`).
    - Temp folders: `StorageService.createTempDirectoryScoped` puts a request's folder under the temp folder or a
        `TempFolderPrefix` (`upload/`, `import/`) as `<yyyyMMdd_HHmmss>/<uuid>`, deleted when its scope closes;
        `deleteLeftoverTempFolders` deletes the dated folders an earlier process left and nothing else
        (`import/<shortcode>/` bulk-ingest staging outlives a process). It is safe only before routes are installed
        and with one process per temp folder (the deploy stops the old container first) - enforcement: docs-only.
    - `IngestService` removes a half-ingested asset with `onError`, so an interrupted ingest (a drain) is cleaned
        up too, not only a failed one - enforcement: review (`IngestServiceSpec`).
    - Wiring: shared inventory. New services go in `IngestModule`'s layer list and, for HTTP-exposed ones,
        the handler list of `IngestServerEndpoints`.
- **Durable state**:
    - Asset bytes and derivatives on disk under `INGEST_STORAGE_ASSET_DIR`, single writer `IngestService`,
        `StillImageService` and `MovingImageService` through `StorageServiceLive`.
    - The `<assetId>.info` JSON sidecar per asset, single writer `AssetInfoServiceLive.updateAssetInfo` /
        `saveJsonFile`, also rewritten in bulk by the one-off `AssetSizeMigrationService` and
        `AssetMimeTypeMigrationService`, which are in-component and not concurrent with normal ingest.
    - Request temp folders under `INGEST_STORAGE_TEMP_DIR`, single writer `StorageServiceLive`
        (`createTempDirectoryScoped`); two deleters: scope release and the startup cleanup.
    - Colocated docs: `modules/ingest/README.md`, `CLAUDE.md`, `CHANGELOG.md` and `modules/ingest/docs/`.
- **Fingerprint**: `21d183253a5a`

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
    for non-image downloads. It also exports `//modules/sipi:runtime_fs_{amd64,arm64}` to `//modules/webapi`.
- **Local-context kit**:
    - `modules/sipi/BUILD.bazel`
    - `modules/sipi/scripts/sipi.init.lua`
    - `modules/sipi/scripts/authentication.lua`
    - `modules/sipi/scripts/file_specific_folder_util.lua`
    - `modules/sipi/scripts/util.lua`
    - `MODULE.bazel`
    - `docs/06-sipi/sipi-and-dsp-api.md`
- **Depends on**: webapi-admin (remote-owned, calls `GET /admin/files/{shortcode}/{identifier}` at runtime,
    served by `AssetPermissionsResponder` and `AssetPermissionsCache`), build-toolchain (rules_oci,
    `//tools/oci:defs.bzl` `image_rootfs_extract`, the base-image digest pins in `MODULE.bazel`).
- **Used by**: webapi-app (build time, the `runtime_fs_{amd64,arm64}` filegroups are layered into the
    knora-api image; `docker-compose.yml`), frontend (`frontend/justfile`'s `e2e-images-load` loads `:load` for the app's E2E stack), ingest (runs the Sipi CLI from that layer), webapi-sipi-client
    (remote-owned over HTTP), testkit (`SipiTestContainer`), test-it, test-e2e.
- **Boundary rules**:
    - No `USER` directive may be reintroduced in the `oci_image`; Sipi must run as root to read NFS-mounted
        assets owned by orchestrator-controlled uids - enforcement: docs-only (no CI check).
    - The image tag comes solely from the pulled base image's `org.opencontainers.image.version` OCI label,
        read via `//tools/buildinfo:oci_config_label`, never a hardcoded string - enforcement: docs-only.
    - Permission decisions go through the live `/admin/files/*` call to dsp-api, never hardcoded or cached
        indefinitely in Lua - enforcement: docs-only.
    - The `runtime_fs_*` extraction targets are package-private (`visibility = ["//modules/webapi:__pkg__"]`),
        so the knora-api image is the only legal build-time consumer of Sipi's extracted binaries -
        enforcement: structure.
    - Wiring: reserved-path discovery. Any `.lua` file dropped under `scripts/` is packaged into
        `/sipi/scripts` by the `scripts_layer` `pkg_tar` glob; runtime dispatch is the fixed pair of
        well-known function names the Sipi binary calls by convention.
- **Durable state**: none owned. Sipi writes processed and cached derivatives under NFS-mounted asset volumes
    that are runtime data, not repo-tracked config; the single writer is the Sipi process per deployment.
    - Two auth configs exist in parallel: `sipi.init.lua` (JWT plus the dsp-api permission check) and
        `sipi.init-no-auth.lua` (an always-allow test stub). Selection is by which `config/*.lua` is passed
        with `--config` at container start, not by build-time branching.
    - `admin_upload.lua` is a separate upload path for project logos, avatars and icons, distinct from
        ingest's asset upload flow; it writes directly under `config.docroot/admin/`.
- **Fingerprint**: `705c73995fb3`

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
    dataset `dsp-repo`) exposing the standard Fuseki HTTP endpoints (`/dsp-repo/{query,sparql,get,data,update,upload}`)
    and the admin endpoints (`/$/datasets`, `/$/ping`, `/$/status`) gated by `shiro.ini`. There is no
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
    upstream Apache Jena Fuseki distribution fetched by exact version and sha256, and the shared `@tini_*`,
    `@static_curl_*`, `@otel_javaagent` and `@pyroscope_otel` artifacts.
- **Used by**: webapi-triplestore (remote-owned over HTTP and SPARQL, the sole in-process client), testkit
    (`FusekiTestContainer`, image ref injected as `FUSEKI_IMAGE`), webapi-app (`docker-compose.yml` `db`
    service), frontend (`frontend/justfile`'s `e2e-images-load` loads `:load` for the app's E2E stack), observability (`grafana-dashboards/fuseki` reads the OTLP `service.version` attribute this
    image emits), test-it, test-e2e.
- **Boundary rules**:
    - `dsp-repo.ttl`'s text dataset sets `arq:httpServiceAllowed` to `"false"` so a forwarded SystemAdmin
        SPARQL query cannot make the server issue arbitrary outbound HTTP - enforcement: test
        (`TriplestoreServiceRawQueryIT` asserts a `SERVICE` query is refused with 422 against the built image;
        the entrypoint installs the image's `dsp-repo.ttl` on every start, so every host running the image has it).
    - `shiro.ini`'s `admin=pw,...` and `healthcheck=pw,...` placeholders must never reach a running container
        unreplaced - enforcement: static-analysis (`docker-entrypoint.sh` exits 1 at startup if the literal
        `=pw` is still present after substitution, so the container fails to boot).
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
        `SKIP_AUTO_INDEX_REBUILD=true` opts out and leaves the index stale.
    - The image keeps no `USER` directive because ops-deploy expects the root-uid contract, a different
        constraint from sipi's NFS rationale.
- **Fingerprint**: `6f5a5b276128`

### bagit

- **Paths**: `modules/bagit/**`
- **Purpose**: Pure library implementing BagIt packaging per RFC 8493: create, read and validate checksummed
    `.zip` bags. It hosts no bounded context; it is the packaging primitive webapi-export and ingest build
    the Project Migration and Assets export-import flow on.
- **Key entities**: `BagIt`, `BagItError`, `Bag`, `BagInfo`, `PayloadOxum`, `Manifest`, `ManifestEntry`,
    `PayloadPath`, `PayloadEntry`, `Compression`, `ChecksumAlgorithm`, `ExtractionLimits`, `BagCreator`,
    `BagReader`, `BagValidator`
- **Public interface**: `BagIt.create`, `BagIt.readAndValidateZip`; the domain types `Bag`, `BagInfo`,
    `PayloadOxum`, `Manifest`, `ManifestEntry`, `PayloadPath` (opaque, validated via `apply`), `PayloadEntry`
    and `Compression`; `ChecksumAlgorithm` with `computeDigest` and `fromBagitName`; `ExtractionLimits`; the
    `BagItError` ADT. Everything under `internal/*` is implementation-private.
- **Local-context kit**:
    - `modules/bagit/BUILD.bazel`
    - `modules/bagit/src/main/scala/org/knora/bagit/BagIt.scala`
    - `modules/bagit/src/main/scala/org/knora/bagit/BagItError.scala`
    - `modules/bagit/src/main/scala/org/knora/bagit/domain/PayloadPath.scala`
    - `modules/bagit/src/main/scala/org/knora/bagit/internal/BagCreator.scala`
    - `modules/bagit/src/main/scala/org/knora/bagit/internal/BagReader.scala`
    - `modules/bagit/src/main/scala/org/knora/bagit/internal/BagValidator.scala`
- **Depends on**: build-toolchain. No other inventory component; it is a leaf module over `zio`, `zio-nio`
    and `zio-streams` only.
- **Used by**: webapi-export (`ProjectMigrationExportService`, `ProjectMigrationImportService`), ingest
    (`ImportService`, `ProjectService`), test-e2e (`ProjectMigrationExportE2ESpec`).
- **Boundary rules**:
    - `internal/*` is reached only through `BagIt.create` and `BagIt.readAndValidateZip`; no cross-module
        reach-ins observed - enforcement: docs-only (there is no Bazel visibility restriction on `internal/`).
    - `PayloadPath` values can only be constructed via `PathSecurity.validateEntryName`, blocking zip-slip and
        path-traversal entries - enforcement: structure (opaque type with a restricted constructor path).
    - Extraction is bounded by `ExtractionLimits` (max total bytes, entry count, single-entry size) to prevent
        zip-bomb denial of service during `readAndValidateZip` - enforcement: review.
    - Wiring: no shared inventory. This is a leaf Bazel target added once as a `deps` entry in each consumer's
        own `BUILD.bazel`.
- **Durable state**: the output bag `.zip` written by `BagCreator`, single writer, path supplied by the
    caller; and the extracted bag directory written by `BagReader`, single writer, when `outputDir` is given.
    - Unit tests are colocated and exercise both the public `BagIt` object and the `internal/*` classes
        directly, which is same-module, not a reach-in. No dedicated README or ADR exists.

### jwt

- **Paths**: `modules/jwt/**`
- **Purpose**: Minimal JWT mechanics: an HS256 codec for encode, decode and verify, and Ed25519 (`EdDSA`)
    verification for service tokens. A pure leaf library with no bounded context; it implements the token
    mechanics that webapi-infrastructure's `JwtService`, ingest's `AuthService` and webapi-security's
    `ServiceTokenVerifier` build on. It never signs with a private key in main code.
- **Key entities**: `JwtCodec`, `EdDsaJwt`, `JwtClaim`, `JwtHeader`, `Ed25519TestSigner` (test-only)
- **Public interface**: `JwtCodec.encode`, `JwtCodec.decode`, `JwtCodec.decodeAll` (returns
    `Try[(JwtHeader, JwtClaim, String)]` and validates signature, `alg=HS256`, expiration and optional issuer
    and audience); `EdDsaJwt.peekHeader` (unverified, for routing and key lookup) and `EdDsaJwt.verify(token,
    key)` (exact `alg=EdDSA`, no `crit`, Ed25519 key, 64-byte signature; checks no claim); `JwtClaim` (`+`,
    `toJson`, `fromJsonString`); `JwtHeader.fromJsonString` (with `kid` and a `crit` presence flag). The
    `testonly` target `//modules/jwt:testkit` (`src/testkit`) holds `Ed25519TestSigner` for the jwt, webapi and
    e2e tests. There is no `internal/` package.
- **Local-context kit**:
    - `modules/jwt/BUILD.bazel`
    - `modules/jwt/src/main/scala/org/knora/jwt/JwtCodec.scala`
    - `modules/jwt/src/main/scala/org/knora/jwt/EdDsaJwt.scala`
    - `modules/jwt/src/main/scala/org/knora/jwt/JwtClaim.scala`
    - `modules/jwt/src/main/scala/org/knora/jwt/JwtHeader.scala`
    - `modules/jwt/src/testkit/scala/org/knora/jwt/Ed25519TestSigner.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/infrastructure/JwtService.scala`
    - `modules/ingest/src/main/scala/swiss/dasch/api/AuthService.scala`
    - `docs/05-internals/design/principles/authentication.md`
- **Depends on**: build-toolchain. No other inventory component; `zio`, `zio-json` and `zio-streams` only,
    the last pulled in solely because `zio-json`'s public API references `ZStream` and `ZPipeline`.
- **Used by**: webapi-infrastructure (`JwtService`), webapi-security (`ServiceTokenVerifier`), webapi-api
    (`V3BaseEndpoint`, `EdDsaJwt.peekHeader` for routing), ingest (`AuthService`), test-it (`SipiIT`, minting test
    tokens), test-e2e (`ExportServiceIdentityE2ESpec`, through `:testkit`).
- **Boundary rules**:
    - The secret key is accepted as `Array[Byte]`, not `String`, so key material is not retained in
        immutable, non-clearable JVM strings - enforcement: docs-only (a doc comment, not statically checked).
    - `decodeAll` hard-requires the `exp` claim and an `HS256` `alg`; tokens missing either fail closed -
        enforcement: review.
    - `decodeAll` rejects an EdDSA-signed token, so a service token gets 401 on every HS256 path, ingest
        included - enforcement: test (`JwtCodecSpec`).
    - `EdDsaJwt.verify` checks the signature only; every claim check is the caller's, and only
        `ServiceTokenVerifier` calls it - enforcement: review.
    - Signing code is test-only (`src/testkit`, `testonly = True`) - enforcement: structure.
    - There is no `internal/` package, so there is nothing to reach into; all main files are the public
        surface - enforcement: structure.
    - Wiring: no shared inventory. A single Bazel leaf target added as a `deps` entry in each consumer's
        `BUILD.bazel`.
- **Durable state**: none. The library is stateless; tokens are produced and consumed in memory, and any
    persistence of issued tokens belongs to webapi or ingest.
    - Two independent consumers each wrap this codec with their own secret, issuer and audience policy; the
        module itself carries no service identity or config.

### shacl-validator

- **Paths**: `modules/shacl-validator/**`
- **Purpose**: Pure library wrapping TopBraid SHACL and Apache Jena to validate loaded RDF, ontology shapes
    first then data shapes, returning a Turtle validation report on failure. No bounded context of its own;
    it is the RDF-platform primitive webapi-export's migration import and bulk data import paths use to gate
    incoming project data.
- **Key entities**: `ShaclValidator`, `RdfData`, `RdfGraphs`, `ShaclShapes`, `ShaclValidationError`
- **Public interface**: `ShaclValidator.validate(graphs, shapes)`, returning
    `IO[ShaclValidationError, Unit]`;
    the input ADT `RdfData` (`TurtleFile`, `NQuadFile`, `InMemoryTurtle`, `InMemoryNQuad`); and
    `ShaclValidationError` (`LoadingError`, `OntologyValidationError`, `DataValidationError`). One file, no
    `internal/` package.
- **Local-context kit**:
    - `modules/shacl-validator/BUILD.bazel`
    - `modules/shacl-validator/src/main/scala/org/knora/shacl/ShaclValidator.scala`
    - `modules/webapi/src/main/scala/org/knora/webapi/slice/export/domain/ProjectMigrationImportValidator.scala`
    - `modules/shacl-validator/src/test/resources/shacl/test-onto-shapes.ttl`
    - `modules/shacl-validator/src/test/scala/org/knora/shacl/ShaclValidatorMemorySpec.scala`
- **Depends on**: build-toolchain. No other inventory component; `zio`, `jena-core`, `jena-arq` and
    `org.topbraid:shacl` only.
- **Used by**: webapi-export (`ProjectMigrationImportValidator`, used by the migration import and by
    `ProjectDataImportService`).
- **Boundary rules**:
    - Two-phase validation is fixed in order: ontology graphs against ontology shapes must conform before
        data graphs and data shapes are even loaded - enforcement: structure (a sequential `for`
        comprehension in `validate`, not parameterizable by callers).
    - Validation runs on a plain Jena model, never an inference model: an inference model's heap grows with the
        data and runs out of memory on large imports. Class targets and `sh:class` still match subclass instances
        through the loaded `rdfs:subClassOf` triples - enforcement: test (`memory_test` runs
        `*MemorySpec.scala` under `-Xmx256m`; it is in `just test-unit` and in `scalafmt_targets`).
    - `NQuadFile` and `InMemoryNQuad` input must contain triples belonging to exactly one named graph and
        none in the default graph, or loading fails with `LoadingError` - enforcement: review (checked in
        `streamNQuadsIntoModel`, not statically typed).
    - Validation reports are trimmed to the report node and its `sh:result` objects before serialization, so
        a failure does not leak the whole data model into the report - enforcement: docs-only (an inline
        comment, not directly tested).
    - Wiring: no shared inventory. A single Bazel leaf target added as a `deps` entry in
        `modules/webapi/BUILD.bazel`; one caller, no registry.
- **Durable state**: none. Validation runs against in-memory Jena models built per call, with no writes to
    disk or Fuseki; it only reads the caller-supplied `RdfData` paths.
    - Unit tests are colocated and exercise the module purely through `ShaclValidator.validate`; no
        reach-past-interface observed. There is no dedicated README or ADR.

### sparql-builder

- **Paths**: `modules/sparql-builder/**`
- **Purpose**: The in-house `sparql"..."` string interpolator, `Fragment` monoid and validated typed values
    (`Iri`, `Variable`, `Literal`) for injection-safe SPARQL construction. It is the RDF platform's
    query-building primitive: pure text rendering, no domain context.
- **Key entities**: `SparqlValue`, `Iri`, `Variable`, `Literal`, `Fragment`, `Fragments`,
    `SparqlInterpolator`
- **Public interface**: the `sparql""` interpolator macro, which accepts only `SparqlValue | Fragment` holes
    and produces a `Fragment`; `Fragment.render` / `renderLn` / `++` / `when` / `unless` / `joinLines` /
    `raw` / `join` / `combineAll` / `empty`; the `Fragments` combinators `optional`, `union`, `graph`,
    `filter`, `filterNotExists`, `minus`, `bind`, `values` and `subquery`;
    `Iri.from` / `Iri.unsafeFrom`, `Variable(name)`, `Literal.string` / `Literal.langString` and the rest.
    There is no `internal/` package.
- **Local-context kit**:
    - `modules/sparql-builder/BUILD.bazel`
    - `modules/sparql-builder/src/main/scala/org/knora/sparqlbuilder/SparqlInterpolator.scala`
    - `modules/sparql-builder/src/main/scala/org/knora/sparqlbuilder/Fragment.scala`
    - `modules/sparql-builder/src/main/scala/org/knora/sparqlbuilder/Fragments.scala`
    - `modules/sparql-builder/src/main/scala/org/knora/sparqlbuilder/types.scala`
    - `modules/sparql-builder/README.md`
    - `docs/development/sparql-queries.md`
- **Depends on**: build-toolchain. No other inventory component; zero main-source deps, with RDF4J's
    `sparqlbuilder` present only as a test-scope escaping oracle.
- **Used by**: webapi-ontology (23 files under `slice/ontology/repo`) and webapi-resources (35 files under
    `slice/resources/repo`), among 94 main-source importers of `org.knora.sparqlbuilder` in total;
    other sites still build queries with RDF4J `SparqlBuilder`.
- **Boundary rules**:
    - New SPARQL query code uses the `sparql"..."` interpolator, not string concatenation or the legacy RDF4J
        `SparqlBuilder`; existing RDF4J sites are grandfathered until migrated - enforcement: review
        (`REVIEW.md` line 43; no compiler or lint gate).
    - The interpolator accepts only `SparqlValue | Fragment` holes at compile time, so a bare `String` cannot
        be interpolated - enforcement: static-analysis (compile error on any other hole type).
    - The sole raw-text escape hatch is `Fragment.raw(...)`, and every use is meant to be auditable by
        grepping for it - enforcement: review.
    - Escaping must match RDF4J's `Rdf.literalOf(...).getQueryString` byte for byte, pinned by
        `Rdf4jEscapingSpec`, and the injection-safety guarantees are pinned by `InjectionSafetySpec` -
        enforcement: static-analysis (CI test failure on drift).
    - Wiring: no shared inventory. A single Bazel leaf target; adoption per call site is
        `import org.knora.sparqlbuilder.*`, not a central registry.
- **Durable state**: none. The library only renders strings; execution and the triplestore belong to
    webapi-triplestore and fuseki.
    - Colocated docs: `modules/sparql-builder/README.md`, `docs/development/sparql-builder.md` (the
        decision record) and `docs/development/sparql-queries.md` (the migration guide).
    - Migrations from RDF4J are verified by diffing rendered SPARQL against the old builder's
        `getQueryString` output, a review-time check, not automated per migration. Golden-file tests snapshot
        rendered output for representative query shapes.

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
    `TestAdminApiClient`, `TestClientsModule`, `InMemoryTracing`, `SpanAssertions`, `FileModels`,
    `OntologyModels`, `DspZTestJUnitRunner`, `DspZTestRunnerBase`
- **Public interface**: `E2EZSpec` (the abstract base spec with a fixed `bootstrap`, `rdfDataObjects` and
    `e2eSpec`, and an `additionalLoggerLayer` hook for log capture); `GoldenTest` / `assertGolden` (an inline macro); `TestContainerLayers.all` / `.Environment`;
    `TestClientsModule.layer` / `.Provided`; the `testservices.Test*ApiClient` family; the
    `sharedtestdata.*` objects; `InMemoryTracing.layer` / `.finishedSpans`; `SpanAssertions.*`;
    `models.filemodels.FileModels`; and `org.knora.testrunner.DspZTestJUnitRunner`, the `@RunWith` target
    every spec annotates with.
- **Local-context kit**:
    - `modules/testkit/BUILD.bazel`
    - `modules/testkit/src/main/scala/org/knora/webapi/E2EZSpec.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/core/TestContainerLayers.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/testservices/TestClientsModule.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/sharedtestdata/SharedTestDataADM.scala`
    - `modules/test-runner/src/main/scala/zio/test/junit/DspZTestRunnerBase.scala`
    - `CONVENTIONS.md`
- **Depends on**: all thirteen webapi components (it wraps `//modules/webapi:webapi` directly, so every
    slice, message and store package is reachable): webapi-app, webapi-api, webapi-common, webapi-security,
    webapi-infrastructure, webapi-triplestore, webapi-sipi-client, webapi-admin, webapi-ontology,
    webapi-resources, webapi-standoff, webapi-search, webapi-export. Also sipi and fuseki through
    their testcontainers, ingest (`E2EZSpec` passes ingest's configuration to `remainingLayer`), the shared test fixtures (`SharedVolumes.Images` copies `sipi/testfiles` classpath
    resources at runtime) and build-toolchain. `test-runner` is a separate leaf with zero webapi dependency.
- **Used by**: test-it, test-e2e (both compile deps). Not used by webapi's or ingest's own unit tests,
    which depend on test-runner only and keep their own `GoldenTest` and
    testcontainer helpers to avoid the dependency cycle testkit's design note calls out.
- **Boundary rules**:
    - testkit must not import test-it or test-e2e; the direction is one-way - enforcement: structure (the
        Bazel `deps` graph has no back-edge).
    - testkit's own main-scope specs (`FileModelsSpec`, `TestContainerLayersSpec`) are not wired to any
        `scala_junit_test` target, so they are currently dead test code, flagged in its own BUILD.bazel
        comment - enforcement: docs-only.
    - `scala_macro_library`, not `scala_library`, is required so `GoldenTest`'s inline macro carries real
        bytecode across the module boundary; a plain `scala_library` fails downstream macro expansion with
        `ClassFormatError` - enforcement: structure.
    - `test-runner` is intentionally a separate near-zero-dependency module and must not be folded into
        testkit, or the `testkit -> webapi -> {bagit,jwt,shacl-validator}` cycle returns - enforcement:
        structure.
    - Wiring: shared inventory. New shared fixtures and clients are added by extending the
        `SharedTestDataADM` family or `TestClientsModule.layer`'s composition chain, not by dropping a file
        at a reserved path; `E2EZSpec.bootstrap` is the single composition point every dependent spec
        inherits.
- **Durable state**: none owned. `SharedVolumes.Images` and `SharedVolumes.Temp` create transient per-process
    host directories, single writer the owning scoped layer, reaped by the JVM-exit hook.
    - `DspZTestJUnitRunner` also fixes up `java.io.tmpdir` for container-backed specs, a runner
        responsibility that reaches into every Docker-backed test target's JVM flags.

### test-it

- **Paths**: `modules/test-it/**`
- **Purpose**: Docker-backed integration test module. Specs run against real Fuseki and Sipi
    testcontainers but call into responders and services in-process, past the HTTP interface. The layout
    mirrors the legacy `responders/`, `messages/` and `store/` package tree it exercises rather than an
    endpoint-shaped one.
- **Key entities**: `E2EZSpec` (inherited), `OntologyResponderV2Spec`, `ResourcesResponderV2Spec`,
    `ValuesResponderV2Spec`, `StandoffResponderV2Spec`, `SearchResponderV2Spec`,
    `SearchResponderV2GravsearchSpanE2ESpec`, `AddCardinalitiesToClassSpec`, `CardinalityHandlerE2ESpec`,
    `ListsResponderSpec`, `PermissionsResponderSpec`, `AssetPermissionsResponderSpec`,
    `ProjectRestServiceSpec`, `TriplestoreServiceLiveIT`
- **Public interface**: none. This is a leaf test target with no downstream dependents; each spec is a
    `class extends E2EZSpec` annotated `@RunWith(classOf[DspZTestJUnitRunner])`.
- **Local-context kit**:
    - `modules/test-it/BUILD.bazel`
    - `modules/testkit/src/main/scala/org/knora/webapi/E2EZSpec.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/core/TestContainerLayers.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/sharedtestdata/SharedTestDataADM.scala`
    - `modules/test-it/src/test/scala/org/knora/webapi/responders/v2/ontology/AddCardinalitiesToClassSpec.scala`
    - `CONVENTIONS.md`
    - `justfile`
- **Depends on**: testkit, test-runner (both in-process), all thirteen webapi components (webapi-app,
    webapi-api, webapi-common, webapi-security, webapi-infrastructure, webapi-triplestore,
    webapi-sipi-client, webapi-admin, webapi-ontology, webapi-resources, webapi-standoff, webapi-search,
    webapi-export), sipi, fuseki (testcontainers), ingest (in-process), jwt (`SipiIT` mints test tokens), the shared test
    fixtures via `//test_data:integration_fixture_files`, and build-toolchain.
- **Used by**: none; this is a leaf.
- **Boundary rules**:
    - Calling past the public HTTP and RestService surface straight into responders is this module's purpose,
        not a violation to fix. `AddCardinalitiesToClassSpec` and `CardinalityHandlerE2ESpec` import
        `org.knora.webapi.responders.v2.OntologyResponderV2` and invoke it via `ZIO.serviceWithZIO`, and the
        resource, value, standoff and search responder specs do the same. It does couple these specs to
        responder internals; REST-contract coverage of the same behavior lives in test-e2e - enforcement:
        docs-only.
    - Every target here is Docker-required and carries `requires-network`, `no-sandbox`, `no-remote` and
        `exclusive` - enforcement: review (the BUILD.bazel comment mandates it for any future
        Docker-testcontainers target).
    - `SearchResponderV2GravsearchSpanE2ESpec` builds in its own `scala_junit_test` (`test_gravsearch_span`),
        isolated from `test`, so no other spec's spans land in its in-memory OpenTelemetry exporter -
        enforcement: structure (a separate Bazel target and JVM).
    - test-it must not run concurrently with test-e2e or `test_gravsearch_span`, because of the fixed port
        and shared stable tmpdir - enforcement: structure (the `exclusive` tag serializes them).
    - Wiring: shared inventory. New specs are `*Spec`, `*IT` or `*Test`-suffixed files picked up by the
        `scala_junit_test` `srcs` glob; the only per-file registration is the exclude list for the isolated
        Gravsearch-span spec.
- **Durable state**: the Fuseki triplestore, single writer per test JVM being the memoized
    `TestContainerLayers` container, reset via `Db.initWithTestData` per spec; and the Sipi and ingest
    asset volumes under `SharedVolumes.Images` / `Temp`, single writer the process-local scoped layer. No
    production datastore is touched.
    - `_DATA` in BUILD.bazel double-includes `src/test/resources`, once via the fixtures glob and once via
        the resources jar, because `GoldenTest.assertGolden`'s macro does a raw filesystem check keyed off
        the compiler's source-file path, which a jar-only resource does not satisfy.

### test-e2e

- **Paths**: `modules/test-e2e/**`
- **Purpose**: Black-box HTTP integration test module. Specs run against real Fuseki and Sipi
    testcontainers plus an in-process API server, which also serves ingest under `/ingest/`, driving it purely through `TestApiClient` and
    `TestAdminApiClient` over HTTP, never touching a responder or repo directly. The layout is `e2e/` for
    legacy REST-route specs, `e2ez/` for newer `E2EZSpec`-based specs, `it/v2/` for v2 endpoint specs and
    `slice/**` for per-slice endpoint specs.
- **Key entities**: `E2EZSpec` (inherited), `CORSSupportE2ESpec`, `InstanceChecker`, `AdminFilesE2ESpec`,
    `OntologiesEndpointsE2ESpec`, `ResourcesRouteV2E2ESpec`, `SearchEndpointsGetSearchE2ESpec`,
    `SearchEndpointsPostGravsearchE2ESpec`, `SegmentE2EZSpec`, `SearchE2EZSpec`,
    `KnoraSipiIntegrationV2ITSpec`, `StandoffEndpointsE2ESpec`, `LegalInfoE2ESpec`, `ResourcesInfoE2ESpec`,
    `KnoraBaseJsonModels`, `ValueHasXmlTestSupport`, `ProjectExportTestSupport`
- **Public interface**: none. A leaf test target with no downstream dependents; each spec is a
    `class extends E2EZSpec`, or occasionally a plain `ZIOSpecDefault`, annotated
    `@RunWith(classOf[DspZTestJUnitRunner])`.
- **Local-context kit**:
    - `modules/test-e2e/BUILD.bazel`
    - `modules/testkit/src/main/scala/org/knora/webapi/E2EZSpec.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/testservices/TestApiClient.scala`
    - `modules/testkit/src/main/scala/org/knora/webapi/testservices/TestClientsModule.scala`
    - `modules/test-e2e/src/test/scala/org/knora/webapi/e2ez/SearchE2EZSpec.scala`
    - `CONVENTIONS.md`
    - `justfile`
- **Depends on**: testkit (`E2EZSpec` boots `DspApiServer` plus `ApiModule.layer` and
    `TestClientsModule.layer`), test-runner, all thirteen webapi components (webapi-app, webapi-api,
    webapi-common, webapi-security, webapi-infrastructure, webapi-triplestore, webapi-sipi-client,
    webapi-admin, webapi-ontology, webapi-resources, webapi-standoff, webapi-search, webapi-export, though
    reached only through webapi-api's endpoint surface), sipi, fuseki (testcontainers), ingest (`/ingest/`), bagit
    (`ProjectMigrationExportE2ESpec`), the shared test fixtures, and build-toolchain.
- **Used by**: none; this is a leaf.
- **Boundary rules**:
    - Specs go through `TestApiClient` or `TestAdminApiClient` over HTTP, never importing a responder,
        `*Live` or repo class directly - enforcement: review (no compiler check; not currently violated,
        unlike test-it, which deliberately does the opposite).
    - Targets carry `requires-network`, `no-sandbox`, `no-remote` and `exclusive`, for the same Docker,
        fixed-port and shared-tmpdir reasons as test-it - enforcement: review (the BUILD.bazel comment
        delegates the rationale to test-it's).
    - It cannot run concurrently with test-it or `test_gravsearch_span` - enforcement: structure (the
        `exclusive` tag).
    - Wiring: shared inventory. New specs are `*Spec`, `*IT` or `*Test`-suffixed files anywhere under
        `src/test/scala/**`, picked up by a single glob-based `scala_junit_test` target with no per-file
        registration and no target split.
- **Durable state**: the Fuseki triplestore, single writer per test JVM being the memoized
    `TestContainerLayers` container; and the Sipi and ingest asset volumes under `SharedVolumes.Images` /
    `Temp`, single writer the process-local scoped layer. No production datastore is touched.
    - `bulk-import-parity/**` fixtures live locally under `src/test/resources/test_data/`, not in the shared
        repo-root `test_data/`, consistent with the "prefer self-contained fixtures" guidance.
    - There is no span-isolation split here, because no test-e2e spec currently overrides `E2EZSpec`'s
        OpenTelemetry layer.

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
    - `.worktreeinclude`
    - `.mcp.json`
    - `.claude/**`
    - `version.txt`
    - `CHANGELOG.md`
    - `LICENSE`
- **Purpose**: Not a bounded context. This is the cross-cutting build, CI and dev-environment substrate the
    whole monorepo, every Bazel module and all four OCI images, is built, formatted, linted, versioned and
    released through. It underpins Application composition operationally without hosting domain logic.
- **Key entities**: `bazel_dep`, `scala_config`, `scala_deps`, `image_versions`, `FUSEKI_DIST_VERSION`,
    `buildinfo`, `oci_config_label`, `ext_scalafmt`, the wrapped `scala_library` / `scala_binary` macros in
    `tools/scalafmt/defs.bzl`, `spdx_header_check`, `no_relative_imports`, `gravsearch_prequery_seam`,
    `require-bazel`, `scalafmt_targets`, `workspace_status.sh`, the `bazel-rbe` composite action
- **Public interface**: `just <recipe>`, the sole entry point, enumerated by `just --list` (`fmt`, `check`,
    `header-fix`; `test`, `test-unit`, `test-it`, `test-e2e`, `test-ingest`; `docker-build*`,
    `docker-publish*`; the `stack-*` lifecycle; `docs-*`; `markdownlint`; `structurizer`; `clean*`); the
    `scala_library` / `scala_binary` / `scala_macro_library` / `scala_junit_test` drop-in replacements in
    `tools/scalafmt/defs.bzl` that every module BUILD file loads; the `buildinfo` and `oci_config_label`
    rules in `//tools/buildinfo:defs.bzl`; and the exported labels `//:maven_install.json` and
    `//:.scalafmt.conf`.
- **Local-context kit**:
    - `MODULE.bazel`
    - `justfile`
    - `.bazelrc`
    - `tools/license/BUILD.bazel`
    - `tools/lint/BUILD.bazel`
    - `.github/workflows/build-and-test.yml`
    - `docs/development/rbe.md`
    - Sufficiency gap: `CONVENTIONS.md` carries the build, format and lint conventions agents must follow and
        is needed alongside the seven above.
- **Depends on**: none inside the inventory. It consumes the Bazel Central Registry, Maven Central, the
    NativeLink RBE backend `dasch-remotebuild-prod-01` (remote-owned, provisioned in separate ops
    repositories), GitHub Actions, release-please, and Nix with nixpkgs.
- **Used by**: every other component, namely webapi-app, webapi-api, webapi-common, webapi-security,
    webapi-infrastructure, webapi-triplestore, webapi-sipi-client, webapi-admin, webapi-ontology,
    webapi-resources, webapi-standoff, webapi-search, webapi-export, ingest, sipi, fuseki, bagit, jwt,
    shacl-validator, sparql-builder, testkit, test-it, test-e2e, docs, observability and frontend. All Bazel modules
    build via the `tools/scalafmt/defs.bzl` macros and are license- and lint-checked via `tools/license` and
    `tools/lint`; the image-building components consume `tools/oci`, `tools/buildinfo` and
    `tools/image_versions`.
- **Boundary rules**:
    - A new Bazel module is its own `BUILD.bazel` under `modules/<name>/`, discovered automatically by Bazel
        package scanning, with no central module registry - enforcement: structure.
    - Every Scala module must additionally be registered in three lists to be formatted, linted and
        license-checked: `scalafmt_targets` in the justfile, `_LICENSE_SRCS` in `tools/license/BUILD.bazel`
        and `_LINT_SRCS` in `tools/lint/BUILD.bazel`. A module missing from these silently skips `just fmt`
        and `just check` - enforcement: docs-only (no test fails if a module is omitted).
    - A `build-and-test.yml` job that only exercises the API declares `needs: changes` and guards with
        `!cancelled() && ... && needs.changes.outputs.api != 'false'` (`Docs Test` with `docs`); a required
        check is never scoped
        by a workflow-level `paths:` filter, because a workflow that never reports blocks the PR -
        enforcement: review.
    - No top-level relative Scala imports; identifiers are fully qualified - enforcement: static-analysis
        (`//tools/lint:no_relative_imports`, part of `just check`).
    - Every Scala file carries an Apache-2.0 SPDX header - enforcement: static-analysis
        (`//tools/license:spdx_header_check`, part of `just check`).
    - `-Wunused:all -Werror` turns unused imports and vals into build failures - enforcement:
        static-analysis (a compiler flag).
    - Dependency versions come only from `MODULE.bazel`'s `maven.install`, updated by hand, and the lock is
        re-pinned with `bazel run @unpinned_maven//:pin` - enforcement: docs-only.
    - RBE connection secrets never live in `.bazelrc`, where env vars are not expanded; flags are threaded
        per invocation by the `bazel-rbe` composite action into `just` recipes - enforcement: structure
        (`.bazelrc` has nowhere to put them, and `try-import user.bazelrc` is git-ignored).
    - The Docker and testcontainer suites are tagged `no-remote` and run with local Docker - enforcement:
        static-analysis (the Bazel tag excludes them from RBE and the remote cache).
    - Wiring: hybrid. Bazel module discovery is reserved-path, but tooling and CI coverage requires
        registering the new module in the three shared inventories named above.
- **Durable state**:
    - `MODULE.bazel.lock`, single writer: Bazel resolution, regenerated on `bazel_dep` or registry changes
        and committed.
    - `maven_install.json`, single writer: `bazel run @unpinned_maven//:pin`, run by hand after a
        `maven.install` change.
    - `version.txt`, `CHANGELOG.md`, `frontend/CHANGELOG.md`, `frontend/libs/dsp-js/CHANGELOG.md` and
        `.github/release-please/manifest.json` (versions of the API, `frontend` and `frontend/libs/dsp-js`), single writer: release-please
        via the `create-release` workflow on push to `main` (configured in `.github/release-please/config.json`).
        Hand edits are a violation.
    - The CI repository cache, keyed on the `MODULE.bazel.lock` hash, not source-controlled.
    - Release flow: the `Commit hygiene` job (`commit-hygiene.yml`, `just commit-lint` locally) checks every
        commit of a PR. Rebase merge puts each curated commit on `main` as its own `CHANGELOG.md` line;
        release-please opens or updates one release PR per component (API `v*`, `dsp-app-v*`, `dsp-js-v*`); the
        API's bumps `version.txt`, the manifest and `CHANGELOG.md`, and its `v*` GitHub Release triggers
        `publish-release.yml`, which builds and pushes the API's images; `dsp-app-v*` tags publish the app image
        (`app-deploy.yml`), `dsp-js-v*` tags the npm package (`release-dsp-js.yml`).
        Rules: `docs/development/commit-conventions.md`.
    - `.claude/settings.json` and `.mcp.json` configure the agent harness itself, the Metals MCP server,
        the permission lists and hooks; they affect agent behavior, not the build.

### docs

- **Paths**:
    - `docs/**`
    - `mkdocs.yml`
    - `README.md`
    - `MODULARIZATION-PLAN.md`
    - exclude:
        - `docs/contexts/**`
- **Purpose**: Not a bounded context. The documentation surface for every bounded context and technical
    module: the public mkdocs site, the developer-facing convention docs `CLAUDE.md` and `CONVENTIONS.md`
    cite by path, the C4 architecture model in Structurizr DSL, and the ADR log.
- **Key entities**: `mkdocs.yml` (`nav`), `docs/adr/`, `workspace.dsl`, `users.dsl`, ADR-0001 through
    ADR-0010, `rbe.md`, `code-conventions.md`, `iri-handling.md`,
    `v3-iri-handling.md`, `value-types.md`, `metals-mcp.md`,
    `sparql-queries.md`, `sparql-builder.md`, `error-handling.md`,
    `commit-conventions.md`, `fuseki-query-execution.md`, `observability/index.md`,
    `observability/instrumentation-recipe.md`
- **Public interface**: the built mkdocs static site published to GitHub Pages by `publish-docs.yml`, and the
    individual `docs/development/*.md` pages that `CLAUDE.md` and `CONVENTIONS.md` cite as load-bearing
    references agents open before touching the areas they govern.
- **Local-context kit**:
    - `mkdocs.yml`
    - `docs/adr/0001-record-architecture-decisions.md`
    - `CLAUDE.md`
    - `CONVENTIONS.md`
    - `REVIEW.md`
    - `docs/architecture/workspace.dsl`
    - `docs/observability/index.md`
    - Sufficiency gap: `.markdownlint.yml` governs the CI lint every page must pass, and adding an ADR also
        touches the Internals section of `mkdocs.yml`'s nav.
- **Depends on**: build-toolchain (the `docs-*`, `markdownlint` and `structurizer` recipes plus
    `.github/workflows/publish-docs.yml`); mkdocs, mkdocs-material, Graphviz and Structurizr Lite as external
    tools. It describes content owned by every other component, which is a documentation relationship, not a
    code import.
- **Used by**: observability (the observability doc set explains what the dashboards visualize). The
    agent-context layer (`CLAUDE.md`, `CONVENTIONS.md`, `REVIEW.md`) points into `docs/development/**` by
    path; that is a cross-cutting concern, not a code edge.
- **Boundary rules**:
    - ADRs live in `docs/adr/` as `NNNN-slug.md`, numbered sequentially and append-only; closed ADRs stay
        frozen - enforcement: docs-only (no automated check; `/dune:grill` continues from the highest number).
    - Every tracked markdown file passes the markdownlint step of `just check` - enforcement:
        static-analysis
        (`markdownlint-cli` from the Nix dev shell against `.markdownlint.yml`; `CHANGELOG.md` files are
        excluded).
    - The legacy name `Knora` must not appear in human-readable doc prose; package and class names are
        exempt - enforcement: docs-only (stated in `CLAUDE.md`, no lint rule).
    - `docs/contexts/**` is out of scope for this component and belongs to the agent-context layer -
        enforcement: docs-only, currently being violated in flight: the working tree shows `docs/contexts/**`
        untracked alongside the deletion of `CONTEXT-MAP.md` and `UBIQUITOUS_LANGUAGE.md`, so content is
        moving across this boundary right now.
    - `mkdocs build --strict` fails on broken internal links and nav references - enforcement:
        static-analysis via `just docs-build`, but that is not wired as a CI gate; `publish-docs.yml` runs
        the lighter `docs-build-dependent`, which skips the ingest sub-book and does not pass `--strict`.
    - Wiring: shared inventory. A new page must be added to `mkdocs.yml`'s `nav` tree to appear in the built
        site, and a new ADR follows the `ADR-NNNN-title.md` naming convention and is cross-linked by hand.
- **Durable state**: the published GitHub Pages site, single writer `publish-docs.yml` on every push to
    `main`. No other writer path exists.
    - `MODULARIZATION-PLAN.md` sits at the repo root, not under `docs/`, and is modified in the current
        working tree alongside the `docs/contexts/**` addition.
    - `docs/architecture/README.md` documents running Structurizr Lite locally against `workspace.dsl` and
        `users.dsl`; the C4 model has no CI validation.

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
    `dsp-route-usage.json`, `fuseki-triplestore.json`, `sipi-iiif-media-server.json`, the `grafanacloud-prom`
    datasource UID, `http_server_request_duration_seconds_*`, `tapir_request_duration_seconds_*`,
    `target_info`
- **Public interface**: none in-repo. The artifact is the JSON dashboard definitions themselves, consumed by
    Grafana Cloud's Git Sync provisioning, plus `k6/health.js` as a standalone `k6 run` script with no
    justfile wiring.
- **Local-context kit**:
    - `grafana-dashboards/README.md`
    - `grafana-dashboards/CLAUDE.md`
    - `grafana-dashboards/sipi/sipi-iiif-media-server.json`
    - `grafana-dashboards/sipi/_folder.json`
    - `docs/observability/using-grafana.md`
    - `docs/observability/instrumentation-recipe.md`
    - Sufficiency gap: editing a different service's dashboard swaps in that service's JSON and `_folder.json`
        in place of the two sipi files listed here.
- **Depends on**: docs (the observability doc set explains what these dashboards visualize), build-toolchain
    (the markdownlint step of `just check` is the only local check touching these markdown files), fuseki
    (the dashboards read the OTLP `service.version` resource attribute the image emits), and Grafana Cloud
    itself (remote-owned:
    Git Sync provisioning and the `grafanacloud-prom` / `grafanacloud-dasch-traces` datasources, provisioned
    outside this repo).
- **Used by**: nothing in-repo. Grafana Cloud pulls these files by Git Sync on every merge to `main`, which
    is an external consumer, not a code dependency.
- **Boundary rules**:
    - Dashboards synced from this folder are read-only in the Grafana UI; the only way to change them is
        editing the JSON here and merging to `main` - enforcement: structure (the Git Sync `Repository`
        resource has no `workflows:` entry, so no write-back path is configured).
    - Git Sync only pulls `main`, so a feature-branch edit reaches no Grafana instance until merged -
        enforcement: structure.
    - Each subdirectory becomes a top-level Grafana folder in folderless mode, and `metadata.name` is the
        dashboard UID and must stay stable across edits - enforcement: docs-only (a README convention, no
        schema validation in CI).
    - Sipi and Fuseki OTLP queries must be scoped by `service_name` and `deployment_environment_name` to
        avoid double-counting against a legacy Prometheus scrape pipeline that shares metric names -
        enforcement: docs-only (a documented gotcha, no query linter).
    - Before committing, validate with `jq .` and cross-check every `layout` `ElementReference` against an
        `elements` key - enforcement: docs-only (a manual step, not automated).
    - No `Knora` in dashboard titles or descriptions - enforcement: docs-only.
    - Wiring: shared inventory by directory convention, not a registry file. A new dashboard category means
        creating `grafana-dashboards/<name>/`, adding a `_folder.json`, dropping dashboard JSON in and
        pushing to `main`; Grafana creates the folder on the next 60-second sync with no further registration.
- **Durable state**: the dashboard JSON files here are the single source of truth, single writer being
    whoever merges to `main`; the Grafana-side synced copies are a read-only projection, not a second writer.
    `k6/health.js` writes no state.
    - `k6/health.js` is not referenced by any justfile recipe, CI workflow or doc found in this pass; confirm
        before assuming CI exercises it.
    - `grafana-dashboards/CLAUDE.md` records extensive metric-naming tribal knowledge about the dual OTLP and
        legacy-scrape pipelines for sipi and fuseki, with no enforcement beyond a human reading it first.

### frontend

- **Paths**:
    - `frontend/**`
- **Purpose**: DSP-APP, the Angular browser client of the platform, and `@dasch-swiss/dsp-js`, its v2 API client
    library, also published to npm. Its internal components are mapped in `frontend/ARCH-MAP.md`, the map to
    load for any change under `frontend/`.
- **Key entities**: `vre_library`, `LIBRARIES` (`frontend/tools/angular/visibility.bzl`), `//frontend/apps/dsp-app:dist`,
    `//frontend/libs/dsp-js:npm_package`, `frontend/tools/openapi/openapi_files.bzl`, `devShells.frontend`, `frontend-e2e`
- **Public interface**: the built app image `daschswiss/dsp-app`, the npm package `@dasch-swiss/dsp-js`, and the
    `just` recipes of `frontend/justfile`. Nothing outside `frontend/` imports its code.
- **Local-context kit**:
    - `frontend/ARCH-MAP.md`
    - `frontend/CLAUDE.md`
    - `frontend/CONVENTIONS.md`
    - `frontend/justfile`
    - `frontend/tools/angular/visibility.bzl`
    - `eng.yaml` (the `frontend/**` overrides)
    - Sufficiency gap: the app's two skills, `.claude/skills/update-openapi-client/` and
        `.claude/skills/format-project-image/`, sit under build-toolchain's `.claude/**`.
- **Depends on**: build-toolchain (its section of the root `MODULE.bazel`, the `frontend` and `frontend-e2e`
    shells of the root `flake.nix`, and the `app-*.yml`, `release-dsp-js.yml` and `create-release.yml`
    workflows with the release-please components `dsp-app` and `dsp-js`). At run time it calls webapi-api over
    HTTP, through `dsp-js` (v2) and an OpenAPI client (admin) generated at build time from webapi-api's `//modules/webapi:openapi_spec`, so the client and the API come from the same commit; its E2E runs against the API, Sipi and Fuseki images built from the same checkout.
- **Used by**: none.
- **Boundary rules**:
    - No target outside `//frontend/...` depends on a `//frontend/...` target, and no app code imports API code -
        enforcement: review.
    - The app's internal dependency rules (library types and scopes, frontend ADR-0001) are Bazel `visibility`
        derived from `LIBRARIES` - enforcement: structure.
    - `.github/change-filters.yml` sets the `changes` jobs' `app`, `api` and `docs` outputs for
        `build-and-test.yml` and `app-ci.yml` (dorny/paths-filter); a path the `api` filter does not exclude
        counts as an API change, a path is excluded only if no Bazel target, image or gated PR job reads it,
        and a `docs/` file the root `BUILD.bazel` exports is listed in `api_docs_input` - enforcement: review.
    - The app's CI jobs skip a change that touches neither `frontend/`, an `app-*.yml` workflow nor a shared build file, except `DSP-APP Unit tests` and the E2E matrix, which also run for an API change (`app-ci.yml`'s `api` output); the API's test jobs skip a change that touches only `frontend/`, docs or files no build reads - enforcement: structure (job-level `if:` in `app-ci.yml` and `build-and-test.yml`).
    - Commits under `frontend/` take a `frontend/ARCH-MAP.md` component as scope, or `frontend`
        (`docs/development/commit-conventions.md`) - enforcement: review (the commit check verifies only that a
        scope is present).
- **Durable state**: the `frontend` and `frontend/libs/dsp-js` versions in `.github/release-please/manifest.json`,
    single writer release-please; `frontend/tools/openapi/openapi_files.bzl`, the generated client's file list, single writer `just openapi-generate`.
- **Fingerprint**: c4726b0a70e4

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
- Single-writer discipline: `ARCH-MAP.md` is written only by `/dune:map`, and the `CONTEXT.md` files only by
    `/dune:terminology` and `/dune:grill`. Hand edits to either are preserved by those skills but are not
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
    formatting, validation, identifiers and schema-aware `SmartIri` behavior and holds a two-writer global
    `var`. `SmartIri` is explicitly a temporary compatibility implementation per `CONTEXT.md`.
- **`OntologyConstants`** (webapi-common): 144 importing files, mixing generic RDF vocabulary with
    Data Model, Resources and administration vocabulary, and duplicating `slice/common/repo/rdf/Vocabulary.scala`.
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

The single permitted context-to-context dependency is a provider depending on a consumer's `ports` package,
per [ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md) decision 5. A context's `domain`,
`repo` and `api` are visible only to that context and to the composition root, so the arrow above stays
one-way apart from that one narrow inward edge.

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
    `FairApiModule`, `SecurityModule`, `InfrastructureModule`).
- The endpoint aggregators `AdminApiServerEndpoints`, `ApiV2ServerEndpoints`, `ApiV3ServerEndpoints` and
    `ManagementServerEndpoints`, composed by `ApiModule` into `Endpoints`, together with `FairServerEndpoints`
    from `FairApiModule`.
- `OpenApiSpecGenerator`'s layer, which mirrors `ApiModule.Dependencies` and ingest's endpoint wiring with real or stub layers for the build-time spec.
- `RepositoryUpdatePlan.makePluginsForVersions` for triplestore upgrade plugins.
- `mkdocs.yml`'s `nav` for documentation pages.
- `scalafmt_targets` in the justfile plus `_LICENSE_SRCS` and `_LINT_SRCS` for a new Bazel module's tooling
    coverage.
- Cross-context ports are declared in `slice/<consumer>/ports`, adapters `<Port>Live` live in
    `slice/<provider>/repo`, and both are wired in `core/LayersLive.scala` - enforcement: review
    ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md)), target: structure via Bazel
    visibility. webapi-fair is the first consumer of this pattern: it declares `FairResources`,
    `FairProjects`, `FairClasses` and `FairAssets`, and the adapters `FairResourcesLive`, `FairProjectsLive`,
    `FairClassesLive` and `FairAssetsLive` sit in their providers (not yet in a `repo` package) and are
    wired in `LayersLive`. webapi-search is the second: it declares `ProjectDataGraphs`, implemented by
    `ProjectDataGraphsLive` in `slice/admin/domain/service`.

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
| String-built SPARQL, or a new rdf4j `SparqlBuilder` site | Escaping and injection safety are re-derived per call site, and rendered output drifts with no pinned diff | The `sparql"..."` interpolator from `modules/sparql-builder/`, one explicit template per query | review |
| Adding a variant to `BaseEndpoints.errorOutputs` | It is attached to every endpoint, so one line serializes an exception `message` verbatim on every route including unauthenticated ones | `errorOutVariantsPrepend` on the producing endpoint, enumerating every outcome, precedent `V3BaseEndpoint` | review |
| `unsafeFrom` or `.die` on a client IRI in a RestService or responder | A malformed client IRI becomes a 500 and a defect rather than a 400, and the pattern is copied by the next handler | `ZIO.fromEither(X.from(...))` mapped to `BadRequestException`, or to the typed `V3ErrorInfo` variant in v3 | review |
| A domain slice importing `slice.api.*` DTOs or codecs | The domain becomes unbuildable without HTTP delivery, and the dependency arrow inverts; already true for six components | DTOs stay in webapi-api, domain types in the slice, translated at the RestService boundary | lint, ratchet (`//tools/lint:api_imports`) |
| Importing another slice's `repo/*Query` class | Query internals become a de facto public surface, so the owning slice cannot change its persistence without breaking callers | Declare a port in your slice's `ports` package; the owning slice implements `<Port>Live` next to its data; wire in `LayersLive` ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md)) | docs-only |
| Raw SPARQL against the admin or permission graphs from another context | Two contexts encode the same graph shape, and an admin schema change silently breaks the other | Declare a port in your slice's `ports` package; the owning slice implements `<Port>Live` next to its data; wire in `LayersLive` ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md)) | docs-only, ratchet |
| Reading or writing another context's named graph | Two owners for one graph means no single answer to who changed it, and extraction becomes impossible | A port implemented by the graph's owner; whole-graph movement by Project Migration is the only exception | review ([ADR-0011](docs/adr/0011-cross-context-access-ports-and-adapters.md)) |
| A new trait plus `*Live` for a plain domain service | Doubles the surface with no test seam to justify it, and the split gets copied as the house style | `final class` with `ZLayer.derive` in the companion; trait plus `*Live` only for repos and explicit test seams | review |
| Hand-editing a generated fixture such as `knoraApiOntologyWithValueObjects.jsonld` | The generator and the fixture diverge silently, and the next regeneration reverts the edit | Regenerate via `OntologyFormatsE2ESpec` and commit the result | review |
| Asserting insertion order of repeated RDF literals in a test | Repeated datatype triples are unordered, so the test pins an accident of the store and fails on an unrelated change | Compare sorted lists or sets; if order matters in production it is `ORDER BY` in the query | review |
| Adding `ServeStoredXml` to the schema options of an internal read (a responder, `ReadResourcesService`, `SearchResponderV2`, an export) | A served text value carries no standoff, so a write path that reads it computes empty link targets and corrupts the standoff link reference counts | Pass the options of an internal read unchanged; the client REST read services in `slice/api/v2` get the option from `StoredXmlServing` (webapi-api boundary rules). The link-target accessors of a served value (`TextValueContentV2.isServedFromStore`) fail with an `AssertionException`, and every write path that computes link targets lifts that failure before any update | review |
| Instantiating Ehcache directly in a slice | A second cache lifecycle escapes `CacheManager.clearAll`, so a store reset leaves stale entries behind | `CacheManager.createCache` from webapi-infrastructure | docs-only |
