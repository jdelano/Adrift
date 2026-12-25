package dev.adrift.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.adrift.raft.RaftBlock;
import dev.adrift.raft.RaftEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.AABB;

/** Draws a raft under sail: each of its blocks, turned with the raft about its helm. */
public class RaftRenderer extends EntityRenderer<RaftEntity, RaftRenderer.State> {
    /** Each raft's block views, made once for its blocks. */
    private final Map<RaftEntity, Views> views = new WeakHashMap<>();

    private record Views(List<RaftBlock> blocks, List<RaftBlockView> list) {}

    public static class State extends EntityRenderState {
        float yaw;
        List<RaftBlockView> blocks = List.of();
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
    protected AABB getBoundingBoxForCulling(RaftEntity raft) {
        return raft.cullingBox();
    }

    @Override
    public void extractRenderState(RaftEntity raft, State state, float partialTicks) {
        super.extractRenderState(raft, state, partialTicks);
        state.yaw = Mth.rotLerp(partialTicks, raft.yRotO, raft.getYRot());
        Views cached = views.get(raft);
        if (cached == null || cached.blocks != raft.blocks()) {
            List<RaftBlockView> list = new ArrayList<>(raft.blocks().size());
            for (RaftBlock block : raft.blocks()) list.add(new RaftBlockView(raft.grid(), block.local(), block.state()));
            cached = new Views(raft.blocks(), list);
            views.put(raft, cached);
        }
        BlockPos origin = BlockPos.containing(state.x, state.y + 0.5, state.z);
        if (raft.level() instanceof ClientLevel level) {
            for (RaftBlockView view : cached.list) {
                view.moveTo(origin, level.getMinY(), level.getHeight());
                view.biome = level.getBiome(view.blockPos);
                view.cardinalLighting = level.cardinalLighting();
                view.lightEngine = level.getLightEngine();
            }
        }
        state.blocks = cached.list;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.yaw));
        for (RaftBlockView view : state.blocks) {
            if (view.blockState.getRenderShape() != RenderShape.MODEL) continue;
            poseStack.pushPose();
            poseStack.translate(view.local().getX() - 0.5, view.local().getY(), view.local().getZ() - 0.5);
            collector.submitMovingBlock(poseStack, view);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
