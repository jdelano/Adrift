#!/usr/bin/env python3
"""Which of Minecraft's recipes Adrift players learn (John's call: the crafting picker shows only learned recipes, and
those only the ones the game needs; no boats, which would skip the raft).

Minecraft teaches a recipe through an advancement (data/minecraft/advancement/recipes/...) that fires when the player
picks up an ingredient: planks alone teach boats, stairs, signs, buttons and more. This writes, into the companion mod:

- an override that turns off (NeoForge's "never" condition) every one of those advancements whose recipe isn't in
  LEARNED below, so the recipe book, and with it the picker, holds only what's needed at sea; and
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

LEARNED = [
    # Wooden building: what a raft's cabins and an island camp are made of.
    *[f"{wood}_{part}" for wood in WOODS for part in ["planks", "slab", "stairs", "fence", "fence_gate", "door", "trapdoor", "sign"]],
    "bamboo_block", "stick", "ladder", "glass", "glass_pane",
    # Tools, weapons and armour.
    *[f"{metal}_{tool}" for metal in METALS for tool in ["axe", "hoe", "pickaxe", "shovel", "sword", "spear"]],
    *[f"{kind}_{piece}" for kind in ARMOUR for piece in ["helmet", "chestplate", "leggings", "boots"]],
    "turtle_helmet", "bow", "arrow", "shield", "fishing_rod", "flint_and_steel", "shears", "compass", "spyglass",
    # Food and cooking.
    "bread", "cake", "cookie", "pumpkin_pie", "mushroom_stew", "beetroot_soup", "rabbit_stew_*", "golden_apple", "golden_carrot",
    "baked_potato*", "cooked_*", "dried_kelp*", "sugar_from_sugar_cane", "wheat", "melon_seeds", "pumpkin_seeds", "bone_meal",
    "bowl",
    # Light, storage, work and water.
    "torch", "lantern", "campfire", "crafting_table", "chest", "barrel", "furnace", "smoker", "blast_furnace", "composter",
    "bucket", "glass_bottle", "cauldron", "paper", "leather",
    # Metal: smelting what the crates and wrecks give, and the chain for an anchor.
    "iron_ingot_from_*", "gold_ingot_from_*", "copper_ingot*", "iron_nugget*", "gold_nugget*", "copper_nugget*", "iron_chain",
    "raw_iron", "raw_gold", "raw_copper", "charcoal",
    # The sea's own.
    "conduit",
]

REMOVED = ["*_boat", "*_chest_boat", "bamboo_raft", "bamboo_chest_raft"]

OFF = {"neoforge:conditions": [{"type": "neoforge:never"}]}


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
    taught = off = removed = 0
    with zipfile.ZipFile(client_jar()) as jar:
        for entry in jar.namelist():
            if entry.startswith("data/minecraft/advancement/recipes/") and entry.endswith(".json") and not entry.endswith("/root.json"):
                advancement = json.loads(jar.read(entry))
                recipes = [r.split(":", 1)[-1] for r in advancement.get("rewards", {}).get("recipes", [])]
                if recipes and all(matches(r, LEARNED) and not matches(r, REMOVED) for r in recipes):
                    taught += 1
                    continue
                write(OUT / entry[len("data/minecraft/"):], OFF)
                off += 1
            elif entry.startswith("data/minecraft/recipe/") and entry.endswith(".json"):
                name = entry.rsplit("/", 1)[-1][:-5]
                if matches(name, REMOVED):
                    write(OUT / "recipe" / f"{name}.json", OFF)
                    removed += 1
    print(f"taught {taught} of Minecraft's recipes, stopped teaching {off}, removed {removed} from the game")


if __name__ == "__main__":
    main()
