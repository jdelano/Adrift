package dev.adrift.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Sets an entity's block position alone, without moving it (raft/RaftGraves). */
@Mixin(Entity.class)
public interface EntityAccessor {
    @Accessor("blockPosition")
    void adrift$setBlockPosition(BlockPos pos);
}
