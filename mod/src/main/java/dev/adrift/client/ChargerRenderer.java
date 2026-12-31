package dev.adrift.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.adrift.registry.ModRegistry;
import dev.adrift.story.FallenBladeBlock;
import dev.adrift.story.WindChargerBlock;
import dev.adrift.story.WindChargerBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Fourth Light's wind charger's blades: each fitted one (its "mounted" model, {@link FallenBladeBlock#MOUNTED}) standing
 * out from the hub's face, a third of the way round from the last; turning, they spin, a turn in two seconds.
 */
public class ChargerRenderer implements BlockEntityRenderer<WindChargerBlockEntity, ChargerRenderer.State> {
    private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();
    /** Degrees a tick, turning. */
    private static final float SPIN = 9.0F;
    private final BlockModelResolver models;

    public ChargerRenderer(BlockEntityRendererProvider.Context context) {
        this.models = context.blockModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        final BlockModelRenderState blade = new BlockModelRenderState();
        int blades;
        float angle;
        float yaw;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WindChargerBlockEntity charger, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(charger, state, partialTicks, camera, breakProgress);
        var block = charger.getBlockState();
        state.blades = block.getValue(WindChargerBlock.BLADES);
        state.yaw = block.getValue(WindChargerBlock.FACING).toYRot();
        state.angle = block.getValue(WindChargerBlock.TURNING) && charger.getLevel() != null
                ? (float) ((charger.getLevel().getGameTime() % 40 + partialTicks) * SPIN) : 25.0F;
        models.update(state.blade, ModRegistry.FALLEN_BLADE.get().defaultBlockState().setValue(FallenBladeBlock.MOUNTED, true), DISPLAY);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (int i = 0; i < state.blades; i++) {
            poseStack.pushPose();
            poseStack.translate(0.5, 0.45, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(-state.yaw));
            poseStack.translate(0, 0, 0.55);
            poseStack.mulPose(Axis.ZP.rotationDegrees(state.angle + i * 120));
            poseStack.translate(-0.5, -0.5, -0.5);
            state.blade.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
}
