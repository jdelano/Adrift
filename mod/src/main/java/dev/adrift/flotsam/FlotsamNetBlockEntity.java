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

    /** For what works as a net does (the fish trap: survival/FishTrapBlockEntity). */
    protected FlotsamNetBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.adrift.flotsam_net");
    }

    /** What's caught, up to four kinds, to draw lying on top of the net (client/FlotsamNetRenderer). */
    public java.util.List<net.minecraft.world.item.ItemStack> shown() {
        java.util.List<net.minecraft.world.item.ItemStack> shown = new java.util.ArrayList<>();
        for (net.minecraft.world.item.ItemStack stack : getItems()) {
            if (stack.isEmpty() || shown.stream().anyMatch(s -> net.minecraft.world.item.ItemStack.isSameItem(s, stack))) continue;
            shown.add(stack);
            if (shown.size() == 4) break;
        }
        return shown;
    }

    /** Its contents go to clients when they change, so what's caught shows on top (on a raft too: hold/ServerLevelMixin). */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
