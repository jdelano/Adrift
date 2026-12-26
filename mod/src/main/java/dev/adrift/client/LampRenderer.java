package dev.adrift.client;

import com.mojang.blaze3d.vertex.PoseStack;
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
 * A relit lighthouse's beam: a pillar of warm lamp light from the lamp up into the sky, drawn as Minecraft draws a
 * beacon's and widening with distance as a beacon's does, so a lit light is seen from as far as the world is drawn
 * (DESIGN, "The lighthouses": a goal you can see from far off, and, all nine lit, the road home).
 */
public class LampRenderer implements BlockEntityRenderer<LighthouseLampBlockEntity, LampRenderer.State> {
    /** The lamp light's colour: a warm white. */
    private static final int LIGHT = 0xFFFFE9B0;

    public static class State extends BlockEntityRenderState {
        boolean lit;
        float animationTime;
        float radiusScale;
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
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.lit) return;
        BeaconRenderer.submitBeaconBeam(poseStack, collector, BeaconRenderer.BEAM_LOCATION, 1, state.animationTime, 1, BeaconRenderer.MAX_RENDER_Y,
                LIGHT, 0.3F * state.radiusScale, 0.45F * state.radiusScale);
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
        return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, BeaconRenderer.MAX_RENDER_Y, pos.getZ() + 1);
    }
}
