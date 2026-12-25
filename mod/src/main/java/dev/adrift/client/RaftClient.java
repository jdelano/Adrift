package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.raft.RaftEntity;
import dev.adrift.raft.RaftNet;
import dev.adrift.registry.ModRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/**
 * The raft on the client: its renderer, and carrying this client's own player along when the raft moves under them.
 *
 * <p>Players move themselves, so each client carries its own player. It does that after everything has ticked: the
 * player's own step and the raft's move both land in the same tick, so the player glides along with the raft instead of
 * jumping each tick.
 */
@EventBusSubscriber(modid = Adrift.MODID, value = Dist.CLIENT)
public final class RaftClient {
    private RaftClient() {}

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModRegistry.RAFT.get(), RaftRenderer::new);
    }

    /** Changes to a raft's blocks, from the server. */
    @SubscribeEvent
    public static void onRegisterPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(RaftNet.Blocks.TYPE, (blocks, context) -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level != null && level.getEntity(blocks.ship()) instanceof RaftEntity ship) ship.applyChanges(blocks.full(), blocks.changes());
        });
    }

    /** The raft this client's player was steering last tick, if any. */
    private static RaftEntity steering;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        // Letting go of the wheel: the server puts the player behind the helm where its raft is, a little ahead of where
        // this client draws it, so put them behind the helm here.
        if (player != null && steering != null && !player.isPassenger() && !steering.isRemoved() && steering.level() == player.level()) {
            player.setPos(steering.seat());
        }
        steering = player != null && player.getVehicle() instanceof RaftEntity raft ? raft : null;
        if (player != null && !player.isPassenger()) {
            for (RaftEntity.Motion motion : RaftEntity.CLIENT_MOTIONS) {
                if (motion.raft().level() != player.level() || !motion.raft().isAboard(player.position(), motion.oldPivot(), motion.oldYaw())) continue;
                Vec3 to = RaftEntity.carry(player.position(), motion.oldPivot(), motion.oldYaw(), motion.newPivot(), motion.newYaw());
                float turn = motion.newYaw() - motion.oldYaw();
                player.setPos(to);
                player.setYRot(player.getYRot() + turn);
                player.setYHeadRot(player.getYHeadRot() + turn);
                break;
            }
        }
        RaftEntity.CLIENT_MOTIONS.clear();
    }
}
