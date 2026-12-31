package dev.adrift.client;

import dev.adrift.Adrift;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A gnawfin's model: a deep body, a blunt head with a hinged, toothy jaw, a dorsal fin, and a tail that beats; about a
 * block long. Its texture is drawn by tools/textures.py, which knows these boxes' sizes and texture offsets: change both
 * together.
 */
public class GnawfinModel extends EntityModel<GnawfinRenderer.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Adrift.id("gnawfin"), "main");

    private final ModelPart body;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart tailFin;

    public GnawfinModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        jaw = body.getChild("head").getChild("jaw");
        tail = body.getChild("tail");
        tailFin = tail.getChild("tail_fin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2, -2, -3, 4, 4, 6)
                .texOffs(12, 10).addBox(0, -4, -2, 0, 2, 4), PartPose.offset(0, 21, 0));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 10).addBox(-1.5F, -2, -3, 3, 3, 3),
                PartPose.offset(0, 0, -3));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 16).addBox(-1.5F, 0, -3, 3, 1, 3), PartPose.offset(0, 1, 0));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(20, 0).addBox(-1, -1.5F, 0, 2, 3, 3),
                PartPose.offset(0, 0, 3));
        tail.addOrReplaceChild("tail_fin", CubeListBuilder.create().texOffs(20, 6).addBox(0, -3, 0, 0, 6, 4), PartPose.offset(0, 0, 3));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void setupAnim(GnawfinRenderer.State state) {
        super.setupAnim(state);
        float t = state.ageInTicks * (state.swimming ? 0.9F : 0.45F);
        tail.yRot = 0.45F * Mth.sin(t);
        tailFin.yRot = 0.35F * Mth.sin(t - 0.8F);
        body.yRot = -0.08F * Mth.sin(t);
        body.xRot = state.xRot * Mth.DEG_TO_RAD;
        jaw.xRot = state.biting ? 0.2F + 0.5F * Math.abs(Mth.sin(state.ageInTicks * 0.9F)) : 0.05F;
    }
}
