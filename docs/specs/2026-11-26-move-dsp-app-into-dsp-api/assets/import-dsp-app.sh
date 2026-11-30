#!/usr/bin/env bash
# Rebuild the integration branch: import the newest dsp-app main into frontend/,
# merge it into a branch cut from dsp-api main, replay the integration commits.
#
# Usage: import-dsp-app.sh <integration-branch>
# Run from a clean dsp-api checkout. The script checks out the branch it builds, so run a copy
# taken from the previous branch tip, never the file in the working tree:
#   git show origin/<branch>:docs/specs/2026-11-26-move-dsp-app-into-dsp-api/assets/import-dsp-app.sh > /tmp/import.sh
#   bash /tmp/import.sh <branch>
# (Before the branch exists, copy the file out of the working tree instead.)
# A replay conflict rerere cannot resolve stops the script: resolve it, `git cherry-pick --continue`
# (rerere records the resolution), then re-run the script from the start.
set -euo pipefail

branch="${1:?usage: import-dsp-app.sh <integration-branch>}"
lock_subject='build(build-toolchain): regenerate MODULE.bazel.lock after the frontend import'
# Pinned: imported SHAs must not change between runs, and filter-repo's output can change between versions.
filter_repo_version='a40bce548d2c'

# The checkout below replaces this file while bash is still reading it.
script_dir="$(cd "$(dirname "$0")" && pwd -P)"
top="$(cd "$(git rev-parse --show-toplevel)" && pwd -P)"
case "$script_dir/" in
  "$top"/*) echo "run a copy from outside the checkout (see Usage)" >&2; exit 1 ;;
esac
[ "$(git filter-repo --version)" = "$filter_repo_version" ] \
  || { echo "git filter-repo $filter_repo_version required, found $(git filter-repo --version)" >&2; exit 1; }
[ -z "$(git status --porcelain --untracked-files=no)" ] || { echo "working tree not clean" >&2; exit 1; }

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

git clone --single-branch --branch main https://github.com/dasch-swiss/dsp-app.git "$work/app"
# Some release tags (hotfixes, snapshots) point at commits outside main; a single-branch clone misses them.
git -C "$work/app" fetch --quiet --tags origin
# Imported messages refer to dsp-app PRs; a bare #NNN would link to the dsp-api PR with that number.
printf '%s\n' 'regex:(?<![\w/-])#([0-9]+)==>dasch-swiss/dsp-app#\1' > "$work/messages.txt"
git -C "$work/app" filter-repo --force \
  --to-subdirectory-filter frontend \
  --tag-rename 'v:dsp-app-v' \
  --replace-message "$work/messages.txt"
# Keep only release tags; the rename also catches stray names such as v.1.0.0-beta.1.
git -C "$work/app" for-each-ref --format='%(refname:short)' refs/tags \
  | { grep -vE '^(dsp-app|dsp-js)-v[0-9]+\.[0-9]+\.[0-9]+' || true; } \
  | while read -r t; do git -C "$work/app" tag -d "$t" >/dev/null; done

git fetch origin main
if git ls-remote --exit-code --heads origin "$branch" >/dev/null; then
  git fetch origin "$branch"
  old_tip="$(git rev-parse "origin/$branch")"
else
  old_tip=""
fi
git fetch --no-tags "$work/app" '+main:refs/import/dsp-app' \
  '+refs/tags/dsp-app-v*:refs/tags/dsp-app-v*' '+refs/tags/dsp-js-v*:refs/tags/dsp-js-v*'

git checkout -B "$branch" origin/main
git -c rerere.enabled=true merge --no-ff --allow-unrelated-histories refs/import/dsp-app \
  -m "build(frontend): import the dsp-app history into frontend/"

if [ -n "$old_tip" ]; then
  # The import merge is the only merge between dsp-api main and the old tip.
  [ "$(git rev-list --count --merges --first-parent "origin/main..$old_tip")" -eq 1 ] \
    || { echo "expected exactly one merge on $branch" >&2; exit 1; }
  merge="$(git rev-list --merges --first-parent "origin/main..$old_tip")"
  # Integration commits only; the lockfile commit is regenerated, never replayed.
  while read -r c; do
    [ "$(git log -1 --format=%s "$c")" = "$lock_subject" ] && continue
    git -c rerere.enabled=true -c rerere.autoupdate=true cherry-pick "$c" && continue
    # rerere replays a recorded resolution but the pick still stops; continue only when nothing is left unmerged.
    [ -z "$(git diff --name-only --diff-filter=U)" ] \
      || { echo "unresolved conflict in $(git log -1 --format=%h "$c"); see Usage" >&2; exit 1; }
    git -c core.editor=true cherry-pick --continue
  done < <(git rev-list --reverse --no-merges "$merge..$old_tip")
fi

bazel mod deps --lockfile_mode=update >/dev/null
git add MODULE.bazel.lock
git diff --cached --quiet || git commit -m "$lock_subject"

# The replayed rewrites cover only files that existed at the last run; app files added since must be caught here.
label_re='(^|[^[:alnum:]@:/])//(:|apps/|libs/|tools/|nginx[:/]|mocks[:/])'
hits="$(git grep -nE "$label_re" -- 'frontend/*BUILD.bazel' 'frontend/*.bzl' || true)"
# While frontend/MODULE.bazel exists, app labels are still relative to dsp-app's root, so the check is skipped.
if [ -n "$hits" ] && [ ! -f frontend/MODULE.bazel ]; then
  echo "$hits" >&2
  echo "stale app labels: fix them in a fix-up commit" >&2
  exit 1
fi

# A dsp-app release after the last run moves dsp-app's manifest past the root manifest's entry.
# Each pair: the package's path in the root manifest, then in dsp-app's own manifest.
for pair in frontend:. frontend/libs/dsp-js:libs/dsp-js; do
  c="${pair%%:*}" key="${pair#*:}"
  app="$(git show "refs/import/dsp-app:frontend/.release-please-manifest.json" | jq -r --arg k "$key" '.[$k]')"
  api="$(jq -r --arg k "$c" '.[$k] // empty' .github/release-please/manifest.json)"
  [ -z "$api" ] || [ "$app" = "$api" ] || { echo "manifest $c: dsp-app $app, root $api" >&2; exit 1; }
done

echo "Review, then: git push --force-with-lease origin $branch"
