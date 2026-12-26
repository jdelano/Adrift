package dev.adrift.world;

import net.minecraft.world.phys.Vec3;

/**
 * The ocean's current, worked out from the world's seed alone, so the islands (placed as the world generates) and the
 * rafts (drifting as it plays) agree on it. It flows one way in each world, swinging up to {@link #SWING} radians
 * either side of that over {@link #SWING_TICKS} ticks, at {@link #SPEED} blocks a tick.
 *
 * <p>A raft left to drift from the start of a world follows a lane along the current from the world's origin, wandering
 * up to about 400 blocks to one side as the current swings. No island is placed in that lane (John's call: a raft
 * left drifting, even all night, never runs into an island; to reach one, you steer out of the lane).
 */
public final class Current {
    /** How fast the current carries an unanchored raft, in blocks a tick (0.6 blocks a second). */
    public static final double SPEED = 0.03;
    public static final double SWING = 0.6;
    public static final double SWING_TICKS = 72000;
    /** How far either side of the current's line through the origin the drift lane reaches, in blocks. */
    public static final double LANE_HALF_WIDTH = 450;
    /** How far behind the origin the lane starts (the raft launches near it, not on it), in blocks. */
    public static final double LANE_BEHIND = 200;

    /** The in-game test speeds the current up with this (`/adrifttest current`); 1 in play. */
    public static double testFactor = 1;

    private Current() {}

    /** The direction the current flows in this world, in radians, before it swings. */
    public static double baseAngle(long seed) {
        return (seed & 0xFFFF) / 65536.0 * Math.PI * 2;
    }

    /** Where the current carries an unanchored raft this tick. */
    public static Vec3 at(long seed, long gameTime) {
        double angle = baseAngle(seed) + SWING * Math.sin(gameTime / SWING_TICKS * Math.PI * 2);
        return new Vec3(Math.cos(angle) * SPEED * testFactor, 0, Math.sin(angle) * SPEED * testFactor);
    }

    /** Whether x, z lies within {@code margin} blocks of the drift lane. */
    public static boolean inDriftLane(long seed, double x, double z, double margin) {
        double angle = baseAngle(seed);
        double along = x * Math.cos(angle) + z * Math.sin(angle);
        double across = -x * Math.sin(angle) + z * Math.cos(angle);
        return along > -LANE_BEHIND - margin && Math.abs(across) < LANE_HALF_WIDTH + margin;
    }
}
