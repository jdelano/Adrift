package dev.adrift.world;

import net.minecraft.util.Mth;

/**
 * The Third Light's island, her own (John's calls: no two lighthouse islands alike, each from its keeper's logbook; Oren
 * Sallow's: "The seabed's still settling, and the low islands go down with it, one tide at a time", and the fog that
 * smells of struck matches). A lighthouse island's outline ({@link StoryIsland#distance}), split across by a rift the sea
 * runs through, deep: north of it the high moor, cliffs all round, the summit's flat top the yard as ever; south of it the
 * half that slumped when the seabed settled, lower by a third, its landing on the south shore. The supply ship Tern lies
 * wrecked on the reef off the north half's east side. Laid out here, built by {@link ThirdLightPiece}.
 */
public final class ThirdLight {
    /** The rift's middle, south of the tower, and its half-width (give or take a block where its sides are ragged). */
    public static final int RIFT_Z = 20, RIFT_HALF = 3;
    /** How deep the rift runs: the sea's floor in it, blocks under the water's top. */
    public static final int RIFT_DEPTH = 7;
    /** The Tern's keel, blocks under the water's top: shallow enough to dive to without a mask. */
    public static final int TERN_KEEL = 7;

    private ThirdLight() {}

    /** The rift's middle at a column east or west: it wanders a little, but crosses the tower's line at {@link #RIFT_Z}. */
    public static double riftMiddle(int dx) {
        return RIFT_Z + 2.5 * Math.sin(dx / 14.0);
    }

    /** The rift's half-width at a column, its sides ragged. */
    public static double riftHalf(long seed, int dx) {
        return RIFT_HALF + (StoryIsland.noise(seed ^ 0x7F4A7C159E3779B9L, dx, 0) - 0.5) * 2.4;
    }

    /** Whether an offset is in the rift. */
    public static boolean rift(long seed, int dx, int dz) {
        return Math.abs(dz - riftMiddle(dx)) <= riftHalf(seed, dx);
    }

    /**
     * The island's top block at an offset from the middle, the water's top block at {@code water}: under the water in the
     * rift and off the shore, or {@link Integer#MIN_VALUE} beyond its slope (as {@link StoryIsland#height}).
     */
    public static int height(long seed, int water, int dx, int dz) {
        float d = StoryIsland.distance(seed, dx, dz);
        if (d > StoryIsland.SKIRT) return Integer.MIN_VALUE;
        if (d > StoryIsland.SHELF) return water - 1 - Math.round((d - StoryIsland.SHELF) / (StoryIsland.SKIRT - StoryIsland.SHELF) * 28);
        if (d > 1) return water - 1;
        double r = Math.sqrt((double) dx * dx + (double) dz * dz);
        if (r <= StoryIsland.SUMMIT_RADIUS) return water + StoryIsland.SUMMIT;
        if (rift(seed, dx, dz)) return water - RIFT_DEPTH + (int) Math.round((StoryIsland.noise(seed, dx, dz) - 0.5) * 2);
        float rim = smooth((1 - d) / 0.1F);
        float inner = smooth((0.9F - d) / 0.6F);
        double crag = (StoryIsland.noise(seed, dx, dz) - 0.5) * 6 * rim * (1 - 0.5 * inner);
        double moor = (StoryIsland.noise(seed ^ 0x2545F4914F6CDD1DL, dx, dz) - 0.5) * 3 * inner;
        double ground;
        if (dz < riftMiddle(dx)) {
            // The high moor, rising to the summit's hill.
            double middle = smooth((float) (1 - (r - StoryIsland.SUMMIT_RADIUS) / (StoryIsland.HILL_RADIUS - StoryIsland.SUMMIT_RADIUS)));
            ground = Math.max(water + 1 + rim * 11 + inner * 6 + crag + moor, water + middle * StoryIsland.SUMMIT);
        } else {
            // The half that slumped: lower, its cliffs lower.
            ground = water + 1 + rim * 5 + inner * 5 + crag * 0.7 + moor;
        }
        return (int) Math.round(Math.min(ground, water + StoryIsland.SUMMIT));
    }

    /** The rift's sides on the tower's line: the last row of the north half and the first of the south half. */
    public static int[] riftEdges(long seed) {
        int north = RIFT_Z, south = RIFT_Z;
        while (rift(seed, 0, north)) north--;
        while (rift(seed, 0, south)) south++;
        return new int[] {north, south};
    }

    /** The south shore on the tower's line: the first row out past the land. */
    public static int southShore(long seed) {
        for (int z = RIFT_Z + 6; z < 120; z++) {
            if (StoryIsland.distance(seed, 0, z) >= 1) return z;
        }
        return 60;
    }

    /** Oren's fog bell, on its buoy off the landing (an offset from the middle). */
    public static int[] buoy(long seed) {
        return new int[] {3, southShore(seed) + 8};
    }

    /**
     * The Tern, wrecked on the reef off the north half's east side: her middle (an offset) and whether she lies along x,
     * found where the seabed falls past her keel.
     */
    public static int[] tern(long seed, int water) {
        double angle = -0.45;
        for (double out = 40; out < 110; out += 1) {
            int dx = (int) Math.round(Math.cos(angle) * out), dz = (int) Math.round(Math.sin(angle) * out);
            int ground = height(seed, water, dx, dz);
            if (ground != Integer.MIN_VALUE && ground <= water - TERN_KEEL - 2) {
                return new int[] {dx + 3, dz - 1, 0};
            }
        }
        return new int[] {80, -36, 0};
    }

    static float smooth(float f) {
        f = Mth.clamp(f, 0, 1);
        return f * f * (3 - 2 * f);
    }
}
