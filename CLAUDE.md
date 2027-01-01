# Adrift

README.md explains the repo; DESIGN.md is the design, with John's decisions marked "John's call". Adrift is an original
ocean-survival pack: never copy another game's names, story, creatures, places, items or art.

## Working on it

- Build: `cd mod && ./gradlew build`, with `JAVA_HOME` set to a JDK 25 (`/usr/lib/jvm/java-25-openjdk-amd64` in the
  cloud sessions).
- In-game check: `tools/raft_test.sh` (needs `xvfb-run`). It prints the test driver's `[adrift-test]` lines; logs are in
  `mod/build/raft-test/`, screenshots in `mod/run/screenshots/adrift_*.png`. A change to the raft should keep every step
  passing: the player joins onto the core carrying only the story book and stays aboard throughout, planks lash on, the
  furnace, chest and helm place, the furnace screen stays open while sailing and the furnace smelts, the helm steers
  (only once a sail is up: without one the raft only drifts; with one set it turns and sails at the current's speed),
  the chest's drop lands on the deck, the core won't break, a raft plank clicked on the deck is built there and none
  ends up in the sea, the raft drifts with the anchor up and holds still with it down, salt water makes thirst worse and
  fresh water quenches it, a bottle dipped in the sea holds salt water, a full stomach doesn't heal and a kelp bandage
  does, a player who dies finds their grave on the raft and gets their things back from it (with `--pack`, which loads
  Corail Tombstone), a piece of flotsam in the drifting raft's way slides past its edge without going in ("0 ticks
  inside the raft"), a piece right-clicked in reach is picked up and a barrel gives its supplies, the hook catches a
  piece and brings it back when reeled in, flotsam is set afloat round the raft, the crafting picker crafts what fits
  2×2 from the inventory and refuses a chest until a crafting table is near (then makes it), the predator comes for a
  swimmer only after a while, stops when they climb out, eats one who stays in, is driven back by a spear stab and,
  killed, drops raw eel, and bites an edge plank (leaving its marks, the fourth bite breaking it off) but never the
  core, a bitten plank is mended by the hammer only with a driftwood a bite, a carbon-infused plank lashed on can't be
  bitten while an edge plank with something on it can, and bitten through it drops what stood on it, a flotsam net
  catches a piece floated beside it, a block aimed where the player stands is refused, a still filled with seawater and
  fed a driftwood boils it fresh (the client seeing its progress partway), a two-block hammock at night puts the player
  to sleep lying along it, steady as the raft drifts, and the night passes with them waking healed on the raft, a
  lighthouse built up the current from the raft (on its island, big enough to explore, built a chunk a tick, the test's
  clock held meanwhile; its steps don't need the raft in sight, and `/adrifttest board` brings the player back aboard)
  gives its logbook and lens from the keeper's chest, its station's beacon standing in the hut, (the First Light's own
  island) Tomas's note read at his cottage's lectern, the tower door staying locked by hand and opened by the tower key
  from the sunken locker in the boathouse's slip (too shallow for the eel), the five rungs the wave took put back, its
  lamp relights with the lens and its turning beam sweeps round, and with all nine lit (`/adrifttest lights all`) turns
  to point at the Rise and holds, its braziers lit out of order go out and lit in order open the keeper's vault (the
  next lens and the chart), a raft plank on the deck won't break by hand but does with the hammer and oak planks do by
  hand, the recipes learned hold no boat and no oak button but oak stairs, a cup dipped in the sea holds seawater, tips
  out when sneaking, pours into the still and dips back out of it, and drunk from is empty and makes thirst worse, and a
  cup of seawater right-clicked at the sea (not sneaking) is poured back, the lighthouse's advancements (its island
  reached, its puzzle, its light) are awarded and write their entries into the story book, a message in a bottle opens
  into a letter saying which light is dark and her beacon's frequency, a swimmer floating over iron ore mines it (in
  about 23 ticks with a stone pickaxe, as on land), the test island has its iron ore under five or more blocks of water,
  no hostile or water mob but the eel is near late in the run, the still broken on the raft drops onto the deck and is
  picked up when walked onto, and placed again goes on the bare deck (it has its own fire), a player sneaking at the
  deck's edge, leaning past it, stays aboard and steady, a flotsam net lashes onto the water beside the raft, flotsam
  alone teaches nothing that waits for the islands (no furnace, iron, tools, smoker, lantern, bow or Minecraft's
  campfire) but raw iron teaches the furnace and a log a wooden pickaxe, a plan studied teaches the rain catcher, which
  fills in the rain on the deck and a cup dips it, a sail put up from the deck stands three blocks tall and furls when
  clicked, a chart table on the deck lists the stations' beacons, an iron hook is thrown further and drawn as itself,
  and an island built with a wreck beside it (`/adrifttest wreck`) has her captain's chest holding the ship's log and a
  plan and her cargo chest its loot table, no block of her within eight of the surface, the drowned tower built beside
  the raft's course (`/adrifttest tower`) keeps every pocket dry and its hall's chest holds its records and Dr. Varga's
  pass, which opens the lower lab's bulkhead and gives the observatory's data, the eel doesn't count a diver inside it
  as in deep water, the diving mask makes a breath last three times as long, a fish trap lashed onto the water beside
  the raft catches fish, and a paddle wheel fed a driftwood gives the helm a throttle and burns only while the raft is
  driven forward, wheat planted in a planter and watered once grows to be harvested, a lit warding lantern keeps the eel
  off the raft and off a swimmer beside it, blocks put over the water beside the raft are refused while one on the deck
  isn't, and an infuser's screen takes iron nuggets and charcoal shift-clicked in and makes carbon steel nuggets, then
  those below and raft planks above make carbon-infused planks, and a hook a carbon hook, the direction finder's plan
  studied teaches the radio, a direction finder on the deck with a brine cell in, switched on, wants a third aerial mast
  with two up, and with three, its dials turned to the Second Light's frequency (`/adrifttest radio` gives it and her
  bearing), her island's blip on its radar glows at her distance and bearing off the raft's bow, among the islands round
  it, a frequency nobody sends on is static, its cell run down (`/adrifttest radio drain`) switches it off, and the
  cell's recipes (`/adrifttest radio craft`) make a charged cell from seawater, a bottle's or a cup's, leaving the
  bottle or cup, and at the end the Rise built off the raft's course (`/adrifttest rise`) has its six survivors round
  the fire and its signal fires unlit, Maren talks, the Fault Resonator set down there is tuned with the data, fed and
  charged, two clicks fire it, the epilogue runs through (its camera drawn exactly on its path every frame, with no
  stalls or jumps in speed, its scene built in its own dimension, the sea drained round the Rise off a vast plain, the
  plain greened with villages, the title; the test's game draws twelve chunks, as players do, so its screenshots show
  the plain's horizon) and everyone ends back where they stood with "The Rise" awarded, its journal entry written and
  the camp's signal fires lit (and in the ocean world, the world's own Rise, far past the Ninth, has generated with its
  camp and survivors), the camp's signal fires, put out, light again in answer once all nine burn, a lost boat built
  beside the Rise (`/adrifttest derelict`) has her hull and her log saying the way to the Rise (and in the ocean world,
  the world's own boat nearest the Rise has generated with hers, and the world's own First Light stands on its island,
  photographed), `/adrift epilogue` shows the cutscene again and brings the player back, none of Adrift's models fails
  to bake, and the server logs no "moved wrongly" or kicks. The test turns flotsam off at its start (`/adrifttest
  flotsam off`) so no stray piece takes its clicks. `ADRIFT_TEST_WORLD=normal tools/raft_test.sh` runs it in the default
  world type, which is Adrift's ocean world (`ADRIFT_TEST_SEED` picks the seed; with `--pack`, the world grows its
  plants and the grave test runs): run it after changing the world, how the raft launches, or how players board. It also
  drifts the raft into an island (`/adrifttest island`, sped up by `/adrifttest current`) and checks it flows round
  without stopping (a barrel set afloat before it goes round or washes away, and it has its crate and food), and
  screenshots a real island; and the radar's small islands within 700 blocks are all really there, and it misses none
  (`/adrifttest radar`); and the world's own Fifth, Sixth and Eighth puzzles, as its generation placed them (the
  strongbox on the seabed, the scratched signs, the hut's frames, seen from in the hut, since a far chunk's entities are
  found only once someone's near), take a wrong answer and open to the right one. `ADRIFT_TEST_ENDING=1` skips straight
  to the ending (the Rise, the resonator and the epilogue), for working on it; the full run checks it too.
  `ADRIFT_TEST_PUZZLES=1` checks the later lights' puzzles instead: each of the Fourth to the Ninth built on its island,
  then `/adrifttest puzzle n` gives a wrong answer through the pieces' own code (the vault stays locked) and the right
  one (it opens), and each is photographed (`/adrifttest puzzle n view`); run it after changing a puzzle, the lighthouse
  or its island. `ADRIFT_TEST_STORMS=1 tools/raft_test.sh --pack` checks storms at sea instead (Storms is in the pack):
  the raft fitted out (`/adrifttest storm setup`: a seven-square deck, a sail set, a rain catcher, the anchor up) and a
  category 4 hurricane pinned beside it (`/adrifttest storm hurricane`), the gale furls the sail, the wind drives the
  raft as its push says and drags it anchored, the sea rises, a crouching player holds on wholly and a standing one
  slides but stays aboard a second, a wave cracks a plank, the rain catcher fills, the eel's visit clock runs about four
  times as fast in the hurricane's sea, the eel sent (`/adrifttest storm frenzy`) chews through a plank and goes for a
  second before it leaves, a gnawfin school (`/adrifttest storm school`) settles at the planks and bites them, stabbed
  from the deck's edge a gnawfin dies (photographed at the planks), the radar shows the hurricane (photographed), once
  it's cleared the school goes, and a player crouching and then standing on the deck while the helm drives at full speed
  stays put; run it after changing the raft's weather, how players are carried, the radar, or what comes for the raft in
  a storm. The test's world has Storms' natural weather off (`tools/raft_test.sh` writes its server config), so no
  passing storm upsets a run. `ADRIFT_TEST_WORLD=normal ADRIFT_TEST_JOURNEY=1 tools/raft_test.sh` checks the journey
  commands (`/adrift journey`, an operator's, for trying a stage) instead: to each of the nine lights (the world's own
  islands generated as a player would find them), the drowned tower and the Rise, each with the player aboard the raft
  berthed off the place, its fittings and their kit as at that stage, the First's lamp and vault as the story has them
  (`/adrifttest lamp 0`), and a picture from the deck; run it after changing what the stages give, the raft's gear, or
  where the story's places stand. `ADRIFT_TEST_FIRSTLIGHT=1 tools/raft_test.sh` builds the First Light on her island and
  photographs it from about it (`52_first_light_*`: from the sea, the cove, the boathouse, the cottage in and out, the
  tower door and inside, the steps, a fire), for working on her looks. `ADRIFT_TEST_SECOND=1 tools/raft_test.sh` builds
  the Second Light on her island and plays her chain through (`/adrifttest secondlight` says where her quay ends, her
  bells and her tune): Ida's note read at her lectern, the lens refused by the lamp while the generator's dead, the
  generator salted against a hand and seawater, three cups dipped from the rain catcher on the engine house's roof
  flushing it clean, the flooded store's locker giving two spent cells, one filled again in the crafting grid with a
  nugget and a cup of seawater, the charged cell taken and the starter pulled (it runs), the lens then lighting the
  lamp, a bell rung out of her tune leaving the vault locked and the tune opening it; then it photographs her island
  (`53_second_light_*`). Run it after changing her island, her generator, the lamp, the bells, or the cells.
  `ADRIFT_TEST_THIRD=1 tools/raft_test.sh` builds the Third Light on her island, with the Tern on its reef, and plays
  her through (`/adrifttest thirdlight` says where her landing, fog bell, Tern, casks, rift and levers are): off her
  landing her fog thick and her fog bell seen swinging as it rings (photographed, `54_third_light_in_the_fog`), Oren's
  note read in his boat shed, the lens refused by the dry lamp, the Tern's captain's chest holding her log, her casks
  opened (the two inshore with a cask of oil each), the rift at the bridge measured (its two ends, the fallen span under
  the water, the rungs up each side), the oil poured into the lamp and the lens lighting it, the fog then gone
  (`54_third_light_the_fog_lifted`), a lever thrown that his log leaves down leaving the vault locked and the levers as
  his log says opening it; then it photographs her island. Run it after changing her island, her fog, the oil lamp, the
  levers, or a wreck. `ADRIFT_TEST_FOURTH=1 tools/raft_test.sh` builds the Fourth Light on her ridge and plays her
  through (`/adrifttest fourthlight` says where her charger's hub, its blades and her signal lamp are, and her
  goodnight): Bea's note read at her lectern, the lens refused while the batteries are flat, the bare hub tried by hand,
  the three blades taken up where they fell (on the beach, on the seabed in the shallows, in the store whose door is
  boarded), each fitted showing on the hub and the third setting it turning with the battery house's three bulbs lit,
  the lens then lighting the lamp, a wrong first flash on the signal lamp leaving the vault locked and her goodnight
  (crouching for the long flashes) opening it; then it photographs her island (`55_fourth_light_*`). Run it after
  changing her ridge, the charger, its blades, the signal lamp, or the wired lamp. `ADRIFT_TEST_FIFTH=1
  tools/raft_test.sh` builds the Fifth Light on her quarried hill and plays her through (`/adrifttest fifthlight` says
  where her quarry, its powder store and her strongbox are, and how much rubble): Kasimir's note read at his lectern,
  the tower door under all its rubble, the powder store's barrel holding two quarry charges and torches, a charge set
  down by the heap and lit with a torch, the blast (from well back) clearing every block of rubble, the lens lighting
  the lamp, and the key from the strongbox under the buoy opening the vault; then it photographs her island
  (`56_fifth_light_*`). Run it after changing her quarry, the charge, the rubble, or the strongbox. `ADRIFT_TEST_SIXTH=1
  tools/raft_test.sh` builds the Sixth Light on her hill and plays her through (`/adrifttest sixthlight` says where her
  figures' signs, the two slips, her boats and her garden are, and her number): Nell's note read at her lectern, her
  spade taken from the shed by the glasshouse, the slipped earth heaped over the grotto's mouth and the old cottage and
  a block of each dug out with the spade, the three figures read off their signs and matching her number, the lens
  lighting the lamp, the lock's handle at nought leaving the vault locked and the figures set on its dials opening it;
  then it photographs her island (`57_sixth_light_*`). Run it after changing her garden, the slips, or the lock.
  `ADRIFT_TEST_SEVENTH=1 tools/raft_test.sh` builds the Seventh Light, Arlo's rock, and plays it through (`/adrifttest
  seventhlight` says where his ladder, the lower room and its locker and his vanes are, and the lights they sight): from
  the stage at the stack's foot up the ladder onto its top, his note read on the gallery, the shaft from his hut's hatch
  whole to the lower room, the locker in the flooded room holding his sighting book, whose bearings match the puzzle's,
  the lens lighting the lamp, and the vanes turned by the book opening the vault; then it photographs the rock
  (`58_seventh_light_*`). Run it after changing the stack, the reef, the ladder, the lower room or the vanes.
  `ADRIFT_TEST_EIGHTH=1 tools/raft_test.sh` builds the Eighth Light, Sefa's fields and tor, and plays it through
  (`/adrifttest eighthlight` says where her stair runs, her barn's note and tools, her pasture, pen, hen house and nest
  box, her jetty and net shed's barrel are, and what Maren asked for): her note read in the barn, its tools barrel
  giving shears and an axe, the nest box eggs and feathers, the net shed cod, a sheep shorn and its wool picked up, a
  pig felled with the axe and its porkchop picked up, kelp cut in the cove and picked up, the stair walked up from the
  fields onto the tor, her chest's logbook, two of what Maren asked and a wrong one hung in the farmhouse's frames
  leaving the vault locked, the wrong one knocked out and the last she asked for opening it, and the lens lighting the
  lamp; then it photographs her island (`59_eighth_light_*`). Run it after changing her island, its buildings, the
  animals or the tithe. `ADRIFT_TEST_NINTH=1 tools/raft_test.sh` builds the Ninth Light, Maren's muster island, and
  plays it through (`/adrifttest ninthlight` says where her note's lectern at the boatyard, her chest and the long
  hall's middle, and the landing's shore are, and her pond's way across): her note read at the boatyard, her chest's
  logbook, a stone off her way stepped on sinking and the player washed back to the south bank, her way across stone by
  stone holding and the far bank's stone opening the vault, and the last lens lighting the last lamp; then it
  photographs her island (`60_ninth_light_*`). Run it after changing her island, the camp, the boatyard or the pond.
  `ADRIFT_TEST_SEED` picks the flat world's seed too, which places these islands' features.
- Test-only code (the in-game test's driver, `TestWorld`) goes in `mod/src/devtest`, which the dev runs load as part
  of the mod but its jar leaves out: players' jars carry no code that drives the game or takes screenshots, which
  antivirus scanners mistake for spyware.
- When the raft's behaviour changes, update "The sailing raft" in DESIGN.md; when thirst, hunger or healing changes,
  "Surviving".
- The story book's text is `mod/src/main/resources/data/adrift/story/book.txt`, a draft that's John's to rewrite: don't
  reword it unasked. The same goes for the keepers' logbooks, `data/adrift/story/lighthouses.txt`, the letters in
  bottles, `bottles.txt`, the wrecks' logs, `wrecks.txt`, the drowned tower's records, `drowned.txt`, the journal's
  later entries, `journal.txt`, what the survivors say, the lab's readings and the epilogue's captions, `survivors.txt`,
  the lost boats' logs, `fleet.txt`, and the notes left on the lighthouse islands for their chains, `islands.txt`. Where
  the nine lighthouses stand, and their puzzles' answers, and the Rise past the Ninth, come from the world's seed
  (`world/Lighthouses`, `story/Survivors`); keep them outside the drift lane.
- The mod's own textures are drawn by `tools/textures.py`: change the script, not the PNGs, then run it. Which of
  Minecraft's recipes players learn, and which are removed (boats), is set by `tools/recipes.py`, which writes the
  overrides under `data/minecraft/advancement/recipes` and `data/minecraft/recipe`: change it, not them, run it, and
  raise `craft/Learned`'s VERSION when its list shrinks.
- The ocean world's data (terrain, oceans, the island structure's spread, what grows on islands) is written by
  `tools/ocean_world.py`: change it, not the JSON. The small islands met while drifting must stay convex at every height
  (`world/IslandPiece`), so a raft never sticks; every island stays out of the drift lane (`world/Current`), so an idle
  raft never meets one. The nine lighthouse islands needn't be convex (John's call: by then the player steers round
  them): their coves bite in a fifth of the way at most, so what's set inland stays on land, and their headlands reach
  out an eighth at most, so the Fifth's keeps clear of the drowned tower (`world/StoryIsland`).
- Corail Tombstone is cut down to its graves by `tools/tombstone.py` (configs, and data in the companion mod): run it
  again after changing Tombstone's version.
- The pack: after changing anything under `config/`, `mods/` or the other pack files, refresh `index.toml` and
  `pack.toml` (`packwiz refresh`; in the cloud sessions, which have no packwiz, `python3 tools/refresh_index.py`, which
  writes the same). Keep MODS.md up to date with the pack's mods and config settings. Adrift is vanilla+ (John's
  call): a new mod has to fit a raft world. After changing the mods, run `python3 -I tools/check_deps.py . <scratch dir>
  <report.json>` and `tools/raft_test.sh --pack` (the in-game test with every mod in the pack loaded).
- Releasing: bump the version with `python3 tools/set_version.py X.Y.Z` (it sets the pack's and the companion mod's),
  commit, then `tools/publish_downloads.sh "what's new"`, which puts `Adrift-X.Y.Z.zip` (the CurseForge import) and
  `adrift-X.Y.Z.jar` on the `downloads` branch. Keep the jar out of the zip: Windows Defender flags the two together
  (`Trojan:Script/Wacatac.H!ml`), though neither alone. `update-profile.sh` (the repository's root) and
  `tools/update-jars.ps1` (the players' Windows updater) take the newest jars from there and from Iron Vault's and
  Storms' `downloads` branches: keep them working when the pack's layout changes.
- The key art (`config/fml/adrift-loading.png`) is used by NeoForge's loading screen theme, every FancyMenu layout, and
  the companion mod's scaled copy and the updater's desktop icon: when it changes, run `python3 tools/menu_art.py`.
