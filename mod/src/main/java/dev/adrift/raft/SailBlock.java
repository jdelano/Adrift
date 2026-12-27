package dev.adrift.raft;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A sail (John's calls: steering needs a sail; it's a sheet two blocks wide and three tall, and it can be furled, as a
 * ship's sails are reefed): a mast on the deck, two blocks above it, a yard across its top and the sheet hung from it.
 * Right-click any part to set it: full, half (the lower half rolled up), or furled (all of it rolled up under the yard).
 * Set, it lets the helm steer the raft, which sails the way it's headed at the current's speed (half set, half that and
 * half the current's own way); furled, the raft drifts with the current and the helm only turns it. Speed beyond the
 * current's comes from an engine, the paddle wheel ({@link RaftEntity}). Its recipe takes a while at sea: sailcloth from
 * plastic and kelp rope, a mast, and scrap for the rigging.
 */
public class SailBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SailBlock> CODEC = simpleCodec(SailBlock::new);
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final EnumProperty<Set> SET = EnumProperty.create("set", Set.class);
    private static final VoxelShape MAST = Block.box(6, 0, 6, 10, 16, 10);

    /** Which of its three blocks: the foot of the mast on the deck, the middle, or the top with the yard. */
    public enum Part implements StringRepresentable {
        BOTTOM, MIDDLE, TOP;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** How much of the sheet is let out. */
    public enum Set implements StringRepresentable {
        FURLED, HALF, FULL;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        Set next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    public SailBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, Part.BOTTOM).setValue(SET, Set.FULL));
    }

    @Override
    protected MapCodec<SailBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, SET);
    }

    /** Put up where there's room for all three blocks. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        for (int up = 1; up <= 2; up++) {
            if (!level.getBlockState(pos.above(up)).canBeReplaced(context)) return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            level.setBlock(pos.above(), state.setValue(PART, Part.MIDDLE), Block.UPDATE_ALL);
            level.setBlock(pos.above(2), state.setValue(PART, Part.TOP), Block.UPDATE_ALL);
        }
    }

    /** The middle and the top come down with the mast's foot (a lone foot, from before sails were three tall, stays). */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction toNeighbour,
                                     BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        Part part = state.getValue(PART);
        if (part != Part.BOTTOM && toNeighbour == Direction.DOWN && !neighbour.is(this)) return Blocks.AIR.defaultBlockState();
        if (part == Part.MIDDLE && toNeighbour == Direction.UP && !neighbour.is(this)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, level, ticks, pos, toNeighbour, neighbourPos, neighbour, random);
    }

    /** Broken in creative from above: the foot goes too, without a drop. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(PART) != Part.BOTTOM) {
            BlockPos foot = foot(state, pos);
            if (level.getBlockState(foot).is(this)) level.setBlock(foot, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** The foot of the mast this part is of. */
    public static BlockPos foot(BlockState state, BlockPos pos) {
        return pos.below(state.getValue(PART).ordinal());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            Set set = state.getValue(SET).next();
            BlockPos foot = foot(state, pos);
            for (int up = 0; up <= 2; up++) {
                BlockState part = level.getBlockState(foot.above(up));
                if (part.is(this)) level.setBlock(foot.above(up), part.setValue(SET, set), Block.UPDATE_ALL);
            }
            level.playSound(null, pos, set == Set.FURLED ? SoundEvents.WOOL_PLACE : SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
            player.sendOverlayMessage(Component.translatable("message.adrift.sail_" + set.getSerializedName()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return MAST;
    }
}
