package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An aerial mast (John's call: the radio needs aerials, blocks of their own): a copper rod on a pole, with a crossbar.
 * A direction finder hears nothing without {@link DirectionFinderBlockEntity#AERIALS} of them put up near it.
 */
public class AerialMastBlock extends Block {
    public static final MapCodec<AerialMastBlock> CODEC = simpleCodec(AerialMastBlock::new);
    private static final VoxelShape SHAPE = Block.box(6, 0, 6, 10, 16, 10);

    public AerialMastBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
