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

Four decisions shape everything else. The rest of this document assumes the recommendation, and says where an answer
changes things.

### 1. Does the raft really sail? (and so, which Minecraft version)

Minecraft blocks don't move. A raft that sails needs a mod that turns a built structure into a moving vessel, and none
of those has an official release for Minecraft 26.1 yet (the version The Eternal Blade uses).

| Option | How sailing works | For | Against |
|---|---|---|---|
| **A. Minecraft 1.21.1, with Create: Aeronautics and Sable** | The raft is a real physics vessel: assemble it at a helm, raise a sail or start a propeller, and it moves, with everyone and everything on board. A buoyancy add-on (Aero Ship Buoyancy or Sable: Floaters) makes a hull float on water. | Real sailing, the heart of the game. Official, maintained mods. 1.21.1 has the most mods of any recent version. | Older than 26.1, so John's Storms mod (26.1.2) can't come along. Create is a big, complicated mod to build around. Buoyancy comes from add-ons, not Sable itself, so it needs testing. |
| **B. Minecraft 26.1.2, with voyages** | The raft stays put while you live on it. To travel, you plot a course at the chart table and set sail: a voyage takes a few minutes, with storms, attacks and flotsam on the way, and the companion mod moves the whole raft, everyone aboard, to where it arrives. | Same version and tools as The Eternal Blade. Storms brings squalls, hurricanes and tsunamis at sea. Everything is under our control. | The raft never moves under you while you steer, which is what most people picture. Moving a big raft in one go has to be built carefully. |
| **C. Wait** | As A, but on 26.1, once Valkyrien Skies or Create: Aeronautics has a 26.1 release. Unofficial 26.1 ports of both are in progress. | Real sailing and Storms. | Nobody knows when, or whether, they'll be released. |

**Recommendation:** test before choosing. The first build step is a throwaway 1.21.1 world with Create: Aeronautics,
Sable and a buoyancy add-on: build a plank raft, assemble it, and see whether it floats and sails well enough for kids
to enjoy. If it does, Adrift is 1.21.1 (option A). If it's fiddly or breaks, Adrift is 26.1.2 with voyages (option B),
and we keep an eye out for option C.

**Decide:** whether real sailing is worth leaving Storms and 26.1 behind, if the test goes well.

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
  closer. With option B, Storms supplies squalls, hurricanes and tsunamis.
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
- **Size:** the raft can grow as large as players like, but the bigger it is, the more there is to guard (and with
  option B, the longer a voyage takes to move it).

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
chart, story items, and (with option B) voyages.

**Other mods**, to confirm once the version is chosen: JEI and Jade; FTB Quests, Teams and Library; a cooking mod
(Farmer's Delight or similar); a fishing mod; storage (Sophisticated Backpacks); Create: Aeronautics, Sable and a
buoyancy add-on (option A) or Storms (option B).

## Milestones

1. **The sailing test** (decision 1), then the version.
2. **Skeleton:** the packwiz pack and an empty companion mod that builds.
3. **Day one:** the ocean world, the starting raft, the hook and flotsam, raft planks.
4. **Staying alive:** water, the still, food, thirst.
5. **The predator.**
6. **Islands, reefs and wrecks.**
7. **Sailing** (option A) or voyages (option B).
8. **The story:** notes, logbooks, quests, the ending.
9. **Polish:** art, sounds, music, a title screen.

Each milestone is playable on its own, so the family can try it and steer the next one.

## Everything to decide

1. Real sailing on 1.21.1, or voyages on 26.1.2 with Storms (after the sailing test).
2. The story's premise and its ending.
3. The predator, and its name.
4. How hard: dying, and whether thirst is in.
5. Whether crewmates can revive each other.
6. Names for anything else the boys want to name: the islands, the raft gear, the first note's author.
