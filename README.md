# Adrift

An ocean-survival modpack for Minecraft 26.1.2 (NeoForge): you wake on four planks in an endless sea, hook what floats
past, and build a raft that becomes your home and your ship. It's an original pack; DESIGN.md has the plan and the
questions still to decide.

- The packwiz pack is at the root: `pack.toml`, `index.toml`, `mods/` (each mod's metadata), `shaderpacks/` and
  `config/`. It's a vanilla+ pack of 53 mods: storage (Iron Vault, backpacks), food, Storms, graves, quests, and
  performance and shaders. MODS.md lists them, why each is in, what was left out and why, and what the pack sets in
  their configs.
- `mod/` is the companion mod: everything no existing mod does. So far, the sailing raft, thirst, salt and fresh water,
  hunger and healing, flotsam and the hook, the predator, the lighthouses of the story, and the key art behind menus.
- `tools/` holds scripts: the raft's in-game test, publishing to the `downloads` branch, the players' updater, the
  pack's index and version, the mod's copy of the key art, and the mod's own textures (`textures.py`: change it, not the
  PNGs, and run it).
- `update-profile.sh` brings an imported CurseForge profile up to date (see "Keeping a profile up to date").

## The world

New worlds are Adrift's ocean world (the world type button calls it Ocean): water everywhere, down to a seafloor of
varying depth, with small islands far apart. No island sits in the path a raft drifts along from the start, so you reach
one by steering. Islands are convex all round, so a raft the current pushes against one slides on round it. Every island
has a washed-up crate where the land ends (iron, a chain for an anchor, seeds, tools) and a little food on the grass,
and two veins of iron ore on the seabed just off its coast, five blocks or more down. The sea is calm: nothing lives in
the water but the Scarback (and, in a storm, the gnawfins), and no hostile mob walks the islands, even at night.

## The lighthouses

The story: your journal (the book you start with) tells how you got here, and as you go you write more in it, at each
light and each thing you find. Nine lighthouses stand on islands of their own, all dark, off to either side of the
current and further along it each time. The story book says where the First Light is. Each of their islands is big
enough to explore (beaches and coves, sea stacks offshore, hills and woods, a path up from the shore, ruined cottages, a
grotto with a cache, a freshwater spring, animals gone wild), with a striped tower on its summit, its lamp at the top,
the keeper's hut with their logbook and a locked vault, and a puzzle the logbook hints at, each island's its own:
braziers to light in the right order, signal bells to ring in the right tune, levers to set the right way, a keeper's
goodnight to flash on a signal lamp, a vault key to dive for under a buoy, a lock's figures to find scratched about the
island, sighting vanes to set on the other lights, a tithe to hang in the hut's frames, and stepping stones to cross
where only some hold. Solving it opens the vault, which holds the lamp lens for the next light and the keeper's chart:
roughly where the next light stands, and the frequency her station's beacon still sends on. A lens relights a lamp (the
first island's lens is in its hut), and the keepers left plans for things nothing else teaches you to make (a Rain
Catcher's in the first hut, a Paddle Wheel's in its vault, the engine that burns fuel to drive the raft, and a Direction
Finder's, then a Chart Table, a Diving Mask, a Fish Trap that catches fish on the water beside the raft, a Planter to
grow food on the deck, and a Warding Lantern whose light the eel won't come near, in the vaults after): right-click a
plan to study it. The First Light's island is her own: Tomas Reed's old rock, cliffs all round but for a cove on its
east side, where the wave wrecked the jetty and the boathouse. Climb the steps from the cove to his stone cottage and
read his note on the lectern: the tower is locked, its key went into the boathouse's flooded slip (dive for it in the
old locker there; the slip's too shallow for the eel), and the foot of the tower's ladder is gone (bring five ladders:
seven sticks at a crafting table make three). Unlock the tower with the key, put the rungs back, climb to the lamp and
set the lens from his chest in it, then light his three fires (iron braziers on stone plinths about the rock) in the
order his logbook gives, and his vault opens. The Second Light's island is going under the sea: Ida Vell's rocky knoll,
with drowned fields round it shallow enough to float a raft over, and her old quay and engine house awash. Her lamp is
dead: read her note, flush the salt out of her generator with three cups of fresh water (her rain catcher's on the
engine house roof), dive into the flooded store under its floor for her spent cells, fill one again with seawater and an
iron nugget, put it in and pull the starter. Then the lens lights her lamp, and her three bells (one by her door, one at
the end of the drowned row, one at the quay's end), rung in her tune, open her vault. The Third Light stands in fog that
smells of smoke, thick from well off her until she burns again: steer by her beacon on the radio, then by Oren Sallow's
fog bell ringing off her landing. The settling seabed split her island with a rift the sea runs through, and the bridge
over it broke; wade across on its fallen span and climb the rungs. Read Oren's note in his boat shed: his lamp is an oil
lamp and it's dry, and the supply ship Tern was bringing the oil. She lies wrecked on the reef off the island's east
side, her log in her captain's chest and her oil casks on the seabed round her: dive for one, fill the lamp, set the
lens, and the fog lifts. His four levers before the tower door, set as his logbook says, open his vault. The Fourth
Light stands on Bea Lund's windswept ridge. Her lamp ran on batteries her wind charger kept, until a gale tore its three
blades off: her note says where she saw them go (one on the beach, one on the seabed in the shallows, one through the
roof of the old store, whose door is boarded up). Climb the charger's mast and fit all three, and it turns and charges
the batteries; then the lens lights her lamp, and her goodnight, flashed on her signal lamp at the ridge's western end
as her logbook gives it, opens her vault. The Fifth Light stands over Kasimir Hale's old quarry, cut down in benches
into the island beside the tower. The shaking brought the cut stone stacked by the tower door down across it, rubble no
hand can shift: go down the haul ramp to the powder store on the quarry floor for one of the last quarry charges, set it
against the heap, light it with a torch and stand well back. Then the lens lights his lamp, and his vault's key lies in
his toolbox on the bottom off the rocks his logbook names, under a red buoy. The Sixth Light is Nell Penhallow's garden
island: her glasshouse and walled garden beds still growing food on the hill, and on the beach the wreck of the three
lashed boats that went past to the Ninth. The hill slipped in the shaking, over the grotto's mouth and onto the old
cottage, burying two of the three figures of her vault's number: take her spade from the shed by the glasshouse, dig
them out, find the third by the spring, and set them on the lock over her vault. The Seventh Light is Arlo Finch's rock
station: a reef you steer through and a sheer stack in its middle, the tower and his hut on its top, a ladder up its
cliff. The sea took his hut's lower room at the stack's foot, and his sighting book with it: go down for it, and turn
his vanes by it onto the lights his logbook names. The Eighth Light is Sefa Moor's larder island, low fields round a
steep tor: her barn, her sheep, pigs and hens, a jetty over the kelp. Her logbook says what Maren asked every station to
send for the boats; gather it from the island and hang it in the frames in her farmhouse. The Ninth Light is Maren Tal's
muster island: a low meadow round a green hill, the forty-one's tents and long hall, and the boatyard they left from,
its slipways empty. Her note at the boatyard sends you to her log in the hall, and her log across the stepping stones in
her pond, where only some hold. To find each next light, build the radio: a Direction Finder on the deck, three Aerial
Masts put up near it, and a Brine Cell in it (copper, two iron nuggets and a bottle or cup of seawater; spent, fill it
again with seawater and an iron nugget). Switch it on and its radar shows the islands all round the raft, each with how
far off it is in blocks, straight up being the way the raft points. Turn its four dials to the frequency on the keeper's
chart, and that light's island glows brighter: steer so it comes down the screen toward the middle. The Range button
zooms out to 2,000 blocks. Each keeper's hut has its station's beacon, which tells you its own frequency. A Chart Table
lists the stations' frequencies, as far as the next dark light. West of the Fifth Light, the top of a drowned tower lies
just under the water: dive down it floor by floor, breathing in the pockets of air under each floor (a Diving Mask, from
the Third Light's vault, makes a breath last three times as long), to the hall at the bottom and the observatory's last
records of how the coast fell, and the sealed lower lab behind its bulkhead (Dr. Varga's pass is in the hall's chest).
One island in three has a wreck on the rocks beside it, a dozen blocks down: dive for her cargo, and the captain's chest
with her log and a plan (most often for an Iron Hook, whose line reaches much further). A relit lamp sends a beam of
light into the sky that's seen from far off, and sweeps its own beam round across the sea; when all nine burn, every
beam turns and holds, pointing the way to the Rise. The advancements screen has a tab for the voyage, The Dark
Lighthouses. Now and then a Message in a Bottle floats by: open it for a letter, and on its back, which light is still
dark and her beacon's frequency. Relight all nine and the road is lit: it ends at the Rise, past the Ninth, where the
survivors are camped (Maren's letter, in the Ninth's vault, gives the way and the frequency the camp listens on). Each
keeper's vault also holds a part of the institute's last resort, the Fault Resonator: the nine parts in a crafting grid
make it. Tune it with the observatory's data (right-click it with the data), set it on the Rise, feed its campfire
driftwood, and when it's charged, right-click it twice: the ending, a cutscene of the sea going down off a vast plain
and life spreading back across it. Right-click the survivors to talk to them. On the long way from the Ninth to the Rise
lie four of the survivors' boats that never came in: their logs tell of the crossing. `/adrift lights` (operators) lists
where all nine stand and which are lit, and `/adrift epilogue` (operators) shows the closing cutscene, to you or to the
players named, as a replay that ends nothing and awards nothing.

To try a stage of the voyage without sailing there, an operator on the raft can use `/adrift journey light <1-9>`
(arriving at that light, the ones before it lit), `/adrift journey tower` (at the drowned tower, the Fifth lit) or
`/adrift journey rise` (at the Rise, all nine lit). Each sets the story as it stands then (the lights before it solved
and lit, their lamps and vaults on their islands too, and the voyage's advancements, which write the journal), refits
the raft as a crew would have it by then (a five-square deck with a helm, a sail, the anchor, a still, a chest of
stores, a crafting table, a hammock and a net at first; then seven-square with a rain catcher, paddle wheels and the
radio, and the chart table, fish trap, infuser and carbon-infused edge, planter and warding lantern as each vault's plan
comes), anchors it in open sea off the place with everyone aboard, and gives the player the plans studied, the lens and
chart for the light ahead, the resonator's parts found (at the Rise, the resonator, the observatory's data and Maren's
letter), tools and food. It replaces everything on the raft but its core, everything the player carries but the story
book, and the story: a stage before one already reached puts the later lights out again. For trying things out, not for
a world you're playing.

## The raft

You start on the raft with nothing but a book, your own journal: read it to find out how you got there. Everyone starts
on the raft's 3×3 core, the Polymer Deck, panels of a carbon polymer nothing can break. Put Raft Planks on the water
beside it to grow it, build anything on it, and put down a Helm facing the way to go: right-click the Helm to steer
(forward and back for speed, left and right to turn, sneak to let go). The helm needs a Sail on the raft (four sailcloth
on a three-stick mast, with two scrap for the rigging; sailcloth is four plastic and two kelp rope; kelp rope is three
dried kelp): with none the raft only drifts. A sail is a sheet two blocks wide and three tall: right-click it to set it
full or half, or to furl it. Set, it lets you steer, and the raft sails the way it's headed at the current's speed; for
more speed you need an engine, a Paddle Wheel (its plan is in the First Light's vault) fed driftwood, which gives the
helm a throttle (faster with two, faster again with three). The raft's real blocks are kept in a dimension of their own,
the hold, where they never move, so furnaces, pipes and machines keep working while it sails. The raft's planks come
apart only with a Hammer (three scrap on a handle of two driftwood): everything else on it breaks by hand as usual.

Left alone, the raft drifts with the current. Right-click an Anchor on it to drop it, and the raft stays where it is
until you raise it again: go ashore and it'll be waiting.

Storms at sea come from Storms: a storm's wind drives the raft along with it (a set sail catches more of it), and the
raft rocks in the sea it raises. In a gale the crew furl the sails before they tear, and past one the anchor drags. In
a hurricane, waves break over the raft and crack its edge planks, as the eel's bites do (mend them with the Hammer and
driftwood; carbon-infused planks hold). On deck, crouch to hold on: standing, a hurricane's strongest winds will slide
you across the deck and over the side, though working at something on the deck holds you as well. The radio's radar
shows the storms about, shaded and named, a hurricane's eye ringed, so you can steer round one, and the Rain Catcher
fills fast under one.

## Flotsam

Things float past on the current: driftwood, plastic, scrap metal, kelp, now and then a potato or other food, and the
odd barrel full of supplies. A drifting raft overtakes them, and anything in its way slides along its edge: step to the
edge, look at a piece and right-click to pick it up (walking into it does nothing). The Driftwood Hook reaches further:
craft it in the inventory's grid from scrap (top right), driftwood (bottom left) and kelp (the other two), right-click
to throw it, and it catches whatever floats into it; right-click again to reel it in. While it's out you hold the coil
of its line, and the hook trails from the line by its shaft. Two driftwood make an oak plank, two and a plastic a raft
plank, and scrap smelts into iron nuggets. With no logs, coal or stone at sea, a campfire is three sticks and three
driftwood, and three plastic make three glass bottles; once you've found iron ore, a furnace is eight scrap. A Flotsam
Net (four driftwood and five kelp) at the raft's edge catches what drifts along it: put it on the water beside the raft
as you would a raft plank, and right-click it to empty it. What it's caught shows on top of it.

## Crafting

Press R (or the crafting table button beside the inventory's recipe book) for the crafting picker: everything you've
learned to make. At sea you learn what the raft needs, from what floats by: raft planks, the hook, the cup, the still,
sails and the rest, a spear, and plain wooden building. The rest is learned along the way, as it's needed: tools once
you've a log from an island (and stone ones with its stone), a hoe with seeds, the furnace once you've mined iron ore,
iron tools, the chain and the anchor with iron, the smoker once you've a furnace, a lantern with torches and iron, a bow
with feathers. Some things are learned only from plans found on the voyage. Boats can't be made at all: the raft is the
only way across. Pick one to see what it needs and where it goes in a crafting grid, then press Craft (shift-click for
as many as you can). Anything bigger than the inventory's 2×2 grid needs a crafting table within reach, on the raft or
ashore. Green means you can make it now, gold that it needs a crafting table near.

## The Scarback

Something lives under the raft. Swim in deep water for long and it comes for you: never at once (half a minute at
least), but always in the end, and it doesn't stop until you're out of the water, back in the shallows, or eaten. That's
time enough to dive for the iron off an island's coast: under water you mine as fast as on land, about a second an ore
with a stone pickaxe. Now and then it comes to bite a plank at the raft's edge (never the core): each bite leaves marks,
and the fourth breaks it off. Drive it off in time and right-click the bitten plank with a Hammer to mend it, a
driftwood for each bite. Hit it, best with a spear (two driftwood and a scrap make a copper spear), and it backs off a
few seconds; keep at it (five or six jabs) and it dies, leaving a good deal of raw eel to cook on a campfire. Another
comes in time. It bites any plank at the edge, whatever stands on it, and what stood there falls when the plank goes.
Later, an Infuser (its plan is in the Fifth Light's vault; it runs on a campfire under it, fed driftwood through its
side, like the still) does it in two steps: iron nuggets above and coal or charcoal below make Carbon Steel Nuggets;
then those below and raft planks above make Carbon-Infused Planks it can't bite (and a hook or a hammer above makes one
that never wears out). And you can't build out over the water past your planks: anything on the raft needs planks under
it. It doesn't come on Peaceful.

Storms bring it. In a rough sea it comes to the raft sooner (up to four times as often in a hurricane) and chews faster,
and in a gale it goes for a second plank before it leaves. A gale also brings a school of Gnawfins: four to six small,
toothy fish that settle along the raft's edge and nibble at the planks, a plank breaking at their fourth bite as at the
eel's. They nip a swimmer too. Crouch at the edge (which holds you on as well) and stab down at them: two stabs of a
copper spear kill one, and it may leave a cod. They go when the storm passes, and a lit Warding Lantern keeps them off
as it does the eel. Their eyes and flanks glow faintly, so you can see them in a storm's dark sea.

## Staying alive

- **Thirst:** the droplets above the hunger bar. The sea is salt water: a bottle of it makes you thirstier. Boil it on a
  campfire or in a furnace for a bottle of fresh water, which quenches thirst. A Still does it by the bucket: craft a
  Water Tank (seven scrap metal, shaped like a cauldron) over a campfire. Fill it with seawater, feed its fire a
  driftwood through its side, and in thirty seconds the batch is fresh; take it out with bottles, cups or a bucket. Look
  at it to see how long it has left. A cauldron holds fresh water (rain fills it), and Fresh Water is a fluid of its
  own, with its own bucket. A Cup (three driftwood) scoops seawater (or fresh water) and is drunk from like a bottle; it
  pours into a still or a cauldron. Right-click the sea or the ground with a cup of seawater to pour it out; sneak-
  right-click tips out any cup.
- **Hunger** runs down faster than in Minecraft.
- **Healing:** eating doesn't heal. Health comes back slowly while you're fed and watered, a Kelp Bandage (two dried
  kelp and a string) heals three hearts, and a night's sleep heals fully. Beds don't work on the raft: sleep in a
  Hammock (four driftwood and three plastic), two blocks long like a bed, which works as one at night, wherever the raft
  drifts. New worlds have no phantoms (`/gamerule spawn_phantoms false` turns them off in an older one).
- **Dying:** you respawn on the raft, and your things wait in a grave on its deck, beside the core: right-click it.

## Installing

From the [`downloads` branch](https://github.com/jdelano/adrift/tree/downloads), download the newest zip (the pack)
and jar (its companion mod). In the CurseForge app, choose **Create Custom Profile**, then **Import**, and pick the zip:
CurseForge fetches the mods and sets up Minecraft and NeoForge, and the zip brings the pack's settings and art. Then put
the jar in the new profile's `mods` folder (or run `./update-profile.sh`, or on the other players' PCs the PowerShell
line below, which do it). The jar isn't in the zip because Windows Defender flags a zip that carries it (as
`Trojan:Script/Wacatac.H!ml`, a guess about a file nobody else has), though neither the zip nor the jar alone is.

## Keeping a profile up to date

You only need to import once. After that, close the game and, in a copy of this repository, run:

```bash
./update-profile.sh
```

It pulls the latest pack, builds the companion mod and copies its jar in (with `--no-build`, it takes the newest jar
from the `downloads` branch instead, and needs no Java), and copies in the newest Iron Vault and Storms jars from the
`downloads` branch of each one's repository (they take the place of the CurseForge versions the pack lists, so a build
newer than the last CurseForge release gets in). It keeps those branches in `~/.cache/adrift/`. Then it downloads the
mods and shader packs that changed (from CurseForge's download server, checking each file's hash), moves mods that left
the pack, and older copies of the three mods above, into the profile's `mods-removed/` folder, and copies the pack's
settings and pictures (`config/`). A setting you changed in game stays until the pack changes that same file. Mods you
disabled in CurseForge stay disabled. It finds the profile by the companion mod in it (or by the pack's loading art, in
a profile just imported), whatever the profile is called, asks which one if you have several, and says which one it's
updating. You can also give the profile's folder as an argument; see `./update-profile.sh --help`. When `pack.toml`
changes the Minecraft or NeoForge version, import the new zip instead: the script warns you. On Windows, run it in Git
Bash.

## Updating the other players' PCs

On a Windows PC that only plays the pack, close Minecraft, open PowerShell from the Start menu and paste this once:

```powershell
irm https://raw.githubusercontent.com/jdelano/adrift/main/tools/update-jars.ps1 | iex
```

It puts the newest Iron Vault, Storms and Adrift jars from the three `downloads` branches into the pack, with the pack's
settings and pictures (`config/` on `main`), and an **Update Adrift** icon on the desktop: double-click that from then
on. It needs no git, Java or GitHub account. It finds the CurseForge profile that has Adrift's companion mod in it, asks
which one if there are several, or asks for the folder if it finds none, and moves the files it replaces to the
profile's `mods-removed/` folder. When the pack's other mods change, import the newest zip on that PC instead. The icon
updates its own script last, so a change to the script itself takes effect the time after.

## Building and testing

- Build: `cd mod && ./gradlew build`, with `JAVA_HOME` set to a JDK 25.
- Try it: `./gradlew runClient` and make a world: you start on the raft. `/adrift raft go <speed> <turn>`, `/adrift
  raft info` and `/adrift thirst [value]` help testing.
- The in-game test: `tools/raft_test.sh`, or `tools/raft_test.sh --pack` to run it with every mod in the pack loaded
  (`tools/pack_mods.py` fetches them into the dev run folders).
- Checking the mods' dependencies: `python3 -I tools/check_deps.py . <scratch dir> <report.json>`.
- After changing the pack's files: `packwiz refresh`, or `python3 tools/refresh_index.py` where packwiz isn't installed.
- A new pack version: `python3 tools/set_version.py 0.2.0` (the pack, the title screen, the compatibility checker and
  the companion mod: one version for all), then refresh the index.
- Publishing it: `tools/publish_downloads.sh "what's new"` builds the companion mod and the pack's CurseForge zip
  (`tools/pack_zip.py`) and adds both to the `downloads` branch, with a row in its README.
