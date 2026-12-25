package dev.adrift.raft;

import dev.adrift.hold.Hold;
import dev.adrift.hold.RaftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Finding a raft's ship from its hold, and measuring a player's reach into the hold (see the Player mixin). */
public final class RaftReach {
    private RaftReach() {}

    /**
     * Whether a player can reach a hold position, measured to where its block is on the ocean; null for a position
     * that isn't in the hold, which the game measures as usual.
     */
    public static @Nullable Boolean within(Player player, BlockPos pos, double buffer) {
        if (!Hold.isHoldPos(pos)) return null;
        RaftEntity ship = shipFor(player, pos);
        // A player is in the hold only for a moment, while something is done to the raft's blocks for them.
        if (ship == null || ship.level() != player.level() && player.level().dimension() != Hold.HOLD) return false;
        Vec3 at = ship.holdToWorld(Vec3.atCenterOf(pos));
        double range = player.blockInteractionRange() + buffer + 0.5;
        return at.distanceToSqr(player.getEyePosition()) < range * range;
    }

    /** The ship whose hold holds {@code holdPos}, as the player's side of the game knows it. */
    public static @Nullable RaftEntity shipFor(Player player, BlockPos holdPos) {
        if (player.level() instanceof ServerLevel level) return RaftWorld.get(level.getServer()).shipFor(holdPos);
        int raft = Hold.raftAt(holdPos);
        if (raft < 0) return null;
        for (RaftEntity ship : player.level().getEntitiesOfClass(RaftEntity.class, new AABB(player.blockPosition()).inflate(64))) {
            if (ship.raft() == raft) return ship;
        }
        return null;
    }
}
