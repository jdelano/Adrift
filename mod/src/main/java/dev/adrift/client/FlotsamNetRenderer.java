package dev.adrift.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.adrift.flotsam.FlotsamNetBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A flotsam net's catch, lying on top of it (John's call: a net that's caught things shows some of them): up to four
 * kinds of what it holds, laid flat across its top as a campfire lays its food.
 */
public class FlotsamNetRenderer implements BlockEntityRenderer<FlotsamNetBlockEntity, FlotsamNetRenderer.State> {
    private final ItemModelResolver items;

    public FlotsamNetRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        List<ItemStackRenderState> caught = new ArrayList<>();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FlotsamNetBlockEntity net, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(net, state, partialTicks, camera, breakProgress);
        int seed = (int) net.getBlockPos().asLong();
        state.caught = new ArrayList<>();
        var shown = net.shown();
        for (int i = 0; i < shown.size(); i++) {
            ItemStackRenderState item = new ItemStackRenderState();
            items.updateForTopItem(item, shown.get(i), ItemDisplayContext.FIXED, net.getLevel(), null, seed + i);
            state.caught.add(item);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (int i = 0; i < state.caught.size(); i++) {
            ItemStackRenderState item = state.caught.get(i);
            if (item.isEmpty()) continue;
            poseStack.pushPose();
            // On the top face, each a little higher than the last so they don't flicker where they overlap.
            poseStack.translate(0.5F, 1.005F + i * 0.004F, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F * i - 20.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.translate(-0.2F, -0.2F, 0.0F);
            poseStack.scale(0.45F, 0.45F, 0.45F);
            item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
}
