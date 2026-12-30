package dev.adrift.world;

import net.minecraft.util.Mth;

/**
 * The shape of a lighthouse's island (John's calls: the nine story islands are big enough to explore, as the small ones
 * met while drifting are not; and they needn't be round, since by the time a player reaches one they can steer round
 * anywhere a raft might stick): an ellipse {@link Lighthouses#A} by {@link Lighthouses#B} blocks across its
 * half-widths, turned its own way for each light, its coast pushed in and out by slow noise into coves and headlands,
 * its height worked out column by column from the island's seed alone, so every chunk that builds a part of it builds
 * the same island.
 *
 * <p>From the shore in: a sand beach level with the water, a rise to a low plateau {@link #PLATEAU} blocks up, and on
 * the plateau rolling hills, and in the middle a hill whose flat top, {@link #SUMMIT} blocks up, carries the lighthouse
 * and the keeper's hut. Out from the shore, a shallow shelf, then a slope down to the seafloor. The coves bite in a
 * fifth of the way at most, so everything set inland (the puzzle's pieces, the ruins, the spring) stays on land; the
 * headlands reach out an eighth at most, so the island's slope keeps clear of the drowned tower west of the Fifth Light
 * (its wall 114 blocks off).
 */
public final class StoryIsland {
    /** The plateau's height above the water, the summit's, the summit's flat top's radius and the middle hill's. */
    public static final int PLATEAU = 8, SUMMIT = 22, SUMMIT_RADIUS = 12, HILL_RADIUS = 26;
    /** On the ellipse's scale: where the beach begins, the plateau's edge, the shelf's end, and the slope's. */
    public static final float BEACH = 0.9F, EDGE = 0.7F, SHELF = 1.12F, SKIRT = 1.6F;
    /** How high the rolling hills rise above the plateau, at most. */
    private static final int ROLL = 13;
    /** How far the coast is pushed in (coves) and out (headlands), as a share of the way out: from -OUT to +IN. */
    private static final float OUT = 0.12F, IN = 0.22F;

    private StoryIsland() {}

    /** The island's turn, from its seed. */
    public static float rotation(long seed) {
        return (float) (Math.floorMod(seed * 0x9E3779B97F4A7C15L >>> 20, 6283L) / 1000.0);
    }

    /**
     * How far out an offset from the middle is on the island's shape: 0 there, 1 at the shoreline. The ellipse's measure,
     * stretched or shrunk by the coast's noise: stretched, the shore comes in (a cove); shrunk, it goes out (a headland).
     */
    public static float distance(long seed, int dx, int dz) {
        float rotation = rotation(seed), cos = Mth.cos(rotation), sin = Mth.sin(rotation);
        float u = (dx * cos + dz * sin) / Lighthouses.A, v = (-dx * sin + dz * cos) / Lighthouses.B;
        double coast = 0.7 * octave(seed ^ 0x6A09E667F3BCC908L, dx / 34.0, dz / 34.0) + 0.3 * octave(seed ^ 0x3C6EF372FE94F82BL, dx / 15.0, dz / 15.0);
        return Mth.sqrt(u * u + v * v) * (float) (1 - OUT + (OUT + IN) * coast);
    }

    /** How far out (in blocks, on its longer half-width) the island's slope can reach at most, its headlands included. */
    public static int reach() {
        return (int) Math.ceil(Lighthouses.A * SKIRT / (1 - OUT)) + 1;
    }

    /**
     * The island's top block at an offset from the middle, the water's top block at {@code water}; below the water off the
     * shore (to {@link #SKIRT}), or {@link Integer#MIN_VALUE} beyond.
     */
    public static int height(long seed, int water, int dx, int dz) {
        float d = distance(seed, dx, dz);
        if (d > SKIRT) return Integer.MIN_VALUE;
        if (d > SHELF) return water - 1 - Math.round((d - SHELF) / (SKIRT - SHELF) * 28);
        if (d > 1) return water - 1;
        if (d > BEACH) return water;
        if (d > EDGE) return water + 1 + Math.round((PLATEAU - 1) * smooth((BEACH - d) / (BEACH - EDGE)));
        // The plateau, its rolling hills, and the middle hill with the summit on top.
        double fromMiddle = Math.sqrt((double) dx * dx + (double) dz * dz);
        double middle = fromMiddle <= SUMMIT_RADIUS ? 1 : smooth((float) (1 - (fromMiddle - SUMMIT_RADIUS) / (HILL_RADIUS - SUMMIT_RADIUS)));
        double ramp = Mth.clamp((EDGE - d) / 0.12F, 0, 1);
        double rolling = Math.max(0, noise(seed, dx, dz) - 0.35) / 0.65 * ROLL * ramp;
        return water + PLATEAU + (int) Math.round(Math.max(middle * (SUMMIT - PLATEAU), rolling));
    }

    /** Whether an offset is on the summit's flat top (where the lighthouse and hut stand, and no tree grows). */
    public static boolean summit(int dx, int dz) {
        return dx * dx + dz * dz <= SUMMIT_RADIUS * SUMMIT_RADIUS;
    }

    private static float smooth(float f) {
        f = Mth.clamp(f, 0, 1);
        return f * f * (3 - 2 * f);
    }

    /** Smooth noise from 0 to 1, two octaves of value noise, the same for the same seed and place. */
    static double noise(long seed, int x, int z) {
        return 0.65 * octave(seed, x / 22.0, z / 22.0) + 0.35 * octave(seed ^ 0x5DEECE66DL, x / 9.0, z / 9.0);
    }

    private static double octave(long seed, double x, double z) {
        int x0 = Mth.floor(x), z0 = Mth.floor(z);
        double fx = x - x0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = lattice(seed, x0, z0), b = lattice(seed, x0 + 1, z0), c = lattice(seed, x0, z0 + 1), d = lattice(seed, x0 + 1, z0 + 1);
        return Mth.lerp(fz, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }

    private static double lattice(long seed, int x, int z) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) / (double) (1L << 53);
    }
}
