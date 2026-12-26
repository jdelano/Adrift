package dev.adrift.survival;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The still (DESIGN, "The first hour": "a still turns seawater into fresh water over a fire"): a copper tank over a
 * firebox of its own, one block tall (John's calls: on a campfire it stood too high to see into, so it's a water tank
 * and a campfire crafted together; and its fire is fed driftwood through its side). It holds up to three bottles'
 * worth. Fill it with salt water (a bucket of seawater, bottles or cups of it), feed its fire (a driftwood boils one
 * batch; anything a furnace burns, for as long as it burns there) and in {@link #BOIL} ticks the batch is fresh; draw
 * it off with bottles, cups or, full, a bucket. The fire burns only while there's seawater to boil, as a furnace's
 * does, and it's drawn lit (LIT) while it does. Fresh water can go in too. Its water is drawn paler while it's salt.
 */
public class StillBlock extends BaseEntityBlock {
    public static final MapCodec<StillBlock> CODEC = simpleCodec(StillBlock::new);
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 3);
    public static final BooleanProperty FRESH = BooleanProperty.create("fresh");
    /** Whether its fire's burning (it has fuel, and seawater to boil). */
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    /** How much fuel its firebox takes: once it holds eight batches' worth, no more. */
    public static final int MAX_BATCHES = 8;
    /** How long a batch takes to boil fresh, in ticks: thirty seconds. */
    public static final int BOIL = 30 * 20;
    /** For the in-game test: a shorter boil. */
    public static Integer testBoil;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public StillBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0).setValue(FRESH, false).setValue(LIT, false));
    }

    @Override
    public MapCodec<StillBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL, FRESH, LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StillBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModRegistry.STILL_ENTITY.get(), StillBlockEntity::tick);
    }

    static int boilTicks() {
        return testBoil != null ? testBoil : BOIL;
    }

    /**
     * What a fuel item gives the still's fire, in ticks (John's call: its own fire, fed driftwood through its side): a
     * driftwood one batch, anything else that burns in a furnace as long as it burns there, or 0.
     */
    public static int fuelValue(Level level, ItemStack stack) {
        if (stack.is(ModRegistry.DRIFTWOOD.get())) return boilTicks();
        return level.fuelValues().burnDuration(stack);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int water = state.getValue(LEVEL);
        boolean fresh = state.getValue(FRESH);
        boolean freshBottle = stack.is(Items.POTION) && stack.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER);
        // Fuel for its fire, through its side.
        int fuel = fuelValue(level, stack);
        if (fuel > 0 && level.getBlockEntity(pos) instanceof StillBlockEntity still) {
            if (still.fuel() >= MAX_BATCHES * boilTicks()) {
                if (!level.isClientSide()) player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.adrift.still_full_of_fuel"));
                return InteractionResult.SUCCESS;
            }
            if (!level.isClientSide()) {
                still.addFuel(fuel);
                if (!player.hasInfiniteMaterials()) stack.shrink(1);
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        // Cups pour in and dip out a level at a time, as bottles do.
        CupItem.Water cup = CupItem.of(stack);
        if (cup != CupItem.Water.NONE) {
            boolean freshCup = cup == CupItem.Water.FRESH;
            if (water >= 3 || water > 0 && fresh != freshCup) return InteractionResult.TRY_WITH_EMPTY_HAND;
            return fill(level, pos, player, hand, stack, water + 1, freshCup, CupItem.filled(CupItem.Water.NONE), SoundEvents.BOTTLE_EMPTY);
        }
        if (stack.is(ModRegistry.CUP.get())) {
            if (water == 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
            return fill(level, pos, player, hand, stack, water - 1, fresh, CupItem.filled(fresh ? CupItem.Water.FRESH : CupItem.Water.SALT), SoundEvents.BOTTLE_FILL);
        }
        if (stack.is(Items.WATER_BUCKET) || stack.is(ModRegistry.FRESH_WATER_BUCKET.get())) {
            if (water > 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
            return fill(level, pos, player, hand, stack, 3, !stack.is(Items.WATER_BUCKET), new ItemStack(Items.BUCKET), SoundEvents.BUCKET_EMPTY);
        }
        if (stack.is(ModRegistry.SALT_WATER_BOTTLE.get()) || freshBottle) {
            if (water >= 3 || water > 0 && fresh != freshBottle) return InteractionResult.TRY_WITH_EMPTY_HAND;
            return fill(level, pos, player, hand, stack, water + 1, freshBottle, new ItemStack(Items.GLASS_BOTTLE), SoundEvents.BOTTLE_EMPTY);
        }
        if (stack.is(Items.GLASS_BOTTLE)) {
            if (water == 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
            ItemStack drawn = fresh ? PotionContents.createItemStack(Items.POTION, Potions.WATER) : new ItemStack(ModRegistry.SALT_WATER_BOTTLE.get());
            return fill(level, pos, player, hand, stack, water - 1, fresh, drawn, SoundEvents.BOTTLE_FILL);
        }
        if (stack.is(Items.BUCKET)) {
            if (water < 3) return InteractionResult.TRY_WITH_EMPTY_HAND;
            ItemStack drawn = new ItemStack(fresh ? ModRegistry.FRESH_WATER_BUCKET.get() : Items.WATER_BUCKET);
            return fill(level, pos, player, hand, stack, 0, false, drawn, SoundEvents.BUCKET_FILL);
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** Sets the still's water, and swaps what the player used for what they get back. */
    private static InteractionResult fill(Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack used, int water, boolean fresh,
            ItemStack back, SoundEvent sound) {
        if (!level.isClientSide()) {
            level.setBlock(pos, level.getBlockState(pos).setValue(LEVEL, water).setValue(FRESH, water > 0 && fresh), Block.UPDATE_ALL);
            player.setItemInHand(hand, ItemUtils.createFilledResult(used, player, back));
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (level.getBlockEntity(pos) instanceof StillBlockEntity still) still.restart();
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        // Its fire: flames and smoke from the firebox, a crackle now and then; steam off the boiling water.
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 1.0, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.04, 0);
        }
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.2, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.01, 0);
        }
        if (random.nextInt(10) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 1.0F, false);
        }
    }

    /** Called by the block entity when a batch has boiled. */
    static void boiled(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(FRESH, true), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.8F, 1.2F);
    }
}
