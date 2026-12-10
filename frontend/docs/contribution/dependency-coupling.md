# Dependency Coupling

Library updates are analysed and made by hand; security advisories arrive as Dependabot PRs. This page records which packages are frozen or must move together, and why. Read it before a bump; change it in the same commit as the coupling.

| Packages | Constraint | Why |
| --- | --- | --- |
| `@angular/*`, `@angular-devkit/*`, `@angular-eslint/*`, `angular-eslint`, `@schematics/angular` | Upgraded only with `ng update` | `ng update` runs the migrations; a plain version bump skips them. |
| `typescript` | Moved with Angular | Each Angular release supports a narrow TypeScript range. |
| `ts-node` | Major moved with `typescript` | Each `ts-node` major drops older TypeScript versions. |
| `@ngrx/*`, `rxjs`, `ng-mocks`, `@ngx-translate/core`, `@ngx-translate/http-loader` | Major follows the Angular major, after `ng update` | Their majors are built for one Angular major. The two `@ngx-translate` packages also move together. |
| `eslint`, `typescript-eslint`, `@typescript-eslint/*` | Major moved with Angular and TypeScript | Their majors are coupled to the Angular and TypeScript versions. |
| `eslint-plugin-import`, `eslint-plugin-ban`, `eslint-plugin-unused-imports`, `eslint-config-prettier`, `eslint-plugin-prettier` | Major adopted together with an ESLint major | A plugin major dropping support for the current ESLint major breaks `just lint`. |
| `eslint-plugin-storybook` | Moved with Angular | Its peer pins `storybook` to the same major, and `@storybook/angular` caps that major by its `@angular` peer range. |
| `@storybook/test-runner` | Frozen | Each minor tracks a Storybook major and needs a matching Jest major; both are frozen. |
| `glob` | Override only, in `pnpm.overrides`; its selector starts at glob 8 | `@storybook/test-runner` loads nyc 15 and rimraf 3, which call glob 7's callback API and fail at load with any later glob, so glob 7 stays for them. Widening the selector to every glob breaks `just storybook-test`; drop its lower bound only once `@storybook/test-runner` no longer needs glob 7. |
| `jest*`, `@types/jest`, `jest-preset-angular` | Moved together | `jest-preset-angular` bridges Jest and Angular, so it follows the Jest major. |
| `@types/node`, Node (`engines.node`) | Moved together with the toolchain | Node's version is set in `MODULE.bazel` (`node.toolchain`), in the Nix shell (`nodejs_24`, `flake.nix`) and in `engines.node`; `@types/node` matches it. A Node bump changes all four. |
| `jsdom` | Exact-pinned | Only a peer of `jest-preset-angular`. A jsdom major moves its `canvas` peer range: update the `mocks/canvas/package.json` stub in the same commit. If `jest-preset-angular` needs a newer jsdom, raise the pin to the lowest version it accepts; never unpin. The pin can go once `jest-preset-angular` no longer takes jsdom as a peer. |
| `@swc/core`, `@jscutlery/swc-angular`, `@jscutlery/swc-angular-plugin` | The two `@jscutlery` packages exact-pinned as direct dev dependencies; `@swc/core` within their peer range (0.23.1: `~1.16.0`) | The plugin is a compiled WASM swc plugin, loaded by `jest.preset.js` on every unit-test run, that works only with the `@swc/core` minor it was built for. A mismatch fails every Jest suite with "Failed to deserialize program received from host". Widen the `@swc/core` range only with a `swc-angular` release that widens its peer range. |
| `webpack`, `webpack-dev-middleware`, `webpack-dev-server`, `webpack-merge` | Exact versions in `package.json`'s `pnpm.overrides`, copied from `@angular-devkit/build-angular` on every Angular update | They are overrides only, to keep one webpack instance; `build-angular` deep-imports webpack internals that move between minors. |
| `ckeditor5-custom-build`, `@ckeditor/ckeditor5-angular` | Frozen pending DEV-6294 | `ckeditor5-angular` v7 causes `ckeditor-duplicated-modules`, and v8+ needs the `ckeditor5` package instead of the custom build and a rewritten footnote plugin. |
| `@grafana/faro*` | Moved together | Released together. |
| `zone.js` | Patches only | In maintenance mode. |
