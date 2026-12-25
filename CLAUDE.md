# Adrift

README.md explains the repo; DESIGN.md is the design, with John's decisions marked "John's call". Adrift is an original
ocean-survival pack: never copy another game's names, story, creatures, places, items or art.

## Working on it

- Build: `cd mod && ./gradlew build`, with `JAVA_HOME` set to a JDK 25 (`/usr/lib/jvm/java-25-openjdk-amd64` in the
  cloud sessions).
- In-game check: `tools/raft_test.sh` (needs `xvfb-run`). It prints the test driver's `[adrift-test]` lines; logs are in
  `mod/build/raft-test/`, screenshots in `mod/run/screenshots/adrift_*.png`. A change to the raft should keep every
  step passing: the player stays aboard and stops at the rails, steering moves and turns the raft, the chest keeps its
  contents through a voyage, and the server logs no "moved wrongly" or kicks.
- When the raft's behaviour changes, update "The sailing raft" in DESIGN.md.
