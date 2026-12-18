---
plan: docs/specs/2026-12-18-edu-id-qa-prototype/01-feat-edu-id-qa-prototype-plan.md
target_repo: /Users/balduinlandolt/Documents/GitHub/dasch-swiss/dsp-api/.claude/worktrees/edu-id-prototype
base_commit: 2ecb3a496
branch: feat/edu-id-qa-prototype
started: 2026-12-18
problem: >
  People should sign in to DSP with the SWITCH edu-ID they already have, through the Unibas QA IdP (idp-q).
  Only a throwaway script has completed a login so far. dsp-api must become an OIDC relying party that validates
  the ID token and issues its own token for an existing, hand-mapped user, behind a feature flag that is off by
  default, so roles, group claims and session behaviour can be tested on dev servers once ITS's role portal
  reaches QA in January 2027.
status: complete
autonomy: decide
---

<!-- markdownlint-disable -->

# Execution Journal: 01-feat-edu-id-qa-prototype-plan

## Repos

| repo       | base_commit | branch                   | merge_strategy | status      | pr |
|------------|-------------|--------------------------|----------------|-------------|----|
| dsp-api    | 2ecb3a496   | feat/edu-id-qa-prototype | rebase         | in-progress | —  |
| ops-deploy | 267a192f    | bl/edu-id-login-dev      | squash         | in-progress | —  |

## Phases

| phase | status      | phase_base         | review_fix_rounds |
|-------|-------------|--------------------|-------------------|
| 1     | reviewed    | dsp-api@88ed14e8e  | 2                 |
| 2     | reviewed    | dsp-api@489274949  | 2                 |
| 3     | reviewed    | dsp-api@c5d6f83fc  | 1                 |
| 4     | reviewed    | dsp-api@d48949282  | 2                 |
| 5     | reviewed    | ops-deploy@267a192f | 1                |

## Archived phases

- Phase 1: 11 chunks, ids 1.1 to 1-review-2b, highest number 1.6, in 01-feat-edu-id-qa-prototype-plan-journal-archive.md
- Phase 2: 7 chunks, ids 2.1 to 2-review-2, highest number 2.5, in 01-feat-edu-id-qa-prototype-plan-journal-archive.md
- Phase 3: 10 chunks, ids 3.1 to 3-review-1c, highest number 3.7, in 01-feat-edu-id-qa-prototype-plan-journal-archive.md
- Phase 4: 9 chunks, ids 4.1 to 4-review-2, highest number 4.4, in 01-feat-edu-id-qa-prototype-plan-journal-archive.md
- Phase 5: 2 chunks, ids 5.1 to 5-review-1, highest number 5.1, in 01-feat-edu-id-qa-prototype-plan-journal-archive.md

## Chunk queue

| id  | repo    | files | depends_on | checkboxes | acceptance | context | replaces |
|-----|---------|-------|------------|------------|------------|---------|----------|

## Chunks

| id  | repo | status | commit(s) | summary | blocker |
|-----|------|--------|-----------|---------|---------|

### final review fix 1

| id  | repo | status | commit(s) | summary | blocker |
|-----|------|--------|-----------|---------|---------|
| F1.1 | dsp-api | done | 087fe68f9 | edu-ID entry in the login menu is a stroked button after the form, not a mat-menu-item; stories pin keyboard reach of username/password with the flag on and off | — |
| F1.2 | dsp-api | done | ee4721855 | callback failure in role=alert, progress in role=status; stories for in-progress and failed code exchange; Jest pins the roles | — |
| F1.3 | dsp-api | done | 994d1d17b | user-page tabs bind [active] to routerLinkActive (aria-selected) instead of the overwritten ariaCurrentWhenActive; UserComponent spec pins it | — |
| F1-review-1a | dsp-api | done | bc85f89db | review fix: Escape from the edu-ID button closes the login menu again (keydown stop let Escape through); story pins it | — |
| F1-review-1b | dsp-api | done | c1a9d7d8b | review fix: role=status paragraph stays rendered on every state, alert separate | — |
| F1-review-1c | dsp-api | done | 791048f59 | review fix: frontend/ARCH-MAP.md names user.component.spec.ts in the user library's Jest target | — |

## Deferrals

- Phase 1: the json-smart claim in the body of 05bd24e5d ("which the SDK requires") is unverified, and the plan's Technical Considerations sentence that json-smart, accessors-smart and asm are "already pinned" is untrue (no MODULE.bazel pin; asm there is scala_asm). Reword both at curation.
- Phase 2: scope (Warning): the one-time handoff code is a bare bearer value redeemable from any browser, so an attacker can complete a sign-in as themselves and lure a victim to `<app>/auth/callback#code=X`, logging the victim into the attacker's dsp-api account (login CSRF on the app leg; security-reviewer). Fix changes the protocol of `/oidc/login` and `/oidc/token` (an app-held verifier whose hash travels with the attempt and the code) and Phase 3's app code, so it is not made here; not listed among the plan's accepted risks. Decide at the final review: bind the code, or record the risk as accepted for a dev-only prototype.
- [settled] Phase 3: verify at the final review's browser check (accessibility-reviewer, not verifiable without a browser): with the flag on, the edu-ID button is the login `mat-menu`'s only `mat-menu-item`, so MatMenu likely focuses it on open instead of the panel, and Tab/Shift+Tab on a menu item closes the menu (`tabOut`), which may leave the login form unreachable by keyboard. If confirmed: focus the username field on open, or move the entry out of the menu-item key manager.
  settled: 2026-12-18, confirmed by the final browser check; entry moved out of the menu-item key manager in 087fe68f9

- Phase 4: scope (Warning): frontend/ARCH-MAP.md fingerprints are stale for all 35 components, untouched ones included (they were recorded before the app moved into this repository, so no recipe run here reproduces them); dune-reviewer DUNE-001 and consistency ask for a full `/dune:dune-map update`. Phase 4 updated the six entries the edu-ID work touches but left every fingerprint and the `date`: re-fingerprinting would mark 35 entries verified that were not re-explored. A full re-exploration of the frontend map is separate work (and its own PR, ideally on main).

## Deviations

- Phase 1: provisional: OidcSettings validation is stricter than the plan's list (plan: blank secret, non-absolute URL, app callback neither https nor http://localhost, mapping key/value): the issuer and the authorization, token, userinfo and JWKS URLs must be https, the redirect URI must be https unless its host is localhost, and the prompt must parse as an OpenID Connect prompt value. Reason: security and consistency review (client secret and JWK set over http; prompt typo failing only at first sign-in). Alternative: the plan's narrower list. Commits 9af4318f1, 5e973848f. The plan's "Proposed Solution > dsp-api" validation sentence and its Technical Considerations `new Prompt(Prompt.Type.LOGIN)` (code uses `Prompt.parse` of the configured value) no longer match the code.

- Phase 1: provisional: OidcSettings also rejects scopes without `openid` (the plan lists no such check); Nimbus's AuthenticationRequest refuses such scopes at request time, so the check moves that failure to startup. Alternative: no check, fail on the first sign-in. Commit 3c0c6414b.
- Phase 1: provisional: a blank `user-mapping` is read as an empty mapping (plan silent), as TrustedServiceKeys reads a blank key list; with the flag on and an empty mapping every sign-in ends in unmapped_user. Alternative: reject a blank or empty mapping at startup (ops-deploy's assert already requires a non-empty one). Commit 3c0c6414b.

- Phase 3: provisional: `app-config.spec.ts` gets no allowEduIdLogin test (plan: update it for the new key). Its "should parse valid config" sample lacks `ingestUrl` and `instrumentation.faro` and does not parse; the test passes only because it asserts `expect(() => ...).toBeTruthy()`, which never calls the function. The default and the set value are pinned in `app-config.service.spec.ts`, which parses complete configs. Alternative: complete that sample config (an unrelated test fix). Commit 8ffd08687.

- Phase 5: provisional: the plan's assert checks that every mapping value starts with `http://rdfh.ch/users/`; committed instead: the mapping is a dict, keys full-match dsp-api's PublicId pattern `^[A-Za-z0-9]{1,64}$`, values full-match `^http://rdfh[.]ch/users/[A-Za-z0-9_-]+$` (a prefix check would let `'` or `$` through into the single-quoted env line). Set aside: the prefix-only check (weaker), no key check (dsp-api then refuses to start after the stack is down). Commit ops-deploy 90f796e8.

- Phase 3: provisional: the plan's Accessibility table makes "Sign in with edu-ID" a `mat-menu-item` (`role="menuitem"`, arrow keys). Committed: a `mat-stroked-button` below the login form inside the login `mat-menu`, reached by Tab from the form's submit button; its Tab keydown is kept from the menu as the form's is. Reason: as the menu's only item MatMenu focused it on open and Tab closed the menu, so the form was unreachable by keyboard (final browser check, Critical). Set aside: keeping the menu item and focusing the username field on open (fights MatMenu's key manager; Tab from the item still closes the menu). Plan wording proposed: "`mat-stroked-button` after `app-login-form` in the login `mat-menu` | Tab from the form's submit button reaches it; Enter activates | button, name "Sign in with edu-ID"". Commit 087fe68f9.
- Phase 4: provisional: the plan's Accessibility table asks for `routerLinkActive` with `ariaCurrentWhenActive="page"` on the "edu-ID" tab. Committed: each user-page tab binds `[active]` to its `routerLinkActive`, so the active tab has `aria-selected="true"`; `ariaCurrentWhenActive` is dropped. Reason: with `[tabPanel]` set MatTabLink renders `role="tab"` and binds `aria-current` to null, overwriting the router's value, and with `[active]` unbound every tab had `aria-selected="false"`; `aria-selected` is the tab role's state, and the system page uses the same binding. Set aside: dropping `[tabPanel]` and `mat-tab-nav-panel` so the tabs become links with `aria-current="page"` (changes the semantics of the two existing tabs and diverges from the system page). Plan wording proposed: "`routerLinkActive` with `[active]` bound to it (`aria-selected` on the active tab)". Commit 994d1d17b.

## Side findings

- Phase 1: round-2 fix commits (5e973848f, 6cb45cf5d: an error message wording and three tests) were not re-reviewed: the 2-round cap was reached. Remaining review suggestions not acted on: OidcSettings now imports Nimbus Prompt for the startup check while OidcProviderLive parses the prompt again (dune); localhost check is case-sensitive (fails closed).

- Phase 1: review findings not acted on, with reasons: `Option[OidcSettings]` as a layer type (simplicity, dune, scala-zio) is the plan's stated design (OidcService/OidcProviderLive take it; OpenApiSpecGenerator stubs it in Phase 2) - a named wrapper or a flag-conditional provider layer is the alternative; AppConfigSpec's default-off and toString tests are plan checkboxes; overall per-call deadline and response size cap on token/userinfo calls, DefaultResourceRetriever redirect behaviour on the JWKS fetch, at_hash check, length caps on code/state (Phase 2 callback), toString of OidcSettings carrying the mapping, trimming the secret, reusing AppConfig.isAbsoluteHttpUrl, `null` JWEKeySelector argument, extra negative ID-token tests (alg=none, HS256, missing claims, JWKS fetch failure).

- Phase 1: OidcProvider's access-token method is named `unverifiedAccessTokenClaims` (plan: "decodes the access token") so the name, not a comment, says it is display-only; Phase 2 callers use that name.

- Phase 1: the re-pin moved net.minidev json-smart and accessors-smart 2.6.0 -> 2.6.1 (not in the explicit artifact list, so not pinned); commit 05bd24e5d body says the SDK requires it, unverified against the SDK pom.
- Phase 2: plan wording vs code (not owner-decided): `OpenApiSpecGenerator` stubs only `OidcService` and provides `Option.empty[OidcSettings]`; `OidcProvider` is no dependency of the API module and `OidcClaimsStore` arrives in Phase 4 (the plan checkbox names both). The callback does not declare `error_description` (tapir ignores unknown query parameters; never read). An `OidcRestService` holds the HTTP presentation (cookies, redirect string), per the repo's three-tier rule; the plan names no RestService. The OIDC layers are wired through a new `OidcModule` (dune-reviewer DUNE-002), not listed one by one in `LayersLive`.
- Phase 2: review suggestions not acted on: policy-metadata test kept (plan checkbox) though simplicity called it implementation-mirroring; `OidcLoginAttempts`/`OidcHandoffCodes` kept as named wrappers of `SingleUseStore`; the 500 error output of the callback is unreachable (UIO) but required by the factory; separate random cookie binder instead of cookie == state (cookie tossing from a sibling subdomain); success audit log of the user IRI (plan: outcome logged without personal data); repeated query parameters (`?state=a&state=b`) get tapir's 400 instead of a redirect; check that OTel span URL attributes do not export `/oidc/callback` query strings (code and state are single-use and consumed); the app must strip `#code=` at once (Phase 3); handoff store capacity 1000 can answer server_error after a burst; `OidcLoginError` and `OidcError` are two vocabularies (login start vs callback outcome); `issueToken` returns `(User, Jwt)` like `authenticate` though only the Jwt is used.
- Phase 2: round-2 fix commits (0b835f165, 9f5589c46) were not re-reviewed: the 2-round cap was reached. Round-1 re-review suggestions not acted on: rename OidcStoresSpec to SingleUseStoreSpec and split the combined handoff-code test, keep a capacity test through `OidcHandoffCodes.issue`; the API layer reads `OidcLoginAttempts.Ttl` (dune: give both lifetimes one owner); a test that the flag on with `None` settings cannot register routes; inline the `OidcModule` type aliases; `BadCredentials => ServerError` in `issueError` is unreachable. `just commit-lint` fails only on the `fixup!` commits (Phase 1 and 2) until they are autosquashed at curation.

- Phase 3: review findings not acted on, with reasons: `RouteConstants.eduId` unused until Phase 4's claims tab (plan checkbox; consistency, simplicity, dune, angular); de/fr/it carry the English text (plan: English placeholder; consistency, accessibility, angular, dune); `navigateTo` and `reloadTo` identical (plan names both seams); `returnFromEduIdSignIn` for the no-fragment case is the plan's design; EduIdApiService kept (api-lib convention); the one-time code is in `location.href` until the component strips it, so Faro/Rollbar instrumentation and the Router's URL state may see it (security W2, angular): accepted by the plan's design (60 s, single use, consumed at once); stripping it before Faro starts (bootstrap or APP_INITIALIZER) or scrubbing in Faro's beforeSend is the alternative if the owner wants it; flag gated at menu and route only, not in AuthService (dune DUNE-005); UserMenuComponent could take the flag as an input to avoid the story stub ripple (DUNE-006); the `role=status` message vs focused h1 announcement, a retry link and a document title on the callback page (accessibility suggestions); the stale return path left in sessionStorage after an abandoned flow (same-origin only); the user-menu `@if` body is not indented in the .html (lint passes; the repo's templates use this style); the menu item has no `mat-divider` above it.

- Phase 3: round-1 re-review (consistency, simplicity, dune) found no Critical or Warning. Suggestions not acted on: `EduIdApiService.loginUrl()` is untested (AuthService mocks it; a spec against a provided `BASE_PATH` would pin `<BASE_PATH>/oidc/login`, and the api lib has no Jest spec yet; row 3.2's "no logic" is out of date since 51291bb2d); the public_id pattern in EduIdCallbackComponent copies `PublicId.scala`'s with nothing tying them; the redundant `path ?` guard before `_sameOriginPath`; the history restore in the new `startEduIdSignIn` spec is not in `afterEach`; the `completeEduIdSignIn$` failure spec throws a plain `{ status: 400 }`.

- Phase 4: carry-over (1) of the brief, an `OidcClaimsStore` stub in `OpenApiSpecGenerator`, was not needed: `OidcClaimsStore` is a dependency of `OidcService` inside `OidcModule`, and the API layer reaches the claims only through `OidcService.claims`, which the generator already stubs. `openapi-generate` added `model/oidc-claims-response.ts` to `openapi_files.bzl` (a29c2b8ec). The access-token claims are `accessToken` absent in the JSON when the token is not a JWT; the generated model types the three claim objects as `object`.

- Phase 4: review suggestions not acted on: `Cache-Control: no-store` on the 401/404 of `/oidc/claims` (shared error outputs; no claim data in them; security); claims survive logout and user deactivation until restart (plan: "claims stay after logout"; a TTL or dropping on `invalidateToken` is the alternative; security); `OidcClaims` and `OidcClaimsResponse` are field-for-field identical (kept so `OidcService` holds no HTTP type; simplicity, scala-zio); the separate policy-metadata test for `/oidc/claims` (simplicity: implementation-mirroring; kept beside the existing public-policy test); splitting the first claims test; a test that a second sign-in overwrites and that `receivedAt` comes from the clock; a Jest spec for `EduIdClaimsComponent` and an `HttpTestingController` spec for the 404 mapping (api lib has no spec files; angular); typed story fixtures (`OidcClaimsResponse` needs an open-api dep in the user lib); `#e0e0e0` palette comment, `rem` spacing, `<time>` for the date, an aria-label on the user-page nav, MatTabLink `[active]` never set on any tab (existing, a11y); `role="alert"` for the failed load; the `SECTIONS` constant refactor of the component's mapping (simplicity).

- Phase 4: `just test` of the frontend timed out once in `//frontend/libs/vre/pages/search/search-filters:test` (75 s, under load); it passed alone in 15 s. Unrelated to this phase.

- Phase 4: round-1 re-review: consistency (Warning) notes that no test pins the claims-before-handoff ordering in `OidcService.complete` (nothing in the spec makes `OidcHandoffCodes.issue` fail). Not fixed: the property that matters, a successful sign-in has its claims recorded, is tested; with both steps `UIO` the order is not observable except through a full handoff store, where a test would pin "claims recorded for a sign-in that ended in server_error". Round 2 was the cap; round-2 fixes (map wording only) were not re-reviewed. Other re-review suggestions not acted on: the `getByRole('cell', { name: 'true' })` story query is fixture-dependent; the project and system tab bars lack `ariaCurrentWhenActive` (outside this phase).

- Phase 5: `just lint dsp-deploy` fails on origin/main (231 findings, mostly var-naming on the role's upper-case variables, plus fqcn/risky-file-permissions in inspect-stacks); no CI runs it. The new variables add 3 var-naming findings of the same kind. Not fixed: renaming the role's variables is out of scope.
- Phase 5: before H1, confirm that the shared Unibas QA client has all three dev redirect URIs registered (`https://api.dev.dasch.swiss/oidc/callback`, and those of dev-02 and dev-03); only `vre-dev-01`'s is known (devops-reviewer).
- Phase 5: run the assert once against the real `!vault` secret (`--check` on `vre-dev-01`) at H2; the renders here used dummy plaintext (consistency-reviewer).
- Phase 5: suggestion: an unquoted all-digit `public_id` key loads as an int, and `match` would then error instead of failing cleanly; the README example quotes the key. Optional `map('string')` before the key check (consistency-reviewer).
- Phase 5: suggestion: the compose files are written with the default mode, so the OIDC secret is as readable as the JWT and DB secrets already in them; `mode: "0600"` on the compose renders would tighten all three (security-reviewer), a separate change.

- Final review fix 1: pre-existing, not fixed: `app-login-form`'s `(keydown)="$event.stopPropagation()"` in the login menu swallows Escape too, so Escape from the username/password fields does not close the menu (accessibility, angular). With the flag off, opening the login menu with Enter leaves focus on the trigger; the first Tab reaches Username and the menu stays open (not closed by Tab, so no keyboard trap).
- Final review fix 1: pre-existing, not fixed: on the user page the `<router-outlet>` sits after the empty `<mat-tab-nav-panel>`, so each tab's `aria-controls` points to an empty tabpanel (accessibility); the project page has the same shape. Fix: move the outlet into the panel.
- Final review fix 1: the login `mat-menu` (`role="menu"`) holds a form and a button, not menu items; a `role="dialog"` popover would be the correct pattern (accessibility suggestion, pre-existing for the form).
- Final review fix 1: plan text now stale and left for the session (not the executor's to edit): line 162 and 394 ("menu item"), the Accessibility table rows at 285-287, the Phase 4 checkbox at 426 (`ariaCurrentWhenActive`), and the open acceptance criterion at 488 ("edu-ID menu item", "status and error text ... `role="status"` region": errors now use `role="alert"`). Proposed wording is in the two provisional deviations above.
- Final review fix 1: suggestions not acted on: the stories and the spec both pin the status/alert roles (simplicity; the brief asked for both); a flag-off case in `user.component.spec.ts` (angular); `getByRole('textbox')` instead of the data-cy input lookup in the user-menu stories; `1rem` instead of `16px` padding.

## Owner decisions

- none

## Closeout

- Five phases landed on two branches: dsp-api `feat/edu-id-qa-prototype` (PR #4586, DEV-8626) and ops-deploy
  `bl/edu-id-login-dev` (PR #1529, DEV-8627), both drafts.
- Final review: `just check`, `just test-unit`, `just test-it`, `just test-e2e`, frontend `ci` and `storybook-test`
  passed; the browser check found three accessibility defects, fixed in final review fix 1.
- Code review: round 1 fixed ARCH-MAP wording; round 2 fixed a fragment in `app-callback-url` and a `///` return
  path; round 2 left no Critical or Warning.
- Open for the owner: login CSRF on the handoff code, the provisional choices in `## Deviations` and
  `## Owner decisions`, the attempt store's 503 at capacity.

