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

/** A keeper's signal bell, copper, iron or gold, a puzzle piece (see {@link Lights}): right-click to ring it. */
public class SignalBellBlock extends Block {
    public static final MapCodec<SignalBellBlock> CODEC = simpleCodec(SignalBellBlock::new);
    /** 0 copper (low), 1 iron, 2 gold (high). */
    public static final IntegerProperty METAL = IntegerProperty.create("metal", 0, 2);
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);

    public SignalBellBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(METAL, 0));
    }

    @Override
    protected MapCodec<SignalBellBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(METAL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            int metal = state.getValue(METAL);
            level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.0F, new float[] {0.6F, 0.9F, 1.3F}[metal]);
            Lights.touched(server, pos, metal);
        }
        return InteractionResult.SUCCESS;
    }
}
