package dev.adrift.mixin;

import dev.adrift.raft.RaftReach;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A player's reach to a block in the hold is measured to where that block is on the ocean, so a raft's furnace or chest
 * stays open while the player stands by it on the deck (menus check reach every tick). See {@link RaftReach}.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    /**
     * A player crouching on a raft's deck: the server doesn't hold them back from its edge (its raft's parts don't stop
     * players, so it would find no ground under them, only the sea, and undo each step their game carries them with the
     * raft); their own game does, against its parts.
     */
    @Inject(method = "maybeBackOffFromEdge", at = @At("HEAD"), cancellable = true)
    private void adrift$deckEdgeIsTheClients(net.minecraft.world.phys.Vec3 delta, net.minecraft.world.entity.MoverType type,
            CallbackInfoReturnable<net.minecraft.world.phys.Vec3> cir) {
        if ((Object) this instanceof net.minecraft.server.level.ServerPlayer player && dev.adrift.raft.RaftEntity.onDeck(player)) cir.setReturnValue(delta);
    }

    @Inject(method = "isWithinBlockInteractionRange", at = @At("HEAD"), cancellable = true)
    private void adrift$reachIntoHold(BlockPos pos, double buffer, CallbackInfoReturnable<Boolean> cir) {
        Boolean within = RaftReach.within((Player) (Object) this, pos, buffer);
        if (within != null) cir.setReturnValue(within);
    }
}
