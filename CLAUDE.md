# Adrift

README.md explains the repo; DESIGN.md is the design, with John's decisions marked "John's call". Adrift is an original
ocean-survival pack: never copy another game's names, story, creatures, places, items or art.

## Working on it

- Build: `cd mod && ./gradlew build`, with `JAVA_HOME` set to a JDK 25 (`/usr/lib/jvm/java-25-openjdk-amd64` in the
  cloud sessions).
- In-game check: `tools/raft_test.sh` (needs `xvfb-run`). It prints the test driver's `[adrift-test]` lines; logs are in
  `mod/build/raft-test/`, screenshots in `mod/run/screenshots/adrift_*.png`. A change to the raft should keep every step
  passing: the player joins onto the core and stays aboard throughout, planks lash on, the furnace, chest and helm
  place, the furnace screen stays open while sailing and the furnace smelts, the helm steers, the chest's drop lands on
  the deck, the core won't break, a raft plank clicked on the deck is built there and none ends up in the sea, the raft
  drifts with the anchor up and holds still with it down, salt water makes thirst worse and fresh water quenches it, a
  bottle dipped in the sea holds salt water, a full stomach doesn't heal and a kelp bandage does, a player who dies
  finds their grave on the raft and gets their things back from it (with `--pack`, which loads Corail Tombstone), and
  the server logs no "moved wrongly" or kicks.
- When the raft's behaviour changes, update "The sailing raft" in DESIGN.md; when thirst, hunger or healing changes,
  "Surviving".
- The mod's own textures are drawn by `tools/textures.py`: change the script, not the PNGs, then run it.
- Corail Tombstone is cut down to its graves by `tools/tombstone.py` (configs, and data in the companion mod): run it
  again after changing Tombstone's version.
- The pack: after changing anything under `config/`, `mods/` or the other pack files, refresh `index.toml` and
  `pack.toml` (`packwiz refresh`; in the cloud sessions, which have no packwiz, `python3 tools/refresh_index.py`, which
  writes the same). Keep MODS.md up to date with the pack's mods and config settings. Adrift is vanilla+ (John's
  call): a new mod has to fit a raft world. After changing the mods, run `python3 -I tools/check_deps.py . <scratch dir>
  <report.json>` and `tools/raft_test.sh --pack` (the in-game test with every mod in the pack loaded).
- The key art (`config/fml/adrift-loading.png`) is used by NeoForge's loading screen theme, every FancyMenu layout, and
  the companion mod's scaled copy: when it changes, run `python3 tools/menu_art.py`.
