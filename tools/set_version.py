#!/usr/bin/env python3
"""Sets the pack's version everywhere it's written down, so the game always shows the real one:

    pack.toml                                               what the pack is called and says it is
    config/fancymenu/customization/adrift_title_screen.txt  the title screen's top left corner
    config/bcc-common.json                                  Better Compatibility Checker: crash reports, and the
                                                            server list's warning when a server runs another version
    mod/gradle.properties                                   the companion mod's version: one version for both, as the
                                                            pack's zip carries the mod (tools/publish_downloads.sh)

    python3 tools/set_version.py 0.2.0     sets it (then run tools/refresh_index.py, or packwiz refresh)
    python3 tools/set_version.py           says what each file has, and fails if they differ
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
VERSION = r"\d+\.\d+\.\d+"
LINES = {
    ROOT / "pack.toml": re.compile(rf'^(version = ")({VERSION})(")$', re.M),
    ROOT / "config/fancymenu/customization/adrift_title_screen.txt": re.compile(rf"^(  source = Adrift )({VERSION})()$", re.M),
    ROOT / "config/bcc-common.json": re.compile(rf'^(    "value": ")({VERSION})(",?)$', re.M),
    ROOT / "mod/gradle.properties": re.compile(rf"^(mod_version=)({VERSION})()$", re.M),
}


def main():
    if len(sys.argv) > 1:
        version = sys.argv[1]
        if not re.fullmatch(VERSION, version):
            sys.exit(f"not a version: {version}")
        for path, line in LINES.items():
            text, count = line.subn(lambda m: m.group(1) + version + m.group(3), path.read_text())
            if count != 1:
                sys.exit(f"{path.relative_to(ROOT)}: expected one version line, found {count}")
            path.write_text(text)
        print(f"version {version}")
        return
    found = {}
    for path, line in LINES.items():
        match = line.search(path.read_text())
        found[path.relative_to(ROOT)] = match.group(2) if match else None
        print(f"{path.relative_to(ROOT)}: {found[path.relative_to(ROOT)]}")
    if len(set(found.values())) != 1 or None in found.values():
        sys.exit("the versions differ")


if __name__ == "__main__":
    main()
