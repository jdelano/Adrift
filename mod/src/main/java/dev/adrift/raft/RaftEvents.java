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
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.BedBlock;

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
        gameBus.addListener(RaftEvents::onUseBlock);
    }

    /**
     * Beds don't work on the raft yet: sleeping in one would put the sleeper at the bed's place in the hold, which in
     * the ocean's world is far out to sea. (A hammock that sleeps you on deck is planned; see DESIGN.md.)
     */
    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().dimension() != Hold.HOLD || !(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof BedBlock)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
        event.getEntity().sendOverlayMessage(Component.translatable("message.adrift.no_bed_aboard"));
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
        // A broken block's drop pops out sideways, as in Minecraft; from a block at the raft's edge, that took it over the
        // side and into the sea (John's still, which he couldn't pick up). Drops land on the raft where the block was.
        if (entity instanceof net.minecraft.world.entity.item.ItemEntity) motion = new Vec3(0, Math.max(0, motion.y), 0);
        washed.snapTo(at.x, at.y, at.z, entity.getYRot() + ship.getYRot(), entity.getXRot());
        washed.setDeltaMovement(RaftEntity.toWorld(motion.x, motion.y, motion.z, ship.getYRot()));
        sea.addFreshEntity(washed);
        event.setCanceled(true);
    }
}
