package dev.adrift.client;

import dev.adrift.Adrift;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The fog round the Third Light while she's dark (Oren Sallow's logbook: "The fog since the fall smells of struck matches:
 * smoke from whatever's still burning on the high ground"): from {@link #OUTER} blocks off her it closes in, to
 * {@link #VIEW} blocks of sight within {@link #INNER}, smoke-grey; lit, it lifts. Where she stands, and whether she burns,
 * come with the road ({@link RoadClient}). Her fog bell's ringing is the way in (story/Lights).
 */
@EventBusSubscriber(modid = Adrift.MODID, value = Dist.CLIENT)
public final class ThirdFog {
    public static final float OUTER = 170, INNER = 80, VIEW = 32;
    private static final float RED = 0.62F, GREEN = 0.60F, BLUE = 0.56F;

    private ThirdFog() {}

    /** How thick the fog is where this game's camera is, 0 to 1. */
    public static float thickness() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.OVERWORLD || !RoadClient.thirdDark()) return 0;
        var camera = mc.gameRenderer.getMainCamera().position();
        double dx = camera.x - RoadClient.thirdX(), dz = camera.z - RoadClient.thirdZ();
        float distance = (float) Math.sqrt(dx * dx + dz * dz);
        float f = Mth.clamp((OUTER - distance) / (OUTER - INNER), 0, 1);
        return f * f * (3 - 2 * f);
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (event.getType() != FogType.ATMOSPHERIC) return;
        float thick = thickness();
        if (thick <= 0.005F) return;
        FogData fog = event.getFogData();
        event.setFarPlaneDistance(closeIn(event.getFarPlaneDistance(), VIEW, thick));
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), Mth.lerp(thick, event.getNearPlaneDistance(), -4.0F)));
        fog.skyEnd = closeIn(fog.skyEnd, VIEW * 1.5F, thick);
        fog.cloudEnd = closeIn(fog.cloudEnd, VIEW * 2.0F, thick);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float thick = thickness();
        if (thick <= 0.005F) return;
        event.setRed(Mth.lerp(thick, event.getRed(), RED));
        event.setGreen(Mth.lerp(thick, event.getGreen(), GREEN));
        event.setBlue(Mth.lerp(thick, event.getBlue(), BLUE));
    }

    /** A distance drawn in toward a nearer one, evenly in its logarithm (never pushed out further). */
    private static float closeIn(float from, float to, float t) {
        if (from <= to) return from;
        return (float) Math.exp(Mth.lerp(t, (float) Math.log(from), (float) Math.log(to)));
    }
}
