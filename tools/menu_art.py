#!/usr/bin/env python3
"""Makes the companion mod's copy of the pack's key art: config/fml/adrift-loading.png scaled to 1280 x 720, as
mod/src/main/resources/assets/adrift/textures/gui/menu_art.png, which the mod draws behind menus in place of Minecraft's
panorama (client/MenuArt). Run it whenever the key art changes. Needs Pillow.

    python3 tools/menu_art.py
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
ART = ROOT / "config/fml/adrift-loading.png"
OUT = ROOT / "mod/src/main/resources/assets/adrift/textures/gui/menu_art.png"

Image.open(ART).convert("RGB").resize((1280, 720), Image.LANCZOS).save(OUT, optimize=True)
print(f"{OUT.relative_to(ROOT)} from {ART.relative_to(ROOT)}")
