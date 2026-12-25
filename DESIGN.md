# Adrift: design

A first draft, for John and the boys to argue over. Everything here can change. Questions that are yours to answer are
marked **Decide:**, and they're all collected at the end.

## The pitch

You wake on four planks lashed together, in the middle of an ocean with no land in sight. Things float past: driftwood,
seaweed, scraps of metal, now and then a barrel. Throw a hook, reel them in, and start building. The raft grows into a
home, the home learns to sail, and the sea turns out to hold islands, reefs, wrecks and a mystery about how you got
here and how to get home.

It plays in co-op from the first minute: one raft, a few castaways, everyone pulling their weight.

**Adrift is its own game.** It's an ocean-survival pack in the same genre as other raft games, but its story, creatures,
places, items and art are all ours. Nothing is copied from any existing game.

## Decide first

Four decisions shape everything else. The first is made; the rest of this document assumes the recommendations for
the others.

### 1. How the raft sails

**Decided (John's call): our own sailing raft, on Minecraft 26.1.2.** Minecraft blocks don't move, and the mods that
turn a build into a moving ship (Valkyrien Skies, Create: Aeronautics) have no official 26.1 release. They also do far
more than a raft needs: any shape, tipping and rolling in every direction, physics, crashes. Adrift's companion mod
moves its own raft instead, which is a much smaller job, and keeps the pack on 26.1.2 with John's Storms mod.

How it works (built: see "The sailing raft" under How it's built):

- **Anchored,** the raft is ordinary blocks: build on it, and chests, the grill and the still work as anywhere.
- **Setting sail** at the helm lifts everything joined to it above the water into one moving object, which draws the
  blocks, carries everyone and everything standing on it, and glides across the water.
- **At the helm,** a player steers: forward and back for speed, left and right to turn. Others walk about the deck,
  fish off the side, or go below.
- **Dropping anchor** puts the blocks back into the world where the raft stopped, turned to the nearest quarter, with
  everything still in the chests.

Turned down, for the record: Minecraft 1.21.1 with Create: Aeronautics and Sable (real physics, but no Storms and an
older Minecraft), voyages (the raft jumps to where it's going after a few minutes at sea, but never moves under you),
and waiting for a 26.1 release of Valkyrien Skies or Create: Aeronautics.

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

**Recommendation:** the Dark Lighthouses. It gives every island a reason to visit, a goal you can see from far off,
and room for the other two as side stories (a drowned tower here, a bottled letter there).

**Decide:** the premise, and the ending: home, a new home, or something stranger.

### 3. The predator

Something in the water that wants your raft. It circles, it bites the raft's edge planks until they break, and it goes
for anyone who swims. A spear drives it off for a while, and later gear keeps it away.

Ideas, all ours: a **long, scarred eel** that coils around the raft; a **barnacle-crusted giant crab** that climbs the
edge at night; a **school of biters** that swarm in a storm. It should be scary but beatable for kids, and it might
have a name the boys pick.

**Decide:** the creature, and its name.

### 4. How hard

Adrift is for the family first. **Recommendation:** gentle by default (thirst and hunger drain slowly, the predator
backs off after a hit, dying puts you back on the raft with your things), with a harder setting for later runs.

**Decide:** how punishing dying is, and whether thirst is in at all.

## The world

- **Ocean, almost everywhere.** A world preset where the sea runs on without end: shallows, deep water, kelp forests,
  reef flats and, rarely, deep trenches. Land is rare and small.
- **Islands:** a few dozen blocks across, spread far apart, in a few kinds: sandy with palms, rocky with seabirds,
  mangrove, and volcanic further out. Islands are where clay, sand, stone, a little ore and fresh fruit come from.
- **Reefs and wrecks:** places to dive. Wrecks hold loot and salvaged plans; reefs hold sea life, coral and pearls.
- **Weather:** calm days, rain (good for catching water), and storms that throw the raft about and bring the predator
  closer. Storms supplies squalls, hurricanes and tsunamis.
- **Currents:** the sea has a drift direction that slowly changes. Flotsam comes with the current, so you always know
  where to throw.

## The first hour

1. **Spawn** on a 2×2 raft with a **hook**, a cup and a note in your pocket (the story's first page).
2. **Hook flotsam:** throw the hook, reel in driftwood, seaweed, scrap and the odd barrel (random supplies: rope, cloth,
   food, a tool, sometimes a salvaged plan).
3. **Grow the raft:** a mallet lashes new raft planks on the water, only next to planks you already have.
4. **Water:** a rain catcher on deck fills in the rain; a **still** turns seawater into fresh water over a fire.
5. **Food:** a fishing line, then a grill. Seaweed and floating coconuts are the first snacks.
6. **The first bite:** the predator shows up and chews an edge plank. A spear made from driftwood and scrap drives it
   off; reinforced planks keep it from biting through.
7. **Nets:** a net on the raft's edge catches flotsam while you're busy.
8. **The first island** comes into view: land, for the first time.

## Surviving

- **Hunger:** vanilla.
- **Thirst** (if in): drinking seawater makes it worse; fresh water comes from rain, the still, coconuts and island
  springs. Its bar sits beside the hunger bar.
- **Sun and cold:** not in the first version. Maybe later: shade on deck, a fire at night.
- **Dying:** you wake on the raft, in your hammock if you've built one.

## The raft

- **Raft planks** float on water and are lashed on with the mallet, next to existing planks. Ordinary Minecraft blocks
  (walls, roofs, stairs, chests, beds) can be built on top.
- **Edge planks** are the predator's target. Reinforced planks (with scrap metal) resist it.
- **Raft gear:** rain catcher, still, grill, nets, planters for crops, a hammock, storage, a chart table, an anchor, a
  sail, later an engine.
- **Size:** up to 256 blocks can set sail at once for now. The bigger the raft, the more there is to guard.

## Exploring

- **Diving:** holding your breath, then a snorkel, then air bottles, then a diving helmet with an air hose from the raft.
- **Islands:** land, gather what the sea doesn't have, and find each island's landmark (a lighthouse, a ruin, a camp).
- **Wrecks:** loot, story notes, salvaged plans. The deeper the wreck, the better.
- **Finding your way:** a compass and a sea chart. The chart fills in as you explore, and story places appear on it
  once a logbook or letter mentions them.

## Getting better gear

Gear comes in tiers, each opening up more of the sea:

| Tier | What it adds |
|---|---|
| Driftwood | The hook, raft planks, a spear, a cup, the rain catcher |
| Rope and scrap | Nets, the still, the grill, reinforced planks, a better hook |
| Metal | A smelter for scrap, metal tools, the anchor, the sail |
| Island goods | Clay, glass and stone: bottles, a kiln, planters, lanterns |
| Mechanisms | Gears and pulleys: an engine, a winch, automatic nets |
| Navigation | The chart table, a spyglass, a signal beacon |
| The deep | Air bottles, the diving helmet, lights for the dark water |
| The end | Whatever the story needs at its end |

**Salvaged plans:** advanced recipes are locked until you find their plans, in barrels, wrecks and island ruins (like
The Eternal Blade's Schematics). Two players who each find half a plan can put it together.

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

**Other mods**, to confirm for 26.1.2: JEI and Jade; FTB Quests, Teams and Library; a cooking mod (Farmer's Delight
or similar); a fishing mod; storage (Sophisticated Backpacks); Storms.

### The sailing raft

Built in `mod/src/main/java/dev/adrift/raft/` (the prototype, milestone 1):

- **The Helm** (`HelmBlock`) faces the way the raft sails. Right-clicking it sets sail (`RaftAssembly.setSail`): it
  finds the water below, then everything joined to the helm face to face above the water's surface, up to 256 blocks.
  It refuses a raft that's aground, too big, or still joined to the land. The blocks, with their block entities' data,
  go into a `RaftEntity`, and come out of the world without dropping anything.
- **The raft entity** (`RaftEntity`) turns about the helm. On the server it steers by its helmsman's keys (or
  `/adrift raft go`), and stops if any block would hit something or its floor would leave the water.
- **Standing on it:** each block (a stack of blocks with the same footprint shares one) is a collision box, a
  `RaftPart`, so the game's own collision lets players walk, bump into walls and stand on the deck. Turned, each box is
  the square around the turned block, close enough for full blocks, fences and walls. Each client carries its own
  player along after everything has ticked, so the player glides with the raft. The server carries dropped items and
  mobs. It lets players pass through the parts and stops counting them as flying (a mixin), since each player's own
  client moves them on the deck.
- **The helmsman** rides the raft, standing a block behind the helm; sneaking lets go.
- **Drawing it** (`client/RaftRenderer`): each block is drawn as a falling block is, turned with the raft, with the
  faces between raft blocks left out.
- **Dropping anchor** (sneak and right-click the helm, or `/adrift raft anchor`) puts the blocks back turned to the
  nearest quarter, restores the chests, and moves everyone aboard with them.

**Known gaps:** chests and other blocks drawn as block entities don't show while sailing (they're back when anchored);
machines don't run while sailing; the raft doesn't bob or rock; nothing yet stops a raft sailing into another one. How
smooth it feels at a real frame rate, especially in multiplayer, needs the family to play it.

**Testing:** `/adrift raft build` makes a small raft where you stand, `sail`, `go <speed> <turn>`, `anchor` and `info`
try it out. `tools/raft_test.sh` runs the whole thing in game: a dedicated server with a flat ocean, and a client whose
test driver (`client/RaftTestDriver`, only with ADRIFT_TEST set) builds a raft, walks the player around its deck while
it sails and turns, steers from the helm, drops anchor, and logs and screenshots each step.

## Milestones

1. **The sailing raft prototype.** Built: a raft that sets sail, carries everyone on it, steers and drops anchor.
2. **Skeleton:** the packwiz pack around the companion mod.
3. **Day one:** the ocean world, the starting raft, the hook and flotsam, raft planks.
4. **Staying alive:** water, the still, food, thirst.
5. **The predator.**
6. **Islands, reefs and wrecks.**
7. **Sailing for real:** sails and engines that set the top speed, the anchor as an item, rafts that rock in a storm.
8. **The story:** notes, logbooks, quests, the ending.
9. **Polish:** art, sounds, music, a title screen.

Each milestone is playable on its own, so the family can try it and steer the next one.

## Everything to decide

1. The story's premise and its ending.
2. The predator, and its name.
3. How hard: dying, and whether thirst is in.
4. Whether crewmates can revive each other.
5. Names for anything else the boys want to name: the islands, the raft gear, the first note's author.
6. How the sailing raft feels, once the family has tried it.
