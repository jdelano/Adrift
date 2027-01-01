package dev.adrift.world;

import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;

/**
 * Walls joined to their neighbours. A structure's blocks are set without the shape updates a player's placing gets, so a
 * run of wall blocks would stand as separate posts unless each is given its sides.
 */
public final class Walls {
    private Walls() {}

    /** A wall block joined on the sides given, its post up unless it runs straight through. */
    public static BlockState wall(Block block, boolean north, boolean east, boolean south, boolean west) {
        boolean straight = north && south && !east && !west || east && west && !north && !south;
        return block.defaultBlockState().setValue(WallBlock.NORTH, north ? WallSide.LOW : WallSide.NONE)
                .setValue(WallBlock.EAST, east ? WallSide.LOW : WallSide.NONE).setValue(WallBlock.SOUTH, south ? WallSide.LOW : WallSide.NONE)
                .setValue(WallBlock.WEST, west ? WallSide.LOW : WallSide.NONE).setValue(WallBlock.UP, !straight);
    }

    /** A wall block at (dx, dz) in a run of them (the run's cells packed by {@link #key}), joined to those beside it. */
    public static BlockState wall(Block block, Set<Long> run, int dx, int dz) {
        return wall(block, run.contains(key(dx, dz - 1)), run.contains(key(dx + 1, dz)), run.contains(key(dx, dz + 1)), run.contains(key(dx - 1, dz)));
    }

    /** A cell packed for a run's set. */
    public static long key(int dx, int dz) {
        return (long) dx << 32 | dz & 0xFFFFFFFFL;
    }
}
