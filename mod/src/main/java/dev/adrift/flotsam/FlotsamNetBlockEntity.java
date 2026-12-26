package dev.adrift.flotsam;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A flotsam net's nine slots (a dispenser's, shown with the dispenser's screen). See {@link FlotsamNetBlock}. */
public class FlotsamNetBlockEntity extends DispenserBlockEntity {
    public FlotsamNetBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.FLOTSAM_NET_ENTITY.get(), pos, state);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.adrift.flotsam_net");
    }
}
