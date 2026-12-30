package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import dev.adrift.hold.Hold;
import dev.adrift.hold.RaftWorld;
import dev.adrift.raft.RaftEntity;
import dev.adrift.world.Lighthouses;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The chart table, learned from its plan (in the Second Light's vault: the story's recipes, John's call): the keepers'
 * charts pinned down on a table. Right-clicked, it says how many of the nine lights burn, and the keepers' list of their
 * stations' beacons, as far as the next dark one: so a crew that's lost a chart still has the frequency to tune the
 * direction finder to (John's call: the way to each island is found by radio). With all nine lit, the Rise's camp's.
 */
public class ChartTableBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ChartTableBlock> CODEC = simpleCodec(ChartTableBlock::new);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);

    public ChartTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    public MapCodec<ChartTableBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            player.sendSystemMessage(reading(server, pos));
            level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    /** What the chart says, read at the table at {@code pos}. */
    public static Component reading(ServerLevel level, BlockPos pos) {
        LightsState state = LightsState.get(level.getServer());
        int lit = state.litCount();
        long seed = level.getServer().overworld().getSeed();
        StringBuilder list = new StringBuilder();
        for (int n = 0; n < Lighthouses.COUNT; n++) {
            if (!list.isEmpty()) list.append(", ");
            list.append(Lighthouses.name(n)).append(state.lit(n) ? "" : " (dark)").append(" on ").append(Lighthouses.frequency(seed, n));
            if (!state.lit(n)) return Component.translatable("message.adrift.chart_next", lit, list.toString());
        }
        // All nine burn: the road's end, where their beams meet (John's call: the survivors are there).
        return Component.translatable("message.adrift.chart_all_lit", Lighthouses.frequency(seed, Lighthouses.RISE));
    }

    /** Where a block is on the ocean: itself, or on a raft, the raft (null if it's on a raft that can't be found). */
    public static BlockPos onOcean(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Hold.HOLD) return pos;
        RaftEntity ship = RaftWorld.get(level.getServer()).shipFor(pos);
        return ship == null ? null : ship.blockPosition();
    }
}
