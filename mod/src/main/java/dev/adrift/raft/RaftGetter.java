package dev.adrift.raft;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

/**
 * A raft's blocks as a little world of their own, in local positions with each block on the whole-number grid (local
 * block {@code p} spans {@code p .. p + 1}): for aiming at them with the game's own ray tracing, and timing how long one
 * takes to break.
 */
public record RaftGetter(RaftEntity ship) implements BlockGetter {
    @Override
    public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
        return ship.blockEntities().get(pos);
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return ship.blockAt(pos);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    public int getHeight() {
        return 256;
    }

    @Override
    public int getMinY() {
        return -128;
    }
}
