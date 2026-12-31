package dev.adrift.world;

import net.minecraft.util.Mth;

/**
 * The Second Light's island, her own (John's calls: no two lighthouse islands alike, each from its keeper's logbook; Ida
 * Vell's: "The sea's still rising, a hand's width a day. The institute said the old islands would stand. It didn't say how
 * much of them."). A lighthouse island's outline ({@link StoryIsland#distance}), but low: a rocky knoll in the middle, its
 * flat top the lighthouse's yard as ever, and round it the old low ground going under the sea, dry hummocks near the knoll
 * and drowned a block or two deep toward the shore, shallow enough for a raft to float over. On the knoll's south side Ida's
 * steps run down to the old quay, awash now, and the engine house on it; the keepers' old row of cottages stands drowned on
 * the west side. Laid out here, built by {@link SecondLightPiece}.
 */
public final class SecondLight {
    /** The knoll's foot, in blocks from the middle. */
    public static final int KNOLL = 30;
    /** Ida's steps run down the knoll's south side, three wide (x -1 to 1), from the summit's edge to the quay's root. */
    public static final int STEPS_TOP = StoryIsland.SUMMIT_RADIUS, QUAY_ROOT = STEPS_TOP + StoryIsland.SUMMIT;
    /** The engine house, beside the quay on its east side. */
    public static final int ENGINE_X0 = 2, ENGINE_X1 = 8, ENGINE_Z0 = QUAY_ROOT + 3, ENGINE_Z1 = QUAY_ROOT + 9;
    /** The keepers' old row: four cottages on the west side, their doors on the old street east of them. */
    public static final int ROW_X = -40;
    public static final int[] ROW_Z = {-15, -5, 5, 15};

    private SecondLight() {}

    /** How far out an offset is on the island's shape (0 at the middle, 1 at the shore). */
    public static float distance(long seed, int dx, int dz) {
        return StoryIsland.distance(seed, dx, dz);
    }

    /**
     * The island's top block at an offset from the middle, the water's top block at {@code water}; below the water on the
     * drowned ground and off the shore, or {@link Integer#MIN_VALUE} beyond its slope (as {@link StoryIsland#height}).
     */
    public static int height(long seed, int water, int dx, int dz) {
        float d = distance(seed, dx, dz);
        if (d > StoryIsland.SKIRT) return Integer.MIN_VALUE;
        if (d > StoryIsland.SHELF) return water - 2 - Math.round((d - StoryIsland.SHELF) / (StoryIsland.SKIRT - StoryIsland.SHELF) * 27);
        if (d > 1) return water - 2;
        double r = Math.sqrt((double) dx * dx + (double) dz * dz);
        if (r <= StoryIsland.SUMMIT_RADIUS) return water + StoryIsland.SUMMIT;
        // The low ground: dry near the knoll, a block or two under toward the shore, with hummocks and hollows.
        double inland = smooth((float) ((0.95 - d) / 0.45));
        double bumps = (StoryIsland.noise(seed ^ 0x2545F4914F6CDD1DL, dx, dz) - 0.5) * 2.6;
        double low = Math.min(water - 2 + 2.8 * inland + bumps, water + 1);
        // Where the row and the quay stand, the sea's well in: under a block or two.
        if (drowned(dx, dz)) low = Math.min(low, water - 1 - (bumps > 0.4 ? 1 : 0));
        if (r >= KNOLL) return (int) Math.round(low);
        // The knoll: steep and craggy near its top, easing to its foot.
        double t = (r - StoryIsland.SUMMIT_RADIUS) / (KNOLL - StoryIsland.SUMMIT_RADIUS);
        double crag = (StoryIsland.noise(seed, dx, dz) - 0.5) * 7 * Math.sin(Math.PI * t);
        double knoll = water + 1 + (StoryIsland.SUMMIT - 1) * Math.pow(1 - t, 0.85) + crag;
        return (int) Math.round(Math.min(water + StoryIsland.SUMMIT, Math.max(knoll, low)));
    }

    /** Whether an offset is where the sea's come well in: round the drowned row and its street, and round the quay. */
    public static boolean drowned(int dx, int dz) {
        return Math.abs(dx - ROW_X - 2) <= 9 && Math.abs(dz) <= ROW_Z[3] + 10 || Math.abs(dx - 3) <= 9 && dz >= KNOLL;
    }

    /** How far the quay reaches south, out over the drowned ground past the shore: its end, blocks from the middle. */
    public static int quayEnd(long seed) {
        for (int z = QUAY_ROOT + 12; z < 120; z++) {
            if (distance(seed, 0, z) >= 1.04F) return z;
        }
        return 70;
    }

    /** Where the bells hang (offsets from the middle): by Ida's door, at the end of the drowned row's street, at the quay's end. */
    public static int[][] bells(long seed) {
        return new int[][] {{9, 6}, {ROW_X + 6, ROW_Z[3] + 7}, {1, quayEnd(seed)}};
    }

    /** The generator, in the engine house (an offset from the middle; it stands at the water's top). */
    public static int[] generator() {
        return new int[] {(ENGINE_X0 + ENGINE_X1) / 2, ENGINE_Z1 - 2};
    }

    static float smooth(float f) {
        f = Mth.clamp(f, 0, 1);
        return f * f * (3 - 2 * f);
    }
}
