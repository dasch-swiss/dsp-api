#!/usr/bin/env bash
# Usage: openapi_files_test.sh <write_manifest.sh> <generator output dir> <openapi_files.bzl>
# Fails when openapi_files.bzl is not what write_manifest.sh writes for the generator's output.
set -euo pipefail

expected="${TEST_TMPDIR:-$(mktemp -d)}/openapi_files.bzl"
"$1" "$2" "$expected"
if ! diff "$3" "$expected" >&2; then
  echo "frontend/tools/openapi/openapi_files.bzl is stale: an API change added or removed a generated file." >&2
  echo "Run \`just -f frontend/justfile openapi-generate\` and commit frontend/tools/openapi/openapi_files.bzl." >&2
  exit 1
fi
