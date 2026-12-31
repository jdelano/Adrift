package dev.adrift.world;

import net.minecraft.util.Mth;

/**
 * The Fourth Light's island, her own (John's calls: no two lighthouse islands alike, each from its keeper's logbook; Bea
 * Lund's, who signalled goodnight across the water to her sister every night, and whose light, the Fifth's keeper saw,
 * "went out ... slowly, like a battery dying"). A lighthouse island's outline ({@link StoryIsland#distance}), raised along
 * its length into a long, windswept ridge: steep grass sides, a crest running from end to end, falling at each end to low
 * chalk cliffs, the summit's flat top the yard as ever in the middle of the crest. Along the crest from the tower stands her
 * wind charger on its mast; at the western end, her signal lamp on its post above the cliff. Laid out here, built by
 * {@link FourthLightPiece}.
 */
public final class FourthLight {
    /** How far along the crest from the tower the wind charger's mast stands. */
    public static final int CHARGER_OUT = 27;

    private FourthLight() {}

    /** The ridge's axis (the island's long axis): its direction, as (x, z) per block along it. */
    public static double[] axis(long seed) {
        float rotation = StoryIsland.rotation(seed);
        return new double[] {Mth.cos(rotation), Mth.sin(rotation)};
    }

    /**
     * The island's top block at an offset from the middle, the water's top block at {@code water}; below the water off the
     * shore, or {@link Integer#MIN_VALUE} beyond its slope (as {@link StoryIsland#height}).
     */
    public static int height(long seed, int water, int dx, int dz) {
        float d = StoryIsland.distance(seed, dx, dz);
        if (d > StoryIsland.SKIRT) return Integer.MIN_VALUE;
        if (d > StoryIsland.SHELF) return water - 1 - Math.round((d - StoryIsland.SHELF) / (StoryIsland.SKIRT - StoryIsland.SHELF) * 28);
        if (d > 1) return water - 1;
        double r = Math.sqrt((double) dx * dx + (double) dz * dz);
        if (r <= StoryIsland.SUMMIT_RADIUS) return water + StoryIsland.SUMMIT;
        double[] axis = axis(seed);
        double u = (dx * axis[0] + dz * axis[1]) / Lighthouses.A, v = (-dx * axis[1] + dz * axis[0]) / Lighthouses.B;
        float rim = smooth((1 - d) / 0.12F);
        double crest = Math.pow(smooth((float) (1 - Math.abs(v) / 0.5)), 0.8);
        double along = smooth((float) ((1 - Math.abs(u)) / 0.55));
        double crag = (StoryIsland.noise(seed, dx, dz) - 0.5) * 4 * rim;
        double h = water + 1 + rim * 2.5 + (StoryIsland.SUMMIT - 3) * crest * along + crag;
        return (int) Math.round(Math.min(h, water + StoryIsland.SUMMIT));
    }

    /** A point out along the axis (sign 1 or -1) where the island's shape reaches a distance, or as far as goes. */
    private static int[] out(long seed, double[] direction, float reach) {
        int[] at = {0, 0};
        for (int t = 14; t < 140; t++) {
            int dx = (int) Math.round(direction[0] * t), dz = (int) Math.round(direction[1] * t);
            at = new int[] {dx, dz};
            if (StoryIsland.distance(seed, dx, dz) >= reach) return at;
        }
        return at;
    }

    /** Which way along the ridge is west (the end whose x is less). */
    private static double[] west(long seed) {
        double[] axis = axis(seed);
        return axis[0] > 0 ? new double[] {-axis[0], -axis[1]} : axis;
    }

    /** The wind charger's mast, on the crest east of the tower. */
    public static int[] charger(long seed) {
        double[] west = west(seed);
        return new int[] {(int) Math.round(-west[0] * CHARGER_OUT), (int) Math.round(-west[1] * CHARGER_OUT)};
    }

    /** Her signal lamp's post, on the cliff top at the western end of the ridge. */
    public static int[] signal(long seed) {
        return out(seed, west(seed), 0.86F);
    }

    /** Where the blades fell: on the beach on one side of the ridge, on the seabed off the other, and in the old store. */
    public static int[][] blades(long seed, int water) {
        double[] axis = axis(seed);
        double[] side = {-axis[1], axis[0]};
        int[] beach = out(seed, side, 0.94F);
        int[] shallows = new int[] {0, 0};
        for (int t = 20; t < 140; t++) {
            int dx = (int) Math.round(-side[0] * t + axis[0] * 8), dz = (int) Math.round(-side[1] * t + axis[1] * 8);
            shallows = new int[] {dx, dz};
            int ground = height(seed, water, dx, dz);
            if (ground != Integer.MIN_VALUE && ground <= water - 4) break;
        }
        return new int[][] {beach, shallows, store(seed)};
    }

    /** The old store, on the ridge's side below the crest, west of the tower. */
    public static int[] store(long seed) {
        double[] west = west(seed), axis = axis(seed);
        double[] side = {-axis[1], axis[0]};
        return new int[] {(int) Math.round(west[0] * 20 + side[0] * 12), (int) Math.round(west[1] * 20 + side[1] * 12)};
    }

    static float smooth(float f) {
        f = Mth.clamp(f, 0, 1);
        return f * f * (3 - 2 * f);
    }
}
