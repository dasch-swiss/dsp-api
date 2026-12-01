{
  description = "DSP-API — Nix dev shell for the Bazel-driven build (Scala compile/test + the OCI images)";

  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";
    flake-utils.url = "github:numtide/flake-utils";
    # The frontend/ shells' own pin, never `follows = "nixpkgs"`: the app pins Node (package.json
    # `engines`, engine-strict) and Playwright to versions this nixpkgs may not have yet. Bump it
    # for the app, on its own (`nix flake update nixpkgs-frontend`), not with `nixpkgs`.
    nixpkgs-frontend.url = "github:NixOS/nixpkgs/nixpkgs-unstable";
  };

  outputs =
    {
      self,
      nixpkgs,
      flake-utils,
      nixpkgs-frontend,
      ...
    }:
    flake-utils.lib.eachSystem
      [
        "x86_64-linux"
        "aarch64-linux"
        "x86_64-darwin"
        "aarch64-darwin"
      ]
      (
        system:
        let
          pkgs = import nixpkgs { inherit system; };
          # Every package of the frontend shells comes from here, so no shell mixes two pins.
          fpkgs = import nixpkgs-frontend { inherit system; };

          # What building, testing and serving the app needs: all `.#frontend-e2e` has besides
          # Chromium, so a tool the app's E2E jobs call belongs here, not in `frontend`.
          frontendBase = [
            # bazelisk reads .bazelversion. Wrapped rather than added whole: the package also ships a
            # `sha256sum` that shadows coreutils' (frontend/scripts/tree-hash.sh). TMPDIR=/tmp as in the
            # default shell: the default and frontend shells drive one Bazel server and its workers.
            (fpkgs.writeShellScriptBin "bazel" ''TMPDIR=/tmp exec ${fpkgs.bazelisk}/bin/bazelisk "$@"'')
            (fpkgs.writeShellScriptBin "bazelisk" ''TMPDIR=/tmp exec ${fpkgs.bazelisk}/bin/bazelisk "$@"'')
            fpkgs.bazel-watcher
            fpkgs.just

            # pnpm on the 10 line. nixpkgs' patch differs from packageManager's 10.33.2, so pnpm
            # downloads 10.33.2 on first use and runs that.
            fpkgs.pnpm_10

            # Node for the IDE and the host-side recipes. Bazel's Node is the one MODULE.bazel pins;
            # `just node-version-check` compares the majors.
            fpkgs.nodejs_24

            # `just serve`, `storybook`, `storybook-test` and `e2e` serve the Bazel-built output with
            # it: no-store headers and index.html for unknown paths.
            fpkgs.miniserve

            fpkgs.uv
            fpkgs.gh
            fpkgs.cacert
            fpkgs.go-containerregistry
            fpkgs.yq-go
            fpkgs.curl
          ];
        in
        {
          devShells.default = pkgs.mkShell {
            name = "dsp-api";
            packages = with pkgs; [
              # Bazelisk reads `.bazelversion` and drives the Bazel build. The wrapper
              # keeps the `bazel` command name working, matching sipi & dsp-repository.
              bazelisk
              # TMPDIR is fixed to /tmp because Bazel puts the client's TMPDIR into
              # each persistent worker's identity. Every `nix develop` sets a new
              # TMPDIR, so without this every `nix develop --command bazel ...` would
              # start a fresh set of Scalac/ScalaFmt workers while the old ones stay
              # alive until the Bazel server exits, piling up memory over a day.
              (writeShellScriptBin "bazel" ''TMPDIR=/tmp exec ${bazelisk}/bin/bazelisk "$@"'')

              # JDK 25 for the Bazel-driven Scala build (rules_scala compiles
              # knora-api and its ingest library on it) — direnv's `use flake` replaces the
              # environment, which would otherwise hide the host JDK. Matches the
              # runtime base `eclipse-temurin:25-jre-noble`.
              # (`temurin-bin`/`jdk` default to 21; the `-25` suffix is required.)
              temurin-bin-25

              just
              cacert
              # `markdownlint` — the `just markdownlint` CI gate. Pinned by the
              # flake lock instead of a floating `:latest` container image, and
              # needs no Docker on the host.
              markdownlint-cli
              # `commitlint` for `just commit-lint`: type allowlist + mandatory
              # scope from `.commitlintrc.yml`. CI installs it via `cargo install`.
              commitlint-rs
              # `crane` — resolve base-image digests and inspect multi-arch
              # manifests (the same tool sipi uses for publishing).
              go-containerregistry

              # Metals — provides the `metals-mcp` binary the checked-in `.mcp.json`
              # runs for Scala language intelligence. Shipping it in the dev shell
              # means every checkout gets the pinned version without a separate
              # `cs install`. See docs/development/metals-mcp.md.
              metals
            ];

            shellHook = ''
              export PS1="\\u@\\h | dsp-api> "
              # gh/crane's Go-based TLS needs an explicit cert bundle on headless Linux.
              export SSL_CERT_FILE=${pkgs.cacert}/etc/ssl/certs/ca-bundle.crt
              # macOS: prepend system paths so Apple's tools (xcrun, curl) stay
              # ahead of nix stubs.
              if [ "$(uname)" = "Darwin" ]; then
                export PATH="/usr/bin:/bin:/usr/local/bin:$PATH"
              fi
            '';
          };

          # The app's shell: `use flake ..#frontend` in frontend/.envrc.
          devShells.frontend = fpkgs.mkShell {
            packages = frontendBase ++ [
              fpkgs.markdownlint-cli
              (fpkgs.callPackage ./frontend/nix/mkdocs.nix { })
              fpkgs.playwright-driver.browsers

              # agent-browser drives the running app for `/eng:test-browser`.
              fpkgs.agent-browser
            ];

            # The one Playwright the app uses; `just playwright-version-check` fails when
            # package.json's pin and this driver's version differ.
            PLAYWRIGHT_BROWSERS_PATH = "${fpkgs.playwright-driver.browsers}";
            PLAYWRIGHT_SKIP_VALIDATE_HOST_REQUIREMENTS = "true";
          };

          # Cypress on Linux runs Chrome from here; on macOS it uses its bundled Electron. Not built
          # on `frontend`: the E2E jobs use neither the docs tooling nor Playwright's browsers.
          devShells.frontend-e2e = fpkgs.mkShell {
            packages =
              frontendBase ++ fpkgs.lib.optionals fpkgs.stdenv.hostPlatform.isLinux [ fpkgs.chromium ];
            shellHook = fpkgs.lib.optionalString fpkgs.stdenv.hostPlatform.isLinux ''
              export CHROME_BIN=${fpkgs.chromium}/bin/chromium
            '';
          };
        }
      );
}
