package dev.adrift.story;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The Fourth Light's wind charger's hub, for its blades (drawn turning by {@code client/ChargerRenderer}): it holds nothing saved. */
public class WindChargerBlockEntity extends BlockEntity {
    public WindChargerBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.WIND_CHARGER_ENTITY.get(), pos, state);
    }
}
