#!/usr/bin/env python3
"""Print a GitHub dependency-submission snapshot of the Maven dependencies that Bazel resolves.

Dependabot cannot read MODULE.bazel or maven_install.json, so the dependency-graph workflow sends
this snapshot to GitHub's dependency submission API; Dependabot then alerts on these dependencies.

Usage: maven-dependency-snapshot.py <maven_install.json> <MODULE.bazel>

A dependency is direct when MODULE.bazel names it, in maven.install's `artifacts` or in a
maven.artifact; every other entry of the lock file is indirect. Test-only libraries are not told
apart from runtime ones: the lock file does not record it.

The job, sha and ref come from the GitHub Actions environment (GITHUB_*).
"""

import json
import os
import re
import sys
from datetime import datetime, timezone

MANIFEST = "maven_install.json"


def coordinate(key: str) -> str:
    """`group:artifact`, without the packaging and classifier some lock-file keys carry."""
    return ":".join(key.split(":")[:2])


def purl(coord: str, version: str) -> str:
    group, artifact = coord.split(":")
    return f"pkg:maven/{group}/{artifact}@{version}"


def direct_coordinates(module_bazel: str) -> set[str]:
    named = {f"{g}:{a}" for g, a in re.findall(r'"([\w.\-]+):([\w.\-]+):[\w.\-]+"', module_bazel)}
    for block in re.findall(r"maven\.artifact\((.*?)\n\)", module_bazel, re.S):
        group = re.search(r'\bgroup\s*=\s*"([^"]+)"', block)
        artifact = re.search(r'\bartifact\s*=\s*"([^"]+)"', block)
        if group and artifact:
            named.add(f"{group.group(1)}:{artifact.group(1)}")
    return named


def resolved(lock: dict, direct: set[str]) -> dict:
    versions = {key: entry["version"] for key, entry in lock["artifacts"].items()}
    packages = {}
    for key, version in versions.items():
        deps = sorted(
            {purl(coordinate(d), versions[coordinate(d)]) for d in lock.get("dependencies", {}).get(key, [])}
        )
        packages[purl(key, version)] = {
            "package_url": purl(key, version),
            "relationship": "direct" if key in direct else "indirect",
            "dependencies": deps,
        }
    return packages


def main() -> None:
    lock_path, module_path = sys.argv[1], sys.argv[2]
    with open(lock_path) as f:
        lock = json.load(f)
    with open(module_path) as f:
        direct = direct_coordinates(f.read())
    env = os.environ
    snapshot = {
        "version": 0,
        "sha": env["GITHUB_SHA"],
        "ref": env["GITHUB_REF"],
        "job": {
            "correlator": f"{env['GITHUB_WORKFLOW']}_{env['GITHUB_JOB']}",
            "id": env["GITHUB_RUN_ID"],
            "html_url": f"{env['GITHUB_SERVER_URL']}/{env['GITHUB_REPOSITORY']}/actions/runs/{env['GITHUB_RUN_ID']}",
        },
        "detector": {
            "name": "dsp-api-maven-install",
            "version": "1.0.0",
            "url": f"{env['GITHUB_SERVER_URL']}/{env['GITHUB_REPOSITORY']}/blob/main/.github/scripts/maven-dependency-snapshot.py",
        },
        "scanned": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "manifests": {
            MANIFEST: {
                "name": MANIFEST,
                "file": {"source_location": MANIFEST},
                "resolved": resolved(lock, direct),
            }
        },
    }
    json.dump(snapshot, sys.stdout, indent=2)


if __name__ == "__main__":
    main()
