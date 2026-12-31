package dev.adrift.world;

/**
 * The Fifth Light's island, her own (John's calls: no two lighthouse islands alike, each from its keeper's logbook; Kasimir
 * Hale's, who charted the islands before the water rose and knew "There's iron off the coasts, under the water, where the
 * old quarries went down", and who wouldn't dive for his own vault's key). A lighthouse island's outline and hill
 * ({@link StoryIsland}), but quarried: on its east side, away from the drowned observatory to the west, a great pit cut down
 * in benches to a floor just above the sea, its rim reaching to the edge of the lighthouse's yard. Laid out here, built by
 * {@link FifthLightPiece}.
 */
public final class FifthLight {
    /** The quarry's middle, this far from the tower; its floor's radius, height over the water, and how its benches step. */
    public static final double QUARRY_OUT = 31;
    public static final int FLOOR_RADIUS = 7, FLOOR = 2, BENCH_RUN = 3, BENCH_RISE = 4;

    private FifthLight() {}

    /** The quarry's bearing from the tower (radians, as atan2(dz, dx)): east, give or take twenty degrees. */
    public static double quarryAngle(long seed) {
        long h = seed * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        return Math.toRadians(((h >>> 40) / (double) (1L << 24) - 0.5) * 40);
    }

    /** The quarry's middle, an offset from the tower. */
    public static int[] quarry(long seed) {
        double angle = quarryAngle(seed);
        return new int[] {(int) Math.round(Math.cos(angle) * QUARRY_OUT), (int) Math.round(Math.sin(angle) * QUARRY_OUT)};
    }

    /** How far an offset is from the quarry's middle. */
    public static double fromQuarry(long seed, int dx, int dz) {
        int[] middle = quarry(seed);
        return Math.sqrt(Math.pow(dx - middle[0], 2) + Math.pow(dz - middle[1], 2));
    }

    /** The quarry's cut at a distance from its middle: its floor, then a bench every few blocks out, each a few higher. */
    public static int cut(int water, double out) {
        if (out <= FLOOR_RADIUS) return water + FLOOR;
        return water + FLOOR + BENCH_RISE * (int) Math.ceil((out - FLOOR_RADIUS) / BENCH_RUN);
    }

    /**
     * The island's top block at an offset from the middle, the water's top block at {@code water}: the lighthouse island's
     * hill ({@link StoryIsland#height}) with the quarry cut into it, never into the yard.
     */
    public static int height(long seed, int water, int dx, int dz) {
        int ground = StoryIsland.height(seed, water, dx, dz);
        if (ground == Integer.MIN_VALUE || ground <= water + FLOOR || StoryIsland.summit(dx, dz)) return ground;
        return Math.min(ground, cut(water, fromQuarry(seed, dx, dz)));
    }
}
