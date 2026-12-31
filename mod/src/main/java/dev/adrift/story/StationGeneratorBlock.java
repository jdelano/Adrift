package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import dev.adrift.survival.CupItem;
import dev.adrift.world.Lighthouses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A station's generator (the Second Light's, Ida Vell's: "the generator's salted up and the spare cells flooded"), in the
 * engine house on her old quay, whose current runs up the line to her lamp ({@link LighthouseLampBlock#WIRED}). To run it
 * again, the salt flushed out of it with fresh water (a cup, a bottle, or a bucket all at once), a charged brine cell put in
 * it, and its starter pulled. Running, it tells the story the station has its current ({@link LightsState#powered}). It
 * can't be broken or carried off.
 */
public class StationGeneratorBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<StationGeneratorBlock> CODEC = simpleCodec(StationGeneratorBlock::new);
    /** How many flushes of fresh water it still wants. */
    public static final IntegerProperty SALT = IntegerProperty.create("salt", 0, 3);
    public static final BooleanProperty CELL = BooleanProperty.create("cell");
    public static final BooleanProperty RUNNING = BooleanProperty.create("running");

    public StationGeneratorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SALT, 3).setValue(CELL, false).setValue(RUNNING, false));
    }

    @Override
    protected MapCodec<StationGeneratorBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SALT, CELL, RUNNING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /** Whether a stack is fresh water: a cup of it, a water bottle, or a bucket of it. */
    private static boolean fresh(ItemStack stack) {
        if (CupItem.of(stack) == CupItem.Water.FRESH || stack.is(ModRegistry.FRESH_WATER_BUCKET.get())) return true;
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        return stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER);
    }

    private static boolean seawater(ItemStack stack) {
        return CupItem.of(stack) == CupItem.Water.SALT || stack.is(ModRegistry.SALT_WATER_BOTTLE.get()) || stack.is(Items.WATER_BUCKET);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(RUNNING)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (fresh(stack)) {
            if (state.getValue(SALT) == 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (level instanceof ServerLevel) {
                boolean bucket = stack.is(ModRegistry.FRESH_WATER_BUCKET.get());
                int salt = bucket ? 0 : state.getValue(SALT) - 1;
                level.setBlock(pos, state.setValue(SALT, salt), Block.UPDATE_ALL);
                if (!player.getAbilities().instabuild) {
                    ItemStack empty = bucket ? new ItemStack(Items.BUCKET) : stack.is(Items.POTION) ? new ItemStack(Items.GLASS_BOTTLE)
                            : new ItemStack(ModRegistry.CUP.get());
                    stack.shrink(1);
                    if (stack.isEmpty()) player.setItemInHand(hand, empty);
                    else if (!player.getInventory().add(empty)) player.drop(empty, false);
                }
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.2F);
                player.sendOverlayMessage(salt == 0 ? Component.translatable("message.adrift.generator_clean")
                        : Component.translatable("message.adrift.generator_flushed", salt));
            }
            return InteractionResult.SUCCESS;
        }
        if (seawater(stack)) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.adrift.generator_seawater"));
            return InteractionResult.SUCCESS;
        }
        if (stack.is(ModRegistry.BRINE_CELL.get())) {
            if (level instanceof ServerLevel) {
                if (state.getValue(CELL)) {
                    player.sendOverlayMessage(Component.translatable("message.adrift.generator_has_cell"));
                } else if (!BrineCellItem.charged(stack)) {
                    player.sendOverlayMessage(Component.translatable("message.adrift.generator_cell_spent"));
                } else {
                    level.setBlock(pos, state.setValue(CELL, true), Block.UPDATE_ALL);
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 1.4F);
                    player.sendOverlayMessage(Component.translatable("message.adrift.generator_cell_in"));
                }
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (state.getValue(RUNNING)) {
            player.sendOverlayMessage(Component.translatable("message.adrift.generator_running"));
        } else if (state.getValue(SALT) > 0) {
            player.sendOverlayMessage(Component.translatable("message.adrift.generator_salted", state.getValue(SALT)));
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6F, 0.6F);
        } else if (!state.getValue(CELL)) {
            player.sendOverlayMessage(Component.translatable("message.adrift.generator_no_cell"));
        } else {
            level.setBlock(pos, state.setValue(RUNNING, true), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.7F, 0.5F);
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 0.6F);
            player.sendSystemMessage(Component.translatable("message.adrift.generator_started"));
            int n = Lighthouses.near(server.getSeed(), pos);
            if (n >= 0) LightsState.get(server.getServer()).power(n);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(RUNNING)) return;
        // Its exhaust smoking, and its hum.
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.2, pos.getY() + 1.05, pos.getZ() + 0.5, 0, 0.05, 0);
        }
        if (random.nextInt(30) == 0) {
            level.playLocalSound(pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.5F, 0.6F + random.nextFloat() * 0.1F, false);
        }
    }
}
