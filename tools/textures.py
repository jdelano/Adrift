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

# ---------------------------------------------------------------- the gnawfin: its boxes, as client/GnawfinModel builds them

def gnawfin():
    """A gnawfin's 32x32 texture, painted face by face onto the model's boxes (sizes and offsets as in
    client/GnawfinModel): a dark steel-blue back over silver sides and a pale belly, red-orange fins, yellow eyes and a
    jaw of white teeth. Bright enough to pick out in a storm's sea from the raft's edge."""
    import random
    rng = random.Random(11)
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    BACK, SIDE_TOP, SIDE_LOW, BELLY = 0x34506a, 0x8fa6b4, 0xc6d2d8, 0xeef2f2
    FIN, FIN_RAY, MOUTH, TOOTH = 0xd8542c, 0xf08848, 0x6e2424, 0xf6f4ea
    def mix(a, b, t):
        return tuple(round(((a >> s) & 255) * (1 - t) + ((b >> s) & 255) * t) for s in (16, 8, 0))
    def put(x, y, c):
        image.putpixel((x, y), (*c, 255) if isinstance(c, tuple) else rgb(c))
    def rect(x0, y0, w, h, colour):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                put(x, y, colour(x - x0, y - y0, w, h))
    def back(x, y, w, h):
        return mix(BACK, SIDE_TOP, 0.25) if rng.random() < 0.2 else rgb(BACK)[:3]
    def side(x, y, w, h):
        t = y / max(1, h - 1)
        c = mix(SIDE_TOP, SIDE_LOW, t)
        return mix(BACK, SIDE_TOP, 0.4) if t < 0.2 and rng.random() < 0.5 else c
    def belly(x, y, w, h):
        return rgb(BELLY)[:3]
    def box(u, v, w, h, d):
        rect(u + d, v, w, d, back)                 # top
        rect(u + d + w, v, w, d, belly)            # underside
        rect(u, v + d, d, h, side)                 # one side
        rect(u + d, v + d, w, h, side)             # front
        rect(u + d + w, v + d, d, h, side)         # other side
        rect(u + 2 * d + w, v + d, w, h, side)     # back end
    def fin(x0, y0, w, h):
        rect(x0, y0, w, h, lambda x, y, w, h: rgb(FIN_RAY if x % 2 == 0 else FIN)[:3])
    box(0, 0, 4, 4, 6)                             # body
    box(20, 0, 2, 3, 3)                            # tail
    box(0, 10, 3, 3, 3)                            # head
    rect(3, 13, 3, 3, lambda x, y, w, h: rgb(MOUTH if y == 2 else SIDE_TOP)[:3])   # its face, the mouth's line low
    for x in (3, 5):                               # upper teeth
        put(x, 15, TOOTH)
    for x in (1, 7):                               # eyes, one on each side
        put(x, 13, 0xf0d040)
    put(0, 13, 0x111111); put(8, 13, 0x111111)
    box(0, 16, 3, 1, 3)                            # jaw
    rect(3, 16, 3, 3, lambda x, y, w, h: rgb(MOUTH)[:3])                           # the mouth's floor
    for x in (3, 5):                               # lower teeth
        put(x, 16, TOOTH); put(x, 18, TOOTH)
    put(4, 19, TOOTH)
    fin(20, 10, 4, 6); fin(24, 10, 4, 6)           # tail fin, both faces
    fin(12, 14, 4, 2); fin(16, 14, 4, 2)           # dorsal fin, both faces
    return image

save(gnawfin(), "entity/gnawfin.png")


def gnawfin_glow():
    """What of a gnawfin glows (client/GnawfinRenderer draws it lit whatever the light): its eyes and a dotted line down
    each flank, pale blue, so a school shows under a storm's dark sea. Same layout as gnawfin()."""
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    GLOW, EYE = rgb(0x9fe8ff), rgb(0xf4fcff)
    for x in (1, 7):                               # eyes, on the head's sides
        image.putpixel((x, 13), EYE)
    for x0 in (0, 10):                             # the body's sides (6 long): a dotted line along them
        for x in range(0, 6, 2):
            image.putpixel((x0 + x, 7), GLOW)
    for x0 in (20, 25):                            # and on along the tail's sides
        image.putpixel((x0 + 1, 4), GLOW)
    return image

save(gnawfin_glow(), "entity/gnawfin_glow.png")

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

# ---------------------------------------------------------------- the radio: the direction finder, its aerial mast, its brine cell

# The direction finder's front: a copper-cased set, a round dial on the left with its needle, a frequency window and a
# speaker grille on the right (the model shows its lower ten rows); lit, the window glows green.
FINDER_FRONT = [
    "kkkkkkkkkkkkkkkk",
    "kCCCCCCCCCCCCCCk",
    "kCCCCCCCCCCCCCCk",
    "kCCCCCCCCCCCCCCk",
    "kCCCCCCCCCCCCCCk",
    "kcccccccccccccck",
    "kkkkkkkkkkkkkkkk",
    "kChhhhhhhhhhhhCk",
    "kCCddddCkkkkkkCk",
    "kCdDwDDdklLlLlkk",
    "kCdDDnDdkkkkkkCk",
    "kCdwDnwdCGgGgGCk",
    "kCdDDDDdCGgGgGCk",
    "kCCddddCCGgGgGCk",
    "kCCCCCCCCGgGgGCk",
    "kkkkkkkkkkkkkkkk",
]
COPPER = {"k": 0x4a2a14, "C": 0xc87b4a, "c": 0x8f4f2c, "h": 0xe8a070, "d": 0x7a7a7a, "w": 0xb8c8b0, "n": 0xd04030,
          "G": 0x6a3c22, "g": 0x1a110b}
save(from_rows(FINDER_FRONT, {**COPPER, "D": 0x1e2a22, "l": 0x26402a, "L": 0x2f5236}), "block/direction_finder_front.png")
save(from_rows(FINDER_FRONT, {**COPPER, "D": 0x24402c, "l": 0x6fc078, "L": 0xb4f5b8, "n": 0xff5a40}), "block/direction_finder_front_on.png")
save(from_rows([
    "kkkkkkkkkkkkkkkk",
    "kCCCCCCCCCCCCCCk",
    "kCrCCCCCCCCCCrCk",
    "kCCCCCCCCCCCCCCk",
    "kCCcgcgcgcgcgCCk",
    "kCCcgcgcgcgcgCCk",
    "kCCCCCCCCCCCCCCk",
    "kCrCCCCCCCCCCrCk",
    "kCCCCCCCCCCCCCCk",
    "kCCcgcgcgcgcgCCk",
    "kCCcgcgcgcgcgCCk",
    "kCCCCCCCCCCCCCCk",
    "kCCCCCCCCCCCCCCk",
    "kCrCCCCCCCCCCrCk",
    "kcccccccccccccck",
    "kkkkkkkkkkkkkkkk",
], {**COPPER, "r": 0xf0c090}), "block/direction_finder_side.png")
save(from_rows([
    "kkkkkkkkkkkkkkkk",
    "kChhhhhhhhhhhhCk",
    "kCrCCCCCCCCCCrCk",
    "kCCCCCCCCCCCCCCk",
    "kCCccccccccccCCk",
    "kCCcCCCCCCCCcCCk",
    "kCCcCCCCCCCCcCCk",
    "kCCcCCCCCCCCcCCk",
    "kCCcCCCCCCCCcCCk",
    "kCCcCCCCCCCCcCCk",
    "kCCcCCCCCCCCcCCk",
    "kCCccccccccccCCk",
    "kCCCCCCCCCCCCCCk",
    "kCrCCCCCCCCCCrCk",
    "kcccccccccccccck",
    "kkkkkkkkkkkkkkkk",
], {**COPPER, "r": 0xf0c090}), "block/direction_finder_top.png")

# The aerial mast's texture, read in parts by its model: the crossbar along the top row, the rod down the middle, its red
# tip, and its iron foot.
save(from_rows([
    "..CCCCCCCCCCCC..",
    ".......Ch.......",
    ".......Ch.......",
    ".......Ch.......",
    ".......Ch...R...",
    ".......Ch...R...",
    ".......Ch.......",
    ".......Ch.......",
    ".......Ch.......",
    ".......Ch.......",
    ".......Ch.......",
    ".......Ch.......",
    "IIII...Ch.......",
    "iiii...Ch.......",
    ".......Ch.......",
    ".......Ch.......",
], {"C": 0xb86e40, "h": 0xe0a070, "R": 0xd83a2a, "I": 0x6a6d72, "i": 0x45484c}), "block/aerial_mast.png")
save(from_rows([
    "................",
    ".......R........",
    ".......h........",
    "..cCCCCCCCCCCc..",
    ".......C........",
    ".......h........",
    ".......C........",
    ".......h........",
    ".......C........",
    ".......h........",
    ".......C........",
    ".......h........",
    ".......C........",
    "......iIi.......",
    ".....iIIIi......",
    "................",
], {"C": 0xb86e40, "c": 0x8f4f2c, "h": 0xe0a070, "R": 0xd83a2a, "I": 0x6a6d72, "i": 0x45484c}), "item/aerial_mast.png")

# The brine cell: a glass jar of seawater with a copper plate and an iron one in it, under a wooden lid with terminals.
save(from_rows([
    "................",
    "....r......m....",
    "....r......m....",
    "...wwwwwwwwwww..",
    "...wWWWWWWWWWw..",
    "...gCbbbbbbbIg..",
    "...gCbBbbbbbIg..",
    "...gCbbbbBbbIg..",
    "...gCbbbbbbbIg..",
    "...gCbbBbbbbIg..",
    "...gCbbbbbbBIg..",
    "...gCbbbbbbbIg..",
    "...gCbbbBbbbIg..",
    "...gggggggggggg.",
    "................",
    "................",
], {"r": 0xd08a52, "m": 0x6a6d72, "w": 0x6b4f2e, "W": 0x8a6a40, "g": 0xb8d4dc, "C": 0xc87b4a, "I": 0x8a8d92,
    "b": 0x3a7a8a, "B": 0x7ab8c4}), "item/brine_cell.png")


def finder_screen():
    """The direction finder's screen (252 by 224 of 256 by 256): the panel, the cell's slot, the four dials' windows, the
    readout's dark window, the radar's scope (a dark green face in a brass bezel, its range rings, the line ahead and
    across, and ticks round the rim every thirtieth of the way), and the inventory's slots."""
    import math
    image = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    W, H = 252, 224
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

    frame(41, 16, 18, 18)  # the brine cell
    for i in range(4):     # the dials' windows, dark glass
        frame(7 + i * 18, 51, 14, 16, rgb(0x14201A))
    frame(7, 102, 116, 24, rgb(0x14201A))  # the readout
    # The radar's scope.
    cx, cy, r = 186, 70, 58
    face, grid, bezel, bezel_dark = rgb(0x0E1A12), rgb(0x1F3A26), rgb(0xB08A3A), rgb(0x6E5420)
    for x in range(cx - r - 3, cx + r + 4):
        for y in range(cy - r - 3, cy + r + 4):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d <= r:
                c = face
                if any(abs(d - r * k / 4) < 0.5 for k in (1, 2, 3)) or (x == cx or y == cy) and d < r - 1:
                    c = grid
                image.putpixel((x, y), c)
            elif d <= r + 2:
                image.putpixel((x, y), bezel if d <= r + 1 else bezel_dark)
    for k in range(36):
        a = k * math.pi / 18
        for t in range(r - (4 if k % 3 == 0 else 2), r):
            image.putpixel((cx + round(math.sin(a) * t), cy - round(math.cos(a) * t)), rgb(0x3E6E48))
    for row in range(3):
        for col in range(9):
            frame(7 + col * 18, 141 + row * 18, 18, 18)
    for col in range(9):
        frame(7 + col * 18, 199, 18, 18)
    return image


save(finder_screen(), "gui/direction_finder.png")

# ---------------------------------------------------------------- a station's beacon: a grey cabinet with a dial and a lamp
# that blinks (two frames, an animated texture), in each keeper's hut

BEACON_FRONT = [
    "kkkkkkkkkkkkkkkk",
    "kSSSSSSSSSSSSSSk",
    "kSsssssssssssSSk",
    "kSs..LL..sSSSSSk",
    "kSs.LLLL.sSddSSk",
    "kSs.LLLL.sSDDSSk",
    "kSs..LL..sSddSSk",
    "kSsssssssssssSSk",
    "kSSSSSSSSSSSSSSk",
    "kSddddddddddddSk",
    "kSdwDwDwDwDwDdSk",
    "kSddddddddddddSk",
    "kSSSSSSSSSSSSSSk",
    "kSGgGgGgGgGgGgSk",
    "kSSSSSSSSSSSSSSk",
    "kkkkkkkkkkkkkkkk",
]
GREY = {"k": 0x2a2c2e, "S": 0x7d8286, "s": 0x5a5e62, ".": 0x3a3e42, "d": 0x4a4e52, "D": 0x1e2a22, "w": 0x9ee8a0,
        "G": 0x5a5e62, "g": 0x202224}
frames = Image.new("RGBA", (16, 32), (0, 0, 0, 0))
frames.paste(from_rows([row.replace(".", "_") for row in BEACON_FRONT], {**GREY, "_": 0x3a3e42, "L": 0xff5a40}), (0, 0))
frames.paste(from_rows([row.replace(".", "_") for row in BEACON_FRONT], {**GREY, "_": 0x3a3e42, "L": 0x5a2018}), (0, 16))
save(frames, "block/station_beacon_front.png")
(OUT / "block/station_beacon_front.png.mcmeta").write_text('{"animation": {"frametime": 12}}\n')
save(from_rows([
    "kkkkkkkkkkkkkkkk",
    "kSSSSSSSSSSSSSSk",
    "kSrSSSSSSSSSSrSk",
    "kSSSSSSSSSSSSSSk",
    "kSSgSgSgSgSgSSSk",
    "kSSgSgSgSgSgSSSk",
    "kSSSSSSSSSSSSSSk",
    "kSSSSSSSSSSSSSSk",
    "kSSgSgSgSgSgSSSk",
    "kSSgSgSgSgSgSSSk",
    "kSSSSSSSSSSSSSSk",
    "kSSSSSSSSSSSSSSk",
    "kSrSSSSSSSSSSrSk",
    "kSSSSSSSSSSSSSSk",
    "kssssssssssssssk",
    "kkkkkkkkkkkkkkkk",
], {**GREY, "r": 0xa8acb0}), "block/station_beacon_side.png")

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
# ---------------------------------------------------------------- the ending: the observatory's pass and data, the
# Fault Resonator's nine parts, the lower lab's bulkhead, and the survivors' skins

save(from_rows([
    "................",
    "................",
    "................",
    ".kkkkkkkkkkkkkk.",
    ".kBBBBBBBBBBBBk.",
    ".kBBBBBBBBBBBBk.",
    ".kWWWWWWWWWWWWk.",
    ".kWppWWlllllWWk.",
    ".kWppWWWWWWWWWk.",
    ".kWppWWlllWWWWk.",
    ".kWWWWWWWWWWWWk.",
    ".kWWWWWWWWggWWk.",
    ".kWWWWWWWWggWWk.",
    ".kkkkkkkkkkkkkk.",
    "................",
    "................",
], {"k": 0x2a2a2a, "B": 0x2f5d9a, "W": 0xeeeeea, "p": 0x9a7a62, "l": 0x8a8a8a, "g": 0xd4af37}), "item/observatory_pass.png")
save(from_rows([
    "................",
    "................",
    "......kkkk......",
    ".....k....k.....",
    ".kkkkkkkkkkkkkk.",
    ".kOOOOOOOOOOOOk.",
    ".kOoOOOOOOOOoOk.",
    ".kOOWWWWWWWWOOk.",
    ".kOOWllllllWOOk.",
    ".kOOWWWWWWWWOOk.",
    ".kOOOOOOOOOOGOk.",
    ".kOoOOOOOOOOoOk.",
    ".kOOOOOOOOOOOOk.",
    ".kkkkkkkkkkkkkk.",
    "................",
    "................",
], {"k": 0x2a2018, "O": 0xd9822b, "o": 0x9a5a1c, "W": 0xeeeeea, "l": 0x555555, "G": 0x4cff6a}), "item/observatory_data.png")
PARTS = {"k": 0x1c1c20, "I": 0xc8ccd2, "i": 0x7a7e86, "C": 0xd88540, "c": 0x8a4a22, "R": 0xc0392b, "W": 0xeeeeea,
         "Y": 0xd4af37, "G": 0x4cff6a, "B": 0x2f5d9a}
PART_ROWS = [
    ["................", "................", "..kkkkkkkkkkkk..", "..kiiiiiiiiiik..", "..kiYiiiiiiYik..", "..kiiIIIIIIiik..",
     "..kiiIiiiiIiik..", "..kiiIikkiIiik..", "..kiiIikkiIiik..", "..kiiIiiiiIiik..", "..kiiIIIIIIiik..", "..kiYiiiiiiYik..",
     "..kiiiiiiiiiik..", "..kkkkkkkkkkkk..", "................", "................"],
    ["......kkkk......", ".....kYYYYk.....", ".....kYccYk.....", "......kIIk......", "......kIik......", "......kIik......",
     "......kIik......", "......kIik......", "......kIik......", "......kIik......", "......kIik......", ".......kik......",
     ".......kik......", ".......kk.......", "........k.......", "................"],
    ["................", "......kkkk......", "....kkiIIikk....", "...kCCCCCCCCk...", "...kcccccccck...", "...kCCCCCCCCk...",
     "...kcccccccck...", "...kCCCCCCCCk...", "...kcccccccck...", "...kCCCCCCCCk...", "...kcccccccck...", "...kCCCCCCCCk...",
     "....kkiIIikk....", "......kkkk......", "................", "................"],
    ["................", "....kk....kk....", "....kIk..kIk....", "....kIk..kIk....", "....kIk..kIk....", "....kIk..kIk....",
     "....kIk..kIk....", "....kIkkkkIk....", ".....kIIIIk.....", "......kIIk......", "......kIik......", "......kIik......",
     "......kIik......", ".....kYYYYk.....", ".....kkkkkk.....", "................"],
    ["................", "................", "..kkkkkkkkkkkk..", "..kiiiiiiiiiik..", "..kiikkkkkkiik..", "..kikWWWWWWkik..",
     "..kikWWWWRWkik..", "..kikWWWRWWkik..", "..kikWWkWWWkik..", "..kikWWWWWWkik..", "..kiikkkkkkiik..", "..kiiiiiiGiRik..",
     "..kiiiiiiiiiik..", "..kkkkkkkkkkkk..", "................", "................"],
    ["................", "................", "..kkk.kkk.kkk...", ".kIIIkIIIkIIIk..", ".kiBikiBikiBik..", ".kiBikiBikiBik..",
     ".kiiikiiikiiik..", ".kiiikiiikiiik..", ".kiiikiiikiiik..", ".kiiikiiikiiik..", ".kiiikiiikiiik..", ".kkkkkkkkkkkkk..",
     ".kCCCCCCCCCCCk..", ".kkkkkkkkkkkkk..", "................", "................"],
    ["................", "....kkkkkkkk....", "....kYYYYYYk....", "....kkkkkkkk....", "......kIIk......", "......kIIk......",
     "......kIIk......", "..kkkkkkkkkkkk..", "..kiiiiiiiiiik..", "..kiCCCCCCCCik..", "..kiiiiiiiiiik..", "..kiCCCCCCCCik..",
     "..kiiiiiiiiiik..", "..kkkkkkkkkkkk..", "................", "................"],
    ["......kRRk......", "......kRRk......", ".......kk.......", "..kkkkkIikkkkk..", "..kIIIIIiIIIIk..", "..kkkkkIikkkkk..",
     ".......Ii.......", "....kkkIikkk....", "....kIIIiIIk....", "....kkkIikkk....", ".......Ii.......", ".......Ii.......",
     ".......Ii.......", ".....kkkkkkk....", ".....kiiiiik....", ".....kkkkkkk...."],
    ["................", "..kkkk..........", ".kYYYYk.........", ".kYkkYk.........", ".kYkkYkkkkkkkk..", ".kYYYYYYYYYYYYk.",
     "..kkkkkkkkYkYk..", "......kRk.kkkk..", ".....kRRRk......", ".....kRWRk......", ".....kRRRk......", "......kkk.......",
     "................", "................", "................", "................"],
]
for n, rows in enumerate(PART_ROWS, 1):
    save(from_rows(rows, PARTS), f"item/resonator_part_{n}.png")
BULKHEAD = {"k": 0x1a1c1f, "H": 0xb0b6bc, "s": 0x5a6066, "S": 0x8a9096, "W": 0x3a3e44, "r": 0xd0d4d8, "R": 0xff3030,
            "Y": 0xe0b020, "K": 0x202020, "d": 0x15181c, "B": 0x3a7ab8, "b": 0x8fd0ff, "l": 0x4a3a2a, "j": 0x6a8a6a}
save(from_rows([
    "kkkkkkkkkkkkkkkk", "kHHHHHHHHHHHHHsk", "kHrSSSSSSSSSSrsk", "kHSSSSWWWWSSSSsk", "kHSSSWsSSsWSSSsk", "kHSSWsSSSSsWSRsk",
    "kHSSWSSWWSSWSSsk", "kHSWWWWWWWWWWSsk", "kHSSWSSWWSSWSSsk", "kHSSWsSSSSsWSSsk", "kHSSSWsSSsWSSSsk", "kHSSSSWWWWSSSSsk",
    "kHrSSSSSSSSSSrsk", "kHYKYKYKYKYKYKsk", "kHKYKYKYKYKYKYsk", "kkkkkkkkkkkkkkkk",
], BULKHEAD), "block/lab_bulkhead.png")
save(from_rows([
    "kkkkkkkkkkkkkkkk", "kHHHHHHHHHHHHHsk", "kHddddddddddddsk", "kHdBBBBdddddddsk", "kHdBbbBdddjdjdsk", "kHdBBBBdllllllsk",
    "kHddddddddddddsk", "kHdjdjddddjdjdsk", "kHllllllllllllsk", "kHddddddddddddsk", "kHddjddjddjdddsk", "kHllllllllllllsk",
    "kHddddddddddddsk", "kHddddddddddddsk", "kssssssssssssssk", "kkkkkkkkkkkkkkkk",
], BULKHEAD), "block/lab_bulkhead_open.png")


def survivor_skin(slim, tone, hair, shirt, accent, trousers, shoes, style="short", beard=None, glasses=False):
    """A survivor's skin, in Minecraft's 64 by 64 player layout (its second layer left clear): a face (eyes, brows, a
    mouth, maybe a beard or glasses), hair, a shirt or coat with an accent down its front, trousers and boots."""
    image = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    shade = lambda c, f: tuple(max(0, min(255, int(v * f))) for v in rgb(c)[:3]) + (255,)

    def box(x, y, w, h, d, colour):
        # A box's six faces in the layout: top and bottom above, then right, front, left, back.
        for (fx, fy, fw, fh, f) in ((x + d, y, w, d, 1.08), (x + d + w, y, w, d, 0.8), (x, y + d, d, h, 0.9), (x + d, y + d, w, h, 1.0),
                                    (x + d + w, y + d, d, h, 0.9), (x + d + w + d, y + d, w, h, 0.85)):
            for px in range(fx, fx + fw):
                for py in range(fy, fy + fh):
                    image.putpixel((px, py), shade(colour, f))

    def put(px, py, colour):
        image.putpixel((px, py), rgb(colour))

    arm = 3 if slim else 4
    box(0, 0, 8, 8, 8, tone)
    box(16, 16, 8, 12, 4, shirt)
    box(40, 16, arm, 12, 4, shirt)
    box(32, 48, arm, 12, 4, shirt)
    box(0, 16, 4, 12, 4, trousers)
    box(16, 48, 4, 12, 4, trousers)
    # Hands, and boots.
    for (x, y) in ((40, 16), (32, 48)):
        for px in range(x, x + 2 * arm + 8):
            for py in range(y + 4 + 10, y + 16):
                image.putpixel((px, py), rgb(tone))
    for (x, y) in ((0, 16), (16, 48)):
        for px in range(x, x + 16):
            for py in range(y + 4 + 10, y + 16):
                image.putpixel((px, py), rgb(shoes))
    # The coat's accent down the front, and a belt.
    for py in range(20, 32):
        put(23, py, accent)
        put(24, py, accent)
    for px in range(20, 28):
        put(px, 30, shade(trousers, 0.6)[:3][0] << 16 | shade(trousers, 0.6)[1] << 8 | shade(trousers, 0.6)[2])
    # Hair: the top, the sides' and back's upper rows (long hair further down the back), a fringe on the face.
    for px in range(8, 16):
        for py in range(0, 8):
            put(px, py, hair)
    long = style == "long" or style == "bun"
    for (fx, rows) in ((0, 3), (16, 3), (24, 7 if long else 4)):
        for px in range(fx, fx + 8):
            for py in range(8, 8 + rows):
                put(px, py, hair)
    for px in range(8, 16):
        put(px, 8, hair)
    if style in ("short", "long"):
        for px in (8, 9, 14, 15):
            put(px, 9, hair)
    if style == "curly":
        for px in range(8, 16, 2):
            put(px, 9, hair)
        for fx in (0, 16, 24):
            for px in range(fx, fx + 8):
                put(px, 11, hair)
    if style == "bun":
        for px in range(26, 30):
            for py in range(8, 11):
                put(px, py, shade(hair, 0.85)[0] << 16 | shade(hair, 0.85)[1] << 8 | shade(hair, 0.85)[2])
    # The face: brows, eyes (white and iris), a mouth.
    for px in (9, 10, 13, 14):
        put(px, 11, shade(hair, 0.7)[0] << 16 | shade(hair, 0.7)[1] << 8 | shade(hair, 0.7)[2])
    put(9, 12, 0xF4F4F4)
    put(10, 12, 0x3A4A6A)
    put(13, 12, 0x3A4A6A)
    put(14, 12, 0xF4F4F4)
    for px in (11, 12):
        put(px, 14, shade(tone, 0.7)[0] << 16 | shade(tone, 0.7)[1] << 8 | shade(tone, 0.7)[2])
    if beard is not None:
        for px in range(8, 16):
            put(px, 15, beard)
        for px in (8, 9, 10, 13, 14, 15):
            put(px, 14, beard)
        for px in range(0, 8):
            put(px, 15, beard)
        for px in range(16, 24):
            put(px, 15, beard)
    if glasses:
        for px in (8, 9, 10, 11, 12, 13, 14, 15):
            put(px, 12 if px in (8, 11, 12, 15) else 11, 0x2A2A2A)
        put(9, 13, 0x2A2A2A)
        put(10, 13, 0x2A2A2A)
        put(13, 13, 0x2A2A2A)
        put(14, 13, 0x2A2A2A)
    return image


SURVIVORS = {
    # Maren Tal, the Ninth's keeper: grey-blonde hair tied back, a navy keeper's coat with brass buttons.
    "maren": survivor_skin(True, 0xE0B898, 0xC8B890, 0x1F2D4A, 0xD4AF37, 0x2A2A30, 0x3A2A1E, style="bun"),
    # Teodor Ames, the observatory's night technician: dark hair, glasses, grey-green coveralls with a hi-vis stripe.
    "teodor": survivor_skin(False, 0xD8A880, 0x2A2018, 0x5A6A5A, 0xF08A20, 0x4A5A4A, 0x222222, glasses=True),
    # Ida Vell, the Second's keeper: white hair in a bun, a red knitted jumper.
    "ida": survivor_skin(True, 0xE8C4A8, 0xEDEDED, 0xA83232, 0xC85050, 0x5A4030, 0x2A1E16, style="bun"),
    # Oren Sallow, the Third's keeper: brown hair and beard, a yellow oilskin.
    "oren": survivor_skin(False, 0xD0A078, 0x5A3A22, 0xE0B020, 0x9A7A10, 0x2A3040, 0x1E1E1E, beard=0x4A3020),
    # Sefa Moor, the Eighth's keeper: black curls, a teal coat.
    "sefa": survivor_skin(True, 0x8A5A3A, 0x141010, 0x1F6A6A, 0xD4AF37, 0x2A2A2A, 0x1A1410, style="curly"),
    # Arlo Finch, the Seventh's keeper: young, red hair, a green jumper.
    "arlo": survivor_skin(False, 0xF0C8A8, 0xB8521E, 0x3A6A30, 0x2A4A22, 0x8A7050, 0x3A2A1E),
}
for key, image in SURVIVORS.items():
    save(image, f"entity/survivor/{key}.png")

print("textures written to", OUT)

# ---------------------------------------------------------------- the later lights' puzzles

# The Fourth's signal lamp: a dark iron housing, its lens amber glass, bright when it flashes.
IRON = {"k": 0x1c1e20, "I": 0x4a4e52, "i": 0x34383c, "h": 0x6a6e72}
save(from_rows(["kkkkkkkkkkkkkkkk"] + ["kIIhIIIIIIIIhIIk", "kIiiiiiiiiiiiiIk"] * 7, IRON), "block/signal_lamp_side.png")
LENS = [
    "kkkkkkkkkkkkkkkk",
    "kIIIIIIIIIIIIIIk",
    "kIIIIIIIIIIIIIIk",
    "kIIIIIIIIIIIIIIk",
    "kIIIIIIIIIIIIIIk",
    "kIIIIIkkkkIIIIIk",
    "kIIIIkaAAakIIIIk",
    "kIIIkaAhhAakIIIk",
    "kIIIkAhAAAAkIIIk",
    "kIIIkAAAAAAkIIIk",
    "kIIIkaAAAAakIIIk",
    "kIIIIkaAAakIIIIk",
    "kIIIIIkkkkIIIIIk",
    "kIIIIIIIIIIIIIIk",
    "kiiiiiiiiiiiiiik",
    "kkkkkkkkkkkkkkkk",
]
save(from_rows(LENS, {**IRON, "a": 0x5a3a10, "A": 0x7a5418, "h": 0x9a7030}), "block/signal_lamp_lens.png")
save(from_rows(LENS, {**IRON, "a": 0xffb030, "A": 0xffe080, "h": 0xffffff}), "block/signal_lamp_lens_on.png")

# The Seventh's sighting vane: weathered copper, read whole by its model's small parts.
save(from_rows(["cCCcCCCCcCCCCcCC", "CCcCCCcCCCCcCCCc", "CcCCCCCCcCCCCCcC", "cCCCcCCCCCcCCCCC"] * 4,
               {"c": 0x6b9a7c, "C": 0x8fbf9a}), "block/sighting_vane.png")

# The Ninth's stepping stones: flat stone with moss in its cracks; the far bank's with a keeper's mark cut in it.
STONE_TOP = [
    "sSSsSSSSmSSSSSsS",
    "SSSSSsSSSSSsSSSS",
    "SsSSSSSSSSSSSSmS",
    "SSSSmmSSSsSSSSSS",
    "SSSSSmSSSSSSsSSS",
    "sSSSSSSSSSSSSSSS",
    "SSSsSSSSSmSSSSSs",
    "SSSSSSSSSmmSSSSS",
    "SmSSSSsSSSSSSSSS",
    "SSSSSSSSSSSSsSSS",
    "SSSsSSSSSSSSSSSS",
    "SSSSSSSmSSSSSSSS",
    "sSSSSSSmmSSSSsSS",
    "SSSSsSSSSSSSSSSS",
    "SSmSSSSSSSsSSSSS",
    "SSSSSSSSSSSSSSSs",
]
STONE = {"S": 0x8a8a86, "s": 0x6e6e6a, "m": 0x4f6a3a, "c": 0x3a3a38}
save(from_rows(STONE_TOP, STONE), "block/stepping_stone_top.png")
save(from_rows(STONE_TOP[:3] + ["mSmSSmSSSmSSmSSm"] + ["sSSSSSsSSSSSSsSS", "SSSsSSSSSSsSSSSS"] * 6, STONE), "block/stepping_stone_side.png")
end = [list(row) for row in STONE_TOP]
for k in range(4, 12):
    end[k][7] = "c"
    end[k][8] = "c"
for k in range(5, 11):
    end[7][k] = "c"
    end[8][k] = "c"
save(from_rows(["".join(row) for row in end], STONE), "block/stepping_stone_end.png")

# The Sixth's combination lock: a brass box, three dials across its front.
BRASS = {"k": 0x3a2a10, "B": 0xc8a040, "b": 0x9a7a28, "h": 0xe8c868, "d": 0x2a2a28, "w": 0xd8d0b0}
save(from_rows(["kkkkkkkkkkkkkkkk"] + ["kBBhBBBBBBBBhBBk", "kBbbbbbbbbbbbbBk"] * 7, BRASS), "block/combination_lock_side.png")
save(from_rows([
    "kkkkkkkkkkkkkkkk",
    "kBBBBBBBBBBBBBBk",
    "kBhhhhhhhhhhhhBk",
    "kBBBBBBBBBBBBBBk",
    "kBBBBBBBBBBBBBBk",
    "kBBBBBBBBBBBBBBk",
    "kBkkkBBkkkBBkkkk",
    "kBkwkBBkwkBBkwkk",
    "kBkdkBBkdkBBkdkk",
    "kBkwkBBkwkBBkwkk",
    "kBkkkBBkkkBBkkkk",
    "kBBBBBBBBBBBBBBk",
    "kBBBBBBBBBBBBBBk",
    "kBbbbbbbbbbbbbBk",
    "kbbbbbbbbbbbbbbk",
    "kkkkkkkkkkkkkkkk",
], BRASS), "block/combination_lock_front.png")

# The Fifth's vault key: a heavy brass key with a ring bow.
save(from_rows([
    "................",
    "..kkkk..........",
    ".kBhhBk.........",
    "kBk..kBk........",
    "kh....bk........",
    "kh....bk........",
    "kBk..kBk........",
    ".kBbbBkkkkkkkk..",
    "..kkkkBBBBBBBBk.",
    "......kbbbbbbBk.",
    "........kBk.kBk.",
    "........kBk.kBk.",
    "........kkk.kkk.",
    "................",
    "................",
    "................",
], BRASS), "item/vault_key.png")

# A lighthouse's tower key (the First's, from the flooded boathouse): a long iron key with a red cloth tag on its bow.
save(from_rows([
    ".rrr............",
    "rRRrr...........",
    "rRrr.kkkk.......",
    ".rr.kIhhIk......",
    "...kIk..kIk.....",
    "...kh....dk.....",
    "...kh....dk.....",
    "...kIk..kIk.....",
    "....kIddIkkkkkkk",
    ".....kkkkIIIIIIk",
    ".........kddddIk",
    "..........kIk.kk",
    "..........kIk...",
    "..........kkk...",
    "................",
    "................",
], {"k": 0x1e2226, "I": 0x8a9298, "h": 0xc8d0d6, "d": 0x555c62, "r": 0x8e1c1c, "R": 0xc8382e}), "item/tower_key.png")


def lock_screen():
    """The combination lock's screen (176 by 84 of 256 by 256): the panel, and three brass dials' windows."""
    image = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    W, H = 176, 84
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
    for i in range(3):
        x0, y0 = 30 + i * 24 - 1, 34 - 1
        for x in range(x0, x0 + 16):
            for y in range(y0, y0 + 18):
                border = x in (x0, x0 + 15) or y in (y0, y0 + 17)
                image.putpixel((x, y), rgb(0x3A2A10) if border else rgb(0xE8D8A8) if y < y0 + 4 or y > y0 + 13 else rgb(0xF4ECCC))
    return image


save(lock_screen(), "gui/combination_lock.png")


# ---------------------------------------------------------------- the Second Light's station generator

def generator(face, salted=False, on=False):
    """The Second Light's generator (Ida Vell's, salted up when the sea came over the quay): a casing of painted iron,
    riveted, its vents along the sides, its exhaust on top, and on its face a gauge, a lamp and the starter's pull. Salted,
    white crust over it, thickest low down; running, the gauge glows and the lamp shows green."""
    import random
    paint, dark, light, rivet = rgb(0x4a5a4e), rgb(0x2a332c), rgb(0x5e7062), rgb(0x9aa89e)
    image = Image.new("RGBA", (16, 16), paint)
    for i in range(16):
        for edge in [(i, 0), (i, 15), (0, i), (15, i)]:
            image.putpixel(edge, dark)
        image.putpixel((i, 1), light)
    if face == "side":
        for y in (5, 10):
            for x in range(1, 15):
                image.putpixel((x, y), dark)
        for y in (7, 8):
            for x in range(3, 13, 2):
                image.putpixel((x, y), rgb(0x161c18))
        for x, y in [(2, 3), (13, 3), (2, 12), (13, 12), (7, 3), (8, 12)]:
            image.putpixel((x, y), rivet)
    elif face == "top":
        for y in range(4, 12):
            for x in range(4, 12):
                if 9 <= (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 16:
                    image.putpixel((x, y), dark)
                elif (x - 7.5) ** 2 + (y - 7.5) ** 2 < 9:
                    image.putpixel((x, y), rgb(0x101412))
        for x, y in [(2, 2), (13, 2), (2, 13), (13, 13)]:
            image.putpixel((x, y), rivet)
    else:
        # The gauge.
        face_colour = rgb(0xf0c060) if on else rgb(0xd8d0b8)
        for y in range(2, 10):
            for x in range(2, 10):
                r = (x - 5.5) ** 2 + (y - 5.5) ** 2
                if r <= 9:
                    image.putpixel((x, y), face_colour)
                elif r <= 13:
                    image.putpixel((x, y), dark)
        needle = [(5, 5), (6, 4), (7, 3)] if on else [(5, 5), (4, 6), (3, 7)]
        for p in needle:
            image.putpixel(p, rgb(0x8e1c1c))
        # The lamp: red cold, green running.
        for x, y in [(12, 3), (13, 3), (12, 4), (13, 4)]:
            image.putpixel((x, y), rgb(0x6fe070) if on else rgb(0x5a1e1e))
        # The starter's pull: a red T-handle on its cord.
        for y in range(10, 13):
            image.putpixel((12, y), rgb(0x1a1a1a))
        for x in range(10, 15):
            image.putpixel((x, 13), rgb(0xc8382e))
        image.putpixel((12, 14), rgb(0x8e1c1c))
        for x, y in [(2, 12), (2, 13), (5, 13), (8, 13)]:
            image.putpixel((x, y), rivet)
    if salted:
        crust = random.Random({"side": 1, "top": 2, "front": 3}[face])
        for y in range(16):
            for x in range(16):
                chance = 0.12 + 0.5 * (y / 15) if face != "top" else 0.3
                if crust.random() < chance:
                    image.putpixel((x, y), rgb(0xeef2f2) if crust.random() < 0.6 else rgb(0xc8d2d4))
    return image


for face in ("side", "top", "front"):
    save(generator(face), f"block/station_generator_{face}.png")
    save(generator(face, salted=True), f"block/station_generator_{face}_salted.png")
save(generator("front", on=True), "block/station_generator_front_on.png")


# A cask of lamp oil (the Third's, from the Tern's cargo): a small oak cask, iron-hooped, a red band, its bung.
save(from_rows([
    "................",
    "................",
    "......kkkk......",
    "....kkwwwwkk....",
    "...kIIIIIIIIk...",
    "...kwwWwwWwwk...",
    "..kwwWwbbwWwwk..",
    "..kRRRRRRRRRRk..",
    "..kRRRRRRRRRRk..",
    "..kwwWwwwwWwwk..",
    "...kwwWwwWwwk...",
    "...kIIIIIIIIk...",
    "....kkwwwwkk....",
    "......kkkk......",
    "................",
    "................",
], {"k": 0x2a1e12, "w": 0x8a5f34, "W": 0x6e4a26, "I": 0x7a8288, "R": 0xa8302a, "b": 0x1a1410}), "item/lamp_oil.png")


# ---------------------------------------------------------------- the Fourth Light's wind charger

def charger_body():
    """The wind charger's hub: painted iron, dark green-grey, riveted along its seams."""
    paint, dark, light, rivet = rgb(0x5a6a64), rgb(0x33403b), rgb(0x73847d), rgb(0xa8b4ae)
    image = Image.new("RGBA", (16, 16), paint)
    for i in range(16):
        for edge in [(i, 0), (i, 15), (0, i), (15, i)]:
            image.putpixel(edge, dark)
        image.putpixel((i, 1), light)
    for y in (5, 10):
        for x in range(1, 15):
            image.putpixel((x, y), dark)
    for x, y in [(3, 3), (12, 3), (3, 8), (12, 8), (3, 12), (12, 12)]:
        image.putpixel((x, y), rivet)
    return image


def charger_blade():
    """A charger blade: a board of pale painted wood along its length (top to bottom), its tip banded red."""
    image = Image.new("RGBA", (16, 16), rgb(0xd8d4c8))
    for y in range(16):
        for x in range(16):
            if (x + y * 3) % 7 == 0:
                image.putpixel((x, y), rgb(0xc4bfb0))
        image.putpixel((0, y), rgb(0x9a9486))
        image.putpixel((15, y), rgb(0x9a9486))
    for y in range(0, 4):
        for x in range(1, 15):
            image.putpixel((x, y), rgb(0xb83a2e) if y != 3 else rgb(0x8e2a22))
    return image


save(charger_body(), "block/charger_body.png")
save(charger_blade(), "block/charger_blade.png")
# The blade as carried: long and pale, its tip red, lying corner to corner.
save(from_rows([
    "..............rr",
    ".............rRr",
    "............wrr.",
    "...........wWw..",
    "..........wWw...",
    ".........wWw....",
    "........wWw.....",
    ".......wWw......",
    "......wWw.......",
    ".....wWw........",
    "....wWw.........",
    "...wWw..........",
    "..kWw...........",
    ".kkk............",
    "kkk.............",
    ".k..............",
], {"w": 0xd8d4c8, "W": 0xb8b2a2, "r": 0x8e2a22, "R": 0xc8402e, "k": 0x4a4038}), "item/charger_blade.png")


# ---------------------------------------------------------------- the Fifth Light's quarry

def rubble():
    """Fallen cut stone: broken blocks of dressed stone jammed among chips and grit."""
    import random
    r = random.Random(55)
    image = Image.new("RGBA", (16, 16), rgb(0x5e5e5e))
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), rgb(r.choice([0x5e5e5e, 0x6a6a6a, 0x545454, 0x787878])))
    for x0, y0, w, h in [(1, 1, 6, 4), (9, 2, 5, 5), (2, 8, 5, 5), (9, 10, 6, 4)]:
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                edge = x in (x0, x0 + w - 1) or y in (y0, y0 + h - 1)
                image.putpixel((x, y), rgb(0x3e3e3e) if edge else rgb(0x8a8a8a if (x + y) % 5 else 0x9a9a9a))
    return image


def charge(face):
    """A quarry charge: a canvas-wrapped bundle, a red band round it, cord lashed over; its fuse on top."""
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), rgb(0xb8a27a if (x + 2 * y) % 6 else 0xa8926a))
    if face == "side":
        for x in range(16):
            for y in (6, 7, 8):
                image.putpixel((x, y), rgb(0xa8302a))
            image.putpixel((x, 2), rgb(0x6a5a3a))
            image.putpixel((x, 12), rgb(0x6a5a3a))
    else:
        for x, y in [(7, 7), (8, 7), (7, 8), (8, 8)]:
            image.putpixel((x, y), rgb(0x2a2420))
        for i in range(16):
            image.putpixel((i, 7 if i < 7 else 8), rgb(0x6a5a3a))
    return image


save(rubble(), "block/rubble.png")
save(charge("side"), "block/quarry_charge_side.png")
save(charge("top"), "block/quarry_charge_top.png")
