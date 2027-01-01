# dsp-app Architectural Conventions

Agent reference card for the work phase. Pair with `REVIEW.md`. Authoritative detail lives in `docs/`.

Project-specific architectural context for the app under `frontend/` of dsp-api.
Build commands and gotchas live in [`CLAUDE.md`](CLAUDE.md), the library topology in [`ARCH-MAP.md`](ARCH-MAP.md), and the domain vocabulary in [`CONTEXT.md`](CONTEXT.md).

## Stack

- Angular 21, TypeScript 5.9, RxJS, Angular Material, ngx-translate — see [`package.json`](package.json) for exact versions.
- Bazel monorepo ([frontend ADR-0007](docs/adr/0007-bazel-builds-the-repository.md)): the app in `apps/dsp-app`, feature libraries under `libs/vre/` (one `vre_library` package each), the API client in `libs/dsp-js/`. Every command is a `just` recipe run from `frontend/` inside the `frontend` Nix dev shell; `just help` lists them.
- pnpm with a strict `node_modules` layout: a package a library imports must be a declared dependency.
- Jest for unit tests, Cypress for e2e, Storybook for component interaction tests.
- ESLint (`eslint.config.mjs`, `eslint.config.angular.mjs`) and Prettier.

## Naming Conventions

| Element | Convention | Example |
| --------- | ----------- | --------- |
| Selectors | `app-` prefix, kebab-case for components (not lint-enforced); camelCase attribute for directives (lint-enforced) | `selector: 'app-my-component'` |
| Private fields | `_camelCase` | `private readonly _apiService` |
| Injected services | `private readonly _name`, abbreviations allowed | `_cd`, `_translateService` |
| Constants | `UPPER_CASE` | `PERMISSION_HEADERS` |
| Translation keys | dotted paths | `'resourceEditor.representations.video.cannotPlay'` |

## Comments

- A comment states what the reader must not break, never what the session discovered. Test: would it still be true and useful for someone who never saw the change that added it?
- Keep: an invariant a reader would otherwise break, a non-obvious third-party contract (lifetime, ownership, error/return semantics), the public API contract. One or two sentences each.
- Move out: what a change fixed or a test caught → commit body or PR; probe tables, benchmarks, corpus counts → `docs/` or a learning; a rejected alternative → a docs page or ADR, leaving one line and a link in the source.
- Delete: restatements of the code below, history ("previously", "now uses", "was changed to"), and any REQ id, user story, or plan-phase reference. A `TODO` without an issue id belongs in the tracker. A doc comment on an item a caller reaches is not a restatement: it is API surface, measured against what a caller needs rather than against the line below it.
- A PR description describes the code and the diff, never the commit history. "Commit 1 did X, commit 2 fixed Y" describes the journey.
- A "why" longer than about five lines belongs in a file; the comment becomes a pointer to it. A block past ~12 lines is a routing signal.
- Delete by default, when adding and when trimming: per sentence, name what a reader breaks without it, cut the ones with no answer, unclear included, and hold each survivor to one or two sentences.
- Doc comments use JSDoc.

## Components

- Components are standalone (the Angular 21 default, so omit `standalone: true`) and list their dependencies in `imports: []`, never in NgModule `declarations`.
- New components use `ChangeDetectionStrategy.OnPush`. With OnPush, call `this._cd.markForCheck()` after an async state change, or the view does not update.
- Prefer an inline `template:` over `templateUrl:` for small templates.
- Use `@if`, `@for` (with `track` on a unique id) and `@switch`. `*ngIf`, `*ngFor` and `*ngSwitch` fail lint (`prefer-control-flow`).
- Self-closing tags for component selectors in templates. Do not use `::ng-deep`.
- Inline `styles:` are plain CSS: no Sass variables, `@use`, nesting or `//` comments, because the style shim scopes only the outer selector of a nested rule. A component that needs Sass uses a `.scss` file; a palette colour is written as its value with the variable name in a comment (`#336790; /* $primary */`), as `REVIEW.md` asks. `just lint` enforces this with `scripts/inline-styles-check.mjs`.
- Media queries use `bp-up` / `bp-down` from `libs/vre/ui/styles/_responsive.scss` (`@use "responsive" as *`); never hardcode pixel breakpoints. `sm` (768px) is the minimum supported width.
- Inputs: `@Input({ required: true }) name!: T` for mandatory inputs — the `!` only there — and `@Input() name = default` for optional ones. Outputs are typed: `@Output() loaded = new EventEmitter<boolean>()`. Signal inputs and outputs (`input.required<T>()`, `input<T>(default)`, `output<T>()`) are allowed in new components.
- Put `data-cy` attributes on interactive elements; e2e and Storybook tests select by them.

## Dependency Injection

- Prefer `inject()` field injection in new code: `private readonly _apiService = inject(APIV2ApiService)`. Constructor injection is still common in existing code, and the `prefer-inject` lint rule is off, so do not rewrite working code only to convert it.
- Inject InjectionTokens the same way: `inject(DspApiConnectionToken)`, `inject(MAT_DIALOG_DATA)`. The tokens are typed, so the field needs no annotation. `@Inject(Token)` belongs only in existing constructor-injected code.
- Use `{ optional: true }` for optional services. Mark every injected field `readonly`.

## Library Boundaries

Layer ownership, barrel exports and cross-feature access are recorded in [`ARCH-MAP.md`](ARCH-MAP.md) and the [ADRs](docs/adr/index.md). The short form:

- HTTP calls to DSP-API live in `libs/vre/3rd-party-services/api` as a dedicated `*ApiService`, never inline in a component or in `shared/` (precedent: `ResourceLegalV2ApiService`, `LegalInfoApiService`).
- Per-project caching of API data goes into a helper service, not into each consuming component (precedent: `ProjectDataRightsService` in `shared/app-helper-services`).
- Imports cross libraries only through the `@dasch-swiss/vre/*` aliases and a library's barrel `index.ts`; ESLint rejects a deep `src/` import and a relative import across a library root. Moving a file between libraries means updating both barrels.
- A new import of another library needs that library's label in the importing library's `BUILD.bazel` `deps`; without it the compile fails with TS2307. A visibility error on that label means frontend ADR-0001 forbids the edge: change the design, never add an `extra_visibility` entry or a `tools/angular/loose.bzl` entry to make the build pass.
- A new library is a `BUILD.bazel` calling `vre_library`, its frontend ADR-0001 type and scope in `LIBRARIES` (`tools/angular/visibility.bzl`), its alias in `tsconfig.base.json` and a barrel `src/index.ts`; its Bazel `visibility` follows from the type and scope.
- Know which client carries your data: dsp-js models or the generated OpenAPI client. See "Working with APIs" in [`CLAUDE.md`](CLAUDE.md).

## RxJS

- End subscriptions with `takeUntilDestroyed(this._destroyRef)` as the last operator, not a stored `Subscription` and a manual `unsubscribe()`. An operator after it that subscribes to an inner stream (`switchMap`, `mergeMap`) outlives the component.
- Use `finalize()` for cleanup that must run on both completion and error, for example resetting a loading flag.
- Handle errors with `catchError()`. Return `EMPTY` when the stream must simply complete.

```typescript
this._apiService.getData().pipe(
  finalize(() => { this.loading = false; this._cd.markForCheck(); }),
  catchError(() => { this.failedToLoad = true; return EMPTY; }),
  takeUntilDestroyed(this._destroyRef),
).subscribe(res => { this.data = res; });
```

## Forms, Material and Translation

- Reactive forms use typed `FormControl<T>`. Show errors with `@if (control.errors; as errors)` inside a `mat-form-field` with `mat-error`.
- Open dialogs with typed generics: `MatDialog.open<Component, DataType>()`. Icon buttons carry a translated `[matTooltip]`.
- Import only the Material modules a component uses.
- Use `TranslatePipe` in templates and `TranslateService.instant()` in code. Translation files live in `apps/dsp-app/src/assets/i18n/`. Add a new key to every language file there.

## Configuration Pattern

Per-environment settings live in `apps/dsp-app/src/config/config.*.json` and reach code through `AppConfigService` (`libs/vre/core/config`). The DSP-API connection is provided through `DspApiConfigToken` and `DspApiConnectionToken` from the same library. Inject those; do not build a `KnoraApiConfig` or read a config file in a component.

## Error Handling

- API errors in a component: `catchError()` sets a user-visible state (for example `failedToLoad`) and returns `EMPTY`. Do not swallow an error without a visible state.
- User-facing messages go through `NotificationService` and translation keys, never a raw error string.

## Testing Conventions

- Tested means: a Jest spec beside the file (`*.spec.ts`) for logic and component behaviour, and a Storybook story with a `play()` assertion for a UI component (see [Storybook Convention](#storybook-convention)). Cypress e2e lives in its own project ([frontend ADR-0006](docs/adr/0006-the-e2e-suite-is-its-own-project.md)), type-checked by `just typecheck-e2e`.
- Each library's specs run in its Bazel `jest_test` target, on sources with the SWC preset; `just test-files -- <spec>` runs the one library's target.
- Jest replaces CKEditor with a stub (`tools/jest/ckeditor-stub.js`) that throws when a spec renders the editor: loading the real one costs every spec file whose imports reach `ui/ui`. Cover the editor itself in a Storybook story.
- Component specs use `TestBed.configureTestingModule()` with `imports: [TheComponent]`, `CUSTOM_ELEMENTS_SCHEMA` for child elements, `.overrideComponent()` to stub a template, and `provideTranslateService()`.
- Type mocks as `jest.Mocked<Partial<Service>>` and provide them with `useValue`. Clear mocks in `afterEach()`.
- Do not commit a focused test (`fdescribe`, `fit`, `.only`). Lint rejects it.

## Storybook Convention

- Stories live alongside their component file as `<component>.stories.ts`
- Story titles follow the format: `Feature Area / Component / Scenario`
    - e.g. `UI / Pager / Pagination`, `Resource Editor / Property Form / Validation`
- Story export names encode acceptance criteria in plain language:
    - e.g. `ShowsErrorWhenRequiredFieldIsEmpty`, `DisablesSubmitWhileLoading`
- Use `storyName` when the export name would be awkward
- Every story must have at least one `play()` function asserting a user-visible outcome
- `argTypes` must include a `description` for every `@Input()` and `@Output()`
- Run Storybook locally: `just storybook` (<http://localhost:4400>)
- Run interaction tests: `just storybook-test`
- **Stories that render a real container break when its DI changes.** Some stories mount the actual container component (others mock it) — adding a service injection to a container breaks exactly those stories, not the mocked ones. When you add a dependency to a component that appears in stories, check which stories render it for real and stub the new providers there (e.g. `provideRouter([])`, service stubs).

## Commit Conventions

- Conventional Commits with a mandatory scope: `type(scope): subject`, where `type` is one of `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `chore`, `deprecated`. The scope for a change under `frontend/` is the last segment of a component name of [`ARCH-MAP.md`](ARCH-MAP.md) (such as `resource-editor`, `dsp-js` or `ci-release`), or `frontend` when that segment would read as a dsp-api scope (`search`, `ontology`); never `app`, which is a dsp-api backend scope. Version bumps and changelog sections: [`docs/commit-conventions.md`](../docs/commit-conventions.md).
- dsp-api rebase-merges, so every branch commit lands on `main` verbatim: one commit per scope per slice, curated before merge. The `Commit Hygiene` workflow and `just commit-lint` (from the repository root) check it; the rules are in [`docs/commit-conventions.md`](../docs/commit-conventions.md).
- Put the Linear issue id in the commit subject when there is one, for example `fix(frontend): translate validator error messages (DEV-7283)`.

## Reviewers & Git History

Before opening a PR, read `main`'s `git log` and recent merged PRs. Use them for two things: to confirm the commit-message and PR-title conventions above hold in practice, and to find reviewers — the people who have recently authored or committed changes to the files this PR touches. `frontend/` has no `CODEOWNERS` entry of its own, so git history is the reviewer signal, and it is the ground truth for commit-subject format wherever the Commit Conventions section above doesn't cover an edge case.

## Before Committing

These must be clean:

- `just lint` — ESLint across all projects, including the alphabetical `import/order` rule.
- `just test` — every Bazel test target; `just test-files -- <paths>` runs only those that depend on the paths.
- `just build` — every library's compile under its strict flags, the type-check lint does not do, and the application bundle; `just build <config>` builds the bundle in one configuration.
- `just storybook-test` when you changed a component that has stories: it builds Storybook with Bazel and runs the interaction tests against it. `just storybook` serves it for browsing.
- `just typecheck-e2e` when you changed a Cypress spec or support file.
- `just ci` runs the whole gate CI runs.

## Local Dev Loop Outside Bazel

For a faster edit loop only; none of these is a gate, and the Bazel recipes above stay the check before committing.

- `just ng-serve [config]` — the Angular CLI dev server with live reload on <http://localhost:4200> (default `development`). It writes the gitignored `environment.ts` and the component `.css` files Bazel otherwise compiles (`scripts/dev-styles.mjs`), and compiles with the strict flags off (`apps/dsp-app/tsconfig.serve.json`), so `just build` still catches type errors.
- `just jest <library> [jest args]` — Jest on one library's sources; an import the library's `BUILD.bazel` does not declare passes here and fails in `just test`.
- `just eslint <paths>` — ESLint on the given files or directories.

## Dependency Management

- No bot updates the app's dependencies: Renovate is disabled, library updates are analysed and made by hand, security advisories still arrive as Dependabot PRs. [`docs/contribution/dependency-coupling.md`](docs/contribution/dependency-coupling.md) records which packages are frozen or move together, and why; read it before a bump.
- Change a dependency with `pnpm` inside the dev shell and commit `package.json` with `pnpm-lock.yaml`. A pnpm change needs no `MODULE.bazel.lock` refresh; `just lock-update` is for a Bazel module bump and refreshes both.
- `just knip` also fails on an export, type or enum member no other file imports: drop the `export`, or delete the code. One only a story or Cypress spec imports is used: add the importing file to knip's `entry` globs instead.
- `just knip` fails on a dependency nothing imports. One only Bazel, the justfile or a peer requirement uses goes in `knip.jsonc`'s `ignoreDependencies` with a comment naming that user; never delete it on knip's word alone.
- Bazel modules, the `rules_angular` and `rules_sass` commit pins, `.bazelversion`, `flake.nix`, `flake.lock` and the image's nginx base digest are bumped by hand; Dependabot is configured for npm security advisories, and for a monthly PR that moves the SHA-pinned GitHub Actions (`../.github/dependabot.yml`). After a `flake.lock` bump run `just node-version-check` and `just playwright-version-check`.

## Where to Go for Depth

- [`ARCH-MAP.md`](ARCH-MAP.md) — library topology, ownership and dependency direction.
- [`CONTEXT.md`](CONTEXT.md) — domain vocabulary.
- [`docs/adr/`](docs/adr/index.md) — architecture decisions: library taxonomy, barrels, feature state, cross-feature access, what "shared" means.
- [`docs/contribution/`](docs/contribution/index.md) — documentation and release-notes guidance.
- [`CLAUDE.md`](CLAUDE.md) — commands, Storybook convention, i18n, dsp-js and OpenAPI client gotchas.
