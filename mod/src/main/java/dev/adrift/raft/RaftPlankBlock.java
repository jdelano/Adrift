package dev.adrift.raft;

import com.mojang.serialization.MapCodec;
import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A raft plank, which the eel bites (John's call): each bite leaves its marks (DAMAGE 1 to 3), and a fourth breaks the
 * plank off (see {@code predator/Scarback}). An eel driven off leaves its bites behind. The hammer mends a bitten plank,
 * at a driftwood a bite, from the player's inventory.
 */
public class RaftPlankBlock extends Block {
    public static final MapCodec<RaftPlankBlock> CODEC = simpleCodec(RaftPlankBlock::new);
    public static final int MAX_DAMAGE = 3;
    public static final IntegerProperty DAMAGE = IntegerProperty.create("damage", 0, MAX_DAMAGE);

    public RaftPlankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DAMAGE, 0));
    }

    @Override
    protected MapCodec<RaftPlankBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DAMAGE);
    }

    /** Mending a bitten plank with the hammer: a driftwood for each bite. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int damage = state.getValue(DAMAGE);
        // An iron nugget bolts it over into a reinforced raft plank the eel can't bite (John's call: upgraded planks).
        if (stack.is(net.minecraft.world.item.Items.IRON_NUGGET)) {
            if (!level.isClientSide()) {
                level.setBlock(pos, ModRegistry.REINFORCED_RAFT_PLANK.get().defaultBlockState(), Block.UPDATE_ALL);
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.CHAIN_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.8F);
                stack.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }
        if (!stack.is(ModRegistry.HAMMER.get()) || damage == 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!player.hasInfiniteMaterials()) {
            if (player.getInventory().countItem(ModRegistry.DRIFTWOOD.get()) < damage) {
                player.sendOverlayMessage(Component.translatable("message.adrift.mend_needs", damage));
                return InteractionResult.SUCCESS;
            }
            ContainerHelper.clearOrCountMatchingItems(player.getInventory(), item -> item.is(ModRegistry.DRIFTWOOD.get()), damage, false);
            stack.hurtAndBreak(1, player, hand);
        }
        level.setBlock(pos, state.setValue(DAMAGE, 0), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.2F, 1.8F);
        return InteractionResult.SUCCESS;
    }
}
