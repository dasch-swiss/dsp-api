<!-- markdownlint-disable -->
# Execution Journal Archive: 01-feat-edu-id-qa-prototype-plan

## Phase 1

### Chunk queue
| id  | repo    | files | depends_on | checkboxes | acceptance | context | replaces |
|-----|---------|-------|------------|------------|------------|---------|----------|
| 1.1 | dsp-api | MODULE.bazel, maven_install.json, modules/webapi/BUILD.bazel | — | "Add oauth2-oidc-sdk and nimbus-jose-jwt ..." | pin succeeds, webapi builds with the two jars | MODULE.bazel § maven.install; docs/05-internals/development/third-party.md | — |
| 1.2 | dsp-api | application.conf, AppConfig.scala, AppConfigSpec.scala | — | "Add app.features.allow-edu-id-login ...", "Add the flag to the startup flag log", "Unit test in AppConfigSpec: the flag defaults to off" | flag parsed, default false, logged | AppConfig.scala § Features, logFeaturesEnabled | — |
| 1.3 | dsp-api | application.conf, AppConfig.scala, AppConfigSpec.scala | 1.2 | "Add app.oidc to application.conf ...", "Unit test: AppConfig and OidcConfig rendered with toString do not contain the secret" | OidcConfig loads with QA defaults; toString hides the secret | AppConfig.scala § case classes | — |
| 1.4 | dsp-api | slice/security/oidc/{PublicId,OidcSettings}.scala, test OidcSettingsSpec.scala | 1.3 | "Add PublicId and OidcSettings ...", "Unit tests for OidcSettings with the flag on ..." | each invalid setting fails; no message contains the secret | TrustedServiceKeys.scala (pattern) | — |
| 1.5 | dsp-api | slice/security/oidc/{OidcError,OidcProvider,OidcProviderLive}.scala, test OidcProviderLiveSpec.scala | 1.1, 1.4 | "Add OidcError and the OidcProvider trait", the four "Add OidcProviderLive: ..." items, the three provider unit-test items | auth URL, ID token validation tests pass | plan § Technical Considerations (Nimbus calls) | — |
| 1.6 | dsp-api | — | 1.1-1.5 | "Run just test-unit; it passes" | just test-unit green after the phase review | phase review step 1 | — |

### Chunks
| id  | repo | status | commit(s) | summary | blocker |
|-----|------|--------|-----------|---------|---------|
| 1.1 | dsp-api | complete | 05bd24e5d | Nimbus SDK + jose-jwt in MODULE.bazel, re-pinned, webapi deps | none |
| 1.2 | dsp-api | complete | 7bfecc3ff | allow-edu-id-login flag (default off), startup log, AppConfigSpec default test | none |
| 1.3 | dsp-api | complete | 06c06e4c8 | app.oidc with QA defaults, OidcConfig with Config.Secret, toString test | none |
| 1.4 | dsp-api | complete | 3c0c6414b | PublicId, OidcSettings (Option layer, validation, no value echoed), OidcSettingsSpec | none |
| 1.5 | dsp-api | complete | d7acd7b0d | OidcError, OidcProvider trait, OidcProviderLive (Nimbus) + spec incl. local-HTTP-server tests for exchange/userinfo | none |
| 1-review-1a | dsp-api | complete | 9af4318f1 | fixup settings: https for IdP URLs, redirect URI https-or-localhost, prompt validated at startup | none |
| 1-review-1b | dsp-api | complete | b6a72950c | fixup provider: IllegalArgumentException -> idp_error/invalid_token, same-kid impostor key test, empty code test, simpler error helpers | none |
| 1-review-1c | dsp-api | complete | 9c4544345 | fixup config: drop the two application.conf comments | none |
| 1-review-2a | dsp-api | complete | 5e973848f | fixup settings: "absolute URL" message, http issuer test | none |
| 1-review-2b | dsp-api | complete | 6cb45cf5d | fixup provider tests: empty nonce and empty access token mappings | none |
| 1.6 | dsp-api | complete | — | just test-unit and just check green at 6cb45cf5d | none |

### Settled deferrals
- [settled] Phase 1: ARCH-MAP.md's webapi-security and webapi-app entries are stale for slice/security/oidc/** and OidcConfig (dune-reviewer); add the oidc package, OidcConfig and a boundary rule naming OidcSettings.from as its validator once Phase 2 wires the layers (`/dune:dune-map update`, a skill the executor does not run on its own). Also add `public_id` to the authentication CONTEXT.md vocabulary.
  settled: 2026-12-18, mapped in 694932578 (ARCH-MAP.md, identity-access CONTEXT.md public_id) and b3fa4d7a9 (frontend/ARCH-MAP.md)

## Phase 2

### Chunk queue
| id  | repo    | files | depends_on | checkboxes | acceptance | context | replaces |
|-----|---------|-------|------------|------------|------------|---------|----------|
| 2.1 | dsp-api | slice/security/Authenticator.scala, AuthenticatorLiveSpec, the 4 test files with an anonymous Authenticator | - | P2 cb 1-2 | issueToken mints a token for an active user; UserNotFound/UserNotActive otherwise; every test Authenticator compiles | plan Phase 2; Proposed Solution > Token issue | - |
| 2.2 | dsp-api | slice/security/oidc/{SingleUseStore,OidcLoginAttempts,OidcHandoffCodes}.scala + specs | - | P2 cb 3-4 | take once, concurrent take one winner, expiry via TestClock, capacity | plan Proposed Solution > Package (stores) | - |
| 2.3 | dsp-api | slice/security/oidc/OidcService.scala, oidc/api/*, ApiModule, Endpoints, LayersLive, OpenApiSpecGenerator, OidcSettingsSpec, specs, frontend/tools/openapi/openapi_files.bzl | 2.1, 2.2 | P2 cb 5-19 | flag-gated routes; callback outcomes; token exchange; 503 past capacity; openapi regenerated | plan Proposed Solution > Endpoints, Cookie | - |
| 2.4 | dsp-api | docs/04-publishing-deployment/configuration.md, docs/03-endpoints/api-v2/authentication.md | 2.3 | P2 cb 20-21 | docs describe flag, settings, env vars, local run, one-instance limit, the three routes | plan Phase 2 | - |
| 2.5 | dsp-api | (none) | 2.4 | P2 cb 22-23 | just check and just test-unit pass | - | - |

### Chunks
| id  | repo | status | commit(s) | summary | blocker |
|-----|------|--------|-----------|---------|---------|
| 2.1 | dsp-api | done | 50a4ba21c | Authenticator.issueToken (active user only) + stubs in the 4 test Authenticators; AuthenticatorLiveSpec covers active, inactive, unknown | - |
| 2.2 | dsp-api | done | e13f97813 | SingleUseStore (Ref + Clock, atomic take, capacity) with OidcLoginAttempts (10 min) and OidcHandoffCodes (60 s, SecureRandom base64url); OidcStoresSpec | - |
| 2.3 | dsp-api | done | ed101fc3f | OidcService (login, callback folding every cause into a redirect, redeem), oidc/api Endpoints/RestService/ServerEndpoints/ApiModule, wiring in ApiModule/Endpoints/LayersLive/OpenApiSpecGenerator, OidcEndpointsSpec over zio-http, flag-off OidcSettings test, openapi_files.bzl | - |
| 2.4 | dsp-api | done | 2d4cbafa7 | configuration.md: flag row, app.oidc table, validation rules, local run, one-instance limit; authentication.md: the three /oidc routes as a prototype | - |
| 2-review-1 | dsp-api | done | f9fbb98e6, f908e2e7c, ed6e36c06, d48adb59c | fix round 1: callback via catchAll/catchAllDefect with one settings unwrap; issueToken errors mapped explicitly; login provider failure logged and tested; OidcModule wires the OIDC layers once; cookie max-age from OidcLoginAttempts.Ttl, path from OidcEndpoints.Base, split cleared cookie; Cache-Control no-store on /oidc/token; store tests on SingleUseStore with TTL boundary and repeated concurrency; Secure-cookie test; docs: Secure, session cookie | - |
| 2-review-2 | dsp-api | done | 0b835f165, 9f5589c46 | fix round 2: callback uses .either; cleared cookie next to secure; docs: no-store on the token answer | - |

### Settled deferrals
- [settled] Phase 2: for the Phase 4 `/dune:dune-map` run: add a webapi-security boundary rule that only `OidcService` calls `Authenticator.issueToken` (a token-minting entry point without a credential check; dune-reviewer DUNE-001), and record that `slice/security/oidc/api` is HTTP-layer code (DUNE-005).
  settled: 2026-12-18, mapped in 694932578 (ARCH-MAP.md, identity-access CONTEXT.md public_id) and b3fa4d7a9 (frontend/ARCH-MAP.md)

## Phase 3

### Chunk queue
| id  | repo    | files | depends_on | checkboxes | acceptance | context | replaces |
|-----|---------|-------|------------|------------|------------|---------|----------|
| 3.1 | dsp-api | frontend/libs/vre/core/config/src/lib/app-config/{app-config.ts,dsp-feature-config.ts,app-config.service.ts,app-config.spec.ts,app-config.service.spec.ts,app-constants.ts} | - | flag schema; config specs; RouteConstants | flag optional default false, specs cover absent and set key; config Jest green | plan Phase 3 items 1,2,4 | - |
| 3.2 | dsp-api | frontend/libs/vre/3rd-party-services/api/src/{lib/services/oidc/edu-id-api.service.ts,index.ts} | - | EduIdApiService | wraps OIDCApiService.postOidcToken, exported; builds | plan dsp-app API bullet | - |
| 3.3 | dsp-api | frontend/libs/vre/core/session/src/lib/{auth.service.ts,auth.service.spec.ts} | 3.2 | seams navigateTo/reloadTo; completeEduIdSignIn$; its spec | spec per plan checkbox green | plan dsp-app Callback logic bullet | - |
| 3.4 | dsp-api | frontend/libs/vre/shared/app-common-to-move/src/lib/header/{user-menu/*,header-stories.helper.ts}; three *.breakpoints.stories.ts; global-page.component.stories.ts | 3.1,3.3 | AppConfigService stubs; menu item; user menu story | item only with flag on; stories compile | plan dsp-app Entry bullet | - |
| 3.5 | dsp-api | frontend/libs/vre/pages/user-settings/user/{BUILD.bazel,src/index.ts,src/lib/edu-id/edu-id-callback.component{.ts,.spec.ts,.stories.ts}} | 3.3 | Jest target; EduIdCallbackComponent; its spec; callback error story | spec per plan checkbox green | plan dsp-app Callback component bullet, Accessibility table | - |
| 3.6 | dsp-api | frontend/apps/dsp-app/src/app/{app.routes.ts,main/guard/allow-edu-id.guard{.ts,.spec.ts}}; frontend/apps/dsp-app/src/assets/i18n/{en,de,fr,it}.json | 3.1,3.5 | guard + spec; auth/callback route; i18n strings; parity check | guard spec green; parity none missing | plan dsp-app Flag guard bullet | - |
| 3.7 | dsp-api | - | 3.1-3.6 | just test; just ci | both green | brief gate_command | - |

### Chunks
| id  | repo | status | commit(s) | summary | blocker |
|-----|------|--------|-----------|---------|---------|
| 3.1 | dsp-api | done | 8ffd08687 | allowEduIdLogin zod default false through DspFeatureFlagsConfig; RouteConstants authCallback, eduId; service spec covers absent (false) and set (true), canary checked | - |
| 3.2 | dsp-api | done | e3575fc27 | EduIdApiService.exchangeCode(code) wraps OIDCApiService.postOidcToken (class name as generated), exported from the api barrel; no spec (no logic), covered through AuthService | - |
| 3.3 | dsp-api | done | 1175b4ecd | AuthService startEduIdSignIn/completeEduIdSignIn$/returnFromEduIdSignIn + navigateTo/reloadTo seams; return path must be an in-app path (else '/'); spec incl. no-sub and failed exchange; canary checked | - |
| 3.4 | dsp-api | done | 8f9caba6a | user-menu item (data-cy edu-id-login-button) in the login mat-menu after app-login-form, flag-gated, calls AuthService.startEduIdSignIn(); flag stubs in header helper, 3 breakpoint stories + global-page story; stories flag on/off (play opens menu, queries document.body) | - |
| 3.5 | dsp-api | done | f14c132da | EduIdCallbackComponent (OnPush, signals, inject): strips fragment via history.replaceState, code -> completeEduIdSignIn$, error -> translated message (known codes + exchange_failed + unknown; public_id param), none -> returnFromEduIdSignIn; focus h1 on failure; user lib Jest target; spec 10 tests (canary: fragment strip); unmapped_user story | - |
| 3.6 | dsp-api | done | 7215d5c2e | allowEduIdGuard (CanActivateFn, notFound UrlTree) + spec; auth/callback route among GlobalPageComponent children; i18n userMenu.eduIdLogin + eduId.callback.* in en/de/fr/it (English placeholder); parity check: none missing/extra | - |
| 3-review-1a | dsp-api | done | 51291bb2d | fixup api: EduIdApiService.loginUrl() from the generated client's basePath (dune DUNE-002: one owner of the /oidc contract) | - |
| 3-review-1b | dsp-api | done | f83ee8d02 | fixup session: return path checked by URL origin, not regex ('/<tab>/host' bypass; security); start on callback page stores '/' (angular); login URL via EduIdApiService | - |
| 3-review-1c | dsp-api | done | 9dce11543 | fixup user: exchange_failed only for HTTP 400, else server_error (angular); public_id shown only if [A-Za-z0-9]{1,64} (security) | - |
| 3.7 | dsp-api | done | - | `just ci` (includes `just test`) green at 9dce11543; a first run at 7215d5c2e had dsp-js and search-filters Jest TIMEOUTs under load, green on rerun; `just storybook-test` not run (not in ci; the new play() stories are built, not executed) | - |

### Settled deferrals
- [settled] Phase 3: for the Phase 4 `/dune:dune-map update` (dune DUNE-001): frontend/ARCH-MAP.md is stale for core/session (new `sessionStorage['eduIdReturnPath']`, single writer AuthService; the map says no sessionStorage is used), core/config (flag), 3rd-party-services/api (sixth export, EduIdApiService owns /oidc/login and /oidc/token), pages/user-settings/user (now has a Jest target; EduIdCallbackComponent is a sign-in page, off the library's purpose, DUNE-004), shared/app-common-to-move (AppConfigService in UserMenuComponent), dsp-app (allowEduIdGuard, auth/callback route).
  settled: 2026-12-18, mapped in 694932578 (ARCH-MAP.md, identity-access CONTEXT.md public_id) and b3fa4d7a9 (frontend/ARCH-MAP.md)

## Phase 4

### Chunk queue
| id  | repo    | files | depends_on | checkboxes | acceptance | context | replaces |
|-----|---------|-------|------------|------------|------------|---------|----------|
| 4.1 | dsp-api | slice/security/oidc/{OidcClaimsStore,OidcService,OidcModule}.scala, oidc/api/{OidcEndpoints,OidcRestService,OidcServerEndpoints}.scala, OidcEndpointsSpec.scala, frontend/tools/openapi/openapi_files.bzl, docs/03-endpoints/api-v2/authentication.md | - | P4 claims store, GET /oidc/claims, both unit-test items, openapi-generate, document GET /oidc/claims | claims stored per mapped user on success; 404 for others; 401 anonymous and cookie-only; no raw token in body; non-JWT access token stored as absent; just test-unit green | plan Proposed Solution > dsp-api (OidcClaimsStore, GET /oidc/claims) | - |
| 4.2 | dsp-api | frontend/libs/vre/3rd-party-services/api/src/lib/services/oidc/edu-id-api.service.ts | 4.1 | Add GET /oidc/claims to EduIdApiService | claims() maps 404 to null | plan Proposed Solution > dsp-app (API) | - |
| 4.3 | dsp-api | frontend/libs/vre/pages/user-settings/user/src/{index.ts,lib/edu-id/edu-id-claims.component*.ts,lib/user.component.ts}, apps/dsp-app/src/app/app.routes.ts, apps/dsp-app/src/assets/i18n/*.json | 4.2 | EduIdClaimsComponent, edu-id route, tab link, i18n strings, parity check, three stories | stories play green; frontend test + lint green | plan Proposed Solution > dsp-app (Claims tab), Accessibility table | - |
| 4.4 | dsp-api | ARCH-MAP.md, frontend/ARCH-MAP.md, docs/contexts/identity-access/CONTEXT.md | 4.1, 4.3 | both /dune:dune-map items | dune-map entries fresh; just check green | journal Deferrals naming dune-map | - |

### Chunks
| id  | repo | status | commit(s) | summary | blocker |
|-----|------|--------|-----------|---------|---------|
| 4.1 | dsp-api | done | a29c2b8ec | OidcClaimsStore (Ref[Map[UserIri, OidcClaims]]), filled after the handoff code is issued; GET /oidc/claims (authenticatedPolicyEndpoint, NotFoundException with a fixed message for 404, Cache-Control no-store); spec tests incl. cookie-only 401 and non-JWT access token; openapi_files.bzl gains oidc-claims-response.ts; docs paragraph | - |
| 4.2 | dsp-api | done | 886319432 | EduIdApiService.claims(): getOidcClaims, 404 -> null (api lib has no Jest target; covered only through the component stories' mocks) | - |
| 4.3 | dsp-api | done | e007a17ba | EduIdClaimsComponent (toSignal state: loading/empty/failed/loaded; h2 + aria-labelledby tables; non-string values as JSON in pre), my-profile/edu-id route with allowEduIdGuard, flag-gated tab link with ariaCurrentWhenActive, 10 i18n keys x4 (parity ok), 3 stories green in storybook-test; frontend lint + test green (search-filters timed out once under load, passed on rerun) | - |
| 4.4 | dsp-api | done | 694932578, b3fa4d7a9 | dune-map update: webapi-security (oidc package, issueToken boundary rule, OidcSettings.from sole validator, oidc/api HTTP layer, stores), webapi-app (OidcConfig), webapi-api (OidcApiModule, generator stubs); webapi-app + webapi-security re-fingerprinted (both fresh at base). webapi-api, build-toolchain, docs, frontend entries were already stale at base, left un-fingerprinted. frontend/ARCH-MAP.md entries updated (dsp-app, api, core/config, core/session, app-common-to-move, user); fingerprints not refreshed: all 35 mismatch, untouched ones too (recorded before the app moved into this repo) | - |
| 4-review-1a | dsp-api | done | 6da29703f | claims recorded before the handoff code is issued (scala-zio W); 404 NotFoundException built in OidcRestService, no shared exception value (simplicity, scala-zio W); OidcClaimsStore.make | - |
| 4-review-1b | dsp-api | done | 053ed75ac | role=status container rendered in every state, @let state (simplicity W, a11y W); th scope=row; ariaCurrentWhenActive on all three tabs (a11y W); story asserts number/boolean/object rendering (angular W) | - |
| 4-review-1c | dsp-api | done | 3cb07cb2f | frontend/ARCH-MAP.md: config-key citation instead of ops-deploy (reference), 404 mapping stated as untested (simplicity W, consistency S) | - |
| 4-review-1d | dsp-api | done | 086498652 | ARCH-MAP.md: claims route uses shared error outputs (consistency W), security/common edge names oidc/api (dune DUNE-002 W), Used-by dedupe, kit + store bound + spec coverage (dune S); webapi-security re-fingerprinted dc7a9ce94bff | - |
| 4-review-2 | dsp-api | done | edc692127, 4d1b6fa60 | round-1 re-review (consistency, simplicity, dune): ARCH-MAP.md edge rule and store bound stated as facts without refactor speculation (simplicity W); "(not scheduled)" dropped from frontend/ARCH-MAP.md | - |

## Phase 5

### Chunk queue
| id  | repo    | files | depends_on | checkboxes | acceptance | context | replaces |
|-----|---------|-------|------------|------------|------------|---------|----------|
| 5.1 | ops-deploy | roles/dsp-deploy/defaults/main.yml, roles/dsp-deploy/templates/docker-compose-svc.yml.j2, roles/dsp-deploy/templates/app/conf/config.json.j2, roles/dsp-deploy/tasks/main.yml, group_vars/README.md | — | Phase 5: all nine (defaults, compose env, app flag, assert, README, lint, render diff stage/prod/dev/rdu, flag-on render, JSON parse) | lint passes; flag-off renders byte-identical to origin/main for vre-stage-01, vre-prod-01, vre-dev-01, vre-rdu-02; flag-on dev render has the OIDC lines and allowEduIdLogin, assert passes; every config.json parses | plan Phase 5 + Proposed Solution / ops-deploy | — |

### Chunks
| id  | repo | status | commit(s) | summary | blocker |
|-----|------|--------|-----------|---------|---------|
| 5.1 | ops-deploy | done | 90f796e8 | defaults, flag-gated OIDC env lines and allowEduIdLogin (`+%}` keeps the trailing newline when off), assert (secret charset, mapping keys = PublicId pattern, values = rdfh.ch/users IRI), group_vars/README example; flag-off renders byte-identical for stage/prod/dev-01/rdu-02, flag-on dev render + 7 negative assert cases checked in scratch | — |
| 5-review-1 | ops-deploy | done | cc737996 | review round 1 (devops + security Warning, verified: a secret ending in \n passed `$`): assert patterns end in `\Z`; README example comments moved to prose, key quoted (simplicity Warning). Renders re-checked byte-identical, 9 negative cases fail as expected | — |
