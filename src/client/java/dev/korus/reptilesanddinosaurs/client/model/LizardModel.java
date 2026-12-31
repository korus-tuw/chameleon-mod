package dev.korus.reptilesanddinosaurs.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

public class LizardModel extends EntityModel<LivingEntityRenderState> {
    private static final float PI = (float) Math.PI;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart tail4;
    private final ModelPart leftHindLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightFrontLeg;

    public LizardModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.tail2 = this.body.getChild("tail1").getChild("tail2");
        this.tail3 = this.tail2.getChild("tail3");
        this.tail4 = this.tail3.getChild("tail4");
        this.leftHindLeg = this.body.getChild("left_hind_leg");
        this.rightHindLeg = this.body.getChild("right_hind_leg");
        this.leftFrontLeg = this.body.getChild("left_front_leg");
        this.rightFrontLeg = this.body.getChild("right_front_leg");
    }

    /**
     * A slender lizard that lies low on its four splayed legs, with a pointed head and a long straight tail behind.
     * The front of the model is the negative z axis; see the texture generator in {@code tools/make_textures.py} for
     * the meaning of every region of the 64 x 64 texture.
     */
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild(
                "body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 3.0F, 8.0F),
                PartPose.offset(0.0F, 20.0F, 0.0F)
        );
        PartDefinition head = body.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                        .texOffs(0, 12).addBox(-1.5F, -1.5F, -4.0F, 3.0F, 3.0F, 4.0F)
                        .texOffs(14, 12).addBox(-1.0F, -1.0F, -6.0F, 2.0F, 2.0F, 2.0F), // snout
                PartPose.offset(0.0F, -0.5F, -4.0F)
        );
        // the pupils are painted on the east face of the eye texture, so the right eye is mirrored
        head.addOrReplaceChild(
                "left_eye",
                CubeListBuilder.create().texOffs(24, 12).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(1.6F, -0.3F, -2.8F)
        );
        head.addOrReplaceChild(
                "right_eye",
                CubeListBuilder.create().mirror().texOffs(24, 12).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(-1.6F, -0.3F, -2.8F)
        );
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(0, 20).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(10, 20).addBox(-1.5F, 2.0F, -2.5F, 3.0F, 1.0F, 3.0F); // foot with the toes to the front
        body.addOrReplaceChild("left_hind_leg", leg, PartPose.offset(2.4F, 1.0F, 2.5F));
        body.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.4F, 1.0F, 2.5F));
        body.addOrReplaceChild("left_front_leg", leg, PartPose.offset(2.4F, 1.0F, -2.5F));
        body.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.4F, 1.0F, -2.5F));
        // four segments make the long tail; the last one is thin
        PartDefinition tail1 = body.addOrReplaceChild(
                "tail1", CubeListBuilder.create().texOffs(24, 20).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 0.5F, 4.0F)
        );
        PartDefinition tail2 = tail1.addOrReplaceChild(
                "tail2", CubeListBuilder.create().texOffs(36, 20).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 3.0F)
        );
        PartDefinition tail3 = tail2.addOrReplaceChild(
                "tail3", CubeListBuilder.create().texOffs(48, 20).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 3.0F)
        );
        tail3.addOrReplaceChild(
                "tail4", CubeListBuilder.create().texOffs(48, 24).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 3.0F)
        );
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;

        float walkPos = state.walkAnimationPos * 0.6662F;
        float walkSpeed = state.walkAnimationSpeed;
        this.leftFrontLeg.xRot = Mth.cos(walkPos) * 1.1F * walkSpeed;
        this.rightFrontLeg.xRot = Mth.cos(walkPos + PI) * 1.1F * walkSpeed;
        this.leftHindLeg.xRot = Mth.cos(walkPos + PI) * 1.1F * walkSpeed;
        this.rightHindLeg.xRot = Mth.cos(walkPos) * 1.1F * walkSpeed;

        // the tail waves from side to side, more towards its tip
        float sway = Mth.sin(state.ageInTicks * 0.13F) * 0.1F + Mth.sin(walkPos) * 0.25F * walkSpeed;
        this.tail2.yRot = sway;
        this.tail3.yRot = sway * 1.6F;
        this.tail4.yRot = sway * 2.0F;
    }
}
