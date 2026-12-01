#!/usr/bin/env bash
# Usage: scripts/check-required-checks.sh [branch]
# Fails when a status check that the repository's rulesets require on the branch (main by default)
# has no job of that name in any workflow under .github/workflows/ (the app's jobs are in app-ci.yml,
# the API's in build-and-test.yml). A renamed job leaves its required check pending forever, which
# blocks every merge. Reads the rules that apply to the branch with the caller's `gh` login.
set -euo pipefail

BRANCH="${1:-main}"
REPO="$(gh repo view --json nameWithOwner --jq .nameWithOwner)"
WORKFLOWS="$(git rev-parse --show-toplevel)/.github/workflows"

required="$(gh api "repos/$REPO/rules/branches/$BRANCH" \
  --jq '.[] | select(.type == "required_status_checks") | .parameters.required_status_checks[].context')"
[ -n "$required" ] || { echo "check-required-checks: $REPO@$BRANCH requires no status check" >&2; exit 1; }
# A job without a `name` reports under its id.
jobs="$(for f in "$WORKFLOWS"/*.yml; do yq '.jobs | to_entries | .[] | (.value.name // .key)' "$f"; done)"

missing=0
while read -r check; do
  if grep -qxF "$check" <<<"$jobs"; then
    echo "ok: $check"
  else
    echo "check-required-checks: $REPO@$BRANCH requires \"$check\", which no job in .github/workflows/ is named" >&2
    missing=1
  fi
done <<<"$required"
exit "$missing"
