#!/usr/bin/env python3
"""Writes the pack's index.toml and the index hash in pack.toml, as `packwiz refresh` does: every file in the repo that
.packwizignore doesn't leave out, with its SHA-256, and *.pw.toml files marked as metafiles. For machines without
packwiz (the cloud sessions); where packwiz is installed, `packwiz refresh` does the same.

    python3 tools/refresh_index.py
"""
import fnmatch
import hashlib
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ALWAYS_LEFT_OUT = {".git", "index.toml", "pack.toml"}


def ignore_patterns():
    patterns = []
    for line in (ROOT / ".packwizignore").read_text().splitlines():
        line = line.strip()
        if line and not line.startswith("#"):
            patterns.append(line)
    return patterns


def left_out(rel, patterns):
    if rel.split("/")[0] in ALWAYS_LEFT_OUT:
        return True
    for pattern in patterns:
        if pattern.endswith("/"):
            if rel == pattern[:-1] or rel.startswith(pattern):
                return True
        elif "/" in pattern:
            if fnmatch.fnmatch(rel, pattern):
                return True
        elif any(fnmatch.fnmatch(part, pattern) for part in rel.split("/")):
            return True
    return False


def main():
    patterns = ignore_patterns()
    files = sorted(p.relative_to(ROOT).as_posix() for p in ROOT.rglob("*") if p.is_file())
    files = [f for f in files if not left_out(f, patterns)]
    out = 'hash-format = "sha256"\n'
    for f in files:
        digest = hashlib.sha256((ROOT / f).read_bytes()).hexdigest()
        out += f'\n[[files]]\nfile = "{f}"\nhash = "{digest}"\n'
        if f.endswith(".pw.toml"):
            out += "metafile = true\n"
    (ROOT / "index.toml").write_text(out)
    pack = ROOT / "pack.toml"
    digest = hashlib.sha256(out.encode()).hexdigest()
    text = re.sub(r'(\[index\][^\[]*?hash = ")[0-9a-f]*(")', lambda m: m.group(1) + digest + m.group(2), pack.read_text())
    pack.write_text(text)
    print(f"{len(files)} files; index {digest}")


if __name__ == "__main__":
    main()
