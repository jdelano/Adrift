package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.raft.RaftEntity;
import dev.adrift.story.Radar;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import org.jspecify.annotations.Nullable;

/**
 * What this game's direction finder screen knows of the radar ({@link Radar.Scan}, sent while it's open), and the blips
 * as the screen draws them: round the raft the player stands on, from where it is this frame, turned so straight up is
 * the way it points (off a raft, round where the finder is, north up).
 */
@EventBusSubscriber(modid = Adrift.MODID, value = Dist.CLIENT)
public final class RadarClient {
    private static Radar.@Nullable Scan last;

    private RadarClient() {}

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(Radar.Scan.TYPE, (scan, context) -> last = scan);
    }

    public static Radar.@Nullable Scan last() {
        return last;
    }

    /** Forgets the last scan (a screen closed, or another opened). */
    public static void clear() {
        last = null;
    }

    /** A blip seen: what it is, its distance in blocks, and its bearing from straight up, clockwise, in radians. */
    public record Seen(Radar.Blip blip, double distance, double angle, boolean tuned) {}

    /** Where the radar's middle is and which way is up (a bearing: 0 north, clockwise, in degrees). */
    public record View(double x, double z, double heading, boolean aboard) {}

    /** The radar's middle and heading this frame: the raft the player's aboard, or where the finder was. */
    public static @Nullable View view(Minecraft mc, float partial) {
        if (last == null || mc.player == null || mc.level == null) return null;
        for (RaftEntity raft : mc.level.getEntitiesOfClass(RaftEntity.class, mc.player.getBoundingBox().inflate(24))) {
            if (!raft.isAboard(mc.player.position(), raft.position(), raft.getYRot())) continue;
            Vec3 at = raft.getPosition(partial);
            Vec3 ahead = raft.ahead(Mth.rotLerp(partial, raft.yRotO, raft.getYRot()));
            return new View(at.x, at.z, Math.toDegrees(Math.atan2(ahead.x, -ahead.z)), true);
        }
        return new View(last.x() + 0.5, last.z() + 0.5, 0, false);
    }

    /** The blips as seen from a view. */
    public static List<Seen> seen(View view) {
        List<Seen> seen = new ArrayList<>();
        if (last == null) return seen;
        for (Radar.Blip blip : last.blips()) {
            double dx = blip.x() + 0.5 - view.x(), dz = blip.z() + 0.5 - view.z();
            double bearing = Math.toDegrees(Math.atan2(dx, -dz));
            double off = Math.toRadians(bearing - view.heading());
            seen.add(new Seen(blip, Math.sqrt(dx * dx + dz * dz), Math.atan2(Math.sin(off), Math.cos(off)),
                    blip.kind() < Radar.STORM && blip.station() >= 0 && blip.station() == last.tuned()));
        }
        return seen;
    }
}
