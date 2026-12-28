package dev.adrift.client;

import dev.adrift.Adrift;
import dev.adrift.story.Epilogue;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/**
 * The epilogue on the client (see {@code story/Epilogue}): whether it's on, with its fade and caption, shown by
 * {@link CutsceneScreen} (opened again if the game closes it, as it does on loading the scene's dimension, which is kept
 * black meanwhile); the HUD hidden while it's on; and the quake's shaking camera.
 */
@EventBusSubscriber(modid = Adrift.MODID, value = Dist.CLIENT)
public final class EpilogueClient {
    private static final RandomSource RANDOM = RandomSource.create();
    private static int shakeTicks, shakeTotal;
    private static float shakeStrength;
    private static boolean on, hidGui;
    static long since, fadeStart, captionStart, captionEnd;
    private static float fadeFrom, fadeTo;
    private static int fadeMillis = 1;
    static String caption = "", title = "", subtitle = "";
    static long titleStart, titleEnd;

    private EpilogueClient() {}

    static float fadeNow() {
        float f = Mth.clamp((Util.getMillis() - fadeStart) / (float) fadeMillis, 0, 1);
        return fadeFrom + (fadeTo - fadeFrom) * f;
    }

    /** Whether the cutscene is on (for the in-game test). */
    public static boolean on() {
        return on;
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(Epilogue.Cutscene.TYPE, (cutscene, context) -> {
            Minecraft mc = Minecraft.getInstance();
            if (cutscene.on()) {
                if (!on) {
                    on = true;
                    since = Util.getMillis();
                    hidGui = mc.options.hideGui;
                    caption = "";
                    title = "";
                }
                mc.options.hideGui = true;
                if (!(mc.screen instanceof CutsceneScreen)) mc.setScreen(new CutsceneScreen());
            } else if (on) {
                on = false;
                fadeFrom = fadeTo = 0;
                mc.options.hideGui = hidGui;
                if (mc.screen instanceof CutsceneScreen) mc.setScreen(null);
            }
        });
        event.register(Epilogue.Fade.TYPE, (fade, context) -> {
            fadeFrom = fadeNow();
            fadeTo = fade.to();
            fadeStart = Util.getMillis();
            fadeMillis = Math.max(1, fade.ticks() * 50);
        });
        event.register(Epilogue.Caption.TYPE, (said, context) -> {
            caption = said.text();
            captionStart = Util.getMillis();
            captionEnd = captionStart + said.ticks() * 50L;
        });
        event.register(Epilogue.Title.TYPE, (said, context) -> {
            title = said.title();
            subtitle = said.subtitle();
            titleStart = Util.getMillis();
            titleEnd = titleStart + said.ticks() * 50L;
        });
        event.register(Epilogue.Shake.TYPE, (shake, context) -> {
            shakeTicks = shakeTotal = shake.ticks();
            shakeStrength = shake.strength();
        });
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (shakeTicks > 0) shakeTicks--;
        Minecraft mc = Minecraft.getInstance();
        if (on && mc.level == null) {
            on = false;
            mc.options.hideGui = hidGui;
        }
        if (on && mc.screen == null && mc.level != null) {
            mc.options.hideGui = true;
            mc.setScreen(new CutsceneScreen());
        }
    }

    /** While it's on, any other screen (the one shown while the scene's dimension loads) is kept black. */
    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (on && !(event.getScreen() instanceof CutsceneScreen)) {
            event.getGuiGraphics().fill(0, 0, event.getScreen().width, event.getScreen().height, 0xFF000000);
        }
    }

    /** The quake: the view jolting about, dying away. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shakeTicks <= 0) return;
        float k = shakeStrength * Math.min(1, shakeTicks / (float) Math.max(1, shakeTotal) * 1.6F);
        event.setYaw(event.getYaw() + (RANDOM.nextFloat() - 0.5F) * 2.4F * k);
        event.setPitch(event.getPitch() + (RANDOM.nextFloat() - 0.5F) * 2.0F * k);
        event.setRoll(event.getRoll() + (RANDOM.nextFloat() - 0.5F) * 3.0F * k);
    }
}
