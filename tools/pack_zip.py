#!/usr/bin/env python3
"""Builds the pack's CurseForge zip, the file the CurseForge app imports (Create Custom Profile, then Import), as
`packwiz curseforge export` would, with the companion mod's jar added:

    manifest.json      Minecraft and NeoForge versions, and every mod and shader pack by its CurseForge project and file
    modlist.html       the same list, as links
    overrides/...      the pack's own files (config/ and the rest: every file in index.toml that isn't a .pw.toml)
    overrides/mods/    the companion mod's jar, which isn't on CurseForge

    python3 -I tools/pack_zip.py <companion mod jar> <zip to write>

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
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    jar, out = Path(sys.argv[1]), Path(sys.argv[2])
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
        z.write(jar, f"overrides/mods/{jar.name}")
    print(f"{out.name}: {len(files)} mods and shader packs from CurseForge, {len(overrides)} pack files, and {jar.name}")


if __name__ == "__main__":
    main()
