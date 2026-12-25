# Adrift

An ocean-survival modpack for Minecraft 26.1.2 (NeoForge): you wake on four planks in an endless sea, hook what floats
past, and build a raft that becomes your home and your ship. It's an original pack; DESIGN.md has the plan and the
questions still to decide.

- `mod/` is the companion mod: everything no existing mod does. So far, the sailing raft.
- `tools/` holds scripts (the raft's in-game test).
- The packwiz pack around the mod comes next.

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
