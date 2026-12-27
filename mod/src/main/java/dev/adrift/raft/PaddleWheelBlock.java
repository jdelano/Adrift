package dev.adrift.raft;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A paddle wheel, the raft's engine, learned from its plan in the First Light's vault (John's calls: a sail steers, at
 * the current's speed; an engine gives speed): a firebox turning a wheel of paddles. Fed fuel through its side
 * (driftwood, or anything a furnace burns), it gives the helm a throttle ({@link RaftEntity#ENGINE_SPEEDS}: faster with
 * two, faster again with three), and burns its fuel only while the helm drives the raft forward
 * ({@link PaddleWheelBlockEntity}). Steering still needs a sail.
 */
public class PaddleWheelBlock extends BaseEntityBlock {
    public static final MapCodec<PaddleWheelBlock> CODEC = simpleCodec(PaddleWheelBlock::new);
    /** It has fuel (and so counts as an engine, on clients too), and it's burning it now. */
    public static final BooleanProperty FUELED = BooleanProperty.create("fueled");
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** How much fuel it holds at most, in ticks of burning: six minutes' sailing. */
    public static final int MAX_FUEL = 6 * 60 * 20;
    /** A driftwood's worth: twenty seconds. */
    public static final int DRIFTWOOD = 20 * 20;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 15, 15);

    public PaddleWheelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.NORTH)
                .setValue(FUELED, false).setValue(LIT, false));
    }

    @Override
    public MapCodec<PaddleWheelBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HorizontalDirectionalBlock.FACING, FUELED, LIT);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, context.getHorizontalDirection());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PaddleWheelBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModRegistry.PADDLE_WHEEL_ENTITY.get(), PaddleWheelBlockEntity::tick);
    }

    /** How long a stack's one item keeps it turning, in ticks, or 0 if it doesn't burn. */
    public static int fuelValue(Level level, ItemStack stack) {
        if (stack.is(ModRegistry.DRIFTWOOD.get())) return DRIFTWOOD;
        return level.fuelValues().burnDuration(stack);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int value = fuelValue(level, stack);
        if (value <= 0 || !(level.getBlockEntity(pos) instanceof PaddleWheelBlockEntity wheel)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            if (wheel.fuel() + value > MAX_FUEL) {
                player.sendOverlayMessage(Component.translatable("message.adrift.paddle_wheel_full"));
                return InteractionResult.SUCCESS;
            }
            wheel.addFuel(value);
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1.2F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PaddleWheelBlockEntity wheel) {
            player.sendOverlayMessage(wheel.fuel() > 0 ? Component.translatable("message.adrift.paddle_wheel_fuel", (wheel.fuel() + 19) / 20)
                    : Component.translatable("message.adrift.paddle_wheel_empty"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0, 0.05, 0);
        if (random.nextInt(8) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 0.8F, false);
        }
    }
}
