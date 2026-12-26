#!/usr/bin/env bash
# Builds the companion mod and the pack's CurseForge zip, and publishes both to the `downloads` branch.
#
#   tools/publish_downloads.sh "What's new in this version"
#
# The version is the pack's (tools/set_version.py sets it everywhere, the companion mod's too): bump it first. The
# branch gets adrift-<version>.jar and Adrift-<version>.zip next to the older ones, with a row in its README, and is
# pushed. A version already on the branch is never overwritten. Your working tree is left alone: the branch is checked
# out in a temporary git worktree. Lines in $RELEASE_COMMIT_TRAILER, if set, end the commit message.
#
# The zip is what the CurseForge app imports (Create Custom Profile, then Import). It doesn't carry the jar (see
# tools/pack_zip.py for why): update-profile.sh and tools/update-jars.ps1 take the newest jar from the branch.
set -euo pipefail

notes="${1:-}"
if [[ -z "$notes" ]]; then
    echo "usage: $0 \"what's new in this version\"" >&2
    exit 2
fi
if [[ "$notes" == *"|"* ]]; then
    echo "the notes go in a table, so they can't contain '|'" >&2
    exit 2
fi

root="$(git rev-parse --show-toplevel)"
cd "$root"
python3 tools/set_version.py >/dev/null || { echo "the versions differ: run python3 tools/set_version.py <version>" >&2; exit 1; }
prop() { sed -n "s/^$1=//p" mod/gradle.properties; }
version="$(prop mod_version)"
mc="$(prop minecraft_version)"
neo="$(prop neo_version)"
jar_name="adrift-${version}.jar"
zip_name="Adrift-${version}.zip"
branch=downloads

if ! git diff --quiet HEAD -- mod config mods shaderpacks pack.toml index.toml; then
    echo "warning: publishing uncommitted changes" >&2
fi

(cd mod && ./gradlew build)
jar="mod/build/libs/${jar_name}"
[[ -f "$jar" ]] || { echo "the build did not produce $jar" >&2; exit 1; }
python3 tools/refresh_index.py >/dev/null
if ! git diff --quiet HEAD -- index.toml pack.toml; then
    echo "warning: index.toml was out of date; refreshed it (commit it too)" >&2
fi

worktree="$(mktemp -d)"
cleanup() { git worktree remove --force "$worktree" >/dev/null 2>&1 || rm -rf "$worktree"; }
trap cleanup EXIT

if git fetch origin "$branch" 2>/dev/null; then
    git worktree add --force -B "$branch" "$worktree" FETCH_HEAD
else
    echo "creating the $branch branch"
    rmdir "$worktree"
    git worktree add --orphan -b "$branch" "$worktree"
fi

if [[ -f "$worktree/$jar_name" || -f "$worktree/$zip_name" ]]; then
    echo "version $version is already on $branch; bump it first (python3 tools/set_version.py <version>)" >&2
    exit 1
fi
cp "$jar" "$worktree/$jar_name"
python3 -I tools/pack_zip.py "$worktree/$zip_name"

readme="$worktree/README.md"
# The instructions are rewritten every time, so they stay current; the versions table below them is kept.
rows="$(awk 'seen && /^\|/ { print } /^\|---/ { seen = 1 }' "$readme" 2>/dev/null || true)"
cat > "$readme" <<'EOF'
# Adrift downloads

Ready-to-use files of [Adrift](https://github.com/jdelano/adrift), an ocean-survival modpack for Minecraft. This
branch holds only the downloads: the pack and its companion mod's source are on `main`.

## Installing the pack

1. In the top row of the table below, download both the **zip** (the pack) and the **jar** (its companion mod).
2. In the CurseForge app, choose **Create Custom Profile**, then **Import**, and pick the zip. CurseForge downloads
   the pack's mods and sets up Minecraft and NeoForge.
3. Put the jar in the new profile's `mods` folder (the profile's **...** menu, then **Open Folder**), then play.

On a computer with the repository, `./update-profile.sh` does step 3, and on the other players' Windows PCs the
PowerShell line in the repository's README does it. After that, there's no need to import again for each new
version: `./update-profile.sh` or the **Update Adrift** icon brings the profile up to date.

The jar is a separate download because Windows Defender flags a zip that carries it (as `Trojan:Script/Wacatac.H!ml`,
a machine-learning guess about a file nobody else has downloaded yet), though neither the zip nor the jar on its own is
flagged.

## Just the companion mod

To update the companion mod alone, put the newest jar in the profile's `mods` folder and delete any older
`adrift-*.jar` there. With two copies the game won't start. Everyone who plays together, the host included, needs the
same version.

## Versions

| Version | Minecraft | NeoForge | What's new | Pack | Companion mod |
|---|---|---|---|---|---|
EOF
row="| ${version} | ${mc} | ${neo} | ${notes} | [${zip_name}](https://github.com/jdelano/adrift/raw/downloads/${zip_name}) | [${jar_name}](https://github.com/jdelano/adrift/raw/downloads/${jar_name}) |"
# Newest first.
{ echo "$row"; [[ -z "$rows" ]] || echo "$rows"; } >> "$readme"

git -C "$worktree" add "$jar_name" "$zip_name" README.md
message=(-m "Adrift ${version} for Minecraft ${mc}" -m "$notes")
if [[ -n "${RELEASE_COMMIT_TRAILER:-}" ]]; then
    message+=(-m "$RELEASE_COMMIT_TRAILER")
fi
git -C "$worktree" commit "${message[@]}"
pushed=0
for attempt in 1 2 3 4; do
    if git -C "$worktree" push -u origin "$branch"; then
        pushed=1
        break
    fi
    sleep $((attempt * 2))
done
if (( ! pushed )); then
    echo "push failed; the commit is on the local $branch branch" >&2
    exit 1
fi
echo "published $zip_name and $jar_name to $branch"
