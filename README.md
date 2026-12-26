# Adrift

An ocean-survival modpack for Minecraft 26.1.2 (NeoForge): you wake on four planks in an endless sea, hook what floats
past, and build a raft that becomes your home and your ship. It's an original pack; DESIGN.md has the plan and the
questions still to decide.

- The packwiz pack is at the root: `pack.toml`, `index.toml`, `mods/` (each mod's metadata), `shaderpacks/` and
  `config/`. It's a vanilla+ pack of 64 mods: storage (Iron Vault, backpacks), food, Storms, graves, building blocks,
  quests, and performance and shaders. MODS.md lists them, why each is in, what was left out and why, and what the pack
  sets in their configs.
- `mod/` is the companion mod: everything no existing mod does. So far, the sailing raft, thirst, salt and fresh water,
  hunger and healing, and the key art behind menus.
- `tools/` holds scripts: the raft's in-game test, the pack's index and version, the mod's copy of the key art, and the
  mod's own textures (`textures.py`: change it, not the PNGs, and run it).

## The raft

Everyone starts on the raft's 3×3 core, which nothing can break. Put Raft Planks on the water beside it to grow it,
build anything on it, and put down a Helm facing the way to go: right-click the Helm to steer (forward and back for
speed, left and right to turn, sneak to let go). The raft's real blocks are kept in a dimension of their own, the hold,
where they never move, so furnaces, pipes and machines keep working while it sails.

Left alone, the raft drifts with the current. Right-click an Anchor on it to drop it, and the raft stays where it is
until you raise it again: go ashore and it'll be waiting.

## Staying alive

- **Thirst:** the droplets above the hunger bar. The sea is salt water: a bottle of it makes you thirstier. Boil it on a
  campfire or in a furnace for a bottle of fresh water, which quenches thirst. A cauldron holds fresh water (rain fills
  it), and Fresh Water is a fluid of its own, with its own bucket.
- **Hunger** runs down faster than in Minecraft.
- **Healing:** eating doesn't heal. Health comes back slowly while you're fed and watered, a Kelp Bandage (two dried
  kelp and a string) heals three hearts, and a night's sleep heals fully. Beds don't work on the raft yet.
- **Dying:** you respawn on the raft, and your things wait in a grave on its deck, beside the core: right-click it.

## Building and testing

- Build: `cd mod && ./gradlew build`, with `JAVA_HOME` set to a JDK 25.
- Try it: `./gradlew runClient` and make a world: you start on the raft. `/adrift raft go <speed> <turn>`, `/adrift
  raft info` and `/adrift thirst [value]` help testing.
- The in-game test: `tools/raft_test.sh`, or `tools/raft_test.sh --pack` to run it with every mod in the pack loaded
  (`tools/pack_mods.py` fetches them into the dev run folders).
- Checking the mods' dependencies: `python3 -I tools/check_deps.py . <scratch dir> <report.json>`.
- After changing the pack's files: `packwiz refresh`, or `python3 tools/refresh_index.py` where packwiz isn't installed.
- A new pack version: `python3 tools/set_version.py 0.2.0` (the pack and the title screen), then refresh the index.
