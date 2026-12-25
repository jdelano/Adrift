package dev.adrift.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.entity.PartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The server level's map of entity parts, for a raft to swap its collision parts when its shape changes (see RaftEntity). */
@Mixin(ServerLevel.class)
public interface ServerLevelAccessor {
    @Accessor("dragonParts")
    Int2ObjectMap<PartEntity<?>> adrift$dragonParts();
}
