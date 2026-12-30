package dev.adrift.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.adrift.raft.RaftEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a raft's ship: each of its blocks, and its block entities (chests and the like) through their own renderers,
 * all turned with the ship about its pivot. Light comes from where each block is on the ocean.
 */
public class RaftRenderer extends EntityRenderer<RaftEntity, RaftRenderer.State> {
    /** Each ship's block views, made again whenever its blocks change. */
    private final Map<RaftEntity, Views> views = new WeakHashMap<>();

    private record Views(int version, List<RaftBlockView> list) {}

    /** A block entity's render state, the renderer that draws it, and its block's local position. */
    private record Drawn(BlockEntityRenderer<BlockEntity, BlockEntityRenderState> renderer, BlockEntityRenderState state, BlockPos local) {}

    public static class State extends EntityRenderState {
        float yaw;
        /** How it rocks now, in degrees: its roll (about its length) and its pitch, and how far it heaves up. */
        float roll, pitch, heave;
        List<RaftBlockView> blocks = List.of();
        /** The block being broken, in the raft's frame, and its cracks' stage (0 to 9), or -1. */
        BlockPos cracking;
        int crackStage = -1;
        final List<Drawn> blockEntities = new ArrayList<>();
    }

    public RaftRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(RaftEntity ship) {
        return ship.cullingBox();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void extractRenderState(RaftEntity ship, State state, float partialTicks) {
        super.extractRenderState(ship, state, partialTicks);
        state.yaw = Mth.rotLerp(partialTicks, ship.yRotO, ship.getYRot());
        float[] rock = SeaClient.rock(ship.sea(), ship.level().getGameTime() + partialTicks);
        state.roll = rock[0];
        state.pitch = rock[1];
        state.heave = rock[2];
        Views cached = views.get(ship);
        if (cached == null || cached.version != ship.version()) {
            List<RaftBlockView> list = new ArrayList<>(ship.grid().size());
            for (Map.Entry<BlockPos, BlockState> entry : ship.grid().entrySet()) list.add(new RaftBlockView(ship.grid(), entry.getKey(), entry.getValue()));
            cached = new Views(ship.version(), list);
            views.put(ship, cached);
        }
        state.blocks = cached.list;
        // The cracks on a block being broken, as Minecraft draws them on a block in the world (John's report: no sign it
        // was breaking).
        RaftInput.Target breaking = RaftInput.breakingTarget();
        float progress = RaftInput.breakingProgress();
        state.cracking = breaking != null && breaking.ship() == ship && progress > 0 ? breaking.local() : null;
        state.crackStage = state.cracking == null ? -1 : Math.min(9, (int) (progress * 10));
        state.blockEntities.clear();
        if (!(ship.level() instanceof ClientLevel level)) return;
        BlockPos origin = BlockPos.containing(state.x, state.y + 0.5, state.z);
        for (RaftBlockView view : cached.list) {
            view.moveTo(origin, level.getMinY(), level.getHeight());
            view.biome = level.getBiome(view.blockPos);
            view.cardinalLighting = level.cardinalLighting();
            view.lightEngine = level.getLightEngine();
        }
        // Block entities are drawn as if the camera were where it is relative to the raft, in the hold.
        Minecraft mc = Minecraft.getInstance();
        Vec3 camera = mc.gameRenderer.getMainCamera().position();
        Vec3 holdCamera = Vec3.atLowerCornerOf(ship.origin()).add(ship.worldToLocal(camera)).add(0.5, 0, 0.5);
        for (Map.Entry<BlockPos, BlockEntity> entry : ship.blockEntities().entrySet()) {
            BlockEntity blockEntity = entry.getValue();
            BlockEntityRenderer<BlockEntity, BlockEntityRenderState> renderer =
                    (BlockEntityRenderer<BlockEntity, BlockEntityRenderState>) (BlockEntityRenderer<?, ?>) mc.getBlockEntityRenderDispatcher().getRenderer(blockEntity);
            if (renderer == null) continue;
            BlockEntityRenderState drawn = renderer.createRenderState();
            renderer.extractRenderState(blockEntity, drawn, partialTicks, holdCamera, null);
            drawn.lightCoords = LevelRenderer.getLightCoords(level, origin.offset(entry.getKey()));
            state.blockEntities.add(new Drawn(renderer, drawn, entry.getKey()));
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.yaw));
        // Rocking in a rough sea (John's call: storms at sea): heaving, rolling and pitching about its pivot.
        if (state.roll != 0 || state.pitch != 0) {
            poseStack.translate(0, state.heave, 0);
            poseStack.mulPose(Axis.ZP.rotationDegrees(state.roll));
            poseStack.mulPose(Axis.XP.rotationDegrees(state.pitch));
        }
        for (RaftBlockView view : state.blocks) {
            if (view.blockState.getRenderShape() != RenderShape.MODEL) continue;
            poseStack.pushPose();
            poseStack.translate(view.local().getX() - 0.5, view.local().getY(), view.local().getZ() - 0.5);
            collector.submitMovingBlock(poseStack, view);
            if (view.local().equals(state.cracking)) {
                var model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(view.blockState);
                collector.submitBreakingBlockModel(poseStack, model, view.blockState.getSeed(view.blockPos), state.crackStage);
            }
            poseStack.popPose();
        }
        for (Drawn drawn : state.blockEntities) {
            poseStack.pushPose();
            poseStack.translate(drawn.local().getX() - 0.5, drawn.local().getY(), drawn.local().getZ() - 0.5);
            // A chest's cracks, say: its renderer draws them, given where the block is (as Minecraft gives it one).
            drawn.state().breakProgress = drawn.local().equals(state.cracking)
                    ? new net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay(state.crackStage, poseStack.last().copy()) : null;
            drawn.renderer().submit(drawn.state(), poseStack, collector, camera);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
