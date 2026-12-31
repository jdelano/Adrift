package dev.adrift.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;

/**
 * The nine lighthouses of the story (DESIGN, "The story": the Dark Lighthouses), each on an island of its own: where they
 * stand, how each island is laid out, and each island's puzzle (John's call: every island has a puzzle whose answer
 * unlocks what the next needs, as story islands do in raft games).
 *
 * <p>They stand outside the drift lane ({@link Current}), alternately either side of it and further down it, so the
 * first is a short sail from the start and each next one further on: a road of light along the current. Everything here
 * comes from the world's seed, so the lights, the puzzles' answers and the logbooks' clues are the same each time.
 *
 * <p>On each island: a striped tower with a dark lamp at the top, which a lamp lens relights; the keeper's hut, with
 * their logbook (whose words hint at the puzzle) in a chest, and their vault, locked; and the puzzle. Solving it opens
 * the vault, which holds the lens for the next light and the keeper's chart of where it stands. The first island's
 * chest holds its own lens, to start with.
 */
public final class Lighthouses {
    public static final int COUNT = 9;
    public static final String[] NAMES = {"First", "Second", "Third", "Fourth", "Fifth", "Sixth", "Seventh", "Eighth", "Ninth"};
    /** The island every lighthouse stands on (big enough to explore, John's call): its half-widths (see StoryIsland). */
    public static final float A = 60, B = 48;
    /** How far apart the lights are down the lane, and how far out from its middle, at the first and growing. */
    private static final double FIRST_ALONG = 300, STEP_ALONG = 450, FIRST_ACROSS = 650, STEP_ACROSS = 60;

    /** For the in-game test: lighthouses built where it says, in place of where the world puts them. */
    public static final Map<Integer, BlockPos> TEST_AT = new HashMap<>();

    /**
     * The puzzles, one kind to each light in turn (John's call: each island its own puzzle): the First's braziers, the
     * Second's bells, the Third's levers, the Fourth's signal lamp, the Fifth's sunken key, the Sixth's combination lock,
     * the Seventh's sighting vanes, the Eighth's tithe and the Ninth's stepping stones.
     */
    public enum Kind { BRAZIERS, BELLS, LEVERS, SIGNAL, KEY, CODE, VANES, TITHE, STONES }

    private Lighthouses() {}

    /** Where light n's tower stands (its middle, at height 0). */
    public static BlockPos at(long seed, int n) {
        BlockPos test = TEST_AT.get(n);
        if (test != null) return test;
        return place(seed, n);
    }

    /** Where the road's n-th place is: a light's, for n under {@link #COUNT}; past the Ninth, where the road ends (the Rise). */
    public static BlockPos place(long seed, int n) {
        double angle = Current.baseAngle(seed);
        double along = FIRST_ALONG + STEP_ALONG * n;
        double across = (n % 2 == 0 ? 1 : -1) * (FIRST_ACROSS + STEP_ACROSS * n);
        double x = along * Math.cos(angle) - across * Math.sin(angle);
        double z = along * Math.sin(angle) + across * Math.cos(angle);
        return new BlockPos((int) Math.round(x), 0, (int) Math.round(z));
    }

    /** Which light stands within reach of pos (its island and a little more), or -1. */
    public static int near(long seed, BlockPos pos) {
        for (int n = 0; n < COUNT; n++) {
            BlockPos at = at(seed, n);
            double dx = pos.getX() - at.getX(), dz = pos.getZ() - at.getZ();
            if (dx * dx + dz * dz < 80 * 80) return n;
        }
        return -1;
    }

    /** Whether pos is near enough a light that an ordinary island there would crowd it. */
    public static boolean crowds(long seed, int x, int z) {
        for (int n = 0; n < COUNT; n++) {
            BlockPos at = at(seed, n);
            double dx = x - at.getX(), dz = z - at.getZ();
            if (dx * dx + dz * dz < 240 * 240) return true;
        }
        // The fleet's lost boats, out on the open sea.
        if (dev.adrift.story.Fleet.near(seed, new BlockPos(x, 0, z), 90) >= 0) return true;
        // And the Rise, where the road ends, which is bigger.
        BlockPos rise = dev.adrift.story.Survivors.at(seed);
        double dx = x - rise.getX(), dz = z - rise.getZ();
        return dx * dx + dz * dz < 200 * 200;
    }

    public static String name(int n) {
        return "the " + NAMES[n] + " Light";
    }

    /** The way from one point to another as a compass word: north, north-east, ... (north is -z). */
    public static String direction(int dx, int dz) {
        String[] words = {"east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east"};
        double angle = Math.atan2(dz, dx);
        int i = (int) Math.round(angle / (Math.PI / 4));
        return words[(i % 8 + 8) % 8];
    }

    /** The beacon of the Rise's camp (Maren's set) is numbered after the nine lights': {@link #frequency}'s tenth. */
    public static final int RISE = COUNT;

    /**
     * The four-figure frequency a station's radio beacon sends on (John's call: the way to each island is found by radio,
     * a code tuned in on a set the player makes): light n's, or with {@link #RISE} the survivors' camp's. Each world's
     * own, from its seed, all ten different.
     */
    public static int frequency(long seed, int n) {
        java.util.Random random = new java.util.Random(seed ^ 0x5EA5_1C0DE_B33FL);
        java.util.List<Integer> taken = new java.util.ArrayList<>();
        while (taken.size() <= n) {
            int next = 1000 + random.nextInt(9000);
            if (!taken.contains(next)) taken.add(next);
        }
        return taken.get(n);
    }

    /** Which station sends on a frequency: a light's number, {@link #RISE}, or -1 if none does. */
    public static int station(long seed, int frequency) {
        for (int n = 0; n <= RISE; n++) if (frequency(seed, n) == frequency) return n;
        return -1;
    }

    /** Where a station stands: light n's tower, or the Rise. */
    public static BlockPos stationAt(long seed, int n) {
        return n == RISE ? dev.adrift.story.Survivors.at(seed) : at(seed, n);
    }

    /** A station's name: light n's, or the Rise's camp. */
    public static String stationName(int n) {
        return n == RISE ? "the Rise" : name(n);
    }

    /** "about 700 blocks to the north-east": the way from `from` to `to`, roughly, as a chart gives it without the spot. */
    public static String way(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
        long distance = Math.round(Math.sqrt((double) dx * dx + (double) dz * dz) / 100) * 100;
        return "about " + distance + " blocks to the " + direction(dx, dz);
    }

    /** "about 700 blocks to the north-east, near 1234, -567": where `to` is from `from`. */
    public static String bearing(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
        long distance = Math.round(Math.sqrt((double) dx * dx + (double) dz * dz) / 50) * 50;
        return "about " + distance + " blocks to the " + direction(dx, dz) + ", near " + to.getX() + ", " + to.getZ();
    }

    // ---------------------------------------------------------------- the island's layout, from its tower's middle

    /** Light n's island's seed, from the world's: its shape and what's on it (see StoryIsland). */
    public static long islandSeed(long seed, int n) {
        return seed ^ (n + 1) * 0x51ED270B27L;
    }

    /** The floor of the tower, and of the keeper's hut: on the summit of the island's middle hill. */
    public static int towerFloor(int water) {
        return water + StoryIsland.SUMMIT + 1;
    }

    public static int hutFloor(int water) {
        return water + StoryIsland.SUMMIT + 1;
    }

    /** Offsets from the middle: the hut's west-east and north-south spans, its chest, and its vault. */
    public static final int HUT_X0 = 4, HUT_X1 = 8, HUT_Z0 = -2, HUT_Z1 = 2;
    public static final BlockPos CHEST = new BlockPos(7, 0, -1), VAULT = new BlockPos(7, 0, 1);

    /** Where light n's vault is in the world, for the water level its island was built at. */
    public static BlockPos vault(long seed, int n, int water) {
        return at(seed, n).offset(VAULT.getX(), hutFloor(water), VAULT.getZ());
    }

    public static Kind kind(int n) {
        return Kind.values()[n % Kind.values().length];
    }

    /** The Fourth's signal lamp, on its post above the western shore. */
    public static final int SIGNAL_X = (int) (-A * 0.55), SIGNAL_Z = (int) (B * 0.15);
    /** The Sixth's combination lock: over the vault. */
    public static final BlockPos LOCK = new BlockPos(7, 1, 1);
    /** The Seventh's sighting vanes, in the yard west of the tower, north to south. */
    public static final int[][] VANES = {{-8, -7}, {-10, 0}, {-8, 7}};
    /** The Eighth's three frames in the hut, on its walls (at the floor's height plus one), and the way each faces. */
    public static final int[][] FRAMES = {{5, -1}, {6, -1}, {6, 1}};
    /** The Ninth's pond in the yard: its stepping stones' columns west to east and rows north to south. */
    public static final int POND_X0 = -10, POND_X1 = -6, POND_Z0 = -3, POND_Z1 = 3;
    /** What the Eighth's tithe can ask for: what the island's animals and the sea give. */
    public static final String[] TITHE = {"minecraft:white_wool", "minecraft:feather", "minecraft:egg", "minecraft:porkchop", "minecraft:cod", "minecraft:kelp"};
    private static final String[] TITHE_WORDS = {"a fleece of white wool", "a feather", "an egg", "a raw porkchop", "a raw cod", "a strand of kelp"};
    /** The eight compass ways, from north round to the east (a bearing of 45 degrees times the way). */
    public static final String[] EIGHT = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
    private static final String[] ORDINALS = {"first", "second", "third", "fourth", "fifth"};

    /** The bearing from one place to another, in degrees: 0 north, clockwise. */
    public static double bearingOf(BlockPos from, BlockPos to) {
        return Math.floorMod(Math.round(Math.toDegrees(Math.atan2(to.getX() - from.getX(), -(to.getZ() - from.getZ())))), 360);
    }

    /** One of light n's puzzle's pieces: where it stands (an offset from the middle), and what it is (see Puzzle). */
    public record Piece(int dx, int dz, int value) {}

    /** Where a lighthouse island's bells hang, but on an island of the light's own (the Second's: {@link SecondLight#bells}). */
    public static final int[][] BELL_POSTS = {{(int) (-A * 0.45), 0}, {0, (int) (-B * 0.45)}, {(int) (A * 0.3), (int) (B * 0.42)}};

    /**
     * Light n's puzzle: its pieces, and its answer. For braziers and bells, the pieces' values in order; for levers, each
     * one's setting; for the signal lamp, its flashes (1 long, 0 short); for the sunken key, none (its one piece is the
     * strongbox, its value the way it lies); for the lock, its three figures (its pieces the three scratched figures and
     * the lock); for the vanes, the bearing each must point (its pieces' values the lights they sight); for the tithe, what
     * the frames must hold ({@link #TITHE}, sorted); for the stones, none (its pieces the stones that hold, in order, the
     * last the far bank's).
     */
    public record Puzzle(Kind kind, List<Piece> pieces, List<Integer> answer, String clue) {}

    private static final String[] COMPASS = {"north", "north-west", "west", "south-west", "south"};
    private static final int[][] COMPASS_STEPS = {{0, -1}, {-1, -1}, {-1, 0}, {-1, 1}, {0, 1}};
    public static final String[] METALS = {"copper", "iron", "gold"};

    /** A compass way's name, as the braziers' clue gives it (0 north, then round by the west to 4, south). */
    public static String compass(int way) {
        return COMPASS[way];
    }

    public static Puzzle puzzle(long seed, int n) {
        Random random = new Random(seed ^ (n + 1) * 0x9E3779B97F4A7C15L);
        Kind kind = kind(n);
        List<Piece> pieces = new ArrayList<>();
        List<Integer> answer = new ArrayList<>();
        String clue;
        switch (kind) {
            case BRAZIERS -> {
                // Three braziers on the island's west half (the hut's on the east), each named by its compass way from
                // the tower; to be lit in the order the keeper kept them.
                List<Integer> ways = new ArrayList<>(List.of(0, 1, 2, 3, 4));
                java.util.Collections.shuffle(ways, random);
                for (int i = 0; i < 3; i++) {
                    int way = ways.get(i);
                    double length = Math.hypot(COMPASS_STEPS[way][0], COMPASS_STEPS[way][1]);
                    pieces.add(new Piece((int) Math.round(COMPASS_STEPS[way][0] / length * A * 0.6), (int) Math.round(COMPASS_STEPS[way][1] / length * B * 0.6), way));
                }
                List<Integer> order = new ArrayList<>(pieces.stream().map(Piece::value).toList());
                java.util.Collections.shuffle(order, random);
                answer.addAll(order);
                clue = "Light the three fires in the order I kept them: first the " + COMPASS[order.get(0)] + " fire, then the "
                        + COMPASS[order.get(1)] + ", and last the " + COMPASS[order.get(2)] + ". Out of order, they all go out.";
            }
            case BELLS -> {
                // Three bells on posts about the island, copper, iron and gold, to be rung in the evening's tune: found
                // by exploring it.
                List<Integer> metals = new ArrayList<>(List.of(0, 1, 2));
                java.util.Collections.shuffle(metals, random);
                // The Second's own island hangs them by Ida's door, at the drowned row's end and at the quay's end.
                int[][] posts = n == 1 ? SecondLight.bells(islandSeed(seed, n)) : BELL_POSTS;
                for (int i = 0; i < 3; i++) pieces.add(new Piece(posts[i][0], posts[i][1], metals.get(i)));
                List<Integer> tune = new ArrayList<>(List.of(0, 1, 2));
                java.util.Collections.shuffle(tune, random);
                answer.addAll(tune);
                clue = "Every evening I rang the bells, always the same tune: " + METALS[tune.get(0)] + ", then " + METALS[tune.get(1)]
                        + ", then " + METALS[tune.get(2)] + ". A wrong note, and you begin again.";
            }
            case SIGNAL, KEY, CODE, VANES, TITHE, STONES -> clue = later(seed, n, kind, random, pieces, answer);
            default -> {
                // Four levers in a row before the tower door, west to east, to be set as the keeper left them.
                int pattern;
                do pattern = random.nextInt(16); while (pattern == 0 || pattern == 15);
                StringBuilder words = new StringBuilder();
                for (int i = 0; i < 4; i++) {
                    boolean up = (pattern >> i & 1) == 1;
                    pieces.add(new Piece(-1 + i, 4, i));
                    answer.add(up ? 1 : 0);
                    words.append(i == 0 ? "" : i == 3 ? ", and " : ", ").append(up ? "up" : "down");
                }
                clue = "Before the door stand four levers. Facing the tower, from left to right, I left them " + words + ".";
            }
        }
        return new Puzzle(kind, pieces, answer, clue);
    }

    /** The puzzles of the Fourth to the Ninth (see {@link Kind}). */
    private static String later(long seed, int n, Kind kind, Random random, List<Piece> pieces, List<Integer> answer) {
        switch (kind) {
            case SIGNAL -> {
                // Bea's goodnight to her sister: five flashes, long and short, on the lamp above the western shore.
                do {
                    answer.clear();
                    for (int i = 0; i < 5; i++) answer.add(random.nextInt(2));
                } while (answer.stream().distinct().count() < 2);
                // The Fourth's own island has her lamp on the cliff at the western end of her ridge.
                int[] post = n == 3 ? FourthLight.signal(islandSeed(seed, n)) : new int[] {SIGNAL_X, SIGNAL_Z};
                pieces.add(new Piece(post[0], post[1], 0));
                StringBuilder words = new StringBuilder();
                for (int i = 0; i < answer.size(); i++) words.append(i == 0 ? "" : i == answer.size() - 1 ? " and " : ", ").append(answer.get(i) == 1 ? "long" : "short");
                return "My sister and I said goodnight on the signal lamp on its post above the western shore, always the same: " + words
                        + ". A touch with an empty hand makes a short flash, a touch while crouching a long one. Send it, and my vault will open.";
            }
            case KEY -> {
                // The vault's key, in the keeper's toolbox on the bottom off one shore, under a buoy.
                int way = random.nextInt(8);
                double b = Math.toRadians(way * 45);
                long island = islandSeed(seed, n);
                int dx = 0, dz = 0;
                for (double out = A * 0.8; out < A * 2; out += 1) {
                    dx = (int) Math.round(Math.sin(b) * out);
                    dz = (int) Math.round(-Math.cos(b) * out);
                    if (StoryIsland.distance(island, dx, dz) >= 1.3F) break;
                }
                pieces.add(new Piece(dx, dz, way));
                return "The night of the wave my vault's key went over the " + EIGHT[way] + " rocks with my toolbox. It's lying on the bottom out there,"
                        + " in the box, under the red buoy I put out to mark it. Without it, the vault won't open.";
            }
            case CODE -> {
                // The vault's number, a figure scratched by the spring, one in the grotto and one in the old cottages.
                for (int i = 0; i < 3; i++) answer.add(random.nextInt(10));
                var layout = StoryIslandPiece.layout(islandSeed(seed, n));
                int[] spring = layout.springAt(), grotto = layout.grottoChamber(), cottage = layout.cottageAt();
                pieces.add(new Piece(spring[0] + 3, spring[1], 0));
                pieces.add(new Piece(grotto[0] - 1, grotto[1] - 1, 1));
                pieces.add(new Piece(cottage[0] + 1, cottage[1], 2));
                pieces.add(new Piece(LOCK.getX(), LOCK.getZ(), 3));
                return "I can never keep the vault's number in my head, so I scratched each figure where I'd see it: the first by the spring, the second"
                        + " down in the grotto under the hill, the last in the old cottages. Set them on the lock over the vault.";
            }
            case VANES -> {
                // Three vanes in the yard, each to be set on a light the keeper names (lights before this one, lit by now).
                List<Integer> lights = new ArrayList<>();
                for (int i = 0; i < n; i++) lights.add(i);
                java.util.Collections.shuffle(lights, random);
                StringBuilder names = new StringBuilder();
                for (int i = 0; i < 3; i++) {
                    int light = lights.get(i);
                    pieces.add(new Piece(VANES[i][0], VANES[i][1], light));
                    answer.add((int) bearingOf(at(seed, n), at(seed, light)));
                    names.append(i == 0 ? "" : i == 2 ? " and " : ", ").append(name(light));
                }
                return "Each night I sighted the other lights from the yard and set my vanes on them. From the north vane to the south one, they sighted "
                        + names + ". Set them on those lights again, and the vault will know you.";
            }
            case TITHE -> {
                // What Maren asked each station to send for the boats: three of what the island and the sea give.
                List<Integer> kinds = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
                java.util.Collections.shuffle(kinds, random);
                List<Integer> asked = new ArrayList<>(kinds.subList(0, 3));
                for (int i = 0; i < 3; i++) pieces.add(new Piece(FRAMES[i][0], FRAMES[i][1], i));
                String words = TITHE_WORDS[asked.get(0)] + ", " + TITHE_WORDS[asked.get(1)] + " and " + TITHE_WORDS[asked.get(2)];
                asked.sort(null);
                answer.addAll(asked);
                return "Maren asked every station to send what it could spare for the boats: " + words
                        + ". Hang them in the three frames in my hut, and the vault will open for one of us.";
            }
            default -> {
                // A way across the pond in the yard on the stepping stones that hold: north from the south bank, now and then
                // a step to one side (never back), and onto the far bank.
                int columns = POND_X1 - POND_X0 + 1, row = POND_Z1, col = random.nextInt(columns), side = 0, run = 0;
                int start = col;
                StringBuilder steps = new StringBuilder();
                pieces.add(new Piece(POND_X0 + col, row, 0));
                while (row > POND_Z0) {
                    List<Integer> ways = new ArrayList<>();
                    if (run < 2) {
                        if (col > 0 && side != 1) ways.add(-1);
                        if (col < columns - 1 && side != -1) ways.add(1);
                    }
                    int step = !ways.isEmpty() && random.nextFloat() < 0.45F ? ways.get(random.nextInt(ways.size())) : 0;
                    if (step == 0) {
                        row--;
                        run = 0;
                        side = 0;
                    } else {
                        col += step;
                        run++;
                        side = step;
                    }
                    steps.append(steps.isEmpty() ? "" : ", ").append(step == 0 ? "ahead" : step < 0 ? "left" : "right");
                    pieces.add(new Piece(POND_X0 + col, row, pieces.size()));
                }
                pieces.add(new Piece(POND_X0 + col, POND_Z0 - 1, pieces.size()));
                return "Only some of the stepping stones across the pond in my yard will hold you; the rest sink. From the south bank, facing across"
                        + " with the tower on your right, step onto the " + ORDINALS[start] + " stone from the left, then " + steps
                        + ", and ahead onto the far bank. Cross it, and the vault will open.";
            }
        }
    }
}
