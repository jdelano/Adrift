package dev.adrift.world;

import net.minecraft.core.Direction;

/**
 * The Seventh Light's island, her own (John's calls: no two lighthouse islands alike, each from its keeper's logbook; Arlo
 * Finch's: "The sea took my hut's lower room last night. I've moved my things up the tower, and I sleep on the gallery
 * now"). A rock station: inside a lighthouse island's outline ({@link StoryIsland#distance}) a wide reef, just awash, with
 * pools and boulders in it, shallow enough to float a raft over; a few smaller stacks standing out of it; and in its middle
 * one sheer stack, the tower and the hut on its top. Laid out here, built by {@link SeventhLightPiece}.
 */
public final class SeventhLight {
    /** The stack's radius (give or take a block where its face is ragged). */
    public static final int STACK = 16;

    private SeventhLight() {}

    /** The landing's bearing from the tower (radians, as atan2(dz, dx)): south-east, give or take. */
    public static double landingAngle(long seed) {
        long h = seed * 0x9E3779B97F4A7C15L;
        h ^= h >>> 33;
        return Math.PI * 0.25 + ((h >>> 40) / (double) (1L << 24) - 0.5) * 0.8;
    }

    /**
     * The stack's face at a bearing: how far out it stands, ragged (buttresses and clefts), never in past the yard; on the
     * east, where the hut's lower room is cut into it, always whole round the room.
     */
    public static double stackRadius(long seed, int dx, int dz) {
        double rough = 0.45 * StoryIsland.noise(seed ^ 0x51ED270B27AB4C3DL, dx / 7, dz / 7) + 0.35 * StoryIsland.noise(seed ^ 0x4F1BBCDCBFA53E0AL, dx / 3, dz / 3)
                + 0.2 * StoryIsland.noise(seed ^ 0x2B992DDFA23249D6L, dx, dz);
        double face = STACK + (rough - 0.5) * 9;
        return dx > 0 && Math.abs(dz) <= 5 ? Math.max(face, 16.5) : face;
    }

    /** The smaller stacks standing out of the reef: their middles, radii and heights over the water. */
    public static int[][] stacks(long seed) {
        int[][] out = new int[3][];
        for (int i = 0; i < 3; i++) {
            long h = (seed + i * 0x632BE59BD9B4E019L) * 0xBF58476D1CE4E5B9L;
            h ^= h >>> 31;
            double angle = landingAngle(seed) + Math.PI * (0.6 + i * 0.5) + ((h >>> 40) / (double) (1L << 24) - 0.5) * 0.5;
            double r = 32 + (h >>> 20 & 7);
            out[i] = new int[] {(int) Math.round(Math.cos(angle) * r), (int) Math.round(Math.sin(angle) * r), 3 + (int) (h >>> 12 & 1), 7 + (int) (h >>> 8 & 7)};
        }
        return out;
    }

    /**
     * The island's top block at an offset from the middle, the water's top block at {@code water}: the stack's top, the reef
     * a block under the water (a pool deeper, a boulder above it), the smaller stacks, the shelf beyond (as
     * {@link StoryIsland#height}).
     */
    public static int height(long seed, int water, int dx, int dz) {
        float d = StoryIsland.distance(seed, dx, dz);
        if (d > StoryIsland.SKIRT) return Integer.MIN_VALUE;
        if (d > StoryIsland.SHELF) return water - 1 - Math.round((d - StoryIsland.SHELF) / (StoryIsland.SKIRT - StoryIsland.SHELF) * 28);
        if (d > 1) return water - 2;
        double r = Math.sqrt((double) dx * dx + (double) dz * dz);
        if (r <= StoryIsland.SUMMIT_RADIUS) return water + StoryIsland.SUMMIT;
        double face = stackRadius(seed, dx, dz);
        if (r <= face) {
            // The top falling away a little past the yard, and at the face its ledges: broken off lower here and there.
            int top = wholeTop(water, dx, dz);
            if (face - r < 2.5) top -= (int) (Math.max(0, StoryIsland.noise(seed ^ 0x7F4A7C159E3779B9L, dx, dz) - 0.45) * 22);
            return top;
        }
        for (int[] stack : stacks(seed)) {
            // The smaller stacks: steep, flat-topped, narrowing a little as they rise.
            double out = Math.sqrt(Math.pow(dx - stack[0], 2) + Math.pow(dz - stack[1], 2)) + (StoryIsland.noise(seed, dx, dz) - 0.5) * 2;
            if (out <= stack[2]) return Math.max(water + 1, water + stack[3] - (int) (Math.max(0, out - stack[2] * 0.4) * 2.5));
        }
        double rock = StoryIsland.noise(seed ^ 0x2545F4914F6CDD1DL, dx, dz);
        return rock > 0.74 ? water + 1 : rock < 0.24 ? water - 3 : water - 1;
    }

    /** The way out from the cliff at the landing, the nearest of the four to the landing's bearing: the ladder faces it. */
    public static Direction outward(long seed) {
        double angle = landingAngle(seed);
        return Math.abs(Math.cos(angle)) >= Math.abs(Math.sin(angle)) ? (Math.cos(angle) > 0 ? Direction.EAST : Direction.WEST)
                : (Math.sin(angle) > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    /** The stack's top at an offset inside its face, where no ledge has broken off it. */
    public static int wholeTop(int water, int dx, int dz) {
        double r = Math.sqrt((double) dx * dx + (double) dz * dz);
        return water + StoryIsland.SUMMIT - (int) (Math.max(0, r - StoryIsland.SUMMIT_RADIUS) * 0.4);
    }

    /**
     * The landing at the stack's foot: where the ladder goes up (an offset), the first column out from the cliff on the
     * landing's bearing, so the column behind it (back the way {@link #outward} points) is the cliff's.
     */
    public static int[] ladder(long seed) {
        double angle = landingAngle(seed);
        Direction out = outward(seed);
        int dx = (int) Math.round(Math.cos(angle) * StoryIsland.SUMMIT_RADIUS), dz = (int) Math.round(Math.sin(angle) * StoryIsland.SUMMIT_RADIUS);
        for (int step = 0; step < 20; step++) {
            int nx = dx + out.getStepX(), nz = dz + out.getStepZ();
            if (Math.sqrt((double) nx * nx + (double) nz * nz) > stackRadius(seed, nx, nz)) return new int[] {nx, nz};
            dx = nx;
            dz = nz;
        }
        return new int[] {dx, dz};
    }
}
