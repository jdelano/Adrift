package dev.adrift.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.adrift.flotsam.FlotsamEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** Flotsam as its item lying on the water, bobbing and slowly turning; a barrel as a barrel, half under. */
public class FlotsamRenderer extends EntityRenderer<FlotsamEntity, FlotsamRenderer.State> {
    private final ItemModelResolver items;

    public FlotsamRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemModelResolver();
        this.shadowRadius = 0;
    }

    public static class State extends ItemClusterRenderState {
        float bobOffset;
        float yaw;
        boolean barrel;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FlotsamEntity entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.extractItemGroupRenderState(entity, entity.getItem(), items);
        state.bobOffset = entity.bobOffset;
        state.yaw = entity.getYRot();
        state.barrel = entity.isBarrel();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) return;
        poseStack.pushPose();
        float bob = Mth.sin(state.ageInTicks / 12.0F + state.bobOffset) * 0.04F;
        poseStack.translate(0, 0.1F + bob, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yaw + state.ageInTicks * 0.3F));
        float rock = Mth.sin(state.ageInTicks / 15.0F + state.bobOffset) * 8;
        if (state.barrel) {
            // Half under, tipped on its side, rolling a little.
            poseStack.translate(0, -0.2F, 0);
            poseStack.mulPose(Axis.ZP.rotationDegrees(90 + rock));
            poseStack.scale(2.4F, 2.4F, 2.4F);
        } else {
            // Lying on the water, rocking, half as big again as a dropped item so it shows from the raft.
            poseStack.mulPose(Axis.XP.rotationDegrees(90 + rock));
            poseStack.scale(1.5F, 1.5F, 1.5F);
        }
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
