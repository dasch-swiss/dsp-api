#!/usr/bin/env bash
# Emits Bazel workspace status keys consumed by stamped rules (e.g. //tools/buildinfo
# and the image version/revision labels). Wired via `.bazelrc`
# `build --workspace_status_command=tools/workspace_status.sh`.
#
# STABLE_* keys land in bazel-out/stable-status.txt (a change re-triggers stamped
# consumers); everything else goes to volatile-status.txt. The version string below
# rewrites '+' to '-' because Docker tags reject '+'.
set -euo pipefail

commit="$(git rev-parse HEAD)"
short="$(git rev-parse --short HEAD)"
branch="$(git rev-parse --abbrev-ref HEAD)"
# --match keeps the imported app tags (dsp-app-v*, dsp-js-v*) out of the API's version.
describe="$(git describe --tag --match 'v[0-9]*' --dirty --abbrev=7 --always)"
# The app's image version (STABLE_APP_GIT_VERSION, stamped into frontend/apps/dsp-app/image's build.json),
# from its own release tags; no branch suffix: frontend/justfile's build_tag reads this key.
app_describe="$(git describe --tag --match 'dsp-app-v[0-9]*' --dirty --abbrev=7 --always)"

suffix=""
if [ "$branch" != "main" ] && [ "$branch" != "HEAD" ]; then
  suffix="-$(printf '%s' "$branch" | tr '/' '-')"
fi
version="${describe}${suffix}"
version="${version//+/-}"

# A fixed value per build (CI sets BUILD_TIME; local dev falls back to "dev"), so it
# stays stable within a build and does not needlessly bust the buildinfo cache.
build_time="${BUILD_TIME:-dev}"

# Image versions are NOT emitted here: fuseki comes from MODULE.bazel via the
# @dsp_image_versions module extension, and sipi is read from the pinned base
# image's OCI label (//tools/buildinfo:oci_config_label). This script is pure git.
echo "STABLE_GIT_VERSION ${version}"
echo "STABLE_APP_GIT_VERSION ${app_describe#dsp-app-}"
echo "STABLE_GIT_COMMIT ${commit}"
echo "STABLE_GIT_SHORT ${short}"
echo "STABLE_BUILD_TIME ${build_time}"
