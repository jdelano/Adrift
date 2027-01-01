package dev.adrift.world;

/**
 * The Ninth Light's island, her own (John's calls: no two lighthouse islands alike, each from its keeper's logbook; Maren
 * Tal's: forty-one of them gathered here, the stores running out, the boats leaving by the old charts). The muster island:
 * inside a lighthouse island's outline ({@link StoryIsland#distance}) a broad, low meadow a few blocks over the sea, where
 * the camp stood, a sand beach round it; in the middle a round green hill, the tower, her hut and her pond on its top.
 * Laid out here, built by {@link NinthLightPiece}.
 */
public final class NinthLight {
    /** The meadow's height over the water, and where the meadow ends and the shore's fall to the beach begins. */
    public static final int MEADOW = 4;
    public static final float MEADOW_EDGE = 0.8F;

    private NinthLight() {}

    /** The landing's bearing from the tower (radians, as atan2(dz, dx)), anywhere round. */
    public static double landingAngle(long seed) {
        long h = seed * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 40) / (double) (1L << 24) * Math.PI * 2;
    }

    /**
     * The island's top block at an offset from the middle, the water's top block at {@code water}: the hill, the meadow
     * round it, the shore falling to the beach, the shelf beyond (as {@link StoryIsland#height}).
     */
    public static int height(long seed, int water, int dx, int dz) {
        float d = StoryIsland.distance(seed, dx, dz);
        if (d > StoryIsland.SKIRT) return Integer.MIN_VALUE;
        if (d > StoryIsland.SHELF) return water - 1 - Math.round((d - StoryIsland.SHELF) / (StoryIsland.SKIRT - StoryIsland.SHELF) * 28);
        if (d > 1) return water - 1;
        if (d > StoryIsland.BEACH) return water;
        int meadow = water + MEADOW;
        if (d > MEADOW_EDGE) meadow = water + 1 + Math.round((MEADOW - 1) * smooth((StoryIsland.BEACH - d) / (StoryIsland.BEACH - MEADOW_EDGE)));
        double r = Math.sqrt((double) dx * dx + (double) dz * dz);
        if (r <= StoryIsland.SUMMIT_RADIUS) return water + StoryIsland.SUMMIT;
        double hill = smooth((float) (1 - (r - StoryIsland.SUMMIT_RADIUS) / (StoryIsland.HILL_RADIUS + 4 - StoryIsland.SUMMIT_RADIUS)));
        return Math.max(meadow, water + MEADOW + (int) Math.round(hill * (StoryIsland.SUMMIT - MEADOW)));
    }

    private static float smooth(float f) {
        f = Math.max(0, Math.min(1, f));
        return f * f * (3 - 2 * f);
    }
}
