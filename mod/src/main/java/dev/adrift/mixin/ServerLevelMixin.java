package dev.adrift.mixin;

import dev.adrift.hold.Hold;
import dev.adrift.hold.RaftWorld;
import dev.adrift.raft.RaftEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The hold's changes, passed to the rafts. Every block change and block entity update that would go to players goes
 * through sendBlockUpdated: in the hold, the raft it belongs to hears of it and tells its own players. Level events
 * (a block breaking, a door, a jukebox) are played again where the raft is on the ocean.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void adrift$holdChanged(BlockPos pos, BlockState old, BlockState current, int flags, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (level.dimension() != Hold.HOLD) return;
        RaftEntity ship = RaftWorld.get(level.getServer()).shipFor(pos);
        if (ship != null) ship.holdChanged(pos);
    }

    @Inject(method = "levelEvent", at = @At("HEAD"))
    private void adrift$levelEventAtSea(@Nullable Entity source, int type, BlockPos pos, int data, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (level.dimension() != Hold.HOLD) return;
        RaftEntity ship = RaftWorld.get(level.getServer()).shipFor(pos);
        if (ship != null) ship.level().levelEvent(null, type, BlockPos.containing(ship.holdToWorld(Vec3.atCenterOf(pos))), data);
    }
}
