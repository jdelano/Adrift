package dev.adrift.survival;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A rain catcher (DESIGN, "The first hour": "a rain catcher on deck fills in the rain"), learned from its plan: a canvas
 * funnel over a wooden tub. While rain falls on it (open sky above), it fills with fresh water, a third every
 * {@link #FILL} ticks, up to full; draw it off with bottles, cups or, full, a bucket. No fire, no fuel: but only when it
 * rains.
 */
public class RainCatcherBlock extends BaseEntityBlock {
    public static final MapCodec<RainCatcherBlock> CODEC = simpleCodec(RainCatcherBlock::new);
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 3);
    /** How long rain takes to fill a third of it: forty seconds. */
    public static final int FILL = 40 * 20;
    /** For the in-game test: a quicker fill. */
    public static Integer testFill;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

    public RainCatcherBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }

    static int fillTicks() {
        return testFill != null ? testFill : FILL;
    }

    @Override
    public MapCodec<RainCatcherBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RainCatcherBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModRegistry.RAIN_CATCHER_ENTITY.get(), RainCatcherBlockEntity::tick);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int water = state.getValue(LEVEL);
        if (stack.is(Items.GLASS_BOTTLE) && water > 0) {
            return draw(level, pos, player, hand, stack, water - 1, PotionContents.createItemStack(Items.POTION, Potions.WATER), SoundEvents.BOTTLE_FILL);
        }
        if (stack.is(ModRegistry.CUP.get()) && water > 0) {
            return draw(level, pos, player, hand, stack, water - 1, CupItem.filled(CupItem.Water.FRESH), SoundEvents.BOTTLE_FILL);
        }
        if (stack.is(Items.BUCKET) && water == 3) {
            return draw(level, pos, player, hand, stack, 0, new ItemStack(ModRegistry.FRESH_WATER_BUCKET.get()), SoundEvents.BUCKET_FILL);
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    private static InteractionResult draw(Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack used, int water, ItemStack back, SoundEvent sound) {
        if (!level.isClientSide()) {
            level.setBlock(pos, level.getBlockState(pos).setValue(LEVEL, water), Block.UPDATE_ALL);
            player.setItemInHand(hand, ItemUtils.createFilledResult(used, player, back));
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    /** Called by its block entity when rain has filled another third. */
    static void filled(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getValue(LEVEL) < 3) level.setBlock(pos, state.setValue(LEVEL, state.getValue(LEVEL) + 1), Block.UPDATE_ALL);
    }
}
