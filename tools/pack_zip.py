#!/usr/bin/env python3
"""Builds the pack's CurseForge zip, the file the CurseForge app imports (Create Custom Profile, then Import), as
`packwiz curseforge export` would:

    manifest.json      Minecraft and NeoForge versions, and every mod and shader pack by its CurseForge project and file
    modlist.html       the same list, as links
    overrides/...      the pack's own files (config/ and the rest: every file in index.toml that isn't a .pw.toml)

    python3 -I tools/pack_zip.py <zip to write>

The companion mod's jar isn't in it: Windows Defender flags a zip that carries it (as Trojan:Script/Wacatac.H!ml, a
machine-learning guess about a new file nobody else has), though neither the jar nor the zip without it is flagged. The
jar is a download of its own, beside the zip on the downloads branch, which update-profile.sh and tools/update-jars.ps1
put in the profile.

tools/publish_downloads.sh calls it. Refresh index.toml first (tools/refresh_index.py): the zip takes what it lists.
"""
import html
import json
import sys
import tomllib
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    out = Path(sys.argv[1])
    pack = tomllib.loads((ROOT / "pack.toml").read_text())
    index = tomllib.loads((ROOT / "index.toml").read_text())
    files, links, overrides = [], [], []
    for entry in index["files"]:
        path = ROOT / entry["file"]
        if entry.get("metafile"):
            meta = tomllib.loads(path.read_text())
            if meta.get("side") == "server":
                continue
            cf = meta.get("update", {}).get("curseforge")
            if not cf:
                sys.exit(f"{entry['file']} isn't a CurseForge file, so the CurseForge zip can't list it")
            files.append({"projectID": cf["project-id"], "fileID": cf["file-id"], "required": True})
            links.append(f'<li><a href="https://www.curseforge.com/projects/{cf["project-id"]}">{html.escape(meta["name"])}</a></li>')
        else:
            overrides.append(entry["file"])
    manifest = {
        "minecraft": {
            "version": pack["versions"]["minecraft"],
            "modLoaders": [{"id": f"neoforge-{pack['versions']['neoforge']}", "primary": True}],
        },
        "manifestType": "minecraftModpack",
        "manifestVersion": 1,
        "name": pack["name"],
        "version": pack["version"],
        "author": pack.get("author", ""),
        "files": files,
        "overrides": "overrides",
    }
    out.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("manifest.json", json.dumps(manifest, indent=2) + "\n")
        z.writestr("modlist.html", "<ul>\n" + "\n".join(links) + "\n</ul>\n")
        for name in overrides:
            z.write(ROOT / name, f"overrides/{name}")
    print(f"{out.name}: {len(files)} mods and shader packs from CurseForge, and {len(overrides)} pack files")


if __name__ == "__main__":
    main()
