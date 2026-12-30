package dev.adrift.story;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A keeper's vault: locked fast (it can't be broken) until the island's puzzle is solved, then a nine-slot store with the
 * lens for the next light and the keeper's chart of where it stands (see {@link Lights}).
 */
public class KeeperVaultBlock extends BaseEntityBlock {
    public static final MapCodec<KeeperVaultBlock> CODEC = simpleCodec(KeeperVaultBlock::new);
    public static final BooleanProperty LOCKED = BooleanProperty.create("locked");

    public KeeperVaultBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LOCKED, true));
    }

    @Override
    public MapCodec<KeeperVaultBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOCKED);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KeeperVaultBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel) {
            if (state.getValue(LOCKED)) {
                player.sendOverlayMessage(Component.translatable("message.adrift.vault_locked"));
            } else if (level.getBlockEntity(pos) instanceof KeeperVaultBlockEntity vault) {
                player.openMenu(vault);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** The Fifth Light's vault opens to its key (see {@link Lights#unlockWithKey}). */
    @Override
    protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(dev.adrift.registry.ModRegistry.VAULT_KEY.get()) || !state.getValue(LOCKED)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level instanceof ServerLevel server) {
            if (Lights.unlockWithKey(server, pos)) stack.consume(1, player);
            else player.sendOverlayMessage(Component.translatable("message.adrift.key_wrong"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        Containers.updateNeighboursAfterDestroy(state, level, pos);
    }
}
