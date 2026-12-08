openapiDir := "./docs/03-endpoints/generated-openapi"

# Scala targets with scalafmt enabled (format = True). The implicit .format /
# .format-test outputs aren't discovered by `bazel test //...`, so fmt/check
# drive them explicitly. Keep in sync with the `format = True` targets in the
# module BUILD files.
scalafmt_targets := "//modules/bagit:bagit //modules/bagit:test //modules/jwt:jwt //modules/jwt:testkit //modules/jwt:test //modules/shacl-validator:shacl-validator //modules/shacl-validator:test //modules/shacl-validator:memory_test //modules/sparql-builder:sparql-builder //modules/sparql-builder:test //modules/test-runner:test-runner //modules/testkit:testkit //modules/webapi:webapi //modules/webapi:openapi_spec_lib //modules/webapi:test //modules/ingest:ingest //modules/ingest:test //modules/test-it:test //modules/test-e2e:test"

# List all recipies
default:
    @just --list

# Aborts with the dev-shell activation command when bazel is missing from PATH.
# flake.nix sets no marker variable, so the guard tests for the executable itself.
[private]
require-bazel:
    #!/usr/bin/env bash
    set -euo pipefail
    if command -v bazel >/dev/null 2>&1; then exit 0; fi
    echo "ERROR: 'bazel' is not on PATH." >&2
    echo "This repository builds through Bazel inside the Nix dev shell." >&2
    echo "" >&2
    echo "Enter the dev shell, then re-run:" >&2
    echo "    nix develop" >&2
    echo "" >&2
    echo "Or run the recipe through it directly:" >&2
    echo "    nix develop --command just <recipe>" >&2
    echo "" >&2
    echo "With direnv installed, run 'direnv allow' once in the repository root." >&2
    exit 1

alias ssl := stack-start-latest
alias stop := stack-stop
alias ssd := stack-start-dev

# Format Scala (scalafmt via Bazel) and apply license headers
fmt: require-bazel
    #!/usr/bin/env bash
    set -euo pipefail
    for t in {{scalafmt_targets}}; do bazel run "$t.format"; done
    just header-fix

# CI threads the RBE flag string emitted by the bazel-rbe composite action into these recipes as a
# trailing `*FLAGS` argument (`just <recipe> "$FLAGS"`); each bazel command appends `{{FLAGS}}`.
# Locally FLAGS is empty (dev never contacts the remote backend) and the recipes run as before.

# Run unit tests for dsp-api (webapi only; use `test-unit` for the full pure-JVM suite)
test *FLAGS='': require-bazel
    bazel test //modules/webapi:test {{FLAGS}}

# Run all pure-JVM unit tests (matches the CI `unit-tests` job; RBE-safe: runs remotely + result-caches).
# openapi_files_test fails when an API change adds or removes a generated client file, so an API change
# learns here, not only in App CI, that it must run `just -f frontend/justfile openapi-generate`.
test-unit *FLAGS='': require-bazel
    bazel test //modules/webapi:test //modules/ingest:test //modules/bagit:test //modules/jwt:test //modules/shacl-validator:test //modules/shacl-validator:memory_test //modules/sparql-builder:test //frontend/tools/openapi:openapi_files_test {{FLAGS}}

# Load the :latest/pinned sipi and fuseki images into the local Docker daemon (needed by test-it/test-e2e)
docker-load-test-images *FLAGS='': require-bazel (build-and-load-test-images "" FLAGS)

# Builds TARGETS and both test images in one Bazel invocation, then loads the images. One build lets
# the test compilation and the image builds run in parallel; three separate invocations (two
# `bazel run`s, then `bazel test`) ran them one after another, ~1-1.5 min longer in CI.
[private]
build-and-load-test-images TARGETS *FLAGS='': require-bazel
    bazel build {{FLAGS}} //modules/sipi:load //modules/fuseki:load {{TARGETS}}
    bazel run {{FLAGS}} //modules/sipi:load
    bazel run {{FLAGS}} //modules/fuseki:load

# Run integration tests for dsp-api
test-it *FLAGS='': require-bazel (build-and-load-test-images "//modules/test-it:test //modules/test-it:test_gravsearch_span" FLAGS)
    bazel test //modules/test-it:test //modules/test-it:test_gravsearch_span {{FLAGS}}

# Run the prequery ordering unit tests and the golden E2E specs they must stay in sync with, together; needs no Docker images
test-gravsearch-prequery *FLAGS='': require-bazel
    bazel test //modules/webapi:test --test_filter='.*PrequeryPatternOrderingSpec.*' {{FLAGS}}
    bazel test //modules/test-it:test --test_filter='.*GravsearchToPrequeryTransformerE2ESpec.*' {{FLAGS}}
    bazel test //modules/test-it:test --test_filter='.*GravsearchToCountPrequeryTransformerE2ESpec.*' {{FLAGS}}

# Run End-2-End tests for dsp-api
test-e2e *FLAGS='': require-bazel (build-and-load-test-images "//modules/test-e2e:test" FLAGS)
    bazel test //modules/test-e2e:test {{FLAGS}}

# Run unit tests for ingest
test-ingest *FLAGS='': require-bazel
    bazel test //modules/ingest:test {{FLAGS}}

# Check Scala formatting (scalafmt via Bazel) + license headers + markdown (CI gate, no writes)
check *FLAGS='': require-bazel
    #!/usr/bin/env bash
    set -euo pipefail
    # scalafmt format-test takes {{FLAGS}} too: formatting itself is cheap, but the first format-test
    # builds ~1500 tool actions (scalafmt's toolchain, libc++ for a C++ tool) that a CI runner would
    # otherwise rebuild from scratch on every run, ~8 of the check job's ~10 min. `bazel run
    # <t>.format-test` diffs the source against a generated `.fmt.output`; .bazelrc's
    # --remote_download_regex makes sure that file is on disk even when it comes from a cache.
    for t in {{scalafmt_targets}}; do bazel run {{FLAGS}} "$t.format-test"; done
    bazel test {{FLAGS}} //tools/license:spdx_header_check //tools/lint:no_relative_imports \
      //tools/lint:check_authz //tools/lint:check_authz_test //tools/lint:gravsearch_prequery_seam \
      //tools/lint:api_imports //tools/lint:api_imports_test \
      //tools/lint:permission_set_rendering //tools/lint:permission_set_rendering_test
    # markdownlint (from the Nix dev shell, flake.nix) over every tracked markdown file; the
    # release-please CHANGELOGs are generated and excluded, and the app (frontend/) lints its own
    # docs with its own config (`just docs-lint` in frontend/).
    markdownlint --config .markdownlint.yml --disable MD013 MD040 \
      --ignore CHANGELOG.md --ignore modules/ingest/CHANGELOG.md -- $(git ls-files '*.md' ':!frontend/')

# Link test-fixture resources and values to their permission sets and regenerate the sets TTLs
link-permission-sets: require-bazel
    bazel run //modules/webapi:link_permission_sets

# Insert any missing Apache-2.0 SPDX headers into Scala files
header-fix: require-bazel
    bazel run //tools/license:fix

# Run the tests of every .github/scripts/*.sh gate. Needs bash and git.
test-scripts:
    #!/usr/bin/env bash
    set -uo pipefail
    # Every file, not a list: a new gate's tests run without an edit here. All
    # run, so one report names every failing gate.
    rc=0
    for t in .github/scripts/*.test.sh; do
        bash "$t" || rc=1
    done
    exit "$rc"

# Run the commit check over `<base>..HEAD`: message rules, then the commit count and merge check (docs/development/commit-conventions.md)
commit-lint $base="origin/main":
    #!/usr/bin/env bash
    # Feeds one message at a time on stdin instead of commitlint's `--from/--to`
    # range mode: commitlint-rs reads stdin whenever stdin is not a TTY (always
    # true in CI and under `just`), so range mode is unreachable in automation.
    # The loop also attributes each failure to its commit, and is a no-op on an
    # empty range. `--no-merges` skips merge commits: message rules do not apply
    # to them, and check-commit-count.sh rejects them.
    #
    # Both checks always run, so a branch with two problems reports both.
    #
    # `base` reaches the script as an environment variable, never as text: a ref
    # name may contain `$`, quotes or parentheses.
    set -uo pipefail
    merge_base="$(git merge-base "$base" HEAD)" || { echo "✗ cannot resolve the base '$base'" >&2; exit 1; }
    fail=0
    while IFS= read -r sha; do
        [ -n "$sha" ] || continue
        if ! git log -1 --pretty=%B "$sha" | commitlint; then
            echo "  ↳ offending commit: $(git log -1 --pretty='%h %s' "$sha")" >&2
            fail=1
        fi
    done < <(git rev-list --no-merges --reverse "$merge_base..HEAD")
    if [ "$fail" -eq 0 ]; then
        echo "✓ commit messages: all commits in $merge_base..HEAD OK"
    else
        echo "✗ commit messages: one or more commits violate the convention (see above)" >&2
    fi
    BASE_REF="$base" bash .github/scripts/check-commit-count.sh || fail=1
    exit "$fail"

## Scala language intelligence (Metals MCP)

# Metals connects to the Bazel build via bazel-bsp, which it bootstraps itself from the
# committed .bazelproject. Two local fixes make bazel-bsp work on Bazel 9: a macOS-scoped
# --incompatible_autoload_externally flag in .bazelrc, and the tools/metals wrapper that
# re-patches its struct-returning aspect on each invocation. See docs/development/metals-mcp.md.
# Check the Metals prerequisites and warm Bazel; call the metals `import-build` tool once to connect.
metals-bootstrap: require-bazel
    #!/usr/bin/env bash
    set -euo pipefail
    test -f .bazelproject || { echo "ERROR: .bazelproject missing (should be committed)"; exit 1; }
    # Warm the repo cache so bazel-bsp's import is fast when Metals triggers it.
    bazel query //modules/... >/dev/null 2>&1 || true
    echo "Metals connects to Bazel via bazel-bsp (auto-bootstrapped from .bazelproject)."
    echo "In your session, call the metals 'import-build' tool once to connect (writes .bsp/)."

## Docker image build / publish

# Print the docker image tag (git describe via workspace_status.sh)
docker-image-tag:
    @tools/workspace_status.sh | awk '/^STABLE_GIT_VERSION /{print $2}'

# Build the knora-api image with Bazel + load it into the local Docker daemon (:latest and :<version>)
docker-build-dsp-api-image *FLAGS='': require-bazel
    #!/usr/bin/env bash
    set -euo pipefail
    TAG=$(just docker-image-tag)
    bazel run {{FLAGS}} //modules/webapi:load
    docker tag daschswiss/knora-api:latest "daschswiss/knora-api:$TAG"
    echo "Loaded daschswiss/knora-api: latest + $TAG"

# Build the knora-sipi image with Bazel + load it into the local Docker daemon (:latest and :<version>)
docker-build-sipi-image *FLAGS='': require-bazel
    #!/usr/bin/env bash
    set -euo pipefail
    TAG=$(just docker-image-tag)
    bazel run {{FLAGS}} //modules/sipi:load
    docker tag daschswiss/knora-sipi:latest "daschswiss/knora-sipi:$TAG"
    echo "Loaded daschswiss/knora-sipi: latest + $TAG"

# Build dsp-api/sipi images locally (Fuseki excluded: use docker-build-fuseki-image)
docker-build *FLAGS='': (docker-build-dsp-api-image FLAGS) (docker-build-sipi-image FLAGS)

# Build + publish the multi-arch knora-api image with Bazel (tags: latest + <version>)
docker-publish-dsp-api-image *FLAGS='': require-bazel
    #!/usr/bin/env bash
    set -euo pipefail
    TAG=$(just docker-image-tag)
    bazel run {{FLAGS}} //modules/webapi:push -- -t latest -t "$TAG"

# Build + publish the multi-arch knora-sipi image with Bazel (tags: latest + <version>)
docker-publish-sipi-image *FLAGS='': require-bazel
    #!/usr/bin/env bash
    set -euo pipefail
    TAG=$(just docker-image-tag)
    bazel run {{FLAGS}} //modules/sipi:push -- -t latest -t "$TAG"

# Publish all images (dsp-api/sipi/fuseki) to Docker Hub
docker-publish *FLAGS='': (docker-publish-dsp-api-image FLAGS) (docker-publish-sipi-image FLAGS) (docker-publish-fuseki-image FLAGS)

# Build the Fuseki image with Bazel + load it into the local Docker daemon (at :latest)
docker-build-fuseki-image *FLAGS='': require-bazel
    bazel run {{FLAGS}} //modules/fuseki:load

# Tagged with the dsp-api version like the other images, but no git value is stamped into its labels,
# so an unchanged Fuseki image keeps its digest across releases.
# Build + publish the multi-arch Fuseki image to Docker Hub with Bazel (tags: latest + <version>).
docker-publish-fuseki-image *FLAGS='': require-bazel
    #!/usr/bin/env bash
    set -euo pipefail
    TAG=$(just docker-image-tag)
    bazel run {{FLAGS}} //modules/fuseki:push -- -t latest -t "$TAG"

# Start stack
stack-start:
    @echo "Starting Stack"
    docker compose up -d
    ./modules/webapi/scripts/wait-for-db.sh
    @echo "Stack started"

# Start Stack without API for development: fuseki, sipi and alloy
stack-start-dev:
    @echo "Starting Stack without API"
    docker compose stop api app
    docker compose up -d db sipi alloy
    ./modules/webapi/scripts/wait-for-db.sh
    @echo "Stack started without API"

# Start stack and pull latest images before starting
stack-start-latest: && stack-start
    @echo "Pulling latest"
    docker compose pull

# Stop stack
stack-stop:
    @echo "Stopping Stack"
    docker compose stop
    @echo "Stack stopped"

# Restart stack
stack-restart: stack-stop && stack-start

# Stops and removes all containers and stack related volumes and network
[confirm]
stack-destroy:
    @echo "Destroying Stack"
    @echo "\nStopping and removing containers"
    docker stop $(docker ps -aq)
    docker rm $(docker ps -aq)
    @echo "\nPruning Network"
    docker network rm knora-net
    @echo "\nPruning Volumes"
    docker volume rm dsp-api_db-home -f
    docker volume rm dsp-api_db-import -f
    @echo "Stack destroyed"

# Initialize the db with a set of test data
[confirm]
stack-init-test: && stack-start
    just init-db-test

# Run API locally against the dev Fuseki (requires VPN)
run-with-dev-db: require-bazel
    #!/usr/bin/env bash
    set -euo pipefail
    if [ ! -f .env ]; then
        main=$(git worktree list --porcelain | awk 'NR==1{sub(/^worktree /, ""); print}')
        ln -s "$main/.env" .env
    fi
    source .env
    export KNORA_WEBAPI_TRIPLESTORE_HOST=db.dev.dasch.swiss
    export KNORA_WEBAPI_TRIPLESTORE_USE_HTTPS=true
    export KNORA_WEBAPI_TRIPLESTORE_FUSEKI_PORT=443
    export KNORA_WEBAPI_TRIPLESTORE_FUSEKI_USERNAME=admin
    export KNORA_WEBAPI_TRIPLESTORE_FUSEKI_PASSWORD=$DEV_DB_PASSWORD
    export KNORA_WEBAPI_SIPI_INTERNAL_HOST=iiif.dev.dasch.swiss                                                             
    export KNORA_WEBAPI_SIPI_INTERNAL_PROTOCOL=https                                                                        
    export KNORA_WEBAPI_SIPI_INTERNAL_PORT=443
    export KNORA_WEBAPI_ALLOW_SPARQL_PASSTHROUGH=true
    bazel run //modules/webapi:app

## Documentation

docs-install-requirements:
    python -m pip install --upgrade pip
    pip3 install -r docs/requirements.txt

docs-clean:
    rm -rf site/

docs-build-dependent:
    make -C docs graphvizfigures

docs-serve: docs-build-dependent
    mkdocs serve

docs-build: docs-build-dependent docs-ingest-build
    mkdocs build --strict

docs-ingest-build:
    (cd modules/ingest; mkdocs build --clean)

## Architecture docs

# starts the structurizer and serves c4 architecture docs
structurizer:
    docker pull structurizr/lite
    docker run -it --rm -p 8080:8080 -v {{justfile_directory()}}/docs/architecture:/usr/local/structurizr structurizr/lite

## DSP stack (local dev)

# starts the dsp-stack: fuseki, sipi, api, app and alloy
stack-up: docker-build
    docker compose -f docker-compose.yml up -d db
    ./modules/webapi/scripts/wait-for-db.sh
    docker compose -f docker-compose.yml up -d
    ./modules/webapi/scripts/wait-for-api.sh

# starts the dsp-stack, rebuilding only the api image
stack-up-fast: docker-build-dsp-api-image
    docker compose -f docker-compose.yml up -d

# starts the dsp-stack using the 'dsp-repo' repository: fuseki, sipi, api, app and alloy
stack-up-ci: docker-build
    docker compose -f docker-compose.yml up -d

# re-starts the api (usually after loading data into fuseki)
stack-restart-api:
    docker compose -f docker-compose.yml restart api
    ./modules/webapi/scripts/wait-for-api.sh

# prints out and follows the logs of the running dsp-stack
stack-logs:
    docker compose -f docker-compose.yml logs -f

# prints out and follows the logs of the 'db' container
stack-logs-db:
    docker compose -f docker-compose.yml logs -f db

# prints out the logs of the 'db' container (no follow)
stack-logs-db-no-follow:
    docker compose -f docker-compose.yml logs db

# prints out and follows the logs of the 'sipi' container
stack-logs-sipi:
    docker compose -f docker-compose.yml logs -f sipi

# prints out the logs of the 'sipi' container (no follow)
stack-logs-sipi-no-follow:
    docker compose -f docker-compose.yml logs sipi

# prints out and follows the logs of the 'api' container
stack-logs-api:
    docker compose -f docker-compose.yml logs -f api

# prints out the logs of the 'api' container (no follow)
stack-logs-api-no-follow:
    docker compose -f docker-compose.yml logs api

# checks the api health endpoint
stack-health:
    curl -f 0.0.0.0:3333/health

# shows the status of the stack containers
stack-status:
    docker compose -f docker-compose.yml ps

# stops the dsp-stack (removes containers)
stack-down:
    docker compose -f docker-compose.yml down

# stops the dsp-stack and deletes any created volumes (deletes the database!)
stack-down-delete-volumes: clean-local-tmp clean-sipi-tmp
    docker compose -f docker-compose.yml down --volumes

# prints the resolved docker-compose config
stack-config:
    docker compose -f docker-compose.yml config

# starts the dsp-stack without dsp-api: fuseki, sipi and alloy
stack-without-api: docker-build
    docker compose -f docker-compose.yml stop api app
    docker compose -f docker-compose.yml up -d db sipi alloy
    ./modules/webapi/scripts/wait-for-db.sh

# starts the dsp-stack without dsp-app: fuseki, sipi, api and alloy
stack-without-app: docker-build
    docker compose -f docker-compose.yml stop app
    docker compose -f docker-compose.yml up -d db
    ./modules/webapi/scripts/wait-for-db.sh
    docker compose -f docker-compose.yml up -d db sipi api alloy
    ./modules/webapi/scripts/wait-for-api.sh

# starts the dsp-stack without dsp-api and sipi: fuseki and alloy
stack-without-api-and-sipi: docker-build
    docker compose -f docker-compose.yml stop api sipi app
    docker compose -f docker-compose.yml up -d db alloy
    ./modules/webapi/scripts/wait-for-db.sh

# starts only fuseki
stack-db-only:
    docker compose -f docker-compose.yml up -d db
    ./modules/webapi/scripts/wait-for-db.sh

## Database management

# initializes the dsp-repo repository
init-db-test: stack-down-delete-volumes stack-db-only
    cd modules/webapi/scripts && ./fuseki-init-knora-test.sh

# initializes the dsp-repo repository with minimal data
init-db-test-minimal: stack-down-delete-volumes stack-db-only
    cd modules/webapi/scripts && ./fuseki-init-knora-test-minimal.sh

# initializes an empty dsp-repo repository
init-db-test-empty: stack-down-delete-volumes stack-db-only
    @echo init-db-test-empty

# init local database with data from test server. Use as `just init-db-from-test <password>`
init-db-from-test PW: (init-db-from-env PW "db.test.dasch.swiss")

# init local database with data from a local dump file of test server
init-db-from-test-dump: (init-db-from-dump-file "db.test.dasch.swiss.trig")

# init local database with data from stage server. Use as `just init-db-from-stage <password>`
init-db-from-stage PW: (init-db-from-env PW "db.stage.dasch.swiss")

# init local database with data from a local dump file of stage server
init-db-from-stage-dump: (init-db-from-dump-file "db.stage.dasch.swiss.trig")

# init local database with data from prod server. Use as `just init-db-from-prod <password>`
init-db-from-prod PW: (init-db-from-env PW "db.dasch.swiss")

# init local database with data from a local dump file of prod server
init-db-from-prod-dump: (init-db-from-dump-file "db.dasch.swiss.trig")

# init local database with data from dev server. Use as `just init-db-from-dev <password>`
init-db-from-dev PW: (init-db-from-env PW "db.dev.dasch.swiss")

# init local database with data from a local dump file of dev server
init-db-from-dev-dump: (init-db-from-dump-file "db.dev.dasch.swiss.trig")

# init local database with data from ls-test-server. Use as `just init-db-from-ls-test-server <password>`
init-db-from-ls-test-server PW: (init-db-from-env PW "db.ls-test-server.dasch.swiss")

# init local database with data from a local dump file of ls-test-server
init-db-from-ls-test-server-dump: (init-db-from-dump-file "db.ls-test-server.dasch.swiss.trig")

# dump data from an env. Use as `just db-dump <password> <env>` e.g. db.0000-test-server.dasch.swiss
db-dump PW ENV:
    @echo "dumping environment {{ENV}}"
    curl -f -X GET -H "Accept: application/trig" -u "admin:{{PW}}" "https://{{ENV}}/dsp-repo" > "{{ENV}}.trig"

# init local database from a specified dump file. Use as `just init-db-from-dump-file <dump-file.trig>`
init-db-from-dump-file DUMP: init-db-test-empty
    @echo "dump file: {{DUMP}}"
    curl -X POST -H "Content-Type: application/sparql-update" -d "DROP ALL" -u "admin:test" "http://localhost:3030/dsp-repo"
    curl -X POST -H "Content-Type: application/trig" -T "{{justfile_directory()}}/{{DUMP}}" -u "admin:test" "http://localhost:3030/dsp-repo"

# dump data from an env and upload it to the local DB. Use as `just init-db-from-env <password> <env>`
init-db-from-env PW ENV: (db-dump PW ENV) (init-db-from-dump-file (ENV + ".trig"))

## Clean

# cleans the docker installation
clean-docker:
    docker system prune -af
    docker volume prune -f

clean-local-tmp:
    rm -rf .tmp
    mkdir .tmp

# clean Metals/BSP state (re-run `just metals-bootstrap` afterwards)
clean-metals:
    rm -rf .bloop
    rm -rf .bsp
    rm -rf .metals
    rm -rf target

# clean build artifacts
clean: docs-clean clean-local-tmp clean-docker clean-sipi-tmp
    rm -rf .env

# deletes all files in Sipi's tmp folder
clean-sipi-tmp:
    mkdir empty_folder_for_clean_sipi_tmp
    cp modules/sipi/images/tmp/.gitignore empty_folder_for_clean_sipi_tmp/.gitignore
    rsync -a --delete empty_folder_for_clean_sipi_tmp/ modules/sipi/images/tmp/
    rm -r empty_folder_for_clean_sipi_tmp

# deletes all files uploaded within a project
clean-sipi-projects:
    rm -rf modules/sipi/images/[0-9A-F][0-9A-F][0-9A-F][0-9A-F]
