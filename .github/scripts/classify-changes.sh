#!/usr/bin/env bash
#
# Which CI suites a change can affect. Reads changed paths, one per line, on
# stdin and prints `app=`, `api=` and `docs=` lines for $GITHUB_OUTPUT. The
# `changes` jobs of build-and-test.yml and app-ci.yml both take these three
# outputs from here (app-ci's `docs_only` and `only_workflows` stay its own).
#
# The first matching class in classify_path wins. A path no class lists counts
# as an API change, so a new build input runs everything until someone
# classifies it; no paths at all (the diff could not be computed) also runs
# everything.
#
# The file is safe to `source` (for unit testing): it defines functions and
# only runs `main` when executed directly.

ROOT_BUILD="${ROOT_BUILD:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)/BUILD.bazel}"

# Shared by every app build and every API build.
SHARED_RE='^(MODULE\.bazel(\.lock)?|\.bazelrc|\.bazelversion|\.bazelignore|flake\.(nix|lock))$|^(platforms|\.github/actions)/'
# Inert: no Bazel target, image or gated PR job reads these (the lint configs
# are read only by the always-on checks). Add a path only if that holds. The
# workflows are named one by one: an edit to build-and-test.yml must run the
# jobs it defines, and a new workflow may be one that it calls.
INERT_RE='^[^/]+\.md$|^\.claude/|^(eng\.yaml|\.commitlintrc\.yml|\.markdownlint\.yml|\.github/renovate\.json)$'
INERT_RE+='|^\.github/workflows/(claude|commit-hygiene|create-release|docker-publish|publish-[^/]*|readiness|release-dsp-js)\.yml$'

# exported_files — the quoted paths in the root BUILD.bazel's exports_files.
# A Bazel target can read these, wherever they sit in the tree.
exported_files() {
  sed 's/#.*//' "$ROOT_BUILD" \
    | awk '/exports_files\(/ { on = 1 } on { print } on && /\)/ { on = 0 }' \
    | { grep -o '"[^"]*"' || true; } | tr -d '"'
}

# classify_path <path> <exports> — print the class of one path: bazel-docs,
# app, shared, docs, inert or other. <exports> is exported_files' output.
classify_path() {
  local path="$1" exports="$2"
  if grep -qxF -- "$path" <<<"$exports"; then echo bazel-docs; return; fi
  if [[ "$path" == frontend/* || "$path" =~ ^\.github/workflows/app-[^/]*\.yml$ ]]; then echo app; return; fi
  if [[ "$path" =~ $SHARED_RE ]]; then echo shared; return; fi
  # A Bazel file under docs/ would make it a package whose targets other builds can read.
  if [[ "$path" == mkdocs.yml || ("$path" =~ ^docs/ && ! "$path" =~ (^|/)(BUILD|BUILD\.bazel|[^/]*\.bzl)$) ]]; then
    echo docs
    return
  fi
  if [[ "$path" =~ $INERT_RE ]]; then echo inert; return; fi
  echo other
}

# classify — read paths on stdin, print app=, api= and docs= lines.
classify() {
  local exports path app=false api=false docs=false seen=false
  exports="$(exported_files)"
  while IFS= read -r path; do
    [ -n "$path" ] || continue
    seen=true
    case "$(classify_path "$path" "$exports")" in
      app) app=true ;;
      shared) app=true api=true docs=true ;;
      docs) docs=true ;;
      bazel-docs | other) api=true docs=true ;;
      inert) ;;
    esac
  done
  if [ "$seen" = false ]; then app=true api=true docs=true; fi
  printf 'app=%s\napi=%s\ndocs=%s\n' "$app" "$api" "$docs"
}

if [ "${BASH_SOURCE[0]}" = "${0}" ]; then
  set -euo pipefail
  # An unreadable BUILD.bazel must fail the job (and so run everything), not empty the exports.
  [ -r "$ROOT_BUILD" ] || { echo "classify-changes: cannot read $ROOT_BUILD" >&2; exit 1; }
  classify
fi
