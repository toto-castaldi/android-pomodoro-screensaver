#!/usr/bin/env bash
# Publishes the signed release APK of a closed version vX.Y.Z on GitHub Releases, with the notes of its
# CHANGELOG.md section (REQ-NFR-005). Run after the release tag has been pushed (close-version skill), on the PC
# that holds the signing key. Fails before creating the release if the tag is not on origin, the version of the
# tag does not match, CHANGELOG.md has no section for it, a release with that tag already exists or the build fails.
set -euo pipefail

usage() { echo "usage: $0 vX.Y.Z" >&2; exit 2; }
[[ $# -eq 1 && $1 =~ ^v([0-9]+\.[0-9]+\.[0-9]+)$ ]] || usage
tag=$1
version=${BASH_REMATCH[1]}

root=$(git rev-parse --show-toplevel)
cd "$root"

command -v gh >/dev/null || { echo "error: gh (GitHub CLI) not found" >&2; exit 1; }
gh auth status >/dev/null 2>&1 || { echo "error: gh is not authenticated (gh auth login)" >&2; exit 1; }

git fetch --quiet origin "refs/tags/$tag:refs/tags/$tag" 2>/dev/null \
  || { echo "error: tag $tag not found on origin: push it first" >&2; exit 1; }
sha=$(git rev-parse "$tag^{commit}")
if gh release view "$tag" >/dev/null 2>&1; then
  echo "error: release $tag already exists on GitHub" >&2
  exit 1
fi

work=$(mktemp -d)
cleanup() { git worktree remove --force "$work/src" >/dev/null 2>&1 || true; rm -rf "$work"; }
trap cleanup EXIT

git worktree add --quiet --detach "$work/src" "$sha"
[[ -f local.properties ]] && cp local.properties "$work/src/"

app_version=$(sed -n 's/^app-version = "\(.*\)"/\1/p' "$work/src/gradle/libs.versions.toml")
if [[ "$app_version" != "$version" ]]; then
  echo "error: app-version of $tag is $app_version, not $version" >&2
  exit 1
fi

# The section "## [X.Y.Z] - date" of CHANGELOG.md, without its heading, up to the next "## " heading.
awk -v v="$version" '
  /^## / { if (found) exit; if (index($0, "## [" v "]") == 1) { found = 1; next } }
  found { print }
' "$work/src/CHANGELOG.md" | sed '/./,$!d' >"$work/notes.md"
if [[ ! -s "$work/notes.md" ]]; then
  echo "error: CHANGELOG.md of $tag has no section [$version]" >&2
  exit 1
fi

echo "Building the release APK of $tag (${sha:0:7})..."
if ! (cd "$work/src" && ./gradlew --quiet assembleRelease >"$work/build.log" 2>&1); then
  grep -A4 "What went wrong" "$work/build.log" | grep -vE "^> (Run with|Get more help)|^\* Try" >&2 \
    || tail -20 "$work/build.log" >&2
  echo "error: release build failed, no release created" >&2
  exit 1
fi

apk="$work/android-pomodoro-screensaver-$version.apk"
cp "$work/src/app/build/outputs/apk/release/app-release.apk" "$apk"

gh release create "$tag" "$apk" --verify-tag --title "$tag" --notes-file "$work/notes.md" --latest >/dev/null
gh release view "$tag" --json url,name,assets --jq '"\(.name)\n\(.url)\n" + (.assets | map(.name) | join("\n"))'
