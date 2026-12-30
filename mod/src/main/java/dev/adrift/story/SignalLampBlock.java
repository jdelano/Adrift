package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Fourth Light's signal lamp, on its post above the western shore (a puzzle piece, see {@link Lights}): a touch with
 * an empty hand flashes it short, a touch while crouching long. Bea Lund said goodnight to her sister on it.
 */
public class SignalLampBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SignalLampBlock> CODEC = simpleCodec(SignalLampBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** How long a short flash and a long one last, in ticks. */
    public static final int SHORT = 5, LONG = 16;
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 10, 12);

    public SignalLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.WEST).setValue(LIT, false));
    }

    @Override
    public MapCodec<SignalLampBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            boolean longFlash = player.isShiftKeyDown();
            flash(server, pos, state, longFlash);
            Lights.touched(server, pos, longFlash ? 1 : 0);
        }
        return InteractionResult.SUCCESS;
    }

    /** A flash, long or short: the lamp lit, with its shutter's click, and dark again after. */
    public static void flash(ServerLevel level, BlockPos pos, BlockState state, boolean longFlash) {
        level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6F, longFlash ? 0.8F : 1.4F);
        level.scheduleTick(pos, state.getBlock(), longFlash ? LONG : SHORT);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 1.2F);
        }
    }
}
