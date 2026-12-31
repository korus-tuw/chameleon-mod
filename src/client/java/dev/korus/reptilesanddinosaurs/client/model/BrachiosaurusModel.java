package dev.korus.reptilesanddinosaurs.client.model;

import dev.korus.reptilesanddinosaurs.client.render.DinosaurRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A huge barrel of a body on four straight legs, a long neck of three parts that rises steeply, a small head and a
 * long tail that slopes down. The feet are at y = 24 and the head is about four and a half blocks higher; the front
 * is the negative z axis. See {@code tools/dinosaur_skins.py} for the texture regions.
 */
public class BrachiosaurusModel extends EntityModel<DinosaurRenderState> {
    private static final float PI = (float) Math.PI;
    /** The neck rises steeply at rest and bends forward part by part. */
    private static final float NECK1_REST = -1.05F;
    private static final float NECK2_REST = 0.38F;
    private static final float NECK3_REST = 0.26F;
    // the parts overlap by three units at the joints, so that no gap opens when the neck bends
    /** How much further the neck straightens up while it eats. */
    private static final float NECK1_RAISE = 0.2F;
    private static final float NECK2_RAISE = 0.3F;

    private final ModelPart body;
    private final ModelPart neck1;
    private final ModelPart neck2;
    private final ModelPart neck3;
    private final ModelPart head;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart tail4;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightHindLeg;

    public BrachiosaurusModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.neck1 = this.body.getChild("neck1");
        this.neck2 = this.neck1.getChild("neck2");
        this.neck3 = this.neck2.getChild("neck3");
        this.head = this.neck3.getChild("head");
        this.tail1 = this.body.getChild("tail1");
        this.tail2 = this.tail1.getChild("tail2");
        this.tail3 = this.tail2.getChild("tail3");
        this.tail4 = this.tail3.getChild("tail4");
        this.leftFrontLeg = this.body.getChild("left_front_leg");
        this.rightFrontLeg = this.body.getChild("right_front_leg");
        this.leftHindLeg = this.body.getChild("left_hind_leg");
        this.rightHindLeg = this.body.getChild("right_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-17.0F, -10.0F, -22.0F, 34.0F, 20.0F, 44.0F)
                        .texOffs(160, 0).addBox(-13.0F, -14.0F, -18.0F, 26.0F, 5.0F, 20.0F),  // the shoulders
                PartPose.offset(0.0F, -14.0F, 0.0F)
        );
        CubeListBuilder frontLeg = CubeListBuilder.create().texOffs(0, 66).addBox(-5.0F, 0.0F, -6.0F, 10.0F, 32.0F, 12.0F);
        body.addOrReplaceChild("left_front_leg", frontLeg, PartPose.offset(13.0F, 6.0F, -14.0F));
        body.addOrReplaceChild("right_front_leg", frontLeg, PartPose.offset(-13.0F, 6.0F, -14.0F));
        CubeListBuilder hindLeg = CubeListBuilder.create()
                .texOffs(48, 66).addBox(-5.5F, 0.0F, -7.0F, 11.0F, 28.0F, 14.0F)
                .texOffs(104, 66).addBox(-6.5F, -7.0F, -8.0F, 13.0F, 9.0F, 16.0F);    // the thigh
        body.addOrReplaceChild("left_hind_leg", hindLeg, PartPose.offset(13.0F, 10.0F, 13.0F));
        body.addOrReplaceChild("right_hind_leg", hindLeg, PartPose.offset(-13.0F, 10.0F, 13.0F));
        PartDefinition neck1 = body.addOrReplaceChild(
                "neck1",
                CubeListBuilder.create().texOffs(168, 66).addBox(-6.5F, -6.5F, -13.0F, 13.0F, 13.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, -8.0F, -20.0F, NECK1_REST, 0.0F, 0.0F)
        );
        PartDefinition neck2 = neck1.addOrReplaceChild(
                "neck2",
                CubeListBuilder.create().texOffs(0, 112).addBox(-6.5F, -6.5F, -13.0F, 13.0F, 13.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -10.0F, NECK2_REST, 0.0F, 0.0F)
        );
        PartDefinition neck3 = neck2.addOrReplaceChild(
                "neck3",
                CubeListBuilder.create().texOffs(56, 112).addBox(-5.5F, -5.5F, -13.0F, 11.0F, 11.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -10.0F, NECK3_REST, 0.0F, 0.0F)
        );
        neck3.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                        .texOffs(108, 112).addBox(-5.0F, -5.0F, -14.0F, 10.0F, 9.0F, 14.0F)
                        .texOffs(160, 142).addBox(-4.0F, 1.0F, -13.0F, 8.0F, 3.0F, 6.0F),   // the thick upper lip
                PartPose.offset(0.0F, 0.5F, -10.0F)
        );
        PartDefinition tail1 = body.addOrReplaceChild(
                "tail1",
                CubeListBuilder.create().texOffs(160, 112).addBox(-6.0F, -6.0F, 0.0F, 12.0F, 12.0F, 16.0F),
                PartPose.offsetAndRotation(0.0F, 2.0F, 22.0F, 0.3F, 0.0F, 0.0F)
        );
        PartDefinition tail2 = tail1.addOrReplaceChild(
                "tail2",
                CubeListBuilder.create().texOffs(0, 142).addBox(-4.5F, -4.5F, 0.0F, 9.0F, 9.0F, 16.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 15.0F, 0.2F, 0.0F, 0.0F)
        );
        PartDefinition tail3 = tail2.addOrReplaceChild(
                "tail3",
                CubeListBuilder.create().texOffs(56, 142).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 14.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 15.0F, 0.2F, 0.0F, 0.0F)
        );
        tail3.addOrReplaceChild(
                "tail4",
                CubeListBuilder.create().texOffs(104, 142).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 13.0F, 0.2F, 0.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(DinosaurRenderState state) {
        super.setupAnim(state);
        // a high leaf straightens the neck up, a low one lets it bend down; while it eats the head is raised further
        float height = Mth.clamp(state.biteHeight * 0.15F - 0.25F, -0.35F, 0.35F) * state.neckRaise;
        this.neck1.xRot = NECK1_REST - NECK1_RAISE * state.neckRaise - height;
        // the neck follows the look as a whole: so it points at the leaves the animal eats
        this.neck1.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6F;
        this.neck2.xRot = NECK2_REST - NECK2_RAISE * state.neckRaise - height;
        this.neck3.xRot = NECK3_REST - height * 0.5F + state.xRot * Mth.DEG_TO_RAD * 0.4F;
        this.neck3.yRot = state.yRot * Mth.DEG_TO_RAD * 0.4F;
        // chewing: the head nods while the bite lasts
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.6F + Mth.sin(state.ageInTicks * 0.9F) * 0.12F * state.neckRaise;

        float walkPos = state.walkAnimationPos * 0.6662F;
        float walkSpeed = state.walkAnimationSpeed;
        this.leftFrontLeg.xRot = Mth.cos(walkPos) * 0.7F * walkSpeed;
        this.rightFrontLeg.xRot = Mth.cos(walkPos + PI) * 0.7F * walkSpeed;
        this.leftHindLeg.xRot = Mth.cos(walkPos + PI) * 0.7F * walkSpeed;
        this.rightHindLeg.xRot = Mth.cos(walkPos) * 0.7F * walkSpeed;

        float sway = Mth.sin(state.ageInTicks * 0.05F) * 0.08F;
        this.tail1.yRot = sway;
        this.tail2.yRot = sway * 1.3F;
        this.tail3.yRot = sway * 1.6F;
        this.tail4.yRot = sway * 1.9F;
    }
}
