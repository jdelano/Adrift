#!/usr/bin/env python3
"""Corail Tombstone, down to its graves (John's call): writes the pack's Tombstone configs and the companion mod's data
that turns the rest of it off. Run it after changing Tombstone's version: python3 -I tools/tombstone.py

What it writes:
    config/tombstone-server.toml, config/tombstone-common.toml   every magic item off (the Grave's Key too), its potions
        and enchantments off, no Ghostly Shape after respawning, no Grave Guardian, Grave Souls, holiday events or
        village sieges. NeoForge reads these from config/ and fills in every other setting with Tombstone's default.
    mod/src/main/resources/data/tombstone/...                     Tombstone's data, overridden: every recipe and
        advancement removed (its advancements are where its "knowledge of death" perks come from), its enchantments
        taken out of the enchanting table, loot and trades, its abandoned graves and dead coral patches not generated.
    mod/src/main/resources/data/c/tags/item/hidden_from_recipe_viewers.json   all its items hidden from JEI.
    mod/src/main/resources/data/adrift/loot_modifiers/no_tombstone_loot.json  its items stripped from all loot.

The companion mod loads after Tombstone (neoforge.mods.toml), so its data replaces Tombstone's; compat/Tombstone strips
the undead drops Tombstone adds in code, and raft/RaftGraves puts each grave on the raft.
"""
import json
import shutil
import sys
import tomllib
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from pack_mods import fetch  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "mod/src/main/resources/data"
NEVER = {"neoforge:conditions": [{"type": "neoforge:never"}]}

MAGIC_ITEMS = ["grave_key", "voodoo_poppet", "receptacle_of_familiar", "book_of_disenchantment", "scroll_of_preservation",
               "scroll_of_knowledge", "tablet_of_recall", "tablet_of_home", "tablet_of_assistance", "tablet_of_cupidity",
               "tablet_of_guard", "scroll_of_unstable_intangibility", "scroll_of_feather_fall", "scroll_of_purification",
               "scroll_of_true_sight", "lost_tablet", "scroll_of_reach", "scroll_of_lightning_resistance",
               "scroll_of_frost_resistance", "scroll_of_aquatic_life", "scroll_of_mercy", "scroll_of_projectile_reflection",
               "dust_of_vanishing", "dust_of_frost", "book_of_recycling", "book_of_repairing", "book_of_magic_impregnation",
               "book_of_scribe", "book_of_soulbound", "book_of_oblivion", "smoke_ball", "seeker_rod", "christmas_hat",
               "bag_of_seeds", "magic_scroll", "gemstone_of_familiar", "gemstone_of_merchant", "gemstone_of_prayer",
               "gemstone_of_guardian"]
POTIONS = ["earthly_garden", "bait", "frostbite", "darkness", "discretion", "restoration", "weaver_walk", "giant_strength",
           "little_world"]
ENCHANTMENTS = ["soulbound", "spectral_bite", "magic_siphon", "plague_bringer", "curse_of_bones", "blessing", "frostbite",
                "spectral_conjurer", "incurable_wounds", "decrepitude", "sanctified", "ruthless_strike"]

SERVER = f"""# Written by tools/tombstone.py: only the settings the pack changes. Adrift keeps Corail Tombstone's graves and
# nothing else (John's call); NeoForge fills in every other setting with Tombstone's default.

[player_death]
\t#Adrift: 0, no Ghostly Shape after respawning.
\tghostly_shape_duration = 0

#Allows to customize or disable the enchantments
[enchantments]
\t#Adrift: none of Tombstone's enchantments at the enchanting table (the companion mod's data also takes them out
\t#of loot and trades).
{chr(10).join(f"	{e}_enchanting_table = false" for e in ENCHANTMENTS)}

#Allows to disable some potions
[potions]
\t#Adrift: Tombstone's potions and brewing recipes off.
{chr(10).join(f"	allow_{p} = false" for p in POTIONS)}

#Allows to disable some magic items
[allowedMagicItems]
\t#Adrift: every magic item off, the Grave's Key too: graves are on the raft, where players respawn. With an item off,
\t#Tombstone drops its recipe, its trades and its loot.
{chr(10).join(f"	allow_{i} = false" for i in MAGIC_ITEMS)}
"""

COMMON = """# Written by tools/tombstone.py: only the settings the pack changes. Adrift keeps Corail Tombstone's graves and
# nothing else (John's call); NeoForge fills in every other setting with Tombstone's default.

#For settings related to village sieges
[village_siege]
\t#Adrift: false. Vanilla's rare zombie siege happens instead of Tombstone's undead sieges.
\thandle_village_siege = false

#For settings related to decorative graves
[decorative_grave]
\t#Adrift: false. The Grave Guardian sells Tombstone's magic.
\tallow_grave_gardian = false
\t#Adrift: 0. Grave Souls enchant magic items and teach rituals.
\tsoul_chance = 0

#For settings related to the command recovery and auto-save of players
[recovery]
\t#Adrift: true. A copy of each player just before they die: /tbrecovery load_player <player> <copy> puts one back.
\tbackup_on_death = true

#For settings related to special events
[special_events]
\t#Adrift: no holiday events (Halloween's lollipops, Christmas's gifts and hats, Spring Bloom).
\tallow_halloween = false
\tallow_christmas = false
\tallow_spring_bloom = false
"""


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n")


def main():
    with open(ROOT / "mods/corail-tombstone.pw.toml", "rb") as f:
        jar = zipfile.ZipFile(fetch(tomllib.load(f)))
    names = jar.namelist()
    shutil.rmtree(DATA / "tombstone", ignore_errors=True)
    counts = {}
    for kind in ("recipe", "advancement"):
        files = [n for n in names if n.startswith(f"data/tombstone/{kind}/") and n.endswith(".json")]
        for name in files:
            write(DATA / name[len("data/"):], NEVER)
        counts[kind] = len(files)
    write(DATA / "tombstone/tags/enchantment/enchantments.json", {"replace": True, "values": []})
    for kind in ("land", "ocean"):
        write(DATA / f"tombstone/tags/worldgen/biome/has_structure/abandoned_grave_{kind}.json", {"replace": True, "values": []})
    # This NeoForge has no "none" biome modifier: one that adds no features to no biomes does nothing.
    write(DATA / "tombstone/neoforge/biome_modifier/dead_coral_patch.json",
          {"type": "neoforge:add_features", "biomes": [], "features": [], "step": "vegetal_decoration"})
    items = sorted(n.split("/")[-1][:-5] for n in names if n.startswith("assets/tombstone/items/") and n.endswith(".json"))
    write(DATA / "c/tags/item/hidden_from_recipe_viewers.json",
          {"values": [{"id": f"tombstone:{i}", "required": False} for i in items]})
    write(DATA / "adrift/loot_modifiers/no_tombstone_loot.json",
          {"type": "adrift:remove_mod_items", "conditions": [], "namespace": "tombstone"})
    (ROOT / "config/tombstone-server.toml").write_text(SERVER)
    (ROOT / "config/tombstone-common.toml").write_text(COMMON)
    print(f"{counts['recipe']} recipes and {counts['advancement']} advancements removed, {len(items)} items hidden; "
          "configs written")


if __name__ == "__main__":
    main()
