# Adrift

An ocean-survival modpack for Minecraft 26.1.2 (NeoForge): you wake on four planks in an endless sea, hook what floats
past, and build a raft that becomes your home and your ship. It's an original pack; DESIGN.md has the plan and the
questions still to decide.

- The packwiz pack is at the root: `pack.toml`, `index.toml`, `mods/` (each mod's metadata) and `config/`. MODS.md lists
  its mods and what the pack sets in their configs. So far it dresses the menus in the pack's key art
  (`config/fml/adrift-loading.png`); the gameplay mods come next.
- `mod/` is the companion mod: everything no existing mod does. So far, the sailing raft, and the key art behind menus.
- `tools/` holds scripts: the raft's in-game test, the pack's index and version, and the mod's copy of the key art.

## The raft

Everyone starts on the raft's 3×3 core, which nothing can break. Put Raft Planks on the water beside it to grow it,
build anything on it, and put down a Helm facing the way to go: right-click the Helm to steer (forward and back for
speed, left and right to turn, sneak to let go). The raft's real blocks are kept in a dimension of their own, the hold,
where they never move, so furnaces, pipes and machines keep working while it sails.

## Building and testing

- Build: `cd mod && ./gradlew build`, with `JAVA_HOME` set to a JDK 25.
- Try it: `./gradlew runClient` and make a world: you start on the raft. `/adrift raft go <speed> <turn>` and `info`
  help testing.
- The in-game test: `tools/raft_test.sh`.
- After changing the pack's files: `packwiz refresh`, or `python3 tools/refresh_index.py` where packwiz isn't installed.
- A new pack version: `python3 tools/set_version.py 0.2.0` (the pack and the title screen), then refresh the index.
