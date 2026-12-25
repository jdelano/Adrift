package dev.adrift.hold;

import dev.adrift.Adrift;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * The hold: the dimension where every raft's real blocks live (data/adrift/dimension/hold.json). They never move there,
 * so machines, pipes and cables work as anywhere; the raft sailing the ocean is drawn from them, and what players do to
 * it happens to them.
 *
 * <p>The hold is empty air, with the overworld's day and night and weather and an ocean biome. Each raft has its own
 * region in it, far out where players never go, so a position in the hold says which raft it belongs to. A raft's
 * origin is the middle block of its core, and its blocks are relative to that ("local"): the core is the 3x3 at local
 * y 0.
 */
public final class Hold {
    public static final ResourceKey<Level> HOLD = ResourceKey.create(Registries.DIMENSION, Adrift.id("hold"));
    /** Where the rafts' regions start, east and south. */
    public static final int BASE = 24_000_000;
    /** How far apart the rafts' origins are. */
    public static final int SPACING = 4096;
    /** How far a raft can spread from its core, across and below and above. */
    public static final int RADIUS = 48;
    public static final int BELOW = 16;
    public static final int ABOVE = 48;
    /** The height of every raft's core in the hold. */
    public static final int Y = 100;

    private Hold() {}

    public static BlockPos origin(int raft) {
        return new BlockPos(BASE + raft * SPACING, Y, BASE);
    }

    /** Which raft's region a hold position is in, or -1. */
    public static int raftAt(BlockPos pos) {
        if (pos.getX() < BASE - RADIUS || pos.getZ() < BASE - RADIUS) return -1;
        int raft = (int) Math.round((pos.getX() - BASE) / (double) SPACING);
        return raft >= 0 && inRegion(origin(raft), pos) ? raft : -1;
    }

    /** Whether a hold position is within the region of the raft whose origin is {@code origin}. */
    public static boolean inRegion(BlockPos origin, BlockPos pos) {
        return Math.abs(pos.getX() - origin.getX()) <= RADIUS && Math.abs(pos.getZ() - origin.getZ()) <= RADIUS
                && pos.getY() >= origin.getY() - BELOW && pos.getY() <= origin.getY() + ABOVE;
    }

    /** Whether a position could be in the hold at all (it's far out, where nothing else is). */
    public static boolean isHoldPos(BlockPos pos) {
        return pos.getX() >= BASE - RADIUS && pos.getZ() >= BASE - RADIUS;
    }
}
