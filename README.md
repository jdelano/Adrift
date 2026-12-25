# Adrift

An ocean-survival modpack for Minecraft 26.1.2 (NeoForge): you wake on four planks in an endless sea, hook what floats
past, and build a raft that becomes your home and your ship. It's an original pack; DESIGN.md has the plan and the
questions still to decide.

- `mod/` is the companion mod: everything no existing mod does. So far, the sailing raft.
- `tools/` holds scripts (the raft's in-game test).
- The packwiz pack around the mod comes next.

## The sailing raft

Build a raft of Raft Planks (they go straight onto the water), put a Helm on it facing the way to go, and right-click
the Helm to set sail. Right-click it again to steer (forward and back for speed, left and right to turn, sneak to let
go); sneak and right-click it to drop anchor. Everything joined to the Helm above the water sails with it, and everyone
standing on it is carried along.

## Building and testing

- Build: `cd mod && ./gradlew build`, with `JAVA_HOME` set to a JDK 25.
- Try it: `./gradlew runClient`, make a world, and use `/adrift raft build`, `sail`, `go <speed> <turn>`, `anchor`
  and `info`.
- The in-game test: `tools/raft_test.sh`.
