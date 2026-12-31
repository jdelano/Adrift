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
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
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
    public static void onRegisterScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
        event.register(ModRegistry.INFUSER_MENU.get(), InfuserScreen::new);
        event.register(ModRegistry.DIRECTION_FINDER_MENU.get(), DirectionFinderScreen::new);
        event.register(ModRegistry.COMBINATION_LOCK_MENU.get(), CombinationLockScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModRegistry.RAFT.get(), RaftRenderer::new);
        event.registerEntityRenderer(ModRegistry.FLOTSAM.get(), FlotsamRenderer::new);
        event.registerEntityRenderer(ModRegistry.HOOK.get(), HookRenderer::new);
        event.registerBlockEntityRenderer(ModRegistry.LIGHTHOUSE_LAMP_ENTITY.get(), context -> new LampRenderer());
        event.registerBlockEntityRenderer(ModRegistry.WIND_CHARGER_ENTITY.get(), ChargerRenderer::new);
        event.registerBlockEntityRenderer(ModRegistry.FLOTSAM_NET_ENTITY.get(), FlotsamNetRenderer::new);
        event.registerBlockEntityRenderer(ModRegistry.FISH_TRAP_ENTITY.get(), FlotsamNetRenderer::new);
        event.registerEntityRenderer(ModRegistry.SCARBACK.get(), ScarbackRenderer::new);
        event.registerEntityRenderer(ModRegistry.GNAWFIN.get(), GnawfinRenderer::new);
        event.registerEntityRenderer(ModRegistry.SCENE_CAMERA.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
    }

    /** Each hand's height as it's drawn, for the hook's line (HookRenderer). */
    @SubscribeEvent
    public static void onRenderHand(net.neoforged.neoforge.client.event.RenderHandEvent event) {
        HookRenderer.HAND_DOWN[event.getHand().ordinal()] = event.getEquipProgress();
    }

    @SubscribeEvent
    public static void onRegisterItemProperties(net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent event) {
        event.register(Adrift.id("hook_out"), HookOut.MAP_CODEC);
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ScarbackModel.LAYER, ScarbackModel::createBodyLayer);
        event.registerLayerDefinition(GnawfinModel.LAYER, GnawfinModel::createBodyLayer);
    }

    /** Changes to a raft's blocks, from the server. */
    @SubscribeEvent
    public static void onRegisterPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(RaftNet.Blocks.TYPE, (blocks, context) -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level != null && level.getEntity(blocks.ship()) instanceof RaftEntity ship) ship.applyChanges(blocks.full(), blocks.changes());
        });
        // Taken to a raft far off: say again once its deck here is loaded (a second at least).
        event.register(RaftNet.Reboard.TYPE, (reboard, context) -> {
            boardedAs = null;
            reboardWait = 20;
        });
    }

    /** The raft this client's player was steering last tick, if any. */
    private static RaftEntity steering;
    /** The player this client last told the server has loaded with a deck beside it (a new one at each join and respawn). */
    private static LocalPlayer boardedAs;
    /** Ticks left before saying so, after being taken to a raft far off. */
    private static int reboardWait;
    /** Ticks since this client said so, or -1 if it hasn't yet for this player. */
    private static int sinceBoarded = -1;

    /** Ticks since this client told the server it has loaded with a deck beside it, or -1 if it hasn't yet. */
    public static int sinceBoarded() {
        return sinceBoarded;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        // Letting go of the wheel: the server puts the player behind the helm where its raft is, a little ahead of where
        // this client draws it, so put them behind the helm here. Not if they're somewhere else altogether: taken off the
        // helm by a teleport (a command, a pearl), they'd be pulled back aboard.
        if (player != null && steering != null && !player.isPassenger() && !steering.isRemoved() && steering.level() == player.level()
                && player.position().distanceToSqr(steering.seat()) < 3 * 3) {
            player.setPos(steering.seat());
        }
        steering = player != null && player.getVehicle() instanceof RaftEntity raft ? raft : null;
        // Joining or respawning: once the world has loaded and a raft beside the player has its blocks, say so, and the
        // server stops holding the player on its deck (hold/RaftWorld).
        if (player != boardedAs) sinceBoarded = -1;
        else if (sinceBoarded >= 0) sinceBoarded++;
        // The deck is there once the player's chunk is loaded here and a raft beside them has its blocks and its collision
        // parts round it (they move with it only as it ticks, which it doesn't until its chunk is loaded: taken far off, the
        // raft is known here before its deck is); and a second at least after being taken to a raft far off.
        if (reboardWait > 0) reboardWait--;
        if (player != null && player != boardedAs && player.connection.hasClientLoaded() && reboardWait == 0
                && player.level().hasChunkAt(player.blockPosition())
                && !player.level().getEntitiesOfClass(RaftEntity.class, player.getBoundingBox().inflate(32), raft -> !raft.grid().isEmpty()
                        && java.util.Arrays.stream(raft.getParts()).anyMatch(part -> part.active() && part.distanceToSqr(raft) < (raft.radius() + 4) * (raft.radius() + 4)))
                .isEmpty()) {
            boardedAs = player;
            sinceBoarded = 0;
            ClientPacketDistributor.sendToServer(new RaftNet.Boarded());
        }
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
