#!/usr/bin/env bash
# Regression test of scripts/prerelease-notes.sh (BUG-003): the notes of the pre-release "next"
# with and without an open version, and a real error. Runs on fake backlogs in a temporary
# folder, built with the backlog CLI of this repository; it publishes nothing on GitHub.
set -euo pipefail

root=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
notes_script="$root/scripts/prerelease-notes.sh"
sha=0123456789abcdef0123456789abcdef01234567
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
failures=0

fail() { echo "FAIL: $*" >&2; failures=$((failures + 1)); }
expect_contains() { grep -qF -- "$2" "$1" || fail "$3: '$2' missing in $(basename "$1")"; }
expect_absent() { if grep -qF -- "$2" "$1"; then fail "$3: unexpected '$2' in $(basename "$1")"; fi; }

# A fake project with only the backlog CLI and a store with one epic.
fake_project() {
  local dir="$work/$1"
  mkdir -p "$dir/.agents/tools"
  cp "$root/.agents/tools/backlog.py" "$dir/.agents/tools/"
  git -C "$dir" init --quiet
  python3 "$dir/.agents/tools/backlog.py" epic add --title Epic --scope Scope >/dev/null
  echo "$dir"
}

# 1. No open version, as after closing one: notes without changes, title without version.
dir=$(fake_project closed)
if title=$("$notes_script" "$dir" "$sha" 1.2.3 "$work/closed.md" 2>"$work/closed.err"); then
  [[ "$title" == "In sviluppo (main 0123456)" ]] || fail "no open version: title is '$title'"
  expect_contains "$work/closed.md" "commit $sha" "no open version"
  expect_contains "$work/closed.md" "1.2.3+main.0123456" "no open version"
  expect_contains "$work/closed.md" "non ci sono modifiche verso una versione aperta" "no open version"
  expect_absent "$work/closed.md" "## " "no open version"
else
  fail "no open version: exit $?, $(cat "$work/closed.err")"
fi

# 2. An open version with a done item: title and notes name the version and its changes.
dir=$(fake_project open)
backlog=(python3 "$dir/.agents/tools/backlog.py")
"${backlog[@]}" version add --goal Goal v0.4.0 >/dev/null
"${backlog[@]}" add --type TEC --title Uno --version v0.4.0 --epic EPIC-001 --priority P1 --criterion c >/dev/null
"${backlog[@]}" start --branch task/TEC-001-uno TEC-001 >/dev/null
"${backlog[@]}" done --outcome ok --changelog "Added: funzione uno di prova" TEC-001 >/dev/null
if title=$("$notes_script" "$dir" "$sha" 0.4.0 "$work/open.md" 2>"$work/open.err"); then
  [[ "$title" == "In sviluppo: v0.4.0 (main 0123456)" ]] || fail "open version: title is '$title'"
  expect_contains "$work/open.md" "commit $sha" "open version"
  expect_contains "$work/open.md" "Modifiche dall'ultima versione rilasciata, verso v0.4.0:" "open version"
  expect_contains "$work/open.md" "funzione uno di prova" "open version"
  expect_absent "$work/open.md" "## [Unreleased]" "open version"
  expect_absent "$work/open.md" "non ci sono modifiche" "open version"
else
  fail "open version: exit $?, $(cat "$work/open.err")"
fi

# 3. A real error (unreadable backlog): non-zero exit with the reason, no notes written.
dir=$(fake_project broken)
python3 "$dir/.agents/tools/backlog.py" version add --goal Goal v0.4.0 >/dev/null
echo "{broken" >"$dir/backlog/versions/v0.4.0.json"
if "$notes_script" "$dir" "$sha" 0.4.0 "$work/broken.md" >/dev/null 2>"$work/broken.err"; then
  fail "broken backlog: exit 0"
fi
expect_contains "$work/broken.err" "cannot be read" "broken backlog"
expect_contains "$work/broken.err" "cannot read the backlog" "broken backlog"
[[ ! -e "$work/broken.md" ]] || fail "broken backlog: notes written"

if ((failures)); then
  echo "prerelease-notes: $failures failure(s)" >&2
  exit 1
fi
echo "prerelease-notes: all tests passed"
