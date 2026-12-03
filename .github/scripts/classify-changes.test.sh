#!/usr/bin/env bash
#
# Tests for classify-changes.sh. Dependency-free: needs only bash.
#
# Run: bash .github/scripts/classify-changes.test.sh   (or `just test-scripts`)

set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SCRIPT="$SCRIPT_DIR/classify-changes.sh"
# shellcheck source=./classify-changes.sh disable=SC1091
source "$SCRIPT"

PASS=0
FAIL=0

# expect "desc" "<app> <api> <docs>" path... — runs the script on the paths, one per line.
expect() {
  local desc="$1" want="$2"; shift 2
  local got
  got="$(printf '%s\n' "$@" | bash "$SCRIPT" | sed 's/^[a-z]*=//' | tr '\n' ' ')"
  got="${got% }"
  if [ "$got" = "$want" ]; then
    PASS=$((PASS + 1))
  else
    FAIL=$((FAIL + 1))
    echo "FAIL: $desc: want app api docs = $want, got $got"
  fi
}

# --- One class at a time --------------------------------------------------

expect "docs page only runs the docs build"            "false false true"  docs/01-introduction/index.md
expect "mkdocs.yml is docs"                            "false false true"  mkdocs.yml
expect "maintenance file runs nothing"                 "false false false" eng.yaml
expect "root README is inert"                          "false false false" README.md
expect "a skill's markdown is inert"                   "false false false" .claude/skills/x/SKILL.md
expect "renovate config is inert"                      "false false false" .github/renovate.json
expect "a workflow without a PR job is inert"          "false false false" .github/workflows/commit-hygiene.yml
expect "Bazel-read docs file is an API input"          "false true true"   docs/03-endpoints/ingest.md
expect "a Bazel file under docs/ is an API input"      "false true true"   docs/BUILD.bazel
expect "a .bzl file under docs/ is an API input"       "false true true"   docs/x/defs.bzl
expect "module source"                                 "false true true"   modules/x
expect "tools/"                                        "false true true"   tools/x
expect "root justfile"                                 "false true true"   justfile
expect "a markdown file under test resources"          "false true true"   modules/webapi/src/test/resources/x/README.md
expect "build-and-test.yml runs its own jobs"          "false true true"   .github/workflows/build-and-test.yml
expect "a workflow no list names"                     "false true true"   .github/workflows/new.yml
expect "a publish workflow is inert"                   "false false false" .github/workflows/publish-docs.yml
expect "an unknown new root file"                      "false true true"   new-root-file.txt
expect "app source"                                    "true false false"  frontend/x
expect "app workflow"                                  "true false false"  .github/workflows/app-ci.yml
expect "MODULE.bazel is shared"                        "true true true"    MODULE.bazel
expect "MODULE.bazel.lock is shared"                   "true true true"    MODULE.bazel.lock
expect ".bazelrc is shared"                            "true true true"    .bazelrc
expect "flake.nix is shared"                           "true true true"    flake.nix
expect "platforms/ is shared"                          "true true true"    platforms/x
expect "a local action is shared"                      "true true true"    .github/actions/x/action.yml

# --- Mixed changes --------------------------------------------------------

expect "docs plus a maintenance file"                  "false false true"  docs/x eng.yaml
expect "docs plus a module"                            "false true true"   docs/x.md modules/y
expect "app plus docs"                                 "true false true"   frontend/x docs/y

# --- No paths -------------------------------------------------------------

test_zero_bytes() {
  local got
  got="$(bash "$SCRIPT" </dev/null | tr '\n' ' ')"
  [ "$got" = "app=true api=true docs=true " ]
}
if test_zero_bytes; then PASS=$((PASS + 1)); else FAIL=$((FAIL + 1)); echo "FAIL: zero bytes must run everything"; fi
# Both workflows print the list with printf '%s\n', so an empty diff arrives as one blank line.
expect "a single blank line runs everything"           "true true true"    ""

# --- Drift: every exported file is an API input ---------------------------

# A file the root BUILD.bazel exports can be read by any Bazel target, so a new
# entry under docs/ (or a root *.md) must not classify as docs-only or inert.
exports="$(exported_files)"
if [ -z "$exports" ]; then
  FAIL=$((FAIL + 1))
  echo "FAIL: no path read from the root BUILD.bazel's exports_files"
fi
while IFS= read -r f; do
  [ -n "$f" ] || continue
  expect "exported file $f" "false true true" "$f"
done <<<"$exports"

# --- Summary --------------------------------------------------------------

echo
echo "classify-changes tests: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
