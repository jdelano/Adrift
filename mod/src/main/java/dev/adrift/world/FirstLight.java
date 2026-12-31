package dev.adrift.world;

import net.minecraft.util.Mth;

/**
 * The First Light's island, its own (John's call: no two lighthouse islands alike; Tomas Reed's logbook: "They built the
 * stations on the old rock", and the wave "took the jetty and the boathouse"): a tall rock rather than a green hill.
 * Its outline is a lighthouse island's ({@link StoryIsland#distance}), but its shore rises in cliffs to a rocky top,
 * with the summit's flat top as ever, and on its east side a cove: the shore drawn in to {@link #COVE_SHORE} blocks out,
 * a beach and a landing flat at the water, and a gully climbing from the landing to the summit, gently enough for steps.
 * The cove is where the jetty and the boathouse were ({@link FirstLightPiece}).
 */
public final class FirstLight {
    /** The cove's half-width (radians), and its shore's distance from the middle along its axis, in blocks. */
    public static final double COVE_HALF = 0.5;
    public static final int COVE_SHORE = 44;
    /** On the cove's axis, as shares of {@link #COVE_SHORE}: where the landing flat begins, and the beach. */
    public static final float LANDING = 0.78F, BEACH = 0.95F;

    private FirstLight() {}

    /** The cove's axis: east, give or take ten degrees, from the island's seed (radians, as {@code atan2(dz, dx)}). */
    public static double coveAngle(long seed) {
        long h = seed * 0x9E3779B97F4A7C15L;
        h ^= h >>> 29;
        return Math.toRadians(((h >>> 40) / (double) (1L << 24) - 0.5) * 20);
    }

    /** How much of the cove there is at an offset: 1 on its axis, falling to 0 at its sides and beyond. */
    public static float cove(long seed, int dx, int dz) {
        if (dx == 0 && dz == 0) return 0;
        double off = Math.atan2(dz, dx) - coveAngle(seed);
        off = Math.atan2(Math.sin(off), Math.cos(off));
        return smooth((float) (1 - Math.abs(off) / COVE_HALF));
    }

    /** How far out an offset is on the island's shape (0 at the middle, 1 at the shore), the cove drawn in. */
    public static float distance(long seed, int dx, int dz) {
        float d = StoryIsland.distance(seed, dx, dz);
        float s = cove(seed, dx, dz);
        return s <= 0 ? d : Mth.lerp(s, d, (float) Math.sqrt((double) dx * dx + (double) dz * dz) / COVE_SHORE);
    }

    /** How far inland an offset is, 0 near the shore to 1 well up the rock (where grass takes hold). */
    public static float inland(long seed, int dx, int dz) {
        return smooth((0.9F - distance(seed, dx, dz)) / 0.6F);
    }

    /**
     * The island's top block at an offset from the middle, the water's top block at {@code water}; below the water off the
     * shore, or {@link Integer#MIN_VALUE} beyond its slope (as {@link StoryIsland#height}).
     */
    public static int height(long seed, int water, int dx, int dz) {
        float d = distance(seed, dx, dz);
        if (d > StoryIsland.SKIRT) return Integer.MIN_VALUE;
        if (d > StoryIsland.SHELF) return water - 1 - Math.round((d - StoryIsland.SHELF) / (StoryIsland.SKIRT - StoryIsland.SHELF) * 28);
        if (d > 1) return water - 1;
        double r = Math.sqrt((double) dx * dx + (double) dz * dz);
        if (r <= StoryIsland.SUMMIT_RADIUS) return water + StoryIsland.SUMMIT;
        // The rock: cliffs up from the water, craggy, rising inland to the middle hill and the summit.
        float rim = smooth((1 - d) / 0.1F);
        float inner = smooth((0.9F - d) / 0.6F);
        double crag = (StoryIsland.noise(seed, dx, dz) - 0.5) * 12 * rim * (1 - 0.5 * inner);
        double middle = smooth((float) (1 - (r - StoryIsland.SUMMIT_RADIUS) / (StoryIsland.HILL_RADIUS - StoryIsland.SUMMIT_RADIUS)));
        double rock = Math.max(water + 1 + rim * 13 + inner * 5 + crag, water + middle * StoryIsland.SUMMIT);
        float s = cove(seed, dx, dz);
        if (s <= 0) return (int) Math.round(Math.min(rock, water + StoryIsland.SUMMIT));
        // The cove: a beach at the water, a landing flat, and the gully up to the summit.
        double coveTop;
        if (d > BEACH) coveTop = water;
        else if (d > LANDING) coveTop = water + 1;
        else coveTop = water + 2 + (StoryIsland.SUMMIT - 2) * Mth.clamp((LANDING * COVE_SHORE - r) / (LANDING * COVE_SHORE - StoryIsland.SUMMIT_RADIUS), 0, 1);
        return (int) Math.round(Math.min(Mth.lerp(s, rock, coveTop), water + StoryIsland.SUMMIT));
    }

    /** A point on the cove's axis, r blocks out from the middle: its offset. */
    public static int[] onAxis(long seed, double r) {
        double angle = coveAngle(seed);
        return new int[] {(int) Math.round(Math.cos(angle) * r), (int) Math.round(Math.sin(angle) * r)};
    }

    private static float smooth(float f) {
        f = Mth.clamp(f, 0, 1);
        return f * f * (3 - 2 * f);
    }
}
