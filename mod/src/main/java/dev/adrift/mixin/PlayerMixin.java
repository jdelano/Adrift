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
    @Inject(method = "isWithinBlockInteractionRange", at = @At("HEAD"), cancellable = true)
    private void adrift$reachIntoHold(BlockPos pos, double buffer, CallbackInfoReturnable<Boolean> cir) {
        Boolean within = RaftReach.within((Player) (Object) this, pos, buffer);
        if (within != null) cir.setReturnValue(within);
    }
}
