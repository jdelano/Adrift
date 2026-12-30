package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One of the Seventh Light's sighting vanes, in the yard (a puzzle piece, see {@link Lights}): a pointer on a post that
 * turns an eighth of the way round, clockwise, at each touch. Arlo Finch set them on the other lights each night.
 */
public class SightingVaneBlock extends Block {
    public static final MapCodec<SightingVaneBlock> CODEC = simpleCodec(SightingVaneBlock::new);
    /** Which way it points: 0 north, and round clockwise an eighth at a time (see {@code Lighthouses.EIGHT}). */
    public static final IntegerProperty POINT = IntegerProperty.create("point", 0, 7);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 10, 15);

    public SightingVaneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POINT, 0));
    }

    @Override
    protected MapCodec<SightingVaneBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POINT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            int point = (state.getValue(POINT) + 1) % 8;
            level.setBlock(pos, state.setValue(POINT, point), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F, 1.6F);
            Lights.touched(server, pos, point);
        }
        return InteractionResult.SUCCESS;
    }
}
