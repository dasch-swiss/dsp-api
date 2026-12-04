#!/usr/bin/env bash
# PreToolUse (Bash) hook.
#
# Before `gh pr ready` (a draft leaves draft) or `gh pr merge`, remind Claude to
# curate the PR per docs/commit-conventions.md, and list the PR's commits. Working
# commits on a draft are expected; curating them is one step at the point the PR
# leaves draft or merges, so the hook fires only there.
#
# It does not run `just commit-lint`: that checks only the message format, the
# commit count and merge commits, the `Commit hygiene` CI check already runs it on
# every non-draft PR, and a local "passed" would suggest a curation it never checked.
#
# It never refuses a command. Without jq, or for any other command, it exits 0
# silently; when gh is missing or fails it gives the reminder without the commits.
set -u

command -v jq >/dev/null 2>&1 || exit 0

input=$(cat)
cmd=$(printf '%s' "$input" | jq -r '.tool_input.command // ""' 2>/dev/null) || exit 0

# Only `gh pr ready|merge` in command position (line start, or after ; & | or
# an opening parenthesis), so a mention inside a commit message does not count.
trigger='(^|[;&|(])[[:space:]]*gh[[:space:]]+pr[[:space:]]+(ready|merge)'
line=$(printf '%s\n' "$cmd" | grep -E "$trigger" | head -n1)
[ -n "$line" ] || exit 0
action=$(printf '%s' "$line" | grep -oE "$trigger" | head -n1 | grep -oE '(ready|merge)$')

# The words after `gh pr <action>` on that line, with quoted values blanked and
# cut at the next shell operator or closing parenthesis, so a quoted subject is
# never taken for the target.
rest=$(printf '%s' "$line" \
  | sed -E "s/.*gh[[:space:]]+pr[[:space:]]+${action}//; s/\"[^\"]*\"/''/g; s/'[^']*'/''/g; s/[;&|)].*//")

# `gh pr ready --undo` turns a PR back into a draft: nothing to curate.
case " $rest " in *" --undo "*) exit 0 ;; esac

# The target is the first word that is not a flag; a flag that takes a value
# consumes the next word. The scan goes on past the target to find `-R`.
target="" repo="" skip=""
set -f
for word in $rest; do
  if [ -n "$skip" ]; then
    [ "$skip" = repo ] && repo="$word"
    skip=""; continue
  fi
  case "$word" in
    -R|--repo) skip=repo ;;
    -t|--subject|-b|--body|-F|--body-file|-A|--author-email|--match-head-commit) skip=value ;;
    -*) ;;
    *) [ -z "$target" ] && target="$word" ;;
  esac
done
set +f

# Network calls get a 10 s limit where `timeout` exists (macOS has none by default).
with_timeout() {
  if command -v timeout >/dev/null 2>&1; then timeout 10 "$@"; else "$@"; fi
}

commits=""
if command -v gh >/dev/null 2>&1; then
  args=(pr view)
  [ -n "$target" ] && args+=("$target")
  [ -n "$repo" ] && args+=(-R "$repo")
  commits=$(with_timeout gh "${args[@]}" --json commits \
    --jq '.commits[] | .oid[0:9] + " " + .messageHeadline' 2>/dev/null) || commits=""
fi

context="Before \`gh pr ${action}\`: read docs/commit-conventions.md and act on it. Curate the history (Commit organization) and meet every line of Before a merge; CI checks only the message format and the commit count."
[ -n "$commits" ] && context="${context}

The PR's commits:
${commits}"

jq -cn --arg ctx "$context" '{hookSpecificOutput: {hookEventName: "PreToolUse", additionalContext: $ctx}}'
exit 0
