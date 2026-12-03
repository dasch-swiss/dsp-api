# Development Documentation

This documentation is intended for the internal DaSCH development team.

## Setting Up

Install [Nix](https://nixos.org/download/) with flakes enabled (the Determinate installer CI uses
enables them), [direnv](https://direnv.net/) with its shell hook and
[nix-direnv](https://github.com/nix-community/nix-direnv). Docker is needed only for the dsp-api stack
the Cypress suite runs against (`just e2e-stack-up`, which builds and loads the API, Sipi and Fuseki images from the checkout with Bazel, then starts dsp-api from the repository root) and for the image recipes. In `frontend/`, `direnv allow` enters the
`frontend` dev shell (`nix develop ..#frontend`), which provides Bazel, `just`, pnpm, Node and Playwright's browsers. Then:

```shell
just install   # the npm dependencies from pnpm-lock.yaml
just ci        # the gate: build, tests, lint, knip, Storybook build, e2e type-check, visibility and version checks
just help      # every recipe
```

CI runs `just ci` too, followed by `just lint-selftest` and the image smoke test
(`just nginx-smoke-test`) in the same job, and the Storybook interaction tests, the Cypress suite and
the docs build as jobs of their own. Without the CI remote cache, the first local build compiles everything.

Bazel builds and tests every library and the application
([frontend ADR-0007](../adr/0007-bazel-builds-the-repository.md)); the
[Build Baselines](bazel-baselines.md) record its measured numbers.

## For Users and Researchers

If you need support or have questions about using the DSP platform:

- Contact us at: <support@dasch.swiss>
- Visit our website: <https://dasch.swiss>

## Source Code

The DSP-APP is open source software available on [GitHub](https://github.com/dasch-swiss/dsp-api/tree/main/frontend) under the Apache 2.0 license.
