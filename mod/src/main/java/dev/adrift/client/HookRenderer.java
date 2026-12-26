package dev.adrift.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.adrift.flotsam.HookEntity;
import dev.adrift.flotsam.HookItem;
import dev.adrift.registry.ModRegistry;
import net.minecraft.client.Camera;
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

/**
 * The thrown hook, as its item, lying along its line with its prongs away from the thrower and dipped in the water, the
 * line tied to its shaft and running back to the coil in the thrower's hand (sagging as a fishing line does).
 */
public class HookRenderer extends EntityRenderer<HookEntity, HookRenderer.State> {
    /** How big the hook is drawn, how far its prongs dip (degrees), and where its shaft's end is from its middle. */
    private static final float SCALE = 0.6F, TILT = 40;
    private static final double SHAFT = 0.53 * SCALE, LIFT = 0.1;
    /**
     * Each hand's height as Minecraft last drew it (0 raised, 1 lowered: it dips after a click, and while swapping items),
     * from NeoForge's hand event (RaftClient), for {@link #handPosition}.
     */
    public static final float[] HAND_DOWN = new float[2];

    private final ItemModelResolver items;

    public HookRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemModelResolver();
    }

    public static class State extends EntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        /** Which way is away from the thrower (its yaw, for the pose), and where the line leaves the shaft and goes to. */
        float away;
        Vec3 knot = Vec3.ZERO;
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
        items.updateForNonLiving(state.item, new ItemStack(ModRegistry.HOOK_ITEM.get()), ItemDisplayContext.NONE, hook);
        Player owner = hook.owner();
        state.hasOwner = owner != null;
        Vec3 at = hook.getPosition(partialTicks);
        double ax = 1, az = 0;
        Vec3 hand = at;
        if (owner != null) {
            hand = handPosition(owner, partialTicks);
            double dx = at.x - hand.x, dz = at.z - hand.z, length = Math.sqrt(dx * dx + dz * dz);
            if (length > 0.01) {
                ax = dx / length;
                az = dz / length;
            }
        }
        state.away = (float) Math.atan2(-az, ax);
        // The shaft's end: back toward the thrower, and up, as the hook lies tilted.
        double back = SHAFT * Math.cos(Math.toRadians(TILT)), up = SHAFT * Math.sin(Math.toRadians(TILT));
        state.knot = new Vec3(-ax * back, LIFT + up, -az * back);
        state.line = hand.subtract(at.add(state.knot));
    }

    /** Where the line leaves the thrower: the coil in their hand (near the bottom corner of the screen in first person). */
    private Vec3 handPosition(Player owner, float partialTicks) {
        boolean main = owner.getMainHandItem().getItem() instanceof HookItem;
        int side = (main ? owner.getMainArm() : owner.getMainArm().getOpposite()) == HumanoidArm.RIGHT ? 1 : -1;
        if (entityRenderDispatcher.options.getCameraType().isFirstPerson() && owner instanceof net.minecraft.client.player.LocalPlayer player
                && owner == Minecraft.getInstance().player) {
            // Where Minecraft draws the coil: the held item is drawn in the camera's own frame, so this follows its steps
            // (ItemInHandRenderer) to the coil's middle there, swaying as the view turns, raised or dipped, and swinging
            // when the player clicks to reel in, then turns that into the world through the camera.
            net.minecraft.world.InteractionHand hand = main ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND;
            net.minecraft.world.InteractionHand swinging = player.swingingArm == null ? net.minecraft.world.InteractionHand.MAIN_HAND : player.swingingArm;
            float attack = swinging == hand ? player.getAttackAnim(partialTicks) : 0;
            float down = HAND_DOWN[hand.ordinal()];
            float xBob = Mth.lerp(partialTicks, player.xBobO, player.xBob), yBob = Mth.lerp(partialTicks, player.yBobO, player.yBob);
            float swing = Mth.sin(Mth.sqrt(attack) * Mth.PI);
            org.joml.Matrix4f pose = new org.joml.Matrix4f()
                    .rotateX((player.getViewXRot(partialTicks) - xBob) * 0.1F * Mth.DEG_TO_RAD)
                    .rotateY((player.getViewYRot(partialTicks) - yBob) * 0.1F * Mth.DEG_TO_RAD)
                    .translate(side * 0.56F, -0.52F - down * 0.6F, -0.72F)
                    .translate(side * -0.4F * swing, 0.2F * Mth.sin(Mth.sqrt(attack) * Mth.PI * 2), -0.2F * Mth.sin(attack * Mth.PI))
                    .rotateY(side * (45.0F - Mth.sin(attack * attack * Mth.PI) * 20.0F) * Mth.DEG_TO_RAD)
                    .rotateZ(side * swing * -20.0F * Mth.DEG_TO_RAD)
                    .rotateX(swing * -80.0F * Mth.DEG_TO_RAD)
                    .rotateY(side * -45.0F * Mth.DEG_TO_RAD);
            // The coil's middle: where a flat item's first-person transform puts it (item/generated's translation).
            org.joml.Vector3f coil = pose.transformPosition(new org.joml.Vector3f(side * 1.13F / 16, 3.2F / 16, 1.13F / 16));
            Camera camera = entityRenderDispatcher.camera;
            org.joml.Vector3f world = camera.rotation().transform(coil, new org.joml.Vector3f());
            return camera.position().add(world.x, world.y, world.z);
        }
        float yaw = Mth.lerp(partialTicks, owner.yBodyRotO, owner.yBodyRot) * Mth.DEG_TO_RAD;
        double sin = Mth.sin(yaw), cos = Mth.cos(yaw);
        double right = side * 0.38 * owner.getScale(), forward = 0.35 * owner.getScale();
        return owner.getEyePosition(partialTicks).add(-cos * right - sin * forward, -0.65 * owner.getScale() - (owner.isCrouching() ? 0.19 : 0),
                -sin * right + cos * forward);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0, LIFT, 0);
        poseStack.mulPose(Axis.YP.rotation(state.away));
        // Prongs down into the water, the shaft up toward the line.
        poseStack.mulPose(Axis.ZP.rotationDegrees(-TILT));
        // Lying down, its diagonal (shaft at the bottom left of the picture, prongs at the top right) away from the thrower.
        poseStack.mulPose(Axis.XP.rotationDegrees(-90));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-45));
        poseStack.scale(SCALE, SCALE, SCALE);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
        if (state.hasOwner) {
            float kx = (float) state.knot.x, ky = (float) state.knot.y, kz = (float) state.knot.z;
            float x = (float) state.line.x, y = (float) state.line.y, z = (float) state.line.z;
            float width = Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
            collector.submitCustomGeometry(poseStack, RenderTypes.lines(), (pose, buffer) -> {
                for (int i = 0; i < 16; i++) {
                    line(kx, ky, kz, x, y, z, buffer, pose, i / 16F, (i + 1) / 16F, width);
                    line(kx, ky, kz, x, y, z, buffer, pose, (i + 1) / 16F, i / 16F, width);
                }
            });
        }
        super.submit(state, poseStack, collector, camera);
    }

    /** One end of a piece of the line, from the knot (kx, ky, kz) to the hand, sagging as a fishing line does. */
    private static void line(float kx, float ky, float kz, float x, float y, float z, VertexConsumer buffer, PoseStack.Pose pose,
                             float at, float next, float width) {
        float px = kx + x * at, py = ky + y * (at * at + at) * 0.5F, pz = kz + z * at;
        float nx = kx + x * next - px, ny = ky + y * (next * next + next) * 0.5F - py, nz = kz + z * next - pz;
        float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        buffer.addVertex(pose, px, py, pz).setColor(0xFF000000).setNormal(pose, nx / length, ny / length, nz / length).setLineWidth(width);
    }

    @Override
    protected boolean affectedByCulling(HookEntity hook) {
        return false;
    }
}
