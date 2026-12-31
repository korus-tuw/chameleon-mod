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
 * A heavy four-legged body with a short thick neck, a head with a frill and three horns, and a short tail. The feet
 * are at y = 24, the front is the negative z axis; see {@code tools/dinosaur_skins.py} for the texture regions.
 */
public class TriceratopsModel extends EntityModel<DinosaurRenderState> {
    private static final float PI = (float) Math.PI;
    /** The rest pitch of the head: the horns point a little forward and down. */
    private static final float HEAD_REST = 0.12F;
    /** How far the head goes down for the charge. */
    private static final float HEAD_CHARGE = 0.6F;

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightHindLeg;

    public TriceratopsModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.neck = this.body.getChild("neck");
        this.head = this.neck.getChild("head");
        this.tail1 = this.body.getChild("tail1");
        this.tail2 = this.tail1.getChild("tail2");
        this.tail3 = this.tail2.getChild("tail3");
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
                        .texOffs(0, 0).addBox(-16.0F, -8.0F, -17.0F, 32.0F, 16.0F, 34.0F)
                        .texOffs(0, 52).addBox(-13.0F, -13.0F, -11.0F, 26.0F, 5.0F, 22.0F),   // the hump on the back
                PartPose.offset(0.0F, 10.0F, 0.0F)
        );
        PartDefinition neck = body.addOrReplaceChild(
                "neck",
                CubeListBuilder.create().texOffs(140, 0).addBox(-8.0F, -5.0F, -6.0F, 16.0F, 10.0F, 8.0F),
                PartPose.offset(0.0F, -3.0F, -16.0F)
        );
        PartDefinition head = neck.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                        .texOffs(100, 52).addBox(-7.0F, -6.0F, -9.0F, 14.0F, 12.0F, 12.0F)
                        .texOffs(160, 52).addBox(-3.5F, -2.0F, -13.0F, 7.0F, 4.0F, 5.0F),    // the hooked beak
                PartPose.offset(0.0F, -1.0F, -6.0F)
        );
        // the frill leans back over the neck
        head.addOrReplaceChild(
                "frill",
                CubeListBuilder.create().texOffs(0, 84).addBox(-11.0F, -19.0F, 0.0F, 22.0F, 19.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, 2.0F, -0.5F, 0.0F, 0.0F)
        );
        // the long horns above the eyes point forward, the short one on the nose points up
        head.addOrReplaceChild(
                "left_horn",
                CubeListBuilder.create().texOffs(56, 84).addBox(-1.0F, -1.0F, -14.0F, 2.0F, 2.0F, 14.0F),
                PartPose.offsetAndRotation(5.0F, -5.0F, -6.0F, -0.35F, 0.0F, 0.0F)
        );
        head.addOrReplaceChild(
                "right_horn",
                CubeListBuilder.create().mirror().texOffs(56, 84).addBox(-1.0F, -1.0F, -14.0F, 2.0F, 2.0F, 14.0F),
                PartPose.offsetAndRotation(-5.0F, -5.0F, -6.0F, -0.35F, 0.0F, 0.0F)
        );
        head.addOrReplaceChild(
                "nose_horn",
                CubeListBuilder.create().texOffs(92, 84).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, -8.0F, -0.2F, 0.0F, 0.0F)
        );
        CubeListBuilder frontLeg = CubeListBuilder.create().texOffs(104, 84).addBox(-4.0F, 0.0F, -5.0F, 8.0F, 14.0F, 10.0F);
        body.addOrReplaceChild("left_front_leg", frontLeg, PartPose.offset(11.0F, 0.0F, -11.0F));
        body.addOrReplaceChild("right_front_leg", frontLeg, PartPose.offset(-11.0F, 0.0F, -11.0F));
        CubeListBuilder hindLeg = CubeListBuilder.create()
                .texOffs(144, 84).addBox(-4.5F, 0.0F, -5.5F, 9.0F, 14.0F, 11.0F)
                .texOffs(188, 84).addBox(-5.5F, -7.0F, -6.5F, 11.0F, 9.0F, 13.0F);    // the thigh
        body.addOrReplaceChild("left_hind_leg", hindLeg, PartPose.offset(11.0F, 0.0F, 11.0F));
        body.addOrReplaceChild("right_hind_leg", hindLeg, PartPose.offset(-11.0F, 0.0F, 11.0F));
        PartDefinition tail1 = body.addOrReplaceChild(
                "tail1",
                CubeListBuilder.create().texOffs(0, 112).addBox(-5.0F, -4.0F, 0.0F, 10.0F, 8.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, -6.0F, 17.0F, 0.15F, 0.0F, 0.0F)
        );
        PartDefinition tail2 = tail1.addOrReplaceChild(
                "tail2",
                CubeListBuilder.create().texOffs(48, 112).addBox(-3.5F, -3.0F, 0.0F, 7.0F, 6.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 11.0F, 0.25F, 0.0F, 0.0F)
        );
        tail2.addOrReplaceChild(
                "tail3",
                CubeListBuilder.create().texOffs(86, 112).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 9.0F, 0.3F, 0.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(DinosaurRenderState state) {
        super.setupAnim(state);
        // the head follows the view; the neck takes half of the turn
        this.neck.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F - HEAD_CHARGE * state.charge;
        this.neck.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6F;
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F + HEAD_REST;

        float walkPos = state.walkAnimationPos * 0.6662F;
        float walkSpeed = state.walkAnimationSpeed;
        // diagonal pairs, and the legs swing further while it charges
        float swing = 0.9F + 0.3F * state.charge;
        this.leftFrontLeg.xRot = Mth.cos(walkPos) * swing * walkSpeed;
        this.rightFrontLeg.xRot = Mth.cos(walkPos + PI) * swing * walkSpeed;
        this.leftHindLeg.xRot = Mth.cos(walkPos + PI) * swing * walkSpeed;
        this.rightHindLeg.xRot = Mth.cos(walkPos) * swing * walkSpeed;

        float sway = Mth.sin(state.ageInTicks * 0.08F) * 0.1F;
        this.tail1.yRot = sway;
        this.tail2.yRot = sway * 1.4F;
        this.tail3.yRot = sway * 1.8F;

        if (state.isBaby) {
            this.head.xScale = this.head.yScale = this.head.zScale = 1.3F;
        }
    }
}
