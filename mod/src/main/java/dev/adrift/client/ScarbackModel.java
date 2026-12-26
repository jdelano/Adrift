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
 * The Scarback's model: a head with a hinged jaw, and a body of six segments, each hung from the one before, so a wave
 * passed down them swings the tail like an eel's. About six blocks long. Its texture is drawn by tools/textures.py, which
 * knows these boxes' sizes and texture offsets: change both together.
 */
public class ScarbackModel extends EntityModel<ScarbackRenderer.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Adrift.id("scarback"), "main");
    /** The body segments' sizes (width, height), front to back; each is 12 long. */
    static final float[][] SEGMENTS = {{10, 9}, {9, 8}, {8, 7}, {7, 6}, {6, 5}, {4, 4}};
    /** Where each segment's texture starts. */
    static final int[][] SEGMENT_UV = {{44, 0}, {44, 21}, {0, 41}, {44, 41}, {0, 60}, {40, 60}};

    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] segments = new ModelPart[SEGMENTS.length];

    public ScarbackModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        ModelPart parent = root;
        for (int i = 0; i < segments.length; i++) {
            segments[i] = parent.getChild("segment" + i);
            parent = segments[i];
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -4, -12, 10, 7, 12),
                PartPose.offset(0, 18, 0));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 19).addBox(-4.5F, 0, -11, 9, 3, 11), PartPose.offset(0, 3, 0));
        PartDefinition parent = root;
        for (int i = 0; i < SEGMENTS.length; i++) {
            float w = SEGMENTS[i][0], h = SEGMENTS[i][1];
            CubeListBuilder cubes = CubeListBuilder.create().texOffs(SEGMENT_UV[i][0], SEGMENT_UV[i][1]).addBox(-w / 2, -4, 0, w, h, 12);
            if (i < 4) cubes.texOffs(88, 18).addBox(0, -7, 1, 0, 3, 12);
            parent = parent.addOrReplaceChild("segment" + i, cubes, i == 0 ? PartPose.offset(0, 18, 0) : PartPose.offset(0, 0, 12));
        }
        parent.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(88, 0).addBox(0, -5, 0, 0, 8, 10), PartPose.offset(0, 0, 12));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(ScarbackRenderer.State state) {
        super.setupAnim(state);
        float t = state.ageInTicks * (state.swimming ? 0.35F : 0.15F);
        for (int i = 0; i < segments.length; i++) {
            segments[i].yRot = (0.18F + 0.04F * i) * Mth.sin(t - i * 0.9F);
        }
        head.yRot = -0.12F * Mth.sin(t + 0.9F);
        // Pitched as it climbs or dives, as Minecraft's dolphin is: the head and the first segment, which the rest hangs from.
        float pitch = state.xRot * Mth.DEG_TO_RAD;
        head.xRot = pitch;
        segments[0].xRot = pitch;
        jaw.xRot = state.biting ? 0.25F + 0.45F * Math.abs(Mth.sin(state.ageInTicks * 0.6F)) : 0.05F;
    }
}
