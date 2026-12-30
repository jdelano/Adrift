# Mod list

Adrift is a **vanilla+** pack (John's call): Minecraft's own game, made for surviving at sea on a raft, with mods only
where they help that, and Adrift's own companion mod (`mod/`) for everything about the raft and the sea. The pack is a
packwiz pack at the repository's root (`pack.toml`, `index.toml`, `mods/`, `shaderpacks/`, `config/`).

**Where the list came from:** The Eternal Blade's 196 mods, also on NeoForge 26.1.2, were the starting point.
53 stay (with the two Complementary shader packs); 143 are left out, below, each with the reason. The files in
`mods/` and `shaderpacks/` are The Eternal Blade's own, so each is the same release it plays with. `tools/check_deps.py`
(The Eternal Blade's) reads every jar's metadata and finds each kept mod's required dependencies in the pack, and no
declared incompatibility.

**Changed from The Eternal Blade's files:** sixteen mods that only do anything on a player's computer are marked
`side = "client"`, so a server installed from the pack leaves them out (Euphoria Patches stops a dedicated server from
starting at all): Sodium, Sodium Extra, Iris, Euphoria Patches, ImmediatelyFast, FancyMenu, Drippy Loading Screen,
Konkrete, Melody, Just Zoom, Controlling, Searchables, Mouse Tweaks, Toast Control, Enchantment Descriptions and
Prickle.

**Adding a mod:** check it fits a raft world first (DESIGN.md), then its `.pw.toml`, `python3 tools/refresh_index.py`,
`python3 -I tools/check_deps.py . <scratch dir> <report.json>`, and `tools/raft_test.sh --pack`, which runs the raft's
in-game test with every mod in the pack loaded.

## Kept

### Storage and inventory

| Mod | Why |
|---|---|
| Iron Vault | John's pick: one storage network, built from early-game materials, so everything the hook brings in stays findable. Built on the raft, it lives in the hold and works while you sail |
| Sophisticated Backpacks | Carry more ashore and on dives; its upgrades (pickup, feeding, magnet) cut inventory juggling |
| Tool Belt | Tools off the hotbar |
| Inventory Essentials | Move whole stacks and all of a kind with one click |
| Mouse Tweaks | Drag and scroll to move items |
| Crafting Tweaks | Clear, balance or rotate the crafting grid with a button |
| TrashSlot | Throw away junk without dropping it |
| Curios API | Gives the backpack a back slot and the tool belt a belt slot, so neither takes an armour slot |

### Food

| Mod | Why |
|---|---|
| AppleSkin | Shows how filling each food is and how much saturation you have: useful now that hunger runs faster |
| Cooking for Blockheads | A galley: a cooking book that shows what you can make from what's in the raft's stores. Its oven is later game (John's call): the companion mod's recipe for it is glass, gold, a furnace and iron (not black stained glass, which needs dye from squid the calm sea doesn't have), taught once the player has gold, not a furnace. Its spice rack, fruit basket and cookie jar wait for its cookbook (they were taught by planks, at sea: John's call) |

### The sea

| Mod | Why |
|---|---|
| Storms | John's weather: squalls, hurricanes, storm surges and tsunamis at sea. The companion mod reads its wind (not required: without it the sea is calm): it pushes and rocks the raft, furls its sails in a gale, drags its anchor, a hurricane's waves crack planks, its storms show on the radar, and players aboard hold on against it (standing, mostly; crouching, wholly) |
| Underwater Village | Ocean structures to dive to, until Adrift's own reefs and wrecks |
| Lootr | Each crewmate gets their own loot from every barrel and chest, so the family doesn't race for it |

### Dying

| Mod | Why |
|---|---|
| Corail Tombstone | A player who dies leaves their things in a grave, and the companion mod puts the grave on the raft beside the core, where they respawn (John's calls: keep the grave, turn the rest off, grave on the raft). Everything else Tombstone does is off: see [Turned off in the pack](#turned-off-in-the-pack) |

### Quests and crews

| Mod | Why |
|---|---|
| FTB Quests | The quest book that guides each stage (DESIGN.md) |
| FTB Teams | Crews: shared quests and progress |
| FTB XMod Compat | Links FTB Quests to JEI and the other kept mods |

### Quality of life

| Mod | Why |
|---|---|
| Just Enough Items (JEI) | Recipes and uses for everything |
| Jade | Shows what you're looking at |
| Just Zoom | Zoom and a better spyglass, to spot islands and flotsam far off |
| Enchantment Descriptions | Says what each enchantment does |
| Clean Swing Through Grass | Hits what's behind grass, seagrass and kelp instead of the plant |
| Toast Control | Fewer pop-ups |
| Controlling | Search the key bindings |
| Configured | A settings screen for every mod |
| Hide Experimental Warning | Adrift's hold is a dimension of its own, so Minecraft calls every world 'experimental' and warns each time it opens; this hides that warning |
| Better Compatibility Checker | Marks a server that runs a different version of the pack |
| Simple Backups | Scheduled world backups: a raft is a lot of work to lose |
| Crash Assistant | After a crash, shows the logs to send |

### Performance and shaders

| Mod | Why |
|---|---|
| Sodium | Faster rendering |
| Sodium Extra | More graphics settings for Sodium |
| Iris Shaders | Shaders |
| Complementary Shaders: Reimagined | Shader pack; it treats Minecraft's water, the sea, as water |
| Complementary Shaders: Unbound | Shader pack, the same |
| Euphoria Patches | Adds Euphoria Patches' options to Complementary |
| ImmediatelyFast | Faster rendering of text, items and the HUD |
| FerriteCore | Less memory |
| ModernFix | Faster loading, less memory |
| FastFurnace | Faster furnace recipe lookups (no gameplay change) |
| FastWorkbench | Faster crafting table recipe lookups (no gameplay change) |
| FastSuite | Faster recipe loading |
| Clumps | Merges experience orbs, so less lag |
| spark | Finds what's causing lag |

### The menus

| Mod | Why |
|---|---|
| FancyMenu | The title screen and menus in Adrift's art |
| Drippy Loading Screen | The loading screen in Adrift's art |

### Libraries

| Mod | Why |
|---|---|
| FTB Library | Library for the FTB mods |
| MezzConfig | Library for JEI |
| Balm | Library for Cooking for Blockheads, Inventory Essentials, Crafting Tweaks and Trash Slot |
| Placebo | Library for the Fast mods and Toast Control |
| Prickle | Library for Enchantment Descriptions |
| Searchables | Library for Controlling |
| Collective | Library for Hide Experimental Warning |
| Sophisticated Core | Library for Sophisticated Backpacks |
| Konkrete | Library for FancyMenu, Drippy and Just Zoom |
| Melody | Library for FancyMenu |
| GuideME | Required by Iron Vault from 0.8.0, for its in-game guide (26.1.11-beta, the version Iron Vault is built against) |

## Left out

| Left out | Why |
|---|---|
| **Tech and automation:** Additional Enchanted Miner, Agritech: Evolved (ATE), AllTheCompressed, Applied Energistics 2, Building Gadgets, Charging Gadgets, Construction Sticks, DimStorage, Energy Meter, Flux Network Recreated, Hostile Neural Networks, Integrated Dynamics, Integrated Tunnels, Iron Furnaces, Iron Jetpacks, Item Collectors, Mining Gadgets, Modern Mekanism, Modern Mekanism: Generators, Modular Force Field Systems (MFFS), Modular Routers, Mystical Agradditions, Mystical Agriculture, Mystical Agriculture Tiered Crystals, Mystical Automation, NoMoreCraters, OpenBlocks Elevator, Pipe Connector, Pipez, Powah! (Rearchitected), Pylons, Ranged Pumps, Super Factory Manager, Trash Cans, Utilitarian | Adrift is vanilla+: the raft's machines will be its own (the still, the grill, nets), and power, pipes and auto-farms would skip the early game the pack is about |
| **Maps, teleporting and finders:** Explorer's Compass, FTB Chunks, FTB Essentials, JourneyMap, Nature's Compass, Waystones, WITS (What Is This Structure?) | They skip the voyage: finding your way by compass, chart and sight is the game (John's call on JourneyMap) |
| **Land worldgen, structures and dimensions:** Dungeon Crawl, Nether Trials & Chambers, Nullscape, Regions Unexplored, Stellaris, Tectonic, Terralith, The Undergarden, Towns and Towers, Underground Villages, Villages&Pillages, When Dungeons Arise | Adrift's world is an endless ocean with small islands, from its own world preset; these reshape land, fill it with towns and dungeons, or add dimensions |
| **Creatures, combat and RPG:** AttributeFix, Baubley Heart Canisters, Easy Piglins, Easy Villagers, IceAndFire Community Edition, Jonn's Trophies, Max Health Fix, More Dragon Eggs, Spider Overhaul, Training Dummy, Transmog, Wither Skeleton Tweaks | The Eternal Blade's dragons, bosses and gear; Adrift will have its own predator |
| **The Eternal Blade's own:** Eternal Blade Core, KubeGroovy | Its companion mod, and the recipe scripting its data needed; Adrift's companion mod carries its own data |
| **Decoration beyond vanilla+:** Camol, Chisel 3, Crystalix, Dyenamics, FramedBlocks, Luminax, Macaw's Paths and Pavings, MrCrayfish's Furniture Mod: Refurbished | Minecraft's own blocks cover building on the raft; these add whole new block sets (and paths, which a raft has no ground for) |
| **Croptopia** (and EpheroLib, its library) | John's call: hundreds of dishes Adrift doesn't need; Minecraft's own foods and the sea's are enough (it was in the pack until 0.10.0) |
| **Macaw's building blocks:** Macaw's Bridges, Macaw's Doors, Macaw's Fences and Walls, Macaw's Furniture, Macaw's Lights and Lamps, Macaw's Roofs, Macaw's Stairs, Macaw's Trapdoors, Macaw's Windows | John's call: their walls, windows and furniture don't match the rustic feel of a raft (they were in the pack until 0.10.0) |
| **Overlaps Adrift's design:** Comforts, Farming for Blockheads, Fireproof Boats, In World Recipes, Jumpy Boats, NetherPortalFix, Spice of Life: Carrot Edition | Each does something Adrift plans to do its own way, or works against it |
| **Quality of life Adrift doesn't need:** Better Advanced Tooltips, Better Advancements, Clickable advancements, Crafting on a stick, Crash Utilities, Default Options, Extreme sound muffler - (Neo)Forge, Fancy Tab Sections, FlickerFix, FTB Filter System, FTB Ranks, FTB Ultimine, Get It Together, Drops!, I'm Fast, Iris & Oculus Search, JEI Stuff, Just Enough Archaeology, Just Enough Professions (JEP), Just Enough Recipe Sharing (JERS), KeyBind Bundles, KeybindsPurger, Measurements, More Overlays Updated, Oracle Index | Small tools for things Adrift doesn't have (advancements as the guide, night vision, ranks) or for pack makers |
| **Libraries only left-out mods needed:** Architectury API, BBL Core, Cloth Config API (Fabric/Forge/NeoForge), Common Capabilities, Cristel Lib, CTM Lib, Cucumber Library, Cupboard, Cyclops Core, EdivadLib, ExoConfig, Framework, GeckoLib, GuideME, Jupiter, Lithostitched, Modonomicon, Patchouli, Potentials, Scalable Cat's Force, Shogi, Sky Aesthetics, SuperMartijn642's Config Lib, SuperMartijn642's Core Lib, Uranus | Nothing kept uses them |

## Turned off in the pack

**Corail Tombstone, all but its graves.** `tools/tombstone.py` writes it all: run it again after updating Tombstone.

| What | How |
|---|---|
| Every magic item (scrolls, tablets, books, dusts, gemstones, the Voodoo Poppet, the Grave's Key and the rest), its potions, Ghostly Shape after respawning, the Grave Guardian, Grave Souls, holiday events, undead village sieges | Its configs: see below. An item turned off loses its recipe, trades and loot |
| All 104 of its recipes (the decorative graves and marble too) | `mod/src/main/resources/data/tombstone/recipe/`: each replaced by a file that never loads (`neoforge:never`) |
| All 258 of its advancements, which are where its "knowledge of death" perks come from | `data/tombstone/advancement/`, the same way |
| Its 12 enchantments (Soulbound and the rest) at the enchanting table, in loot and in trades | The config, and `data/tombstone/tags/enchantment/enchantments.json`, emptied: the vanilla tags take them in through it |
| Its abandoned graves (a structure) and dead coral patches | `data/tombstone/tags/worldgen/biome/has_structure/*.json` emptied; `data/tombstone/neoforge/biome_modifier/dead_coral_patch.json` replaced by one that adds no features to no biomes |
| Its items in any loot, including what it adds to loot tables in code | `data/adrift/loot_modifiers/no_tombstone_loot.json`, the companion mod's `remove_mod_items` loot modifier |
| The extra drops it gives undead mobs in code | The companion mod's `compat/Tombstone` takes them out of the drops |
| Its items in JEI | `data/c/tags/item/hidden_from_recipe_viewers.json` |

The companion mod loads after Tombstone (`neoforge.mods.toml`), so its data replaces Tombstone's. What's left: a player's
grave, which keeps their things (Tombstone's default keeps 5% of their experience), and its admin commands
(`/tbrecovery` and the rest). Its key binding for the knowledge screen stays too, but there's no knowledge to earn.

## Set in the pack's configs

| Mod | File | Setting |
|---|---|---|
| Corail Tombstone | `config/tombstone-server.toml`, `config/tombstone-common.toml` (written by `tools/tombstone.py`) | Every magic item off, the Grave's Key too (`allowedMagicItems`), its potions and enchantments off, `ghostly_shape_duration = 0`, no Grave Guardian (`allow_grave_gardian`), no Grave Souls (`soul_chance = 0`), no holiday events or undead village sieges, and a copy of each player as they die (`backup_on_death`), for `/tbrecovery`. The files hold only these settings; NeoForge fills in the rest |
| Better Compatibility Checker | `config/bcc-common.json` | The pack's name and version. They go into crash reports, and the server list marks a server that runs this mod with a different pack or version. `tools/set_version.py` keeps the version in step |
| NeoForge loading screen | `config/fml/theme-default.json`, `theme-darkmode.json`, `adrift-loading.png` | The pack's key art as the background of the early loading screen, with the Mojang logo hidden so the art's title shows. The theme extends NeoForge's built-in one, so the progress bars and memory readout stay, and the dark-mode theme extends it in turn. The image must be a PNG |
| FancyMenu | `config/fancymenu/options.txt`, `customizablemenus.txt`, `customization/adrift_*.txt` | `show_welcome_screen = 'false'` skips the welcome window FancyMenu shows on the first launch, which is meant for pack makers. The title screen layout puts the key art (the loading screen's image) behind the menu and hides the Minecraft logo and splash text, so the art's own title shows; it also writes the pack's name and version in the top left corner, from `tools/set_version.py`. Three more put the same art behind the screens a world loads and closes through ("Preparing Resources...", "Saving world", "Loading terrain...", and the blank screen shown when leaving a server). Seven more put it, blurred and darkened as vanilla does its panorama, behind the menus off the title screen: the world list, Create New World, Edit World, the server list, Add Server, Direct Connection and the online-play warning. `customizablemenus.txt` turns customization on for each of these screens, which a layout needs. Every other screen shown with no world loaded (the options and their pages, the accessibility screen on the very first launch, the mod list) gets the same art from the companion mod (`client/MenuArt`, a scaled copy made by `tools/menu_art.py`), drawn where Minecraft would draw its panorama |

## Everything in the pack

- AppleSkin
- Balm
- Better Compatibility Checker
- Clean Swing Through Grass
- Clumps
- Collective
- Complementary Shaders: Reimagined
- Complementary Shaders: Unbound
- Configured
- Controlling
- Cooking for Blockheads
- Corail Tombstone
- Crafting Tweaks
- Crash Assistant
- Curios API
- Drippy Loading Screen
- Enchantment Descriptions
- Euphoria Patches
- FancyMenu
- FastFurnace
- FastSuite
- FastWorkbench
- FerriteCore
- FTB Library
- FTB Quests
- FTB Teams
- FTB XMod Compat
- GuideME
- Hide Experimental Warning
- ImmediatelyFast
- Inventory Essentials
- Iris Shaders
- Iron Vault
- Jade
- Just Enough Items (JEI)
- Just Zoom
- Konkrete
- Lootr
- Melody
- MezzConfig
- ModernFix
- Mouse Tweaks
- Placebo
- Prickle
- Searchables
- Simple Backups
- Sodium
- Sodium Extra
- Sophisticated Backpacks
- Sophisticated Core
- spark
- Storms
- Toast Control
- Tool Belt
- TrashSlot
- Underwater Village
