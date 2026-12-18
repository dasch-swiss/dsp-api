---
title: "feat: Sign in with edu-ID against the Unibas QA IdP (prototype)"
type: feat
date: 2026-12-18
author: "Balduin Landolt"
status: implemented
repository: dasch-swiss/dsp-api
repositories:
  - name: dsp-api
    path: /Users/balduinlandolt/Documents/GitHub/dasch-swiss/dsp-api/.claude/worktrees/edu-id-prototype
  - name: ops-deploy
    path: /Users/balduinlandolt/Documents/GitHub/dasch-swiss/ops-deploy
linear: DEV-8626
linear_project: edu-id-login-q4-2026-28492b02d908
---

<!-- markdownlint-disable MD001 MD024 -->

# feat: Sign in with edu-ID against the Unibas QA IdP (prototype)

## Overview

dsp-api becomes an OpenID Connect relying party of the Unibas QA IdP (`idp-q`), through which people sign in
with their SWITCH edu-ID. A sign-in route and `/oidc/callback` run the authorization code flow, validate the ID
token, and end with a normal dsp-api token for an existing dsp-api user that a hand-written configuration maps to
the person's `public_id`. dsp-app gets a "Sign in with edu-ID" entry and a tab on the user page that shows the
claims the IdP sent, so we can see what ITS provides. Everything sits behind a feature flag that is off by
default; it is merged, not thrown away, and runs on localhost and on the dev servers.

Not in scope: creating dsp-api users on first sign-in, linking accounts by email, syncing memberships from
groups, user model or ontology changes, changes to Sipi, ingest, dsp-tools or the token format.

## Problem Statement / Motivation

The outcome "people use DSP with the edu-ID they already have" depends on dsp-api completing a login against the
Unibas IdP. So far only a throwaway script has done that (2026-11-10, scopes without profile or groups). ITS's
self-service portal for DaSCH roles reaches QA in January 2027 and roles set there appear in the tokens; by then
dsp-api must be able to sign someone in on a dev server, so that the roles, the group claim format and the
session behaviour can be tested with real data. The claims page answers open questions to ITS (claim names,
group identifier format, whether `public_id` is in the ID token) by inspection instead of by asking.

## Proposed Solution

The design follows the decisions in the edu-ID working notes (token exchange, dsp-api as confidential client,
no broker): dsp-api validates the IdP's ID token once, at the callback, and then mints its own HS256 token
exactly as the password login does. Downstream nothing changes: `Authenticator.issueToken` reuses `createToken`,
so `iss`, `aud` and `scope` are those of a password-login token.

### Flow

```text
dsp-app  --click-->  keep a random verifier in sessionStorage
                     GET  {api}/oidc/login?binding=<base64url(SHA-256(verifier))>
                     dsp-api: store the binding with the login attempt
                     <-- 302 to idp-q /authorize (code, PKCE S256, state, nonce, prompt=login)
                         Set-Cookie: DspOidcState=<state>; HttpOnly; SameSite=Lax; Path=/oidc; Max-Age=600
browser  --login at idp-q (edu-ID)-->
idp-q    --302-->    GET  {api}/oidc/callback?code&state
                     dsp-api: cookie == state; take login attempt (single use)
                              POST /access_token (client_secret_post, code_verifier)
                              validate ID token (RS256, JWKS, iss incl. :443, aud, exp, nonce)
                              GET /userinfo (sub must equal ID token sub)
                              public_id -> user IRI (config); issue dsp-api JWT
                              store claims for that user; put JWT and binding under a one-time code (60 s)
                     <-- 302 to {app-callback-url}#code=<one-time code>   (or #error=<code>)
                         clear DspOidcState; Cache-Control: no-store; Referrer-Policy: no-referrer
dsp-app  /auth/callback: strip fragment, POST {api}/oidc/token {code, verifier} -> {token}
                         (dsp-api: SHA-256 of the verifier must equal the binding; the code is spent either way),
                         log in with it exactly like the password login, reload to the page it came from
dsp-app  /my-profile/edu-id: GET {api}/oidc/claims -> claims of the last edu-ID sign-in of the current user
```

### dsp-api

- **Feature flag** `app.features.allow-edu-id-login` (env `ALLOW_EDU_ID_LOGIN`, default `false`). When off, the
  OIDC endpoints are not registered (the `SparqlPassthroughServerEndpoints` pattern), so they answer 404 and are
  absent from the spec dsp-api serves, and the OIDC settings are not validated. The OpenAPI generator turns the
  flag on through its overrides, so the generated client spec does contain the `/oidc` paths.
- **Configuration** `app.oidc` (case class `OidcConfig` in `AppConfig.scala`, plain fields, no validation in the
  `AppConfig.config` chain), static, no discovery at runtime: issuer (verbatim,
  `https://idp-q.unibas.ch:443/auth/oauth2/realms/root/realms/unibasel`), authorization, token, userinfo and JWKS
  endpoints, client ID (`7trddev-yljknbvakbhsfdgpbgfpjgbj`), scopes
  (`openid profile preferred_username public_id all_groups`), redirect URI (default
  `http://localhost:3333/oidc/callback`), app callback URL (default `http://localhost:4200/auth/callback`), and
  `prompt` (default `login`, so the IdP asks for credentials every time and testers can switch between
  `lanbal00` and `lanbal00-npu`; empty for no prompt parameter). The QA values are the defaults, so a local run
  needs only the flag, the secret and the mapping. Secret: `client-secret`, env
  `KNORA_WEBAPI_OIDC_CLIENT_SECRET`, typed `zio.Config.Secret` so that printing the config never shows it.
  Mapping: `user-mapping`, env `KNORA_WEBAPI_OIDC_USER_MAPPING`, kept as one raw JSON string
  `{"<public_id>": "<user IRI>"}`.
- **Validation in the OIDC layer, not in `AppConfig`** (as `TrustedServiceKeys` does it, ADR-0014): `OidcSettings` in
  `slice/security/oidc` parses and checks the configuration. Its layer is always built (`LayersLive` builds every
  layer) and provides `Option[OidcSettings]`: `None` with the flag off, without looking at the OIDC settings; with the
  flag on the parsed, validated settings. `OidcServerEndpoints` decides by `appConfig.features.allowEduIdLogin`, like
  `SparqlPassthroughServerEndpoints`, and never reads the option; `OidcService` and `OidcProviderLive` take
  `Option[OidcSettings]` and fail with `ServerError` on `None`. A blank secret, scopes without `openid`, a `prompt`
  that `Prompt.parse` rejects, an IdP URL that is not https, a redirect URI that is neither https nor on localhost, a
  non-absolute URL, an app callback URL that is neither https nor `http://localhost`, a mapping key outside
  `[A-Za-z0-9]{1,64}` or a mapping value that `UserIri.from` rejects fails startup; messages never contain the secret.
  The OpenAPI generator stubs the OIDC layers, so it builds with the blank default secret.
- **Package** `slice/security/oidc/` (so the security reviewer binding in `eng.yaml` covers it), with:
    - `OidcSettings`: the validated configuration; `PublicId` value type (`StringValueCompanion`,
      `docs/development/value-types.md`) for the mapping keys and the callback.
    - `OidcProvider` (trait) and `OidcProviderLive`: builds the authorization URL, exchanges the code, validates
      the ID token, decodes the access token, fetches userinfo. Implemented with Nimbus `oauth2-oidc-sdk`
      (see Technical Considerations for the calls and timeouts); every call runs in `ZIO.attemptBlocking`. Nimbus
      exceptions map to `OidcError`; no `Throwable` stays in the error channel. The access token is decoded for
      display only, not verified: it comes straight from the token endpoint over TLS and dsp-api uses it for
      nothing else.
    - `OidcError`: enum with a `code` (`IdpError`, `InvalidState`, `InvalidToken`, `UnmappedUser(publicId)`,
      `InactiveUser`, `ServerError`). Provider and service return `IO[OidcError, A]`.
    - `OidcLoginAttempts`: `state -> (nonce, code verifier, binding)`, TTL 10 min, bounded capacity.
    - `OidcHandoffCodes`: `one-time code -> (dsp-api JWT, binding)`, TTL 60 s.
    - `SignInBinding`: value type for the binding, exactly 43 base64url characters (an unpadded SHA-256); it
      matches a verifier when the base64url SHA-256 of the verifier equals it (`MessageDigest.isEqual`).
    - `OidcClaimsStore`: `user IRI -> last claims` (ID token claims, access token claims or a note that it is not
      a JWT, userinfo, time received). At most one entry per mapped user, so bounded by the mapping. Lost on
      restart; claims stay after logout; the endpoint is authenticated.
    - The login-attempt and handoff-code stores are each a `Ref[Map[K, (V, expiresAt)]]` with time from ZIO
      `Clock`; taking an entry is a single `Ref.modify` that removes and returns it only if it has not expired, so a
      code or a state can be used once even under concurrent requests. Putting an entry prunes expired ones first,
      then checks capacity. zio-cache is not used: it has no atomic take. The claims store is a plain `Ref[Map]`.
    - `OidcService`: the flow logic, independent of HTTP; split into methods of under 50 lines.
    - `api/OidcEndpoints`, `api/OidcServerEndpoints` and an `OidcApiModule` (like `FairApiModule`), composed in
      `ApiModule`, listed in `Endpoints`, with the OIDC layers in `ApiModule.Dependencies`, `LayersLive.scala` and
      `OpenApiSpecGenerator` (stub layers, flag override).
    - Services are `final class` with `ZLayer.derive`; only `OidcProvider` is a trait, as the test seam.
- **Token issue:** `Authenticator.issueToken(userIri: UserIri): IO[AuthenticatorError, (User, Jwt)]`, in the trait
  and `AuthenticatorLive`, reusing `getUserByIri` (which checks that the user is active) and the private
  `createToken`. Password flows are not touched. A mapped user that no longer exists or is inactive ends in
  `inactive_user`.
- **Endpoints** (ADR-0013: each from a `BaseEndpoints` policy factory, method first, description contains the
  policy's `requirement`, constant `.example` values):
    - `GET /oidc/login`, `publicPolicyEndpoint(errorOut, reason)` with the reason "anonymous by nature: starts a
      sign-in": requires the query parameter `binding` (400 when it is missing or malformed), 302 to the IdP, sets
      the state cookie. Past the login-attempt capacity it answers 503 with a fixed
      body.
    - `GET /oidc/callback`, public policy, own error output. Every input (`code`, `state`, `error`,
      `error_description`, the cookie) is optional, so a missing parameter reaches the server logic instead of a
      tapir 400. Order of checks: cookie present and equal to `state` (`MessageDigest.isEqual`), login attempt
      found and taken (removed on every outcome, also on an IdP error); only then the IdP `error` parameter, then
      the code. A missing or expired attempt is `invalid_state`. Every outcome other than success redirects to the
      app callback URL with `#error=<code>`, where `<code>` is one of `idp_error`, `invalid_state`,
      `invalid_token`, `unmapped_user`, `inactive_user`, `server_error`. `unmapped_user` also carries
      `&public_id=<value>` so a tester sees which value to map; values outside `[A-Za-z0-9]{1,64}` are
      `invalid_token`. The server logic folds every cause, defects included, into one of these redirects
      (`foldCauseZIO`; interruption is not swallowed), so the cookie is cleared and `Cache-Control: no-store` and
      `Referrer-Policy: no-referrer` are set on every path. IdP error descriptions, tokens and codes are logged at
      most as the error code, never returned.
    - `POST /oidc/token`, public policy, own error output: body `{ "code": "...", "verifier": "..." }`, returns
      `{ "token": "..." }` (same shape as `TokenResponse` of `POST /v2/authentication`); 400 with a fixed body on an
      unknown, used or expired code, and the same 400 on a missing or wrong verifier. The first attempt takes the
      code out of the store, whatever the verifier.
    - `GET /oidc/claims`, `authenticatedPolicyEndpoint(reason)`: the stored claims of the requesting user; 404
      with a fixed body when there are none.
    - The new error variants are declared per endpoint; none is added to the shared `BaseEndpoints.errorOutputs`,
      whose variants echo exception messages.
- **Cookie** `DspOidcState`: `HttpOnly`, `SameSite=Lax` (the return from the IdP is a cross-site top-level GET;
  `Strict` would drop it), `Path=/oidc`, `Max-Age=600`, `Secure` when the redirect URI is https. The login-attempt
  store is the authority on expiry. One cookie per browser: starting a second sign-in in another tab makes the
  first one end in `invalid_state` (the app's message says to start again). The cookie authenticates nobody; only
  `GET /oidc/callback` reads it, and no endpoint accepts it or any cookie as a credential (`BaseEndpoints` CSRF
  invariant).

### dsp-app (`frontend/`)

- **Flag** `featureFlags.allowEduIdLogin` (zod: optional, default `false`), carried through `DspFeatureFlagsConfig`
  and `AppConfigService`. The `config.*.json` files stay unchanged: the default covers them.
- **Entry:** in the user menu's login `mat-menu`, after `app-login-form`, a `mat-stroked-button` "Sign in with edu-ID",
  shown only with the flag on. It stores the current path in `sessionStorage`, creates a verifier (32 bytes from
  `crypto.getRandomValues`, base64url) that it keeps in `sessionStorage`, and navigates to
  `{apiUrl}/oidc/login?binding=<base64url(SHA-256(verifier))>` through a new seam `AuthService.navigateTo(url)`.
- **Callback logic** in `AuthService` (`core/session`, which has a Jest target): `completeEduIdSignIn$(code)`
  posts the code and the stored verifier to `/oidc/token` (no verifier in `sessionStorage`: it fails without a
  request; the verifier is removed once read), takes `sub` from `AccessTokenService.decodeAccessToken`, runs
  `afterSuccessfulLogin$(jwt, sub, 'iri')` and then `reloadTo(storedPath ?? '/')`, a new seam like `reloadPage`.
  The stored path is removed from `sessionStorage` once read.
- **Callback component** `EduIdCallbackComponent` in `libs/vre/pages/user-settings/user/src/lib/edu-id/`, route
  `RouteConstants.authCallback = 'auth/callback'` among the empty-path `GlobalPageComponent` children, guarded by
  the flag. It removes the fragment with `history.replaceState` first; with `code` it calls
  `completeEduIdSignIn$`; with `error` it shows a translated message, for `unmapped_user` with the `public_id` (as
  text); with no fragment (a reload, the back button) it calls `reloadTo` with the stored path or `/` without a
  message.
- **Existing session:** an edu-ID sign-in replaces whatever session the app has, as a second password login does
  today; the earlier token is not invalidated. Logging out ends only the dsp-api session, not the one at the IdP;
  with `prompt=login` the next sign-in still asks for credentials. Boot-time auto-login is unchanged: the token has
  the format of a password-login token, and its `checkCredentials` call (`GET /v2/authentication`) sets the session
  cookie that Sipi reads, which `/oidc/token` does not set.
- **Claims tab** `RouteConstants.eduId = 'edu-id'` under `my-profile`, flag-guarded, with a tab link shown only
  with the flag on. `EduIdClaimsComponent` (same folder) fetches `/oidc/claims` and shows three sections (ID token,
  access token, userinfo), each an `h2` and a two-column table of claim and value; arrays and objects as formatted
  JSON. A 404 shows "No edu-ID sign-in recorded since the server last started".
- **Flag guard** `allowEduIdGuard`, a `CanActivateFn` in `apps/dsp-app/src/app/main/guard/allow-edu-id.guard.ts`
  returning `true` or `createUrlTree([RouteConstants.notFound])` (pattern: `sys-admin.guard.ts`), on both routes.
- **API:** the generated service for the new tag `OIDC` (file `api/oidc-api.service.ts`, class name as
  generated) is wrapped in `EduIdApiService` at
  `libs/vre/3rd-party-services/api/src/lib/services/oidc/edu-id-api.service.ts` (the `LegalInfoApiService`
  pattern), exported from `src/index.ts`. The auth interceptor adds the bearer token to `/oidc/claims`, because the
  generated `BASE_PATH` is `apiUrl`. CORS: dsp-api reflects the origin with credentials (`DspApiServer.scala`), so
  the cross-origin calls need no change.
- New components use `inject()`, OnPush and `takeUntilDestroyed`; `data-cy` on `edu-id-login-button`,
  `edu-id-callback-error`, `edu-id-claims-table`, `edu-id-claims-empty`. i18n keys:
  `pages.userSettings.userMenu.eduIdLogin`, `pages.userSettings.navigation.eduId`,
  `pages.userSettings.eduId.callback.*`, `pages.userSettings.eduId.claims.*`.

### ops-deploy

- Role defaults: `DSP_ALLOW_EDU_ID_LOGIN: false`, `DSP_API_OIDC_CLIENT_SECRET: ""`,
  `DSP_API_OIDC_USER_MAPPING: {}`.
- `docker-compose-svc.yml.j2`, only when `DSP_ALLOW_EDU_ID_LOGIN | bool`: `ALLOW_EDU_ID_LOGIN=true`,
  `KNORA_WEBAPI_OIDC_CLIENT_SECRET`, `KNORA_WEBAPI_OIDC_USER_MAPPING` (`to_json`),
  `KNORA_WEBAPI_OIDC_REDIRECT_URI={{ DSP_API_PROTOCOL }}://{{ DSP_API_HOST }}/oidc/callback`,
  `KNORA_WEBAPI_OIDC_APP_CALLBACK_URL=https://{{ DSP_APP_HOST }}/auth/callback`.
- `app/conf/config.json.j2`: `, "allowEduIdLogin": true` (leading comma inside the `{% if %}`, since the current
  single key has no trailing comma) only with the flag on. Rendering both conditionally keeps the
  stage and prod output byte-identical; an older app would only strip the unknown key.
- `tasks/main.yml`: an `ansible.builtin.assert` (`quiet: true`, `fail_msg` that does not show the secret) next to
  the trusted-keys check, `when: DSP_ALLOW_EDU_ID_LOGIN | bool`: the secret is non-empty and matches
  `^[A-Za-z0-9._~-]+$` (env lines are single-quoted and `$` is interpolated by docker), the mapping is non-empty and
  every value starts with `http://rdfh.ch/users/`.
- The compose render tasks keep `diff: false` (they already render the JWT and DB secrets); no `no_log`, which
  would hide render errors of all compose files.
- The secret and the mapping go into `group_vars/dsp_dev.yml`, since all dev servers share the one QA client; they
  stay unused while the flag is off. The flag goes into each host's own host vars, starting with
  `host_vars/vre-dev-02.yml`, so `vre-dev-01`, which deploys on every dsp-api merge, stays off. That is H1.

## Alternative Approaches Considered

- **Hand the dsp-api token to the app in the URL fragment** (cheapest: no `/oidc/token` endpoint, no code
  store). Rejected: the token is valid for 30 days and also opens Sipi and ingest; in the URL it reaches browser
  history (and history sync) and is readable by any script on the callback page before it is removed, including
  the Faro instrumentation the app loads. A one-time code that expires after 60 s leaks nothing usable. The same
  code exchange is what dsp-cli's loopback login will need later.
- **A `return_to` parameter on `/oidc/login`** instead of a fixed app callback URL per deployment. Rejected:
  it needs an allowlist to avoid an open redirect, and the app can remember its own page in `sessionStorage`.
- **Do the token, userinfo and JWKS calls with the sttp backend** (`TracingHttpClient`) and use Nimbus only to
  build and parse. More glue code for tracing and non-blocking IO on a route used a few times a day by testers.
  Can be swapped in later behind `OidcProvider`.
- **`nimbus-jose-jwt` only, or hand-rolled RS256 like `EdDsaJwt`.** Rejected: PKCE, state, nonce, the token
  request, ID token claim checks and JWKS rotation would all be hand-written security code; `oauth2-oidc-sdk`
  covers the whole flow and is the reference implementation.
- **OIDC discovery at startup** instead of static endpoints. Rejected for now: one more network dependency at
  startup, and the discovery-based helpers derive and compare the issuer, which is where the `:443` breaks.
- **Persist the claims** (triplestore) instead of memory. Not needed to look at them; needs model changes that
  are out of scope.

## Technical Considerations

- **Nimbus calls.** `AuthenticationRequest.Builder(ResponseType.CODE, scope, clientID, redirectURI)
  .endpointURI(..).state(..).nonce(..).codeChallenge(verifier, CodeChallengeMethod.S256)`, plus
  `.prompt(Prompt.parse(prompt))` when `prompt` is set. Token and userinfo requests:
  `toHTTPRequest()`, then `setConnectTimeout(5000)`, `setReadTimeout(5000)`, `setFollowRedirects(false)`, `send()`.
  ID token: `IDTokenValidator(issuer, clientID, JWSVerificationKeySelector(RS256, jwkSource), null)`; the JWK source
  from `JWKSourceBuilder.create(jwksUrl, new DefaultResourceRetriever(5000, 5000, 512000))` (cached, refreshes on an
  unknown `kid`, rate-limited; a `KeySourceException` maps to `server_error`). State, nonce and verifier are
  Nimbus `State`, `Nonce`, `CodeVerifier` (SecureRandom); handoff codes are 32 bytes from
  `java.security.SecureRandom`, base64url. Never `zio.Random`.
- **Issuer with `:443`.** `IDTokenClaimsVerifier` compares the expected issuer with `iss`; we configure it verbatim
  and never derive it from a URL. A unit test pins it.
- **Dependencies.** `com.nimbusds:oauth2-oidc-sdk` 11.39.1 and `com.nimbusds:nimbus-jose-jwt` 10.11.1 (Apache 2.0,
  Java 11+, both on Maven Central), declared in `MODULE.bazel`, re-pinned with `bazel run @unpinned_maven//:pin`,
  `MODULE.bazel` and `maven_install.json` committed together (`docs/05-internals/development/third-party.md`).
  `json-smart`, `accessors-smart` and `asm` were already pinned (the re-pin moved json-smart and accessors-smart
  from 2.6.0 to 2.6.1) (`version_conflict_policy = "pinned"`); the pin run
  shows whether the SDK accepts those versions and whether the declared `nimbus-jose-jwt` matches what it needs.
- **Login CSRF (fixed).** Without a binding, an attacker could sign in, send their own `/auth/callback#code=...`
  link to a victim, and the victim's browser would redeem it and be signed in as the attacker. The handoff code is
  now bound to the browser that started the sign-in: a PKCE-style verifier the app keeps in `sessionStorage`,
  whose SHA-256 the API stores with the login attempt and the handoff code and checks on `POST /oidc/token`.
- **Security.** PKCE S256 and nonce fresh per attempt; redirect URI byte-identical in the authorization and token
  requests; login attempts and handoff codes single use; no code, token or secret in logs or responses; error
  codes are a closed set. `/oidc/login` is anonymous: the bounded login-attempt store keeps memory bounded, and
  anyone can fill it for 10 minutes so that `/oidc/login` answers 503; accepted for a prototype behind a flag on
  dev servers.
- **Multiple instances.** The stores are per process. Every dsp-api deployment runs one API instance; a second
  instance behind a load balancer would break the flow. Stated in the docs.
- **Token lifetime.** The issued token has the normal dsp-api lifetime (`jwt.expiration`); a shorter one for
  edu-ID users is a later decision.
- **Observability.** No new spans: the tapir server span covers each request; the callback logs its outcome code
  at INFO without personal data.
- **OpenAPI.** The new tag adds `api/oidc-api.service.ts` to `frontend/tools/openapi/openapi_files.bzl`, so
  `just -f frontend/justfile openapi-generate` changes it. Response fields with defaults are optional.
- **Policy tests.** `EndpointPolicyE2ESpec` runs with the flag off and does not see the `/oidc` routes; the
  policy unit checks (declared policy, non-blank reason, description contains the requirement) cover them.
- **Local run.** dsp-api serves plain http locally, so only `http://localhost:3333/oidc/callback` works (reported
  allowed by ITS on 2026-12-04, not yet seen working). Use `localhost`, never `127.0.0.1`, for both the API and
  the app.
- **Code rules for the implementer.** No code comments, or only minimal ones: a business rule the code implies
  gets a test case instead of a comment. Imports instead of fully qualified names. ASCII only.

**Design context:** no Claude Design pass. The claims tab is a flag-gated diagnostic view for testers, built from
the components the user page already uses; the sign-in entry is one more item in the existing menu. Revisit when
the real login UI is designed.

### Accessibility

| Control or view | Design-system component | Keyboard path | Name / role / state | State choice | Announcements |
| --- | --- | --- | --- | --- | --- |
| "Sign in with edu-ID" | `mat-stroked-button` in the login `mat-menu`, after `app-login-form` (a `mat-menu-item` would take focus on open and Tab would close the menu) | Opening the menu focuses Username as with the flag off; Tab from the form's submit button reaches it; Enter activates; Escape closes the menu | Button, name "Sign in with edu-ID" | Hidden with the flag off | None (full-page navigation) |
| Callback view | Section in `app-centered-layout`, `h1`, `app-progress-indicator` | On error, focus moves to the `h1` (`tabindex="-1"`, `.focus()`) | `h1` names the state (signing in / sign-in failed) | n/a | Permanently rendered `role="status"` container for "Signing in..."; error text in `role="alert"` |
| "edu-ID" tab | `mat-tab-link` in the existing `mat-tab-nav-bar` | As the other tabs | `[active]` bound to `routerLinkActive`, so the active tab has `aria-selected="true"` (a tab link drops `aria-current`) | Hidden with the flag off | None |
| Claims tables | `table` with `th scope="col"`, section heading `h2`, table named by `aria-labelledby` on the heading | Not interactive | Claim / value columns | n/a | Loading and "no sign-in recorded" text in a `role="status"` container |

Contrast: default theme of the user page; measure heading and table text on the rendered claims tab. Reflow: at
320 px and 400 % zoom long claim values wrap (`overflow-wrap: anywhere`), no horizontal scrolling of the page.

## Implementation Phases

#### Phase 1: OIDC client core in dsp-api

### dsp-api

- [x] Add `oauth2-oidc-sdk` and `nimbus-jose-jwt` to `MODULE.bazel`, re-pin, add them to `modules/webapi/BUILD.bazel`
- [x] Add `app.features.allow-edu-id-login` (default `false`, env `ALLOW_EDU_ID_LOGIN`) to `application.conf` and
      the `Features` case class
- [x] Add the flag to the startup flag log (`AppConfig.logFeaturesEnabled`)
- [x] Add `app.oidc` to `application.conf` with the QA defaults and env overrides, and `OidcConfig` with the secret
      as `Config.Secret` to `AppConfig.scala`
- [x] Add `PublicId` and `OidcSettings` in `slice/security/oidc`, parsing and validating the settings and the
      mapping when the layer is built
- [x] Unit tests for `OidcSettings` with the flag on: a blank secret, a non-absolute URL, an `http` app callback
      URL on a host other
      than localhost, a malformed mapping, a mapping key outside the charset and an invalid user IRI each fail, and
      no error message contains the secret
- [x] Unit test: `AppConfig` and `OidcConfig` rendered with `toString` do not contain the secret
- [x] Unit test in `AppConfigSpec`: the flag defaults to off
- [x] Add `OidcError` and the `OidcProvider` trait in `slice/security/oidc`
- [x] Add `OidcProviderLive`: authorization URL (PKCE S256, state, nonce, prompt)
- [x] Add `OidcProviderLive`: code exchange with `client_secret_post` and the HTTP timeouts
- [x] Add `OidcProviderLive`: ID token validation with the JWK source and its retriever timeouts
- [x] Add `OidcProviderLive`: userinfo with the `sub` check, and access token decoding
- [x] Unit test: an ID token signed with a test RSA key and `iss` equal to the configured `:443` issuer validates;
      the same token with the issuer without `:443` fails
- [x] Unit tests: a wrong `aud`, an expired token, a wrong nonce and an unknown signing key each fail with
      `InvalidToken`
- [x] Unit test: the authorization URL carries `code_challenge_method=S256`, the exact configured redirect URI, the
      configured scopes, state, nonce and `prompt=login`; with an empty `prompt` it carries no prompt parameter
- [x] Run `just test-unit`; it passes
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 2: Sign-in routes in dsp-api

### dsp-api

- [x] Add `issueToken` to the `Authenticator` trait and `AuthenticatorLive`
- [x] Add `issueToken` to every anonymous `Authenticator` in tests (`ValueTypeSchemaSpec`, `SearchEndpointsSpec`,
      `OntologyMappingEndpointsSpec`, and both `stubAuthenticator` and `authenticatorAnswering` in
      `SparqlPassthroughTestEnv`); `grep -rn 'new Authenticator'` finds none without it
- [x] Add `OidcLoginAttempts` and `OidcHandoffCodes` as `Ref`-based expiring single-use stores with time from `Clock`
- [x] Unit tests for the two stores: an entry is taken once; two concurrent takes of the same key yield exactly one
      winner; an expired entry is not returned (`TestClock`); past capacity a put fails
- [x] Add `OidcService` with the login and callback flow
- [x] Add `OidcEndpoints` with `GET /oidc/login`, `GET /oidc/callback` (all inputs optional) and `POST /oidc/token`,
      each with its policy factory, reason and own error output
- [x] Add `OidcServerEndpoints` returning no endpoints with the flag off
- [x] Add `OidcApiModule`, compose it in `ApiModule` and list it in `Endpoints`
- [x] Add the OIDC layers to `ApiModule.Dependencies` and `LayersLive.scala`
- [x] In `OpenApiSpecGenerator` add `app.features.allow-edu-id-login -> true` to `overrides`,
      `ZLayer.succeed(Option.empty[OidcSettings])` (`stubLayer` cannot stub the abstract `Option`), and
      `stubLayer` entries for `OidcService`, `OidcProvider` and `OidcClaimsStore`
- [x] Unit test: with the flag off the OIDC server endpoint list is empty; with it on it holds the routes
- [x] Unit test: with the flag off the `OidcSettings` layer builds with a blank secret and a malformed mapping and
      provides `None`
- [x] Unit test: each OIDC endpoint declares a policy with a non-blank reason and its description contains the
      policy's requirement
- [x] Unit test: a successful callback yields a one-time code that `POST /oidc/token` exchanges once for a dsp-api
      token whose `sub` is the mapped user IRI; a second exchange and an unknown code answer 400 with the fixed body
- [x] Unit tests for callback failures, part 1: missing cookie, state mismatch, a reused state, an expired attempt,
      an IdP `error` with a valid state (the attempt is consumed), an IdP `error` without a cookie
      (`invalid_state`), a request without any query parameters
- [x] Unit tests for callback failures, part 2: an invalid ID token, an unmapped `public_id` (the redirect carries
      it), a `public_id` outside the charset, a mapped user that does not exist, an inactive mapped user
- [x] Unit test: every callback outcome in the two failure tests and the success test clears the cookie, sets
      `Cache-Control: no-store` and `Referrer-Policy: no-referrer`, and no redirect contains IdP text or a token
- [x] Unit test: a defect in the provider (an unexpected exception) still ends in a redirect with `server_error`
      and the cookie cleared
- [x] Unit test: the mapping key is the ID token's `public_id`, and the userinfo `public_id` when the ID token has
      none; with neither the callback ends in `invalid_token`
- [x] Unit test: past the login-attempt capacity `/oidc/login` answers 503
- [x] Run `just -f frontend/justfile openapi-generate`; commit the regenerated `frontend/tools/openapi/openapi_files.bzl`
- [x] Document the flag, the `app.oidc` settings and env vars, the local run and the one-instance limit in
      `docs/04-publishing-deployment/configuration.md`
- [x] Document `GET /oidc/login`, `GET /oidc/callback` and `POST /oidc/token` in
      `docs/03-endpoints/api-v2/authentication.md` as a prototype behind the flag
- [x] Run `just check`; it passes
- [x] Run `just test-unit`; it passes
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 3: Sign in with edu-ID in dsp-app

### dsp-api

- [x] Add `allowEduIdLogin` (optional, default `false`) to the `FeatureFlags` zod schema, `DspFeatureFlagsConfig`
      and `AppConfigService`
- [x] Update `app-config.service.spec.ts` for the new key; `app-config.spec.ts` keeps no edu-ID test, as its
      sample config does not parse (see the journal's Deviations)
- [x] Add `dspFeatureFlagsConfig: { allowEraseProjects: false, allowEduIdLogin: false }` to the `AppConfigService`
      stubs in `header-stories.helper.ts` and the three `*.breakpoints.stories.ts` files that stub it
      (and `global-page.component.stories.ts`, which renders the header too)
- [x] Add `RouteConstants.authCallback` and `RouteConstants.eduId`
- [x] Add `allowEduIdGuard` with its spec (flag on: activates; flag off: redirects to not-found)
- [x] Add `EduIdApiService` wrapping the generated `OIDC` service for `POST /oidc/token`, exported from the api
      lib
- [x] Add the seams `AuthService.navigateTo(url)` and `AuthService.reloadTo(path)`
- [x] Add `AuthService.completeEduIdSignIn$(code)`
- [x] Jest spec for `completeEduIdSignIn$`: one `POST /oidc/token`, `afterSuccessfulLogin$` with the token's `sub`,
      `reloadTo` with the stored path; without a stored path `reloadTo('/')`; the stored path is cleared
- [x] Add the "Sign in with edu-ID" button to the login menu, shown only with the flag on
- [x] Give `libs/vre/pages/user-settings/user/BUILD.bazel` a Jest target (`test_srcs = glob(TEST_SRCS)` and test
      deps)
- [x] Add `EduIdCallbackComponent` and export it
- [x] Add the `auth/callback` route with `allowEduIdGuard`
- [x] Jest spec for `EduIdCallbackComponent`: a `code` fragment calls `completeEduIdSignIn$`; an `error` fragment
      shows the message (with `public_id` for `unmapped_user`) and calls no API; no fragment calls `reloadTo`
      without a message; the fragment is removed from the URL in every case
- [x] Add the new strings to `en.json`, `de.json`, `fr.json` and `it.json` (English text as placeholder)
- [x] Run the i18n parity check from `apps/dsp-app/src/assets/i18n/CLAUDE.md`; it passes
- [x] Story with `play()` for the user menu with the flag on (menu item present, opened by click, queried in
      `document.body`) and off (absent)
- [x] Story with `play()` for the callback error state
- [x] Run `nix develop .#frontend --command just -f frontend/justfile test`; it passes
- [x] Run `nix develop .#frontend --command just -f frontend/justfile ci`; it passes
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 4: edu-ID claims on the user page

### dsp-api

- [x] Add `OidcClaimsStore` and store the claims of each successful callback under the mapped user IRI (ID token
      claims, access token claims or "not a JWT", userinfo, time received); never the raw tokens or the code
- [x] Add `GET /oidc/claims` with `authenticatedPolicyEndpoint` and a fixed-body 404
- [x] Unit tests: after a successful callback the mapped user gets their claims and another user gets 404; an
      anonymous request is rejected; a request carrying only the `DspOidcState` cookie is rejected; the response
      contains no raw token string
- [x] Unit test: an access token that is not a JWT is stored as "not a JWT" and the callback still succeeds
- [x] Run `just -f frontend/justfile openapi-generate`; commit `frontend/tools/openapi/openapi_files.bzl` if it changed
- [x] Add `GET /oidc/claims` to `EduIdApiService`
- [x] Add `EduIdClaimsComponent` and export it
- [x] Add the `edu-id` child route under `my-profile` with `allowEduIdGuard`
- [x] Add the tab link, shown only with the flag on, marked active through `routerLinkActive`
- [x] Add the new strings to the four i18n files
- [x] Run the i18n parity check; it passes
- [x] Story with `play()` for the claims view with data
- [x] Story with `play()` for the claims view with an access token that is not a JWT
- [x] Story with `play()` for the claims view with no sign-in recorded
- [x] Document `GET /oidc/claims` next to the other `/oidc` endpoints
- [x] Run `/dune:dune-map` to register the `slice/security/oidc` component in `ARCH-MAP.md`
- [x] Run `/dune:dune-map` for `frontend/ARCH-MAP.md` (`user` now has tests and edu-ID components; `api`, `session`)
- [x] Run `just check`; it passes
- [x] Run `just test-unit`; it passes
- [x] Run `nix develop .#frontend --command just -f frontend/justfile ci`; it passes
- [x] Run `eng:test-browser` on the user menu, the callback view and the claims tab with the flag on and a stubbed
      API, keyboard only, at 320 px width; no defect reported
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

#### Phase 5: Deployment wiring for the dev servers

### ops-deploy

- [x] Add `DSP_ALLOW_EDU_ID_LOGIN: false`, `DSP_API_OIDC_CLIENT_SECRET: ""` and `DSP_API_OIDC_USER_MAPPING: {}` to
      `roles/dsp-deploy/defaults/main.yml`
- [x] Render the OIDC env lines in `roles/dsp-deploy/templates/docker-compose-svc.yml.j2` only with the flag on
- [x] Render `"allowEduIdLogin": true` in `roles/dsp-deploy/templates/app/conf/config.json.j2` only with the flag on
- [x] Add the `assert` for the secret and the mapping to `roles/dsp-deploy/tasks/main.yml`
- [x] Document the three variables in `group_vars/README.md`
- [x] Run `just lint dsp-deploy`; it adds no finding beyond `origin/main`'s (main fails it with 231 findings,
      mostly `var-naming` on the role's upper-case variables; the three new variables add three more of that kind)
- [x] In a scratch directory (not committed), render `docker-compose-svc.yml.j2` and `app/conf/config.json.j2` for
      `vre-stage-01`, `vre-prod-01`, `vre-dev-01` and one `dsp_rdu` host, on a worktree of `origin/main` and on the
      branch: `ansible-inventory -i inventory --host <host>` for the vars (vault values come out encrypted; replace
      them with `DUMMY`), role defaults first, the `dsp.yml` mappings (`DSP_DOMAIN`, `DSP_JWT_TOKEN`,
      `DSP_DB_PASSWORD`, `DSP_PROXY_NET`, `DSP_NFS_PATH`) and `DSP_VERSIONS` from `versions/RELEASE*.json`, then
      `ansible localhost -m ansible.builtin.template` via `uvx --from ansible-core`; every host renders identically
- [x] Render the same templates for `vre-dev-01` with the flag on and dummy values; the OIDC env lines and
      `allowEduIdLogin` appear, and the assert passes
- [x] Parse every rendered `config.json` (flag on and off) as JSON; it parses
- [x] Phase review: adversarial review of this phase's commits; verified findings fixed before the next phase starts

## Human Actions

| Id | Action | Who | When | Why not the agent |
| --- | --- | --- | --- | --- |
| H1 | Two draft ops-deploy PRs, prepared: dasch-swiss/ops-deploy#1530 puts the vaulted client secret and the mapping `dnwjuwhsif` (`lanbal00`) -> `http://rdfh.ch/users/tpjL1osFQo-0-NF6xRpoRg` (`balduinLandolt`, the same IRI on stage and the dev servers) into `group_vars/dsp_dev.yml` and `DSP_ALLOW_EDU_ID_LOGIN: true` into `host_vars/vre-dev-02.yml`; dasch-swiss/ops-deploy#1531 moves `versions/RELEASE-DEV-02.json` to a placeholder build, to be replaced by the first main build that contains this PR. Before merging #1531, confirm with Samuel that dev-02 can leave its November build. `lanbal00-npu` is added once idp-q accepts it | Balduin | after ship | The version exists only after this PR is merged; moving the shared dev-02 needs agreement |
| H2 | Merge this PR and dasch-swiss/ops-deploy#1529 (any order; `vre-dev-01` redeploys with the flag off), then #1530 and #1531, then run the Jenkins job "Deploy VRE Dev 02" with `CHECK_MODE` and `DIFF_MODE` first, then for real | Balduin | after ship | Merging and deploying are the owner's decision |
| H3 | Sign in on localhost (`ALLOW_EDU_ID_LOGIN=true`, secret and mapping as env vars) and on the dev server with `lanbal00` and `lanbal00-npu`; read the claims tab; check that images load after an edu-ID sign-in (Sipi cookie) | Balduin | after ship | Needs the test identities' passwords |
| H4 | Record what the tokens show (group claim name and format, `public_id` in the ID token, `all_groups` content, lifetimes) in `context/unibas-idp-integration.md` and settle questions 5, 6 and 9 there | Balduin | after ship | The working notes are Balduin's record; the findings come from H3 |
| H5 | Approve the new edu-ID snapshots in Pixeleye on the dsp-api PR (do not re-run the job afterwards) | Balduin | after ship | Visual approval is a person's call |

## Acceptance Criteria

- [ ] With the flag off, `/oidc/*` answers 404, the spec dsp-api serves lists no `/oidc` path, dsp-app shows neither
      the edu-ID menu item nor the tab nor the callback route, and dsp-api starts without any OIDC setting
- [ ] With the flag on and valid settings, signing in with a mapped edu-ID identity on idp-q ends logged in to
      dsp-app as the mapped user, with a dsp-api token that Sipi and ingest accept like a password-login token
- [ ] An unmapped identity ends on the app's callback page with a message that shows its `public_id`, not logged in
- [ ] The claims tab shows the ID token claims, the access token claims (or that it is not a JWT) and the userinfo
      of the last sign-in of the logged-in user, and nothing of other users
- [ ] No response, redirect or log line contains the client secret, an authorization code, an IdP token or a
      dsp-api token, except the `POST /oidc/token` response body
- [ ] The `:443` issuer test, the store concurrency test, the callback failure tests and the flag-off tests pass in
      `just test-unit`
- [ ] The edu-ID button, the callback view and the claims tab can be used with the keyboard only, status text
      is announced through a `role="status"` region and error text through `role="alert"`, and the claims tab
      reflows at 320 px
      (`eng:test-browser`)
- [ ] Rendered stage, prod, rdu and dev (flag off) configurations in ops-deploy are unchanged (Phase 5 render)

## Dependencies & Risks

- **Registered redirect URIs.** ITS reported `http://localhost:3333/oidc/callback` allowed (2026-12-04) and the
  dev hosts registered; only the https localhost URI has been seen to work, and dsp-api serves no TLS locally. If
  the http URI is rejected, H3 on localhost needs a local TLS proxy or moves to the dev server.
- **No `email` scope.** Not needed here; the mapping uses `public_id`.
- **`public_id` location.** On 2026-11-10 it was in the ID token; the service reads it there and falls back to
  userinfo. If neither carries it, the callback ends in `invalid_token` and H3 shows why.
- **Nimbus API details** come from the SDK's reference docs; the Phase 1 tests pin the behaviour that matters.
  The pin run may show a transitive version conflict (`json-smart`, `asm`); resolve it in `MODULE.bazel`.
- **Deploy order.** The ops-deploy change is inert until H1; H1 bumps `vre-dev-02` to a build with this PR.
- **dev-02 and dev-03** deploy only through Jenkins, without a webhook.

### Before prod

- Per-IP rate limiting of `/oidc/login` at Traefik: the attempt store answers 503 at capacity, so unauthenticated
  callers can block edu-ID sign-in for 10 minutes.
- de/fr/it translations for the edu-ID texts.
- Review what monitoring (traces, Faro/Sentry) records of `/oidc/callback` and `/auth/callback` URLs.

## Success Metrics

- H3 completes on localhost (or, if the http redirect URI is rejected, on the dev server only) and on one dev server
  for both test identities, ending logged in, with the claims tab filled.
- Each H3 sign-in takes no more than a few seconds after the IdP login (one token request, one userinfo request,
  a JWKS fetch on the first sign-in after start).
- The open questions 5 and 6 in the working notes are answered from the claims tab (H4).

## References

- Working notes: `context/unibas-idp-integration.md` in the document-creation repository (Decisions, Current QA
  setup, First login 2026-11-10)
- ADRs: `docs/adr/0013-authorization-policy-enforcement.md`, `docs/adr/0014-service-identity-for-exports.md`
- Password login and token: `modules/webapi/src/main/scala/org/knora/webapi/slice/security/Authenticator.scala`,
  `.../slice/infrastructure/JwtService.scala`,
  `.../slice/api/v2/authentication/AuthenticationEndpointsV2.scala`, `AuthenticationRestService.scala`
- Flag-gated endpoints: `.../slice/api/admin/SparqlPassthroughServerEndpoints.scala` and its spec
- Structured env config parsed in its own layer: `.../slice/security/TrustedServiceKeys.scala`
- Module with its own api package: `.../slice/fair/` (`FairApiModule`, `FairEndpoints`, `FairRestService`)
- OpenAPI generator overrides and stubs: `modules/webapi/src/openapi/scala/.../slice/api/OpenApiSpecGenerator.scala`
- App: `frontend/libs/vre/core/session/src/lib/auth.service.ts`, `auto-login.service.ts`, `access-token.service.ts`,
  `frontend/libs/vre/shared/app-common-to-move/src/lib/header/user-menu/`, `header-stories.helper.ts`,
  `frontend/libs/vre/pages/user-settings/user/src/lib/user.component.ts`, `frontend/apps/dsp-app/src/app/app.routes.ts`,
  `frontend/apps/dsp-app/src/app/main/guard/sys-admin.guard.ts`,
  `frontend/libs/vre/core/config/src/lib/app-config/app-config.ts`,
  `frontend/libs/vre/3rd-party-services/api/` (`LegalInfoApiService`), `frontend/libs/vre/ui/progress-indicator`
- ops-deploy: `roles/dsp-deploy/templates/docker-compose-svc.yml.j2`, `roles/dsp-deploy/templates/app/conf/config.json.j2`,
  `roles/dsp-deploy/defaults/main.yml`, `roles/dsp-deploy/tasks/main.yml`, `group_vars/dsp_dev.yml`,
  `host_vars/vre-dev-02.yml`, `dsp.yml`,
  `docs/learnings/best-practices/ansible-template-secret-hygiene.md`
- Learnings: `docs/learnings/runtime-errors/tapir-defect-skips-endpoint-interceptor-headers.md`; in dasch-specs
  `learnings/best-practices/shared-tapir-error-envelope-leaks-exception-messages.md`,
  `learnings/design-decisions/security-logic-authenticates-body-buffering-precedes-it.md`,
  `learnings/best-practices/prefer-openapi-client-over-httpclient.md`,
  `learnings/integration-issues/openapi-required-field-with-backend-default.md`
- Nimbus OAuth 2.0 / OIDC SDK: <https://connect2id.com/products/nimbus-oauth-openid-connect-sdk>
- OAuth 2.0 Security BCP: <https://www.rfc-editor.org/rfc/rfc9700>; PKCE: <https://www.rfc-editor.org/rfc/rfc7636>;
  OIDC Core: <https://openid.net/specs/openid-connect-core-1_0.html>
