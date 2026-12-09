#!/usr/bin/env bash
# Writes the notes of the GitHub pre-release "next" and prints its title (REQ-NFR-005).
# Usage: prerelease-notes.sh <source-dir> <commit-sha> <app-version> <notes-file>
# <source-dir> is the checkout of the published commit, whose backlog gives the open version and
# its changes. Without an open version the notes say there are no changes towards one. Any other
# failure (backlog unreadable, changelog failing) exits non-zero with the reason on stderr.
set -euo pipefail

if [[ $# -ne 4 ]]; then
  echo "usage: $0 <source-dir> <commit-sha> <app-version> <notes-file>" >&2
  exit 2
fi
src=$1 sha=$2 app_version=$3 notes=$4
short=${sha:0:7}
backlog=(python3 "$src/.agents/tools/backlog.py")

if ! status=$("${backlog[@]}" status --json --no-fetch); then
  echo "error: cannot read the backlog to prepare the pre-release notes" >&2
  exit 1
fi
open_version=$(python3 -c 'import json, sys; v = json.load(sys.stdin)["versions"]; print(v[0]["version"] if v else "")' \
  <<<"$status")

if [[ -n "$open_version" ]]; then
  if ! changes=$("${backlog[@]}" changelog "$open_version"); then
    echo "error: cannot prepare the changelog of $open_version for the pre-release notes" >&2
    exit 1
  fi
  changes=$(sed '1{/^## /d}' <<<"$changes" | sed '/./,$!d')
fi

{
  echo "Pre-release automatica con l'APK release firmato dell'ultimo \`main\` (commit $sha), sostituita a ogni merge in \`main\`. Non è una versione rilasciata: le versioni stabili sono le altre release."
  echo
  echo "Versione dell'app: \`$app_version+main.$short\`; si installa come aggiornamento dell'app ufficiale."
  echo
  if [[ -n "$open_version" ]]; then
    echo "Modifiche dall'ultima versione rilasciata, verso $open_version:"
    echo
    echo "$changes"
  else
    echo "Nessuna versione aperta: non ci sono modifiche verso una versione aperta dall'ultima versione rilasciata."
  fi
} >"$notes"

echo "In sviluppo${open_version:+: $open_version} (main $short)"
