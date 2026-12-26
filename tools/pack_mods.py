#!/usr/bin/env python3
"""Puts the pack's own mod jars (and shader packs) into the companion mod's dev run folders, so the in-game test runs
with the whole pack: `tools/raft_test.sh --pack` calls it. Each jar comes from the CurseForge CDN once, as the pack's
.pw.toml files name it, is checked against their hash, and is cached in mod/build/pack-mods.

    python3 -I tools/pack_mods.py          fills mod/run/mods, mod/run-server/mods and mod/run/shaderpacks, and copies
                                           the pack's config/ into both run folders, as an install would have it
    python3 -I tools/pack_mods.py --clear  empties them again (a plain test run, with the companion mod alone)
"""
import hashlib
import shutil
import sys
import tomllib
import urllib.parse
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CACHE = ROOT / "mod/build/pack-mods"
TARGETS = {"mods": [ROOT / "mod/run/mods", ROOT / "mod/run-server/mods"], "shaderpacks": [ROOT / "mod/run/shaderpacks"]}


def fetch(pw):
    """The cached file for a .pw.toml, downloading it first if needed."""
    target = CACHE / pw["filename"]
    algorithm, expected = pw["download"]["hash-format"], pw["download"]["hash"]
    if not target.exists() or hashlib.new(algorithm, target.read_bytes()).hexdigest() != expected:
        fid = pw["update"]["curseforge"]["file-id"]
        url = pw["download"].get("url") or "https://edge.forgecdn.net/files/%d/%d/%s" % (
            fid // 1000, fid % 1000, urllib.parse.quote(pw["filename"]))
        CACHE.mkdir(parents=True, exist_ok=True)
        urllib.request.urlretrieve(url, target)
        if hashlib.new(algorithm, target.read_bytes()).hexdigest() != expected:
            target.unlink()
            sys.exit(f"{pw['filename']}: the download doesn't match the pack's hash")
    return target


def main():
    clear = "--clear" in sys.argv
    for folder, targets in TARGETS.items():
        for target in targets:
            target.mkdir(parents=True, exist_ok=True)
            for old in target.iterdir():
                if old.suffix in (".jar", ".zip"):
                    old.unlink()
        if clear:
            continue
        count = 0
        for meta in sorted((ROOT / folder).glob("*.pw.toml")):
            with open(meta, "rb") as f:
                pw = tomllib.load(f)
            jar = fetch(pw)
            for target in targets:
                # a dedicated server leaves out client-only mods, as packwiz's server install does
                if target.parent.name == "run-server" and pw.get("side") == "client":
                    continue
                shutil.copy(jar, target / jar.name)
            count += 1
        print(f"{count} {folder} in {', '.join(str(t.relative_to(ROOT)) for t in targets)}")
    if not clear:
        for run in (ROOT / "mod/run", ROOT / "mod/run-server"):
            shutil.copytree(ROOT / "config", run / "config", dirs_exist_ok=True)
        print("the pack's config copied into mod/run and mod/run-server")
    if clear:
        print("run folders cleared of the pack's mods")


if __name__ == "__main__":
    main()
