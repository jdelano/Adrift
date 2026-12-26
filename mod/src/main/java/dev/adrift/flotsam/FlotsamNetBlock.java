package dev.adrift.flotsam;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A flotsam net: set at a raft's edge, it catches the flotsam that drifts along that edge (see
 * {@link FlotsamEntity}), into its nine slots, while the crew's busy (DESIGN: "a net on the raft's edge catches flotsam
 * while you're busy"). Barrels are too big for it: hook those. Right-click to empty it.
 */
public class FlotsamNetBlock extends BaseEntityBlock {
    public static final MapCodec<FlotsamNetBlock> CODEC = simpleCodec(FlotsamNetBlock::new);

    public FlotsamNetBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<FlotsamNetBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FlotsamNetBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof FlotsamNetBlockEntity net) player.openMenu(net);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        Containers.updateNeighboursAfterDestroy(state, level, pos);
    }
}
