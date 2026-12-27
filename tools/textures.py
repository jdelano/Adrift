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

# ---------------------------------------------------------------- the Scarback: its boxes, as client/ScarbackModel builds them

def scarback():
    """The predator's 128x128 texture, painted face by face onto the model's boxes (sizes and offsets as in
    client/ScarbackModel): an olive-yellow back mottled dark, like a moray's, and scarred, sides fading to a cream belly,
    yellow eyes, teeth, ragged fins. Light enough to show through the sea from the raft: a darker one vanishes in it."""
    import random
    rng = random.Random(7)
    image = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    BACK, SIDE_TOP, SIDE_LOW, BELLY = 0x8a8a3e, 0x9a9748, 0xc4bc7c, 0xeee4b4
    SCAR, SPOT, FIN, FIN_RAY = 0xf2e6d4, 0x3e3818, 0x5a5426, 0x7a7236
    def mix(a, b, t):
        return tuple(round(((a >> s) & 255) * (1 - t) + ((b >> s) & 255) * t) for s in (16, 8, 0))
    def put(x, y, c):
        image.putpixel((x, y), c if isinstance(c, tuple) and len(c) == 4 else (*c, 255) if isinstance(c, tuple) else rgb(c))
    def rect(x0, y0, w, h, colour):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                put(x, y, colour(x - x0, y - y0, w, h))
    def back(x, y, w, h):
        if rng.random() < 0.22:
            return SPOT
        return rgb(BACK) if rng.random() < 0.8 else mix(BACK, SIDE_TOP, 0.5)
    def side(x, y, w, h):
        t = y / max(1, h - 1)
        c = mix(SIDE_TOP, SIDE_LOW, t * t)
        if rng.random() < 0.16 and t < 0.7:
            return SPOT
        return c
    def belly(x, y, w, h):
        return mix(BELLY, SIDE_LOW, 0.15) if rng.random() < 0.2 else rgb(BELLY)
    def box(u, v, w, h, d):
        rect(u + d, v, w, d, back)                 # top
        rect(u + d + w, v, w, d, belly)            # underside
        rect(u, v + d, d, h, side)                 # one side
        rect(u + d, v + d, w, h, side)             # front
        rect(u + d + w, v + d, d, h, side)         # other side
        rect(u + 2 * d + w, v + d, w, h, side)     # back end
    def scars(u, v, w, d, count):
        # Pale slashes across the top: old wounds.
        for _ in range(count):
            x, y = u + d + rng.randrange(w), v + rng.randrange(d)
            for step in range(rng.randint(2, 4)):
                if u + d <= x + step < u + d + w and v <= y + step < v + d:
                    put(x + step, y + step, SCAR)
    # Head (10x7x12 at 0,0) and jaw (9x3x11 at 0,19).
    box(0, 0, 10, 7, 12)
    scars(0, 0, 10, 12, 3)
    rect(22, 0, 10, 12, lambda x, y, w, h: rgb(0x6e2a2a))      # the mouth's roof
    for x in (13, 14, 19, 20):                                   # eyes, on the front
        put(x, 13, 0xe8c840)
    put(14, 14, 0xe8c840); put(19, 14, 0xe8c840)
    put(13, 14, 0x111111); put(20, 14, 0x111111)
    for x in range(12, 22, 2):                                   # upper teeth
        put(x, 18, 0xf2eee0)
    box(0, 19, 9, 3, 11)
    rect(11, 19, 9, 11, lambda x, y, w, h: rgb(0x7a3030))       # the mouth's floor
    for x in range(11, 20, 2):                                   # lower teeth
        put(x, 30, 0xf2eee0)
    # Body segments.
    for (w, h), (u, v) in zip([(10, 9), (9, 8), (8, 7), (7, 6), (6, 5), (4, 4)], [(44, 0), (44, 21), (0, 41), (44, 41), (0, 60), (40, 60)]):
        box(u, v, w, h, 12)
        scars(u, v, w, 12, 4)
    # Tail fin (0x8x10 at 88,0): both faces, ragged at the back.
    for x0 in (88, 98):
        for y in range(10, 18):
            for x in range(10):
                edge = 10 - abs(y - 13.5) * 0.9
                if x < edge:
                    put(x0 + x, y, FIN_RAY if (y - 10) % 3 == 0 else FIN)
    # Dorsal fins (0x3x12 at 88,18): both faces, sawtoothed.
    for x0 in (88, 100):
        for x in range(12):
            for y in range(3):
                if y >= (x % 4) // 2:
                    put(x0 + x, 30 + y, FIN if y else FIN_RAY)
    return image

save(scarback(), "entity/scarback.png")

# ---------------------------------------------------------------- the reinforced raft plank's straps, and the flotsam net

def straps():
    """Iron straps bolted round a raft plank (drawn over its own spruce textures): two bands with rivets, clear between."""
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for band in (2, 11):
        for y in (band, band + 1, band + 2):
            for x in range(16):
                shade = 0x5b6066 if y == band + 2 else 0x7d848b if y == band else 0x6b7178
                image.putpixel((x, y), rgb(shade))
        for x in (2, 7, 13):
            image.putpixel((x, band + 1), rgb(0xb8bec4))
    return image

save(straps(), "block/reinforced_straps.png")

def net():
    """A net of kelp cord on a driftwood frame: a light wooden border, a diamond mesh, holes you can see through."""
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i in range(16):
        for (x, y) in ((i, 0), (i, 15), (0, i), (15, i)):
            image.putpixel((x, y), rgb(0xb7ad94 if (x + y) % 3 else 0x8f866f))
    for y in range(1, 15):
        for x in range(1, 15):
            if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                image.putpixel((x, y), rgb(0x55693a if (x * 7 + y) % 5 else 0x3e5129))
    return image

save(net(), "block/flotsam_net.png")

# ---------------------------------------------------------------- the still's water: pale and flecked while salt, clear blue once fresh

def still_water(base, light, fleck):
    import random
    rng = random.Random(base)
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            r = rng.random()
            image.putpixel((x, y), rgb(fleck if fleck and r < 0.07 else light if r < 0.25 else base))
    return image

save(still_water(0xa9c9dc, 0xc4dceb, 0xf4f8fa), "block/still_water_salt.png")
save(still_water(0x3a6fd8, 0x5a8ae4, None), "block/still_water_fresh.png")

# ---------------------------------------------------------------- the sail's makings: kelp rope, sailcloth

save(from_rows([
    "................",
    "................",
    ".....kkkk.......",
    "....kGgGgk......",
    "...kgk..kGk.....",
    "...kGk...kgk....",
    "....kGk..kGk....",
    ".....kgGgGk.....",
    "......kGgGk.....",
    ".....kgk.kGk....",
    "....kGk...kgk...",
    "....kgk...kGk...",
    ".....kGgGgGk....",
    "......kkkkk.....",
    "................",
    "................",
], {"k": 0x2a3318, "G": 0x5e6e34, "g": 0x47552a}), "item/kelp_rope.png")

save(from_rows([
    "................",
    "................",
    "..kkkkkkkkkkkk..",
    "..kWWWWWWWWWWk..",
    "..kWwWWWWWWwWk..",
    "..kbbbbbbbbbbk..",
    "..kWWWWWWWWWWk..",
    "..kWWWwWWwWWWk..",
    "..kWWWWWWWWWWk..",
    "..kbbbbbbbbbbk..",
    "..kWWWWWWWWWWk..",
    "..kwWWWWWWWWwk..",
    "..kWWWWWWWWWWk..",
    "..kkkkkkkkkkkk..",
    "................",
    "................",
], {"k": 0x6b6a60, "W": 0xe9e6d8, "w": 0xd2cfbf, "b": 0x5e6e34}), "item/sailcloth.png")

# The hook's coil: the line it was thrown from, coiled in the hand while the hook is out (the line runs from it).
save(from_rows([
    "................",
    "................",
    "................",
    ".....kkkkkk.....",
    "...kkSsSSsSkk...",
    "..kSsSkkkkSsSk..",
    "..kSSk....kSSk..",
    ".kSsk......ksSk.",
    ".kSSk......kSSk.",
    ".kSsk......ksSk.",
    "..kSSk....kSSk..",
    "..kSsSkkkkSsSk..",
    "...kkSsSSsSkkS..",
    ".....kkkkkk.kS..",
    ".............kS.",
    "..............k.",
], {"k": 0x3b3225, "S": 0xd8cfb4, "s": 0xa89e84}), "item/hook_coil.png")

# ---------------------------------------------------------------- bite marks on a raft plank: the eel's teeth, worse each bite

def bites(level):
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    dark, splinter = (40, 30, 20, 255), (196, 170, 120, 255)
    # Rows of tooth marks from the plank's edge, more of them each bite, and splinters lifting by them.
    marks = [(1, 2), (4, 3), (7, 2), (10, 3), (13, 2), (2, 9), (5, 10), (8, 9), (11, 10), (14, 9), (3, 14), (9, 13), (12, 14)]
    for i, (x, y) in enumerate(marks[: 4 + 3 * level]):
        for dy in range(level + 1):
            if 0 <= y + dy < 16:
                image.putpixel((x, y + dy), dark)
        if x + 1 < 16 and y > 0:
            image.putpixel((x + 1, y - 1), splinter)
    if level >= 2:
        for x in range(2, 14):
            if x % 3 != 0:
                image.putpixel((x, 6 + (x % 2)), dark)
    if level >= 3:
        for y in range(1, 15):
            image.putpixel((7 + (y % 3 == 0), y), dark)
    return image


for level in (1, 2, 3):
    save(bites(level), f"block/plank_bites_{level}.png")

# ---------------------------------------------------------------- a salvaged plan: a weathered sheet with a drawing, tied with kelp

save(from_rows([
    "................",
    "..kkkkkkkkkkk...",
    "..kPPPPPPPPPkk..",
    "..kPbbbbPPPPPk..",
    "..kPbPPbPPbbPk..",
    "..kPbbbbPPbPPk..",
    "..kPPbPPPPbbPk..",
    "..kPPbPPPPPPPk..",
    ".gggggggggggggg.",
    "..kPPbbbbbPPPk..",
    "..kPPbPPPbPPPk..",
    "..kPPbbbbbPPPk..",
    "..kPPPPPPPPPPk..",
    "..kkPPPPPPPPkk..",
    "...kkkkkkkkkk...",
    "................",
], {"k": 0x6b5a3a, "P": 0xe6dcc0, "b": 0x3d5a8a, "g": 0x56703a}), "item/plan.png")

# ---------------------------------------------------------------- the eel's meat: a thick steak of it, raw and cooked

EEL_STEAK = [
    "................",
    "................",
    "......kkkk......",
    "....kkFFFFkk....",
    "...kFFfFFFFFk...",
    "..kFFFFFFfFFFk..",
    "..kFfFFSSFFFFk..",
    ".kFFFFSWWSFFFFk.",
    ".kFFFFSWWSFfFFk.",
    ".kFfFFFSSFFFFFk.",
    "..kFFFFFFFFfFk..",
    "..kkFFfFFFFFkk..",
    "....kkFFFFkk....",
    "......kkkk......",
    "................",
    "................",
]
save(from_rows(EEL_STEAK, {"k": 0x6a3a3a, "F": 0xd98c8c, "f": 0xc27272, "S": 0xbfb5a8, "W": 0xf0ece4}), "item/raw_eel.png")
save(from_rows(EEL_STEAK, {"k": 0x3d2414, "F": 0xa86a3c, "f": 0x8a5230, "S": 0xd8c8a8, "W": 0xf0e6d0}), "item/cooked_eel.png")

# ---------------------------------------------------------------- the iron hook: iron prongs bound with rope to a stick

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
], {**WOOD, "m": 0x45484c, "M": 0xdcdfe2, "G": 0xc8ad7a, "g": 0x8e7448}), "item/iron_hook.png")

# ---------------------------------------------------------------- the chart table's top: a sea chart pinned to the planks

save(from_rows([
    "wwwwwwwwwwwwwwww",
    "wPPPPPPPPPPPPPPw",
    "wPPPPPccPPPPPPPw",
    "wPPPPcGGcPPPbPPw",
    "wPPPPcGGGcPPPPPw",
    "wPPPPPcGcPPPPPPw",
    "wPPbPPPcPPPPPPPw",
    "wPPPPPPPPPPrPPPw",
    "wPPPPPPPPPrRrPPw",
    "wPPPPbPPPPPrPPPw",
    "wPPPPPPPPPPPPPPw",
    "wPPccPPPPPPbPPPw",
    "wPcGGcPPPPPPPPPw",
    "wPPccPPPPPPPPPPw",
    "wPPPPPPPPPPPPPPw",
    "wwwwwwwwwwwwwwww",
], {"w": 0x6b4f2e, "P": 0xe6dcc0, "c": 0x8a7a55, "G": 0x7a9a4a, "b": 0x3d5a8a, "r": 0xa03a2a, "R": 0xd8a03a}), "block/chart_table_top.png")

# ---------------------------------------------------------------- the diving mask: a copper hood with a round glass faceplate

save(from_rows([
    "................",
    ".....kkkkkk.....",
    "...kkCCCCCCkk...",
    "..kCCcccccCCCk..",
    "..kCcGGGGGGcCk..",
    ".kCcGgGGGGGGcCk.",
    ".kCcGGgGGGGGcCk.",
    ".kCcGGGGGGGGcCk.",
    ".kCcGGGGGGGGcCk.",
    ".kCcGGGGGGGGcCk.",
    "..kCcGGGGGGcCk..",
    "..kCCcccccCCCk..",
    "...kCCrCCrCCk...",
    "....kkkkkkkk....",
    "......RRRR......",
    ".....R....R.....",
], {"k": 0x5a3418, "C": 0xc87b4a, "c": 0x8f4f2c, "G": 0x9cc8d8, "g": 0xe8f4f8, "r": 0xe0b070, "R": 0x56703a}), "item/diving_mask.png")


def diving_mask_worn():
    """The mask as worn (the armour layer's head, 64 by 32): copper all round, the faceplate's glass in front."""
    image = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    copper, dark, glass, shine, rivet = rgb(0xc87b4a), rgb(0x8f4f2c), rgb(0x9cc8d8, 200), rgb(0xe8f4f8, 220), rgb(0xe0b070)
    # The head's faces: top (8,0), bottom (16,0), right (0,8), front (8,8), left (16,8), back (24,8), each 8 by 8.
    for ox, oy in ((8, 0), (16, 0), (0, 8), (8, 8), (16, 8), (24, 8)):
        for x in range(8):
            for y in range(8):
                image.putpixel((ox + x, oy + y), dark if x in (0, 7) or y in (0, 7) else copper)
    for x in range(2, 6):
        for y in range(2, 6):
            image.putpixel((8 + x, 8 + y), shine if (x, y) == (2, 2) else glass)
    for x, y in ((1, 1), (6, 1), (1, 6), (6, 6)):
        image.putpixel((8 + x, 8 + y), rivet)
    return image


def diving_mask_overlay():
    """What the wearer sees: the faceplate's round rim, copper, with its rivets; clear glass inside."""
    size = 256
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for x in range(size):
        for y in range(size):
            dx, dy = (x - size / 2) / (size * 0.48), (y - size / 2) / (size * 0.44)
            d = (dx * dx + dy * dy) ** 0.5
            if d > 1.0:
                image.putpixel((x, y), rgb(0x5a3418, 255) if d > 1.08 else rgb(0xc87b4a, 255))
            elif d > 0.9:
                image.putpixel((x, y), rgb(0x9cc8d8, int((d - 0.9) * 600)))
    import math
    for i in range(12):
        a = i * math.pi / 6
        cx, cy = size / 2 + math.cos(a) * size * 0.5, size / 2 + math.sin(a) * size * 0.46
        for x in range(int(cx) - 3, int(cx) + 4):
            for y in range(int(cy) - 3, int(cy) + 4):
                if 0 <= x < size and 0 <= y < size and (x - cx) ** 2 + (y - cy) ** 2 <= 9:
                    image.putpixel((x, y), rgb(0xe0b070))
    return image


save(diving_mask_worn(), "entity/equipment/humanoid/diving_mask.png")
save(diving_mask_overlay(), "misc/diving_mask.png")

# ---------------------------------------------------------------- the fish trap: a cage of sticks bound with kelp rope

save(from_rows([
    "kk...k....k...kk",
    "kWRRRWRRRRWRRRWk",
    ".W...W....W...W.",
    ".W...W....W...W.",
    ".WRRRWRRRRWRRRW.",
    ".W...W....W...W.",
    ".W...W....W...W.",
    "kWRRRWRRRRWRRRWk",
    ".W...W....W...W.",
    ".W...W....W...W.",
    ".WRRRWRRRRWRRRW.",
    ".W...W....W...W.",
    ".W...W....W...W.",
    "kWRRRWRRRRWRRRWk",
    "kWWWWWWWWWWWWWWk",
    "kk............kk",
], {"k": 0x4a3a25, "W": 0x8a6a42, "R": 0x56703a}), "block/fish_trap_side.png")
save(from_rows([
    "WWWWWWWWWWWWWWWW",
    "W....R....R....W",
    "W....R....R....W",
    "W....R....R....W",
    "WRRRRWRRRRWRRRRW",
    "W....R....R....W",
    "W....R....R....W",
    "W....R....R....W",
    "W....R....R....W",
    "WRRRRWRRRRWRRRRW",
    "W....R....R....W",
    "W....R....R....W",
    "W....R....R....W",
    "W....R....R....W",
    "W....R....R....W",
    "WWWWWWWWWWWWWWWW",
], {"W": 0x8a6a42, "R": 0x56703a}), "block/fish_trap_top.png")

# ---------------------------------------------------------------- the sail's icon: a mast and yard, the sheet hung from it

save(from_rows([
    ".......kk.......",
    ".wwwwwwwwwwwwww.",
    "..SSSSSkkSSSSS..",
    "..SssSSkkSSssS..",
    "..SSSSSkkSSSSS..",
    "..SsSSSkkSSSsS..",
    "..SSSSSkkSSSSS..",
    "..SSsSSkkSSsSS..",
    "..SSSSSkkSSSSS..",
    "..SSSSSkkSSSSS..",
    "..SsSSSkkSSSsS..",
    "..SSSSSkkSSSSS..",
    ".......kk.......",
    ".......kk.......",
    "......kkkk......",
    ".....kkkkkk.....",
], {"k": 0x6b5a3a, "w": 0x8a7448, "S": 0xeeeae0, "s": 0xcfcabb}), "item/sail.png")

# ---------------------------------------------------------------- a message in a bottle: a corked bottle, a rolled letter inside

save(from_rows([
    "................",
    "........cc......",
    ".......kcck.....",
    ".......kGGk.....",
    "......kGwwGk....",
    ".....kGwPPwGk...",
    "....kGwPpPPGk...",
    "....kGPPpPPwGk..",
    "....kGPPpPPwGk..",
    "....kGwPpPPwGk..",
    "....kGwPPpPwGk..",
    "....kGwPPpPGk...",
    ".....kGwwwGk....",
    "......kkkkk.....",
    "................",
    "................",
], {"k": 0x2f4a3a, "G": 0x8fc9a8, "w": 0xd6efe2, "P": 0xe8dcb8, "p": 0xb8a882, "c": 0x8a6a42}), "item/message_bottle.png")

# ---------------------------------------------------------------- the cup: carved driftwood, empty, with seawater, with fresh water

def cup(water):
    rows = [
        "................",
        "................",
        "................",
        "...kkkkkkkkkk...",
        "...kLLLLLLLLk...",
        "...klWWWWWWlkkk.",
        "...klWWWWWWlk.k.",
        "...klWWWWWWlk.k.",
        "...kLlWWWWlLk.k.",
        "...kLlllllllkkk.",
        "...kLLlllllLk...",
        "....kLLlllLk....",
        "....kDDDDDDk....",
        ".....kkkkkk.....",
        "................",
        "................",
    ]
    return rows, {**WOOD, "W": water}


for name, water in [("cup", 0x5a5040), ("seawater_cup", 0x2f6f9e), ("fresh_water_cup", 0x58b8d8)]:
    rows, palette = cup(water)
    save(from_rows(rows, palette), f"item/{name}.png")

# ---------------------------------------------------------------- the hammer: a scrap-metal head across a driftwood handle

def hammer():
    rows = []
    for y in range(16):
        row = ""
        for x in range(16):
            u, v = x - y, x + y  # along the handle (up and to the right), and across it
            c = "."
            if 2 <= u <= 8 and 8 <= v <= 22:
                c = "k" if u in (2, 8) or v in (8, 9, 21, 22) else ("h" if u == 7 else "M")
                if c == "M" and (x * 7 + y * 3) % 11 == 0:
                    c = "r"
            elif v in (15, 16) and -12 <= u < 2:
                c = "L" if v == 15 else "D"
            elif v in (14, 17) and -12 <= u < 2:
                c = "k"
            row += c
        rows.append(row)
    return rows


save(from_rows(hammer(), {**WOOD, "M": 0x8a8f94, "h": 0xc4c9cc, "r": 0x9a5a32}), "item/hammer.png")

# ---------------------------------------------------------------- carbon alloy: the infuser's, black with a blue sheen

CARBON = {"k": 0x111316, "M": 0x2a2f36, "h": 0x5a7a9a, "r": 0x3a4a5a}
save(from_rows([
    "................",
    "................",
    "................",
    "................",
    "....kkkkkkkk....",
    "...kMhhhhhhMk...",
    "..kMhMMMMMMMMk..",
    ".kMMMMMrMMMMMMk.",
    ".kMMMMMMMMMrMMk.",
    ".kkMMMMMMMMMMkk.",
    "..kkkkkkkkkkkk..",
    "................",
    "................",
    "................",
    "................",
    "................",
], CARBON), "item/carbon_alloy_ingot.png")
save(from_rows(hammer(), {**WOOD, "M": 0x2a2f36, "h": 0x5a7a9a, "r": 0x3a4a5a}), "item/carbon_hammer.png")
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
], {**WOOD, "m": 0x111316, "M": 0x5a7a9a, "G": 0xc8ad7a, "g": 0x8e7448}), "item/carbon_hook.png")

# ---------------------------------------------------------------- carbon steel: the infuser's first step's nugget

save(from_rows([
    "................",
    "................",
    "................",
    "................",
    "................",
    "......kkkk......",
    ".....kMhhMk.....",
    "....kMhMMMMk....",
    "....kMMMrMMk....",
    "....kkMMMMkk....",
    ".....kkkkkk.....",
    "................",
    "................",
    "................",
    "................",
    "................",
], {"k": 0x1c2026, "M": 0x5e6a78, "h": 0xb4c4d4, "r": 0x46525e}), "item/carbon_steel_nugget.png")


def infuser_screen():
    """The infuser's screen (176 by 166 of 256 by 256), drawn as Minecraft's are: the panel, its slots, the bar's frame
    between the upper slot and the lower, the arrow, the output's big slot, and the inventory's slots."""
    image = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    W, H = 176, 166
    panel, light, shadow, edge = rgb(0xC6C6C6), rgb(0xFFFFFF), rgb(0x555555), rgb(0x000000)
    for x in range(W):
        for y in range(H):
            corner = (x in (0, W - 1) and y in (0, 1, H - 2, H - 1)) or (y in (0, H - 1) and x in (0, 1, W - 2, W - 1))
            if corner:
                continue
            if x == 0 or y == 0 or x == W - 1 or y == H - 1:
                c = edge
            elif x <= 2 and y <= H - 4 or y <= 2 and x <= W - 4:
                c = light
            elif x >= W - 3 or y >= H - 3:
                c = shadow
            else:
                c = panel
            image.putpixel((x, y), c)

    def frame(x0, y0, w, h, inner=rgb(0x8B8B8B)):
        for x in range(x0, x0 + w):
            for y in range(y0, y0 + h):
                top_left = x == x0 or y == y0
                bottom_right = x == x0 + w - 1 or y == y0 + h - 1
                image.putpixel((x, y), rgb(0x373737) if top_left and not (x == x0 + w - 1 and y == y0) and not (y == y0 + h - 1 and x == x0)
                               else light if bottom_right else inner)

    frame(55, 16, 18, 18)   # what's to be infused
    frame(55, 52, 18, 18)   # what to infuse it with
    frame(111, 30, 26, 26)  # what it's made
    frame(59, 35, 10, 16, rgb(0x6E6E6E))  # the bar's frame, empty grey: it fills from below as a piece infuses
    for row in range(3):
        for col in range(9):
            frame(7 + col * 18, 83 + row * 18, 18, 18)
    for col in range(9):
        frame(7 + col * 18, 141, 18, 18)
    # The bar's fills, beside the screen (176 across): carbon, dark, and carbon steel, steel-blue; each 8 by 14, lit at
    # the top.
    for x in range(8):
        for y in range(14):
            image.putpixel((176 + x, y), rgb(0x4A4A4A) if y == 0 else rgb(0x1C1C1C))
            image.putpixel((184 + x, y), rgb(0xC9D6E3) if y == 0 else rgb(0x7F9BB8) if x not in (0, 7) else rgb(0x6A86A3))
    # The arrow: a shaft and a head, grey.
    arrow = rgb(0x8B8B8B)
    for x in range(80, 95):
        for y in range(40, 46):
            image.putpixel((x, y), arrow)
    for i in range(8):
        for y in range(43 - i, 43 + i):
            image.putpixel((102 - i, y), arrow)
    return image


save(infuser_screen(), "gui/infuser.png")

# ---------------------------------------------------------------- a lamp lens: a round glass lens in a brass ring

save(from_rows([
    "................",
    ".....bbbbbb.....",
    "...bbBBBBBBbb...",
    "..bBBccccccBBb..",
    "..bBcwwcccccBb..",
    ".bBcwwcccccccBb.",
    ".bBcwccccccccBb.",
    ".bBcccccccccdBb.",
    ".bBcccccccccdBb.",
    ".bBccccccccddBb.",
    ".bBcccccccdddBb.",
    "..bBccccddddBb..",
    "..bBBccdddddBb..",
    "...bbBBBBBBbb...",
    ".....bbbbbb.....",
    "................",
], {"b": 0x6b4a16, "B": 0xc9962e, "c": 0xbfe6ee, "w": 0xffffff, "d": 0x8fc4d2}), "item/lamp_lens.png")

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
