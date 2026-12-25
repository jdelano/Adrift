package dev.adrift.raft;

import dev.adrift.hold.Hold;
import dev.adrift.hold.RaftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * What happens in the hold, carried out at sea. Nobody is ever in the hold, so a sound played there (a block placed, a
 * furnace door) plays where the raft is on the ocean instead, and anything that appears there (a broken block's drop,
 * experience, a machine's output thrown out) washes up on the raft, turned with it.
 */
public final class RaftEvents {
    private RaftEvents() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(RaftEvents::onSound);
        gameBus.addListener(RaftEvents::onJoin);
    }

    private static void onSound(PlayLevelSoundEvent.AtPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Hold.HOLD || event.getSound() == null) return;
        Vec3 at = event.getPosition();
        RaftEntity ship = RaftWorld.get(level.getServer()).shipFor(BlockPos.containing(at));
        if (ship == null) return;
        event.setCanceled(true);
        Vec3 there = ship.holdToWorld(at);
        ship.level().playSeededSound(null, there.x, there.y, there.z, event.getSound(), event.getSource(), event.getNewVolume(),
                event.getNewPitch(), level.getRandom().nextLong());
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Hold.HOLD || event.loadedFromDisk()) return;
        Entity entity = event.getEntity();
        if (entity instanceof Player) return;
        RaftEntity ship = RaftWorld.get(level.getServer()).shipFor(entity.blockPosition());
        if (ship == null || !(ship.level() instanceof ServerLevel sea)) return;
        Entity washed = entity.getType().create(sea, EntitySpawnReason.DIMENSION_TRAVEL);
        if (washed == null) return;
        washed.restoreFrom(entity);
        Vec3 at = ship.holdToWorld(entity.position());
        Vec3 motion = entity.getDeltaMovement();
        washed.snapTo(at.x, at.y, at.z, entity.getYRot() + ship.getYRot(), entity.getXRot());
        washed.setDeltaMovement(RaftEntity.toWorld(motion.x, motion.y, motion.z, ship.getYRot()));
        sea.addFreshEntity(washed);
        event.setCanceled(true);
    }
}
