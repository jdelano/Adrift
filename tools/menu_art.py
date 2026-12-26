#!/usr/bin/env python3
"""Makes the companion mod's copy of the pack's key art: config/fml/adrift-loading.png scaled to 1280 x 720, as
mod/src/main/resources/assets/adrift/textures/gui/menu_art.png, which the mod draws behind menus in place of Minecraft's
panorama (client/MenuArt), and tools/update-jars.ico, the desktop icon of the players' updater (a square of the art
around the castaway on the raft). Run it whenever the key art changes. Needs Pillow.

    python3 tools/menu_art.py
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
ART = ROOT / "config/fml/adrift-loading.png"
OUT = ROOT / "mod/src/main/resources/assets/adrift/textures/gui/menu_art.png"
ICON = ROOT / "tools/update-jars.ico"
# The square of the art (left, top, size, in the art's own pixels) that the icon shows.
ICON_SQUARE = (150, 260, 560)

art = Image.open(ART).convert("RGB")
art.resize((1280, 720), Image.LANCZOS).save(OUT, optimize=True)
left, top, size = ICON_SQUARE
art.crop((left, top, left + size, top + size)).resize((256, 256), Image.LANCZOS).save(
    ICON, sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
print(f"{OUT.relative_to(ROOT)} and {ICON.relative_to(ROOT)} from {ART.relative_to(ROOT)}")
