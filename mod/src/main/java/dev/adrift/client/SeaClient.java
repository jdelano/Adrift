package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.raft.RaftEntity;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * A raft in a rough sea, as players see it (John's call: storms at sea): it rocks, rolling, pitching and heaving more the
 * rougher the sea ({@link RaftEntity#sea}, which the wind raises), drawn so by {@link RaftRenderer}; and the view of a player
 * aboard sways with it, gently (its deck under their feet stays level).
 */
@EventBusSubscriber(modid = Adrift.MODID, value = Dist.CLIENT)
public final class SeaClient {
    /** The most a hurricane's sea rolls the raft and pitches it (degrees), and heaves it (blocks). */
    private static final float ROLL = 5.0F, PITCH = 3.2F, HEAVE = 0.18F;
    /** How much of the rocking a player aboard feels in their view. */
    private static final float SWAY = 0.45F;

    private SeaClient() {}

    /** The rocking for a sea (0 to 1) at a time (game ticks): roll, pitch (degrees) and heave (blocks). */
    public static float[] rock(float sea, double time) {
        if (sea <= 0.01F) return new float[] {0, 0, 0};
        float roll = (float) (Math.sin(time * 0.105) * 0.8 + Math.sin(time * 0.31 + 0.7) * 0.2) * ROLL * sea;
        float pitch = (float) (Math.sin(time * 0.081 + 1.3) * 0.75 + Math.sin(time * 0.23 + 2.1) * 0.25) * PITCH * sea;
        float heave = (float) Math.sin(time * 0.127 + 0.4) * HEAVE * sea;
        return new float[] {roll, pitch, heave};
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getCameraEntity() != mc.player) return;
        for (RaftEntity raft : mc.level.getEntitiesOfClass(RaftEntity.class, mc.player.getBoundingBox().inflate(24))) {
            if (raft.sea() <= 0.01F || !raft.isAboard(mc.player.position(), raft.position(), raft.getYRot())) continue;
            float[] rock = rock(raft.sea(), mc.level.getGameTime() + event.getPartialTick());
            event.setRoll(event.getRoll() + rock[0] * SWAY);
            event.setPitch(event.getPitch() + rock[1] * SWAY * 0.5F);
            return;
        }
    }
}
