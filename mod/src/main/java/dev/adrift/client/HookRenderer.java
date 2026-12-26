package dev.adrift.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.adrift.flotsam.HookEntity;
import dev.adrift.flotsam.HookItem;
import dev.adrift.registry.ModRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The thrown hook, as its item, with the line back to the thrower's hand (drawn as Minecraft draws a fishing line). */
public class HookRenderer extends EntityRenderer<HookEntity, HookRenderer.State> {
    private final ItemModelResolver items;

    public HookRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemModelResolver();
    }

    public static class State extends EntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        Vec3 line = Vec3.ZERO;
        boolean hasOwner;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(HookEntity hook, State state, float partialTicks) {
        super.extractRenderState(hook, state, partialTicks);
        items.updateForNonLiving(state.item, new ItemStack(ModRegistry.HOOK_ITEM.get()), ItemDisplayContext.GROUND, hook);
        Player owner = hook.owner();
        state.hasOwner = owner != null;
        if (owner != null) {
            state.line = handPosition(owner, partialTicks).subtract(hook.getPosition(partialTicks).add(0, 0.2, 0));
        }
    }

    /** Where the line leaves the thrower: their hand, near the bottom corner of the screen in first person. */
    private Vec3 handPosition(Player owner, float partialTicks) {
        boolean main = owner.getMainHandItem().getItem() instanceof HookItem;
        int side = (main ? owner.getMainArm() : owner.getMainArm().getOpposite()) == HumanoidArm.RIGHT ? 1 : -1;
        if (entityRenderDispatcher.options.getCameraType().isFirstPerson() && owner == Minecraft.getInstance().player) {
            float fov = entityRenderDispatcher.options.fov().get().intValue();
            Vec3 view = entityRenderDispatcher.camera.getNearPlane(fov).getPointOnPlane(side * 0.525F, -0.1F).scale(960.0 / fov);
            return owner.getEyePosition(partialTicks).add(view);
        }
        float yaw = Mth.lerp(partialTicks, owner.yBodyRotO, owner.yBodyRot) * Mth.DEG_TO_RAD;
        double sin = Mth.sin(yaw), cos = Mth.cos(yaw);
        return owner.getEyePosition(partialTicks).add(-cos * side * 0.35 - sin * 0.8, -0.45, -sin * side * 0.35 + cos * 0.8);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0, 0.15, 0);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
        if (state.hasOwner) {
            float x = (float) state.line.x, y = (float) state.line.y, z = (float) state.line.z;
            float width = Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
            collector.submitCustomGeometry(poseStack, RenderTypes.lines(), (pose, buffer) -> {
                for (int i = 0; i < 16; i++) {
                    line(x, y, z, buffer, pose, i / 16F, (i + 1) / 16F, width);
                    line(x, y, z, buffer, pose, (i + 1) / 16F, i / 16F, width);
                }
            });
        }
        super.submit(state, poseStack, collector, camera);
    }

    /** One end of a piece of the line, sagging as a fishing line does. */
    private static void line(float x, float y, float z, VertexConsumer buffer, PoseStack.Pose pose, float at, float next, float width) {
        float px = x * at, py = y * (at * at + at) * 0.5F + 0.2F, pz = z * at;
        float nx = x * next - px, ny = y * (next * next + next) * 0.5F + 0.2F - py, nz = z * next - pz;
        float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        buffer.addVertex(pose, px, py, pz).setColor(0xFF000000).setNormal(pose, nx / length, ny / length, nz / length).setLineWidth(width);
    }

    @Override
    protected boolean affectedByCulling(HookEntity hook) {
        return false;
    }
}
