package dev.adrift.survival;

import dev.adrift.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A rain catcher's time in the rain since it last filled a third (see {@link RainCatcherBlock}). */
public class RainCatcherBlockEntity extends BlockEntity {
    private int rained;

    public RainCatcherBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.RAIN_CATCHER_ENTITY.get(), pos, state);
    }

    static void tick(Level level, BlockPos pos, BlockState state, RainCatcherBlockEntity catcher) {
        if (state.getValue(RainCatcherBlock.LEVEL) >= 3 || !rainedOn((ServerLevel) level, pos)) return;
        if (++catcher.rained >= RainCatcherBlock.fillTicks()) {
            catcher.rained = 0;
            RainCatcherBlock.filled((ServerLevel) level, pos, state);
        }
        if (catcher.rained % 20 == 0) catcher.setChanged();
    }

    /**
     * Whether rain falls on it: in the world, as on anything; on a raft (its blocks are in the hold, which has no sky),
     * when it rains where the raft is and nothing of the raft is over it.
     */
    static boolean rainedOn(ServerLevel level, BlockPos pos) {
        if (level.dimension() != dev.adrift.hold.Hold.HOLD) return level.isRainingAt(pos.above());
        dev.adrift.raft.RaftEntity ship = dev.adrift.hold.RaftWorld.get(level.getServer()).shipFor(pos);
        if (ship == null) return false;
        for (int y = pos.getY() + 1; y <= ship.origin().getY() + dev.adrift.hold.Hold.ABOVE; y++) {
            if (!level.getBlockState(new BlockPos(pos.getX(), y, pos.getZ())).isAir()) return false;
        }
        BlockPos local = pos.subtract(ship.origin());
        net.minecraft.world.phys.Vec3 at = ship.localToWorld(new net.minecraft.world.phys.Vec3(local.getX(), local.getY() + 1, local.getZ()));
        ServerLevel sea = (ServerLevel) ship.level();
        BlockPos above = BlockPos.containing(at);
        int top = sea.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, above.getX(), above.getZ());
        return sea.isRainingAt(new BlockPos(above.getX(), Math.max(above.getY(), top), above.getZ()));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        rained = input.getIntOr("Rained", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Rained", rained);
    }
}
