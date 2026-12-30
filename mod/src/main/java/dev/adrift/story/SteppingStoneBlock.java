package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One of the Ninth Light's stepping stones across the pond in the yard (a puzzle piece, see {@link Lights}): only those on
 * Maren's way hold; stepped on, any other sinks under the player, and comes back up after a few seconds. The far bank's
 * ({@link #END}) opens the vault. It stands in the pond's water, which shows when it's sunk.
 */
public class SteppingStoneBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<SteppingStoneBlock> CODEC = simpleCodec(SteppingStoneBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** Sunk: no stone there for now (only the water). */
    public static final BooleanProperty SUNK = BooleanProperty.create("sunk");
    /** The far bank's stone. */
    public static final BooleanProperty END = BooleanProperty.create("end");
    /** How long a sunk stone stays down, in ticks. */
    public static final int DOWN = 60;

    public SteppingStoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false).setValue(SUNK, false).setValue(END, false));
    }

    @Override
    protected MapCodec<SteppingStoneBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED, SUNK, END);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SUNK) ? Shapes.empty() : Shapes.block();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SUNK) ? Shapes.empty() : Shapes.block();
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel server && entity instanceof Player player && !state.getValue(SUNK)) Lights.stepped(server, pos, state, player);
        super.stepOn(level, pos, state, entity);
    }

    /** Sinks it, for a while. */
    public static void sink(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(SUNK, true), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.scheduleTick(pos, state.getBlock(), DOWN);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(SUNK)) level.setBlock(pos, state.setValue(SUNK, false), Block.UPDATE_ALL);
    }
}
