package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A lighthouse's tower door (John's call: a chain of tasks on each island; the First's starts with its tower locked):
 * locked until its keeper's key, a {@link ModRegistry#TOWER_KEY}, is turned in it (the key stays in the lock), then an
 * iron door like any other, opened and shut by hand. It can't be broken, and no redstone opens it while it's locked.
 */
public class KeeperDoorBlock extends DoorBlock {
    public static final MapCodec<KeeperDoorBlock> CODEC = simpleCodec(KeeperDoorBlock::new);
    public static final BooleanProperty LOCKED = BooleanProperty.create("locked");

    public KeeperDoorBlock(Properties properties) {
        super(BlockSetType.IRON, properties);
        registerDefaultState(defaultBlockState().setValue(LOCKED, true));
    }

    @Override
    public MapCodec<KeeperDoorBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LOCKED);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!state.getValue(LOCKED) || !stack.is(ModRegistry.TOWER_KEY.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level instanceof ServerLevel) {
            // Both halves unlocked and open; the key stays in the lock.
            BlockPos other = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            level.setBlock(pos, state.setValue(LOCKED, false).setValue(OPEN, true), Block.UPDATE_ALL);
            BlockState there = level.getBlockState(other);
            if (there.is(this)) level.setBlock(other, there.setValue(LOCKED, false).setValue(OPEN, true), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.8F);
            level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 1.4F);
            stack.consume(1, player);
            player.sendOverlayMessage(Component.translatable("message.adrift.door_unlocked"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(LOCKED)) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("message.adrift.door_locked"));
                level.playSound(null, pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.6F, 1.6F);
            }
            return InteractionResult.SUCCESS;
        }
        // Unlocked, it opens and shuts by hand (an iron door, otherwise, needs redstone).
        setOpen(player, level, state, pos, !state.getValue(OPEN));
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (state.getValue(LOCKED)) return;
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
    }
}
