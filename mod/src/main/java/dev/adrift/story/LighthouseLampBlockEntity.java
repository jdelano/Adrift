package dev.adrift.story;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A lighthouse's lamp, for its beam (drawn by {@code client/LampRenderer} while it's lit): it holds nothing. */
public class LighthouseLampBlockEntity extends BlockEntity {
    public LighthouseLampBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.LIGHTHOUSE_LAMP_ENTITY.get(), pos, state);
    }
}
