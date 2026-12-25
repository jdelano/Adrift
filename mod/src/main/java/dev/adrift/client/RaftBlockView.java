package dev.adrift.client;

import java.util.Map;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * One block of a raft under sail, as drawn: a moving block (as a falling block is drawn) that can see the raft's other
 * blocks, so faces between two raft blocks are left out as they would be in the world. Light comes from where the block
 * would be in the world were the raft not turned.
 */
public class RaftBlockView extends MovingBlockRenderState {
    private final Map<BlockPos, BlockState> grid;
    private final BlockPos local;
    private BlockPos origin = BlockPos.ZERO;
    private int minY;
    private int height = 1;

    public RaftBlockView(Map<BlockPos, BlockState> grid, BlockPos local, BlockState state) {
        this.grid = grid;
        this.local = local;
        this.blockState = state;
        this.randomSeedPos = local;
    }

    public BlockPos local() {
        return local;
    }

    /** Moves the view to the raft's place in the world this frame: {@code origin} is the helm's block. */
    void moveTo(BlockPos origin, int minY, int height) {
        this.origin = origin;
        this.blockPos = origin.offset(local);
        this.minY = minY;
        this.height = height;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return grid.getOrDefault(pos.subtract(origin), Blocks.AIR.defaultBlockState());
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public int getMinY() {
        return minY;
    }
}
