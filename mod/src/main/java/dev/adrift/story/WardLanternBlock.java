package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
 * The warding lantern, learned from its plan in the Seventh Light's vault (the story's recipes, John's call; the
 * story's thread: "something under the sea hates the light"): a keeper's lamp in a copper cage, fed fuel. While it
 * burns, the eel keeps away from the light: it doesn't visit the raft it's on, nor hunt a swimmer within
 * {@link #REACH} blocks of it, and one already there is driven off ({@code predator/Predator}, {@code Scarback}). It
 * burns its fuel all the while it's lit, slowly: three times as long as in a furnace (a driftwood, a minute).
 */
public class WardLanternBlock extends BaseEntityBlock {
    public static final MapCodec<WardLanternBlock> CODEC = simpleCodec(WardLanternBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** How far its light keeps the eel off a swimmer, in blocks. */
    public static final double REACH = 16;
    /** The most fuel it holds: twenty minutes' burning. */
    public static final int MAX_FUEL = 20 * 60 * 20;
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 14, 12);

    public WardLanternBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    public MapCodec<WardLanternBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WardLanternBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModRegistry.WARD_LANTERN_ENTITY.get(), WardLanternBlockEntity::tick);
    }

    /** How long a stack's one item keeps it lit, in ticks: three times a furnace's (a driftwood, a minute), or 0. */
    public static int fuelValue(Level level, ItemStack stack) {
        if (stack.is(ModRegistry.DRIFTWOOD.get())) return 60 * 20;
        return level.fuelValues().burnDuration(stack) * 3;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int value = fuelValue(level, stack);
        if (value <= 0 || !(level.getBlockEntity(pos) instanceof WardLanternBlockEntity lantern)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            if (lantern.fuel() + value > MAX_FUEL) {
                player.sendOverlayMessage(Component.translatable("message.adrift.ward_lantern_full"));
                return InteractionResult.SUCCESS;
            }
            lantern.addFuel(value);
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1.4F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof WardLanternBlockEntity lantern) {
            player.sendOverlayMessage(lantern.fuel() > 0 ? Component.translatable("message.adrift.ward_lantern_fuel", (lantern.fuel() + 1199) / 1200)
                    : Component.translatable("message.adrift.ward_lantern_empty"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.3, pos.getY() + 0.9, pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.3, 0, 0.02, 0);
        }
    }
}
