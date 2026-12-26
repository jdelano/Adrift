package dev.adrift.mixin;

import dev.adrift.raft.RaftGraves;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Holds back Tombstone's message giving a raft grave's coordinates in the hold (raft/RaftGraves says "on the raft"). */
@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
    @Inject(method = "sendSystemMessage(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"), cancellable = true)
    private void adrift$hushHoldCoordinates(Component message, CallbackInfo info) {
        if (RaftGraves.hushed((ServerPlayer) (Object) this, message)) info.cancel();
    }
}
