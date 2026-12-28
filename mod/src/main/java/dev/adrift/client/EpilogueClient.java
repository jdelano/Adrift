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
import dev.adrift.story.EpilogueCamera;
import dev.adrift.story.SceneCamera;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/**
 * The epilogue on the client (see {@code story/Epilogue}): whether it's on, with its fade and caption, shown by
 * {@link CutsceneScreen} (opened again if the game closes it, as it does on loading the scene's dimension, which is kept
 * black meanwhile); the HUD hidden while it's on; the quake's shaking camera; and the camera itself, put where its path
 * says ({@code story/EpilogueCamera}) every frame, by this game's own clock, eased toward the server's, so the shot glides
 * however the server or the connection is doing (John: "smooth as silk").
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
    /** The camera's path: whether there is one, the scene's origin, and the scene's clock here and as the server last said. */
    private static boolean pathOn;
    private static int pathX, pathY, pathZ;
    private static double sceneTime, syncTick, rate = 1;
    private static long syncNanos, frameNanos;
    private static EpilogueCamera.Pose lastPose;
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
                pathOn = false;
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
        event.register(Epilogue.Path.TYPE, (path, context) -> {
            long now = System.nanoTime();
            if (!pathOn) {
                sceneTime = path.tick();
                frameNanos = now;
                rate = 1;
            }
            pathOn = true;
            pathX = path.x();
            pathY = path.y();
            pathZ = path.z();
            syncTick = path.tick();
            syncNanos = now;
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
        keepCamera(mc);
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

    /** The scene's time here, for the in-game test (or -1 with no path). */
    public static double sceneTime() {
        return pathOn ? sceneTime : -1;
    }

    /** For the in-game test: when the last frame's camera was worked out (nanoseconds), and where it was put. */
    public static double[] lastFrame() {
        return lastPose == null || !pathOn ? null : new double[] {frameNanos, lastPose.x(), lastPose.y(), lastPose.z(), sceneTime};
    }

    /** Looking through anything but the scene's camera while there's a path (the server's word on it lost or late): through it. */
    private static void keepCamera(Minecraft mc) {
        if (!pathOn || mc.level == null || mc.getCameraEntity() instanceof SceneCamera) return;
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof SceneCamera found) {
                mc.setCameraEntity(found);
                return;
            }
        }
    }

    /**
     * Each frame, as the camera is set up (this event comes just before it reads where its entity is): the scene's clock
     * moved on by the real time since the last frame (a little faster or slower, never a jump, to stay with the server's),
     * and the camera's entity put exactly where its path is then, now and in the frame before (so nothing is interpolated
     * between ticks), looking exactly its way (no rounding of its angles).
     */
    private static boolean film(ViewportEvent.ComputeCameraAngles event) {
        if (!pathOn || !(event.getCamera().entity() instanceof SceneCamera camera)) {
            lastPose = null;
            return false;
        }
        long now = System.nanoTime();
        double elapsed = Math.min(5, (now - frameNanos) / 50_000_000.0);
        frameNanos = now;
        // How fast this game's clock runs: real time, nudged toward where the server's clock should be by now, the nudge
        // itself eased in over a second or so, so the camera's speed never changes from one frame to the next.
        double server = syncTick + (now - syncNanos) / 50_000_000.0;
        double wanted = Mth.clamp(1 + (server - sceneTime) / 80, 0.85, 1.15);
        rate += (wanted - rate) * Math.min(1, elapsed / 25);
        sceneTime = Math.min(Epilogue.END, sceneTime + elapsed * rate);
        EpilogueCamera.Pose pose = EpilogueCamera.at(pathX, pathY, pathZ, sceneTime);
        lastPose = pose;
        // Its feet below the path by its eye's height, so its eye is on the path.
        camera.setPos(pose.x(), pose.y() - SceneCamera.EYE, pose.z());
        camera.xo = pose.x();
        camera.yo = pose.y() - SceneCamera.EYE;
        camera.zo = pose.z();
        camera.setYRot(pose.yaw());
        camera.yRotO = pose.yaw();
        camera.setXRot(pose.pitch());
        camera.xRotO = pose.pitch();
        event.setYaw(pose.yaw());
        event.setPitch(pose.pitch());
        return true;
    }

    /** The epilogue's camera filmed (see {@link #film}), and the quake's view jolting about, dying away. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        film(event);
        if (shakeTicks <= 0) return;
        float k = shakeStrength * Math.min(1, shakeTicks / (float) Math.max(1, shakeTotal) * 1.6F);
        event.setYaw(event.getYaw() + (RANDOM.nextFloat() - 0.5F) * 2.4F * k);
        event.setPitch(event.getPitch() + (RANDOM.nextFloat() - 0.5F) * 2.0F * k);
        event.setRoll(event.getRoll() + (RANDOM.nextFloat() - 0.5F) * 3.0F * k);
    }
}
