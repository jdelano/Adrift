package dev.adrift.story;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A keeper's vault's nine slots (a dispenser's, shown with the dispenser's screen). See {@link KeeperVaultBlock}. */
public class KeeperVaultBlockEntity extends DispenserBlockEntity {
    public KeeperVaultBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.KEEPER_VAULT_ENTITY.get(), pos, state);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.adrift.keeper_vault");
    }
}
