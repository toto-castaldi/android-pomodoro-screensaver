#!/usr/bin/env bash
# Publishes the signed release APK of origin/main as the single GitHub pre-release "next"
# (REQ-NFR-005). Run after every merge pushed to main, on the PC that holds the signing key.
# Fails before touching the pre-release if main is not in sync with origin, the build fails or
# the notes cannot be prepared (scripts/prerelease-notes.sh).
set -euo pipefail

TAG=next
root=$(git rev-parse --show-toplevel)
cd "$root"

command -v gh >/dev/null || { echo "error: gh (GitHub CLI) not found" >&2; exit 1; }
gh auth status >/dev/null 2>&1 || { echo "error: gh is not authenticated (gh auth login)" >&2; exit 1; }

git fetch --quiet origin main
local_sha=$(git rev-parse main)
remote_sha=$(git rev-parse origin/main)
if [[ "$local_sha" != "$remote_sha" ]]; then
  echo "error: local main ($local_sha) differs from origin/main ($remote_sha): push or pull main first" >&2
  exit 1
fi
short=${remote_sha:0:7}

work=$(mktemp -d)
cleanup() { git worktree remove --force "$work/src" >/dev/null 2>&1 || true; rm -rf "$work"; }
trap cleanup EXIT

git worktree add --quiet --detach "$work/src" "$remote_sha"
[[ -f local.properties ]] && cp local.properties "$work/src/"

echo "Building the release APK of main $short..."
if ! (cd "$work/src" && ./gradlew --quiet assembleRelease "-Ppomodoro.versionNameSuffix=+main.$short" \
    >"$work/build.log" 2>&1); then
  grep -A4 "What went wrong" "$work/build.log" | grep -vE "^> (Run with|Get more help)|^\* Try" >&2 \
    || tail -20 "$work/build.log" >&2
  echo "error: release build failed, the pre-release is unchanged" >&2
  exit 1
fi

app_version=$(sed -n 's/^app-version = "\(.*\)"/\1/p' "$work/src/gradle/libs.versions.toml")
apk="$work/android-pomodoro-screensaver-$app_version+main.$short.apk"
cp "$work/src/app/build/outputs/apk/release/app-release.apk" "$apk"

if ! title=$("$work/src/scripts/prerelease-notes.sh" "$work/src" "$remote_sha" "$app_version" "$work/notes.md"); then
  echo "error: pre-release notes failed, the pre-release is unchanged" >&2
  exit 1
fi

echo "Moving tag $TAG to $short..."
git push --quiet --force origin "$remote_sha:refs/tags/$TAG"

if gh release view "$TAG" >/dev/null 2>&1; then
  gh release edit "$TAG" --title "$title" --notes-file "$work/notes.md" --prerelease --latest=false >/dev/null
  gh release view "$TAG" --json assets --jq '.assets[].name' | while read -r name; do
    gh release delete-asset "$TAG" "$name" --yes
  done
  gh release upload "$TAG" "$apk"
else
  gh release create "$TAG" "$apk" --verify-tag --title "$title" --notes-file "$work/notes.md" \
    --prerelease --latest=false >/dev/null
fi

gh release view "$TAG" --json url,name,assets --jq '"\(.name)\n\(.url)\n" + (.assets | map(.name) | join("\n"))'
