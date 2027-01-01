# Adrift: design

A first draft, for John and the boys to argue over. Everything here can change. Questions that are yours to answer are
marked **Decide:**, and they're all collected at the end.

## The pitch

You wake on a 3×3 raft in the middle of an ocean with no land in sight. Things float past: driftwood,
seaweed, scraps of metal, now and then a barrel. Throw a hook, reel them in, and start building. The raft grows into a
home, the home learns to sail, and the sea turns out to hold islands, reefs, wrecks and a mystery about how you got
here and how to get home.

It plays in co-op from the first minute: one raft, a few castaways, everyone pulling their weight. Think of an ocean
tech pack, a raft that grows from a few planks into a floating base full of machines (John's comparison is Seaopolis),
except this raft is always under way: it sails and turns, and the story takes it somewhere.

**Adrift is its own game.** It's an ocean-survival pack in the same genre as other raft games, but its story, creatures,
places, items and art are all ours. Nothing is copied from any existing game.

## Decide first

Four decisions shape everything else. The first is made; the rest of this document assumes the recommendations for
the others.

### 1. How the raft sails

**Decided (John's calls): our own sailing raft, on Minecraft 26.1.2, with its blocks kept in a hold where machines
work.** Minecraft blocks don't move, and the mods that turn a build into a moving ship (Valkyrien Skies, Create:
Aeronautics) have no official 26.1 release; they also do far more than a raft needs. Adrift's companion mod sails its
own raft instead, and keeps the pack on 26.1.2 with John's Storms mod.

The raft is always a ship; it never turns back into ordinary blocks in the world:

- **The hold:** the raft's real blocks live in a dimension of their own, each raft in its own region, where they never
  move. Machines, pipes, cables and multiblocks work there as anywhere, in one fixed set of coordinates, whether
  anyone is near or not (John's idea: the raft as the one world where machines work).
- **The ship** sails the ocean, drawing the hold's blocks where it is (chests and machines included), carrying
  everyone and everything standing on it.
- **Everything players do to it happens in the hold:** right-clicking a block (opening a furnace, placing a block
  against one), lashing a raft plank onto the water beside the raft, breaking a block. Screens stay open while it
  sails, sounds play where the raft is, and drops land on its deck.
- **At the helm,** a player steers: forward and back for speed, left and right to turn. Others walk about the deck,
  work the machines, fish off the side.
- **The core:** every raft starts as a 3×3 of planks that nothing can break, the predator included (John's call): the
  lab's carbon polymer panels the survivor escaped on (the Polymer Deck, John's call: light, and nothing can scratch
  it), and everyone spawns, and respawns, on it.
- **The hammer** (John's call: the raft is altered with a hammer, not by hand): the raft's planks (raft planks and
  reinforced planks, the `adrift:raft_frame` tag) come apart only with a hammer, three scrap on a two-driftwood handle;
  hit by hand, the player is told so. With it they come apart in a moment and drop as themselves. What's built on the
  deck (a chest, a furnace, oak planks) breaks by hand as anywhere, and the hammer is quick on it too (it works as an
  axe does). The core still can't be broken. Right-clicked on a plank the eel has bitten, the hammer mends it (John's
  call), at a driftwood for each bite, from the player's inventory; its tooltip says so.
- **Drift and the anchor:** left alone, the raft drifts with the current. Drop an anchor on it and it stays put, so the
  crew can go ashore and find it waiting (John's call). It's still a ship at anchor, and its machines keep running.

Turned down, for the record: Minecraft 1.21.1 with Create: Aeronautics and Sable (real physics, but no Storms and an
older Minecraft), voyages (the raft jumps to where it's going after a few minutes at sea, but never moves under you),
waiting for a 26.1 release of Valkyrien Skies or Create: Aeronautics, and the first prototype's way of stopping (the
raft became ordinary blocks when it stopped, so machines only worked while it was stopped).

### 2. The story

Three original premises to choose from (or mix):

1. **The Dark Lighthouses.** Lighthouses stand on far-flung islands, every one gone dark. Each keeper left a logbook,
   and each log points to the next light. Relight them all, and the last beam shows a way across the sea that nobody
   could find in the dark.
2. **The Drowned Kingdom.** The tips of ancient towers break the surface here and there. Carved tablets inside tell of a
   kingdom that sank, and of a capital at the bottom of a deep trench. Diving gear gets better until you can go down
   and find out why it sank.
3. **The Bottled Letters.** A lost cartographer threw letters into the sea, one by one, as their own raft drifted on.
   Each letter is a page of a map. Follow them, and find the cartographer (or what's left of them).

**Recommendation:** the Dark Lighthouses. It gives every island a reason to visit, a goal you can see from far off, and
room for the other two as side stories (a drowned tower here, a bottled letter there). The story book players start with
is a draft of it (`data/adrift/story/book.txt`): the keeper of the last light put you on the raft as the sea rose;
relight the nine lights and their beams show the road home. Built (John's call): see "The lighthouses". **The premise
now (John's call):** the player is the only survivor of the day the coast sank. They worked at a coastal research
institute whose instruments had shown the plates moving faster than ever; when the coast fell, they lashed nine panels
of the lab's prototype carbon polymer (light, and nothing could scratch it) into a raft, the core, and floated off the
roof as the sea came over the city. The story book is their own journal of that day (`book.txt`, "What I Remember", a
draft), bringing the player up to speed, and it points them at the institute's nine beacon stations on the old outer
islands, built to lead ships to safe water if the coast went (the lighthouses). The keepers' logbooks, letters, ships'
logs and the drowned tower's records are redrafted to match (drafts for John): the keepers were the institute's, each
holding the next station's spare lens; they watched the coast fall from the islands, and left one by one for the Ninth,
where Maren gathered everyone who was left before they set out for where the road was meant to end; the drowned tower is
the institute's flooded deep-sea observatory, whose records say how the coast fell, and whose sealed lower lab holds the
data on what the ground is doing now. Maren's letter in the Ninth vault: "Where [the beams] meet is where we've gone.
Come and find us."

**The ending** (John's calls, from his wife's idea: the survivors and the observatory's data, combined with the nine
parts of a machine that sets off a quake under the sea so the sea drains away; the machine Adrift's own; the closing
cutscene made in Minecraft): the keepers each held a part of the institute's last resort, the Fault Resonator, and the
nine vaults give the nine parts. The observatory's lower lab holds Dr. Varga's readings: the coastal block bent on the
old fault like a door on a hinge, and the hinge is under the Rise, where the road ends, past the Ninth. There the forty-
one survivors are camped. The resonator, made from the nine parts, tuned with the readings, set on the Rise and fed its
campfire, drives one pulse into the fault: the old rock comes back up and the sea runs off it. The epilogue shows the
sea going down round the Rise, the survivors and the player watching, and the years after: green, trees, villages and a
town by a river across the plain where the sea was.

### 3. The predator

Something in the water that wants your raft. It circles, it bites the raft's edge planks until they break, and it goes
for anyone who swims. A spear drives it off for a while, and later gear keeps it away. **Swimming (John's call):** a
swimmer is always hunted, and eaten in the end, after a random while, but never right away; so a short swim is safe, a
long one isn't, and before the raft can be steered nobody reaches an island alive by swimming.

Ideas, all ours: a **long, scarred eel** that coils around the raft; a **barnacle-crusted giant crab** that climbs the
edge at night; a **school of biters** that swarm in a storm. It should be scary but beatable for kids, and it might
have a name the boys pick.

**Decide:** the creature, and its name. Built meanwhile: the scarred eel, called the Scarback for now, and the school of
biters that swarm in a storm, called gnawfins for now (see "The predator" below).

### 4. How hard

Adrift is for the family first. **Recommendation:** gentle by default (thirst and hunger drain slowly, the predator
backs off after a hit, dying puts you back on the raft with your things), with a harder setting for later runs.

**Decided (John's calls):** thirst is in; hunger runs down faster than Minecraft's, but not so fast that eating becomes
a chore; and health comes back slowly, from bandages and from sleep, not from a full stomach. See Surviving.

**Decide:** how punishing dying is. Built so far: you keep your things, in a grave on the raft.

## The world

- **Ocean, all the way down (built; John's call).** Adrift's world type, the default for new worlds (it replaces
  Minecraft's "Default", and is called Ocean on the world type button): water from the surface down to a seafloor whose
  depth varies, from a few deep trenches near the bedrock to banks 40 blocks under, of sand, gravel and clay. Its oceans
  are warm, lukewarm, temperate and cold, with their kelp, seagrass and reefs; no frozen ones, whose icebergs would trap
  a raft. No drowned spawn in them (my call while John was away, easy to undo: the sea's danger is Adrift's own
  predator, and on Easy and up a drowned's trident killed the test player on the raft). (`tools/ocean_world.py` writes
  it.)
- **Islands (built; John's call):** very small (6 to 14 blocks across the long way), far apart (about one in every 320
  by 320 blocks), and convex at every height: shaped on an ellipse, a grassy dome with a sand beach level with the
  water, a shallow shelf of sand and clay, and a steep slope to the seafloor, so there's no bay or hook for a raft to
  stick in. They have trees, grass, flowers and sugar cane, and stone with ore under them, and something to find: a
  washed-up crate where the land ends (iron, a chain for an anchor, copper, seeds, string, and now and then a fishing
  rod, bucket, compass, shears, spyglass or iron pickaxe: `data/adrift/loot_table/chests/island_crate.json`) a little
  food on the grass (a melon or two, sweet berry bushes), and iron ore on the seabed just off the coast (John's call):
  two veins of two where the shelf drops away, under at least five blocks of water (where the slope drops away steeply,
  set into its side at that depth), so in the eel's waters (`IslandPiece.ORE_VEINS`, `ORE_DEPTH`; see "The predator" for
  why there's time to mine them). None is placed in the current's drift lane: a strip about 900 blocks wide along the
  current from the world's start, where a raft left to drift (even all night) never meets one. To reach an island you
  steer out of the lane, so only a raft that can be steered gets there without swimming. Later: more kinds (palms, rocky
  with seabirds, mangrove, volcanic further out), story islands placed outside the lane, fresh fruit.
  (`world/IslandStructure`, `world/IslandPiece`.)
- **A calm sea (built; John's call):** nothing lives in the water but the eel, and no hostile mob walks the islands,
  even at night: thirst, hunger and the eel are danger enough. In the ocean world and the hold, every monster and every
  creature of the water (fish, squid, dolphins, turtles, axolotls) is refused however the world would make it (spawning,
  with a structure such as a sunken village, from a spawner, as reinforcements, or by turning into one, as a zombie into
  a drowned), and ones already in an older world are gone when their chunk loads, unless named. A command, a spawn egg
  or a bucket still makes one. (`world/Calm`; the drowned biome modifier above is left in place, but `Calm` covers it.)
- **Reefs and wrecks:** places to dive. Wrecks hold loot and salvaged plans; reefs hold sea life, coral and pearls.
- **Weather:** calm days, rain (good for catching water), and storms that throw the raft about and bring the predator
  closer. Storms supplies squalls, hurricanes and tsunamis.
- **Currents:** the sea has a drift direction (set by the world's seed) that slowly swings, and it carries any raft
  that isn't anchored. When it pushes a raft against an island, the raft slides along the shore, turning if it has
  to, and flows on round it: only an anchor holds a raft still (John's call). Flotsam comes with the current, so you
  always know where to throw. (`world/Current`.)
- **Salt water and fresh water:** the sea is salt water (John's call). It's Minecraft's own water, renamed Salt Water
  and drawn a paler blue, rather than a new fluid: shader packs give water its waves and reflections only for the
  blocks they list as water, and they all list Minecraft's, so the sea keeps its shader effects. Fresh water is a fluid
  of Adrift's own (`adrift:fresh_water`), drawn in Minecraft's everyday water blue: island springs, buckets of it, a
  cauldron's water. With shaders on, fresh water looks like plain tinted glass unless the shader pack lists it as water
  (Iris packs do that in their `block.properties`); it's small and rare, so that's the trade (John's call).

## The first hour

1. **Spawn** on the raft's 3×3 core with nothing but a book: the story of why you're on the raft (John's call).
   Built: `story/StoryBook` gives it on a player's first join; its text, a draft of the Dark Lighthouses for John to
   rewrite, is `data/adrift/story/book.txt` (a plain text file: a title, an author, and pages). Nothing else is given:
   the test checks a player joins with the book alone, every mod in the pack loaded.
2. **Flotsam** drifts past on the current: driftwood, plastic, scrap, seaweed and now and then a potato or other
   food, and the odd barrel (random supplies). The first pieces float close enough to grab by hand. Flotsam isn't
   Minecraft's dropped items, picked up by walking into them: it's floating things of its own, carried by the current,
   that you pick up on purpose, by looking at one in reach and pressing use, or with the hook (John's call). Built: see
   "Flotsam and the hook" below.
3. **The hook,** crafted from that first flotsam (John's call), throws out and reels in what drifts by further off. A
   crafting screen lets players pick what they want to make, until they've learned the recipes (John's call). Built:
   both (see "The crafting picker" below).
4. **Grow the raft:** a mallet lashes new raft planks on the water, only next to planks you already have.
5. **Water:** a rain catcher on deck fills in the rain; a **still** turns seawater into fresh water over a fire. Until
   then, a bottle of seawater boiled on a campfire or in a furnace comes out fresh. Built: the still
   (`survival/StillBlock`): a water tank (seven scrap, the shape of a cauldron) over a campfire in the crafting grid,
   one block tall, a copper tank on legs over a firebox of its own (John's calls: on a campfire it stood too high to see
   into; and its fire is fed driftwood through its side). Fill it with seawater (a bucket, bottles or cups) and feed its
   fire: a driftwood boils one batch, anything a furnace burns for as long as it burns there, up to eight batches'
   worth. It burns only while there's seawater to boil, as a furnace does, and its flames show (and give light) while it
   does; in thirty seconds the batch is fresh; draw it off with bottles, cups or, full, a bucket. Looked at, on the raft
   or ashore, it shows under the crosshair how its batch is getting on: a bar and the seconds left, its fire's time, or
   that it's fresh, empty or unfired (John's call; Jade can't, as it doesn't look into the hold:
   `client/SurvivalClient`). Its tooltip says how. A cauldron catches rain as the rain catcher, as in Minecraft.
6. **Food:** a fishing line, then a grill. Seaweed and floating coconuts are the first snacks.
7. **The first bite:** the predator shows up and chews an edge plank. A spear made from driftwood and scrap drives it
   off; reinforced planks keep it from biting through. Built: the predator (see "The predator" below), and the spear (a
   copper spear from driftwood and scrap); and reinforced planks (scrap on a raft plank).
8. **Nets:** a net on the raft's edge catches flotsam while you're busy. Built: the Flotsam Net (four driftwood and
   five kelp), set on a raft's edge, catches what drifts along that edge into its nine slots; barrels are too big for
   it.
9. **The first island** comes into view once the raft can be steered out of the drift lane: land, for the first time.

## Surviving

- **Thirst** (built): a bar of ten droplets above the hunger bar. It runs down a point every 45 seconds (a full bar
  lasts 15 minutes, three quarters of a day; faster when sprinting or swimming) and, at empty, hurts as starving does.
  A bottle filled from the sea holds salt water, and drinking it costs 3 points. Fresh water quenches 6: Minecraft's
  water bottle is Adrift's bottle of fresh water, and comes from boiling a salt water bottle (a campfire, smoker or
  furnace), from a cauldron (rain fills one; salt water won't go in one), or from fresh water. Later: the still, the
  rain catcher, coconuts and island springs.
- **The cup** (John's call: a cup to scoop water from the sea, which pours out as well as being drunk from): three
  driftwood, carved. Dipped in the sea it holds seawater (dipped in fresh water, fresh), and it's drunk as a bottle is.
  It pours into a still (a level a cupful, and dips back out of one) or, fresh, into a cauldron; sneaking, right-click
  tips it out. A cup of seawater is poured out where it's aimed, onto the ground or back into the sea (John's call: he
  kept drinking it), and is drunk only aimed at nothing in reach; a cup of fresh water is drunk on a right-click
  wherever it's aimed, so it isn't poured away by mistake. Drunk from or tipped out it's empty, in creative too (where
  Minecraft would leave what's drunk as it was: John found a cup that stayed full), and its tooltip says all this. A cup
  of seawater costs and a cup of fresh water quenches what a bottle does.
- **Hunger** (built): runs down faster than Minecraft's, about a point a minute on top of what running and fighting
  cost, so a full bar lasts around twenty minutes. More than Minecraft asks, less than other raft games (John's call:
  eating constantly was the annoying part of those).
- **Healing** (built; John's call, after checking how other raft games do it): food doesn't heal. Minecraft's natural
  health regeneration is turned off, and instead health comes back slowly on its own, half a heart every 30 seconds,
  while hunger and thirst are both above a third. A **kelp bandage** (two dried kelp and a string) heals three hearts
  in two seconds. Sleeping through the night heals fully. (Raft, for comparison, regenerates health slowly at all
  times and heals with salves; it has no bandages, and sleep doesn't heal.)
- **Sun and cold:** not in the first version. Maybe later: shade on deck, a fire at night.
- **Dying:** you wake on the raft, in your hammock if you've built one. Your things wait in a grave on the raft beside
  the core (built; John's calls): Corail Tombstone's grave, with the rest of that mod turned off, and the companion mod
  putting the grave on the deck (`raft/RaftGraves`). Right-click it to get them back. You keep 5% of your experience
  (Tombstone's default).

## The raft

- **The core** is the 3×3 every raft starts as; nothing can break it.
- **At the waterline (built; John's call):** the deck sits in the water's top layer, its top just above the surface,
  so someone who falls in can climb straight back on. (Slab decks were turned down: anything placed on a slab would
  look like it floats half a block above it.)
- **Raft planks** float on water and are lashed on with the mallet, next to existing planks. Ordinary Minecraft blocks
  (walls, roofs, stairs, chests, beds, machines) can be built on top, and below the waterline.
- **Edge planks** are the predator's target. Reinforced planks (with scrap metal) resist it.
- **The anchor** (built): right-click to drop it or raise it. While one is down, the raft doesn't drift or sail; the
  helmsman is told to raise it first.
- **Raft gear:** rain catcher, still, grill, nets, planters for crops, a hammock, storage, a chart table, a
  sail, later an engine.
- **Size:** up to 48 blocks out from the core each way, 16 below the waterline and 48 above, for now. The bigger the raft,
  the more there is to guard.

## Exploring

- **Diving:** holding your breath, then a snorkel, then air bottles, then a diving helmet with an air hose from the
  raft. Built so far: the **diving mask** (`DIVING_MASK`, from its plan in the Third Light's vault: five copper ingots,
  a glass pane and two kelp rope), worn on the head: under water a breath lasts three times as long (`survival/Diving`),
  and the wearer sees through its round copper faceplate (a camera overlay, as a carved pumpkin's).
- **Islands:** land, gather what the sea doesn't have, and find each island's landmark (a lighthouse, a ruin, a camp).
- **Wrecks** (`world/WreckPiece`, built): loot, story notes, salvaged plans. One island in three has a boat the fog put
  on its rocks: the seafloor is far too deep to dive to (around y -20), so she lies on a shelf of rock jutting from the
  island's underwater cliff, her keel 12 blocks down (nothing of her within 8 of the surface, so a raft passes over),
  along the cliff, her back broken and her sides holed. Her hold has a chest of cargo (scrap, plastic, rope, sailcloth,
  iron, food; now and then an iron hook's plan); under her after deck the captain's chest holds the ship's log
  (`data/adrift/story/wrecks.txt`, drafts for John: the Gull of Pell's letter, a supply boat the eel followed, a fishing
  boat that heard the bells under the sea, the mail packet whose letters went into bottles, islanders fleeing the rising
  sea, a ship that watched the Fifth Light go out) and a plan (an iron hook's, a rain catcher's or a square sail's). A
  wreck only ever replaces water, so where she meets the island she's wedged against the rock. Next: deeper wrecks, for
  when there's diving gear.
- **Finding your way:** a compass and a sea chart. The chart fills in as you explore, and story places appear on it once
  a logbook or letter mentions them. Built so far: the **chart table** (`story/ChartTableBlock`, from its plan in the
  Second Light's vault: three paper, three planks and two sticks), which, right-clicked, says how many of the nine
  lights burn and lists the keepers' stations' beacons with their frequencies, as far as the next dark one (with all
  nine lit, the Rise's camp's): the frequencies to tune the radio to, for a crew that's lost a chart. And the **radio**
  (below, with the lighthouses).

## Getting better gear

**Power** (John's call): until batteries, everything powered runs on a campfire under it, fed driftwood or another fuel
through its side: the still, the infuser and the paddle wheel, each with a campfire in its recipe and its fire showing
while it burns.

Gear comes in tiers, each opening up more of the sea:

| Tier | What it adds |
|---|---|
| Driftwood | The hook, raft planks, a spear, a cup, the rain catcher |
| Rope and scrap | Nets, the still, the grill, reinforced planks, a better hook |
| Metal | A smelter for scrap, metal tools, the anchor, the sail |
| Island goods | Clay, glass and stone: bottles, a kiln, planters, lanterns |
| Mechanisms | Gears and pulleys: an engine, a winch, automatic nets |
| Navigation | The chart table, the direction finder (the radio), a spyglass, a signal beacon |
| The deep | Air bottles, the diving helmet, lights for the dark water |
| The end | Whatever the story needs at its end |

**Salvaged plans** (`story/PlanItem`; built: John's call, recipes learned with the story): some recipes are taught only
by a plan found on the voyage, studied (right-clicked) to learn it and used up; its tooltip says what it teaches. So
far: the **Rain Catcher**'s plan, in the First Light keeper's chest and now and then in an island's crate (two in five),
and the **Paddle Wheel**'s, in the First Light's vault (the engine, for the long sail to the Second); the **Chart
Table**'s, in the Second Light's vault; the **Diving Mask**'s, in the Third's; the **Fish Trap**'s, in the Fourth's; the
**Infuser**'s, in the Fifth's; the **Planter**'s, in the Sixth's; the **Warding Lantern**'s, in the Seventh's; and the
**Iron Hook**'s, most often, in wrecks' captain's chests (and now and then in their cargo). Next: a plan in the Eighth
vault. Two players who each find half a plan can put it together (not built).

- **The rain catcher** (`survival/RainCatcherBlock`): a water tank, two driftwood and three plastic make a wooden tub
  under a canvas funnel. In the rain, with open sky over it (on a raft, nothing of the raft over it, and rain where the
  raft is), it fills with fresh water, a third every forty seconds; bottles and cups dip it out, and a bucket takes it
  full. No fire, no fuel, but only in the rain.
- **The square sail** (0.13 to 0.16; `raft/SquareSailBlock`): a sail always set; its plan's no longer in the First
  Light's vault or wrecks (sails steer now, and an engine gives speed), but one built or learned still works.
- **The fish trap** (`survival/FishTrapBlock`; four sticks and four kelp rope): a cage lashed onto the water beside the
  raft as a net is (on the deck it catches nothing). Every minute or two something swims in: a cod (most often), a
  salmon, a tropical fish, or a strand of kelp; nine slots, emptied by right-clicking it, and its catch shows on top as
  a net's does. Food for the long sails, where land is far apart.
- **The paddle wheel** (`raft/PaddleWheelBlock`; planks, two iron ingots and a campfire; its plan is in the First
  Light's vault): the raft's engine, a copper firebox over a campfire (John's call: what's powered runs on campfires)
  turning a wheel of paddles. Fed fuel through its side (a driftwood is twenty seconds' sailing; anything a furnace
  burns for as long as it would burn there; six minutes' worth at most), it gives the helm its throttle: forward drives
  the raft along its heading up to 0.15 blocks a tick, faster with two wheels, faster again with three
  (`RaftEntity.ENGINE_SPEEDS`). It burns fuel only while the helm drives the raft forward (`RaftEntity.driving`),
  smoking and glowing as it does. Steering still takes a sail.
- **The planter** (`survival/PlanterBlock`; planks round a block of dirt): a box of soil for the deck. Wheat or beetroot
  seeds, a potato or a carrot planted in it and watered with fresh water (a cup or a bottle; salt water is refused), it
  grows a stage every thirty seconds (`PlanterBlockEntity`, its own timer, not Minecraft's random ticks, which a raft's
  hold can't be counted on for), and one watering sees a whole crop through. Grown, right-click harvests it (wheat and
  seeds back; two to four carrots or potatoes; a beetroot and seeds), and it's planted again by hand. The crop is drawn
  standing in the soil, from Minecraft's crops' own textures, as part of the planter's models.
- **The warding lantern** (`story/WardLanternBlock`; copper, iron, glass panes and a torch; the story's thread:
  something under the sea hates the light): fed fuel (three times as long as a furnace burns it; a driftwood, a minute;
  twenty minutes at most), it burns all the while, light 15. While it burns, the eel doesn't visit the raft it's on, nor
  hunt a swimmer within sixteen blocks of it, and one already there leaves (`Predator.warded`, `nearWard`).
- **The infuser** (`survival/InfuserBlock`, `InfuserMenu`, `client/InfuserScreen`; iron, copper, a glass pane and a
  campfire; its plan is in the Fifth Light's vault; John's calls: a machine the survivor invents to make carbon alloys
  that last, with a screen like a compressor's, in two steps). Its screen (its own, drawn by `tools/textures.py`):
  what's to be infused in the upper slot, what to infuse it with in the lower, between them a bar that fills as each
  piece infuses (dark for carbon, steel-blue for carbon steel; over it, what the infuser has stored), an arrow, and what
  it's made on the right. What goes in below fills the infuser's store of that material (each up to thirty-two pieces'
  worth): coal or charcoal is carbon, four pieces each; a carbon steel nugget is carbon steel, a piece each. What's
  above draws on the store it needs: **first step**, iron nuggets infused with carbon make carbon steel nuggets (nine
  make a Carbon Steel Ingot, and back); **second step**, a raft plank infused with carbon steel makes a carbon-infused
  plank the eel can't bite, a driftwood or iron hook a **Carbon Hook**, and a hammer a **Carbon Hammer**, which never
  wear out (Minecraft's unbreakable; the two can also be crafted from carbon steel ingots, as the iron hook and hammer
  are). It stands on legs over a campfire, as the still does (John's call: everything powered runs on campfires, until
  batteries): fed driftwood (twenty seconds' work, two pieces) or another fuel that isn't one of its materials through
  its side by right-clicking it, it burns only while it works, its fire showing under it. Ten seconds a piece; it glows
  and smokes as it works; shift-click sends materials below and what's infused above; broken, it gives back its slots
  (its stores are lost).
- **The iron hook** (`IRON_HOOK`, a `flotsam/HookItem` of its own reach): an iron ingot, a stick and two kelp rope. Its
  line reaches 40 blocks (the driftwood hook's 24), it's thrown further, reeled in twice as fast, and catches what comes
  within two blocks of it (the driftwood hook's one and a quarter); 512 uses.

**Quests:** FTB Quests guides each tier, as in The Eternal Blade, with a chapter per stretch of the story.

## Co-op

- Everyone shares one raft. FTB Teams makes a crew, and the crew's chests, nets and quests are shared.
- Jobs split naturally: one fishes and cooks, one hooks and builds, one dives and explores.
- **Decide:** whether crewmates can revive each other, or just wake on the raft.

## How it's built

As The Eternal Blade is: a **packwiz** modpack plus a **companion mod** with everything no existing mod does, and
generators that write the quests and recipes.

**The companion mod** (`mod/`): the ocean world preset, flotsam and currents, the hook, raft planks and the mallet, raft
gear (still, rain catcher, nets), thirst, the predator, islands, reefs and wrecks (structures), salvaged plans, the sea
chart, story items, and the sailing raft.

**Started:** the pack's files at the repository's root, with its menus dressed in the key art (the early loading
screen, FancyMenu's title screen and menus, and the companion mod behind every other menu; see MODS.md).

**Surviving** (`survival/`): `Survival` runs thirst, hunger and healing on the server, keeps thirst on the player (an
attachment, sent to their client), and adds `/adrift thirst [value]`; `SaltSea` (a biome modifier, applied to every
biome) pales the water colour; `KelpBandageItem` heals; `client/SurvivalClient` draws the thirst bar and fresh water.
Fresh water is a NeoForge fluid with a bucket, tagged as `minecraft:water` so bottles, cauldrons, lava and the rest
treat it as water. Its textures, the anchor's and the thirst bar's are drawn by `tools/textures.py`. New worlds turn
`natural_health_regeneration` off (`hold/RaftWorld`).

**Graves** (`raft/RaftGraves`, `compat/`): Corail Tombstone makes a dead player's grave next to wherever their level and
block position say they are, as it handles their drops (at LOW priority). Just before (NORMAL), `RaftGraves` sets those
two to a free spot on the raft's deck in the hold, beside the core if there's room; just after (LOWEST), it puts them
back. Only those two are swapped, as raft clicks swap the level: moving the player there for real would make the
ocean's world stop and start tracking them. Tombstone's chat message with the grave's hold coordinates is held back (the
`ServerPlayer` mixin), and the companion mod says the grave is on the raft instead. Tombstone keeps the grave there
(it puts back any grave something removes) and gives the things back when its owner right-clicks it on the deck.
`tools/tombstone.py` turns the rest of Tombstone off (MODS.md).

**Other mods** (MODS.md has the list, and why each is in or out): a vanilla+ pack (John's call), taken from The Eternal
Blade's list. In: Iron Vault for storage (John's pick: inventory juggling was the other annoying part of raft games),
Sophisticated Backpacks and the Tool Belt, Cooking for Blockheads for food, Storms, Lootr, Underwater Village for
something to dive to, FTB Quests and Teams, JEI and Jade, and Sodium, Iris and Complementary. Out: tech and automation
(Mekanism and the rest), maps and teleporting (JourneyMap, Waystones), land worldgen, and The Eternal Blade's dragons
and RPG gear.

### The sailing raft

Built in `mod/src/main/java/dev/adrift/` (the prototype, milestone 1):

- **The hold** (`hold/Hold`, `data/adrift/dimension/hold.json`): an empty dimension with the overworld's day, night and
  weather and an ocean biome. Raft *n*'s region is centred 24,000,000 + 4096*n* blocks east and 24,000,000 south, at
  height 100, where nothing else ever is, so a position in the hold says which raft it belongs to. Every raft's region
  stays loaded (a chunk ticket), so its machines run wherever its players are.
- **The rafts** (`hold/RaftWorld`, saved with the world): a new world launches raft 0, its core in the hold and its ship
  on the open sea nearest the world's spawn: the spawn itself if it's open sea, else the nearest ocean on the world's
  biome map, checked for open water (17 by 17, 3 deep, nothing on top) around there. The world's spawn then moves to the
  raft. With no open sea within 6400 blocks it sits on the land at spawn. (Minecraft's default world spawns on land as
  often as not; Adrift's own ocean world, milestone 3, will make this simpler.) Players are put on its deck when they
  first join and when they respawn, and held there until their game has loaded the world and the deck beside them (it
  says so: `RaftNet.Boarded`), then for a second more, and for a minute at most. Nobody is ever held inside blocks: if
  the deck's place is solid, they're put on the ground above it. A slow computer can take a while to load, and the raft
  drifts meanwhile.
- **The ship** (`raft/RaftEntity`) turns about the middle of the core. It reads the raft's blocks from the hold as it
  loads, and hears of every change there through the hold's block updates (a mixin on `sendBlockUpdated`), which it
  passes to its players with the block entities' data. On the server it steers by its helmsman's keys (or `/adrift raft
  go`), drifts with the current (0.6 blocks a second, its direction set by the world's seed and swinging slowly either
  side of it over a few days; `RaftWorld.current`), and stops if any block would hit something or its floor would leave
  the water: the helmsman's push stops there, but the current's goes on, turned as little as fits (every turn to the
  side that worked last before any to the other, so it keeps on round rather than going back and forth; past a right
  angle backing off a little; at full or half length), or the raft turns a few degrees; so it slides along a shore and
  flows on round an island. Its floor sits in the water's top layer. An anchor that's down (`raft/AnchorBlock`, its
  `dropped` state) holds it still.
- **Standing on it:** each block (a stack with the same footprint shares one) is a collision box, a `RaftPart`, so the
  game's own collision lets players walk, bump into walls and stand on the deck. Turned, each box is the square around
  the turned block, close enough for full blocks, fences and walls. Each client carries its own player along after
  everything has ticked; the server carries dropped items and mobs, lets players pass through the parts, and stops
  counting them as flying (a mixin), since each player's own client moves them on the deck.
- **Aiming at it** (`client/RaftInput`): the crosshair can't find blocks that are really in the hold, so the client
  traces the player's line of sight through the ship in its own frame. A click on a raft block (or on the water beside
  it, with a raft plank) goes to the server, which does it in the hold (`raft/RaftInteraction`): the player is moved
  into the hold for that moment and turned into the raft's frame, so the game's own code places, uses and breaks blocks
  there. Breaking takes as long as anywhere, but the raft's frame needs the hammer (checked on the client, which doesn't
  start, and on the server, which refuses); while a raft block is being broken it shows Minecraft's cracks
  (`client/RaftRenderer`), chips fly off the face struck and its hit sound plays (John's report: no sign it was
  breaking). Reach to hold blocks is measured to where they are on the ocean (a mixin), so menus stay open while the
  raft sails.
- **What happens in the hold, at sea** (`raft/RaftEvents`, the `ServerLevel` mixin): sounds and level events (a block
  breaking) play where the raft is, and anything that appears in the hold (a broken block's drop) washes up on the deck,
  a drop on the raft where its block was (without the sideways pop Minecraft gives it, which took a drop from the raft's
  edge over the side: John's still).
- **Aboard** (`RaftEntity.isAboard`): something counts as on the raft if its middle, or any corner of a player's
  footprint (0.3 blocks out), is over one of the raft's columns, so a player sneaking at the edge, leaning out past it
  with their feet still on the deck, is still carried (counted off, they were left behind a moment each tick, and their
  view shook: John's report). Flotsam goes by its middle alone (`isOver`). The raft's collision boxes (its parts) merge
  blocks stacked one on another, but never with the deck's own: Minecraft lets something already inside a box pass
  through it, and a player pushed a little into a chest or the helm (by Storms' wind, or the raft turning) fell through
  the deck under it while the two were one box (John's report).
- **Placing a block where someone stands** on the raft is refused (`RaftInteraction`), as Minecraft refuses a block
  placed into anyone: a raft's blocks are placed in the hold, where nobody stands, so the players on the ship are checked
  instead (a block placed into a player dropped them through the deck into the sea).
- **The hammock** (`survival/HammockBlock`, `Hammock`; four driftwood and three plastic): somewhere to sleep at sea. Two
  blocks long, as a bed is (John's call: one was too short to lie in), placed from where it's clicked away from the
  player, a post at each end and the sling sagging between; broken at either end it comes down whole, giving back one
  hammock. A sleeper lies along it in the sling's middle (with no bed under them, Minecraft lays a sleeper along their
  body's turn, so each client turns a hammock sleeper's body the hammock's way, the raft's turn included:
  `client/SurvivalClient`). Right-click it at night and you sleep as in a bed (the same checks: night, no monsters near,
  the predator included), but the hammock is in the hold and a sleeper is pinned where they lie, so: the click is taken
  up once the player's back in the world, they lie down where the hammock is on the ocean, Minecraft's "is the bed still
  there?" is answered yes (NeoForge's CanContinueSleepingEvent), each client keeps a sleeper on the sling's middle as
  the raft drifts (their sleeping place in the world isn't moved with it: each time it moved, Minecraft set them back in
  the middle of that block, and they bobbed: John's report), lying on the sling's top, not sunk into it, and on waking
  they're put back on the hammock. The night passes once everyone sleeps, and sleep heals fully, as in a bed. It doesn't
  set a respawn point.
- **Sails** (`raft/SailBlock`; John's calls: steering needs a sail; a sail is a sheet two blocks wide and three tall, it
  can be furled, and it steers at the current's speed until there's an engine): a mast on the deck with two blocks above
  it, a yard across its top and the sheet hung from it (put up where there's room for all three; it comes down whole,
  broken at any part). Right-click any part to set it: full, half (the lower half rolled up) or furled (all of it rolled
  under the yard). With a sail set and someone at the helm, the raft sails the way it's headed at the current's speed
  (`RaftEntity.sailSet`: full takes the current's whole push and turns it that way; half, half of it, the other half
  still the current's own way); furled, or with no one at the helm, it drifts with the current as ever (so a raft left
  alone drifts down the lane), and the helm only turns it. A raft with no sail only drifts, whatever the helm says (the
  helmsman is told why). Forward and back are an engine's throttle: with paddle wheels burning, the helm drives the raft
  up to 0.15 blocks a tick with one, 0.22 with two, 0.25 with three (`RaftEntity.ENGINE_SPEEDS`), on top of what the
  sail gives. The old square sail (0.13 to 0.16) is a sail always set; its plan is no longer found. A sail of before
  0.17 (one block tall) stands as the foot of a mast: break it and put it up again.
- **The helmsman** rides the ship, standing a block behind the helm; sneaking lets go, and they're left standing
  behind the helm (unless something took them elsewhere, a teleport say: then they stay where it put them).
- **Storms at sea** (John's call: storms at sea, from his Storms mod; `raft/Weather`, the only class reading Storms', is
  `raft/StormsBridge`, so Adrift runs without Storms, and its stubs to compile against are the build's `stormsapi` source
  set, never in the jar). The wind where the raft is (Storms' own, summed over its storms: a hurricane's spiral, a
  squall's gusts) pushes it 0.0035 blocks a tick for each metre a second, a set sail two and a half times that
  (`RaftEntity.PUSH`, `SAIL_CATCH`); the raft takes the push up gradually (a twentieth a tick, no quicker than the helm
  speeds it), up to 0.12 blocks a tick (`STORM_TOP`), on top of the current and the helm, so a storm can carry it off
  its course. Past a gale (22 m/s) the sails are furled for the crew (they're told); the anchor holds until 26 m/s,
  then drags, at three tenths of the push past that. The wind raises the sea (`RaftEntity.sea`, synced, eased toward
  so a gust doesn't jolt it: none below 4 m/s, a hurricane's by 40), and each client rocks the raft by it, rolling,
  pitching and heaving as it's drawn (`client/SeaClient`; the deck players stand on stays level), and sways an aboard
  player's view a little with it. In a hurricane's seas (past 30 m/s) a wave breaks over the raft now and then (one a
  minute at 35 m/s, every ten seconds at 60) and cracks an edge plank as the eel's bite does, the same planks
  (`Predator.wave`; carbon-infused ones hold). Storms' wind pushes players too: aboard, they hold on (`raft/HoldOn`, a
  transient `storms:wind_resistance`): standing, it takes 0.85 of the push off, so only a hurricane's eyewall slides
  them across the deck, and stood there long enough they go over (told to crouch, once the wind is past a gale);
  crouching, or busy at something on the deck (its screen open), all of it. The radar shows the storms within its
  reach (`Radar.STORM`): a shaded patch, blue for rain, red for a hurricane with its calm eye ringed, grey for another,
  edged and named. Storms' local rain fills the rain catcher, as any rain does. A player crouching on a moving raft
  isn't held back from its edge by the server (a mixin on `Player.maybeBackOffFromEdge`): the server's raft lets
  players through, so it found no ground under them, only the sea, and undid each step their game carried them with
  the raft faster than a quarter block a tick (the helm's top speed, or a storm's with a client's ticks bunched); their
  own game still holds them back, against its raft's parts.
- **Drawing it** (`client/RaftRenderer`): each block is drawn as a falling block is, and each block entity through its
  own renderer, turned with the ship, lit from where it is on the ocean.

**Known gaps:** beds on the raft are refused (sleeping in one would put the sleeper at its place in the hold, far out to
sea): sleep in a hammock (a new world also turns phantoms off, from before the hammock: `/gamerule spawn_phantoms true`
brings them back); blocks' own client-side effects (a furnace's crackle and smoke, a torch's flame) don't show on the
ship; no outline or crack on the raft block being aimed at or broken; buckets do nothing when aimed at the raft (they
can't yet fill or empty on it; aimed past its edge, they work on the sea as anywhere), and block items and buckets
clicked at the deck are kept from acting on the sea under it, where a block, or stone from poured lava, would stop the
raft for good; machines that need the world around them (pumps, fishing nets, rain collectors) see the hold's empty air;
the ship rocks only in Storms' wind, and only as it's drawn; only raft 0 exists; nothing stops two ships sailing into each
other; now and then (one test run in four, with or without the pack) a block broken at the deck's edge leaves no drop the
test can find, not yet explained. How it feels at a real frame rate, especially in multiplayer, needs the family to play
it. How well the pack's own mods take to the hold needs trying with each: Iron Vault's network and Cooking for Blockheads'
kitchen have only been loaded, not built on the raft. Jade shows nothing for a raft block, since it looks at the world
where the block appears to be, not into the hold.

**Testing:** `/adrift raft go <speed> <turn>` and `info` try it out. `tools/raft_test.sh` runs it in game: a dedicated
server with a flat ocean, and a client whose test driver (`client/RaftTestDriver` in `mod/src/devtest`, a source set the
dev runs load but the mod's jar leaves out; it does nothing without ADRIFT_TEST set) joins onto the core, lashes planks
on, places a furnace, a chest and a helm, loads the furnace, opens it and sails with it open, steers from the helm (with
no sail, it only drifts; a sail put up, it sails), checks the furnace smelted on the way, breaks the chest and finds its
drop on the deck, tries to break the core, clicks a raft plank onto the deck and checks none ends up in the sea,
measures the drift, drops an anchor and checks the raft holds still (even told to sail), raises it and checks it drifts
again, drinks salt water and fresh water and checks thirst, fills a bottle from the sea, checks a full stomach doesn't
heal and a bandage does, dies and checks the grave is on the raft and gives the things back (with `--pack`, which loads
Corail Tombstone), sets a piece of flotsam in the drifting raft's way and checks it slides past the edge without ever
going in, picks one up by hand and opens a barrel, throws the hook, puts a piece by it and reels it in with its catch,
checks flotsam is set afloat round the raft, crafts in the crafting picker (the hook and a crafting table from the
inventory; a chest refused with no table near, then made once the crafted table is placed on the raft; sticks
shift-clicked, as many as can be), swims (the predator isn't there in the first seconds, then comes and bites; climbing
back on the raft ends the hunt; staying in, the swimmer is eaten and respawns on the raft; a spear stab drives it off),
sends the predator to the raft and checks it chews through an edge plank but not the core, lashes a plank where that one
was and bolts it over with scrap and checks the next visit leaves it be, sets a flotsam net on it and checks it catches
a piece floated beside it, checks a campfire aimed where the player stands is refused, fills a still over a campfire
with a bucket of seawater, lets it boil and draws off a bottle of fresh water, sleeps in a hammock at night, hurt, and
checks the night passes and the player wakes healed on the raft, drifts the raft into an island and checks it flows
round (and a barrel set afloat before the island goes round or washes away, not sticking, and the island has its crate
and food), and logs and screenshots each step. Flotsam is off until its steps (`/adrifttest flotsam off`), so no stray
piece takes the test's clicks. With `--pack`, every mod in the pack loads too (`tools/pack_mods.py`).

### Flotsam and the hook

Built in `mod/src/main/java/dev/adrift/flotsam/` (milestone 3):

- **Flotsam** (`FlotsamEntity`) is an entity of its own holding one item (Driftwood, Plastic, Scrap Metal, kelp, a
  potato, carrot, beetroot or melon slice) or a barrel. It floats at the surface and drifts with the current at 0.3 of
  its speed, so a drifting raft overtakes it and an anchored one has it drift up. Seen from a raft, a piece whose way
  ahead runs into the raft slides sideways, to the side of the raft's middle it's on, and goes along the edge (the raft
  doesn't carry it). A piece that runs aground goes along the shore instead, feeling which way the land lies near and
  further out, and one caught in a notch of an island's staircase outline for five seconds washes away. Right-clicking
  it gives its item, or a barrel's supplies (`data/adrift/loot_table/gameplay/flotsam_barrel.json`); walking into it
  does nothing. Minecraft's reach for entities is 3 blocks, so a player steps to the edge for it.
- **Setting it afloat** (`FlotsamSpawner`): every 2.5 seconds, near each raft with a player within 128 blocks and fewer
  than 24 pieces within 64, one piece is set afloat 32 blocks off, upstream of the raft as the raft sees it (ahead of a
  drifting raft, upwind of an anchored one): half aimed at the raft, which it slides along in reach, half up to 15
  blocks to the side, for the hook. A third is driftwood, a fifth plastic, and the rest scrap, kelp, food (one in ten)
  and barrels (one in sixteen). A piece sinks after ten minutes, or once nobody's within 160 blocks.
- **The hook** (`HookItem`, `HookEntity`, drawn by `client/HookRenderer` with a line like a fishing line's): the
  Driftwood Hook, crafted in the inventory's grid from driftwood, scrap and two kelp, so it's the first thing made
  (John's call). Right-click throws it; where it lands in the sea it floats and drifts, and catches any flotsam that
  comes within 1.25 blocks. Right-click again reels it in with its catch, which goes to the thrower; past 24 blocks it
  reels in by itself, landed on a raft it comes straight back, and it lets go if its thrower puts it away. It lasts 128
  throws, and isn't saved. Out, it lies along its line with its prongs away from the thrower, dipped in the water, the
  line tied to its shaft; the thrower holds the coil it was thrown from (the item's `adrift:hook_out` look,
  `client/HookOut`), and the line runs to that coil: in first person to the coil's middle as Minecraft draws it,
  following the hand's sway as the view turns, its dip after a click and its swing as the player reels in (John's
  report: the line came loose from the coil for a moment), worked out from the camera itself (John's report: worked out
  from the player's eye, as Minecraft's fishing line is, it ended in the sky).
- **Nets** (`FlotsamNetBlock`, its block entity a dispenser's nine slots and screen): a Flotsam Net (four driftwood and
  five kelp) set on the raft catches any piece that drifts within a block of it, sideways: set at the edge, it catches
  what slides along that edge, while the crew's busy. What doesn't fit stays afloat; barrels are too big for it (hook
  those). Flotsam drifts into a net lashed on at the waterline rather than going round it as round the rest of the raft
  (John's report: they went round nets, so only one heading straight in was caught); barrels still go round. It's lashed
  onto the water beside the raft as a raft plank is (John's call: placing one against the edge meant leaning out over
  it), or set on the deck like any block; on a raft it sits in the hold. Right-click to empty it. What it's caught shows
  on top of it (John's call): up to four kinds, lying across it (`client/FlotsamNetRenderer`; its contents go to clients
  as they change, a raft's too).
- **Made at sea** (where there are no logs, coal or stone): a campfire from three sticks and three driftwood, a furnace
  (a scrap-metal stove) from eight scrap, and three glass bottles from three plastic, so the first water can be boiled
  before any island.
- **Recipes:** two driftwood make an oak plank, two and a plastic a raft plank, and scrap smelts into two iron nuggets.
  Until the crafting picker, the recipe book shows each Adrift recipe once one of its ingredients has been picked up
  (`data/adrift/advancement/recipes/`).

**Known gaps:** a hook being reeled in passes through blocks; flotsam isn't drawn under the surface when seen from
below.

### The crafting picker

Built in `craft/CraftPicker` (the crafting) and `client/CraftPickerScreen`, `client/CraftPickerClient` (the screen, and
opening it with R or the crafting table button beside the inventory's recipe book button), milestone 3. John's call:
players pick what they want to make until they've learned the recipes.

- **What it shows:** every crafting recipe in the player's recipe book, as icons. Minecraft teaches a recipe once one of
  its ingredients is picked up; Adrift lets it teach only what's needed at sea (John's call), and that only as it's
  needed (John's call: before the first island, no iron, furnace, lantern, smoker, tools or weapons but the copper
  spear). From flotsam: the raft's own recipes (raft planks, the hook, the cup, the hammer, the spear, the water tank
  and still, nets, kelp rope, sailcloth and the sail, the helm once there's a sail, the hammock, the driftwood campfire,
  bandages), plain wooden building (planks, slabs, stairs, fences, gates, doors, trapdoors, signs), a crafting table, a
  chest and a barrel. Along the way (`tools/recipes.py`'s STAGES, taught when the player first has the stage's thing,
  whatever it was got from): a log (logs grow only on islands) teaches a wooden pickaxe, axe and shovel; cobblestone the
  stone ones; seeds a hoe and a composter; iron ore or raw iron (mined off an island's coast) the furnaces, Adrift's of
  scrap included, and smelting iron and scrap; an iron ingot iron tools, armour and a sword, the chain and the anchor, a
  bucket, shears, a cauldron, a shield and a compass; copper the same of copper; a furnace the smoker and blast furnace;
  coal or charcoal torches, and a torch with iron the lantern; feathers a bow and arrows. Food is taught by its
  ingredients as in Minecraft (an island's crops, the eel's meat). Never: Minecraft's campfire (Adrift's is
  driftwood's), and wooden and stone swords and spears. Of the pack's other mods, Cooking for Blockheads' spice rack,
  fruit basket and cookie jar wait for its cookbook, and its oven for gold. Boats and bamboo rafts are removed from the
  game, since one would skip the raft. A player from an older Adrift forgets, once, what's taught later now
  (`craft/Learned`), and is taught it again as soon as they have its stage's thing. Green: it can be made now; gold: the
  ingredients are there but it needs a crafting table near; dimmed: something's missing. A search box, and a button to
  show only what can be made.
- **The one picked:** its ingredients with how many the inventory holds and how many it needs, and where each goes in a
  3×3 crafting grid, so the recipe can be learned for a crafting table. Craft makes one; shift-click makes as many as
  can be (up to 64); double-clicking an icon crafts it too.
- **The crafting** (on the server, for the `Craft` packet) is what a crafting table does when its result is taken,
  without a table's menu (FastWorkbench, in the pack, changes how a table's menu works out its result): the ingredients
  are chosen from the inventory as the recipe book chooses them (undamaged, unenchanted, unnamed), laid out, matched and
  taken, and the result and leftovers (a milk bucket's bucket) go to the inventory; statistics, advancements and
  NeoForge's crafting event happen as at a table. The recipe must be in the player's recipe book, and one that won't fit
  the inventory's 2×2 grid needs a crafting table within 4 blocks, ashore or on a raft (vanilla+: the table stays worth
  making).

**Known gaps:** a recipe Adrift doesn't teach can still be made at a table by laying it out by hand (and is learned
then), and JEI still lists every recipe. Only crafting recipes (not furnaces or other mods' machines), and only those in
the recipe book: a mod recipe with no unlock never shows there (JEI, in the pack, still lists every recipe). JEI binds R
too, but only over a screen, so the two don't clash. Only Minecraft's crafting table counts as a table.

### The predator

Built in `mod/src/main/java/dev/adrift/predator/` (milestone 5): the **Scarback**, a long, scarred eel about six blocks
long, olive-yellow and mottled like a moray so it shows through the sea from the raft (DESIGN's first idea; the name is
a placeholder for the boys to change; the creature's art is `client/ScarbackModel`, a chain of segments that swings like
an eel's, and its texture is drawn by `tools/textures.py`). Not on Peaceful.

- **Swimmers** (`Predator`, John's call): a player in deep water (4 blocks or more from surface to floor, so diving to
  the seabed is no hiding place, and wading on an island's shelf is safe), off the raft, is always hunted in the end and
  never right away: after 30 to 60 seconds of swimming (John's call: time to mine an ore or two off an island's coast
  first; it was 15 to 45) one is sent from about 22 blocks off. It closes in, circles a moment, then lunges and bites
  (2.5 hearts, through armour), again every second and a half or so, until the swimmer is eaten ("was eaten by
  Scarback"), climbs out (on the raft or ashore) or swims back into the shallows (water under 4 blocks deep), and stays
  there a couple of seconds, or kills it. A dip out of the water doesn't reset the clock; ten seconds out does. Killed,
  another comes after a fresh wait if they're still swimming.
- **Mining under water** (`survival/Diving`, John's call): Minecraft slows mining five times with your head under water
  and five times again when you're not standing on anything, so a swimmer mines 25 times slower; here neither applies
  (John's call: under water, mining is as quick as on land). Iron ore takes about a second with a stone pickaxe, so two
  from the coast, with the swim down and back, take ten seconds or so, well inside the eel's thirty.
- **Rafts:** a raft with a player near is visited about 10 minutes in, then every 7 or so (give or take a third): it
  swims to an edge raft plank (whatever's on it: John's call, covering the deck doesn't save it) and bites it every
  three seconds (John's call): three bites leave their marks on it (`raft/RaftPlankBlock`'s damage, 1 to 3, drawn as
  tooth marks), and the fourth breaks it off (eaten, no drop; what stood on it falls, broken where it stood), while each
  hit drives it back a few seconds. Killed or gone, it leaves its bites behind, so the next visit finishes the plank
  sooner; the hammer mends a bitten plank (see "How the raft sails"). The core can't be bitten (John's call), so a raft
  that's only its core is circled a while and left. It passes under a raft, not through or against it.
- **Carbon-infused planks** (`REINFORCED_RAFT_PLANK`; John's calls: upgraded planks the eel can't bite, and they come
  later, from the infuser): a raft plank infused with carbon, the survivor's own take on the core's polymer. The eel
  can't bite one; it's lashed onto the water as a plank is; broken, it gives back a raft plank and an iron nugget. (In
  0.17 an iron nugget bolted a plank over, and before that scrap.)
- **Fighting it** (John's call: it can be killed, and more come): a hit drives it back for three seconds
  (`Scarback.RECOIL`), not biting, then it comes on again; it has 16 health, five or six jabs of a copper spear. Killed,
  it drops five to eight raw eel (`RAW_EEL`), cooked on a campfire, in a furnace or a smoker into cooked eel (7 food, as
  good as a steak); the next one comes when the next visit or swim is due. A spear's reach keeps you out of its bite:
  Minecraft 26.1's spears stab where you look, from about 2 blocks to 4.5; a copper spear is crafted from two driftwood
  and a scrap (`data/adrift/recipe/copper_spear_from_scrap.json`, the "spear made from driftwood and scrap"), the only
  weapon taught before the islands.

- **Storms bring it** (John's call; `Predator`, by the raft's sea, which Storms' wind raises: see "The sailing raft"). In
  a rough sea (0.3 or more, a strong wind's) the raft's visit clock runs on one and three times the sea more each tick
  (`Predator.stormRate`: four times as fast in a hurricane's, so a visit due in seven minutes comes in two) and the eel
  bites its plank quicker, to twice as quick (`biteEvery`); in a gale's sea (0.5, about 22 m/s) it goes for a second
  plank before it leaves.
- **Gnawfins** (`predator/Gnawfin`; DESIGN's "school of biters that swarm in a storm"; a placeholder name for the boys to
  change): in a gale's sea, after half a minute of it (give or take a third) and then every three minutes of it, a
  school of four to six is sent from 14 blocks off, and everyone aboard is told. Each settles half a block off an edge
  plank's open side (where a spear stabbed from the plank's edge reaches it; lined up on the raft's middle, one sat
  under the deck's lip), nose to it, and nibbles every three seconds: every third nibble is a bite mark
  (`Predator.bite`, as the eel's: the fourth breaks the plank off, what stood on it falling), and then it picks another
  plank the eel could bite (never the core, nor a carbon-infused plank). A swimmer within 8 blocks is nipped instead
  (half a heart). Four health: two stabs of a copper spear (crouched at the edge, looking down: from the middle of the
  deck the edge plank's in the way); hit, it darts off a second and comes back. It leaves when the raft's sea calms
  below 0.25, the raft is warded, or after a minute, and may drop a cod. A small fish about a block long, steel-blue
  over silver with red-orange fins and a toothy jaw (`client/GnawfinModel`, its texture and its glow, eyes and a
  dotted line down each flank drawn lit as a spider's eyes are, by `tools/textures.py`), so a school shows in a storm's
  dark sea. Like the eel, the world never spawns one (`world/Calm` lets them be).
- **No building out over the sea** (`raft/RaftInteraction`, John's call: no cheesing the eel): a block above the raft's
  floor needs a raft plank (or the core) under it, and on the water itself only what's lashed on goes (planks, nets,
  fish traps); a floor plank with something on it can't be hammered out until that's taken off.

**Known gaps:** it has no sounds of
its own (Minecraft's guardian, evoker fangs and zombie door sounds stand in, and the cod's for the gnawfins); one
predator per swimmer and per raft visit.

### The lighthouses

Built in `world/Lighthouses`, each light's own island and station (`world/FirstLight` and `world/FirstLightPiece` to
`world/NinthLight` and `world/NinthLightPiece`, put together by `world/LighthouseStructure`; `world/LighthousePiece`,
the station the lights once shared, is no island's now, kept for worlds that generated it) and `story/` (milestone 8,
the Dark Lighthouses; John's calls: build out the islands to explore for the story, and give each island a puzzle whose
answer unlocks what the next island needs; then each island its own, with a chain of things to do from its keeper's
logbook). Nine lighthouses stand on islands of their own, all dark.

- **Where:** outside the drift lane, either side of it in turn and further down it each time, so the First Light is a
  short sail from the start (300 blocks down the current and 650 to one side) and each next one 450 blocks further on
  and a little further out. All from the world's seed, so they're the same each time; ordinary islands keep 240 blocks
  off them. The story book says where the First Light stands from the world's spawn (its `{first_light}`), and `/adrift
  lights` lists all nine for an operator.
- **Each island** (`world/StoryIsland`, `world/StoryIslandPiece`; John's call: the nine story islands big enough to
  explore, the small ones met while drifting kept small and round): about 120 by 96 blocks of land, turned its own way,
  its coast pushed in and out into coves and headlands (John's call: not round, since by then the player steers round
  anywhere a raft might stick), from the island's seed: a sand beach, a rise to a low plateau eight blocks up, rolling
  hills on it, and in the middle a hill whose flat summit, 22 blocks up and paved as the lighthouse's yard (no tree
  takes root there), carries the lighthouse, seen from far off. The coves bite in a fifth of the way at most, so the
  puzzle's pieces, the ruins and the spring stay on land; the headlands reach out an eighth at most, so the Fifth's
  keeps clear of the drowned tower. A few sea stacks rise off the coast to steer round. Grass where it's gentle, bare
  stone where it's steep; trees, grass and flowers from the ocean biomes' features. On it, placed from its seed: a path
  up from the beach to the summit, two ruined cottages of the keepers before (a chest of stores in each), a grotto cut
  into the middle hill with the station's old cache (iron, gold, copper, coal, a diamond), a spring of fresh water, and
  a few sheep, chickens and pigs gone wild. On the summit, a tower banded red and white, a ladder up inside to a gallery
  and a glassed lamp room with the lamp, dark; the keeper's hut beside it with their chest (their logbook, a few
  supplies, and on the first island its lens and a rain catcher's plan) and their vault, locked fast (it can't be
  broken); and its puzzle, its pieces about the island, on its hills, in its yard and hut, and off its shore (below).
  And the station's radio beacon in the hut (see the radio).
- **The First Light, her own** (`world/FirstLight`, `world/FirstLightPiece`; John's calls: no two lighthouse islands
  alike, each themed from its keeper's logbook, and a chain of things to do on each taking a crew fifteen or twenty
  minutes, its notes drafted for him to rewrite in `data/adrift/story/islands.txt`). The first island to get its own,
  the others to follow a couple at a time. Tomas Reed's station on "the old rock": the island's outline as ever, but a
  tall rock, cliffs from the water up (stone, andesite, tuff, a little granite), grass only well up it where it's gentle,
  the summit's flat top as ever; on its east side (give or take ten degrees) a cove, its shore drawn in to 44 blocks out,
  a beach and a landing flat at the water and a gully climbing from the landing to the summit, gently enough for steps.
  The grotto and the spring lie round to either side of the cove; no ruined cottages and no path, the cove's wreckage
  standing in for them. Islands begun before (their pieces saved without a style) keep the green hill.
  - **The station:** the tower in its own colours (a polished granite foot, a calcite shaft, a red terracotta crown, a
    dark gallery floor with an iron railing, the lamp room roofed in deepslate tiles), its door locked
    (`story/KeeperDoorBlock`: unbreakable, no redstone opens it while locked; a Tower Key turned in it unlocks and opens
    it, and stays in the lock; then it opens and shuts by hand), and the foot of its ladder torn away by the wave (five
    rungs gone, a couple of broken rungs on the floor). Tomas's cottage east of it: stone walls on spruce corner posts,
    glazed windows, a pitched spruce roof running north and south, a brick chimney; inside, his bed, his stove, a shelf of
    books, a rug, a hanging lantern, his note on the lectern, and against the back wall his chest (the logbook, the lens,
    the rain catcher's plan), the station's beacon and his vault, where every keeper's are.
  - **The cove:** steps down the gully, three wide, a stair wherever the way drops a block; the boathouse at the cove's
    head, its walls broken down, a few rafters left, its back door on the steps, a stone floor and the slip flooded three
    deep (so the eel doesn't come), open to the cove, the key's hook empty on its wall, a barrel of odds and ends, and the
    old locker sunk in the slip with the tower key; beside it the jetty, its piles standing out of the water and a few
    planks left near the shore.
  - **The fires:** each in an iron brazier (its own model: a dark bowl on four legs, coals in it, flames over them once
    lit; it was Minecraft's campfire, whose unlit logs looked like the island's patches of dirt) on a stone pedestal on a
    plinth, an apron of cobblestone and gravel seven blocks across round it so nothing grows over it (one had stood
    inside an oak).
  - **The chain:** Tomas's note says the key went into the boathouse's slip and the ladder's foot is gone; the key from
    the sunken locker opens the tower; ladders (seven sticks make three, at a crafting table) put back on the wall take
    the climb; the lens from his chest lights the lamp; the fires, lit in the logbook's order, open the vault.
- **The Second Light, her own** (`world/SecondLight`, `world/SecondLightPiece`; the same calls, from Ida Vell's logbook:
  the sea "still rising, a hand's width a day", the institute's old islands standing but not all of them, and "the
  generator's salted up and the spare cells flooded"). Ida's drowning island: the outline as ever, but low, a rocky knoll
  in the middle (craggy near its top, easing to its foot 30 blocks out) whose flat top is the yard as ever, and round it
  the old low ground going under the sea, dry hummocks of salt-killed grass, dead bushes and mud near the knoll, a block
  or two under toward the shore (mud, dirt, clay, seagrass), shallow enough for a raft to float over. The grotto runs into
  the knoll from the north-east; her spring went salt when the sea came over the low ground, so there's none.
  - **The station:** her tower banded black and white (calcite and polished deepslate, three courses to a band, on a
    deepslate foot), a blackstone gallery, the lamp room roofed in weathered copper, its lamp wired to her generator
    (`story/LighthouseLampBlock`'s `wired`: it takes the lens only once the generator runs; lamps built before lack the
    property and light with a lens alone). Her house east of it: white birch clapboard on dark oak corner posts, a slate
    roof, a porch on its south side with one of her bells beside it ("Ida's bells still hang by the door"); inside, her
    bed, a workbench, her note on the lectern, a shelf, a rug, a lantern, and her chest, the beacon and her vault where
    every keeper's are.
  - **The way down:** her steps, three wide, straight down the knoll's south side to the old quay, cut into the rock where
    it's high and built up with a parapet where it isn't, the line's poles beside them; the quay, awash, south over the
    drowned ground past the shore, a stretch of it fallen in, bollards along it, a bell at its end. The engine house
    beside it: brick on a stone foot under a stone cornice, flooded knee-deep, its doorway on the quay, a flat roof with
    a rain catcher full on it and a ladder up its east wall, the generator's exhaust stack; inside, her generator
    (`story/StationGeneratorBlock`: unbreakable; salted, it wants three flushes of fresh water, a cup, a water bottle or a
    bucket at once; seawater won't do; then a charged brine cell, then its starter pulled, and it runs, smoking and
    humming, and the story has the Second powered), a lantern, a workbench, a barrel with two cups; under its floor,
    through a hatch, the store, flooded, its locker holding two spent cells, iron nuggets and copper.
  - **The drowned row:** the keepers' old cottages, four on the west side, flooded to their sills, two with their roofs
    fallen in, a locker of stores in two; their street's lamps standing in the water, and a bell at the street's end.
    About the low ground, the orchard's dead trees, bare, and the old fields' fence lines running out into the water.
  - **The chain:** Ida's note says the generator's salted and the cells flooded; the rain catcher's three cups flush the
    salt out; a spent cell from the store, filled again with seawater and an iron nugget (its own recipe, in the 2×2
    grid), goes in; the starter pulled, the lamp has its current; the lens from the First's vault lights it; her bells,
    rung in her evening tune, open the vault. The story keeps her generator in step (`story/Lights.sync`): a journey to a
    stage before her sets it salted again. Her journey berths off the end of her quay.
- **The Third Light, her own** (`world/ThirdLight`, `world/ThirdLightPiece`, `client/ThirdFog`; the same calls, from Oren
  Sallow's logbook: the fog since the fall that "smells of struck matches", the seabed settling and the low islands going
  down with it, his levers; and from the Tern's log in `wrecks.txt`: "Oil and flour for the Third Light, as every month.
  Oren didn't come down to the jetty. The jetty wasn't there", her casks put over the side as she drifted onto the rocks).
  - **The fog:** round her while she's dark, smoke-grey, closing in from 170 blocks off to 32 blocks of sight within 80
    (drawn by each game: the road's message, `story/StoryProgress.Road`, now says where she stands); lit, it lifts. Her
    beacon on the radio finds her through it, and her fog bell, on its buoy off her landing, rings on the swell (rung by
    `story/Lights` every five or so seconds while a player's near enough for its chunk to tick, loud enough to steer for
    from 80 blocks; it swings as it rings). A Third begun before (on the green hill) has the fog but no bell.
  - **The island:** the outline as ever, split across by a rift the sea runs through, seven blocks deep and five to nine
    wide, its sides ragged and wandering, crossing the tower's line twenty blocks south of it. North of it the high moor
    (grass, heath, moss and ferns, bare rock where it's steep) rising to the summit, cliffs all round; south of it the
    half that slumped when the seabed settled, lower by a third, its cliffs lower, so the rift's south wall stands ten
    blocks under its north wall. The grotto runs into the moor from the north-west and the spring wells up on it to the
    north-east.
  - **The station:** his tower in a red and white spiral (terracotta and calcite, the bands climbing a twelfth of the way
    round a course) on a stone foot, a deepslate gallery, the lamp room roofed in green copper; its lamp an oil lamp, dry
    (`story/LighthouseLampBlock`'s `oil` and `fuelled`: dry, it refuses the lens; a cask of lamp oil fills it; lamps built
    before lack the properties and need none); his four levers before its door. His house east of it: grey stone on spruce
    corner posts under a red tiled roof, a chimney; inside, his bed, his chart table, a shelf, a barrel of the last flour,
    a lantern, and his chest, the beacon and his vault where every keeper's are.
  - **The way:** his path down from the summit to the rift and up from the landing to it, three wide, never more than a
    block up or down a row. The bridge broke when the south half slumped: its two ends stand out over the rift at their
    heights, ten blocks apart; its span lies fallen just under the water between them (a way across, wading knee-deep,
    gapped), and rungs climb each cliff beside the ends. The landing on the south shore: steps cut down the cliff to a
    stage at the water, the jetty's stumps beside it, his boat shed by the steps' head with his note and the empty oil
    barrels, and his fog bell off the stage on a red float, moored by a chain.
  - The Tern:** wrecked on the reef off the north half's east side, her keel seven under the water (`world/WreckPiece`,
    with her own log now: a wreck can be given one by title, and the wrecks met at random carry the other logs only), her
    captain's chest holding her log; round her on the seabed, her three casks (barrels), the two inshore still holding a
    cask of lamp oil each, the one in the deep stove in. Her journey berths off the Third's landing, in the fog.
  - **The chain:** his note says the bridge is down, the lamp's dry and the Tern was bringing the oil, and to steer for
    the bell; a dive to the Tern for a cask; the rift crossed on the fallen span; the oil in the lamp, then the lens from
    the Second's vault (and the fog lifts); his levers, set as his logbook says, open the vault (the Fourth's lens, his
    chart, the diving mask's plan). The story keeps an oil lamp in step: lit by it, it has its oil; put out by a journey
    back, it's dry again.
- **The Fourth Light, her own** (`world/FourthLight`, `world/FourthLightPiece`; the same calls, from Bea Lund's logbook:
  she signalled goodnight across the water to her sister every night, and the nine beams were "the road"; and from the
  Fifth's keeper: her light went out "not all at once, but slowly, like a battery dying"). Bea's windswept ridge: the
  outline as ever, raised along its long axis into a hogback, steep grass sides (short grass, a few cornflowers and
  daisies) up to a crest running end to end, falling at each end to low chalk cliffs (calcite and diorite), a beach of
  sand and shingle along its foot, the summit's flat top the yard as ever in the middle of the crest. The grotto runs into
  one side of the ridge and the spring wells up on the other.
  - **The station:** her tower white (smooth quartz on a diorite foot) with a sea-green band, a diorite gallery, the lamp
    room roofed in prismarine, a sea-green door; its lamp wired to the batteries her wind charger keeps
    (`story/LighthouseLampBlock`'s `wired`, as the Second's: it takes the lens only once the charger turns). Her cottage
    beside it: whitewashed on oak corner posts, a thatched roof of hay, a sea-green door; inside, her bed, a workbench,
    her note on the lectern, a shelf, a lantern, and her chest, the beacon and her vault where every keeper's are. A path
    worn along the crest runs east to the charger and west to her signal lamp, on its post on the cliff top at the ridge's
    western end (its own spot on her island: a flash says what it is wherever the lamp stands, so a Fourth begun before
    keeps hers above the western shore).
  - **The wind charger** (`story/WindChargerBlock`, drawn by `client/ChargerRenderer`): on the crest 27 blocks east of the
    tower, a wooden mast ten blocks tall with a ladder up it and iron legs braced to it, its hub on top (a painted iron
    nacelle with a tail vane; unbreakable), and at its foot the battery house, brick, its three copper bulbs dark. The
    gale tore off its three blades (`story/FallenBladeBlock`: right-click one to take it up, as a Charger Blade;
    unbreakable): one on the beach below the cottage's side of the ridge, one on the seabed in the shallows off the other
    side (four or so under), one through the roof of the old store on the ridge's side, whose door is boarded up with
    planks (broken by hand, or dropped into through the hole in the roof). Each fitted shows on the hub; with all three it
    turns, a turn in two seconds, the battery house's bulbs light, and the story has the Fourth powered (a click on it
    turning again says so again, so a journey back before her doesn't strand her).
  - **The chain:** her note says the gale took the blades and the batteries ran down, and where she saw them go; the
    blades found and fitted, the charger turns; the lens from the Third's vault lights the lamp; her goodnight, sent on
    the signal lamp as her logbook gives it (an empty hand a short flash, crouching a long one), opens the vault.
- **The Fifth Light, her own** (`world/FifthLight`, `world/FifthLightPiece`; the same calls, from Kasimir Hale's logbook
  and his note on a chart: he watched the drowned observatory's glow from his gallery, charted the islands before the
  water rose, knew "There's iron off the coasts, under the water, where the old quarries went down", and wouldn't dive for
  his own vault's key). Kasimir's quarried hill: the outline and hill as ever, but on its east side (away from the
  observatory, 120 blocks west) the old quarry, a pit cut down in benches (four blocks up every three out) to a floor two
  blocks over the sea, its rim reaching to the edge of the yard and opening onto the slope toward the eastern shore; fresh
  stone in its faces, gravel and chippings on its benches. No ruined cottages or path; the grotto runs into the hill from
  the west, the spring wells up on its north side.
  - **The station:** her tower of the island's own dressed stone (stone bricks, a chiselled course every fourth) under a
    yellow crown, a smooth stone gallery, the lamp room roofed in blackstone; its door buried under the cut stone that was
    stacked beside it for a new wall and came down in the shaking (`adrift:rubble`, which no hand shifts). His
    quarrymaster's house beside it: smooth stone on tuff corners under a dark brick roof, a chimney; inside, his bed, his
    chart table, a shelf of his charts, a lantern, his note on the lectern, and his chest, the beacon and his vault where
    every keeper's are.
  - **The quarry:** a haul ramp of stone steps from the yard's edge down into it, west to east, built up where the benches
    fall away and cut where they stand, running on across the floor until it meets it; the powder store on the floor,
    smooth stone under a slab roof, its barrel holding the last two quarry charges and three torches; the old track across
    the floor; stacks of cut stone; the derrick on the north rim, its mast and its boom out over the pit with a crate
    hanging from a chain; spoil heaps of gravel and cobble on the rim.
  - **The quarry charge** (`story/QuarryChargeBlock`, an item too): set down and lit with a torch, a soul torch, a flint
    and steel or a fire charge, its fuse fizzes three seconds, then it blasts, clearing all rubble within five blocks; the
    blast breaks nothing else but hurts anyone who didn't stand back (an explosion that touches no blocks). Broken unlit,
    it drops itself.
  - **The chain:** his note says the stone came down over the tower door and there are charges in the powder store; down
    the ramp to the quarry floor for one; set against the heap, lit, stood back from, it blasts the door clear; the lens
    from the Fourth's vault lights the lamp; the key, dived for in the strongbox under the red buoy off the rocks his
    logbook names (built as ever, `world/LighthousePiece.strongbox` now shared), opens the vault (the Sixth's lens, his
    chart, the infuser's plan).
- **The Sixth Light, her own** (`world/SixthLightPiece`; the same calls, from Nell Penhallow's logbook: boats from the
  south going past to the Ninth, three of them lashed together, the coast that "didn't sink so much as fall", her going
  with the next boat; and her vault's planter plan, food that sails). Her island keeps the lighthouse island's hill as
  ever (`world/StoryIsland`, its path, ruined cottages, grotto and spring, where her puzzle's figures are scratched), and
  adds her own: her garden, and the hill slipped in two places.
  - **The station:** her tower of brick on a stone foot under a sandstone band, a sandstone gallery, the lamp room roofed
    in copper. Her cottage beside it: warm mud brick on dark oak posts, a red-brown roof, a flower in a box under every
    window; inside, her bed, a shelf, a composter, a lantern, her note on the lectern, and her chest, the beacon, her
    vault and the combination lock over it where every keeper's are.
  - **The garden:** her glasshouse on the yard west of the tower, an oak frame glazed all over, beds of carrots, potatoes,
    beetroots and wheat along its sides watered from a pool; her shed against it, its chest holding her spade (an iron
    shovel), seeds, bone meal and carrots; and three beds stepping down one slope (round from the landing, between the
    second old cottage and the path), walled in stone, watered from their middles, her crops still growing in them, to be
    harvested.
  - **The slips:** one over the grotto's mouth, filling the first six blocks of its passage with earth (dirt, coarse dirt,
    rooted dirt and stones) and heaped outside it, the hillside above torn to earth; one down onto the old cottage where
    the last figure is scratched, heaped over it to its walls' tops, the sign buried in it. Both dig out by hand or,
    quicker, with her spade.
  - **The boats:** on the beach by the landing, beside the path, the three that went past lashed together, wrecked: three
    small hulls side by side, a rope between each, a sea chest of bread, wool, string and dried kelp.
  - **The chain:** her note says the hill slipped over the grotto and the old cottage and where her spade is; the figures
    found (by the spring, dug out of the grotto, dug out of the cottage); the lens from the Fifth's vault lights the lamp;
    the figures set on the lock open the vault (the Seventh's lens, her chart, the planter's plan).
- **The Seventh Light, her own** (`world/SeventhLight`, `world/SeventhLightPiece`; the same calls, from Arlo Finch's
  logbook: "The sea took my hut's lower room last night. I've moved my things up the tower, and I sleep on the gallery
  now, with the lamp at my back"; and his sighting the other lights from his yard). Not a hill: a rock station. Inside
  the lighthouse island's outline (its coves and headlands as ever), a reef a block under the water, pools in it and
  boulders out of it, shallow enough to float a raft over but to be steered through; three smaller stacks standing out
  of it; and in its middle one sheer stack, twenty-odd blocks high, its face ragged with buttresses, clefts and broken
  ledges, banded in stone, tuff, andesite and a pale diorite seam, weathered to moss and cobble at the water. No path,
  ruins, grotto, spring or animals (`StoryIslandPiece.STACK`).
  - **The station:** on the stack's top, his tower of grey andesite with a black band under a red lamp room, and on its
    gallery, where he slept, his bed with the lamp at its back, a lantern and his note on a lectern. His hut beside it:
    squat, of weathered stone brick under a steep slate roof, its chimney, storm shutters open back from its windows, a
    rain cauldron at the door; inside, the furnace, a barrel, his chest, the beacon and his vault, and in the floor a
    hatch to the shaft down through the rock. Round the yard a low cobble wall, open where the ladder comes up.
  - **The way up:** a stone stage at the stack's foot on the landing's side, and a ladder up the cliff from it, the rock
    behind it kept whole to the top.
  - **The lower room:** under the hut at the water, lined in brick with a plank ceiling, the shaft's ladder coming down
    into its corner; the sea has smashed its seaward wall and a cleft out through the east face to the reef, and it's
    flooded two deep, its table broken, its bricks strewn. In its locker, bolted to the back wall, his sighting book:
    every other light's bearing from the yard, by the compass and in degrees.
  - **The chain:** through the reef to the landing and up the ladder; his note on the gallery says the sea took the
    lower room and his sighting book with it; down the hut's shaft (or in from the reef through the smashed wall) to the
    flooded room for the book; the lens from the Sixth's vault lights the lamp; his three vanes in the yard, turned by
    the book onto the lights his logbook names, open the vault (the Eighth's lens, his chart, the warding lantern's
    plan).
- **The Eighth Light, her own** (`world/EighthLight`, `world/EighthLightPiece`; the same calls, from Sefa Moor's
  logbook: Maren asking every station to send what it could spare for the boats, the stores running low, the boats to go
  on past the Ninth). The stations' larder. Inside the lighthouse island's outline, low, broad fields a few blocks over
  the sea, grass and flowers, a sand beach round them; in the middle a steep tor, rock on its flanks, the tower and her
  farmhouse on its top (`StoryIslandPiece.FIELDS`: no path, ruins, grotto or spring, and her own animals in their
  yards).
  - **The station:** her tower, white with two red bands, a granite gallery railed in dark oak, a red cap; her farmhouse
    beside it, oak-framed and white between the frames under a dark roof, with the three empty frames on its walls where
    the Eighth's puzzle has them, her chest (the logbook, with Maren's list), the beacon and her vault. A stone stair
    cut down the tor toward the landing, walled where it stands out of the rock, and a path on over the fields to the
    jetty.
  - **The fields:** her tithe barn, stone-footed and spruce-boarded under a steep dark roof, its great door toward the
    tor; inside, the boats' stores all but gone (empty barrels, a little bread, the last hay), her note on a lectern
    inside the door and a barrel of her tools (shears, an axe). Her sheep's pasture walled in drystone with a gate, four
    white sheep and a trough; her pig pen, mud and a trough and three pigs; her hen house, a little spruce house with a
    fenced run and four hens, and inside it the nest box (eggs and feathers).
  - **The landing:** her jetty out from the beach on posts, mooring posts at its end, kelp growing either side of it in
    the cove; her net shed on the shore beside it, a net hung at its side, and in its barrel the last catch (two cod), a
    rod and string.
  - **The chain:** her note in the barn says what the island gives and where; her logbook in the farmhouse, what Maren
    asked of every station (three of six: white wool, a feather, an egg, a raw porkchop, a raw cod, kelp); the three
    gathered (a sheep shorn, the nest box, a pig felled, the net shed or a line off the jetty, the kelp cut) and hung in
    the farmhouse's frames open the vault (the Ninth's lens, her chart); a wrong one hung leaves it locked and knocks
    back out. The lens from the Seventh's vault lights the lamp.
- **The Ninth Light, her own** (`world/NinthLight`, `world/NinthLightPiece`; the same calls, from Maren Tal's logbook:
  forty-one of them here, the stores not lasting the month, the boats leaving by the old charts, the chain to bring
  anyone else in if somebody lights it again). The muster island: inside the lighthouse island's outline, a broad, low
  meadow a few blocks over the sea, long grass and flowers, a sand beach round it; in the middle a round green hill, a
  path worn up it from the landing (`StoryIslandPiece.CAMP`: no ruins, grotto, spring or animals).
  - **The station:** her tower of dark slate with polished bands under a green copper cap; her hut of deepslate brick
    beside it, her bed, the beacon and her vault; and in the yard west of the tower her pond, its stepping stones and
    the far bank's stone that opens the vault (where the Ninth's puzzle has them).
  - **The camp:** across the hill from the landing, the long hall where they mustered, spruce on a stone footing under a
    dark roof, a long table down it with benches, lanterns, and at its head her chest (the logbook, with the way across
    the pond) beside a cartography table; the storehouse by it, its barrels empty but for a loaf; eight tents in a ring
    round the hill on the meadow, wool over bedrolls, cold fires between them; and the signal mast on the shore she
    signalled the Eighth from, its lamp dark.
  - **The boatyard:** at the landing, three slipways down the beach into the sea, their keel blocks bare, the ribs of
    the hull they never finished on the middle one, timber stacked; the yard's shed on the meadow behind them, open
    toward the slips, her note on a lectern at its front, a crafting table, nails and sticks.
  - **The chain:** her note at the boatyard says they've gone and that her log is in the hall; the log, which of the
    pond's stones hold; across the pond by it (a wrong stone sinks, and whoever stood on it is washed back to the south
    bank) onto the far bank's stone, and the vault opens (her letter, the ninth part); the lens from the Eighth's vault
    lights the last lamp.
- **The puzzles** (`world/Lighthouses.Kind`; John's call: each island its own puzzle, as many as there are islands), one
  to each light, each answer different in each world and hinted at in that light's logbook (the hint, `{clue}`, is worked
  out for the world; the logbooks of the First, Second and Third already speak of their fires, bells and levers):
  - **The First: braziers.** Three braziers to be lit in the order the keeper kept them, each named by its compass way
    from the tower (out of order, they all go out); on the First's own island, each on a plinth (above).
  - **The Second: bells.** Three signal bells, copper, iron and gold, about the island, to be rung in the keeper's evening
    tune (a wrong note starts it over); on her own island, by her door, at the drowned row's end and at the quay's end. A
    bell rung says its own metal wherever it hangs, so a Second built before keeps hers where they stand.
  - **The Third: levers.** Four levers before the tower door, to be set up or down as the keeper left them (on his own
    island, the same).
  - **The Fourth: the signal lamp** (`story/SignalLampBlock`). Bea Lund said goodnight to her sister on a signal lamp on
    its post above the western shore: five flashes, long and short. A touch with an empty hand flashes it short, a touch
    while crouching long; her goodnight sent opens the vault (a wrong flash starts it over). On her own island the post
    stands on the cliff at the western end of her ridge.
  - **The Fifth: the sunken key.** Kasimir Hale's vault key went over the rocks on one side with his toolbox the night of
    the wave: it lies in a chest on the bottom off that shore, about ten blocks down, under a red buoy with a lantern.
    Dived for (the Third's diving mask helps), the Vault Key opens his vault and is used up; it fits no other.
  - **The Sixth: the combination lock** (`story/CombinationLockBlock`). Nell Penhallow scratched the vault's three
    figures on signs about the island, signed with her initials: the first by the spring, the second in the grotto, the
    last in the old cottages. The lock over the vault has three dials, turned on its screen, and a handle to try.
  - **The Seventh: the sighting vanes** (`story/SightingVaneBlock`). Arlo Finch sighted the other lights from the yard
    each night and set three vanes on them; his logbook names which, north vane to south. Each vane turns an eighth of
    the way round at a touch; set within thirty degrees of its light's bearing (worked out with the radar, or from where
    the lights were found), all three open the vault.
  - **The Eighth: the tithe.** Maren asked every station to send what it could spare for the boats; Sefa Moor's logbook
    says what (three of a fleece of white wool, a feather, an egg, a raw porkchop, a raw cod and a strand of kelp: what
    the island's animals and the sea give). Hung in the three item frames on the hut's walls, they open the vault.
  - **The Ninth: the stepping stones** (`story/SteppingStoneBlock`). A pond in the yard west of the tower, every cell a
    stepping stone, but only those on Maren's way hold: her logbook says which stone from the south bank to start on,
    then each step (ahead, left or right), and onto the far bank. Any other stone sinks under the player, who drops into
    the pond and is washed back to the south bank; the stone comes back up three seconds later. The far bank's stone,
    marked, opens the vault.
- **What a puzzle unlocks:** the vault, which holds the lamp lens for the next light, the keeper's chart (a book saying
  roughly where the next light stands, the way and about how far, but not the spot: that's for the radio, so it gives
  the frequency her station's beacon still sends on), and a few supplies (in the first, the paddle wheel's plan and the
  direction finder's; the second, the chart table's; the third, the diving mask's; the fourth, the fish trap's; the
  fifth, the infuser's; the sixth, the planter's; the seventh, the warding lantern's). A lens set in a lamp relights it
  (light 15), and everyone is told "the Nth Light burns again (k of 9)". The ninth vault holds Maren's letter: the
  survivors have gone on to where the beams meet.
- **The radio** (`story/DirectionFinderBlock`, `story/AerialMastBlock`, `story/BrineCellItem`,
  `story/StationBeaconBlock`, `story/Radar`, `client/DirectionFinderScreen`; John's call: the way to each island is
  found by radio, a four-figure code tuned in on a set the player makes, powered by a battery they make, with aerials of
  their own, and a radar-like screen: the islands round the raft as blips all the way round, each marked with how far it
  is in blocks, the one with the tuned beacon glowing brighter and closing on the middle as the raft nears it, the
  player working out which way to steer; our own take, after the radio beacons real lighthouses kept and the direction
  finders ships homed in on them with): when the keepers went, they left their stations' radio beacons sending, each on
  its own four-figure frequency from the world's seed (`Lighthouses.frequency`; the Rise's camp, where Maren keeps a set
  listening, has one too). Each keeper's hut has its beacon, a grey cabinet with a blinking lamp that can't be broken;
  right-clicked, its dial reads the station's frequency. The **direction finder** (its plan in the First Light's vault,
  with the paddle wheel's; also, rarely, in an island's crate) goes on the deck: two plastic, a glass pane, two copper,
  an iron ingot and three scrap. It needs three **aerial masts** (a copper rod on a pole with a crossbar: a copper ingot
  and two sticks make two) within six blocks of it and three up or down, and a **brine cell**: copper and iron in a jar
  of seawater (a copper ingot, two iron nuggets and a bottle or cup of seawater, which is left over), a weak battery
  that runs it ten minutes, its bar showing what's left; spent, it's filled again with seawater and an iron nugget. Its
  screen: on the left the switch, the cell's slot, four dials (a figure of the frequency each, turned up and down), the
  radar's range (250, 500, 1,000 or 2,000 blocks) and a readout (the station and how far off it is); on the right the
  radar: round the raft, turned with it so straight up is the way it points (north marked on the rim), a sweep going
  round every four seconds, rings at a quarter, a half, three quarters and all of the range with their distances, and a
  blip for each island, brightest just after the sweep passes it, marked with its distance (a label left out where it
  would cover another's): the small ones, the lights' and the Rise. The tuned station's blip is brighter, ringed and
  pulsing; past the range it's pinned to the rim, still marked. The server sends the scan (`story/Radar`) every two
  seconds while the screen's open, and at once when it's opened or retuned; the screen draws it round the raft as it is
  that frame. The small islands are worked out as the world places them (the islands' spread, then the structure's own
  random for its spot and size, the drift lane and the lights kept clear, and sea deep enough under it), a few more each
  scan, nearest first, and kept: so it shows islands not yet generated, exactly where they'll be. Switched on, it draws
  a charge a tick and switches itself off when its cell's spent; without three masts it says how many it has; on a
  frequency nobody sends on it gets static, its needle wandering. The keepers' charts give the next station's frequency,
  the bottles' letters the next dark one's, the chart table all those reached and the next, and Maren's letter the
  camp's.
- **The beams** (`client/LampRenderer`): a relit lamp sends a pillar of warm lamp light up into the sky, drawn as a
  beacon's is and widening with distance, so a lit light is seen from as far as the world is drawn. And its turning
  beam: the same light laid on its side, reaching 160 blocks out across the sea at the lamp's height. While the road is
  unfinished it sweeps round, a turn every twenty seconds, each light at its own place in the turn. When all nine burn
  (Maren's letter: "When the last lamp turns, look along the beams. Where they meet is where we've gone"), every beam
  turns on at the same speed until it points at the Rise, and holds, so from any light its beam shows the way to the
  survivors, and the nine beams meet over the Rise. The players' games know which lights burn and where the Rise is from
  the server (`StoryProgress.Road`, sent on joining and whenever a light is relit).
- **The voyage's advancements** (`story/StoryProgress`, `data/adrift/advancement/story/`): a tab of its own, "The Dark
  Lighthouses": the book, a sail put up, an island of a light reached, a keeper's puzzle solved, each light relit in
  turn, and all nine (the road home). A light relit counts for the whole crew, those away included.
- **Messages in bottles** (`story/MessageBottleItem`, letters in `data/adrift/story/bottles.txt`, drafts for John to
  rewrite): one piece of flotsam in fifty is a message in a bottle. Opened, it gives a letter from someone else the
  rising sea caught (a ship's cook, a keeper, a child on the boats to the Ninth) and the bottle; on the letter's back,
  in another hand, is which light is still dark, roughly which way from there, and the frequency her beacon sends on, so
  a crew that's lost its chart still finds the way.
- **The drowned tower** (`story/DrownedTower`, `world/DrownedTowerPiece`; the Fifth Light's log: the institute's old
  deep-sea observatory, "its top just under the surface now. On calm nights its emergency lights still glow down there,
  and the swell rings its warning bells"): the observatory, flooded when the coast fell, 120 blocks west of the Fifth
  Light (from the seed, as the lights are). Round, of old stone, from the seafloor up to three blocks under the surface,
  its broken top ringed with sea lanterns. A floor every nine blocks, and under each a pocket of air three blocks deep:
  a diver goes down floor by floor, through a walled tube in each floor (its walls keep its water out of the pocket
  below; water can't rise, so a pocket open only beneath stays dry) and up into the pocket to breathe. Some rooms hold a
  barrel of cargo. The hall at the bottom has three bells hanging in its pocket, the sealed door of its lower lab, and a
  chest with its last records (`data/adrift/story/drowned.txt`, drafts for John: the readings the institute "noted", the
  morning the coastal block fell off its fault, and the lower lab sealed with the cores and readings on what the ground
  is doing now, which the Ninth should have) and its stores' gold (six ingots: enough for Cooking for Blockheads' oven),
  iron and a golden apple. On calm nights its bells toll for anyone within a hundred blocks. The eel doesn't hunt inside
  its walls. Its lower lab's bulkhead opens with Dr. Varga's pass, in the hall's chest (see the ending, below).
- **The journal goes on** (`story/Journal`, entries in `data/adrift/story/journal.txt`, drafts for John; John's call:
  the story book is the survivor's own thoughts): as the voyage goes on, each of its milestones writes an entry into the
  story book, once: the voyage's advancements (a sail up, a light's island reached, a keeper's puzzle solved, each light
  relit, all nine) and what's found (a wreck's log, the observatory's records, Maren's letter, noticed when they're in
  the inventory). An entry earned while the book isn't on the player waits until it is (`JOURNAL_EARNED`,
  `JOURNAL_WRITTEN`, kept through death); "You write in your journal", and a page turns.
- **The lower lab** (`story/LabBulkheadBlock`): the bulkhead in the drowned tower's hall, sealed, its card reader
  blinking red. Dr. Varga's pass, left in the hall's chest (Teodor: "She always left it there"), opens it: inside, the
  observatory's data (which tunes the resonator) and her account of the readings (`survivors.txt`, "== book
  lab_readings", a draft for John). Once it's open, anyone who has lost the data before the ending finds another copy on
  the lab's backup drive.
- **The Fault Resonator** (`story/FaultResonatorBlock`; John's calls: nine parts, one on each island, make a machine of
  Adrift's own; what's powered runs on a campfire): each keeper's vault holds one part (Baseplate, Ground Spike, Driver
  Coil, Tuning Fork, Pulse Regulator, Capacitor Bank, Hammer Piston, Signal Mast, Firing Key), and the nine in a
  crafting table's grid make it (its recipe learned with the first part). It stands on legs over a campfire like the
  still. Right-clicked with the observatory's data it's tuned; right-clicked empty-handed it says what it still needs:
  the readings, to be on the Rise (with the way there), its fire fed (driftwood through its side), or how far it's
  charged. On the Rise, tuned and burning, it charges in thirty seconds of fire, then two right-clicks fire it. It works
  on a raft at the Rise too. Fired, it shows the epilogue again to whoever right-clicks it.
- **The Rise and the survivors** (`world/RiseStructure`, `world/RisePiece`, `story/Survivors`): where the road ends, the
  next place along it past the Ninth (from the seed, out of the drift lane; islands keep clear of it). A bigger island
  than a light's, its top a camp: trodden paths, a fence with gates north and south, a fire with log benches, two tents,
  a field of wheat, a chest of stores, four signal fires on hay (lit in answer the first time anyone comes within sight
  of the Rise once all nine lights burn, Maren's "We saw the beams cross from here"; and when the resonator fires), and
  the institute's survey marker (a lodestone). Six survivors stand round the fire, mannequins wearing their own skins
  (drawn by `tools/textures.py`), named, who can't be hurt or pushed: Maren Tal, Teodor Ames (the observatory's night
  technician), and the keepers Ida Vell, Oren Sallow, Sefa Moor and Arlo Finch. Right-clicked, each says their next line
  (`data/adrift/story/survivors.txt`, drafts for John): Maren tells what the Rise is and what the resonator needs, and
  has more to say to someone carrying the data or the resonator; after the ending they all say so. Maren's letter (the
  Ninth's vault) gives the way to the Rise and the camp's frequency, as the chart table does once all nine burn.
- **The fleet's lost boats** (`story/Fleet`, `world/DerelictStructure`, `world/DerelictPiece`; the story, further:
  Oren's "There were forty boats the day we left the Ninth. Thirty-six came in"): the four that didn't come in lie
  derelict along the way from the Ninth Light to the Rise, two nearer each (from the seed, never in the drift lane;
  islands keep clear of them). Each is a hull nine blocks long, tapered at its ends so a raft that meets it slides round
  it, swamped at the waterline, its mast snapped with the sail furled on it and a few posts of its rail left, and in the
  water inside a chest with her log (`data/adrift/story/fleet.txt`, drafts for John: the Petrel sprang a plank, the
  Kittiwake lost the line in fog and her rudder to the eel, the Tern took on the Petrel's crew and crossed to the
  Shearwater, the Shearwater lost her mast close to the Rise and her people went on in the dinghies) and stores left for
  whoever comes after; the two nearest the Rise say the way to it from where they lie. A boat's log found gives "One of
  the Four" and its journal entry; Oren tells of the Kittiwake's three rowing in a week late.
- **The epilogue** (`story/Epilogue`, `story/EpilogueScene`, `client/CutsceneScreen`; John's call: made in Minecraft):
  the resonator fired, the ground shakes for five seconds (the camera jolts, the deep rumble), the screen fades to black
  between cinema bars, and meanwhile (from the quake's start, each chunk as the server has it loaded, so it never waits
  for one) the scene is built in the epilogue's own dimension (`adrift:epilogue`, plains, on a clock of its own held in
  the late afternoon): a vast plain the sea drowned (John's call: the panorama a vast valley emerging from the receding
  water and plant life spreading across a vast plain, with no hill closing it in), the Rise above it with the survivors'
  camp. The plain lies just under the sea far out and slopes gently, by less and less, down to a river winding along its
  middle, in low swells, with hollows that keep lakes. It's built far past what the camera sees, about 690 by 350
  blocks, and the dimension beyond is a grass plain level with the sea's top, so no edge of it shows. Everyone watching
  is moved there as a spectator looking through the scene's camera, and sees the survivors and themselves (mannequins
  with their skins) in a row on the Rise; the sea drains away a layer at a time round them as the camera pulls back, the
  far plain emerging first and the shore moving in across it toward the river, leaving its lakes; then the camera pans
  out over the plain toward its horizon while the sun goes over toward evening, and plant life spreads out from the
  Rise, along the river first and on across the whole plain: the old seabed (sand, flats of clay, gravel) greens, with
  grasses and meadows of flowers, lone trees and groves grow, and three villages and a town with a bell tower rise along
  the river with bridges, villagers in the streets. The camera's path (`story/EpilogueCamera`) is one smooth curve
  through its key shots, easing in only at its start and out only at its end; each player's game films it itself every
  frame, by its own clock eased toward the server's, as the camera is set up, so the shot glides however the server or
  the connection is doing (John: "smooth as silk"); the server's copy of the camera only keeps the right chunks loaded.
  The sea drains a slice of a layer a tick and the villages go up a part at a time, so no tick or frame has a burst of
  work. Captions under the picture (`survivors.txt`, "== epilogue"), a title ("The Rise"), a fade, and everyone is back
  where they stood, in their own game mode, given the last advancement and its journal entry. A fired resonator shows it
  again to whoever right-clicks it, and `/adrift epilogue [players]` (operators) shows it anywhere; both are replays,
  which end nothing and award nothing. Each showing is built afresh, further along its dimension; leaving mid-showing
  puts a player back at once, and one who joins in that dimension is sent to the Rise.
- **The ending's advancements**: What the Ground Is Doing (the lower lab), The Last Resort (the resonator made), Where
  the Road Ends (reaching the Rise) and The Rise (the resonator fired), each with its journal entry. When all nine
  lights burn, everyone sees "The road is lit", and the chart table gives the Rise's camp's frequency.
- **Journeys, for trying a stage** (`story/Journey`, John's call: commands to test each stage of the voyage): `/adrift
  journey light <1-9>`, `tower` and `rise` (operators) set the story as at that stage (the lights before it solved and
  lit, `LightsState.setProgress`; their lamps and vaults on their islands follow, as their chunks load or at once if
  loaded: `Lights.sync`; the voyage's advancements, which write the journal), refit the first raft as a crew would have
  it then (everything but the core replaced), give the player that stage's kit in place of what they carried (but the
  story book) and its plans (`PlanItem.teach`), and berth the raft in open sea off the place (as open as the first
  raft's launch: toward where a crew comes from, further or round to either side until there's room; the reach of a
  light's island and 12, the Rise's and 16, 14 off the drowned tower) with its anchor down and its crew aboard. The
  berth's chunk is forced loaded first and the raft moved only once its entities are loaded (moved into a chunk whose
  entities aren't, the game stops keeping track of it and it's lost there), and the crew are held on its deck as at
  joining (`RaftWorld.reboard`): their game says so once the chunk they're in is loaded and the raft's collision parts
  are round it there (taken far off, the raft is known to a game before its deck is, and they fell through it).
- **The logbooks** (`data/adrift/story/lighthouses.txt`, a draft for John to rewrite, like the story book): nine
  keepers' logs: the coast falling, seen from the islands; the sea rising round them; the lights failing one by one as
  the keepers leave for the Ninth, where Maren gathers everyone before they set out for where the road was meant to end.
  `{clue}` in them becomes that island's puzzle hint, and `{next}` the next light's name.

**Known gaps:** the puzzles' progress (braziers lit, bells rung so far) is forgotten when the server restarts, though a
solved puzzle isn't.

## Milestones

1. **The sailing raft prototype.** Built: a raft that's always a ship, its blocks in the hold where machines work, which
   carries everyone on it and steers, with the 3×3 core everyone starts on.
2. **Skeleton:** the packwiz pack around the companion mod. Started: the pack's files and its dressed menus.
3. **Day one:** the ocean world, the starting raft, the hook and flotsam, raft planks. Built: the ocean world and its
   islands, flotsam and the hook, the crafting picker, the story book (a draft).
4. **Staying alive:** water, the still, food, thirst. Built: thirst, salt and fresh water, the still, faster hunger,
   healing from rest, bandages and sleep.
5. **The predator.** Built: the Scarback hunts swimmers and chews edge planks; a hit drives it off. Reinforced planks
   it can't bite. Next: its own sounds.
6. **Islands, reefs and wrecks.**
7. **Sailing for real:** sails and engines that set the top speed, and the hold copying the ocean around the raft
   (water under the floor) for pumps and nets. Built: the anchor, the current, sails, paddle wheels, and storms at sea
   (Storms' wind pushing and rocking the raft, furling its sails, dragging its anchor, its waves cracking planks, its
   storms on the radar).
8. **The story:** notes, logbooks, quests, the ending. Built: the nine lighthouses on their islands, with their logbooks,
   puzzles, vaults, lenses and charts; the observatory's lab; the Rise and its survivors; the Fault Resonator and the
   epilogue; the lamps' turning beams, which point the way to the Rise once all nine burn.
9. **Polish:** art, sounds, music, a title screen.

Each milestone is playable on its own, so the family can try it and steer the next one.

## Everything to decide

1. The story's premise and its ending (decided: the survivors, the data and the Fault Resonator; the epilogue).
2. The predator, and its name.
3. How hard: how punishing dying is.
4. Whether crewmates can revive each other.
5. Names for anything else the boys want to name: the islands, the raft gear, the first note's author.
6. How the sailing raft feels, once the family has tried it.
