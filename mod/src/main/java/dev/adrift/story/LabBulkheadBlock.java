package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The drowned observatory's lower lab, behind its bulkhead in the hall's wall (John's call: the ending is the survivors
 * and the observatory's data). Dr. Varga's pass, left in the hall's chest, unseals it: inside, the lab's readings (the
 * observatory's data, which tunes the Fault Resonator, and her account of them). Once it's open, someone who has lost
 * the data before the ending finds another copy on the lab's backup drive.
 */
public class LabBulkheadBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<LabBulkheadBlock> CODEC = simpleCodec(LabBulkheadBlock::new);
    public static final BooleanProperty SEALED = BooleanProperty.create("sealed");

    public LabBulkheadBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(SEALED, true));
    }

    @Override
    public MapCodec<LabBulkheadBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SEALED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModRegistry.OBSERVATORY_PASS.get()) || !state.getValue(SEALED)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) unseal(server, pos, state, serverPlayer);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;
        if (state.getValue(SEALED)) {
            player.sendOverlayMessage(Component.translatable("message.adrift.bulkhead_sealed"));
        } else if (!LightsState.get(server.getServer()).ended() && !holdsData(serverPlayer)) {
            give(serverPlayer, new ItemStack(ModRegistry.OBSERVATORY_DATA.get()));
            player.sendOverlayMessage(Component.translatable("message.adrift.lab_backup"));
        } else {
            player.sendOverlayMessage(Component.translatable("message.adrift.lab_empty"));
        }
        return InteractionResult.SUCCESS;
    }

    /** The pass swiped: the bulkhead opens, and the lab's readings are the player's. */
    public static void unseal(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        level.setBlock(pos, state.setValue(SEALED, false), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.2F, 0.6F);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 0.5F);
        give(player, new ItemStack(ModRegistry.OBSERVATORY_DATA.get()));
        give(player, Survivors.book("lab_readings"));
        player.sendSystemMessage(Component.translatable("message.adrift.lab_opened"));
        StoryProgress.award(player, "lower_lab");
    }

    private static boolean holdsData(ServerPlayer player) {
        return player.getInventory().countItem(ModRegistry.OBSERVATORY_DATA.get()) > 0;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack);
    }
}
