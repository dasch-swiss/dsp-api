#!/usr/bin/env bash
#
# Tests for pr-curation-reminder.sh.
#
# Needs bash and jq. gh is replaced by a stub on PATH that records its
# arguments and prints two commits, or fails when GH_STUB_FAIL is set.
#
# Run: bash .claude/hooks/pr-curation-reminder.test.sh   (or `just test-scripts`)

set -uo pipefail

HOOK="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/pr-curation-reminder.sh"
STUB_DIR="$(mktemp -d)"
trap 'rm -rf "$STUB_DIR"' EXIT
export GH_ARGS_FILE="$STUB_DIR/gh-args"

cat >"$STUB_DIR/gh" <<'EOF'
#!/usr/bin/env bash
printf '%s\n' "$*" >"$GH_ARGS_FILE"
[ -n "${GH_STUB_FAIL:-}" ] && exit 1
printf 'aaaaaaaaa docs(docs): first\nbbbbbbbbb docs(docs): second\n'
EOF
chmod +x "$STUB_DIR/gh"
export PATH="$STUB_DIR:$PATH"

PASS=0
FAIL=0

run_hook() {
  rm -f "$GH_ARGS_FILE"
  jq -cn --arg c "$1" '{tool_input: {command: $c}}' | bash "$HOOK"
}

# expect_silent "command"
expect_silent() {
  local out
  out=$(run_hook "$1")
  if [ -z "$out" ]; then PASS=$((PASS + 1)); else FAIL=$((FAIL + 1)); echo "FAIL: '$1' should be silent, got: $out"; fi
}

# expect_reminder "command" "expected gh args" [with-commits|no-commits]
expect_reminder() {
  local cmd="$1" want_args="$2" mode="${3:-with-commits}" out ctx got_args
  out=$(run_hook "$cmd")
  ctx=$(printf '%s' "$out" | jq -r '.hookSpecificOutput.additionalContext // ""' 2>/dev/null)
  got_args=$(cat "$GH_ARGS_FILE" 2>/dev/null)
  local ok=1
  case "$ctx" in *"read docs/commit-conventions.md and act on it"*) ;; *) ok=0 ;; esac
  printf '%s' "$out" | jq -e '.hookSpecificOutput.permissionDecision' >/dev/null 2>&1 && ok=0
  [ "$got_args" = "$want_args" ] || ok=0
  if [ "$mode" = with-commits ]; then
    case "$ctx" in *"bbbbbbbbb docs(docs): second"*) ;; *) ok=0 ;; esac
  else
    case "$ctx" in *"The PR's commits"*) ok=0 ;; esac
  fi
  if [ "$ok" -eq 1 ]; then PASS=$((PASS + 1)); else
    FAIL=$((FAIL + 1)); echo "FAIL: '$cmd' (gh args: '$got_args', context: $ctx)"
  fi
}

VIEW='--json commits --jq .commits[] | .oid[0:9] + " " + .messageHeadline'

expect_reminder 'gh pr ready' "pr view $VIEW"
expect_reminder 'gh pr ready 4505' "pr view 4505 $VIEW"
expect_reminder 'gh pr merge --rebase' "pr view $VIEW"
expect_reminder 'gh pr merge --rebase --subject "fix 12 things" 77' "pr view 77 $VIEW"
expect_reminder 'gh pr merge 5 -R dasch-swiss/dsp-api --rebase' "pr view 5 -R dasch-swiss/dsp-api $VIEW"
expect_reminder 'cd /tmp && gh pr ready 9 && echo done' "pr view 9 $VIEW"
expect_reminder '(gh pr merge 3)' "pr view 3 $VIEW"
expect_reminder $'git fetch\ngh pr ready 8' "pr view 8 $VIEW"
GH_STUB_FAIL=1 expect_reminder 'gh pr ready' "pr view $VIEW" no-commits

expect_silent 'gh pr ready --undo'
expect_silent 'gh pr ready 4505 --undo'
expect_silent 'gh pr create --draft --title x'
expect_silent 'gh pr view 4505'
expect_silent 'gh pr edit 4505 --body-file b.md'
expect_silent 'gh stack submit'
expect_silent 'git push'
expect_silent 'git commit -m "remind before `gh pr merge` and gh pr ready"'
expect_silent 'echo gh pr merge'

echo "pr-curation-reminder: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
