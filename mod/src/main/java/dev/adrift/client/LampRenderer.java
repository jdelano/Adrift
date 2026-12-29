package dev.adrift.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.adrift.story.LighthouseLampBlock;
import dev.adrift.story.LighthouseLampBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A relit lighthouse's beams. A pillar of warm lamp light from the lamp up into the sky, drawn as Minecraft draws a
 * beacon's and widening with distance as a beacon's does, so a lit light is seen from as far as the world is drawn
 * (DESIGN, "The lighthouses": a goal you can see from far off). And the lamp's turning beam, the same light laid on its
 * side, reaching out across the sea at the lamp's height: while the road is unfinished it sweeps round, a turn every
 * twenty seconds, each light at its own place in the turn; when all nine burn ("When the last lamp turns, look along the
 * beams. Where they meet is where we've gone"), every beam turns on at the same speed until it points at the Rise, and
 * holds there, so from any light its beam shows the way to the survivors ({@link RoadClient} knows which burn, and where
 * the Rise is).
 */
public class LampRenderer implements BlockEntityRenderer<LighthouseLampBlockEntity, LampRenderer.State> {
    /** The lamp light's colour: a warm white. */
    private static final int LIGHT = 0xFFFFE9B0;
    /** How far the turning beam reaches, in blocks, and how fast it turns (degrees a tick: a turn in twenty seconds). */
    public static final int REACH = 160;
    public static final float TURN = 360.0F / 400;

    public static class State extends BlockEntityRenderState {
        boolean lit;
        float animationTime;
        float radiusScale;
        float beamYaw;
    }

    /** Where a lamp's turning beam points now (a yaw, in degrees), turning it on from where it was. */
    public static float beamYaw(LighthouseLampBlockEntity lamp, double now) {
        var pos = lamp.getBlockPos();
        // Each light at its own place in the turn.
        float sweep = (float) ((now * TURN + Math.floorMod(pos.getX() * 31 + pos.getZ() * 17, 360)) % 360);
        if (!RoadClient.allLit()) {
            lamp.beamYaw = sweep;
        } else {
            float aim = (float) Math.toDegrees(Math.atan2(-(RoadClient.riseX() + 0.5 - pos.getX() - 0.5), RoadClient.riseZ() + 0.5 - pos.getZ() - 0.5));
            if (Float.isNaN(lamp.beamYaw)) lamp.beamYaw = aim;
            // The last lamp lit: on round the way it was turning until it faces the Rise, then still.
            float left = (float) Math.floorMod((long) Math.round((aim - lamp.beamYaw) * 1000), 360_000L) / 1000.0F;
            float step = (float) Math.max(0, Math.min(20, now - lamp.beamTime)) * TURN;
            lamp.beamYaw = left <= step ? aim : (lamp.beamYaw + step) % 360;
        }
        lamp.beamTime = now;
        return lamp.beamYaw;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LighthouseLampBlockEntity lamp, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(lamp, state, partialTicks, camera, breakProgress);
        state.lit = lamp.getBlockState().getValue(LighthouseLampBlock.LIT);
        state.animationTime = lamp.getLevel() != null ? Math.floorMod(lamp.getLevel().getGameTime(), 40) + partialTicks : 0;
        float distance = (float) camera.subtract(state.blockPos.getCenter()).horizontalDistance();
        var player = Minecraft.getInstance().player;
        state.radiusScale = player != null && player.isScoping() ? 1 : Math.max(1, distance / 96);
        if (state.lit && lamp.getLevel() != null) state.beamYaw = beamYaw(lamp, lamp.getLevel().getGameTime() + partialTicks);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.lit) return;
        BeaconRenderer.submitBeaconBeam(poseStack, collector, BeaconRenderer.BEAM_LOCATION, 1, state.animationTime, 1, BeaconRenderer.MAX_RENDER_Y,
                LIGHT, 0.3F * state.radiusScale, 0.45F * state.radiusScale);
        // The turning beam: the same light on its side, from the lamp's middle out along its yaw.
        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.beamYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(90));
        poseStack.translate(-0.5, 0, -0.5);
        BeaconRenderer.submitBeaconBeam(poseStack, collector, BeaconRenderer.BEAM_LOCATION, 1, state.animationTime, 1, REACH, LIGHT,
                0.4F * Math.min(3, state.radiusScale), 0.75F * Math.min(3, state.radiusScale));
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
    }

    @Override
    public boolean shouldRender(LighthouseLampBlockEntity lamp, Vec3 camera) {
        return Vec3.atCenterOf(lamp.getBlockPos()).multiply(1, 0, 1).closerThan(camera.multiply(1, 0, 1), getViewDistance());
    }

    @Override
    public AABB getRenderBoundingBox(LighthouseLampBlockEntity lamp) {
        var pos = lamp.getBlockPos();
        return new AABB(pos.getX() - REACH, pos.getY() - 2, pos.getZ() - REACH, pos.getX() + 1 + REACH, BeaconRenderer.MAX_RENDER_Y, pos.getZ() + 1 + REACH);
    }
}
