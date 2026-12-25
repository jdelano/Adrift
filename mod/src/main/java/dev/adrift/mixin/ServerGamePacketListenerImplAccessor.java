package dev.adrift.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The server's count of how long a player has been floating. A raft's deck isn't blocks, so a player standing on it over
 * open water looks to the server like a player flying, and would be kicked after four seconds; a raft under sail resets
 * the count for every player aboard (see RaftEntity).
 */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerImplAccessor {
    @Accessor("aboveGroundTickCount")
    void adrift$setAboveGroundTickCount(int ticks);
}
