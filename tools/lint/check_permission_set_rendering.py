#!/usr/bin/env python3
"""Fail if webapi main Scala code outside the allow-list names or renders permission sets.

Only `slice/resources/domain/PermissionSet.scala` and `slice/resources/repo/PermissionSetTriples.scala` render
or name a set, so no writer renders sets its own way (ARCH-MAP.md, component webapi-resources). Any line (comments
included) matching one of these, case-sensitively, fails:

- `grants(ChangeRights|Delete|Modify|View|ViewRestricted)`: the grant predicates (the Scala constants such as
  `GrantsView` start with a capital and do not match);
- `knora-base#PermissionSet`: the set class IRI;
- `permissionsets/v1/`: the set IRI namespace.

Allow-list: permission_set_rendering_allowlist.txt, one `<path>  # reason` per line. Only Scala sources are scanned
(the build exposes no other files); the .ttl files that name the vocabulary are outside the check. Wiring: see
//tools/lint:permission_set_rendering in tools/lint/BUILD.bazel.
"""
import argparse
import re
import sys

MAIN = "/src/main/"
PATTERN_RE = re.compile(r"grants(ChangeRights|Delete|Modify|View|ViewRestricted)|knora-base#PermissionSet|permissionsets/v1/")
HINT = "render permission sets through PermissionSetTriples (slice/resources/repo), never in a writer"


def read_allowlist(path):
    entries, errors = set(), []
    with open(path, encoding="utf-8") as f:
        for lineno, line in enumerate(f, start=1):
            body, _, reason = line.partition("#")
            tokens = body.split()
            if not tokens:
                continue
            if len(tokens) != 1 or not reason.strip():
                errors.append(f"{path}:{lineno}: malformed entry, expected `<path>  # reason`")
            else:
                entries.add(tokens[0])
    return entries, errors


def check(paths, allowed):
    errors = []
    for path in paths:
        if MAIN not in path or path in allowed:
            continue
        try:
            with open(path, encoding="utf-8") as f:
                for lineno, line in enumerate(f, start=1):
                    if PATTERN_RE.search(line):
                        errors.append(f"{path}:{lineno}: {line.strip()}")
        except (OSError, UnicodeDecodeError) as e:
            errors.append(f"{path}:0: cannot read as UTF-8 ({e})")
    return errors


def main(argv):
    parser = argparse.ArgumentParser()
    parser.add_argument("--allowlist", required=True)
    parser.add_argument("paths", nargs="*")
    args = parser.parse_args(argv[1:])
    allowed, errors = read_allowlist(args.allowlist)
    paths = [p for p in args.paths if MAIN in p]
    if not paths:
        errors.append("no main Scala source given; the check would pass vacuously")
    errors += check(paths, allowed)
    if errors:
        print(f"FAIL ({len(errors)} violation(s)): {HINT}.")
        for e in errors:
            print(f"  {e}")
        return 1
    print(f"OK: only the allow-listed files name permission sets ({len(paths)} Scala files checked).")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
