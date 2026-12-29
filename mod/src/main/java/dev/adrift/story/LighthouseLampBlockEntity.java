package dev.adrift.story;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A lighthouse's lamp, for its beams (drawn by {@code client/LampRenderer} while it's lit): it holds nothing saved; in a
 * player's game, which way its sweeping beam points, and when that was worked out.
 */
public class LighthouseLampBlockEntity extends BlockEntity {
    /** In a player's game: the sweeping beam's direction (degrees, as a yaw), and the game time it was worked out for. */
    public float beamYaw = Float.NaN;
    public double beamTime;

    public LighthouseLampBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.LIGHTHOUSE_LAMP_ENTITY.get(), pos, state);
    }
}
