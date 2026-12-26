#!/usr/bin/env python3
"""Which of Minecraft's recipes Adrift players learn, and when (John's calls: the crafting picker shows only learned
recipes, and those only the ones the game needs; no boats, which would skip the raft; and what isn't needed yet is
learned along the way, as it's needed: no iron, furnace, tools or weapons but the copper spear before the islands).

Minecraft teaches a recipe through an advancement (data/minecraft/advancement/recipes/...) that fires when the player
picks up an ingredient: planks alone teach boats, stairs, signs, buttons and more. This writes, into the companion mod:

- for a recipe in LEARNED below, nothing: Minecraft teaches it as ever, when an ingredient is picked up;
- for one in STAGES, an override teaching it at that stage of the voyage instead: when the player first has one of the
  stage's things (logs, which grow only on islands; raw iron, mined from an island's iron ore; and so on), with the
  criterion "adrift_stage", which craft/Learned looks for;
- an override that turns off (NeoForge's "never" condition) every other one of those advancements, so the recipe book,
  and with it the picker, holds only what's needed at sea; and
- an override that removes the recipes in REMOVED from the game altogether (boats and bamboo rafts).

A recipe that's no longer taught can still be made at a crafting table by laying it out by hand (and is learned then);
a removed one can't be made at all. Recipes of Adrift and of the pack's other mods aren't touched. The companion mod
also makes a player forget, once, the Minecraft recipes they'd learned before this (craft/Learned).

Run it again after changing LEARNED or REMOVED, or Minecraft's version:
    python3 tools/recipes.py [path to Minecraft's client jar]
"""
import fnmatch
import glob
import json
import os
import shutil
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "mod/src/main/resources/data/minecraft"

WOODS = ["oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "pale_oak", "bamboo"]
METALS = ["wooden", "stone", "copper", "iron", "golden", "diamond"]
ARMOUR = ["leather", "copper", "iron", "golden", "diamond"]

# Taught by Minecraft as ever, when an ingredient is picked up: what a raft needs from the start, and what's taught by
# things found only later anyway (food from an island's crops, diamond tools from diamonds).
LEARNED = [
    # Wooden building: what a raft's cabins and an island camp are made of.
    *[f"{wood}_{part}" for wood in WOODS for part in ["planks", "slab", "stairs", "fence", "fence_gate", "door", "trapdoor", "sign"]],
    "bamboo_block", "stick", "ladder", "glass", "glass_pane",
    # Armour and tools of what's found late, and the sea's own.
    *[f"{kind}_{piece}" for kind in ["leather", "golden", "diamond"] for piece in ["helmet", "chestplate", "leggings", "boots"]],
    *[f"{metal}_{tool}" for metal in ["golden", "diamond"] for tool in ["axe", "hoe", "pickaxe", "shovel", "sword", "spear"]],
    "turtle_helmet", "fishing_rod", "spyglass", "conduit",
    # Food and cooking.
    "bread", "cake", "cookie", "pumpkin_pie", "mushroom_stew", "beetroot_soup", "rabbit_stew_*", "golden_apple", "golden_carrot",
    "baked_potato*", "cooked_*", "dried_kelp*", "sugar_from_sugar_cane", "wheat", "melon_seeds", "pumpkin_seeds", "bone_meal",
    "bowl",
    # Storage, work and water.
    "crafting_table", "chest", "barrel", "glass_bottle", "paper", "leather",
    "gold_ingot_from_*", "gold_nugget*", "raw_gold",
]

ORES = ["minecraft:raw_iron", "minecraft:iron_ore", "minecraft:deepslate_iron_ore"]
SEEDS = ["minecraft:wheat_seeds", "minecraft:beetroot_seeds", "minecraft:melon_seeds", "minecraft:pumpkin_seeds", "minecraft:potato",
         "minecraft:carrot"]

# Taught along the way (John's call), each when the player first has any one thing of each list in its first part (a
# string is a tag or an item): (what it takes, which recipes, and why).
STAGES = [
    # Landfall: logs grow only on islands. Tools for what's there: a pickaxe for stone, an axe, a shovel for sand.
    ([["#minecraft:logs"]], ["wooden_pickaxe", "wooden_axe", "wooden_shovel"]),
    # An island's stone.
    ([["minecraft:cobblestone", "minecraft:cobbled_deepslate"]], ["stone_pickaxe", "stone_axe", "stone_shovel"]),
    # Seeds (an island crate's, or its grass's): something to plant them with.
    ([SEEDS], ["wooden_hoe", "stone_hoe", "composter"]),
    # Iron ore, mined off an island's coast (John's call: no furnace before it): a furnace, and iron smelted.
    ([ORES + ["minecraft:furnace"]], ["furnace", "iron_ingot_from_*", "raw_iron", "charcoal"]),
    # Copper ore.
    ([["minecraft:raw_copper", "minecraft:copper_ore", "minecraft:deepslate_copper_ore"]], ["copper_ingot*", "copper_nugget*", "raw_copper"]),
    # Iron in hand (smelted, or an island crate's): iron tools, a chain for an anchor, a bucket and the rest.
    ([["minecraft:iron_ingot"]], [*[f"iron_{tool}" for tool in ["axe", "hoe", "pickaxe", "shovel", "sword", "spear"]],
                                  *[f"iron_{piece}" for piece in ["helmet", "chestplate", "leggings", "boots"]],
                                  "iron_nugget*", "iron_chain", "bucket", "shears", "cauldron", "flint_and_steel", "shield", "compass"]),
    ([["minecraft:copper_ingot"]], [*[f"copper_{tool}" for tool in ["axe", "hoe", "pickaxe", "shovel", "sword", "spear"]],
                                    *[f"copper_{piece}" for piece in ["helmet", "chestplate", "leggings", "boots"]]]),
    # A furnace built: the others.
    ([["minecraft:furnace"]], ["smoker", "blast_furnace"]),
    # Light: coal or charcoal for torches; a torch and iron for a lantern.
    ([["minecraft:coal", "minecraft:charcoal"]], ["torch"]),
    ([["minecraft:torch"], ["minecraft:iron_nugget", "minecraft:iron_ingot"]], ["lantern"]),
    # Feathers (an island's birds): a bow and arrows.
    ([["minecraft:feather"]], ["bow", "arrow"]),
]
# Never taught: Minecraft's campfire (Adrift's is made of driftwood), and wooden and stone swords and spears (the copper
# spear, made of scrap, is the weapon at sea: John's call).

REMOVED = ["*_boat", "*_chest_boat", "bamboo_raft", "bamboo_chest_raft"]

OFF = {"neoforge:conditions": [{"type": "neoforge:never"}]}


def staged(advancement, needs):
    """The advancement, teaching its recipes once the player has one thing of each list in needs (or knows them)."""
    criteria = {"adrift_stage": {"trigger": "minecraft:inventory_changed",
                                 "conditions": {"items": [{"items": things if len(things) > 1 else things[0]} for things in needs]}}}
    for name, criterion in advancement.get("criteria", {}).items():
        if criterion.get("trigger") == "minecraft:recipe_unlocked":
            criteria[name] = criterion
    return {**advancement, "criteria": criteria, "requirements": [list(criteria)]}


def matches(name, patterns):
    return any(fnmatch.fnmatchcase(name, pattern) for pattern in patterns)


def client_jar():
    if len(sys.argv) > 1:
        return sys.argv[1]
    found = sorted(glob.glob(os.path.expanduser("~/.gradle/caches/neoformruntime/artifacts/minecraft_*_client.jar")))
    if not found:
        sys.exit("Give the path to Minecraft's client jar (built by the mod's Gradle build).")
    return found[-1]


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data) + "\n")


def main():
    for generated in [OUT / "advancement/recipes", OUT / "recipe"]:
        if generated.exists():
            shutil.rmtree(generated)
    taught = off = removed = staged_count = 0
    with zipfile.ZipFile(client_jar()) as jar:
        for entry in jar.namelist():
            if entry.startswith("data/minecraft/advancement/recipes/") and entry.endswith(".json") and not entry.endswith("/root.json"):
                advancement = json.loads(jar.read(entry))
                recipes = [r.split(":", 1)[-1] for r in advancement.get("rewards", {}).get("recipes", [])]
                if recipes and not any(matches(r, REMOVED) for r in recipes):
                    stage = next((needs for needs, patterns in STAGES if all(matches(r, patterns) for r in recipes)), None)
                    if stage is not None:
                        write(OUT / entry[len("data/minecraft/"):], staged(advancement, stage))
                        staged_count += 1
                        continue
                    if all(matches(r, LEARNED) for r in recipes):
                        taught += 1
                        continue
                write(OUT / entry[len("data/minecraft/"):], OFF)
                off += 1
            elif entry.startswith("data/minecraft/recipe/") and entry.endswith(".json"):
                name = entry.rsplit("/", 1)[-1][:-5]
                if matches(name, REMOVED):
                    write(OUT / "recipe" / f"{name}.json", OFF)
                    removed += 1
    print(f"taught {taught} of Minecraft's recipes as ever, {staged_count} along the way, stopped teaching {off}, "
          f"removed {removed} from the game")


if __name__ == "__main__":
    main()
