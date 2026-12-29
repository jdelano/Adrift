#!/usr/bin/env python3
"""Writes Adrift's ocean world into the companion mod's data (John's call: water everywhere down to a seafloor of varying
depth, with small islands now and then; the islands are the companion mod's world/IslandStructure). Change this script,
not the JSON, then run it: python3 tools/ocean_world.py

    data/adrift/worldgen/noise_settings/ocean.json      the terrain: the seafloor's height, bedrock, sand, gravel, clay
    data/adrift/tags/worldgen/biome/ocean_world.json    the world's oceans (islands and their plants go in these)
    data/minecraft/worldgen/world_preset/normal.json    Minecraft's default world type, replaced by the ocean world, so
                                                        new worlds and servers get it; "Ocean" on the world type button
    data/adrift/worldgen/structure*/                    the islands' spread, and the story's nine lighthouses (each where
                                                        world/Lighthouses puts it: every chunk is looked at) and drowned
                                                        tower (story/DrownedTower)
    data/adrift/worldgen/placed_feature/island_*.json,  what grows on the islands
    data/adrift/neoforge/biome_modifier/island_plants.json
    data/adrift/neoforge/biome_modifier/no_drowned.json no drowned in the ocean world: the sea's danger is Adrift's own
                                                        predator, and a raft shouldn't be under trident fire every night
"""
import json
import os

DATA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "mod", "src", "main", "resources", "data")
def w(path, obj):
    full = os.path.join(DATA, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')

def noise(name, xz):
    return {"type": "minecraft:noise", "noise": name, "xz_scale": xz, "y_scale": 0.0}
def add(a, b): return {"type": "minecraft:add", "argument1": a, "argument2": b}
def mul(a, b): return {"type": "minecraft:mul", "argument1": a, "argument2": b}

# The seafloor's height, in blocks: around y -20, with broad deeps and banks (continentalness) and smaller swells
# (erosion), from about y -58 (just above the bedrock) to about y 20 (over 40 blocks below the surface at 63).
floor = {"type": "minecraft:cache_2d", "argument":
         {"type": "minecraft:clamp", "min": -58.0, "max": 20.0, "input":
          add(-20.0, add(mul(34.0, noise("minecraft:continentalness", 2.0)), mul(8.0, noise("minecraft:erosion", 3.0))))}}
height = {"type": "minecraft:y_clamped_gradient", "from_y": -64, "to_y": 320, "from_value": -64.0, "to_value": 320.0}
# Solid below the seafloor: the floor's height less the block's.
density = {"type": "minecraft:interpolated", "argument": add(floor, mul(-1.0, height))}
shifted = lambda n: {"type": "minecraft:shifted_noise", "noise": n, "shift_x": "minecraft:shift_x", "shift_y": 0.0,
                     "shift_z": "minecraft:shift_z", "xz_scale": 0.25, "y_scale": 0.0}
block = lambda name: {"type": "minecraft:block", "result_state": {"Name": name}}
cond = lambda c, r: {"type": "minecraft:condition", "if_true": c, "then_run": r}
w('adrift/worldgen/noise_settings/ocean.json', {
    "sea_level": 63,
    "disable_mob_generation": False,
    "aquifers_enabled": False,
    "ore_veins_enabled": False,
    "legacy_random_source": False,
    "default_block": {"Name": "minecraft:stone"},
    "default_fluid": {"Name": "minecraft:water", "Properties": {"level": "0"}},
    "noise": {"min_y": -64, "height": 384, "size_horizontal": 1, "size_vertical": 2},
    "noise_router": {
        "barrier": 0.0, "fluid_level_floodedness": 0.0, "fluid_level_spread": 0.0, "lava": 0.0,
        "temperature": shifted("minecraft:temperature"), "vegetation": shifted("minecraft:vegetation"),
        "continents": 0.0, "erosion": 0.0, "depth": 0.0, "ridges": 0.0,
        "preliminary_surface_level": {"type": "minecraft:find_top_surface", "density": density, "upper_bound": 64.0,
                                      "lower_bound": -64, "cell_height": 8},
        "final_density": density,
        "vein_toggle": 0.0, "vein_ridged": 0.0, "vein_gap": 0.0,
    },
    "spawn_target": [{"temperature": [-1.0, 1.0], "humidity": [-1.0, 1.0], "continentalness": [-1.0, 1.0],
                      "erosion": [-1.0, 1.0], "weirdness": [-1.0, 1.0], "depth": 0.0, "offset": 0.0}],
    "surface_rule": {"type": "minecraft:sequence", "sequence": [
        cond({"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor",
              "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, block("minecraft:bedrock")),
        # The seafloor: sand, with patches of gravel and of clay.
        cond({"type": "minecraft:stone_depth", "offset": 0, "add_surface_depth": True, "secondary_depth_range": 0,
              "surface_type": "floor"},
             {"type": "minecraft:sequence", "sequence": [
                 cond({"type": "minecraft:noise_threshold", "noise": "minecraft:gravel", "min_threshold": 0.3,
                       "max_threshold": 1.7976931348623157e308}, block("minecraft:gravel")),
                 cond({"type": "minecraft:noise_threshold", "noise": "minecraft:surface", "min_threshold": 0.6,
                       "max_threshold": 1.7976931348623157e308}, block("minecraft:clay")),
                 block("minecraft:sand")]}),
    ]},
})

# The oceans, by temperature (and depth by humidity). No frozen oceans: their icebergs would trap a raft.
def biome(name, t, h=(-1.0, 1.0)):
    return {"biome": name, "parameters": {"temperature": list(t), "humidity": list(h), "continentalness": [-1.0, 1.0],
                                          "erosion": [-1.0, 1.0], "weirdness": [-1.0, 1.0], "depth": 0.0, "offset": 0.0}}
SHALLOW, DEEP = (-0.35, 1.0), (-1.0, -0.35)
biomes = [biome("minecraft:warm_ocean", (0.55, 1.0)),
          biome("minecraft:lukewarm_ocean", (0.2, 0.55), SHALLOW), biome("minecraft:deep_lukewarm_ocean", (0.2, 0.55), DEEP),
          biome("minecraft:ocean", (-0.3, 0.2), SHALLOW), biome("minecraft:deep_ocean", (-0.3, 0.2), DEEP),
          biome("minecraft:cold_ocean", (-1.0, -0.3), SHALLOW), biome("minecraft:deep_cold_ocean", (-1.0, -0.3), DEEP)]
w('adrift/tags/worldgen/biome/ocean_world.json', {"values": [b["biome"] for b in biomes]})

# Minecraft's default world type, which new worlds (and servers) get unless told otherwise, becomes the ocean world.
w('minecraft/worldgen/world_preset/normal.json', {"dimensions": {
    "minecraft:overworld": {"type": "minecraft:overworld", "generator": {
        "type": "minecraft:noise", "biome_source": {"type": "minecraft:multi_noise", "biomes": biomes}, "settings": "adrift:ocean"}},
    "minecraft:the_end": {"type": "minecraft:the_end", "generator": {
        "type": "minecraft:noise", "biome_source": {"type": "minecraft:the_end"}, "settings": "minecraft:end"}},
    "minecraft:the_nether": {"type": "minecraft:the_nether", "generator": {
        "type": "minecraft:noise", "biome_source": {"type": "minecraft:multi_noise", "preset": "minecraft:nether"},
        "settings": "minecraft:nether"}},
}})
# The islands (world/IslandStructure): one somewhere in each 20 by 20 chunks (320 blocks), at least 8 chunks from the
# next, in the ocean world's oceans.
w('adrift/worldgen/structure/island.json', {"type": "adrift:island", "biomes": "#adrift:ocean_world", "spawn_overrides": {},
                                             "step": "surface_structures", "terrain_adaptation": "none"})
w('adrift/worldgen/structure_set/islands.json', {"placement": {"type": "minecraft:random_spread", "salt": 731942,
                                                               "separation": 8, "spacing": 20},
                                                 "structures": [{"structure": "adrift:island", "weight": 1}]})

# The drowned tower west of the Fifth Light (world/DrownedTowerStructure, story/DrownedTower): every chunk is looked at,
# as the lights' are, and the one it stands in builds it.
w('adrift/worldgen/structure/drowned_tower.json', {"type": "adrift:drowned_tower", "biomes": "#adrift:ocean_world", "spawn_overrides": {},
                                                    "step": "surface_structures", "terrain_adaptation": "none"})
w('adrift/worldgen/structure_set/drowned_tower.json', {"placement": {"type": "minecraft:random_spread", "salt": 5309114,
                                                                    "separation": 0, "spacing": 1},
                                                      "structures": [{"structure": "adrift:drowned_tower", "weight": 1}]})

# The Rise, past the Ninth Light, where the road ends and the survivors camp (world/RiseStructure, story/Survivors): every
# chunk is looked at, as the lights' are, and the one its middle is in builds it.
w('adrift/worldgen/structure/rise.json', {"type": "adrift:rise", "biomes": "#adrift:ocean_world", "spawn_overrides": {},
                                          "step": "surface_structures", "terrain_adaptation": "none"})
w('adrift/worldgen/structure_set/rise.json', {"placement": {"type": "minecraft:random_spread", "salt": 8817023,
                                                            "separation": 0, "spacing": 1},
                                              "structures": [{"structure": "adrift:rise", "weight": 1}]})

# The fleet's four lost boats, between the Ninth Light and the Rise (world/DerelictStructure, story/Fleet): every chunk
# is looked at, as the lights' are, and the one a boat lies in builds her.
w('adrift/worldgen/structure/derelict.json', {"type": "adrift:derelict", "biomes": "#adrift:ocean_world", "spawn_overrides": {},
                                              "step": "surface_structures", "terrain_adaptation": "none"})
w('adrift/worldgen/structure_set/derelicts.json', {"placement": {"type": "minecraft:random_spread", "salt": 6620417,
                                                                 "separation": 0, "spacing": 1},
                                                   "structures": [{"structure": "adrift:derelict", "weight": 1}]})

# What grows on them. Each has a placed feature of Adrift's own: Minecraft wants every feature several biomes share in
# the same order in each, and vanilla's grass, flower and sugar cane patches are already in other biomes' lists. Off the
# islands these oceans are water, so the features fail at once there.
surface = [{"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, {"type": "minecraft:biome"}]
w('adrift/worldgen/placed_feature/island_trees.json', {"feature": "minecraft:trees_birch_and_oak_leaf_litter", "placement": [
    {"type": "minecraft:count", "count": 4}, {"type": "minecraft:in_square"},
    {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0},
    {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"},
    {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive",
                                                              "state": {"Name": "minecraft:oak_sapling", "Properties": {"stage": "0"}}}},
    {"type": "minecraft:biome"}]})
w('adrift/worldgen/placed_feature/island_grass.json', {"feature": "minecraft:grass", "placement": [{"type": "minecraft:count", "count": 6}] + surface})
w('adrift/worldgen/placed_feature/island_flowers.json', {"feature": "minecraft:flower_default", "placement": [{"type": "minecraft:count", "count": 1}] + surface})
water = lambda dx, dz: {"type": "minecraft:matching_fluids", "fluids": ["minecraft:water", "minecraft:flowing_water"], "offset": [dx, -1, dz]}
w('adrift/worldgen/placed_feature/island_sugar_cane.json', {"feature": "minecraft:sugar_cane", "placement": [
    {"type": "minecraft:count", "count": 6}, {"type": "minecraft:in_square"},
    {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, {"type": "minecraft:biome"},
    {"type": "minecraft:count", "count": 20},
    {"type": "minecraft:random_offset", "xz_spread": {"type": "minecraft:trapezoid", "max": 4, "min": -4, "plateau": 0},
     "y_spread": {"type": "minecraft:trapezoid", "max": 0, "min": 0, "plateau": 0}},
    # Vanilla's check (its sugar cane feature has none of its own): air, ground cane grows on, and water beside it.
    {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
        {"type": "minecraft:matching_block_tag", "tag": "minecraft:air"},
        {"type": "minecraft:would_survive", "state": {"Name": "minecraft:sugar_cane", "Properties": {"age": "0"}}},
        {"type": "minecraft:any_of", "predicates": [water(1, 0), water(-1, 0), water(0, 1), water(0, -1)]}]}}]})
w('adrift/neoforge/biome_modifier/island_plants.json', {"type": "neoforge:add_features", "biomes": "#adrift:ocean_world",
    "features": ["adrift:island_trees", "adrift:island_grass", "adrift:island_flowers", "adrift:island_sugar_cane"],
    "step": "vegetal_decoration"})
w('adrift/worldgen/structure/lighthouse.json', {"type": "adrift:lighthouse", "biomes": "#adrift:ocean_world",
    "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "none"})
w('adrift/worldgen/structure_set/lighthouses.json', {"structures": [{"structure": "adrift:lighthouse", "weight": 1}],
    "placement": {"type": "minecraft:random_spread", "spacing": 1, "separation": 0, "salt": 4715873}})
w('adrift/neoforge/biome_modifier/no_drowned.json', {"type": "neoforge:remove_spawns", "biomes": "#adrift:ocean_world",
    "entity_types": "minecraft:drowned"})
print("written")
