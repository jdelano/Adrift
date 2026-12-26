package dev.adrift.raft;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A sail: a mast with a square of sailcloth (John's call: steering needs sails, and they're gated). A raft without one
 * only drifts, whatever the helm says; each sail on it raises its top speed ({@link RaftEntity#topSpeed}). Its recipe
 * takes a while at sea: sailcloth from plastic and kelp rope, a mast, and scrap for the rigging.
 */
public class SailBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SailBlock> CODEC = simpleCodec(SailBlock::new);
    private static final VoxelShape MAST = Block.box(6, 0, 6, 10, 16, 10);

    public SailBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<SailBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return MAST;
    }
}
