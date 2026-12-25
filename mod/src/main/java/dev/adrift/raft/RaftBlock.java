package dev.adrift.raft;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One block of a raft under sail: where it sits relative to the helm (which is at 0, 0, 0), what it is, and its block
 * entity's data (a chest's contents, say), kept until the raft drops anchor.
 */
public record RaftBlock(BlockPos local, BlockState state, Optional<CompoundTag> data) {
    public static final Codec<RaftBlock> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(RaftBlock::local),
            BlockState.CODEC.fieldOf("state").forGetter(RaftBlock::state),
            CompoundTag.CODEC.optionalFieldOf("data").forGetter(RaftBlock::data)
    ).apply(instance, RaftBlock::new));
}
