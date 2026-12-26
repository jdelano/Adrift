#!/usr/bin/env python3
"""Draws the companion mod's own textures (the anchor, the kelp bandage, salt specks for salt water's bucket and bottle,
and the thirst bar's droplets) into mod/src/main/resources/assets/adrift/textures. Change this script, not the PNGs,
then run it: python3 tools/textures.py"""
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "mod/src/main/resources/assets/adrift/textures"


def rgb(value, alpha=255):
    return ((value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF, alpha)


def save(image, path):
    target = OUT / path
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target)


def from_rows(rows, palette):
    """An image from rows of characters, each a key into palette ('.' is clear)."""
    assert all(len(row) == len(rows[0]) for row in rows), rows
    image = Image.new("RGBA", (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                image.putpixel((x, y), rgb(palette[ch]))
    return image


# ---------------------------------------------------------------- the thirst bar: a droplet, as the hunger bar's shank

DROP = [
    "....#....",
    "...#b#...",
    "..#bbb#..",
    ".#bhbbb#.",
    "#bhhbbbb#",
    "#bhbbbbd#",
    "#bbbbbdd#",
    ".#bbddd#.",
    "..#####..",
]


def droplet(fill_from):
    """The droplet, filled with water from column fill_from rightward (the bar empties from the left, as hunger's)."""
    image = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    for y, row in enumerate(DROP):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            if ch == "#":
                colour = 0x000000
            elif x < fill_from:
                colour = 0x282828
            else:
                colour = {"b": 0x2f7be0, "h": 0xc4e6ff, "d": 0x1c4f9c}[ch]
            image.putpixel((x, y), rgb(colour))
    return image


save(droplet(0), "gui/sprites/hud/thirst_full.png")
save(droplet(5), "gui/sprites/hud/thirst_half.png")
save(droplet(99), "gui/sprites/hud/thirst_empty.png")

# ---------------------------------------------------------------- salt: white specks drawn over the liquid

# Where the water shows in Minecraft's water bucket (rows 2 to 5) and potion bottle (rows 8 to 13).
BUCKET_SPECKS = [(5, 2), (9, 3), (4, 4), (7, 4), (11, 4), (8, 5)]
BOTTLE_SPECKS = [(8, 9), (6, 10), (10, 10), (8, 12), (6, 12)]
for name, specks in (("salt_bucket", BUCKET_SPECKS), ("salt_bottle", BOTTLE_SPECKS)):
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x, y in specks:
        image.putpixel((x, y), rgb(0xffffff, 230))
    save(image, f"item/{name}.png")

# ---------------------------------------------------------------- the kelp bandage: a roll of dried kelp tied with string

save(from_rows([
    "................",
    "................",
    "................",
    "................",
    "....kkkkkkkk....",
    "...kGGGsGGGgk...",
    "..kGgdGsGgdGgk..",
    "..kGdlGsGdlGgk..",
    "..kGgdGsGgdGgk..",
    "...kGGGsGGGgkk..",
    "....kkkkkkkkGk..",
    "...........kGGk.",
    "............kGk.",
    ".............k..",
    "................",
    "................",
], {"k": 0x1f2a14, "G": 0x56703a, "g": 0x3f552a, "d": 0x2e3f1e, "l": 0x7d9a55, "s": 0xd8c9a0}), "item/kelp_bandage.png")

# ---------------------------------------------------------------- flotsam: driftwood, plastic and scrap, and the hook

WOOD = {"k": 0x4a4339, "L": 0xc9bfa8, "l": 0xa39a86, "D": 0x7a705f}

# A bleached, weathered branch with a broken-off twig.
save(from_rows([
    "................",
    "................",
    ".............kk.",
    "............kLlk",
    "...........kLlDk",
    "..........kLlDk.",
    "......kk.kLlDk..",
    ".....kLlkLlDk...",
    "......kDLlDk....",
    ".......kLlDk....",
    "......kLlDk.....",
    ".....kLlDk......",
    "....kLlDk.......",
    "...kLlDk........",
    "..kLDDk.........",
    "...kk...........",
], WOOD), "item/driftwood.png")

# A crumpled pale-blue bottle with a red cap.
save(from_rows([
    "................",
    "................",
    "...........cc...",
    "..........cCCc..",
    "..........kCck..",
    ".........kHbk...",
    "........kHbbk...",
    ".......kHbbsk...",
    "......kHbbsk....",
    ".....kbHbssk....",
    "....kbbbbsk.....",
    "...kHbbbssk.....",
    "...kbbbssk......",
    "....kbssk.......",
    ".....kkk........",
    "................",
], {"k": 0x3c6e8c, "b": 0xa8d8ee, "H": 0xe6f6fc, "s": 0x78b4d2, "c": 0x8c2a1e, "C": 0xd94f3a}), "item/plastic.png")

# A bent sheet of grey metal, rivets and rust on it.
save(from_rows([
    "................",
    "................",
    "................",
    "...kkkkkk.......",
    "..kMMMMMMkk.....",
    "..kMhMMrMMMkk...",
    "..kMMMRMMoMMMk..",
    "..kMrMMMMMMhMk..",
    "...kMMMoMMRMMk..",
    "...kMMMMMMMMk...",
    "....kMRMhMMk....",
    "....kMMMMrk.....",
    ".....kkMMMk.....",
    ".......kkk......",
    "................",
    "................",
], {"k": 0x33363a, "M": 0x8a8f94, "h": 0xc4c9cc, "r": 0x9a5a32, "R": 0x6e3b20, "o": 0x5a5f63}), "item/scrap.png")

# The hook: three scrap prongs lashed with kelp to a driftwood shaft.
save(from_rows([
    "................",
    "...........mm...",
    "..........mMMm.m",
    "...........mMmmM",
    "......mm...mMMMm",
    ".....mMMm.mMMMm.",
    "......mMMmMMMm..",
    ".......mmGgMm...",
    "........gGgm....",
    ".......kLgGk....",
    "......kLlDk.....",
    ".....kLlDk......",
    "....kLlDk.......",
    "...kLlDk........",
    "..kLlDk.........",
    "...kk...........",
], {**WOOD, "m": 0x3a3d40, "M": 0x9aa0a5, "G": 0x56703a, "g": 0x3f552a}), "item/hook.png")

# ---------------------------------------------------------------- the anchor: a winch drum on an iron-bound block

WOOD = (0x5a3d22, 0x4a3019)
IRON, IRON_DARK, STEEL, HOLE = 0x6b6f75, 0x45484d, 0xc0c4ca, 0x14100c


def anchor_face(design, top):
    """A 16x16 texture with a 10x10 design where the block's 10-wide model face reads it (x 3..12; y 6..15 on the
    sides, 3..12 on top)."""
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    oy = 3 if top else 6
    for ly in range(10):
        for lx in range(10):
            if lx in (0, 9) or ly in (0, 9):
                colour = IRON_DARK if (lx + ly) % 3 == 0 else IRON
            else:
                colour = WOOD[(ly if top else lx) % 2]
            mark = design[ly][lx]
            if mark == "s":
                colour = STEEL
            elif mark == "i":
                colour = IRON_DARK
            elif mark == "o":
                colour = HOLE
            image.putpixel((3 + lx, oy + ly), rgb(colour))
    return image


save(anchor_face([
    "..........",
    "....ss....",
    "...s..s...",
    "..ssssss..",
    "....ss....",
    ".s..ss..s.",
    ".s..ss..s.",
    ".ssssssss.",
    "..ss..ss..",
    "..........",
], top=False), "block/anchor_side.png")
# Raised: the chain coiled on the drum.
save(anchor_face([
    "..........",
    "..iiiiii..",
    ".is....si.",
    ".i.siis.i.",
    ".i.s..s.i.",
    ".i.s..s.i.",
    ".i.siis.i.",
    ".is....si.",
    "..iiiiii..",
    "..........",
], top=True), "block/anchor_top.png")
# Dropped: the drum paid out, the chain running taut down through the hole.
save(anchor_face([
    "..........",
    "..iiiiii..",
    ".i......i.",
    ".i.oooo.i.",
    ".i.osso.i.",
    ".i.osso.i.",
    ".i.oooo.i.",
    ".i......i.",
    "..iiiiii..",
    "..........",
], top=True), "block/anchor_top_dropped.png")
print("textures written to", OUT)
