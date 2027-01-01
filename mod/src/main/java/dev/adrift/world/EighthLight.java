package dev.adrift.world;

import net.minecraft.core.Direction;

/**
 * The Eighth Light's island, her own (John's calls: no two lighthouse islands alike, each from its keeper's logbook; Sefa
 * Moor's: Maren asking every station to send what it could spare for the boats, the stores running low). The stations'
 * larder: inside a lighthouse island's outline ({@link StoryIsland#distance}) low, broad fields a few blocks over the sea,
 * for her sheep, her pigs and her hens, a sand beach round them; and in the middle a steep tor, the tower and her hut on its
 * top, a stair cut up it. Laid out here, built by {@link EighthLightPiece}.
 */
public final class EighthLight {
    /** The fields' height over the water, the tor's foot's radius, and where the fields end and the shore's fall begins. */
    public static final int FIELDS = 5, TOR = 22;
    public static final float FIELDS_EDGE = 0.78F;

    private EighthLight() {}

    /** The landing's bearing from the tower (radians, as atan2(dz, dx)), anywhere round. */
    public static double landingAngle(long seed) {
        long h = seed * 0xD1B54A32D192ED03L;
        h ^= h >>> 29;
        return (h >>> 40) / (double) (1L << 24) * Math.PI * 2;
    }

    /** The cardinal way nearest a bearing. */
    public static Direction toward(double angle) {
        return Math.abs(Math.cos(angle)) >= Math.abs(Math.sin(angle)) ? (Math.cos(angle) > 0 ? Direction.EAST : Direction.WEST)
                : (Math.sin(angle) > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    /**
     * The island's top block at an offset from the middle, the water's top block at {@code water}: the tor, the fields
     * round it, the shore falling to the beach, the shelf beyond (as {@link StoryIsland#height}).
     */
    public static int height(long seed, int water, int dx, int dz) {
        float d = StoryIsland.distance(seed, dx, dz);
        if (d > StoryIsland.SKIRT) return Integer.MIN_VALUE;
        if (d > StoryIsland.SHELF) return water - 1 - Math.round((d - StoryIsland.SHELF) / (StoryIsland.SKIRT - StoryIsland.SHELF) * 28);
        if (d > 1) return water - 1;
        if (d > StoryIsland.BEACH) return water;
        int fields = water + FIELDS + (StoryIsland.noise(seed ^ 0x3C6EF372FE94F82BL, dx, dz) > 0.72 ? 1 : 0);
        if (d > FIELDS_EDGE) fields = water + 1 + Math.round((FIELDS - 1) * smooth((StoryIsland.BEACH - d) / (StoryIsland.BEACH - FIELDS_EDGE)));
        double r = Math.sqrt((double) dx * dx + (double) dz * dz);
        if (r <= StoryIsland.SUMMIT_RADIUS) return water + StoryIsland.SUMMIT;
        if (r >= TOR) return fields;
        // The tor's flanks: steep, rough with outcrops.
        double fall = smooth((float) ((r - StoryIsland.SUMMIT_RADIUS) / (TOR - StoryIsland.SUMMIT_RADIUS)));
        double rough = 0.6 * StoryIsland.noise(seed ^ 0x1F83D9ABFB41BD6BL, dx / 3, dz / 3) + 0.4 * StoryIsland.noise(seed ^ 0x5BE0CD19137E2179L, dx, dz);
        int tor = water + StoryIsland.SUMMIT - (int) Math.round(fall * (StoryIsland.SUMMIT - FIELDS) + (rough - 0.5) * 9 * Math.sin(fall * Math.PI));
        return Math.max(fields, tor);
    }

    /** Whether an offset is on the tor's flank (its rock shows there), not its top or the fields. */
    public static boolean flank(int dx, int dz) {
        double r = Math.sqrt((double) dx * dx + (double) dz * dz);
        return r > StoryIsland.SUMMIT_RADIUS && r < TOR;
    }

    private static float smooth(float f) {
        f = Math.max(0, Math.min(1, f));
        return f * f * (3 - 2 * f);
    }
}
