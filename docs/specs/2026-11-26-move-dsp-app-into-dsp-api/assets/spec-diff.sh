#!/usr/bin/env bash
# One-off comparison of two dsp-api OpenAPI specs (the vendored one and the one //modules/webapi:openapi_spec
# builds), for Phase 1 of the plan beside this folder. Prints what an app call site depends on and that differs:
# operations (path, method, operation id, tags) and the `required` list of each component schema.
# Leaves out what frontend/scripts/check-openapi-sync.sh's clean_spec leaves out: metadata, servers, descriptions,
# summaries, examples, and the backend-only /shacl/validate endpoint with its form schema.
#
# Usage: spec-diff.sh <old.yaml> <new.yaml>   ("<" lines are only in old, ">" lines only in new)
# Needs: yq (mikefarah, v4), diff.
set -euo pipefail

if [ $# -ne 2 ]; then
  echo "usage: $0 <old.yaml> <new.yaml>" >&2
  exit 2
fi

clean() {
  yq eval '
    del(.paths."/shacl/validate") |
    del(.components.schemas.ValidationFormData)
  ' "$1"
}

operations() {
  clean "$1" | yq eval '
    .paths | to_entries | .[] | .key as $path | .value | to_entries | .[] |
    select(.key == "get" or .key == "put" or .key == "post" or .key == "delete" or .key == "patch" or .key == "head" or .key == "options") |
    "op " + $path + " " + (.key | upcase) + " " + (.value.operationId // "-") + " [" + ((.value.tags // []) | join(",")) + "]"
  ' - | sort
}

required_lists() {
  clean "$1" | yq eval '
    (.components.schemas // {}) | to_entries | .[] |
    "required " + .key + " [" + ((.value.required // []) | sort | join(",")) + "]"
  ' - | sort
}

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

{ operations "$1"; required_lists "$1"; } >"$tmp/old"
{ operations "$2"; required_lists "$2"; } >"$tmp/new"

echo "old: $(grep -c '^op ' "$tmp/old") operations, $(grep -c '^required ' "$tmp/old") schemas"
echo "new: $(grep -c '^op ' "$tmp/new") operations, $(grep -c '^required ' "$tmp/new") schemas"
differences=$(diff "$tmp/old" "$tmp/new" | grep -E '^[<>]' || true)
echo "${differences:-no differences}"
